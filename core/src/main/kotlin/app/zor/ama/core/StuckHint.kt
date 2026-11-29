package app.zor.ama.core

/**
 * The notice "Toque una pieza para moverla" for a player who does not know what to do (GUIA.md section 10,
 * improvement 8). It is only a sign on the screen: it is not a hint and it leaves nothing in the history.
 */
object StuckHint {
    /** Time of the clock without any event before the notice comes. */
    const val STUCK_MILLIS = 20_000L

    /** The notice shows in challenge 1, while it is played, with no event and no piece chosen for [STUCK_MILLIS]. */
    fun show(challengeNumber: Int, noEvents: Boolean, pieceChosen: Boolean, playing: Boolean, elapsedMillis: Long): Boolean =
        challengeNumber == 1 && noEvents && !pieceChosen && playing && elapsedMillis >= STUCK_MILLIS
}
