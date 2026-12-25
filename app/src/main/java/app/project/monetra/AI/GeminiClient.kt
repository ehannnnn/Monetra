package app.project.monetra.ai

import android.content.Context
import android.os.SystemClock
import android.util.Log
import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.TransactionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class GeminiClient(
    private val apiKey: String,
    private val model: String
) {
    // GEMINI_MODEL boleh berisi beberapa nama dipisah koma. Urutan = prioritas.
    // Contoh: "model-a, model-b, model-c"
    private val models: List<String> =
        model.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    fun isConfigured(): Boolean = apiKey.isNotBlank() && models.isNotEmpty()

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

    fun interpret(text: String, now: Long = System.currentTimeMillis(), context: Context? = null): TransactionDraft? {
        if (!isConfigured()) return null

        return try {
            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt(now, context)))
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
                                    JSONObject().put("text", "Kalimat pengguna: \"$text\"")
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

            val response = post(payload.toString()) ?: return null

            val root = JSONObject(response)
            val candidates = root.optJSONArray("candidates") ?: return null
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return null
            val rawText = parts.optJSONObject(0)?.optString("text").orEmpty()
            if (rawText.isBlank()) return null

            parseDraft(JSONObject(stripCodeFence(rawText)), now, context)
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
    private fun post(payload: String): String? {
        val deadline = SystemClock.elapsedRealtime() + TOTAL_BUDGET_MS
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

    private fun parseDraft(json: JSONObject, now: Long, context: Context?): TransactionDraft {
        val type = when (json.optString("type").uppercase(Locale.US)) {
            TransactionEntity.TYPE_INCOME -> TransactionEntity.TYPE_INCOME
            else -> TransactionEntity.TYPE_EXPENSE
        }

        val amount = json.optLong("amount", 0L).takeIf { it > 0L }
        val allowedCategories = CategoryCatalog.forType(type, context)
        val rawCategory = json.optString("category").trim()
        val category = rawCategory.takeIf { it in allowedCategories } ?: "Lainnya"
        val description = json.optString("description").trim().ifBlank { category }
        val dateMillis = parseDate(json.optString("date"), now)
        val confidence = json.optDouble("confidence", 0.0).toFloat()
        val note = json.optString("note").trim().ifBlank { null }
        val needsReview = amount == null || confidence < 0.5f

        return TransactionDraft(
            type = type,
            amount = amount,
            category = category,
            description = description,
            dateMillis = dateMillis,
            source = TransactionDraft.SOURCE_AI,
            needsReview = needsReview,
            note = note ?: if (amount == null) "Nominal belum jelas. Periksa sebelum menyimpan." else null
        )
    }

    /**
     * Gemini hanya mengembalikan tanggal (YYYY-MM-DD). Jam diambil dari "sekarang",
     * sama seperti RuleBasedParser, supaya transaksi tidak tercatat pukul 00:00.
     */
    private fun parseDate(raw: String, now: Long): Long {
        if (raw.isBlank()) return now
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val day = format.parse(raw) ?: return now
            val clock = Calendar.getInstance().apply { timeInMillis = now }
            val result = Calendar.getInstance().apply {
                timeInMillis = day.time
                set(Calendar.HOUR_OF_DAY, clock.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, clock.get(Calendar.MINUTE))
                set(Calendar.SECOND, clock.get(Calendar.SECOND))
                set(Calendar.MILLISECOND, clock.get(Calendar.MILLISECOND))
            }.timeInMillis
            if (result > now) now else result
        } catch (_: Exception) {
            now
        }
    }

    private fun stripCodeFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    private fun systemPrompt(now: Long, context: Context?): String {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val expenseList = CategoryCatalog.expense(context).joinToString(", ")
        val incomeList = CategoryCatalog.income(context).joinToString(", ")
        return """
            Anda adalah mesin ekstraksi transaksi keuangan pribadi berbahasa Indonesia.
            Kembalikan HANYA JSON valid, tanpa markdown dan tanpa penjelasan.

            Skema JSON:
            {
              "type": "EXPENSE" atau "INCOME",
              "amount": angka bulat rupiah (0 jika tidak jelas),
              "category": nama kategori,
              "description": deskripsi singkat,
              "date": "YYYY-MM-DD" atau "",
              "confidence": angka 0..1,
              "note": catatan singkat jika ada yang ambigu
            }

            Aturan:
            - Pahami bahasa sehari-hari: "20rb", "30 ribu", "1,5 juta", "gaji 4jt".
            - "tadi", "barusan", "hari ini" berarti hari ini. "kemarin" berarti kemarin.
            - Jangan menebak nominal jika tidak disebutkan. Isi amount 0 dan jelaskan di note.
            - Tanggal tidak boleh melewati hari ini.
            - Pilih kategori hanya dari daftar berikut.
            - Pengeluaran: $expenseList.
            - Pemasukan: $incomeList.
            - Tanggal hari ini: $today.
        """.trimIndent()
    }
}