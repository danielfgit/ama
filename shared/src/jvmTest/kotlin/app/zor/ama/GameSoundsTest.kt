package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.Solver
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 9: which sound each event of the game makes. */
class GameSoundsTest {
    private val heard = mutableListOf<Sound>()

    private fun newState(seed: Long = 1L) =
        GameState(GameSession.start(GameGenerator.generate(seed)), id = "p-1-1111").also { it.onSound = { s -> heard += s } }

    private fun solution(state: GameState) = Solver.solve(state.board, state.challenge.target)!!.moves

    private fun GameState.tapMove(from: Square, to: Square) { onTap(from); onTap(to) }

    @Test
    fun aMoveMakesTheMoveSound() {
        val state = newState()
        val move = solution(state).first()
        state.tapMove(move.from, move.to)
        assertEquals(listOf(Sound.MOVE), heard)
    }

    @Test
    fun selectingAPieceMakesNoSound() {
        val state = newState()
        state.onTap(solution(state).first().from)
        assertTrue(heard.isEmpty())
    }

    @Test
    fun undoAndHintMakeTheMoveSound() {
        val state = newState()
        state.hint()
        state.undo()
        assertEquals(listOf(Sound.MOVE, Sound.MOVE), heard)
    }

    @Test
    fun takingThePieceBackByHandMakesTheMoveSound() {
        val state = newState()
        val move = solution(state).first()
        state.tapMove(move.from, move.to)
        state.tapMove(move.to, move.from)
        assertEquals(listOf(Sound.MOVE, Sound.MOVE), heard)
    }

    @Test
    fun anIllegalSquareMakesTheIllegalSound() {
        val state = newState()
        val move = solution(state).first()
        val illegal = BoardShape.SMALL.squares.first { it != move.from && it !in state.board.legalMoves(move.from) && state.board.pieceAt(it) == null }
        state.onTap(move.from)
        state.onTap(illegal)
        assertEquals(listOf(Sound.ILLEGAL), heard)
    }

    @Test
    fun aPieceThatCannotMoveMakesTheIllegalSoundOnDragToo() {
        val state = newState()
        val blocked = BoardShape.SMALL.squares.firstOrNull { state.board.pieceAt(it) != null && state.board.legalMoves(it).isEmpty() }
        if (blocked != null) {
            assertEquals(false, state.onDragStart(blocked))
            assertEquals(listOf(Sound.ILLEGAL), heard)
        }
    }

    @Test
    fun aMessageThatIsNotAnIllegalTapMakesNoSound() {
        val state = newState()
        state.showError("No se pudo enviar la partida")
        assertTrue(heard.isEmpty())
    }

    @Test
    fun solvingInTheMinimumWithoutHintsMakesTheThreeStarsSound() {
        val state = newState()
        solution(state).forEach { state.tapMove(it.from, it.to) }
        assertTrue(state.solved)
        assertEquals(3, state.challengeStars)
        assertEquals(Sound.SOLVED_THREE_STARS, heard.last())
        // The solving move makes the solved sound, not the move sound as well.
        assertEquals(solution(newState()).size - 1, heard.count { it == Sound.MOVE })
    }

    @Test
    fun solvingWithHintsMakesTheSolvedSound() {
        val state = newState()
        while (!state.solved) state.hint()
        assertEquals(Sound.SOLVED, heard.last())
    }

    @Test
    fun finishingTheLastChallengeMakesTheFinishedSound() {
        val state = newState()
        while (true) {
            while (!state.solved) state.hint()
            if (state.finished) break
            state.next()
        }
        assertEquals(Sound.FINISHED, heard.last())
        assertEquals(1, heard.count { it == Sound.FINISHED })
    }

    @Test
    fun goingOnToTheNextChallengeMakesNoSound() {
        val state = newState()
        while (!state.solved) state.hint()
        heard.clear()
        state.next()
        assertTrue(heard.isEmpty())
    }
}
