package app.zor.ama

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zor.ama.core.Difficulty
import app.zor.ama.core.Settings
import app.zor.ama.core.TimeLimit

/** The player options for the screens of a game. [App] provides them; previews and tests get the defaults. */
val LocalSettings = compositionLocalOf { Settings() }

/**
 * The settings screen (GUIA.md section 10, improvement 25): one row per option and "Volver". Each change is saved at
 * once through [onChange]; there is no "Guardar" button. [message] shows an error, for example when saving fails.
 * [showVibration] shows the option to vibrate, only where the device can.
 */
@Composable
fun SettingsScreen(
    settings: Settings,
    message: String?,
    onChange: (Settings) -> Unit,
    onBack: () -> Unit,
    showVibration: Boolean = false,
    onSendLog: () -> Unit = {},
    onAdvanced: () -> Unit = {},
) {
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // A double tap opens the advanced screen (GUIA.md section 10, improvement 25). It has no button: it is for the author.
        Text(
            "Ajustes",
            color = p.onBackground,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.pointerInput(onAdvanced) { detectTapGestures(onDoubleTap = { onAdvanced() }) },
        )
        val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
        NameRow(
            name = settings.playerName,
            onNameChange = { onChange(settings.copy(playerName = it)) },
            modifier = rows,
        )
        DifficultyRow(settings.difficulty, { onChange(withDifficulty(settings, it)) }, rows)
        SettingRow(
            text = "Personalizado: elegir los retos y el tiempo (no da medallas)",
            checked = settings.custom,
            onCheckedChange = { onChange(withCustom(settings, it)) },
            modifier = rows,
        )
        // The challenge count and the time by hand count only with Personalizado (GUIA.md section 10, improvement 28).
        if (settings.custom) {
            StepperRow(
                text = "Número de retos",
                value = settings.challengeCount,
                max = settings.difficulty.maxChallenges,
                onChange = { onChange(settings.copy(challengeCount = stepChallengeCount(settings.challengeCount, it, settings.difficulty.maxChallenges))) },
                modifier = rows,
            )
            SettingRow(
                text = "Tiempo máximo en cada reto",
                checked = settings.timeLimitOn,
                onCheckedChange = { onChange(settings.copy(timeLimitOn = it)) },
                modifier = rows,
            )
            if (settings.timeLimitOn) {
                TimeLevelRow(settings.timeLimit, { onChange(settings.copy(timeLimit = it)) }, rows)
            }
        }
        SettingRow(
            text = "Peones: pueden salir en las partidas nuevas",
            checked = settings.pawns,
            onCheckedChange = { onChange(settings.copy(pawns = it)) },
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
        // Vibration only where the device can vibrate (GUIA.md section 10, improvement 20).
        if (showVibration) {
            SettingRow(
                text = "Vibrar al mover",
                checked = settings.vibration,
                onCheckedChange = { onChange(settings.copy(vibration = it)) },
                modifier = rows,
            )
        }
        SettingRow(
            text = "Modo claro",
            checked = settings.lightMode,
            onCheckedChange = { onChange(settings.copy(lightMode = it)) },
            modifier = rows,
        )
        SettingRow(
            text = "Alto contraste",
            checked = settings.highContrast,
            onCheckedChange = { onChange(settings.copy(highContrast = it)) },
            modifier = rows,
        )
        // "Enviar registro" (improvement 25): to ask for help if something fails.
        Column(modifier = rows, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AmaButton("Enviar registro", onSendLog, p.undo, p.onUndo, Modifier.fillMaxWidth())
            Text("Para pedir ayuda si algo falla. No lleva su nombre ni sus partidas.", color = p.onBackground, fontSize = 16.sp)
        }
        if (message != null) {
            Text(message, color = p.onBackground, fontSize = 20.sp, modifier = Modifier.padding(8.dp))
        }
        Spacer(Modifier.heightIn(min = 8.dp))
        AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
    }
}

