package app.zor.ama

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/** The direction an arrow key moves the focus, or null for any other key (GUIA.md section 10, improvement 39). */
internal fun arrowDirection(key: Key): FocusDirection? = when (key) {
    Key.DirectionUp -> FocusDirection.Up
    Key.DirectionDown -> FocusDirection.Down
    Key.DirectionLeft -> FocusDirection.Left
    Key.DirectionRight -> FocusDirection.Right
    else -> null
}

/**
 * A place that holds the focus when no button has it, so the keys always arrive. The arrows and Tab never stop on it,
 * because Enter does nothing there: it can only get the focus with [take].
 */
internal class FocusHolder {
    val requester = FocusRequester()
    var isFocused = false
    var hasFocus = false
    private var taking = false
    val canFocus: Boolean get() = taking || isFocused

    fun take() {
        taking = true
        runCatching { requester.requestFocus() }
        taking = false
    }
}

internal fun Modifier.focusHolder(holder: FocusHolder): Modifier = this
    .focusRequester(holder.requester)
    .onFocusChanged {
        holder.isFocused = it.isFocused
        holder.hasFocus = it.hasFocus
    }
    .focusProperties { canFocus = holder.canFocus }
    .focusable()

/**
 * The keys that the window gets before anything else (GUIA.md section 10, improvement 39). An arrow or Tab turns the focus
 * ring on; a click turns it off, so a player with the mouse never sees it. Esc is the back button.
 */
class WindowKeys {
    private val usesKeyboard = mutableStateOf(false)
    internal val holder = FocusHolder()

    /** True while the last thing the player used was the keyboard. */
    val keyboard: State<Boolean> get() = usesKeyboard

    fun mouseUsed() {
        usesKeyboard.value = false
    }

    /** True when the key is done. With no screen to go back from (the menu), Esc does nothing. */
    fun onPreviewKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        if (event.key == Key.Escape) return DesktopBack.back()
        if (event.key == Key.Tab || arrowDirection(event.key) != null) {
            usesKeyboard.value = true
            // The focused button can disappear (another screen, a solved challenge). Then nobody has the focus.
            if (!holder.hasFocus) holder.take()
        }
        return false
    }
}

/**
 * Desktop keyboard (GUIA.md section 10, improvement 39): the arrows move the focus between buttons and squares, and
 * Enter or Space press the focused one (the `clickable` of each button does that). A screen that scrolls gets the arrows
 * first ([amaVerticalScroll]). At the edge of the board an arrow with nothing that way does nothing. [keys] is the one the
 * window sends its keys to.
 */
@Composable
fun DesktopKeyboard(keys: WindowKeys, content: @Composable () -> Unit) {
    val focusManager = LocalFocusManager.current
    val holder = keys.holder
    LaunchedEffect(Unit) { if (!holder.hasFocus) holder.take() }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(keys) {
                awaitPointerEventScope {
                    while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) keys.mouseUsed()
                }
            }
            .onKeyEvent { event ->
                val direction = if (event.type == KeyEventType.KeyDown) arrowDirection(event.key) else null
                // With nothing chosen yet there is no "below" or "beside": the first button.
                direction != null && focusManager.moveFocus(if (holder.isFocused) FocusDirection.Next else direction)
            }
            .focusHolder(holder),
    ) { CompositionLocalProvider(LocalFocusRing provides keys.keyboard, content = content) }
}
