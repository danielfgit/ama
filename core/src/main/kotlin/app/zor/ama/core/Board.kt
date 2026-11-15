package app.zor.ama.core

/**
 * Immutable 3x3 board: a map from square to piece type. No captures, no check, no turns (GUIA.md section 3).
 * Identical pieces are interchangeable because only the type is stored.
 */
class Board private constructor(pieces: Map<Square, PieceType>) {

    // Defensive copy: the board stays immutable even if the caller keeps a mutable map.
    private val pieces: Map<Square, PieceType> = pieces.toMap()

    init {
        // GUIA.md section 2: at most 5 pieces, and a maximum per type.
        require(this.pieces.size <= MAX_PIECES) { "Too many pieces: ${this.pieces.size} (maximum $MAX_PIECES)" }
        for ((type, list) in this.pieces.values.groupBy { it }) {
            require(list.size <= type.maxPerGame) { "Too many ${type.letter}: ${list.size} (maximum ${type.maxPerGame})" }
        }
    }

    val occupied: Map<Square, PieceType> get() = pieces.toMap()

    fun pieceAt(square: Square): PieceType? = pieces[square]

    fun isEmpty(square: Square): Boolean = square !in pieces

    /** Empty squares the piece on [from] can move to. Empty set if [from] is empty. */
    fun legalMoves(from: Square): Set<Square> {
        val type = pieces[from] ?: return emptySet()
        return when (type) {
            PieceType.KING -> jumps(from, KING_STEPS)
            PieceType.KNIGHT -> jumps(from, KNIGHT_STEPS)
            PieceType.ROOK -> slides(from, ORTHOGONAL)
            PieceType.BISHOP -> slides(from, DIAGONAL)
            PieceType.QUEEN -> slides(from, ORTHOGONAL + DIAGONAL)
        }
    }

    /** Returns a new board with the piece moved. Throws if the move is not legal. */
    fun move(from: Square, to: Square): Board {
        require(to in legalMoves(from)) { "Illegal move: $from-$to" }
        val type = pieces.getValue(from)
        return Board(pieces - from + (to to type))
    }

    private fun jumps(from: Square, steps: List<Pair<Int, Int>>): Set<Square> =
        steps.mapNotNull { (dc, dr) -> squareOrNull(from.col + dc, from.row + dr) }
            .filter { isEmpty(it) }
            .toSet()

    private fun slides(from: Square, directions: List<Pair<Int, Int>>): Set<Square> {
        val result = mutableSetOf<Square>()
        for ((dc, dr) in directions) {
            var current = squareOrNull(from.col + dc, from.row + dr)
            while (current != null && isEmpty(current)) {
                result += current
                current = squareOrNull(current.col + dc, current.row + dr)
            }
        }
        return result
    }

    override fun equals(other: Any?): Boolean = other is Board && other.pieces == pieces

    override fun hashCode(): Int = pieces.hashCode()

    override fun toString(): String =
        pieces.entries.sortedWith(compareBy({ it.key.col }, { it.key.row }))
            .joinToString(" ") { "${it.value.letter}${it.key}" }

    companion object {
        /** GUIA.md section 2: every game uses 5 pieces. */
        const val MAX_PIECES = 5

        private val ORTHOGONAL = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val DIAGONAL = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val KING_STEPS = ORTHOGONAL + DIAGONAL
        private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

        private fun squareOrNull(col: Int, row: Int): Square? =
            if (col in 0 until Square.SIZE && row in 0 until Square.SIZE) Square(col, row) else null

        fun of(pieces: Map<Square, PieceType>): Board = Board(pieces)

        /** Parses "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
        fun parse(text: String): Board {
            val map = mutableMapOf<Square, PieceType>()
            for (token in text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                require(token.length == 3) { "Invalid piece: '$token'. Expected a letter and a square, for example 'Ta1'" }
                val letter = token[0]
                require(PieceType.entries.none { it.letter == letter.uppercaseChar() } || letter.isUpperCase()) {
                    "Invalid piece: '$token'. The piece letter must be uppercase, for example 'Ta1'"
                }
                require(token[1].isLowerCase() || token[1] !in 'A'..'Z') {
                    "Invalid piece: '$token'. The column must be lowercase, for example 'Ta1'"
                }
                val square = try {
                    Square.parse(token.substring(1))
                } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Invalid piece: '$token'. The square must be a1 to c3", e)
                }
                require(map.put(square, PieceType.fromLetter(letter)) == null) { "Square used twice: $square" }
            }
            return Board(map)
        }
    }
}
