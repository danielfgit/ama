package app.zor.ama

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 39: the bar and the keys of the scroll on desktop. */
class ScrollSupportTest {
    @Test
    fun withoutExtraContentThereIsNoBar() {
        assertNull(thumbOfScroll(0, 0, 800f, 36f))
        assertNull(thumbOfScroll(0, Int.MAX_VALUE, 800f, 36f))
        assertNull(thumbOf(0f, 1f, 800f, 36f))
    }

    @Test
    fun theBarIsLongerWhenMoreContentShows() {
        val half = assertNotNull(thumbOfScroll(0, 800, 800f, 36f))
        val tenth = assertNotNull(thumbOfScroll(0, 7200, 800f, 36f))
        assertEquals(400f, half.length)
        assertTrue(tenth.length < half.length)
    }

    @Test
    fun theBarNeverGetsShorterThanTheMinimum() {
        assertEquals(36f, assertNotNull(thumbOfScroll(0, 800_000, 800f, 36f)).length)
    }

    @Test
    fun theBarMovesFromTheTopToTheBottom() {
        assertEquals(0f, assertNotNull(thumbOfScroll(0, 800, 800f, 36f)).top)
        val end = assertNotNull(thumbOfScroll(800, 800, 800f, 36f))
        assertEquals(800f, end.top + end.length)
    }

    @Test
    fun theKeysScrollByLinePageOrToTheEdge() {
        assertEquals(56f, scrollStep(Key.DirectionDown, 56f, 1000f))
        assertEquals(-56f, scrollStep(Key.DirectionUp, 56f, 1000f))
        assertEquals(900f, scrollStep(Key.PageDown, 56f, 1000f))
        assertEquals(-900f, scrollStep(Key.PageUp, 56f, 1000f))
        assertEquals(SCROLL_EDGE, scrollStep(Key.MoveEnd, 56f, 1000f))
        assertEquals(-SCROLL_EDGE, scrollStep(Key.MoveHome, 56f, 1000f))
        assertNull(scrollStep(Key.A, 56f, 1000f))
    }

    @Test
    fun aListWithAllItemsPartlyVisibleStillHasABar() {
        fun thumb(atStart: Boolean, atEnd: Boolean) = thumbOfList(0, 0f, 5, 1100f, 5, 1000f, 36f, atStart, atEnd)
        assertNull(thumb(atStart = true, atEnd = true))
        assertEquals(0f, thumb(atStart = true, atEnd = false)!!.top)
        val end = thumb(atStart = false, atEnd = true)!!
        assertEquals(1000f, end.top + end.length, 0.5f)
    }
}
