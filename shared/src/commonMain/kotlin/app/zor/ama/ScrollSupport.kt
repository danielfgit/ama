package app.zor.ama

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key

/**
 * `verticalScroll` of every screen that scrolls (GUIA.md section 10, improvement 39). On Android it is the plain scroll. On
 * desktop it also draws a bar at the right edge and answers the keys: arrows, Re Pág, Av Pág, Inicio and Fin. With
 * [takeFocus] the column asks for the keyboard focus when it appears, so the keys work without a click. [reading]: a screen
 * of text with its buttons at the end, where the arrows scroll first; in the others they go to the first button.
 */
@Composable
expect fun Modifier.amaVerticalScroll(state: ScrollState = rememberScrollState(), takeFocus: Boolean = true, reading: Boolean = false): Modifier

/** The same for a [androidx.compose.foundation.lazy.LazyColumn] (the list of games, the letter). */
@Composable
expect fun Modifier.amaLazyScroll(state: LazyListState, reading: Boolean = false): Modifier

/** The same for a [androidx.compose.foundation.lazy.grid.LazyVerticalGrid] (the photos of the puzzle). */
@Composable
expect fun Modifier.amaLazyScroll(state: LazyGridState): Modifier

/** The bar of a scroll: where it starts and how long it is, in pixels. */
internal class Thumb(val top: Float, val length: Float)

/**
 * The thumb of a scroll bar inside a [viewport] of pixels. [position] goes from 0 (start) to 1 (end); [visibleShare] is
 * the part of the content that shows. Null when everything shows: no bar.
 */
internal fun thumbOf(position: Float, visibleShare: Float, viewport: Float, minLength: Float): Thumb? {
    if (visibleShare >= 1f || visibleShare <= 0f || viewport <= 0f) return null
    val length = (viewport * visibleShare).coerceIn(minOf(minLength, viewport), viewport)
    return Thumb(position.coerceIn(0f, 1f) * (viewport - length), length)
}

/** The thumb of a [ScrollState]: [value] and [max] are its `value` and `maxValue`. */
internal fun thumbOfScroll(value: Int, max: Int, viewport: Float, minLength: Float): Thumb? {
    if (max <= 0 || max == Int.MAX_VALUE) return null
    return thumbOf(value.toFloat() / max, viewport / (viewport + max), viewport, minLength)
}

/**
 * The thumb of a lazy list, which only knows the items on the screen: [shownSize] pixels for [shown] of [total] items,
 * the first one being number [first] with [hidden] pixels over the edge. The size of the rest is an estimate, but the bar
 * always shows when there is something to scroll, and it touches each end only there.
 */
internal fun thumbOfList(first: Int, hidden: Float, shown: Int, shownSize: Float, total: Int, viewport: Float, minLength: Float, atStart: Boolean, atEnd: Boolean): Thumb? {
    if ((atStart && atEnd) || shown <= 0 || shownSize <= 0f) return null
    val item = shownSize / shown
    val content = maxOf(item * total, viewport * 1.05f)
    val position = when {
        atStart -> 0f
        atEnd -> 1f
        else -> ((first * item + hidden) / (content - viewport)).coerceIn(0.01f, 0.99f)
    }
    return thumbOf(position, viewport / content, viewport, minLength)
}

/** The size of "go to the start" and "go to the end" as a scroll: far more than any content. */
internal const val SCROLL_EDGE = 1e9f

/**
 * How far a key scrolls, in pixels (positive goes down), or null when the key does nothing. A line is [line] pixels, a
 * page is 90 % of the [viewport]; Inicio and Fin go to the edge ([SCROLL_EDGE]).
 */
internal fun scrollStep(key: Key, line: Float, viewport: Float): Float? = when (key) {
    Key.DirectionDown -> line
    Key.DirectionUp -> -line
    Key.PageDown -> viewport * 0.9f
    Key.PageUp -> -viewport * 0.9f
    Key.MoveEnd -> SCROLL_EDGE
    Key.MoveHome -> -SCROLL_EDGE
    else -> null
}
