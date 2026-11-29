package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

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

    @Test
    fun `GUIA 10-32 the stages open at 0, 50 and 150 stars`() {
        assertEquals(listOf(0, 50, 150), JourneyStage.entries.map { it.stars })
        fun open(stars: Int) = JourneyStage.entries.filter { journey(stars).isOpen(it) }.size
        assertEquals(listOf(1, 1, 2, 2, 3), listOf(0, 49, 50, 149, 150).map(::open))
        assertEquals(1, journey(49).missing(JourneyStage.LARGE))
        assertEquals(0, journey(60).missing(JourneyStage.LARGE))
        assertEquals(90, journey(60).missing(JourneyStage.HOLES))
    }

    @Test
    fun `GUIA 10-32 wood at 20, marble at 50 and tiles at 150`() {
        fun themes(stars: Int) = BoardTheme.entries.filter { journey(stars).isOpen(it) }
        assertEquals(listOf(BoardTheme.BLUE), themes(0))
        assertEquals(listOf(BoardTheme.BLUE), themes(19))
        assertEquals(listOf(BoardTheme.BLUE, BoardTheme.WOOD), themes(20))
        assertEquals(listOf(BoardTheme.BLUE, BoardTheme.WOOD, BoardTheme.MARBLE), themes(50))
        assertEquals(BoardTheme.entries.toList(), themes(150))
        assertEquals(listOf("Azul", "Madera", "Mármol", "Azulejo"), BoardTheme.entries.map { it.title })
    }

    @Test
    fun `GUIA 10-32 a game says which themes its stars earned`() {
        val stats = Statistics(
            listOf(record(30), record(19), record(10), record(80, repeated = true), record(21), record(80), record(21)),
        )
        // The stars that count after each game: 30, 49, 59, 59 (repeated), 80, 160, 181.
        val earned = stats.records.map { stats.themesEarnedBy(it.gameId) }
        val none = emptyList<BoardTheme>()
        assertEquals(listOf(listOf(BoardTheme.WOOD), none, listOf(BoardTheme.MARBLE), none, none, listOf(BoardTheme.TILE), none), earned)
        assertEquals(none, stats.themesEarnedBy("unknown"))
    }

    @Test
    fun `GUIA 10-32 a theme open from the start is never new`() {
        val stats = Statistics(listOf(record(3)))
        assertEquals(emptyList(), stats.themesEarnedBy(stats.records.single().gameId))
    }

    @Test
    fun `GUIA 10-32 a theme that is not earned is not used`() {
        assertEquals(BoardTheme.BLUE, journey(19).themeFor(BoardTheme.WOOD))
        assertEquals(BoardTheme.WOOD, journey(20).themeFor(BoardTheme.WOOD))
        assertEquals(BoardTheme.BLUE, journey(0).themeFor(BoardTheme.TILE))
        assertEquals(BoardTheme.TILE, journey(150).themeFor(BoardTheme.TILE))
    }

    @Test
    fun `GUIA 10-32 with high contrast the board is always the flat blue one`() {
        for (theme in BoardTheme.entries) assertEquals(BoardTheme.BLUE, journey(150).themeFor(theme, highContrast = true))
        assertEquals(BoardTheme.TILE, journey(150).themeFor(BoardTheme.TILE, highContrast = false))
    }

    @Test
    fun `GUIA 10-32 the chosen theme is kept in the settings`() {
        assertEquals(BoardTheme.BLUE, Settings().boardTheme)
        assertEquals(BoardTheme.MARBLE, SettingsFormat.decode(SettingsFormat.encode(Settings(boardTheme = BoardTheme.MARBLE))).boardTheme)
        // A theme this version does not know takes the default.
        assertEquals(BoardTheme.BLUE, SettingsFormat.decode("""{"boardTheme": "GOLD"}""").boardTheme)
        assertEquals(BoardTheme.BLUE, Settings(boardTheme = BoardTheme.WOOD, playerName = "Ana").resetKeepingName().boardTheme)
    }
}
