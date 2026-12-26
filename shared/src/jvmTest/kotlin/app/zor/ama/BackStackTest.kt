package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 39: Esc goes back, and the last screen answers first. */
class BackStackTest {
    @Test
    fun withoutHandlersBackDoesNothing() {
        assertFalse(BackStack().back())
    }

    @Test
    fun theLastHandlerAnswersFirst() {
        val stack = BackStack()
        val calls = ArrayList<String>()
        val first: () -> Unit = { calls.add("first") }
        val second: () -> Unit = { calls.add("second") }
        stack.push(first)
        stack.push(second)
        assertTrue(stack.back())
        stack.remove(second)
        assertTrue(stack.back())
        assertEquals(listOf("second", "first"), calls)
    }

    @Test
    fun aRemovedHandlerNoLongerAnswers() {
        val stack = BackStack()
        val handler: () -> Unit = { error("must not run") }
        stack.push(handler)
        stack.remove(handler)
        assertFalse(stack.back())
    }
}
