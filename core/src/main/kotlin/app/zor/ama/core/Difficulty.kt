package app.zor.ama.core

import kotlinx.serialization.Serializable

/** QRRBB and KRRBB, in the order the sets use (the enum order of the types). */
private val ROOKS_AND_BISHOPS = setOf(
    listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.ROOK, PieceType.BISHOP, PieceType.BISHOP),
    listOf(PieceType.KING, PieceType.ROOK, PieceType.ROOK, PieceType.BISHOP, PieceType.BISHOP),
)

/**
 * RDTCC, RDTAC and RDTTC: on 4x4 they reach almost twice as many boards as the other sets, and a Difícil or Experto
 * game took more than the limit of 2 s to make (GUIA.md section 10, improvement 29).
 */
private val SLOW_ON_LARGE = setOf(
    listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.KNIGHT, PieceType.KNIGHT),
    listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
    listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.ROOK, PieceType.KNIGHT),
)

/**
 * The difficulty level of a new game (GUIA.md section 5 and section 10, improvement 28). Each level is a package:
 * the ranges of the minimum (from [step]), the number of challenges and the time limit. [maxChallenges] is the most
 * challenges "Personalizado" allows: with more, the draw of the challenges fails almost always.
 * The game does not save its level: [of] finds it again from the ranges.
 */
@Serializable
enum class Difficulty(
    /** The *k* of the formula of the ranges: 0 for the table of version 1. */
    internal val step: Int,
    val packChallenges: Int,
    val packTime: TimeLimit?,
    val maxChallenges: Int,
    /** Piece sets that never come out: 2 rooks with 2 bishops reach no board more than 7 to 10 moves away. */
    val excludedSets: Set<List<PieceType>> = emptySet(),
) {
    EASY(0, 7, null, 20),
    NORMAL(1, 7, TimeLimit.RELAXED, 15),
    HARD(2, 10, TimeLimit.NORMAL, 12, ROOKS_AND_BISHOPS),
    EXPERT(3, 10, TimeLimit.HARD, 10, ROOKS_AND_BISHOPS),
    ;

    /** [excludedSets] on a board of [side]: on 4x4 the levels that exclude sets exclude the slow ones too. */
    internal fun excludedSetsOn(side: Int): Set<List<PieceType>> =
        if (side == BoardShape.LARGE_SIDE && excludedSets.isNotEmpty()) excludedSets + SLOW_ON_LARGE else excludedSets

    companion object {
        /** The level whose ranges are [ranges], or null if no level makes them (a hand-made config). */
        fun of(ranges: List<IntRange>): Difficulty? {
            if (ranges.size !in 1..GeneratorConfig.MAX_RANGES) return null
            return entries.firstOrNull { GeneratorConfig.rangesFor(it, ranges.size) == ranges }
        }
    }
}
