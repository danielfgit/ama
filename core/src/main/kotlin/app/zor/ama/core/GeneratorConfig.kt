package app.zor.ama.core

/**
 * Minimum-move range of each challenge (GUIA.md section 5). The number of challenges is the number of ranges.
 * [pieceTypes] are the types a game can draw, in a fixed order that the seed depends on. The default is the five
 * types of v1, so a new [PieceType] never changes the game of an existing seed until a config lists it.
 * [excludedSets] are piece sets that never come out (GUIA.md section 10, improvement 28); none by default, so the
 * draw of an existing seed does not change.
 */
data class GeneratorConfig(
    val ranges: List<IntRange>,
    val pieceTypes: List<PieceType> = V1_PIECE_TYPES,
    val excludedSets: Set<List<PieceType>> = emptySet(),
    /** The pieces of the game: 5, or 6 (GUIA.md section 10, improvement 29). */
    val pieceCount: Int = Board.DEFAULT_PIECES,
    /** The side of the board: 3, or 4 (GUIA.md section 10, improvement 29). */
    val side: Int = BoardShape.SMALL_SIDE,
    /** The holes of the board, 0 to 2, on 4x4 only. The seed draws their squares. */
    val holeCount: Int = 0,
) {
    init {
        require(ranges.isNotEmpty()) { "At least one challenge is needed" }
        require(ranges.size <= MAX_RANGES) { "At most $MAX_RANGES challenges, found ${ranges.size}" }
        require(ranges.none { it.isEmpty() }) { "A range cannot be empty: $ranges" }
        require(ranges.all { it.first >= 1 }) { "Every range must start at 1 or more: $ranges" }
        require(ranges.all { it.first <= MAX_LEVEL }) { "No board is more than $MAX_LEVEL moves away, so a range cannot start above it: $ranges" }
        // The minimum never goes down, so a range must not end below the previous one.
        require(ranges.zipWithNext().all { (a, b) -> b.last >= a.last }) { "Range maxima must not go down: $ranges" }
        require(pieceTypes.distinct().size == pieceTypes.size) { "Piece types must not repeat: $pieceTypes" }
        require(holeCount in 0..BoardShape.MAX_HOLES && (holeCount == 0 || side == BoardShape.LARGE_SIDE)) { "A ${side}x$side game cannot have $holeCount holes" }
        require(pieceCount in Board.DEFAULT_PIECES..BoardShape.of(side).maxPieces) { "A ${side}x$side game cannot have $pieceCount pieces" }
        require(pieceTypes.sumOf { it.maxPerGame } >= pieceCount) { "Piece types cannot fill $pieceCount pieces: $pieceTypes" }
    }

    /** Every valid set of [pieceCount] pieces (GUIA.md section 2) built from [pieceTypes], in a fixed order. Built once. */
    val pieceSets: List<List<PieceType>> by lazy {
        val result = ArrayList<List<PieceType>>()
        fun build(index: Int, chosen: List<PieceType>) {
            // Sorted by the enum order, so a game and the game rebuilt from its save have the same piece order.
            if (chosen.size == pieceCount) { result += chosen.sortedBy { it.ordinal }; return }
            if (index == pieceTypes.size) return
            val type = pieceTypes[index]
            for (n in 0..type.maxPerGame) build(index + 1, chosen + List(n) { type })
        }
        build(0, emptyList())
        result.filter { it !in excludedSets }
    }

    init {
        // Without exclusions the sets cannot be empty (the types fill the pieces, checked above). A save builds this class
        // on every copy of a SavedGame, so it must not build the sets then.
        require(excludedSets.isEmpty() || pieceSets.isNotEmpty()) { "Every piece set is excluded: $excludedSets" }
    }

    companion object {
        /**
         * The BFS depth limit of the generator. GUIA.md section 5 records a measured maximum of 13 moves
         * (660 boards); 15 adds a safety margin. This limit is not a game rule. A minimum above it is rejected.
         */
        const val MAX_LEVEL = 15

        /** The most challenges a game can have. A limit so a wrong save cannot ask for an endless generation. */
        const val MAX_RANGES = 20

        val V1_PIECE_TYPES = listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        /** The types of a game with the "Peones" option on (GUIA.md section 10, improvement 7): 70 sets of 5 pieces. */
        val WITH_PAWNS = V1_PIECE_TYPES + PieceType.PAWN
        val DEFAULT = GeneratorConfig(listOf(2..3, 2..4, 3..5, 4..6, 4..7, 5..8, 6..9))

        /**
         * The config of a game with [count] challenges, 1 to [MAX_RANGES] (GUIA.md section 5 and section 10, improvement
         * 2), of the easy level.
         */
        fun forChallenges(count: Int): GeneratorConfig = forLevel(Difficulty.EASY, count)

        /**
         * The config of a game with [count] challenges of [level] (GUIA.md section 5 and section 10, improvement 28).
         * With the easy level and 7 challenges it is [DEFAULT].
         */
        fun forLevel(
            level: Difficulty,
            count: Int,
            pieceTypes: List<PieceType> = V1_PIECE_TYPES,
            pieceCount: Int = Board.DEFAULT_PIECES,
            side: Int = BoardShape.SMALL_SIDE,
            holeCount: Int = 0,
        ): GeneratorConfig {
            require(count in 1..MAX_RANGES) { "A game has 1 to $MAX_RANGES challenges, not $count" }
            return GeneratorConfig(rangesFor(level, count), pieceTypes, level.excludedSetsOn(side), pieceCount, side, holeCount)
        }

        /**
         * The range of challenge *n* of a [level], with *k* = [Difficulty.step]: maximum min(*n* + 2 + 2*k*, 10 + *k*),
         * width 1 + (*n* + 1) / 3 up to 3, minimum maximum - width and never less than 2. With *k* = 0 it is the
         * table of version 1.
         */
        internal fun rangesFor(level: Difficulty, count: Int): List<IntRange> = (1..count).map { n ->
            val max = minOf(n + 2 + 2 * level.step, 10 + level.step)
            val width = minOf(1 + (n + 1) / 3, 3)
            maxOf(max - width, 2)..max
        }
    }
}
