package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GUIA.md sections 3 and 10, improvement 29: holes on 4x4. */
class HolesTest {
    private fun shape(vararg holes: String) = BoardShape.of(4, holes.map { Square.parse(it) }.toSet())

    private fun config(holes: Int, level: Difficulty = Difficulty.EASY) =
        Settings(boardSize = 4, holes = holes, difficulty = level).newGameConfig()

    @Test
    fun `GUIA 3 no piece stops on a hole and sliders do not cross it`() {
        val s = shape("a3", "c1")
        assertEquals(14, s.squares.size)
        // The rook on a1 stops before the holes in a3 and c1.
        assertEquals(squares("a2", "b1"), Board.parse("Ta1", s).legalMoves(sq("a1")))
        assertEquals(squares("b2", "c3", "d4"), Board.parse("Aa1", s).legalMoves(sq("a1")))
        assertEquals(emptySet(), Board.parse("Aa1", shape("b2")).legalMoves(sq("a1")))
        // The knight jumps over a hole, but does not stop on one.
        assertEquals(squares("b3", "c2"), Board.parse("Ca1", shape("a2", "b1")).legalMoves(sq("a1")))
        assertEquals(squares("c2"), Board.parse("Ca1", shape("b3")).legalMoves(sq("a1")))
        // The king and the pawn do not step into a hole.
        assertEquals(squares("b2", "b1"), Board.parse("Ra1", shape("a2")).legalMoves(sq("a1")))
        assertEquals(emptySet(), Board.parse("Pa1", shape("a2")).legalMoves(sq("a1")))
        assertFailsWith<IllegalArgumentException> { Board.parse("Ta3", s) }
    }

    @Test
    fun `GUIA 10-29 holes only on 4x4, 2 at most`() {
        assertFailsWith<IllegalArgumentException> { BoardShape.of(3, setOf(sq("a1"))) }
        assertFailsWith<IllegalArgumentException> { shape("a1", "a2", "a3") }
        assertEquals(shape("a1", "b2"), shape("b2", "a1"))
        assertTrue(shape("a1") != BoardShape.LARGE)
        assertTrue(Board.parse("Tb1", shape("a1")) != Board.parse("Tb1", BoardShape.LARGE))
        assertEquals(0, Settings().holes)
        assertEquals(0, Settings(holes = 2).newGameConfig().holeCount)
        assertEquals(2, config(2).holeCount)
        assertEquals(2, SettingsFormat.decode("""{"holes": 7}""").holes)
    }

    @Test
    fun `GUIA 10-29 the seed draws the holes and every game is solvable`() {
        val seen = HashSet<Set<Square>>()
        for (count in 1..2) for (seed in 1L..12L) {
            val game = GameGenerator.generate(seed, config(count))
            assertEquals(count, game.shape.holes.size, "seed $seed")
            assertEquals(game, GameGenerator.generate(seed, config(count)))
            seen += game.shape.holes
            val start = game.challenges.first().start
            assertTrue(start.occupied.keys.none { it in game.shape.holes })
            // GUIA 4: no piece is stuck on the empty board.
            assertTrue(start.occupied.all { (square, type) -> !game.shape.isStuck(type, square) })
            for (c in game.challenges) assertEquals(c.minMoves, Solver.solve(c.start, c.target)?.moves?.size)
        }
        assertTrue(seen.size > 10, "$seen")
    }

    @Test
    fun `GUIA 8 the save keeps the holes and rejects a wrong list`() {
        val saved = SavedGame.start(GameGenerator.generate(3L, config(2)))
        val text = SaveFormat.encode(saved)
        val holes = saved.shape.holes.sortedBy { it.index }.joinToString(" ")
        assertTrue("\"holes\":\"$holes\"" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        SaveFormat.restore(SaveFormat.decode(text))
        fun with(value: String) = text.replace("\"holes\":\"$holes\"", "\"holes\":\"$value\"")
        val occupied = saved.firstBoard.occupied.keys.first()
        for (wrong in listOf("$occupied", "a1 a1", "z9", "a1 a2 a3", "")) assertFailsWith<SaveException>(wrong) { SaveFormat.decode(with(wrong)) }
        // Holes need the 4x4 board.
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"size\":\"4x4\",", "").replace(",\"size\":\"4x4\"", "")) }
    }
}
