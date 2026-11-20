package app.zor.ama

import androidx.compose.runtime.Composable
import app.zor.ama.core.DayDate
import java.io.File

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

actual fun today(): DayDate = java.time.LocalDate.now().let { DayDate(it.year, it.monthValue, it.dayOfMonth) }

/**
 * The folder of the app data on desktop: the saved game and the settings. Windows: `%APPDATA%\AMA`. Linux:
 * `$XDG_DATA_HOME/ama`, or `~/.local/share/ama`.
 */
fun desktopDataDir(): File = desktopSaveDir(
    os = System.getProperty("os.name"),
    appData = System.getenv("APPDATA"),
    xdg = System.getenv("XDG_DATA_HOME"),
    home = System.getProperty("user.home"),
)

/** The file of the saved game on desktop (GUIA.md section 8). */
fun desktopSaveFile(): File = File(desktopDataDir(), "partida.json")

/** The file of the settings on desktop, apart from the games (GUIA.md section 10, improvement 25). */
fun desktopSettingsFile(): File = File(desktopDataDir(), "ajustes.json")

/** The folder of the app data. An empty `XDG_DATA_HOME` counts as missing (XDG specification). */
internal fun desktopSaveDir(os: String, appData: String?, xdg: String?, home: String): File = when {
    os.startsWith("Windows") && appData != null -> File(appData, "AMA")
    else -> File(xdg?.takeIf { it.isNotBlank() } ?: "$home/.local/share", "ama")
}
