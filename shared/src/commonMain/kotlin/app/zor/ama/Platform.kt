package app.zor.ama

import androidx.compose.runtime.Composable

/** The Android back button or gesture calls [onBack] while [enabled]. Desktop has no back button: it does nothing. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
