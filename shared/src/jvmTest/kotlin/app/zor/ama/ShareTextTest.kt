package app.zor.ama

import app.zor.ama.core.ChallengeResult
import app.zor.ama.core.DayDate
import app.zor.ama.core.Difficulty
import app.zor.ama.core.GameSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 17: the result of a game as text for WhatsApp or email. */
class ShareTextTest {
    /** Seven solved challenges. Minimums add up to 36, moves to 41, stars: 3 2 3 1 3 2 3. */
    private fun summary(hints: List<Int> = List(7) { 0 }): GameSummary {
        val mins = listOf(3, 3, 4, 5, 5, 6, 10)
        val moves = listOf(3, 4, 4, 8, 5, 7, 10)
        return GameSummary(
            challenges = mins.indices.map { ChallengeResult(it + 1, moves[it], mins[it], hints[it], 60_000L, solved = true) },
            challengeCount = 7,
        )
    }

    @Test
    fun theResultOfADailyChallengeHasTheDateAndTheName() {
        val text = resultText(summary(), DayDate(2026, 11, 20), "Maica")
        assertEquals(
            """
            AMA · Reto del día 20-11-2026 · Maica
            41 jugadas (mínimo 36) · 0 pistas
            ★★★ ★★☆ ★★★ ★☆☆ ★★★ ★★☆ ★★★
            17 de 21 estrellas
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun aGameOn4x4SaysItsBoard() {
        // GUIA.md section 10, improvements 17 and 29.
        assertEquals("AMA · Partida 4x4 de 7 retos · Ángel", resultText(summary(), null, "Ángel", side = 4).lines().first())
    }

    @Test
    fun aNormalGameSaysHowManyChallengesItHad() {
        val first = resultText(summary(), null, "Ángel").lines().first()
        assertEquals("AMA · Partida de 7 retos · Ángel", first)
    }

    @Test
    fun withoutANameTheFirstLineHasNoSeparator() {
        assertEquals("AMA · Reto del día 20-11-2026", resultText(summary(), DayDate(2026, 11, 20), "").lines().first())
        assertEquals("AMA · Partida de 7 retos", resultText(summary(), null, "   ").lines().first())
    }

    @Test
    fun hintsAreCountedAndLimitTheStars() {
        val text = resultText(summary(hints = listOf(1, 0, 0, 0, 0, 0, 2)), null, "")
        assertTrue("· 3 pistas" in text, text)
        // The first and the last challenge had 3 stars by moves, and a hint limits them to 2.
        assertEquals("★★☆ ★★☆ ★★★ ★☆☆ ★★★ ★★☆ ★★☆", text.lines()[2])
        assertEquals("15 de 21 estrellas", text.lines()[3])
    }

    @Test
    fun oneMoveAndOneHintAreSingular() {
        val one = GameSummary(listOf(ChallengeResult(1, 1, 1, 1, 0L, solved = true)), challengeCount = 1)
        val text = resultText(one, null, "")
        assertEquals("AMA · Partida de 1 reto", text.lines()[0])
        assertEquals("1 jugada (mínimo 1) · 1 pista", text.lines()[1])
        assertEquals("2 de 3 estrellas", text.lines()[3], "a hint limits the stars to 2")
    }

    @Test
    fun theTextHasFourLinesAndNoTrailingNewline() {
        val text = resultText(summary(), null, "Maica")
        assertEquals(4, text.lines().size)
        assertFalse(text.endsWith("\n"))
    }

    // GUIA.md section 10, improvement 17: what the summary tells the player after "Compartir resultado".

    @Test
    fun theMessageAfterSharingDependsOnTheResult() {
        assertNull(shareMessage(ShareResult.SHARED), "the Share menu is its own feedback")
        assertEquals("Copiado. Pégalo en WhatsApp o en el correo", shareMessage(ShareResult.COPIED))
        assertEquals("No se pudo compartir el resultado", shareMessage(ShareResult.FAILED))
    }

    @Test
    fun `GUIA 10-28 a normal game tells its level in the first line, a daily challenge does not`() {
        assertEquals("AMA · Partida de 7 retos · Difícil · Maica", resultText(summary(), null, "Maica", Difficulty.HARD).lines().first())
        assertEquals("AMA · Reto del día 20-11-2026", resultText(summary(), DayDate(2026, 11, 20), "", Difficulty.HARD).lines().first())
    }
}
