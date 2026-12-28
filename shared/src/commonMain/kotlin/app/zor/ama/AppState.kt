package app.zor.ama

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.DayDate
import app.zor.ama.core.SurpriseDates
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.Journey
import app.zor.ama.core.SaveException
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.SavedGame
import app.zor.ama.core.SecretTaps
import app.zor.ama.core.SettingsFormat
import app.zor.ama.core.SlidingPuzzle
import app.zor.ama.core.summary
import app.zor.ama.core.StatsFormat
import app.zor.ama.core.StatsRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random

/** The screens that are not a game. A game, when there is one, is shown instead of them. */
internal enum class Screen { MENU, SETTINGS, ADVANCED, LIBRARY, STATS, MEDALS, REPLAY, JOURNEY, SECRET, LETTER, PUZZLE_PICK, PUZZLE, HELP, VIDEO }

/** Message when a file is not a game of AMA (GUIA.md section 8: a file that breaks the rules does not load). */
internal const val NOT_A_GAME = "Ese fichero no es una partida de AMA"

/** What came of a received file: a game ready to open, or the message for the player. */
internal sealed interface Received {
    class Opened(val game: GameState) : Received
    class Failed(val message: String) : Received
}

/** Reads a received file and checks it as a save. The game gets an id of its own: it is a new game of the library. */
internal fun readReceived(
    read: () -> OpenedFile,
    open: ((String, String) -> GameState?)? = null,
    log: AppLog = NoAppLog,
): Received {
    val opener = open ?: { text, id -> openSave(text, id, log = log, event = LogEvent.RECEIVE_FILE) }
    return when (val file = log.attempt(LogEvent.READ_FILE, read) ?: OpenedFile.Error(FILE_UNREADABLE)) {
        is OpenedFile.Error -> Received.Failed(file.message)
        // Whatever goes wrong with the text, the file is not a game: nothing escapes to the coroutine.
        is OpenedFile.Text ->
            log.attempt(LogEvent.RECEIVE_FILE) { opener(file.text, newGameId()) }?.let(Received::Opened) ?: Received.Failed(NOT_A_GAME)
    }
}

/**
 * The part of [AppState] that survives turning the phone: the open game, the screen, the game being viewed, the
 * two games being compared, the tab of the settings, whether a new game was being made, and the open puzzle of the
 * secret corner (GUIA.md section 10, improvement 34) with its photo and its moves.
 */
internal class Restored(
    val game: GameState? = null,
    val screen: Screen = Screen.MENU,
    val replayId: String? = null,
    val compareKey: String? = null,
    val settingsTab: SettingsTab = SettingsTab.GAME,
    val creatingGame: Boolean = false,
    val puzzlePhoto: String? = null,
    val puzzle: SlidingPuzzle? = null,
    val puzzleMoves: Int = 0,
    /** The last day whose surprise was shown (improvement 35), or null. */
    val surpriseDay: DayDate? = null,
)

