package app.zor.ama

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** The sounds of the game (GUIA.md section 10, improvement 9). */
enum class Sound {
    /** A move of the player, also an undo or a hint. */
    MOVE,

    /** A tap on an illegal square. */
    ILLEGAL,

    /** A challenge solved. */
    SOLVED,

    /** A challenge solved with 3 stars (the minimum of moves and no hints). */
    SOLVED_THREE_STARS,

    /** The game finished: the last challenge solved. */
    FINISHED,

    /** A tic of the clock in the last 15 seconds of a challenge with a time limit (improvement 10). */
    TICK,

    /** The time ran out and the game is lost (improvement 10). */
    TIME_UP,
}

/** A sound as PCM: signed 16 bit, mono, [SoundBank.SAMPLE_RATE] samples per second. */
class Pcm(val samples: ShortArray) {
    val millis: Int get() = (samples.size * 1000L / SoundBank.SAMPLE_RATE).toInt()

    override fun equals(other: Any?) = other is Pcm && samples.contentEquals(other.samples)

    override fun hashCode() = samples.contentHashCode()
}

/**
 * Makes every sound in code, with sine tones: no files and no licences. It is pure Kotlin, so Android and desktop play
 * the same samples. A sound is always the same: no randomness.
 */
object SoundBank {
    const val SAMPLE_RATE = 22_050

    /** Peak of the volume, below 1 so a sum of notes never clips. */
    private const val PEAK = 0.6

    private val cache = HashMap<Sound, Pcm>()

    fun pcm(sound: Sound): Pcm = cache.getOrPut(sound) { Pcm(render(notes(sound))) }

    /** One note: [hz] from [startMs] for [lengthMs], with its [volume] (0 to 1). */
    private class Note(val hz: Double, val startMs: Int, val lengthMs: Int, val volume: Double = 1.0)

    private fun notes(sound: Sound): List<Note> = when (sound) {
        Sound.MOVE -> listOf(Note(440.0, 0, 70, 0.7))
        // Low and soft: it is a "no", not an alarm.
        Sound.ILLEGAL -> listOf(Note(196.0, 0, 90, 0.7), Note(165.0, 80, 140, 0.7))
        // C5 E5 G5.
        Sound.SOLVED -> listOf(Note(523.25, 0, 140), Note(659.25, 120, 140), Note(783.99, 240, 300))
        // The same rising line, then an octave higher with a chord: more beautiful.
        Sound.SOLVED_THREE_STARS -> listOf(
            Note(523.25, 0, 130), Note(659.25, 110, 130), Note(783.99, 220, 130), Note(1046.5, 330, 130),
            Note(783.99, 480, 600, 0.7), Note(1046.5, 480, 600, 0.7), Note(1318.5, 480, 600, 0.5),
        )
        // A fanfare: a rising run and a long chord with a high note on top.
        Sound.FINISHED -> listOf(
            Note(392.0, 0, 150), Note(523.25, 140, 150), Note(659.25, 280, 150), Note(783.99, 420, 150),
            Note(1046.5, 560, 220),
            Note(523.25, 800, 1200, 0.6), Note(659.25, 800, 1200, 0.6), Note(783.99, 800, 1200, 0.6),
            Note(1046.5, 800, 1200, 0.5),
        )
        // A short, dry click.
        Sound.TICK -> listOf(Note(1400.0, 0, 40, 0.8))
        // Failing: three notes going down, the last one long.
        Sound.TIME_UP -> listOf(Note(392.0, 0, 220, 0.8), Note(311.13, 200, 240, 0.8), Note(233.08, 420, 700, 0.8))
    }

    private fun render(notes: List<Note>): ShortArray {
        val totalMs = notes.maxOf { it.startMs + it.lengthMs }
        val mix = DoubleArray(totalMs * SAMPLE_RATE / 1000)
        for (note in notes) {
            val first = note.startMs * SAMPLE_RATE / 1000
            val count = min(note.lengthMs * SAMPLE_RATE / 1000, mix.size - first)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val seconds = count.toDouble() / SAMPLE_RATE
                // A short rise avoids a click at the start; the fall is smooth to the end.
                val rise = min(1.0, i / (SAMPLE_RATE * 0.005))
                val fall = exp(-3.0 * t / seconds) * (1.0 - t / seconds)
                mix[first + i] += sin(2 * PI * note.hz * t) * rise * fall * note.volume
            }
        }
        // Scale so the loudest sample is at most PEAK.
        val loudest = mix.maxOf { kotlin.math.abs(it) }
        val gain = if (loudest > 1.0) PEAK / loudest else PEAK
        return ShortArray(mix.size) { (mix[it] * gain * Short.MAX_VALUE).toInt().toShort() }
    }
}
