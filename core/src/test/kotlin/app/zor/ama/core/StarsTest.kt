package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 14: from 1 to 3 stars per solved challenge, from the move counter. */
class StarsTest {
    @Test
    fun theMinimumGivesThreeStars() {
        assertEquals(3, stars(moves = 4, minMoves = 4, hints = 0))
    }

    @Test
    fun upToTheMinimumPlusTwoGivesTwoStars() {
        assertEquals(2, stars(moves = 5, minMoves = 4, hints = 0))
        assertEquals(2, stars(moves = 6, minMoves = 4, hints = 0))
    }

    @Test
    fun moreThanTheMinimumPlusTwoGivesOneStar() {
        assertEquals(1, stars(moves = 7, minMoves = 4, hints = 0))
        assertEquals(1, stars(moves = 30, minMoves = 4, hints = 0))
    }

    @Test
    fun anyHintLimitsToTwoStars() {
        // The counter can be the minimum with hints, because a hint counts 1 (GUIA.md section 6).
        assertEquals(2, stars(moves = 4, minMoves = 4, hints = 1))
        assertEquals(2, stars(moves = 4, minMoves = 4, hints = 4))
        // The limit never raises the stars.
        assertEquals(1, stars(moves = 9, minMoves = 4, hints = 2))
    }

    @Test
    fun aSolvedChallengeHasStarsAndTheOneBeingPlayedHasNone() {
        val solved = ChallengeResult(number = 1, moves = 5, minMoves = 4, hints = 0, timeMillis = 0, solved = true)
        val playing = solved.copy(number = 2, solved = false)
        assertEquals(2, solved.stars)
        assertNull(playing.stars)
    }

    @Test
    fun theSummaryAddsTheStarsOfTheSolvedChallenges() {
        val summary = GameSummary(
            listOf(
                ChallengeResult(1, moves = 2, minMoves = 2, hints = 0, timeMillis = 0, solved = true),
                ChallengeResult(2, moves = 9, minMoves = 3, hints = 0, timeMillis = 0, solved = true),
                ChallengeResult(3, moves = 1, minMoves = 4, hints = 0, timeMillis = 0, solved = false),
            ),
            challengeCount = 7,
        )
        assertEquals(4, summary.totalStars)
    }
}
