package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 4: the viewer shows a saved game move by move. */
class ReplayTest {
    private fun session(seed: Long = 1L) = GameSession.start(GameGenerator.generate(seed))

    private fun GameSession.anyMove(): Move {
        val from = BoardShape.SMALL.squares.first { board.legalMoves(it).isNotEmpty() }
        return Move(from, board.legalMoves(from).first())
    }

    private fun GameSession.solveByHints() = repeat(challenge.minMoves) { hint() }

    @Test
    fun `GUIA 10-4 step 0 is the start of the challenge, with nothing done`() {
        val s = session()
        val steps = s.toSaved().replaySteps(0)
        assertEquals(1, steps.size)
        assertNull(steps[0].event)
        assertEquals(s.challenge.start, steps[0].board)
        assertEquals(0, steps[0].counter)
        assertEquals(0, steps[0].hints)
    }

    @Test
    fun `GUIA 10-4 there is one step per event plus the start`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo()
        s.hint()
        s.restart()
        assertEquals(s.events.size + 1, s.toSaved().replaySteps(0).size)
    }

    @Test
    fun `GUIA 10-4 each move changes the board and an undo goes back to the one before`() {
        val s = session()
        val start = s.board
        val m = s.anyMove(); s.play(m.from, m.to)
        val afterMove = s.board
        s.undo()
        val steps = s.toSaved().replaySteps(0)
        assertEquals(listOf(start, afterMove, start), steps.map { it.board })
        assertEquals(HistoryEvent.Play(m), steps[1].event)
        assertEquals(HistoryEvent.Undo, steps[2].event)
    }

    @Test
    fun `GUIA 10-4 a restart goes back to the start of the challenge`() {
        val s = session()
        val start = s.board
        repeat(2) { val m = s.anyMove(); s.play(m.from, m.to) }
        s.restart()
        val steps = s.toSaved().replaySteps(0)
        assertEquals(start, steps.last().board)
        assertEquals(HistoryEvent.Restart, steps.last().event)
    }

    @Test
    fun `GUIA 10-4 the counter and the hints of each step are the ones of the history so far`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.hint()
        s.undo()
        s.restart()
        val events = s.events
        val steps = s.toSaved().replaySteps(0)
        for ((i, step) in steps.withIndex()) {
            assertEquals(events.take(i).moveCounter(), step.counter, "counter at step $i")
            assertEquals(events.take(i).hintCount(), step.hints, "hints at step $i")
        }
        assertEquals(s.moveCounter, steps.last().counter)
        assertEquals(s.hintCount, steps.last().hints)
    }

    @Test
    fun `GUIA 10-4 the last step of the current challenge is the saved board`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        val saved = s.toSaved()
        assertEquals(saved.board, saved.replaySteps(0).last().board)
    }

    @Test
    fun `GUIA 10-4 the last step of a solved challenge is its target`() {
        val s = session()
        s.solveByHints(); s.next()
        s.hint()
        val saved = s.toSaved()
        assertEquals(s.game.challenges[0].target, saved.replaySteps(0).last().board)
        assertEquals(saved.board, saved.replaySteps(1).last().board)
        assertTrue(saved.replaySteps(0).drop(1).all { (it.event as HistoryEvent.Play).hint })
    }

    @Test
    fun `GUIA 10-4 a game is viewed challenge by challenge, and there is none outside it`() {
        val s = session()
        s.solveByHints(); s.next()
        val saved = s.toSaved()
        assertEquals(2, saved.history.size)
        assertEquals(s.game.challenges[1].start, saved.replaySteps(1).first().board, "the second one starts where the first ended")
        assertFailsWith<IllegalArgumentException> { saved.replaySteps(2) }
        assertFailsWith<IllegalArgumentException> { saved.replaySteps(-1) }
    }

    @Test
    fun `GUIA 10-4 a challenge with no moves has just its start`() {
        val s = session()
        s.solveByHints(); s.next()
        assertEquals(1, s.toSaved().replaySteps(1).size)
    }

    @Test
    fun `GUIA 10-4 and 8 restore uses the same steps, so a viewed game is a game that restores`() {
        val s = session(5L)
        val m = s.anyMove(); s.play(m.from, m.to); s.restart(); s.hint()
        val saved = s.toSaved()
        assertEquals(saved.board, saved.replaySteps(0).last().board)
        SaveFormat.restore(saved)
    }

    @Test
    fun `GUIA 10-22 and 4 a redo is a step that puts the move back`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        val after = s.board
        s.undo(); s.redo()
        val steps = s.toSaved().replaySteps(0)
        assertEquals(listOf(s.challenge.start, after, s.challenge.start, after), steps.map { it.board })
        assertEquals(HistoryEvent.Redo, steps.last().event)
        assertEquals(listOf(0, 1, 0, 1), steps.map { it.counter })
    }

    @Test
    fun `GUIA 10-4 an undo with nothing to undo is an illegal history`() {
        val challenge = session().challenge
        assertFailsWith<IllegalArgumentException> { replayChallenge(challenge, listOf(HistoryEvent.Undo)) }
    }
}
