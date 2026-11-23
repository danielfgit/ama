package app.zor.ama

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.zor.ama.core.Medal
import app.zor.ama.core.MedalGroup
import app.zor.ama.core.MedalTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The drawing of a medal (GUIA.md section 10, improvement 11): the shape of its group, an emblem of its kind and the
 * colours of its metal. Drawn in code like the stars, because a character can turn into an emoji on Android.
 */

/** The colours of a metal: [light], [base] and [dark] for the body, [ink] for the emblem. */
internal data class MedalColors(val light: Color, val base: Color, val dark: Color, val ink: Color)

internal fun medalColors(tier: MedalTier): MedalColors = when (tier) {
    MedalTier.BRONZE -> MedalColors(Color(0xFFF2B784), Color(0xFFC07A3E), Color(0xFF7A4520), Color(0xFF4E2A10))
    MedalTier.SILVER -> MedalColors(Color(0xFFFFFFFF), Color(0xFFC3CAD3), Color(0xFF6E7883), Color(0xFF39414B))
    MedalTier.GOLD -> MedalColors(Color(0xFFFFF0A0), Color(0xFFF2B627), Color(0xFF9A6A00), Color(0xFF5E3F00))
    MedalTier.PLATINUM -> MedalColors(Color(0xFFFFFFFF), Color(0xFFE2DDF6), Color(0xFF7E78AE), Color(0xFF332E5E))
    MedalTier.DIAMOND -> MedalColors(Color(0xFFEFFDFF), Color(0xFF7EDCF5), Color(0xFF1C7FA6), Color(0xFF083D57))
    // Not a metal: the red enamel of the badge.
    MedalTier.BADGE -> MedalColors(Color(0xFFFF8A80), Color(0xFFD32F2F), Color(0xFF7F1414), Color(0xFF5A0E0E))
}

/** The grey of a medal that is not earned yet. */
private val LockedColors = MedalColors(Color(0xFFE4E6EB), Color(0xFFA9AEB8), Color(0xFF6E7380), Color(0xFF50555F))

/** The kinds of emblem. Each medal has one; the medals of one series share it and differ by metal. */
internal enum class MedalEmblem { NO_HINT, TARGET, CROWN, BOARD, STAR, THREE_STARS, CALENDAR, FLAME }

internal val Medal.emblem: MedalEmblem
    get() = when (this) {
        Medal.NO_HINTS -> MedalEmblem.NO_HINT
        Medal.ALMOST_PERFECT -> MedalEmblem.TARGET
        Medal.PERFECT -> MedalEmblem.CROWN
        Medal.GAMES_1, Medal.GAMES_10, Medal.GAMES_50 -> MedalEmblem.BOARD
        Medal.GOLD_1, Medal.GOLD_10, Medal.GOLD_50, Medal.GOLD_100 -> MedalEmblem.STAR
        Medal.STARS_50, Medal.STARS_100, Medal.STARS_250 -> MedalEmblem.THREE_STARS
        Medal.DAILY_DONE -> MedalEmblem.CALENDAR
        Medal.DAILY_STREAK_3, Medal.DAILY_STREAK_7 -> MedalEmblem.FLAME
    }

/** "Medalla de platino", "Insignia" or "Medalla de bronce, sin ganar", for the screen reader. */
internal fun medalIconDescription(tier: MedalTier?, earned: Boolean): String =
    when (tier) {
        MedalTier.BADGE -> "Insignia"
        null -> "Medalla según el nivel"
        else -> "Medalla de ${tier.title.lowercase()}"
    } + if (earned) "" else ", sin ganar"

/** The medal [medal] in a square of [size]: in colour if [earned], in grey and dim if not. */
@Composable
internal fun MedalIcon(medal: Medal, tier: MedalTier?, earned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val description = medalIconDescription(tier, earned)
    Canvas(
        modifier = modifier
            .size(size)
            .alpha(if (earned) 1f else 0.6f)
            .semantics { contentDescription = description },
    ) {
        drawMedal(medal, tier ?: MedalTier.BRONZE, earned)
    }
}

