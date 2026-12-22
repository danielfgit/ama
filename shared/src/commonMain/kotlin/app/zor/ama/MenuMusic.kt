package app.zor.ama

import ama.shared.generated.resources.Res
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The song starts again only when it loops, or when it has not played yet in this launch (GUIA.md section 9). It counts
 * as played from the moment it starts.
 */
internal fun songStarts(loop: Boolean, played: Boolean): Boolean = loop || !played

/**
 * The song of the presentation (GUIA.md section 9, improvement 9). It plays while [enabled] (Sound is on and no game is
 * open) and the app is visible: it stops in the background. Without a dedication it loops and starts again when the app
 * comes back. In the personal build ([PERSONAL_BUILD]) it plays once per launch ([songStarts]); turning the phone keeps
 * that memory. If the song cannot be read, there is no song and the game goes on.
 */
@Composable
fun MenuMusic(sounds: SoundPlayer, enabled: Boolean) {
    val loop = !PERSONAL_BUILD
    // Saved across turning the phone, forgotten on a new launch.
    var played by rememberSaveable { mutableStateOf(false) }
    var song by remember { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(enabled) {
        // Away from the main thread: a resource is read on the thread that asks, and a personal song has tens of MB. Not at all
        // when it will not play again (the personal build, after turning the phone).
        if (enabled && song == null && songStarts(loop, played)) song = withContext(Dispatchers.Default) {
            runCatching { Res.readBytes("files/presentacion.wav").also(sounds::prepareMusic) }.getOrNull()
        }
    }
    val owner = LocalLifecycleOwner.current
    val wav = song
    DisposableEffect(enabled, wav, owner) {
        if (!enabled || wav == null) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (songStarts(loop, played)) {
                    played = true
                    sounds.startMusic(wav, loop)
                }
                Lifecycle.Event.ON_STOP -> sounds.stopMusic()
                else -> Unit
            }
        }
        // Adding the observer sends ON_START at once if the app is already visible.
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            sounds.stopMusic()
        }
    }
}
