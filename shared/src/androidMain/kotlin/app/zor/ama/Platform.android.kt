package app.zor.ama

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import app.zor.ama.core.DayDate

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)

// java.time is available from Android 8 (API 26), the minimum of the app.
actual fun today(): DayDate = java.time.LocalDate.now().let { DayDate(it.year, it.monthValue, it.dayOfMonth) }

actual fun nowMillis(): Long = System.currentTimeMillis()

actual fun formatDateTime(millis: Long): String =
    java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), java.time.ZoneId.systemDefault()).let {
        dateTimeText(it.dayOfMonth, it.monthValue, it.year, it.hour, it.minute)
    }

actual fun isoTime(millis: Long): String =
    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX")
        .format(java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), java.time.ZoneId.systemDefault()))

internal actual fun errorClassName(error: Throwable): String = error.javaClass.name

internal actual fun stackFrames(error: Throwable): List<String> = error.stackTrace.map { it.toString() }

/** Writes the crash to the log and calls the handler that was there before (on Android, the one that closes the app). */
private class CrashLogger(val log: AppLog, val previous: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            log.error(LogEvent.CRASH, error)
        } catch (e: Throwable) {
            // The log must never hide the crash.
        }
        previous?.uncaughtException(thread, error)
    }
}

actual fun installCrashLogging(log: AppLog) {
    val current = Thread.getDefaultUncaughtExceptionHandler()
    val previous = if (current is CrashLogger) current.previous else current
    Thread.setDefaultUncaughtExceptionHandler(CrashLogger(log, previous))
}
