package app.zor.ama.core

/** Who is ahead in a comparison (GUIA.md section 10, improvement 5). */
enum class Side { FIRST, SECOND, TIE }

/** One challenge of a [Comparison]: the result of each player and who did better. */
data class ComparisonRow(val number: Int, val first: ChallengeResult, val second: ChallengeResult, val winner: Side)

/**
 * Two finished games with the same challenges, side by side (GUIA.md section 10, improvement 5). [firstName] and
 * [secondName] are the names of the players, or "Jugador 1" and "Jugador 2" when a save has none; with the same name in both they get " (1)" and " (2)".
 */
data class Comparison(
    val firstName: String,
    val secondName: String,
    val rows: List<ComparisonRow>,
    val first: GameSummary,
    val second: GameSummary,
    val winner: Side,
    /** The side of the board of both games. */
    val side: Int = BoardShape.SMALL_SIDE,
)

/** Fewer moves win; with the same moves, fewer hints; then less time (GUIA.md section 10, improvement 5). */
private fun better(moves: Pair<Int, Int>, hints: Pair<Int, Int>, time: Pair<Long, Long>): Side = when {
    moves.first != moves.second -> if (moves.first < moves.second) Side.FIRST else Side.SECOND
    hints.first != hints.second -> if (hints.first < hints.second) Side.FIRST else Side.SECOND
    time.first != time.second -> if (time.first < time.second) Side.FIRST else Side.SECOND
    else -> Side.TIE
}

/**
 * Compares two games, or returns null if they cannot be compared: both must be finished (a game lost by time is not)
 * and have the same first board and the same challenges. The seed and the names do not matter.
 */
fun compare(first: SavedGame, second: SavedGame): Comparison? {
    if (first.status != GameStatus.FINISHED || second.status != GameStatus.FINISHED) return null
    if (first.firstBoard != second.firstBoard || first.targets != second.targets) return null
    val a = first.summary
    val b = second.summary
    val name1 = first.player ?: "Jugador 1"
    val name2 = second.player ?: "Jugador 2"
    // Two games by the same name (a game played again): the table must still say who is who.
    val sameName = name1 == name2
    val rows = a.challenges.zip(b.challenges).map { (x, y) ->
        ComparisonRow(x.number, x, y, better(x.moves to y.moves, x.hints to y.hints, x.timeMillis to y.timeMillis))
    }
    return Comparison(
        firstName = if (sameName) "$name1 (1)" else name1,
        secondName = if (sameName) "$name2 (2)" else name2,
        rows = rows,
        first = a,
        second = b,
        winner = better(a.totalMoves to b.totalMoves, a.totalHints to b.totalHints, a.totalTimeMillis to b.totalTimeMillis),
        side = first.shape.side,
    )
}
