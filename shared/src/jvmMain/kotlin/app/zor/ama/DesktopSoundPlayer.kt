package app.zor.ama

import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

/**
 * Sound on desktop with `javax.sound.sampled`, which comes with the JDK. Every call catches its errors: a PC without
 * an audio device (or a busy one) must not stop the game.
 */
class DesktopSoundPlayer : SoundPlayer {
    private val clips = HashMap<Sound, Clip?>()
    private var music: Clip? = null

    override fun play(sound: Sound) {
        try {
            val clip = clips.getOrPut(sound) { open(sound) } ?: return
            clip.stop()
            clip.framePosition = 0
            clip.start()
        } catch (e: Exception) {
            // Silent.
        }
    }

    override fun startMusic(wav: ByteArray, loop: Boolean) {
        if (music != null) return
        try {
            val clip = AudioSystem.getClip()
            clip.open(AudioSystem.getAudioInputStream(ByteArrayInputStream(wav)))
            if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY) else clip.start()
            music = clip
        } catch (e: Exception) {
            // Silent.
        }
    }

    override fun stopMusic() {
        val clip = music ?: return
        music = null
        try {
            clip.stop()
            clip.close()
        } catch (e: Exception) {
            // Silent.
        }
    }

    private fun open(sound: Sound): Clip? = try {
        val pcm = SoundBank.pcm(sound).samples
        val bytes = ByteArray(pcm.size * 2)
        for (i in pcm.indices) {
            // Little endian, signed 16 bit.
            bytes[2 * i] = pcm[i].toInt().toByte()
            bytes[2 * i + 1] = (pcm[i].toInt() shr 8).toByte()
        }
        val format = AudioFormat(SoundBank.SAMPLE_RATE.toFloat(), 16, 1, true, false)
        AudioSystem.getClip().also { it.open(format, bytes, 0, bytes.size) }
    } catch (e: Exception) {
        null
    }
}
