package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val BAR_WIDTH = 8.dp
private val BAR_INSET = 3.dp
private val BAR_MIN = 36.dp
private val LINE = 56.dp

private fun DrawScope.drawBar(thumb: Thumb?, color: Color) {
    thumb ?: return
    val width = BAR_WIDTH.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(size.width - width - BAR_INSET.toPx(), thumb.top),
        size = Size(width, thumb.length),
        cornerRadius = CornerRadius(width / 2),
    )
}

/** Desktop: the bar of the scroll and its keys (GUIA.md section 10, improvement 39). */
@Composable
actual fun Modifier.amaVerticalScroll(state: ScrollState, takeFocus: Boolean, reading: Boolean): Modifier =
    scrollBar { min -> thumbOfScroll(state.value, state.maxValue, size.height, min) }
        .verticalScroll(state)
        .scrollKeys(state, { state.viewportSize }, takeFocus, reading) { end -> state.scrollTo(if (end) state.maxValue else 0) }

/** Desktop: the bar and the keys of a list (GUIA.md section 10, improvement 39). */
@Composable
actual fun Modifier.amaLazyScroll(state: LazyListState, reading: Boolean): Modifier =
    scrollBar { min ->
        val info = state.layoutInfo
        val shown = info.visibleItemsInfo
        val first = shown.firstOrNull()
        thumbOfList(
            first = first?.index ?: 0,
            hidden = -(first?.offset ?: 0).toFloat(),
            shown = shown.size,
            shownSize = shown.sumOf { it.size + info.mainAxisItemSpacing }.toFloat(),
            total = info.totalItemsCount,
            viewport = size.height,
            minLength = min,
            atStart = !state.canScrollBackward,
            atEnd = !state.canScrollForward,
        )
    }.scrollKeys(state, { state.layoutInfo.viewportSize.height }, takeFocus = true, reading = reading) { end -> state.scrollToItem(if (end) (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0) else 0) }

/** Desktop: the bar and the keys of a grid. Its bar counts rows, not photos. */
@Composable
actual fun Modifier.amaLazyScroll(state: LazyGridState): Modifier =
    scrollBar { min ->
        val info = state.layoutInfo
        val rows = info.visibleItemsInfo.distinctBy { it.row }
        val first = rows.firstOrNull()
        val columns = info.maxSpan.coerceAtLeast(1)
        thumbOfList(
            first = first?.row ?: 0,
            hidden = -(first?.offset?.y ?: 0).toFloat(),
            shown = rows.size,
            shownSize = rows.sumOf { it.size.height + info.mainAxisItemSpacing }.toFloat(),
            total = (info.totalItemsCount + columns - 1) / columns,
            viewport = size.height,
            minLength = min,
            atStart = !state.canScrollBackward,
            atEnd = !state.canScrollForward,
        )
    }.scrollKeys(state, { state.layoutInfo.viewportSize.height }, takeFocus = true, reading = false) { end -> state.scrollToItem(if (end) (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0) else 0) }

@Composable
private fun Modifier.scrollBar(thumb: DrawScope.(minLength: Float) -> Thumb?): Modifier {
    val color = LocalAmaPalette.current.onBackground.copy(alpha = 0.5f)
    return drawWithContent {
        drawContent()
        drawBar(thumb(BAR_MIN.toPx()), color)
    }
}

/** The keys of a screen that scrolls. [toEdge] goes to the start or, with true, to the end. */
@Composable
private fun Modifier.scrollKeys(state: ScrollableState, viewport: () -> Int, takeFocus: Boolean, reading: Boolean, toEdge: suspend (Boolean) -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val line = with(LocalDensity.current) { LINE.toPx() }
    val steps = remember(state) { ScrollSteps(state, scope) }
    val holder = remember { FocusHolder() }
    if (takeFocus) LaunchedEffect(Unit) { holder.take() }
    val keys = onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
        val direction = arrowDirection(event.key)
        if (direction != null && focusManager.moveInScreen(direction, holder.isFocused, reading, state)) return@onKeyEvent true
        val step = scrollStep(event.key, line, viewport().toFloat()) ?: return@onKeyEvent false
        if (abs(step) >= SCROLL_EDGE) {
            steps.stop()
            scope.launch { toEdge(step > 0) }
            return@onKeyEvent true
        }
        // With nothing left to scroll, the key goes on: a screen can have a list inside.
        if (if (step > 0) !state.canScrollForward else !state.canScrollBackward) return@onKeyEvent false
        steps.add(step)
        true
    }
    return if (takeFocus) keys.focusHolder(holder) else keys
}

/** Scrolls by keys. A key held down adds its steps to the distance that is left, so no step is lost. */
private class ScrollSteps(private val state: ScrollableState, private val scope: CoroutineScope) {
    private var left = 0f
    private var job: Job? = null

    fun add(step: Float) {
        // The mouse wheel cancels a scroll by keys: what was left of it must not go into the next key.
        if (job?.isActive != true) left = 0f
        // A change of direction forgets what was left.
        left = if (left * step < 0f) step else left + step
        if (job?.isActive == true) return
        job = scope.launch {
            while (left != 0f) {
                withFrameNanos { }
                // A third of the way in each frame: quick at first and soft at the end.
                val move = if (abs(left) <= 2f) left else left / 3
                left -= move
                if (state.scrollBy(move) == 0f) left = 0f
            }
        }
    }

    fun stop() {
        left = 0f
        job?.cancel()
    }
}

/**
 * An arrow inside a screen that scrolls. True when the focus moved; if not, the screen scrolls. With nothing chosen yet
 * ([nothingChosen]) it goes to the first button; a [reading] screen scrolls down to the end before that.
 */
private fun FocusManager.moveInScreen(direction: FocusDirection, nothingChosen: Boolean, reading: Boolean, state: ScrollableState): Boolean {
    if (!nothingChosen) return moveFocus(direction)
    if (direction == FocusDirection.Up && state.canScrollBackward) return false
    if (reading && direction == FocusDirection.Down && state.canScrollForward) return false
    return moveFocus(FocusDirection.Next)
}
