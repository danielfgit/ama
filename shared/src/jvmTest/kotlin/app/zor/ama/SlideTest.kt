package app.zor.ama

import app.zor.ama.core.Board
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 9: a piece slides only when exactly one piece moved. */
class SlideTest {
    private val start = Board.parse("Ta1 Ca2 Ab2 Db3 Rc1")

    @Test
    fun oneMoveIsASlide() {
        val after = start.move(Square.parse("c1"), Square.parse("c2"))
        assertEquals(Slide(Square.parse("c1"), Square.parse("c2")), singleMove(start, after))
    }

    @Test
    fun anUndoSlidesBack() {
        val after = start.move(Square.parse("c1"), Square.parse("c2"))
        assertEquals(Slide(Square.parse("c2"), Square.parse("c1")), singleMove(after, start))
    }

    @Test
    fun theSameBoardHasNoSlide() {
        assertNull(singleMove(start, start))
    }

    @Test
    fun twoPiecesMovedHasNoSlide() {
        val after = start.move(Square.parse("c1"), Square.parse("c2")).move(Square.parse("b3"), Square.parse("c3"))
        assertNull(singleMove(start, after))
    }

    @Test
    fun anotherSetOfPiecesHasNoSlide() {
        // A new challenge: pieces change place and kind at once.
        assertNull(singleMove(start, Board.parse("Ra1 Db2 Tc3 Ac1 Ca3")))
    }
}
