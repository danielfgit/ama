package app.zor.ama

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 39: the arrows move the focus and Enter and Space press. */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class DesktopKeyboardTest {
    @Test
    fun arrowKeysMapToFocusDirections() {
        assertEquals(FocusDirection.Up, arrowDirection(Key.DirectionUp))
        assertEquals(FocusDirection.Down, arrowDirection(Key.DirectionDown))
        assertEquals(FocusDirection.Left, arrowDirection(Key.DirectionLeft))
        assertEquals(FocusDirection.Right, arrowDirection(Key.DirectionRight))
        assertNull(arrowDirection(Key.Enter))
    }

    private fun press(scene: ImageComposeScene, key: Key) {
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown))
        scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
    }

    @Test
    fun downMovesToTheNextButtonAndEnterOrSpacePressesIt() {
        val clicked = ArrayList<Int>()
        val log = ArrayList<String>()
        val scene = ImageComposeScene(300, 400, Density(1f)) {
            DesktopKeyboard {
                Column {
                    for (i in 0..2) Box(Modifier.size(100.dp).onFocusChanged { log.add("box$i=${it.isFocused}") }.clickable { clicked.add(i) })
                }
            }
        }
        try {
            var time = 0L
            fun frames() { repeat(10) { scene.render(time); time += 16_000_000L } }
            frames()
            press(scene, Key.DirectionDown); frames()
            press(scene, Key.Enter); frames()
            press(scene, Key.DirectionDown); frames()
            press(scene, Key.Spacebar); frames()
            press(scene, Key.DirectionUp); frames()
            press(scene, Key.Enter); frames()
            assertEquals(listOf(0, 1, 0), clicked, log.toString())
        } finally {
            scene.close()
        }
    }
}
