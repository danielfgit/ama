package app.zor.ama

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The main menu (GUIA.md section 10, improvement 26): the app picture, the dedication (23) and the buttons.
 * "Continuar" only with a saved game (section 8). "Reto del día" (16) starts the game of the day. "Mis partidas" (3) opens the saved games. "Ajustes" opens the settings (25). Portrait: everything in one column. Landscape: the picture on the
 * left, the dedication and the buttons on the right, so the picture does not shrink.
 */
@Composable
fun MenuScreen(
    hasSave: Boolean,
    busy: Boolean,
    message: String?,
    onNew: () -> Unit,
    onContinue: () -> Unit,
    onDaily: () -> Unit,
    onLibrary: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalAmaPalette.current
    BoxWithConstraints(
        modifier = Modifier
            .amaBackground(palette)
            .safeDrawingPadding()
            .fillMaxSize(),
    ) {
        val picture = @Composable { modifier: Modifier ->
            Image(
                painter = appPicture(),
                contentDescription = "Ajedrez Maestro y Aprendiz",
                contentScale = ContentScale.Fit,
                modifier = modifier.padding(24.dp).widthIn(max = 480.dp).let {
                    // The picture in a gold frame with a shadow, like the boards (DISENO.md, step 6). It is square.
                    if (!palette.polished) it
                    else it.aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .shadow(10.dp, RoundedCornerShape(24.dp), clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow)
                        .clip(RoundedCornerShape(24.dp))
                        .border(3.dp, goldBorderBrush(palette), RoundedCornerShape(24.dp))
                },
            )
        }
        val options = @Composable { scope: ColumnScope ->
            with(scope) { MenuOptions(hasSave, busy, message, onNew, onContinue, onDaily, onLibrary, onSettings) }
        }
        if (maxWidth > maxHeight) {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                picture(Modifier.weight(1f).fillMaxHeight())
                // Scrolls: on a phone turned sideways the buttons are taller than the screen.
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) { options(this) }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                picture(Modifier.weight(1f, fill = false))
                options(this)
            }
        }
    }
}

/** The dedication, the message (if any) and the buttons, one under the other. */
@Composable
private fun ColumnScope.MenuOptions(
    hasSave: Boolean,
    busy: Boolean,
    message: String?,
    onNew: () -> Unit,
    onContinue: () -> Unit,
    onDaily: () -> Unit,
    onLibrary: () -> Unit,
    onSettings: () -> Unit,
) {
    val palette = LocalAmaPalette.current
    // DEDICATION is generated from local.properties (shared/build.gradle.kts). Empty: no dedication line.
    if (DEDICATION.isNotBlank()) {
        Text(
            DEDICATION,
            // The classic serif in gold, like the titles (DISENO.md, step 6).
            color = palette.bannerTitle,
            fontFamily = AmaFonts.title(),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 20.dp),
        )
    }
    if (message != null) {
        Text(message, color = palette.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
    }
    val buttons = Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp).padding(bottom = 16.dp)
    if (hasSave) AmaButton("Continuar", onContinue, palette.back, palette.onBack, buttons, enabled = !busy)
    // The same game for everyone on the same day (GUIA.md section 10, improvement 16).
    AmaButton("Reto del día", onDaily, palette.hint, palette.onHint, buttons, enabled = !busy)
    AmaButton(
        if (hasSave) "Nueva partida" else "Jugar",
        onNew,
        if (hasSave) palette.undo else palette.back,
        if (hasSave) palette.onUndo else palette.onBack,
        buttons,
        enabled = !busy,
    )
    AmaButton("Mis partidas", onLibrary, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    AmaButton("Ajustes", onSettings, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
}
