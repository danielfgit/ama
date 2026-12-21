package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
actual fun Modifier.amaVerticalScroll(state: ScrollState, takeFocus: Boolean): Modifier {
    val color = LocalAmaPalette.current.onBackground.copy(alpha = 0.5f)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val line = with(LocalDensity.current) { LINE.toPx() }
    val min = with(LocalDensity.current) { BAR_MIN.toPx() }
    var viewport by remember { mutableFloatStateOf(0f) }
    val focus = remember { FocusRequester() }
    if (takeFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    return this
        .onSizeChanged { viewport = it.height.toFloat() }
        .drawWithContent {
            drawContent()
            drawBar(thumbOfScroll(state.value, state.maxValue, size.height, min), color)
        }
        .verticalScroll(state)
        .onKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && focusManager.moveFocusByArrow(event.key, state.canScrollForward, state.canScrollBackward)) return@onKeyEvent true
            val step = if (event.type == KeyEventType.KeyDown) scrollStep(event.key, line, viewport) else null
            if (step != null) scope.launch { if (kotlin.math.abs(step) >= SCROLL_EDGE) state.scrollBy(step) else state.animateScrollBy(step) }
            step != null
        }
        .focusRequester(focus)
        .focusable()
}

/** Desktop: the bar and the keys of a list (GUIA.md section 10, improvement 39). */
@Composable
actual fun Modifier.amaLazyScroll(state: LazyListState, takeFocus: Boolean): Modifier {
    val color = LocalAmaPalette.current.onBackground.copy(alpha = 0.5f)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val line = with(LocalDensity.current) { LINE.toPx() }
    val min = with(LocalDensity.current) { BAR_MIN.toPx() }
    var viewport by remember { mutableFloatStateOf(0f) }
    val focus = remember { FocusRequester() }
    if (takeFocus) LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    return this
        .onSizeChanged { viewport = it.height.toFloat() }
        .drawWithContent {
            drawContent()
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val shown = info.visibleItemsInfo
            if (total > 0 && shown.isNotEmpty()) {
                val first = shown.first()
                val partial = if (first.size > 0) -first.offset.toFloat() / first.size else 0f
                val rest = (total - shown.size).coerceAtLeast(1)
                drawBar(thumbOf((first.index + partial) / rest, shown.size.toFloat() / total, size.height, min), color)
            }
        }
        .onKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && focusManager.moveFocusByArrow(event.key, state.canScrollForward, state.canScrollBackward)) return@onKeyEvent true
            val step = if (event.type == KeyEventType.KeyDown) scrollStep(event.key, line, viewport) else null
            if (step != null) scope.launch {
                when {
                    step >= SCROLL_EDGE -> state.scrollToItem((state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                    step <= -SCROLL_EDGE -> state.scrollToItem(0)
                    else -> state.animateScrollBy(step)
                }
            }
            step != null
        }
        .focusRequester(focus)
        .focusable()
}

/**
 * The up and down arrows move the focus to the button above or below. When there is none, the screen scrolls; only a
 * screen with nothing more to scroll that way passes the focus to the next or the previous element.
 */
private fun FocusManager.moveFocusByArrow(key: Key, canScrollForward: Boolean, canScrollBackward: Boolean): Boolean = when (key) {
    Key.DirectionDown -> moveFocus(FocusDirection.Down) || (!canScrollForward && moveFocus(FocusDirection.Next))
    Key.DirectionUp -> moveFocus(FocusDirection.Up) || (!canScrollBackward && moveFocus(FocusDirection.Previous))
    else -> false
}
