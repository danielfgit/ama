package app.zor.ama.core

import kotlinx.serialization.Serializable

/**
 * How hard the time limit is (GUIA.md section 10, improvement 2): the time of a challenge is multiplied by [factor].
 * The level a game was started with is part of its save, so a game never changes its difficulty when another player
 * opens it.
 */
@Serializable
enum class TimeLimit(val factor: Double) {
    RELAXED(2.0),
    NORMAL(1.0),
    HARD(0.5),
}

/**
 * The time a player has to solve a challenge with [minMoves] as its minimum (GUIA.md section 10, improvement 2):
 * 60 s + 30 s per minimum move, times the factor of [limit], in milliseconds. A challenge of 2 moves gives 2:00 at
 * normal level and 1:00 at hard level. On a 4x4 board ([side]) it is a quarter more. Never saved: it comes from the
 * minimum and the board, which the save already has.
 */
fun timeLimitMillis(minMoves: Int, limit: TimeLimit, side: Int = BoardShape.SMALL_SIDE): Long {
    val millis = (60_000L + 30_000L * minMoves) * limit.factor
    return (if (side == BoardShape.LARGE_SIDE) millis * 1.25 else millis).toLong()
}
