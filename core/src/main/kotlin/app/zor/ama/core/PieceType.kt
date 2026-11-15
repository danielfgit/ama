package app.zor.ama.core

/** Piece types of v1 (no pawns). Letters are Spanish (GUIA.md section 9); maxima are from section 2. */
enum class PieceType(val letter: Char, val maxPerGame: Int) {
    KING('R', 1),
    QUEEN('D', 1),
    ROOK('T', 2),
    BISHOP('A', 2),
    KNIGHT('C', 2),
    ;

    companion object {
        fun fromLetter(letter: Char): PieceType =
            entries.firstOrNull { it.letter == letter } ?: throw IllegalArgumentException("Invalid piece letter: '$letter'")
    }
}
