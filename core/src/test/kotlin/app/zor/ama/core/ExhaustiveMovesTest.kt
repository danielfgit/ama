package app.zor.ama.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * GUIA 3, exhaustive: every piece type on every square with every way the other squares can be occupied.
 * Only occupancy matters for a move (no captures), so the other pieces are blockers of any type.
 * The reference below uses the textbook geometry (distance and squares in between). It does not use rays,
 * so it does not share code or ideas with `Board`.
 */
class ExhaustiveMovesTest {
    // Is the move geometry of [type] valid between two different squares, ignoring blockers?
    private fun geometry(type: PieceType, from: Square, to: Square): Boolean {
        val dc = abs(to.col - from.col)
        val dr = abs(to.row - from.row)
        return when (type) {
            PieceType.KING -> maxOf(dc, dr) == 1
            PieceType.KNIGHT -> dc * dr == 2
            PieceType.ROOK -> dc == 0 || dr == 0
            PieceType.BISHOP -> dc == dr
            PieceType.QUEEN -> dc == 0 || dr == 0 || dc == dr
            // GUIA 10-7: one square in the same column, forwards or backwards.
            PieceType.PAWN -> dc == 0 && dr == 1
        }
    }

    private fun squaresBetween(from: Square, to: Square): List<Square> {
        val steps = maxOf(abs(to.col - from.col), abs(to.row - from.row))
        val dc = Integer.signum(to.col - from.col)
        val dr = Integer.signum(to.row - from.row)
        return (1 until steps).map { Square(from.col + dc * it, from.row + dr * it) }
    }

    private fun expected(type: PieceType, from: Square, occupied: Set<Square>): Set<Square> =
        BoardShape.SMALL.squares.filter { to ->
            to != from && to !in occupied && geometry(type, from, to) &&
                (type == PieceType.KING || type == PieceType.KNIGHT || squaresBetween(from, to).none { it in occupied })
        }.toSet()

    // Blockers of any type that respects the maxima of GUIA 2 together with the mover.
    private fun blockerTypes(mover: PieceType, count: Int): List<PieceType> {
        val used = HashMap<PieceType, Int>().apply { put(mover, 1) }
        return List(count) {
            val type = PieceType.entries.first { (used[it] ?: 0) < it.maxPerGame }
            used[type] = (used[type] ?: 0) + 1
            type
        }
    }

    @Test
    fun `GUIA 3 legal moves match the reference for every piece, square and blocker pattern`() {
        var cases = 0
        for (type in PieceType.entries) for (from in BoardShape.SMALL.squares) {
            val others = BoardShape.SMALL.squares.filter { it != from }
            // At most 4 other pieces: the usual game has 5 pieces (GUIA 2).
            for (mask in 0 until (1 shl others.size)) {
                if (Integer.bitCount(mask) > Board.DEFAULT_PIECES - 1) continue
                val blockers = others.filterIndexed { i, _ -> (mask shr i) and 1 == 1 }
                val pieces = HashMap<Square, PieceType>().apply { put(from, type) }
                blockerTypes(type, blockers.size).forEachIndexed { i, t -> pieces[blockers[i]] = t }
                val board = Board.of(pieces)

                assertEquals(expected(type, from, blockers.toSet()), board.legalMoves(from), "$type on $from, board $board")
                // Every piece, not only the mover: successors() must be the legal moves of all of them.
                assertEquals(pieces.keys.sumOf { board.legalMoves(it).size }, board.successors().size, "successors of $board")
                cases++
            }
        }
        // 6 types x 9 squares x (1 + 8 + 28 + 56 + 70) patterns.
        assertEquals(6 * 9 * 163, cases)
    }
}
