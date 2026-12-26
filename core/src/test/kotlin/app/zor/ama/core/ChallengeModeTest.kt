package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8 (player and challenge) and section 10, improvement 5: the challenge mode. */
class ChallengeModeTest {
    @Test
    fun `GUIA 10-5 games on different boards are not compared`() {
        fun finished(shape: BoardShape): SavedGame {
            val start = Board.parse("Ta1 Rc3 Dc1 Ac2 Cb3", shape)
            val target = Board.parse("Ta2 Rc3 Dc1 Ac2 Cb3", shape)
            return SavedGame(
                generatorVersion = 1, seed = 1, ranges = listOf(1..2), color = PieceColor.WHITE, firstBoard = start,
                targets = listOf(target), minMoves = listOf(1), currentChallenge = 1, board = target,
                history = listOf(listOf(HistoryEvent.Play(Move.parse("a1-a2")))), timesMillis = listOf(0L),
            )
        }
        assertNotNull(compare(finished(BoardShape.LARGE), finished(BoardShape.LARGE)))
        assertNull(compare(finished(BoardShape.SMALL), finished(BoardShape.LARGE)))
    }

    private val game = GameGenerator.generate(7L, GeneratorConfig.forChallenges(3))

    /** Solves the whole game. With [detour], the first challenge starts with one move that is not on a shortest path. */
    private fun finished(player: String?, detour: Boolean = false, hints: Boolean = false, millis: Long = 0L, from: SavedGame = SavedGame.start(game, player = player)): SavedGame {
        val session = GameSession.resume(from)
        for (n in 1..game.challenges.size) {
            val challenge = session.challenge
            // The time must be added while the challenge is in play.
            session.addTime(millis)
            if (detour && n == 1) {
                val wrong = challenge.start.successorsWithMoves().first { (_, board) -> Solver.solve(board, challenge.target)!!.moves.size >= challenge.minMoves }.first
                session.play(wrong.from, wrong.to)
            }
            if (hints) while (session.board != challenge.target) session.hint()
            else for (move in Solver.solve(session.board, challenge.target)!!.moves) session.play(move.from, move.to)
            if (n < game.challenges.size) session.next()
        }
        assertEquals(GameStatus.FINISHED, session.status)
        return session.toSaved()
    }

    @Test
    fun `GUIA 8 a game has no player and no challenger unless they are set`() {
        val saved = SavedGame.start(game)
        assertNull(saved.player)
        assertNull(saved.challengeFrom)
        assertEquals("Maica", SavedGame.start(game, player = "Maica").player)
        assertEquals("Maica", GameSession.start(game, player = "Maica").toSaved().player)
    }

    @Test
    fun `GUIA 8 the player and the challenger survive writing and reading`() {
        val saved = SavedGame.start(game, player = "Maica").copy(challengeFrom = "Ángel")
        val text = SaveFormat.encode(saved)
        assertTrue("\"player\"" in text && "\"challengeFrom\"" in text)
        assertEquals(saved, SaveFormat.decode(text))
        assertEquals(game, SaveFormat.restore(SaveFormat.decode(text)))
    }

    @Test
    fun `GUIA 8 a save without the new fields still loads`() {
        val text = SaveFormat.encode(SavedGame.start(game))
        assertTrue("player" !in text && "challengeFrom" !in text, "an absent name is not written")
        val saved = SaveFormat.decode(text)
        assertNull(saved.player)
        assertNull(saved.challengeFrom)
    }

    @Test
    fun `GUIA 10-25 a name read from a file is cleaned, and an empty one is no name`() {
        val text = SaveFormat.encode(SavedGame.start(game))
        fun withField(field: String, value: String) = text.replaceFirst("{", "{\"$field\": \"$value\",")
        // The old rule allowed 20 characters and symbols: the game still opens, with the name cleaned.
        assertEquals("X" + "x".repeat(Settings.NAME_MAX - 1), SaveFormat.decode(withField("player", "x".repeat(20))).player)
        assertEquals("Maica1", SaveFormat.decode(withField("challengeFrom", "maica <1>")).challengeFrom)
        assertEquals(null, SaveFormat.decode(withField("player", "   ")).player)
        assertEquals(null, SaveFormat.decode(withField("player", "<>!")).player)
        // The save itself refuses a name that is not clean. Only the start of a game cleans the name it is given.
        assertFailsWith<IllegalArgumentException> { SavedGame.start(game).copy(player = "") }
        assertFailsWith<IllegalArgumentException> { SavedGame.start(game).copy(player = "x".repeat(21)) }
        assertFailsWith<IllegalArgumentException> { SavedGame.start(game).copy(player = "maica") }
    }

