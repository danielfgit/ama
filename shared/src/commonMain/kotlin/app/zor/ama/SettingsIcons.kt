package app.zor.ama

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPathNodes

/**
 * Icons of the tabs and the rows of the settings (GUIA.md section 10, improvement 25), drawn in code in one colour like
 * those of ButtonIcons.kt. The numbers are fractions of the side of the square.
 */
internal fun DrawScope.drawTabIcon(tab: SettingsTab, ink: Color) {
    when (tab) {
        SettingsTab.GAME -> board(ink)
        SettingsTab.HELP -> bulb(ink)
        SettingsTab.LOOK -> eye(ink)
    }
}

internal fun DrawScope.drawRowIcon(row: SettingsRow, ink: Color) {
    when (row) {
        SettingsRow.BOARD -> board(ink)
        SettingsRow.PIECES -> pawns(ink)
        SettingsRow.HOLES -> hole(ink)
        SettingsRow.DIFFICULTY -> drawLevelIcon(ink, bars = 4, total = 4)
        SettingsRow.CUSTOM -> sliders(ink)
        SettingsRow.CHALLENGES -> list(ink)
        SettingsRow.TIME -> clock(ink)
        SettingsRow.PACE -> hourglass(ink)
        SettingsRow.PAWNS -> pawn(ink)
        SettingsRow.BLIND -> closedEye(ink)
        SettingsRow.SOFT_HINT -> target(ink)
        SettingsRow.EXPLANATION -> speechBubble(ink)
        SettingsRow.NAME -> person(ink)
        SettingsRow.MARK_PLACED -> tickedSquare(ink)
        SettingsRow.MINIMUM -> flag(ink)
        SettingsRow.MOVES_LEFT -> footsteps(ink)
        SettingsRow.SOUND -> speaker(ink)
        SettingsRow.ANIMATIONS -> motion(ink)
        SettingsRow.VIBRATION -> vibratingPhone(ink)
        SettingsRow.LIGHT_MODE -> sun(ink)
        SettingsRow.HIGH_CONTRAST -> halfCircle(ink)
    }
}

private val DrawScope.s: Float get() = size.minDimension

private fun DrawScope.at(x: Float, y: Float) = Offset(s * x, s * y)

