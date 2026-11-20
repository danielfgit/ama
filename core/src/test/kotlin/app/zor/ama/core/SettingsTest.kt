package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** GUIA.md section 10, improvement 25: the player options, in a file apart from the games. */
class SettingsTest {
    @Test
    fun theOptionsThatGiveInformationAreOffByDefault() {
        // Improvements 1 and 15: off by default. Improvement 13: the app is dark by default.
        val settings = Settings()
        assertFalse(settings.markPlaced)
        assertFalse(settings.showMinimum)
        assertFalse(settings.lightMode)
    }

    @Test
    fun theOptionsSurviveWritingAndReading() {
        val settings = Settings(markPlaced = true, showMinimum = false, lightMode = true)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
    }

    @Test
    fun aMissingOptionTakesItsDefault() {
        // A file written before an option existed.
        assertEquals(Settings(markPlaced = true), SettingsFormat.decode("""{"markPlaced": true}"""))
    }

    @Test
    fun anUnknownOptionIsIgnored() {
        // A file written by a newer version of the app.
        assertEquals(Settings(showMinimum = true), SettingsFormat.decode("""{"showMinimum": true, "sound": false}"""))
    }

    @Test
    fun aBrokenFileGivesTheDefaults() {
        assertEquals(Settings(), SettingsFormat.decode("not json"))
        assertEquals(Settings(), SettingsFormat.decode(""))
        assertEquals(Settings(), SettingsFormat.decode("""{"markPlaced": "maybe"}"""))
    }
}
