package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md sections 8 and 10, improvement 2: with the time limit on, running out of time loses the game. */
class LostByTimeTest {
    private val game by lazy { GameGenerator.generate(1L) }

    private fun timed(limit: TimeLimit = TimeLimit.NORMAL) = GameSession.start(game, limit)

    private fun limitOf(s: GameSession) = timeLimitMillis(s.challenge.minMoves, s.toSaved().timeLimit!!)

    private fun GameSession.solveByHints() = repeat(challenge.minMoves) { hint() }

    @Test
    fun `GUIA 10-2 a game without the time limit never runs out of time`() {
        val s = GameSession.start(game)
        assertNull(s.toSaved().timeLimit)
        assertNull(s.remainingMillis)
        s.addTime(100L * 60 * 60 * 1000)
        assertEquals(GameStatus.PLAYING, s.status)
        assertEquals(listOf(360_000_000L), s.elapsedMillis)
    }

    @Test
    fun `GUIA 10-2 the remaining time goes down with the clock`() {
        val s = timed()
        val limit = limitOf(s)
        assertEquals(limit, s.remainingMillis)
        s.addTime(10_000)
        assertEquals(limit - 10_000, s.remainingMillis)
        assertEquals(GameStatus.PLAYING, s.status)
    }

    @Test
    fun `GUIA 10-2 reaching the limit loses the game and the time stops there`() {
        val s = timed()
        val limit = limitOf(s)
        s.addTime(limit - 1)
        assertEquals(GameStatus.PLAYING, s.status)
        s.addTime(1)
        assertEquals(GameStatus.LOST, s.status)
        assertEquals(listOf(limit), s.elapsedMillis)
        assertEquals(0L, s.remainingMillis)
    }

    @Test
    fun `GUIA 10-2 more time than the limit is cut at the limit`() {
        val s = timed(TimeLimit.HARD)
        val limit = limitOf(s)
        s.addTime(limit * 5)
        assertEquals(GameStatus.LOST, s.status)
        assertEquals(listOf(limit), s.elapsedMillis, "the extra time is not counted")
        s.addTime(1_000)
        assertEquals(listOf(limit), s.elapsedMillis, "a lost game takes no more time")
    }

    @Test
    fun `GUIA 6 and 10-2 a lost game cannot be played, undone, redone, restarted or helped`() {
        val s = timed()
        val from = BoardShape.SMALL.squares.first { s.board.legalMoves(it).isNotEmpty() }
        val to = s.board.legalMoves(from).first()
        s.play(from, to)
        val board = s.board
        s.addTime(limitOf(s))
        assertEquals(GameStatus.LOST, s.status)
        assertFalse(s.play(to, from))
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        assertFalse(s.canRestart)
        assertFalse(s.restart())
        assertNull(s.hint())
        assertFalse(s.next())
        assertEquals(emptySet(), s.legalMoves(to))
        assertEquals(board, s.board)
        assertEquals(0, s.movesLeft())
    }

    @Test
    fun `GUIA 10-2 a hint, an undo or a restart do not stop the clock`() {
        val s = timed()
        s.hint(); s.undo(); s.hint(); s.restart()
        val limit = limitOf(s)
        s.addTime(limit - 5_000)
        s.hint()
        assertEquals(limit - 5_000, s.elapsedMillis.last())
        assertEquals(5_000L, s.remainingMillis)
    }

    @Test
    fun `GUIA 10-2 a solved challenge stops its clock, so waiting for Siguiente never loses`() {
        val s = timed()
        s.addTime(1_000)
        s.solveByHints()
        assertEquals(GameStatus.CHALLENGE_SOLVED, s.status)
        s.addTime(100L * 60 * 60 * 1000)
        assertEquals(GameStatus.CHALLENGE_SOLVED, s.status)
        assertEquals(listOf(1_000L), s.elapsedMillis)
    }

    @Test
    fun `GUIA 10-2 each challenge has its own limit from its own minimum`() {
        val s = timed()
        s.solveByHints(); s.next()
        assertEquals(timeLimitMillis(game.challenges[1].minMoves, TimeLimit.NORMAL), s.remainingMillis)
        val limit = limitOf(s)
        s.addTime(limit)
        assertEquals(GameStatus.LOST, s.status)
        assertEquals(2, s.challengeNumber, "the game is lost in challenge 2")
        assertEquals(2, s.toSaved().summary.challenges.size)
    }

    @Test
    fun `GUIA 8 a lost game survives encode, decode and resume`() {
        val s = timed(TimeLimit.RELAXED)
        s.hint()
        s.addTime(limitOf(s))
        val text = SaveFormat.encode(s.toSaved())
        assertTrue("\"outcome\"" in text && "lost-by-time" in text && "RELAXED" in text, text)
        val resumed = GameSession.resume(SaveFormat.decode(text))
        assertEquals(GameStatus.LOST, resumed.status)
        assertEquals(s.toSaved(), resumed.toSaved())
        assertEquals(TimeLimit.RELAXED, resumed.toSaved().timeLimit)
    }

