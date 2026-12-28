package app.zor.ama.core

/**
 * A game being played (GUIA.md sections 4, 6 and 8). It holds the rules of play (move, undo, hint, "Siguiente") so
 * the interface only shows its state and calls it. Pure Kotlin: no clock and no threads. The interface tells it how
 * much time passed with [addTime].
 *
 * The state is a [SavedGame]. Every change builds a new one, so it checks its own rules and [toSaved] never differs
 * from what is on the screen. [hint], [softHint], [markedSquare] and [movesLeft] run the solver: a BFS that visits
 * a few thousand boards on 3x3 and many more on 4x4 (`PerformanceTest` measures solving from far 4x4 boards).
 */
class GameSession private constructor(private var saved: SavedGame) {
    val game: Game = saved.toGame()

    /** Where the game stands: playing, challenge solved (waiting for [next]), finished, or lost by time. */
    val status: GameStatus get() = saved.status

    /** Challenge number, 1 to the number of challenges. It never goes past the last one. */
    val challengeNumber: Int get() = saved.currentChallenge

    val challenge: Challenge get() = game.challenges[saved.currentChallenge - 1]

    /** The Juego board of the current challenge. */
    val board: Board get() = saved.board

    /** Events of the current challenge (GUIA.md section 6). */
    val events: List<HistoryEvent> get() = saved.history.last()

    /** Move counter of the current challenge. */
    val moveCounter: Int get() = events.moveCounter()

    /** Hints used in the current challenge. */
    val hintCount: Int get() = events.hintCount()

    /** Total of moves of all challenges (GUIA.md section 7). */
    val totalMoves: Int get() = saved.totalMoves

    val elapsedMillis: List<Long> get() = saved.timesMillis

    /** Time left to solve the current challenge, in milliseconds, or null when the game has no time limit. */
    val remainingMillis: Long?
        get() = saved.timeLimit?.let { (timeLimitMillis(challenge.minMoves, it, saved.shape.side) - saved.timesMillis.last()).coerceAtLeast(0) }

    /** Result of each challenge started and totals, for the summaries (GUIA.md section 7). */
    val summary: GameSummary get() = saved.summary

    val canUndo: Boolean get() = status == GameStatus.PLAYING && events.appliedPlays().isNotEmpty()

    /** There is a move to redo: the last undone one, and nothing has been played since (GUIA.md section 10, improvement 22). */
    val canRedo: Boolean get() = status == GameStatus.PLAYING && events.undonePlays().isNotEmpty()

    /** There is something to restart: the challenge is being played and a move is applied (GUIA.md section 10, improvement 18). */
    val canRestart: Boolean get() = status == GameStatus.PLAYING && events.appliedPlays().isNotEmpty()

    /** Squares the piece on [from] can move to. Empty when the challenge is solved or the game is finished. */
    fun legalMoves(from: Square): Set<Square> = if (status == GameStatus.PLAYING) board.legalMoves(from) else emptySet()

    /**
     * Plays a move of the player. False, and nothing changes, if it is not legal or the challenge is solved.
     * A move that takes the piece of the last applied move back to its origin is an undo (GUIA.md section 6).
     */
    fun play(from: Square, to: Square): Boolean {
        if (to !in legalMoves(from)) return false
        if (isHandReturn(events.appliedPlays().lastOrNull(), Move(from, to))) return undo()
        apply(HistoryEvent.Play(Move(from, to)), board.move(from, to))
        return true
    }

    /** Undoes the last move that is still applied. False if there is nothing to undo or the challenge is solved. */
    fun undo(): Boolean {
        if (!canUndo) return false
        val after = events + HistoryEvent.Undo
        apply(HistoryEvent.Undo, challenge.start.play(after.appliedMoves()))
        return true
    }

    /**
     * Applies again the last move that was undone (GUIA.md section 6 and section 10, improvement 22). False, and nothing
     * changes, if there is none or the challenge is not being played.
     */
    fun redo(): Boolean {
        if (!canRedo) return false
        apply(HistoryEvent.Redo, board.move(events.undonePlays().last().move))
        return true
    }

    /**
     * Returns the Juego to the start of the challenge (GUIA.md section 10, improvement 18). The restart is an event
     * of its own: the moves before it stay in the history. False, and nothing changes, if there is no applied move.
     */
    fun restart(): Boolean {
        if (!canRestart) return false
        apply(HistoryEvent.Restart, challenge.start)
        return true
    }

    /** The Reto is covered after a few seconds (GUIA.md section 10, improvement 30). */
    val blind: Boolean get() = saved.blind

    /** Looks at the covered Reto: 1 move more. False, and nothing changes, if the game is not blind or not being played. */
    fun look(): Boolean {
        if (!blind || status != GameStatus.PLAYING) return false
        apply(HistoryEvent.Look, board)
        return true
    }

    /**
     * The square a soft hint marks (improvement 31), or null: there is one while no event since the soft hint changed
     * the board. It comes from the history, so it stays when the game is opened again.
     */
    val markedSquare: Square?
        get() = if (status == GameStatus.PLAYING && marking) nextMove()?.from else null

    /** A soft hint is the last event that changed something (a look changes nothing): its mark is on. */
    val marking: Boolean get() = events.lastOrNull { it != HistoryEvent.Look } == HistoryEvent.SoftHint

