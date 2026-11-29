package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The daily challenge (GUIA.md section 10, improvement 16): the seed comes from the date. */
class DailyChallengeTest {
    @Test
    fun `GUIA 10-29 the daily challenge ignores the board and piece options`() {
        val game = DailyChallenge.game(DayDate(2026, 11, 29))
        assertEquals(BoardShape.SMALL, game.shape)
        assertEquals(5, game.pieces.size)
    }

    @Test
    fun `GUIA 10-16 the seed of 20-11-2026 is 20261120`() {
        assertEquals(20261120L, DailyChallenge.seed(DayDate(2026, 11, 20)))
        assertEquals(20000101L, DailyChallenge.seed(DayDate(2000, 1, 1)))
        assertEquals(29991231L, DailyChallenge.seed(DayDate(2999, 12, 31)))
    }

    @Test
    fun `GUIA 10-16 a date is written day-month-year with two digits`() {
        assertEquals("20-11-2026", DayDate(2026, 11, 20).toString())
        assertEquals("05-03-2027", DayDate(2027, 3, 5).toString())
    }

    @Test
    fun `GUIA 10-16 the date comes back from the seed`() {
        for (date in listOf(DayDate(2026, 11, 20), DayDate(2028, 2, 29), DayDate(2000, 1, 1), DayDate(2999, 12, 31))) {
            assertEquals(date, DailyChallenge.dateOf(DailyChallenge.seed(date)))
        }
    }

    @Test
    fun `GUIA 10-16 dates that do not exist cannot be built`() {
        assertFailsWith<IllegalArgumentException> { DayDate(2026, 2, 30) }
        assertFailsWith<IllegalArgumentException> { DayDate(2027, 2, 29) } // 2027 is not a leap year
        assertFailsWith<IllegalArgumentException> { DayDate(2026, 4, 31) }
        assertFailsWith<IllegalArgumentException> { DayDate(2026, 13, 1) }
        assertFailsWith<IllegalArgumentException> { DayDate(2026, 0, 10) }
        assertFailsWith<IllegalArgumentException> { DayDate(2026, 5, 0) }
        assertFailsWith<IllegalArgumentException> { DayDate(1999, 12, 31) }
        assertFailsWith<IllegalArgumentException> { DayDate(3000, 1, 1) }
    }

    @Test
    fun `GUIA 10-16 leap years are the Gregorian ones`() {
        DayDate(2028, 2, 29)
        DayDate(2400, 2, 29)
        assertFailsWith<IllegalArgumentException> { DayDate(2100, 2, 29) }
    }

    @Test
    fun `GUIA 10-16 a seed that is not a date gives no date`() {
        assertNull(DailyChallenge.dateOf(1L))
        assertNull(DailyChallenge.dateOf(-20261120L))
        assertNull(DailyChallenge.dateOf(20260230L)) // no 30 February
        assertNull(DailyChallenge.dateOf(20261301L))
        assertNull(DailyChallenge.dateOf(19991231L)) // before 2000
        assertNull(DailyChallenge.dateOf(30000101L)) // after 2999
        assertNull(DailyChallenge.dateOf(Long.MAX_VALUE))
        assertNull(DailyChallenge.dateOf(Long.MIN_VALUE))
    }

    @Test
    fun `GUIA 10-16 a normal game never uses a seed that looks like a date`() {
        val draws = ArrayDeque(listOf(20261120L, 20000101L, 29991231L, 777L))
        assertEquals(777L, DailyChallenge.randomSeed { draws.removeFirst() })
        assertTrue(draws.isEmpty(), "every draw that looked like a date was skipped")
        // And with the default source of randomness.
        repeat(200) { assertNull(DailyChallenge.dateOf(DailyChallenge.randomSeed())) }
    }

    @Test
    fun `GUIA 10-16 the daily game has 7 challenges of the hard level, no matter what else is set`() {
        val game = DailyChallenge.game(DayDate(2026, 11, 20))
        assertEquals(7, game.challenges.size)
        assertEquals(GeneratorConfig.forLevel(Difficulty.HARD, 7).ranges, game.ranges)
        assertEquals(Difficulty.HARD, Difficulty.of(game.ranges))
        // Without pawns, and without the sets that the hard level never draws.
        assertTrue(game.pieces.none { it.letter == 'P' })
        assertEquals(20261120L, game.seed)
    }

    @Test
    fun `GUIA 10-16 two calls on the same day give the same game`() {
        val date = DayDate(2026, 11, 20)
        assertEquals(DailyChallenge.game(date), DailyChallenge.game(date))
        assertEquals(GameGenerator.generate(20261120L, GeneratorConfig.forLevel(Difficulty.HARD, 7)), DailyChallenge.game(date))
    }

    @Test
    fun `GUIA 10-16 another day gives another game`() {
        val a = DailyChallenge.game(DayDate(2026, 11, 20))
        val b = DailyChallenge.game(DayDate(2026, 11, 21))
        assertNotEquals(a.challenges.map { it.target }, b.challenges.map { it.target })
    }

    @Test
    fun `GUIA 10-16 every day of a month generates a solvable game`() {
        for (day in 1..31) {
            val game = DailyChallenge.game(DayDate(2026, 12, day))
            assertEquals(7, game.challenges.size)
            for (c in game.challenges) assertEquals(c.minMoves, Solver.solve(c.start, c.target)!!.moves.size)
        }
    }
}
