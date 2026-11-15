package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class RookMovesTest {
    @Test
    fun `GUIA 3 rook slides along row and column from the corner`() {
        assertEquals(
            squares("a2", "a3", "b1", "c1"),
            board("Ta1").legalMoves(sq("a1")),
        )
    }

    @Test
    fun `GUIA 3 rook slides 4 squares from the centre`() {
        assertEquals(
            squares("b1", "b3", "a2", "c2"),
            board("Tb2").legalMoves(sq("b2")),
        )
    }
}
