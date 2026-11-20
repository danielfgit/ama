package app.zor.ama.core

/** One move in long coordinate notation, for example a1-c2 (GUIA.md section 9). */
data class Move(val from: Square, val to: Square) {
    override fun toString(): String = "$from-$to"

    /** The same piece going back: [to] to [from]. */
    fun reversed(): Move = Move(to, from)

    companion object {
        /** Parses long notation such as "a1-c2". Inverse of [toString]. */
        fun parse(text: String): Move {
            require(text.length == 5 && text[2] == '-') { "Invalid move: '$text'. Expected two squares joined by '-', for example 'a1-c2'" }
            return Move(Square.parse(text.substring(0, 2)), Square.parse(text.substring(3, 5)))
        }
    }
}