/**
 * The state of the app and what it does with it: the navigation (which screen, which game), the saving of the games,
 * the statistics, the challenges. It has no screens, so it can be tested without Compose. [App] only draws it. Its
 * values are Compose state: a screen that reads one draws again when it changes.
 *
 * Only one operation runs at a time (see [launchWork]): the newest wins and cancels the one before it, so a result
 * that arrives late never replaces what the player sees.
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
    private val log: AppLog = NoAppLog,
    personal: PersonalFiles = NoPersonalFiles,
) {
    var game by mutableStateOf(initial.game)
        private set
    var screen by mutableStateOf(initial.screen)
        private set
    var busy by mutableStateOf(false)
        private set

    /** The tab of the settings the player is on. It is here because the advanced screen drops the settings screen. */
    var settingsTab by mutableStateOf(initial.settingsTab)
        private set

    /** The notice of the screen the player is on. [go] clears it, so a notice never shows up on another screen. */
    var message by mutableStateOf<String?>(null)
        private set

    /** The cards of Mis partidas, the game of "Continuar" and the version of the library. */
    val libraryState = LibraryState(library, background, log)

    /** The game being viewed (improvement 4). */
    val replay = ReplayState(library, background, initial.replayId)

    /** The two games being compared (improvement 5). */
    val compare = ComparisonState(library, background, initial.compareKey)

    /** The letter, the photos and the puzzle of the secret corner (improvements 33 and 34). */
    val secret = SecretState(personal, background, log, initial.puzzlePhoto, initial.puzzle, initial.puzzleMoves)

    /** The taps on the dedication (improvement 33). Only in memory: turning the phone or leaving the menu forgets them. */
    private val secretTaps = SecretTaps()

    /** The taps in a row so far, for the halo of the dedication (improvement 33). */
    var secretTapCount by mutableStateOf(0)
        private set

    /** The greetings of today from fechas.txt (improvement 35), shown in the menu. Empty on any other day. */
    var greetings by mutableStateOf<List<String>>(emptyList())
        private set

    /** True while the menu must let the confetti of a greeting fall (improvement 35). Once per day. */
    var greetingConfetti by mutableStateOf(false)
        private set

    /** The day whose confetti already fell (or that had none): turning the phone or going back to the menu does not repeat it. */
    private var surpriseDay = initial.surpriseDay

    /** The day of [greetings], or null before the first reading. Not kept when the phone turns: the file is read again. */
    private var greetingsDay: DayDate? = null

    private val personalFiles = personal

    /** A missing or broken settings file gives the defaults (SettingsFormat never fails). */
    var settings by mutableStateOf(SettingsFormat.decode(log.attempt(LogEvent.READ_SETTINGS) { settingsStore.load() } ?: ""))
        private set

    /**
     * The text of the statistics file: empty if there is no file, null if reading it failed (an I/O error, a file locked
     * by another program). A failed read says nothing about the stars of the player.
     */
    private val statsText: String? = log.attempt(LogEvent.READ_STATS) { statsStore.load() ?: "" }

    /** The statistics could not be read: the journey is unknown, so no saved setting is put back at its default. */
    private var statsUnreadable: Boolean = statsText == null

    /** The statistics of the finished games (improvement 21). A missing or broken file gives none. */
    var stats by mutableStateOf(StatsFormat.decode(statsText ?: ""))
        private set

    /** The journey of the player, with "Abrir todo" (GUIA.md section 10, improvement 32). */
    val journey: Journey get() = stats.journey.copy(openAll = settings.unlockAll)

    init {
        // The level and the size of the error log are options (GUIA.md section 10, improvement 25).
        log.configure(settings.logLevel, settings.logSizeKb)
        // A locked variant is saved at its default (improvement 32), also in settings from an older version. Not when the
        // statistics could not be read: with 0 stars every choice of the player would be erased (review of 1-12-2026).
        if (!statsUnreadable && settings.savedFor(journey) != settings) changeSettings(settings)
        // A puzzle screen with no puzzle to show (a text kept by an older version) goes back to the corner.
        if (screen == Screen.PUZZLE && secret.puzzle == null) screen = Screen.SECRET
    }

    /**
     * True while [newGame] makes a game (GUIA.md section 10, improvement 29). The menu shows an
     * hourglass after a short delay, so a quick game shows nothing.
     */
    var creatingGame by mutableStateOf(false)
        private set

    /** The game the open summary can be compared with, or null. */
    var opponentId by mutableStateOf<String?>(null)
        private set

    /** The last lines of the error log, while the advanced screen shows them (GUIA.md section 10, improvement 25), or null. */
    var logView by mutableStateOf<List<String>?>(null)
        private set

    /** The operation that is running (see [launchWork]), or null. */
    private var work: Job? = null

    /**
     * What the screen on show asked for and is not ready yet: opening a game of Mis partidas, the photos of the puzzle, the
     * view of the log. Leaving that screen cancels it, so nothing opens over the menu.
     */
    private var screenWork: Job? = null

    /** The game that "Jugar otra vez" is making in the viewer. Leaving the viewer cancels it, so no game appears out of nowhere. */
    private var viewerAgain: Job? = null

    /** The game that "Jugar otra vez" is making. Leaving the game screen cancels it, so no game opens over the menu. */
    private var gameAgain: Job? = null

    /**
     * Runs [block] as the only operation of the app: the newest operation wins. A running one is cancelled, so its
     * result never replaces the newer one. [busy] is true while [block] runs; the operation that ends last-started
     * resets it in `finally`, so an error never leaves the buttons disabled.
     */
    private fun launchWork(creating: Boolean = false, block: suspend () -> Unit): Job {
        work?.cancel()
        busy = true
        creatingGame = creating
        // Lazy: with an immediate dispatcher the block could end before [work] is set.
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val self = coroutineContext[Job]
            try {
                block()
            } finally {
                if (work === self) {
                    work = null
                    busy = false
                    creatingGame = false
                }
            }
        }
        work = job
        job.start()
        return job
    }

    /** Cancels [job], asked for by the screen the player leaves. Another operation (a received file, for example) goes on. */
    private fun drop(job: Job?) {
        if (job == null || job !== work) return
        job.cancel()
        work = null
        busy = false
    }

    /** What to keep when the phone turns. */
    fun toRestored() = Restored(game, screen, replay.id, compare.key, settingsTab, creatingGame, secret.photo, secret.puzzle, secret.moves, surpriseDay)

    /** A new game that was being made when the phone turned. [resumeCreation] makes it. */
    private var pendingCreation = initial.creatingGame

    /**
     * Turning the phone cancels the work of the old screen, so the new game is asked for again (GUIA.md section 10,
     * improvement 29). Nobody has seen the cancelled one, so another seed makes no difference.
     */
    fun resumeCreation() {
        if (!pendingCreation) return
        pendingCreation = false
        newGame()
    }

    // ---- Effects: the reading that depends on the state. App runs each one when its inputs change. ----

    suspend fun migrate() = libraryState.migrate(legacyStore)

    suspend fun loadComparison() {
        if (!compare.load()) {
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
        if (screen == Screen.REPLAY && game == null && !replay.load { screen == Screen.REPLAY && game == null }) {
            go(Screen.LIBRARY)
            message = "No se pueden ver las jugadas de esa partida"
        }
    }

    // ---- Operations. ----

    /** Gives a game the callbacks that save it and count it. The sounds and the vibration are set by [App]. */
    fun bindGame(g: GameState) {
        g.onSave = { saveGame(g) }
        g.onFinished = { recordFinished(g) }
    }

    /** Starts a new game with the challenges of [saved] (GUIA.md section 10, improvement 4: "Jugar otra vez"). */
    fun startAgain(saved: SavedGame, from: Screen? = null, tell: (String) -> Unit = { message = it }): Job {
        message = null
        // The settings are state of Compose: they are read here, on the main thread.
        val player = playerNameOf(settings)
        return launchWork { makeAgain(saved, from, tell, player) }.also { gameAgain = it }
    }

    /** The work of [startAgain], to run inside an operation. */
    private suspend fun makeAgain(saved: SavedGame, from: Screen?, tell: (String) -> Unit, player: String?) {
        // The restore runs the BFS, so it is away from the main thread.
        val again = withContext(background) { log.attempt(LogEvent.NEW_GAME) { playAgain(saved, newGameId(), player) } }
        if (again == null) tell("No se puede empezar otra vez esa partida") else {
            message = null
            if (from != null) {
                // The screen changes first: the viewer of a game is left only when the new game is ready.
                go(from)
                replay.clear()
            }
            game = again
        }
    }

    /**
     * Sends [saved] as a challenge (GUIA.md section 10, improvement 5). Without a name in the settings it only tells
     * the player to write one. [tell] shows the notice where the player is.
     */
    fun sendChallenge(saved: SavedGame, tell: (String) -> Unit) {
        val text = challengeText(saved, settings.playerName)
        if (text == null) {
            tell(NEED_NAME_TO_CHALLENGE)
        } else if (!files.send(text)) {
            tell("No se pudo enviar el desafío")
        } else {
            log.info(LogEvent.CHALLENGE_SENT, null, "seed" to saved.seed)
        }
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
            libraryState.changed()
        } catch (e: Exception) {
            log.error(LogEvent.SAVE_GAME, e)
            g.showError("No se pudo guardar la partida")
        }
    }

    /** A move finished the game: it goes into the statistics once (GUIA.md section 10, improvement 21). */
    fun recordFinished(g: GameState) {
        // A game lost before the first event is not saved (GUIA.md section 8), so it is not counted either.
        if (g.lost && !g.hasEvents) return
        val readable = readStatsAgain()
        // The day it ended decides if a daily challenge counts for the streaks (improvement 11).
        // A game with a seed already in the statistics (won or lost), or a received challenge, is repeated: no medals (improvement 11).
        val seen = stats.records.map { it.seed }.toSet()
        val record = StatsRecord.of(g.id, g.toSaved(), nowMillis(), runCatching { today() }.getOrNull(), seen) ?: return
        val updated = stats.add(record)
        if (updated === stats) return
        stats = updated
        logFinished(g, updated)
        if (!readable) {
            // The file is there and cannot be read: writing now would erase every game before this one.
            g.showError(STATS_NOT_SAVED)
            return
        }
        try {
            statsStore.save(StatsFormat.encode(updated))
        } catch (e: Exception) {
            log.error(LogEvent.SAVE_STATS, e)
            g.showError(STATS_NOT_SAVED)
        }
    }

    /**
     * Reads again a statistics file that could not be read when the app opened, before anything is written over it. The
     * games finished meanwhile are added to it. False if it still cannot be read.
     */
    private fun readStatsAgain(): Boolean {
        if (!statsUnreadable) return true
        val text = log.attempt(LogEvent.READ_STATS) { statsStore.load() ?: "" } ?: return false
        stats = stats.records.fold(StatsFormat.decode(text)) { all, record -> all.add(record) }
        statsUnreadable = false
        return true
    }

    /** The medals that the game won (INFO) and how it ended (DEBUG). Only codes and numbers: never a name (GUIA.md section 10, improvement 25). */
    private fun logFinished(g: GameState, updated: app.zor.ama.core.Statistics) {
        updated.medalsEarnedBy(g.id).forEach { log.info(LogEvent.MEDAL, it.id) }
        val saved = g.toSaved()
        val summary = saved.summary
        log.debug(
            if (g.lost) LogEvent.LOST else LogEvent.WON,
            null,
            "seed" to saved.seed,
            "level" to updated.records.firstOrNull { it.gameId == g.id }?.level?.name,
            "challenges" to summary.challengeCount,
            "moves" to summary.totalMoves,
            "min" to summary.totalMinMoves,
            "hints" to summary.totalHints,
            "time" to summary.totalTimeMillis / 1000,
        )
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
    fun received(onHandled: () -> Unit = {}, read: () -> OpenedFile) {
        // The settings are state of Compose: they are read here, on the main thread.
        val player = playerNameOf(settings)
        launchWork {
            // Reading and the BFS of the save check block the thread, so they run in the background.
            when (val result = withContext(background) { readReceived(read, log = log) }) {
                // Who opens a challenge puts their name on it (GUIA.md section 10, improvement 5).
                is Received.Opened -> {
                    result.game.toSaved().takeIf { it.challengeFrom != null }?.let { log.info(LogEvent.CHALLENGE_RECEIVED, null, "seed" to it.seed) }
                    player?.let { runCatching { result.game.claimPlayer(it) } }
                    saveGame(result.game, force = true)
                    // The new game replaces whatever the player was looking at.
                    compare.close()
                    replay.clear()
                    go(Screen.MENU)
                    game = result.game
                }
                is Received.Failed -> game?.showError(result.message) ?: run { message = result.message }
            }
            // Only a file that was dealt with is forgotten: if the phone turns before, the platform gives it again.
            onHandled()
        }
    }

    // ---- Navigation and actions of the screens. ----

    fun closeGame() {
        // A game that was being made for "Jugar otra vez" is dropped: the player left.
        drop(gameAgain)
        gameAgain = null
        game = null
    }

    fun closeComparison() = compare.close()

    fun compareGame(first: String, second: String) = compare.open(first, second)

    fun sendGame(g: GameState) {
        if (!files.send(SaveFormat.encode(g.toSaved()))) g.showError("No se pudo enviar la partida")
    }

    fun changeSettings(asked: app.zor.ama.core.Settings) {
        // A locked variant is saved at its default, so a prize never turns itself on when it is earned (improvement 32).
        // Turning "Abrir todo" off puts the variants that are still locked back at their defaults.
        val changed = if (statsUnreadable) asked else asked.savedFor(stats.journey.copy(openAll = asked.unlockAll))
        settings = changed
        log.configure(changed.logLevel, changed.logSizeKb)
        // Saved at once (no "Guardar" button). If the file cannot be written, the option still works until the app closes.
        message = try {
            settingsStore.save(SettingsFormat.encode(changed))
            null
        } catch (e: Exception) {
            log.error(LogEvent.SAVE_SETTINGS, e)
            "No se pudieron guardar los ajustes"
        }
    }

    /** The only place that changes [screen]. The notice of the screen that is left goes with it. */
    private fun go(to: Screen) {
        message = null
        screen = to
        secretTapsExpired()
    }

    // ---- The secret corner (GUIA.md section 10, improvements 33 and 34). Nothing of it is saved or counted. ----

    /**
     * Reads fechas.txt away from the main thread and keeps the greetings of [day] (GUIA.md section 10, improvement 35).
     * The menu calls it each time it shows and each time the app comes back, because Android can keep the app open from one
     * day to the next; the file is read once per day. The first time in a day, a greeting also brings confetti. A file that
     * cannot be read gives no surprise.
     */
    suspend fun loadSurprise(day: DayDate?) {
        if (day != null && day == greetingsDay) return
        val texts = if (day == null) emptyList() else withContext(background) {
            try {
                SurpriseDates.parse(personalFiles.read(PersonalPaths.DATES).decodeToString()).forDay(day)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.error(LogEvent.READ_PERSONAL, e)
                emptyList()
            }
        }
        greetings = texts
        greetingsDay = day
        greetingConfetti = texts.isNotEmpty() && (greetingConfetti || day != surpriseDay)
        surpriseDay = day
    }

    /** The confetti of the greeting has fallen (or Animaciones is off). */
    fun greetingConfettiDone() {
        greetingConfetti = false
    }

    /** A tap on the dedication of the menu (or on its picture). The 7th tap in a row opens the secret corner. */
    fun secretTap(nowMillis: Long = nowMillis()) {
        if (screen != Screen.MENU || game != null) return
        val opens = secretTaps.tap(nowMillis)
        secretTapCount = secretTaps.count
        if (opens) go(Screen.SECRET)
    }

    /** Too long without a tap, or the menu was left: the count starts again and the halo goes off. */
    fun secretTapsExpired() {
        secretTaps.reset()
        secretTapCount = 0
    }

    fun openLetter() = go(Screen.LETTER)

    /** "Vídeo": the personal video, if the corner has one (GUIA.md section 10, improvement 37). */
    fun openVideo() = go(Screen.VIDEO)

    /** "Puzle": the photos to choose from, the puzzle itself with only one photo, or a notice with none. */
    fun openPuzzle() {
        message = null
        screenWork = launchWork {
            val photos = secret.loadPhotos()
            when (photos.size) {
                0 -> message = "No hay fotos para el puzle"
                1 -> choosePhoto(photos.single())
                else -> go(Screen.PUZZLE_PICK)
            }
        }
    }

    /** Opens the puzzle of the photo [name], with a new shuffle. */
    fun choosePhoto(name: String, seed: Long = Random.nextLong()) {
        secret.startPuzzle(name, seed)
        go(Screen.PUZZLE)
    }

    /** "Desordenar": another shuffle of the same photo. */
    fun shufflePuzzle(seed: Long = Random.nextLong()) = secret.shuffle(seed)

    /** "Volver" in the letter, the choice of photo or the puzzle: back to the corner. The puzzle is forgotten. */
    fun backToSecret() {
        secret.closePuzzle()
        go(Screen.SECRET)
    }

    fun leaveSettings() = go(Screen.MENU)

    /** The advanced screen (GUIA.md section 10, improvement 25): a double tap on the title of the settings. */
    fun openAdvanced() = go(Screen.ADVANCED)

    fun leaveAdvanced() {
        drop(screenWork)
        logView = null
        go(Screen.SETTINGS)
    }

    /** "Enviar registro" (improvement 25): the error log as a file, through the Share menu or a save dialog. */
    fun sendLog() {
        message = null
        launchWork {
            val text = withContext(background) { log.read() }
            if (!files.sendLog(text)) message = "No se pudo enviar el registro"
        }
    }

    /** "Ver registro": shows the last [LOG_VIEW_LINES] lines of the log. It is read away from the main thread. */
    fun viewLog() {
        screenWork = launchWork { logView = withContext(background) { log.tail(LOG_VIEW_LINES) } }
    }

    fun hideLog() {
        logView = null
    }

    /** "Borrar registro" (the screen asks first). An open view of the log shows it empty. */
    fun clearLog() {
        log.clear()
        if (logView != null) logView = emptyList()
    }

    /** "Restablecer ajustes" (the screen asks first): the defaults, with the name. Games, statistics and log stay. */
    fun resetSettings() = changeSettings(settings.resetKeepingName())

    /** The settings always open on the first tab (GUIA.md section 10, improvement 25). */
    fun openSettings() {
        settingsTab = SettingsTab.GAME
        go(Screen.SETTINGS)
    }

    fun selectSettingsTab(tab: SettingsTab) {
        settingsTab = tab
    }

    fun openLibrary() { libraryState.clearCards(); go(Screen.LIBRARY) }

    fun backToMenu() {
        drop(screenWork)
        go(Screen.MENU)
    }

    fun backToLibrary() = go(Screen.LIBRARY)

    fun openStats() = go(Screen.STATS)

    fun openMedals() = go(Screen.MEDALS)

    fun openJourney() = go(Screen.JOURNEY)

    /** "Ayuda" in the menu (GUIA.md section 10, improvements 26 and 27). "Volver" and Back go to the menu. */
    fun openHelp() = go(Screen.HELP)

    /**
     * "Ver los primeros pasos otra vez" in the help (improvement 27): the explanation of the first steps (8) comes in the
     * next game, as with the row «Explicación» of the settings.
     */
    fun showFirstStepsAgain() = changeSettings(settings.copy(tutorialSeen = false))

    fun openFile() { message = null; files.open() }

    fun openFromLibrary(id: String) {
        message = null
        screenWork = launchWork {
            val loaded = withContext(background) { log.attempt(LogEvent.OPEN_SAVED) { library.load(id)?.let { openSave(it, id, onDisk = true, log = log) } } }
            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
        }
    }

    fun viewReplay(id: String) {
        replay.view(id)
        go(Screen.REPLAY)
    }

    fun againFromLibrary(id: String) {
        message = null
        val player = playerNameOf(settings)
        screenWork = launchWork {
            val saved = withContext(background) {
                log.attempt(LogEvent.OPEN_SAVED) { library.load(id)?.let(SaveFormat::decode) }
            }
            if (saved == null) message = "La partida guardada no se puede abrir" else makeAgain(saved, null, { message = it }, player)
        }
    }

    fun compareFromLibrary(first: String, second: String) {
        message = null
        compareGame(first, second)
    }

    fun challengeFromLibrary(id: String) {
        message = null
        launchWork {
            val saved = withContext(background) { log.attempt(LogEvent.OPEN_SAVED) { library.load(id)?.let(SaveFormat::decode) } }
            if (saved == null) message = "La partida guardada no se puede abrir" else sendChallenge(saved) { message = it }
        }
    }

    fun sendFromLibrary(id: String) {
        message = null
        launchWork {
            val text = withContext(background) { log.attempt(LogEvent.OPEN_SAVED) { library.load(id) } }
            if (text == null || !files.send(text)) message = "No se pudo enviar la partida"
        }
    }

    fun delete(id: String) {
        message = null
        libraryState.delete(id)
    }

    fun replayBack() {
        // A game that was being made for "Jugar otra vez" is dropped: the player left.
        drop(viewerAgain)
        viewerAgain = null
        replay.clear()
        go(Screen.LIBRARY)
    }

    /** "Jugar otra vez" in the viewer. The viewer stays (and keeps its game) until the new game is ready. */
    fun replayAgain(viewed: SavedGame) {
        if (!busy) viewerAgain = startAgain(viewed, from = Screen.LIBRARY)
    }

    fun newGame() {
        message = null
        // The options of a new game (GUIA.md section 10, improvements 2 and 28): the level, the number of
        // challenges and the time limit.
        // A variant the journey has not opened takes its default (improvement 32).
        val options = settings.allowedBy(journey)
        val config = options.newGameConfig()
        val timeLimit = options.newGameTimeLimit()
        val player = playerNameOf(settings)
        val blind = options.blind
        val custom = options.custom
        launchWork(creating = true) {
            // Generating blocks the thread (about 150 ms on a phone; a hard level needs more attempts).
            val created = withContext(background) {
                log.attempt(LogEvent.NEW_GAME) {
                    val generated = GameGenerator.generate(DailyChallenge.randomSeed(), config)
                    GameState(GameSession.start(generated, timeLimit, player, blind, custom), id = newGameId())
                }
            }
            if (created != null) game = created else message = "No se pudo crear la partida"
        }
    }

    fun daily() {
        message = null
        launchWork {
            // The game of today: the same on every device (GUIA.md section 10, improvement 16). If it is in the
            // library and it is the player's own, the player goes on with it (section 8). The date and the
            // generator can fail (a clock far from today), so nothing escapes.
            val player = playerNameOf(settings)
            val daily = withContext(background) {
                log.attempt(LogEvent.NEW_GAME) {
                    val date = today()
                    findBySeed(library, DailyChallenge.seed(date), player)
                        ?.let { row -> library.load(row.id)?.let { openSave(it, row.id, onDisk = true, log = log) } }
                        ?: GameState(GameSession.start(DailyChallenge.game(date), player = player), id = newGameId())
                }
            }
            if (daily != null) game = daily else message = "No se pudo crear la partida"
        }
    }

    fun continueGame() {
        message = null
        val id = libraryState.continueId
        launchWork {
            val loaded = withContext(background) { log.attempt(LogEvent.OPEN_SAVED) { id?.let { library.load(it) }?.let { openSave(it, id, onDisk = true, log = log) } } }
            if (loaded == null) message = "La partida guardada no se puede abrir" else game = loaded
        }
    }
}

