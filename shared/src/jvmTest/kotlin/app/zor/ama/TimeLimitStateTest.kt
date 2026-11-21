package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 2: the time limit in the game state, which the screen shows. */
class TimeLimitStateTest {
    private val time = TestTimeSource()

    private fun timed(limit: TimeLimit? = TimeLimit.NORMAL, id: String = "p-1-1111") =
        GameState(GameSession.start(GameGenerator.generate(1L), limit), id = id, timeSource = time)

    private fun limitMillis(state: GameState) = timeLimitMillis(state.challenge.minMoves, TimeLimit.NORMAL)

    @Test
    fun aGameWithoutTimeLimitShowsNoTime() {
        val state = timed(limit = null)
        assertFalse(state.hasTimeLimit)
        assertNull(state.remainingMillis)
        state.startClock()
        time += 3600.seconds
        state.tick()
        assertEquals(GameStatus.PLAYING, state.status)
        assertFalse(state.lost)
    }

    @Test
    fun theRemainingTimeGoesDownWhileTheClockRuns() {
        val state = timed()
        val limit = limitMillis(state)
        assertTrue(state.hasTimeLimit)
        assertEquals(limit, state.remainingMillis)
        state.startClock()
        time += 10.seconds
        assertEquals(limit - 10_000, state.remainingMillis, "it counts the time not yet added too")
        state.tick()
        assertEquals(limit - 10_000, state.remainingMillis)
    }

    @Test
    fun theTimeDoesNotGoDownInTheBackground() {
        val state = timed()
        val limit = limitMillis(state)
        state.startClock()
        time += 5.seconds
        state.stopClock()
        time += 600.seconds
        assertEquals(limit - 5_000, state.remainingMillis)
        state.tick()
        assertEquals(GameStatus.PLAYING, state.status)
    }

    @Test
    fun theGameIsLostWhenATickFindsTheTimeRunOut() {
        val state = timed()
        val limit = limitMillis(state)
        var saves = 0
        var finishes = 0
        state.onSave = { saves++ }
        state.onFinished = { finishes++ }
        state.startClock()
        time += (limit - 1).milliseconds
        state.tick()
        assertEquals(GameStatus.PLAYING, state.status)
        assertEquals(0, finishes)
        time += 1.milliseconds
        state.tick()
        assertTrue(state.lost)
        assertEquals(GameStatus.LOST, state.status)
        assertEquals(0L, state.remainingMillis)
        assertEquals(1, finishes, "the game is over: the statistics are told")
        assertTrue(saves >= 1, "the lost game is saved")
        // Later ticks change nothing.
        time += 60.seconds
        state.tick()
        state.tick()
        assertEquals(1, finishes)
        assertEquals(listOf(limit), state.elapsedMillis)
    }

    @Test
    fun aMoveAfterTheTimeRanOutIsRefusedAndTheGameIsLost() {
        val state = timed()
        val limit = limitMillis(state)
        var finishes = 0
        state.onFinished = { finishes++ }
        state.startClock()
        time += (limit + 5_000).milliseconds
        // The player taps before any tick: the move does not count, the game is lost.
        state.hint()
        assertTrue(state.lost)
        assertEquals(0, state.moveCounter)
        assertEquals(1, finishes)
    }

    @Test
    fun aLostGameLocksTheBoardAndOffersTheSummary() {
        val state = timed()
        state.startClock()
        time += limitMillis(state).milliseconds
        state.tick()
        assertTrue(state.locked)
        assertFalse(state.solved, "a lost challenge is not a solved one")
        assertFalse(state.finished)
        assertFalse(state.canNext)
        assertFalse(state.canUndo)
        assertFalse(state.canRestart)
        assertNull(state.challengeStars)
        state.openSummary()
        assertTrue(state.showingSummary)
        assertTrue(state.summary.lost)
    }

    @Test
    fun aLostGameThatIsOpenedAgainDoesNotAnnounceItselfAgain() {
        val state = timed()
        state.startClock()
        time += limitMillis(state).milliseconds
        state.tick()
        val reopened = GameState(GameSession.resume(state.toSaved()), id = "p-1-1111", timeSource = time)
        var finishes = 0
        reopened.onFinished = { finishes++ }
        reopened.startClock()
        time += 10.seconds
        reopened.tick()
        assertTrue(reopened.lost)
        assertEquals(0, finishes, "it was recorded when it was lost")
    }