/**
 * The number of challenges after pressing "−" or "+" ([delta] is -1 or +1), kept between 1 and [max]: 20, or the cap of
 * the level (GUIA.md §10.2 and §10.28).
 */
internal fun stepChallengeCount(current: Int, delta: Int, max: Int = Settings.MAX_CHALLENGES): Int = (current + delta).coerceIn(1, max)

/** [settings] with another level. The count by hand stays inside the cap of the new level. */
internal fun withDifficulty(settings: Settings, level: Difficulty): Settings =
    settings.copy(difficulty = level, challengeCount = settings.challengeCount.let { if (settings.custom) it.coerceAtMost(level.maxChallenges) else it })

/**
 * [settings] with Personalizado on or off. Turning it on starts the options by hand from the package of the level, so
 * the game does not change until the player changes something.
 */
internal fun withCustom(settings: Settings, on: Boolean): Settings = if (!on) settings.copy(custom = false) else {
    val level = settings.difficulty
    settings.copy(
        custom = true,
        challengeCount = level.packChallenges,
        timeLimitOn = level.packTime != null,
        timeLimit = level.packTime ?: settings.timeLimit,
    )
}

/**
 * The four levels as big buttons with 1 to 4 bars (a word like "Experto" is cut on a narrow phone), with a line that tells
 * the name, the challenges and the time of the chosen one.
 */
@Composable
private fun DifficultyRow(selected: Difficulty, onSelect: (Difficulty) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Dificultad", color = p.onCard, fontSize = 22.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (level in Difficulty.entries) {
                val chosen = level == selected
                val style = levelStyle(level)
                AmaIconButton(
                    difficultyName(level),
                    { onSelect(level) },
                    style.container,
                    style.content,
                    Modifier.weight(1f),
                    height = 56.dp,
                    outline = if (chosen) BorderStroke(4.dp, p.onCard) else null,
                    icon = { drawLevelIcon(it, bars = level.ordinal + 1, total = Difficulty.entries.size) },
                )
            }
        }
        Text("${difficultyName(selected)}: ${difficultyDescription(selected)}", color = p.onCard, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Cuanto más alto, más jugadas necesita cada reto. Vale para las partidas nuevas.", color = p.onCard, fontSize = 18.sp)
    }
}

/** The colours of a level, from green (easiest) to red (hardest). The content is the colour of the icon on it. */
private data class LevelStyle(val container: Color, val content: Color)

private fun levelStyle(level: Difficulty): LevelStyle = when (level) {
    Difficulty.EASY -> LevelStyle(Color(0xFF2E7D32), Color.White)
    Difficulty.NORMAL -> LevelStyle(Color(0xFFF2C200), Color(0xFF1A1A2E))
    Difficulty.HARD -> LevelStyle(Color(0xFFE65100), Color.White)
    Difficulty.EXPERT -> LevelStyle(Color(0xFFB71C1C), Color.White)
}

/** "Número de retos" with a big "−" and a big "+" and the number between them. [onChange] gets -1 or +1. */
@Composable
private fun StepperRow(text: String, value: Int, max: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Row(
        modifier = modifier
            .heightIn(min = 80.dp)
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, color = p.onCard, fontSize = 22.sp, modifier = Modifier.weight(1f))
        AmaButton("−", { onChange(-1) }, p.undo, p.onUndo, Modifier.width(56.dp), enabled = value > 1, height = 56.dp, fontSize = 30.sp, horizontalPadding = 0.dp)
        Text(value.toString(), color = p.onCard, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp))
        AmaButton("+", { onChange(+1) }, p.undo, p.onUndo, Modifier.width(56.dp), enabled = value < max, height = 56.dp, fontSize = 30.sp, horizontalPadding = 0.dp)
    }
}

