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
}
