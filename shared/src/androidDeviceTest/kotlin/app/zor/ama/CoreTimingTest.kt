package app.zor.ama

import android.os.Build
import android.util.Log
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Solver
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.measureTime
import kotlin.time.measureTimedValue

/**
 * Finding 12: how long `generate`, `restore` and `solve` take on a real phone. They block the thread, so phase 6
 * calls them from `Dispatchers.Default`; these times say whether the player would see a wait.
 *
 * It only measures and writes the times to Logcat (tag `AmaTiming`). It has no time limits: a phone is not a
 * stable benchmark. Run with a phone or emulator connected:
 *   ./gradlew :shared:connectedAndroidDeviceTest
 *   adb logcat -d -s AmaTiming
 * The test runs in a debug build, so the times are an upper bound for the release app.
 */
class CoreTimingTest {
    private fun log(text: String) {
        Log.i(TAG, text)
    }

    private fun summary(name: String, times: List<Duration>): String {
        val sorted = times.sorted()
        return "$name: first ${times.first()}, median ${sorted[sorted.size / 2]}, max ${sorted.last()} (${times.size} runs)"
    }

    @Test
    fun measureCoreTimes() {
        log("Device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")

        // 1. New game. The first run includes class loading, as when the player opens the app.
        val games = ArrayList<app.zor.ama.core.Game>()
        val generateTimes = (1L..SEEDS).map { seed ->
            val (game, time) = measureTimedValue { GameGenerator.generate(seed) }
            games += game
            time
        }
        log(summary("generate", generateTimes))
        // The same seed gives the same game on the phone as on the PC (golden test of seed 1 in core).
        assertEquals(7, games.first().challenges.size)

        // 2. Load a save: decode the text and restore the game (what "Continuar" does).
        val texts = games.map { SaveFormat.encode(GameSession.start(it).toSaved()) }
        val restoreTimes = texts.map { text -> measureTime { GameSession.resume(SaveFormat.decode(text)) } }
        log(summary("decode + restore", restoreTimes))

        // 3. Hint: a shortest solution from the start of each challenge, the longest search a hint can need.
        val solveTimes = games.flatMap { game ->
            game.challenges.map { challenge -> measureTime { Solver.solve(challenge.start, challenge.target) } }
        }
        log(summary("solve (hint from the challenge start)", solveTimes))
    }

    private companion object {
        const val TAG = "AmaTiming"
        const val SEEDS = 20L
    }
}
