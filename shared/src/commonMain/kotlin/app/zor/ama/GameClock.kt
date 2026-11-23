package app.zor.ama

import app.zor.ama.core.GameSession
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The last milliseconds in which the time turns red (GUIA.md section 10, improvement 2): 15 seconds. */
internal const val URGENT_MILLIS = 15_000L

/** The remaining time as `m:ss`, rounded up to the second, so `0:00` is only when the time is really over. */
internal fun formatRemaining(millis: Long): String = formatTime((millis.coerceAtLeast(0) + 999) / 1000 * 1000)

/**
 * The remaining time at which the tic-tac starts (GUIA.md section 10, improvement 10; defect D5 of FASE-8b.md): a quarter
 * of the time of the challenge, and never less than [URGENT_MILLIS].
 */
internal fun ticStartMillis(totalMillis: Long): Long = maxOf(URGENT_MILLIS, totalMillis / 4)

/**
 * Milliseconds between two tics of the tic-tac when [remainingMillis] are left (GUIA.md section 10, improvement 10):
 * 1000 when the tic-tac starts ([startMillis]), 250 at the end, in a straight line between them. The tics come closer
 * until the time is zero.
 */
internal fun tickIntervalMillis(remainingMillis: Long, startMillis: Long = URGENT_MILLIS): Long {
    val left = remainingMillis.coerceIn(0L, startMillis)
    return 250L + 750L * left / startMillis
}

/** The time is in its last 15 seconds (GUIA.md section 10, improvements 2 and 10). False without a time limit. */
internal fun isUrgent(remainingMillis: Long?): Boolean = remainingMillis != null && remainingMillis <= URGENT_MILLIS

/**
 * The clock of the challenge (GUIA.md section 7) and the tic-tac of its last seconds. It keeps the mark of the time not
 * yet added to the [session] and adds it when asked. It has no sounds and no screen: [GameState] decides what to do
 * with the result.
 */
internal class GameClock(private val session: GameSession, private val timeSource: TimeSource.WithComparableMarks) {
    /** Start of the time not yet added to the challenge. Null while the clock is stopped. */
    private var mark: ComparableTimeMark? = null

    /** The remaining time at which the next tic sounds, or null before the first one (improvement 10). */
    private var nextTickAt: Long? = null

    val running: Boolean get() = mark != null

    fun start() {
        if (mark == null) mark = timeSource.markNow()
    }

    fun stop() {
        mark = null
    }

    /** Milliseconds since the last mark: the time that [flush] has not added yet. Zero while the clock is stopped. */
    fun pendingMillis(): Long = mark?.let { (timeSource.markNow() - it).inWholeMilliseconds } ?: 0L

    /**
     * Adds the time since the last mark to the challenge. Called before every change of the board, so a challenge gets
     * its time up to the move that solves it. Without [allowLoss] it leaves 1 ms of the limit and keeps the rest
     * running, so a getter or a save never loses the game without the game announcing it.
     */
    fun flush(allowLoss: Boolean = false) {
        val start = mark ?: return
        val now = timeSource.markNow()
        val elapsed = (now - start).inWholeMilliseconds
        val room = session.remainingMillis?.let { (it - 1).coerceAtLeast(0L) }
        if (allowLoss || room == null || elapsed <= room) {
            session.addTime(elapsed)
            mark = now
        } else {
            session.addTime(room)
            mark = start + room.milliseconds
        }
    }

    /** A new challenge starts: the tic-tac begins again. */
    fun resetTicTac() {
        nextTickAt = null
    }

    /**
     * True if a tic sounds now, with [left] milliseconds left of [total] (GUIA.md section 10, improvement 10): one every
     * second when the tic-tac starts (a quarter of [total], at least 15 s), four every second at the end. Never with the
     * clock stopped (the app is in the background).
     */
    fun ticDue(left: Long, total: Long): Boolean {
        val start = ticStartMillis(total)
        if (mark == null || left > start) return false
        val next = nextTickAt
        if (next != null && left > next) return false
        nextTickAt = left - tickIntervalMillis(left, start)
        return true
    }
}
