package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.ChallengeResult
import app.zor.ama.core.Comparison
import app.zor.ama.core.MAX_STARS
import app.zor.ama.core.Side

/**
 * Two finished games side by side, challenge by challenge (GUIA.md section 10, improvement 5). The better cell of each
 * row is gold and has a tick, so colour is never the only mark. [onBack] goes back to where the player came from.
 */
@Composable
fun ComparisonScreen(comparison: Comparison, onBack: () -> Unit) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .background(p.background)
            .safeDrawingPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Comparación", color = p.onBackground, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(winnerText(comparison), color = p.onBackground, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(p.card, RoundedCornerShape(14.dp))
                .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Reto", color = p.onCard, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.6f))
                HeaderName(comparison.firstName, Modifier.weight(1.2f))
                HeaderName(comparison.secondName, Modifier.weight(1.2f))
            }
            for (row in comparison.rows) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.number.toString(), color = p.onCard, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                    ResultCell(row.first, row.winner == Side.FIRST, Modifier.weight(1.2f))
                    ResultCell(row.second, row.winner == Side.SECOND, Modifier.weight(1.2f))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Total", color = p.onCard, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                TotalCell(comparison.first.totalMoves, comparison.first.totalHints, comparison.first.totalTimeMillis, comparison.first.totalStars, comparison.winner == Side.FIRST, Modifier.weight(1.2f))
                TotalCell(comparison.second.totalMoves, comparison.second.totalHints, comparison.second.totalTimeMillis, comparison.second.totalStars, comparison.winner == Side.SECOND, Modifier.weight(1.2f))
            }
        }
        Text(
            "Gana quien hace menos jugadas. Si empatan, menos pistas y, después, menos tiempo.",
            color = p.onBackground,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 560.dp),
        )
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.widthIn(max = 560.dp).fillMaxWidth())
    }
}

@Composable
private fun HeaderName(name: String, modifier: Modifier) {
    val p = LocalAmaPalette.current
    Text(name, color = p.onCard, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

/** The three lines of one result: moves, stars, and hints with time. The winner is gold with a tick. */
@Composable
private fun ResultCell(result: ChallengeResult, better: Boolean, modifier: Modifier) =
    Cell(result.moves, result.stars ?: 0, result.hints, result.timeMillis, better, modifier)

@Composable
private fun TotalCell(moves: Int, hints: Int, timeMillis: Long, stars: Int, better: Boolean, modifier: Modifier) =
    Cell(moves, null, hints, timeMillis, better, modifier, extra = "$stars ★")

@Composable
private fun Cell(moves: Int, stars: Int?, hints: Int, timeMillis: Long, better: Boolean, modifier: Modifier, extra: String? = null) {
    val p = LocalAmaPalette.current
    val textColor = if (better) p.onBack else p.onCard
    Column(
        modifier = modifier
            .background(if (better) p.back else p.card, RoundedCornerShape(10.dp))
            .border(2.dp, if (better) p.back else p.cardBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (better) "✓ $moves" else "$moves", color = textColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        val starsText = stars?.let { "★".repeat(it) + "☆".repeat(MAX_STARS - it) } ?: extra
        if (starsText != null) Text(starsText, color = textColor, fontSize = 16.sp)
        Text("${if (hints == 1) "1 pista" else "$hints pistas"} · ${formatTime(timeMillis)}", color = textColor, fontSize = 14.sp)
    }
}
