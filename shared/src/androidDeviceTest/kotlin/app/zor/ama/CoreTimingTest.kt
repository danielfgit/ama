package app.zor.ama

import android.os.Build
import android.util.Log
import app.zor.ama.core.Difficulty
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Settings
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

    /**
     * GUIA.md section 10, improvement 29: making a game takes less than 2 s on the phone. 4x4 is the slow case, and
     * Difícil and Experto the slowest levels. It also measures the hint and "Continuar" on those games.
     */
    @Test
    fun measureLargeBoardTimes() {
        for (level in Difficulty.entries) for (pawns in listOf(false, true)) {
            val config = Settings(boardSize = 4, difficulty = level, pawns = pawns).newGameConfig()
            val games = ArrayList<app.zor.ama.core.Game>()
            val generate = (1L..LARGE_SEEDS).map { seed ->
                val (game, time) = measureTimedValue { GameGenerator.generate(seed, config) }
                games += game
                time
            }
            val name = "4x4 $level" + if (pawns) " pawns" else ""
            log(summary("$name generate", generate))
            val restore = games.take(5).map { game ->
                val text = SaveFormat.encode(GameSession.start(game).toSaved())
                measureTime { GameSession.resume(SaveFormat.decode(text)) }
            }
            log(summary("$name decode + restore", restore))
            val solve = games.take(5).flatMap { g -> g.challenges.map { c -> measureTime { Solver.solve(c.start, c.target) } } }
            log(summary("$name solve", solve))
        }
    }

    /**
     * Review 3.0 point 3 and review 3.1 point 8: "Faltan", the soft hint mark and the viewer run `Solver.solve` on
     * Dispatchers.Default (`BackgroundSearch.kt`), and a tap on "Pista" runs it too, from wherever the player is. The slow case is a board far from the Reto: the deepest level reachable from
     * the start of each challenge. The same cases as `PerformanceTest` in core. The limit decided is 50 ms on the phone.
     */
    @Test
    fun measureFarBoardTimes() {
        val cases = buildList {
            for (level in Difficulty.entries) for (holes in 0..2) for (pawns in listOf(false, true)) {
                val config = Settings(boardSize = 4, holes = holes, difficulty = level, pawns = pawns).newGameConfig()
                for (seed in 1L..2L) {
                    val challenge = GameGenerator.generate(seed, config).challenges.first()
                    for (far in Solver.levels(challenge.start).last().take(2)) add(far to challenge.target)
                }
            }
        }
        cases.take(3).forEach { (far, target) -> Solver.solve(far, target) } // warm-up
        val times = cases.map { (far, target) -> measureTime { Solver.solve(far, target) } }
        val sorted = times.sorted()
        log(summary("4x4 solve from far boards", times) + ", p95 ${sorted[sorted.size * 95 / 100]}")
    }

    private companion object {
        const val LARGE_SEEDS = 25L
        const val TAG = "AmaTiming"
        const val SEEDS = 20L
    }
}
