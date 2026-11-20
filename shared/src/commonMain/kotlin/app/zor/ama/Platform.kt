package app.zor.ama

import androidx.compose.runtime.Composable
import app.zor.ama.core.DayDate

/** The Android back button or gesture calls [onBack] while [enabled]. Desktop has no back button: it does nothing. */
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
