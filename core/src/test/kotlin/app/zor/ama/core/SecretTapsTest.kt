package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 33: 7 taps in a row open the secret corner. */
class SecretTapsTest {
    /** Taps at [times] (milliseconds); the result of each one. */
    private fun SecretTaps.tapAll(times: List<Long>) = times.map { tap(it) }

    @Test
    fun `GUIA 10-33 the seventh tap opens the corner`() {
        val taps = SecretTaps()
        assertEquals(List(6) { false } + true, taps.tapAll((0L until 7L).map { it * 500 }))
    }

    @Test
    fun `GUIA 10-33 up to 2 s between two taps still counts`() {
        val taps = SecretTaps()
        assertTrue(taps.tapAll((0L until 7L).map { it * SecretTaps.MAX_GAP_MILLIS }).last())
    }

    @Test
    fun `GUIA 10-33 a longer pause starts the count again from that tap`() {
        val taps = SecretTaps()
        // 5 taps, a pause longer than 2 s, and 7 more: the corner opens at the 7th tap after the pause, not before.
        val before = (0L until 5L).map { it * 300 }
        val after = (0L until 7L).map { 1200 + SecretTaps.MAX_GAP_MILLIS + 1 + it * 300 }
        assertFalse(taps.tapAll(before).any { it })
        assertEquals(List(6) { false } + true, taps.tapAll(after))
    }

    @Test
    fun `GUIA 10-33 after opening the count starts again`() {
        val taps = SecretTaps()
        taps.tapAll((0L until 7L).map { it * 100 })
        assertEquals(0, taps.count)
        assertEquals(List(6) { false } + true, taps.tapAll((10L until 17L).map { it * 100 }))
    }

    @Test
    fun `GUIA 10-33 reset forgets the taps`() {
        val taps = SecretTaps()
        taps.tapAll((0L until 6L).map { it * 100 })
        taps.reset()
        assertFalse(taps.tap(700))
        assertEquals(1, taps.count)
    }

    @Test
    fun `GUIA 10-33 a clock that goes back starts the count again`() {
        val taps = SecretTaps()
        taps.tapAll(listOf(5000L, 5100L, 5200L))
        assertFalse(taps.tap(1000L))
        assertEquals(1, taps.count)
    }
}
