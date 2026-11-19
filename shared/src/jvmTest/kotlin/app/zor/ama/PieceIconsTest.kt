package app.zor.ama

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.VectorPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PieceIconsTest {
    @Test
    fun queenBuildsOnA45GridWithAllItsParts() {
        val queen = PieceIcons.queen(Color.White)
        assertEquals(45f, queen.viewportWidth)
        assertEquals(45f, queen.viewportHeight)
        val paths = queen.root.filterIsInstance<VectorPath>()
        assertEquals(PieceIcons.QUEEN_PATHS.size, paths.size)
        assertTrue(paths.all { it.pathData.isNotEmpty() })
    }
}
