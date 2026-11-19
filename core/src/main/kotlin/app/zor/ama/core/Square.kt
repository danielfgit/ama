package app.zor.ama.core

/** A square of the 3x3 board. Columns a-c (col 0-2), rows 1-3 (row 0-2). a1 is bottom left (GUIA.md section 1). */
data class Square(val col: Int, val row: Int) {
    init {
        require(col in 0 until SIZE && row in 0 until SIZE) { "Square out of board: col=$col row=$row" }
    }

    /** Position 0-8, row by row from a1: `row * 3 + col`. The packed [Board] and its move order use it. */
    val index: Int get() = row * SIZE + col

    override fun toString(): String = "${'a' + col}${row + 1}"

    companion object {
        const val SIZE = 3

        /** Number of squares. */
        const val CELLS = SIZE * SIZE

        private val BY_INDEX: List<Square> = List(CELLS) { Square(it % SIZE, it / SIZE) }

        /** All squares in [index] order (row by row). */
        val ALL: Set<Square> = BY_INDEX.toSet()

        /** The square at [index] 0-8, the inverse of [Square.index]. */
        fun at(index: Int): Square {
            require(index in 0 until CELLS) { "Square index out of board: $index" }
            return BY_INDEX[index]
        }

        /** The index of the square at [col] and [row], or null if that is outside the board. */
        fun indexOrNull(col: Int, row: Int): Int? =
            if (col in 0 until SIZE && row in 0 until SIZE) row * SIZE + col else null

        fun parse(text: String): Square {
            require(text.length == 2) { "Invalid square: '$text'" }
            val col = text[0] - 'a'
            val row = text[1] - '1'
            require(col in 0 until SIZE && row in 0 until SIZE) { "Invalid square: '$text'" }
            return Square(col, row)
        }
    }
}
