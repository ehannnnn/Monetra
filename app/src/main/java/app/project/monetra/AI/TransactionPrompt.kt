package app.project.monetra.ai

import app.project.monetra.data.CategoryCatalog
import app.project.monetra.data.TransactionEntity
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Prompt dan pembaca hasil yang dipakai bersama oleh semua penyedia AI,
 * supaya Gemini dan Groq diminta format yang sama dan dibaca dengan cara yang sama.
 */
object TransactionPrompt {

    fun user(text: String): String = "Kalimat pengguna: \"$text\""

    fun system(now: Long): String {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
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
            - Pengeluaran: ${CategoryCatalog.expense.joinToString(", ")}.
            - Pemasukan: ${CategoryCatalog.income.joinToString(", ")}.
            - Tanggal hari ini: $today.
        """.trimIndent()
    }

    fun parseDraft(json: JSONObject, now: Long): TransactionDraft {
        val type = when (json.optString("type").uppercase(Locale.US)) {
            TransactionEntity.TYPE_INCOME -> TransactionEntity.TYPE_INCOME
            else -> TransactionEntity.TYPE_EXPENSE
        }

        val amount = json.optLong("amount", 0L).takeIf { it > 0L }
        val allowedCategories = CategoryCatalog.forType(type)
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
     * AI hanya mengembalikan tanggal (YYYY-MM-DD). Jam diambil dari "sekarang",
     * sama seperti RuleBasedParser, supaya transaksi tidak tercatat pukul 00:00.
     */
    internal fun parseDate(raw: String, now: Long): Long {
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

    /** Membuang pagar markdown dan teks di sekitar objek JSON, bila ada. */
    internal fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start in 0 until end) trimmed.substring(start, end + 1) else trimmed
    }
}