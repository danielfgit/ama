package app.zor.ama.core

/**
 * Immutable 3x3 board: a map from square to piece type. No captures, no check, no turns (GUIA.md section 3).
 * Identical pieces are interchangeable because only the type is stored.
 */
class Board private constructor(private val pieces: Map<Square, PieceType>) {

    val occupied: Map<Square, PieceType> get() = pieces.toMap()

    /** How many pieces of each type are on the board. Does not copy the map. */
    fun pieceCounts(): Map<PieceType, Int> = pieces.values.groupingBy { it }.eachCount()

    fun pieceAt(square: Square): PieceType? = pieces[square]

    fun isEmpty(square: Square): Boolean = square !in pieces

    /** Empty squares the piece on [from] can move to. Empty set if [from] is empty. */
    fun legalMoves(from: Square): Set<Square> {
        val type = pieces[from] ?: return emptySet()
        return when (type) {
            PieceType.KING -> jumps(from, ALL_DIRECTIONS)
            PieceType.KNIGHT -> jumps(from, KNIGHT_STEPS)
            PieceType.ROOK -> slides(from, ORTHOGONAL)
            PieceType.BISHOP -> slides(from, DIAGONAL)
            PieceType.QUEEN -> slides(from, ALL_DIRECTIONS)
        }
    }

    /** Returns a new board with the piece moved. Throws if the move is not legal. */
    fun move(from: Square, to: Square): Board {
        require(to in legalMoves(from)) { "Illegal move: $from-$to" }
        return moved(from, to, pieces.getValue(from))
    }

    /**
     * Every board reachable with one legal move (GUIA.md section 3). For the BFS solver:
     * computes each piece's moves once and skips the validation that [move] repeats.
     * The order depends only on the board value (squares in [Square.ALL] order), not on how the board was built.
     */
    fun successors(): List<Board> {
        val result = ArrayList<Board>()
        forEachSuccessor { _, _, next -> result += next }
        return result
    }

    /** Like [successors], but each board comes with the move that produces it. Same order. For the solver path. */
    fun successorsWithMoves(): List<Pair<Move, Board>> {
        val result = ArrayList<Pair<Move, Board>>()
        forEachSuccessor { from, to, next -> result += Move(from, to) to next }
        return result
    }

    private inline fun forEachSuccessor(action: (from: Square, to: Square, next: Board) -> Unit) {
        for (from in Square.ALL) {
            val type = pieces[from] ?: continue
            for (to in legalMoves(from)) action(from, to, moved(from, to, type))
        }
    }

    // A legal move keeps the piece count and types, so no new validation is needed.
    private fun moved(from: Square, to: Square, type: PieceType): Board {
        val next = HashMap(pieces)
        next.remove(from)
        next[to] = type
        return Board(next)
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

    // Not pieces.hashCode(): enum hashCode is an identity hash that changes on every JVM run.
    // Square is a data class of Ints and ordinal is fixed, so this value is the same on every run and device.
    // Order-independent sum, like Map.hashCode().
    override fun hashCode(): Int = pieces.entries.sumOf { (square, type) -> square.hashCode() xor type.ordinal }

    override fun toString(): String =
        pieces.entries.sortedWith(compareBy({ it.key.col }, { it.key.row }))
            .joinToString(" ") { "${it.value.letter}${it.key}" }

    companion object {
        /** GUIA.md section 2: every game uses 5 pieces. */
        const val MAX_PIECES = 5

        private val ORTHOGONAL = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val DIAGONAL = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val ALL_DIRECTIONS = ORTHOGONAL + DIAGONAL
        private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

        private fun squareOrNull(col: Int, row: Int): Square? =
            if (col in 0 until Square.SIZE && row in 0 until Square.SIZE) Square(col, row) else null

        /** Validates the piece limits (GUIA.md section 2), then copies the map so the board stays immutable. */
        fun of(pieces: Map<Square, PieceType>): Board {
            require(pieces.size <= MAX_PIECES) { "Too many pieces: ${pieces.size} (maximum $MAX_PIECES)" }
            for ((type, list) in pieces.values.groupBy { it }) {
                require(list.size <= type.maxPerGame) { "Too many ${type.letter}: ${list.size} (maximum ${type.maxPerGame})" }
            }
            return Board(pieces.toMap())
        }

        /** Parses "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
        fun parse(text: String): Board {
            val map = mutableMapOf<Square, PieceType>()
            // Treat every Unicode space (for example the non-breaking space of a pasted message) as a separator.
            val tokens = text.map { if (it.isWhitespace()) ' ' else it }.joinToString("").split(' ').filter { it.isNotEmpty() }
            for (token in tokens) {
                require(token.length == 3) { "Invalid piece: '$token'. Expected a letter and a square, for example 'Ta1'" }
                val letter = token[0]
                require(!letter.isLowerCase() || PieceType.entries.none { it.letter == letter.uppercaseChar() }) {
                    "Invalid piece: '$token'. The piece letter must be uppercase, for example 'Ta1'"
                }
                require(token[1] !in 'A'..'Z') {
                    "Invalid piece: '$token'. The column must be lowercase, for example 'Ta1'"
                }
                val square = try {
                    Square.parse(token.substring(1))
                } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Invalid piece: '$token'. The square must be a1 to c3", e)
                }
                require(map.put(square, PieceType.fromLetter(letter)) == null) { "Square used twice: $square" }
            }
            return of(map)
        }
    }
}
