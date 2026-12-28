package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 39: the keys scroll a screen on desktop. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class ScrollKeysTest {
    private fun press(scene: ImageComposeScene, key: Key) {
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
    }

    @Test
    fun pageDownAndEndScrollAndHomeComesBack() {
        val state = ScrollState(0)
        val scene = ImageComposeScene(400, 600, Density(1f)) {
            AmaTheme {
                Column(Modifier.fillMaxSize().amaVerticalScroll(state)) { Box(Modifier.height(3000.dp).fillMaxSize()) }
            }
        }
        try {
            var time = 0L
            fun frames() { repeat(30) { scene.render(time); time += 16_000_000L } }
            frames()
            press(scene, Key.PageDown)
            frames()
            assertTrue(state.value in 300..600, "page down scrolled ${state.value}")
            press(scene, Key.MoveEnd)
            frames()
            assertEquals(state.maxValue, state.value)
            press(scene, Key.MoveHome)
            frames()
            assertEquals(0, state.value)
        } finally {
            scene.close()
        }
    }
}
