package app.zor.ama.core

/** The groups of medals, in the order of the Medallas screen. */
enum class MedalGroup(val title: String) {
    GAME("Por partida perfecta"),
    TOTAL("Acumuladas"),
    DAILY("Reto del día"),
}

/**
 * The metal of a medal (GUIA.md section 10, improvement 11), from the easiest to the most difficult. [BADGE] is not a
 * metal: it is the special badge of "Reto del día completado".
 */
enum class MedalTier(val title: String) {
    BRONZE("Bronce"),
    SILVER("Plata"),
    GOLD("Oro"),
    PLATINUM("Platino"),
    DIAMOND("Diamante"),
    BADGE("Insignia"),
}

/**
 * A medal (GUIA.md section 10, improvement 11). [id] is stable and never changes. [description] is the condition, as
 * the Medallas screen shows it. [tier] is its fixed metal, by difficulty. It is null for the medals whose metal is the
 * level of the game that earned them ([byLevel]): see [medalTiersOf].
 */
enum class Medal(val id: String, val group: MedalGroup, val tier: MedalTier?, val title: String, val description: String) {
    PERFECT_EASY("perfect-easy", MedalGroup.GAME, MedalTier.BRONZE, "Fácil", "Termina una partida de nivel Fácil con el mínimo de jugadas y sin pistas"),
    PERFECT_NORMAL("perfect-normal", MedalGroup.GAME, MedalTier.SILVER, "Normal", "Termina una partida de nivel Normal con el mínimo de jugadas y sin pistas"),
    PERFECT_HARD("perfect-hard", MedalGroup.GAME, MedalTier.GOLD, "Difícil", "Termina una partida de nivel Difícil con el mínimo de jugadas y sin pistas"),
    PERFECT_EXPERT("perfect-expert", MedalGroup.GAME, MedalTier.PLATINUM, "Experto", "Termina una partida de nivel Experto con el mínimo de jugadas y sin pistas"),

    GAMES_1("games-1", MedalGroup.TOTAL, null, "Primera partida", "Termina 1 partida"),
    GAMES_10("games-10", MedalGroup.TOTAL, MedalTier.SILVER, "10 partidas", "Termina 10 partidas"),
    GAMES_50("games-50", MedalGroup.TOTAL, MedalTier.GOLD, "50 partidas", "Termina 50 partidas"),
    GOLD_1("gold-1", MedalGroup.TOTAL, MedalTier.GOLD, "Primer reto de oro", "Resuelve 1 reto con 3 estrellas"),
    GOLD_10("gold-10", MedalGroup.TOTAL, MedalTier.GOLD, "10 retos de oro", "Resuelve 10 retos con 3 estrellas"),
    GOLD_50("gold-50", MedalGroup.TOTAL, MedalTier.PLATINUM, "50 retos de oro", "Resuelve 50 retos con 3 estrellas"),
    GOLD_100("gold-100", MedalGroup.TOTAL, MedalTier.DIAMOND, "100 retos de oro", "Resuelve 100 retos con 3 estrellas"),
    STARS_50("stars-50", MedalGroup.TOTAL, MedalTier.SILVER, "50 estrellas", "Suma 50 estrellas"),
    STARS_100("stars-100", MedalGroup.TOTAL, MedalTier.GOLD, "100 estrellas", "Suma 100 estrellas"),
    STARS_250("stars-250", MedalGroup.TOTAL, MedalTier.PLATINUM, "250 estrellas", "Suma 250 estrellas"),

    DAILY_DONE("daily-done", MedalGroup.DAILY, MedalTier.BADGE, "Reto del día completado", "Termina un reto del día"),
    DAILY_STREAK_3("daily-streak-3", MedalGroup.DAILY, MedalTier.SILVER, "Racha de 3 días", "Termina el reto del día 3 días seguidos"),
    DAILY_STREAK_7("daily-streak-7", MedalGroup.DAILY, MedalTier.GOLD, "Racha de 7 días", "Termina el reto del día 7 días seguidos"),
    ;

    /** The metal of this medal is the level of the game that earned it, not a fixed one. */
    val byLevel: Boolean get() = tier == null
}

/** A distintivo of a medal "Por partida perfecta": "you did it this way too" (GUIA.md section 10, improvement 11). */
enum class MedalMark(val title: String) {
    LARGE("4x4"),
    PAWN("Peón"),
}

/** A medal with the metal it was earned with (the fixed one, or the one of the level). */
data class EarnedMedal(val medal: Medal, val tier: MedalTier)

