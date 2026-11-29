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
    fun `GUIA 10-32 wood from the start, marble at 50 and tiles at 150`() {
        fun themes(stars: Int) = BoardTheme.entries.filter { journey(stars).isOpen(it) }
        assertEquals(listOf(BoardTheme.BLUE, BoardTheme.WOOD), themes(0))
        assertEquals(listOf(BoardTheme.BLUE, BoardTheme.WOOD, BoardTheme.MARBLE), themes(50))
        assertEquals(BoardTheme.entries.toList(), themes(150))
        assertEquals(listOf("Azul", "Madera", "Mármol", "Azulejo"), BoardTheme.entries.map { it.title })
    }

    @Test
    fun `GUIA 10-32 a theme that is not earned is not used`() {
        assertEquals(BoardTheme.WOOD, journey(0).themeFor(BoardTheme.WOOD))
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
