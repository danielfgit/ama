package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 29: large boards and 6 pieces. */
class LargeBoardTest {
    private fun sets(pawns: Boolean, pieces: Int, level: Difficulty = Difficulty.EASY) = GeneratorConfig.forLevel(
        level, level.packChallenges, if (pawns) GeneratorConfig.WITH_PAWNS else GeneratorConfig.V1_PIECE_TYPES, pieceCount = pieces,
    ).pieceSets

    @Test
    fun `GUIA 10-29 six pieces on 3x3 have 13 sets, 61 with pawns`() {
        for (level in Difficulty.entries) {
            // The exclusions of improvement 28 are sets of 5 pieces: with 6 every set is in.
            assertEquals(13, sets(pawns = false, pieces = 6, level).size, "$level")
            assertEquals(61, sets(pawns = true, pieces = 6, level).size, "$level")
        }
        assertTrue(sets(pawns = false, pieces = 6).all { it.size == 6 })
        assertEquals(22, sets(pawns = false, pieces = 5).size)
        assertEquals(70, sets(pawns = true, pieces = 5).size)
    }

    @Test
    fun `GUIA 10-29 a board takes 6 pieces only on 3x3`() {
        assertEquals(6, board("Ra1 Db1 Tc1 Ta2 Ab2 Cc2").occupied.size)
        assertFailsWith<IllegalArgumentException> { board("Ra1 Db1 Tc1 Ta2 Ab2 Cc2 Ca3") }
    }

    @Test
    fun `GUIA 10-29 every level makes games of 6 pieces`() {
        for (level in Difficulty.entries) {
            val config = GeneratorConfig.forLevel(level, level.packChallenges, pieceCount = 6)
            for (seed in 1L..3L) {
                val game = GameGenerator.generate(seed, config)
                assertEquals(6, game.pieces.size)
                assertEquals(level.packChallenges, game.challenges.size)
                val saved = SavedGame.start(game)
                SaveFormat.restore(SaveFormat.decode(SaveFormat.encode(saved)))
            }
        }
    }

    private fun large(text: String) = Board.parse(text, BoardShape.LARGE)

    @Test
    fun `GUIA 9 the squares of 4x4 go from a1 to d4`() {
        assertEquals(16, BoardShape.LARGE.squares.size)
        assertEquals(9, BoardShape.SMALL.squares.size)
        assertEquals("a1", BoardShape.LARGE.squares.first().toString())
        assertEquals("d4", BoardShape.LARGE.squares.last().toString())
        assertEquals("Td4", large("Td4").toString())
        assertFailsWith<IllegalArgumentException> { board("Td4") }
        assertFailsWith<IllegalArgumentException> { Square.parse("e1") }
        // The same pieces on the same squares are another board on another size.
        assertTrue(large("Ra1") != board("Ra1"))
    }

    @Test
    fun `GUIA 3 sliding pieces cross the whole 4x4 board`() {
        assertEquals(squares("a2", "a3", "a4", "b1", "c1", "d1"), large("Ta1").legalMoves(sq("a1")))
        assertEquals(squares("b2", "c3", "d4"), large("Aa1").legalMoves(sq("a1")))
        assertEquals(squares("b2", "a2", "b1"), large("Ra1").legalMoves(sq("a1")))
        // The knight of 4x4 can leave b2, the centre of 3x3.
        assertEquals(squares("a4", "c4", "d3", "d1"), large("Cb2").legalMoves(sq("b2")))
        assertEquals(squares("a2"), large("Ta1 Ta3 Cb1").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 10-29 a 4x4 board takes 5 pieces at most`() {
        assertEquals(5, large("Ra1 Db1 Tc1 Ad1 Ca2").occupied.size)
        assertFailsWith<IllegalArgumentException> { large("Ra1 Db1 Tc1 Ad1 Ca2 Cd4") }
    }

    @Test
    fun `GUIA 10-29 the level fixes the challenges and the sets of 4x4`() {
        fun config(level: Difficulty, pawns: Boolean = false) =
            Settings(boardSize = 4, difficulty = level, pawns = pawns, pieceCount = 6, custom = true, challengeCount = 3).newGameConfig()
        assertEquals(listOf(7, 7, 10, 10), Difficulty.entries.map { config(it).ranges.size })
        assertTrue(Difficulty.entries.all { config(it).pieceCount == 5 && config(it).side == 4 })
        assertEquals(listOf(22, 22, 17, 17), Difficulty.entries.map { config(it).pieceSets.size })
        assertEquals(listOf(70, 70, 65, 65), Difficulty.entries.map { config(it, pawns = true).pieceSets.size })
        val slow = listOf("RDTCC", "RDTAC", "RDTTC")
        val names = config(Difficulty.HARD).pieceSets.map { set -> set.joinToString("") { "${it.letter}" } }
        assertTrue(slow.none { it in names }, "$names")
        assertTrue(slow.all { s -> config(Difficulty.EASY).pieceSets.any { set -> set.joinToString("") { "${it.letter}" }.toList().sorted() == s.toList().sorted() } })
        // The ranges are the same on both sizes.
        assertEquals(GeneratorConfig.forLevel(Difficulty.HARD, 10).ranges, config(Difficulty.HARD).ranges)
    }

    @Test
    fun `GUIA 4 no piece of the first board is stuck on the empty board`() {
        for (level in Difficulty.entries) {
            val config = GeneratorConfig.forLevel(level, level.packChallenges, side = 4)
            for (seed in 1L..2L) {
                val game = GameGenerator.generate(seed, config)
                assertEquals(BoardShape.LARGE, game.shape)
                assertEquals(level.packChallenges, game.challenges.size)
                for (c in game.challenges) assertEquals(c.minMoves, Solver.solve(c.start, c.target)?.minMoves)
                assertEquals(game, GameGenerator.generate(seed, config))
            }
        }
    }
}
