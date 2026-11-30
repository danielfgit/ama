package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.RetoFade
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 30: the time of the fade comes from the look (the timing itself is tested in core, RetoFadeTest). */
class RetoFadeTest {
    @Test
    fun aLookStartsTheTimeOfTheFadeAgain() {
        val time = TestTimeSource()
        val game = GameState(GameSession.start(GameGenerator.generate(1L), blind = true), id = "p-1-0001", timeSource = time)
        time += 4000.milliseconds
        assertEquals(4000L, game.lookElapsedMillis())
        game.hideReto()
        game.look()
        assertEquals(RetoFade.LOOK_MILLIS, game.lookMillis)
        assertEquals(0L, game.lookElapsedMillis())
        time += 1000.milliseconds
        assertEquals(1000L, game.lookElapsedMillis())
    }
}
