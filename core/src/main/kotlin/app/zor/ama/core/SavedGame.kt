package app.zor.ama.core

/**
 * One event of the history of a challenge (GUIA.md section 6). The history only grows: undoing is an event too.
 * [Play] is a move of the player, or of a hint when [hint] is true. [Undo] cancels the last move that is still applied.
 * [Restart] cancels every move that is still applied and returns the Juego to the start of the challenge (GUIA.md
 * section 10, improvement 18). [Redo] applies again the last move that [Undo] took away (improvement 22).
 */
sealed interface HistoryEvent {
    data class Play(val move: Move, val hint: Boolean = false) : HistoryEvent
    data object Undo : HistoryEvent
    data object Restart : HistoryEvent
    data object Redo : HistoryEvent

    /** The player looked at the covered Reto (improvement 30). It costs 1 move and changes nothing on the board. */
    data object Look : HistoryEvent

    /** A soft hint (improvement 31): it only marks the piece to move. It counts as a hint and changes nothing on the board. */
    data object SoftHint : HistoryEvent
}

/**
 * What a history leaves: the moves still applied, in order, and the moves undone that [HistoryEvent.Redo] can apply again,
 * the last undone at the end (GUIA.md section 6).
 */
internal class HistoryState(val applied: List<HistoryEvent.Play>, val undone: List<HistoryEvent.Play>)

/**
 * Follows a history one event at a time: the moves applied, the moves that a redo can apply again, the move counter and
 * the hints of the challenge so far (GUIA.md section 6). The only place of the rules of the counter. Each event costs
 * the same whatever the length of the history, so a long history is read in linear time. Throws
 * [IllegalArgumentException] if an [HistoryEvent.Undo] or a [HistoryEvent.Restart] has nothing to cancel, or if a
 * [HistoryEvent.Redo] has nothing to redo. A move, a hint or a restart cancels the moves that could be redone.
 *
 * Undoing a move of the player takes 1 from the counter, undoing a hint does not. A restart takes away every applied move
 * of the player and leaves the hints (improvement 18). Redoing a move of the player adds 1 again, redoing a hint changes
 * nothing (improvement 22). Undoing a hint does not give it back.
 */
internal class HistoryTracker {
    private val appliedPlays = ArrayList<HistoryEvent.Play>()
    private val undonePlays = ArrayList<HistoryEvent.Play>()

    /** The moves still applied, in order. */
    val applied: List<HistoryEvent.Play> get() = appliedPlays

    /** The moves a redo can apply again, the last undone at the end. */
    val undone: List<HistoryEvent.Play> get() = undonePlays

    /** The move counter so far. */
    var counter = 0
        private set

    /** The hints used so far. */
    var hints = 0
        private set

    fun accept(event: HistoryEvent) {
        when (event) {
            // Neither changes the board, so the moves applied and the ones to redo stay.
            HistoryEvent.Look -> counter++
            HistoryEvent.SoftHint -> hints++
            is HistoryEvent.Play -> {
                appliedPlays += event
                undonePlays.clear()
                counter++
                if (event.hint) hints++
            }
            HistoryEvent.Undo -> {
                require(appliedPlays.isNotEmpty()) { "Undo with no move to undo" }
                val play = appliedPlays.removeLast()
                undonePlays += play
                if (!play.hint) counter--
            }
            HistoryEvent.Restart -> {
                require(appliedPlays.isNotEmpty()) { "Restart with no move to restart" }
                counter -= appliedPlays.count { !it.hint }
                appliedPlays.clear()
                undonePlays.clear()
            }
            HistoryEvent.Redo -> {
                require(undonePlays.isNotEmpty()) { "Redo with no move to redo" }
                val play = undonePlays.removeLast()
                appliedPlays += play
                if (!play.hint) counter++
            }
        }
    }
}

/**
 * Runs a history and gives what it leaves (see [HistoryTracker] for the rules of undo, restart and redo). Also throws if
 * a move of the player returns the last applied move by hand: that move is an undo (see [isHandReturn]).
 */
internal fun List<HistoryEvent>.historyState(): HistoryState {
    val tracker = HistoryTracker()
    for (event in this) {
        if (event is HistoryEvent.Play) {
            require(event.hint || !isHandReturn(tracker.applied.lastOrNull(), event.move)) {
                "Move ${event.move} returns the last move by hand and must be saved as undo"
            }
        }
        tracker.accept(event)
    }
    return HistoryState(tracker.applied, tracker.undone)
}

/**
 * The moves that are still applied after the undo events, in order. Replaying them on the start board gives the
 * current board. Throws if the history breaks a rule (see [historyState]).
 */
fun List<HistoryEvent>.appliedPlays(): List<HistoryEvent.Play> = historyState().applied

/** The moves that [HistoryEvent.Redo] can apply again, the last undone at the end (GUIA.md section 10, improvement 22). */
fun List<HistoryEvent>.undonePlays(): List<HistoryEvent.Play> = historyState().undone

