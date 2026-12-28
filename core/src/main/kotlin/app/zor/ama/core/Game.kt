package app.zor.ama.core

/**
 * One challenge (GUIA.md sections 4 and 5).
 * [allowedRange] is the range the minimum could take, given the table and the previous challenge (debug mode, GUIA.md section 6).
 * [minMoves] is the minimum number of moves from [start] to [target].
 */
data class Challenge(
    val number: Int,
    val start: Board,
    val target: Board,
    val allowedRange: IntRange,
    val minMoves: Int,
)

/**
 * A whole game, fully determined by [seed] and the generator configuration.
 * [ranges] are the ranges of the minimum of each challenge (GUIA.md section 5) that made it, so a save of the game
 * never carries other ranges than the game has.
 */
data class Game(
    val seed: Long,
    val pieces: List<PieceType>,
    val color: PieceColor,
    val challenges: List<Challenge>,
    val ranges: List<IntRange>,
) {
    /** The size of the board of the game. */
    val shape: BoardShape get() = challenges.first().start.shape
}
