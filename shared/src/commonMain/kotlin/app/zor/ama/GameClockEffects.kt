package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/** Milliseconds between two ticks of the clock while the game has a time limit (GUIA.md section 10, improvement 2). */
private const val TICK_MILLIS = 200L


/**
 * Runs the clock of the challenge while the app is visible (GUIA.md section 7). On Android, ON_STOP comes when the
 * app goes to the background or the screen turns off. On desktop, when the window is minimised. Leaving the screen
 * stops the clock too.
 */
@Composable
internal fun ChallengeClock(game: GameState) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(game, owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> game.startClock()
                Lifecycle.Event.ON_STOP -> game.stopClock()
                else -> Unit
            }
        }
        // Adding the observer sends ON_START at once if the app is already visible.
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            game.stopClock()
        }
    }
}

/**
 * Ticks the clock a few times a second while the game has a time limit (GUIA.md section 10, improvement 2), so the
 * remaining time moves and a lost game is noticed. It ticks only while the app is visible: in the background the clock
 * is stopped ([ChallengeClock]).
 */
@Composable
internal fun GameTicker(game: GameState) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(game, lifecycleOwner) {
        if (game.hasTimeLimit) lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(TICK_MILLIS)
                game.tick()
            }
        }
    }
}
