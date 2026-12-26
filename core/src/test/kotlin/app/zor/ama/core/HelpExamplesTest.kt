package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 3 and section 10, improvement 27: the mini boards of the help screen come from the real rules. */
class HelpExamplesTest {
    private fun assertMarks(example: HelpExample, type: PieceType, at: String, vararg expected: String) {
        assertEquals(type, example.board.pieceAt(sq(at)), "the piece of the example")
        assertEquals(sq(at), example.piece)
        assertEquals(squares(*expected), example.targets)
    }

    @Test
    fun `GUIA 10-27 each piece marks the squares its sentence names`() {
        assertMarks(HelpExamples.KING, PieceType.KING, "b2", "a1", "a2", "a3", "b1", "b3", "c1", "c2", "c3")
        assertMarks(HelpExamples.QUEEN, PieceType.QUEEN, "a1", "a2", "a3", "b1", "c1", "b2", "c3")
        assertMarks(HelpExamples.ROOK, PieceType.ROOK, "a1", "a2", "a3", "b1", "c1")
        assertMarks(HelpExamples.BISHOP, PieceType.BISHOP, "b2", "a1", "c1", "a3", "c3")
        assertMarks(HelpExamples.KNIGHT, PieceType.KNIGHT, "a1", "b3", "c2")
        assertMarks(HelpExamples.PAWN, PieceType.PAWN, "b2", "b1", "b3")
        assertEquals(PieceType.entries, HelpExamples.PIECES.map { it.type })
        assertTrue(HelpExamples.PIECES.all { it.board.shape == BoardShape.SMALL })
    }

    @Test
    fun `GUIA 3 the knight cannot move in the centre of 3x3`() {
        // The help says so (improvement 27): the example puts it in a corner instead.
        assertEquals(emptySet(), Board.parse("Cb2").legalMoves(sq("b2")))
    }

    @Test
    fun `GUIA 3 and 10-27 a rook does not capture and does not jump`() {
        val example = HelpExamples.BLOCKED_ROOK
        assertMarks(example, PieceType.ROOK, "a1", "a2", "a3")
        assertEquals(PieceType.BISHOP, example.board.pieceAt(sq("b1")))
        // Neither the square of the bishop nor the one behind it.
        assertTrue(sq("b1") !in example.targets && sq("c1") !in example.targets)
    }

    @Test
    fun `GUIA 3 and 10-27 a rook does not cross a hole and a knight jumps over it`() {
        val rook = HelpExamples.HOLE_ROOK
        val knight = HelpExamples.HOLE_KNIGHT
        for (example in listOf(rook, knight)) {
            assertEquals(4, example.board.shape.side)
            assertEquals(squares("b2"), example.board.shape.holes)
        }
        assertMarks(rook, PieceType.ROOK, "b4", "a4", "c4", "d4", "b3")
        assertTrue(sq("b1") !in rook.targets)
        assertMarks(knight, PieceType.KNIGHT, "b1", "a3", "c3", "d2")
    }

    @Test
    fun `GUIA 3 no example marks an occupied square or a hole`() {
        for (example in HelpExamples.ALL) {
            assertTrue(example.targets.isNotEmpty(), "${example.board}")
            assertTrue(example.targets.none { example.board.pieceAt(it) != null }, "${example.board}")
            assertTrue(example.targets.all { it in example.board.shape }, "${example.board}")
        }
    }
}
