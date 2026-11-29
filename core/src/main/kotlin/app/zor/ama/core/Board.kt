package app.zor.ama.core

/**
 * Immutable 3x3 board: a map from square to piece type. No captures, no check, no turns (GUIA.md section 3).
 * Identical pieces are interchangeable because only the type is stored.
 *
 * Internally the board is one Long: 3 bits per square, square index = [Square.index],
 * value 0 = empty and `PieceType.ordinal + 1` = piece. Moves use precomputed rays, so the BFS solver
 * allocates only the successor boards (phase 5b, see notas/INFORME-TESTS.md).
 */
class Board private constructor(internal val code: Long) {

    /** A copy: changing the returned map never changes the board. */
    val occupied: Map<Square, PieceType>
        get() = LinkedHashMap<Square, PieceType>().also { map -> for (i in 0 until CELLS) pieceAtIndex(i)?.let { map[Square.at(i)] = it } }

    /** How many pieces of each type are on the board. */
    fun pieceCounts(): Map<PieceType, Int> {
        val counts = IntArray(PIECE_TYPES.size)
        for (i in 0 until CELLS) { val c = cell(i); if (c != 0) counts[c - 1]++ }
        return buildMap { for (t in PIECE_TYPES.indices) if (counts[t] > 0) put(PIECE_TYPES[t], counts[t]) }
    }

    fun pieceAt(square: Square): PieceType? = pieceAtIndex(square.index)

    /**
     * The squares where this board and [target] have a piece of the same type (GUIA.md section 10, improvement 15).
     * Two pieces of the same type are interchangeable (section 4), so only the type counts.
     */
    fun placedSquares(target: Board): Set<Square> =
        Square.ALL.filterTo(HashSet()) { square -> pieceAt(square).let { it != null && it == target.pieceAt(square) } }

    fun isEmpty(square: Square): Boolean = cell(square.index) == 0

    /** Empty squares the piece on [from] can move to, in a fixed order. Empty set if [from] is empty. */
    fun legalMoves(from: Square): Set<Square> {
        val fromIndex = from.index
        val result = LinkedHashSet<Square>()
        forEachMove(code, fromIndex) { to -> result += Square.at(to) }
        return result
    }

    /** Returns a new board with the piece moved. Throws if the move is not legal. */
    fun move(from: Square, to: Square): Board {
        require(to in legalMoves(from)) { "Illegal move: $from-$to" }
        return Board(movedCode(code, from.index, to.index))
    }

    /** Same as `move(move.from, move.to)`. Throws if the move is not legal. */
    fun move(move: Move): Board = move(move.from, move.to)

    /** Applies [moves] in order. Throws on the first illegal move. */
    fun play(moves: List<Move>): Board = moves.fold(this) { board, move -> board.move(move) }

    /**
     * Every board reachable with one legal move (GUIA.md section 3). For the BFS solver.
     * The order depends only on the board value (squares in [Square.ALL] order, then the directions of the piece),
     * not on how the board was built.
     */
    fun successors(): List<Board> {
        val result = ArrayList<Board>()
        forEachSuccessorCode(code) { next -> result += Board(next) }
        return result
    }

    /** Like [successors], but each board comes with the move that produces it. Same order. For the solver path. */
    fun successorsWithMoves(): List<Pair<Move, Board>> {
        val result = ArrayList<Pair<Move, Board>>()
        forEachSuccessorCode(code) { next -> result += moveBetween(code, next) to Board(next) }
        return result
    }

    private fun cell(index: Int): Int = cellOf(code, index)

    private fun pieceAtIndex(index: Int): PieceType? = cell(index).let { if (it == 0) null else PIECE_TYPES[it - 1] }

    override fun equals(other: Any?): Boolean = other is Board && other.code == code

    // The packed code depends only on square coordinates and enum ordinals, never on identity hashes,
    // so it is the same on every JVM run and device. Equal boards have equal codes.
    override fun hashCode(): Int = code.hashCode()

    override fun toString(): String =
        occupied.entries.sortedWith(compareBy({ it.key.col }, { it.key.row }))
            .joinToString(" ") { "${it.value.letter}${it.key}" }

    companion object {
        /** GUIA.md section 2: a game uses 5 pieces. */
        const val DEFAULT_PIECES = 5

        /** The most pieces of a game: 6, on 3x3 only (GUIA.md section 10, improvement 29). */
        const val MAX_PIECES = 6

        private const val CELLS = Square.CELLS
        private const val BITS = 3
        private const val MASK = (1L shl BITS) - 1
        // Byte order mark, zero-width space, left-to-right and right-to-left marks.
        private const val INVISIBLE_SEPARATORS = "\uFEFF\u200B\u200E\u200F"

        private val PIECE_TYPES = PieceType.entries

        private val ORTHOGONAL = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val DIAGONAL = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        private val ALL_DIRECTIONS = ORTHOGONAL + DIAGONAL
        private val PAWN_STEPS = listOf(0 to 1, 0 to -1)
        private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)

