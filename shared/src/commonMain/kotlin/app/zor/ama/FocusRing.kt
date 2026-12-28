package app.zor.ama

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * True while the player uses the keyboard: then the focused button or square shows a ring (GUIA.md section 10,
 * improvement 39). Only the desktop window gives a value. Null on Android, which keeps its own look.
 */
val LocalFocusRing = staticCompositionLocalOf<State<Boolean>?> { null }

/** On desktop, the up and down arrows leave a text field of one line: the field keeps them for its cursor, and does nothing. */
@Composable
internal fun Modifier.arrowsLeaveField(): Modifier {
    if (LocalFocusRing.current == null) return this
    val focusManager = LocalFocusManager.current
    return onPreviewKeyEvent { event ->
        val direction = when (event.key) {
            Key.DirectionUp -> FocusDirection.Up
            Key.DirectionDown -> FocusDirection.Down
            else -> null
        }
        direction != null && event.type == KeyEventType.KeyDown && focusManager.moveFocus(direction)
    }
}

/** The ring of a Material button: it ignores [androidx.compose.foundation.LocalIndication], so it needs its own. */
@Composable
internal fun Modifier.amaFocusRing(source: InteractionSource): Modifier {
    val keyboard = LocalFocusRing.current ?: return this
    return indication(source, FocusRingIndication(keyboard, pill = true))
}

/**
 * The focus ring of desktop: a gold line between two dark ones, so it shows on light, dark and gold surfaces. It shows only
 * while [keyboard] is true. [pill]: a button with round ends, which also has the Material effects; the rest get a light
 * shade when the mouse is over them or presses them.
 */
internal data class FocusRingIndication(private val keyboard: State<Boolean>, private val pill: Boolean) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = RingNode(interactionSource, keyboard, pill)

    private class RingNode(private val source: InteractionSource, private val keyboard: State<Boolean>, private val pill: Boolean) :
        Modifier.Node(), DrawModifierNode {
        private var focused = false
        private var hovered = false
        private var pressed = false

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect {
                    when (it) {
                        is FocusInteraction.Focus -> focused = true
                        is FocusInteraction.Unfocus -> focused = false
                        is HoverInteraction.Enter -> hovered = true
                        is HoverInteraction.Exit -> hovered = false
                        is PressInteraction.Press -> pressed = true
                        is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
                    }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (!pill && (hovered || pressed)) drawRect(Color.Black.copy(alpha = if (pressed) 0.12f else 0.06f))
            if (!focused || !keyboard.value) return
            val wide = 7.dp.toPx()
            val gold = 4.dp.toPx()
            val inset = Offset(wide / 2, wide / 2)
            val area = Size(size.width - wide, size.height - wide)
            // A small one is the round button "Empezar otra vez".
            val radius = CornerRadius(if (pill || size.maxDimension <= 56.dp.toPx()) area.minDimension / 2 else minOf(10.dp.toPx(), area.minDimension / 2))
            drawRoundRect(RingEdge, inset, area, radius, Stroke(wide))
            drawRoundRect(AmaTokens.GoldBright, inset, area, radius, Stroke(gold))
        }
    }
}

private val RingEdge = Color(0xFF10142B)