/**
 * True when [move] takes the piece of [last] (the last applied move) from its destination back to its origin.
 * The player's move is then an undo (GUIA.md section 6). A hint is never a move by hand.
 */
fun isHandReturn(last: HistoryEvent.Play?, move: Move): Boolean = last != null && move == last.move.reversed()

/** The moves of [appliedPlays], without the hint mark. */
fun List<HistoryEvent>.appliedMoves(): List<Move> = appliedPlays().map { it.move }

/**
 * The move counter of a challenge (GUIA.md section 6). A move or a hint adds 1. Undoing a move of the player takes 1
 * away. Undoing a hint does not change it. A restart takes away every applied move of the player, as if they were
 * undone one by one, and leaves the hints (GUIA.md section 10, improvement 18). Redoing a move of the player adds 1
 * again; redoing a hint changes nothing (improvement 22). Derived from the history, so it can never disagree with it.
 */
fun List<HistoryEvent>.moveCounter(): Int {
    val tracker = HistoryTracker()
    for (event in this) tracker.accept(event)
    return tracker.counter
}

/** Hints used in a challenge (GUIA.md section 6). Undoing a hint does not give it back. */
fun List<HistoryEvent>.hintCount(): Int = count { it == HistoryEvent.SoftHint || (it is HistoryEvent.Play && it.hint) }

/**
 * Where a saved game stands (GUIA.md section 8). Derived from [SavedGame.board], not stored, except [LOST], which comes
 * from [SavedGame.lostByTime]: the time of a challenge ran out (GUIA.md section 10, improvement 2).
 */
enum class GameStatus { PLAYING, CHALLENGE_SOLVED, FINISHED, LOST }

/**
 * Progress of a game, the content of a save file (GUIA.md section 8). It checks its own rules when it is built,
 * so a game that breaks them cannot be encoded.
 *
 * The save carries the first board and the target and minimum of every challenge, so a saved game does not depend
 * on the generator: [generatorVersion] and [seed] only tell how it was made. [ranges] give the number of
 * challenges. [history] and [timesMillis] have one element per challenge up to [currentChallenge] (1 to the number
 * of challenges). A new challenge adds its empty list only when the player goes on ("Siguiente").
 * [board] is the Juego board of the current challenge.
 *
 * [timeLimit] is the time limit rule of this game, or null for none (GUIA.md section 10, improvement 2). [lostByTime]
 * is true when the time of the current challenge ran out: the game is over and [timesMillis] of that challenge is its
 * limit. Both are optional in the file.
 *
 * [player] is the name of the player of this game and [challengeFrom] the name of who sent it as a challenge (GUIA.md
 * section 8 and section 10, improvement 5). Both are optional in the file, letters and digits, at most [Settings.NAME_MAX] characters (see [Settings.cleanName]).
 */
