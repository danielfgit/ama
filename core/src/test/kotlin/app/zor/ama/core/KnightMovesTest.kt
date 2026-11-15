package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class KnightMovesTest {
    @Test
    fun `GUIA 3 knight from the corner jumps in L`() {
        assertEquals(squares("b3", "c2"), board("Ca1").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 knight from the edge has two moves`() {
        assertEquals(squares("a3", "c3"), board("Cb1").legalMoves(sq("b1")))
    }

    @Test
    fun `GUIA 3 knight in the centre has no moves`() {
        assertEquals(emptySet(), board("Cb2").legalMoves(sq("b2")))
    }
}
