package app.zor.ama.core

/**
 * The taps that open the secret corner (GUIA.md section 10, improvement 33): [TAPS] taps in a row on the dedication,
 * with [MAX_GAP_MILLIS] at most between two. It lives in memory only: nothing is saved.
 */
class SecretTaps {
    /** The taps in a row so far. */
    var count: Int = 0
        private set

    private var lastMillis = 0L

    /** A tap at [nowMillis]. True when it is the last tap that opens the corner; the count then starts again. */
    fun tap(nowMillis: Long): Boolean {
        val gap = nowMillis - lastMillis
        // A long pause, or a clock that went back, starts the count again from this tap.
        count = if (count > 0 && gap in 0..MAX_GAP_MILLIS) count + 1 else 1
        lastMillis = nowMillis
        if (count < TAPS) return false
        count = 0
        return true
    }

    /** Forgets the taps (the player left the menu). */
    fun reset() {
        count = 0
    }

    companion object {
        const val TAPS = 7
        const val MAX_GAP_MILLIS = 2000L
    }
}
