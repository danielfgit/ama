package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 9: the song loops only without a dedication; the personal song (with ama.dedication) plays once. */
class SongLoopTest {
    @Test
    fun withoutDedicationTheSongLoops() {
        assertTrue(songLoops(""))
        assertTrue(songLoops("   "))
    }

    @Test
    fun withDedicationTheSongPlaysOnce() {
        assertFalse(songLoops("Para ti"))
    }
}
