package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.Settings

/** The player options for the screens of a game. [App] provides them; previews and tests get the defaults. */
val LocalSettings = compositionLocalOf { Settings() }

/**
 * The settings screen (GUIA.md section 10, improvement 25): one row per option and "Volver". Each change is saved at
 * once through [onChange]; there is no "Guardar" button. [message] shows an error, for example when saving fails.
 */
@Composable
fun SettingsScreen(settings: Settings, message: String?, onChange: (Settings) -> Unit, onBack: () -> Unit) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .background(p.background)
            .safeContentPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Ajustes", color = p.onBackground, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        NameRow(
            name = settings.playerName,
            onNameChange = { onChange(settings.copy(playerName = it.take(Settings.NAME_MAX))) },
            modifier = rows,
        )
        SettingRow(
            text = "Marcar las piezas que ya están en su sitio",
            checked = settings.markPlaced,
            onCheckedChange = { onChange(settings.copy(markPlaced = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Mostrar el mínimo de jugadas del reto",
            checked = settings.showMinimum,
            onCheckedChange = { onChange(settings.copy(showMinimum = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Mostrar cuántas jugadas faltan",
            checked = settings.showMovesLeft,
            onCheckedChange = { onChange(settings.copy(showMovesLeft = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Sonido",
            checked = settings.sound,
            onCheckedChange = { onChange(settings.copy(sound = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Animaciones",
            checked = settings.animations,
            onCheckedChange = { onChange(settings.copy(animations = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Modo claro",
            checked = settings.lightMode,
            onCheckedChange = { onChange(settings.copy(lightMode = it)) },
            modifier = rows,
        )
        if (message != null) {
            Text(message, color = p.onBackground, fontSize = 20.sp, modifier = Modifier.padding(8.dp))
        }
        Spacer(Modifier.heightIn(min = 8.dp))
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}

/**
 * "Tu nombre" (GUIA.md section 10, improvements 17 and 25): the name that goes in the result the player shares. A card
 * with the label and a big text field, up to [Settings.NAME_MAX] characters.
 */
@Composable
private fun NameRow(name: String, onNameChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Tu nombre (sale al compartir el resultado)", color = p.onCard, fontSize = 22.sp)
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 24.sp, color = p.onCard),
            placeholder = { Text("Escribe tu nombre", color = p.onCard.copy(alpha = 0.6f), fontSize = 22.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.onCard,
                unfocusedTextColor = p.onCard,
                cursorColor = p.onCard,
                focusedBorderColor = p.undo,
                unfocusedBorderColor = p.cardBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * One option: the text on the left and a big switch on the right. The whole row is the touch area, so elderly players
 * do not need to hit the switch itself.
 */
@Composable
private fun SettingRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Row(
        modifier = modifier
            .heightIn(min = 80.dp)
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = p.onCard, fontSize = 22.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            // The row handles the touch; the switch only shows the state.
            onCheckedChange = null,
            modifier = Modifier.scale(1.4f).padding(horizontal = 8.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onHint,
                checkedTrackColor = p.hint,
                uncheckedThumbColor = p.onDisabled,
                uncheckedTrackColor = p.disabled,
            ),
        )
    }
}
