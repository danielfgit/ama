package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.DayDate
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.Square
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 4: "Jugar otra vez" starts a new game with the same challenges. */
class PlayAgainTest {
    private fun session(seed: Long = 1L) = GameSession.start(GameGenerator.generate(seed))

    private fun GameSession.finish() {
        repeat(game.challenges.size) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
    }

    @Test
    fun theNewGameHasTheSameChallengesAndNoMoves() {
        val s = session(7L)
        s.hint(); s.undo(); s.hint(); s.restart()
        val again = playAgain(s.toSaved(), "p-2-2222")
        assertEquals(s.game.challenges, again.toSaved().challenges)
        assertEquals(s.game.seed, again.seed)
        assertEquals(s.game.color, again.pieceColor)
        assertEquals(1, again.challengeNumber)
        assertEquals(0, again.moveCounter)
        assertEquals(0, again.hintCount)
        assertFalse(again.hasEvents)
        assertEquals(s.game.challenges.first().start, again.board)
        assertEquals(GameStatus.PLAYING, again.status)
        assertEquals(listOf(0L), again.elapsedMillis)
    }

    @Test
    fun theNewGameIsAnotherGameOfTheLibrary() {
        val s = session()
        assertEquals("p-2-2222", playAgain(s.toSaved(), "p-2-2222").id)
        assertNotEquals("p-1-1111", playAgain(s.toSaved(), "p-2-2222").id)
    }

    @Test
    fun aFinishedGameCanBePlayedAgain() {
        val s = session().also { it.finish() }
        assertEquals(GameStatus.FINISHED, s.status)
        val again = playAgain(s.toSaved(), "p-2-2222")
        assertEquals(GameStatus.PLAYING, again.status)
        assertEquals(s.game.challenges, again.toSaved().challenges)
    }

    @Test
    fun theGeneratorVersionOfTheGameStays() {
        // The challenges come from the save, not from the generator: the game says how it was made.
        val saved = session().toSaved().copy(generatorVersion = 99)
        assertEquals(99, playAgain(saved, "p-2-2222").toSaved().generatorVersion)
    }

    @Test
    fun theDailyChallengePlayedAgainIsStillTheDailyChallenge() {
        val daily = GameSession.start(DailyChallenge.game(DayDate(2026, 11, 20))).toSaved()
        assertEquals(DayDate(2026, 11, 20), playAgain(daily, "p-2-2222").dailyDate)
    }

    @Test
    fun theNewGameIsAGameThatPlaysAndSaves() {
        val again = playAgain(session().toSaved(), "p-2-2222")
        var saves = 0
        again.onSave = { saves++ }
        val from = BoardShape.SMALL.squares.first { again.board.legalMoves(it).isNotEmpty() }
        val to = again.board.legalMoves(from).first()
        again.onTap(from)
        again.onTap(to)
        assertTrue(again.hasEvents)
        assertEquals(1, saves)
        assertEquals(1, again.moveCounter)
    }

    @Test
    fun aGameLostByTimeCanBePlayedAgainWithTheSameTimeLimit() {
        val lost = GameSession.start(GameGenerator.generate(1L), TimeLimit.HARD)
        lost.addTime(timeLimitMillis(lost.challenge.minMoves, TimeLimit.HARD))
        assertEquals(GameStatus.LOST, lost.status)
        val again = playAgain(lost.toSaved(), "p-2-2222")
        assertEquals(GameStatus.PLAYING, again.status)
        assertEquals(TimeLimit.HARD, again.toSaved().timeLimit)
        assertFalse(again.toSaved().lostByTime)
        assertEquals(timeLimitMillis(again.challenge.minMoves, TimeLimit.HARD), again.remainingMillis)
    }
}
