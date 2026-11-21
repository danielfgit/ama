package app.zor.ama

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale

/**
 * Icons of the buttons, drawn in code like the stars and [AgainButton]: a character can turn into an emoji on Android
 * (GUIA.md section 10, improvements 4, 14 and 22). Each function draws in the square of the scope and uses one colour,
 * so a button that is off shows its icon in the colour of a disabled button.
 */

/** "Deshacer": a line that turns back, with the arrow head on the left. */
internal fun DrawScope.drawUndoIcon(ink: Color) {
    val s = size.minDimension
    val radius = s * 0.24f
    val line = Path().apply {
        moveTo(s * 0.30f, s * 0.38f)
        lineTo(s * 0.62f, s * 0.38f)
        arcTo(Rect(s * 0.62f - radius, s * 0.38f, s * 0.62f + radius, s * 0.38f + radius * 2), -90f, 180f, false)
        lineTo(s * 0.30f, s * 0.86f)
    }
    drawPath(line, ink, style = Stroke(width = s * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val head = Path().apply {
        moveTo(s * 0.06f, s * 0.38f)
        lineTo(s * 0.36f, s * 0.14f)
        lineTo(s * 0.36f, s * 0.62f)
        close()
    }
    drawPath(head, ink)
}

/** "Rehacer": the icon of "Deshacer" turned over, with the arrow head on the right. */
internal fun DrawScope.drawRedoIcon(ink: Color) {
    scale(scaleX = -1f, scaleY = 1f, pivot = center) { drawUndoIcon(ink) }
}

/**
 * A level of difficulty: [total] bars that grow from left to right. The first [bars] are full and the rest only have an
 * outline, like the bars of a phone signal. "Fácil" is 1 bar and "Experto" is [total].
 */
internal fun DrawScope.drawLevelIcon(ink: Color, bars: Int, total: Int) {
    val s = size.minDimension
    val gap = s * 0.08f
    val width = (s - gap * (total - 1)) / total
    val outline = Stroke(width = s * 0.05f)
    for (i in 0 until total) {
        val height = s * (0.30f + 0.70f * (i + 1) / total)
        val left = i * (width + gap)
        val corner = CornerRadius(s * 0.04f)
        if (i < bars) {
            drawRoundRect(ink, topLeft = Offset(left, s - height), size = Size(width, height), cornerRadius = corner)
        } else {
            val inset = outline.width / 2
            drawRoundRect(
                ink,
                topLeft = Offset(left + inset, s - height + inset),
                size = Size(width - outline.width, height - outline.width),
                cornerRadius = corner,
                style = outline,
            )
        }
    }
}
