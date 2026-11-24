package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 25: the level and the size of the error log, and "Restablecer ajustes". */
class LogSettingsTest {
    @Test
    fun theLogStartsAtErrorLevelWith200Kb() {
        val settings = Settings()
        assertEquals(LogLevel.ERROR, settings.logLevel)
        assertEquals(200, settings.logSizeKb)
        assertEquals(listOf(100, 200, 500, 1000), Settings.LOG_SIZES)
    }

    @Test
    fun theLevelsGoFromTheMostToTheLeastVerbose() {
        // A level lets through the events of its own and of the ones after it: DEBUG shows everything.
        assertEquals(listOf(LogLevel.DEBUG, LogLevel.INFO, LogLevel.ERROR), LogLevel.entries)
        assertEquals(true, LogLevel.ERROR.allows(LogLevel.ERROR))
        assertEquals(false, LogLevel.ERROR.allows(LogLevel.INFO))
        assertEquals(false, LogLevel.INFO.allows(LogLevel.DEBUG))
        assertEquals(true, LogLevel.INFO.allows(LogLevel.ERROR))
        assertEquals(true, LogLevel.DEBUG.allows(LogLevel.INFO))
    }

    @Test
    fun theLogOptionsSurviveWritingAndReading() {
        val settings = Settings(logLevel = LogLevel.DEBUG, logSizeKb = 1000)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
    }

    @Test
    fun aFileWithoutTheLogOptionsGivesTheDefaults() {
        val settings = SettingsFormat.decode("""{"sound": false}""")
        assertEquals(LogLevel.ERROR, settings.logLevel)
        assertEquals(200, settings.logSizeKb)
    }

    @Test
    fun anUnknownLevelGivesTheDefault() {
        assertEquals(LogLevel.ERROR, SettingsFormat.decode("""{"logLevel": "TRACE"}""").logLevel)
    }

    @Test
    fun aSizeThatIsNotInTheListGivesTheDefault() {
        for (bad in listOf(0, -5, 150, 999999)) {
            assertEquals(200, SettingsFormat.decode("""{"logSizeKb": $bad}""").logSizeKb, "size $bad")
        }
        assertEquals(500, SettingsFormat.decode("""{"logSizeKb": 500}""").logSizeKb)
    }

    @Test
    fun resetKeepsTheNameAndGivesTheRestTheirDefaults() {
        val changed = Settings(
            playerName = "Maica", sound = false, lightMode = true, difficulty = Difficulty.EXPERT,
            custom = true, challengeCount = 3, pawns = true, logLevel = LogLevel.DEBUG, logSizeKb = 500,
        )
        assertEquals(Settings(playerName = "Maica"), changed.resetKeepingName())
    }
}
