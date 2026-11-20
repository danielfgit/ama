package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The best and the worst challenge of a summary (GUIA.md section 7). */
class HighlightsTest {
    /** A summary with one result per (moves, min, hints); [solved] marks which are solved (default: all). */
    private fun summary(
        vararg results: Triple<Int, Int, Int>,
        solved: List<Boolean> = results.map { true },
        lost: Boolean = false,
    ) = GameSummary(
        results.mapIndexed { i, (moves, min, hints) -> ChallengeResult(i + 1, moves, min, hints, 0, solved[i]) },
        challengeCount = results.size,
        lost = lost,
    )

    @Test
    fun `the best has the fewest extra moves and the worst the most (GUIA 7)`() {
        val s = summary(Triple(5, 3, 0), Triple(4, 4, 0), Triple(9, 5, 0))
        assertEquals(1, s.bestChallenge)
        assertEquals(2, s.worstChallenge)
    }

    @Test
    fun `hints break a tie in extra moves (GUIA 7)`() {
        val s = summary(Triple(4, 3, 1), Triple(4, 3, 0), Triple(4, 3, 2))
        assertEquals(1, s.bestChallenge)
        assertEquals(2, s.worstChallenge)
    }

    @Test
    fun `a full tie goes to the first challenge (GUIA 7)`() {
        val s = summary(Triple(6, 4, 0), Triple(5, 3, 0), Triple(4, 4, 0), Triple(7, 5, 0))
        assertEquals(2, s.bestChallenge)
        assertEquals(0, s.worstChallenge)
    }

    @Test
    fun `nothing is marked when all challenges are equal (GUIA 7)`() {
        val s = summary(Triple(3, 3, 0), Triple(5, 5, 0), Triple(2, 2, 0))
        assertNull(s.bestChallenge)
        assertNull(s.worstChallenge)
    }

    @Test
    fun `nothing is marked with fewer than two solved challenges (GUIA 7)`() {
        assertNull(summary(Triple(5, 3, 0)).bestChallenge)
        assertNull(summary(Triple(5, 3, 0)).worstChallenge)
        val playing = summary(Triple(5, 3, 0), Triple(2, 2, 0), solved = listOf(true, false))
        assertNull(playing.bestChallenge)
        assertNull(playing.worstChallenge)
    }

    @Test
    fun `a challenge being played is never marked (GUIA 7)`() {
        val s = summary(Triple(5, 3, 0), Triple(3, 3, 0), Triple(20, 3, 0), solved = listOf(true, true, false))
        assertEquals(1, s.bestChallenge)
        assertEquals(0, s.worstChallenge)
    }

    @Test
    fun `a game lost by time marks nothing (GUIA 7)`() {
        val s = summary(Triple(5, 3, 0), Triple(3, 3, 0), lost = true)
        assertNull(s.bestChallenge)
        assertNull(s.worstChallenge)
    }
}
