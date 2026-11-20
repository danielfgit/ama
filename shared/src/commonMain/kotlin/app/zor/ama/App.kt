package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveException
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SettingsFormat
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource

/** The app picture (chess pieces on a 3x3 board). The desktop window also uses it as its icon. */
@Composable
fun appPicture(): Painter = painterResource(Res.drawable.presentation)

/**
 * Events that come from the platform. [exitRequested]: the desktop window asks to close. [received]: a file that the
 * player chose, or that another app gave to AMA ("Abrir con", Share). It is a function that reads the file, so [App]
 * runs it away from the main thread (GUIA.md section 8, "Abrir un fichero"). [App] handles them and clears them.
 * Both first ask to save if the open game has changes.
 */
class AppEvents {
    var exitRequested by mutableStateOf(false)
    var received by mutableStateOf<(() -> OpenedFile)?>(null)
}

/** Where leaving the game goes: back to the entry screen, out of the app, or to the game [game] that was received. */
internal sealed interface Leave {
    data object Home : Leave
    data object App : Leave
    class Open(val game: GameState) : Leave
}

/** What came of a received file: a game ready to open, or the message for the player. */
private sealed interface Received {
    class Opened(val game: GameState) : Received
    class Failed(val message: String) : Received
}

/** Reads a received file and checks it as a save. Not in the store, so the game starts as "never saved". */
private fun readReceived(read: () -> OpenedFile): Received =
    when (val file = runCatching(read).getOrElse { OpenedFile.Error(FILE_UNREADABLE) }) {
        is OpenedFile.Error -> Received.Failed(file.message)
        is OpenedFile.Text -> openSave(file.text)?.also { it.forgetSaved() }?.let(Received::Opened)
            ?: Received.Failed(NOT_A_GAME)
    }

/** Message when a file is not a game of AMA (GUIA.md section 8: a file that breaks the rules does not load). */
internal const val NOT_A_GAME = "Ese fichero no es una partida de AMA"

/**
 * The app: the main menu, the settings, or a game. [store] holds the saved game and [settingsStore] the settings, in
 * another file (GUIA.md section 10, improvement 25); [files] sends and opens games as files.
 * [onExit] closes the app (desktop only). [onLightModeChange] tells the platform the mode of the settings (Android
 * changes the status bar icons). [sounds] plays the sounds and the song (GUIA.md section 10, improvement 9). The open game survives turning the phone: it is kept as save text, so
 * the moves are not lost.
 */
