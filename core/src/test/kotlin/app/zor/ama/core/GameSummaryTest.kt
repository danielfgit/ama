package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The summary of each challenge and of the whole game (GUIA.md section 7). */
class GameSummaryTest {
    private val game get() = GAME

    private fun GameSession.playSolution() {
        for (move in Solver.solve(board, challenge.target)!!.moves) assertTrue(play(move.from, move.to))
    }

    private fun GameSession.hintToEnd() {
        while (status == GameStatus.PLAYING) hint()
    }

    @Test
    fun `a challenge result has its moves, minimum, hints and time (GUIA 7)`() {
        val s = GameSession.start(game)
        s.hint()
        s.addTime(2500)
        s.playSolution()
        val result = s.summary.challenges.single()
        assertEquals(1, result.number)
        assertEquals(game.challenges[0].minMoves, result.moves)
        assertEquals(game.challenges[0].minMoves, result.minMoves)
        assertEquals(1, result.hints)
        assertEquals(2500L, result.timeMillis)
        assertTrue(result.solved)
    }

    @Test
    fun `the challenge being played is in the summary but not solved (GUIA 7)`() {
        val s = GameSession.start(game)
        s.playSolution(); s.next()
        val summary = s.summary
        assertEquals(listOf(true, false), summary.challenges.map { it.solved })
        assertFalse(summary.finished)
        assertEquals(1, summary.solvedCount)
    }

    @Test
    fun `the final summary has the total, the total minimum and the hints (GUIA 7)`() {
        val s = GameSession.start(game)
        s.hintToEnd(); s.next() // Challenge 1 only with hints.
        repeat(game.challenges.size - 2) { s.playSolution(); s.next() }
        s.playSolution()
        val summary = s.summary
        assertTrue(summary.finished)
        assertEquals(game.challenges.size, summary.solvedCount)
        assertEquals(s.totalMoves, summary.totalMoves)
        assertEquals(game.challenges.sumOf { it.minMoves }, summary.totalMinMoves)
        assertEquals(game.challenges[0].minMoves, summary.totalHints)
        assertEquals(game.challenges.size - 1, summary.solvedWithoutHints)
    }

    @Test
    fun `an undone hint still counts as a hint in the summary (GUIA 6, 7)`() {
        val s = GameSession.start(game)
        s.hint(); s.undo()
        s.playSolution()
        assertEquals(1, s.summary.totalHints)
        assertEquals(0, s.summary.solvedWithoutHints)
    }

    @Test
    fun `the total time is the sum of the times of the challenges (GUIA 7)`() {
        val s = GameSession.start(game)
        s.addTime(1000); s.playSolution(); s.next(); s.addTime(500)
        assertEquals(1500L, s.summary.totalTimeMillis)
    }

    @Test
    fun `the summary comes from the save, so it survives a save and a load (GUIA 7, 8)`() {
        val s = GameSession.start(game)
        s.hint(); s.addTime(900); s.playSolution(); s.next()
        val loaded = GameSession.resume(SaveFormat.decode(SaveFormat.encode(s.toSaved())))
        assertEquals(s.summary, loaded.summary)
    }

    private companion object {
        // In the companion: JUnit makes a new instance per test, and the game is generated only once.
        val GAME: Game by lazy { GameGenerator.generate(42L) }
    }
}
