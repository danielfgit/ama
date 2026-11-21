package app.zor.ama

import app.zor.ama.core.Medal
import kotlin.test.Test
import kotlin.test.assertEquals

/** The text of the Medallas screen (GUIA.md section 10, improvement 11). */
class MedalsScreenTest {
    @Test
    fun theCountSaysHowManyMedalsAreEarnedOfAll() {
        assertEquals("0 de ${Medal.entries.size} medallas", medalCountText(0))
        assertEquals("4 de 16 medallas", medalCountText(4))
    }
}
