package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import app.zor.ama.core.Comparison
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveException
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.compare
import app.zor.ama.core.SavedGame
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.StatsFormat
import app.zor.ama.core.StatsRecord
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
 */
class AppEvents {
    var exitRequested by mutableStateOf(false)
    var received by mutableStateOf<(() -> OpenedFile)?>(null)
}

/** What came of a received file: a game ready to open, or the message for the player. */
private sealed interface Received {
    class Opened(val game: GameState) : Received
    class Failed(val message: String) : Received
}

/** Reads a received file and checks it as a save. The game gets an id of its own: it is a new game of the library. */
private fun readReceived(read: () -> OpenedFile): Received =
    when (val file = runCatching(read).getOrElse { OpenedFile.Error(FILE_UNREADABLE) }) {
        is OpenedFile.Error -> Received.Failed(file.message)
        is OpenedFile.Text -> openSave(file.text, newGameId())?.let(Received::Opened) ?: Received.Failed(NOT_A_GAME)
    }

/** Message when a file is not a game of AMA (GUIA.md section 8: a file that breaks the rules does not load). */
internal const val NOT_A_GAME = "Ese fichero no es una partida de AMA"

/** The screens that are not a game. A game, when there is one, is shown instead of them. */
internal enum class Screen { MENU, SETTINGS, LIBRARY, STATS, MEDALS, REPLAY }

/**
 * The app: the main menu, the settings, or a game. [library] holds the saved games (GUIA.md section 8, Mis partidas);
 * [legacyStore] is the only saved game of version 1.3 or older, which moves to the library the first time. [settingsStore]
 * holds the settings, in another file (GUIA.md section 10, improvement 25), and [statsStore] the statistics (improvement 21), in
 * a third one; [files] sends and opens games as files.
 * [onExit] closes the app (desktop only). [onLightModeChange] tells the platform the mode of the settings (Android
 * changes the status bar icons). [sounds] plays the sounds and the song (improvement 9). [haptics] vibrates the phone
 * (improvement 20).
 *
 * A game is saved after every change (improvement 24), so leaving never asks. The open game survives turning the
 * phone: it is kept as save text, so the moves are not lost.
 */
