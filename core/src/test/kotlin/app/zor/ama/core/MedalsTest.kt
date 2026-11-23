package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The medals (GUIA.md section 10, improvement 11). */
class MedalsTest {
    private var next = 0

    /** A record counted for medals. By default a normal game of 7 challenges with 21 stars, no hints, no extra moves. */
    private fun record(
        extra: Int = 0,
        hints: Int = 0,
        seed: Long = 1L,
        stars: Int = 21,
        gold: Int = 7,
        lost: Boolean = false,
        forMedals: Boolean = true,
        dailyOnDay: Boolean? = null,
        level: Difficulty? = null,
    ) = StatsRecord(
        gameId = "g${next++}", seed = seed, challenges = 7, totalMoves = 36 + extra, totalMinMoves = 36, hints = hints,
        stars = stars, threeStarChallenges = gold, finishedAtMillis = 1000L + next, lost = lost, forMedals = forMedals,
        dailyOnDay = dailyOnDay, level = level,
    )

    private fun stats(vararg records: StatsRecord) = records.fold(Statistics()) { s, r -> s.add(r) }

    private fun daily(year: Int, month: Int, day: Int, extra: Int = 5) =
        record(extra = extra, hints = 1, seed = DailyChallenge.seed(DayDate(year, month, day)))

    @Test
    fun `GUIA 10-11 no records, no medals`() {
        assertEquals(emptySet(), Statistics().medals)
    }

    @Test
    fun `GUIA 10-11 a game with no hints earns Sin pistas`() {
        assertTrue(Medal.NO_HINTS in stats(record(extra = 4)).medals)
        assertFalse(Medal.NO_HINTS in stats(record(extra = 0, hints = 1)).medals)
    }

    @Test
    fun `GUIA 10-11 Casi perfecta needs 3 extra moves at most`() {
        assertTrue(Medal.ALMOST_PERFECT in stats(record(extra = 3, hints = 0)).medals)
        assertFalse(Medal.ALMOST_PERFECT in stats(record(extra = 4)).medals)
    }

    @Test
    fun `GUIA 10-11 Casi perfecta needs no hints`() {
        assertFalse(Medal.ALMOST_PERFECT in stats(record(extra = 0, hints = 1)).medals)
        assertFalse(Medal.ALMOST_PERFECT in stats(record(extra = 3, hints = 2)).medals)
    }

    @Test
    fun `GUIA 10-11 Perfecta needs no extra moves and no hints`() {
        val perfect = stats(record(extra = 0, hints = 0)).medals
        assertTrue(Medal.PERFECT in perfect && Medal.ALMOST_PERFECT in perfect && Medal.NO_HINTS in perfect)
        assertFalse(Medal.PERFECT in stats(record(extra = 0, hints = 1)).medals)
        assertFalse(Medal.PERFECT in stats(record(extra = 1)).medals)
    }

    @Test
    fun `GUIA 10-11 games finished 1, 10 and 50`() {
        fun medalsAfter(n: Int) = stats(*Array(n) { record(extra = 9, hints = 1, stars = 0, gold = 0) }).medals
        assertEquals(emptySet(), medalsAfter(0))
        assertEquals(setOf(Medal.GAMES_1), medalsAfter(1))
        assertEquals(setOf(Medal.GAMES_1), medalsAfter(9))
        assertEquals(setOf(Medal.GAMES_1, Medal.GAMES_10), medalsAfter(10))
        assertEquals(setOf(Medal.GAMES_1, Medal.GAMES_10, Medal.GAMES_50), medalsAfter(50))
    }

    @Test
    fun `GUIA 10-11 gold challenges 1, 10, 50 and 100`() {
        fun medalsWith(gold: Int) = stats(record(extra = 9, hints = 1, stars = 0, gold = gold)).medals - Medal.GAMES_1
        assertEquals(emptySet(), medalsWith(0))
        assertEquals(setOf(Medal.GOLD_1), medalsWith(1))
        assertEquals(setOf(Medal.GOLD_1), medalsWith(9))
        assertEquals(setOf(Medal.GOLD_1, Medal.GOLD_10), medalsWith(10))
        assertEquals(setOf(Medal.GOLD_1, Medal.GOLD_10, Medal.GOLD_50), medalsWith(50))
        assertEquals(setOf(Medal.GOLD_1, Medal.GOLD_10, Medal.GOLD_50, Medal.GOLD_100), medalsWith(100))
    }

