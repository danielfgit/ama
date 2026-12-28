package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.HistoryEvent
import app.zor.ama.core.Move
import app.zor.ama.core.Square
import app.zor.ama.core.replaySteps
import app.zor.ama.core.toAlgebraic
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 4: the text of the viewer. */
class ReplayTextTest {
    private fun session() = GameSession.start(GameGenerator.generate(1L))

    private fun GameSession.anyMove(): Move {
        val from = BoardShape.SMALL.squares.first { board.legalMoves(it).isNotEmpty() }
        return Move(from, board.legalMoves(from).first())
    }

    @Test
    fun theStartHasItsOwnText() {
        val s = session()
        assertEquals("Inicio del reto", replayEventText(null, null))
        assertEquals("Inicio del reto", replayEventText(s.toSaved().replaySteps(0)[0].event, s.board))
    }

    @Test
    fun aMoveIsWrittenInAlgebraicNotationFromTheBoardBefore() {
        val s = session()
        val before = s.board
        val m = s.anyMove(); s.play(m.from, m.to)
        assertEquals("Jugada ${m.toAlgebraic(before)}", replayEventText(HistoryEvent.Play(m), before))
        assertEquals("Pista ${m.toAlgebraic(before)}", replayEventText(HistoryEvent.Play(m, hint = true), before))
    }

    @Test
    fun undoAndRestartHaveTheirWords() {
        val s = session()
        assertEquals("Deshacer", replayEventText(HistoryEvent.Undo, s.board))
        assertEquals("Reiniciar", replayEventText(HistoryEvent.Restart, s.board))
        assertEquals("Rehacer", replayEventText(HistoryEvent.Redo, s.board))
    }

    @Test
    fun everyStepOfAGameHasText() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to); s.undo(); s.hint(); s.restart()
        val steps = s.toSaved().replaySteps(0)
        val texts = (1 until steps.size).map { replayEventText(steps[it].event, steps[it - 1].board) }
        assertEquals(listOf(true, false, true, false), texts.map { it.startsWith("Jugada") || it.startsWith("Pista") })
        assertEquals("Deshacer", texts[1])
        assertEquals("Reiniciar", texts[3])
    }

    @Test
    fun thePositionSaysTheChallengeAndTheStep() {
        assertEquals("2 / 7", replayChallengeValue(1, 7))
        assertEquals("Inicio", replayStepValue(0, 12))
        assertEquals("5 de 12", replayStepValue(5, 12))
        assertEquals("—", replayStepValue(0, 0))
    }
}
