package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.DayDate
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.Solver
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md sections 3 and 6: tap to move, move counter, undo, and a solved challenge locks the board. */
class GameStateTest {
    private fun newState(seed: Long = 1L) = GameState(GameSession.start(GameGenerator.generate(seed)), id = "p-1-1111")

    private fun solution(state: GameState) =
        Solver.solve(state.board, state.challenge.target)!!.moves

    @Test
    fun startsWithZeroMovesAndNothingSelected() {
        val state = newState()
        assertEquals(0, state.moveCounter)
        assertNull(state.selected)
        assertTrue(state.targets.isEmpty())
        assertFalse(state.solved)
        assertFalse(state.canUndo)
    }

    @Test
    fun tappingAPieceSelectsItAndShowsItsDestinations() {
        val state = newState()
        val move = solution(state).first()
        state.onTap(move.from)
        assertEquals(move.from, state.selected)
        assertTrue(move.to in state.targets)
        assertEquals(0, state.moveCounter)
    }

    @Test
    fun tapAndTapMovesAndCounts() {
        val state = newState()
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        assertEquals(1, state.moveCounter)
        assertNull(state.selected)
        assertTrue(state.canUndo)
    }

    @Test
    fun playingTheSolutionSolvesTheChallengeWithTheMinimum() {
        val state = newState()
        val moves = solution(state)
        moves.forEach { state.onTap(it.from); state.onTap(it.to) }
        assertTrue(state.solved)
        assertEquals(state.challenge.minMoves, state.moveCounter)
        assertEquals(moves.size, state.moveCounter)
    }

    @Test
    fun aSolvedChallengeLocksTheBoard() {
        val state = newState()
        solution(state).forEach { state.onTap(it.from); state.onTap(it.to) }
        val board = state.board
        val piece = board.occupied.keys.first()
        state.onTap(piece)
        assertNull(state.selected)
        assertEquals(board, state.board)
        assertFalse(state.canUndo)
        assertEquals(GameStatus.CHALLENGE_SOLVED, state.status)
    }

    @Test
    fun undoGoesBackAndLowersTheCounter() {
        val state = newState()
        val before = state.board
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        state.undo()
        assertEquals(before, state.board)
        assertEquals(0, state.moveCounter)
        assertFalse(state.canUndo)
    }

    @Test
    fun tappingThePieceBackIsUndo() {
        // GUIA.md section 6: returning the piece by hand is undo, so the counter goes back as with the button.
        val state = newState()
        val before = state.board
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        state.onTap(move.to)
        state.onTap(move.from)
        assertEquals(before, state.board)
        assertEquals(0, state.moveCounter)
        assertFalse(state.canUndo)
    }

    @Test
    fun draggingAPieceToALegalSquareMovesItAndCounts() {
        // GUIA.md section 6: a piece can also be dragged.
        val state = newState()
        val move = solution(state).first()
        assertTrue(state.onDragStart(move.from))
        assertEquals(move.from, state.selected)
        assertTrue(move.to in state.targets)
        state.onDrop(move.to)
        assertEquals(1, state.moveCounter)
        assertNull(state.selected)
        assertNull(state.notice)
    }

    @Test
    fun draggingThePieceBackIsUndo() {
        // GUIA.md section 6: the same rule as with taps.
        val state = newState()
        val before = state.board
        val move = solution(state).first()
        state.onDragStart(move.from)
        state.onDrop(move.to)
        state.onDragStart(move.to)
        state.onDrop(move.from)
        assertEquals(before, state.board)
        assertEquals(0, state.moveCounter)
        assertFalse(state.canUndo)
    }

    @Test
    fun droppingOnAnIllegalSquareShowsANoticeAndKeepsTheBoard() {
        val state = newState()
        val board = state.board
        val move = solution(state).first()
        state.onDragStart(move.from)
        val illegal = BoardShape.SMALL.squares.first { it != move.from && it !in state.targets }
        state.onDrop(illegal)
        assertNotNull(state.notice)
        assertEquals(board, state.board)
        assertNull(state.selected)
    }

    @Test
    fun droppingOnAnotherPieceSaysThatPiecesDoNotCapture() {
        // GUIA.md section 6 (version 3.4): there are no captures, and the notice says so.
        val state = newState()
        val board = state.board
        val from = board.occupied.keys.first { state.onDragStart(it) }
        val other = board.occupied.keys.first { it != from }
        state.onDrop(other)
        assertEquals(PIECES_DO_NOT_CAPTURE, state.notice)
        assertEquals(board, state.board)
        assertNull(state.selected)
        // An empty square that is not a destination keeps the old notice.
        state.onDragStart(from)
        val empty = BoardShape.SMALL.squares.first { board.pieceAt(it) == null && it !in state.targets }
        state.onDrop(empty)
        assertEquals("Esa casilla no vale", state.notice)
    }

