package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 9: only ama.dedication makes the personal build; then the song plays once per launch, else it loops. */
class PersonalBuildTest {
    @Test
    fun onlyADedicationMakesThePersonalBuild() {
        assertFalse(isPersonalBuild(""))
        assertFalse(isPersonalBuild("   "))
        assertTrue(isPersonalBuild("Para ti"))
    }

    @Test
    fun withoutDedicationTheSongStartsEveryTime() {
        assertTrue(songStarts(loop = true, played = false))
        assertTrue(songStarts(loop = true, played = true))
    }

    @Test
    fun withDedicationTheSongPlaysOncePerLaunch() {
        assertTrue(songStarts(loop = false, played = false))
        assertFalse(songStarts(loop = false, played = true))
    }
}
