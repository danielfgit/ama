package app.zor.ama

import app.zor.ama.core.DayDate
import app.zor.ama.core.Difficulty
import app.zor.ama.core.GameSummary
import app.zor.ama.core.MAX_STARS
import app.zor.ama.core.Settings

/**
 * The result of a finished game as text for WhatsApp or email (GUIA.md section 10, improvement 17):
 *
 * ```
 * AMA · Reto del día 20-11-2026 · Maica
 * 41 jugadas (mínimo 36) · 0 pistas
 * ★★★ ★★☆ ★★★ ★☆☆ ★★★ ★★☆ ★★★
 * 17 de 21 estrellas
 * ```
 *
 * [dailyDate] is the day of a daily challenge, or null for a normal game. [playerName] is empty when the player has
 * not set one. [level] is the difficulty of a normal game, when known (it follows the number of challenges). The stars are Unicode characters: the app that receives the message draws them, not AMA.
 */
internal fun resultText(summary: GameSummary, dailyDate: DayDate?, playerName: String, level: Difficulty? = null, side: Int = 3): String {
    val title = if (dailyDate != null) {
        "Reto del día $dailyDate"
    } else {
        "Partida ${boardLabel(side)?.let { "$it " } ?: ""}de ${summary.challengeCount} ${if (summary.challengeCount == 1) "reto" else "retos"}" +
            (level?.let { " · ${difficultyName(it)}" } ?: "")
    }
    val name = Settings.cleanName(playerName).takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""
    val hints = summary.totalHints
    val counts = "${movesText(summary.totalMoves)} (mínimo ${summary.totalMinMoves}) · " +
        "$hints ${if (hints == 1) "pista" else "pistas"}"
    val stars = summary.challenges.joinToString(" ") { result ->
        val n = result.stars ?: 0
        "★".repeat(n) + "☆".repeat(MAX_STARS - n)
    }
    return listOf(
        "AMA · $title$name",
        counts,
        stars,
        "${summary.totalStars} de ${summary.solvedCount * MAX_STARS} estrellas",
    ).joinToString("\n")
}

/** What the summary shows after the player taps "Compartir resultado", or null when nothing is needed. */
internal fun shareMessage(result: ShareResult): String? = when (result) {
    ShareResult.SHARED -> null
    ShareResult.COPIED -> "Copiado. Pégalo en WhatsApp o en el correo"
    ShareResult.FAILED -> "No se pudo compartir el resultado"
}

/** "1 jugada", "2 jugadas": a number of moves, in the singular for 1. */
internal fun movesText(n: Int): String = "$n ${if (n == 1) "jugada" else "jugadas"}"
