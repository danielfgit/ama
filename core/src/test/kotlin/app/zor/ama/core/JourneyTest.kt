package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 32: the journey with prizes. */
class JourneyTest {
    private var next = 0

    private fun record(stars: Int, lost: Boolean = false, forMedals: Boolean = true, repeated: Boolean? = null, levelPack: Boolean? = null) =
        StatsRecord(
            gameId = "g${next++}", seed = next.toLong(), challenges = 7, totalMoves = 36, totalMinMoves = 36, hints = 0, stars = stars,
            threeStarChallenges = 0, finishedAtMillis = next.toLong(), lost = lost, forMedals = forMedals, repeated = repeated, levelPack = levelPack,
        )

    private fun journey(stars: Int) = Journey(stars)

    @Test
    fun `GUIA 10-32 only the stars of games that count for medals count`() {
        val stats = Statistics(
            listOf(
                record(21), record(10), record(9, lost = true), record(8, forMedals = false), record(7, repeated = true),
                record(6, levelPack = false),
            ),
        )
        assertEquals(31, stats.journey.stars)
        assertEquals(0, Statistics().journey.stars)
    }

    private val allOn = Settings(boardSize = 4, pieceCount = 6, holes = 2, pawns = true, blind = true)

    @Test
    fun `GUIA 10-32 one ladder of prizes, themes and variants`() {
        assertEquals(
            listOf(
                "Azul" to 0, "Madera" to 15, "6 piezas" to 30, "Tablero 4x4" to 50, "Agujeros" to 75, "Mármol" to 100,
                "Peones" to 130, "A ciegas" to 170, "Acero y bronce" to 220, "Nácar y ébano" to 280,
            ),
            Prize.LADDER.map { it.title to it.stars },
        )
    }

    @Test
    fun `GUIA 10-32 each prize opens with its stars`() {
        for (prize in Prize.LADDER.filter { it.stars > 0 }) {
            assertFalse(journey(prize.stars - 1).isOpen(prize), prize.title)
            assertTrue(journey(prize.stars).isOpen(prize), prize.title)
            assertEquals(1, journey(prize.stars - 1).missing(prize), prize.title)
            assertEquals(0, journey(prize.stars + 5).missing(prize), prize.title)
        }
    }

    @Test
    fun `GUIA 10-32 a game says which prizes its stars earned`() {
        val stats = Statistics(listOf(record(30), record(19), record(10), record(80, repeated = true), record(21), record(80), record(80)))
        // The stars that count after each game: 30, 49, 59, 59 (repeated), 80, 160, 240.
        val earned = stats.records.map { stats.prizesEarnedBy(it.gameId) }
        assertEquals(
            listOf(
                listOf(BoardTheme.WOOD, Variant.SIX_PIECES), emptyList(), listOf(Variant.LARGE_BOARD), emptyList(), listOf(Variant.HOLES),
                listOf(BoardTheme.MARBLE, Variant.PAWNS), listOf(Variant.BLIND, BoardTheme.STEEL_BRONZE),
            ),
            earned,
        )
        assertEquals(emptyList(), stats.prizesEarnedBy("unknown"))
        // A prize open from the start is never new.
        val first = Statistics(listOf(record(3)))
        assertEquals(emptyList(), first.prizesEarnedBy(first.records.single().gameId))
    }

    @Test
    fun `GUIA 10-32 a locked variant takes its default in a new game`() {
        val none = allOn.allowedBy(journey(0))
        assertEquals(Settings(), none)
        assertEquals(GeneratorConfig.DEFAULT, none.newGameConfig())
        assertEquals(allOn.copy(boardSize = 3, holes = 0, pawns = false, blind = false), allOn.allowedBy(journey(30)))
        assertEquals(allOn.copy(holes = 0, pawns = false, blind = false), allOn.allowedBy(journey(50)))
        assertEquals(allOn.copy(pawns = false, blind = false), allOn.allowedBy(journey(75)))
        assertEquals(allOn.copy(blind = false), allOn.allowedBy(journey(130)))
        assertEquals(allOn, allOn.allowedBy(journey(170)))
    }

    @Test
    fun `GUIA 10-32 the saved settings keep a locked variant at its default`() {
        assertEquals(Settings(), allOn.savedFor(journey(0)))
        assertEquals(allOn.copy(holes = 0, pawns = false, blind = false), allOn.savedFor(journey(50)))
        // With "Abrir todo" on, the settings keep what the author chose.
        val author = allOn.copy(unlockAll = true)
        assertEquals(author, author.savedFor(journey(0)))
    }

    @Test
    fun `GUIA 10-32 no prize turns itself on`() {
        // The author turns on "Abrir todo", chooses 4x4 and blind, and turns "Abrir todo" off again.
        val saved = allOn.copy(unlockAll = true).copy(unlockAll = false).savedFor(journey(0))
        // Later the player earns every prize: a new game still uses the defaults until the player changes them.
        assertEquals(Settings(), saved.allowedBy(journey(170)))
        assertEquals(GeneratorConfig.DEFAULT, saved.allowedBy(journey(170)).newGameConfig())
    }

