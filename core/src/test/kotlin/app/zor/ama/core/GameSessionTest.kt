package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The rules of play (GUIA.md sections 4, 6 and 8) through [GameSession]. */
class GameSessionTest {
    private val game get() = GAME

    private fun session() = GameSession.start(game)

    private fun GameSession.playSolution() {
        for (move in Solver.solve(board, challenge.target)!!.moves) assertTrue(play(move.from, move.to))
    }

    /** A legal move of the current board. */
    private fun GameSession.anyMove(): Move {
        val from = Square.ALL.first { board.legalMoves(it).isNotEmpty() }
        return Move(from, board.legalMoves(from).first())
    }

    @Test
    fun `a new session starts at challenge 1, playing, with no moves (GUIA 4)`() {
        val s = session()
        assertEquals(1, s.challengeNumber)
        assertEquals(GameStatus.PLAYING, s.status)
        assertEquals(game.challenges[0].start, s.board)
        assertEquals(0, s.moveCounter)
        assertEquals(0, s.hintCount)
        assertFalse(s.canUndo)
    }

    @Test
    fun `a legal move changes the board and adds 1 to the counter (GUIA 6)`() {
        val s = session()
        val move = s.anyMove()
        assertTrue(s.play(move.from, move.to))
        assertEquals(game.challenges[0].start.move(move), s.board)
        assertEquals(1, s.moveCounter)
        assertTrue(s.canUndo)
    }

    @Test
    fun `an illegal move changes nothing (GUIA 6)`() {
        val s = session()
        val start = s.board
        val empty = Square.ALL.first { start.pieceAt(it) == null }
        assertFalse(s.play(empty, empty))
        assertEquals(start, s.board)
        assertEquals(emptyList(), s.events)
    }

    @Test
    fun `legalMoves highlights the squares of a piece while playing (GUIA 6)`() {
        val s = session()
        val move = s.anyMove()
        assertTrue(move.to in s.legalMoves(move.from))
    }

    @Test
    fun `undo of a player move restores the board and takes 1 from the counter (GUIA 6)`() {
        val s = session()
        val start = s.board
        val move = s.anyMove()
        s.play(move.from, move.to)
        assertTrue(s.undo())
        assertEquals(start, s.board)
        assertEquals(0, s.moveCounter)
        assertEquals(listOf(HistoryEvent.Play(move), HistoryEvent.Undo), s.events)
        assertFalse(s.undo())
    }

    @Test
    fun `returning the piece by hand is undo and restores the counter (GUIA 6)`() {
        val s = session()
        val start = s.board
        val move = s.anyMove()
        s.play(move.from, move.to)
        assertTrue(s.play(move.to, move.from))
        assertEquals(start, s.board)
        assertEquals(0, s.moveCounter)
        assertEquals(listOf(HistoryEvent.Play(move), HistoryEvent.Undo), s.events)
    }

    @Test
    fun `returning a hint move by hand does not change the counter (GUIA 6)`() {
        val s = session()
        val start = s.board
        val move = s.hint()!!
        assertTrue(s.play(move.to, move.from))
        assertEquals(start, s.board)
        assertEquals(1, s.moveCounter, "the hint still costs 1, as with the Deshacer button")
        assertEquals(1, s.hintCount)
        assertEquals(listOf(HistoryEvent.Play(move, hint = true), HistoryEvent.Undo), s.events)
    }

    @Test
    fun `only the last applied move is returned by hand, after an undo too (GUIA 6)`() {
        // Piece X goes a to b, piece Y moves, then X goes back b to a: a normal move, X was not the last one.
        val s = session()
        val start = s.board
        val (first, second) = start.legalPairs().first { (m1, m2) ->
            m2.from != m1.to && m1.from in start.move(m1).move(m2).legalMoves(m1.to)
        }
        s.play(first.from, first.to)
        s.play(second.from, second.to)
        assertTrue(s.play(first.to, first.from))
        assertEquals(3, s.moveCounter)
        assertEquals(3, s.events.size)
        assertTrue(s.events.all { it is HistoryEvent.Play })
        // After an undo the last applied move is the first one again, so returning it by hand is undo.
        val t = session()
        t.play(first.from, first.to)
        t.play(second.from, second.to)
        t.undo()
        assertTrue(t.play(first.to, first.from))
        assertEquals(start, t.board)
        assertEquals(0, t.moveCounter)
        assertEquals(HistoryEvent.Undo, t.events.last())
    }

    /** Pairs of moves that can be played one after the other from this board. */
    private fun Board.legalPairs(): Sequence<Pair<Move, Move>> = sequence {
        for (m1 in moves()) for (m2 in move(m1).moves()) yield(m1 to m2)
    }

    private fun Board.moves(): List<Move> = Square.ALL.flatMap { from -> legalMoves(from).map { Move(from, it) } }

    @Test
    fun `a hint plays the next move of a shortest solution and adds 1 (GUIA 6)`() {
        val s = session()
        val expected = Solver.solve(s.board, s.challenge.target)!!.moves.first()
        assertEquals(expected, s.hint())
        assertEquals(1, s.moveCounter)
        assertEquals(1, s.hintCount)
        assertEquals(listOf(HistoryEvent.Play(expected, hint = true)), s.events)
    }

