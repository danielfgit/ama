package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.GameSummary

/**
 * Final summary of the game (GUIA.md section 7): moves, minimum, hints and time of each challenge, the totals and how many
 * challenges were solved without hints. [onClose] goes back to the game screen.
 */
@Composable
fun SummaryContent(summary: GameSummary, onClose: () -> Unit) {
    val p = LocalAmaPalette.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            if (summary.finished) "¡Partida terminada!" else "Resumen de la partida",
            color = p.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(p.card, RoundedCornerShape(14.dp))
                .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 6.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryRow(SUMMARY_HEADER, bold = true)
            for (result in summary.challenges) {
                SummaryRow(
                    listOf(
                        result.number.toString(),
                        result.moves.toString(),
                        result.minMoves.toString(),
                        result.hints.toString(),
                        formatTime(result.timeMillis),
                    ),
                )
            }
            SummaryRow(
                listOf(
                    "Total",
                    summary.totalMoves.toString(),
                    summary.totalMinMoves.toString(),
                    summary.totalHints.toString(),
                    formatTime(summary.totalTimeMillis),
                ),
                bold = true,
            )
        }
        Text(
            summaryLine(summary),
            color = p.onBackground,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
        AmaButton("Volver al tablero", onClose, p.back, p.onBack, Modifier.widthIn(max = 560.dp).fillMaxWidth())
    }
}

/** Column titles of the summary table. */
internal val SUMMARY_HEADER = listOf("Reto", "Movimientos", "Mínimo", "Pistas", "Tiempo")

/** Widths of the columns: "Movimientos" is the long title. */
private val SUMMARY_WEIGHTS = listOf(1.1f, 2f, 1.3f, 1.1f, 1.3f)

/** A time as "m:ss", or "h:mm:ss" from one hour. Seconds are cut, not rounded. */
internal fun formatTime(millis: Long): String {
    val total = millis / 1000
    val h = total / 3600
    val m = total / 60 % 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

/** The line under the table (GUIA.md section 7): challenges solved without any hint. */
internal fun summaryLine(summary: GameSummary): String {
    val n = summary.solvedWithoutHints
    val retos = if (n == 1) "reto" else "retos"
    return "$n $retos de ${summary.solvedCount} sin pistas"
}

@Composable
private fun SummaryRow(cells: List<String>, bold: Boolean = false) {
    val p = LocalAmaPalette.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        for ((i, cell) in cells.withIndex()) {
            // The text gets smaller only when it does not fit, so "Movimientos" fits on a narrow phone.
            BasicText(
                cell,
                style = TextStyle(
                    color = p.onCard,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 18.sp),
                modifier = Modifier.weight(SUMMARY_WEIGHTS[i]).padding(horizontal = 2.dp),
            )
        }
    }
}
