package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 5 (difficulty levels) and section 10, improvement 28. */
class DifficultyTest {
    private fun ranges(level: Difficulty, count: Int = 7) = GeneratorConfig.forLevel(level, count).ranges

    @Test
    fun `GUIA 5 the table of each level for 7 challenges`() {
        assertEquals(listOf(2..3, 2..4, 3..5, 4..6, 4..7, 5..8, 6..9), ranges(Difficulty.EASY))
        assertEquals(listOf(4..5, 4..6, 5..7, 6..8, 6..9, 7..10, 8..11), ranges(Difficulty.NORMAL))
        assertEquals(listOf(6..7, 6..8, 7..9, 8..10, 8..11, 9..12, 9..12), ranges(Difficulty.HARD))
        assertEquals(listOf(8..9, 8..10, 9..11, 10..12, 10..13, 10..13, 10..13), ranges(Difficulty.EXPERT))
    }

    @Test
    fun `GUIA 5 the easy level is the default table, so the games of 1_6 do not change`() {
        assertEquals(GeneratorConfig.DEFAULT, GeneratorConfig.forLevel(Difficulty.EASY, 7))
        assertEquals(GeneratorConfig.forChallenges(12), GeneratorConfig.forLevel(Difficulty.EASY, 12))
        assertEquals(GameGenerator.generate(1L), GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.EASY, 7)))
    }

    @Test
    fun `GUIA 5 every level has ranges that never go down and never pass the BFS limit`() {
        for (level in Difficulty.entries) for (count in 1..GeneratorConfig.MAX_RANGES) {
            val r = ranges(level, count)
            assertEquals(count, r.size)
            assertTrue(r.zipWithNext().all { (a, b) -> b.last >= a.last }, "$level $count")
            assertTrue(r.all { it.last <= GeneratorConfig.MAX_LEVEL && it.first >= 2 }, "$level $count")
        }
    }

    @Test
    fun `GUIA 5 a higher level never has an easier range`() {
        for (count in listOf(1, 7, 10)) {
            val levels = Difficulty.entries.map { ranges(it, count) }
            for ((lower, higher) in levels.zipWithNext()) {
                for (i in 0 until count) assertTrue(higher[i].first >= lower[i].first && higher[i].last >= lower[i].last, "$count challenges, challenge ${i + 1}")
            }
        }
    }

    @Test
    fun `GUIA 10-28 the packages of each level`() {
        assertEquals(listOf(7, 7, 10, 10), Difficulty.entries.map { it.packChallenges })
        assertEquals(listOf(null, TimeLimit.RELAXED, TimeLimit.NORMAL, TimeLimit.HARD), Difficulty.entries.map { it.packTime })
        assertEquals(listOf(20, 15, 12, 10), Difficulty.entries.map { it.maxChallenges })
    }

    @Test
    fun `GUIA 10-28 hard and expert never draw QRRBB or KRRBB`() {
        val easy = GeneratorConfig.forLevel(Difficulty.EASY, 7).pieceSets
        assertEquals(22, easy.size)
        for (level in listOf(Difficulty.NORMAL)) assertEquals(22, GeneratorConfig.forLevel(level, 7).pieceSets.size)
        for (level in listOf(Difficulty.HARD, Difficulty.EXPERT)) {
            val sets = GeneratorConfig.forLevel(level, 7).pieceSets
            assertEquals(20, sets.size, "$level")
            val (k, q, r, bi, n) = listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
            assertTrue(listOf(q, r, r, bi, bi) !in sets && listOf(k, r, r, bi, bi) !in sets, "$level")
            // RRBBN also has 2 rooks and 2 bishops, but it still comes out.
            assertTrue(listOf(r, r, bi, bi, n) in sets, "$level")
            assertEquals(easy.filter { it in sets }, sets, "the other sets keep their order")
        }
    }

    @Test
    fun `GUIA 10-28 the level of a game comes from its ranges`() {
        for (level in Difficulty.entries) for (count in listOf(1, 7, 10)) assertEquals(level, Difficulty.of(ranges(level, count)))
        assertNull(Difficulty.of(listOf(2..3, 5..5)))
        assertNull(Difficulty.of(emptyList()))
        assertEquals(Difficulty.EASY, Difficulty.of(GeneratorConfig.DEFAULT.ranges))
    }

    @Test
    fun `GUIA 10-28 a game of every level can be generated, solved and is inside its ranges`() {
        for (level in Difficulty.entries) for (seed in 1L..6L) {
            val config = GeneratorConfig.forLevel(level, level.packChallenges)
            val game = GameGenerator.generate(seed, config)
            assertEquals(level.packChallenges, game.challenges.size)
            assertEquals(level, Difficulty.of(game.ranges))
            for (c in game.challenges) {
                assertEquals(c.minMoves, Solver.solve(c.start, c.target)!!.moves.size, "$level seed $seed")
                assertTrue(c.minMoves in config.ranges[c.number - 1], "$level seed $seed challenge ${c.number}")
            }
        }
    }

    @Test
    fun `GUIA 10-28 the number of challenges of a level goes from 1 to 20`() {
        assertFailsWith<IllegalArgumentException> { GeneratorConfig.forLevel(Difficulty.HARD, 0) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig.forLevel(Difficulty.HARD, 21) }
    }

    @Test
    fun `GUIA 10-28 an excluded set must leave enough sets to draw`() {
        val all = GeneratorConfig.DEFAULT.pieceSets.toSet()
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(GeneratorConfig.DEFAULT.ranges, excludedSets = all) }
    }
}
