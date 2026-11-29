package app.zor.ama

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.semantics.Role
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.LogLevel
import app.zor.ama.core.Settings

/** What the advanced screen asks before it does it. Both change something that cannot be undone. */
private enum class Confirm { CLEAR_LOG, RESET }

/** The name of a log level on the screen. It is for the author, so it is the code of the level. */
internal fun logLevelText(level: LogLevel): String = level.name

/** The size of each log file on the screen, `200 KB`. */
internal fun logSizeText(kb: Int): String = "$kb KB"

/**
 * The advanced screen (GUIA.md section 10, improvement 25). A double tap on the title of the settings opens it; it has no
 * button in the menu, because it is for the author and not for the parents. It sets the level and the size of the error
 * log, shows, sends and clears the log, tells the data of the device and resets the settings. [logLines] is the view of the log,
 * or null while it is closed. Clearing the log and resetting the settings ask first.
 */
@Composable
fun AdvancedScreen(
    settings: Settings,
    info: DeviceInfo,
    logLines: List<String>?,
    message: String?,
    onChange: (Settings) -> Unit,
    onViewLog: () -> Unit,
    onHideLog: () -> Unit,
    onSendLog: () -> Unit,
    onClearLog: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }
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
        Text("Configuración avanzada", color = p.bannerTitle, fontFamily = AmaFonts.title(), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        OptionRow(
            title = "Nivel del registro",
            options = LogLevel.entries,
            selected = settings.logLevel,
            text = ::logLevelText,
            onSelect = { onChange(settings.copy(logLevel = it)) },
            hint = "ERROR: solo fallos. INFO: también medallas y desafíos. DEBUG: también partidas ganadas o perdidas.",
            modifier = rows,
        )
        OptionRow(
            title = "Tamaño del registro",
            options = Settings.LOG_SIZES,
            selected = settings.logSizeKb,
            text = ::logSizeText,
            onSelect = { onChange(settings.copy(logSizeKb = it)) },
            hint = "Cada uno de los dos ficheros. El registro más antiguo se pierde.",
            modifier = rows,
        )
        if (logLines == null) {
            AmaButton("Ver registro", onViewLog, p.undo, p.onUndo, rows)
        } else {
            LogView(logLines, rows)
            AmaButton("Ocultar registro", onHideLog, p.undo, p.onUndo, rows)
        }
        // "Enviar registro" (improvement 25): to ask for help if something fails.
        Column(modifier = rows, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AmaButton("Enviar registro", onSendLog, p.undo, p.onUndo, Modifier.fillMaxWidth())
            Text("Para pedir ayuda si algo falla. No lleva su nombre ni sus partidas.", color = p.onBackground, fontSize = 16.sp)
        }
        AmaButton("Borrar registro", { confirm = Confirm.CLEAR_LOG.name }, p.undo, p.onUndo, rows)
        // The notice stays next to the log buttons, so a failure to send is in sight.
        if (message != null) {
            Text(message, color = p.onBackground, fontSize = 20.sp, modifier = Modifier.padding(8.dp))
        }
        InfoCard(info, rows)
        UnlockAllRow(settings.unlockAll, { onChange(settings.copy(unlockAll = it)) }, rows)
        AmaButton("Restablecer ajustes", { confirm = Confirm.RESET.name }, p.undo, p.onUndo, rows)
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
    when (confirm) {
        Confirm.CLEAR_LOG.name -> ChoiceDialog(
            title = "¿Borrar el registro?",
            message = "Se borran los dos ficheros. No se puede deshacer.",
            buttons = listOf(
                DialogButton("Borrar", p.undo, p.onUndo) { confirm = null; onClearLog() },
                DialogButton("Cancelar", p.hint, p.onHint) { confirm = null },
            ),
            onDismiss = { confirm = null },
        )
        Confirm.RESET.name -> ChoiceDialog(
            title = "¿Restablecer los ajustes?",
            message = "Todas las opciones vuelven a su valor de fábrica. Se conservan su nombre, las partidas, las estadísticas y el registro.",
            buttons = listOf(
                DialogButton("Restablecer", p.undo, p.onUndo) { confirm = null; onReset() },
                DialogButton("Cancelar", p.hint, p.onHint) { confirm = null },
            ),
            onDismiss = { confirm = null },
        )
    }
}

/** "Abrir todo" (GUIA.md section 10, improvement 32): for the author, every prize of the journey is open. */
@Composable
private fun UnlockAllRow(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Row(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Abrir todo", color = p.onCard, fontSize = 22.sp)
            Text("Abre todos los premios del Viaje, sin cambiar las estrellas.", color = p.onCard, fontSize = 18.sp)
        }
        // The row handles the touch; the switch only shows the state.
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onHint,
                checkedTrackColor = p.hint,
                uncheckedThumbColor = p.onDisabled,
                uncheckedTrackColor = p.disabled,
            ),
        )
    }
}

/** A card with a title, one button per option (the chosen one is gold) and a line of help. */
@Composable
private fun <T> OptionRow(
    title: String,
    options: List<T>,
    selected: T,
    text: (T) -> String,
    onSelect: (T) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = p.onCard, fontSize = 22.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in options) {
                val chosen = option == selected
                AmaButton(
                    text(option),
                    { onSelect(option) },
                    if (chosen) p.back else p.undo,
                    if (chosen) p.onBack else p.onUndo,
                    Modifier.weight(1f),
                    height = 56.dp,
                    fontSize = 18.sp,
                    horizontalPadding = 2.dp,
                )
            }
        }
        Text(hint, color = p.onCard, fontSize = 18.sp)
    }
}

/** The last lines of the log, in a monospaced font so the columns of a line stay together. */
@Composable
private fun LogView(lines: List<String>, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(
            if (lines.isEmpty()) "El registro está vacío." else lines.joinToString("\n"),
            color = p.onCard,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** "Datos técnicos": the version of the app, the system, the device and the folder of the data. */
@Composable
private fun InfoCard(info: DeviceInfo, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Datos técnicos", color = p.onCard, fontSize = 22.sp)
        for ((label, value) in listOf("Versión" to info.appVersion, "Sistema" to info.system, "Dispositivo" to info.device, "Datos" to info.dataDir)) {
            Text("$label: $value", color = p.onCard, fontSize = 18.sp)
        }
    }
}
