package app.zor.ama

import java.io.File
import kotlin.test.Test

/** The desktop player never throws, also on a PC with no audio device (as a test machine can be). */
class DesktopSoundPlayerTest {
    @Test
    fun playingAndStoppingNeverThrows() {
        val player = DesktopSoundPlayer()
        for (sound in Sound.entries) player.play(sound)
        val wav = File("src/commonMain/composeResources/files/presentacion.wav").readBytes()
        player.startMusic(wav, loop = true)
        player.startMusic(wav, loop = false)
        player.stopMusic()
        player.stopMusic()
        player.startMusic(byteArrayOf(1, 2, 3), loop = true)
        player.stopMusic()
    }

    @Test
    fun theSongIsAValidWavInALoopableSize() {
        val wav = File("src/commonMain/composeResources/files/presentacion.wav").readBytes()
        val stream = javax.sound.sampled.AudioSystem.getAudioInputStream(wav.inputStream())
        kotlin.test.assertEquals(1, stream.format.channels)
        kotlin.test.assertTrue(stream.frameLength > 0)
    }
}
