package app.zor.ama.core

/**
 * One mini board of the help screen (GUIA.md section 10, improvement 27): a [board], the [piece] it explains and the
 * squares that piece can go to. The squares come from [Board.legalMoves], so the help always shows the real rules.
 */
class HelpExample(val board: Board, val piece: Square) {
    /** The type of the piece the example explains. */
    val type: PieceType = requireNotNull(board.pieceAt(piece)) { "No piece on $piece" }

    /** The squares the piece can go to, in a fixed order (GUIA.md section 3). */
    val targets: Set<Square> = board.legalMoves(piece)
}

/** The mini boards of the help screen, in the order of GUIA.md section 10, improvement 27. */
object HelpExamples {
    private val HOLE_IN_B2 = BoardShape.of(BoardShape.LARGE_SIDE, setOf(Square.parse("b2")))

    private fun example(pieces: String, piece: String, shape: BoardShape = BoardShape.SMALL) =
        HelpExample(Board.parse(pieces, shape), Square.parse(piece))

    /** Section 1, "Las piezas no se comen": a rook stops before a bishop. It does not capture it or jump over it. */
    val BLOCKED_ROOK = example("Ta1 Ab1", "a1")

    // Section 3: one board per piece. The queen and the rook are in a corner, so they show that they slide; in the
    // centre of 3x3 the queen would look like the king. The knight cannot move in the centre of 3x3.
    val KING = example("Rb2", "b2")
    val QUEEN = example("Da1", "a1")
    val ROOK = example("Ta1", "a1")
    val BISHOP = example("Ab2", "b2")
    val KNIGHT = example("Ca1", "a1")
    val PAWN = example("Pb2", "b2")

    /** One example per piece type, in the order of [PieceType]. */
    val PIECES: List<HelpExample> = listOf(KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN)

    /** Section 4, holes: on 4x4 with a hole in b2, a rook does not cross it and a knight jumps over it. */
    val HOLE_ROOK = example("Tb4", "b4", HOLE_IN_B2)
    val HOLE_KNIGHT = example("Cb1", "b1", HOLE_IN_B2)

    /** Every example of the screen. */
    val ALL: List<HelpExample> = listOf(BLOCKED_ROOK) + PIECES + listOf(HOLE_ROOK, HOLE_KNIGHT)
}
