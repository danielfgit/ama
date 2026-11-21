package app.zor.ama.core

/** The groups of medals, in the order of the Medallas screen. */
enum class MedalGroup(val title: String) {
    GAME("Por partida"),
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
 * the Medallas screen shows it. [tier] is its metal, by difficulty.
 */
enum class Medal(val id: String, val group: MedalGroup, val tier: MedalTier, val title: String, val description: String) {
    NO_HINTS("no-hints", MedalGroup.GAME, MedalTier.BRONZE, "Sin pistas", "Termina una partida sin usar ninguna pista"),
    ALMOST_PERFECT("almost-perfect", MedalGroup.GAME, MedalTier.BRONZE, "Casi perfecta", "Termina una partida con 3 jugadas de más como máximo"),
    PERFECT("perfect", MedalGroup.GAME, MedalTier.PLATINUM, "Perfecta", "Termina una partida con el mínimo de jugadas y sin pistas"),

    GAMES_1("games-1", MedalGroup.TOTAL, MedalTier.BRONZE, "Primera partida", "Termina 1 partida"),
    GAMES_10("games-10", MedalGroup.TOTAL, MedalTier.SILVER, "10 partidas", "Termina 10 partidas"),
    GAMES_50("games-50", MedalGroup.TOTAL, MedalTier.GOLD, "50 partidas", "Termina 50 partidas"),
    GOLD_1("gold-1", MedalGroup.TOTAL, MedalTier.GOLD, "Primer reto de oro", "Resuelve 1 reto con 3 estrellas"),
    GOLD_10("gold-10", MedalGroup.TOTAL, MedalTier.GOLD, "10 retos de oro", "Resuelve 10 retos con 3 estrellas"),
    GOLD_50("gold-50", MedalGroup.TOTAL, MedalTier.PLATINUM, "50 retos de oro", "Resuelve 50 retos con 3 estrellas"),
    GOLD_100("gold-100", MedalGroup.TOTAL, MedalTier.DIAMOND, "100 retos de oro", "Resuelve 100 retos con 3 estrellas"),
    STARS_50("stars-50", MedalGroup.TOTAL, MedalTier.BRONZE, "50 estrellas", "Suma 50 estrellas"),
    STARS_100("stars-100", MedalGroup.TOTAL, MedalTier.SILVER, "100 estrellas", "Suma 100 estrellas"),
    STARS_250("stars-250", MedalGroup.TOTAL, MedalTier.PLATINUM, "250 estrellas", "Suma 250 estrellas"),

    DAILY_DONE("daily-done", MedalGroup.DAILY, MedalTier.BADGE, "Reto del día completado", "Termina un reto del día"),
    DAILY_STREAK_3("daily-streak-3", MedalGroup.DAILY, MedalTier.SILVER, "Racha de 3 días", "Termina el reto del día 3 días seguidos"),
    DAILY_STREAK_7("daily-streak-7", MedalGroup.DAILY, MedalTier.PLATINUM, "Racha de 7 días", "Termina el reto del día 7 días seguidos"),
}

/** Most extra moves of [Medal.ALMOST_PERFECT]. */
internal const val ALMOST_PERFECT_EXTRA_MOVES = 3

/**
 * The medals of [records] (GUIA.md section 10, improvement 11). Only the games that were won and finished from version
 * 1.6 count ([StatsRecord.forMedals]): older records and games lost by time give no medal and add to none.
 */
internal fun medalsOf(records: List<StatsRecord>): Set<Medal> {
    val counted = records.filter { it.forMedals && !it.lost && it.countsForRanking }
    val medals = mutableSetOf<Medal>()
    if (counted.any { it.hints == 0 }) medals += Medal.NO_HINTS
    if (counted.any { it.extraMoves <= ALMOST_PERFECT_EXTRA_MOVES }) medals += Medal.ALMOST_PERFECT
    if (counted.any { it.extraMoves == 0 && it.hints == 0 }) medals += Medal.PERFECT

    fun reached(value: Int, vararg steps: Pair<Int, Medal>) = steps.filter { value >= it.first }.forEach { medals += it.second }
    reached(counted.size, 1 to Medal.GAMES_1, 10 to Medal.GAMES_10, 50 to Medal.GAMES_50)
    reached(
        counted.sumOf { it.threeStarChallenges },
        1 to Medal.GOLD_1, 10 to Medal.GOLD_10, 50 to Medal.GOLD_50, 100 to Medal.GOLD_100,
    )
    reached(counted.sumOf { it.stars }, 50 to Medal.STARS_50, 100 to Medal.STARS_100, 250 to Medal.STARS_250)

    // A daily challenge counts for the day of its date, and only if it was finished that day (dailyOnDay is not false).
    val days = counted.filter { it.dailyOnDay != false }.mapNotNull { DailyChallenge.dateOf(it.seed)?.epochDay() }.distinct().sorted()
    if (days.isNotEmpty()) medals += Medal.DAILY_DONE
    val streak = longestStreak(days)
    reached(streak, 3 to Medal.DAILY_STREAK_3, 7 to Medal.DAILY_STREAK_7)
    return medals
}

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
