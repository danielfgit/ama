package app.zor.ama.core

/**
 * The sliding puzzle of the secret corner (GUIA.md section 10, improvement 34): a 3x3 board with 8 tiles and a hole.
 * [tiles] has the tile of each square in reading order (the top row first, from left to right); 0 is the hole. The
 * solution is 1 to 8 with the hole on the last square. Immutable: [move] gives a new puzzle.
 *
 * Only half of the arrangements can reach the solution (181,440 of 9! = 362,880), so a puzzle is always built from the
 * solution ([shuffled]) or checked ([of]). The distance to the solution comes from one BFS backwards from the solution,
 * done once ([distanceTable]); the BFS of [Solver] is for chess boards and is not used here.
 */
class SlidingPuzzle private constructor(private val cells: IntArray) {
    /** The tile of each square, 0 for the hole. */
    val tiles: List<Int> get() = cells.toList()

    /** The square of the hole. */
    val hole: Int = cells.indexOf(0)

    val isSolved: Boolean get() = cells.contentEquals(SOLVED_CELLS)

    /** The fewest moves to the solution. The first call builds the table of the BFS (see [distanceTable]). */
    val distance: Int get() = distanceTable()[rank(cells)].toInt()

    /** The tiles that can move: those next to the hole, in the order of their squares. */
    fun moves(): List<Int> = neighbours(hole).map { cells[it] }

    fun canMove(tile: Int): Boolean = tile in 1 until SIZE && cells.indexOf(tile) in NEIGHBOURS[hole]

    /** [tile] goes into the hole. Only a tile next to the hole moves (GUIA.md section 10, improvement 34). */
    fun move(tile: Int): SlidingPuzzle {
        require(canMove(tile)) { "Tile $tile is not next to the hole" }
        val next = cells.copyOf()
        next[cells.indexOf(tile)] = 0
        next[hole] = tile
        return SlidingPuzzle(next)
    }

    /**
     * The tile that "Pista" moves: the move that brings the puzzle closest to the solution. With several, the tile on
     * the lowest square. Null when the puzzle is solved.
     */
    fun hint(): Int? {
        if (isSolved) return null
        val table = distanceTable()
        val now = table[rank(cells)]
        return neighbours(hole).map { cells[it] }.first { table[rank(move(it).cells)] < now }
    }

    /** The tiles as 9 digits, to keep the puzzle when the phone turns. [decode] reads it. */
    fun encode(): String = cells.joinToString("")

    override fun equals(other: Any?): Boolean = other is SlidingPuzzle && cells.contentEquals(other.cells)

    override fun hashCode(): Int = cells.contentHashCode()

    override fun toString(): String = "SlidingPuzzle(${encode()})"

    companion object {
        /** The side of the board. */
        const val SIDE = 3

        /** The number of squares. */
        const val SIZE = SIDE * SIDE

        /** How many random moves a shuffle makes (GUIA.md section 10, improvement 34). */
        const val SHUFFLE_STEPS = 60

        /** The arrangements that can reach the solution: 9! / 2. */
        const val REACHABLE = 181_440

        /** The farthest arrangement is 31 moves away from the solution. */
        const val MAX_DISTANCE = 31

        private val SOLVED_CELLS = intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 0)

        val SOLVED = SlidingPuzzle(SOLVED_CELLS.copyOf())

        /** The squares next to each square (up, left, right, down), in increasing order. */
        private val NEIGHBOURS: List<List<Int>> = List(SIZE) { square ->
            val row = square / SIDE
            val column = square % SIDE
            buildList {
                if (row > 0) add(square - SIDE)
                if (column > 0) add(square - 1)
                if (column < SIDE - 1) add(square + 1)
                if (row < SIDE - 1) add(square + SIDE)
            }
        }

        /** The squares next to [square], in increasing order. Never diagonal, never across the edge of a row. */
        fun neighbours(square: Int): List<Int> = NEIGHBOURS[square]

        /** The puzzle with [tiles] (0 for the hole). Throws if they are not 0 to 8 once each, or have no solution. */
        fun of(tiles: List<Int>): SlidingPuzzle {
            require(tiles.size == SIZE && tiles.sorted() == (0 until SIZE).toList()) { "The tiles must be 0 to 8 once each" }
            require(isSolvable(tiles)) { "This arrangement cannot reach the solution" }
            return SlidingPuzzle(tiles.toIntArray())
        }