@Composable
fun App(
    library: GameLibrary = remember { MemoryGameLibrary() },
    legacyStore: TextStore = remember { MemoryTextStore() },
    settingsStore: TextStore = remember { MemoryTextStore() },
    statsStore: TextStore = remember { MemoryTextStore() },
    files: GameFiles = NoGameFiles,
    events: AppEvents = remember { AppEvents() },
    onExit: () -> Unit = {},
    onLightModeChange: (Boolean) -> Unit = {},
    sounds: SoundPlayer = SilentSoundPlayer,
    haptics: Haptics = NoHaptics,
) {
    MaterialTheme {
        val gameHolder = rememberSaveable(saver = GameStateSaver) { mutableStateOf(null) }
        var game by gameHolder
        var screenName by rememberSaveable { mutableStateOf(Screen.MENU.name) }
        val screen = Screen.valueOf(screenName)
        var busy by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        // Grows with every save or delete of a game, so what depends on the library is read again.
        var libraryVersion by remember { mutableIntStateOf(0) }
        // The cards of Mis partidas, null while they are being read (GUIA.md section 10, improvement 3).
        var cards by remember { mutableStateOf<List<LibraryCard>?>(null) }
        // The game being viewed (improvement 4): its id survives turning the phone and the game is read again from it.
        var replayId by rememberSaveable { mutableStateOf<String?>(null) }
        var replaySaved by remember { mutableStateOf<SavedGame?>(null) }
        // The game that "Continuar" opens: the newest that is not finished (GUIA.md section 8).
        var continueId by remember { mutableStateOf(runCatching { latestUnfinished(library)?.id }.getOrNull()) }
        // A missing or broken settings file gives the defaults (SettingsFormat never fails).
        var settings by remember { mutableStateOf(SettingsFormat.decode(runCatching { settingsStore.load() }.getOrNull() ?: "")) }
        // The statistics of the finished games (improvement 21). A missing or broken file gives none.
        var stats by remember { mutableStateOf(StatsFormat.decode(runCatching { statsStore.load() }.getOrNull() ?: "")) }
        // The two games being compared (GUIA.md section 10, improvement 5), as `comparisonKey`. It survives turning the phone.
        var compareKey by rememberSaveable { mutableStateOf<String?>(null) }
        var comparison by remember { mutableStateOf<Comparison?>(null) }
        // The game the open summary can be compared with, or null.
        var opponentId by remember { mutableStateOf<String?>(null) }
        var settingsMessage by remember { mutableStateOf<String?>(null) }
        // Light or dark mode (GUIA.md section 10, improvement 13). Android changes the colour of the status bar icons.
        val palette = AmaPalettes.of(settings.lightMode, settings.highContrast)
        // High contrast is black, so the icons of the status bar are light (improvement 20).
        LaunchedEffect(settings.lightMode, settings.highContrast) { onLightModeChange(isLightBackground(settings.lightMode, settings.highContrast)) }
        // The song plays in the menu and the settings, not in a game, and only with Sound on.
        MenuMusic(sounds, enabled = settings.sound && game == null)
        val scope = rememberCoroutineScope()

        // The game of version 1.3 or older moves to the library the first time (GUIA.md section 8).
        LaunchedEffect(Unit) {
            if (withContext(Dispatchers.Default) { migrateLegacy(legacyStore, library) }) libraryVersion++
        }
        LaunchedEffect(libraryVersion, game == null) {
            if (game == null) continueId = withContext(Dispatchers.Default) { runCatching { latestUnfinished(library)?.id }.getOrNull() }
        }

        LaunchedEffect(libraryVersion, game == null, screen) {
            if (game == null && screen == Screen.LIBRARY) {
                cards = withContext(Dispatchers.Default) {
                    runCatching { libraryCards(libraryRows(library)) }.getOrDefault(emptyList())
                }
            }
        }

        LaunchedEffect(compareKey) {
            val key = compareKey
            comparison = null
            if (key == null) return@LaunchedEffect
            val result = withContext(Dispatchers.Default) {
                runCatching {
                    parseComparisonKey(key)?.let { (a, b) ->
                        val first = library.load(a)?.let(SaveFormat::decode)
                        val second = library.load(b)?.let(SaveFormat::decode)
                        if (first != null && second != null) compare(first, second) else null
                    }
                }.getOrNull()
            }
            if (result != null) comparison = result else {
                compareKey = null
                val text = "No se pueden comparar esas partidas"
                game?.showError(text) ?: run { message = text }
            }
        }
        LaunchedEffect(game?.id, game?.showingSummary, libraryVersion) {
            val g = game
            opponentId = if (g != null && g.showingSummary && g.finished) {
                withContext(Dispatchers.Default) { runCatching { findOpponent(libraryRows(library), g.id, g.toSaved())?.id }.getOrNull() }
            } else null
        }
        LaunchedEffect(replayId, screen) {
            if (screen == Screen.REPLAY && game == null) {
                val id = replayId
                // The BFS of restore runs here, away from the main thread. A game that does not restore is not viewed.
                replaySaved = withContext(Dispatchers.Default) {
                    runCatching { id?.let { library.load(it) }?.let { SaveFormat.decode(it).also(SaveFormat::restore) } }.getOrNull()
                }
                if (replaySaved == null) {
                    message = "No se pueden ver las jugadas de esa partida"
                    screenName = Screen.LIBRARY.name
                }
            }
        }

        /** Starts a new game with the challenges of [saved] (GUIA.md section 10, improvement 4: "Jugar otra vez"). */
        fun startAgain(saved: SavedGame, from: Screen? = null) {
            message = null
            busy = true
            scope.launch {
                // The restore runs the BFS, so it is away from the main thread.
                val again = withContext(Dispatchers.Default) { runCatching { playAgain(saved, newGameId(), playerNameOf(settings)) }.getOrNull() }
                if (again == null) message = "No se puede empezar otra vez esa partida" else {
                    if (from != null) screenName = from.name
                    game = again
                }
                busy = false
            }
        }

        /**
         * Sends [saved] as a challenge (GUIA.md section 10, improvement 5). Without a name in the settings it only tells
         * the player to write one. [tell] shows the notice where the player is.
         */
        fun sendChallenge(saved: SavedGame, tell: (String) -> Unit) {
            val text = challengeText(saved, settings.playerName)
            if (text == null) tell(NEED_NAME_TO_CHALLENGE) else if (!files.send(text)) tell("No se pudo enviar el desafío")
        }

        /**
         * Saves the game after a change (GUIA.md section 10, improvement 24). A game with no events is not saved, unless
         * [force] (a received game is saved when it arrives). A game whose text is the one already in the library is
         * not written again, so looking at an old game does not change its date.
         */
        fun saveGame(g: GameState, force: Boolean = false) {
            if (!force && !g.hasEvents) return
            try {
                val text = SaveFormat.encode(g.toSaved())
                if (text == g.lastSavedText) return
                library.save(g.id, text)
                g.lastSavedText = text
                libraryVersion++
            } catch (e: Exception) {
                g.showError("No se pudo guardar la partida")
            }
        }

        /** A move finished the game: it goes into the statistics once (GUIA.md section 10, improvement 21). */
        fun recordFinished(g: GameState) {
            // A game lost before the first event is not saved (GUIA.md section 8), so it is not counted either.
            if (g.lost && !g.hasEvents) return
            // The day it ended decides if a daily challenge counts for the streaks (improvement 11).
            val record = StatsRecord.of(g.id, g.toSaved(), nowMillis(), runCatching { today() }.getOrNull()) ?: return
            val updated = stats.add(record)
            if (updated === stats) return
            stats = updated
            try {
                statsStore.save(StatsFormat.encode(updated))
            } catch (e: Exception) {
                g.showError("No se pudieron guardar las estadísticas")
            }
        }

        LaunchedEffect(events.exitRequested) {
            if (events.exitRequested) {
                events.exitRequested = false
                game?.stopClock() // Adds the running time and saves.
                onExit()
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
                    // A received game is one more game of the library. The open game is already saved.
                    // Who opens a challenge puts their name on it (GUIA.md section 10, improvement 5).
                    is Received.Opened -> { playerNameOf(settings)?.let(result.game::claimPlayer); saveGame(result.game, force = true); screenName = Screen.MENU.name; game = result.game }
                    is Received.Failed -> game?.showError(result.message) ?: run { message = result.message }
                }
            }
        }

        CompositionLocalProvider(LocalAmaPalette provides palette) {
            val current = game
            val shownComparison = comparison
            if (compareKey != null) {
                if (shownComparison != null) ComparisonScreen(shownComparison, onBack = { compareKey = null })
                else Box(modifier = Modifier.fillMaxSize().background(palette.background))
            } else if (current != null) {
                // The sounds of the game, only with Sound on. The setting is read when the sound is made.
                val soundOn by rememberUpdatedState(settings.sound)
                val vibrationOn by rememberUpdatedState(settings.vibration)
                SideEffect {
                    current.onSound = { if (soundOn) sounds.play(it) }
                    current.onHaptic = { if (vibrationOn) haptics.vibrate() }
                    current.onSave = { saveGame(current) }
                    current.onFinished = { recordFinished(current) }
                }
                PlatformBackHandler(enabled = true) { game = null }
                GameContent(
                    current,
                    onBack = { game = null },
                    palette = palette,
                    onSend = {
                        if (!files.send(SaveFormat.encode(current.toSaved()))) current.showError("No se pudo enviar la partida")
                    },
                    onShareResult = files::shareText,
                    onAgain = { startAgain(current.toSaved()) },
                    onChallenge = { sendChallenge(current.toSaved(), current::showError) },
                    onCompare = opponentId?.let { other -> { compareKey = comparisonKey(current.id, other) } },
                    settings = settings,
                    newMedals = stats.medalsEarnedBy(current.id).sortedBy { it.ordinal },
                )
            } else if (screen == Screen.SETTINGS) {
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
                        screenName = Screen.MENU.name
                        settingsMessage = null
                    },
                    showVibration = haptics.available,
                )
            } else if (screen == Screen.LIBRARY) {
                LibraryScreen(
                    cards = cards,
                    busy = busy,
                    message = message,
                    onOpen = { id ->
                        message = null
                        busy = true
                        scope.launch {
                            val loaded = withContext(Dispatchers.Default) { library.load(id)?.let { openSave(it, id, onDisk = true) } }
                            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
                            busy = false
                        }
                    },
                    onView = { id ->
                        message = null
                        replaySaved = null
                        replayId = id
                        screenName = Screen.REPLAY.name
                    },
                    onAgain = { id ->
                        message = null
                        busy = true
                        scope.launch {
                            val saved = withContext(Dispatchers.Default) {
                                runCatching { library.load(id)?.let(SaveFormat::decode) }.getOrNull()
                            }
                            busy = false
                            if (saved == null) message = "La partida guardada no se puede abrir" else startAgain(saved)
                        }
                    },
                    onCompare = { a, b ->
                        message = null
                        compareKey = comparisonKey(a, b)
                    },
                    onChallenge = { id ->
                        message = null
                        val saved = runCatching { library.load(id)?.let(SaveFormat::decode) }.getOrNull()
                        if (saved == null) message = "La partida guardada no se puede abrir" else sendChallenge(saved) { message = it }
                    },
                    onSend = { id ->
                        message = null
                        val text = library.load(id)
                        if (text == null || !files.send(text)) message = "No se pudo enviar la partida"
                    },
                    onDelete = { id ->
                        message = null
                        library.delete(id)
                        libraryVersion++
                    },
                    onStats = {
                        message = null
                        screenName = Screen.STATS.name
                    },
                    onMedals = {
                        message = null
                        screenName = Screen.MEDALS.name
                    },
                    onOpenFile = {
                        message = null
                        files.open()
                    },
                    onBack = {
                        message = null
                        screenName = Screen.MENU.name
                    },
                )
            } else if (screen == Screen.REPLAY) {
                val viewed = replaySaved
                if (viewed != null) {
                    ReplayScreen(
                        viewed,
                        animations = settings.animations,
                        onBack = { replaySaved = null; replayId = null; screenName = Screen.LIBRARY.name },
                        onAgain = { replaySaved = null; replayId = null; startAgain(viewed, from = Screen.LIBRARY) },
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(palette.background))
                }
            } else if (screen == Screen.STATS) {
                StatsScreen(stats, onBack = { screenName = Screen.LIBRARY.name })
            } else if (screen == Screen.MEDALS) {
                MedalsScreen(stats.medals, onBack = { screenName = Screen.LIBRARY.name })
            } else {
                // The presentation appears when the app starts and each time the player comes back (improvement 9).
                Box(modifier = Modifier.fillMaxSize().appear(Unit, settings.animations)) {
                MenuScreen(
                    hasSave = continueId != null,
                    busy = busy,
                    message = message,
                    onNew = {
                        message = null
                        busy = true
                        // The options of a new game (GUIA.md section 10, improvements 2 and 28): the level, the number of
                        // challenges and the time limit.
                        val config = settings.newGameConfig()
                        val timeLimit = settings.newGameTimeLimit()
                        val player = playerNameOf(settings)
                        scope.launch {
                            // Generating blocks the thread (about 150 ms on a phone; a hard level needs more attempts).
                            val created = withContext(Dispatchers.Default) {
                                runCatching {
                                    val generated = GameGenerator.generate(DailyChallenge.randomSeed(), config)
                                    GameState(GameSession.start(generated, timeLimit, player), id = newGameId())
                                }.getOrNull()
                            }
                            if (created != null) game = created else message = "No se pudo crear la partida"
                            busy = false
                        }
                    },
                    onDaily = {
                        message = null
                        busy = true
                        scope.launch {
                            // The game of today: the same on every device (GUIA.md section 10, improvement 16). If it
                            // is in the library and it is the player's own, the player goes on with it (section 8).
                            // The date and the generator can fail (a clock far from today), so nothing escapes.
                            val player = playerNameOf(settings)
                            val daily = withContext(Dispatchers.Default) {
                                runCatching {
                                    val date = today()
                                    findBySeed(library, DailyChallenge.seed(date), player)
                                        ?.let { row -> library.load(row.id)?.let { openSave(it, row.id, onDisk = true) } }
                                        ?: GameState(GameSession.start(DailyChallenge.game(date), player = player), id = newGameId())
                                }.getOrNull()
                            }
                            if (daily != null) game = daily else message = "No se pudo crear la partida"
                            busy = false
                        }
                    },
                    onContinue = {
                        message = null
                        val id = continueId
                        busy = true
                        scope.launch {
                            val loaded = withContext(Dispatchers.Default) { id?.let { library.load(it) }?.let { openSave(it, id, onDisk = true) } }
                            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
                            busy = false
                        }
                    },
                    onLibrary = {
                        message = null
                        cards = null
                        screenName = Screen.LIBRARY.name
                    },
                    onSettings = {
                        message = null
                        screenName = Screen.SETTINGS.name
                    },
                )
                }
            }
        }
    }
}