data class SavedGame(
    val generatorVersion: Int,
    val seed: Long,
    val ranges: List<IntRange>,
    val color: PieceColor,
    val firstBoard: Board,
    val targets: List<Board>,
    val minMoves: List<Int>,
    val currentChallenge: Int,
    val board: Board,
    val history: List<List<HistoryEvent>>,
    val timesMillis: List<Long>,
    val timeLimit: TimeLimit? = null,
    val lostByTime: Boolean = false,
    val player: String? = null,
    val challengeFrom: String? = null,
    /** The Reto is covered after a few seconds (improvement 30). A rule of the game, like the time limit. */
    val blind: Boolean = false,
    /**
     * The game was made with Personalizado on. Such a game never counts for the medals nor for the best games, even
     * with the challenges and the time of its level (GUIA.md section 10, improvement 11). False in a save without it.
     */
    val custom: Boolean = false,
) {
    init {
        for ((label, name) in listOf("player" to player, "challengeFrom" to challengeFrom)) {
            require(name == null || (name.isNotEmpty() && name == Settings.cleanName(name))) { "The $label name must be 1 to ${Settings.NAME_MAX} letters or digits, the first character in capital" }
        }
        val count = ranges.size
        GeneratorConfig(ranges) // Checks the ranges: not empty, at most MAX_RANGES, valid.
        require(targets.size == count && minMoves.size == count) {
            "The game has $count challenges but the save has ${targets.size} targets and ${minMoves.size} minimums"
        }
        require(currentChallenge in 1..count) { "Challenge $currentChallenge is outside the game (1 to $count)" }
        require(history.size == currentChallenge && timesMillis.size == currentChallenge) {
            "History and times must have $currentChallenge elements, found ${history.size} and ${timesMillis.size}"
        }
        require(timesMillis.none { it < 0 }) { "Negative time in the save" }
        val pieces = firstBoard.pieceCounts()
        require(firstBoard.occupied.size in Board.DEFAULT_PIECES..shape.maxPieces) {
            "A $shape game has ${Board.DEFAULT_PIECES} to ${shape.maxPieces} pieces, not ${firstBoard.occupied.size}"
        }
        require((targets + board).all { it.pieceCounts() == pieces }) { "All boards must have the same pieces" }
        require((targets + board).all { it.shape == shape }) { "All boards must have the same size" }
        require(history.all { events -> events.all { it !is HistoryEvent.Play || (it.move.from in shape && it.move.to in shape) } }) {
            "A move uses a square outside the $shape board"
        }
        var previousMin = 0
        for ((index, range) in ranges.withIndex()) {
            val allowed = maxOf(range.first, previousMin)..range.last
            require(minMoves[index] in allowed) { "Challenge ${index + 1}: minimum ${minMoves[index]} is outside $allowed" }
            previousMin = minMoves[index]
        }
        require(!lostByTime || timeLimit != null) { "A game lost by time needs a time limit" }
        require(!lostByTime || board != targets[currentChallenge - 1]) { "A challenge that is solved is not lost by time" }
        if (timeLimit != null) {
            for ((index, time) in timesMillis.withIndex()) {
                val limit = timeLimitMillis(minMoves[index], timeLimit, shape.side)
                if (lostByTime && index == currentChallenge - 1) {
                    require(time == limit) { "Challenge ${index + 1} is lost by time, so its time must be $limit, not $time" }
                } else {
                    require(time < limit) { "Challenge ${index + 1} took $time ms, but its limit is $limit ms and the game is not lost" }
                }
            }
        }
        require(blind || history.none { HistoryEvent.Look in it }) { "Only a blind game has looks at the Reto" }
        for ((index, events) in history.withIndex()) {
            try { events.appliedPlays() } catch (e: IllegalArgumentException) {
                throw IllegalArgumentException("Challenge ${index + 1}: ${e.message}", e)
            }
        }
    }

    /** The size of the board of the game (GUIA.md section 10, improvement 29). */
    val shape: BoardShape get() = firstBoard.shape

    /** The challenges, rebuilt from the saved boards (GUIA.md section 5). */
    val challenges: List<Challenge>
        get() {
            var previousMin = 0
            return ranges.indices.map { i ->
                val allowed = maxOf(ranges[i].first, previousMin)..ranges[i].last
                previousMin = minMoves[i]
                Challenge(i + 1, if (i == 0) firstBoard else targets[i - 1], targets[i], allowed, minMoves[i])
            }
        }

    /** The game this save continues. It does not run the generator. */
    fun toGame(): Game = Game(seed, firstBoard.pieceCounts().flatMap { (type, n) -> List(n) { type } }, color, challenges, ranges)

    /**
     * The same game from challenge 1: same first board, same challenges, no moves and no time ("Jugar otra vez", GUIA.md
     * section 10, improvement 4). It keeps the seed, the time limit and the names. A loss by time is dropped.
     */
    fun restarted(): SavedGame =
        copy(currentChallenge = 1, board = firstBoard, history = listOf(emptyList()), timesMillis = listOf(0L), lostByTime = false)

    /**
     * This game as a challenge for another person (GUIA.md section 10, improvement 5): [restarted], with the name of who
     * sends it ([from], cleaned like a name of the settings) and no player, because who opens it writes their own name.
     */
    fun asChallenge(from: String): SavedGame {
        val name = Settings.cleanName(from)
        require(name.isNotEmpty()) { "A challenge needs the name of who sends it" }
        return restarted().copy(challengeFrom = name, player = null)
    }

    /** Moves per challenge, as the counter shows them (GUIA.md sections 6 and 7). */
    val movesPerChallenge: List<Int> get() = history.map { it.moveCounter() }

    /** Total of moves (GUIA.md section 7). Derived, so it can never disagree with the history. */
    val totalMoves: Int get() = movesPerChallenge.sum()

    /** Hints used per challenge (GUIA.md section 6). */
    val hintsPerChallenge: List<Int> get() = history.map { it.hintCount() }

    /** Playing, solved and waiting for "Siguiente", finished, or lost by time (GUIA.md sections 8 and 10, improvement 2). */
    val status: GameStatus
        get() = when {
            lostByTime -> GameStatus.LOST
            board != targets[currentChallenge - 1] -> GameStatus.PLAYING
            currentChallenge < ranges.size -> GameStatus.CHALLENGE_SOLVED
            else -> GameStatus.FINISHED
        }

    companion object {
        /**
         * A new save at the start of [game], challenge 1, no moves, time 0. [timeLimit] is the rule of this game, or null.
         * [player] is the name of who plays, cleaned like a name of the settings: an empty one is no name.
         */
        fun start(game: Game, timeLimit: TimeLimit? = null, player: String? = null, blind: Boolean = false, custom: Boolean = false): SavedGame = SavedGame(
            generatorVersion = GameGenerator.VERSION,
            seed = game.seed,
            ranges = game.ranges,
            color = game.color,
            firstBoard = game.challenges.first().start,
            targets = game.challenges.map { it.target },
            minMoves = game.challenges.map { it.minMoves },
            currentChallenge = 1,
            board = game.challenges.first().start,
            history = listOf(emptyList()),
            timesMillis = listOf(0L),
            timeLimit = timeLimit,
            player = player?.let(Settings::cleanName)?.takeIf { it.isNotEmpty() },
            blind = blind,
            custom = custom,
        )
    }
}
