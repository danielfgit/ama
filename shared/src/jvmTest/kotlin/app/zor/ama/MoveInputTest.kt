package app.zor.ama

import app.zor.ama.core.Board
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 6: tapping a piece highlights its legal squares; tapping a destination moves it. */
class MoveInputTest {
    private val board = Board.parse("Rb2 Da2 Tc2 Ab3 Cb1")
    private val legal = { from: Square -> board.legalMoves(from) }

    private fun sq(text: String) = Square.parse(text)

    @Test
    fun tappingAPieceWithMovesSelectsIt() {
        val from = sq("b2")
        val result = tap(null, from, board, legal)
        assertEquals(TapResult.Select(from, board.legalMoves(from)), result)
    }

    @Test
    fun tappingEmptySquareWithoutSelectionIsIgnored() {
        assertEquals(TapResult.Ignore, tap(null, sq("a1"), board, legal))
    }

    @Test
    fun tappingTheSelectedPieceDeselects() {
        val from = sq("b2")
        assertEquals(TapResult.Deselect, tap(from, from, board, legal))
    }

    @Test
    fun tappingAnotherPieceChangesTheSelection() {
        val other = sq("a2")
        val result = tap(sq("b2"), other, board, legal)
        assertEquals(TapResult.Select(other, board.legalMoves(other)), result)
    }

    @Test
    fun tappingADestinationMoves() {
        val from = sq("b2")
        val to = board.legalMoves(from).first()
        assertEquals(TapResult.Move(from, to), tap(from, to, board, legal))
    }

    @Test
    fun tappingAnIllegalEmptySquareDeselects() {
        // The king on a1 reaches a2, b1 and b2 but not a3.
        val kingBoard = Board.parse("Ra1 Dc3 Tc2 Ab3 Cc1")
        val from = sq("a1")
        val illegal = sq("a3")
        assertEquals(TapResult.Deselect, tap(from, illegal, kingBoard) { kingBoard.legalMoves(it) })
    }

    @Test
    fun tappingAPieceWithoutMovesDoesNotSelectIt() {
        val noMoves = { _: Square -> emptySet<Square>() }
        assertEquals(TapResult.Ignore, tap(null, sq("b2"), board, noMoves))
    }
}
