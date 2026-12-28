package app.zor.ama.core

import org.junit.jupiter.api.Tag
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

/**
 * Time limits for the BFS and the generator (docs/TECNOLOGIA.md, section BFS). They run only with
 * `./gradlew :core:performanceTest`, not in `./gradlew test`: a time depends on machine speed and load, so on a
 * slow or busy machine it can fail without any code change. The number of reachable boards, which depends only on the
 * rules, is checked in `SolverTest` and does run in `./gradlew test`.
 *
 * Baseline (Linux, JDK 25, 8 cores, 2026-11-15, after the compact Board of phase 5b): exploring the 5 starts of
 * [SAMPLE_STARTS] takes about 7-13 ms after warm-up (225-255 ms with the old HashMap board).
 * The limit is about 12 times the best measured time. It does not catch small slowdowns. It catches large ones,
 * for example copying the board on every call or an extra level of nesting in successors().
 * The task prints the measured times. If it fails only on another machine, read them before changing the code.
 */
@Tag("performance")
class PerformanceTest {
    @Test
    fun `BFS over the state space of 5 boards stays within the time limit`() {
        // Warm-up, so the JIT compiler does not distort the measurement.
        exploreAll()
        val times = mutableListOf<Duration>()
        repeat(3) { times += measureTime { exploreAll() } }
        val best = times.min()
        println("BFS over ${SAMPLE_STARTS.size} starts: best of 3 runs $best (limit $LIMIT), times $times")
        assertTrue(best < LIMIT, "BFS too slow: best of 3 runs was $best, limit is $LIMIT (times: $times)")
    }

    // Measures the real Solver.levels, the BFS the generator uses.
    private fun exploreAll(): Int = SAMPLE_STARTS.sumOf { start -> Solver.levels(start).sumOf { it.size } }

    @Test
    fun `GUIA 10-34 the BFS table of the sliding puzzle stays within the time limit`() {
        SlidingPuzzle.computeDistances() // warm-up
        val times = List(3) { measureTime { SlidingPuzzle.computeDistances() } }
        val best = times.min()
        println("Sliding puzzle BFS table: best of 3 runs $best (limit $PUZZLE_LIMIT), times $times")
        assertTrue(best < PUZZLE_LIMIT, "Sliding puzzle BFS too slow: $best, limit $PUZZLE_LIMIT")
    }

    @Test
    fun `generating 5 games stays within the time limit`() {
        GameGenerator.generate(1000) // warm-up
        val time = measureTime { for (seed in 1L..5L) GameGenerator.generate(seed) }
        println("Generating 5 games: $time (limit $GENERATION_LIMIT)")
        assertTrue(time < GENERATION_LIMIT, "Generating 5 games took $time, limit is $GENERATION_LIMIT")
    }

    @Test
    fun `generating games of 20 challenges stays within the time limit`() {
        // GUIA.md section 10, improvement 2: a game can have up to 20 challenges. The ranges stay at 7-10 from the
        // 8th challenge on, so many starts have no free board and the generator retries: this measures that cost.
        val config = GeneratorConfig.forChallenges(20)
        GameGenerator.generate(1000, config) // warm-up
        val time = measureTime { for (seed in 1L..20L) GameGenerator.generate(seed, config) }
        println("Generating 20 games of 20 challenges: $time (limit $LONG_GAME_LIMIT)")
        assertTrue(time < LONG_GAME_LIMIT, "Generating 20 games of 20 challenges took $time, limit is $LONG_GAME_LIMIT")
    }

    @Test
    fun `GUIA 10-29 generating 4x4 games stays within the time limit`() {
        // The slowest case of the phone limit of 2 s: Experto on 4x4. This is the PC, so the limit is for large regressions.
        val config = Settings(boardSize = 4, difficulty = Difficulty.EXPERT).newGameConfig()
        GameGenerator.generate(1000, config) // warm-up
        val time = measureTime { for (seed in 1L..5L) GameGenerator.generate(seed, config) }
        println("Generating 5 games of 4x4 Experto: $time (limit $LARGE_LIMIT)")
        assertTrue(time < LARGE_LIMIT, "Generating 5 4x4 games took $time, limit is $LARGE_LIMIT")
    }

    @Test
    fun `GUIA 10-29 games with holes need few discarded attempts`() {
        for (level in Difficulty.entries) for (pawns in listOf(false, true)) for (holes in 1..2) {
            val config = Settings(boardSize = 4, holes = holes, difficulty = level, pawns = pawns).newGameConfig()
            val attempts = IntArray(60)
            for (i in attempts.indices) {
                val random = SeededRandom(1000L + i)
                val pieces = GameGenerator.drawPieces(random, config)
                random.nextInt(PieceColor.entries.size)
                val shape = GameGenerator.drawShape(random, config)
                var n = 1
                while (GameGenerator.attempt(random, pieces, config, shape) == null) {
                    n++
                    assertTrue(n <= 1000, "$level holes $holes seed ${1000 + i}: no game after 1000 attempts")
                }
                attempts[i] = n
            }
            attempts.sort()
            val line = "4x4 $level holes=$holes pawns=$pawns: p50 ${attempts[30]}, max ${attempts.last()}"
            println(line)
            assertTrue(attempts.last() <= 40, line)
        }
    }

