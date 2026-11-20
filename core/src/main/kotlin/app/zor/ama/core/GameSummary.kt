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
)

/**
 * Summary of a game (GUIA.md section 7): one [ChallengeResult] per challenge started, the total of moves and the
 * hints apart. Derived from the save, so it never disagrees with the history and is never saved (section 8).
 */
data class GameSummary(val challenges: List<ChallengeResult>, val challengeCount: Int) {
    /** The last challenge is solved. */
    val finished: Boolean get() = solvedCount == challengeCount

    val solvedCount: Int get() = challenges.count { it.solved }

    /** Total of moves (less is better). */
    val totalMoves: Int get() = challenges.sumOf { it.moves }

    /** Sum of the minimums of the challenges started, to compare with [totalMoves]. */
    val totalMinMoves: Int get() = challenges.sumOf { it.minMoves }

    val totalHints: Int get() = challenges.sumOf { it.hints }

    /** Challenges solved without any hint (GUIA.md section 7). An undone hint still counts as a hint. */
    val solvedWithoutHints: Int get() = challenges.count { it.solved && it.hints == 0 }

    val totalTimeMillis: Long get() = challenges.sumOf { it.timeMillis }
}

/** The summary of this save (GUIA.md section 7). */
val SavedGame.summary: GameSummary
    get() {
        val solvedUpTo = if (status == GameStatus.PLAYING) currentChallenge - 1 else currentChallenge
        val results = history.indices.map { i ->
            ChallengeResult(
                number = i + 1,
                moves = movesPerChallenge[i],
                minMoves = minMoves[i],
                hints = hintsPerChallenge[i],
                timeMillis = timesMillis[i],
                solved = i < solvedUpTo,
            )
        }
        return GameSummary(results, ranges.size)
    }