    @Test
    fun tappingAnotherPieceStillChoosesIt() {
        // GUIA.md section 6 (version 3.4): a tap on another piece that can move chooses it, without a notice.
        val state = newState()
        val movable = state.board.occupied.keys.filter { state.board.legalMoves(it).isNotEmpty() }
        state.onTap(movable[0])
        state.onTap(movable[1])
        assertEquals(movable[1], state.selected)
        assertNull(state.notice)
    }

    @Test
    fun droppingOutsideTheBoardChangesNothing() {
        val state = newState()
        val board = state.board
        state.onDragStart(solution(state).first().from)
        state.onDrop(null)
        assertEquals(board, state.board)
        assertNull(state.selected)
        assertNull(state.notice)
    }

    @Test
    fun droppingOnTheSameSquareKeepsThePieceSelectedForATap() {
        val state = newState()
        val move = solution(state).first()
        state.onDragStart(move.from)
        state.onDrop(move.from)
        assertEquals(move.from, state.selected)
        state.onTap(move.to)
        assertEquals(1, state.moveCounter)
    }

    @Test
    fun anEmptySquareOrASolvedChallengeCannotBeDragged() {
        val state = newState()
        val empty = BoardShape.SMALL.squares.first { state.board.pieceAt(it) == null }
        assertFalse(state.onDragStart(empty))
        repeat(state.challenge.minMoves) { state.hint() }
        val piece = state.board.occupied.keys.first()
        assertFalse(state.onDragStart(piece))
        assertNull(state.selected)
    }

    @Test
    fun undoClearsTheSelection() {
        val state = newState()
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        state.onTap(solution(state).first().from)
        state.undo()
        assertNull(state.selected)
        assertTrue(state.targets.isEmpty())
    }

    @Test
    fun hintPlaysTheNextMoveOfASolutionAndCountsAsAMoveAndAHint() {
        val state = newState()
        val first = solution(state).first()
        val expected = state.board.move(first)
        state.hint()
        assertEquals(expected, state.board)
        assertEquals(1, state.moveCounter)
        assertEquals(1, state.hintCount)
    }

    @Test
    fun theHintAndTheRedoSlideSlowlyButAMoveAndAnUndoDoNot() {
        // Defect D2 of FASE-8b.md: the piece of a hint or a redo moves slowly, so the player sees it.
        val state = newState()
        assertFalse(state.slowSlide)
        state.hint()
        assertTrue(state.slowSlide, "hint")
        state.undo()
        assertFalse(state.slowSlide, "undo")
        state.redo()
        assertTrue(state.slowSlide, "redo")
        state.undo()
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        assertFalse(state.slowSlide, "a move")
    }

    @Test
    fun undoingAHintKeepsBothCounters() {
        // GUIA.md section 6: asking for a hint and undoing it costs 1.
        val state = newState()
        val before = state.board
        state.hint()
        state.undo()
        assertEquals(before, state.board)
        assertEquals(1, state.moveCounter)
        assertEquals(1, state.hintCount)
    }

    @Test
    fun hintsInARowSolveTheChallenge() {
        val state = newState()
        repeat(state.challenge.minMoves) { state.hint() }
        assertTrue(state.solved)
        assertEquals(state.challenge.minMoves, state.hintCount)
    }

    @Test
    fun aSolvedChallengeGivesNoHint() {
        val state = newState()
        repeat(state.challenge.minMoves) { state.hint() }
        val board = state.board
        state.hint()
        assertEquals(board, state.board)
        assertEquals(state.challenge.minMoves, state.hintCount)
    }

    @Test
    fun nextGoesToTheFollowingChallengeOnlyWhenSolved() {
        val state = newState()
        assertFalse(state.canNext)
        state.next()
        assertEquals(1, state.challengeNumber)
        repeat(state.challenge.minMoves) { state.hint() }
        assertTrue(state.canNext)
        state.next()
        assertEquals(2, state.challengeNumber)
        assertEquals(0, state.moveCounter)
        assertEquals(0, state.hintCount)
        assertFalse(state.solved)
    }

    @Test
    fun theLastChallengeSolvedFinishesTheGameAndHasNoNext() {
        val state = newState()
        repeat(state.challengeCount - 1) {
            repeat(state.challenge.minMoves) { state.hint() }
            state.next()
        }
        assertEquals(state.challengeCount, state.challengeNumber)
        repeat(state.challenge.minMoves) { state.hint() }
        assertEquals(GameStatus.FINISHED, state.status)
        assertTrue(state.finished)
        assertFalse(state.canNext)
    }

