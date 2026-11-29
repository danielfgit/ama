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
        val from = BoardShape.SMALL.squares.first { board.legalMoves(it).isNotEmpty() }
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
        val empty = BoardShape.SMALL.squares.first { start.pieceAt(it) == null }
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

    private fun Board.moves(): List<Move> = BoardShape.SMALL.squares.flatMap { from -> legalMoves(from).map { Move(from, it) } }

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
        val move = Move(BoardShape.SMALL.squares.first(), BoardShape.SMALL.squares.first())
        assertFalse(s.play(move.from, move.to))
        assertEquals(emptySet(), s.legalMoves(BoardShape.SMALL.squares.first { s.board.pieceAt(it) != null }))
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

    // GUIA.md section 10, improvement 18: restart the challenge.

    @Test
    fun `GUIA 10-18 restart returns the Juego to the start of the challenge`() {
        val s = session()
        val start = s.board
        repeat(3) { val m = s.anyMove(); assertTrue(s.play(m.from, m.to)) }
        assertTrue(s.canRestart)
        assertTrue(s.restart())
        assertEquals(start, s.board)
        assertEquals(0, s.moveCounter, "player moves are taken off like undone ones")
        assertEquals(HistoryEvent.Restart, s.events.last())
        assertEquals(4, s.events.size, "restart is an event: the moves before it stay in the history")
    }

    @Test
    fun `GUIA 10-18 after a restart the counter is the hints used and hints are not given back`() {
        val s = session()
        val start = s.board
        s.hint()
        repeat(2) { val m = s.anyMove(); s.play(m.from, m.to) }
        assertEquals(3, s.moveCounter)
        assertTrue(s.restart())
        assertEquals(start, s.board)
        assertEquals(1, s.moveCounter, "asking for a hint and restarting costs 1, as with undo")
        assertEquals(1, s.hintCount)
    }

    @Test
    fun `GUIA 10-18 a hint that was undone before the restart still counts`() {
        val s = session()
        s.hint(); s.undo()
        val m = s.anyMove(); s.play(m.from, m.to)
        assertTrue(s.restart())
        assertEquals(1, s.moveCounter)
        assertEquals(1, s.hintCount)
    }

    @Test
    fun `GUIA 10-18 restart does nothing without applied moves`() {
        val s = session()
        assertFalse(s.canRestart)
        assertFalse(s.restart())
        val m = s.anyMove()
        s.play(m.from, m.to); s.undo()
        assertFalse(s.canRestart, "the move was undone, so there is nothing to restart")
        assertFalse(s.restart())
        assertEquals(listOf(HistoryEvent.Play(m), HistoryEvent.Undo), s.events)
    }

    @Test
    fun `GUIA 10-18 and 6 restart is not allowed with the challenge solved or the game finished`() {
        val s = session()
        s.playSolution()
        assertFalse(s.canRestart)
        assertFalse(s.restart())
        repeat(game.challenges.size - 1) { s.next(); s.playSolution() }
        assertEquals(GameStatus.FINISHED, s.status)
        assertFalse(s.restart())
    }

    @Test
    fun `GUIA 10-18 undo has nothing to undo after a restart`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.restart()
        assertFalse(s.canUndo)
        assertFalse(s.undo())
    }

    @Test
    fun `GUIA 10-18 and 6 after a restart no move is a hand return`() {
        // The last applied move is gone, so the way back of the last move before the restart is a normal move.
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.restart()
        val again = Move(m.from, m.to)
        assertTrue(s.play(again.from, again.to))
        assertEquals(1, s.moveCounter)
        assertEquals(listOf(HistoryEvent.Play(m), HistoryEvent.Restart, HistoryEvent.Play(m)), s.events)
    }

    @Test
    fun `GUIA 10-18 stars do not change with a restart, they come from the counter and the hints`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.restart()
        s.playSolution()
        assertEquals(s.challenge.minMoves, s.moveCounter)
        assertEquals(MAX_STARS, stars(s.moveCounter, s.challenge.minMoves, s.hintCount))
    }

    @Test
    fun `GUIA 10-18 restart in the second challenge restarts only that challenge`() {
        val s = session()
        s.playSolution(); s.next()
        val start = s.board
        val m = s.anyMove(); s.play(m.from, m.to)
        assertTrue(s.restart())
        assertEquals(start, s.board)
        assertEquals(game.challenges[0].minMoves, s.totalMoves, "the first challenge keeps its moves")
    }

    @Test
    fun `GUIA 10-18 and 8 a game with restarts survives encode, decode and resume`() {
        val s = session()
        s.hint()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.restart()
        s.play(m.from, m.to); s.undo()
        val resumed = GameSession.resume(SaveFormat.decode(SaveFormat.encode(s.toSaved())))
        assertEquals(s.toSaved(), resumed.toSaved())
        assertEquals(s.moveCounter, resumed.moveCounter)
        assertEquals(s.hintCount, resumed.hintCount)
    }

    // GUIA.md section 6 and section 10, improvement 22: redo.

    @Test
    fun `GUIA 10-22 redo applies the move that was undone again`() {
        val s = session()
        val start = s.board
        val m = s.anyMove(); s.play(m.from, m.to)
        val after = s.board
        assertFalse(s.canRedo, "nothing to redo before an undo")
        s.undo()
        assertTrue(s.canRedo)
        assertEquals(start, s.board)
        assertTrue(s.redo())
        assertEquals(after, s.board)
        assertEquals(1, s.moveCounter, "undo and redo of a move leave the counter as the move alone")
        assertEquals(listOf(HistoryEvent.Play(m), HistoryEvent.Undo, HistoryEvent.Redo), s.events)
        assertFalse(s.canRedo, "there is nothing left to redo")
        assertFalse(s.redo())
    }

    @Test
    fun `GUIA 10-22 redo costs 1 for a move of the player, and nothing for a hint`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo()
        assertEquals(0, s.moveCounter)
        s.redo()
        assertEquals(1, s.moveCounter)
        val t = session()
        t.hint()
        t.undo()
        assertEquals(1, t.moveCounter, "the hint stays paid after the undo")
        t.redo()
        assertEquals(1, t.moveCounter, "redoing a hint changes nothing")
        assertEquals(1, t.hintCount, "and it is not a new hint")
    }

    @Test
    fun `GUIA 10-22 several undos are redone one by one, the last undone first`() {
        val s = session()
        val start = s.board
        val (m1, m2) = start.legalPairs().first { (a, b) -> b.from != a.to }
        s.play(m1.from, m1.to)
        val afterFirst = s.board
        s.play(m2.from, m2.to)
        val afterSecond = s.board
        s.undo(); s.undo()
        assertEquals(start, s.board)
        s.redo()
        assertEquals(afterFirst, s.board)
        assertTrue(s.canRedo)
        s.redo()
        assertEquals(afterSecond, s.board)
        assertFalse(s.canRedo)
        assertEquals(2, s.moveCounter)
    }

    @Test
    fun `GUIA 10-22 a new move cancels redo`() {
        val s = session()
        val first = s.board.moves()
        val m1 = first[0]; val m2 = first[1]
        s.play(m1.from, m1.to)
        s.undo()
        assertTrue(s.canRedo)
        assertTrue(s.play(m2.from, m2.to))
        assertFalse(s.canRedo, "a move after the undo cancels it")
        assertFalse(s.redo())
        assertEquals(1, s.moveCounter)
    }

    @Test
    fun `GUIA 10-22 a hint cancels redo too`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo()
        s.hint()
        assertFalse(s.canRedo)
    }

    @Test
    fun `GUIA 10-22 after a restart there is nothing to redo`() {
        val s = session()
        val (m1, m2) = s.board.legalPairs().first { (a, b) -> b.from != a.to }
        s.play(m1.from, m1.to)
        s.play(m2.from, m2.to)
        s.undo()
        assertTrue(s.canRedo)
        assertTrue(s.restart(), "the first move is still applied, so there is something to restart")
        assertFalse(s.canRedo)
        assertFalse(s.redo())
    }

    @Test
    fun `GUIA 10-22 and 6 returning the piece by hand after a redo is an undo`() {
        val s = session()
        val start = s.board
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo(); s.redo()
        assertTrue(s.play(m.to, m.from))
        assertEquals(start, s.board)
        assertEquals(0, s.moveCounter)
        assertEquals(HistoryEvent.Undo, s.events.last())
        assertTrue(s.canRedo, "a hand return is an undo, so it can be redone")
    }

    @Test
    fun `GUIA 10-22 and 6 redo is not allowed with the challenge solved, the game finished or lost`() {
        val s = timedSession()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo()
        assertTrue(s.canRedo)
        s.addTime(timeLimitMillis(s.challenge.minMoves, TimeLimit.NORMAL))
        assertEquals(GameStatus.LOST, s.status)
        assertFalse(s.canRedo)
        assertFalse(s.redo())
        val won = session()
        won.playSolution()
        assertFalse(won.canRedo)
        assertFalse(won.redo())
    }

    private fun timedSession() = GameSession.start(game, TimeLimit.NORMAL)

    @Test
    fun `GUIA 10-22 and 8 a game with undo and redo survives encode, decode and resume`() {
        val s = session()
        val m = s.anyMove(); s.play(m.from, m.to)
        s.undo(); s.redo(); s.undo()
        val resumed = GameSession.resume(SaveFormat.decode(SaveFormat.encode(s.toSaved())))
        assertEquals(s.toSaved(), resumed.toSaved())
        assertTrue(resumed.canRedo)
        assertEquals(s.moveCounter, resumed.moveCounter)
    }
}
