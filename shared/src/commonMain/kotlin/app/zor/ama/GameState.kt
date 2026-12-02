package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.zor.ama.core.timeLimitMillis
import app.zor.ama.core.Board
import app.zor.ama.core.Challenge
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.Difficulty
import app.zor.ama.core.DayDate
import app.zor.ama.core.GameSession
import app.zor.ama.core.HistoryEvent
import app.zor.ama.core.Search
import app.zor.ama.core.GameStatus
import app.zor.ama.core.GameSummary
import app.zor.ama.core.MAX_STARS
import app.zor.ama.core.SavedGame
import app.zor.ama.core.Square
import app.zor.ama.core.RetoFade
import app.zor.ama.core.StuckHint
import app.zor.ama.core.stars
import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource

/** The notice when a dragged piece is let go on another piece (GUIA.md section 6, version 3.4). */
internal const val PIECES_DO_NOT_CAPTURE = "Las piezas no se comen. Elija una casilla libre."

/**
 * Makes a [GameSession] observable by Compose and holds the selection of the piece. It has no game rules: legality,
 * counter, undo and "solved" come from [GameSession]. Every change bumps [version], so each getter that reads it
 * makes the screen draw again.
 */
class GameState(
    private val session: GameSession,
    /** The name of the game in the library (GUIA.md section 8, Mis partidas): `p-<milliseconds>-<4 digits>`. */
    val id: String,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) {
    private var version by mutableIntStateOf(0)

    /**
     * Called after every change of the game and when the clock stops, so the screen can save it (GUIA.md section 10,
     * improvement 24). It runs on the thread of the interface. Whether there is something to save is [hasEvents].
     */
    var onSave: () -> Unit = {}

    /**
     * Called with every change of the board: a move, a hint, an undo, a redo or a restart (GUIA.md section 10,
     * improvement 20). The screen vibrates the phone if the option is on. It is not called for an illegal tap.
     */
    var onHaptic: () -> Unit = {}

    /** Called once when a move solves the last challenge. The screen adds the game to the statistics (improvement 21). */
    var onFinished: () -> Unit = {}

    /**
     * The save text that is in the library for this game, or null if there is none. The screen writes the game only when
     * its text is different, so opening a game and leaving it does not touch its file or its date (GUIA.md section 8).
     */
    internal var lastSavedText: String? = null

    /** The game has at least one event. A game with none is not saved (GUIA.md section 8). */
    val hasEvents: Boolean get() = session.toSaved().history.any { it.isNotEmpty() }

    /**
     * Called with each sound the game makes. The screen sets it and plays only with the Sound option on. It runs on
     * the thread of the interface.
     */
    var onSound: (Sound) -> Unit = {}

    private val clock = GameClock(session, timeSource)

    /** The last change of the board was a hint or a redo: its piece slides slowly (defect D2 of FASE-8b.md). */
    var slowSlide by mutableStateOf(false)
        private set

    private var selectedSquare by mutableStateOf<Square?>(null)

    /**
     * Selected piece and its destinations. Always cleared when the board changes or the challenge is solved. Releasing
     * the piece starts the 20 s of the stuck notice again (GUIA.md section 10, improvement 8).
     */
    var selected: Square?
        get() = selectedSquare
        private set(value) {
            if (selectedSquare != null && value == null) {
                releasedAtMillis = challengeClockMillis()
                stuckTimeUp = false
            }
            selectedSquare = value
        }
    var targets by mutableStateOf(emptySet<Square>())
        private set

    /**
     * Short message for an illegal tap (GUIA.md section 6). [noticeId] changes with every message, so the screen
     * can clear it after a moment even when the same text comes twice.
     */
    var notice by mutableStateOf<String?>(null)
        private set
    var noticeId by mutableIntStateOf(0)
        private set

    val seed: Long get() = session.game.seed

    /** The day of the daily challenge (GUIA.md section 10, improvement 16), or null for a normal game. */
    val dailyDate: DayDate? get() = DailyChallenge.dateOf(seed)

    /** Who sent this game as a challenge (GUIA.md section 10, improvement 5), or null. */
    val challengeFrom: String? get() = session.toSaved().challengeFrom

    /** Writes [name] as the player if the game has none (a challenge that was just opened). True if it was written. */
    fun claimPlayer(name: String): Boolean = session.claimPlayer(name)

    /** The level of difficulty of the game, deduced from its ranges (GUIA.md section 10, improvement 28). Null if unknown. */
    val level: Difficulty? get() = Difficulty.of(session.game.ranges)
    val challengeCount: Int get() = session.game.challenges.size

    /** The side of the board of the game: 3 or 4 (GUIA.md section 10, improvement 29). */
    val side: Int get() = session.game.shape.side
    val pieceColor get() = session.game.color

    val challenge: Challenge
        get() { version; return session.challenge }
    val board: Board
        get() { version; return session.board }
    val status: GameStatus
        get() { version; return session.status }
    val moveCounter: Int
        get() { version; return session.moveCounter }

    /** No piece has moved in this challenge yet. A look ("Mirar") or a soft hint moves nothing, so it stays true. */
    val untouched: Boolean
        get() { version; return session.events.none { it is HistoryEvent.Play } }
    /** The challenge has no event yet, not even a look or a soft hint. */
    val noEvents: Boolean
        get() { version; return session.events.isEmpty() }

    /** The time of the clock in this challenge when the last chosen piece was released (GUIA.md section 10, improvement 8). */
    private var releasedAtMillis = 0L

    /**
     * The 20 s of the stuck notice are over. [refreshStuckClock] writes it twice a second, but Compose only draws again
     * when the value changes.
     */
    private var stuckTimeUp by mutableStateOf(false)

    /** The notice "Toque una pieza para moverla" can come: challenge 1 being played, no event and no piece chosen. */
    val mayGetStuck: Boolean
        get() = StuckHint.show(challengeNumber, noEvents, selected != null, !locked, StuckHint.STUCK_MILLIS)

    /** The notice "Toque una pieza para moverla" shows (GUIA.md section 10, improvement 8). */
    val stuck: Boolean
        get() = stuckTimeUp && mayGetStuck

    /** Reads the time of the clock in this challenge for [stuck]. The screen calls it while [mayGetStuck]. */
    fun refreshStuckClock() {
        stuckTimeUp = StuckHint.show(challengeNumber, noEvents, selected != null, !locked, challengeClockMillis(), releasedAtMillis)
    }

    /**
     * The time of the clock in this challenge from which the 20 s of the stuck notice count. A piece in the hand counts
     * as released now. The screen keeps it when the phone turns (see [restoreStuckRelease]).
     */
    val stuckReleasedAtMillis: Long
        get() = if (selectedSquare != null) challengeClockMillis() else releasedAtMillis

    /** Gives back the time of [stuckReleasedAtMillis] to a game that was built again from its save text. */
    fun restoreStuckRelease(millis: Long) {
        releasedAtMillis = millis.coerceIn(0L, challengeClockMillis())
    }

    private fun challengeClockMillis(): Long = session.elapsedMillis.last() + clock.pendingMillis()

    val canUndo: Boolean
        get() { version; return session.canUndo }
    val canRestart: Boolean
        get() { version; return session.canRestart }
    val canRedo: Boolean
        get() { version; return session.canRedo }
    val hintCount: Int
        get() { version; return session.hintCount }
    val challengeNumber: Int
        get() { version; return session.challengeNumber }
    val totalMoves: Int
        get() { version; return session.totalMoves }
    val summary: GameSummary
        get() { version; flushClock(); return session.summary }

    /**
     * A copy of the game for "Faltan" and the soft hint mark. The screen runs it off the main thread
     * ([rememberMovesLeft], [rememberMarkedSquare]); it changes with every change of the game.
     */
    val search: Search
        get() { version; return session.search() }

    /**
     * Moves left to the Reto (GUIA.md section 10, improvement 19), searched now on the calling thread. The BFS runs once
     * per change of the game. The screen uses [rememberMovesLeft] instead.
     */
    val movesLeft: Int
        get() {
            val current = version
            if (movesLeftVersion != current) {
                movesLeftCache = session.movesLeft()
                movesLeftVersion = current
            }
            return movesLeftCache
        }
    private var movesLeftCache = 0
    private var movesLeftVersion = -1

    /** The final summary is on screen instead of the boards (GUIA.md section 7). */
    var showingSummary by mutableStateOf(false)
        private set

    /** The challenge is solved (waiting for "Siguiente", or the last one). */
    val solved: Boolean get() = status == GameStatus.CHALLENGE_SOLVED || status == GameStatus.FINISHED

    /** The time of the challenge ran out and the game is lost (GUIA.md section 10, improvement 2). */
    val lost: Boolean get() = status == GameStatus.LOST

    /** The board is locked: the challenge is solved, the game is finished or it is lost. */
    val locked: Boolean get() = status != GameStatus.PLAYING

    /** The game has a time limit (improvement 2). It is a rule of the game, so it never changes. */
    val hasTimeLimit: Boolean get() = session.toSaved().timeLimit != null

    private var tickVersion by mutableIntStateOf(0)

    /** The game was already lost when this state was made, or the loss was announced: it is announced only once. */
    private var lostAnnounced = session.status == GameStatus.LOST

    /**
     * Time left for the current challenge, in milliseconds, or null without a time limit. It counts the time that the
     * clock has not added yet, and it changes with every [tick].
     */
    val remainingMillis: Long?
        get() {
            version
            tickVersion
            val left = session.remainingMillis ?: return null
            val running = if (session.status == GameStatus.PLAYING) clock.pendingMillis() else 0L
            return (left - running).coerceAtLeast(0L)
        }

    /** A game whose Reto is covered after a few seconds (GUIA.md section 10, improvement 30). */
    val blind: Boolean get() = session.blind

    /** The free look: a challenge with no event shows its Reto. */
    private var retoShown by mutableStateOf(session.blind && session.events.isEmpty())

    /** Changes with every look, so the screen starts its timer again; [lookMillis] is how long this one lasts. */
    var lookId by mutableIntStateOf(0)
        private set
    var lookMillis = RetoFade.FIRST_LOOK_MILLIS
        private set

    /** When the current look started, so the pieces of the Reto fade out at its end (improvement 30). */
    private var lookStart: ComparableTimeMark = timeSource.markNow()

    /**
     * The screen starts the timer of the look: the fade starts counting from the same moment, so the last piece fades
     * out just when the Reto is covered.
     */
    internal fun restartLookTime() {
        lookStart = timeSource.markNow()
    }

    /** Milliseconds since the current look started. The screen reads it on every frame of the fade. */
    fun lookElapsedMillis(): Long = lookStart.elapsedNow().inWholeMilliseconds

    /** The Reto is covered now. A solved challenge and a game that is over always show it. */
    val retoHidden: Boolean get() = blind && !locked && !retoShown

    private fun showReto(millis: Long) {
        if (!blind) return
        lookMillis = millis
        lookStart = timeSource.markNow()
        retoShown = true
        lookId++
    }

    /** The time of a look is over: the screen calls it. */
    fun hideReto() {
        retoShown = false
    }

    /** "Mirar": shows the covered Reto and costs 1 move. */
    fun look() {
        if (!retoHidden) return
        flushAndCheck()
        if (session.look()) {
            changed()
            showReto(RetoFade.LOOK_MILLIS)
        }
    }

    /** The square a soft hint marks (improvement 31), or null, searched now. The screen uses [rememberMarkedSquare]. */
    val markedSquare: Square?
        get() {
            val current = version
            if (markedVersion != current) {
                markedCache = session.markedSquare
                markedVersion = current
            }
            return markedCache
        }
    private var markedCache: Square? = null
    private var markedVersion = -1

    /** Stars of the challenge on screen once it is solved (GUIA.md section 10, improvement 14), or null. */
    val challengeStars: Int? get() = if (solved) stars(moveCounter, challenge.minMoves, hintCount) else null

    /** The last challenge is solved: there is no "Siguiente". */
    val finished: Boolean get() = status == GameStatus.FINISHED

    /** The challenge is solved and there are more (GUIA.md section 6). */
    val canNext: Boolean get() = status == GameStatus.CHALLENGE_SOLVED

    /** A tap on a square of the Juego board (GUIA.md section 6). */
    fun onTap(square: Square) {
        val result = tap(selected, square, board) { session.legalMoves(it) }
        when (result) {
            is TapResult.Select -> { selected = result.square; targets = result.targets }
            is TapResult.Move -> {
                flushAndCheck()
                if (session.play(result.from, result.to)) played() else changed()
            }
            TapResult.Deselect -> {
                if (square != selected) illegal("Esa casilla no vale")
                clearSelection()
            }
            TapResult.Ignore -> if (board.pieceAt(square) != null) illegal("Esa pieza no se puede mover")
        }
    }

    /**
     * The finger starts to drag the piece on [square] (GUIA.md section 6). It selects the piece and shows its
     * destinations, as a tap does. False, and nothing is dragged, if there is no piece that can move there.
     */
    fun onDragStart(square: Square): Boolean {
        val destinations = session.legalMoves(square)
        if (board.pieceAt(square) == null || destinations.isEmpty()) {
            if (board.pieceAt(square) != null) illegal("Esa pieza no se puede mover")
            return false
        }
        selected = square
        targets = destinations
        return true
    }

    /**
     * The dragged piece is let go on [square], or outside the board when it is null. A legal square plays the move
     * with the same rules as a tap, so taking the piece back is undo too. The same square keeps the piece selected,
     * so a short drag acts as a tap.
     */
    fun onDrop(square: Square?) {
        val from = selected ?: return
        when {
            square == from -> Unit
            square == null -> clearSelection()
            square in targets -> {
                flushAndCheck()
                if (session.play(from, square)) played() else changed()
            }
            else -> {
                // There are no captures (GUIA.md sections 3 and 6): the notice says so when the piece lands on another.
                illegal(if (board.pieceAt(square) != null) PIECES_DO_NOT_CAPTURE else "Esa casilla no vale")
                clearSelection()
            }
        }
    }

    fun undo() {
        flushAndCheck()
        if (session.undo()) played()
    }

    /** Puts back the move that was undone (GUIA.md section 6 and section 10, improvement 22). */
    fun redo() {
        flushAndCheck()
        if (session.redo()) played(slow = true)
    }

    /**
     * Returns the Juego to the start of the challenge (GUIA.md section 10, improvement 18). The screen asks the
     * player first, because a restart cannot be undone.
     */
    fun restart() {
        flushAndCheck()
        if (session.restart()) played()
    }

    /**
     * The game makes the next move of a shortest solution (GUIA.md section 6). With [soft] (improvement 31) it first
     * only marks the piece; asked again with the mark on, it moves it.
     */
    fun hint(soft: Boolean = false) {
        flushAndCheck()
        // The soft hint only writes its event: the mark is searched off the main thread (rememberMarkedSquare).
        if (soft && !session.marking) {
            if (session.softHint()) changed()
        } else if (session.hint() != null) {
            played(slow = true)
        }
    }

    /** Goes on to the next challenge. Only when the current one is solved. */
    fun next() {
        flushAndCheck() // The wait with the challenge solved does not count: the session ignores it.
        if (session.next()) {
            clock.resetTicTac()
            changed()
            showReto(RetoFade.FIRST_LOOK_MILLIS)
        }
    }

    /**
     * The app is visible: the clock of the challenge runs (GUIA.md section 7). It only adds time while the challenge
     * is being played, because the session ignores time with the challenge solved or the game finished.
     */
    fun startClock() {
        clock.start()
        // The free look again while the challenge has no event: opening the game or coming back to the app.
        if (session.events.isEmpty()) showReto(RetoFade.FIRST_LOOK_MILLIS)
    }

    /**
     * The screen calls it a few times a second while the game has a time limit (GUIA.md section 10, improvement 2). It
     * adds the running time, redraws the remaining time and, when the time ran out, announces that the game is lost.
     */
    fun tick() {
        flushAndCheck()
        if (session.status == GameStatus.PLAYING && hasTimeLimit) {
            tickVersion++
            ticTac()
        }
    }

    /** The tic-tac of the last quarter of the time, at least 15 seconds (GUIA.md section 10, improvement 10). */
    private fun ticTac() {
        val left = remainingMillis ?: return
        val limit = session.toSaved().timeLimit ?: return
        if (clock.ticDue(left, timeLimitMillis(challenge.minMoves, limit, session.toSaved().shape.side))) onSound(Sound.TICK)
    }

    /**
     * The app is in the background or closed: the time so far is added, the clock stops and the game is saved. If the
     * time ran out the game is lost and it is announced, without a sound because the app is not visible.
     */
    fun stopClock() {
        flushAndCheck(sound = false)
        clock.stop()
        onSave()
    }

    /**
     * The progress to save (GUIA.md section 8), with the running time added. It never loses the game: the time stops
     * 1 ms before the limit, and the next [tick], [stopClock] or move decides the loss and announces it once.
     */
    fun toSaved(): SavedGame {
        flushClock()
        return session.toSaved()
    }

    /** Shows a short message under the boards, like the notice of an illegal tap. */
    fun showError(text: String) = showNotice(text)

    /** Time of each challenge started, in milliseconds, with the running time added. */
    val elapsedMillis: List<Long>
        get() { flushClock(); return session.elapsedMillis }

    private fun flushClock(allowLoss: Boolean = false) = clock.flush(allowLoss)

    /**
     * Adds the running time and, if it ran out the time of the challenge, announces the loss once: the screen redraws,
     * the sound of the time up plays (if [sound]) and [onFinished] is called.
     */
    private fun flushAndCheck(sound: Boolean = true) {
        flushClock(allowLoss = true)
        if (!lostAnnounced && session.status == GameStatus.LOST) {
            lostAnnounced = true
            changed()
            if (sound) onSound(Sound.TIME_UP)
            onFinished()
        }
    }

    /** Shows the summary. Only when the game is finished or lost. */
    fun openSummary() {
        if (finished || lost) showingSummary = true
    }

    fun closeSummary() {
        showingSummary = false
    }

    fun clearNotice() {
        notice = null
    }

    /**
     * The board changed by a move, an undo or a hint: the sound is the move, or the one of the challenge or the game
     * solved by it (GUIA.md section 10, improvement 9).
     */
    private fun played(slow: Boolean = false) {
        slowSlide = slow
        changed()
        onSound(
            when {
                finished -> Sound.FINISHED
                solved -> if (challengeStars == MAX_STARS) Sound.SOLVED_THREE_STARS else Sound.SOLVED
                else -> Sound.MOVE
            },
        )
        onHaptic()
        if (finished) onFinished()
    }

    private fun illegal(text: String) {
        showNotice(text)
        onSound(Sound.ILLEGAL)
    }

    private fun changed() {
        version++
        notice = null
        clearSelection()
        onSave()
    }

    private fun showNotice(text: String) {
        notice = text
        noticeId++
    }

    private fun clearSelection() {
        selected = null
        targets = emptySet()
    }
}
