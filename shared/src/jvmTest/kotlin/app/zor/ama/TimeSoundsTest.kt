package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** GUIA.md section 10, improvement 10: the tic-tac of the last 15 seconds and the sound of the time running out. */
class TimeSoundsTest {
    private val time = TestTimeSource()
    private val heard = mutableListOf<Sound>()

    private fun timed(limit: TimeLimit? = TimeLimit.NORMAL) =
        GameState(GameSession.start(GameGenerator.generate(1L), limit), id = "p-1-1111", timeSource = time).also { it.onSound = { s -> heard += s } }

    private fun limitOf(state: GameState) = timeLimitMillis(state.challenge.minMoves, TimeLimit.NORMAL)

    /** Lets the clock run until [remaining] ms are left, with the clock on. */
    private fun GameState.runUntil(remaining: Long) {
        startClock()
        time += (limitOf(this) - remaining).milliseconds
    }

    @Test
    fun `GUIA 10-10 the interval goes from one second to a quarter of a second`() {
        assertEquals(1000L, tickIntervalMillis(15_000))
        assertEquals(250L, tickIntervalMillis(0))
        assertEquals(625L, tickIntervalMillis(7_500))
        assertEquals(1000L, tickIntervalMillis(60_000), "more than 15 s left: the slowest")
        assertEquals(250L, tickIntervalMillis(-5), "never faster than the end")
    }

    @Test
    fun `GUIA 10-10 the tic-tac starts at a quarter of the time, 15 seconds at least`() {
        assertEquals(30_000L, ticStartMillis(120_000))
        assertEquals(90_000L, ticStartMillis(360_000))
        assertEquals(15_000L, ticStartMillis(40_000), "a short challenge keeps 15 s")
        assertEquals(15_000L, ticStartMillis(60_000))
    }

    @Test
    fun `GUIA 10-10 the interval goes from one second to a quarter of a second between the start and the end`() {
        assertEquals(1000L, tickIntervalMillis(90_000, 90_000))
        assertEquals(625L, tickIntervalMillis(45_000, 90_000))
        assertEquals(250L, tickIntervalMillis(0, 90_000))
    }

    @Test
    fun `GUIA 10-10 a long challenge starts the tic-tac before its last 15 seconds`() {
        val long = timed()
        val quarter = ticStartMillis(limitOf(long))
        assertTrue(quarter > 15_000, "the first challenge has 2 minutes at least: $quarter")
        long.runUntil(quarter + 500)
        long.tick()
        assertTrue(heard.none { it == Sound.TICK }, "still before the quarter")
        time += 700.milliseconds
        long.tick()
        assertEquals(listOf(Sound.TICK), heard, "a quarter of the time is left")
    }

    @Test
    fun `GUIA 10-10 there is no tic-tac before its start`() {
        val state = timed()
        state.runUntil(ticStartMillis(limitOf(state)) + 500)
        repeat(3) { state.tick(); time += 200.milliseconds }
        assertTrue(heard.none { it == Sound.TICK }, heard.toString())
    }

    @Test
    fun `GUIA 10-10 the tic-tac starts when its time comes`() {
        val state = timed()
        state.runUntil(ticStartMillis(limitOf(state)) - 100)
        state.tick()
        assertEquals(listOf(Sound.TICK), heard)
    }

    @Test
    fun `GUIA 10-10 the tics come closer until the end`() {
        val state = timed()
        val limit = limitOf(state)
        state.runUntil(ticStartMillis(limit) + 400)
        val tickTimes = mutableListOf<Long>()
        // The screen ticks every 200 ms.
        while (state.status == app.zor.ama.core.GameStatus.PLAYING) {
            val before = heard.count { it == Sound.TICK }
            state.tick()
            if (heard.count { it == Sound.TICK } > before) tickTimes += limit - (state.remainingMillis ?: 0)
            time += 200.milliseconds
        }
        assertTrue(tickTimes.size in 30..80, "about 30 s, from one per second to four: ${tickTimes.size} tics")
        val gaps = tickTimes.zipWithNext { a, b -> b - a }
        assertTrue(gaps.first() >= 800, "the first gap is about one second: ${gaps.first()}")
        assertTrue(gaps.last() <= 400, "the last gap is about a quarter of a second: ${gaps.last()}")
        assertTrue(gaps.first() > gaps.last())
    }

    @Test
    fun `GUIA 10-10 the sound of failing comes once when the time runs out, after the tics`() {
        val state = timed()
        state.runUntil(1_000)
        time += 5_000.milliseconds
        state.tick()
        assertTrue(state.lost)
        assertEquals(1, heard.count { it == Sound.TIME_UP })
        assertEquals(Sound.TIME_UP, heard.last())
        val count = heard.size
        repeat(5) { time += 200.milliseconds; state.tick() }
        assertEquals(count, heard.size, "a lost game is silent")
    }

    @Test
    fun `GUIA 10-10 a game without the time limit has no tic-tac`() {
        val state = timed(limit = null)
        state.startClock()
        time += 3_600_000.milliseconds
        repeat(5) { state.tick(); time += 200.milliseconds }
        assertTrue(heard.isEmpty(), heard.toString())
    }

    @Test
    fun `GUIA 10-10 the tic-tac is silent while the clock is stopped, in the background`() {
        val state = timed()
        state.runUntil(10_000)
        state.stopClock()
        heard.clear()
        repeat(10) { time += 200.milliseconds; state.tick() }
        assertTrue(heard.isEmpty(), "the app is in the background: $heard")
    }

    @Test
    fun `GUIA 10-10 a solved challenge stops the tic-tac`() {
        val state = timed()
        state.runUntil(12_000)
        state.tick()
        repeat(state.challenge.minMoves) { state.hint() }
        assertTrue(state.solved)
        heard.clear()
        repeat(10) { time += 200.milliseconds; state.tick() }
        assertTrue(heard.none { it == Sound.TICK }, "waiting for Siguiente has no clock: $heard")
    }
}
