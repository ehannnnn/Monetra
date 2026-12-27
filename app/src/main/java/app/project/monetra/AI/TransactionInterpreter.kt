package app.project.monetra.ai

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import app.project.monetra.data.FormatUtils
import java.util.concurrent.Executors

/**
 * Urutan kerja satu kalimat:
 *  1. RuleBasedParser membuat draft cadangan (instan).
 *  2. Klien AI dicoba satu per satu sesuai urutan daftar; yang pertama berhasil dipakai.
 *  3. Bila semua gagal, draft dari RuleBasedParser yang dipakai.
 */
class TransactionInterpreter(
    private val clients: List<AiClient>,
    private val isAiEnabled: () -> Boolean = { true }
) {
    // Agar pemanggil lama yang memakai satu klien tetap bisa dikompilasi.
    constructor(client: AiClient, isAiEnabled: () -> Boolean = { true }) :
            this(listOf(client), isAiEnabled)

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun isAiConfigured(): Boolean = isAiEnabled() && clients.any { it.isConfigured() }

    fun interpret(text: String, onResult: (TransactionDraft) -> Unit) {
        executor.execute {
            val ruleDraft = RuleBasedParser.parse(text)
            val aiDraft = if (isAiConfigured()) askAi(text) else null

            val result = if (aiDraft != null) reconcile(aiDraft, ruleDraft) else ruleDraft
            mainHandler.post { onResult(result) }
        }
    }

    /**
     * Total waktu dibatasi TOTAL_BUDGET_MS. Klien yang masih punya penerus
     * dibatasi agar menyisakan RESERVE_PER_CLIENT_MS untuk tiap penerusnya.
     */
    private fun askAi(text: String): TransactionDraft? {
        val now = System.currentTimeMillis()
        val deadline = SystemClock.elapsedRealtime() + TOTAL_BUDGET_MS
        val active = clients.filter { it.isConfigured() }

        active.forEachIndexed { index, client ->
            val successors = active.size - 1 - index
            val budget = deadline - SystemClock.elapsedRealtime() - successors * RESERVE_PER_CLIENT_MS
            if (budget < MIN_BUDGET_MS) return@forEachIndexed

            client.interpret(text, now, budget)?.let { return it }
        }
        return null
    }

    private fun reconcile(aiDraft: TransactionDraft, ruleDraft: TransactionDraft): TransactionDraft {
        var needsReview = aiDraft.needsReview
        var note = aiDraft.note

        if (aiDraft.amount != null && ruleDraft.amount != null && aiDraft.amount != ruleDraft.amount) {
            needsReview = true
            note = "Periksa nominal: AI membaca ${FormatUtils.rupiah(aiDraft.amount)}, " +
                    "parser membaca ${FormatUtils.rupiah(ruleDraft.amount)}."
        }

        if (aiDraft.amount == null) {
            needsReview = true
            note = note ?: "Nominal belum jelas. Periksa sebelum menyimpan."
        }

        return aiDraft.copy(needsReview = needsReview, note = note)
    }

    private companion object {
        const val TOTAL_BUDGET_MS = 30_000L
        const val RESERVE_PER_CLIENT_MS = 8_000L
        const val MIN_BUDGET_MS = 2_000L
    }
}