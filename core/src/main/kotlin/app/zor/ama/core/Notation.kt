package app.zor.ama.core

/**
 * Standard algebraic notation with Spanish letters, for display only (GUIA.md section 9), for example "Dc2".
 * There are no captures or checks (GUIA.md section 3), so the text is the piece letter plus the destination.
 * When another identical piece can also reach the destination, the origin column is added, or the row if they share
 * the column, or both squares if neither alone is enough.
 * Throws if the move is not legal on [board].
 */
fun Move.toAlgebraic(board: Board): String {
    val type = requireNotNull(board.pieceAt(from)) { "No piece on $from" }
    require(to in board.legalMoves(from)) { "Illegal move: $this" }
    val rivals = board.shape.squares.filter { it != from && board.pieceAt(it) == type && to in board.legalMoves(it) }
    val origin = when {
        rivals.isEmpty() -> ""
        rivals.none { it.col == from.col } -> "${'a' + from.col}"
        rivals.none { it.row == from.row } -> "${from.row + 1}"
        // Never reached while a type has at most 2 pieces (one rival cannot share both column and row).
        // Kept on purpose: a type with more pieces, such as pawns, can need both squares.
        else -> from.toString()
    }
    return "${type.letter}$origin$to"
}
