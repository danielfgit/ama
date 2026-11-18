package app.zor.ama.core

/**
 * Builds a whole game from a seed (GUIA.md section 5). One [SeededRandom], always used in the same order:
 * pieces, colour, first board, then for each challenge the minimum and the board.
 * Player moves never take part, so the same seed always gives the same game.
 */
object GameGenerator {
    private const val MAX_ATTEMPTS = 1000
    private val CENTRE = Square.parse("b2")

    /** Every valid set of 5 pieces (GUIA.md section 2), in a fixed order. */
    fun pieceSets(): List<List<PieceType>> {
        val result = ArrayList<List<PieceType>>()
        fun build(index: Int, chosen: List<PieceType>) {
            if (chosen.size == Board.MAX_PIECES) { result += chosen; return }
            if (index == PieceType.entries.size) return
            val type = PieceType.entries[index]
            for (n in 0..type.maxPerGame) build(index + 1, chosen + List(n) { type })
        }
        build(0, emptyList())
        return result
    }

    /** The piece set that [generate] draws for [seed]. It is the first draw, so no BFS is needed. */
    internal fun drawPieces(seed: Long): List<PieceType> = pieceSets().let { it[SeededRandom(seed).nextInt(it.size)] }

    fun generate(seed: Long, config: GeneratorConfig = GeneratorConfig.DEFAULT): Game =
        generate(seed, config, null)

    /** [forcedPieces] is for tests: it replaces the piece draw but keeps the rest of the sequence. */
    internal fun generate(seed: Long, config: GeneratorConfig, forcedPieces: List<PieceType>?): Game {
        val random = SeededRandom(seed)
        val sets = pieceSets()
        val drawn = sets[random.nextInt(sets.size)]
        val pieces = forcedPieces ?: drawn
        val color = PieceColor.entries[random.nextInt(PieceColor.entries.size)]
        repeat(MAX_ATTEMPTS) {
            val challenges = attempt(random, pieces, config)
            if (challenges != null) return Game(seed, pieces, color, challenges)
        }
        throw IllegalStateException("No game found for seed $seed after $MAX_ATTEMPTS attempts")
    }

    private fun attempt(random: SeededRandom, pieces: List<PieceType>, config: GeneratorConfig): List<Challenge>? {
        val squares = Square.ALL.toMutableList()
        // Fisher-Yates over the fixed square order.
        for (i in squares.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            squares[i] = squares[j].also { squares[j] = squares[i] }
        }
        var current = Board.of(pieces.indices.associate { squares[it] to pieces[it] })
        // A knight on the centre never moves (GUIA.md section 4): discard this attempt, the caller draws another.
        if (current.pieceAt(CENTRE) == PieceType.KNIGHT) return null
        // The first board counts as used: no target repeats it (GUIA.md section 4).
        val used = hashSetOf(current)
        val challenges = ArrayList<Challenge>()
        var previousMin = 0
        for ((index, table) in config.ranges.withIndex()) {
            val allowed = maxOf(table.first, previousMin)..table.last
            // Only levels up to the end of the range are used, so the BFS stops there.
            val levels = Solver.levels(current, table.last)
            val candidates = allowed.filter { it < levels.size }
                .associateWith { d -> levels[d].filter { it !in used } }
                .filterValues { it.isNotEmpty() }
            if (candidates.isEmpty()) return null
            val minimums = candidates.keys.toList()
            val min = minimums[random.nextInt(minimums.size)]
            val boards = candidates.getValue(min)
            val target = boards[random.nextInt(boards.size)]
            challenges += Challenge(index + 1, current, target, allowed, min)
            used += target
            previousMin = min
            current = target
        }
        return challenges
    }
}
