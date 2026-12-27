package app.project.monetra.ai

import android.os.SystemClock
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class GeminiClient(
    private val apiKey: String,
    private val model: String
) : AiClient {
    override val label = "Gemini"

    // GEMINI_MODEL boleh berisi beberapa nama dipisah koma. Urutan = prioritas.
    // Contoh: "model-a, model-b, model-c"
    private val models: List<String> =
        model.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    override fun isConfigured(): Boolean = apiKey.isNotBlank() && models.isNotEmpty()

    private sealed class Reply {
        class Ok(val body: String) : Reply()

        // Gangguan sementara: sibuk (503), kena batas (429), gangguan server, atau timeout.
        object Busy : Reply()

        // Model sudah tidak ada (404).
        object Gone : Reply()
    }

    private companion object {
        const val TAG = "GeminiClient"
        const val RETRY_DELAY_MS = 1_000L
        const val SINGLE_MODEL_ATTEMPTS = 3
        const val COOLDOWN_MS = 60_000L
        const val TOTAL_BUDGET_MS = 25_000L
        const val MIN_ATTEMPT_MS = 2_000L
        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 20_000 // model 3.x "berpikir" dulu, 8 detik sering tidak cukup

        // Status model dipakai bersama semua instance selama proses aplikasi hidup.
        val cooldownUntil = ConcurrentHashMap<String, Long>()
        val goneModels: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()
    }

    /** Pintasan untuk pemanggil lama yang tidak menyebut waktu dan batas. */
    fun interpret(text: String): TransactionDraft? =
        interpret(text, System.currentTimeMillis(), TOTAL_BUDGET_MS)

    override fun interpret(text: String, now: Long, budgetMs: Long): TransactionDraft? {
        if (!isConfigured()) return null

        return try {
            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", TransactionPrompt.system(now)))
                    )
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put(
                                "parts",
                                JSONArray().put(
                                    JSONObject().put("text", TransactionPrompt.user(text))
                                )
                            )
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.1)
                        put("responseMimeType", "application/json")
                    }
                )
            }

            val response = post(payload.toString(), budgetMs) ?: return null

            val root = JSONObject(response)
            val candidates = root.optJSONArray("candidates") ?: return null
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return null
            val rawText = parts.optJSONObject(0)?.optString("text").orEmpty()
            if (rawText.isBlank()) return null

            TransactionPrompt.parseDraft(JSONObject(TransactionPrompt.extractJsonObject(rawText)), now)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini gagal: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    /**
     * Mencoba model satu per satu sesuai urutan daftar.
     * - Model yang sedang istirahat atau sudah tidak ada (404) dilewati.
     * - Model yang gagal sementara istirahat COOLDOWN_MS, lalu otomatis dicoba lagi
     *   pada kalimat berikutnya setelah masa itu lewat.
     * - Bila hanya ada satu model, percobaan ulang dilakukan pada model itu.
     * - Total waktu per kalimat dibatasi TOTAL_BUDGET_MS.
     * Mengembalikan isi respons, atau null bila semua model gagal.
     */
    private fun post(payload: String, budgetMs: Long): String? {
        val deadline = SystemClock.elapsedRealtime() + minOf(TOTAL_BUDGET_MS, budgetMs)
        val attempts = if (models.size == 1) SINGLE_MODEL_ATTEMPTS else 1

        for (name in models) {
            if (isSkipped(name)) continue

            for (attempt in 1..attempts) {
                val remaining = deadline - SystemClock.elapsedRealtime()
                if (remaining < MIN_ATTEMPT_MS) return null

                when (val reply = request(name, payload, remaining)) {
                    is Reply.Ok -> {
                        Log.i(TAG, "Dijawab oleh $name")
                        return reply.body
                    }
                    is Reply.Gone -> {
                        goneModels.add(name)
                        break
                    }
                    is Reply.Busy -> {
                        if (attempt < attempts) {
                            Thread.sleep(RETRY_DELAY_MS * attempt)
                        } else {
                            cooldownUntil[name] = SystemClock.elapsedRealtime() + COOLDOWN_MS
                            Log.w(TAG, "$name istirahat ${COOLDOWN_MS / 1000} detik")
                        }
                    }
                }
            }
        }
        return null
    }

    private fun isSkipped(name: String): Boolean =
        name in goneModels || (cooldownUntil[name] ?: 0L) > SystemClock.elapsedRealtime()

    private fun request(name: String, payload: String, remainingMs: Long): Reply {
        val connection = (URL(endpoint(name)).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = minOf(READ_TIMEOUT_MS.toLong(), remainingMs).toInt()
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            if (code in 200..299) {
                return Reply.Ok(connection.inputStream.bufferedReader().use { it.readText() })
            }

            val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            Log.w(TAG, "Gemini[$name] HTTP $code: ${errorBody.take(300)}")

            return when (code) {
                404 -> Reply.Gone
                // Key ditolak: model lain pasti ikut gagal, jadi hentikan semuanya.
                401, 403 -> throw IllegalStateException("Key ditolak (HTTP $code)")
                else -> Reply.Busy
            }
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Gemini[$name] timeout")
            return Reply.Busy
        } finally {
            connection.disconnect()
        }
    }

    private fun endpoint(name: String): String =
        "https://generativelanguage.googleapis.com/v1beta/models/$name:generateContent"
}