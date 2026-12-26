package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.assertFalse
import kotlin.test.assertTrue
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
            DesktopKeyboard(WindowKeys()) {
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

    /** A scene with the keys in the order of the real window: first the window, then the screen. */
    private class Keys(width: Int = 500, height: Int = 500, private val framesPerKey: Int = 40, content: @androidx.compose.runtime.Composable () -> Unit) {
        val window = WindowKeys()
        val scene = ImageComposeScene(width, height, Density(1f)) { DesktopKeyboard(window) { AmaTheme(content) } }
        private var time = 0L

        fun frames() = repeat(framesPerKey) { scene.render(time); time += 16_000_000L }

        fun press(key: Key) {
            for (type in listOf(KeyEventType.KeyDown, KeyEventType.KeyUp)) KeyEvent(key, type).let { if (!window.onPreviewKey(it)) scene.sendKeyEvent(it) }
            frames()
        }

        fun picture(): List<Byte> { frames(); return scene.render(time).encodeToData(EncodedImageFormat.PNG)!!.bytes.toList() }
    }

    @Test
    fun theFocusRingShowsInsideTheThemeOnlyWithTheKeyboard() {
        // A Material button and a plain clickable (a square of the board): both take the ring, by different ways.
        for (material in listOf(true, false)) {
            val keys = Keys {
                if (material) AmaButton("Jugar", {}, Color.Blue, Color.White) else Box(Modifier.size(100.dp).clickable { })
            }
            try {
                keys.frames()
                keys.press(Key.DirectionDown)
                val withKeyboard = keys.picture()
                keys.window.mouseUsed()
                assertFalse(withKeyboard == keys.picture(), "no ring, material=$material")
            } finally {
                keys.scene.close()
            }
        }
    }

    @Test
    fun theArrowsNeverStopWhereEnterDoesNothing() {
        var clicks = 0
        val keys = Keys { Box(Modifier.size(100.dp).clickable { clicks++ }) }
        try {
            keys.frames()
            repeat(4) { keys.press(Key.DirectionDown); keys.press(Key.Enter) }
            assertEquals(4, clicks)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun escClosesTheDialogAndNotTheScreenBehindIt() {
        var asking by mutableStateOf(false)
        var left = 0
        val keys = Keys {
            PlatformBackHandler(enabled = true) { left++ }
            if (asking) RestartDialog(onRestart = {}, onStay = { asking = false })
        }
        try {
            keys.frames()
            asking = true
            keys.frames()
            keys.press(Key.Escape)
            assertFalse(asking)
            assertEquals(0, left)
            keys.press(Key.Escape)
            assertEquals(1, left)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun theArrowsAndEnterWorkInsideADialog() {
        var restarted = false
        val keys = Keys { RestartDialog(onRestart = { restarted = true }, onStay = {}) }
        try {
            keys.frames()
            keys.press(Key.DirectionDown)
            keys.press(Key.Enter)
            assertTrue(restarted)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun atTheEdgeAnArrowDoesNotMoveSideways() {
        val clicked = ArrayList<Int>()
        val keys = Keys { Row { for (i in 0..2) Box(Modifier.size(100.dp).clickable { clicked.add(i) }) } }
        try {
            keys.frames()
            for (key in listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionUp, Key.DirectionLeft, Key.Enter)) keys.press(key)
            assertEquals(listOf(0), clicked)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun theArrowsStillWorkWhenTheFocusedButtonDisappears() {
        var first by mutableStateOf(true)
        var clicks = 0
        val keys = Keys { if (first) Box(Modifier.size(100.dp).clickable { first = false }) else Box(Modifier.size(200.dp).clickable { clicks++ }) }
        try {
            keys.frames()
            for (key in listOf(Key.DirectionDown, Key.Enter, Key.DirectionRight, Key.Enter)) keys.press(key)
            assertEquals(1, clicks)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun theFirstArrowChoosesTheFirstButtonOfALongScreenAndScrollsAReadingOne() {
        for (reading in listOf(false, true)) {
            val scroll = ScrollState(0)
            var clicks = 0
            val keys = Keys {
                Column(Modifier.fillMaxSize().amaVerticalScroll(scroll, reading = reading)) {
                    Box(Modifier.size(100.dp).clickable { clicks++ })
                    Box(Modifier.size(2000.dp))
                }
            }
            try {
                keys.frames()
                keys.press(Key.DirectionDown)
                keys.press(Key.Enter)
                assertEquals(if (reading) 0 else 1, clicks)
                assertEquals(reading, scroll.value > 0)
            } finally {
                keys.scene.close()
            }
        }
    }

    @Test
    fun aKeyHeldDownLosesNoStep() {
        val scroll = ScrollState(0)
        val keys = Keys { Column(Modifier.fillMaxSize().amaVerticalScroll(scroll, reading = true)) { Box(Modifier.size(3000.dp)) } }
        try {
            keys.frames()
            repeat(10) { keys.scene.sendKeyEvent(KeyEvent(Key.DirectionDown, KeyEventType.KeyDown)) }
            keys.frames()
            assertEquals(560, scroll.value)
        } finally {
            keys.scene.close()
        }
    }

    @Test
    fun theKeysCannotPlayUnderTheExplanation() {
        // GUIA.md section 10, improvement 8: while it shows, nothing is played. A wide window (the panel of buttons
        // scrolls) and a tall one.
        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry.createUnsafe(this)
            override val lifecycle: Lifecycle get() = registry
        }
        owner.registry.currentState = Lifecycle.State.RESUMED
        for ((width, height, key) in listOf(Triple(1100, 800, Key.Tab), Triple(1100, 800, Key.DirectionRight), Triple(600, 900, Key.Tab))) {
            val game = GameState(GameSession.start(GameGenerator.generate(1L)), id = "p-1-1111")
            var left = 0
            var done = 0
            val keys = Keys(width, height, framesPerKey = 5) {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    GameContent(game, { left++ }, AmaPalettes.Noche, onSend = { left++ }, onAgain = { left++ }, showTutorial = true, onTutorialDone = { done++ })
                }
            }
            try {
                keys.frames()
                // The keys that move the focus and then Enter: each Enter only goes to the next step.
                repeat(3) { step ->
                    repeat(step + 1) { keys.press(key) }
                    keys.press(Key.Enter)
                }
                assertFalse(game.hasEvents, "$width x $height, $key")
                assertNull(game.selected)
                assertEquals(0, left)
                assertEquals(1, done, "Enter goes through the three steps: $width x $height, $key")
            } finally {
                keys.scene.close()
            }
        }
    }

    @Test
    fun theDownArrowLeavesTheNameField() {
        var clicks = 0
        val keys = Keys {
            Column {
                OutlinedTextField("Ana", {}, singleLine = true, modifier = Modifier.arrowsLeaveField())
                Box(Modifier.size(100.dp).clickable { clicks++ })
            }
        }
        try {
            keys.frames()
            for (key in listOf(Key.DirectionDown, Key.DirectionDown, Key.Enter)) keys.press(key)
            assertEquals(1, clicks)
        } finally {
            keys.scene.close()
        }
    }
}