    @Test
    fun `undoing a hint takes the move back but keeps the hint count (GUIA 6)`() {
        val s = session()
        val start = s.board
        s.hint()
        assertTrue(s.undo())
        assertEquals(start, s.board)
        assertEquals(1, s.moveCounter, "asking for a hint and undoing it costs 1")
        assertEquals(1, s.hintCount)
    }

    @Test
    fun `solving a challenge makes it solved and blocks play until Siguiente (GUIA 4)`() {
        val s = session()
        s.playSolution()
        assertEquals(GameStatus.CHALLENGE_SOLVED, s.status)
        assertEquals(1, s.challengeNumber)
        assertEquals(game.challenges[0].minMoves, s.moveCounter)
        val move = Move(Square.ALL.first(), Square.ALL.first())
        assertFalse(s.play(move.from, move.to))
        assertEquals(emptySet(), s.legalMoves(Square.ALL.first { s.board.pieceAt(it) != null }))
        assertFalse(s.undo())
        assertNull(s.hint())
    }

    @Test
    fun `next starts the following challenge from the solved board with an empty list (GUIA 4, 8)`() {
        val s = session()
        assertFalse(s.next(), "cannot skip a challenge")
        s.playSolution()
        assertTrue(s.next())
        assertEquals(2, s.challengeNumber)
        assertEquals(GameStatus.PLAYING, s.status)
        assertEquals(game.challenges[1].start, s.board)
        assertEquals(emptyList(), s.events)
        assertEquals(2, s.toSaved().history.size)
    }

    @Test
    fun `solving the seven challenges finishes the game and never reaches challenge 8 (GUIA 8)`() {
        val s = session()
        repeat(game.challenges.size - 1) { s.playSolution(); assertTrue(s.next()) }
        s.playSolution()
        assertEquals(GameStatus.FINISHED, s.status)
        assertEquals(game.challenges.size, s.challengeNumber)
        assertFalse(s.next())
        assertEquals(game.challenges.sumOf { it.minMoves }, s.totalMoves)
    }

    @Test
    fun `time is added to the current challenge only while playing (GUIA 7)`() {
        val s = session()
        s.addTime(1500)
        s.addTime(-5)
        assertEquals(listOf(1500L), s.elapsedMillis)
        s.playSolution()
        s.addTime(1000)
        assertEquals(listOf(1500L), s.elapsedMillis)
        s.next()
        s.addTime(200)
        assertEquals(listOf(1500L, 200L), s.elapsedMillis)
    }

    @Test
    fun `toSaved survives encode, decode and resume with the same state (GUIA 8)`() {
        val s = session()
        s.playSolution(); s.next()
        val move = s.anyMove()
        s.play(move.from, move.to); s.undo(); s.hint(); s.addTime(700)
        val resumed = GameSession.resume(SaveFormat.decode(SaveFormat.encode(s.toSaved())))
        assertEquals(s.toSaved(), resumed.toSaved())
        assertEquals(s.board, resumed.board)
        assertEquals(s.moveCounter, resumed.moveCounter)
        assertEquals(s.hintCount, resumed.hintCount)
        assertEquals(s.status, resumed.status)
    }

    @Test
    fun `resume rejects a save that breaks the rules (GUIA 8)`() {
        val saved = session().toSaved().copy(board = game.challenges[0].target)
        assertFailsWith<SaveException> { GameSession.resume(saved) }
    }

    @Test
    fun `session never changes the game, so the seed stays the same game (GUIA 5)`() {
        val s = session()
        s.playSolution(); s.next(); s.hint()
        assertEquals(game, s.game)
        assertEquals(game, GameGenerator.generate(game.seed))
    }

    private companion object {
        // In the companion: JUnit makes a new instance per test, and the game is generated only once.
        val GAME: Game by lazy { GameGenerator.generate(42L) }
    }

    // GUIA.md section 10, improvement 19: moves left from the current Juego to the Reto.

    @Test
    fun `moves left at the start is the minimum of the challenge (GUIA 10-19)`() {
        val s = session()
        assertEquals(s.challenge.minMoves, s.movesLeft())
    }

    @Test
    fun `a move along the solution takes 1 off the moves left (GUIA 10-19)`() {
        val s = session()
        val before = s.movesLeft()
        val first = Solver.solve(s.board, s.challenge.target)!!.moves.first()
        assertTrue(s.play(first.from, first.to))
        assertEquals(before - 1, s.movesLeft())
    }

    @Test
    fun `moves left is 0 when the challenge is solved and asking does not change the game (GUIA 10-19)`() {
        val s = session()
        s.playSolution()
        val saved = s.toSaved()
        assertEquals(0, s.movesLeft())
        assertEquals(saved, s.toSaved())
    }

    @Test
    fun `moves left does not count as a hint (GUIA 10-19)`() {
        val s = session()
        s.movesLeft()
        assertEquals(0, s.hintCount)
        assertEquals(0, s.moveCounter)
    }
}
