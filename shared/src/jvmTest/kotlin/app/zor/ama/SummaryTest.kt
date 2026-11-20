package app.zor.ama

import app.zor.ama.core.GameSummary
import app.zor.ama.core.ChallengeResult
import app.zor.ama.core.DayDate
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 7: the final summary of the game and the detail of a solved challenge. */
class SummaryTest {
    private fun newState() = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-1-1111")

    private fun GameState.solveWithHints() = repeat(challenge.minMoves) { hint() }

    @Test
    fun theSummaryOpensOnlyWhenTheGameIsFinished() {
        val state = newState()
        state.openSummary()
        assertFalse(state.showingSummary)
        repeat(state.challengeCount - 1) { state.solveWithHints(); state.next() }
        state.solveWithHints()
        assertTrue(state.finished)
        state.openSummary()
        assertTrue(state.showingSummary)
        state.closeSummary()
        assertFalse(state.showingSummary)
    }

    @Test
    fun theSummaryHasOneRowPerChallengeAndTheHintsApart() {
        val state = newState()
        repeat(state.challengeCount - 1) { state.solveWithHints(); state.next() }
        state.solveWithHints()
        val summary = state.summary
        assertEquals(state.challengeCount, summary.challenges.size)
        assertEquals(summary.totalMinMoves, summary.totalMoves)
        assertEquals(summary.totalMoves, summary.totalHints)
        assertEquals("0 retos de 7 sin pistas", summaryLine(summary))
    }

    @Test
    fun aChallengeSolvedWithHintsGetsTwoStars() {
        // GUIA.md section 10, improvement 14: the hints give the minimum, but any hint limits to 2 stars.
        val state = newState()
        assertEquals(null, state.challengeStars)
        state.solveWithHints()
        assertEquals(2, state.challengeStars)
    }

    @Test
    fun theStarsLineCountsTheSolvedChallenges() {
        val state = newState()
        repeat(state.challengeCount - 1) { state.solveWithHints(); state.next() }
        state.solveWithHints()
        assertEquals("14 estrellas de 21", starsLine(state.summary))
    }

    @Test
    fun theSolvedDetailShowsTheMinimumAndTheHints() {
        assertEquals("Mínimo: 4 · Pistas: 1", solvedDetail(4, 1))
    }

    @Test
    fun timesShowMinutesAndSeconds() {
        assertEquals("0:00", formatTime(999))
        assertEquals("1:05", formatTime(65_000))
        assertEquals("59:59", formatTime(3_599_999))
        assertEquals("1:00:07", formatTime(3_607_000))
    }

    // GUIA.md section 10, improvement 16: the summary of a daily challenge says so.

    @Test
    fun theSummaryOfADailyChallengeNamesTheDate() {
        assertEquals("Reto del día 20-11-2026", dailyLine(DayDate(2026, 11, 20)))
        assertNull(dailyLine(null))
    }

    @Test
    fun theMarkOfARowIsBestOrWorst() {
        // GUIA.md section 7: the best and the worst challenge. Equal challenges get no mark.
        val marked = GameSummary(
            listOf(
                ChallengeResult(1, 6, 4, 0, 0, true),
                ChallengeResult(2, 3, 3, 0, 0, true),
                ChallengeResult(3, 5, 3, 0, 0, true),
            ),
            challengeCount = 3,
        )
        assertEquals(listOf(RowMark.WORST, RowMark.BEST, null), marked.challenges.indices.map { rowMark(marked, it) })
    }
}