    @Test
    fun `GUIA 10-5 a challenge is the same game from challenge 1 with the name of who sends it`() {
        val played = finished("Maica")
        val challenge = played.asChallenge("  Maica  ")
        assertEquals(played.firstBoard, challenge.firstBoard)
        assertEquals(played.targets, challenge.targets)
        assertEquals(played.minMoves, challenge.minMoves)
        assertEquals(played.seed, challenge.seed)
        assertEquals(1, challenge.currentChallenge)
        assertEquals(listOf(emptyList()), challenge.history)
        assertEquals(listOf(0L), challenge.timesMillis)
        assertEquals(GameStatus.PLAYING, challenge.status)
        assertEquals("Maica", challenge.challengeFrom)
        assertNull(challenge.player, "who opens it writes their own name")
        // It is a valid save: it can be written, read and restored.
        assertEquals(game, SaveFormat.restore(SaveFormat.decode(SaveFormat.encode(challenge))))
    }

    @Test
    fun `GUIA 10-5 a challenge keeps the time limit of the original and drops a loss by time`() {
        val limited = SavedGame.start(game, TimeLimit.RELAXED, "Maica")
        assertEquals(TimeLimit.RELAXED, limited.asChallenge("Maica").timeLimit)
        val lost = limited.copy(lostByTime = true, timesMillis = listOf(timeLimitMillis(limited.minMoves[0], TimeLimit.RELAXED)))
        val challenge = lost.asChallenge("Maica")
        assertEquals(GameStatus.PLAYING, challenge.status)
        assertEquals(false, challenge.lostByTime)
    }

    @Test
    fun `GUIA 10-5 a challenge needs a name`() {
        assertFailsWith<IllegalArgumentException> { finished("Maica").asChallenge("   ") }
        assertFailsWith<IllegalArgumentException> { finished("Maica").asChallenge("") }
    }

    @Test
    fun `GUIA 10-25 the name of a challenge is cleaned and cut at 10 characters`() {
        assertEquals("X" + "x".repeat(9), finished("Maica").asChallenge("x".repeat(30)).challengeFrom)
    }

    @Test
    fun `GUIA 4 playing again is the same game from challenge 1 and keeps the names`() {
        val played = finished("Maica").copy(challengeFrom = "Ángel")
        val again = played.restarted()
        assertEquals(1, again.currentChallenge)
        assertEquals(played.targets, again.targets)
        assertEquals(played.firstBoard, again.firstBoard)
        assertEquals("Maica", again.player)
        assertEquals("Ángel", again.challengeFrom)
        assertEquals(listOf(emptyList()), again.history)
    }

    @Test
    fun `GUIA 10-5 who opens a challenge writes their name once`() {
        val session = GameSession.resume(finished("Maica").asChallenge("Maica"))
        assertEquals(true, session.claimPlayer("  Ángel "))
        assertEquals("Ángel", session.toSaved().player)
        // A name that is already there stays; an empty name is nothing.
        assertEquals(false, session.claimPlayer("Otro"))
        assertEquals("Ángel", session.toSaved().player)
        val another = GameSession.start(game)
        assertEquals(false, another.claimPlayer("   "))
        assertNull(another.toSaved().player)
    }

    @Test
    fun `GUIA 8 only a challenge that is not played yet takes the name of who opens it`() {
        // A challenge that came back played by someone without a name keeps that: the challenger does not take it.
        val played = GameSession.resume(finished(null, from = SavedGame.start(game).copy(challengeFrom = "Maica")))
        assertNull(played.toSaved().player)
        assertEquals(false, played.claimPlayer("Maica"))
        assertNull(played.toSaved().player)
        // A challenge with one move played is not unplayed either.
        val started = GameSession.resume(SavedGame.start(game).copy(challengeFrom = "Maica"))
        val move = Solver.solve(started.board, started.challenge.target)!!.moves.first()
        started.play(move.from, move.to)
        assertEquals(false, started.claimPlayer("Ángel"))
        // A normal game is not a challenge, so nobody claims it.
        assertEquals(false, GameSession.start(game).claimPlayer("Ángel"))
        // An unplayed challenge is claimed.
        assertEquals(true, GameSession.resume(SavedGame.start(game).copy(challengeFrom = "Maica")).claimPlayer("Ángel"))
    }

    @Test
    fun `GUIA 8 the name of the player of a new game is cleaned like a name of the settings`() {
        assertNull(SavedGame.start(game, player = "   ").player)
        assertNull(GameSession.start(game, player = "").toSaved().player)
        assertEquals("X" + "x".repeat(9), GameSession.start(game, player = "x".repeat(25)).toSaved().player)
        assertEquals("Maica", SavedGame.start(game, player = "  Maica ").player)
    }

    // Comparison (GUIA.md section 10, improvement 5).

