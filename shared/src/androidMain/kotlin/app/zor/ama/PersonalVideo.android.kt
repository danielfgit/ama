package app.zor.ama

import android.content.Context
import android.view.KeyEvent
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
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
    val back by rememberUpdatedState(LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher)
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
                    setMediaController(VideoControls(ctx) { back?.onBackPressed() }.also { it.setAnchorView(this) })
                    setOnErrorListener { _, _, _ -> failed(); true }
                    setVideoPath(file)
                    start()
                }
            },
            modifier = modifier,
            onRelease = {
                it.setMediaController(null) // Hides the controls: they are a window of their own and would stay over the corner.
                it.stopPlayback()
            },
        )
    }
}

/**
 * The system controls. They are a window with the focus, so while they show they get the Back key and the screen does not:
 * they pass it on, and Back returns to the corner (GUIA.md section 10, improvement 37).
 */
private class VideoControls(context: Context, private val onBack: () -> Unit) : MediaController(context) {
    // Without a focused view, a window drops the keys: after a touch on the video no button of the controls has the focus.
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestFocus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
        return true
    }
}
