package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: the player options, in a file apart from the games. */
class SettingsTest {
    @Test
    fun theOptionsThatGiveInformationAreOffByDefault() {
        // Improvements 1 and 15: off by default. Improvement 13: the app is dark by default.
        val settings = Settings()
        assertFalse(settings.markPlaced)
        assertFalse(settings.showMinimum)
        assertFalse(settings.lightMode)
        // Improvement 19: gives information, so off by default.
        assertFalse(settings.showMovesLeft)
    }

    @Test
    fun soundAndAnimationsAreOnByDefault() {
        // Improvement 9: both on by default.
        val settings = Settings()
        assertTrue(settings.sound)
        assertTrue(settings.animations)
    }

    @Test
    fun aFileFromVersion1_1KeepsTheNewOptionsAtTheirDefaults() {
        val settings = SettingsFormat.decode("""{"markPlaced": true, "showMinimum": true, "lightMode": true}""")
        assertEquals(Settings(markPlaced = true, showMinimum = true, lightMode = true), settings)
        assertTrue(settings.sound && settings.animations)
        assertFalse(settings.showMovesLeft)
    }

    @Test
    fun theOptionsSurviveWritingAndReading() {
        val settings = Settings(markPlaced = true, showMinimum = false, lightMode = true, sound = false, animations = false, showMovesLeft = true)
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
        assertEquals(Settings(showMinimum = true), SettingsFormat.decode("""{"showMinimum": true, "volume": 3}"""))
    }

    @Test
    fun aBrokenFileGivesTheDefaults() {
        assertEquals(Settings(), SettingsFormat.decode("not json"))
        assertEquals(Settings(), SettingsFormat.decode(""))
        assertEquals(Settings(), SettingsFormat.decode("""{"markPlaced": "maybe"}"""))
    }
}
