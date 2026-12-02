package app.zor.ama

import app.zor.ama.core.HelpExamples
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 27: what the screen reader says for each mini board of the help. */
class HelpTextTest {
    @Test
    fun eachMiniBoardIsReadAsASentence() {
        assertEquals("Torre en a1. La torre puede ir a a2, a3, b1 y c1.", HelpText.describe(HelpExamples.ROOK))
        assertEquals("Peón en b2. El peón puede ir a b1 y b3.", HelpText.describe(HelpExamples.PAWN))
        assertEquals("Torre en a1, alfil en b1. La torre puede ir a a2 y a3.", HelpText.describe(HelpExamples.BLOCKED_ROOK))
        assertEquals(
            "Tablero 4x4. Agujero en b2. Caballo en b1. El caballo puede ir a a3, c3 y d2.",
            HelpText.describe(HelpExamples.HOLE_KNIGHT),
        )
    }

    @Test
    fun everyPieceHasASentence() {
        // One sentence per mini board of section 3, in the order of the examples.
        assertEquals(HelpExamples.PIECES.size, HelpText.PIECES.size)
        assertEquals(HelpExamples.PIECES.map { it.type }, HelpText.PIECES.map { it.first.type })
    }
}