    @Test
    fun aGameLostWhileTheAppGoesToTheBackgroundIsAnnouncedOnce() {
        val state = timed()
        var finishes = 0
        val sounds = mutableListOf<Sound>()
        state.onFinished = { finishes++ }
        state.onSound = { sounds += it }
        var saves = 0
        state.onSave = { saves++ }
        state.startClock()
        // The time runs out between two ticks and the player presses Home.
        time += (limitMillis(state) + 3_000).milliseconds
        state.stopClock()
        assertTrue(state.lost)
        assertEquals(1, finishes, "the loss is recorded, so it is in the statistics")
        assertTrue(Sound.TIME_UP !in sounds, "the app is not visible: no sound")
        assertTrue(saves >= 1)
        state.tick()
        state.stopClock()
        assertEquals(1, finishes, "it is announced only once")
    }

    @Test
    fun savingTheGameNeverLosesItWithoutAnnouncingIt() {
        val state = timed()
        var finishes = 0
        state.onFinished = { finishes++ }
        state.startClock()
        time += (limitMillis(state) + 3_000).milliseconds
        // The phone turns: the save text is made while the time is already over.
        val saved = state.toSaved()
        assertEquals(GameStatus.PLAYING, saved.status, "the time stops 1 ms before the limit")
        assertFalse(saved.lostByTime)
        assertEquals(0, finishes)
        // The next tick decides the loss and announces it once.
        state.tick()
        assertTrue(state.lost)
        assertEquals(1, finishes)
        assertEquals(limitMillis(state), state.elapsedMillis.last(), "the time of a lost challenge is its limit")
    }

    @Test
    fun theTimeThatIsLeftAfterASaveIsNotLost() {
        val state = timed()
        val limit = limitMillis(state)
        state.startClock()
        time += (limit - 5_000).milliseconds
        assertEquals(limit - 5_000, state.toSaved().timesMillis.last())
        time += 4_000.milliseconds
        assertEquals(limit - 1_000, state.toSaved().timesMillis.last())
        time += 1_000.milliseconds
        state.tick()
        assertTrue(state.lost)
    }

    @Test
    fun theTimeOfTheNextChallengeStartsFromItsOwnLimit() {
        val state = timed()
        state.startClock()
        time += 3.seconds
        state.solveWithHints()
        state.next()
        assertEquals(timeLimitMillis(state.challenge.minMoves, TimeLimit.NORMAL), state.remainingMillis)
    }

    private fun GameState.solveWithHints() = repeat(challenge.minMoves) { hint() }

    @Test
    fun theRemainingTimeIsShownAsMinutesAndSecondsRoundedUp() {
        assertEquals("0:00", formatRemaining(0))
        assertEquals("0:01", formatRemaining(1))
        assertEquals("0:01", formatRemaining(1000))
        assertEquals("0:02", formatRemaining(1001))
        assertEquals("1:00", formatRemaining(59_001))
        assertEquals("2:30", formatRemaining(150_000))
        assertEquals("10:00", formatRemaining(600_000))
    }

    @Test
    fun theLastFifteenSecondsAreUrgent() {
        assertFalse(isUrgent(null))
        assertFalse(isUrgent(15_001))
        assertTrue(isUrgent(15_000))
        assertTrue(isUrgent(0))
    }

    @Test
    fun theTitleOfTheSummaryFollowsHowTheGameEnded() {
        val won = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-1-1111", timeSource = time).also {
            repeat(it.challengeCount) { _ -> it.solveWithHints(); if (it.canNext) it.next() }
        }
        assertEquals("¡Partida terminada!", summaryTitle(won.summary))
        val lost = timed().also { it.startClock(); time += limitMillis(it).milliseconds; it.tick() }
        assertEquals("Partida perdida por tiempo", summaryTitle(lost.summary))
        assertEquals("Resumen de la partida", summaryTitle(timed().summary))
    }

    @Test
    fun theNumberOfChallengesInTheSettingsStaysBetween1And20() {
        assertEquals(8, stepChallengeCount(7, +1))
        assertEquals(6, stepChallengeCount(7, -1))
        assertEquals(1, stepChallengeCount(1, -1))
        assertEquals(20, stepChallengeCount(20, +1))
        assertEquals(20, stepChallengeCount(50, 0))
    }
}
