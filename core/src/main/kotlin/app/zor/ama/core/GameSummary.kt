package app.zor.ama.core

/**
 * Result of one challenge (GUIA.md section 7). [moves] is the move counter, so a hint adds 1 like a normal move.
 * [solved] is false only for the challenge that is still being played.
 */
data class ChallengeResult(
    val number: Int,
    val moves: Int,
    val minMoves: Int,
    val hints: Int,
    val timeMillis: Long,
    val solved: Boolean,
) {
    /** Stars of the challenge (GUIA.md section 10, improvement 14), or null while it is being played. */
    val stars: Int? get() = if (solved) stars(moves, minMoves, hints) else null
}

/** Most stars of a challenge. */
const val MAX_STARS = 3

/**
 * Stars of a solved challenge (GUIA.md section 10, improvement 14): 3 with the minimum of moves, 2 up to the
 * minimum + 2, and 1 with more. With any hint, 2 at most. Derived from the counter, so they are never saved (section 8).
 */
fun stars(moves: Int, minMoves: Int, hints: Int): Int {
    val byMoves = when {
        moves <= minMoves -> MAX_STARS
        moves <= minMoves + 2 -> 2
        else -> 1
    }
    return if (hints > 0) minOf(byMoves, 2) else byMoves
}

/**
 * Summary of a game (GUIA.md section 7): one [ChallengeResult] per challenge started, the total of moves and the
 * hints apart. Derived from the save, so it never disagrees with the history and is never saved (section 8).
 */
data class GameSummary(val challenges: List<ChallengeResult>, val challengeCount: Int, val lost: Boolean = false) {
    /** The last challenge is solved. A game lost by time (GUIA.md section 10, improvement 2) is never finished. */
    val finished: Boolean get() = !lost && solvedCount == challengeCount

    val solvedCount: Int get() = challenges.count { it.solved }

    /** Total of moves (less is better). */
    val totalMoves: Int get() = challenges.sumOf { it.moves }

    /** Sum of the minimums of the challenges started, to compare with [totalMoves]. */
    val totalMinMoves: Int get() = challenges.sumOf { it.minMoves }

    val totalHints: Int get() = challenges.sumOf { it.hints }

    /** Challenges solved without any hint (GUIA.md section 7). An undone hint still counts as a hint. */
    val solvedWithoutHints: Int get() = challenges.count { it.solved && it.hints == 0 }

    val totalTimeMillis: Long get() = challenges.sumOf { it.timeMillis }

    /** Stars of the solved challenges (GUIA.md section 10, improvement 14). */
    val totalStars: Int get() = challenges.sumOf { it.stars ?: 0 }
}

/** The summary of this save (GUIA.md section 7). */
val SavedGame.summary: GameSummary
    get() {
        val solvedUpTo = if (status == GameStatus.PLAYING || status == GameStatus.LOST) currentChallenge - 1 else currentChallenge
        // Both are computed by a replay of the history: read each once.
        val moves = movesPerChallenge
        val hints = hintsPerChallenge
        val results = history.indices.map { i ->
            ChallengeResult(
                number = i + 1,
                moves = moves[i],
                minMoves = minMoves[i],
                hints = hints[i],
                timeMillis = timesMillis[i],
                solved = i < solvedUpTo,
            )
        }
        return GameSummary(results, ranges.size, lost = status == GameStatus.LOST)
    }