internal fun DrawScope.drawMedal(medal: Medal, tier: MedalTier, earned: Boolean) {
    val c = if (earned) medalColors(tier) else LockedColors
    val s = size.minDimension
    // The centre and the size of the square where the emblem goes, by shape.
    val (center, emblemSize) = when {
        tier == MedalTier.BADGE -> drawRosette(c, earned).let { Offset(s * 0.5f, s * 0.40f) to s * 0.30f }
        else -> when (medal.group) {
            MedalGroup.GAME -> drawRibbonDisc(c, earned).let { Offset(s * 0.5f, s * 0.63f) to s * 0.40f }
            MedalGroup.TOTAL -> drawShield(c).let { Offset(s * 0.5f, s * 0.44f) to s * 0.42f }
            MedalGroup.DAILY -> drawSun(c).let { Offset(s * 0.5f, s * 0.5f) to s * 0.38f }
        }
    }
    // The badge has a cream centre, so its emblem uses white paper instead of the light red.
    val emblemColors = if (tier == MedalTier.BADGE && earned) c.copy(light = Color(0xFFFFFDF5)) else c
    drawEmblem(medal.emblem, emblemColors, center, emblemSize)
    if (earned) {
        when (tier) {
            MedalTier.PLATINUM -> drawSparkle(Offset(s * 0.84f, s * 0.20f), s * 0.11f, c)
            MedalTier.DIAMOND -> {
                drawSparkle(Offset(s * 0.86f, s * 0.18f), s * 0.12f, c)
                drawSparkle(Offset(s * 0.12f, s * 0.30f), s * 0.08f, c)
                drawSparkle(Offset(s * 0.86f, s * 0.80f), s * 0.07f, c)
            }
            else -> Unit
        }
    }
}

/**
 * The badge (GUIA.md section 10, improvement 11): a red rosette with a gold rim, a cream centre and two blue ribbon
 * tails with a notch at the end.
 */
private fun DrawScope.drawRosette(c: MedalColors, earned: Boolean) {
    val s = size.minDimension
    val center = Offset(s * 0.5f, s * 0.40f)
    val tail = if (earned) Color(0xFF1E4FB5) else Color(0xFF8E929C)
    val rim = if (earned) Color(0xFFF2B627) else c.light
    val edge = Stroke(width = s * 0.025f, join = StrokeJoin.Round)
    for (side in listOf(-1f, 1f)) {
        val band = Path().apply {
            moveTo(center.x + side * s * 0.04f, center.y)
            lineTo(center.x + side * s * 0.20f, center.y)
            lineTo(center.x + side * s * 0.34f, s * 0.97f)
            lineTo(center.x + side * s * 0.24f, s * 0.88f)
            lineTo(center.x + side * s * 0.14f, s * 0.97f)
            close()
        }
        drawPath(band, tail)
        drawPath(band, c.ink.copy(alpha = 0.5f), style = edge)
    }
    // The pleats of the rosette: a ring of small circles.
    val pleats = 16
    for (i in 0 until pleats) {
        val angle = i * 2 * PI / pleats
        val at = Offset(center.x + (s * 0.30f * cos(angle)).toFloat(), center.y + (s * 0.30f * sin(angle)).toFloat())
        drawCircle(c.base, s * 0.085f, at)
        drawCircle(c.dark, s * 0.085f, at, style = Stroke(width = s * 0.02f))
    }
    drawCircle(metalBrush(c, center, s * 0.30f), s * 0.30f, center)
    drawCircle(rim, s * 0.235f, center)
    drawCircle(c.dark, s * 0.235f, center, style = Stroke(width = s * 0.02f))
    drawCircle(if (earned) Color(0xFFFFF3CF) else c.light, s * 0.20f, center)
}

