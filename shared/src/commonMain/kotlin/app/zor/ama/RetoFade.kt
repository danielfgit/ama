package app.zor.ama

import app.zor.ama.core.Board
import app.zor.ama.core.Square

/**
 * The fade of the Reto of a blind game (GUIA.md section 10, improvement 30). At the end of each look the pieces fade
 * out one after another, in reading order. The fade starts [RETO_FADE_WINDOW_MILLIS] before the Reto is covered and
 * ends just when it is covered. Each piece takes [RETO_PIECE_FADE_MILLIS].
 */
internal const val RETO_FADE_WINDOW_MILLIS = 1200L
internal const val RETO_PIECE_FADE_MILLIS = 400L

/** The squares with a piece in reading order, as the player sees the board: the top row first, from left to right. */
internal fun retoFadeOrder(board: Board): List<Square> =
    board.occupied.keys.sortedWith(compareByDescending<Square> { it.row }.thenBy { it.col })

/**
 * The alpha of the piece number [index] (0 is the first to fade) of [count] pieces, [elapsed] milliseconds after the
 * start of a look of [lookMillis]. It is 1 before its turn and 0 from the end of its fade. The last piece reaches 0
 * at [lookMillis].
 */
internal fun retoPieceAlpha(index: Int, count: Int, elapsed: Long, lookMillis: Long): Float {
    val window = minOf(RETO_FADE_WINDOW_MILLIS, lookMillis)
    val fade = minOf(RETO_PIECE_FADE_MILLIS, window)
    val step = if (count > 1) (window - fade).toFloat() / (count - 1) else 0f
    val start = lookMillis - window + index * step
    return (1f - (elapsed - start) / fade).coerceIn(0f, 1f)
}