    @Test
    fun tappingAnIllegalSquareShowsANoticeAndKeepsTheBoard() {
        val state = newState()
        val board = state.board
        val move = solution(state).first()
        state.onTap(move.from)
        val illegal = (board.occupied.keys + BoardShape.SMALL.squares).first { it != move.from && it !in state.targets && board.pieceAt(it) == null }
        state.onTap(illegal)
        assertNotNull(state.notice)
        assertEquals(board, state.board)
        assertEquals(0, state.moveCounter)
    }

    @Test
    fun aLegalMoveShowsNoNotice() {
        val state = newState()
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        assertNull(state.notice)
    }

    @Test
    fun movesLeftStartsAtTheMinimumAndFallsWithEachMoveOfTheSolution() {
        // GUIA.md section 10, improvement 19.
        val state = newState()
        assertEquals(state.challenge.minMoves, state.movesLeft)
        val move = solution(state).first()
        state.onTap(move.from)
        state.onTap(move.to)
        assertEquals(state.challenge.minMoves - 1, state.movesLeft)
        state.undo()
        assertEquals(state.challenge.minMoves, state.movesLeft)
    }

    // GUIA.md section 10, improvement 18: restart the challenge.

    @Test
    fun restartReturnsTheBoardToTheStartAndTakesTheMovesOff() {
        val state = newState()
        val start = state.board
        val hinted = solution(state).first()
        state.hint()
        // A move that leaves the solution and does not take the hint back by hand, so the challenge is not solved
        // whatever its minimum is and the move counts as a move.
        val best = solution(state).first()
        val other = BoardShape.SMALL.squares.flatMap { from -> state.board.legalMoves(from).map { from to it } }
            .first { (from, to) -> (from != best.from || to != best.to) && (from != hinted.to || to != hinted.from) }
        state.onTap(other.first); state.onTap(other.second)
        assertFalse(state.solved)
        assertEquals(2, state.moveCounter)
        assertTrue(state.canRestart)
        state.restart()
        assertEquals(start, state.board)
        assertEquals(1, state.moveCounter, "the hint stays in the counter (GUIA 10-18)")
        assertEquals(1, state.hintCount)
        assertFalse(state.canRestart)
        assertFalse(state.canUndo, "a restart cannot be undone")
        assertNull(state.selected)
    }

    @Test
    fun restartWithNoMovesDoesNothing() {
        val state = newState()
        val sounds = mutableListOf<Sound>()
        state.onSound = { sounds += it }
        assertFalse(state.canRestart)
        state.restart()
        assertEquals(0, state.moveCounter)
        assertTrue(sounds.isEmpty())
    }

    @Test
    fun restartIsNotPossibleWithTheChallengeSolved() {
        val state = newState()
        solution(state).forEach { state.onTap(it.from); state.onTap(it.to) }
        assertTrue(state.solved)
        assertFalse(state.canRestart)
        val board = state.board
        state.restart()
        assertEquals(board, state.board)
    }

    @Test
    fun restartMakesTheMoveSoundAndKeepsTheSavedGameInStep() {
        val state = newState()
        val sounds = mutableListOf<Sound>()
        state.onSound = { sounds += it }
        solution(state).first().let { state.onTap(it.from); state.onTap(it.to) }
        sounds.clear()
        state.restart()
        assertEquals(listOf(Sound.MOVE), sounds)
        val saved = state.toSaved()
        assertEquals(state.board, saved.board)
        assertEquals(app.zor.ama.core.HistoryEvent.Restart, saved.history.last().last())
    }

    // GUIA.md section 10, improvement 16: the daily challenge is known by its seed.

    @Test
    fun aGameWithTheSeedOfADateIsTheDailyChallenge() {
        val daily = GameState(GameSession.start(DailyChallenge.game(DayDate(2026, 11, 20))), id = "p-1-1111")
        assertEquals(DayDate(2026, 11, 20), daily.dailyDate)
        assertEquals(7, daily.challengeCount)
        assertNull(newState(seed = 1L).dailyDate)
    }

    // GUIA.md section 8 and section 10, improvement 24: every change of the game is saved.

    @Test
    fun aNewGameHasNoEventsSoItIsNotSaved() {
        assertFalse(newState().hasEvents)
        val state = newState()
        state.onTap(solution(state).first().from) // Only a selection.
        assertFalse(state.hasEvents)
    }

