package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 2: the time limit of a challenge, 60 s + 30 s per minimum move. */
class TimeLimitTest {
    @Test
    fun `GUIA 10-2 a 4x4 challenge has a quarter more time`() {
        assertEquals(150_000L, timeLimitMillis(2, TimeLimit.NORMAL, side = 4))
        assertEquals(450_000L, timeLimitMillis(10, TimeLimit.NORMAL, side = 4))
        assertEquals(900_000L, timeLimitMillis(10, TimeLimit.RELAXED, side = 4))
        assertEquals(75_000L, timeLimitMillis(2, TimeLimit.HARD, side = 4))
        assertEquals(360_000L, timeLimitMillis(10, TimeLimit.NORMAL, side = 3))
        val game = GameSession.start(GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.EXPERT, 10, side = 4)), TimeLimit.NORMAL)
        assertEquals(timeLimitMillis(game.challenge.minMoves, TimeLimit.NORMAL, side = 4), game.remainingMillis)
    }

    private fun seconds(minMoves: Int, limit: TimeLimit) = timeLimitMillis(minMoves, limit) / 1000

    @Test
    fun `GUIA 10-2 the normal time is the table of the guide`() {
        val expected = mapOf(2 to 120L, 3 to 150L, 4 to 180L, 5 to 210L, 6 to 240L, 7 to 270L, 8 to 300L, 9 to 330L, 10 to 360L)
        for ((min, secs) in expected) assertEquals(secs, seconds(min, TimeLimit.NORMAL), "minimum $min")
    }

    @Test
    fun `GUIA 10-2 relaxed doubles the time and hard halves it`() {
        assertEquals(240L, seconds(2, TimeLimit.RELAXED))
        assertEquals(60L, seconds(2, TimeLimit.HARD))
        assertEquals(720L, seconds(10, TimeLimit.RELAXED))
        assertEquals(180L, seconds(10, TimeLimit.HARD))
    }

    @Test
    fun `GUIA 10-2 the time is in milliseconds and has no rounding error`() {
        assertEquals(60_000L, timeLimitMillis(2, TimeLimit.HARD))
        assertEquals(150_000L, timeLimitMillis(3, TimeLimit.NORMAL))
        // 60 s + 30 s * 3 = 150 s, half is 75 s.
        assertEquals(75_000L, timeLimitMillis(3, TimeLimit.HARD))
    }

    @Test
    fun `GUIA 10-2 the three levels have the factors of the guide`() {
        assertEquals(2.0, TimeLimit.RELAXED.factor)
        assertEquals(1.0, TimeLimit.NORMAL.factor)
        assertEquals(0.5, TimeLimit.HARD.factor)
    }
}
