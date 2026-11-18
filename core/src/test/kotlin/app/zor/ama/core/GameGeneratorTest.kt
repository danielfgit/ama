package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GameGeneratorTest {
    private val games get() = GAMES

    @Test
    fun `GUIA 2 a game has 5 pieces within the maxima and the same pieces in every challenge`() {
        for ((seed, game) in games) {
            assertEquals(5, game.pieces.size, "seed $seed")
            for (type in PieceType.entries) assertTrue(game.pieces.count { it == type } <= type.maxPerGame, "seed $seed")
            val counts = game.pieces.groupingBy { it }.eachCount()
            for (c in game.challenges) {
                assertEquals(counts, c.start.pieceCounts(), "seed $seed")
                assertEquals(counts, c.target.pieceCounts(), "seed $seed")
            }
        }
    }

    @Test
    fun `GUIA 4 seven chained challenges`() {
        for ((seed, game) in games) {
            assertEquals(7, game.challenges.size, "seed $seed")
            assertEquals((1..7).toList(), game.challenges.map { it.number })
            for ((a, b) in game.challenges.zipWithNext()) assertEquals(a.target, b.start, "seed $seed")
        }
    }

    @Test
    fun `GUIA 4 targets never repeat inside a game and never equal the first board`() {
        for ((seed, game) in games) {
            val boards = listOf(game.challenges.first().start) + game.challenges.map { it.target }
            assertEquals(8, boards.toSet().size, "seed $seed")
        }
    }

    @Test
    fun `GUIA 5 every challenge is solvable with the stated minimum, inside its range`() {
        for ((seed, game) in games) for (c in game.challenges) {
            assertTrue(c.start != c.target, "seed $seed challenge ${c.number}")
            val solution = assertNotNull(Solver.solve(c.start, c.target), "seed $seed challenge ${c.number}")
            assertEquals(c.minMoves, solution.minMoves, "seed $seed challenge ${c.number}")
            assertTrue(c.minMoves in GeneratorConfig.DEFAULT.ranges[c.number - 1], "seed $seed challenge ${c.number}")
            assertTrue(c.minMoves in c.allowedRange, "seed $seed challenge ${c.number}")
        }
    }

    @Test
    fun `GUIA 5 the minimum never goes down and the allowed range follows the previous challenge`() {
        for ((seed, game) in games) {
            var previous = 0
            for (c in game.challenges) {
                val table = GeneratorConfig.DEFAULT.ranges[c.number - 1]
                assertEquals(maxOf(table.first, previous)..table.last, c.allowedRange, "seed $seed challenge ${c.number}")
                assertTrue(c.minMoves >= previous, "seed $seed challenge ${c.number}")
                previous = c.minMoves
            }
        }
    }

    @Test
    fun `GUIA 5 same seed gives the same game`() {
        for (seed in listOf(1L, 99L, -5L, Long.MAX_VALUE)) assertEquals(GameGenerator.generate(seed), GameGenerator.generate(seed))
    }

    @Test
    fun `GUIA 5 golden game for seed 1 never changes`() {
        val game = GameGenerator.generate(1)
        val text = buildString {
            append(game.pieces.joinToString("") { it.letter.toString() }).append(' ').append(game.color).append('\n')
            for (c in game.challenges) append("${c.number} ${c.start} -> ${c.target} min=${c.minMoves} range=${c.allowedRange}\n")
        }
        assertEquals(GOLDEN_SEED_1, text)
    }

    @Test
    fun `GUIA 2 every valid set of pieces generates a game`() {
        val sets = GeneratorConfig.DEFAULT.pieceSets
        assertEquals(22, sets.size)
        assertEquals(sets.distinct().size, sets.size)
        assertTrue(sets.all { it.size == 5 })
        // The first seed that draws each set. No full game is generated until the set is known.
        val seedOf = HashMap<List<PieceType>, Long>()
        var seed = 1L
        while (seedOf.size < sets.size) { seedOf.getOrPut(GameGenerator.drawPieces(SeededRandom(seed), GeneratorConfig.DEFAULT)) { seed }; seed++ }
        for ((set, s) in seedOf) {
            val game = GameGenerator.generate(s)
            assertEquals(set, game.pieces)
            assertEquals(7, game.challenges.size)
        }
    }

    @Test
    fun `GUIA 5 the seed picks every piece set over many seeds`() {
        val config = GeneratorConfig.DEFAULT
        val seen = (1L..2000L).map { GameGenerator.drawPieces(SeededRandom(it), config) }.toSet()
        assertTrue(seen.size == config.pieceSets.size, "only ${seen.size} different sets")
    }

    @Test
    fun `GUIA 2 the default config has exactly the five v1 piece types, so a new type never changes a seed`() {
        assertEquals(
            listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            GeneratorConfig.DEFAULT.pieceTypes,
        )
        assertEquals(GameGenerator.generate(7), GameGenerator.generate(7, GeneratorConfig(GeneratorConfig.DEFAULT.ranges)))
    }

    @Test
    fun `GUIA 2 the piece types of the config decide which pieces a game can use`() {
        val types = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        val config = GeneratorConfig(GeneratorConfig.DEFAULT.ranges, types)
        assertTrue(config.pieceSets.all { set -> set.all { it in types } })
        for (seed in 1L..20L) assertTrue(GameGenerator.generate(seed, config).pieces.all { it in types }, "seed $seed")
    }

    @Test
    fun `GUIA 2 config rejects piece types that cannot fill five squares`() {
        val ranges = GeneratorConfig.DEFAULT.ranges
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(ranges, emptyList()) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(ranges, listOf(PieceType.ROOK, PieceType.ROOK, PieceType.BISHOP)) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(ranges, listOf(PieceType.KING, PieceType.QUEEN)) }
    }

    @Test
    fun `GUIA 5 config rejects invalid ranges`() {
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(emptyList()) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(0..3)) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(2..5, 2..4)) }
    }

    @Test
    fun `statistics for the difficulty table (GUIA 11)`() {
        val perChallenge = List(7) { mutableMapOf<Int, Int>() }
        for ((_, game) in games) for (c in game.challenges) perChallenge[c.number - 1].merge(c.minMoves, 1, Int::plus)
        perChallenge.forEachIndexed { i, m -> println("challenge ${i + 1}: ${m.toSortedMap()}") }
    }

    private companion object {
        // In the companion on purpose: JUnit creates a new test instance for every test, so a `lazy` property
        // of the class would generate the 60 games again in each test (about 23 s each).
        val GAMES: Map<Long, Game> by lazy { (1L..60L).associateWith { GameGenerator.generate(it) } }

        val GOLDEN_SEED_1 = """DTACC BLACK
1 Aa1 Da2 Tb1 Cb3 Cc3 -> Aa1 Da2 Tb3 Cc1 Cc3 min=2 range=2..3
2 Aa1 Da2 Tb3 Cc1 Cc3 -> Ca2 Tb3 Cc1 Dc2 Ac3 min=3 range=2..4
3 Ca2 Tb3 Cc1 Dc2 Ac3 -> Ca2 Ta3 Db2 Cb3 Ac1 min=5 range=3..5
4 Ca2 Ta3 Db2 Cb3 Ac1 -> Ta2 Cb1 Db2 Ac1 Cc3 min=6 range=5..6
5 Ta2 Cb1 Db2 Ac1 Cc3 -> Ca2 Ca3 Db3 Tc1 Ac3 min=7 range=6..7
6 Ca2 Ca3 Db3 Tc1 Ac3 -> Ca1 Ca3 Db2 Ac1 Tc2 min=8 range=7..8
7 Ca1 Ca3 Db2 Ac1 Tc2 -> Ca1 Da3 Tb2 Cb3 Ac3 min=8 range=8..9
""".trimIndent() + "\n"
    }
}
