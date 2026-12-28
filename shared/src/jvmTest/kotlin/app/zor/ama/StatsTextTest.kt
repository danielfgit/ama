package app.zor.ama

import app.zor.ama.core.Difficulty
import app.zor.ama.core.StatsRecord
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 21: the text of the statistics screen. */
class StatsTextTest {
    private fun record(extra: Int, min: Int = 36, at: Long = 7_000L) = StatsRecord(
        gameId = "p-1-1111", seed = 1L, challenges = 7, totalMoves = min + extra, totalMinMoves = min,
        hints = 0, stars = 14, threeStarChallenges = 3, finishedAtMillis = at,
    )

    @Test
    fun theExtraMovesAreSaidInSpanish() {
        assertEquals("en el mínimo", extraMovesText(0))
        assertEquals("1 jugada de más", extraMovesText(1))
        assertEquals("3 jugadas de más", extraMovesText(3))
    }

    @Test
    fun aBestGameShowsDateTotalMinimumAndExtraMoves() {
        val text = bestGameText(1, record(extra = 1), formatDate = { "20-11-2026 ($it)" })
        assertEquals("1. Fácil · 20-11-2026 (7000) · 37 jugadas (mínimo 36) · 1 jugada de más", text)
        assertEquals("3. Fácil · x · 36 jugadas (mínimo 36) · en el mínimo", bestGameText(3, record(extra = 0), formatDate = { "x" }))
    }

    @Test
    fun aBestGameSaysItsLevel() {
        val expert = record(extra = 2).copy(level = Difficulty.EXPERT)
        assertEquals("1. Experto · x · 38 jugadas (mínimo 36) · 2 jugadas de más", bestGameText(1, expert, formatDate = { "x" }))
    }

    @Test
    fun aBestGameSaysSixPiecesAndPawns() {
        // GUIA.md section 10, improvement 21.
        val game = record(extra = 0).copy(pieceCount = 6, pawns = true)
        assertEquals("1. Fácil · x · 36 jugadas (mínimo 36) · en el mínimo · 6 piezas · Peón", bestGameText(1, game, formatDate = { "x" }))
    }

    @Test
    fun theDateIsTheDayWithoutTheTime() {
        val day = dateOnly(1_795_181_477_119L)
        assertEquals(10, day.length, day)
        assertEquals(formatDateTime(1_795_181_477_119L).substringBefore(' '), day)
    }

    @Test
    fun theCardsOfTheNumbers() {
        assertEquals("3 de 21", ratio(3, 21))
        assertEquals("0 de 0", ratio(0, 0))
    }
}
