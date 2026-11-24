package app.zor.ama

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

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
    Window(
        // Closing the window first asks to save the open game (GUIA.md section 8).
        onCloseRequest = { events.exitRequested = true },
        title = "AMA",
        icon = appPicture(),
    ) {
        val files = remember { DesktopGameFiles(events, log) { window } }
        App(library = library, legacyStore = legacyStore, settingsStore = settingsStore, statsStore = statsStore, files = files, events = events, sounds = sounds, log = log, deviceInfo = deviceInfo, onExit = ::exitApplication)
    }
}
