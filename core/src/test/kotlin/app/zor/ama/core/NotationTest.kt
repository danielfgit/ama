package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Notation (GUIA.md section 9). */
class NotationTest {
    @Test
    fun `long notation round trips (GUIA 9)`() {
        val move = Move(sq("a1"), sq("c2"))
        assertEquals("a1-c2", move.toString())
        assertEquals(move, Move.parse("a1-c2"))
        for (from in BoardShape.SMALL.squares) for (to in BoardShape.SMALL.squares) {
            assertEquals(Move(from, to), Move.parse(Move(from, to).toString()))
        }
    }

    @Test
    fun `invalid long notation is rejected (GUIA 9)`() {
        for (text in listOf("", "a1", "a1c2", "a1-c", "a1-e2", "a0-b1", "A1-c2", "a1_c2", "a1-c22")) {
            assertFailsWith<IllegalArgumentException>("'$text' should be invalid") { Move.parse(text) }
        }
    }

    @Test
    fun `algebraic notation is piece letter plus destination (GUIA 9)`() {
        // Example challenge of the original document. The rook on a1 can only go to b1.
        val board = EXAMPLE_CHALLENGE
        assertEquals("Tb1", Move(sq("a1"), sq("b1")).toAlgebraic(board))
        assertEquals("Dc2", Move(sq("b3"), sq("c2")).toAlgebraic(board))
    }

    @Test
    fun `algebraic notation adds the column when two identical pieces reach the same square (GUIA 9)`() {
        val board = board("Ta1 Tc1 Ab3 Ca3 Rc3")
        assertEquals("Tab1", Move(sq("a1"), sq("b1")).toAlgebraic(board))
        assertEquals("Tcb1", Move(sq("c1"), sq("b1")).toAlgebraic(board))
    }

    @Test
    fun `algebraic notation adds the row when the identical pieces share a column (GUIA 9)`() {
        val board = board("Ta1 Ta3 Rc3 Dc1 Cb2")
        assertEquals("T1a2", Move(sq("a1"), sq("a2")).toAlgebraic(board))
        assertEquals("T3a2", Move(sq("a3"), sq("a2")).toAlgebraic(board))
    }

    @Test
    fun `algebraic notation needs a legal move (GUIA 3)`() {
        val board = EXAMPLE_CHALLENGE
        assertFailsWith<IllegalArgumentException> { Move(sq("c3"), sq("b1")).toAlgebraic(board) } // empty origin
        assertFailsWith<IllegalArgumentException> { Move(sq("a1"), sq("a3")).toAlgebraic(board) } // blocked rook
    }
}
