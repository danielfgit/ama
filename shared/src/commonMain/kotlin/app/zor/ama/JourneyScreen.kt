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
import app.zor.ama.core.PieceColor
import app.zor.ama.core.Prize
import app.zor.ama.core.Variant

/** "1 estrella", "31 estrellas". */
internal fun starsText(n: Int): String = if (n == 1) "1 estrella" else "$n estrellas"

/** "Faltan N estrellas" for a locked [prize], or null when it is open (GUIA.md section 10, improvement 32). */
internal fun lockedText(journey: Journey, prize: Prize): String? = when (val missing = journey.missing(prize)) {
    0 -> null
    1 -> "Falta 1 estrella"
    else -> "Faltan $missing estrellas"
}

/** The line of a variant: the stars still needed, or where to turn it on. */
internal fun variantText(journey: Journey, variant: Variant): String = lockedText(journey, variant) ?: "Abierto. Se activa en «Ajustes»."

/** The line of a theme: chosen, ready to choose, or the stars that earn it. */
internal fun themeText(journey: Journey, theme: BoardTheme, chosen: BoardTheme): String = when {
    !journey.isOpen(theme) -> "Se gana con ${starsText(theme.stars)}"
    theme == chosen -> "Elegido"
    else -> "Sin elegir"
}

/** The title of a theme in the journey: a locked theme is a surprise and does not say its name. */
internal fun themeTitle(journey: Journey, theme: BoardTheme): String = if (journey.isOpen(theme)) "Tema ${theme.title}" else "Nuevo tema"

private val SAMPLE = Board.parse("Ta1 Cb2 Rc3")

/** A small board with the squares of [theme]; with high contrast, the usual flat one. */
@Composable
private fun ThemeSample(theme: BoardTheme) {
    CompositionLocalProvider(LocalBoardTheme provides if (LocalAmaPalette.current.polished) theme else BoardTheme.BLUE) {
        // Only a picture: TalkBack reads the name of the theme beside it, not the pieces of the sample.
        BoardView(SAMPLE, PieceColor.WHITE, modifier = Modifier.size(110.dp).clearAndSetSemantics {}, animations = false)
    }
}

/** The prizes the stars of a game earned, for the summary (GUIA.md section 10, improvement 32). */
@Composable
internal fun NewPrizes(prizes: List<Prize>, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (prizes.size == 1) "¡Premio nuevo!" else "¡Premios nuevos!",
            color = p.onBackground,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        for (prize in prizes) {
            Row(
                modifier = Modifier.fillMaxWidth().amaCard(p, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (prize is BoardTheme) ThemeSample(prize)
                Column(modifier = Modifier.weight(1f)) {
                    Text(prize.title, color = p.onCard, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    // No prize is chosen or turned on by itself.
                    val where = when (prize) {
                        is BoardTheme -> "Se elige en «Viaje»."
                        is Variant -> "Se activa en «Ajustes»."
                    }
                    Text(where, color = p.onCard, fontSize = 18.sp)
                }
            }
        }
    }
}

/**
 * The journey with prizes (GUIA.md section 10, improvement 32): the stars of the player and one ladder with all the
 * prizes, board themes and variants. [chosen] is the theme of the settings; [onChoose] picks another one the player
 * has earned.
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
        Text("Premios", color = p.onBackground, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = rows.padding(top = 8.dp))
        // High contrast keeps the usual flat board (improvement 32).
        if (!p.polished) Text("Con «Alto contraste» el tablero es siempre el azul.", color = p.onBackground, fontSize = 18.sp, modifier = rows)
        for (prize in Prize.LADDER) {
            when (prize) {
                is BoardTheme -> if (journey.isOpen(prize)) {
                    Column(
                        modifier = rows.amaCard(p, shape).padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            ThemeSample(prize)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(themeTitle(journey, prize), color = p.onCard, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text(themeText(journey, prize, used), color = p.onCard, fontSize = 18.sp)
                            }
                        }
                        if (prize != used) {
                            AmaButton("Elegir", { onChoose(prize) }, p.hint, p.onHint, Modifier.fillMaxWidth(), height = 52.dp)
                        }
                    }
                } else {
                    // A locked theme is a surprise: no name and no sample, and it looks off like a locked variant.
                    Row(
                        modifier = rows.border(2.dp, p.onDisabled, shape).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(themeTitle(journey, prize), color = p.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(themeText(journey, prize, used), color = p.onBackground, fontSize = 18.sp)
                        }
                        Text("–", color = p.onBackground, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
                is Variant -> {
                    val open = journey.isOpen(prize)
                    // The mark is a word or a sign too, not only a colour.
                    val ink = if (open) p.onCard else p.onBackground
                    Row(
                        modifier = rows
                            .let { if (open) it.amaCard(p, shape) else it.border(2.dp, p.onDisabled, shape) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prize.title, color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(variantText(journey, prize), color = ink, fontSize = 18.sp)
                        }
                        Text(if (open) "✓" else "–", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}