    /**
     * What [movesLeft] and [markedSquare] need, copied now. It holds no reference to this session, so the search can
     * run on another thread while the player goes on (review 3.0 point 3: up to 66 ms on the test phone on 4x4).
     */
    fun search(): Search = Search(board, challenge.target, status == GameStatus.PLAYING, marking)

    /** The first move of a shortest solution from here. The last one is kept: the board and the Reto often repeat. */
    private fun nextMove(): Move? {
        val key = board to challenge.target
        if (solvedFor != key) {
            solvedMove = Solver.solve(board, challenge.target)?.moves?.firstOrNull()
            solvedFor = key
        }
        return solvedMove
    }

    private var solvedFor: Pair<Board, Board>? = null
    private var solvedMove: Move? = null

    /**
     * Marks the piece the hint would move. False if not playing or a piece is already marked. It runs no BFS: the square
     * comes from [markedSquare] or [Search.markedSquare], so the screen can search it off the main thread.
     */
    fun softHint(): Boolean {
        if (status != GameStatus.PLAYING || marking) return false
        apply(HistoryEvent.SoftHint, board)
        return true
    }

    /** Makes the next move of a shortest solution from the current board and returns it. Null if not playing. */
    fun hint(): Move? {
        if (status != GameStatus.PLAYING) return null
        val move = nextMove() ?: return null
        apply(HistoryEvent.Play(move, hint = true), board.move(move))
        return move
    }

    /**
     * Moves left from the current Juego to the Reto (GUIA.md section 10, improvement 19): the length of a shortest
     * solution, 0 when the challenge is solved or the game is finished. It changes nothing in the game.
     */
    fun movesLeft(): Int = search().movesLeft()

    /** Goes on to the next challenge. Only when the current one is solved. The new events list starts empty. */
    fun next(): Boolean {
        if (status != GameStatus.CHALLENGE_SOLVED) return false
        saved = saved.copy(
            currentChallenge = saved.currentChallenge + 1,
            history = saved.history + listOf(emptyList()),
            timesMillis = saved.timesMillis + 0L,
        )
        return true
    }

    /**
     * Adds [millis] to the time of the current challenge. Ignored when it is not playing or [millis] is negative. With a
     * time limit, the time stops at the limit and the game is lost (GUIA.md section 10, improvement 2).
     */
    fun addTime(millis: Long) {
        if (status != GameStatus.PLAYING || millis <= 0) return
        val limit = saved.timeLimit?.let { timeLimitMillis(challenge.minMoves, it, saved.shape.side) }
        val total = saved.timesMillis.last() + millis
        val time = if (limit != null) minOf(total, limit) else total
        saved = saved.copy(timesMillis = saved.timesMillis.dropLast(1) + time, lostByTime = limit != null && total >= limit)
    }

    /**
     * Writes [name] (cleaned like a name of the settings) as the player of this game, but only for a challenge that is
     * not played yet: it has no player, it came from a challenger and it has no event (GUIA.md section 8 and section 10,
     * improvement 5: who opens a challenge puts their name). A game that was played and comes back keeps its player,
     * also when it has none. True if it was written.
     */
    fun claimPlayer(name: String): Boolean {
        val clean = Settings.cleanName(name)
        val unplayed = saved.challengeFrom != null && saved.currentChallenge == 1 && saved.history.all { it.isEmpty() }
        if (saved.player != null || clean.isEmpty() || !unplayed) return false
        saved = saved.copy(player = clean)
        return true
    }

    /** The progress as a [SavedGame], ready for [SaveFormat.encode]. */
    fun toSaved(): SavedGame = saved

    private fun apply(event: HistoryEvent, newBoard: Board) {
        saved = saved.copy(board = newBoard, history = saved.history.dropLast(1) + listOf(events + event))
    }

    companion object {
        /** A new game at challenge 1. [timeLimit] is the time limit rule of the game, or null for none (improvement 2). */
        fun start(game: Game, timeLimit: TimeLimit? = null, player: String? = null, blind: Boolean = false, custom: Boolean = false): GameSession =
            GameSession(SavedGame.start(game, timeLimit, player, blind, custom))

        /** Continues a saved game. Throws [SaveException] if the save breaks the rules (see [SaveFormat.restore]). */
        fun resume(saved: SavedGame): GameSession {
            SaveFormat.restore(saved)
            return GameSession(saved)
        }
    }
}

/**
 * A copy of the game for one search (see [GameSession.search]): the Juego, the Reto, whether the challenge is being
 * played and whether a soft hint mark is on. Immutable, so it is safe on any thread. Equal copies give equal results.
 */
data class Search(val board: Board, val target: Board, val playing: Boolean, val marking: Boolean) {
    /** "Faltan" (GUIA.md section 10, improvement 19): the length of a shortest solution, 0 when not playing. */
    fun movesLeft(): Int = if (!playing) 0 else Solver.solve(board, target)?.moves?.size ?: 0

    /** The square of the piece a soft hint marks (improvement 31), or null. */
    fun markedSquare(): Square? = if (playing && marking) Solver.solve(board, target)?.moves?.firstOrNull()?.from else null
}
