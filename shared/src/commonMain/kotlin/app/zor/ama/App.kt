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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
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
 *
 * [App] only draws and connects. The state and what the app does with it are in [AppState].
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
        val scope = rememberCoroutineScope()
        val state = rememberSaveable(
            saver = appStateSaver { AppState(library, legacyStore, settingsStore, statsStore, files, scope, initial = it) },
        ) { AppState(library, legacyStore, settingsStore, statsStore, files, scope) }
        val settings = state.settings
        // Light or dark mode (GUIA.md section 10, improvement 13). Android changes the colour of the status bar icons.
        val palette = AmaPalettes.of(settings.lightMode, settings.highContrast)
        // High contrast is black, so the icons of the status bar are light (improvement 20).
        LaunchedEffect(settings.lightMode, settings.highContrast) { onLightModeChange(isLightBackground(settings.lightMode, settings.highContrast)) }
        // The song plays in the menu and the settings, not in a game, and only with Sound on.
        MenuMusic(sounds, enabled = settings.sound && state.game == null)

        LaunchedEffect(Unit) { state.migrate() }
        LaunchedEffect(state.libraryVersion, state.game == null) { state.refreshContinue() }
        LaunchedEffect(state.libraryVersion, state.game == null, state.screen) { state.refreshCards() }
        LaunchedEffect(state.compareKey) { state.loadComparison() }
        LaunchedEffect(state.game?.id, state.game?.showingSummary, state.libraryVersion) { state.refreshOpponent() }
        LaunchedEffect(state.replayId, state.screen) { state.loadReplay() }
        LaunchedEffect(events.exitRequested) {
            if (events.exitRequested) {
                events.exitRequested = false
                state.exitRequested(onExit)
            }
        }
        LaunchedEffect(events.received) {
            val read = events.received ?: return@LaunchedEffect
            events.received = null
            state.received(read)
        }

        CompositionLocalProvider(LocalAmaPalette provides palette) {
            val current = state.game
            val shownComparison = state.comparison
            if (state.compareKey != null) {
                if (shownComparison != null) ComparisonScreen(shownComparison, onBack = state::closeComparison)
                else {
                    // Loading: Back must not close the app.
                    PlatformBackHandler(enabled = true, onBack = state::closeComparison)
                    Box(modifier = Modifier.fillMaxSize().background(palette.background))
                }
            } else if (current != null) {
                // The sounds of the game, only with Sound on. The setting is read when the sound is made.
                val soundOn by rememberUpdatedState(settings.sound)
                val vibrationOn by rememberUpdatedState(settings.vibration)
                SideEffect {
                    current.onSound = { if (soundOn) sounds.play(it) }
                    current.onHaptic = { if (vibrationOn) haptics.vibrate() }
                    state.bindGame(current)
                }
                PlatformBackHandler(enabled = true, onBack = state::closeGame)
                GameContent(
                    current,
                    onBack = state::closeGame,
                    palette = palette,
                    onSend = { state.sendGame(current) },
                    onShareResult = files::shareText,
                    onAgain = { state.startAgain(current.toSaved()) },
                    onChallenge = { state.sendChallenge(current.toSaved(), current::showError) },
                    onCompare = state.opponentId?.let { other -> { state.compareGame(current.id, other) } },
                    settings = settings,
                    newMedals = state.stats.medalsEarnedBy(current.id).sortedBy { it.ordinal },
                )
            } else when (state.screen) {
                Screen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    message = state.settingsMessage,
                    onChange = state::changeSettings,
                    onBack = state::leaveSettings,
                    showVibration = haptics.available,
                )
                Screen.LIBRARY -> LibraryScreen(
                    cards = state.cards,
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
                Screen.REPLAY -> {
                    val viewed = state.replaySaved
                    if (viewed != null) {
                        ReplayScreen(
                            viewed,
                            animations = settings.animations,
                            onBack = state::replayBack,
                            onAgain = { state.replayAgain(viewed) },
                        )
                    } else {
                        // Loading: Back must not close the app.
                        PlatformBackHandler(enabled = true, onBack = state::replayBack)
                        Box(modifier = Modifier.fillMaxSize().background(palette.background))
                    }
                }
                Screen.STATS -> StatsScreen(state.stats, onBack = state::backToLibrary)
                Screen.MEDALS -> MedalsScreen(state.stats.medals, onBack = state::backToLibrary)
                Screen.MENU -> {
                    // The presentation appears when the app starts and each time the player comes back (improvement 9).
                    Box(modifier = Modifier.fillMaxSize().appear(Unit, settings.animations)) {
                        MenuScreen(
                            hasSave = state.continueId != null,
                            busy = state.busy,
                            message = state.message,
                            onNew = state::newGame,
                            onDaily = state::daily,
                            onContinue = state::continueGame,
                            onLibrary = state::openLibrary,
                            onSettings = state::openSettings,
                        )
                    }
                }
            }
        }
    }
}
