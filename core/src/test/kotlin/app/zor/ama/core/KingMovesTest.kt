package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

class KingMovesTest {
    @Test
    fun `GUIA 3 king moves one square from the corner`() {
        assertEquals(squares("a2", "b1", "b2"), board("Ra1").legalMoves(sq("a1")))
    }

    @Test
    fun `GUIA 3 king moves one square from the edge`() {
        assertEquals(squares("a1", "a2", "b2", "c1", "c2"), board("Rb1").legalMoves(sq("b1")))
    }

    @Test
    fun `GUIA 3 king reaches all 8 neighbours from the centre`() {
        assertEquals(
            Square.ALL - sq("b2"),
            board("Rb2").legalMoves(sq("b2")),
        )
    }
}
