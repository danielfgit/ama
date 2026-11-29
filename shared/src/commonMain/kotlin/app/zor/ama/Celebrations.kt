package app.zor.ama

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * The light effects of the celebrations (docs/DISENO.md, step 5). They draw over the Juego board and only run with
 * the Animations option, like the hop and the dance of the pieces (GUIA.md section 10, improvement 9). The particles
 * are fixed (a fixed seed), so every celebration looks the same and the design pictures are stable.
 */

/** Gold sparkles that burst out of the board when a challenge is solved. */
const val SPARKLE_MILLIS = 1100

/** Confetti that falls over the board when the game is finished. Never longer than 2 s (DISENO.md section 7). */
const val CONFETTI_MILLIS = 2000

private class Sparkle(val angle: Float, val distance: Float, val size: Float, val delay: Float, val spin: Float)

private class Confetto(val x: Float, val sway: Float, val speed: Float, val delay: Float, val spin: Float, val color: Color, val wide: Boolean)

private val sparkles: List<Sparkle> = Random(9).let { r ->
    List(SPARKLE_COUNT) { i ->
        Sparkle(
            angle = (i * 2 * PI / SPARKLE_COUNT).toFloat() + r.nextFloat() * 0.3f,
            distance = 0.35f + r.nextFloat() * 0.35f,
            size = 0.035f + r.nextFloat() * 0.035f,
            delay = r.nextFloat() * 0.25f,
            spin = r.nextFloat() * 180f - 90f,
        )
    }
}

private val confettiColors = listOf(AmaTokens.GoldBright, AmaTokens.GoldGlint, AmaTokens.IvoryLit, AmaTokens.GarnetLit, AmaTokens.GoldMid)

private val confetti: List<Confetto> = Random(21).let { r ->
    List(CONFETTI_COUNT) {
        Confetto(
            x = r.nextFloat() * 1.4f - 0.2f,
            sway = r.nextFloat() * 0.08f + 0.02f,
            speed = 1.1f + r.nextFloat() * 0.6f,
            delay = r.nextFloat() * 0.35f,
            spin = r.nextFloat() * 720f - 360f,
            color = confettiColors[r.nextInt(confettiColors.size)],
            wide = r.nextBoolean(),
        )
    }
}

private const val SPARKLE_COUNT = 16
private const val CONFETTI_COUNT = 48

/** A four-point star of [radius] around the origin: the shape of a sparkle. */
private fun sparklePath(radius: Float): Path = Path().apply {
    val inner = radius * 0.28f
    for (k in 0 until 8) {
        val r = if (k % 2 == 0) radius else inner
        val a = k * PI / 4 - PI / 2
        val x = (r * cos(a)).toFloat()
        val y = (r * sin(a)).toFloat()
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** The sparkles at [progress] (0 to 1): they fly out from the centre, grow, turn and fade. */
fun DrawScope.drawSparkles(progress: Float) {
    if (progress <= 0f || progress >= 1f) return
    val side = size.minDimension
    for (s in sparkles) {
        val t = ((progress - s.delay) / (1f - s.delay)).coerceIn(0f, 1f)
        if (t <= 0f) continue
        val ease = 1f - (1f - t) * (1f - t)
        val d = side * s.distance * ease
        val c = center + Offset(cos(s.angle) * d, sin(s.angle) * d)
        val alpha = if (t < 0.6f) 1f else (1f - t) / 0.4f
        val radius = side * s.size * (0.5f + 0.8f * sin(PI.toFloat() * t))
        val star = sparklePath(radius)
        rotate(s.spin * t, pivot = c) {
            translate(c.x, c.y) {
                // A warm gold glow around a pale, bright core.
                // The glow lightens what is under it (screen), so it never looks muddy on navy.
                drawPath(star, AmaTokens.GoldGlint.copy(alpha = alpha * 0.7f), blendMode = BlendMode.Screen)
                scale(0.55f, 0.55f, pivot = Offset.Zero) { drawPath(star, AmaTokens.GoldBright.copy(alpha = alpha)) }
            }
        }
    }
}

/** The confetti at [progress] (0 to 1): pieces of paper fall from above the board, swing and turn. */
fun DrawScope.drawConfetti(progress: Float) {
    if (progress <= 0f || progress >= 1f) return
    val side = size.minDimension
    val w = side * 0.035f
    for (c in confetti) {
        val t = ((progress - c.delay) / (1f - c.delay)).coerceIn(0f, 1f)
        if (t <= 0f) continue
        val y = -side * 0.25f + side * 1.4f * t * c.speed
        if (y > size.height + w) continue
        val x = size.width * c.x + side * c.sway * sin(t * 6f * PI.toFloat() + c.spin)
        val alpha = if (t < 0.8f) 1f else (1f - t) / 0.2f
        val piece = if (c.wide) Size(w, w * 0.5f) else Size(w * 0.5f, w)
        rotate(c.spin * t, pivot = Offset(x, y)) {
            drawRect(c.color.copy(alpha = alpha), topLeft = Offset(x - piece.width / 2, y - piece.height / 2), size = piece)
        }
    }
}

