package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 21: statistics, in a file apart from the games. */
class StatisticsTest {
    @Test
    fun `GUIA 10-21 there are 3 best games for each board size`() {
        val small = (1..4).map { record("s$it", extra = it) }
        val large = (1..4).map { record("l$it", extra = 5 - it).copy(boardSize = 4) }
        val stats = Statistics(small + large)
        assertEquals(listOf("s1", "s2", "s3"), stats.best(3).map { it.gameId })
        assertEquals(listOf("l4", "l3", "l2"), stats.best(4).map { it.gameId })
        assertEquals(listOf(3, 4), stats.bestBySize.keys.toList())
        // A size with no games has no list.
        assertEquals(listOf(3), Statistics(small).bestBySize.keys.toList())
        assertEquals(emptyMap(), Statistics().bestBySize)
    }

    private fun session(seed: Long) = GameSession.start(GameGenerator.generate(seed))

    /** Solves every challenge with the moves of a shortest solution, by hand: 3 stars each. */
    private fun GameSession.solveByHand() {
        repeat(game.challenges.size) {
            for (move in Solver.solve(board, challenge.target)!!.moves) play(move.from, move.to)
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
    }

    /** Solves every challenge with hints: the minimum of moves, but 2 stars at most. */
    private fun GameSession.solveWithHints() {
        repeat(game.challenges.size) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
    }

    private fun record(id: String, extra: Int, hints: Int = 0, at: Long = 1000L, min: Int = 36) = StatsRecord(
        gameId = id, seed = 1L, challenges = 7, totalMoves = min + extra, totalMinMoves = min, hints = hints,
        stars = 14, threeStarChallenges = 3, finishedAtMillis = at,
    )

    @Test
    fun `GUIA 10-21 a record of a finished game copies its summary`() {
        val s = session(1L).also { it.solveByHand() }
        val summary = s.summary
        val r = assertNotNull(StatsRecord.of("p-1-1111", s.toSaved(), 5_000L))
        assertEquals("p-1-1111", r.gameId)
        assertEquals(1L, r.seed)
        assertEquals(7, r.challenges)
        assertEquals(summary.totalMoves, r.totalMoves)
        assertEquals(summary.totalMinMoves, r.totalMinMoves)
        assertEquals(0, r.hints)
        assertEquals(summary.totalStars, r.stars)
        assertEquals(7, r.threeStarChallenges, "by hand and with the minimum: 3 stars in every challenge")
        assertEquals(5_000L, r.finishedAtMillis)
        assertEquals(0, r.extraMoves)
    }

    @Test
    fun `GUIA 10-21 retos en el minimo are the challenges with 3 stars, so a hint takes them away`() {
        val s = session(1L).also { it.solveWithHints() }
        val r = assertNotNull(StatsRecord.of("p-1-1111", s.toSaved(), 1L))
        assertEquals(0, r.threeStarChallenges)
        assertEquals(s.summary.totalHints, r.hints)
        assertEquals(0, r.extraMoves, "hints give the minimum of moves, but the hints stay apart")
    }

    @Test
    fun `GUIA 10-21 a game that is not finished has no record`() {
        assertNull(StatsRecord.of("p-1-1111", session(1L).toSaved(), 1L))
        val s = session(1L)
        repeat(s.challenge.minMoves) { s.hint() }
        assertNull(StatsRecord.of("p-1-1111", s.toSaved(), 1L), "one challenge solved is not a finished game")
    }

    @Test
    fun `GUIA 10-21 the same game finished twice counts once`() {
        val first = record("p-1-1111", extra = 2)
        val stats = Statistics().add(first).add(record("p-1-1111", extra = 0))
        assertEquals(listOf(first), stats.records)
        assertEquals(1, stats.gamesFinished)
        val same = Statistics(listOf(first))
        assertSame(same, same.add(first), "nothing changes")
    }

    @Test
    fun `GUIA 10-21 the best games have the fewest extra moves, not the lowest total`() {
        val easy = record("easy", extra = 4, min = 28) // total 32
        val hard = record("hard", extra = 1, min = 45) // total 46, but only 1 extra
        val stats = Statistics(listOf(easy, hard))
        assertEquals(listOf("hard", "easy"), stats.best(3).map { it.gameId })
    }

    @Test
    fun `GUIA 10-21 a tie goes to the fewest hints and then to the oldest game`() {
        val a = record("a", extra = 2, hints = 3, at = 100)
        val b = record("b", extra = 2, hints = 1, at = 300)
        val c = record("c", extra = 2, hints = 1, at = 200)
        val d = record("d", extra = 5)
        assertEquals(listOf("c", "b", "a"), Statistics(listOf(a, b, c, d)).best(3).map { it.gameId })
    }

    @Test
    fun `GUIA 10-21 only the 3 best are shown`() {
        val stats = Statistics((1..10).map { record("g$it", extra = it) })
        assertEquals(listOf("g1", "g2", "g3"), stats.best(3).map { it.gameId })
        assertEquals(emptyList(), Statistics().best(3))
    }

    @Test
    fun `GUIA 10-21 the totals add up every game`() {
        val stats = Statistics(listOf(record("a", 0), record("b", 1).copy(challenges = 5, stars = 9, threeStarChallenges = 2)))
        assertEquals(2, stats.gamesFinished)
        assertEquals(12, stats.challengesSolved)
        assertEquals(5, stats.challengesAtMinimum)
        assertEquals(23, stats.stars)
        assertEquals(36, stats.maxStars)
    }

    @Test
    fun `GUIA 10-21 an empty list gives zeros`() {
        val stats = Statistics()
        assertEquals(0, stats.gamesFinished)
        assertEquals(0, stats.challengesSolved)
        assertEquals(0, stats.stars)
        assertEquals(0, stats.maxStars)
    }

    @Test
    fun `GUIA 10-21 the statistics survive writing and reading`() {
        val stats = Statistics(listOf(record("a", 0, at = 1L), record("b", 3, hints = 2, at = 2L)))
        assertEquals(stats, StatsFormat.decode(StatsFormat.encode(stats)))
        assertEquals(Statistics(), StatsFormat.decode(StatsFormat.encode(Statistics())))
    }

    @Test
    fun `GUIA 10-21 the file ignores what it does not know and never fails`() {
        val text = StatsFormat.encode(Statistics(listOf(record("a", 0))))
        val withExtra = text.replace("\"records\"", "\"future\": 7, \"records\"")
        assertEquals(1, StatsFormat.decode(withExtra).records.size)
        assertEquals(Statistics(), StatsFormat.decode("not json"))
        assertEquals(Statistics(), StatsFormat.decode(""))
        assertEquals(Statistics(), StatsFormat.decode("""{"records": [{"gameId": 3}]}"""))
        assertEquals(Statistics(), StatsFormat.decode("{}"))
    }

    @Test
    fun `a level this version does not know does not erase the statistics`() {
        val text = StatsFormat.encode(Statistics(listOf(record("a", 0), record("b", 1))))
        assertTrue("\"level\": null" in text, "the file writes the level of a record")
        val unknown = text.replaceFirst("\"level\": null", "\"level\": \"MASTER\"")
        val stats = StatsFormat.decode(unknown)
        assertEquals(2, stats.records.size)
        assertNull(stats.records.first { it.gameId == "a" }.level)
    }

    @Test
    fun `GUIA 10-21 a file with the same game twice keeps the first`() {
        val dup = Statistics(listOf(record("a", 0, at = 1), record("a", 5, at = 2)))
        val read = StatsFormat.decode(StatsFormat.encode(dup))
        assertEquals(1, read.gamesFinished)
        assertEquals(1L, read.records.single().finishedAtMillis)
    }

    @Test
    fun `GUIA 10-21 a record knows the day when it was a daily challenge`() {
        val daily = record("a", 0).copy(seed = DailyChallenge.seed(DayDate(2026, 11, 20)))
        assertEquals(DayDate(2026, 11, 20), DailyChallenge.dateOf(daily.seed))
        assertTrue(DailyChallenge.dateOf(record("b", 0).seed) == null)
    }

    @Test
    fun `GUIA 10-11 a record says if a daily challenge was finished on the day of its date`() {
        val date = DayDate(2026, 11, 20)
        val s = GameSession.start(DailyChallenge.game(date)).also { it.solveByHand() }.toSaved()
        assertEquals(true, StatsRecord.of("a", s, 1L, finishedOn = date)?.dailyOnDay)
        assertEquals(false, StatsRecord.of("a", s, 1L, finishedOn = DayDate(2026, 11, 21))?.dailyOnDay)
        assertNull(StatsRecord.of("a", s, 1L)?.dailyOnDay, "unknown day: counts by the seed")
        // A normal game has no date, whatever the day.
        val normal = session(1L).also { it.solveByHand() }.toSaved()
        assertNull(StatsRecord.of("b", normal, 1L, finishedOn = date)?.dailyOnDay)
    }

    @Test
    fun `GUIA 10-11 the day of a record survives writing and reading, and an old file has none`() {
        val record = record("a", 0).copy(dailyOnDay = false)
        assertEquals(false, StatsFormat.decode(StatsFormat.encode(Statistics(listOf(record)))).records.single().dailyOnDay)
        val old = """{"records":[{"gameId":"x","seed":1,"challenges":7,"totalMoves":36,"totalMinMoves":36,"hints":0,"stars":21,"threeStarChallenges":7,"finishedAtMillis":1}]}"""
        assertNull(StatsFormat.decode(old).records.single().dailyOnDay)
    }

    // GUIA.md section 10, improvements 2 and 21: a game lost by time counts apart.

    private fun lostSession(): GameSession {
        val s = GameSession.start(GameGenerator.generate(1L), TimeLimit.HARD)
        s.hint()
        s.addTime(timeLimitMillis(s.challenge.minMoves, TimeLimit.HARD))
        return s
    }

    @Test
    fun `GUIA 10-2 and 21 a lost game has a record marked as lost`() {
        val s = lostSession()
        assertEquals(GameStatus.LOST, s.status)
        val r = assertNotNull(StatsRecord.of("p-1-1111", s.toSaved(), 9_000L))
        assertTrue(r.lost)
        assertEquals(9_000L, r.finishedAtMillis)
        assertEquals(7, r.challenges)
        assertFalse(assertNotNull(StatsRecord.of("p-2-2222", session(1L).also { it.solveByHand() }.toSaved(), 1L)).lost)
    }

    @Test
    fun `GUIA 10-2 and 21 lost games are counted apart and are not in the totals or the best`() {
        val lost = record("lost", extra = 0).copy(lost = true)
        val won = record("won", extra = 3)
        val stats = Statistics(listOf(lost, won))
        assertEquals(1, stats.gamesFinished)
        assertEquals(1, stats.gamesLost)
        assertEquals(listOf("won"), stats.best(3).map { it.gameId })
        assertEquals(7, stats.challengesSolved)
        assertEquals(14, stats.stars)
        assertEquals(3, stats.challengesAtMinimum)
    }

    @Test
    fun `GUIA 21 a record from version 1_4 has no lost field and is a won game`() {
        val text = """{"records": [{"gameId": "a", "seed": 1, "challenges": 7, "totalMoves": 40, "totalMinMoves": 36,
            "hints": 0, "stars": 14, "threeStarChallenges": 3, "finishedAtMillis": 5}]}"""
        val stats = StatsFormat.decode(text)
        assertEquals(1, stats.gamesFinished)
        assertEquals(0, stats.gamesLost)
    }

    @Test
    fun `GUIA 10-2 and 21 a lost game survives writing and reading and counts once`() {
        val lost = record("lost", extra = 0).copy(lost = true)
        val stats = Statistics().add(lost).add(lost)
        assertEquals(1, stats.gamesLost)
        assertEquals(stats, StatsFormat.decode(StatsFormat.encode(stats)))
    }

    private fun levelPackOf(config: GeneratorConfig, timeLimit: TimeLimit?, seed: Long = 1L, custom: Boolean = false): Boolean? {
        val s = GameSession.start(GameGenerator.generate(seed, config), timeLimit, custom = custom)
        s.solveByHand()
        return assertNotNull(StatsRecord.of("p-$seed", s.toSaved(), 5_000L)).levelPack
    }

    @Test
    fun `GUIA 10-11 and 21 a game of a level package counts for the ranking`() {
        assertEquals(true, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 7), null))
        assertEquals(true, levelPackOf(GeneratorConfig.forLevel(Difficulty.NORMAL, 7), TimeLimit.RELAXED))
        assertEquals(true, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 10), TimeLimit.NORMAL))
    }

    @Test
    fun `GUIA 10-11 and 21 a Personalizado game with other challenges or time does not count`() {
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 1), null))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 10), null))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 7), TimeLimit.NORMAL))
    }

    @Test
    fun `GUIA 10-11 a game made with Personalizado never counts, not even with the challenges and the time of its level`() {
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 7), null, custom = true))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.NORMAL, 7), TimeLimit.RELAXED, custom = true))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 10), TimeLimit.NORMAL, custom = true))
        assertEquals(true, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 7), null, custom = false))
    }

    @Test
    fun `GUIA 8 the custom field is saved only when it is true and a game played again keeps it`() {
        val custom = GameSession.start(GameGenerator.generate(1L), custom = true).toSaved()
        val text = SaveFormat.encode(custom)
        assertTrue("\"custom\":true" in text, text)
        assertEquals(custom, SaveFormat.decode(text))
        assertTrue(custom.restarted().custom)
        assertTrue(custom.asChallenge("Maica").custom)
        val plain = SaveFormat.encode(GameSession.start(GameGenerator.generate(1L)).toSaved())
        assertTrue("custom" !in plain, plain)
        assertFalse(SaveFormat.decode(plain).custom, "a save without the field is not custom")
    }

    @Test
    fun `GUIA 10-11 and 21 a daily challenge counts for the ranking`() {
        val date = DayDate(2026, 11, 20)
        val s = GameSession.start(DailyChallenge.game(date))
        s.solveByHand()
        assertEquals(true, assertNotNull(StatsRecord.of("daily", s.toSaved(), 5_000L, date)).levelPack)
    }

    @Test
    fun `GUIA 10-21 the best games leave out the ones that do not count and a record without levelPack counts`() {
        val custom = record("custom", extra = 0).copy(levelPack = false)
        val old = record("old", extra = 5)
        val pack = record("pack", extra = 2).copy(levelPack = true)
        val best = Statistics(listOf(custom, old, pack)).best(3)
        assertEquals(listOf("pack", "old"), best.map { it.gameId })
        assertEquals(3, Statistics(listOf(custom, old, pack)).gamesFinished)
    }

    @Test
    fun `GUIA 10-16 and 10-29 a date seed counts as the daily challenge only on 3x3 with 5 pieces and no pawn`() {
        val date = DayDate(2026, 11, 24)
        val seed = DailyChallenge.seed(date)
        val daily = GeneratorConfig.forLevel(Difficulty.HARD, 7)
        assertEquals(true, levelPackOf(daily, null, seed))
        // The same seed and ranges with no time limit, on another board or with another set of pieces: not the daily one.
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 7, side = BoardShape.LARGE_SIDE), null, seed), "4x4")
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 7, pieceCount = 6), null, seed), "6 pieces")
        // The option of pawns does not make the game different if no pawn is drawn, so look for a date that has one.
        val withPawns = GeneratorConfig.forLevel(Difficulty.HARD, 7, pieceTypes = GeneratorConfig.WITH_PAWNS)
        val pawnSeed = (1..28).map { DailyChallenge.seed(DayDate(2026, 11, it)) }
            .first { PieceType.PAWN in GameGenerator.generate(it, withPawns).challenges.first().start.occupied.values }
        assertEquals(false, levelPackOf(withPawns, null, pawnSeed), "pawns")
    }

    @Test
    fun `GUIA 10-11 a seed that looks like a date with another setup is not a daily challenge`() {
        val seed = DailyChallenge.seed(DayDate(2026, 11, 24))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.EASY, 1), null, seed))
        assertEquals(false, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 7), TimeLimit.NORMAL, seed))
        assertEquals(true, levelPackOf(GeneratorConfig.forLevel(Difficulty.HARD, 7), null, seed))
    }

    @Test
    fun `GUIA 10-11 a game with a seed already in the statistics, or a received challenge, is repeated`() {
        val first = session(1L).also { it.solveByHand() }.toSaved()
        assertEquals(false, StatsRecord.of("a", first, 1L)?.repeated)
        assertEquals(true, StatsRecord.of("b", first, 1L, seenSeeds = setOf(1L))?.repeated)
        assertEquals(false, StatsRecord.of("b", first, 1L, seenSeeds = setOf(2L))?.repeated)
        assertEquals(true, StatsRecord.of("c", first.copy(challengeFrom = "Maica"), 1L)?.repeated)
    }

    @Test
    fun `GUIA 10-21 a repeated game is in the totals but not in the best games`() {
        val again = record("again", extra = 0).copy(repeated = true)
        val s = Statistics(listOf(again, record("first", extra = 4)))
        assertEquals(2, s.gamesFinished)
        assertEquals(listOf("first"), s.best(3).map { it.gameId })
    }

    @Test
    fun `GUIA 10-21 the best games go by level first, then by extra moves`() {
        val easy = record("easy", extra = 0).copy(level = Difficulty.EASY)
        val expert = record("expert", extra = 2).copy(level = Difficulty.EXPERT)
        val hard = record("hard", extra = 1).copy(level = Difficulty.HARD)
        val unknown = record("unknown", extra = 0)
        assertEquals(listOf("expert", "hard", "easy"), Statistics(listOf(easy, expert, hard, unknown)).best(3).map { it.gameId })
        // A level that is not known counts as Fácil: it is below Normal.
        assertEquals(listOf("hard", "unknown"), Statistics(listOf(unknown, hard)).best(3).map { it.gameId })
    }

    @Test
    fun `GUIA 10-11 an old record without repeated counts and the field survives the file`() {
        val old = """{"records":[{"gameId":"x","seed":1,"challenges":7,"totalMoves":36,"totalMinMoves":36,"hints":0,"stars":21,"threeStarChallenges":7,"finishedAtMillis":1}]}"""
        val r = StatsFormat.decode(old).records.single()
        assertNull(r.repeated)
        assertTrue(r.countsForRanking)
        val again = record("a", 0).copy(repeated = true)
        assertEquals(true, StatsFormat.decode(StatsFormat.encode(Statistics(listOf(again)))).records.single().repeated)
    }
}