        /** The puzzle of [encode], or null if [text] is not a puzzle with a solution. */
        fun decode(text: String): SlidingPuzzle? {
            if (text.length != SIZE || text.any { it !in '0'..'8' }) return null
            return try { of(text.map { it - '0' }) } catch (e: IllegalArgumentException) { null }
        }

        /**
         * True if [tiles] can reach the solution. With an odd side, that is when the number of pairs of tiles in the
         * wrong order (the hole does not count) is even.
         */
        fun isSolvable(tiles: List<Int>): Boolean {
            val numbers = tiles.filter { it != 0 }
            var inversions = 0
            for (i in numbers.indices) for (j in i + 1 until numbers.size) if (numbers[i] > numbers[j]) inversions++
            return inversions % 2 == 0
        }

        /**
         * A shuffled puzzle (GUIA.md section 10, improvement 34): from the solution, [steps] random moves with [seed].
         * A move never undoes the one before it. If the puzzle ends solved, it goes on moving until it is not. The same
         * seed always gives the same puzzle, so it uses [SeededRandom], never kotlin.random.Random.
         */
        fun shuffled(seed: Long, steps: Int = SHUFFLE_STEPS): SlidingPuzzle {
            val random = SeededRandom(seed)
            val cells = SOLVED_CELLS.copyOf()
            var hole = SIZE - 1
            var previous = -1
            var done = 0
            while (done < steps || cells.contentEquals(SOLVED_CELLS)) {
                val choices = NEIGHBOURS[hole].filter { it != previous }
                val square = choices[random.nextInt(choices.size)]
                cells[hole] = cells[square]
                cells[square] = 0
                previous = hole
                hole = square
                done++
            }
            return SlidingPuzzle(cells)
        }

        private val FACTORIALS = IntArray(SIZE).also { f -> f[0] = 1; for (i in 1 until SIZE) f[i] = f[i - 1] * i }

        /** The position of [cells] among the 9! arrangements (Lehmer code): an index of [distanceTable]. */
        internal fun rank(cells: IntArray): Int {
            var rank = 0
            for (i in 0 until SIZE) {
                var smaller = 0
                for (j in i + 1 until SIZE) if (cells[j] < cells[i]) smaller++
                rank += smaller * FACTORIALS[SIZE - 1 - i]
            }
            return rank
        }

        internal fun rank(tiles: List<Int>): Int = rank(tiles.toIntArray())

        private val distances: ByteArray by lazy { computeDistances() }

        /**
         * The fewest moves from each arrangement to the solution, by [rank]; -1 for the half that cannot reach it. Built
         * once, the first time it is needed (about 50 ms on a PC). The app builds it away from the main thread before
         * the first hint.
         */
        fun distanceTable(): ByteArray = distances

        /** One BFS backwards from the solution over the 181,440 reachable arrangements. Each state is 9 digits of 4 bits. */
        internal fun computeDistances(): ByteArray {
            val table = ByteArray(FACTORIALS[SIZE - 1] * SIZE) { -1 }
            val queue = LongArray(REACHABLE)
            val cells = IntArray(SIZE)
            queue[0] = pack(SOLVED_CELLS)
            table[rank(SOLVED_CELLS)] = 0
            var head = 0
            var tail = 1
            while (head < tail) {
                val state = queue[head++]
                unpack(state, cells)
                val next = (table[rank(cells)] + 1).toByte()
                val hole = cells.indexOf(0)
                for (square in NEIGHBOURS[hole]) {
                    cells[hole] = cells[square]
                    cells[square] = 0
                    val r = rank(cells)
                    if (table[r] < 0) {
                        table[r] = next
                        queue[tail++] = pack(cells)
                    }
                    cells[square] = cells[hole]
                    cells[hole] = 0
                }
            }
            return table
        }

        private fun pack(cells: IntArray): Long {
            var packed = 0L
            for (i in 0 until SIZE) packed = packed or (cells[i].toLong() shl (4 * i))
            return packed
        }

        private fun unpack(packed: Long, into: IntArray) {
            for (i in 0 until SIZE) into[i] = ((packed ushr (4 * i)) and 0xF).toInt()
        }
    }
}
