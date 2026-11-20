package app.zor.ama

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    val exit = remember { ExitRequest() }
    val store = remember { FileGameStore(desktopSaveFile()) }
    Window(
        // Closing the window first asks to save the open game (GUIA.md section 8).
        onCloseRequest = { exit.pending = true },
        title = "AMA",
        icon = appPicture(),
    ) {
        App(store = store, exit = exit, onExit = ::exitApplication)
    }
}
