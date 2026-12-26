package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.HintButton
import app.zor.ama.core.RetoFade
import app.zor.ama.core.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvements 30 and 31: what the game screen shows and does. */
class BlindStateTest {
    private fun state(blind: Boolean = true) = GameState(GameSession.start(GameGenerator.generate(1L), blind = blind), id = "p-1-0001")

    private fun GameState.solve() {
        for (move in Solver.solve(board, challenge.target)!!.moves) {
            onTap(move.from)
            onTap(move.to)
        }
    }

    @Test
    fun theRetoShowsFiveSecondsAndThenIsCovered() {
        val game = state()
        assertFalse(game.retoHidden)
        assertEquals(RetoFade.FIRST_LOOK_MILLIS, game.lookMillis)
        game.hideReto()
        assertTrue(game.retoHidden)
        // Without any event, coming back to the app gives the free look again.
        game.startClock()
        assertFalse(game.retoHidden)
    }

    @Test
    fun aLookKeepsTheInvitingGlowUntilThePieceMoves() {
        // Defect D4: the Juego glows until the first move. "Mirar" adds 1 move but moves nothing.
        val game = state()
        game.hideReto()
        game.look()
        assertEquals(1, game.moveCounter)
        assertTrue(game.untouched)
        val move = Solver.solve(game.board, game.challenge.target)!!.moves.first()
        game.onTap(move.from)
        game.onTap(move.to)
        assertFalse(game.untouched)
    }

    @Test
    fun mirarShowsThreeSecondsAndCostsOneMove() {
        val game = state()
        // While it is shown there is nothing to look at.
        game.look()
        assertEquals(0, game.moveCounter)
        game.hideReto()
        game.look()
        assertEquals(1, game.moveCounter)
        assertFalse(game.retoHidden)
        assertEquals(3000L, game.lookMillis)
        game.hideReto()
        // With an event, coming back does not give a free look.
        game.startClock()
        assertTrue(game.retoHidden)
    }

    @Test
    fun aSolvedChallengeShowsTheRetoAndTheNextOneCoversItAgain() {
        val game = state()
        game.hideReto()
        game.solve()
        assertFalse(game.retoHidden)
        game.next()
        assertFalse(game.retoHidden)
        assertEquals(5000L, game.lookMillis)
        game.hideReto()
        assertTrue(game.retoHidden)
    }

    @Test
    fun theViewerCoversOnlyTheChallengeStillBeingPlayed() {
        val game = state()
        game.solve()
        game.next()
        game.hideReto()
        game.look()
        val saved = game.toSaved()
        assertFalse(viewerCoversReto(saved, 0))
        assertTrue(viewerCoversReto(saved, 1))
        assertFalse(viewerCoversReto(state(blind = false).toSaved(), 0))
        // The covered Reto says so, on the screen and to the screen reader (GUIA.md section 10, improvement 30).
        assertEquals("Reto tapado", RETO_COVERED_TEXT)
    }

    @Test
    fun aNormalGameNeverCoversTheReto() {
        val game = state(blind = false)
        game.hideReto()
        assertFalse(game.retoHidden)
        game.look()
        assertEquals(0, game.moveCounter)
    }

    @Test
    fun withTheSoftOptionPistaMarksFirstAndMovesTheSecondTime() {
        val game = state(blind = false)
        val before = game.board
        game.hint(soft = true)
        val marked = assertNotNull(game.markedSquare)
        assertEquals(before, game.board)
        assertEquals(1, game.hintCount)
        game.hint(soft = true)
        assertNull(game.markedSquare)
        assertEquals(1, game.moveCounter)
        assertEquals(2, game.hintCount)
        assertNull(game.board.pieceAt(marked))
    }

    @Test
    fun withTheMarkOnTheHintButtonSaysMover() {
        // GUIA 10-31: with the piece marked, "Pista" says "Mover"; when the board changes it says "Pista" again.
        assertEquals("Pista", HintButton.text(false))
        assertEquals("Mover", HintButton.text(true))
        val game = state(blind = false)
        assertFalse(game.search.marking)
        game.hint(soft = true)
        assertTrue(game.search.marking)
        game.hint(soft = true)
        assertFalse(game.search.marking)
        game.hint(soft = true)
        assertTrue(game.search.marking)
        val move = Solver.solve(game.board, game.challenge.target)!!.moves.first()
        game.onTap(move.from)
        game.onTap(move.to)
        assertFalse(game.search.marking)
    }

    @Test
    fun withoutTheOptionPistaMovesAtOnce() {
        val game = state(blind = false)
        game.hint()
        assertEquals(1, game.moveCounter)
        assertNull(game.markedSquare)
    }
}
