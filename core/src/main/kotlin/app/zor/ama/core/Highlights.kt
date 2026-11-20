package app.zor.ama.core

/** How far a solved challenge was from the best play: the extra moves, and then the hints (GUIA.md section 7). */
private val ChallengeResult.cost: Pair<Int, Int> get() = (moves - minMoves) to hints

private val COST_ORDER = compareBy<ChallengeResult>({ it.cost.first }, { it.cost.second })

/** The solved challenges, when the game was not lost. A lost game and a game with fewer than two solved mark nothing. */
private fun GameSummary.markable(): List<ChallengeResult> =
    if (lost) emptyList() else challenges.filter { it.solved }.takeIf { it.size >= 2 }.orEmpty()

/**
 * Index in [GameSummary.challenges] of the best solved challenge (GUIA.md section 7): the fewest extra moves, then the
 * fewest hints; a tie goes to the first. Null when nothing is marked (fewer than two solved, a game lost by time, or all
 * equal).
 */
val GameSummary.bestChallenge: Int?
    get() {
        val list = markable()
        val best = list.minWithOrNull(COST_ORDER) ?: return null
        val worst = list.maxWithOrNull(COST_ORDER)!!
        return if (COST_ORDER.compare(best, worst) == 0) null else challenges.indexOf(best)
    }

/** Index of the worst solved challenge (GUIA.md section 7): the most extra moves, then the most hints; a tie goes to the first. */
val GameSummary.worstChallenge: Int?
    get() {
        val list = markable()
        val best = list.minWithOrNull(COST_ORDER) ?: return null
        val worst = list.maxWithOrNull(COST_ORDER)!!
        return if (COST_ORDER.compare(best, worst) == 0) null else challenges.indexOf(worst)
    }
