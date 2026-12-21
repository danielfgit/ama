package app.zor.ama

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.key
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.em
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import app.zor.ama.core.BoardShape
import app.zor.ama.core.Difficulty
import app.zor.ama.core.Journey
import app.zor.ama.core.JourneyText
import app.zor.ama.core.Settings
import app.zor.ama.core.TimeLimit

/** The player options for the screens of a game. [App] provides them; previews and tests get the defaults. */
val LocalSettings = compositionLocalOf { Settings() }

/**
 * The settings screen (GUIA.md section 10, improvement 25): three tabs, the rows of the chosen one and "Volver". Each
 * change is saved at once through [onChange]; there is no "Guardar" button. [message] shows an error, for example when
 * saving fails. [showVibration] shows the option to vibrate, only where the device can.
 */
@Composable
fun SettingsScreen(
    settings: Settings,
    message: String?,
    onChange: (Settings) -> Unit,
    onBack: () -> Unit,
    showVibration: Boolean = false,
    journey: Journey = Journey(0),
    tab: SettingsTab = SettingsTab.GAME,
    onTab: (SettingsTab) -> Unit = {},
    onAdvanced: () -> Unit = {},
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    val focus = LocalFocusManager.current
    // Each tab keeps its own place in the list.
    val scrolls = SettingsTab.entries.map { rememberScrollState() }
    val select = { chosen: SettingsTab ->
        focus.clearFocus() // The keyboard of "Tu nombre" does not stay on another tab.
        onTab(chosen)
    }
    BoxWithConstraints(Modifier.amaBackground(p).fillMaxSize()) {
        // A phone on its side: the title and the tabs go in one row and move with the list, to leave room for it.
        // The height is read outside the insets, so opening the keyboard does not change the layout.
        val short = maxHeight < 480.dp
        val header = @Composable {
            // A double tap opens the advanced screen (GUIA.md section 10, improvement 25). It has no button: it is for the author.
            val title = @Composable {
                Text(
                    "Ajustes",
                    color = p.bannerTitle,
                    fontFamily = AmaFonts.title(),
                    fontSize = if (short) 24.sp else 32.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.pointerInput(onAdvanced) { detectTapGestures(onDoubleTap = { onAdvanced() }) },
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (short) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        title()
                        TabBar(tab, select, iconAbove = false, modifier = Modifier.weight(1f))
                    }
                } else {
                    title()
                    TabBar(tab, select, iconAbove = true, modifier = Modifier.fillMaxWidth())
                }
                // Next to the tabs, so it is in sight wherever the list is.
                if (message != null) Text(message, color = p.onBackground, fontSize = 20.sp)
            }
        }
        Column(
            modifier = Modifier.safeDrawingPadding().fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!short) {
                Spacer(Modifier.height(16.dp))
                header()
            }
            // The content of each tab is new, so no switch or field passes from one tab to another.
            key(tab) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().amaVerticalScroll(scrolls[tab.ordinal]).padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (short) header()
                    val rows = Modifier.fillMaxWidth().widthIn(max = 640.dp)
                    // A locked variant shows as its default; the saved settings keep what they had (improvement 32).
                    val open = journey.copy(openAll = journey.openAll || settings.unlockAll)
                    val shown = settings.allowedBy(open)
                    for (row in settingsRows(tab, shown, showVibration)) {
                        SettingsRowView(row, settings, shown, variantOf(row)?.let { JourneyText.locked(open, it) }, onChange, rows)
                    }
                    Spacer(Modifier.heightIn(min = 8.dp))
                    AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp))
                }
            }
        }
    }
}

