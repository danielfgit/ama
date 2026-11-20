package app.zor.ama.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The result of one finished game (GUIA.md section 10, improvement 21), one per game. It copies the summary, so it
 * stays when the game is deleted from Mis partidas. [threeStarChallenges] are the challenges solved at the minimum of
 * moves and with no hint (improvement 14). [gameId] is the name of the game in the library.
 */
@Serializable
data class StatsRecord(
    val gameId: String,
    val seed: Long,
    val challenges: Int,
    val totalMoves: Int,
    val totalMinMoves: Int,
    val hints: Int,
    val stars: Int,
    val threeStarChallenges: Int,
    val finishedAtMillis: Long,
) {
    /** Moves above the sum of the minimums: how good the game was, whatever its difficulty. */
    val extraMoves: Int get() = totalMoves - totalMinMoves

    companion object {
        /** The record of [saved] if it is a finished game, else null. */
        fun of(gameId: String, saved: SavedGame, finishedAtMillis: Long): StatsRecord? {
            val summary = saved.summary
            if (!summary.finished) return null
            return StatsRecord(
                gameId = gameId,
                seed = saved.seed,
                challenges = summary.challengeCount,
                totalMoves = summary.totalMoves,
                totalMinMoves = summary.totalMinMoves,
                hints = summary.totalHints,
                stars = summary.totalStars,
                threeStarChallenges = summary.challenges.count { it.stars == MAX_STARS },
                finishedAtMillis = finishedAtMillis,
            )
        }
    }
}

/**
 * The statistics of the player (GUIA.md section 10, improvement 21): one [StatsRecord] per finished game. They live in
 * a file apart from the games, so deleting a game does not change them.
 */
@Serializable
data class Statistics(val records: List<StatsRecord> = emptyList()) {
    val gamesFinished: Int get() = records.size

    val challengesSolved: Int get() = records.sumOf { it.challenges }

    /** Challenges with 3 stars: the minimum of moves and no hint. */
    val challengesAtMinimum: Int get() = records.sumOf { it.threeStarChallenges }

    val stars: Int get() = records.sumOf { it.stars }

    /** The most stars the solved challenges could give. */
    val maxStars: Int get() = challengesSolved * MAX_STARS

    /**
     * The 3 best games: the fewest extra moves. A tie goes to the fewest hints and then to the oldest game. The lowest
     * total would not be fair, because every game has another minimum.
     */
    val best: List<StatsRecord>
        get() = records.sortedWith(compareBy<StatsRecord>({ it.extraMoves }, { it.hints }, { it.finishedAtMillis })).take(BEST_COUNT)

    /** These statistics with [record]. A game that is already counted is not counted again. */
    fun add(record: StatsRecord): Statistics =
        if (records.any { it.gameId == record.gameId }) this else Statistics(records + record)

    companion object {
        const val BEST_COUNT = 3
    }
}

/** The statistics file as JSON. It never fails: a broken or empty file gives no statistics. */
object StatsFormat {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(statistics: Statistics): String = json.encodeToString(Statistics.serializer(), statistics)

    fun decode(text: String): Statistics = try {
        // One record per game: a repeated id keeps the first.
        json.decodeFromString(Statistics.serializer(), text).let { Statistics(it.records.distinctBy { r -> r.gameId }) }
    } catch (e: Exception) {
        Statistics()
    }
}
