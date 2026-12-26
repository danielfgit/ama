package app.zor.ama

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The three steps of the explanation of the first game (GUIA.md section 10, improvement 8), in order. */
internal enum class TutorialStep(val text: String, val button: String) {
    RETO("Este es el modelo. No se toca.", "Siguiente"),
    JUEGO("Este es su tablero. Toque una pieza y después una casilla marcada. Las piezas no se comen: todas son del mismo equipo.", "Siguiente"),
    BOTH("Deje su tablero igual que el modelo, con los menos movimientos posibles.", "¡A jugar!"),
}

/** Where the two boards are on the screen, so the explanation can light them. The boards write it as they are placed. */
@Stable
internal class TutorialTargets {
    var reto by mutableStateOf<Rect?>(null)
    var juego by mutableStateOf<Rect?>(null)

    /** The boards that [step] lights, empty before they are placed. */
    fun of(step: TutorialStep): List<Rect> = when (step) {
        TutorialStep.RETO -> listOfNotNull(reto)
        TutorialStep.JUEGO -> listOfNotNull(juego)
        TutorialStep.BOTH -> if (reto != null && juego != null) listOf(reto!!, juego!!) else emptyList()
    }
}

/** The targets of the explanation, or null when no explanation is open (the boards then record nothing). */
internal val LocalTutorialTargets = staticCompositionLocalOf<TutorialTargets?> { null }

/** Records where this board is for the explanation, when one is open. */
@Composable
internal fun Modifier.tutorialTarget(write: TutorialTargets.(Rect) -> Unit): Modifier {
    val targets = LocalTutorialTargets.current ?: return this
    return onGloballyPositioned { targets.write(it.boundsInRoot()) }
}

/**
 * The explanation over the game screen: a dark layer with a lit hole on each board of [step], and a bubble with big
 * text and one button in the largest free space beside them. The layer takes every touch, so the board under
 * it cannot be played.
 */
@Composable
internal fun TutorialOverlay(step: TutorialStep, targets: TutorialTargets, onNext: () -> Unit) {
    val p = LocalAmaPalette.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    // The lit boards in the coordinates of the screen, and the rectangle around them for the bubble.
    val lit = targets.of(step)
    val around = lit.reduceOrNull { a, b -> Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }
    Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        // Every touch stops here: the board under the layer does not get it. This layer is a sibling under the bubble,
        // not its parent: a parent that consumes the moves of a finger would cancel a tap on the button.
        Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Color.Black.copy(alpha = 0.72f))
            val radius = CornerRadius(16.dp.toPx())
            for (board in lit) {
                val area = board.translate(-origin).inflate(8.dp.toPx())
                drawRoundRect(Color.Black, area.topLeft, area.size, radius, blendMode = BlendMode.Clear)
                drawRoundRect(AmaTokens.GoldBright, area.topLeft, area.size, radius, style = Stroke(4.dp.toPx()))
            }
        }
        BubbleBeside(around, Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .background(p.card, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    step.text,
                    color = p.onCard,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    // 24 sp, smaller only when the bubble would cover the lit board (a long step with the font at 2.0).
                    autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 24.sp),
                    // Relative, so the lines get closer when the text shrinks.
                    lineHeight = 1.25.em,
                    // TalkBack reads each new step by itself. The button keeps its height: the text takes what is left.
                    modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
                )
                // The keyboard starts here: Enter goes to the next step, and Tab has nowhere else to go.
                val focus = remember { FocusRequester() }
                LaunchedEffect(step) { runCatching { focus.requestFocus() } }
                AmaButton(step.button, onNext, p.hint, p.onHint, Modifier.fillMaxWidth().focusRequester(focus))
            }
        }
    }
}

/**
 * Places the one child in the largest free space around [hole] (below, above, right or left), centred in it. Without a
 * hole, in the centre. [hole] is in the coordinates of the screen.
 */
@Composable
private fun BubbleBeside(hole: Rect?, modifier: Modifier, content: @Composable () -> Unit) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Layout(content, modifier.onGloballyPositioned { origin = it.positionInRoot() }) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val gap = 16.dp.toPx()
        // The hole in the coordinates of this layout (the padding moves it).
        val r = hole?.translate(-origin)
        val spaces = if (r == null) listOf(Rect(0f, 0f, w.toFloat(), h.toFloat())) else listOf(
            Rect(0f, r.bottom + gap, w.toFloat(), h.toFloat()),
            Rect(0f, 0f, w.toFloat(), r.top - gap),
            Rect(r.right + gap, 0f, w.toFloat(), h.toFloat()),
            Rect(0f, 0f, r.left - gap, h.toFloat()),
        )
        // The space where the bubble is least squeezed: the one with the largest smaller side.
        val space = spaces.maxBy { minOf(it.width, it.height * 1.5f) }
        // The bubble fits in the space, so it does not cover the lit board; the text shrinks if it must. A space that is
        // too short (under a third of the screen) lets the bubble grow over the board rather than cut the text.
        val tall = space.height.coerceAtLeast(h / 3f).coerceAtMost(h.toFloat())
        val box = Constraints(maxWidth = space.width.coerceAtLeast(1f).roundToInt(), maxHeight = tall.roundToInt())
        val placeable = measurables.first().measure(box)
        layout(w, h) {
            val x = space.left + (space.width - placeable.width) / 2
            val y = (space.top + (space.height - placeable.height) / 2).coerceIn(0f, (h - placeable.height).coerceAtLeast(0).toFloat())
            placeable.place(x.roundToInt(), y.roundToInt())
        }
    }
}
