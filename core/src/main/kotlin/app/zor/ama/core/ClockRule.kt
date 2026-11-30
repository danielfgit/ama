package app.zor.ama.core

/** When the clock of a challenge runs (GUIA.md section 7). */
object ClockRule {
    /**
     * Only with the challenge being played ([playing]: not solved, not over) and the app visible on the screen, and
     * never while the explanation of the first steps shows ([explaining], section 10, improvement 8).
     */
    fun runs(playing: Boolean, visible: Boolean, explaining: Boolean): Boolean = playing && visible && !explaining
}
