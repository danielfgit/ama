package app.zor.ama.core

/**
 * The squares of a board: 3x3 or 4x4, always square (GUIA.md section 1 and section 10, improvement 29). It holds the
 * movement tables, so a piece knows where it can go on this board.
 */
class BoardShape private constructor(val side: Int) {
    /** The squares of the board, row by row from a1. */
    val squares: Set<Square> = (0 until Square.MAX_CELLS).map { Square.at(it) }.filter { it.col < side && it.row < side }.toSet()

    /** The most pieces of a game: 6 on 3x3, 5 on 4x4 (GUIA.md section 10, improvement 29). */
    val maxPieces: Int get() = if (side == SMALL_SIDE) Board.MAX_PIECES else Board.DEFAULT_PIECES

    operator fun contains(square: Square): Boolean = square in squares

    /** "3x3" or "4x4", as the save and the screens write it. */
    override fun toString(): String = "${side}x$side"

    /** [Square.index] of every square, in order. */
    internal val indices: IntArray = squares.map { it.index }.toIntArray()

    /**
     * rays[piece type ordinal][square index] = the rays of that piece from that square, in move order; each ray lists
     * square indexes, nearest first. A square outside the board has none.
     */
    internal val rays: Array<Array<Array<IntArray>>> = Array(PieceType.entries.size) { t ->
        Array(Square.MAX_CELLS) { from ->
            val square = Square.at(from)
            if (square in squares) raysFor(PieceType.entries[t], square) else emptyArray()
        }
    }

    /** True if a [type] on [square] has no move even on the empty board (GUIA.md section 4, first board). */
    internal fun isStuck(type: PieceType, square: Square): Boolean = rays[type.ordinal][square.index].isEmpty()

    /**
     * Calls [action] with the code of every board one legal move away from [code]. The order is that of
     * [Board.successors]. The search uses it, so it builds no objects.
     */
    internal inline fun forEachSuccessor(code: Long, action: (next: Long) -> Unit) {
        // The hottest loop of the game: the codes are handled here, 3 bits per square as in [Board], with no calls.
        val tables = rays
        for (from in indices) {
            val piece = (code ushr (3 * from)) and 7L
            if (piece == 0L) continue
            val without = code and (7L shl (3 * from)).inv()
            for (ray in tables[piece.toInt() - 1][from]) {
                // A jump is a ray of length 1; a slide stops at the first occupied square.
                for (to in ray) {
                    if ((code ushr (3 * to)) and 7L != 0L) break
                    action(without or (piece shl (3 * to)))
                }
            }
        }
    }

    private fun raysFor(type: PieceType, from: Square): Array<IntArray> = when (type) {
        PieceType.KING -> jumpRays(from, ALL_DIRECTIONS)
        PieceType.KNIGHT -> jumpRays(from, KNIGHT_STEPS)
        PieceType.ROOK -> slideRays(from, ORTHOGONAL)
        PieceType.BISHOP -> slideRays(from, DIAGONAL)
        PieceType.QUEEN -> slideRays(from, ALL_DIRECTIONS)
        // One square up or down, never sideways, no double step (GUIA.md section 10, improvement 7).
        PieceType.PAWN -> jumpRays(from, PAWN_STEPS)
    }

    /** The index of the square at [col] and [row], or null if the board has none there. */
    private fun indexAt(col: Int, row: Int): Int? =
        if (col in 0 until side && row in 0 until side) row * Square.MAX_SIDE + col else null

    private fun jumpRays(from: Square, steps: List<Pair<Int, Int>>): Array<IntArray> =
        steps.mapNotNull { (dc, dr) -> indexAt(from.col + dc, from.row + dr) }.map { intArrayOf(it) }.toTypedArray()

    private fun slideRays(from: Square, directions: List<Pair<Int, Int>>): Array<IntArray> =
        directions.map { (dc, dr) ->
            val ray = ArrayList<Int>()
            var col = from.col + dc
            var row = from.row + dr
            while (true) {
                ray += indexAt(col, row) ?: break
                col += dc
                row += dr
            }
            ray.toIntArray()
        }.filter { it.isNotEmpty() }.toTypedArray()

    companion object {
        const val SMALL_SIDE = 3
        const val LARGE_SIDE = 4

        // Before SMALL and LARGE: their tables are built with these.
        private val ORTHOGONAL = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val DIAGONAL = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val ALL_DIRECTIONS = ORTHOGONAL + DIAGONAL
        private val PAWN_STEPS = listOf(0 to 1, 0 to -1)
        private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

        val SMALL = BoardShape(SMALL_SIDE)
        val LARGE = BoardShape(LARGE_SIDE)

        /** The shape of a board of [side] squares. Each shape is one object, so two boards of a size share it. */
        fun of(side: Int): BoardShape = when (side) {
            SMALL_SIDE -> SMALL
            LARGE_SIDE -> LARGE
            else -> throw IllegalArgumentException("A board is 3x3 or 4x4, not ${side}x$side")
        }
    }
}
