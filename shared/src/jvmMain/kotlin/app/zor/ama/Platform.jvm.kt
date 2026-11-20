package app.zor.ama

import androidx.compose.runtime.Composable
import java.io.File

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

/**
 * The file of the saved game on desktop. Windows: `%APPDATA%\AMA\partida.json`. Linux:
 * `$XDG_DATA_HOME/ama/partida.json`, or `~/.local/share/ama/partida.json`.
 */
fun desktopSaveFile(): File {
    val appData = System.getenv("APPDATA")
    val windows = System.getProperty("os.name").startsWith("Windows")
    val dir = when {
        windows && appData != null -> File(appData, "AMA")
        else -> File(System.getenv("XDG_DATA_HOME") ?: (System.getProperty("user.home") + "/.local/share"), "ama")
    }
    return File(dir, "partida.json")
}
