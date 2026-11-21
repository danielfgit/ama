package app.zor.ama

import androidx.compose.runtime.Composable
import app.zor.ama.core.DayDate
import java.io.File

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

actual fun today(): DayDate = java.time.LocalDate.now().let { DayDate(it.year, it.monthValue, it.dayOfMonth) }

actual fun nowMillis(): Long = System.currentTimeMillis()

actual fun formatDateTime(millis: Long): String =
    java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), java.time.ZoneId.systemDefault()).let {
        dateTimeText(it.dayOfMonth, it.monthValue, it.year, it.hour, it.minute)
    }

/**
 * The folder of the app data on desktop: `partidas/` (the saved games), `ajustes.json`, `estadisticas.json` and, if it
 * still exists, the old `partida.json`. Windows: `%APPDATA%\AMA`. Linux: `$XDG_DATA_HOME/ama`, or `~/.local/share/ama`.
 */
fun desktopDataDir(): File = desktopSaveDir(
    os = System.getProperty("os.name"),
    appData = System.getenv("APPDATA"),
    xdg = System.getenv("XDG_DATA_HOME"),
    home = System.getProperty("user.home"),
)

/** The saved game of version 1.3 or older on desktop. It moves to the library (GUIA.md section 8). */
fun desktopSaveFile(): File = File(desktopDataDir(), "partida.json")

/** The folder of the saved games on desktop, one file per game (GUIA.md section 8, Mis partidas). */
fun desktopLibraryDir(): File = File(desktopDataDir(), "partidas")

/** The file of the settings on desktop, apart from the games (GUIA.md section 10, improvement 25). */
fun desktopSettingsFile(): File = File(desktopDataDir(), "ajustes.json")

/** The file of the statistics on desktop, apart from the games and the settings (GUIA.md section 10, improvement 21). */
fun desktopStatsFile(): File = File(desktopDataDir(), "estadisticas.json")

/** The folder of the app data. An empty `XDG_DATA_HOME` counts as missing (XDG specification). */
internal fun desktopSaveDir(os: String, appData: String?, xdg: String?, home: String): File = when {
    os.startsWith("Windows") && appData != null -> File(appData, "AMA")
    else -> File(xdg?.takeIf { it.isNotBlank() } ?: "$home/.local/share", "ama")
}
