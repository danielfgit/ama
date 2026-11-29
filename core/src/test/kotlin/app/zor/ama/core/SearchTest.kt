package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** The search from both ends must give the same solution as the plain BFS it replaces. */
class SearchTest {
    /** The solver of version 2: a BFS from the start, with the parent of each board. The reference. */
    private fun plainBfs(start: Board, target: Board): List<Move>? {
        if (start == target) return emptyList()
        val parent = HashMap<Board, Pair<Board, Move>>()
        val queue = ArrayDeque<Board>().apply { add(start) }
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for ((move, next) in current.successorsWithMoves()) {
                if (next == start || next in parent) continue
                parent[next] = current to move
                if (next == target) return generateSequence(parent[target]) { parent[it.first] }.map { it.second }.toList().reversed()
                queue.add(next)
            }
        }
        return null
    }

    @Test
    fun `GUIA 6 the solution is the first one a plain BFS finds, so the hint does not change`() {
        val random = SeededRandom(6L)
        var cases = 0
        for (set in GeneratorConfig.DEFAULT.copy(pieceTypes = GeneratorConfig.WITH_PAWNS).pieceSets) {
            val squares = BoardShape.SMALL.squares.toMutableList()
            for (i in squares.lastIndex downTo 1) {
                val j = random.nextInt(i + 1)
                squares[i] = squares[j].also { squares[j] = squares[i] }
            }
            val start = Board.of(set.indices.associate { squares[it] to set[it] })
            val levels = Solver.levels(start)
            for (d in 1 until levels.size) {
                val target = levels[d][random.nextInt(levels[d].size)]
                assertEquals(plainBfs(start, target), Solver.solve(start, target)?.moves, "$start -> $target")
                cases++
            }
        }
        // 70 sets and several distances each: the check is not empty.
        assertEquals(true, cases > 400, "cases: $cases")
    }

    @Test
    fun `the compact set remembers every code, also zero, after growing`() {
        val set = LongSet()
        for (v in 0L until 10_000L) assertEquals(true, set.add(v * 7919))
        for (v in 0L until 10_000L) {
            assertEquals(false, set.add(v * 7919))
            assertEquals(true, v * 7919 in set)
        }
        assertEquals(false, 1L in set)
        assertEquals(10_000, set.size)
    }
}
