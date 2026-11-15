package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class NoCapturesTest {
    @Test
    fun `GUIA 3 king cannot move to an occupied square`() {
        assertEquals(squares("a2", "b1"), board("Ra1 Tb2").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 knight cannot move to an occupied square`() {
        assertEquals(squares("c2"), board("Ca1 Ab3").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 sliding pieces never include the blocking square`() {
        assertFalse(sq("a3") in board("Ta1 Ca3").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 moving to an occupied square is rejected`() {
        val b = board("Ta1 Ca2")
        assertFailsWith<IllegalArgumentException> { b.move(sq("a1"), sq("a2")) }
    }
}