/**
 * Reads a save and resumes it as the game [id] (GUIA.md section 8). Null if the text is not a valid save. It runs the BFS.
 * [onDisk] is true when [text] is the file of the game [id] in the library: the game is then not written again until it
 * changes. A received game has a new id and is not on disk yet.
 */
internal fun openSave(text: String, id: String, onDisk: Boolean = false, log: AppLog = NoAppLog, event: String = LogEvent.OPEN_SAVED): GameState? = try {
    GameState(GameSession.resume(SaveFormat.decode(text)), id = id).also { if (onDisk) it.lastSavedText = SaveFormat.encode(it.toSaved()) }
} catch (e: SaveException) {
    // The class and the trace tell which check of the save failed; the message (it quotes the text) is never written.
    log.error(event, e)
    null
}

private const val STATS_NOT_SAVED = "No se pudieron guardar las estadísticas"

/** How many lines of the log "Ver registro" shows. */
internal const val LOG_VIEW_LINES = 100

private const val SUMMARY_OPEN = "summary"
private const val ON_DISK = "disk"

/**
 * The open game as texts: its id, its save text, whether the final summary is open and whether the text is in the
 * library. Empty if there is no game.
 */
private fun gameToTexts(game: GameState?): List<String> =
    if (game == null) emptyList() else {
        val text = SaveFormat.encode(game.toSaved())
        // Only a game whose text is in the library is restored as saved: if the save failed, it is written again.
        listOf(game.id, text, if (game.showingSummary) SUMMARY_OPEN else "", if (game.lastSavedText == text) ON_DISK else "")
    }

