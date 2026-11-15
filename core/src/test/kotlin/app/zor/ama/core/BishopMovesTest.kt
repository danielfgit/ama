package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class BishopMovesTest {
    @Test
    fun `GUIA 3 bishop slides along the diagonal from the corner`() {
        assertEquals(squares("b2", "c3"), board("Aa1").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 bishop on an edge has two diagonal squares`() {
        assertEquals(squares("a2", "c2"), board("Ab1").legalMoves(sq("b1")))
    }

    @Test
    fun `GUIA 3 bishop in the centre reaches the 4 corners`() {
        assertEquals(squares("a1", "a3", "c1", "c3"), board("Ab2").legalMoves(sq("b2")))
    }
}
