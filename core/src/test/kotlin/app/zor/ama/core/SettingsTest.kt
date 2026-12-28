package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
    fun `GUIA 10-29 the settings ask for 5 pieces by default`() {
        assertEquals(5, Settings().pieceCount)
        assertEquals(5, SettingsFormat.decode("""{"markPlaced": true}""").pieceCount)
        assertEquals(6, SettingsFormat.decode(SettingsFormat.encode(Settings(pieceCount = 6))).pieceCount)
        // A wrong number in the file takes a valid one.
        assertEquals(6, SettingsFormat.decode("""{"pieceCount": 12}""").pieceCount)
        assertEquals(6, Settings(pieceCount = 6).newGameConfig().pieceCount)
        assertEquals(5, Settings().newGameConfig().pieceCount)
    }

    @Test
    fun `GUIA 10-29 on 4x4 the level fixes the challenges even when custom`() {
        assertEquals(3, Settings().boardSize)
        assertEquals(3, SettingsFormat.decode("""{"markPlaced": true}""").boardSize)
        assertEquals(3, SettingsFormat.decode("""{"boardSize": 9}""").boardSize)
        assertEquals(4, SettingsFormat.decode(SettingsFormat.encode(Settings(boardSize = 4))).boardSize)
        val custom = Settings(boardSize = 4, custom = true, challengeCount = 2, timeLimitOn = true, timeLimit = TimeLimit.HARD)
        assertEquals(7, custom.newGameConfig().ranges.size)
        assertEquals(TimeLimit.HARD, custom.newGameTimeLimit())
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
        assertEquals("ÁngelÑandú", SettingsFormat.decode(SettingsFormat.encode(Settings(playerName = "ÁngelÑandú"))).playerName)
    }

    @Test
    fun aLongNameIsCutAndSpacesAroundItAreRemovedWhenTheFileIsRead() {
        val long = "A".repeat(Settings.NAME_MAX + 10)
        assertEquals("A".repeat(Settings.NAME_MAX), SettingsFormat.decode("""{"playerName": "$long"}""").playerName)
        assertEquals("Maica", SettingsFormat.decode("""{"playerName": "  Maica  "}""").playerName)
        // A name saved with the old rule (20 characters, symbols) is cleaned when read (GUIA.md section 10, improvement 25).
        assertEquals("María2", SettingsFormat.decode("""{"playerName": "maría <2>!"}""").playerName)
        // The other options of the file are kept.
        assertTrue(SettingsFormat.decode("""{"playerName": "$long", "markPlaced": true}""").markPlaced)
    }

    @Test
    fun `GUIA 10-25 a name has 10 letters or digits at most`() {
        assertEquals(10, Settings.NAME_MAX)
        assertEquals("Maica", Settings.cleanName("  Maica "))
        assertEquals("A".repeat(10), Settings.cleanName("A".repeat(50)))
        assertEquals("", Settings.cleanName("   "))
        assertEquals("Abc12", Settings.cleanName("Abc12"))
    }

    @Test
    fun `GUIA 10-25 a name drops symbols, spaces and other characters`() {
        assertEquals("Ab1", Settings.cleanName("A b-1!@#<>\"'/\\;\n"))
        assertEquals("", Settings.cleanName("<script>".filter { it == '<' || it == '>' }))
        assertEquals("Script", Settings.cleanName("<script>"))
        assertEquals("", Settings.cleanName("😀😀"), "emoji are not letters")
        assertEquals("", Settings.cleanName("日本語"), "other alphabets are not allowed")
    }

    @Test
    fun `GUIA 10-25 a name keeps the accented vowels, enye and u with diaeresis`() {
        assertEquals("ÁéÍóÚñÑüÜ", Settings.cleanName("áéÍóÚñÑüÜ"))
        assertEquals("Ñandú", Settings.cleanName("ñandú"))
        assertEquals("Pingüino", Settings.cleanName("pingüino"))
        assertEquals("", Settings.cleanName("àèç"), "only the letters of the rule")
    }

    @Test
    fun `GUIA 10-25 the text field keeps the allowed characters and does not change the case`() {
        assertEquals("maica2", Settings.filterName("ma ica-2"))
        assertEquals("a".repeat(10), Settings.filterName("a".repeat(30)))
    }

    @Test
    fun `GUIA 10-25 a name in decomposed Unicode keeps its accents`() {
        assertEquals("Ángel", Settings.cleanName("A\u0301ngel"))
        assertEquals("Ñandú", Settings.cleanName("n\u0303andu\u0301"))
        assertEquals("Pingüino", Settings.cleanName("pingu\u0308ino"))
        assertEquals("Ángel", Settings.filterName("Á".replace("Á", "A\u0301") + "ngel"))
        assertEquals("", Settings.cleanName("\u0301"), "a lone mark is not a letter")
        assertEquals("A", Settings.cleanName("A\u0300"), "a mark outside the rule is dropped")
    }

    @Test
    fun `GUIA 10-25 nameChars keeps every allowed character without cutting`() {
        assertEquals("a".repeat(30), Settings.nameChars("a".repeat(30)))
        assertEquals("maica2", Settings.nameChars("ma ica-2"))
    }

    @Test
    fun `GUIA 10-25 the first letter is a capital and the others stay as they are`() {
        assertEquals("Maica", Settings.cleanName("maica"))
        assertEquals("MaiCa", Settings.cleanName("maiCa"))
        assertEquals("Ángel", Settings.cleanName("ángel"))
        assertEquals("1abc", Settings.cleanName("1abc"), "a digit has no capital")
    }

    // GUIA.md section 10, improvements 2 and 20: number of challenges, time limit, vibration and high contrast.

    @Test
    fun theNewOptionsHaveTheirDefaults() {
        val settings = Settings()
        assertEquals(7, settings.challengeCount)
        assertFalse(settings.timeLimitOn)
        assertEquals(TimeLimit.NORMAL, settings.timeLimit)
        assertNull(settings.newGameTimeLimit())
        assertTrue(settings.vibration, "vibration gives no information, so it starts on")
        assertFalse(settings.highContrast)
    }

    @Test
    fun theTimeLimitOfNewGamesIsTheChosenLevelOnlyWhenItIsOn() {
        assertEquals(TimeLimit.HARD, Settings(custom = true, timeLimitOn = true, timeLimit = TimeLimit.HARD).newGameTimeLimit())
        assertNull(Settings(custom = true, timeLimitOn = false, timeLimit = TimeLimit.HARD).newGameTimeLimit())
    }

    @Test
    fun aFileFromVersion1_4KeepsTheNewOptionsAtTheirDefaults() {
        val settings = SettingsFormat.decode("""{"markPlaced": true, "sound": false, "playerName": "Maica"}""")
        assertEquals(Settings(markPlaced = true, sound = false, playerName = "Maica"), settings)
    }

    @Test
    fun theNewOptionsSurviveWritingAndReading() {
        val settings = Settings(challengeCount = 12, timeLimitOn = true, timeLimit = TimeLimit.RELAXED, vibration = false, highContrast = true)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
    }

    @Test
    fun theNumberOfChallengesStaysBetween1And20WhenTheFileIsRead() {
        assertEquals(20, SettingsFormat.decode("""{"challengeCount": 50}""").challengeCount)
        assertEquals(1, SettingsFormat.decode("""{"challengeCount": 0}""").challengeCount)
        assertEquals(1, SettingsFormat.decode("""{"challengeCount": -3}""").challengeCount)
        assertEquals(7, SettingsFormat.decode("""{"challengeCount": 7}""").challengeCount)
        assertEquals(GeneratorConfig.MAX_RANGES, Settings.MAX_CHALLENGES)
    }

    @Test
    fun aTimeLevelThatThisVersionDoesNotKnowTakesTheDefaultAndKeepsTheOtherOptions() {
        val settings = SettingsFormat.decode("""{"timeLimit": "EXTREME", "timeLimitOn": true, "markPlaced": true}""")
        assertEquals(TimeLimit.NORMAL, settings.timeLimit)
        assertTrue(settings.timeLimitOn && settings.markPlaced)
    }

    // GUIA.md section 10, improvement 28: difficulty.

    @Test
    fun theDifficultyIsEasyAndNotCustomByDefault() {
        val settings = Settings()
        assertEquals(Difficulty.EASY, settings.difficulty)
        assertFalse(settings.custom)
        assertEquals(GeneratorConfig.DEFAULT, settings.newGameConfig())
        assertNull(settings.newGameTimeLimit())
    }

    @Test
    fun aLevelIsAPackageOfChallengesAndTime() {
        for (level in Difficulty.entries) {
            // The options by hand do not count while Personalizado is off.
            val settings = Settings(difficulty = level, challengeCount = 3, timeLimitOn = true, timeLimit = TimeLimit.HARD)
            assertEquals(level.packChallenges, settings.newGameConfig().ranges.size)
            assertEquals(level, Difficulty.of(settings.newGameConfig().ranges))
            assertEquals(level.packTime, settings.newGameTimeLimit())
        }
    }

    @Test
    fun personalizadoUsesTheOptionsByHandWithTheRangesOfTheLevel() {
        val settings = Settings(difficulty = Difficulty.NORMAL, custom = true, challengeCount = 4, timeLimitOn = true, timeLimit = TimeLimit.HARD)
        assertEquals(GeneratorConfig.forLevel(Difficulty.NORMAL, 4), settings.newGameConfig())
        assertEquals(TimeLimit.HARD, settings.newGameTimeLimit())
        assertNull(settings.copy(timeLimitOn = false).newGameTimeLimit())
    }

    @Test
    fun personalizadoNeverPassesTheChallengeCapOfTheLevel() {
        assertEquals(12, Settings(difficulty = Difficulty.HARD, custom = true, challengeCount = 20).newGameConfig().ranges.size)
        assertEquals(10, Settings(difficulty = Difficulty.EXPERT, custom = true, challengeCount = 15).newGameConfig().ranges.size)
        assertEquals(20, Settings(difficulty = Difficulty.EASY, custom = true, challengeCount = 20).newGameConfig().ranges.size)
    }

    @Test
    fun aFileFrom1_6WithOtherChallengesOrTimeBecomesPersonalizadoInEasy() {
        val moreChallenges = SettingsFormat.decode("""{"challengeCount": 10}""")
        assertEquals(Difficulty.EASY, moreChallenges.difficulty)
        assertTrue(moreChallenges.custom)
        assertEquals(10, moreChallenges.newGameConfig().ranges.size)
        val withTime = SettingsFormat.decode("""{"timeLimitOn": true, "timeLimit": "HARD"}""")
        assertTrue(withTime.custom)
        assertEquals(TimeLimit.HARD, withTime.newGameTimeLimit())
        // Nothing changed in the file: the game stays as it was.
        assertFalse(SettingsFormat.decode("""{"challengeCount": 7}""").custom)
        assertFalse(SettingsFormat.decode("""{}""").custom)
    }

    @Test
    fun aFileWithADifficultyIsNotMigrated() {
        val settings = SettingsFormat.decode("""{"difficulty": "HARD", "challengeCount": 4, "timeLimitOn": true}""")
        assertEquals(Difficulty.HARD, settings.difficulty)
        assertFalse(settings.custom)
    }

    @Test
    fun aDifficultyThisVersionDoesNotKnowTakesTheDefault() {
        assertEquals(Difficulty.EASY, SettingsFormat.decode("""{"difficulty": "IMPOSSIBLE", "custom": true}""").difficulty)
    }

    @Test
    fun theDifficultySurvivesWritingAndReading() {
        val settings = Settings(difficulty = Difficulty.EXPERT, custom = true, challengeCount = 6)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
    }

    // GUIA.md section 10, improvement 7: pawns.

    @Test
    fun pawnsAreOffByDefaultAndNewGamesHaveNone() {
        assertFalse(Settings().pawns)
        assertEquals(GeneratorConfig.V1_PIECE_TYPES, Settings().newGameConfig().pieceTypes)
        assertEquals(22, Settings().newGameConfig().pieceSets.size)
    }

    @Test
    fun theOptionPawnsLetsNewGamesDrawThem() {
        for (level in Difficulty.entries) {
            val config = Settings(difficulty = level, pawns = true).newGameConfig()
            assertEquals(GeneratorConfig.WITH_PAWNS, config.pieceTypes)
            assertEquals(level, Difficulty.of(config.ranges))
            assertEquals(if (level.excludedSets.isEmpty()) 70 else 68, config.pieceSets.size)
        }
    }

    @Test
    fun aFileFromBeforePawnsKeepsThemOffAndTheOptionSurvives() {
        assertFalse(SettingsFormat.decode("""{"difficulty": "HARD"}""").pawns)
        val settings = Settings(pawns = true)
        assertEquals(settings, SettingsFormat.decode(SettingsFormat.encode(settings)))
    }

    @Test
    fun theTimeLimitOfNewGamesIsThatOfTheLevelUnlessCustom() {
        assertNull(Settings(difficulty = Difficulty.EASY, timeLimitOn = true).newGameTimeLimit())
        assertEquals(TimeLimit.RELAXED, Settings(difficulty = Difficulty.NORMAL, timeLimitOn = false).newGameTimeLimit())
        assertEquals(TimeLimit.NORMAL, Settings(difficulty = Difficulty.HARD, timeLimitOn = false).newGameTimeLimit())
        assertEquals(TimeLimit.HARD, Settings(difficulty = Difficulty.EXPERT).newGameTimeLimit())
        assertEquals(
            TimeLimit.HARD,
            Settings(difficulty = Difficulty.HARD, custom = true, timeLimitOn = true, timeLimit = TimeLimit.HARD).newGameTimeLimit(),
        )
        assertNull(Settings(difficulty = Difficulty.HARD, custom = true, timeLimitOn = false).newGameTimeLimit())
    }
}