    @Test
    fun `GUIA 10-5 fewer moves win, with a row for every challenge`() {
        val maica = finished("Maica")
        val angel = finished("Ángel", detour = true)
        val comparison = compare(maica, angel)!!
        assertEquals("Maica", comparison.firstName)
        assertEquals("Ángel", comparison.secondName)
        assertEquals(3, comparison.rows.size)
        assertEquals(Side.FIRST, comparison.winner)
        assertEquals(Side.FIRST, comparison.rows[0].winner)
        assertEquals(Side.TIE, comparison.rows[1].winner)
        assertEquals(maica.summary.totalMoves, comparison.first.totalMoves)
        assertEquals(angel.summary.totalMoves, comparison.second.totalMoves)
        assertTrue(comparison.second.totalMoves > comparison.first.totalMoves)
        // The other way round the other one wins.
        assertEquals(Side.SECOND, compare(angel, maica)!!.winner)
    }

    @Test
    fun `GUIA 10-5 with the same moves, fewer hints win`() {
        val clean = finished("Maica")
        val hinted = finished("Ángel", hints = true)
        assertEquals(clean.summary.totalMoves, hinted.summary.totalMoves)
        assertEquals(Side.FIRST, compare(clean, hinted)!!.winner)
        assertEquals(Side.SECOND, compare(hinted, clean)!!.winner)
        assertEquals(Side.FIRST, compare(clean, hinted)!!.rows[0].winner)
    }

    @Test
    fun `GUIA 10-5 with the same moves and hints, less time wins and then it is a tie`() {
        val fast = finished("Maica", millis = 1_000)
        val slow = finished("Ángel", millis = 5_000)
        assertEquals(Side.FIRST, compare(fast, slow)!!.winner)
        assertEquals(Side.SECOND, compare(slow, fast)!!.winner)
        val same = compare(fast, finished("Ángel", millis = 1_000))!!
        assertEquals(Side.TIE, same.winner)
        assertTrue(same.rows.all { it.winner == Side.TIE })
    }

    @Test
    fun `GUIA 10-5 a player without a name is Jugador 1 or Jugador 2`() {
        val comparison = compare(finished(null), finished(null))!!
        assertEquals("Jugador 1", comparison.firstName)
        assertEquals("Jugador 2", comparison.secondName)
    }

    @Test
    fun `GUIA 10-5 only finished games with the same challenges can be compared`() {
        val finished = finished("Maica")
        // Not finished.
        assertNull(compare(finished, SavedGame.start(game)))
        assertNull(compare(SavedGame.start(game), finished))
        // Lost by time.
        val limited = SavedGame.start(game, TimeLimit.RELAXED)
        val lost = limited.copy(lostByTime = true, timesMillis = listOf(timeLimitMillis(limited.minMoves[0], TimeLimit.RELAXED)))
        assertNull(compare(finished, lost))
        // Another game.
        val other = GameGenerator.generate(8L, GeneratorConfig.forChallenges(3))
        assertNotEquals(game.challenges.map { it.target }, other.challenges.map { it.target })
        val session = GameSession.start(other)
        for (n in 1..3) {
            for (move in Solver.solve(session.board, session.challenge.target)!!.moves) session.play(move.from, move.to)
            if (n < 3) session.next()
        }
        assertNull(compare(finished, session.toSaved()))
    }

    @Test
    fun `GUIA 10-5 the same seed with other challenges is not comparable`() {
        val a = finished("Maica")
        // The same seed, but the level changes the challenges.
        val other = GameGenerator.generate(7L, GeneratorConfig.forLevel(Difficulty.HARD, 3))
        assertNotEquals(game.challenges.map { it.target }, other.challenges.map { it.target })
        val session = GameSession.start(other)
        for (n in 1..3) {
            for (move in Solver.solve(session.board, session.challenge.target)!!.moves) session.play(move.from, move.to)
            if (n < 3) session.next()
        }
        val b = session.toSaved()
        assertEquals(a.seed, b.seed)
        assertNull(compare(a, b))
    }

    @Test
    fun `GUIA 10-5 the same challenges with another seed are comparable`() {
        val a = finished("Maica")
        assertEquals(Side.TIE, compare(a, a.copy(seed = 99L, player = "Ángel"))!!.winner)
    }

    @Test
    fun `GUIA 10-5 a challenge played by another person can be compared with the original`() {
        val original = finished("Maica")
        val received = finished("Ángel", from = original.asChallenge("Maica").copy(player = "Ángel"))
        val comparison = compare(original, received)!!
        assertEquals("Ángel", comparison.secondName)
        assertEquals("Maica", received.challengeFrom)
        assertEquals(Side.TIE, comparison.winner)
    }

    @Test
    fun `GUIA 10-5 two games with the same name get (1) and (2)`() {
        val comparison = compare(finished("Maica"), finished("Maica"))!!
        assertEquals("Maica (1)", comparison.firstName)
        assertEquals("Maica (2)", comparison.secondName)
        val nameless = compare(finished(null), finished(null))!!
        assertEquals("Jugador 1", nameless.firstName)
    }
}