/** The control of one row of the settings. */
@Composable
private fun SettingsRowView(row: SettingsRow, settings: Settings, shown: Settings, locked: String?, onChange: (Settings) -> Unit, modifier: Modifier) {
    @Composable
    fun switch(checked: Boolean, change: (Boolean) -> Settings) =
        SettingRow(row, checked, { onChange(change(it)) }, modifier, locked ?: rowHelp(row, shown), enabled = locked == null)

    when (row) {
        SettingsRow.BOARD -> ChoiceRow(row, listOf(3, 4), shown.boardSize, { BoardShape.of(it).toString() }, { onChange(settings.copy(boardSize = it)) }, modifier, locked) { it == 4 }
        SettingsRow.PIECES -> ChoiceRow(row, listOf(5, 6), shown.pieceCount, { it.toString() }, { onChange(settings.copy(pieceCount = it)) }, modifier, locked) { it == 6 }
        SettingsRow.HOLES -> ChoiceRow(row, listOf(0, 1, 2), shown.holes, { it.toString() }, { onChange(settings.copy(holes = it)) }, modifier, locked) { it > 0 }
        SettingsRow.DIFFICULTY -> DifficultyRow(settings.difficulty, { onChange(withDifficulty(settings, it)) }, modifier)
        SettingsRow.CUSTOM -> switch(settings.custom) { withCustom(settings, it) }
        SettingsRow.CHALLENGES -> StepperRow(
            value = settings.challengeCount,
            max = settings.difficulty.maxChallenges,
            onChange = { onChange(settings.copy(challengeCount = stepChallengeCount(settings.challengeCount, it, settings.difficulty.maxChallenges))) },
            modifier = modifier,
        )
        SettingsRow.TIME -> switch(settings.timeLimitOn) { settings.copy(timeLimitOn = it) }
        SettingsRow.PACE -> TimeLevelRow(settings.timeLimit, { onChange(settings.copy(timeLimit = it)) }, modifier)
        SettingsRow.PAWNS -> switch(shown.pawns) { settings.copy(pawns = it) }
        SettingsRow.BLIND -> switch(shown.blind) { settings.copy(blind = it) }
        SettingsRow.SOFT_HINT -> switch(settings.softHint) { settings.copy(softHint = it) }
        // Improvement 8: on means the next game shows the explanation in 3 steps.
        SettingsRow.EXPLANATION -> switch(!settings.tutorialSeen) { settings.copy(tutorialSeen = !it) }
        SettingsRow.NAME -> NameRow(settings.playerName, { onChange(settings.copy(playerName = it)) }, modifier)
        SettingsRow.MARK_PLACED -> switch(settings.markPlaced) { settings.copy(markPlaced = it) }
        SettingsRow.MINIMUM -> switch(settings.showMinimum) { settings.copy(showMinimum = it) }
        SettingsRow.MOVES_LEFT -> switch(settings.showMovesLeft) { settings.copy(showMovesLeft = it) }
        SettingsRow.SOUND -> switch(settings.sound) { settings.copy(sound = it) }
        SettingsRow.ANIMATIONS -> switch(settings.animations) { settings.copy(animations = it) }
        SettingsRow.VIBRATION -> switch(settings.vibration) { settings.copy(vibration = it) }
        SettingsRow.LIGHT_MODE -> switch(settings.lightMode) { settings.copy(lightMode = it) }
        SettingsRow.HIGH_CONTRAST -> switch(settings.highContrast) { settings.copy(highContrast = it) }
    }
}

/**
 * The three tabs as big buttons with an icon and a word. The chosen one is gold and has a thick border, so the colour
 * is not the only sign. The word shrinks instead of being cut on a narrow phone.
 */
@Composable
private fun TabBar(selected: SettingsTab, onSelect: (SettingsTab) -> Unit, iconAbove: Boolean, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(14.dp)
    // The line of every word has the same height, so the three tabs stay level when one word shrinks more than the others.
    val wordHeight = with(LocalDensity.current) { 28.sp.toDp() }
    Row(modifier = modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (tab in SettingsTab.entries) {
            val chosen = tab == selected
            val ink = if (chosen) p.onBack else p.onUndo
            val box = Modifier
                .weight(1f)
                .clip(shape)
                .background(if (chosen) p.back else p.undo)
                .then(if (chosen) Modifier.border(4.dp, p.onBackground, shape) else Modifier)
                .selectable(selected = chosen, role = Role.Tab, onClick = { onSelect(tab) })
                .heightIn(min = if (iconAbove) 76.dp else 56.dp)
                .padding(6.dp)
            val icon = @Composable { Canvas(Modifier.size(32.dp)) { drawTabIcon(tab, ink) } }
            val word = @Composable { modifier: Modifier ->
                Text(
                    tab.title,
                    modifier = modifier.height(wordHeight).wrapContentHeight(),
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    // Relative to the size of the letter: the fixed line height of the theme would not shrink with it.
                    lineHeight = 1.3.em,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 20.sp),
                )
            }
            if (iconAbove) {
                Column(box, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    icon()
                    word(Modifier)
                }
            } else {
                Row(box, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    icon()
                    Spacer(Modifier.width(6.dp))
                    word(Modifier.weight(1f, fill = false))
                }
            }
        }
    }
}

/** The card of a row: the background and the border. */
@Composable
private fun Modifier.card(): Modifier {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(14.dp)
    return amaCard(p, shape)
}

/**
 * The icon, the short title and the help line of a row. The icon has no description: the title says the same.
 * [help] is false when the row shows that line in another place.
 */
