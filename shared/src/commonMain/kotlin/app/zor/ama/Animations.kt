package app.zor.ama

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.zor.ama.core.Board
import app.zor.ama.core.Square
import kotlin.math.PI
import kotlin.math.sin

/*
 * The animations of GUIA.md section 10, improvement 9. Every one takes `enabled` (the Animations option): with it off
 * the screen changes at once and nothing moves. One place to tune the times.
 */

/** A piece slides to its square. */
const val SLIDE_MILLIS = 180

/** The piece of a hint or of a redo slides slowly, so the player sees where it goes (defect D2 of FASE-8b.md). */
const val SLIDE_ASSISTED_MILLIS = 650

/** A board, or the menu, appears. */
const val APPEAR_MILLIS = 450

/** A solved challenge makes the Juego board pop, and the finished game makes it pop more. */
const val CELEBRATE_MILLIS = 600
const val POP_SOLVED = 0.08f
const val POP_FINISHED = 0.12f

/**
 * What the pieces of the Juego board do when the challenge is solved or the game is finished (defect D3 of FASE-8b.md):
 * with [SOLVED] they hop once, with [FINISHED] they turn over one after another, as if they danced.
 */
enum class Celebration { NONE, SOLVED, FINISHED }

const val HOP_MILLIS = 700
const val DANCE_MILLIS = 1600

/** How high a piece hops, as a share of its square. */
const val HOP_HEIGHT = 0.3f

/** Where a piece slides: from a square to another (GUIA.md section 10, improvement 9). */
data class Slide(val from: Square, val to: Square)

/**
 * The move that takes [before] to [after] if it is exactly one piece that goes to an empty square, else null. Then
 * the piece can slide. A bigger change (a new challenge) has no slide: the board appears.
 */
fun singleMove(before: Board, after: Board): Slide? {
    var from: Square? = null
    var to: Square? = null
    if (before.shape !== after.shape) return null
    for (square in before.shape.squares) {
        val a = before.pieceAt(square)
        val b = after.pieceAt(square)
        if (a == b) continue
        when {
            a != null && b == null -> if (from == null) from = square else return null
            a == null && b != null -> if (to == null) to = square else return null
            else -> return null
        }
    }
    if (from == null || to == null || before.pieceAt(from) != after.pieceAt(to)) return null
    return Slide(from, to)
}

/** Time of one beat of [pulse]: it grows and comes back. */
const val PULSE_MILLIS = 700

/**
 * A button that beats while [active], to show where to tap (GUIA.md section 10, improvement 8). Only with [enabled]
 * (Animaciones); without it nothing moves.
 */
@Composable
fun Modifier.pulse(active: Boolean, enabled: Boolean): Modifier {
    if (!active || !enabled) return this
    val beat by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse),
        label = "pulse",
    )
    return graphicsLayer { scaleX = beat; scaleY = beat }
}

/** Fades and grows the content in from 0 when [key] changes (and at the start). Nothing moves when not [enabled]. */
@Composable
fun Modifier.appear(key: Any?, enabled: Boolean): Modifier {
    val progress = remember(key, enabled) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(key, enabled) {
        if (enabled) progress.animateTo(1f, tween(APPEAR_MILLIS, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        scaleX = 0.92f + 0.08f * p
        scaleY = 0.92f + 0.08f * p
    }
}

/**
 * Pops the content once, up to [strength] bigger and back, when [trigger] becomes true. It does not pop for a state
 * that was already true when it appeared (turning the phone).
 */
@Composable
fun Modifier.pop(trigger: Boolean, strength: Float, enabled: Boolean): Modifier {
    val progress = remember { Animatable(0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(trigger, enabled) {
        val skip = first[0]
        first[0] = false
        if (trigger && enabled && !skip) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(CELEBRATE_MILLIS))
        }
    }
    return graphicsLayer {
        val scale = 1f + strength * sin(PI.toFloat() * progress.value)
        scaleX = scale
        scaleY = scale
    }
}
