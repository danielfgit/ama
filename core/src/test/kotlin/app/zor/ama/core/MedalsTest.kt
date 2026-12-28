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
    fun `GUIA 10-11 a perfect 4x4 game with pawns adds its two marks`() {
        val plain = record(level = Difficulty.HARD)
        val large = record(level = Difficulty.HARD).copy(boardSize = 4, pawns = true)
        val s = stats(plain, large)
        assertEquals(mapOf(Medal.PERFECT_HARD to listOf(MedalMark.LARGE, MedalMark.PAWN)), s.medalMarks)
        // The marks came after the medal was earned: they are new marks, not a new medal.
        assertTrue(Medal.PERFECT_HARD !in s.medalsEarnedBy(large.gameId))
        assertEquals(mapOf(Medal.PERFECT_HARD to listOf(MedalMark.LARGE, MedalMark.PAWN)), s.medalMarksEarnedBy(large.gameId))
        assertEquals(emptyMap(), s.medalMarksEarnedBy(plain.gameId))
        assertEquals(listOf("4x4", "Peón"), MedalMark.entries.map { it.title })
    }

    @Test
    fun `GUIA 10-11 a new medal shows its marks in its own notice and not again in the notice of marks`() {
        // The first perfect game on 4x4 earns the medal and its mark at once: only the medal notice shows it.
        val first = record(level = Difficulty.HARD).copy(boardSize = 4)
        val s1 = stats(first)
        assertEquals(setOf(Medal.PERFECT_HARD), s1.medalsEarnedBy(first.gameId).intersect(setOf(Medal.PERFECT_HARD)))
        assertEquals(mapOf(Medal.PERFECT_HARD to listOf(MedalMark.LARGE)), s1.medalMarksEarnedBy(first.gameId))
        assertEquals(emptyMap(), s1.medalMarksOfOlderMedalsEarnedBy(first.gameId))
        // A later game adds a mark to a medal that was already earned: the notice of marks shows it.
        val plain = record(level = Difficulty.HARD)
        val large = record(level = Difficulty.HARD).copy(boardSize = 4, pawns = true)
        val s2 = stats(plain, large)
        assertEquals(mapOf(Medal.PERFECT_HARD to listOf(MedalMark.LARGE, MedalMark.PAWN)), s2.medalMarksOfOlderMedalsEarnedBy(large.gameId))
        assertEquals(emptyMap(), s2.medalMarksOfOlderMedalsEarnedBy(plain.gameId))
        assertEquals(emptyMap(), s2.medalMarksOfOlderMedalsEarnedBy("no-such-game"))
    }

    @Test
    fun `GUIA 10-11 marks only come from games that earn the medal`() {
        val large = record(level = Difficulty.EASY).copy(boardSize = 4)
        // Not perfect, with a hint, lost, repeated or from before version 3.0: no mark.
        for (r in listOf(large.copy(totalMoves = 37), large.copy(hints = 1), large.copy(lost = true), large.copy(repeated = true), record(level = Difficulty.EASY))) {
            assertEquals(emptyMap(), stats(r).medalMarks, "$r")
        }
        // A new medal has its marks at once, only on its own level.
        assertEquals(mapOf(Medal.PERFECT_EASY to listOf(MedalMark.LARGE)), stats(large).medalMarks)
        // 6 pieces have no mark, and count for the medals.
        val six = record(level = Difficulty.NORMAL).copy(pieceCount = 6)
        assertTrue(Medal.PERFECT_NORMAL in stats(six).medals)
        assertEquals(emptyMap(), stats(six).medalMarks)
    }

    @Test
    fun `GUIA 10-11 a finished game records its size, pieces and pawns`() {
        val config = Settings(boardSize = 4, pawns = true).newGameConfig()
        var seed = 1L
        while (PieceType.PAWN !in GameGenerator.generate(seed, config).pieces) seed++
        val session = GameSession.start(GameGenerator.generate(seed, config))
        while (session.status != GameStatus.FINISHED) {
            while (session.status == GameStatus.PLAYING) {
                val move = Solver.solve(session.board, session.challenge.target)!!.moves.first()
                session.play(move.from, move.to)
            }
            session.next()
        }
        val record = StatsRecord.of("x", session.toSaved(), 1L)!!
        assertEquals(Triple(4, 5, true), Triple(record.boardSize, record.pieceCount, record.pawns))
        assertEquals(true, record.levelPack)
        val read = StatsFormat.decode(StatsFormat.encode(Statistics(listOf(record))))
        assertEquals(mapOf(Medal.PERFECT_EASY to listOf(MedalMark.LARGE, MedalMark.PAWN)), read.medalMarks)
    }

    @Test
    fun `GUIA 10-11 no records, no medals`() {
        assertEquals(emptySet(), Statistics().medals)
    }

    private val perfectMedals = mapOf(
        Difficulty.EASY to Medal.PERFECT_EASY, Difficulty.NORMAL to Medal.PERFECT_NORMAL,
        Difficulty.HARD to Medal.PERFECT_HARD, Difficulty.EXPERT to Medal.PERFECT_EXPERT,
    )
    private val perfectMedalSet = perfectMedals.values.toSet()

    @Test
    fun `GUIA 10-11 a perfect game of a level earns the medal of that level only`() {
        for ((level, medal) in perfectMedals) {
            assertEquals(setOf(medal), stats(record(extra = 0, hints = 0, level = level)).medals.intersect(perfectMedalSet), "$level")
        }
    }

    @Test
    fun `GUIA 10-11 a game with a hint or an extra move gives no perfect medal`() {
        assertEquals(emptySet(), stats(record(extra = 0, hints = 1, level = Difficulty.HARD)).medals.intersect(perfectMedalSet))
        assertEquals(emptySet(), stats(record(extra = 1, hints = 0, level = Difficulty.HARD)).medals.intersect(perfectMedalSet))
        assertEquals(emptySet(), stats(record(extra = 3, hints = 0)).medals.intersect(perfectMedalSet), "no Casi perfecta any more")
    }

    @Test
    fun `GUIA 10-11 a perfect game of an easier level does not give the medal of a harder one`() {
        val s = stats(record(extra = 0, level = Difficulty.EASY), record(extra = 0, level = Difficulty.NORMAL))
        assertEquals(setOf(Medal.PERFECT_EASY, Medal.PERFECT_NORMAL), s.medals.intersect(perfectMedalSet))
    }

    @Test
    fun `GUIA 10-11 a game of unknown level counts as Facil for the perfect medal`() {
        assertEquals(setOf(Medal.PERFECT_EASY), stats(record(extra = 0, level = null)).medals.intersect(perfectMedalSet))
    }

    @Test
    fun `GUIA 10-11 the perfect medals have the fixed metal of their level`() {
        val tiers = stats(*Difficulty.entries.map { record(extra = 0, level = it) }.toTypedArray()).medalTiers
        assertEquals(MedalTier.BRONZE, tiers[Medal.PERFECT_EASY])
        assertEquals(MedalTier.SILVER, tiers[Medal.PERFECT_NORMAL])
        assertEquals(MedalTier.GOLD, tiers[Medal.PERFECT_HARD])
        assertEquals(MedalTier.PLATINUM, tiers[Medal.PERFECT_EXPERT])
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
            setOf(Medal.PERFECT_EASY, Medal.GOLD_1),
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
            MedalTier.BRONZE to setOf(Medal.PERFECT_EASY),
            MedalTier.SILVER to setOf(Medal.PERFECT_NORMAL, Medal.GAMES_10, Medal.STARS_50, Medal.DAILY_STREAK_3),
            MedalTier.GOLD to setOf(Medal.PERFECT_HARD, Medal.GAMES_50, Medal.GOLD_1, Medal.GOLD_10, Medal.STARS_100, Medal.DAILY_STREAK_7),
            MedalTier.PLATINUM to setOf(Medal.PERFECT_EXPERT, Medal.GOLD_50, Medal.STARS_250),
            MedalTier.DIAMOND to setOf(Medal.GOLD_100),
            MedalTier.BADGE to setOf(Medal.DAILY_DONE),
        )
        assertEquals(expected, Medal.entries.filter { !it.byLevel }.groupBy { it.tier!! }.mapValues { it.value.toSet() })
        assertEquals(setOf(Medal.GAMES_1), Medal.entries.filter { it.byLevel }.toSet())
    }

    @Test
    fun `GUIA 10-11 the group of the games is called Por partida perfecta`() {
        assertEquals("Por partida perfecta", MedalGroup.GAME.title)
    }

    @Test
    fun `GUIA 10-11 Primera partida has the metal of the level of the first game`() {
        val levels = listOf(MedalTier.BRONZE to Difficulty.EASY, MedalTier.SILVER to Difficulty.NORMAL, MedalTier.GOLD to Difficulty.HARD, MedalTier.DIAMOND to Difficulty.EXPERT)
        for ((tier, level) in levels) assertEquals(tier, stats(record(extra = 0, level = level)).medalTiers[Medal.GAMES_1], "$level")
        val s = stats(record(extra = 9, hints = 1, level = Difficulty.NORMAL), record(extra = 0, level = Difficulty.EXPERT))
        assertEquals(MedalTier.SILVER, s.medalTiers[Medal.GAMES_1], "the first game was Normal")
        assertEquals(MedalTier.BRONZE, stats(record(level = null)).medalTiers[Medal.GAMES_1], "unknown level is Facil")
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

    @Test
    fun `GUIA 10-11 a repeated game or a received challenge gives no medal`() {
        val again = record(extra = 0).copy(repeated = true)
        assertEquals(emptySet(), stats(again).medals)
        assertTrue(Medal.GAMES_1 in stats(again.copy(repeated = false)).medals)
        assertTrue(Medal.GAMES_1 in stats(again.copy(repeated = null)).medals, "a record without repeated counts")
    }
}
