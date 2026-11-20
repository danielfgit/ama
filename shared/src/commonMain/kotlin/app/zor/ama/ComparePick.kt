package app.zor.ama

import app.zor.ama.core.Comparison
import app.zor.ama.core.SavedGame
import app.zor.ama.core.Side
import app.zor.ama.core.GameStatus
import app.zor.ama.core.compare

/**
 * The game of [rows] that the finished game [self] (id [selfId]) is compared with (GUIA.md section 10, improvement 5): a
 * finished game with the same challenges. The rows come newest first. A game of another player goes first; with none,
 * an earlier game of the same player (a game played again) does. Null if there is none.
 */
internal fun findOpponent(rows: List<LibraryRow>, selfId: String, self: SavedGame): LibraryRow? {
    val candidates = rows.filter { row -> row.id != selfId && row.saved?.let { compare(self, it) } != null }
    return candidates.firstOrNull { it.saved?.player != self.player } ?: candidates.firstOrNull()
}

/** The cards of [rows], each finished game with the id of the game it can be compared with (see [findOpponent]). */
internal fun libraryCards(rows: List<LibraryRow>, formatDate: (Long) -> String = ::formatDateTime): List<LibraryCard> =
    rows.map { row ->
        val saved = row.saved
        val opponent = if (saved != null && saved.status == GameStatus.FINISHED) findOpponent(rows, row.id, saved)?.id else null
        libraryCard(row, formatDate, opponent)
    }

/** The two ids of a comparison as one text, so the screen survives turning the phone. Ids have no spaces. */
internal fun comparisonKey(first: String, second: String): String = "$first $second"

/** The two ids of [key], or null if it is not a [comparisonKey]. */
internal fun parseComparisonKey(key: String): Pair<String, String>? =
    key.split(' ').takeIf { it.size == 2 && it.all { id -> id.isNotEmpty() } }?.let { it[0] to it[1] }

/** Who is ahead, in words: "Gana Maica" or "Empate". */
internal fun winnerText(comparison: Comparison): String = when (comparison.winner) {
    Side.FIRST -> "Gana ${comparison.firstName}"
    Side.SECOND -> "Gana ${comparison.secondName}"
    Side.TIE -> "Empate"
}
