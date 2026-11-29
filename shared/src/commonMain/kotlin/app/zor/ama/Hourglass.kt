package app.zor.ama

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The wait sign while a new game is made (GUIA.md section 10, improvement 29): an hourglass on a card. It is drawn,
 * because the fonts have no such symbol, and it never moves (DISENO.md section 7). A screen reader says the words.
 */
@Composable
internal fun HourglassCard(modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Box(
        modifier = modifier
            // Polite live region: TalkBack says the words when the card appears, without the focus on it.
            .semantics(mergeDescendants = true) {
                contentDescription = "Creando la partida"
                liveRegion = LiveRegionMode.Polite
            }
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(28.dp),
    ) {
        Canvas(Modifier.size(width = 72.dp, height = 96.dp)) {
            val w = size.width
            val h = size.height
            val line = w * 0.07f
            val bar = h * 0.09f
            // The two wooden ends.
            for (y in listOf(0f, h - bar)) drawRoundRect(p.onCard, Offset(0f, y), Size(w, bar), CornerRadius(bar / 2))
            // The glass: two bulbs that meet at a narrow neck.
            val glass = Path().apply {
                moveTo(w * 0.14f, bar)
                cubicTo(w * 0.14f, h * 0.34f, w * 0.44f, h * 0.40f, w * 0.44f, h * 0.50f)
                cubicTo(w * 0.44f, h * 0.60f, w * 0.14f, h * 0.66f, w * 0.14f, h - bar)
                lineTo(w * 0.86f, h - bar)
                cubicTo(w * 0.86f, h * 0.66f, w * 0.56f, h * 0.60f, w * 0.56f, h * 0.50f)
                cubicTo(w * 0.56f, h * 0.40f, w * 0.86f, h * 0.34f, w * 0.86f, bar)
                close()
            }
            drawPath(glass, p.onCard, style = Stroke(width = line, join = StrokeJoin.Round))
            // The sand: what is left above, the thread that falls and the pile below.
            val above = Path().apply {
                moveTo(w * 0.26f, h * 0.28f)
                lineTo(w * 0.74f, h * 0.28f)
                lineTo(w * 0.50f, h * 0.47f)
                close()
            }
            val pile = Path().apply {
                moveTo(w * 0.22f, h - bar)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.78f, h - bar)
                close()
            }
            drawPath(above, p.onCard)
            drawPath(pile, p.onCard)
            drawLine(p.onCard, Offset(w / 2, h * 0.47f), Offset(w / 2, h * 0.72f), strokeWidth = line / 2, cap = StrokeCap.Round)
        }
    }
}
