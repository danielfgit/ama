package app.zor.ama

import app.zor.ama.core.PieceColor
import app.zor.ama.core.PieceType
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.luminance

/** GUIA.md section 1: a1 is at the bottom left, row 3 at the top. */
class BoardViewTest {
    @Test
    fun theScreenReaderSaysTheSpanishNameOfThePiece() {
        // GUIA.md section 10, improvement 20: the pieces are read in Spanish, never by their internal name.
        assertEquals("Rey en b2", pieceDescription(PieceType.KING, Square.parse("b2"), placed = false))
        assertEquals("Caballo en a1, en su sitio", pieceDescription(PieceType.KNIGHT, Square.parse("a1"), placed = true))
        assertEquals(
            listOf("Rey", "Dama", "Torre", "Alfil", "Caballo", "Peón"),
            PieceType.entries.map { pieceDescription(it, Square.parse("a1"), placed = false).substringBefore(" en ") },
        )
    }

    @Test
    fun topScreenRowIsRow3AndBottomIsRow1() {
        assertEquals(Square.parse("a3"), squareAt(displayRow = 0, col = 0))
        assertEquals(Square.parse("c3"), squareAt(displayRow = 0, col = 2))
        assertEquals(Square.parse("a1"), squareAt(displayRow = 2, col = 0))
        assertEquals(Square.parse("c1"), squareAt(displayRow = 2, col = 2))
    }

    @Test
    fun theFingerPositionGivesTheSquareUnderIt() {
        // GUIA.md section 6, drag: the drop square follows the orientation of section 1.
        val size = IntSize(300, 300)
        assertEquals(Square.parse("a3"), squareAtPosition(Offset(10f, 10f), size))
        assertEquals(Square.parse("b2"), squareAtPosition(Offset(150f, 150f), size))
        assertEquals(Square.parse("c1"), squareAtPosition(Offset(299f, 299f), size))
        assertEquals(Square.parse("a1"), squareAtPosition(Offset(0f, 250f), size))
        assertNull(squareAtPosition(Offset(-1f, 150f), size))
        assertNull(squareAtPosition(Offset(150f, 300f), size))
        assertNull(squareAtPosition(Offset(10f, 10f), IntSize.Zero))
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

    private fun contrast(a: Color, b: Color): Float {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }

    /** Elderly players: each piece must stand out from both square colours (WCAG minimum 3:1 for graphics). */
    @Test
    fun everyPieceColourStandsOutOnLightAndDarkSquares() {
        for (color in PieceColor.entries) {
            val fill = BoardColors.piecesOf(color)
            val outline = BoardColors.outlineOf(color)
            for (square in listOf(BoardColors.LightSquare, BoardColors.DarkSquare)) {
                val best = maxOf(contrast(fill, square), contrast(outline, square))
                assertTrue(best >= 3f, "$color piece on $square: contrast $best")
            }
        }
    }
}
