package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvements 30 (Reto a ciegas) and 31 (Pista suave). */
class BlindAndSoftHintTest {
    private val game = GameGenerator.generate(1L)

    private fun session(blind: Boolean = true) = GameSession.start(game, blind = blind)

    private fun GameSession.playSomething() {
        val from = BoardShape.SMALL.squares.first { legalMoves(it).isNotEmpty() }
        val best = Solver.solve(board, challenge.target)!!.moves.first()
        val to = legalMoves(from).first()
        assertTrue(play(from, to), "$from-$to $best")
    }

    @Test
    fun `GUIA 10-30 a look adds 1 move and no hint`() {
        val s = session()
        assertTrue(s.look())
        assertEquals(1, s.moveCounter)
        assertEquals(0, s.hintCount)
        assertFalse(s.canUndo)
        s.playSomething()
        s.look()
        assertEquals(3, s.moveCounter)
        // Undo takes the move back, never the looks; restart keeps them.
        assertTrue(s.undo())
        assertEquals(2, s.moveCounter)
        // A look does not cancel the redo.
        s.look()
        assertTrue(s.canRedo)
        assertTrue(s.redo())
        assertEquals(4, s.moveCounter)
        assertTrue(s.restart())
        assertEquals(3, s.moveCounter)
    }

    @Test
    fun `GUIA 10-18 and 10-22 a restart keeps looks, a soft hint never adds a move, and neither cancels a redo`() {
        val s = session()
        s.look()
        s.softHint()
        assertEquals(1, s.moveCounter)
        assertEquals(1, s.hintCount)
        s.playSomething()
        assertTrue(s.restart())
        // The look still costs 1; the soft hint costs 0 moves and 1 hint.
        assertEquals(1, s.moveCounter)
        assertEquals(1, s.hintCount)
        s.playSomething()
        assertTrue(s.undo())
        s.look()
        s.softHint()
        assertTrue(s.canRedo)
    }

    @Test
    fun `GUIA 10-19 and 10-31 the search is a copy that another thread can run`() {
        val s = session(blind = false)
        val before = s.search()
        assertEquals(s.challenge.minMoves, before.movesLeft())
        assertNull(before.markedSquare())
        s.softHint()
        assertEquals(s.markedSquare, s.search().markedSquare())
        s.playSomething()
        // The copy taken before does not follow the game.
        assertEquals(s.challenge.minMoves, before.movesLeft())
        assertEquals(s.movesLeft(), s.search().movesLeft())
        assertEquals(before, session(blind = false).search())
    }

    @Test
    fun `GUIA 10-30 only a blind game has looks`() {
        val s = session(blind = false)
        assertFalse(s.look())
        assertEquals(0, s.moveCounter)
        assertFailsWith<IllegalArgumentException> { s.toSaved().copy(history = listOf(listOf(HistoryEvent.Look))) }
    }

    @Test
    fun `GUIA 10-31 a soft hint marks the piece of the hint and moves nothing`() {
        val s = session(blind = false)
        val expected = Solver.solve(s.board, s.challenge.target)!!.moves.first().from
        val before = s.board
        assertNull(s.markedSquare)
        assertEquals(expected, s.softHint())
        assertEquals(before, s.board)
        assertEquals(0, s.moveCounter)
        assertEquals(1, s.hintCount)
        assertEquals(expected, s.markedSquare)
        // Asked again with the mark on: nothing, and no cost.
        assertNull(s.softHint())
        assertEquals(1, s.hintCount)
        // The full hint moves that piece, and the mark goes away.
        assertEquals(expected, assertNotNull(s.hint()).from)
        assertNull(s.markedSquare)
        assertEquals(2, s.hintCount)
        assertEquals(1, s.moveCounter)
        assertEquals(2, stars(3, 3, s.hintCount))
    }

    @Test
    fun `GUIA 10-31 the mark goes with the board and a pending redo stays`() {
        val s = session(blind = false)
        s.playSomething()
        s.undo()
        s.softHint()
        assertTrue(s.canRedo)
        assertNotNull(s.markedSquare)
        s.redo()
        assertNull(s.markedSquare)
    }

    @Test
    fun `GUIA 8 looks and soft hints are saved, restored and shown`() {
        val s = session()
        s.look()
        s.softHint()
        s.look()
        val text = SaveFormat.encode(s.toSaved())
        assertTrue("\"blind\":true" in text, text)
        assertTrue("[\"?\",\"~\",\"?\"]" in text, text)
        val saved = SaveFormat.decode(text)
        assertEquals(s.toSaved(), saved)
        val again = GameSession.resume(saved)
        assertEquals(s.markedSquare, again.markedSquare)
        assertEquals(2, again.moveCounter)
        assertEquals(1, again.hintCount)
        assertEquals(
            listOf(null, HistoryEvent.Look, HistoryEvent.SoftHint, HistoryEvent.Look),
            saved.replaySteps(0).map { it.event },
        )
        assertTrue("\"blind\"" !in SaveFormat.encode(session(blind = false).toSaved()))
        assertTrue(saved.restarted().blind)
        assertTrue(saved.asChallenge("Maica").blind)
    }

    @Test
    fun `GUIA 8 nothing is looked at once the target is reached`() {
        val s = session()
        for (move in Solver.solve(s.board, s.challenge.target)!!.moves) s.play(move.from, move.to)
        assertFalse(s.look())
        assertNull(s.softHint())
        val solved = s.toSaved()
        for (event in listOf(HistoryEvent.Look, HistoryEvent.SoftHint)) {
            val bad = solved.copy(history = listOf(solved.history.single() + event))
            assertFailsWith<SaveException> { SaveFormat.restore(bad) }
        }
    }

    @Test
    fun `GUIA 10-30 and 10-31 both options are off by default`() {
        assertFalse(Settings().blind)
        assertFalse(Settings().softHint)
        assertEquals(Settings(blind = true, softHint = true), SettingsFormat.decode(SettingsFormat.encode(Settings(blind = true, softHint = true))))
    }
}
