package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import app.zor.ama.core.BoardTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
 * (improvement 20). [log] is the error log and [deviceInfo] the data of the device for the advanced screen (improvement 25).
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
    log: AppLog = NoAppLog,
    deviceInfo: DeviceInfo = DeviceInfo("-", "-", "-", "-"),
    personal: PersonalFiles = ResourcePersonalFiles,
) {
    // The fonts of the design (docs/DISENO.md section 6) for the whole app.
    AmaTheme {
        val scope = rememberCoroutineScope()
        val state = rememberSaveable(
            saver = appStateSaver { AppState(library, legacyStore, settingsStore, statsStore, files, scope, initial = it, log = log, personal = personal) },
        ) { AppState(library, legacyStore, settingsStore, statsStore, files, scope, log = log, personal = personal) }
        val settings = state.settings
        // Light or dark mode (GUIA.md section 10, improvement 13). Android changes the colour of the status bar icons.
        val palette = AmaPalettes.of(settings.lightMode, settings.highContrast)
        // High contrast is black, so the icons of the status bar are light (improvement 20).
        LaunchedEffect(settings.lightMode, settings.highContrast) { onLightModeChange(isLightBackground(settings.lightMode, settings.highContrast)) }
        // The song plays in the menu and the settings, not in a game, and only with Sound on.
        MenuMusic(sounds, enabled = settings.sound && state.game == null && state.screen != Screen.VIDEO)

        LaunchedEffect(Unit) { state.migrate() }
        // The greeting of today, if fechas.txt has one (GUIA.md section 10, improvement 35).
        LaunchedEffect(Unit) { state.loadSurprise(runCatching { today() }.getOrNull()) }
        // Before the received file, which is a newer operation and wins.
        LaunchedEffect(Unit) { state.resumeCreation() }
        LaunchedEffect(events.exitRequested) {
            if (events.exitRequested) {
                events.exitRequested = false
                state.exitRequested(onExit)
            }
        }
        LaunchedEffect(events.received) {
            val read = events.received ?: return@LaunchedEffect
            // The file stays in [events] until it is dealt with: if the phone turns while it is read, it is not lost.
            state.received(onHandled = { if (events.received === read) events.received = null }, read = read)
        }

        // The theme of the board the player earned (improvement 32). High contrast keeps the usual one.
        val boardTheme = state.journey.themeFor(settings.boardTheme, settings.highContrast)
        CompositionLocalProvider(LocalAmaPalette provides palette, LocalBoardTheme provides boardTheme) {
            val current = state.game
            when {
                state.compare.key != null -> ComparisonRoute(state, palette)
                current != null -> GameRoute(state, current, palette, settings, files, sounds, haptics)
                else -> when (state.screen) {
                    Screen.MENU -> MenuRoute(state, settings, deviceInfo)
                    Screen.LIBRARY -> LibraryRoute(state)
                    Screen.REPLAY -> ReplayRoute(state, palette, settings)
                    Screen.SETTINGS -> SettingsRoute(state, haptics)
                    Screen.ADVANCED -> AdvancedRoute(state, deviceInfo)
                    Screen.STATS -> StatsRoute(state)
                    Screen.MEDALS -> MedalsRoute(state)
                    Screen.JOURNEY -> JourneyRoute(state)
                    Screen.SECRET -> SecretRoute(state)
                    Screen.LETTER -> LetterRoute(state)
                    Screen.PUZZLE_PICK -> PhotoPickRoute(state)
                    Screen.PUZZLE -> PuzzleRoute(state, palette, settings, sounds)
                    Screen.HELP -> HelpRoute(state, deviceInfo)
                    Screen.VIDEO -> VideoRoute(state)
                }
            }
        }
    }
}
