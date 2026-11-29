package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SquareTest {
    @Test
    fun `GUIA 1 a 3x3 board has 9 squares and a 4x4 board has 16`() {
        assertEquals(9, BoardShape.SMALL.squares.size)
        assertEquals(16, BoardShape.LARGE.squares.size)
        assertEquals(BoardShape.SMALL, BoardShape.of(3))
        assertFailsWith<IllegalArgumentException> { BoardShape.of(5) }
    }

    @Test
    fun `GUIA 1 a1 is bottom left and d4 top right`() {
        assertEquals(0, sq("a1").col)
        assertEquals(0, sq("a1").row)
        assertEquals(3, sq("d4").col)
        assertEquals(3, sq("d4").row)
    }

    @Test
    fun `GUIA 1 square prints as column letter and row number`() {
        assertEquals("b2", Square(1, 1).toString())
        assertEquals("c1", Square(2, 0).toString())
    }

    @Test
    fun `GUIA 1 squares outside a-d and 1-4 are rejected`() {
        assertFailsWith<IllegalArgumentException> { Square.parse("e1") }
        assertFailsWith<IllegalArgumentException> { Square.parse("a5") }
        assertFailsWith<IllegalArgumentException> { Square.parse("a0") }
        assertFailsWith<IllegalArgumentException> { Square(4, 0) }
        assertFailsWith<IllegalArgumentException> { Square(0, -1) }
        // A square of 4x4 only is not on a 3x3 board.
        assertEquals(false, sq("d1") in BoardShape.SMALL)
        assertEquals(true, sq("d1") in BoardShape.LARGE)
    }

    @Test
    fun `index numbers the squares row by row from a1 and at is its inverse`() {
        assertEquals(0, sq("a1").index)
        assertEquals(2, sq("c1").index)
        assertEquals(4, sq("a2").index)
        assertEquals(15, sq("d4").index)
        for (i in 0 until Square.MAX_CELLS) assertEquals(i, Square.at(i).index)
    }

    @Test
    fun `the squares of a board are in index order`() {
        // The move order uses the index, and the draw of the first board uses the order of the squares.
        for (shape in listOf(BoardShape.SMALL, BoardShape.LARGE)) {
            assertEquals(shape.squares.sortedBy { it.index }, shape.squares.toList())
        }
        assertEquals(listOf("a1", "b1", "c1", "a2", "b2", "c2", "a3", "b3", "c3"), BoardShape.SMALL.squares.map { it.toString() })
    }

    @Test
    fun `at rejects an index outside the board`() {
        assertFailsWith<IllegalArgumentException> { Square.at(-1) }
        assertFailsWith<IllegalArgumentException> { Square.at(Square.MAX_CELLS) }
    }
}
