package app.zor.ama.core

/** A square of the 3x3 board. Columns a-c (col 0-2), rows 1-3 (row 0-2). a1 is bottom left (GUIA.md section 1). */
data class Square(val col: Int, val row: Int) {
    init {
        require(col in 0 until SIZE && row in 0 until SIZE) { "Square out of board: col=$col row=$row" }
    }

    override fun toString(): String = "${'a' + col}${row + 1}"

    companion object {
        const val SIZE = 3

        val ALL: Set<Square> = buildSet {
            for (row in 0 until SIZE) for (col in 0 until SIZE) add(Square(col, row))
        }

        fun parse(text: String): Square {
            require(text.length == 2) { "Invalid square: '$text'" }
            val col = text[0] - 'a'
            val row = text[1] - '1'
            require(col in 0 until SIZE && row in 0 until SIZE) { "Invalid square: '$text'" }
            return Square(col, row)
        }
    }
}
