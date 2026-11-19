package app.zor.ama

import app.zor.ama.core.PieceColor
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** GUIA.md section 1: a1 is at the bottom left, row 3 at the top. */
class BoardViewTest {
    @Test
    fun topScreenRowIsRow3AndBottomIsRow1() {
        assertEquals(Square.parse("a3"), squareAt(displayRow = 0, col = 0))
        assertEquals(Square.parse("c3"), squareAt(displayRow = 0, col = 2))
        assertEquals(Square.parse("a1"), squareAt(displayRow = 2, col = 0))
        assertEquals(Square.parse("c1"), squareAt(displayRow = 2, col = 2))
    }

    @Test
    fun a1IsDarkAndSquaresAlternate() {
        assertTrue(isDarkSquare(Square.parse("a1")))
        assertFalse(isDarkSquare(Square.parse("b1")))
        assertFalse(isDarkSquare(Square.parse("a2")))
        assertTrue(isDarkSquare(Square.parse("b2")))
    }

    @Test
    fun whiteAndBlackPiecesUseDifferentColours() {
        assertNotEquals(BoardColors.piecesOf(PieceColor.WHITE), BoardColors.piecesOf(PieceColor.BLACK))
    }
}
