package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GUIA.md section 5 and section 10, improvement 2: another number of challenges. */
class ChallengeCountTest {
    @Test
    fun `GUIA 5 seven challenges are the default table`() {
        assertEquals(GeneratorConfig.DEFAULT, GeneratorConfig.forChallenges(7))
        assertEquals(GeneratorConfig.DEFAULT.ranges, GeneratorConfig.forChallenges(7).ranges)
    }

    @Test
    fun `GUIA 5 the ranges follow the formula of the guide`() {
        val expected = listOf(2..3, 2..4, 3..5, 4..6, 4..7, 5..8, 6..9, 7..10, 7..10, 7..10, 7..10, 7..10)
        assertEquals(expected, GeneratorConfig.forChallenges(12).ranges)
    }

    @Test
    fun `GUIA 5 fewer challenges use the first ranges`() {
        assertEquals(listOf(2..3), GeneratorConfig.forChallenges(1).ranges)
        assertEquals(GeneratorConfig.DEFAULT.ranges.take(4), GeneratorConfig.forChallenges(4).ranges)
    }

    @Test
    fun `GUIA 5 more challenges stay at 7 to 10 and never above 10`() {
        val ranges = GeneratorConfig.forChallenges(20).ranges
        assertEquals(20, ranges.size)
        assertTrue(ranges.drop(7).all { it == 7..10 })
        assertTrue(ranges.all { it.last <= 10 && it.first >= 2 })
        assertTrue(ranges.zipWithNext().all { (a, b) -> b.last >= a.last })
    }

    @Test
    fun `GUIA 10-2 the number of challenges goes from 1 to 20`() {
        assertEquals(1, GeneratorConfig.forChallenges(1).ranges.size)
        assertEquals(20, GeneratorConfig.forChallenges(20).ranges.size)
        assertFailsWith<IllegalArgumentException> { GeneratorConfig.forChallenges(0) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig.forChallenges(21) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig.forChallenges(-3) }
    }

    @Test
    fun `GUIA 5 the games of the default config do not change, the seed 1 stays the same game`() {
        assertEquals(GameGenerator.generate(1L), GameGenerator.generate(1L, GeneratorConfig.forChallenges(7)))
    }

    @Test
    fun `GUIA 10-2 a game of any allowed number of challenges can be generated`() {
        for (n in listOf(1, 2, 5, 8, 10, 15, 20)) {
            for (seed in 1L..8L) {
                val game = GameGenerator.generate(seed, GeneratorConfig.forChallenges(n))
                assertEquals(n, game.challenges.size, "seed $seed, $n challenges")
                for (c in game.challenges) assertEquals(c.minMoves, Solver.solve(c.start, c.target)!!.moves.size)
            }
        }
    }

    @Test
    fun `GUIA 10-2 a long game can be saved, loaded and restored`() {
        val game = GameGenerator.generate(3L, GeneratorConfig.forChallenges(20))
        val session = GameSession.start(game)
        val resumed = GameSession.resume(SaveFormat.decode(SaveFormat.encode(session.toSaved())))
        assertEquals(20, resumed.game.challenges.size)
    }
}