private fun DrawScope.pen(width: Float = 0.09f) = Stroke(width = s * width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.line(ink: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float = 0.09f) =
    drawLine(ink, at(x1, y1), at(x2, y2), strokeWidth = s * width, cap = StrokeCap.Round)

private fun DrawScope.dot(ink: Color, x: Float, y: Float, r: Float) = drawCircle(ink, radius = s * r, center = at(x, y))

private fun DrawScope.ring(ink: Color, x: Float, y: Float, r: Float) =
    drawCircle(ink, radius = s * r, center = at(x, y), style = pen())

private fun DrawScope.box(ink: Color, x: Float, y: Float, w: Float, h: Float) =
    drawRoundRect(ink, topLeft = at(x, y), size = Size(s * w, s * h), cornerRadius = CornerRadius(s * 0.06f), style = pen())

/** A line through the points, given as x, y, x, y… [close] joins the last one with the first. */
private fun DrawScope.shape(vararg points: Float, close: Boolean = false): Path = Path().apply {
    moveTo(s * points[0], s * points[1])
    for (i in 2 until points.size step 2) lineTo(s * points[i], s * points[i + 1])
    if (close) close()
}

private fun DrawScope.arc(ink: Color, x: Float, y: Float, r: Float, start: Float, sweep: Float) =
    drawArc(ink, start, sweep, useCenter = false, topLeft = at(x - r, y - r), size = Size(s * r * 2, s * r * 2), style = pen())

/** A board of 3 x 3 with its dark squares. */
private fun DrawScope.board(ink: Color) {
    val side = 0.88f / 3
    for (row in 0..2) for (column in 0..2) {
        if ((row + column) % 2 == 0) drawRect(ink, at(0.06f + column * side, 0.06f + row * side), Size(s * side, s * side))
    }
    drawRect(ink, at(0.06f, 0.06f), Size(s * 0.88f, s * 0.88f), style = pen(0.06f))
}

private fun DrawScope.bulb(ink: Color) {
    ring(ink, 0.5f, 0.38f, 0.28f)
    line(ink, 0.38f, 0.76f, 0.62f, 0.76f)
    line(ink, 0.42f, 0.92f, 0.58f, 0.92f)
}

private fun DrawScope.eye(ink: Color) {
    val outline = Path().apply {
        moveTo(s * 0.04f, s * 0.5f)
        quadraticTo(s * 0.5f, s * 0.02f, s * 0.96f, s * 0.5f)
        quadraticTo(s * 0.5f, s * 0.98f, s * 0.04f, s * 0.5f)
        close()
    }
    drawPath(outline, ink, style = pen())
    dot(ink, 0.5f, 0.5f, 0.14f)
}

private fun DrawScope.sliders(ink: Color) {
    for ((y, knob) in listOf(0.2f to 0.68f, 0.5f to 0.32f, 0.8f to 0.58f)) {
        line(ink, 0.08f, y, 0.92f, y, 0.07f)
        dot(ink, knob, y, 0.11f)
    }
}

private fun DrawScope.list(ink: Color) {
    for (y in listOf(0.2f, 0.5f, 0.8f)) {
        dot(ink, 0.14f, y, 0.08f)
        line(ink, 0.36f, y, 0.90f, y)
    }
}

private fun DrawScope.clock(ink: Color) {
    ring(ink, 0.5f, 0.5f, 0.42f)
    drawPath(shape(0.5f, 0.24f, 0.5f, 0.5f, 0.68f, 0.62f), ink, style = pen())
}

private fun DrawScope.hourglass(ink: Color) {
    line(ink, 0.18f, 0.08f, 0.82f, 0.08f)
    line(ink, 0.18f, 0.92f, 0.82f, 0.92f)
    drawPath(shape(0.26f, 0.12f, 0.74f, 0.12f, 0.26f, 0.88f, 0.74f, 0.88f, close = true), ink, style = pen())
    drawPath(shape(0.34f, 0.86f, 0.5f, 0.64f, 0.66f, 0.86f, close = true), ink)
}

/** The pawn of the board ([PieceIcons.PAWN], on its grid of 45), in one colour. */
private fun DrawScope.pawn(ink: Color) {
    scale(s / 45f, pivot = Offset.Zero) {
        for (data in PieceIcons.PAWN.parts) drawPath(PathParser().addPathNodes(addPathNodes(data)).toPath(), ink)
    }
}

/** Two pawns, one beside the other: how many pieces. */
private fun DrawScope.pawns(ink: Color) {
    for (x in listOf(0.28f, 0.72f)) {
        dot(ink, x, 0.28f, 0.15f)
        drawPath(shape(x - 0.1f, 0.40f, x + 0.1f, 0.40f, x + 0.2f, 0.88f, x - 0.2f, 0.88f, close = true), ink)
    }
}

/** A square with a pit in the middle. */
private fun DrawScope.hole(ink: Color) {
    box(ink, 0.08f, 0.08f, 0.84f, 0.84f)
    dot(ink, 0.5f, 0.5f, 0.24f)
}

/** An eye that is shut: its lid and three lashes. */
private fun DrawScope.closedEye(ink: Color) {
    val lid = Path().apply {
        moveTo(s * 0.06f, s * 0.4f)
        quadraticTo(s * 0.5f, s * 0.88f, s * 0.94f, s * 0.4f)
    }
    drawPath(lid, ink, style = pen())
    line(ink, 0.5f, 0.66f, 0.5f, 0.86f)
    line(ink, 0.24f, 0.58f, 0.14f, 0.74f)
    line(ink, 0.76f, 0.58f, 0.86f, 0.74f)
}

private fun DrawScope.target(ink: Color) {
    ring(ink, 0.5f, 0.5f, 0.42f)
    ring(ink, 0.5f, 0.5f, 0.22f)
    dot(ink, 0.5f, 0.5f, 0.08f)
}

/** A speech bubble with three dots: the explanation of the first game (improvement 8). */
private fun DrawScope.speechBubble(ink: Color) {
    box(ink, 0.08f, 0.1f, 0.84f, 0.6f)
    drawPath(shape(0.26f, 0.68f, 0.26f, 0.92f, 0.5f, 0.68f, close = true), ink)
    for (x in listOf(0.32f, 0.5f, 0.68f)) dot(ink, x, 0.4f, 0.06f)
}

private fun DrawScope.person(ink: Color) {
    dot(ink, 0.5f, 0.28f, 0.22f)
    drawArc(ink, 180f, 180f, useCenter = true, topLeft = at(0.12f, 0.58f), size = Size(s * 0.76f, s * 0.72f))
}

private fun DrawScope.tickedSquare(ink: Color) {
    box(ink, 0.08f, 0.08f, 0.84f, 0.84f)
    drawPath(shape(0.27f, 0.52f, 0.44f, 0.69f, 0.74f, 0.34f), ink, style = pen(0.11f))
}

private fun DrawScope.flag(ink: Color) {
    line(ink, 0.2f, 0.08f, 0.2f, 0.94f)
    drawPath(shape(0.2f, 0.1f, 0.88f, 0.28f, 0.2f, 0.52f, close = true), ink)
}

/** Two prints, one ahead of the other. */
private fun DrawScope.footsteps(ink: Color) {
    for ((x, y) in listOf(0.14f to 0.38f, 0.60f to 0.04f)) {
        drawOval(ink, topLeft = at(x, y), size = Size(s * 0.26f, s * 0.36f))
        dot(ink, x + 0.13f, y + 0.49f, 0.09f)
    }
}

private fun DrawScope.speaker(ink: Color) {
    drawPath(shape(0.06f, 0.34f, 0.24f, 0.34f, 0.48f, 0.12f, 0.48f, 0.88f, 0.24f, 0.66f, 0.06f, 0.66f, close = true), ink)
    arc(ink, 0.5f, 0.5f, 0.2f, -45f, 90f)
    arc(ink, 0.5f, 0.5f, 0.4f, -45f, 90f)
}

/** A ball that moves to the right and the lines it leaves. */
private fun DrawScope.motion(ink: Color) {
    dot(ink, 0.70f, 0.5f, 0.24f)
    line(ink, 0.08f, 0.28f, 0.34f, 0.28f)
    line(ink, 0.04f, 0.5f, 0.30f, 0.5f)
    line(ink, 0.08f, 0.72f, 0.34f, 0.72f)
}

private fun DrawScope.vibratingPhone(ink: Color) {
    box(ink, 0.32f, 0.08f, 0.36f, 0.84f)
    line(ink, 0.16f, 0.30f, 0.16f, 0.70f)
    line(ink, 0.84f, 0.30f, 0.84f, 0.70f)
    line(ink, 0.02f, 0.40f, 0.02f, 0.60f)
    line(ink, 0.98f, 0.40f, 0.98f, 0.60f)
}

private fun DrawScope.sun(ink: Color) {
    dot(ink, 0.5f, 0.5f, 0.2f)
    // Eight rays: four straight and four across.
    line(ink, 0.5f, 0.04f, 0.5f, 0.16f)
    line(ink, 0.5f, 0.84f, 0.5f, 0.96f)
    line(ink, 0.04f, 0.5f, 0.16f, 0.5f)
    line(ink, 0.84f, 0.5f, 0.96f, 0.5f)
    line(ink, 0.18f, 0.18f, 0.26f, 0.26f)
    line(ink, 0.74f, 0.74f, 0.82f, 0.82f)
    line(ink, 0.82f, 0.18f, 0.74f, 0.26f)
    line(ink, 0.26f, 0.74f, 0.18f, 0.82f)
}

private fun DrawScope.halfCircle(ink: Color) {
    ring(ink, 0.5f, 0.5f, 0.42f)
    drawArc(ink, -90f, 180f, useCenter = true, topLeft = at(0.08f, 0.08f), size = Size(s * 0.84f, s * 0.84f))
}
