package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 15: a piece of the Juego is in place if the Reto has a piece of the same type there. */
class PlacedSquaresTest {
    @Test
    fun aPieceOfTheSameTypeOnTheSameSquareIsInPlace() {
        val juego = board("Ta1 Ca2 Ab2 Db3 Rc1")
        val reto = board("Ta1 Cc2 Aa3 Db3 Rb1")
        assertEquals(squares("a1", "b3"), juego.placedSquares(reto))
    }

    @Test
    fun aPieceOfAnotherTypeIsNotInPlace() {
        assertTrue(board("Ta1").placedSquares(board("Ca1")).isEmpty())
    }

    @Test
    fun anEmptySquareIsNeverMarked() {
        // c3 is empty on both boards: nothing to mark.
        assertEquals(squares("a1"), board("Ta1").placedSquares(board("Ta1")))
        assertTrue(board("").placedSquares(board("Ta1")).isEmpty())
    }

    @Test
    fun twoPiecesOfTheSameTypeAreInterchangeable() {
        // GUIA.md section 4: the rook on a1 and the rook on b1 are the same for the challenge.
        val juego = board("Ta1 Tb1 Rc3")
        val reto = board("Tb1 Ta1 Rc2")
        assertEquals(squares("a1", "b1"), juego.placedSquares(reto))
    }

    @Test
    fun theSolvedBoardHasEveryPieceInPlace() {
        val all = EXAMPLE_CHALLENGE.placedSquares(EXAMPLE_CHALLENGE)
        assertEquals(5, all.size)
    }
}
