package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import app.zor.ama.core.Comparison
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveException
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SavedGame
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.StatsFormat
import app.zor.ama.core.StatsRecord
import app.zor.ama.core.compare
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/** The screens that are not a game. A game, when there is one, is shown instead of them. */
internal enum class Screen { MENU, SETTINGS, LIBRARY, STATS, MEDALS, REPLAY }

/** Message when a file is not a game of AMA (GUIA.md section 8: a file that breaks the rules does not load). */
internal const val NOT_A_GAME = "Ese fichero no es una partida de AMA"

/** What came of a received file: a game ready to open, or the message for the player. */
internal sealed interface Received {
    class Opened(val game: GameState) : Received
    class Failed(val message: String) : Received
}

/** Reads a received file and checks it as a save. The game gets an id of its own: it is a new game of the library. */
internal fun readReceived(read: () -> OpenedFile): Received =
    when (val file = runCatching(read).getOrElse { OpenedFile.Error(FILE_UNREADABLE) }) {
        is OpenedFile.Error -> Received.Failed(file.message)
        is OpenedFile.Text -> openSave(file.text, newGameId())?.let(Received::Opened) ?: Received.Failed(NOT_A_GAME)
    }

/**
 * The part of [AppState] that survives turning the phone: the open game, the screen, the game being viewed and the
 * two games being compared.
 */
internal class Restored(
    val game: GameState? = null,
    val screen: Screen = Screen.MENU,
    val replayId: String? = null,
    val compareKey: String? = null,
)

/**
 * The state of the app and what it does with it: the navigation (which screen, which game), the saving of the games,
 * the statistics, the challenges. It has no screens, so it can be tested without Compose. [App] only draws it. Its
 * values are Compose state: a screen that reads one draws again when it changes.
 *
 * [scope] runs the work that must not block the interface; [background] is where that work runs (tests give
 * `Dispatchers.Unconfined`, so everything finishes at once).
 */