    @Test
    fun `GUIA 10-32 a locked theme is saved as Azul and never turns itself on`() {
        val chosen = Settings(boardTheme = BoardTheme.NACRE_EBONY)
        // 15 stars open Madera only: the saved theme goes back to Azul, and a new game uses it too.
        assertEquals(BoardTheme.BLUE, chosen.savedFor(journey(15)).boardTheme)
        assertEquals(BoardTheme.WOOD, Settings(boardTheme = BoardTheme.WOOD).savedFor(journey(15)).boardTheme)
        assertEquals(BoardTheme.BLUE, chosen.allowedBy(journey(279)).boardTheme)
        assertEquals(BoardTheme.NACRE_EBONY, chosen.savedFor(journey(280)).boardTheme)
        // The author turns on "Abrir todo", chooses the theme, and turns "Abrir todo" off again.
        val author = chosen.copy(unlockAll = true)
        assertEquals(BoardTheme.NACRE_EBONY, author.savedFor(journey(0)).boardTheme)
        val saved = author.copy(unlockAll = false).savedFor(journey(0))
        assertEquals(BoardTheme.BLUE, saved.boardTheme)
        // Later the player earns every prize: the theme is still Azul until the player chooses it.
        assertEquals(BoardTheme.BLUE, saved.allowedBy(journey(280)).boardTheme)
        assertEquals(BoardTheme.BLUE, journey(280).themeFor(saved.boardTheme))
    }

    @Test
    fun `GUIA 10-32 helps, look, difficulty and Personalizado are never locked`() {
        val settings = Settings(
            markPlaced = true, showMinimum = true, showMovesLeft = true, softHint = true, lightMode = true, highContrast = true,
            difficulty = Difficulty.EXPERT, custom = true, challengeCount = 5, timeLimitOn = true,
        )
        assertEquals(settings, settings.allowedBy(journey(0)))
    }

    @Test
    fun `GUIA 10-32 Abrir todo opens every prize and changes no star`() {
        val settings = allOn.copy(unlockAll = true)
        assertEquals(settings, settings.allowedBy(journey(0)))
        val open = Journey(0, openAll = true)
        assertTrue(Prize.LADDER.all { open.isOpen(it) && open.missing(it) == 0 })
        assertEquals(BoardTheme.NACRE_EBONY, open.themeFor(BoardTheme.NACRE_EBONY))
        assertEquals(0, open.stars)
        assertFalse(Settings().unlockAll)
        assertTrue(SettingsFormat.decode(SettingsFormat.encode(settings)).unlockAll)
        assertFalse(settings.resetKeepingName().unlockAll)
    }

    @Test
    fun `GUIA 10-32 a theme that is not earned is not used`() {
        assertEquals(BoardTheme.BLUE, journey(14).themeFor(BoardTheme.WOOD))
        assertEquals(BoardTheme.WOOD, journey(15).themeFor(BoardTheme.WOOD))
        assertEquals(BoardTheme.BLUE, journey(0).themeFor(BoardTheme.STEEL_BRONZE))
        assertEquals(BoardTheme.STEEL_BRONZE, journey(220).themeFor(BoardTheme.STEEL_BRONZE))
        assertEquals(BoardTheme.BLUE, journey(279).themeFor(BoardTheme.NACRE_EBONY))
        assertEquals(BoardTheme.NACRE_EBONY, journey(280).themeFor(BoardTheme.NACRE_EBONY))
    }

    @Test
    fun `GUIA 10-32 with high contrast the board is always the flat blue one`() {
        for (theme in BoardTheme.entries) assertEquals(BoardTheme.BLUE, journey(280).themeFor(theme, highContrast = true))
        assertEquals(BoardTheme.NACRE_EBONY, journey(280).themeFor(BoardTheme.NACRE_EBONY, highContrast = false))
    }

    @Test
    fun `GUIA 10-32 the chosen theme is kept in the settings`() {
        assertEquals(BoardTheme.BLUE, Settings().boardTheme)
        assertEquals(BoardTheme.MARBLE, SettingsFormat.decode(SettingsFormat.encode(Settings(boardTheme = BoardTheme.MARBLE))).boardTheme)
        // A theme this version does not know takes the default.
        assertEquals(BoardTheme.BLUE, SettingsFormat.decode("""{"boardTheme": "GOLD"}""").boardTheme)
        // "Azulejo" was removed in 3.2.3 (GUIA.md section 10, improvement 32): a setting saved with it takes the default.
        assertEquals(BoardTheme.BLUE, SettingsFormat.decode("""{"boardTheme": "TILE"}""").boardTheme)
        assertEquals(BoardTheme.BLUE, Settings(boardTheme = BoardTheme.WOOD, playerName = "Ana").resetKeepingName().boardTheme)
    }
}
