package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MoveHelpersTest {
    private val a1a2 = Move(sq("a1"), sq("a2"))
    private val a2a3 = Move(sq("a2"), sq("a3"))

    @Test
    fun `move with a Move equals move with two squares`() {
        val b = board("Ta1 Rc3")
        assertEquals(b.move(sq("a1"), sq("a2")), b.move(a1a2))
    }

    @Test
    fun `play applies the moves in order`() {
        assertEquals(board("Ta3 Rc3"), board("Ta1 Rc3").play(listOf(a1a2, a2a3)))
    }

    @Test
    fun `play with no moves returns the same board`() {
        val b = board("Ta1 Rc3")
        assertEquals(b, b.play(emptyList()))
    }

    @Test
    fun `play throws on an illegal move (GUIA 3)`() {
        assertFailsWith<IllegalArgumentException> { board("Ta1 Ta2").play(listOf(a1a2)) }
    }

    @Test
    fun `GUIA 7 the total is the sum of the counters of all challenges`() {
        val game = GameGenerator.generate(1)
        val b = game.challenges[0].start
        val history = listOf(
            listOf(play(a1a2), HistoryEvent.Undo, play(a1a2), play(a2a3)),
            listOf(play(a1a2), HistoryEvent.Undo),
            listOf(play(a1a2), play(a2a3)),
        )
        val saved = SavedGame.start(game).copy(
            currentChallenge = 3, board = b, history = history, timesMillis = listOf(1L, 2L, 3L),
        )
        assertEquals(listOf(2, 0, 2), saved.movesPerChallenge)
        assertEquals(4, saved.totalMoves)
        assertEquals(saved.movesPerChallenge.sum(), saved.totalMoves)
    }

    @Test
    fun `an undo takes the last move out of the applied moves (GUIA 6)`() {
        val history = listOf(play(a1a2), HistoryEvent.Undo, play(a1a2), play(a2a3))
        assertEquals(listOf(a1a2, a2a3), history.appliedMoves())
    }

    @Test
    fun `GUIA 6 the counter follows the hint rules`() {
        // Move +1, hint +1, undo of a move -1, undo of a hint 0.
        assertEquals(1, listOf(play(a1a2), play(a2a3), HistoryEvent.Undo).moveCounter())
        assertEquals(2, listOf(play(a1a2), play(a2a3, hint = true), HistoryEvent.Undo).moveCounter())
        assertEquals(1, listOf(play(a1a2, hint = true), play(a2a3, hint = true)).hintCount() - 1)
        // The counter does not match the number of applied moves once a hint is undone.
        val history = listOf(play(a1a2, hint = true), HistoryEvent.Undo)
        assertEquals(1, history.moveCounter())
        assertEquals(0, history.appliedMoves().size)
    }

    @Test
    fun `an undo with nothing to undo is an error`() {
        assertFailsWith<IllegalArgumentException> { listOf(HistoryEvent.Undo).appliedMoves() }
        assertFailsWith<IllegalArgumentException> { listOf(HistoryEvent.Undo).moveCounter() }
    }

    private fun play(move: Move, hint: Boolean = false) = HistoryEvent.Play(move, hint)
}
