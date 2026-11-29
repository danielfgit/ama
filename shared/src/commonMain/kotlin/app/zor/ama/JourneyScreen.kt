package app.zor.ama

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.Board
import app.zor.ama.core.BoardTheme
import app.zor.ama.core.Journey
import app.zor.ama.core.JourneyStage
import app.zor.ama.core.PieceColor

/** "1 estrella", "31 estrellas". */
internal fun starsText(n: Int): String = if (n == 1) "1 estrella" else "$n estrellas"

/** The line of a stage: open, or the stars still needed (GUIA.md section 10, improvement 32). */
internal fun stageText(journey: Journey, stage: JourneyStage): String = when (val missing = journey.missing(stage)) {
    0 -> "Abierta"
    1 -> "Falta 1 estrella"
    else -> "Faltan $missing estrellas"
}

/** The line of a theme: chosen, ready to choose, or the stars that earn it. */
internal fun themeText(journey: Journey, theme: BoardTheme, chosen: BoardTheme): String = when {
    !journey.isOpen(theme) -> "Se gana con ${starsText(theme.stars)}"
    theme == chosen -> "Elegido"
    else -> "Sin elegir"
}

private val SAMPLE = Board.parse("Ta1 Cb2 Rc3")

/** A small board with the squares of [theme]; with high contrast, the usual flat one. */
@Composable
private fun ThemeSample(theme: BoardTheme) {
    CompositionLocalProvider(LocalBoardTheme provides if (LocalAmaPalette.current.polished) theme else BoardTheme.BLUE) {
        // Only a picture: TalkBack reads the name of the theme beside it, not the pieces of the sample.
        BoardView(SAMPLE, PieceColor.WHITE, modifier = Modifier.size(110.dp).clearAndSetSemantics {}, animations = false)
    }
}

/** The themes the stars of a game earned, for the summary (GUIA.md section 10, improvement 32). */
@Composable
internal fun NewThemes(themes: List<BoardTheme>, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (themes.size == 1) "¡Tema nuevo!" else "¡Temas nuevos!",
            color = p.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        for (theme in themes) {
            Row(
                modifier = Modifier.fillMaxWidth().amaCard(p, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ThemeSample(theme)
                Text(theme.title, color = p.onCard, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        }
        Text("Se elige en «Viaje».", color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
    }
}

/**
 * The journey with prizes (GUIA.md section 10, improvement 32): the stars of the player, the three stages and the board
 * themes. [chosen] is the theme of the settings; [onChoose] picks another one the player has earned.
 */
@Composable
fun JourneyScreen(journey: Journey, chosen: BoardTheme, onChoose: (BoardTheme) -> Unit, onBack: () -> Unit, message: String? = null) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    val used = journey.themeFor(chosen)
    Column(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        val shape = RoundedCornerShape(14.dp)
        Text("Viaje", color = p.bannerTitle, fontFamily = AmaFonts.title(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center)
        // The star is drawn, not the character ★: Android can show it as an emoji, and TalkBack would read its name.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val path = starPath(size.minDimension)
                drawPath(path, p.cardBorder)
                drawPath(path, p.onBackground, style = Stroke(width = size.minDimension * 0.07f))
            }
            Text(starsText(journey.stars), color = p.onBackground, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            "Cuentan las estrellas de las partidas que cuentan para las medallas.",
            color = p.onBackground,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = rows,
        )
        for ((index, stage) in JourneyStage.entries.withIndex()) {
            val open = journey.isOpen(stage)
            Row(
                modifier = rows
                    .let { if (open) it.amaCard(p, shape) else it.border(2.dp, p.onDisabled, shape) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // The mark is a word or a sign too, not only a colour.
                val ink = if (open) p.onCard else p.onBackground
                Text("${index + 1}", color = ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Column(modifier = Modifier.weight(1f)) {
                    Text(stage.title, color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(stageText(journey, stage), color = ink, fontSize = 18.sp)
                }
                Text(if (open) "✓" else "–", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("Temas del tablero", color = p.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = rows.padding(top = 8.dp))
        // High contrast keeps the usual flat board (improvement 32).
        if (!p.polished) Text("Con «Alto contraste» el tablero es siempre el azul.", color = p.onBackground, fontSize = 18.sp, modifier = rows)
        for (theme in BoardTheme.entries) {
            val open = journey.isOpen(theme)
            Column(
                modifier = rows.amaCard(p, shape).padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ThemeSample(theme)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.title, color = p.onCard, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(themeText(journey, theme, used), color = p.onCard, fontSize = 18.sp)
                    }
                }
                if (open && theme != used) {
                    AmaButton("Elegir", { onChoose(theme) }, p.hint, p.onHint, Modifier.fillMaxWidth(), height = 52.dp)
                }
            }
        }
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}