    @Test
    fun everyChangeOfTheGameCallsOnSave() {
        val state = newState()
        var saves = 0
        state.onSave = { saves++ }
        val first = solution(state).first()
        state.onTap(first.from)
        assertEquals(0, saves, "selecting a piece changes nothing in the game")
        state.onTap(first.to)
        assertEquals(1, saves)
        assertTrue(state.hasEvents)
        state.undo()
        assertEquals(2, saves)
        state.hint()
        assertEquals(3, saves)
        state.undo()
        state.restart() // Nothing to restart after the undo: no change, no save.
        assertEquals(4, saves)
        state.hint()
        state.restart()
        assertEquals(6, saves)
    }

    @Test
    fun nextAndTheClockCallOnSaveToo() {
        val state = newState()
        var saves = 0
        repeat(state.challenge.minMoves) { state.hint() }
        state.onSave = { saves++ }
        state.next()
        assertEquals(1, saves)
        state.stopClock()
        assertEquals(2, saves, "going to the background saves the time")
    }

    @Test
    fun aGameKeepsItsId() {
        val state = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-9-9999")
        assertEquals("p-9-9999", state.id)
    }

    @Test
    fun onFinishedIsCalledOnceWhenTheLastChallengeIsSolved() {
        val state = newState()
        var finished = 0
        state.onFinished = { finished++ }
        repeat(state.challengeCount - 1) { repeat(state.challenge.minMoves) { state.hint() }; state.next() }
        assertEquals(0, finished)
        repeat(state.challenge.minMoves) { state.hint() }
        assertTrue(state.finished)
        assertEquals(1, finished)
        state.stopClock()
        assertEquals(1, finished, "the clock does not finish a game again")
    }

    // GUIA.md section 10, improvement 20: the phone vibrates with every change of the board.

    @Test
    fun everyChangeOfTheBoardVibrates() {
        val state = newState()
        var buzzes = 0
        state.onHaptic = { buzzes++ }
        val first = solution(state).first()
        state.onTap(first.from)
        assertEquals(0, buzzes, "selecting a piece does not vibrate")
        state.onTap(first.to)
        assertEquals(1, buzzes)
        state.undo()
        assertEquals(2, buzzes)
        state.hint()
        assertEquals(3, buzzes)
        state.restart()
        assertEquals(4, buzzes)
    }

    @Test
    fun anIllegalTapAndTheClockDoNotVibrate() {
        val state = newState()
        var buzzes = 0
        state.onHaptic = { buzzes++ }
        state.onTap(solution(state).first().from)
        state.onTap(app.zor.ama.core.BoardShape.SMALL.squares.first { state.board.pieceAt(it) == null && it !in state.targets })
        state.tick()
        state.startClock()
        state.stopClock()
        assertEquals(0, buzzes)
    }

    // GUIA.md section 6 and section 10, improvement 22: redo.

    @Test
    fun redoPutsBackTheMoveThatWasUndone() {
        val state = newState()
        val first = solution(state).first()
        assertFalse(state.canRedo)
        state.onTap(first.from); state.onTap(first.to)
        val after = state.board
        assertFalse(state.canRedo, "nothing is undone yet")
        state.undo()
        assertTrue(state.canRedo)
        state.redo()
        assertEquals(after, state.board)
        assertEquals(1, state.moveCounter)
        assertFalse(state.canRedo)
        assertTrue(state.canUndo)
    }

    @Test
    fun redoMakesTheMoveSoundVibratesAndSaves() {
        val state = newState()
        val sounds = mutableListOf<Sound>()
        var buzzes = 0
        var saves = 0
        solution(state).first().let { state.onTap(it.from); state.onTap(it.to) }
        state.undo()
        state.onSound = { sounds += it }
        state.onHaptic = { buzzes++ }
        state.onSave = { saves++ }
        state.redo()
        assertEquals(listOf(Sound.MOVE), sounds)
        assertEquals(1, buzzes)
        assertEquals(1, saves)
        assertEquals(app.zor.ama.core.HistoryEvent.Redo, state.toSaved().history.last().last())
    }

    @Test
    fun redoDoesNothingWithNothingUndone() {
        val state = newState()
        var buzzes = 0
        state.onHaptic = { buzzes++ }
        state.redo()
        assertEquals(0, buzzes)
        assertEquals(0, state.moveCounter)
    }

    @Test
    fun redoIsNotPossibleWithTheChallengeSolved() {
        val state = newState()
        solution(state).forEach { state.onTap(it.from); state.onTap(it.to) }
        assertTrue(state.solved)
        assertFalse(state.canRedo)
    }
}
