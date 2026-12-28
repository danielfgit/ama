package app.zor.ama

import app.zor.ama.core.DailyChallenge
import app.zor.ama.core.Difficulty
import app.zor.ama.core.GameStatus
import app.zor.ama.core.MAX_STARS
import app.zor.ama.core.summary

/**
 * The text of the card of a game in Mis partidas (GUIA.md section 10, improvement 3): [title] (the daily challenge with
 * its date, or "Partida"), [whenText] (the date and time of the last save) and [status] (the challenge it is on, or
 * the result of a finished game).
 */
data class LibraryCard(
    val id: String,
    val title: String,
    val whenText: String,
    val status: String,
    val finished: Boolean,
    val damaged: Boolean,
    /** The game was lost by time (GUIA.md section 10, improvement 2). It is over too, so [finished] is true. */
    val lost: Boolean = false,
    /** The id of a finished game with the same challenges, to compare with (GUIA.md section 10, improvement 5), or null. */
    val opponentId: String? = null,
)

/** The card of [row]. [formatDate] writes the time of the last save. A game that does not read is damaged. */
internal fun libraryCard(row: LibraryRow, formatDate: (Long) -> String = ::formatDateTime, opponentId: String? = null): LibraryCard {
    val saved = row.saved
    val whenText = formatDate(row.modifiedMillis)
    if (saved == null) return LibraryCard(row.id, "Partida dañada", whenText, "Solo se puede borrar", finished = false, damaged = true)
    val size = boardLabel(saved.shape.side)
    val level = (size?.let { " · $it" } ?: "") + (Difficulty.of(saved.ranges)?.let { " · ${difficultyName(it)}" } ?: "") +
        (if (saved.blind) " · A ciegas" else "")
    // A daily challenge has its date; a game sent by someone says who (GUIA.md section 10, improvement 5).
    val title = DailyChallenge.dateOf(saved.seed)?.let { "Reto del día $it" }
        ?: (challengeLine(saved.challengeFrom)?.let { it + level } ?: ("Partida" + level))
    // "Partida 4x4 · Experto" reads better than "Partida · 4x4 · Experto".
    val shownTitle = if (size == null) title else title.replaceFirst("Partida · $size", "Partida $size")
    val lost = saved.status == GameStatus.LOST
    val finished = saved.status == GameStatus.FINISHED || lost
    val status = if (lost) {
        "Perdida por tiempo"
    } else if (finished) {
        val summary = saved.summary
        "Terminada · ${movesText(summary.totalMoves)} · ${summary.totalStars} de ${summary.solvedCount * MAX_STARS} estrellas"
    } else {
        "Reto ${saved.currentChallenge} / ${saved.ranges.size}"
    }
    return LibraryCard(row.id, shownTitle, whenText, status, finished, damaged = false, lost = lost, opponentId = opponentId)
}

/** What the player can do with a game of Mis partidas. */
internal enum class LibraryAction { OPEN, VIEW, COMPARE, AGAIN, CHALLENGE, SEND, DELETE, CANCEL }

/** The buttons of the dialog of a game, in order. A damaged game can only be deleted. */
internal fun libraryActions(card: LibraryCard): List<LibraryAction> =
    if (card.damaged) listOf(LibraryAction.DELETE, LibraryAction.CANCEL)
    else listOfNotNull(
        LibraryAction.OPEN,
        LibraryAction.VIEW,
        LibraryAction.COMPARE.takeIf { card.opponentId != null },
        LibraryAction.AGAIN,
        LibraryAction.CHALLENGE,
        LibraryAction.SEND,
        LibraryAction.DELETE,
        LibraryAction.CANCEL,
    )

/** The text of a button: "Continuar" for a game in progress, "Abrir" for a finished one. */
internal fun libraryActionText(action: LibraryAction, card: LibraryCard): String = when (action) {
    LibraryAction.OPEN -> if (card.finished) "Abrir" else "Continuar"
    LibraryAction.VIEW -> "Ver jugadas"
    LibraryAction.COMPARE -> "Comparar"
    LibraryAction.AGAIN -> "Jugar otra vez"
    LibraryAction.CHALLENGE -> "Desafiar"
    LibraryAction.SEND -> "Enviar"
    LibraryAction.DELETE -> "Borrar"
    LibraryAction.CANCEL -> "Cancelar"
}