/** "Por partida": a round medal that hangs from a ribbon of two colours. */
private fun DrawScope.drawRibbonDisc(c: MedalColors, earned: Boolean) {
    val s = size.minDimension
    val left = if (earned) Color(0xFFC62828) else Color(0xFF8E929C)
    val right = if (earned) Color(0xFF1E4FB5) else Color(0xFF6E7380)
    val leftBand = Path().apply {
        moveTo(s * 0.16f, s * 0.02f); lineTo(s * 0.40f, s * 0.02f); lineTo(s * 0.60f, s * 0.40f); lineTo(s * 0.40f, s * 0.46f); close()
    }
    val rightBand = Path().apply {
        moveTo(s * 0.84f, s * 0.02f); lineTo(s * 0.60f, s * 0.02f); lineTo(s * 0.40f, s * 0.40f); lineTo(s * 0.60f, s * 0.46f); close()
    }
    drawPath(leftBand, left)
    drawPath(rightBand, right)
    val thin = Stroke(width = s * 0.025f, join = StrokeJoin.Round)
    drawPath(leftBand, c.ink.copy(alpha = 0.5f), style = thin)
    drawPath(rightBand, c.ink.copy(alpha = 0.5f), style = thin)
    drawMetalDisc(c, Offset(s * 0.5f, s * 0.63f), s * 0.34f)
}

/** A disc of metal with a lit side, a rim and a thin inner ring. */
private fun DrawScope.drawMetalDisc(c: MedalColors, center: Offset, radius: Float) {
    val s = size.minDimension
    drawCircle(metalBrush(c, center, radius), radius, center)
    drawCircle(c.dark, radius, center, style = Stroke(width = s * 0.04f))
    drawCircle(c.dark.copy(alpha = 0.6f), radius * 0.80f, center, style = Stroke(width = s * 0.015f))
}

private fun metalBrush(c: MedalColors, center: Offset, radius: Float) = Brush.radialGradient(
    0f to c.light, 0.45f to c.base, 1f to c.dark,
    center = Offset(center.x - radius * 0.35f, center.y - radius * 0.40f),
    radius = radius * 1.6f,
)

/** "Acumuladas": a shield with a rim. */
private fun DrawScope.drawShield(c: MedalColors) {
    val s = size.minDimension
    fun shield(inset: Float) = Path().apply {
        val l = s * 0.12f + inset
        val r = s * 0.88f - inset
        val top = s * 0.05f + inset
        moveTo(l, top + s * 0.06f)
        quadraticTo(s * 0.5f, top - s * 0.04f, r, top + s * 0.06f)
        lineTo(r, s * 0.48f)
        cubicTo(r, s * 0.72f, s * 0.66f, s * 0.86f, s * 0.5f, s * 0.96f - inset * 1.4f)
        cubicTo(s * 0.34f, s * 0.86f, l, s * 0.72f, l, s * 0.48f)
        close()
    }
    val outer = shield(0f)
    drawPath(outer, metalBrush(c, Offset(s * 0.5f, s * 0.45f), s * 0.42f))
    drawPath(outer, c.dark, style = Stroke(width = s * 0.04f, join = StrokeJoin.Round))
    drawPath(shield(s * 0.07f), c.dark.copy(alpha = 0.6f), style = Stroke(width = s * 0.015f, join = StrokeJoin.Round))
}

