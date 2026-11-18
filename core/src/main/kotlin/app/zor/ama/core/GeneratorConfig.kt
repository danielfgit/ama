package app.zor.ama.core

/**
 * Minimum-move range of each challenge (GUIA.md section 5). The number of challenges is the number of ranges.
 * [pieceTypes] are the types a game can draw, in a fixed order that the seed depends on. The default is the five
 * types of v1, so a new [PieceType] never changes the game of an existing seed until a config lists it.
 */
data class GeneratorConfig(val ranges: List<IntRange>, val pieceTypes: List<PieceType> = V1_PIECE_TYPES) {
    init {
        require(ranges.isNotEmpty()) { "At least one challenge is needed" }
        require(ranges.all { it.first >= 1 && !it.isEmpty() }) { "Every range must start at 1 or more: $ranges" }
        // The minimum never goes down, so a range must not end below the previous one.
        require(ranges.zipWithNext().all { (a, b) -> b.last >= a.last }) { "Range maxima must not go down: $ranges" }
        require(pieceTypes.distinct().size == pieceTypes.size) { "Piece types must not repeat: $pieceTypes" }
        require(pieceTypes.sumOf { it.maxPerGame } >= Board.MAX_PIECES) { "Piece types cannot fill ${Board.MAX_PIECES} pieces: $pieceTypes" }
    }

    /** Every valid set of 5 pieces (GUIA.md section 2) built from [pieceTypes], in a fixed order. Built once. */
    val pieceSets: List<List<PieceType>> by lazy {
        val result = ArrayList<List<PieceType>>()
        fun build(index: Int, chosen: List<PieceType>) {
            if (chosen.size == Board.MAX_PIECES) { result += chosen; return }
            if (index == pieceTypes.size) return
            val type = pieceTypes[index]
            for (n in 0..type.maxPerGame) build(index + 1, chosen + List(n) { type })
        }
        build(0, emptyList())
        result
    }

    companion object {
        val V1_PIECE_TYPES = listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        val DEFAULT = GeneratorConfig(listOf(2..3, 2..4, 3..5, 4..6, 4..7, 5..8, 6..9))
    }
}
