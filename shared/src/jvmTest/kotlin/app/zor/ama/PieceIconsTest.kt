package app.zor.ama

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.VectorPath
import app.zor.ama.core.PieceType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PieceIconsTest {
    private fun assertDrawn(type: PieceType) {
        val picture = assertNotNull(PieceIcons.piece(type, Color.White), "$type has no picture")
        assertEquals(45f, picture.viewportWidth)
        assertEquals(45f, picture.viewportHeight)
        val shape = PieceIcons.SHAPES.getValue(type)
        val paths = picture.root.filterIsInstance<VectorPath>()
        assertEquals(shape.parts.size + shape.details.size, paths.size)
        assertTrue(paths.all { it.pathData.isNotEmpty() })
    }

    @Test
    fun queenIsDrawn() = assertDrawn(PieceType.QUEEN)

    @Test
    fun kingIsDrawn() = assertDrawn(PieceType.KING)

    @Test
    fun rookIsDrawn() = assertDrawn(PieceType.ROOK)

    @Test
    fun bishopIsDrawn() = assertDrawn(PieceType.BISHOP)

    @Test
    fun knightIsDrawn() = assertDrawn(PieceType.KNIGHT)

    @Test
    fun everyPieceTypeHasAPicture() {
        for (type in PieceType.entries) assertNotNull(PieceIcons.piece(type, Color.White), "$type has no picture")
    }

    @Test
    fun theQueenHasAPointUnderEachOfItsFiveBalls() {
        // The crown is one path: its tips are the points higher than both neighbours. There is a ball on each tip.
        val crown = PieceIcons.QUEEN.parts.first()
        val points = Regex("[ML]\\s*(-?[0-9.]+)\\s+(-?[0-9.]+)").findAll(crown).map { it.groupValues[1].toFloat() to it.groupValues[2].toFloat() }.toList()
        val tips = points.indices.filter { i ->
            i > 0 && i < points.lastIndex && points[i].second < points[i - 1].second && points[i].second < points[i + 1].second
        }.map { points[it].first }
        val balls = PieceIcons.QUEEN.parts.drop(1).dropLast(2).size // The rest of the parts are the foot.
        assertEquals(5, balls, "five balls")
        assertEquals(5, tips.size, "one point under each ball: $tips")
        // The middle point is under the middle ball: the ball is at x = 22.5.
        assertTrue(tips.any { kotlin.math.abs(it - 22.5f) < 0.01f }, "a point under the middle ball: $tips")
    }
}
