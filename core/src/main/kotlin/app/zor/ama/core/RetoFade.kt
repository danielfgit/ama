package app.zor.ama.core

/**
 * The looks and the fade of the Reto of a blind game (GUIA.md section 10, improvement 30). At the end of each look the
 * pieces fade out one after another, in reading order. The fade starts [WINDOW_MILLIS] before the Reto is covered and
 * ends just when it is covered. Each piece takes [PIECE_MILLIS].
 */
object RetoFade {
    /** The free look at the start of a challenge. */
    const val FIRST_LOOK_MILLIS = 5000L

    /** A look with "Mirar". */
    const val LOOK_MILLIS = 3000L

    const val WINDOW_MILLIS = 1200L
    const val PIECE_MILLIS = 400L

    /**
     * The pieces fade out at the end of a look: only in a blind game, with the game being played, with "Animaciones" on and
     * with no explanation open. Without animations the Reto is covered at once (GUIA.md section 10, improvement 30).
     * [locked] is true when the challenge is solved or the game is over.
     */
    fun fades(blind: Boolean, locked: Boolean, animations: Boolean, explanationOpen: Boolean): Boolean =
        blind && !locked && animations && !explanationOpen

    /** The squares with a piece in reading order, as the player sees the board: the top row first, from left to right. */
    fun order(board: Board): List<Square> =
        board.occupied.keys.sortedWith(compareByDescending<Square> { it.row }.thenBy { it.col })

    /**
     * The alpha of the piece number [index] (0 is the first to fade) of [count] pieces, [elapsed] milliseconds after the
     * start of a look of [lookMillis]. It is 1 before its turn and 0 from the end of its fade. The last piece reaches 0
     * at [lookMillis].
     */
    fun alpha(index: Int, count: Int, elapsed: Long, lookMillis: Long): Float {
        val window = minOf(WINDOW_MILLIS, lookMillis)
        val fade = minOf(PIECE_MILLIS, window)
        val step = if (count > 1) (window - fade).toFloat() / (count - 1) else 0f
        val start = lookMillis - window + index * step
        return (1f - (elapsed - start) / fade).coerceIn(0f, 1f)
    }
}
