package app.zor.ama.core

/** One move of the history. An undone move stays in the history (GUIA.md section 6) but does not count. */
data class HistoryEntry(val move: Move, val undone: Boolean = false)

/** The moves that count, in order: an undone move does not count (GUIA.md section 6). The only place of this rule. */
fun List<HistoryEntry>.countedMoves(): List<Move> = filter { !it.undone }.map { it.move }

/**
 * Progress of a game, the content of a save file (GUIA.md section 8).
 * The challenges are not stored: [seed] and [ranges] regenerate them (GUIA.md section 5).
 * [history] and [timesMillis] have one element per challenge up to [currentChallenge] (1 to 7).
 * [board] is the Juego board of the current challenge.
 */
data class SavedGame(
    val seed: Long,
    val ranges: List<IntRange>,
    val currentChallenge: Int,
    val board: Board,
    val history: List<List<HistoryEntry>>,
    val timesMillis: List<Long>,
) {
    /** Moves per challenge, without the undone ones (GUIA.md section 6). */
    val movesPerChallenge: List<Int> get() = history.map { it.countedMoves().size }

    /** Total of moves (GUIA.md section 7). Derived, so it can never disagree with the history. */
    val totalMoves: Int get() = movesPerChallenge.sum()
}
