package app.zor.ama.core

/** One move in long coordinate notation, for example a1-c2 (GUIA.md section 9). */
data class Move(val from: Square, val to: Square) {
    override fun toString(): String = "$from-$to"
}

/** A shortest solution. Its size is the minimum number of moves (GUIA.md section 5). */
data class Solution(val moves: List<Move>) {
    val minMoves: Int get() = moves.size
}

/**
 * Breadth-first search from a start board to a target board (GUIA.md section 5).
 * Identical pieces are interchangeable because Board stores only the type per square (GUIA.md section 4).
 * Deterministic: Board.successors() has a fixed order, so the same input always gives the same solution.
 */
object Solver {
    /**
     * Returns a shortest solution, or null if [target] cannot be reached.
     * Throws if the boards do not have the same pieces: a challenge always uses the pieces of the game.
     */
    fun solve(start: Board, target: Board): Solution? {
        require(pieceCounts(start) == pieceCounts(target)) { "Different pieces: $start / $target" }
        if (start == target) return Solution(emptyList())

        val parent = HashMap<Board, Board>()
        parent[start] = start
        val queue = ArrayDeque<Board>().apply { add(start) }
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (next in current.successors()) {
                if (next in parent) continue
                parent[next] = current
                if (next == target) return Solution(path(parent, start, target))
                queue.add(next)
            }
        }
        return null
    }

    private fun pieceCounts(board: Board): Map<PieceType, Int> =
        board.occupied.values.groupingBy { it }.eachCount()

    private fun path(parent: Map<Board, Board>, start: Board, target: Board): List<Move> {
        val boards = ArrayList<Board>()
        var current = target
        while (current != start) {
            boards += current
            current = parent.getValue(current)
        }
        boards += start
        boards.reverse()
        return boards.zipWithNext { before, after -> moveBetween(before, after) }
    }

    /** The square that becomes empty is the origin; the square that becomes occupied is the destination. */
    private fun moveBetween(before: Board, after: Board): Move {
        val from = Square.ALL.single { !before.isEmpty(it) && after.isEmpty(it) }
        val to = Square.ALL.single { before.isEmpty(it) && !after.isEmpty(it) }
        return Move(from, to)
    }
}
