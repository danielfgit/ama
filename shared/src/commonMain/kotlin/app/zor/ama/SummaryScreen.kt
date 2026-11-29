package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.BoardTheme
import app.zor.ama.core.DayDate
import app.zor.ama.core.Difficulty
import app.zor.ama.core.GameSummary
import app.zor.ama.core.Medal
import app.zor.ama.core.MAX_STARS
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.bestChallenge
import app.zor.ama.core.worstChallenge

/**
 * Final summary of the game (GUIA.md section 7): moves, minimum, hints and time of each challenge, the totals and how many
 * challenges were solved without hints. [onClose] goes back to the game screen.
 */
@Composable
fun SummaryContent(
    summary: GameSummary,
    onClose: () -> Unit,
    dailyDate: DayDate? = null,
    onShare: (() -> ShareResult)? = null,
    onAgain: (() -> Unit)? = null,
    newMedals: List<EarnedMedal> = emptyList(),
    level: Difficulty? = null,
    onChallenge: (() -> Unit)? = null,
    challengeFrom: String? = null,
    onCompare: (() -> Unit)? = null,
    notice: String? = null,
    countsForMedals: Boolean = true,
    newMarks: Map<Medal, List<String>> = emptyMap(),
    side: Int = 3,
    newThemes: List<BoardTheme> = emptyList(),
) {
    val p = LocalAmaPalette.current
    var shareNote by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            summaryTitle(summary),
            color = p.bannerTitle,
            fontFamily = AmaFonts.title(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        // A daily challenge has its date; a normal game tells its level (GUIA.md section 10, improvement 28).
        val origin = dailyLine(dailyDate) ?: challengeLine(challengeFrom) ?: levelLine(level)
        listOfNotNull(origin, boardLabel(side)?.let { "Tablero $it" }).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { Text(it, color = p.onBackground, fontSize = 22.sp, textAlign = TextAlign.Center) }
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .amaCard(p, RoundedCornerShape(14.dp))
                .padding(horizontal = 6.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryRow(SUMMARY_HEADER, bold = true)
            for ((index, result) in summary.challenges.withIndex()) {
                SummaryRow(
                    listOf(
                        result.number.toString(),
                        result.moves.toString(),
                        result.minMoves.toString(),
                        result.hints.toString(),
                        formatTime(result.timeMillis),
                    ),
                    stars = result.stars,
                    mark = rowMark(summary, index),
                )
            }
            // A game lost by time has no total of moves (GUIA.md section 10, improvement 2).
            if (!summary.lost) SummaryRow(
                listOf(
                    "Total",
                    summary.totalMoves.toString(),
                    summary.totalMinMoves.toString(),
                    summary.totalHints.toString(),
                    formatTime(summary.totalTimeMillis),
                    summary.totalStars.toString(),
                ),
                bold = true,
            )
        }
        if (!summary.lost) {
            Text(
                summaryLine(summary),
                color = p.onBackground,
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
            )
            Text(starsLine(summary), color = p.onBackground, fontSize = 22.sp, textAlign = TextAlign.Center)
        }
        // The medals this game earned (GUIA.md section 10, improvement 11).
        if (newMedals.isNotEmpty()) NewMedals(newMedals, Modifier.widthIn(max = 560.dp).fillMaxWidth(), newMarks)
        // A distintivo added to a medal that was already earned. A new medal shows its own above.
        val markedOnly = newMarks.filter { (medal, marks) -> marks.isNotEmpty() && newMedals.none { it.medal == medal } }
        if (markedOnly.isNotEmpty()) NewMarks(markedOnly, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        // The board themes its stars earned (improvement 32).
        if (newThemes.isNotEmpty()) NewThemes(newThemes, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        // A Personalizado or repeated game gives no medals: say it, so the player knows why (improvement 11).
        if (!countsForMedals && summary.finished) {
            Text("Esta partida no cuenta para las medallas.", color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        }
        // The result as text, for WhatsApp or email (GUIA.md section 10, improvement 17). Only a finished game.
        if (onShare != null && summary.finished) {
            AmaButton(
                "Compartir resultado",
                { shareNote = shareMessage(onShare()) },
                p.hint,
                p.onHint,
                Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            )
            shareNote?.let { Text(it, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center) }
        }
        // A new game with the same challenges (GUIA.md section 10, improvement 4).
        if (onAgain != null && (summary.finished || summary.lost)) {
            AmaButton("Jugar otra vez", onAgain, p.undo, p.onUndo, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        }
        // Another finished game with the same challenges is there to compare with (improvement 5).
        if (onCompare != null && summary.finished) {
            AmaButton("Comparar", onCompare, p.back, p.onBack, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        }
        // Send the same game to another person (GUIA.md section 10, improvement 5).
        if (onChallenge != null && summary.finished) {
            AmaButton("Desafiar", onChallenge, p.hint, p.onHint, Modifier.widthIn(max = 560.dp).fillMaxWidth())
        }
        // What went wrong with "Desafiar", "Jugar otra vez" and the like: the notice under the boards is not on screen here.
        notice?.let { Text(it, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center) }
        AmaButton("Volver al tablero", onClose, p.back, p.onBack, Modifier.widthIn(max = 560.dp).fillMaxWidth())
    }
}

/** The title of the summary: how the game ended (GUIA.md section 7, and section 10, improvement 2). */
internal fun summaryTitle(summary: GameSummary): String = when {
    summary.lost -> "Partida perdida por tiempo"
    summary.finished -> "¡Partida terminada!"
    else -> "Resumen de la partida"
}

/** The line under the title of a daily challenge (GUIA.md section 10, improvement 16), or null for a normal game. */
internal fun dailyLine(date: DayDate?): String? = date?.let { "Reto del día $it" }

/** Column titles of the summary table. */
internal val SUMMARY_HEADER = listOf("Reto", "Movimientos", "Mínimo", "Pistas", "Tiempo", "Estrellas")

/** Widths of the columns: "Movimientos" is the long title; the stars need room for three small stars. */
private val SUMMARY_WEIGHTS = listOf(1.1f, 2f, 1.3f, 1.1f, 1.3f, 1.9f)

/** A time as "m:ss", or "h:mm:ss" from one hour. Seconds are cut, not rounded. */
internal fun formatTime(millis: Long): String {
    val total = millis / 1000
    val h = total / 3600
    val m = total / 60 % 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

/** The stars of the game (GUIA.md section 10, improvement 14), out of the most the solved challenges can give. */
internal fun starsLine(summary: GameSummary): String =
    "${summary.totalStars} estrellas de ${summary.solvedCount * MAX_STARS}"

/** The line under the table (GUIA.md section 7): challenges solved without any hint. */
internal fun summaryLine(summary: GameSummary): String {
    val n = summary.solvedWithoutHints
    val retos = if (n == 1) "reto" else "retos"
    return "$n $retos de ${summary.solvedCount} sin pistas"
}

/**
 * One row of the table. A challenge row has five text cells: its last column draws [stars], or stays empty while the
 * challenge is being played. The header and the total have a text cell in every column.
 */
@Composable
private fun SummaryRow(cells: List<String>, bold: Boolean = false, stars: Int? = null, mark: RowMark? = null) {
    val p = LocalAmaPalette.current
    val markColor = when (mark) {
        RowMark.BEST -> p.hint
        RowMark.WORST -> p.danger
        null -> null
    }
    Column(
        modifier = if (markColor == null) Modifier.fillMaxWidth() else Modifier
            .fillMaxWidth()
            .background(markColor.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .border(2.dp, markColor, RoundedCornerShape(8.dp))
            .padding(vertical = 2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            for ((i, cell) in cells.withIndex()) SummaryCell(cell, bold, Modifier.weight(SUMMARY_WEIGHTS[i]))
            if (cells.size < SUMMARY_WEIGHTS.size) {
                Box(modifier = Modifier.weight(SUMMARY_WEIGHTS.last()), contentAlignment = Alignment.Center) {
                    if (stars != null) StarRow(stars, starSize = 15.dp, outline = p.onCard)
                }
            }
        }
        // The word as well as the colour (GUIA.md section 7), so the mark does not depend on seeing the colour.
        if (mark != null) {
            Text(mark.label, color = p.onCard, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** A text cell. The text gets smaller only when it does not fit, so "Movimientos" fits on a narrow phone. */
@Composable
private fun SummaryCell(cell: String, bold: Boolean, modifier: Modifier) {
    val p = LocalAmaPalette.current
    BasicText(
        cell,
        style = TextStyle(
            color = p.onCard,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 18.sp),
        modifier = modifier.padding(horizontal = 2.dp),
    )
}

/** The mark of a row of the summary: the best or the worst challenge (GUIA.md section 7). */
internal enum class RowMark(val label: String) { BEST("Mejor reto"), WORST("Peor reto") }

/** The mark of challenge [index] of [summary], or null. */
internal fun rowMark(summary: GameSummary, index: Int): RowMark? = when (index) {
    summary.bestChallenge -> RowMark.BEST
    summary.worstChallenge -> RowMark.WORST
    else -> null
}
