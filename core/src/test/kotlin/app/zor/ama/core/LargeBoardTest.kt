package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 29: large boards and 6 pieces. */
class LargeBoardTest {
    private fun sets(pawns: Boolean, pieces: Int, level: Difficulty = Difficulty.EASY) = GeneratorConfig.forLevel(
        level, level.packChallenges, if (pawns) GeneratorConfig.WITH_PAWNS else GeneratorConfig.V1_PIECE_TYPES, pieceCount = pieces,
    ).pieceSets

    @Test
    fun `GUIA 10-29 six pieces on 3x3 have 13 sets, 61 with pawns`() {
        for (level in Difficulty.entries) {
            // The exclusions of improvement 28 are sets of 5 pieces: with 6 every set is in.
            assertEquals(13, sets(pawns = false, pieces = 6, level).size, "$level")
            assertEquals(61, sets(pawns = true, pieces = 6, level).size, "$level")
        }
        assertTrue(sets(pawns = false, pieces = 6).all { it.size == 6 })
        assertEquals(22, sets(pawns = false, pieces = 5).size)
        assertEquals(70, sets(pawns = true, pieces = 5).size)
    }

    @Test
    fun `GUIA 10-29 a board takes 6 pieces only on 3x3`() {
        assertEquals(6, board("Ra1 Db1 Tc1 Ta2 Ab2 Cc2").occupied.size)
        assertFailsWith<IllegalArgumentException> { board("Ra1 Db1 Tc1 Ta2 Ab2 Cc2 Ca3") }
    }

    @Test
    fun `GUIA 10-29 every level makes games of 6 pieces`() {
        for (level in Difficulty.entries) {
            val config = GeneratorConfig.forLevel(level, level.packChallenges, pieceCount = 6)
            for (seed in 1L..3L) {
                val game = GameGenerator.generate(seed, config)
                assertEquals(6, game.pieces.size)
                assertEquals(level.packChallenges, game.challenges.size)
                val saved = SavedGame.start(game)
                SaveFormat.restore(SaveFormat.decode(SaveFormat.encode(saved)))
            }
        }
    }
}