internal class AppState(
    private val library: GameLibrary,
    private val legacyStore: TextStore,
    private val settingsStore: TextStore,
    private val statsStore: TextStore,
    private val files: GameFiles,
    private val scope: CoroutineScope,
    private val background: CoroutineContext = Dispatchers.Default,
    initial: Restored = Restored(),
) {
    var game by mutableStateOf(initial.game)
        private set
    var screen by mutableStateOf(initial.screen)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    /** Grows with every save or delete of a game, so what depends on the library is read again. */
    var libraryVersion by mutableIntStateOf(0)
        private set

    /** The cards of Mis partidas, null while they are being read (GUIA.md section 10, improvement 3). */
    var cards by mutableStateOf<List<LibraryCard>?>(null)
        private set

    /** The game being viewed (improvement 4): its id survives turning the phone and the game is read again from it. */
    var replayId by mutableStateOf(initial.replayId)
        private set
    var replaySaved by mutableStateOf<SavedGame?>(null)
        private set

    /** The game that "Continuar" opens: the newest that is not finished (GUIA.md section 8). [refreshContinue] reads it. */
    var continueId by mutableStateOf<String?>(null)
        private set

    /** A missing or broken settings file gives the defaults (SettingsFormat never fails). */
    var settings by mutableStateOf(SettingsFormat.decode(runCatching { settingsStore.load() }.getOrNull() ?: ""))
        private set

    /** The statistics of the finished games (improvement 21). A missing or broken file gives none. */
    var stats by mutableStateOf(StatsFormat.decode(runCatching { statsStore.load() }.getOrNull() ?: ""))
        private set

    /** The two games being compared (improvement 5), as `comparisonKey`. It survives turning the phone. */
    var compareKey by mutableStateOf(initial.compareKey)
        private set
    var comparison by mutableStateOf<Comparison?>(null)
        private set

    /** The game the open summary can be compared with, or null. */
    var opponentId by mutableStateOf<String?>(null)
        private set
    var settingsMessage by mutableStateOf<String?>(null)
        private set

    /** What to keep when the phone turns. */
    fun toRestored() = Restored(game, screen, replayId, compareKey)

    // ---- Effects: the reading that depends on the state. App runs each one when its inputs change. ----

    /** The game of version 1.3 or older moves to the library the first time (GUIA.md section 8). */
    suspend fun migrate() {
        if (withContext(background) { migrateLegacy(legacyStore, library) }) libraryVersion++
    }

    suspend fun refreshContinue() {
        if (game == null) continueId = withContext(background) { runCatching { latestUnfinished(library)?.id }.getOrNull() }
    }

    suspend fun refreshCards() {
        if (game == null && screen == Screen.LIBRARY) {
            cards = withContext(background) {
                runCatching { libraryCards(libraryRows(library)) }.getOrDefault(emptyList())
            }
        }
    }

    suspend fun loadComparison() {
        val key = compareKey
        comparison = null
        if (key == null) return
        val result = withContext(background) {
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

    suspend fun refreshOpponent() {
        val g = game
        // toSaved() adds the running time to the game, so it runs on the main thread, like the ticker.
        val saved = if (g != null && g.showingSummary && g.finished) g.toSaved() else null
        opponentId = if (g != null && saved != null) {
            withContext(background) { runCatching { findOpponent(libraryRows(library), g.id, saved)?.id }.getOrNull() }
        } else null
    }

    suspend fun loadReplay() {
        if (screen == Screen.REPLAY && game == null) {
            val id = replayId
            // The BFS of restore runs here, away from the main thread. A game that does not restore is not viewed.
            replaySaved = withContext(background) {
                runCatching { id?.let { library.load(it) }?.let { SaveFormat.decode(it).also(SaveFormat::restore) } }.getOrNull()
            }
            if (replaySaved == null) {
                message = "No se pueden ver las jugadas de esa partida"
                screen = Screen.LIBRARY
            }
        }
    }

    // ---- Operations. ----

    /** Gives a game the callbacks that save it and count it. The sounds and the vibration are set by [App]. */
    fun bindGame(g: GameState) {
        g.onSave = { saveGame(g) }
        g.onFinished = { recordFinished(g) }
    }

    /** Starts a new game with the challenges of [saved] (GUIA.md section 10, improvement 4: "Jugar otra vez"). */
    fun startAgain(saved: SavedGame, from: Screen? = null) {
        message = null
        busy = true
        // The settings are state of Compose: they are read here, on the main thread.
        val player = playerNameOf(settings)
        scope.launch {
            // The restore runs the BFS, so it is away from the main thread.
            val again = withContext(background) { runCatching { playAgain(saved, newGameId(), player) }.getOrNull() }
            if (again == null) message = "No se puede empezar otra vez esa partida" else {
                message = null
                if (from != null) {
                    // The screen changes first: the viewer of a game is left only when the new game is ready.
                    screen = from
                    replaySaved = null
                    replayId = null
                }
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

    /** The desktop window asks to close: the running time is added and the game is saved. */
    fun exitRequested(onExit: () -> Unit) {
        game?.stopClock() // Adds the running time and saves.
        onExit()
    }

    /**
     * A file arrived (GUIA.md section 8, "Abrir un fichero"). It is read away from the main thread. It is one more
     * game of the library; the open game is already saved.
     */
    fun received(read: () -> OpenedFile) {
        scope.launch {
            busy = true
            // Reading and the BFS of the save check block the thread, so they run in the background.
            val result = withContext(background) { readReceived(read) }
            busy = false
            when (result) {
                // Who opens a challenge puts their name on it (GUIA.md section 10, improvement 5).
                is Received.Opened -> { playerNameOf(settings)?.let(result.game::claimPlayer); saveGame(result.game, force = true); screen = Screen.MENU; game = result.game }
                is Received.Failed -> game?.showError(result.message) ?: run { message = result.message }
            }
        }
    }

    // ---- Navigation and actions of the screens. ----

    fun closeGame() { game = null }

    fun closeComparison() { compareKey = null }

    fun compareGame(first: String, second: String) { compareKey = comparisonKey(first, second) }

    fun sendGame(g: GameState) {
        if (!files.send(SaveFormat.encode(g.toSaved()))) g.showError("No se pudo enviar la partida")
    }

    fun changeSettings(changed: app.zor.ama.core.Settings) {
        settings = changed
        // Saved at once (no "Guardar" button). If the file cannot be written, the option still works until the app closes.
        settingsMessage = try {
            settingsStore.save(SettingsFormat.encode(changed))
            null
        } catch (e: Exception) {
            "No se pudieron guardar los ajustes"
        }
    }

    fun leaveSettings() {
        screen = Screen.MENU
        settingsMessage = null
    }

    fun openSettings() { message = null; screen = Screen.SETTINGS }

    fun openLibrary() { message = null; cards = null; screen = Screen.LIBRARY }

    fun backToMenu() { message = null; screen = Screen.MENU }

    fun backToLibrary() { screen = Screen.LIBRARY }

    fun openStats() { message = null; screen = Screen.STATS }

    fun openMedals() { message = null; screen = Screen.MEDALS }

    fun openFile() { message = null; files.open() }

    fun openFromLibrary(id: String) {
        message = null
        busy = true
        scope.launch {
            val loaded = withContext(background) { library.load(id)?.let { openSave(it, id, onDisk = true) } }
            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
            busy = false
        }
    }

    fun viewReplay(id: String) {
        message = null
        replaySaved = null
        replayId = id
        screen = Screen.REPLAY
    }

    fun againFromLibrary(id: String) {
        message = null
        busy = true
        scope.launch {
            val saved = withContext(background) {
                runCatching { library.load(id)?.let(SaveFormat::decode) }.getOrNull()
            }
            busy = false
            if (saved == null) message = "La partida guardada no se puede abrir" else startAgain(saved)
        }
    }

    fun compareFromLibrary(first: String, second: String) {
        message = null
        compareGame(first, second)
    }

    fun challengeFromLibrary(id: String) {
        message = null
        val saved = runCatching { library.load(id)?.let(SaveFormat::decode) }.getOrNull()
        if (saved == null) message = "La partida guardada no se puede abrir" else sendChallenge(saved) { message = it }
    }

    fun sendFromLibrary(id: String) {
        message = null
        val text = library.load(id)
        if (text == null || !files.send(text)) message = "No se pudo enviar la partida"
    }

    fun delete(id: String) {
        message = null
        library.delete(id)
        libraryVersion++
    }

    fun replayBack() {
        replaySaved = null
        replayId = null
        screen = Screen.LIBRARY
    }

    /** "Jugar otra vez" in the viewer. The viewer stays (and keeps its game) until the new game is ready. */
    fun replayAgain(viewed: SavedGame) {
        startAgain(viewed, from = Screen.LIBRARY)
    }

    fun newGame() {
        message = null
        busy = true
        // The options of a new game (GUIA.md section 10, improvements 2 and 28): the level, the number of
        // challenges and the time limit.
        val config = settings.newGameConfig()
        val timeLimit = settings.newGameTimeLimit()
        val player = playerNameOf(settings)
        scope.launch {
            // Generating blocks the thread (about 150 ms on a phone; a hard level needs more attempts).
            val created = withContext(background) {
                runCatching {
                    val generated = GameGenerator.generate(DailyChallenge.randomSeed(), config)
                    GameState(GameSession.start(generated, timeLimit, player), id = newGameId())
                }.getOrNull()
            }
            if (created != null) game = created else message = "No se pudo crear la partida"
            busy = false
        }
    }

    fun daily() {
        message = null
        busy = true
        scope.launch {
            // The game of today: the same on every device (GUIA.md section 10, improvement 16). If it is in the
            // library and it is the player's own, the player goes on with it (section 8). The date and the
            // generator can fail (a clock far from today), so nothing escapes.
            val player = playerNameOf(settings)
            val daily = withContext(background) {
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
    }

    fun continueGame() {
        message = null
        val id = continueId
        busy = true
        scope.launch {
            val loaded = withContext(background) { id?.let { library.load(it) }?.let { openSave(it, id, onDisk = true) } }
            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
            busy = false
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

/** The open game as texts: its id, its save text and whether the final summary is open. Empty if there is no game. */
private fun gameToTexts(game: GameState?): List<String> =
    if (game == null) emptyList() else listOf(game.id, SaveFormat.encode(game.toSaved()), if (game.showingSummary) SUMMARY_OPEN else "")

/** The game of [gameToTexts], or null if the texts are not a game that opens. */
private fun gameFromTexts(texts: List<String>): GameState? {
    val game = if (texts.size >= 2 && texts[0].isNotEmpty()) openSave(texts[1], texts[0], onDisk = true) else null
    if (game != null && texts.getOrNull(2) == SUMMARY_OPEN) game.openSummary()
    return game
}

/**
 * Keeps the open game when the phone turns or Android stops the app: its id, its save text and whether the final
 * summary is open.
 */
internal val GameStateSaver = Saver<androidx.compose.runtime.MutableState<GameState?>, List<String>>(
    save = { holder -> gameToTexts(holder.value) },
    restore = { texts -> mutableStateOf(gameFromTexts(texts)) },
)

/**
 * Keeps the [AppState] when the phone turns: the open game (as [GameStateSaver]), the screen, the game being viewed
 * and the two games being compared. [create] builds the state again from what was kept.
 */
internal fun appStateSaver(create: (Restored) -> AppState): Saver<AppState, List<String>> = Saver(
    save = { state ->
        val restored = state.toRestored()
        val game = gameToTexts(restored.game).ifEmpty { listOf("", "", "") }
        game + listOf(restored.screen.name, restored.replayId.orEmpty(), restored.compareKey.orEmpty())
    },
    restore = { texts ->
        create(
            Restored(
                game = gameFromTexts(texts.take(3)),
                screen = texts.getOrNull(3)?.let { name -> Screen.entries.firstOrNull { it.name == name } } ?: Screen.MENU,
                replayId = texts.getOrNull(4)?.takeIf { it.isNotEmpty() },
                compareKey = texts.getOrNull(5)?.takeIf { it.isNotEmpty() },
            ),
        )
    },
)
