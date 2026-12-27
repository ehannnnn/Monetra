package app.project.monetra.ai

import android.os.SystemClock
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Klien cadangan lewat Groq (format OpenAI Chat Completions).
 * GROQ_MODEL boleh berisi beberapa nama dipisah koma, urutan = prioritas.
 * Aturan pindah model dan masa istirahatnya sama seperti GeminiClient.
 */
class GroqClient(
    private val apiKey: String,
    model: String
) : AiClient {

    override val label = "Groq"

    private val models: List<String> =
        model.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    override fun isConfigured(): Boolean = apiKey.isNotBlank() && models.isNotEmpty()

    private sealed class Reply {
        class Ok(val body: String) : Reply()

        // Gangguan sementara: kena batas (429), sibuk, gangguan server, atau timeout.
        class Busy(val retryAfterMs: Long?) : Reply()

        // Model sudah tidak ada atau sudah dimatikan.
        object Gone : Reply()
    }

    private companion object {
        const val TAG = "GroqClient"
        const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
        const val RETRY_DELAY_MS = 1_000L
        const val SINGLE_MODEL_ATTEMPTS = 2
        const val COOLDOWN_MS = 60_000L
        const val MIN_COOLDOWN_MS = 5_000L
        const val MAX_COOLDOWN_MS = 120_000L
        const val TOTAL_BUDGET_MS = 15_000L
        const val MIN_ATTEMPT_MS = 2_000L
        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 12_000

        // Status model dipakai bersama semua instance selama proses aplikasi hidup.
        val cooldownUntil = ConcurrentHashMap<String, Long>()
        val goneModels: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()
    }

    override fun interpret(text: String, now: Long, budgetMs: Long): TransactionDraft? {
        if (!isConfigured()) return null

        return try {
            val response = post(text, now, budgetMs) ?: return null

            val content = JSONObject(response)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) return null

            TransactionPrompt.parseDraft(
                JSONObject(TransactionPrompt.extractJsonObject(content)),
                now
            )
        } catch (e: Exception) {
            Log.w(TAG, "Groq gagal: ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    private fun buildPayload(name: String, text: String, now: Long): String =
        JSONObject().apply {
            put("model", name)
            put("temperature", 0.1)
            put("response_format", JSONObject().put("type", "json_object"))
            put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put("content", TransactionPrompt.system(now))
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", TransactionPrompt.user(text))
                    )
            )
        }.toString()

    /**
     * Mencoba model satu per satu sesuai urutan daftar. Model yang gagal sementara
     * istirahat, model yang sudah tidak ada dilewati. Total waktu dibatasi.
     * Mengembalikan isi respons, atau null bila semua model gagal.
     */
    private fun post(text: String, now: Long, budgetMs: Long): String? {
        val deadline = SystemClock.elapsedRealtime() + minOf(TOTAL_BUDGET_MS, budgetMs)
        val attempts = if (models.size == 1) SINGLE_MODEL_ATTEMPTS else 1

        for (name in models) {
            if (isSkipped(name)) continue
            val payload = buildPayload(name, text, now)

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
                            val rest = (reply.retryAfterMs ?: COOLDOWN_MS)
                                .coerceIn(MIN_COOLDOWN_MS, MAX_COOLDOWN_MS)
                            cooldownUntil[name] = SystemClock.elapsedRealtime() + rest
                            Log.w(TAG, "$name istirahat ${rest / 1000} detik")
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
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = minOf(READ_TIMEOUT_MS.toLong(), remainingMs).toInt()
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
            // Sebagian layanan di depan API menolak request tanpa User-Agent yang jelas.
            setRequestProperty("User-Agent", "Monetra-Android/1.0")
        }

        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            if (code in 200..299) {
                return Reply.Ok(connection.inputStream.bufferedReader().use { it.readText() })
            }

            val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            Log.w(TAG, "Groq[$name] HTTP $code: ${errorBody.take(300)}")

            val retryAfterMs = connection.getHeaderField("retry-after")
                ?.trim()
                ?.toDoubleOrNull()
                ?.let { (it * 1000).toLong() }

            return when {
                code == 404 ||
                        errorBody.contains("model_decommissioned") ||
                        errorBody.contains("model_not_found") -> Reply.Gone
                // Key ditolak: model lain pasti ikut gagal, jadi hentikan semuanya.
                code == 401 || code == 403 -> throw IllegalStateException("Key ditolak (HTTP $code)")
                else -> Reply.Busy(retryAfterMs)
            }
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Groq[$name] timeout")
            return Reply.Busy(null)
        } finally {
            connection.disconnect()
        }
    }
}