@Composable
private fun RowLabel(row: SettingsRow, modifier: Modifier = Modifier, help: Boolean = true, helpText: String = row.help, ink: Color = LocalAmaPalette.current.onCard) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(36.dp)) { drawRowIcon(row, ink) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                row.title,
                color = ink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 24.sp),
            )
            if (help) Text(helpText, color = ink, fontSize = 17.sp)
        }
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
        modifier = modifier.card().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowLabel(SettingsRow.DIFFICULTY)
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

/**
 * The number of challenges, with a big "−" and a big "+" and the number between them, under the title: a narrow phone
 * has no room for both in one line. [onChange] gets -1 or +1.
 */
@Composable
private fun StepperRow(value: Int, max: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier.card().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowLabel(SettingsRow.CHALLENGES)
        Row(
            modifier = Modifier.align(Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AmaButton("−", { onChange(-1) }, p.undo, p.onUndo, Modifier.width(72.dp), enabled = value > 1, height = 56.dp, fontSize = 30.sp, horizontalPadding = 0.dp)
            Text(value.toString(), color = p.onCard, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(56.dp))
            AmaButton("+", { onChange(+1) }, p.undo, p.onUndo, Modifier.width(72.dp), enabled = value < max, height = 56.dp, fontSize = 30.sp, horizontalPadding = 0.dp)
        }
    }
}

/**
 * A row with a few big buttons to choose one value. The chosen one is gold and has a thick border. With [locked], the
 * stars still needed, the options that [needsPrize] picks are off and the line shows under them (improvement 32).
 */
@Composable
private fun <T> ChoiceRow(
    row: SettingsRow,
    options: List<T>,
    selected: T,
    text: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    locked: String? = null,
    needsPrize: (T) -> Boolean = { false },
) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier.card().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowLabel(row)
        Row(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in options) {
                val chosen = option == selected
                val off = locked != null && needsPrize(option)
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (off) p.disabled else if (chosen) p.back else p.undo)
                        .then(if (chosen) Modifier.border(4.dp, p.onCard, shape) else Modifier)
                        .selectable(selected = chosen, enabled = !off, role = Role.RadioButton, onClick = { onSelect(option) })
                        .then(if (off) Modifier.semantics { stateDescription = JourneyText.lockedState(locked) } else Modifier)
                        .heightIn(min = 56.dp)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val ink = if (off) p.onDisabled else if (chosen) p.onBack else p.onUndo
                    Text(text(option), color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        if (locked != null) Text(locked, color = p.onCard, fontSize = 17.sp)
    }
}

/** The three levels of the time limit: "Relajado", "Normal" and "Difícil". The chosen one is gold. */
@Composable
private fun TimeLevelRow(selected: TimeLimit, onSelect: (TimeLimit) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    Column(
        modifier = modifier.card().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowLabel(SettingsRow.PACE)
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
    // The field is built again when the player comes back to the tab: the cursor goes after the name.
    var field by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    Column(
        modifier = modifier.card().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The rule of the name goes under the field (GUIA.md section 10, improvement 25).
        RowLabel(SettingsRow.NAME, help = false)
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
            modifier = Modifier.fillMaxWidth().arrowsLeaveField(),
        )
        Text(SettingsRow.NAME.help, color = p.onCard, fontSize = 16.sp)
    }
}

/**
 * One switch: the label on the left and a big switch on the right. The whole row is the touch area, so elderly players
 * do not need to hit the switch itself.
 */
@Composable
private fun SettingRow(
    row: SettingsRow,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    helpText: String = row.help,
    enabled: Boolean = true,
) {
    val p = LocalAmaPalette.current
    // A locked row has no card, only a dim border: its help line says the stars still needed (improvement 32).
    val ink = if (enabled) p.onCard else p.onBackground
    Row(
        modifier = modifier
            .heightIn(min = 80.dp)
            .then(if (enabled) Modifier.card() else Modifier.border(2.dp, p.onDisabled, RoundedCornerShape(14.dp)))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .then(if (enabled) Modifier else Modifier.semantics { stateDescription = "Bloqueado" })
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowLabel(row, Modifier.weight(1f), helpText = helpText, ink = ink)
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            // The row handles the touch; the switch only shows the state.
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.scale(1.4f).padding(horizontal = 8.dp),
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onHint,
                checkedTrackColor = p.hint,
                uncheckedThumbColor = p.onDisabled,
                uncheckedTrackColor = p.disabled,
                disabledUncheckedThumbColor = p.onDisabled,
                disabledUncheckedTrackColor = p.disabled,
            ),
        )
    }
}
