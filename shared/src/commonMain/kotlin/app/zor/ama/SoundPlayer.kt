package app.zor.ama

/**
 * Plays the sounds (GUIA.md section 10, improvement 9). An interface in `commonMain` with one implementation per
 * platform, passed to [App], because Android needs a `Context`. It never throws: with no audio device it is silent.
 * It does not know the Sound option: the caller asks it only when Sound is on.
 */
interface SoundPlayer {
    /** Plays [sound] now. A sound of the same kind that is still playing starts again. */
    fun play(sound: Sound)

    /** Makes [wav] ready for [startMusic]. It can take a while: call it away from the main thread. */
    fun prepareMusic(wav: ByteArray) = Unit

    /** Plays the song of the presentation. [wav] is a WAV file. [loop]: true repeats it until [stopMusic], false plays it once. Does nothing if it already plays. */
    fun startMusic(wav: ByteArray, loop: Boolean)

    /** Stops the song. Does nothing if it is not playing. */
    fun stopMusic()
}

/** A player that plays nothing: the default of [App], tests and previews. */
object SilentSoundPlayer : SoundPlayer {
    override fun play(sound: Sound) = Unit

    override fun startMusic(wav: ByteArray, loop: Boolean) = Unit

    override fun stopMusic() = Unit
}
