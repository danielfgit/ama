package app.zor.ama

import app.zor.ama.core.Board
import app.zor.ama.core.Square

/** What a tap on a square does. Pure data, so the rules are tested without UI (GUIA.md section 6). */
sealed interface TapResult {
    data class Select(val square: Square, val targets: Set<Square>) : TapResult
    data object Deselect : TapResult
    data class Move(val from: Square, val to: Square) : TapResult
    data object Ignore : TapResult
}

/**
 * Decides what a tap on [square] does, given the [selected] square. [legal] gives the destinations of a piece
 * (`Board.legalMoves` or `GameSession.legalMoves`), so a finished challenge can return no destinations.
 */
fun tap(selected: Square?, square: Square, board: Board, legal: (Square) -> Set<Square>): TapResult {
    if (selected != null) {
        if (square == selected) return TapResult.Deselect
        if (square in legal(selected)) return TapResult.Move(selected, square)
    }
    if (board.pieceAt(square) != null) {
        val targets = legal(square)
        if (targets.isNotEmpty()) return TapResult.Select(square, targets)
    }
    return if (selected != null) TapResult.Deselect else TapResult.Ignore
}