    @Test
    fun `GUIA 10-11 stars 50, 100 and 250 add up over the games`() {
        fun medalsWith(stars: Int) = stats(record(extra = 9, hints = 1, stars = stars, gold = 0)).medals - Medal.GAMES_1
        assertEquals(emptySet(), medalsWith(49))
        assertEquals(setOf(Medal.STARS_50), medalsWith(50))
        assertEquals(setOf(Medal.STARS_50, Medal.STARS_100), medalsWith(100))
        val two = stats(*Array(12) { record(extra = 9, hints = 1, stars = 21, gold = 0) }).medals
        assertTrue(Medal.STARS_250 in two, "12 games of 21 stars are 252")
    }

    @Test
    fun `GUIA 10-11 a daily challenge earns Reto del dia completado, a normal game does not`() {
        assertTrue(Medal.DAILY_DONE in stats(daily(2026, 11, 20)).medals)
        assertFalse(Medal.DAILY_DONE in stats(record()).medals)
    }

    @Test
    fun `GUIA 10-11 streak of 3 and 7 consecutive days`() {
        val three = stats(daily(2026, 11, 18), daily(2026, 11, 19), daily(2026, 11, 20)).medals
        assertTrue(Medal.DAILY_STREAK_3 in three)
        assertFalse(Medal.DAILY_STREAK_7 in three)
        val seven = stats(*Array(7) { daily(2026, 11, 14 + it) }).medals
        assertTrue(Medal.DAILY_STREAK_7 in seven)
    }

    @Test
    fun `GUIA 10-11 a daily challenge finished on another day than its date gives no daily medal`() {
        val seed = DailyChallenge.seed(DayDate(2026, 11, 11))
        // Playing again an old daily challenge, or a challenge made from it, ends on another day.
        val old = stats(record(seed = seed, dailyOnDay = false)).medals
        assertFalse(Medal.DAILY_DONE in old)
        // It is still a finished game for the other medals.
        assertTrue(Medal.GAMES_1 in old)
        val streak = stats(
            daily(2026, 11, 10), daily(2026, 11, 12), daily(2026, 11, 13),
            record(seed = seed, dailyOnDay = false),
        ).medals
        assertFalse(Medal.DAILY_STREAK_3 in streak, "the 11th was not played on the 11th, so 10, 12, 13 is not a streak")
    }

    @Test
    fun `GUIA 10-11 a daily challenge finished on its day counts, and a record without the field counts by its seed`() {
        val seed = DailyChallenge.seed(DayDate(2026, 11, 20))
        assertTrue(Medal.DAILY_DONE in stats(record(seed = seed, dailyOnDay = true)).medals)
        assertTrue(Medal.DAILY_DONE in stats(record(seed = seed, dailyOnDay = null)).medals, "records before version 2.1")
    }

    @Test
    fun `GUIA 10-11 a gap breaks the streak`() {
        val gap = stats(daily(2026, 11, 17), daily(2026, 11, 18), daily(2026, 11, 20)).medals
        assertFalse(Medal.DAILY_STREAK_3 in gap)
    }

    @Test
    fun `GUIA 10-11 the same day twice counts once`() {
        val twice = stats(daily(2026, 11, 18), daily(2026, 11, 18), daily(2026, 11, 19)).medals
        assertFalse(Medal.DAILY_STREAK_3 in twice)
    }

