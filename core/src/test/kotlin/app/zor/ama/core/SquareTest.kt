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
}