/** The metal of a level (GUIA.md section 10, improvement 11). A game whose level is unknown counts as Fácil. */
internal fun tierOfLevel(level: Difficulty?): MedalTier = when (level ?: Difficulty.EASY) {
    Difficulty.EASY -> MedalTier.BRONZE
    Difficulty.NORMAL -> MedalTier.SILVER
    Difficulty.HARD -> MedalTier.GOLD
    Difficulty.EXPERT -> MedalTier.DIAMOND
}

/** The records that count for medals: won, finished from version 1.6 and not repeated. */
internal fun counted(records: List<StatsRecord>) = records.filter { it.forMedals && !it.lost && it.countsForRanking }

/** The medal "Por partida perfecta" that [r] earns, or null. A game whose level is not known counts as Fácil. */
private fun perfectMedalOf(r: StatsRecord): Medal? = if (r.extraMoves != 0 || r.hints != 0) null else when (r.level ?: Difficulty.EASY) {
    Difficulty.EASY -> Medal.PERFECT_EASY
    Difficulty.NORMAL -> Medal.PERFECT_NORMAL
    Difficulty.HARD -> Medal.PERFECT_HARD
    Difficulty.EXPERT -> Medal.PERFECT_EXPERT
}

/** The distintivos of [records]: each one comes from a game that earns that medal. */
internal fun medalMarksOf(records: List<StatsRecord>): Map<Medal, List<MedalMark>> {
    val marks = linkedMapOf<Medal, MutableSet<MedalMark>>()
    for (r in counted(records)) {
        val medal = perfectMedalOf(r) ?: continue
        val found = buildList {
            if (r.side == BoardShape.LARGE_SIDE) add(MedalMark.LARGE)
            if (r.pawns == true) add(MedalMark.PAWN)
        }
        if (found.isNotEmpty()) marks.getOrPut(medal) { mutableSetOf() }.addAll(found)
    }
    return marks.mapValues { (_, set) -> set.sorted() }
}

/**
 * The medals of [records] with their metal (GUIA.md section 10, improvement 11). Only the games that were won and
 * finished from version 1.6 count ([StatsRecord.forMedals]): older records and games lost by time give no medal and add
 * to none. The metal of the medals "by level" is the one of the level of the first game that earned them: the records
 * are in the order the games ended.
 */
internal fun medalTiersOf(records: List<StatsRecord>): Map<Medal, MedalTier> {
    val counted = counted(records)
    val tiers = linkedMapOf<Medal, MedalTier>()
    // The group "Por partida perfecta": one medal per level, for a game of that level with the minimum of moves and no
    // hint. The metal is the fixed one of the medal.
    for (r in counted) perfectMedalOf(r)?.let { tiers[it] = it.tier!! }

    fun reached(value: Int, vararg steps: Pair<Int, Medal>) = steps.filter { value >= it.first }.forEach { tiers[it.second] = it.second.tier!! }
    // "Primera partida": the metal is the level of the first counted game.
    counted.firstOrNull()?.let { tiers[Medal.GAMES_1] = tierOfLevel(it.level) }
    reached(counted.size, 10 to Medal.GAMES_10, 50 to Medal.GAMES_50)
    reached(
        counted.sumOf { it.threeStarChallenges },
        1 to Medal.GOLD_1, 10 to Medal.GOLD_10, 50 to Medal.GOLD_50, 100 to Medal.GOLD_100,
    )
    reached(counted.sumOf { it.stars }, 50 to Medal.STARS_50, 100 to Medal.STARS_100, 250 to Medal.STARS_250)

    // A daily challenge counts for the day of its date, and only if it was finished that day (dailyOnDay is not false).
    val days = counted.filter { it.dailyOnDay != false }.mapNotNull { DailyChallenge.dateOf(it.seed)?.epochDay() }.distinct().sorted()
    if (days.isNotEmpty()) tiers[Medal.DAILY_DONE] = MedalTier.BADGE
    val streak = longestStreak(days)
    reached(streak, 3 to Medal.DAILY_STREAK_3, 7 to Medal.DAILY_STREAK_7)
    return tiers
}

/** The medals of [records], without their metal. */
internal fun medalsOf(records: List<StatsRecord>): Set<Medal> = medalTiersOf(records).keys

/** The longest run of consecutive numbers in [sortedDays] (sorted, without repeats). */
private fun longestStreak(sortedDays: List<Long>): Int {
    var best = 0
    var run = 0
    for ((i, day) in sortedDays.withIndex()) {
        run = if (i > 0 && day == sortedDays[i - 1] + 1) run + 1 else 1
        best = maxOf(best, run)
    }
    return best
}
