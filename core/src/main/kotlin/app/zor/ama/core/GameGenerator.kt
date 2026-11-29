package app.zor.ama.core

/**
 * Builds a whole game from a seed (GUIA.md section 5). One [SeededRandom], always used in the same order:
 * pieces, colour, first board, then for each challenge the minimum and the board.
 * Player moves never take part, so the same seed always gives the same game.
 */
object GameGenerator {
    private const val MAX_ATTEMPTS = 1000

    /**
     * Generator version. It goes up whenever a change makes some seed give another game, and it is saved with
     * the game (GUIA.md section 8). Version 1: SplitMix64 draw, no knight on the centre on the first board.
     */
    const val VERSION = 1
    private val CENTRE = Square.parse("b2")

    /** The first draw of a game: the piece set. It is the first use of [random], so no BFS is needed. */
    internal fun drawPieces(random: SeededRandom, config: GeneratorConfig): List<PieceType> =
        config.pieceSets.let { it[random.nextInt(it.size)] }

    fun generate(seed: Long, config: GeneratorConfig = GeneratorConfig.DEFAULT): Game {
        val random = SeededRandom(seed)
        val pieces = drawPieces(random, config)
        val color = PieceColor.entries[random.nextInt(PieceColor.entries.size)]
        repeat(MAX_ATTEMPTS) {
            val challenges = attempt(random, pieces, config)
            if (challenges != null) return Game(seed, pieces, color, challenges, config.ranges)
        }
        throw IllegalStateException("No game found for seed $seed after $MAX_ATTEMPTS attempts")
    }

    /** One try of the retry loop of [generate]. Null means the try is discarded. Internal so a test can see the retries. */
    internal fun attempt(random: SeededRandom, pieces: List<PieceType>, config: GeneratorConfig): List<Challenge>? {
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
        val used = hashSetOf(current.code)
        val challenges = ArrayList<Challenge>()
        var previousMin = 0
        for ((index, table) in config.ranges.withIndex()) {
            val allowed = maxOf(table.first, previousMin)..table.last
            // Only levels up to the end of the range are used, so the BFS stops there. No level goes beyond MAX_LEVEL.
            val deepest = minOf(table.last, GeneratorConfig.MAX_LEVEL)
            val levels = Solver.levelCodes(current, deepest)
            // (minimum, free boards at that minimum), in increasing minimum order. Minimums without a free board are out.
            val candidates = (allowed.first..minOf(allowed.last, deepest)).filter { it < levels.size }
                .map { d -> d to free(levels[d], used) }
                .filter { it.second.size > 0 }
            if (candidates.isEmpty()) return null
            val (min, boards) = candidates[random.nextInt(candidates.size)]
            val target = Board.fromCode(boards[random.nextInt(boards.size)])
            challenges += Challenge(index + 1, current, target, allowed, min)
            used += target.code
            previousMin = min
            current = target
        }
        return challenges
    }

    /** The boards of [level] that are not used yet, in the same order. */
    private fun free(level: LongList, used: Set<Long>): LongList =
        LongList().also { result -> for (i in 0 until level.size) if (level[i] !in used) result.add(level[i]) }
}