/**
 * Reads a save and resumes it as the game [id] (GUIA.md section 8). Null if the text is not a valid save. It runs the BFS.
 * [onDisk] is true when [text] is the file of the game [id] in the library: the game is then not written again until it
 * changes. A received game has a new id and is not on disk yet.
 */
internal fun openSave(text: String, id: String, onDisk: Boolean = false): GameState? = try {
    GameState(GameSession.resume(SaveFormat.decode(text)), id = id).also { if (onDisk) it.lastSavedText = SaveFormat.encode(it.toSaved()) }
} catch (e: SaveException) {
    null
}

private const val SUMMARY_OPEN = "summary"

/**
 * Keeps the open game when the phone turns or Android stops the app: its id, its save text and whether the final
 * summary is open.
 */
internal val GameStateSaver = Saver<MutableState<GameState?>, List<String>>(
    save = { holder ->
        val game = holder.value ?: return@Saver emptyList()
        listOf(game.id, SaveFormat.encode(game.toSaved()), if (game.showingSummary) SUMMARY_OPEN else "")
    },
    restore = { texts ->
        val game = if (texts.size >= 2) openSave(texts[1], texts[0], onDisk = true) else null
        if (game != null && texts.getOrNull(2) == SUMMARY_OPEN) game.openSummary()
        mutableStateOf(game)
    },
)
