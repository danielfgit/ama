package app.zor.ama

import app.zor.ama.core.Difficulty
import app.zor.ama.core.LogLevel
import app.zor.ama.core.Settings
import app.zor.ama.core.SettingsFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: "Enviar registro" and the advanced screen (double tap on the title "Ajustes"). */
class AdvancedStateTest {
    private class LogFiles(var logResult: Boolean = true) : GameFiles {
        val logs = mutableListOf<String>()

        override fun send(text: String) = true
        override fun open() = Unit
        override fun shareText(text: String) = ShareResult.SHARED

        override fun sendLog(text: String): Boolean {
            logs += text
            return logResult
        }
    }

    private val log = MemoryAppLog { "T" }
    private val settingsStore = MemoryTextStore()
    private val files = LogFiles()

    private fun state(restored: Restored = Restored(), f: GameFiles = files) = AppState(
        MemoryGameLibrary(), MemoryTextStore(), settingsStore, MemoryTextStore(), f,
        CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, restored, log,
    )

    // ---- Navigation ----

    @Test
    fun theAdvancedScreenOpensFromTheSettingsAndGoesBackToThem() {
        val s = state()
        s.openSettings()
        s.openAdvanced()
        assertEquals(Screen.ADVANCED, s.screen)
        s.leaveAdvanced()
        assertEquals(Screen.SETTINGS, s.screen)
    }

    @Test
    fun leavingTheAdvancedScreenClosesTheViewOfTheLog() {
        log.error("save-game", null)
        val s = state()
        s.openAdvanced()
        s.viewLog()
        s.leaveAdvanced()
        assertNull(s.logView)
    }

    @Test
    fun theAdvancedScreenSurvivesTurningThePhone() {
        val s = state()
        s.openAdvanced()
        val saver = appStateSaver { state(restored = it) }
        val texts = androidx.compose.runtime.saveable.SaverScope { true }.run { with(saver) { save(s) } }!!
        assertEquals(Screen.ADVANCED, saver.restore(texts)!!.screen)
    }

    // ---- Send, view, clear ----

    @Test
    fun theLogIsSentAsAFile() {
        log.always("start", "app" to "2.1.7")
        val s = state()
        s.sendLog()
        assertEquals(listOf(log.read()), files.logs)
        assertNull(s.message)
    }

    @Test
    fun aLogThatCannotBeSentTellsThePlayer() {
        val s = state(f = LogFiles(logResult = false))
        s.sendLog()
        assertEquals("No se pudo enviar el registro", s.message)
    }

    @Test
    fun viewingTheLogGivesItsLast100Lines() {
        repeat(150) { log.error("save-game", null) }
        val s = state()
        s.viewLog()
        assertEquals(100, s.logView!!.size)
        assertEquals(log.tail(100), s.logView)
    }

    @Test
    fun anEmptyLogShowsAnEmptyView() {
        val s = state()
        s.viewLog()
        assertEquals(emptyList(), s.logView)
    }

    @Test
    fun hidingTheLogClosesTheView() {
        val s = state()
        s.viewLog()
        s.hideLog()
        assertNull(s.logView)
    }

    @Test
    fun clearingTheLogEmptiesItAndTheView() {
        log.error("save-game", null)
        val s = state()
        s.viewLog()
        assertEquals(1, s.logView!!.size)
        s.clearLog()
        assertEquals("", log.read())
        assertEquals(emptyList(), s.logView)
    }

    @Test
    fun clearingTheLogWithNoViewOpenOpensNone() {
        log.error("save-game", null)
        val s = state()
        s.clearLog()
        assertEquals("", log.read())
        assertNull(s.logView)
    }

    // ---- Reset ----

    @Test
    fun resetGivesTheDefaultsAndKeepsTheName() {
        settingsStore.save(SettingsFormat.encode(Settings(playerName = "Maica", sound = false, difficulty = Difficulty.HARD, logLevel = LogLevel.DEBUG, logSizeKb = 1000)))
        val s = state()
        assertEquals(LogLevel.DEBUG, s.settings.logLevel)
        s.resetSettings()
        assertEquals(Settings(playerName = "Maica"), s.settings)
        assertEquals(Settings(playerName = "Maica"), SettingsFormat.decode(settingsStore.text!!))
        // The log goes back to its default level too.
        log.info("medal")
        assertFalse("medal" in log.read())
    }

    @Test
    fun resetNeverTouchesTheLog() {
        log.error("save-game", null)
        val s = state()
        s.resetSettings()
        assertTrue("save-game" in log.read())
    }

    // ---- Texts ----

    @Test
    fun theLevelsAndTheSizesHaveTheirOwnTexts() {
        assertEquals(listOf("DEBUG", "INFO", "ERROR"), LogLevel.entries.map(::logLevelText))
        assertEquals(listOf("100 KB", "200 KB", "500 KB", "1000 KB"), Settings.LOG_SIZES.map(::logSizeText))
    }
}