@Composable
fun App(
    store: TextStore = remember { MemoryTextStore() },
    settingsStore: TextStore = remember { MemoryTextStore() },
    files: GameFiles = NoGameFiles,
    events: AppEvents = remember { AppEvents() },
    onExit: () -> Unit = {},
    onLightModeChange: (Boolean) -> Unit = {},
    sounds: SoundPlayer = SilentSoundPlayer,
) {
    MaterialTheme {
        val gameHolder = rememberSaveable(saver = GameStateSaver) { mutableStateOf(null) }
        var game by gameHolder
        val leavingHolder = rememberSaveable(saver = LeaveSaver) { mutableStateOf(null) }
        var leaving by leavingHolder
        // The "reemplazar" question is open (it follows "¿Guardar la partida?").
        var confirmingReplace by rememberSaveable { mutableStateOf(false) }
        // The open game comes from the saved game ("Continuar", or saved by the player), not from a new game or a file.
        var fromStore by rememberSaveable { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        var hasSave by remember { mutableStateOf(store.load() != null) }
        // A missing or broken settings file gives the defaults (SettingsFormat never fails).
        var settings by remember { mutableStateOf(SettingsFormat.decode(runCatching { settingsStore.load() }.getOrNull() ?: "")) }
        var showingSettings by rememberSaveable { mutableStateOf(false) }
        var settingsMessage by remember { mutableStateOf<String?>(null) }
        // Light or dark mode (GUIA.md section 10, improvement 13). Android changes the colour of the status bar icons.
        val palette = AmaPalettes.of(settings.lightMode)
        LaunchedEffect(settings.lightMode) { onLightModeChange(settings.lightMode) }
        // The song plays in the menu and the settings, not in a game, and only with Sound on.
        MenuMusic(sounds, enabled = settings.sound && game == null)
        val scope = rememberCoroutineScope()

        fun leave(where: Leave) {
            leaving = null
            confirmingReplace = false
            game = null
            when (where) {
                Leave.Home -> Unit
                Leave.App -> onExit()
                // Not in the store, so leaving it asks to save.
                is Leave.Open -> { game = where.game; fromStore = false; showingSettings = false }
            }
        }

        fun askToLeave(where: Leave) {
            val current = game
            if (current == null || !current.hasUnsavedChanges) leave(where) else leaving = where
        }

        LaunchedEffect(events.exitRequested) {
            if (events.exitRequested) {
                events.exitRequested = false
                askToLeave(Leave.App)
            }
        }
        LaunchedEffect(events.received) {
            val read = events.received ?: return@LaunchedEffect
            events.received = null
            // Own scope: this effect restarts when `received` changes, and the reading must finish.
            scope.launch {
                busy = true
                // Reading and the BFS of the save check block the thread, so they run in the background.
                val result = withContext(Dispatchers.Default) { readReceived(read) }
                busy = false
                when (result) {
                    is Received.Opened -> askToLeave(Leave.Open(result.game))
                    is Received.Failed -> game?.showError(result.message) ?: run { message = result.message }
                }
            }
        }

        CompositionLocalProvider(LocalAmaPalette provides palette) {
            val current = game
            if (current != null) {
                // The sounds of the game, only with Sound on. The setting is read when the sound is made.
                val soundOn by rememberUpdatedState(settings.sound)
                SideEffect { current.onSound = { if (soundOn) sounds.play(it) } }
                PlatformBackHandler(enabled = true) { askToLeave(Leave.Home) }
                GameContent(
                    current,
                    onBack = { askToLeave(Leave.Home) },
                    palette = palette,
                    onSend = {
                        if (!files.send(SaveFormat.encode(current.toSaved()))) current.showError("No se pudo enviar la partida")
                    },
                    settings = settings,
                )
            } else if (showingSettings) {
                SettingsScreen(
                    settings = settings,
                    message = settingsMessage,
                    onChange = { changed ->
                        settings = changed
                        // Saved at once (no "Guardar" button). If the file cannot be written, the option still works
                        // until the app closes.
                        settingsMessage = try {
                            settingsStore.save(SettingsFormat.encode(changed))
                            null
                        } catch (e: Exception) {
                            "No se pudieron guardar los ajustes"
                        }
                    },
                    onBack = {
                        showingSettings = false
                        settingsMessage = null
                    },
                )
            } else {
                // The presentation appears when the app starts and each time the player comes back (improvement 9).
                Box(modifier = Modifier.fillMaxSize().appear(Unit, settings.animations)) {
                MenuScreen(
                    hasSave = hasSave,
                    busy = busy,
                    message = message,
                    onNew = {
                        message = null
                        busy = true
                        scope.launch {
                            // Generating blocks the thread (about 150 ms on a phone).
                            game = withContext(Dispatchers.Default) {
                                GameState(GameSession.start(GameGenerator.generate(Random.nextLong())))
                            }
                            fromStore = false
                            busy = false
                        }
                    },
                    onContinue = {
                        message = null
                        busy = true
                        scope.launch {
                            val text = store.load()
                            val loaded = withContext(Dispatchers.Default) { text?.let(::openSave) }
                            if (loaded == null) {
                                message = "La partida guardada no se puede abrir"
                            } else {
                                game = loaded
                                fromStore = true
                            }
                            busy = false
                        }
                    },
                    onOpenFile = {
                        message = null
                        files.open()
                    },
                    onSettings = {
                        message = null
                        showingSettings = true
                    },
                )
                }
            }
            val where = leaving
            if (current != null && where != null) {
                fun save() {
                    try {
                        val saved = current.toSaved()
                        store.save(SaveFormat.encode(saved))
                        current.markSaved(saved)
                        hasSave = true
                        fromStore = true
                        leave(where)
                    } catch (e: Exception) {
                        leaving = null
                        confirmingReplace = false
                        current.showError("No se pudo guardar la partida")
                    }
                }
                if (confirmingReplace) {
                    ConfirmDialog(
                        title = "Ya tienes otra partida guardada. Si guardas esta, se pierde la otra.",
                        confirm = "Guardar y reemplazar",
                        onConfirm = ::save,
                        onDiscard = { leave(where) },
                        onStay = { leaving = null; confirmingReplace = false },
                    )
                } else {
                    ConfirmDialog(
                        title = "¿Guardar la partida antes de salir?",
                        confirm = "Guardar",
                        onConfirm = { if (saveReplacesOther(hasSave, fromStore)) confirmingReplace = true else save() },
                        onDiscard = { leave(where) },
                        onStay = { leaving = null },
                    )
                }
            }
        }
    }
}

/** Reads a save and resumes it (GUIA.md section 8). Null if the text is not a valid save. It runs the BFS. */
internal fun openSave(text: String): GameState? = try {
    val saved = SaveFormat.decode(text)
    GameState(GameSession.resume(saved), saved = saved)
} catch (e: SaveException) {
    null
}

private const val SUMMARY_OPEN = "summary"

/**
 * Keeps the open game when the phone turns or Android stops the app: the save text of the game, the save text of
 * the last saved progress (empty when it was never saved) and whether the final summary is open.
 */
internal val GameStateSaver = Saver<MutableState<GameState?>, List<String>>(
    save = { holder ->
        val game = holder.value ?: return@Saver emptyList()
        listOf(
            SaveFormat.encode(game.toSaved()),
            game.lastSaved?.let(SaveFormat::encode) ?: "",
            if (game.showingSummary) SUMMARY_OPEN else "",
        )
    },
    restore = { texts ->
        val game = texts.firstOrNull()?.let(::openSave)
        if (game != null) {
            val last = texts.getOrNull(1)?.takeIf { it.isNotEmpty() }?.let { runCatching { SaveFormat.decode(it) }.getOrNull() }
            if (last != null) game.markSaved(last) else game.forgetSaved()
            if (texts.getOrNull(2) == SUMMARY_OPEN) game.openSummary()
        }
        mutableStateOf(game)
    },
)

/**
 * Keeps the question "¿Guardar la partida?" and where it goes when the phone turns. A received game that waits to
 * open is kept as save text, like the open game.
 */
internal val LeaveSaver = Saver<MutableState<Leave?>, List<String>>(
    save = { holder ->
        when (val where = holder.value) {
            null -> emptyList()
            Leave.Home -> listOf("home")
            Leave.App -> listOf("app")
            is Leave.Open -> listOf("open", SaveFormat.encode(where.game.toSaved()))
        }
    },
    restore = { texts ->
        val where: Leave? = when (texts.firstOrNull()) {
            "home" -> Leave.Home
            "app" -> Leave.App
            "open" -> texts.getOrNull(1)?.let(::openSave)?.also { it.forgetSaved() }?.let { Leave.Open(it) }
            else -> null
        }
        mutableStateOf(where)
    },
)

/**
 * Saving replaces the only saved game (GUIA.md section 8). It warns first if there is a saved game and the open one
 * does not come from it ([fromStore] is false: a new game, or a game from a file).
 */
internal fun saveReplacesOther(hasSave: Boolean, fromStore: Boolean): Boolean = hasSave && !fromStore

/**
 * "¿Guardar la partida?" when leaving a game with changes, and the warning before replacing the other saved game
 * (GUIA.md section 8). Big buttons, one per line.
 */
@Composable
private fun ConfirmDialog(title: String, confirm: String, onConfirm: () -> Unit, onDiscard: () -> Unit, onStay: () -> Unit) {
    val p = LocalAmaPalette.current
    Dialog(onDismissRequest = onStay) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .background(p.banner, RoundedCornerShape(20.dp))
                .border(2.dp, p.cardBorder, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                title,
                color = p.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            AmaButton(confirm, onConfirm, p.back, p.onBack, Modifier.fillMaxWidth())
            AmaButton("No guardar", onDiscard, p.undo, p.onUndo, Modifier.fillMaxWidth())
            AmaButton("Seguir jugando", onStay, p.hint, p.onHint, Modifier.fillMaxWidth())
        }
    }
}