    @Test
    fun `GUIA 10-11 a streak crosses the end of a month and of a year`() {
        assertTrue(Medal.DAILY_STREAK_3 in stats(daily(2026, 10, 30), daily(2026, 10, 31), daily(2026, 11, 1)).medals)
        assertTrue(Medal.DAILY_STREAK_3 in stats(daily(2026, 12, 30), daily(2026, 12, 31), daily(2027, 1, 1)).medals)
        assertTrue(Medal.DAILY_STREAK_3 in stats(daily(2024, 2, 28), daily(2024, 2, 29), daily(2024, 3, 1)).medals, "leap year")
        assertTrue(Medal.DAILY_STREAK_3 in stats(daily(2026, 2, 27), daily(2026, 2, 28), daily(2026, 3, 1)).medals, "no 29 Feb in 2026")
        assertFalse(Medal.DAILY_STREAK_3 in stats(daily(2024, 2, 28), daily(2024, 3, 1), daily(2024, 3, 2)).medals, "29 Feb 2024 is a gap")
    }

    @Test
    fun `GUIA 10-11 the streak is the longest one, not the latest`() {
        val s = stats(daily(2026, 11, 1), daily(2026, 11, 2), daily(2026, 11, 3), daily(2026, 11, 10))
        assertTrue(Medal.DAILY_STREAK_3 in s.medals)
    }

    @Test
    fun `GUIA 10-11 a game lost by time gives no medals and counts for none`() {
        val lost = record(extra = 0, lost = true)
        assertEquals(emptySet(), stats(lost).medals)
        val lostDaily = record(seed = DailyChallenge.seed(DayDate(2026, 11, 19)), lost = true)
        val s = stats(daily(2026, 11, 18), lostDaily, daily(2026, 11, 20))
        assertFalse(Medal.DAILY_STREAK_3 in s.medals)
    }

    @Test
    fun `GUIA 10-11 records from before version 1-6 give no medals`() {
        assertEquals(emptySet(), stats(record(forMedals = false), record(forMedals = false, extra = 0)).medals)
        // And they do not count in the totals: 9 old games and 1 new one are 1 game, not 10.
        val mixed = stats(*Array(9) { record(forMedals = false) }, record(extra = 9, hints = 1))
        assertFalse(Medal.GAMES_10 in mixed.medals)
    }

    @Test
    fun `GUIA 10-11 medalsEarnedBy are what that game added`() {
        val first = record(extra = 9, hints = 1, gold = 0)
        val perfect = record(extra = 0)
        val s = stats(first, perfect)
        assertEquals(setOf(Medal.GAMES_1), s.medalsEarnedBy(first.gameId))
        assertEquals(
            setOf(Medal.NO_HINTS, Medal.ALMOST_PERFECT, Medal.PERFECT, Medal.GOLD_1),
            s.medalsEarnedBy(perfect.gameId),
        )
        assertEquals(emptySet(), s.medalsEarnedBy("not-there"))
    }

    @Test
    fun `GUIA 10-11 a record made now is for medals, and the file keeps the field`() {
        val s = GameSession.start(GameGenerator.generate(1L))
        repeat(s.game.challenges.size) {
            for (move in Solver.solve(s.board, s.challenge.target)!!.moves) s.play(move.from, move.to)
            if (s.status == GameStatus.CHALLENGE_SOLVED) s.next()
        }
        val r = StatsRecord.of("x", s.toSaved(), 5L)!!
        assertTrue(r.forMedals)
        assertEquals(r, StatsFormat.decode(StatsFormat.encode(Statistics(listOf(r)))).records.single())
    }

    @Test
    fun `GUIA 10-11 every medal has an id, a title, a condition and a group`() {
        val ids = Medal.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(Medal.entries.all { it.title.isNotBlank() && it.description.isNotBlank() })
        assertEquals(MedalGroup.entries.toSet(), Medal.entries.map { it.group }.toSet())
    }

    @Test
    fun `GUIA 10-11 a game outside a level package gives no medal`() {
        val custom = record(extra = 0).copy(levelPack = false)
        assertEquals(emptySet(), stats(custom).medals)
        assertTrue(Medal.GAMES_1 in stats(custom.copy(levelPack = true)).medals)
        assertTrue(Medal.GAMES_1 in stats(custom.copy(levelPack = null)).medals, "a record without levelPack counts")
    }

    @Test
    fun `GUIA 10-11 daily streak counts consecutive days once each`() {
        val s = stats(daily(2026, 11, 20), daily(2026, 11, 18), daily(2026, 11, 19), daily(2026, 11, 19))
        assertTrue(Medal.DAILY_STREAK_3 in s.medals)
        assertFalse(Medal.DAILY_STREAK_7 in s.medals)
    }

