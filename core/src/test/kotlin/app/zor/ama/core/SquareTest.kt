package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SquareTest {
    @Test
    fun `GUIA 1 board has 9 squares`() {
        assertEquals(9, Square.ALL.size)
    }

    @Test
    fun `GUIA 1 a1 is bottom left and c3 top right`() {
        assertEquals(0, sq("a1").col)
        assertEquals(0, sq("a1").row)
        assertEquals(2, sq("c3").col)
        assertEquals(2, sq("c3").row)
    }

    @Test
    fun `GUIA 1 square prints as column letter and row number`() {
        assertEquals("b2", Square(1, 1).toString())
        assertEquals("c1", Square(2, 0).toString())
    }

    @Test
    fun `GUIA 1 squares outside a-c and 1-3 are rejected`() {
        assertFailsWith<IllegalArgumentException> { Square.parse("d1") }
        assertFailsWith<IllegalArgumentException> { Square.parse("a4") }
        assertFailsWith<IllegalArgumentException> { Square.parse("a0") }
        assertFailsWith<IllegalArgumentException> { Square(3, 0) }
        assertFailsWith<IllegalArgumentException> { Square(0, -1) }
    }

    @Test
    fun `index numbers the squares row by row from a1 and at is its inverse`() {
        assertEquals(0, sq("a1").index)
        assertEquals(2, sq("c1").index)
        assertEquals(3, sq("a2").index)
        assertEquals(8, sq("c3").index)
        for (i in 0 until Square.CELLS) assertEquals(i, Square.at(i).index)
        for (square in Square.ALL) assertEquals(square, Square.at(square.index))
    }

    @Test
    fun `the saved board order does not depend on the order of ALL`() {
        // The packed board and the move order use the index, so the index must be fixed by the square itself.
        assertEquals((0 until Square.CELLS).map { Square.at(it) }, Square.ALL.sortedBy { it.index })
        assertEquals(Square.ALL.size, Square.ALL.map { it.index }.toSet().size)
    }

    @Test
    fun `at rejects an index outside the board`() {
        assertFailsWith<IllegalArgumentException> { Square.at(-1) }
        assertFailsWith<IllegalArgumentException> { Square.at(Square.CELLS) }
    }

    @Test
    fun `indexOrNull gives null outside the board`() {
        assertEquals(4, Square.indexOrNull(1, 1))
        assertEquals(null, Square.indexOrNull(3, 0))
        assertEquals(null, Square.indexOrNull(0, -1))
    }
}
