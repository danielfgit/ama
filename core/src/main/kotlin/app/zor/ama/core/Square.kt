package app.zor.ama.core

/**
 * A square: column a-d (col 0-3) and row 1-4 (row 0-3). a1 is bottom left (GUIA.md section 1). Which squares a board
 * has depends on its [BoardShape]: a 3x3 board has a1 to c3.
 */
data class Square(val col: Int, val row: Int) {
    init {
        require(col in 0 until MAX_SIDE && row in 0 until MAX_SIDE) { "Square out of board: col=$col row=$row" }
    }

    /**
     * Position 0-15, row by row from a1: `row * 4 + col`, the same on both sizes. The packed [Board] and its move
     * order use it.
     */
    val index: Int get() = row * MAX_SIDE + col

    override fun toString(): String = "${'a' + col}${row + 1}"

    companion object {
        /** The side of the largest board. */
        const val MAX_SIDE = 4

        /** Number of squares of the largest board: the range of [index]. */
        const val MAX_CELLS = MAX_SIDE * MAX_SIDE

        private val BY_INDEX: List<Square> = List(MAX_CELLS) { Square(it % MAX_SIDE, it / MAX_SIDE) }

        /** The square at [index] 0-15, the inverse of [Square.index]. */
        fun at(index: Int): Square {
            require(index in 0 until MAX_CELLS) { "Square index out of board: $index" }
            return BY_INDEX[index]
        }

        fun parse(text: String): Square {
            require(text.length == 2) { "Invalid square: '$text'" }
            val col = text[0] - 'a'
            val row = text[1] - '1'
            require(col in 0 until MAX_SIDE && row in 0 until MAX_SIDE) { "Invalid square: '$text'" }
            return Square(col, row)
        }
    }
}
