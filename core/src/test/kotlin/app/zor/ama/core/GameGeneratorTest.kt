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
    fun `GUIA 4 the first board never puts a knight on b2`() {
        val b2 = Square.parse("b2")
        var withKnight = 0
        for (seed in 1L..400L) {
            val game = GameGenerator.generate(seed)
            if (PieceType.KNIGHT in game.pieces) withKnight++
            assertTrue(game.challenges.first().start.pieceAt(b2) != PieceType.KNIGHT, "seed $seed")
        }
        assertTrue(withKnight > 100, "too few games with a knight: $withKnight")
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
    fun `GUIA 5 an empty range gets its own message`() {
        val error = assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(5..4)) }
        assertTrue("empty" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `GUIA 5 config rejects ranges that no board can reach and too many ranges`() {
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(30..30)) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(GeneratorConfig.MAX_LEVEL + 1..40)) }
        GeneratorConfig(listOf(GeneratorConfig.MAX_LEVEL..GeneratorConfig.MAX_LEVEL))
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(List(GeneratorConfig.MAX_RANGES + 1) { 2..3 }) }
        GeneratorConfig(List(GeneratorConfig.MAX_RANGES) { 2..3 })
    }

    @Test
    fun `GUIA 5 a huge range end does not make the generator walk every integer`() {
        val start = System.nanoTime()
        val game = GameGenerator.generate(1, GeneratorConfig(listOf(2..Int.MAX_VALUE)))
        assertTrue(game.challenges.single().minMoves in 2..GeneratorConfig.MAX_LEVEL)
        assertTrue((System.nanoTime() - start) / 1_000_000 < 2000, "took too long")
    }

    @Test
    fun `GUIA 8 the generator has a version number`() {
        assertEquals(1, GameGenerator.VERSION)
    }

    @Test
    fun `GUIA 11 the minimum of each challenge stays inside the table and the first challenges use the whole range`() {
        // Numbers for the difficulty table of GUIA section 11: how often each minimum appears per challenge.
        val perChallenge = List(7) { mutableMapOf<Int, Int>() }
        for ((_, game) in games) for (c in game.challenges) perChallenge[c.number - 1].merge(c.minMoves)
        perChallenge.forEachIndexed { i, counts ->
            assertTrue(counts.keys.all { it in GeneratorConfig.DEFAULT.ranges[i] }, "challenge ${i + 1}: $counts")
            assertEquals(games.size, counts.values.sum(), "challenge ${i + 1}")
        }
        // Challenge 1 has the range 2..3 and nothing before it, so both values must appear in 60 games.
        assertEquals(setOf(2, 3), perChallenge[0].keys)
    }

    @Test
    fun `GUIA 4 the colour is drawn from the seed, both colours appear and each seed keeps its colour`() {
        val colours = BIG_GAMES.map { (_, game) -> game.color }
        assertEquals(PieceColor.entries.toSet(), colours.toSet())
        // 300 fair draws: the expected count is 150 with a deviation of about 9. 105..195 is five deviations.
        for (colour in PieceColor.entries) assertTrue(colours.count { it == colour } in 105..195, "$colour: ${colours.count { it == colour }}")
        for (seed in listOf(1L, 2L, 3L, 50L)) assertEquals(GameGenerator.generate(seed).color, BIG_GAMES.getValue(seed).color)
    }

    @Test
    fun `GUIA 5 the minimum of the first challenge is drawn with the same probability for each value with a free board`() {
        // The range of challenge 1 is 2..3, so each value must appear in about half of the games.
        // A challenge without a free board at one value would skew this a little (GUIA 5 allows it, 1 % of the challenges).
        val twos = BIG_GAMES.values.count { it.challenges.first().minMoves == 2 }
        // Expected 150 of 300, deviation about 9. 105..195 is five deviations: it fails only on a real bias.
        assertTrue(twos in 105..195, "minimum 2 in $twos of ${BIG_GAMES.size} games")
        for (game in BIG_GAMES.values) assertTrue(game.challenges.first().minMoves in 2..3)
    }

    @Test
    fun `GUIA 5 the minimum of challenge 2 uses every value of its range from 2 to 4`() {
        val seen = BIG_GAMES.values.map { it.challenges[1].minMoves }.toSet()
        assertEquals(setOf(2, 3, 4), seen)
    }

    @Test
    fun `GUIA 4 the first board is drawn from the seed, it varies across seeds and each seed keeps its board`() {
        val firsts = BIG_GAMES.mapValues { (_, game) -> game.challenges.first().start }
        // 300 seeds over 22 piece sets and many placements: far more than 100 different boards.
        assertTrue(firsts.values.toSet().size > 100, "only ${firsts.values.toSet().size} different first boards")
        for (seed in listOf(1L, 2L, 3L, 50L)) assertEquals(firsts.getValue(seed), GameGenerator.generate(seed).challenges.first().start)
        // Not always the same squares: more than one square holds the first piece across the games.
        assertTrue(firsts.values.map { b -> b.occupied.keys.toSet() }.toSet().size > 20)
    }

    @Test
    fun `GUIA 5 the retry loop discards a try and the game comes from the next try of the same stream`() {
        // Seeds that need at least one retry, found by running the Kotlin generator (seed -> discarded tries).
        // Seed 1 (the golden game) needs none. A knight on b2 or a challenge without a free board discards a try.
        val retries = mapOf(1L to 0, 5L to 1, 8L to 1, 69L to 2, 76L to 2, 30L to 3, 104L to 4)
        for ((seed, expected) in retries) {
            val random = SeededRandom(seed)
            val pieces = GameGenerator.drawPieces(random, GeneratorConfig.DEFAULT)
            val colour = PieceColor.entries[random.nextInt(PieceColor.entries.size)]
            var discarded = 0
            var challenges = GameGenerator.attempt(random, pieces, GeneratorConfig.DEFAULT)
            while (challenges == null) { discarded++; challenges = GameGenerator.attempt(random, pieces, GeneratorConfig.DEFAULT) }
            assertEquals(expected, discarded, "seed $seed")
            assertEquals(Game(seed, pieces, colour, challenges, GeneratorConfig.DEFAULT.ranges), GameGenerator.generate(seed), "seed $seed")
        }
    }

    private companion object {
        // In the companion on purpose: JUnit creates a new test instance for every test, so a `lazy` property
        // of the class would generate the games again in each test.
        val GAMES: Map<Long, Game> by lazy { (1L..60L).associateWith { GameGenerator.generate(it) } }

        /** More games for the statistical tests. Seeds 1..60 are the same games as in [GAMES]. */
        val BIG_GAMES: Map<Long, Game> by lazy { (1L..300L).associateWith { GAMES[it] ?: GameGenerator.generate(it) } }

        /** Counts one more value in a map of counts. */
        fun MutableMap<Int, Int>.merge(key: Int) { this[key] = (this[key] ?: 0) + 1 }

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
