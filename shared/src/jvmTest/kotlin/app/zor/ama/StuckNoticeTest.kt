package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.geometry.Rect
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 8: the notice for a stuck player and the parts that the explanation lights. */
class StuckNoticeTest {
    private val time = TestTimeSource()

    private fun newState() = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-1-1111", timeSource = time).also { it.startClock() }

    @Test
    fun theNoticeComesAfter20SecondsWithoutMoving() {
        val state = newState()
        assertTrue(state.mayGetStuck)
        time += 19.seconds
        state.refreshStuckClock()
        assertFalse(state.stuck)
        time += 1.seconds
        state.refreshStuckClock()
        assertTrue(state.stuck)
    }

    @Test
    fun choosingAPieceTakesTheNoticeAway() {
        val state = newState()
        time += 30.seconds
        state.refreshStuckClock()
        state.onTap(state.board.occupied.keys.first())
        assertFalse(state.stuck)
        assertFalse(state.mayGetStuck)
    }

    @Test
    fun theNoticeWaits20SecondsAfterAPieceIsReleased() {
        // Review 30-11-2026, I2: a piece chosen at 10 s and released at 25 s; the notice comes at 45 s, not at once.
        val state = newState()
        val piece = state.board.occupied.keys.first { state.onDragStart(it) }
        state.onDrop(null)
        time += 10.seconds
        state.onDragStart(piece)
        time += 15.seconds
        state.onDrop(null)
        assertTrue(state.mayGetStuck)
        time += 1.seconds
        state.refreshStuckClock()
        assertFalse(state.stuck)
        time += 18.seconds
        state.refreshStuckClock()
        assertFalse(state.stuck)
        time += 1.seconds
        state.refreshStuckClock()
        assertTrue(state.stuck)
    }

    @Test
    fun aHintTakesTheNoticeAway() {
        val state = newState()
        time += 30.seconds
        state.refreshStuckClock()
        state.hint()
        assertFalse(state.stuck)
    }

    @Test
    fun theClockStoppedForTheExplanationDoesNotCount() {
        // GUIA.md section 7: the clock does not run while the explanation is open. The screen stops it.
        val state = newState()
        state.stopClock()
        time += 60.seconds
        state.refreshStuckClock()
        assertFalse(state.stuck)
    }

    @Test
    fun theThreeStepsLightTheReto_TheJuegoAndBoth() {
        val targets = TutorialTargets()
        assertTrue(targets.of(TutorialStep.RETO).isEmpty())
        targets.reto = Rect(0f, 0f, 100f, 100f)
        targets.juego = Rect(0f, 120f, 200f, 320f)
        assertEquals(listOf(Rect(0f, 0f, 100f, 100f)), targets.of(TutorialStep.RETO))
        assertEquals(listOf(Rect(0f, 120f, 200f, 320f)), targets.of(TutorialStep.JUEGO))
        assertEquals(listOf(Rect(0f, 0f, 100f, 100f), Rect(0f, 120f, 200f, 320f)), targets.of(TutorialStep.BOTH))
        assertEquals(listOf("Siguiente", "Siguiente", "¡A jugar!"), TutorialStep.entries.map { it.button })
    }
}
