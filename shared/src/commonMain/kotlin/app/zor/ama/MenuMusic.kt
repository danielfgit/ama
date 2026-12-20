package app.zor.ama

import ama.shared.generated.resources.Res
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * The song of the presentation (GUIA.md section 9, improvement 9). It plays while [enabled] (Sound is on and no game is
 * open) and the app is visible: it stops in the background and starts again when the app comes back. It loops only
 * without a dedication ([songLoops]). If the song cannot be read, there is no song and the game goes on.
 */
/**
 * The song loops only without `ama.dedication` (the public build). The personal song, with a dedication, plays once
 * (decided 20-12-2026, GUIA.md section 9).
 */
internal fun songLoops(dedication: String): Boolean = dedication.isBlank()

@Composable
fun MenuMusic(sounds: SoundPlayer, enabled: Boolean) {
    val loop = songLoops(DEDICATION)
    var song by remember { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(enabled) {
        if (enabled && song == null) song = runCatching { Res.readBytes("files/presentacion.wav") }.getOrNull()
    }
    val owner = LocalLifecycleOwner.current
    val wav = song
    DisposableEffect(enabled, wav, owner) {
        if (!enabled || wav == null) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> sounds.startMusic(wav, loop)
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
