package app.zor.ama

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 8: where the saved game lives on desktop. */
class PlatformTest {
    private fun dir(os: String, appData: String? = null, xdg: String? = null) =
        desktopSaveDir(os, appData, xdg, home = "/home/ana")

    @Test
    fun windowsUsesAppData() {
        assertEquals(File("C:/Users/ana/AppData", "AMA"), dir("Windows 11", appData = "C:/Users/ana/AppData"))
    }

    @Test
    fun macUsesApplicationSupport() {
        assertEquals(File("/home/ana/Library/Application Support", "AMA"), dir("Mac OS X"))
        // XDG_DATA_HOME does not apply on a Mac.
        assertEquals(File("/home/ana/Library/Application Support", "AMA"), dir("Mac OS X", xdg = "/data"))
    }

    @Test
    fun linuxUsesXdgDataHome() {
        assertEquals(File("/data", "ama"), dir("Linux", xdg = "/data"))
    }

    @Test
    fun linuxWithoutXdgDataHomeUsesTheHomeFolder() {
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux"))
    }

    @Test
    fun anEmptyXdgDataHomeCountsAsMissing() {
        // The XDG specification: an empty value is the same as no value. File("", "ama") would be "/ama".
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux", xdg = ""))
        assertEquals(File("/home/ana/.local/share", "ama"), dir("Linux", xdg = "  "))
    }

    // GUIA.md section 10, improvement 16: the daily challenge uses the date of the device.

    @Test
    fun todayIsTheDateOfTheDevice() {
        val now = java.time.LocalDate.now()
        val date = today()
        // The two calls can straddle midnight: accept the day before and the day after.
        val seed = app.zor.ama.core.DailyChallenge.seed(date)
        val expected = (-1L..1L).map { now.plusDays(it) }.map { it.year * 10000L + it.monthValue * 100 + it.dayOfMonth }
        assertTrue(seed in expected, "today() gave $date")
    }

    // The date and time the players read (`20-11-2026 14:23`) does not depend on the language of the device.

    @Test
    fun theDateTimeHasTwoDigitsEverywhereAndFourForTheYear() {
        assertEquals("05-03-2026 09:07", dateTimeText(5, 3, 2026, 9, 7))
        assertEquals("20-11-2026 14:23", dateTimeText(20, 11, 2026, 14, 23))
    }

    @Test
    fun theDateTimeUsesLatinDigitsInAnyLocale() {
        val saved = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG-u-nu-arab"))
            val text = formatDateTime(1_795_181_477_119L)
            assertTrue(Regex("\\d\\d-\\d\\d-\\d{4} \\d\\d:\\d\\d").matches(text) && text.all { it.code < 128 }, text)
        } finally {
            java.util.Locale.setDefault(saved)
        }
    }
}