        private fun cellOf(code: Long, index: Int): Int = ((code ushr (BITS * index)) and MASK).toInt()

        // A legal move keeps the piece count and types, so no new validation is needed.
        private fun movedCode(code: Long, from: Int, to: Int): Long =
            (code and (MASK shl (BITS * from)).inv()) or (cellOf(code, from).toLong() shl (BITS * to))

        /** Calls [action] with each empty destination of the piece on [from], ray by ray. Does nothing if [from] is empty. */
        private inline fun forEachMove(code: Long, from: Int, action: (to: Int) -> Unit) {
            val c = cellOf(code, from)
            if (c == 0) return
            for (ray in RAYS[c - 1][from]) {
                // A jump is a ray of length 1; a slide stops at the first occupied square.
                for (to in ray) {
                    if (cellOf(code, to) != 0) break
                    action(to)
                }
            }
        }

        /**
         * Calls [action] with the code of every board one legal move away from [code]. The order is that of
         * [successors]. The search uses it, so it builds no objects.
         */
        internal fun forEachSuccessorCode(code: Long, action: (next: Long) -> Unit) {
            for (from in 0 until CELLS) forEachMove(code, from) { to -> action(movedCode(code, from, to)) }
        }

        /** The move that turns the board [before] into [after], one of its successors. */
        internal fun moveBetween(before: Long, after: Long): Move {
            var from = -1
            var to = -1
            for (i in 0 until CELLS) {
                val a = cellOf(before, i)
                val b = cellOf(after, i)
                if (a != 0 && b == 0) from = i
                if (a == 0 && b != 0) to = i
            }
            return Move(Square.at(from), Square.at(to))
        }

        internal fun fromCode(code: Long): Board = Board(code)

        /** RAYS[pieceType ordinal][from index] = rays in move order; each ray lists square indexes, nearest first. */
        private val RAYS: Array<Array<Array<IntArray>>> = Array(PIECE_TYPES.size) { t ->
            Array(CELLS) { from -> raysFor(PIECE_TYPES[t], from) }
        }

        private fun raysFor(type: PieceType, from: Int): Array<IntArray> = when (type) {
            PieceType.KING -> jumpRays(from, ALL_DIRECTIONS)
            PieceType.KNIGHT -> jumpRays(from, KNIGHT_STEPS)
            PieceType.ROOK -> slideRays(from, ORTHOGONAL)
            PieceType.BISHOP -> slideRays(from, DIAGONAL)
            PieceType.QUEEN -> slideRays(from, ALL_DIRECTIONS)
            // One square up or down, never sideways, no double step (GUIA.md section 10, improvement 7).
            PieceType.PAWN -> jumpRays(from, PAWN_STEPS)
        }

        private fun jumpRays(from: Int, steps: List<Pair<Int, Int>>): Array<IntArray> =
            steps.mapNotNull { (dc, dr) -> Square.at(from).let { Square.indexOrNull(it.col + dc, it.row + dr) } }
                .map { intArrayOf(it) }.toTypedArray()

        private fun slideRays(from: Int, directions: List<Pair<Int, Int>>): Array<IntArray> =
            directions.map { (dc, dr) ->
                val ray = ArrayList<Int>()
                var col = Square.at(from).col + dc
                var row = Square.at(from).row + dr
                while (true) {
                    ray += Square.indexOrNull(col, row) ?: break
                    col += dc
                    row += dr
                }
                ray.toIntArray()
            }.filter { it.isNotEmpty() }.toTypedArray()

        /** Validates the piece limits (GUIA.md section 2), then copies the map so the board stays immutable. */
        fun of(pieces: Map<Square, PieceType>): Board {
            require(pieces.size <= MAX_PIECES) { "Too many pieces: ${pieces.size} (maximum $MAX_PIECES)" }
            for ((type, list) in pieces.values.groupBy { it }) {
                require(list.size <= type.maxPerGame) { "Too many ${type.letter}: ${list.size} (maximum ${type.maxPerGame})" }
            }
            var code = 0L
            for ((square, type) in pieces) code = code or ((type.ordinal + 1L) shl (BITS * square.index))
            return Board(code)
        }

        /** Parses "Ta1 Ca2 Ab2 Db3 Rc1" (Spanish letters, GUIA.md section 9). */
        fun parse(text: String): Board {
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
                    throw IllegalArgumentException("Invalid piece: '$token'. The square must be a1 to c3", e)
                }
                require(map.put(square, PieceType.fromLetter(letter)) == null) { "Square used twice: $square" }
            }
            return of(map)
        }
    }
}
