package app.zor.ama.core

/** A shortest solution. Its size is the minimum number of moves (GUIA.md section 5). */
data class Solution(val moves: List<Move>) {
    val minMoves: Int get() = moves.size
}

/**
 * Breadth-first search from a start board to a target board (GUIA.md section 5).
 * Identical pieces are interchangeable because Board stores only the type per square (GUIA.md section 4).
 * Deterministic: Board.successorsWithMoves() has a fixed order, so the same input always gives the same solution.
 */
object Solver {
    /**
     * Returns a shortest solution, or null if [target] cannot be reached.
     * Returns 0 moves if [start] equals [target].
     * Throws if the boards do not have the same pieces: a challenge always uses the pieces of the game.
     */
    fun solve(start: Board, target: Board): Solution? {
        require(start.pieceCounts() == target.pieceCounts()) { "Different pieces: $start / $target" }
        if (start == target) return Solution(emptyList())

        // Board -> (previous board, move that led here). The start has no entry; it is checked apart.
        val parent = HashMap<Board, Pair<Board, Move>>()
        val queue = ArrayDeque<Board>().apply { add(start) }
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for ((move, next) in current.successorsWithMoves()) {
                if (next == start || next in parent) continue
                parent[next] = current to move
                if (next == target) return Solution(path(parent, target))
                queue.add(next)
            }
        }
        return null
    }

    /**
     * Full BFS from [start]: `levels[d]` holds the boards whose minimum number of moves is exactly `d`
     * (GUIA.md section 5). `levels[0]` is [start]. The order inside a level is the discovery order,
     * which depends only on Board.successors(), so it is the same on every run and device.
     * With [maxDepth] the search stops after level `maxDepth`: the result equals `levels(start).take(maxDepth + 1)`
     * and costs less because the deeper (usually largest) levels are never expanded.
     */
    fun levels(start: Board, maxDepth: Int = Int.MAX_VALUE): List<List<Board>> {
        require(maxDepth >= 0) { "maxDepth must be 0 or more: $maxDepth" }
        val seen = HashSet<Board>().apply { add(start) }
        val levels = ArrayList<List<Board>>()
        var current = listOf(start)
        while (current.isNotEmpty()) {
            levels += current
            if (levels.size > maxDepth) break
            val next = ArrayList<Board>()
            for (board in current) for (successor in board.successors()) if (seen.add(successor)) next += successor
            current = next
        }
        return levels
    }

    /** Walks back from [target] to the start, which has no parent entry. */
    private fun path(parent: Map<Board, Pair<Board, Move>>, target: Board): List<Move> {
        val moves = ArrayList<Move>()
        var step = parent[target]
        while (step != null) {
            moves += step.second
            step = parent[step.first]
        }
        moves.reverse()
        return moves
    }
}