    @Test
    fun `GUIA 8 a game with a time limit that is not lost keeps playing after a save`() {
        val s = timed(TimeLimit.HARD)
        s.addTime(10_000)
        val resumed = GameSession.resume(SaveFormat.decode(SaveFormat.encode(s.toSaved())))
        assertEquals(GameStatus.PLAYING, resumed.status)
        assertEquals(s.remainingMillis, resumed.remainingMillis)
    }

    @Test
    fun `GUIA 8 a save of version 1_4 without the new fields has no time limit`() {
        val text = SaveFormat.encode(GameSession.start(game).toSaved())
        assertFalse("timeLimit" in text || "outcome" in text, "a game without them does not write them")
        val saved = SaveFormat.decode(text)
        assertNull(saved.timeLimit)
        assertFalse(saved.lostByTime)
        assertEquals(GameStatus.PLAYING, saved.status)
    }

    @Test
    fun `GUIA 8 a value of timeLimit or outcome that version 1 does not know is a save error`() {
        // A new value changes the rules of the game, so it needs a new format version (it is not ignored).
        val text = SaveFormat.encode(timed().toSaved())
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"NORMAL\"", "\"EXTREME\"")) }
        val playing = timed().also { it.addTime(10_000) }
        val unknownOutcome = SaveFormat.encode(playing.toSaved()).replaceFirst("{", "{\"outcome\":\"something-new\",")
        assertFailsWith<SaveException> { SaveFormat.decode(unknownOutcome) }
        // The lost game of a future time level is not read as a damaged one: it fails with the same clear error.
        val lost = timed().also { it.addTime(limitOf(it)) }
        val future = SaveFormat.encode(lost.toSaved()).replace("\"NORMAL\"", "\"EXTREME\"")
        assertFailsWith<SaveException> { SaveFormat.decode(future) }
    }

    @Test
    fun `GUIA 8 the outcome needs the time limit`() {
        val base = timed().also { it.addTime(limitOf(it)) }.toSaved()
        assertFailsWith<IllegalArgumentException> { base.copy(timeLimit = null) }
        val text = SaveFormat.encode(base)
        assertTrue("\"timeLimit\":\"NORMAL\"" in text, text)
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"timeLimit\":\"NORMAL\",", "")) }
    }

    @Test
    fun `GUIA 8 a lost game has the challenge limit as its time and is not on the target`() {
        val s = timed()
        val lost = s.toSaved().copy(timesMillis = listOf(limitOf(s)), lostByTime = true)
        assertEquals(GameStatus.LOST, lost.status)
        // The time must be exactly the limit.
        assertFailsWith<IllegalArgumentException> { lost.copy(timesMillis = listOf(limitOf(s) - 1)) }
        assertFailsWith<IllegalArgumentException> { lost.copy(timesMillis = listOf(limitOf(s) + 1)) }
        // And the board is not the target: a solved challenge is not lost.
        assertFailsWith<IllegalArgumentException> { lost.copy(board = s.challenge.target) }
    }

    @Test
    fun `GUIA 8 with a time limit and no loss, every time is under the limit`() {
        val s = timed()
        assertFailsWith<IllegalArgumentException> { s.toSaved().copy(timesMillis = listOf(limitOf(s))) }
        s.solveByHints(); s.next()
        val saved = s.toSaved()
        val firstLimit = timeLimitMillis(game.challenges[0].minMoves, TimeLimit.NORMAL)
        assertFailsWith<IllegalArgumentException> { saved.copy(timesMillis = listOf(firstLimit, 0L)) }
        assertNotNull(saved.copy(timesMillis = listOf(firstLimit - 1, 0L)))
    }

    @Test
    fun `GUIA 10-2 the summary of a lost game says so and counts only the challenges solved`() {
        val s = timed()
        s.solveByHints(); s.next()
        s.hint()
        s.addTime(limitOf(s))
        val summary = s.summary
        assertTrue(summary.lost)
        assertFalse(summary.finished)
        assertEquals(1, summary.solvedCount)
        assertEquals(2, summary.challenges.size)
        assertFalse(summary.challenges.last().solved)
        assertEquals(limitOf(s), summary.challenges.last().timeMillis)
    }

    @Test
    fun `GUIA 10-2 a game with the time limit on can still be won`() {
        val s = timed()
        repeat(game.challenges.size) {
            s.addTime(1_000)
            s.solveByHints()
            if (s.status == GameStatus.CHALLENGE_SOLVED) s.next()
        }
        assertEquals(GameStatus.FINISHED, s.status)
        assertFalse(s.summary.lost)
        assertTrue(s.summary.finished)
    }

    @Test
    fun `GUIA 10-2 playing the same game again keeps the time limit`() {
        val saved = timed(TimeLimit.HARD).toSaved()
        assertEquals(TimeLimit.HARD, saved.timeLimit)
        val s = GameSession.start(GameSession.resume(saved).game, saved.timeLimit)
        assertEquals(TimeLimit.HARD, s.toSaved().timeLimit)
    }
}
