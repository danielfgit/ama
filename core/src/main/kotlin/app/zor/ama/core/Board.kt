package app.zor.ama.core

/**
 * Immutable board of a [shape]: a map from square to piece type. No captures, no check, no turns (GUIA.md section 3).
 * Identical pieces are interchangeable because only the type is stored.
 *
 * Internally the board is one Long: 3 bits per square, square index = [Square.index] (48 bits at most),
 * value 0 = empty and `PieceType.ordinal + 1` = piece. Moves use the precomputed rays of the shape, so the BFS solver
 * works on codes and builds no objects (phase 5b and version 3.0).
 */
class Board private constructor(internal val code: Long, val shape: BoardShape) {

    /** A copy: changing the returned map never changes the board. */
    val occupied: Map<Square, PieceType>
        get() = LinkedHashMap<Square, PieceType>().also { map -> for (i in shape.indices) pieceAtIndex(i)?.let { map[Square.at(i)] = it } }

    /** How many pieces of each type are on the board. */
    fun pieceCounts(): Map<PieceType, Int> {
        val counts = IntArray(PIECE_TYPES.size)
        for (i in shape.indices) { val c = cell(i); if (c != 0) counts[c - 1]++ }
        return buildMap { for (t in PIECE_TYPES.indices) if (counts[t] > 0) put(PIECE_TYPES[t], counts[t]) }
    }

    fun pieceAt(square: Square): PieceType? = pieceAtIndex(square.index)

    /**
     * The squares where this board and [target] have a piece of the same type (GUIA.md section 10, improvement 15).
     * Two pieces of the same type are interchangeable (section 4), so only the type counts.
     */
    fun placedSquares(target: Board): Set<Square> =
        shape.squares.filterTo(HashSet()) { square -> pieceAt(square).let { it != null && it == target.pieceAt(square) } }

    fun isEmpty(square: Square): Boolean = cell(square.index) == 0

    /** Empty squares the piece on [from] can move to, in a fixed order. Empty set if [from] is empty. */
    fun legalMoves(from: Square): Set<Square> {
        val fromIndex = from.index
        val result = LinkedHashSet<Square>()
        val piece = cell(fromIndex)
        if (piece != 0) {
            for (ray in shape.rays[piece - 1][fromIndex]) {
                for (to in ray) {
                    if (cell(to) != 0) break
                    result += Square.at(to)
                }
            }
        }
        return result
    }

    /** Returns a new board with the piece moved. Throws if the move is not legal. */
    fun move(from: Square, to: Square): Board {
        require(to in legalMoves(from)) { "Illegal move: $from-$to" }
        return Board(movedCode(code, from.index, to.index), shape)
    }

    /** Same as `move(move.from, move.to)`. Throws if the move is not legal. */
    fun move(move: Move): Board = move(move.from, move.to)

    /** Applies [moves] in order. Throws on the first illegal move. */
    fun play(moves: List<Move>): Board = moves.fold(this) { board, move -> board.move(move) }

    /**
     * Every board reachable with one legal move (GUIA.md section 3). For the BFS solver.
     * The order depends only on the board value (squares row by row, then the directions of the piece),
     * not on how the board was built.
     */
    fun successors(): List<Board> {
        val result = ArrayList<Board>()
        shape.forEachSuccessor(code) { next -> result += Board(next, shape) }
        return result
    }

    /** Like [successors], but each board comes with the move that produces it. Same order. For the solver path. */
    fun successorsWithMoves(): List<Pair<Move, Board>> {
        val result = ArrayList<Pair<Move, Board>>()
        shape.forEachSuccessor(code) { next -> result += moveBetween(code, next) to Board(next, shape) }
        return result
    }

    private fun cell(index: Int): Int = cellOf(code, index)

    private fun pieceAtIndex(index: Int): PieceType? = cell(index).let { if (it == 0) null else PIECE_TYPES[it - 1] }

    override fun equals(other: Any?): Boolean = other is Board && other.code == code && other.shape === shape

    // The packed code depends only on square coordinates and enum ordinals, never on identity hashes,
    // so it is the same on every JVM run and device. Equal boards have equal codes (the shape is left out of the hash).
    override fun hashCode(): Int = code.hashCode()

