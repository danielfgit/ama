package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 30: the pieces of the Reto fade out one after another at the end of each look. */
class RetoFadeTest {
    private fun sq(name: String) = Square.parse(name)

    @Test
    fun `GUIA 10-30 the first look lasts 5 s and every other look 3 s`() {
        assertEquals(5000L, RetoFade.FIRST_LOOK_MILLIS)
        assertEquals(3000L, RetoFade.LOOK_MILLIS)
    }

    @Test
    fun `GUIA 10-30 without Animaciones the Reto is covered at once, with no fade`() {
        assertTrue(RetoFade.fades(blind = true, locked = false, animations = true, explanationOpen = false))
        assertFalse(RetoFade.fades(blind = true, locked = false, animations = false, explanationOpen = false))
        // No fade either in a game that is not blind, with the game over or the challenge solved, or under the explanation.
        assertFalse(RetoFade.fades(blind = false, locked = false, animations = true, explanationOpen = false))
        assertFalse(RetoFade.fades(blind = true, locked = true, animations = true, explanationOpen = false))
        assertFalse(RetoFade.fades(blind = true, locked = false, animations = true, explanationOpen = true))
    }

    @Test
    fun `GUIA 10-30 the pieces fade in reading order`() {
        val board = Board.of(
            mapOf(sq("a1") to PieceType.ROOK, sq("c3") to PieceType.KING, sq("a3") to PieceType.KNIGHT, sq("b2") to PieceType.BISHOP),
            BoardShape.SMALL,
        )
        assertEquals(listOf(sq("a3"), sq("c3"), sq("b2"), sq("a1")), RetoFade.order(board))
    }

    @Test
    fun `GUIA 10-30 every piece is visible before the fade and gone when the Reto is covered`() {
        for (look in listOf(RetoFade.FIRST_LOOK_MILLIS, RetoFade.LOOK_MILLIS)) {
            for (count in 1..6) {
                for (i in 0 until count) {
                    assertEquals(1f, RetoFade.alpha(i, count, look - RetoFade.WINDOW_MILLIS, look), "look $look, piece $i of $count")
                    assertEquals(0f, RetoFade.alpha(i, count, look, look), "look $look, piece $i of $count")
                }
            }
        }
    }

    @Test
    fun `GUIA 10-30 the fade starts before the end and each piece takes its turn`() {
        assertEquals(1200L, RetoFade.WINDOW_MILLIS)
        assertEquals(400L, RetoFade.PIECE_MILLIS)
        val look = RetoFade.FIRST_LOOK_MILLIS
        // 4 pieces: they start at 3800, 4066, 4333 and 4600 ms; each takes 400 ms.
        assertEquals(0f, RetoFade.alpha(0, 4, 4200, look))
        assertEquals(0.5f, RetoFade.alpha(0, 4, 4000, look), 0.001f)
        assertEquals(1f, RetoFade.alpha(3, 4, 4600, look))
        assertEquals(0.5f, RetoFade.alpha(3, 4, 4800, look), 0.001f)
        // At any moment a later piece is never more faded than an earlier one.
        for (t in 3800L..5000L step 50) {
            val alphas = (0 until 4).map { RetoFade.alpha(it, 4, t, look) }
            assertTrue(alphas.zipWithNext().all { (a, b) -> a <= b }, "at $t ms: $alphas")
        }
    }
}
