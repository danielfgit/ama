package app.zor.ama

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Desktop has no video player: the corner has no «Vídeo» button (GUIA.md section 10, improvement 37). */
actual val canPlayVideo: Boolean = false

@Composable
actual fun PersonalVideo(bytes: ByteArray, onError: () -> Unit, modifier: Modifier) = Unit
