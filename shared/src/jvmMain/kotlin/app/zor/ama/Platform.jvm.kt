package app.zor.ama

import androidx.compose.runtime.Composable
import java.io.File

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

/**
 * The file of the saved game on desktop. Windows: `%APPDATA%\AMA\partida.json`. Linux:
 * `$XDG_DATA_HOME/ama/partida.json`, or `~/.local/share/ama/partida.json`.
 */
fun desktopSaveFile(): File = File(
    desktopSaveDir(
        os = System.getProperty("os.name"),
        appData = System.getenv("APPDATA"),
        xdg = System.getenv("XDG_DATA_HOME"),
        home = System.getProperty("user.home"),
    ),
    "partida.json",
)

/** The folder of the saved game. An empty `XDG_DATA_HOME` counts as missing (XDG specification). */
internal fun desktopSaveDir(os: String, appData: String?, xdg: String?, home: String): File = when {
    os.startsWith("Windows") && appData != null -> File(appData, "AMA")
    else -> File(xdg?.takeIf { it.isNotBlank() } ?: "$home/.local/share", "ama")
}
