package app.zor.ama

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Android plays the personal video with the system VideoView, so there is no new dependency (GUIA.md section 10, improvement 37). */
actual val canPlayVideo: Boolean = true

@Composable
actual fun PersonalVideo(bytes: ByteArray, onError: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val failed by rememberUpdatedState(onError)
    // VideoView plays a file, not bytes: the video goes to the cache first, away from the main thread. "" is "not yet".
    val path by produceState(initialValue = "", bytes) {
        val written = withContext(Dispatchers.IO) {
            runCatching { File(context.cacheDir, "personal/video.mp4").apply { parentFile?.mkdirs(); writeBytes(bytes) }.absolutePath }.getOrNull()
        }
        if (written == null) failed() else value = written
    }
    val file = path
    if (file.isNotEmpty()) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                    setOnErrorListener { _, _, _ -> failed(); true }
                    setVideoPath(file)
                    start()
                }
            },
            modifier = modifier,
            onRelease = { it.stopPlayback() },
        )
    }
}
