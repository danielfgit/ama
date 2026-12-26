package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class QueenMovesTest {
    @Test
    fun `GUIA 3 queen in the centre reaches every other square`() {
        assertEquals(BoardShape.SMALL.squares - sq("b2"), board("Db2").legalMoves(sq("b2")))
    }

    @Test
    fun `GUIA 3 queen in the corner combines rook and bishop moves`() {
        assertEquals(
            squares("a2", "a3", "b1", "c1", "b2", "c3"),
            board("Da1").legalMoves(sq("a1")),
        )
    }

    @Test
    fun `GUIA 3 queen on an edge`() {
        assertEquals(
            squares("a1", "c1", "b2", "b3", "a2", "c2"),
            board("Db1").legalMoves(sq("b1")),
        )
    }
}
