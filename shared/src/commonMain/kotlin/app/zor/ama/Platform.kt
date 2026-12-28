package app.zor.ama

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.zor.ama.core.DayDate

/** True where the phone can play the personal video (GUIA.md section 10, improvement 37). Desktop has no player: no button. */
expect val canPlayVideo: Boolean

/** Plays [bytes], the personal video, inside the app. [onError] runs if the video cannot be played. */
@Composable
expect fun PersonalVideo(bytes: ByteArray, onError: () -> Unit, modifier: Modifier)

/** The Android back button or gesture calls [onBack] while [enabled]. On desktop the Esc key calls it (GUIA.md section 10, improvement 39). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * Today's date on this device, for the daily challenge (GUIA.md section 10, improvement 16). It is the local date,
 * so two players in the same time zone get the same game on the same day.
 */
expect fun today(): DayDate

/** The current time in milliseconds since 1970 (UTC). It names new games and dates the statistics. */
expect fun nowMillis(): Long

/** [millis] as the local date and time the players read, `20-11-2026 14:23`. */
expect fun formatDateTime(millis: Long): String

/** `dd-MM-yyyy HH:mm` with Latin digits, whatever the language of the device (`format` would follow the locale). */
internal fun dateTimeText(day: Int, month: Int, year: Int, hour: Int, minute: Int): String =
    "${two(day)}-${two(month)}-${year.toString().padStart(4, '0')} ${two(hour)}:${two(minute)}"

private fun two(n: Int): String = n.toString().padStart(2, '0')

/** [millis] as ISO 8601 with milliseconds and the zone of the device, `2026-11-24T14:23:05.120+01:00`. It stamps the entries of the log. */
expect fun isoTime(millis: Long): String

/** The name of the class of [error], for the log (the message is never logged). */
internal expect fun errorClassName(error: Throwable): String

/** The frames of the trace of [error], one text each, for the log. Only the code places, never the message. */
internal expect fun stackFrames(error: Throwable): List<String>

/**
 * Sends the exceptions that nothing handles to [log] (as `crash`) and then to the handler that was there before, so the
 * app closes as it did. Calling it again (the phone turns and Android builds a new activity) replaces the log and never
 * stacks a second handler.
 */
expect fun installCrashLogging(log: AppLog)
