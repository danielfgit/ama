package app.zor.ama

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.zor.ama.core.SlidingPuzzle
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The screens of the secret corner (GUIA.md section 10, improvements 33 and 34), drawn without a window. */
@OptIn(ExperimentalComposeUiApi::class)
class SecretScreensTest {
    /** A puzzle screen with its own clock. The photo cannot be read, so the tiles have numbers. */
    private class Film(puzzle: () -> SlidingPuzzle, justSolved: () -> Boolean) {
        private var time = 0L
        val scene = ImageComposeScene(360, 780, Density(1f)) {
            AmaTheme {
                PuzzleScreen("a.jpg", puzzle(), 0, justSolved(), animations = true, { PhotoState.Failed }, {}, {}, {}, {}, {})
            }
        }

        /** The picture after [count] frames of 16 ms. */
        fun after(count: Int): ByteArray {
            var picture = scene.render(time)
            repeat(count) { time += 16_000_000L; picture = scene.render(time) }
            return picture.encodeToData(EncodedImageFormat.PNG)!!.bytes
        }
    }

    @Test
    fun `GUIA 10-34 a new shuffle in the middle of the confetti takes it away`() {
        val next = SlidingPuzzle.shuffled(5)
        var puzzle by mutableStateOf(SlidingPuzzle.SOLVED)
        var justSolved by mutableStateOf(true)
        val film = Film({ puzzle }, { justSolved })
        val clean = Film({ next }, { false })
        try {
            film.after(40)
            puzzle = next
            justSolved = false
            assertTrue(film.after(60).contentEquals(clean.after(60)), "no confetti stays over the new puzzle")
        } finally {
            film.scene.close()
            clean.scene.close()
        }
    }

    @Test
    fun aWidthLimitHoldsOnAWideWindowAndNotOnAPhone() {
        fun widths(window: Int): List<Int> {
            var whole = 0
            var share = 0
            val scene = ImageComposeScene(window, 100, Density(1f)) {
                Box {
                    Box(Modifier.fillWidthUpTo(640.dp).onSizeChanged { whole = it.width }.height(9.dp))
                    Box(Modifier.fillWidthUpTo(420.dp, 0.7f).onSizeChanged { share = it.width }.height(9.dp))
                }
            }
            try { scene.render(0) } finally { scene.close() }
            return listOf(whole, share)
        }
        assertEquals(listOf(640, 420), widths(1100))
        assertEquals(listOf(360, 252), widths(360))
    }
}
