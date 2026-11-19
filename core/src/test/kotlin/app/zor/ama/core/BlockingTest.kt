package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class BlockingTest {
    @Test
    fun `GUIA 3 rook cannot jump over a piece`() {
        // The king on b1 blocks the rook along row 1; the knight on a2 blocks the column.
        assertEquals(emptySet(), board("Ta1 Rb1 Ca2").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 rook stops before the blocker and cannot go past it`() {
        assertEquals(squares("a2", "b1"), board("Ta1 Ca3 Rc1").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 bishop cannot jump over a piece`() {
        assertEquals(squares("b2"), board("Aa1 Cc3").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 queen cannot jump over a piece`() {
        assertEquals(squares("a2", "a3", "b1", "c1"), board("Da1 Rb2").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 knight jumps over pieces`() {
        assertEquals(squares("b3", "c2"), board("Ca1 Rb1 Ta2 Ab2").legalMoves(sq("a1")))
    }
}
