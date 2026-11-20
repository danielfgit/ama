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
        "%02d-%02d-%04d %02d:%02d".format(it.dayOfMonth, it.monthValue, it.year, it.hour, it.minute)
    }
