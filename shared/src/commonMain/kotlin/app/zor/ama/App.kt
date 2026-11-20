package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveException
import app.zor.ama.core.SaveFormat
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
private sealed interface Leave {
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
 * The app: the entry screen, or a game. [store] holds the saved game; [files] sends and opens games as files.
 * [onExit] closes the app (desktop only). The open game survives turning the phone: it is kept as save text, so
 * the moves are not lost.
 */
@Composable
fun App(
    store: GameStore = remember { MemoryGameStore() },
    files: GameFiles = NoGameFiles,
    events: AppEvents = remember { AppEvents() },
    onExit: () -> Unit = {},
) {
    MaterialTheme {
        val palette = AmaPalettes.Noche
        val gameHolder = rememberSaveable(saver = GameStateSaver) { mutableStateOf(null) }
        var game by gameHolder
        var leaving by remember { mutableStateOf<Leave?>(null) }
        var busy by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        var hasSave by remember { mutableStateOf(store.load() != null) }
        val scope = rememberCoroutineScope()

        fun leave(where: Leave) {
            leaving = null
            game = null
            when (where) {
                Leave.Home -> Unit
                Leave.App -> onExit()
                // Not in the store, so leaving it asks to save.
                is Leave.Open -> game = where.game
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
                PlatformBackHandler(enabled = true) { askToLeave(Leave.Home) }
                GameContent(
                    current,
                    onBack = { askToLeave(Leave.Home) },
                    palette = palette,
                    onSend = {
                        if (!files.send(SaveFormat.encode(current.toSaved()))) current.showError("No se pudo enviar la partida")
                    },
                )
            } else {
                PresentationScreen(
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
                            busy = false
                        }
                    },
                    onContinue = {
                        message = null
                        busy = true
                        scope.launch {
                            val text = store.load()
                            val loaded = withContext(Dispatchers.Default) { text?.let(::openSave) }
                            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
                            busy = false
                        }
                    },
                    onOpenFile = {
                        message = null
                        files.open()
                    },
                )
            }
            val where = leaving
            if (current != null && where != null) {
                SaveDialog(
                    onSave = {
                        try {
                            val saved = current.toSaved()
                            store.save(SaveFormat.encode(saved))
                            current.markSaved(saved)
                            hasSave = true
                            leave(where)
                        } catch (e: Exception) {
                            leaving = null
                            current.showError("No se pudo guardar la partida")
                        }
                    },
                    onDiscard = { leave(where) },
                    onStay = { leaving = null },
                )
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

/**
 * Keeps the open game when the phone turns or Android stops the app: the save text of the game and of the last
 * saved progress (empty when it was never saved).
 */
private val GameStateSaver = Saver<MutableState<GameState?>, List<String>>(
    save = { holder ->
        val game = holder.value ?: return@Saver emptyList()
        listOf(SaveFormat.encode(game.toSaved()), game.lastSaved?.let(SaveFormat::encode) ?: "")
    },
    restore = { texts ->
        val game = texts.firstOrNull()?.let(::openSave)
        if (game != null) {
            val last = texts.getOrNull(1)?.takeIf { it.isNotEmpty() }?.let { runCatching { SaveFormat.decode(it) }.getOrNull() }
            if (last != null) game.markSaved(last) else game.forgetSaved()
        }
        mutableStateOf(game)
    },
)

@Composable
private fun PresentationScreen(
    hasSave: Boolean,
    busy: Boolean,
    message: String?,
    onNew: () -> Unit,
    onContinue: () -> Unit,
    onOpenFile: () -> Unit,
) {
    val palette = LocalAmaPalette.current
    Column(
        modifier = Modifier
            .background(palette.background)
            .safeContentPadding()
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = appPicture(),
            contentDescription = "Ajedrez Maestro y Aprendiz",
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(1f, fill = false).padding(24.dp).widthIn(max = 480.dp),
        )
        if (message != null) {
            Text(message, color = palette.onBackground, fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
        }
        val buttons = Modifier.fillMaxWidth(0.7f).widthIn(max = 420.dp).padding(bottom = 16.dp)
        if (hasSave) AmaButton("Continuar", onContinue, palette.back, palette.onBack, buttons, enabled = !busy)
        AmaButton(
            if (hasSave) "Nueva partida" else "Jugar",
            onNew,
            if (hasSave) palette.undo else palette.back,
            if (hasSave) palette.onUndo else palette.onBack,
            buttons,
            enabled = !busy,
        )
        AmaButton("Abrir partida", onOpenFile, palette.card, palette.onCard, buttons, enabled = !busy, height = 52.dp)
    }
}

/** "¿Guardar la partida?" when leaving a game with changes (GUIA.md section 8). Big buttons, one per line. */
@Composable
private fun SaveDialog(onSave: () -> Unit, onDiscard: () -> Unit, onStay: () -> Unit) {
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
                "¿Guardar la partida antes de salir?",
                color = p.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            AmaButton("Guardar", onSave, p.back, p.onBack, Modifier.fillMaxWidth())
            AmaButton("No guardar", onDiscard, p.undo, p.onUndo, Modifier.fillMaxWidth())
            AmaButton("Seguir jugando", onStay, p.hint, p.onHint, Modifier.fillMaxWidth())
        }
    }
}
