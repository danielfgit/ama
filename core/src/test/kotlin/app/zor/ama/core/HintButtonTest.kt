package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 31: the hint button while a soft hint mark is on. */
class HintButtonTest {
    @Test
    fun `GUIA 10-31 with the piece marked the button says Mover`() {
        assertEquals("Pista", HintButton.text(marking = false))
        assertEquals("Mover", HintButton.text(marking = true))
    }

    @Test
    fun `GUIA 10-31 with the piece marked the button has the orange frame of the piece`() {
        assertEquals(HintFrame.MARKED, HintButton.frame(marking = true, stuck = false))
        // The mark wins over the gold frame of a stuck player (improvement 8).
        assertEquals(HintFrame.MARKED, HintButton.frame(marking = true, stuck = true))
    }
}
