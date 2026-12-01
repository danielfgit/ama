package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 19: "Faltan" never shows the value of another game or of another challenge. */
class MovesLeftTest {
    private fun game(id: String) = GameState(GameSession.start(GameGenerator.generate(1L)), id = id)

    @Test
    fun theValueOfTheSameGameAndChallengeShows() {
        val g = game("p-1-0001")
        assertEquals(3, shownMovesLeft(MovesLeftValue(g, 2, 3), g, 2))
        assertNull(shownMovesLeft(MovesLeftValue(g, 2, null), g, 2))
        assertNull(shownMovesLeft(null, g, 2))
    }

    @Test
    fun aNewGameAtTheSameChallengeDoesNotShowTheValueOfTheGameBefore() {
        // "Jugar otra vez" in 4x4: the old game stored (challenge 1, 0 left) and the new game is also at challenge 1.
        val old = game("p-1-0001")
        val again = game("p-1-0002")
        assertNull(shownMovesLeft(MovesLeftValue(old, 1, 0), again, 1))
    }

    @Test
    fun theValueOfTheChallengeBeforeDoesNotShow() {
        val g = game("p-1-0001")
        assertNull(shownMovesLeft(MovesLeftValue(g, 1, 0), g, 2))
    }
}
