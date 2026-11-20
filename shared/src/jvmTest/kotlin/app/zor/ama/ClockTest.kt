package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** GUIA.md section 7: the clock of each challenge runs only while it is played and the app is visible. */
class ClockTest {
    private val time = TestTimeSource()

    private fun newState(session: GameSession = GameSession.start(GameGenerator.generate(1L))) = GameState(session, id = "p-1-1111", timeSource = time)

    private fun GameState.solveWithHints() = repeat(challenge.minMoves) { hint() }

    @Test
    fun theClockDoesNotRunBeforeItStarts() {
        val state = newState()
        time += 5.seconds
        assertEquals(listOf(0L), state.elapsedMillis)
    }

    @Test
    fun theClockAddsTheTimeWhileTheAppIsVisible() {
        val state = newState()
        state.startClock()
        time += 3.seconds
        assertEquals(listOf(3000L), state.elapsedMillis)
        time += 1500.milliseconds
        assertEquals(listOf(4500L), state.elapsedMillis)
    }

    @Test
    fun theClockStopsInTheBackground() {
        val state = newState()
        state.startClock()
        time += 2.seconds
        state.stopClock()
        time += 60.seconds
        state.startClock()
        time += 1.seconds
        assertEquals(listOf(3000L), state.elapsedMillis)
    }

    @Test
    fun theClockStopsWhenTheChallengeIsSolvedAndRunsAgainAfterSiguiente() {
        val state = newState()
        state.startClock()
        time += 4.seconds
        state.solveWithHints()
        time += 30.seconds // Waiting for "Siguiente" does not count.
        state.next()
        time += 2.seconds
        assertEquals(listOf(4000L, 2000L), state.elapsedMillis)
    }

    @Test
    fun theClockDoesNotRunWithTheGameFinished() {
        val state = newState()
        state.startClock()
        repeat(state.challengeCount - 1) { state.solveWithHints(); state.next() }
        state.solveWithHints()
        val before = state.elapsedMillis
        time += 60.seconds
        assertEquals(before, state.elapsedMillis)
    }

    @Test
    fun aLoadedGameGoesOnFromTheSavedTime() {
        val first = newState()
        first.startClock()
        time += 7.seconds
        first.stopClock()
        val loaded = newState(GameSession.resume(first.toSaved()))
        loaded.startClock()
        time += 1.seconds
        assertEquals(listOf(8000L), loaded.elapsedMillis)
    }
}
