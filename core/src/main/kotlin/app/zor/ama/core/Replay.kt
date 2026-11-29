package app.zor.ama.core

/**
 * One step of a challenge replayed (GUIA.md section 10, improvement 4). [event] is what the player did to get here, or
 * null for step 0, the start of the challenge. [board] is the Juego after it. [counter] and [hints] are what the
 * cards of the game screen showed at that moment.
 */
data class ReplayStep(val event: HistoryEvent?, val board: Board, val counter: Int, val hints: Int)

/**
 * The steps of challenge [challengeIndex] (0 to the current one) of this save, for the viewer: step 0 is the start and
 * then one step per event. A move that was undone is a step too, and the undo after it. Throws if [challengeIndex] is
 * outside the game, or if the history breaks a rule (a save that [SaveFormat.restore] accepts never does).
 */
fun SavedGame.replaySteps(challengeIndex: Int): List<ReplayStep> {
    require(challengeIndex in history.indices) { "Challenge ${challengeIndex + 1} is not in this game" }
    return replayChallenge(challenges[challengeIndex], history[challengeIndex])
}

/**
 * Plays every event of [events] from the start of [challenge] and gives the board after each one. It is the only place
 * where a history is replayed: [SaveFormat.restore] takes the last board and the viewer shows them all. Each move is
 * checked when it is made, also one that is undone later, and no move, undo or restart is made once the board is the
 * target (GUIA.md sections 6 and 8). Throws [IllegalArgumentException] at the first event that breaks a rule.
 */
internal fun replayChallenge(challenge: Challenge, events: List<HistoryEvent>): List<ReplayStep> {
    var board = challenge.start
    val previous = ArrayList<Board>()
    // The boards that a redo puts back, the last undone at the end (GUIA.md section 10, improvement 22).
    val undoneBoards = ArrayList<Board>()
    val steps = ArrayList<ReplayStep>(events.size + 1)
    // The counter and the hints of each step, in one pass: a prefix of the history is never read again.
    val tracker = HistoryTracker()
    steps += ReplayStep(null, board, counter = 0, hints = 0)
    for (event in events) {
        when (event) {
            HistoryEvent.Look -> require(board != challenge.target) { "A look after the target was reached" }
            HistoryEvent.SoftHint -> require(board != challenge.target) { "A soft hint after the target was reached" }
            is HistoryEvent.Play -> {
                require(board != challenge.target) { "Move ${event.move} after the target was reached" }
                undoneBoards.clear()
                previous += board
                board = try { board.move(event.move) } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Illegal move ${event.move}: ${e.message}", e)
                }
            }
            HistoryEvent.Undo -> {
                require(board != challenge.target) { "Undo after the target was reached" }
                require(previous.isNotEmpty()) { "Undo with no move to undo" }
                undoneBoards += board
                board = previous.removeLast()
            }
            HistoryEvent.Redo -> {
                require(board != challenge.target) { "Redo after the target was reached" }
                require(undoneBoards.isNotEmpty()) { "Redo with no move to redo" }
                previous += board
                board = undoneBoards.removeLast()
            }
            HistoryEvent.Restart -> {
                require(board != challenge.target) { "Restart after the target was reached" }
                board = challenge.start
                previous.clear()
                undoneBoards.clear()
            }
        }
        tracker.accept(event)
        steps += ReplayStep(event, board, tracker.counter, tracker.hints)
    }
    return steps
}
