package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 7: when the clock runs. */
class ClockRuleTest {
    @Test
    fun `GUIA 7 the clock runs with the challenge being played and the app visible`() {
        assertTrue(ClockRule.runs(playing = true, visible = true, explaining = false))
    }

    @Test
    fun `GUIA 7 the clock stops with the challenge solved or the game over`() {
        assertFalse(ClockRule.runs(playing = false, visible = true, explaining = false))
    }

    @Test
    fun `GUIA 7 the clock stops with the app in the background or closed`() {
        assertFalse(ClockRule.runs(playing = true, visible = false, explaining = false))
    }

    @Test
    fun `GUIA 7 the clock stops while the explanation of the first steps shows`() {
        assertFalse(ClockRule.runs(playing = true, visible = true, explaining = true))
    }
}
