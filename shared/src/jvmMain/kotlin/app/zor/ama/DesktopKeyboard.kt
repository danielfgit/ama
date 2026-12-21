package app.zor.ama

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The direction an arrow key moves the focus, or null for any other key (GUIA.md section 10, improvement 39). */
internal fun arrowDirection(key: Key): FocusDirection? = when (key) {
    Key.DirectionUp -> FocusDirection.Up
    Key.DirectionDown -> FocusDirection.Down
    Key.DirectionLeft -> FocusDirection.Left
    Key.DirectionRight -> FocusDirection.Right
    else -> null
}

/**
 * Desktop keyboard (GUIA.md section 10, improvement 39): the arrows move the focus between buttons and squares, and
 * Enter or Space press the focused one (the `clickable` of each button does that). It also holds the focus when nothing
 * else does, so the keys always have a place to go. A screen that scrolls takes the up and down arrows first, to move
 * the focus and, when there is nowhere to go, to scroll.
 */
@Composable
fun DesktopKeyboard(content: @Composable () -> Unit) {
    val focusManager = LocalFocusManager.current
    val holder = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { holder.requestFocus() } }
    Box(
        Modifier
            .fillMaxSize()
            .onKeyEvent { event ->
                val direction = if (event.type == KeyEventType.KeyDown) arrowDirection(event.key) else null
                direction != null && focusManager.moveFocusOrNext(direction)
            }
            .focusRequester(holder)
            .focusable(),
    ) { content() }
}

/**
 * The focus ring of desktop: a gold line with a white one around it, so it shows on light and dark squares. Android keeps
 * its own look; this is only provided by the desktop window.
 */
object FocusRingIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = RingNode(interactionSource)

    override fun hashCode(): Int = -17

    override fun equals(other: Any?): Boolean = other === this

    private class RingNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private var focused = false

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect {
                    when (it) {
                        is FocusInteraction.Focus -> focused = true
                        is FocusInteraction.Unfocus -> focused = false
                        else -> return@collect
                    }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (!focused) return
            val radius = CornerRadius(minOf(12.dp.toPx(), size.height / 2))
            val outer = 5.dp.toPx()
            val inner = 3.dp.toPx()
            drawRoundRect(Color.White, Offset(outer / 2, outer / 2), Size(size.width - outer, size.height - outer), radius, Stroke(outer))
            drawRoundRect(AmaTokens.GoldMid, Offset(inner / 2 + 1.dp.toPx(), inner / 2 + 1.dp.toPx()), Size(size.width - inner - 2.dp.toPx(), size.height - inner - 2.dp.toPx()), radius, Stroke(inner))
        }
    }
}

/**
 * Moves the focus in [direction]. From a container that holds the focus (nothing chosen yet) the directional search finds
 * nothing, so then Down and Right go to the next element and Up and Left to the previous one.
 */
internal fun FocusManager.moveFocusOrNext(direction: FocusDirection): Boolean {
    if (moveFocus(direction)) return true
    return when (direction) {
        FocusDirection.Down, FocusDirection.Right -> moveFocus(FocusDirection.Next)
        FocusDirection.Up, FocusDirection.Left -> moveFocus(FocusDirection.Previous)
        else -> false
    }
}
