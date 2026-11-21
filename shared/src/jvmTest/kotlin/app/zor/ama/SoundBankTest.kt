package app.zor.ama

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 9: the sounds are made in code. */
class SoundBankTest {
    @Test
    fun everySoundHasSamples() {
        for (sound in Sound.entries) assertTrue(SoundBank.pcm(sound).samples.isNotEmpty(), "$sound")
    }

    @Test
    fun theSameSoundIsAlwaysTheSame() {
        for (sound in Sound.entries) {
            assertEquals(SoundBank.pcm(sound), Pcm(SoundBank.pcm(sound).samples.copyOf()), "$sound")
        }
    }

    @Test
    fun noSoundClipsAndEveryOneIsAudible() {
        for (sound in Sound.entries) {
            val peak = SoundBank.pcm(sound).samples.maxOf { abs(it.toInt()) }
            assertTrue(peak < Short.MAX_VALUE * 0.7, "$sound is too loud: $peak")
            assertTrue(peak > Short.MAX_VALUE * 0.1, "$sound is too quiet: $peak")
        }
    }

    @Test
    fun aSoundStartsAndEndsAtSilenceSoItDoesNotClick() {
        for (sound in Sound.entries) {
            val s = SoundBank.pcm(sound).samples
            assertTrue(abs(s.first().toInt()) < 500, "$sound start")
            assertTrue(abs(s.last().toInt()) < 500, "$sound end")
        }
    }

    @Test
    fun theDurationsGrowWithTheImportanceOfTheSound() {
        val ms = Sound.entries.associateWith { SoundBank.pcm(it).millis }
        assertTrue(ms.getValue(Sound.MOVE) < 150, "a move is short")
        assertTrue(ms.getValue(Sound.SOLVED) < ms.getValue(Sound.SOLVED_THREE_STARS))
        assertTrue(ms.getValue(Sound.SOLVED_THREE_STARS) < ms.getValue(Sound.FINISHED))
        assertTrue(ms.getValue(Sound.FINISHED) < 3000)
    }

    @Test
    fun theSoundsAreDifferent() {
        val all = Sound.entries.map { SoundBank.pcm(it) }
        assertEquals(all.size, all.toSet().size)
        assertNotEquals(SoundBank.pcm(Sound.SOLVED), SoundBank.pcm(Sound.SOLVED_THREE_STARS))
    }

    @Test
    fun theSoundsOfTheTime() {
        // GUIA.md section 10, improvement 10: a short tic and a sound of failing, lower than the happy ones.
        val ms = Sound.entries.associateWith { SoundBank.pcm(it).millis }
        assertTrue(ms.getValue(Sound.TICK) < 100, "a tic is very short")
        assertTrue(ms.getValue(Sound.TIME_UP) > ms.getValue(Sound.ILLEGAL), "failing is longer than an illegal tap")
        assertTrue(ms.getValue(Sound.TIME_UP) < ms.getValue(Sound.FINISHED))
        assertNotEquals(SoundBank.pcm(Sound.TICK), SoundBank.pcm(Sound.MOVE))
    }
}
