package app.zor.ama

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
    private fun newState(seed: Long = 1L) = GameState(GameSession.start(GameGenerator.generate(seed)))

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
        val illegal = Square.ALL.first { it != move.from && it !in state.targets }
        state.onDrop(illegal)
        assertNotNull(state.notice)
        assertEquals(board, state.board)
        assertNull(state.selected)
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
        val empty = Square.ALL.first { state.board.pieceAt(it) == null }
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
        val illegal = (board.occupied.keys + Square.ALL).first { it != move.from && it !in state.targets && board.pieceAt(it) == null }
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
        val other = Square.ALL.flatMap { from -> state.board.legalMoves(from).map { from to it } }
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
        val daily = GameState(GameSession.start(DailyChallenge.game(DayDate(2026, 11, 20))))
        assertEquals(DayDate(2026, 11, 20), daily.dailyDate)
        assertEquals(7, daily.challengeCount)
        assertNull(newState(seed = 1L).dailyDate)
    }
}
