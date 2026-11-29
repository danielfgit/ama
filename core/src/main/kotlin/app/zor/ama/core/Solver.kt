package app.zor.ama.core

/** A shortest solution. Its size is the minimum number of moves (GUIA.md section 5). */
data class Solution(val moves: List<Move>) {
    val minMoves: Int get() = moves.size
}

/**
 * Breadth-first search from a start board to a target board (GUIA.md section 5).
 * Identical pieces are interchangeable because Board stores only the type per square (GUIA.md section 4).
 * Deterministic: the successors of a board have a fixed order, so the same input always gives the same solution.
 * It searches on board codes and keeps them in a [LongSet], so a 4x4 search fits in the memory of a phone.
 */
object Solver {
    /**
     * Returns a shortest solution, or null if [target] cannot be reached.
     * Returns 0 moves if [start] equals [target].
     * Throws if the boards do not have the same pieces: a challenge always uses the pieces of the game.
     *
     * The solution is the first one a BFS from [start] finds (GUIA.md section 6: the hint is always the same move).
     * The search grows from both ends, always on the smaller side (every move can be undone), which visits far fewer
     * boards. It keeps that same solution: of the boards where the two sides meet, it takes the first one in the
     * order of discovery from [start], and from there the first move, in order, that gets one step closer.
     */
    fun solve(start: Board, target: Board): Solution? {
        require(start.shape === target.shape) { "Different boards: ${start.shape} / ${target.shape}" }
        require(start.pieceCounts() == target.pieceCounts()) { "Different pieces: $start / $target" }
        if (start == target) return Solution(emptyList())

        val shape = start.shape
        val forward = Side(shape, start.code)
        val backward = Side(shape, target.code)
        while (forward.front.size > 0 && backward.front.size > 0) {
            if (forward.front.size <= backward.front.size) forward.expand() else backward.expand()
            val front = forward.front
            for (i in 0 until front.size) {
                if (front[i] in backward.seen) return Solution(path(shape, forward, i, backward))
            }
        }
        return null
    }

    /**
     * Full BFS from [start]: `levels[d]` holds the boards whose minimum number of moves is exactly `d`
     * (GUIA.md section 5). `levels[0]` is [start]. The order inside a level is the discovery order,
     * which depends only on the order of the successors, so it is the same on every run and device.
     * With [maxDepth] the search stops after level `maxDepth`: the result equals `levels(start).take(maxDepth + 1)`
     * and costs less because the deeper (usually largest) levels are never expanded.
     */
    fun levels(start: Board, maxDepth: Int = Int.MAX_VALUE): List<List<Board>> =
        levelCodes(start, maxDepth).map { level -> List(level.size) { Board.fromCode(level[it], start.shape) } }

    /** [levels] as board codes, for the generator: it needs a [Board] only for the target it draws. */
    internal fun levelCodes(start: Board, maxDepth: Int = Int.MAX_VALUE): List<LongList> {
        require(maxDepth >= 0) { "maxDepth must be 0 or more: $maxDepth" }
        // A 4x4 search reaches tens of thousands of boards: a large start saves most of the copies of a growing table.
        val seen = LongSet(if (start.shape.side == BoardShape.LARGE_SIDE) 1 shl 16 else 1 shl 10).apply { add(start.code) }
        val levels = ArrayList<LongList>()
        var current = LongList().apply { add(start.code) }
        while (current.size > 0) {
            levels += current
            if (levels.size > maxDepth) break
            val next = LongList()
            for (i in 0 until current.size) start.shape.forEachSuccessor(current[i]) { if (seen.add(it)) next.add(it) }
            current = next
        }
        return levels
    }

    /** One end of the search of [solve]: the levels reached, and for each board the index of its parent. */
    private class Side(private val shape: BoardShape, root: Long) {
        val seen = LongSet().apply { add(root) }
        val levels = arrayListOf(LongList().apply { add(root) })
        private val parents = arrayListOf(IntList().apply { add(-1) })

        val front: LongList get() = levels.last()

        /** Adds the next level, in the discovery order of a BFS. */
        fun expand() {
            val current = front
            val next = LongList()
            val parent = IntList()
            for (i in 0 until current.size) {
                shape.forEachSuccessor(current[i]) {
                    if (seen.add(it)) {
                        next.add(it)
                        parent.add(i)
                    }
                }
            }
            levels += next
            parents += parent
        }

        /** The boards from the root to the board [index] of the last level. */
        fun chain(index: Int): List<Long> {
            val result = ArrayList<Long>()
            var i = index
            for (depth in levels.lastIndex downTo 0) {
                result += levels[depth][i]
                i = parents[depth][i]
            }
            result.reverse()
            return result
        }
    }

    /** The moves of the solution through the meeting board [index] of the last level of [forward]. */
    private fun path(shape: BoardShape, forward: Side, index: Int, backward: Side): List<Move> {
        val boards = ArrayList(forward.chain(index))
        // From the meeting board towards the target: each step goes one level of [backward] down.
        for (depth in backward.levels.lastIndex - 1 downTo 0) {
            val closer = LongSet()
            val level = backward.levels[depth]
            for (i in 0 until level.size) closer.add(level[i])
            var found = false
            val from = boards.last()
            shape.forEachSuccessor(from) {
                if (!found && it in closer) {
                    found = true
                    boards += it
                }
            }
            check(found) { "No move gets closer to the target" }
        }
        return boards.zipWithNext { before, after -> Board.moveBetween(before, after) }
    }
}
