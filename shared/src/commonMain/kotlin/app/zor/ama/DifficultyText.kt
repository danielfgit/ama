package app.zor.ama

import app.zor.ama.core.BoardShape
import app.zor.ama.core.Difficulty

/** "4x4" for a game on the large board, null on 3x3, which is the usual one (GUIA.md section 10, improvement 29). */
internal fun boardLabel(side: Int): String? = if (side == BoardShape.LARGE_SIDE) BoardShape.LARGE.toString() else null

/** The name of a level of difficulty, as the screens show it (GUIA.md section 10, improvement 28). */
internal fun difficultyName(level: Difficulty): String = when (level) {
    Difficulty.EASY -> "Fácil"
    Difficulty.NORMAL -> "Normal"
    Difficulty.HARD -> "Difícil"
    Difficulty.EXPERT -> "Experto"
}

/** What a level brings, in one line: "10 retos · tiempo relajado". */
internal fun difficultyDescription(level: Difficulty): String {
    val time = when (level.packTime) {
        null -> "sin tiempo"
        else -> "tiempo ${timeLevelText(level.packTime!!).lowercase()}"
    }
    return "${level.packChallenges} retos · $time"
}

/** The line of the summary that tells the level of a normal game; null if the ranges are not those of a level. */
internal fun levelLine(level: Difficulty?): String? = level?.let { "Nivel ${difficultyName(it)}" }
