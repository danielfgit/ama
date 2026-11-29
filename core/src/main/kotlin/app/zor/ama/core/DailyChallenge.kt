package app.zor.ama.core

import kotlin.random.Random

/** A calendar day (GUIA.md section 10, improvement 16). The year goes from 2000 to 2999, so a seed can hold it. */
data class DayDate(val year: Int, val month: Int, val day: Int) {
    init {
        require(year in FIRST_YEAR..LAST_YEAR) { "Year $year is outside $FIRST_YEAR..$LAST_YEAR" }
        require(month in 1..12) { "Month $month does not exist" }
        require(day in 1..daysInMonth(year, month)) { "Day $day does not exist in $month of $year" }
    }

    /** Day-month-year with two digits, as the players read it: `20-11-2026`. */
    override fun toString(): String = "${day.toString().padStart(2, '0')}-${month.toString().padStart(2, '0')}-$year"

    /** Days since 1970-01-01, to tell whether two dates are consecutive (days from civil, proleptic Gregorian). */
    internal fun epochDay(): Long {
        val y = if (month <= 2) year - 1L else year.toLong()
        val era = y / 400
        val yoe = y - era * 400
        val doy = (153 * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }

    companion object {
        const val FIRST_YEAR = 2000
        const val LAST_YEAR = 2999

        private fun daysInMonth(year: Int, month: Int): Int = when (month) {
            2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }
}

/**
 * The daily challenge (GUIA.md section 10, improvement 16): every player gets the same game on the same day, with no
 * network. The seed is the date as a number, `year * 10000 + month * 100 + day`, so 20-11-2026 is `20261120`. The game
 * always has 7 challenges of the hard level, no pawns and no time limit (improvement 28): the options of the player do not
 * change it. Up to version 1.6 it was the easy level, so the daily games of 2.0 differ from those of 1.6.
 */
object DailyChallenge {
    /** The seed of [date]. */
    fun seed(date: DayDate): Long = date.year * 10_000L + date.month * 100L + date.day

    /** The date that [seed] spells, or null if the seed is not a date. A game with such a seed is a daily challenge. */
    fun dateOf(seed: Long): DayDate? {
        if (seed < seed(DayDate(DayDate.FIRST_YEAR, 1, 1)) || seed > seed(DayDate(DayDate.LAST_YEAR, 12, 31))) return null
        val year = (seed / 10_000L).toInt()
        val month = (seed / 100L % 100L).toInt()
        val day = (seed % 100L).toInt()
        return try { DayDate(year, month, day) } catch (e: IllegalArgumentException) { null }
    }

    /** The game of [date]: always the same, with 7 challenges of the hard level. */
    fun game(date: DayDate): Game = GameGenerator.generate(seed(date), DAILY_CONFIG)

    private val DAILY_CONFIG = GeneratorConfig.forLevel(Difficulty.HARD, 7)

    /** True if [ranges] and [timeLimit] are the setup of a daily challenge: 7 hard challenges and no time limit. */
    internal fun isDailySetup(ranges: List<IntRange>, timeLimit: TimeLimit?): Boolean =
        ranges == DAILY_CONFIG.ranges && timeLimit == null

    /**
     * A seed for a normal game. A seed that looks like a date is drawn again, so a daily challenge is known by its
     * seed alone (GUIA.md section 10, improvement 16). [next] gives the random numbers.
     */
    fun randomSeed(next: () -> Long = { Random.nextLong() }): Long {
        while (true) {
            val seed = next()
            if (dateOf(seed) == null) return seed
        }
    }
}
