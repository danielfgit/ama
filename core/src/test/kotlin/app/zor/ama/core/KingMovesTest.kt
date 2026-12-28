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
    fun `king moves are listed in a fixed order, because the BFS and the seeds depend on it`() {
        // Order of Board.RAYS: right, left, up, down, then the four diagonals. Changing it changes the games of many seeds.
        assertEquals(listOf("b1", "a2", "b2"), board("Ra1").legalMoves(sq("a1")).map { it.toString() })
        assertEquals(
            listOf("c2", "a2", "b3", "b1", "c3", "c1", "a3", "a1"),
            board("Rb2").legalMoves(sq("b2")).map { it.toString() },
        )
    }

    @Test
    fun `GUIA 3 king reaches all 8 neighbours from the centre`() {
        assertEquals(
            BoardShape.SMALL.squares - sq("b2"),
            board("Rb2").legalMoves(sq("b2")),
        )
    }
}
