package app.zor.ama

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "AMA",
        icon = appPicture(),
    ) {
        App()
    }
}