/** The game of [gameToTexts], or null if the texts are not a game that opens. */
private fun gameFromTexts(texts: List<String>, stuckReleasedAtMillis: Long? = null): GameState? {
    val game = if (texts.size >= 2 && texts[0].isNotEmpty()) openSave(texts[1], texts[0], onDisk = texts.getOrNull(3) == ON_DISK) else null
    if (game != null && texts.getOrNull(2) == SUMMARY_OPEN) game.openSummary()
    // The 20 s of the stuck notice count from the last release, also after turning the phone (GUIA.md section 10, improvement 8).
    if (game != null && stuckReleasedAtMillis != null) game.restoreStuckRelease(stuckReleasedAtMillis)
    return game
}

/**
 * Keeps the [AppState] when the phone turns: the open game (as [gameToTexts]), the screen, the game being viewed,
 * the two games being compared and the tab of the settings. [create] builds the state again from what was kept.
 */
internal fun appStateSaver(create: (Restored) -> AppState): Saver<AppState, List<String>> = Saver(
    save = { state ->
        val restored = state.toRestored()
        val game = gameToTexts(restored.game).ifEmpty { listOf("", "", "", "") }
        game + listOf(
            restored.screen.name, restored.replayId.orEmpty(), restored.compareKey.orEmpty(), restored.settingsTab.name, restored.creatingGame.toString(),
            // After the others, so the indexes of the older texts do not change.
            (restored.game?.stuckReleasedAtMillis ?: 0L).toString(),
            restored.puzzlePhoto.orEmpty(), restored.puzzle?.encode().orEmpty(), restored.puzzleMoves.toString(),
            restored.surpriseDay?.let(DailyChallenge::seed)?.toString().orEmpty(),
        )
    },
    restore = { texts ->
        create(
            Restored(
                game = gameFromTexts(texts.take(4), texts.getOrNull(9)?.toLongOrNull()),
                screen = texts.getOrNull(4)?.let { name -> Screen.entries.firstOrNull { it.name == name } } ?: Screen.MENU,
                replayId = texts.getOrNull(5)?.takeIf { it.isNotEmpty() },
                compareKey = texts.getOrNull(6)?.takeIf { it.isNotEmpty() },
                settingsTab = SettingsTab.entries.firstOrNull { it.name == texts.getOrNull(7) } ?: SettingsTab.GAME,
                creatingGame = texts.getOrNull(8).toBoolean(),
                puzzlePhoto = texts.getOrNull(10)?.takeIf { it.isNotEmpty() },
                puzzle = texts.getOrNull(11)?.let(SlidingPuzzle::decode),
                puzzleMoves = texts.getOrNull(12)?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                surpriseDay = texts.getOrNull(13)?.toLongOrNull()?.let(DailyChallenge::dateOf),
            ),
        )
    },
)
