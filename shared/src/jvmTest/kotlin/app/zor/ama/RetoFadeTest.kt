package app.zor.ama

import app.zor.ama.core.Board
import app.zor.ama.core.BoardShape
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.PieceType
import app.zor.ama.core.Square
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 30: the pieces of the Reto fade out one after another at the end of each look. */
class RetoFadeTest {
    private fun sq(name: String) = Square.parse(name)

    @Test
    fun thePiecesFadeInReadingOrder() {
        val board = Board.of(
            mapOf(sq("a1") to PieceType.ROOK, sq("c3") to PieceType.KING, sq("a3") to PieceType.KNIGHT, sq("b2") to PieceType.BISHOP),
            BoardShape.SMALL,
        )
        assertEquals(listOf(sq("a3"), sq("c3"), sq("b2"), sq("a1")), retoFadeOrder(board))
    }

    @Test
    fun everyPieceIsVisibleBeforeTheFadeAndGoneWhenTheRetoIsCovered() {
        for (look in listOf(RETO_FIRST_LOOK_MILLIS, RETO_LOOK_MILLIS)) {
            for (count in 1..6) {
                for (i in 0 until count) {
                    assertEquals(1f, retoPieceAlpha(i, count, look - RETO_FADE_WINDOW_MILLIS, look), "look $look, piece $i of $count")
                    assertEquals(0f, retoPieceAlpha(i, count, look, look), "look $look, piece $i of $count")
                }
            }
        }
    }

    @Test
    fun theFadeStartsBeforeTheEndAndEachPieceTakesItsTurn() {
        assertEquals(1200L, RETO_FADE_WINDOW_MILLIS)
        assertEquals(400L, RETO_PIECE_FADE_MILLIS)
        val look = RETO_FIRST_LOOK_MILLIS
        // 4 pieces: they start at 3800, 4066, 4333 and 4600 ms; each takes 400 ms.
        assertEquals(0f, retoPieceAlpha(0, 4, 4200, look))
        assertEquals(0.5f, retoPieceAlpha(0, 4, 4000, look), 0.001f)
        assertEquals(1f, retoPieceAlpha(3, 4, 4600, look))
        assertEquals(0.5f, retoPieceAlpha(3, 4, 4800, look), 0.001f)
        // At any moment a later piece is never more faded than an earlier one.
        for (t in 3800L..5000L step 50) {
            val alphas = (0 until 4).map { retoPieceAlpha(it, 4, t, look) }
            assertTrue(alphas.zipWithNext().all { (a, b) -> a <= b }, "at $t ms: $alphas")
        }
    }

    @Test
    fun aLookStartsTheTimeOfTheFadeAgain() {
        val time = TestTimeSource()
        val game = GameState(GameSession.start(GameGenerator.generate(1L), blind = true), id = "p-1-0001", timeSource = time)
        time += 4000.milliseconds
        assertEquals(4000L, game.lookElapsedMillis())
        game.hideReto()
        game.look()
        assertEquals(RETO_LOOK_MILLIS, game.lookMillis)
        assertEquals(0L, game.lookElapsedMillis())
        time += 1000.milliseconds
        assertEquals(1000L, game.lookElapsedMillis())
    }
}
