package app.project.monetra.ai

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Menguji bagian murni dari TransactionPrompt: tanggal dari AI dan pembersihan JSON.
 * Berjalan di JVM biasa (tanpa HP/emulator) dan tidak memanggil internet.
 */
class TransactionPromptTest {

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis

    // "Sekarang" di tes tanggal: 22 Desember 2026, pukul 19:30:15.
    private val now = at(2026, 12, 22, 19, 30, 15)

    @Test
    fun tanggalHariIniMemakaiJamSekarang() {
        // Sebelum perbaikan hasilnya 22 Des 00:00.
        assertEquals(now, TransactionPrompt.parseDate("2026-12-22", now))
    }

    @Test
    fun tanggalKemarinMemakaiJamSekarang() {
        assertEquals(at(2026, 12, 21, 19, 30, 15), TransactionPrompt.parseDate("2026-12-21", now))
    }

    @Test
    fun tanggalLewatBulanTetapMemakaiJamSekarang() {
        assertEquals(at(2026, 11, 30, 19, 30, 15), TransactionPrompt.parseDate("2026-11-30", now))
    }

    @Test
    fun tanggalDiMasaDepanDibatasiKeSekarang() {
        assertEquals(now, TransactionPrompt.parseDate("2026-12-25", now))
    }

    @Test
    fun tanggalKosongMemakaiSekarang() {
        assertEquals(now, TransactionPrompt.parseDate("", now))
    }

    @Test
    fun tanggalTidakValidMemakaiSekarang() {
        assertEquals(now, TransactionPrompt.parseDate("2026-13-45", now))
    }

    @Test
    fun jsonBersihTidakBerubah() {
        assertEquals("{\"a\":1}", TransactionPrompt.extractJsonObject("{\"a\":1}"))
    }

    @Test
    fun pagarMarkdownDibuang() {
        assertEquals(
            "{\"a\":1}",
            TransactionPrompt.extractJsonObject("```json\n{\"a\":1}\n```")
        )
    }

    @Test
    fun teksDiLuarObjekJsonDibuang() {
        assertEquals(
            "{\"a\":1}",
            TransactionPrompt.extractJsonObject("Berikut hasilnya: {\"a\":1} semoga membantu.")
        )
    }

    @Test
    fun tanpaKurungDikembalikanApaAdanya() {
        assertEquals("bukan json", TransactionPrompt.extractJsonObject("  bukan json  "))
    }
}