    override fun toString(): String =
        occupied.entries.sortedWith(compareBy({ it.key.col }, { it.key.row }))
            .joinToString(" ") { "${it.value.letter}${it.key}" }

    companion object {
        /** GUIA.md section 2: a game uses 5 pieces. */
        const val DEFAULT_PIECES = 5

        /** The most pieces of a game: 6, on 3x3 only (GUIA.md section 10, improvement 29). */
        const val MAX_PIECES = 6

        private const val BITS = 3
        private const val MASK = (1L shl BITS) - 1
        // Byte order mark, zero-width space, left-to-right and right-to-left marks.
        private const val INVISIBLE_SEPARATORS = "\uFEFF\u200B\u200E\u200F"

        private val PIECE_TYPES = PieceType.entries

        internal fun cellOf(code: Long, index: Int): Int = ((code ushr (BITS * index)) and MASK).toInt()

        // A legal move keeps the piece count and types, so no new validation is needed.
        internal fun movedCode(code: Long, from: Int, to: Int): Long =
            (code and (MASK shl (BITS * from)).inv()) or (cellOf(code, from).toLong() shl (BITS * to))

        /** The move that turns the board [before] into [after], one of its successors. */
        internal fun moveBetween(before: Long, after: Long): Move {
            var from = -1
            var to = -1
            for (i in 0 until Square.MAX_CELLS) {
                val a = cellOf(before, i)
                val b = cellOf(after, i)
                if (a != 0 && b == 0) from = i
                if (a == 0 && b != 0) to = i
            }
            return Move(Square.at(from), Square.at(to))
        }

        internal fun fromCode(code: Long, shape: BoardShape): Board = Board(code, shape)

        /** Validates the piece limits (GUIA.md section 2), then copies the map so the board stays immutable. */
        fun of(pieces: Map<Square, PieceType>, shape: BoardShape = BoardShape.SMALL): Board {
            require(pieces.size <= shape.maxPieces) { "Too many pieces: ${pieces.size} (maximum ${shape.maxPieces})" }
            require(pieces.keys.all { it in shape }) { "A square is outside the $shape board: ${pieces.keys.filter { it !in shape }}" }
            for ((type, list) in pieces.values.groupBy { it }) {
                require(list.size <= type.maxPerGame) { "Too many ${type.letter}: ${list.size} (maximum ${type.maxPerGame})" }
            }
            var code = 0L
            for ((square, type) in pieces) code = code or ((type.ordinal + 1L) shl (BITS * square.index))
            return Board(code, shape)
        }

        /** Parses "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
        fun parse(text: String, shape: BoardShape = BoardShape.SMALL): Board {
            val map = mutableMapOf<Square, PieceType>()
            // Every Unicode space (for example the non-breaking space of a pasted message) and the invisible
            // characters of pasted text separate pieces (GUIA.md section 9).
            val tokens = text.map { if (it.isWhitespace() || it in INVISIBLE_SEPARATORS) ' ' else it }
                .joinToString("").split(' ').filter { it.isNotEmpty() }
            for (token in tokens) {
                require(token.length == 3) { "Invalid piece: '$token'. Expected a letter and a square, for example 'Ta1'" }
                val letter = token[0]
                // A lowercase letter is an error only when its uppercase is a piece letter.
                val isLowercasePieceLetter = letter.isLowerCase() && PieceType.entries.any { it.letter == letter.uppercaseChar() }
                require(!isLowercasePieceLetter) {
                    "Invalid piece: '$token'. The piece letter must be uppercase, for example 'Ta1'"
                }
                require(token[1] !in 'A'..'Z') {
                    "Invalid piece: '$token'. The column must be lowercase, for example 'Ta1'"
                }
                val square = try {
                    Square.parse(token.substring(1))
                } catch (e: IllegalArgumentException) {
                    throw IllegalArgumentException("Invalid piece: '$token'. Expected a square such as a1", e)
                }
                require(square in shape) { "Invalid piece: '$token'. The square is outside the $shape board" }
                require(map.put(square, PieceType.fromLetter(letter)) == null) { "Square used twice: $square" }
            }
            return of(map, shape)
        }
    }
}
