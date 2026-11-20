package app.zor.ama

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8: turning the phone loses nothing. */
class RestoreTest {
    private val scope = SaverScope { true }

    private fun newState() = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-1-1111")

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
    fun theGameKeepsItsIdAndItsMovesWhenThePhoneTurns() {
        val game = newState()
        repeat(2) { game.hint() }
        val restored = roundTrip(game)!!
        assertEquals("p-1-1111", restored.id, "the same file keeps being the game")
        assertEquals(game.toSaved(), restored.toSaved())
        assertEquals(2, restored.hintCount)
    }

    @Test
    fun aSavedTextThatDoesNotOpenGivesNoGame() {
        val broken = with(GameStateSaver) { restore(listOf("p-1-1111", "not json", ""))!!.value }
        assertNull(broken)
        assertNull(with(GameStateSaver) { restore(listOf("p-1-1111"))!!.value })
    }
}
