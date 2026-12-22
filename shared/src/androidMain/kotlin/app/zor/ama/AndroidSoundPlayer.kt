package app.zor.ama

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import java.io.File

/**
 * Sound on Android. The short sounds are PCM in a static [AudioTrack]; the song is a [MediaPlayer] on a file in the
 * cache (it cannot read from memory). Sound follows the media volume. Every call catches its errors, so a device
 * with no audio never stops the game.
 */
class AndroidSoundPlayer(private val context: Context) : SoundPlayer {
    private val tracks = HashMap<Sound, AudioTrack?>()
    private var music: MediaPlayer? = null
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private var released = false

    /**
     * Frees the song and every [AudioTrack]. The activity calls it in `onDestroy`, so a turn of the phone does not leave
     * the tracks of the old player in memory. After it, the player is silent.
     */
    fun release() {
        released = true
        stopMusic()
        for (track in tracks.values) {
            try {
                track?.release()
            } catch (e: Exception) {
                // Silent.
            }
        }
        tracks.clear()
    }

    override fun play(sound: Sound) {
        if (released) return
        try {
            val track = tracks.getOrPut(sound) { open(sound) } ?: return
            track.stop()
            track.reloadStaticData()
            track.play()
        } catch (e: Exception) {
            // Silent.
        }
    }

    private val songFile = File(context.cacheDir, "presentacion.wav")

    /** The song that is in [songFile] since this player exists. */
    @Volatile
    private var prepared: ByteArray? = null

    override fun prepareMusic(wav: ByteArray) {
        songFile.writeBytes(wav)
        prepared = wav
    }

    override fun startMusic(wav: ByteArray, loop: Boolean) {
        if (released || music != null) return
        try {
            if (prepared !== wav) prepareMusic(wav)
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            player.setDataSource(songFile.path)
            player.isLooping = loop
            player.prepare()
            player.start()
            music = player
        } catch (e: Exception) {
            music = null
        }
    }

    override fun stopMusic() {
        val player = music ?: return
        music = null
        try {
            player.stop()
        } catch (e: Exception) {
            // Silent.
        }
        player.release()
    }

    private fun open(sound: Sound): AudioTrack? = try {
        val pcm = SoundBank.pcm(sound).samples
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SoundBank.SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track
    } catch (e: Exception) {
        null
    }
}