/** The three levels of the time limit: "Relajado", "Normal" and "Difícil". The chosen one is gold. */
@Composable
private fun TimeLevelRow(selected: TimeLimit, onSelect: (TimeLimit) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Nivel del tiempo", color = p.onCard, fontSize = 22.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (level in TimeLimit.entries) {
                val chosen = level == selected
                AmaButton(
                    timeLevelText(level),
                    { onSelect(level) },
                    if (chosen) p.back else p.undo,
                    if (chosen) p.onBack else p.onUndo,
                    Modifier.weight(1f),
                    height = 56.dp,
                    fontSize = 18.sp,
                    horizontalPadding = 2.dp,
                )
            }
        }
        Text("Cada reto da 60 s más 30 s por jugada del mínimo. Relajado: el doble. Difícil: la mitad.", color = p.onCard, fontSize = 18.sp)
    }
}

/** The name of a level of the time limit, as the settings show it. */
internal fun timeLevelText(level: TimeLimit): String = when (level) {
    TimeLimit.RELAXED -> "Relajado"
    TimeLimit.NORMAL -> "Normal"
    TimeLimit.HARD -> "Difícil"
}

/**
 * The field after [edit] (GUIA.md section 10, improvement 25): the characters the rule refuses are dropped and the cursor
 * stays after the letter the player typed. An edit that makes the name longer than [Settings.NAME_MAX] is refused: [old]
 * stays, so a letter typed in the middle never deletes the last one.
 */
internal fun nameEdit(old: TextFieldValue, edit: TextFieldValue): TextFieldValue {
    val kept = Settings.nameChars(edit.text)
    if (kept.length > Settings.NAME_MAX) return old
    if (kept == edit.text) return edit
    fun cursor(at: Int) = Settings.nameChars(edit.text.take(at)).length.coerceAtMost(kept.length)
    return TextFieldValue(kept, TextRange(cursor(edit.selection.start), cursor(edit.selection.end)))
}

/**
 * Shows the first letter of the name in capital without changing the text under the keyboard: changing it while the
 * keyboard composes a word makes the keyboard lose letters. [Settings.cleanName] sets the capital wherever the name is used.
 */
private val CapitalFirst = VisualTransformation { text ->
    TransformedText(AnnotatedString(text.text.replaceFirstChar { it.uppercaseChar() }), OffsetMapping.Identity)
}

/**
 * "Tu nombre" (GUIA.md section 10, improvements 17 and 25): the name that goes in the result the player shares. A card
 * with the label, a big text field and the rule under it (letters and digits, up to [Settings.NAME_MAX]).
 */
@Composable
private fun NameRow(name: String, onNameChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    // The field keeps its own text and cursor: with a plain String the cursor moves a place too far when a character is refused.
    var field by remember { mutableStateOf(TextFieldValue(name)) }
    Column(
        modifier = modifier
            .background(p.card, RoundedCornerShape(14.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Tu nombre", color = p.onCard, fontSize = 22.sp)
        OutlinedTextField(
            value = field,
            // While typing only the allowed characters stay; the capital of the first letter is only shown (see CapitalFirst).
            onValueChange = { edit ->
                val next = nameEdit(field, edit)
                // Only a change of the text is saved; a move of the cursor is not.
                if (next.text != field.text) onNameChange(next.text)
                field = next
            },
            singleLine = true,
            // The keyboard puts the first letter in capital; Settings.cleanName does it for every use of the name.
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            textStyle = TextStyle(fontSize = 24.sp, color = p.onCard),
            placeholder = { Text("Escriba su nombre o nick", color = p.onCard.copy(alpha = 0.6f), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 20.sp)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.onCard,
                unfocusedTextColor = p.onCard,
                cursorColor = p.onCard,
                focusedBorderColor = p.undo,
                unfocusedBorderColor = p.cardBorder,
            ),
            visualTransformation = CapitalFirst,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Solo letras y números, hasta ${Settings.NAME_MAX}", color = p.onCard, fontSize = 16.sp)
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
