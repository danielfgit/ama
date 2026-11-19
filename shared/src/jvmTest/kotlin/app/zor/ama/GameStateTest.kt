package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
