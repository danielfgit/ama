package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.Settings

/*
 * One composable per screen. Each one reads the part of [AppState] that it needs and runs its own effects (the reading
 * that depends on what it shows), so [App] only chooses which one to draw.
 */

/** A blank screen while something loads. Back must not close the app, so it leaves the screen. */
@Composable
private fun Loading(palette: AmaPalette, onBack: () -> Unit) {
    PlatformBackHandler(enabled = true, onBack = onBack)
    Box(modifier = Modifier.fillMaxSize().amaBackground(palette))
}

@Composable
internal fun ComparisonRoute(state: AppState, palette: AmaPalette) {
    LaunchedEffect(state.compare.key) { state.loadComparison() }
    val shown = state.compare.comparison
    if (shown != null) ComparisonScreen(shown, onBack = state::closeComparison) else Loading(palette, state::closeComparison)
}

@Composable
internal fun GameRoute(
    state: AppState,
    game: GameState,
    palette: AmaPalette,
    settings: Settings,
    files: GameFiles,
    sounds: SoundPlayer,
    haptics: Haptics,
) {
    LaunchedEffect(game.id, game.showingSummary, state.libraryState.version) { state.refreshOpponent() }
    // The sounds of the game, only with Sound on. The setting is read when the sound is made.
    val soundOn by rememberUpdatedState(settings.sound)
    val vibrationOn by rememberUpdatedState(settings.vibration)
    SideEffect {
        game.onSound = { if (soundOn) sounds.play(it) }
        game.onHaptic = { if (vibrationOn) haptics.vibrate() }
        state.bindGame(game)
    }
    PlatformBackHandler(enabled = true, onBack = state::closeGame)
    GameContent(
        game,
        onBack = state::closeGame,
        palette = palette,
        onSend = { state.sendGame(game) },
        onShareResult = files::shareText,
        onAgain = { state.startAgain(game.toSaved(), tell = game::showError) },
        onChallenge = { state.sendChallenge(game.toSaved(), game::showError) },
        onCompare = state.opponentId?.let { other -> { state.compareGame(game.id, other) } },
        settings = settings,
        // A game that is not in the statistics yet counts; one that is there counts if its record counts.
        countsForMedals = state.stats.records.firstOrNull { it.gameId == game.id }?.countsForRanking != false,
        newMedals = state.stats.medalTiers.let { tiers -> state.stats.medalsEarnedBy(game.id).sortedBy { it.ordinal }.map { EarnedMedal(it, tiers.getValue(it)) } },
        // A new medal shows every mark it has; an older one, the marks this game added.
        newMarks = markTitles(state.stats.medalMarksEarnedBy(game.id)),
        marksOfOlderMedals = markTitles(state.stats.medalMarksOfOlderMedalsEarnedBy(game.id)),
        newPrizes = state.stats.prizesEarnedBy(game.id),
        showTutorial = !settings.tutorialSeen,
        onTutorialDone = { state.changeSettings(state.settings.copy(tutorialSeen = true)) },
    )
}

@Composable
internal fun MenuRoute(state: AppState, settings: Settings, info: DeviceInfo) {
    LaunchedEffect(state.libraryState.version) { state.libraryState.refreshContinue() }
    // The greeting of today, if fechas.txt has one (GUIA.md section 10, improvement 35). Again when the app comes back: the
    // next day it can still be open.
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) { state.loadSurprise(runCatching { today() }.getOrNull()) }
    }
    // The presentation appears when the app starts and each time the player comes back (improvement 9).
    Box(modifier = Modifier.fillMaxSize().appear(Unit, settings.animations)) {
        MenuScreen(
            hasSave = state.libraryState.continueId != null,
            busy = state.busy,
            message = state.message,
            creating = state.creatingGame,
            onNew = state::newGame,
            onDaily = state::daily,
            onContinue = state::continueGame,
            onLibrary = state::openLibrary,
            onSettings = state::openSettings,
            onJourney = state::openJourney,
            onHelp = state::openHelp,
            onSecretTap = { state.secretTap() },
            secretTapCount = state.secretTapCount,
            onSecretTapsExpired = state::secretTapsExpired,
            greetings = state.greetings,
            confetti = state.greetingConfetti && state.screen == Screen.MENU,
            animations = settings.animations,
            onConfettiDone = state::greetingConfettiDone,
            appVersion = info.appVersion,
        )
    }
}

@Composable
internal fun LibraryRoute(state: AppState) {
    LaunchedEffect(state.libraryState.version) { state.libraryState.refreshCards() }
    LibraryScreen(
        cards = state.libraryState.cards,
        busy = state.busy,
        message = state.message,
        onOpen = state::openFromLibrary,
        onView = state::viewReplay,
        onAgain = state::againFromLibrary,
        onCompare = state::compareFromLibrary,
        onChallenge = state::challengeFromLibrary,
        onSend = state::sendFromLibrary,
        onDelete = state::delete,
        onStats = state::openStats,
        onMedals = state::openMedals,
        onOpenFile = state::openFile,
        onBack = state::backToMenu,
    )
}