    @Test
    fun `GUIA 10-28 every level generates games with few discarded attempts`() {
        // The probe of version 2.0: 300 seeds per level, with the challenges of the package of the level.
        // The criterion: no seed fails, p99 of attempts at most 5 (10 with pawns) and the most at most 20. With and without pawns.
        for (level in Difficulty.entries) for (pawns in listOf(false, true)) {
            val types = if (pawns) GeneratorConfig.WITH_PAWNS else GeneratorConfig.V1_PIECE_TYPES
            val config = GeneratorConfig.forLevel(level, level.packChallenges, types)
            val attempts = IntArray(300)
            val time = measureTime {
                for (i in attempts.indices) {
                    val random = SeededRandom(1000L + i)
                    val pieces = GameGenerator.drawPieces(random, config)
                    random.nextInt(PieceColor.entries.size)
                    var n = 1
                    while (GameGenerator.attempt(random, pieces, config) == null) {
                        n++
                        assertTrue(n <= 1000, "$level seed ${1000 + i}: no game after 1000 attempts")
                    }
                    attempts[i] = n
                }
            }
            attempts.sort()
            val line = "$level${if (pawns) " + pawns" else ""}: ${attempts.size} seeds, p50 ${attempts[150]}, p99 ${attempts[296]}, max ${attempts.last()}, total $time"
            println(line)
            // Expert with pawns measured p99 7 on 20-11-2026 (about 10 ms per game): the limit is 10 there.
            assertTrue(attempts[296] <= if (pawns) 10 else 5, line)
            assertTrue(attempts.last() <= 20, line)
        }
    }

    @Test
    fun `restoring a challenge with a very long history stays within the time limit`() {
        // GUIA.md section 8: a received file can be up to 1 MB. One move and 10000 undo/redo pairs is about 80 KB.
        // The replay of the history must be linear: it was quadratic when each step counted its own prefix.
        // It is built as a save, not by playing: every call of GameSession on a long history is linear on its own.
        val start = SavedGame.start(GameGenerator.generate(1L))
        val from = BoardShape.SMALL.squares.first { start.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, start.board.legalMoves(from).first())
        val events = listOf<HistoryEvent>(HistoryEvent.Play(move)) + List(10_000) { listOf(HistoryEvent.Undo, HistoryEvent.Redo) }.flatten()
        val saved = SaveFormat.decode(SaveFormat.encode(start.copy(board = start.board.move(move), history = listOf(events))))
        SaveFormat.restore(saved) // warm-up
        val time = measureTime { SaveFormat.restore(saved) }
        println("Restoring ${saved.history.last().size} events: $time (limit $RESTORE_LIMIT)")
        assertTrue(time < RESTORE_LIMIT, "Restoring a long history took $time, limit is $RESTORE_LIMIT")
    }

    /**
     * Review 3.0 point 3 and review 3.1 point 8: "Faltan" and the soft hint mark run `Solver.solve` after every move,
     * from wherever the player is (on Dispatchers.Default, `BackgroundSearch.kt`), and a tap on "Pista" runs it too. The slow case is a board far from the Reto: this takes the boards of the
     * deepest level reachable from the start of each challenge (4x4, every level, 0 to 2 holes, with and without pawns).
     */
    @Test
    fun `GUIA 10-19 solving from far boards of 4x4 stays within the time limit`() {
        val cases = farBoardCases()
        cases.take(3).forEach { (far, target) -> Solver.solve(far, target) } // warm-up
        val times = cases.map { (far, target) -> measureTime { Solver.solve(far, target) } }.sorted()
        println("Solve from far 4x4 boards: ${times.size} cases, median ${times[times.size / 2]}, p95 ${times[times.size * 95 / 100]}, max ${times.last()} (limit $FAR_LIMIT)")
        assertTrue(times.last() < FAR_LIMIT, "Solving from a far 4x4 board took ${times.last()}, limit is $FAR_LIMIT")
    }

    private fun farBoardCases(): List<Pair<Board, Board>> = buildList {
        for (level in Difficulty.entries) for (holes in 0..2) for (pawns in listOf(false, true)) {
            val config = Settings(boardSize = 4, holes = holes, difficulty = level, pawns = pawns).newGameConfig()
            for (seed in 1L..2L) {
                val challenge = GameGenerator.generate(seed, config).challenges.first()
                val deepest = Solver.levels(challenge.start).last()
                for (far in deepest.take(2)) add(far to challenge.target)
            }
        }
    }

    private companion object {
        // Measured max about 26 ms for 96 far boards (29-11-2026); the limit is about 12 times that.
        val FAR_LIMIT = 300.milliseconds
        val LARGE_LIMIT = 6000.milliseconds
        // Linear replay: about 65 ms measured for 20001 events (21-11-2026); the review measured 4 s for the quadratic replay.
        val RESTORE_LIMIT = 1000.milliseconds
        // Measured at about 1 s for 56 games of 1 to 20 challenges; 20 games of 20 challenges get a generous limit.
        val LONG_GAME_LIMIT = 5000.milliseconds
        val LIMIT = 150.milliseconds
        // About 10 ms per game on the baseline machine (about 52 ms for 5 games), so the limit is about 10 times that.
        val GENERATION_LIMIT = 500.milliseconds

        // GUIA.md section 10, improvement 34: the table of the puzzle is built once, before the first hint.
        val PUZZLE_LIMIT = 500.milliseconds
    }
}
