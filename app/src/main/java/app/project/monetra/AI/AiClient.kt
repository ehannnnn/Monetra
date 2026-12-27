package app.project.monetra.ai

/**
 * Satu penyedia AI (Gemini, Groq, dst.). TransactionInterpreter mencoba
 * klien satu per satu sesuai urutan daftar.
 */
interface AiClient {
    /** Nama untuk log. */
    val label: String

    fun isConfigured(): Boolean

    /**
     * @param budgetMs batas waktu total yang boleh dipakai klien ini.
     * @return draft transaksi, atau null bila gagal (pemanggil lanjut ke klien berikutnya).
     */
    fun interpret(text: String, now: Long, budgetMs: Long): TransactionDraft?
}