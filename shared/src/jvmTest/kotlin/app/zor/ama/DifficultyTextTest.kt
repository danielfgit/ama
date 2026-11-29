package app.zor.ama

import app.zor.ama.core.Difficulty
import app.zor.ama.core.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 28: the texts of the levels and the options of a new game. */
class DifficultyTextTest {
    @Test
    fun `GUIA 10-28 the names of the levels`() {
        assertEquals(listOf("Fácil", "Normal", "Difícil", "Experto"), Difficulty.entries.map(::difficultyName))
    }

    @Test
    fun `GUIA 10-28 each level says its challenges and its time`() {
        assertEquals("7 retos · sin tiempo", difficultyDescription(Difficulty.EASY))
        assertEquals("7 retos · tiempo relajado", difficultyDescription(Difficulty.NORMAL))
        assertEquals("10 retos · tiempo normal", difficultyDescription(Difficulty.HARD))
        assertEquals("10 retos · tiempo difícil", difficultyDescription(Difficulty.EXPERT))
    }

    @Test
    fun `GUIA 10-28 the summary tells the level only when it is known`() {
        assertEquals("Nivel Difícil", levelLine(Difficulty.HARD))
        assertNull(levelLine(null))
    }

    @Test
    fun `GUIA 10-28 the challenge count by hand stops at the cap of the level`() {
        assertEquals(8, stepChallengeCount(7, +1, max = 12))
        assertEquals(10, stepChallengeCount(10, +1, max = 10))
        assertEquals(10, stepChallengeCount(14, 0, max = 10))
    }

    @Test
    fun `GUIA 10-28 turning Personalizado on starts from the package of the level`() {
        val hard = Settings(difficulty = Difficulty.HARD)
        val custom = withCustom(hard, true)
        assertEquals(true, custom.custom)
        assertEquals(10, custom.challengeCount)
        assertEquals(true, custom.timeLimitOn)
        assertEquals(hard.difficulty.packTime, custom.timeLimit)
        // The game of the new settings is the same as the package.
        assertEquals(hard.newGameConfig(), custom.newGameConfig())
        assertEquals(hard.newGameTimeLimit(), custom.newGameTimeLimit())
        assertEquals(false, withCustom(custom, false).custom)
    }

    @Test
    fun `GUIA 10-28 changing the level keeps the count inside its cap`() {
        val custom = Settings(difficulty = Difficulty.EASY, custom = true, challengeCount = 20)
        assertEquals(12, withDifficulty(custom, Difficulty.HARD).challengeCount)
        assertEquals(Difficulty.HARD, withDifficulty(custom, Difficulty.HARD).difficulty)
        // Without Personalizado the count by hand is not touched.
        assertEquals(7, withDifficulty(Settings(), Difficulty.EXPERT).challengeCount)
    }
}
