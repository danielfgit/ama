package app.zor.ama

import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Image
import java.awt.Dimension
import java.awt.Toolkit

/** The first size of the window (GUIA.md section 10, improvement 39), and the share of the screen it may take. */
private const val START_WIDTH = 1100
private const val START_HEIGHT = 800
private const val SCREEN_SHARE = 0.9

/** The smallest size of the window: the menu and the game fit without cutting an edge. */
private const val MIN_WIDTH = 480
private const val MIN_HEIGHT = 640

fun main() = application {
    val events = remember { AppEvents() }
    val library = remember { FileGameLibrary(desktopLibraryDir()) }
    val legacyStore = remember { FileTextStore(desktopSaveFile()) }
    val sounds = remember { DesktopSoundPlayer() }
    val settingsStore = remember { FileTextStore(desktopSettingsFile()) }
    val statsStore = remember { FileTextStore(desktopStatsFile()) }
    // The error log (GUIA.md section 10, improvement 25): written once at the start, and every unhandled exception.
    val deviceInfo = remember { desktopDeviceInfo() }
    val log = remember { FileAppLog(desktopLogDir()).also { installCrashLogging(it); it.logStart(deviceInfo) } }
    val keys = remember { WindowKeys() }
    val windowState = rememberWindowState(
        size = remember { startSize() },
        position = WindowPosition(Alignment.Center),
    )
    Window(
        // Closing the window first asks to save the open game (GUIA.md section 8).
        onCloseRequest = { events.exitRequested = true },
        state = windowState,
        title = windowTitle(TITLE_NAMES, deviceInfo.appVersion),
        icon = remember { windowIcon() },
        // Esc (the back button of desktop) and the focus ring.
        onPreviewKeyEvent = keys::onPreviewKey,
    ) {
        remember { window.minimumSize = Dimension(MIN_WIDTH, MIN_HEIGHT) }
        val files = remember { DesktopGameFiles(events, log) { window } }
        DesktopKeyboard(keys) {
            App(library = library, legacyStore = legacyStore, settingsStore = settingsStore, statsStore = statsStore, files = files, events = events, sounds = sounds, log = log, deviceInfo = deviceInfo, onExit = ::exitApplication)
        }
    }
}

/** The icon of the installers. The picture of the menu can be the personal one, and the icon must not change (GUIA.md section 10, improvement 38). */
internal fun windowIcon(): Painter {
    val png = checkNotNull(AppEvents::class.java.getResourceAsStream("/ama.png")) { "ama.png is not in the resources" }.use { it.readBytes() }
    return BitmapPainter(Image.makeFromEncoded(png).toComposeImageBitmap())
}

/** 1100 x 800, or 90 % of the screen when the screen is smaller. */
private fun startSize(): DpSize {
    val screen = runCatching { Toolkit.getDefaultToolkit().screenSize }.getOrNull()
    val width = screen?.let { minOf(START_WIDTH, (it.width * SCREEN_SHARE).toInt()) } ?: START_WIDTH
    val height = screen?.let { minOf(START_HEIGHT, (it.height * SCREEN_SHARE).toInt()) } ?: START_HEIGHT
    return DpSize(maxOf(width, MIN_WIDTH).dp, maxOf(height, MIN_HEIGHT).dp)
}
