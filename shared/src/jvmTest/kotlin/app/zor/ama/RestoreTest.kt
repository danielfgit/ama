package app.zor.ama

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

    private fun newApp(restored: Restored = Restored()) = AppState(
        MemoryGameLibrary(), MemoryTextStore(), MemoryTextStore(), MemoryTextStore(), NoGameFiles,
        CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, restored,
    )

    private val saver = appStateSaver { newApp(it) }

    private fun roundTripApp(game: GameState?): AppState = with(saver) {
        restore(scope.save(newApp(Restored(game = game)))!!)!!
    }

    private fun roundTrip(game: GameState?): GameState? = roundTripApp(game).game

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
        val broken = with(saver) { restore(listOf("p-1-1111", "not json", "", "", "MENU", "", ""))!!.game }
        assertNull(broken)
        assertNull(with(saver) { restore(listOf("p-1-1111"))!!.game })
    }
}
