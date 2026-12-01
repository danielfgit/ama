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
    /** The game was lost by time (GUIA.md section 10, improvement 2). Optional: a record of version 1.4 is a win. */
    val lost: Boolean = false,
    /**
     * The record counts for the medals (GUIA.md section 10, improvement 11). True in a game finished from version 1.6;
     * false in an older record, so there are no medals from the past. Optional.
     */
    val forMedals: Boolean = false,
    /**
     * For a daily challenge (the seed is a date): true if the game was finished on the day of that date, false if on
     * another day (a game played again, or a challenge made from an old daily one). Null when it is not known: a record
     * before version 2.1 counts by its seed (GUIA.md section 10, improvement 11). Optional.
     */
    val dailyOnDay: Boolean? = null,
    /**
     * The game is a level package (the challenges and the time of Fácil, Normal, Difícil or Experto, made without
     * Personalizado) or a daily challenge. Only those count for the medals and the best games (GUIA.md section 10, improvements 11 and 21).
     * Null when it is not known: a record before version 2.1.2 counts. Optional.
     */
    val levelPack: Boolean? = null,
    /**
     * The level of the game (Fácil, Normal, Difícil or Experto), found from its ranges; null if they are not those of a
     * level, or in a record before version 2.1.6. It gives the metal of some medals (GUIA.md section 10, improvement 11).
     * Optional.
     */
    val level: Difficulty? = null,
    /**
     * The game was played again (its seed was already in the statistics) or it is a challenge received from someone
     * else. Such a game does not count for the medals nor for the best games (GUIA.md section 10, improvement 11). Null
     * when it is not known: a record before version 2.1.7 counts. Optional.
     */
    val repeated: Boolean? = null,
    /** The side of the board (GUIA.md section 10, improvements 11 and 29). Null in a record before version 3.0: 3. Optional. */
    val boardSize: Int? = null,
    /** The pieces of the game. Null in a record before version 3.0: 5. Optional. */
    val pieceCount: Int? = null,
    /** True if the game had a pawn. Null in a record before version 3.0: it is not known, so no mark. Optional. */
    val pawns: Boolean? = null,
) {
    /** The side of the board of the game. */
    val side: Int get() = boardSize ?: BoardShape.SMALL_SIDE

    /** The record counts for the medals and the best games. */
    val countsForRanking: Boolean get() = levelPack != false && repeated != true

    /** Moves above the sum of the minimums: how good the game was within its level. */
    val extraMoves: Int get() = totalMoves - totalMinMoves

    companion object {
        /**
         * True for a daily challenge (a date seed with the daily setup), or a game with the challenges and the time of one
         * level (a level package). A game made with Personalizado is never one, whatever its values. A date seed with another setup is not a daily challenge.
         */
        private fun isLevelPack(saved: SavedGame): Boolean =
            if (saved.custom) {
                false
            } else if (DailyChallenge.dateOf(saved.seed) != null) {
                DailyChallenge.isDailySetup(saved.ranges, saved.timeLimit) && saved.shape == BoardShape.SMALL &&
                    saved.firstBoard.occupied.size == Board.DEFAULT_PIECES && PieceType.PAWN !in saved.firstBoard.occupied.values
            } else {
                Difficulty.of(saved.ranges)?.let { saved.ranges.size == it.packChallenges && saved.timeLimit == it.packTime } == true
            }

        /**
         * The record of [saved] if the game is over (finished, or lost by time), else null. [finishedOn] is the local day
         * when it ended, or null if unknown; it only matters for a daily challenge ([dailyOnDay]). [seenSeeds] are the seeds
         * of the games already in the statistics: a game with one of them, or a received challenge, is [repeated].
         */
        fun of(
            gameId: String,
            saved: SavedGame,
            finishedAtMillis: Long,
            finishedOn: DayDate? = null,
            seenSeeds: Set<Long> = emptySet(),
        ): StatsRecord? {
            val summary = saved.summary
            if (!summary.finished && !summary.lost) return null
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
                lost = summary.lost,
                forMedals = true,
                dailyOnDay = finishedOn?.let { day -> DailyChallenge.dateOf(saved.seed)?.let { it == day } },
                levelPack = isLevelPack(saved),
                level = Difficulty.of(saved.ranges),
                repeated = saved.challengeFrom != null || saved.seed in seenSeeds,
                boardSize = saved.shape.side,
                pieceCount = saved.firstBoard.occupied.size,
                pawns = PieceType.PAWN in saved.firstBoard.occupied.values,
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
    /** The games that were won. A game lost by time counts apart ([gamesLost]) and is in none of the other numbers. */
    private val won: List<StatsRecord> get() = records.filter { !it.lost }

    val gamesFinished: Int get() = won.size

    /** Games lost by time (GUIA.md section 10, improvement 2). */
    val gamesLost: Int get() = records.count { it.lost }

    val challengesSolved: Int get() = won.sumOf { it.challenges }

    /** Challenges with 3 stars: the minimum of moves and no hint. */
    val challengesAtMinimum: Int get() = won.sumOf { it.threeStarChallenges }

    val stars: Int get() = won.sumOf { it.stars }

    /** The most stars the solved challenges could give. */
    val maxStars: Int get() = challengesSolved * MAX_STARS

    /** The sizes that have a best game, 3x3 first, each with its list (GUIA.md section 10, improvement 21). */
    val bestBySize: Map<Int, List<StatsRecord>>
        get() = listOf(BoardShape.SMALL_SIDE, BoardShape.LARGE_SIDE).associateWith { best(it) }.filterValues { it.isNotEmpty() }

    /**
     * The 3 best games of the boards of [side]: the hardest level first (a level that is not known counts as Fácil), then the fewest extra moves.
     * A tie goes to the fewest hints and then to the oldest game. The lowest total would not be fair, because every game
     * has another minimum.
     */
    fun best(side: Int): List<StatsRecord> =
        won.filter { it.countsForRanking && it.side == side }
            .sortedWith(compareBy<StatsRecord>({ -(it.level ?: Difficulty.EASY).ordinal }, { it.extraMoves }, { it.hints }, { it.finishedAtMillis }))
            .take(BEST_COUNT)

    /** These statistics with [record]. A game that is already counted is not counted again. */
    fun add(record: StatsRecord): Statistics =
        if (records.any { it.gameId == record.gameId }) this else Statistics(records + record)

    /** The journey (GUIA.md section 10, improvement 32), from the same games as the medals. */
    val journey: Journey get() = Journey(counted(records).sumOf { it.stars })

    /** The prizes that the stars of the game [gameId] earned (GUIA.md section 10, improvement 32). */
    fun prizesEarnedBy(gameId: String): List<Prize> {
        val i = records.indexOfFirst { it.gameId == gameId }
        if (i < 0) return emptyList()
        val before = Statistics(records.take(i)).journey
        val after = Statistics(records.take(i + 1)).journey
        return Prize.LADDER.filter { after.isOpen(it) && !before.isOpen(it) }
    }

    /** The medals earned (GUIA.md section 10, improvement 11). */
    val medals: Set<Medal> get() = medalsOf(records)

    /** The medals earned, each with its metal (the fixed one, or the one of the level of the game). */
    val medalTiers: Map<Medal, MedalTier> get() = medalTiersOf(records)

    /**
     * The medals that the game [gameId] added when it finished: the medals up to that record minus the ones before it.
     * Empty if the game is not in the statistics. Derived, so it is the same every time the summary opens.
     */
    fun medalsEarnedBy(gameId: String): Set<Medal> {
        val i = records.indexOfFirst { it.gameId == gameId }
        if (i < 0) return emptySet()
        return medalsOf(records.take(i + 1)) - medalsOf(records.take(i))
    }

    /** The distintivos of the medals "Por partida perfecta" (GUIA.md section 10, improvement 11). */
    val medalMarks: Map<Medal, List<MedalMark>> get() = medalMarksOf(records)

    /** The distintivos that the game [gameId] added when it finished, also those of a medal it earned. */
    fun medalMarksEarnedBy(gameId: String): Map<Medal, List<MedalMark>> {
        val i = records.indexOfFirst { it.gameId == gameId }
        if (i < 0) return emptyMap()
        val before = medalMarksOf(records.take(i))
        return medalMarksOf(records.take(i + 1))
            .mapValues { (medal, marks) -> marks - before[medal].orEmpty().toSet() }
            .filterValues { it.isNotEmpty() }
    }

    /**
     * The distintivos that the game [gameId] added to medals that were already earned. A medal that the game earned shows
     * its own marks in its own notice, so it is not here (GUIA.md section 10, improvement 11).
     */
    fun medalMarksOfOlderMedalsEarnedBy(gameId: String): Map<Medal, List<MedalMark>> {
        val newMedals = medalsEarnedBy(gameId)
        return medalMarksEarnedBy(gameId).filterKeys { it !in newMedals }
    }

    companion object {
        const val BEST_COUNT = 3
    }
}

/** The statistics file as JSON. It never fails: a broken or empty file gives no statistics. */
object StatsFormat {
    private val json = Json {
        ignoreUnknownKeys = true
        // A level this version does not know (a newer app wrote it) takes the default; the file is not lost.
        coerceInputValues = true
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
