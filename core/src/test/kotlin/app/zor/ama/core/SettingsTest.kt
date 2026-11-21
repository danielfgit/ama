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

    // GUIA.md section 10, improvements 17 and 25: the name of the player.

    @Test
    fun theNameIsEmptyByDefault() {
        assertEquals("", Settings().playerName)
    }

    @Test
    fun aFileFromVersion1_2HasNoName() {
        val settings = SettingsFormat.decode("""{"markPlaced": true, "sound": false, "animations": false, "showMovesLeft": true}""")
        assertEquals("", settings.playerName)
        assertEquals(false, settings.sound)
    }

    @Test
    fun theNameSurvivesWritingAndReading() {
        val settings = Settings(playerName = "Maica", showMinimum = true)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
        assertEquals("Ángel Ñandú", SettingsFormat.decode(SettingsFormat.encode(Settings(playerName = "Ángel Ñandú"))).playerName)
    }

    @Test
    fun aLongNameIsCutAndSpacesAroundItAreRemovedWhenTheFileIsRead() {
        val long = "A".repeat(Settings.NAME_MAX + 10)
        assertEquals("A".repeat(Settings.NAME_MAX), SettingsFormat.decode("""{"playerName": "$long"}""").playerName)
        assertEquals("Maica", SettingsFormat.decode("""{"playerName": "  Maica  "}""").playerName)
        // The other options of the file are kept.
        assertTrue(SettingsFormat.decode("""{"playerName": "$long", "markPlaced": true}""").markPlaced)
    }

    @Test
    fun cleanNameCutsAndTrims() {
        assertEquals("Maica", Settings.cleanName("  Maica "))
        assertEquals("A".repeat(Settings.NAME_MAX), Settings.cleanName("A".repeat(50)))
        assertEquals("", Settings.cleanName("   "))
        // A name never ends in the middle of a character made of two UTF-16 units.
        val cut = Settings.cleanName("😀".repeat(Settings.NAME_MAX))
        assertTrue(cut.length <= Settings.NAME_MAX)
        assertFalse(cut.last().isHighSurrogate(), "the last character was cut in two")
        assertEquals("😀".repeat(cut.length / 2), cut)
    }
}