@Composable
internal fun ReplayRoute(state: AppState, palette: AmaPalette, settings: Settings) {
    LaunchedEffect(state.replay.id) { state.loadReplay() }
    val viewed = state.replay.saved
    if (viewed != null) {
        ReplayScreen(
            viewed,
            animations = settings.animations,
            onBack = state::replayBack,
            onAgain = { state.replayAgain(viewed) },
            message = state.message,
            busy = state.busy,
        )
    } else {
        Loading(palette, state::replayBack)
    }
}

@Composable
internal fun SettingsRoute(state: AppState, haptics: Haptics) {
    SettingsScreen(
        settings = state.settings,
        journey = state.journey,
        message = state.message,
        onChange = state::changeSettings,
        onBack = state::leaveSettings,
        showVibration = haptics.available,
        tab = state.settingsTab,
        onTab = state::selectSettingsTab,
        onAdvanced = state::openAdvanced,
    )
}

@Composable
internal fun AdvancedRoute(state: AppState, info: DeviceInfo) {
    AdvancedScreen(
        settings = state.settings,
        info = info,
        logLines = state.logView,
        message = state.message,
        onChange = state::changeSettings,
        onViewLog = state::viewLog,
        onHideLog = state::hideLog,
        onSendLog = state::sendLog,
        onClearLog = state::clearLog,
        onReset = state::resetSettings,
        onBack = state::leaveAdvanced,
    )
}

@Composable
internal fun StatsRoute(state: AppState) {
    StatsScreen(state.stats, onBack = state::backToLibrary, message = state.message)
}

@Composable
internal fun JourneyRoute(state: AppState) {
    JourneyScreen(
        state.journey,
        chosen = state.settings.boardTheme,
        onChoose = { state.changeSettings(state.settings.copy(boardTheme = it)) },
        onBack = state::backToMenu,
        message = state.message,
    )
}

@Composable
internal fun HelpRoute(state: AppState, info: DeviceInfo) {
    HelpScreen(
        appVersion = info.appVersion,
        dedication = DEDICATION,
        firstStepsOn = !state.settings.tutorialSeen,
        onFirstStepsAgain = state::showFirstStepsAgain,
        onBack = state::backToMenu,
        message = state.message,
    )
}

@Composable
internal fun SecretRoute(state: AppState) {
    // The personal video is looked for once: its button shows only when there is one (GUIA.md section 10, improvement 37).
    LaunchedEffect(Unit) { state.secret.checkVideo() }
    SecretScreen(
        state.message,
        state.busy,
        showVideo = state.secret.video.let { it is VideoState.Ready || it is VideoState.Failed },
        onLetter = state::openLetter,
        onPuzzle = state::openPuzzle,
        onVideo = state::openVideo,
        onBack = state::backToMenu,
    )
}

@Composable
internal fun VideoRoute(state: AppState) {
    LaunchedEffect(Unit) { state.secret.checkVideo() }
    VideoScreen(state.secret.video, onFailed = state.secret::videoFailed, onBack = state::backToSecret)
}

@Composable
internal fun LetterRoute(state: AppState) {
    LaunchedEffect(Unit) { state.secret.loadLetter() }
    LetterScreen(state.secret.letter, loadPhoto = state.secret::loadPhoto, onBack = state::backToSecret)
}

@Composable
internal fun PhotoPickRoute(state: AppState) {
    LaunchedEffect(Unit) { state.secret.loadPhotos() }
    PhotoPickScreen(state.secret.photos, loadPhoto = state.secret::loadPhoto, onChoose = { state.choosePhoto(it) }, onBack = state::backToSecret)
}

@Composable
internal fun PuzzleRoute(state: AppState, palette: AmaPalette, settings: Settings, sounds: SoundPlayer) {
    val secret = state.secret
    // The table of the hints is built in the background, so the first «Pista» does not wait (improvement 34).
    LaunchedEffect(Unit) { secret.prepareHints() }
    val photo = secret.photo
    val puzzle = secret.puzzle
    if (photo == null || puzzle == null) {
        Loading(palette, state::backToSecret)
        return
    }
    val soundOn by rememberUpdatedState(settings.sound)
    val play = { sound: Sound -> if (soundOn) sounds.play(sound) }
    PuzzleScreen(
        photoName = photo,
        puzzle = puzzle,
        moves = secret.moves,
        justSolved = secret.justSolved,
        animations = settings.animations,
        loadPhoto = secret::loadPhoto,
        onTap = { tile -> if (secret.tap(tile)) play(if (secret.justSolved) Sound.FINISHED else Sound.MOVE) },
        onHint = { if (secret.hint()) play(if (secret.justSolved) Sound.FINISHED else Sound.MOVE) },
        onShuffle = { state.shufflePuzzle() },
        onCelebrated = secret::celebrated,
        onBack = state::backToSecret,
    )
}

@Composable
internal fun MedalsRoute(state: AppState) {
    MedalsScreen(state.stats.medalTiers, onBack = state::backToLibrary, message = state.message, marks = markTitles(state.stats.medalMarks))
}
