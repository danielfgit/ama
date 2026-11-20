package app.zor.ama

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8: one save slot (warning before replacing it) and turning the phone loses nothing. */
class RestoreTest {
    private val scope = SaverScope { true }

    private fun newState() = GameState(GameSession.start(GameGenerator.generate(1L)))

    private fun finishedState() = newState().apply {
        repeat(challengeCount) {
            repeat(challenge.minMoves) { hint() }
            if (canNext) next()
        }
    }

    private fun roundTrip(game: GameState?): GameState? = with(GameStateSaver) {
        val texts = scope.save(mutableStateOf(game))!!
        restore(texts)!!.value
    }

    private fun roundTrip(leave: Leave?): Leave? = with(LeaveSaver) {
        val texts = scope.save(mutableStateOf(leave))!!
        restore(texts)!!.value
    }

    @Test
    fun savingWarnsOnlyWhenAnotherGameIsInTheSlot() {
        assertFalse(saveReplacesOther(hasSave = false, fromStore = false))
        assertFalse(saveReplacesOther(hasSave = false, fromStore = true))
        assertFalse(saveReplacesOther(hasSave = true, fromStore = true))
        assertTrue(saveReplacesOther(hasSave = true, fromStore = false))
    }

    @Test
    fun theOpenSummarySurvivesTurningThePhone() {
        val game = finishedState()
        assertTrue(game.finished)
        game.openSummary()
        val restored = roundTrip(game)!!
        assertTrue(restored.finished)
        assertTrue(restored.showingSummary)
    }

    @Test
    fun aClosedSummaryStaysClosed() {
        val game = finishedState()
        assertFalse(roundTrip(game)!!.showingSummary)
        assertFalse(roundTrip(newState())!!.showingSummary)
    }

    @Test
    fun noGameStaysNoGame() {
        assertNull(roundTrip(null as GameState?))
    }

    @Test
    fun theDestinationOfLeavingSurvivesTurningThePhone() {
        assertNull(roundTrip(null as Leave?))
        assertIs<Leave.Home>(roundTrip(Leave.Home))
        assertIs<Leave.App>(roundTrip(Leave.App))
    }

    @Test
    fun aReceivedGameWaitingToOpenSurvivesTurningThePhone() {
        val received = newState().also { it.forgetSaved() }
        val restored = assertIs<Leave.Open>(roundTrip(Leave.Open(received))).game
        assertEquals(received.seed, restored.seed)
        assertTrue(restored.hasUnsavedChanges) // Not in the store, so leaving it asks to save.
    }
}
