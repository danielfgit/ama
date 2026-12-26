package app.zor.ama

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** One big button of a [ChoiceDialog]. */
internal class DialogButton(val text: String, val container: Color, val content: Color, val onClick: () -> Unit)

/**
 * A question with big buttons, one per line (GUIA.md section 10, improvements 18 and 3: restart the challenge, the
 * saved games). [message] is an optional line under the title. [onDismiss] is the tap outside the dialog and the Back button; it should do what the last, safe
 * button does.
 */
@Composable
internal fun ChoiceDialog(
    title: String,
    buttons: List<DialogButton>,
    onDismiss: () -> Unit,
    buttonHeight: Dp = 64.dp,
    message: String? = null,
) {
    val p = LocalAmaPalette.current
    Dialog(onDismissRequest = onDismiss) {
        // On desktop the window gets Esc before the dialog: without this, Esc would leave the screen behind it.
        PlatformBackHandler(enabled = true, onBack = onDismiss)
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .let {
                    // The ribbon of the banner (DISENO.md, steps 4 and 6); flat with high contrast.
                    if (!p.polished) it.background(p.banner, RoundedCornerShape(20.dp)).border(2.dp, p.cardBorder, RoundedCornerShape(20.dp))
                    else it.background(Brush.verticalGradient(listOf(bannerTop(p), p.banner)), RoundedCornerShape(20.dp)).border(2.5.dp, goldBorderBrush(p), RoundedCornerShape(20.dp))
                }
                .amaVerticalScroll()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                title,
                color = p.bannerTitle,
                fontFamily = AmaFonts.title(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (message != null) {
                Text(message, color = p.onBackground, fontSize = 18.sp, textAlign = TextAlign.Center)
            }
            for (button in buttons) AmaButton(button.text, button.onClick, button.container, button.content, Modifier.fillMaxWidth(), height = buttonHeight)
        }
    }
}

/**
 * "¿Reiniciar el reto?" (GUIA.md section 10, improvement 18). Restarting cannot be undone, so it always asks.
 */
@Composable
internal fun RestartDialog(onRestart: () -> Unit, onStay: () -> Unit) {
    val p = LocalAmaPalette.current
    ChoiceDialog(
        title = "¿Reiniciar el reto?",
        buttons = listOf(
            DialogButton("Reiniciar", p.undo, p.onUndo, onRestart),
            DialogButton("Seguir jugando", p.hint, p.onHint, onStay),
        ),
        onDismiss = onStay,
    )
}

/**
 * "¿Empezar esta partida otra vez desde el reto 1?" (GUIA.md section 10, improvement 4). The game in progress is not
 * lost: it stays in Mis partidas.
 */
@Composable
internal fun AgainDialog(onAgain: () -> Unit, onStay: () -> Unit) {
    val p = LocalAmaPalette.current
    ChoiceDialog(
        title = "¿Empezar esta partida otra vez desde el reto 1?",
        message = "La partida de ahora queda guardada en Mis partidas.",
        buttons = listOf(
            DialogButton("Empezar otra vez", p.undo, p.onUndo, onAgain),
            DialogButton("Seguir jugando", p.hint, p.onHint, onStay),
        ),
        onDismiss = onStay,
    )
}