    @Test
    fun `GUIA 10-11 every medal with a fixed metal has the metal of the table`() {
        val expected = mapOf(
            MedalTier.SILVER to setOf(Medal.GAMES_10, Medal.STARS_50, Medal.DAILY_STREAK_3),
            MedalTier.GOLD to setOf(Medal.GAMES_50, Medal.GOLD_1, Medal.GOLD_10, Medal.STARS_100, Medal.DAILY_STREAK_7),
            MedalTier.PLATINUM to setOf(Medal.GOLD_50, Medal.STARS_250),
            MedalTier.DIAMOND to setOf(Medal.GOLD_100),
            MedalTier.BADGE to setOf(Medal.DAILY_DONE),
        )
        assertEquals(expected, Medal.entries.filter { !it.byLevel }.groupBy { it.tier!! }.mapValues { it.value.toSet() })
        assertEquals(
            setOf(Medal.NO_HINTS, Medal.ALMOST_PERFECT, Medal.PERFECT, Medal.GAMES_1),
            Medal.entries.filter { it.byLevel }.toSet(),
        )
    }

    @Test
    fun `GUIA 10-11 the group of the games is called Por partida perfecta`() {
        assertEquals("Por partida perfecta", MedalGroup.GAME.title)
    }

    @Test
    fun `GUIA 10-11 the metal of a perfect game is the metal of its level`() {
        val bronze = MedalTier.BRONZE to Difficulty.EASY
        val levels = listOf(bronze, MedalTier.SILVER to Difficulty.NORMAL, MedalTier.GOLD to Difficulty.HARD, MedalTier.DIAMOND to Difficulty.EXPERT)
        for ((tier, level) in levels) {
            val tiers = stats(record(extra = 0, level = level)).medalTiers
            assertEquals(tier, tiers[Medal.NO_HINTS], "Sin pistas, $level")
            assertEquals(tier, tiers[Medal.ALMOST_PERFECT], "Casi perfecta, $level")
            assertEquals(tier, tiers[Medal.PERFECT], "Perfecta, $level")
            assertEquals(tier, tiers[Medal.GAMES_1], "Primera partida, $level")
        }
    }

    @Test
    fun `GUIA 10-11 a medal won at several levels keeps the metal of the first level won`() {
        val s = stats(record(extra = 0, level = Difficulty.NORMAL), record(extra = 0, level = Difficulty.EXPERT))
        assertEquals(MedalTier.SILVER, s.medalTiers[Medal.PERFECT])
        assertEquals(MedalTier.SILVER, s.medalTiers[Medal.GAMES_1])
        // A medal first won later takes the level of that game.
        val later = stats(record(extra = 9, hints = 1, level = Difficulty.EASY), record(extra = 0, level = Difficulty.HARD))
        assertEquals(MedalTier.BRONZE, later.medalTiers[Medal.GAMES_1], "the first game was Fácil")
        assertEquals(MedalTier.GOLD, later.medalTiers[Medal.PERFECT], "the first perfect game was Difícil")
    }

    @Test
    fun `GUIA 10-11 a game of unknown level gives the metal of Facil`() {
        assertEquals(MedalTier.BRONZE, stats(record(extra = 0, level = null)).medalTiers[Medal.PERFECT])
    }

    @Test
    fun `GUIA 10-11 a record made now has the level of its ranges`() {
        val s = GameSession.start(GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.NORMAL, 7)))
        repeat(s.game.challenges.size) {
            for (move in Solver.solve(s.board, s.challenge.target)!!.moves) s.play(move.from, move.to)
            if (s.status == GameStatus.CHALLENGE_SOLVED) s.next()
        }
        assertEquals(Difficulty.NORMAL, StatsRecord.of("x", s.toSaved(), 5L)!!.level)
    }

    @Test
    fun `GUIA 10-11 the metals have their Spanish names in order of difficulty, then the badge`() {
        assertEquals(listOf("Bronce", "Plata", "Oro", "Platino", "Diamante", "Insignia"), MedalTier.entries.map { it.title })
    }
}
