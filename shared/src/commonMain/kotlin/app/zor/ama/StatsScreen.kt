package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.BoardShape
import app.zor.ama.core.Difficulty
import app.zor.ama.core.MedalMark
import app.zor.ama.core.Statistics
import app.zor.ama.core.StatsRecord

/** "1 jugada de más", "3 jugadas de más" or "en el mínimo" (GUIA.md section 10, improvement 21). */
internal fun extraMovesText(extra: Int): String = when {
    extra <= 0 -> "en el mínimo"
    extra == 1 -> "1 jugada de más"
    else -> "$extra jugadas de más"
}

/** The date of [millis] without the time: `20-11-2026`. */
internal fun dateOnly(millis: Long): String = formatDateTime(millis).substringBefore(' ')

/**
 * One line of the best games: position, level, date, total, minimum and extra moves. [formatDate] writes the date. A
 * game without a level counts as Fácil, as in the order of the games (GUIA.md section 10, improvement 21).
 */
internal fun bestGameText(position: Int, record: StatsRecord, formatDate: (Long) -> String = ::dateOnly): String =
    "$position. ${difficultyName(record.level ?: Difficulty.EASY)} · ${formatDate(record.finishedAtMillis)} · " +
        "${movesText(record.totalMoves)} (mínimo ${record.totalMinMoves}) · ${extraMovesText(record.extraMoves)}" +
        (if (record.pieceCount == 6) " · 6 piezas" else "") + (if (record.pawns == true) " · ${MedalMark.PAWN.title}" else "")

/** The note of the statistics and of the medals about the games that do not count (GUIA.md section 10, improvement 11). */
internal const val MEDALS_NOTE = "Las partidas Personalizado y las repetidas no cuentan para las medallas ni para las mejores partidas."

/** "14 de 21". */
internal fun ratio(part: Int, whole: Int): String = "$part de $whole"

/**
 * The statistics (GUIA.md section 10, improvement 21): finished games, challenges solved at the minimum, stars and the
 * 3 best games. Opened from Mis partidas.
 */
@Composable
fun StatsScreen(statistics: Statistics, onBack: () -> Unit, message: String? = null) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Estadísticas", color = p.bannerTitle, fontFamily = AmaFonts.title(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        if (statistics.gamesFinished == 0 && statistics.gamesLost == 0) {
            Text(
                "Todavía no has terminado ninguna partida.\nCuando termines una, saldrá aquí.",
                color = p.onBackground,
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
        } else {
            InfoCard("Partidas terminadas", statistics.gamesFinished.toString(), rows)
            InfoCard("Retos en el mínimo", ratio(statistics.challengesAtMinimum, statistics.challengesSolved), rows)
            InfoCard("Estrellas", ratio(statistics.stars, statistics.maxStars), rows)
            // Games lost by time count apart (GUIA.md section 10, improvements 2 and 21).
            if (statistics.gamesLost > 0) InfoCard("Perdidas por tiempo", statistics.gamesLost.toString(), rows)
            // One list per board size; a size without games has none (improvement 21).
            for ((side, games) in statistics.bestBySize) Column(
                modifier = rows
                    .amaCard(p, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Mejores partidas ${BoardShape.of(side)}", color = p.onCard, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Primero el nivel más difícil, y después las que tienen menos jugadas de más", color = p.onCard, fontSize = 18.sp)
                for ((i, record) in games.withIndex()) {
                    Text(bestGameText(i + 1, record), color = p.onCard, fontSize = 20.sp)
                }
            }
        }
        if (statistics.gamesFinished > 0) Text(MEDALS_NOTE, color = p.onBackground, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = rows)
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}
