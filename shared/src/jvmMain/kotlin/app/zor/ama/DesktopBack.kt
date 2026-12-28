package app.zor.ama

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState

/**
 * The handlers of "back" on desktop (GUIA.md section 10, improvement 39), as a stack: the last one added is the first to
 * answer, like the back button of Android. With no handler, [back] does nothing and returns false.
 */
class BackStack {
    private val handlers = ArrayList<() -> Unit>()

    fun push(handler: () -> Unit) {
        handlers.add(handler)
    }

    fun remove(handler: () -> Unit) {
        handlers.remove(handler)
    }

    /** Calls the last handler. True when there was one. */
    fun back(): Boolean {
        val last = handlers.lastOrNull() ?: return false
        last()
        return true
    }
}

/** The one stack of the window. The Esc key of the window calls [BackStack.back]. */
val DesktopBack = BackStack()

/** The back handler of a screen: it is on the stack while it is in the composition and [enabled]. */
@Composable
internal fun DesktopBackEffect(enabled: Boolean, onBack: () -> Unit) {
    val current = rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose { }
        val handler: () -> Unit = { current.value() }
        DesktopBack.push(handler)
        onDispose { DesktopBack.remove(handler) }
    }
}