/** "Reto del día": a sun with twelve rays around a disc. */
private fun DrawScope.drawSun(c: MedalColors) {
    val s = size.minDimension
    val center = Offset(s * 0.5f, s * 0.5f)
    val rays = Path().apply {
        val points = 24
        for (i in 0 until points) {
            val radius = if (i % 2 == 0) s * 0.49f else s * 0.37f
            val angle = -PI / 2 + i * 2 * PI / points
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(rays, c.base)
    drawPath(rays, c.dark, style = Stroke(width = s * 0.03f, join = StrokeJoin.Round))
    drawMetalDisc(c, center, s * 0.33f)
}

/** A star of four points that shines, for platinum and diamond. */
private fun DrawScope.drawSparkle(at: Offset, radius: Float, c: MedalColors) {
    val path = Path().apply {
        moveTo(at.x, at.y - radius)
        quadraticTo(at.x, at.y, at.x + radius, at.y)
        quadraticTo(at.x, at.y, at.x, at.y + radius)
        quadraticTo(at.x, at.y, at.x - radius, at.y)
        quadraticTo(at.x, at.y, at.x, at.y - radius)
        close()
    }
    drawPath(path, Color.White)
    drawPath(path, c.dark, style = Stroke(width = size.minDimension * 0.015f, join = StrokeJoin.Round))
}

/** The emblem [emblem] in the square of side [e] around [center], in the ink of the metal. */
private fun DrawScope.drawEmblem(emblem: MedalEmblem, c: MedalColors, center: Offset, e: Float) {
    val cx = center.x
    val cy = center.y
    val ink = c.ink
    val line = Stroke(width = e * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (emblem) {
        MedalEmblem.NO_HINT -> {
            // A light bulb with a line across it.
            drawCircle(ink, e * 0.27f, Offset(cx, cy - e * 0.10f))
            drawRoundRect(ink, Offset(cx - e * 0.13f, cy + e * 0.14f), Size(e * 0.26f, e * 0.22f), CornerRadius(e * 0.05f))
            drawLine(c.light, Offset(cx - e * 0.12f, cy + e * 0.25f), Offset(cx + e * 0.12f, cy + e * 0.25f), e * 0.04f)
            val a = Offset(cx - e * 0.42f, cy + e * 0.40f)
            val b = Offset(cx + e * 0.42f, cy - e * 0.42f)
            drawLine(c.light, a, b, e * 0.22f, StrokeCap.Round)
            drawLine(ink, a, b, e * 0.11f, StrokeCap.Round)
        }
        MedalEmblem.TARGET -> {
            // A target with the dart near the centre, but not in it.
            drawCircle(ink, e * 0.40f, center, style = Stroke(width = e * 0.08f))
            drawCircle(ink, e * 0.24f, center, style = Stroke(width = e * 0.08f))
            drawCircle(ink, e * 0.09f, center)
            val tip = Offset(cx + e * 0.13f, cy - e * 0.11f)
            val tail = Offset(cx + e * 0.48f, cy - e * 0.46f)
            drawLine(c.light, tip, tail, e * 0.15f, StrokeCap.Round)
            drawLine(ink, tip, tail, e * 0.07f, StrokeCap.Round)
            val fletch = Path().apply {
                moveTo(tail.x, tail.y); lineTo(tail.x - e * 0.20f, tail.y - e * 0.02f); lineTo(tail.x - e * 0.08f, tail.y + e * 0.10f); close()
                moveTo(tail.x, tail.y); lineTo(tail.x + e * 0.02f, tail.y + e * 0.20f); lineTo(tail.x - e * 0.10f, tail.y + e * 0.08f); close()
            }
            drawPath(fletch, ink)
        }
        MedalEmblem.CROWN -> {
            val crown = Path().apply {
                moveTo(cx - e * 0.42f, cy + e * 0.26f)
                lineTo(cx - e * 0.46f, cy - e * 0.22f)
                lineTo(cx - e * 0.20f, cy + e * 0.02f)
                lineTo(cx, cy - e * 0.38f)
                lineTo(cx + e * 0.20f, cy + e * 0.02f)
                lineTo(cx + e * 0.46f, cy - e * 0.22f)
                lineTo(cx + e * 0.42f, cy + e * 0.26f)
                close()
            }
            drawPath(crown, ink)
            drawRoundRect(ink, Offset(cx - e * 0.42f, cy + e * 0.30f), Size(e * 0.84f, e * 0.12f), CornerRadius(e * 0.04f))
            for (x in listOf(-0.46f, 0f, 0.46f)) {
                val y = if (x == 0f) -0.38f else -0.22f
                drawCircle(c.light, e * 0.07f, Offset(cx + e * x, cy + e * y))
                drawCircle(ink, e * 0.07f, Offset(cx + e * x, cy + e * y), style = Stroke(width = e * 0.04f))
            }
            drawCircle(c.light, e * 0.06f, Offset(cx, cy + e * 0.14f))
        }
        MedalEmblem.BOARD -> {
            // The 3x3 board of the game, like a chess board.
            val side = e * 0.84f
            val cell = side / 3
            val left = cx - side / 2
            val top = cy - side / 2
            for (row in 0 until 3) for (col in 0 until 3) {
                if ((row + col) % 2 == 0) drawRect(ink, Offset(left + col * cell, top + row * cell), Size(cell, cell))
            }
            drawRect(ink, Offset(left, top), Size(side, side), style = Stroke(width = e * 0.06f))
        }
        MedalEmblem.STAR -> drawStarAt(ink, c.light, Offset(cx, cy), e * 1.0f)
        MedalEmblem.THREE_STARS -> {
            drawStarAt(ink, c.light, Offset(cx - e * 0.30f, cy + e * 0.18f), e * 0.50f)
            drawStarAt(ink, c.light, Offset(cx + e * 0.30f, cy + e * 0.18f), e * 0.50f)
            drawStarAt(ink, c.light, Offset(cx, cy - e * 0.16f), e * 0.62f)
        }
        MedalEmblem.CALENDAR -> {
            // A page of a calendar with a tick.
            val left = cx - e * 0.40f
            val top = cy - e * 0.32f
            val w = e * 0.80f
            val h = e * 0.74f
            drawRoundRect(c.light, Offset(left, top), Size(w, h), CornerRadius(e * 0.08f))
            drawRoundRect(ink, Offset(left, top), Size(w, e * 0.20f), CornerRadius(e * 0.08f))
            drawRect(ink, Offset(left, top + e * 0.10f), Size(w, e * 0.10f))
            drawRoundRect(ink, Offset(left, top), Size(w, h), CornerRadius(e * 0.08f), style = Stroke(width = e * 0.07f))
            for (x in listOf(-0.20f, 0.20f)) {
                drawLine(ink, Offset(cx + e * x, top - e * 0.10f), Offset(cx + e * x, top + e * 0.06f), e * 0.08f, StrokeCap.Round)
            }
            val tick = Path().apply {
                moveTo(cx - e * 0.20f, cy + e * 0.14f)
                lineTo(cx - e * 0.04f, cy + e * 0.28f)
                lineTo(cx + e * 0.22f, cy - e * 0.02f)
            }
            drawPath(tick, ink, style = line)
        }
        MedalEmblem.FLAME -> {
            val flame = Path().apply {
                moveTo(cx, cy + e * 0.46f)
                cubicTo(cx - e * 0.40f, cy + e * 0.46f, cx - e * 0.44f, cy + e * 0.02f, cx - e * 0.20f, cy - e * 0.16f)
                cubicTo(cx - e * 0.16f, cy - e * 0.02f, cx - e * 0.08f, cy + e * 0.02f, cx - e * 0.04f, cy - e * 0.06f)
                cubicTo(cx - e * 0.08f, cy - e * 0.24f, cx + e * 0.02f, cy - e * 0.40f, cx + e * 0.10f, cy - e * 0.48f)
                cubicTo(cx + e * 0.14f, cy - e * 0.26f, cx + e * 0.42f, cy - e * 0.10f, cx + e * 0.38f, cy + e * 0.16f)
                cubicTo(cx + e * 0.36f, cy + e * 0.36f, cx + e * 0.20f, cy + e * 0.46f, cx, cy + e * 0.46f)
                close()
            }
            drawPath(flame, ink)
            val core = Path().apply {
                moveTo(cx, cy + e * 0.38f)
                cubicTo(cx - e * 0.18f, cy + e * 0.38f, cx - e * 0.18f, cy + e * 0.14f, cx + e * 0.02f, cy - e * 0.04f)
                cubicTo(cx + e * 0.18f, cy + e * 0.16f, cx + e * 0.18f, cy + e * 0.38f, cx, cy + e * 0.38f)
                close()
            }
            drawPath(core, c.light)
        }
    }
}

/** A star of side [side] around [center], filled with [ink] and with an edge of [edge] to stand out of the metal. */
private fun DrawScope.drawStarAt(ink: Color, edge: Color, center: Offset, side: Float) {
    translate(center.x - side / 2, center.y - side / 2) {
        val path = starPath(side)
        drawPath(path, edge, style = Stroke(width = side * 0.10f, join = StrokeJoin.Round))
        drawPath(path, ink)
    }
}
