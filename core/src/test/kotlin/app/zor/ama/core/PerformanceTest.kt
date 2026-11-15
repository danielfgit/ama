package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * Performance baseline for the BFS state-space exploration (docs/TECNOLOGIA.md, section BFS).
 *
 * Baseline (Linux, JDK 25, 8 cores, 2026-11-15): exploring the 5 starting boards below visits
 * 12930 states in about 225-255 ms after warm-up. The limit is about 9 times the best measured time. It does not catch
 * small slowdowns. It catches large ones, for example copying the board on every call or an extra
 * level of nesting in successors().
 *
 * Known limitation: the time assertion runs in the normal `./gradlew test`, so it depends on machine speed and load.
 * On a slower or busy machine it can fail without any code change. We accept this and assume that this machine
 * is the baseline. If the test fails only on another machine, check the measured times before changing the code.
 */
class PerformanceTest {
    private val starts = listOf(
        board("Ta1 Ca2 Ab2 Db3 Rc1"),
        board("Ta1 Tb1 Ac3 Aa3 Rb2"),
        board("Ca1 Cb1 Tc3 Aa3 Db2"),
        board("Ta1 Tb1 Ca2 Cb2 Rc3"),
        board("Aa1 Ab1 Ca2 Cb2 Dc3"),
    )

    @Test
    fun `BFS over the state space of 5 boards stays within the time limit`() {
        // Warm-up, so the JIT compiler does not distort the measurement.
        exploreAll()
        val times = mutableListOf<Duration>()
        var states = 0
        repeat(3) { times += measureTime { states = exploreAll() } }
        val best = times.min()

        // The number of reachable boards depends only on the rules (GUIA.md section 3). If it changes, the rules changed.
        assertEquals(EXPECTED_STATES, states, "Reachable states changed: the movement rules changed")
        assertTrue(best < LIMIT, "BFS too slow: best of 3 runs was $best, limit is $LIMIT (times: $times)")
    }

    private fun exploreAll(): Int = starts.sumOf { explore(it) }

    private fun explore(start: Board): Int {
        val seen = HashSet<Board>().apply { add(start) }
        val queue = ArrayDeque<Board>().apply { add(start) }
        while (queue.isNotEmpty()) {
            for (next in queue.removeFirst().successors()) if (seen.add(next)) queue.add(next)
        }
        return seen.size
    }

    private companion object {
        const val EXPECTED_STATES = 12930
        val LIMIT = 2.seconds
    }
}
