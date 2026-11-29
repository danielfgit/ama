package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Save format (GUIA.md section 8). */
class SaveFormatTest {
    private val seed = SEED
    private val game get() = GAME

    @Test
    fun `the test game is a normal one, not a frozen one (finding 29)`() {
        // Seed 42 used to put a knight on b2 and had only 210 reachable boards. Now it has 3360.
        val seen = HashSet<Board>().also { it += game.challenges[0].start }
        val queue = ArrayDeque(seen)
        while (queue.isNotEmpty()) for (next in queue.removeFirst().successors()) if (seen.add(next)) queue += next
        assertTrue(seen.size > 1000, "Only ${seen.size} reachable boards")
    }

    @Test
    fun `GUIA 8 a game of 6 pieces is saved with format version 1`() {
        val saved = SavedGame.start(GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.EASY, 7, pieceCount = 6)))
        val text = SaveFormat.encode(saved)
        assertTrue("\"formatVersion\":1" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        assertEquals(6, SaveFormat.restore(SaveFormat.decode(text)).pieces.size)
    }

    @Test
    fun `GUIA 8 a 4x4 game saves its board and rejects squares outside it`() {
        val saved = SavedGame.start(GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.EASY, 7, side = 4)))
        val text = SaveFormat.encode(saved)
        assertTrue("\"size\":\"4x4\"" in text, text)
        assertTrue("\"formatVersion\":1" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        SaveFormat.restore(SaveFormat.decode(text))
        // Without the field the save is 3x3, so its boards do not fit; an unknown size is an error.
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"size\":\"4x4\"", "\"size\":\"5x5\"")) }
        // A 3x3 save has no size field, and a square outside 3x3 is an error.
        val small = SaveFormat.encode(SavedGame.start(game))
        assertTrue("\"size\"" !in small, small)
        assertFailsWith<SaveException> { SaveFormat.decode(small.replace("\"moves\":[[]]", "\"moves\":[[\"a1-d4\"]]")) }
    }

    @Test
    fun `GUIA 8 a save needs 5 or 6 pieces`() {
        assertFailsWith<IllegalArgumentException> {
            SavedGame(
                generatorVersion = 1, seed = 1, ranges = listOf(1..2), color = PieceColor.WHITE, firstBoard = board("Ra1"),
                targets = listOf(board("Ra2")), minMoves = listOf(1), currentChallenge = 1, board = board("Ra1"),
                history = listOf(emptyList()), timesMillis = listOf(0L),
            )
        }
    }

    private fun plays(moves: List<Move>) = moves.map { HistoryEvent.Play(it) }

    private fun solution(index: Int) = Solver.solve(game.challenges[index].start, game.challenges[index].target)!!.moves

    /** Plays the optimal solution of the first [solved] challenges, then [extra] moves of the next one. */
    private fun progress(solved: Int, extra: Int = 0): SavedGame {
        val history = mutableListOf<List<HistoryEvent>>()
        for (index in 0 until solved) history += plays(solution(index))
        var board = game.challenges.getOrNull(solved)?.start ?: game.challenges.last().target
        if (solved < game.challenges.size) {
            val current = solution(solved).take(extra)
            board = board.play(current)
            history += plays(current)
        }
        return SavedGame.start(game).copy(
            currentChallenge = minOf(solved + 1, game.challenges.size),
            board = board,
            history = history,
            timesMillis = history.indices.map { 1000L * (it + 1) },
        )
    }

    /** The challenge [solved] is solved and the player has not pressed "Siguiente" yet. */
    private fun waiting(solved: Int): SavedGame {
        val full = progress(solved)
        return full.copy(
            currentChallenge = solved,
            board = game.challenges[solved - 1].target,
            history = full.history.take(solved),
            timesMillis = full.timesMillis.take(solved),
        )
    }

    @Test
    fun `save then load returns the same game progress (GUIA 8)`() {
        val saved = progress(solved = 3, extra = 1)
        assertEquals(saved, SaveFormat.decode(SaveFormat.encode(saved)))
    }

    @Test
    fun `save then load then regenerate gives the same game (GUIA 5, 8)`() {
        val saved = SaveFormat.decode(SaveFormat.encode(progress(solved = 2)))
        assertEquals(game, SaveFormat.restore(saved))
    }

    @Test
    fun `an undone move stays in the history but not in the total (GUIA 6)`() {
        val first = solution(0)
        val history = listOf(listOf(HistoryEvent.Play(first[0]), HistoryEvent.Undo) + plays(first))
        val saved = progress(0).copy(board = game.challenges[0].target, history = history, timesMillis = listOf(5000))
        val loaded = SaveFormat.decode(SaveFormat.encode(saved))
        assertEquals(history, loaded.history)
        assertEquals(first.size, loaded.totalMoves)
        assertEquals(listOf(first.size), loaded.movesPerChallenge)
        SaveFormat.restore(loaded)
    }

    @Test
    fun `hint moves and undo events survive a save (GUIA 6, 8)`() {
        val first = solution(0)
        val history = listOf(listOf(HistoryEvent.Play(first[0], hint = true), HistoryEvent.Undo) + plays(first))
        val saved = progress(0).copy(board = game.challenges[0].target, history = history, timesMillis = listOf(5000))
        val loaded = SaveFormat.decode(SaveFormat.encode(saved))
        assertEquals(history, loaded.history)
        // The hint costs 1 and undoing it gives nothing back (GUIA 6).
        assertEquals(listOf(first.size + 1), loaded.movesPerChallenge)
        assertEquals(listOf(1), loaded.hintsPerChallenge)
        SaveFormat.restore(loaded)
    }

    @Test
    fun `GUIA 8 a challenge solved and waiting for Siguiente saves, loads and restores`() {
        val saved = waiting(solved = 3)
        assertEquals(GameStatus.CHALLENGE_SOLVED, saved.status)
        val loaded = SaveFormat.decode(SaveFormat.encode(saved))
        assertEquals(saved, loaded)
        assertEquals(game, SaveFormat.restore(loaded))
    }

    @Test
    fun `GUIA 8 a finished game keeps challenge 7 and never writes challenge 8`() {
        val saved = progress(solved = 7)
        assertEquals(GameStatus.FINISHED, saved.status)
        assertEquals(7, saved.currentChallenge)
        val text = SaveFormat.encode(saved)
        assertTrue("\"currentChallenge\":7" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        assertEquals(game, SaveFormat.restore(SaveFormat.decode(text)))
    }

    @Test
    fun `GUIA 8 the status follows the board`() {
        assertEquals(GameStatus.PLAYING, SavedGame.start(game).status)
        assertEquals(GameStatus.PLAYING, progress(solved = 2, extra = 1).status)
        assertEquals(GameStatus.CHALLENGE_SOLVED, waiting(solved = 1).status)
    }

    @Test
    fun `a full game save is small enough to send (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 7))
        assertTrue(text.length < 2048, "Save is ${text.length} characters")
    }

    @Test
    fun `the save is plain JSON text with the seed (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 1))
        assertTrue(text.startsWith("{") && text.contains("\"seed\":42"), text)
    }

    @Test
    fun `GUIA 9 a save with a UTF-8 byte order mark at the start loads`() {
        val saved = progress(solved = 2)
        assertEquals(saved, SaveFormat.decode("\uFEFF" + SaveFormat.encode(saved)))
    }

    @Test
    fun `invalid JSON gives a clear error (GUIA 8)`() {
        assertFailsWith<SaveException> { SaveFormat.decode("esto no es JSON") }
        assertFailsWith<SaveException> { SaveFormat.decode("{}") }
    }

    @Test
    fun `an unknown format version is rejected (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 1)).replace("\"formatVersion\":1", "\"formatVersion\":99")
        val error = assertFailsWith<SaveException> { SaveFormat.decode(text) }
        assertTrue("99" in error.message.orEmpty())
    }

    @Test
    fun `a newer version with unknown fields reports the version (GUIA 8)`() {
        val text = "{\"formatVersion\":2,\"seed\":1,\"newField\":true}"
        val error = assertFailsWith<SaveException> { SaveFormat.decode(text) }
        assertTrue("version 2" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `GUIA 8 a SavedGame that breaks its rules cannot be built`() {
        val ok = progress(solved = 2, extra = 1)
        // Challenge number outside the game, also the 8 after the last challenge.
        assertFailsWith<IllegalArgumentException> { ok.copy(currentChallenge = 8) }
        assertFailsWith<IllegalArgumentException> { ok.copy(currentChallenge = 0) }
        // The player advanced without adding the empty entries.
        assertFailsWith<IllegalArgumentException> { ok.copy(currentChallenge = 4) }
        // History and times of different length.
        assertFailsWith<IllegalArgumentException> { ok.copy(timesMillis = listOf(1L)) }
        assertFailsWith<IllegalArgumentException> { ok.copy(history = ok.history.dropLast(1)) }
        // Negative time.
        assertFailsWith<IllegalArgumentException> { ok.copy(timesMillis = ok.timesMillis.toMutableList().also { it[0] = -1L }) }
        // Undo with nothing to undo.
        assertFailsWith<IllegalArgumentException> { ok.copy(history = ok.history.toMutableList().also { it[0] = listOf(HistoryEvent.Undo) }) }
        // Targets and minimums of another size than the ranges.
        assertFailsWith<IllegalArgumentException> { ok.copy(targets = ok.targets.dropLast(1)) }
        assertFailsWith<IllegalArgumentException> { ok.copy(minMoves = ok.minMoves + 3) }
        // A minimum outside the range of its challenge.
        assertFailsWith<IllegalArgumentException> { ok.copy(minMoves = ok.minMoves.toMutableList().also { it[0] = 1 }) }
        // A board with other pieces.
        assertFailsWith<IllegalArgumentException> { ok.copy(board = Board.parse("Ta1")) }
    }

    @Test
    fun `GUIA 8 invalid challenge ranges cannot be built`() {
        val ok = progress(solved = 2, extra = 1)
        assertFailsWith<IllegalArgumentException> { ok.copy(ranges = emptyList()) }
        assertFailsWith<IllegalArgumentException> { ok.copy(ranges = listOf(0..2)) }
        assertFailsWith<IllegalArgumentException> { ok.copy(ranges = listOf(3..4, 1..2)) }
        assertFailsWith<IllegalArgumentException> { ok.copy(ranges = List(GeneratorConfig.MAX_RANGES + 1) { 2..3 }) }
    }

    @Test
    fun `GUIA 8 negative range limits never reach the text form`() {
        // A range is written as "first-last", so a negative limit would read back wrong ("-3--1").
        // The config rejects them, so a save cannot hold one, and a file that does is a SaveException.
        val ok = progress(solved = 2, extra = 1)
        assertFailsWith<IllegalArgumentException> { ok.copy(ranges = listOf(-3..-1)) }
        assertFailsWith<IllegalArgumentException> { GeneratorConfig(listOf(-3..-1)) }
        val text = SaveFormat.encode(ok)
        for (bad in listOf("-3--1", "-3-1", "2--1")) {
            assertFailsWith<SaveException>(bad) {
                SaveFormat.decode(text.replace(Regex("\"ranges\":\\[[^\\]]*\\]"), "\"ranges\":[\"$bad\"]"))
            }
        }
    }

    @Test
    fun `GUIA 8 a save that breaks the rules is a SaveException on decode`() {
        val text = SaveFormat.encode(progress(solved = 2, extra = 1))
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"currentChallenge\":3", "\"currentChallenge\":8")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("\"timesMillis\":\\[[^\\]]*\\]"), "\"timesMillis\":[1]")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("\"ranges\":\\[[^\\]]*\\]"), "\"ranges\":[\"1-2147483647\",\"30-30\"]")) }
    }

    @Test
    fun `GUIA 8 a huge range in a save fails fast, without running the generator`() {
        val text = SaveFormat.encode(progress(solved = 1)).replace(Regex("\"ranges\":\\[[^\\]]*\\]"), "\"ranges\":[\"1-2147483647\"]")
        val start = System.nanoTime()
        assertFailsWith<SaveException> { SaveFormat.decode(text) }
        assertTrue((System.nanoTime() - start) / 1_000_000 < 500)
    }

    @Test
    fun `GUIA 8 restore rejects progress that does not fit the saved challenges`() {
        val ok = progress(solved = 2, extra = 1)
        // Board that the history does not produce.
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(board = game.challenges[0].start)) }
        // A completed challenge whose moves do not reach the target.
        val broken = ok.history.toMutableList().also { it[0] = it[0].dropLast(1) }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = broken)) }
        // A minimum that is not the real distance (still inside its range).
        val range = ok.ranges[0]
        val wrong = (range.first..range.last).first { it != ok.minMoves[0] }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(minMoves = ok.minMoves.toMutableList().also { it[0] = wrong })) }
        // A target that repeats a board of the game.
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(targets = ok.targets.toMutableList().also { it[1] = it[0] })) }
    }

    @Test
    fun `an illegal move in the history is rejected on restore (GUIA 3, 8)`() {
        val ok = progress(solved = 2, extra = 1)
        // A move from a square with no piece, or a move the piece cannot make.
        val empty = BoardShape.SMALL.squares.first { ok.board.pieceAt(it) == null }
        val illegal = HistoryEvent.Play(Move(empty, empty))
        val broken = ok.history.toMutableList().also { it[0] = listOf(illegal) + it[0] }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = broken)) }
        assertTrue("Challenge 1: Illegal move" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `an undone move must have been legal too (GUIA 8, finding 30)`() {
        val ok = progress(solved = 2, extra = 1)
        val start = game.challenges[0].start
        val empty = BoardShape.SMALL.squares.first { start.pieceAt(it) == null }
        val neverLegal = listOf(HistoryEvent.Play(Move(empty, empty)), HistoryEvent.Undo)
        val broken = ok.history.toMutableList().also { it[0] = neverLegal + it[0] }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = broken)) }
        assertTrue("Challenge 1: Illegal move" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `no move is allowed once the target is reached (GUIA 8, finding 30)`() {
        val ok = progress(solved = 2, extra = 1)
        val target = game.challenges[0].target
        val from = BoardShape.SMALL.squares.first { target.legalMoves(it).isNotEmpty() }
        val extra = Move(from, target.legalMoves(from).first())
        // Back and forth after the target: the board ends on the target again, but the challenge was already solved.
        val back = Move(extra.to, extra.from)
        val surplus = ok.history.toMutableList().also {
            // The way back is a hint: a move of the player that returns the last move is saved as undo (GUIA 6).
            it[0] = it[0] + listOf(HistoryEvent.Play(extra), HistoryEvent.Play(back, hint = true))
        }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = surplus)) }
        assertTrue("after the target" in error.message.orEmpty(), error.message)
        // An undone move after the target is also rejected.
        val undone = ok.history.toMutableList().also { it[0] = it[0] + listOf(HistoryEvent.Play(extra), HistoryEvent.Undo) }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = undone)) }
    }

    @Test
    fun `no undo is allowed once the target is reached (GUIA 6 and 8)`() {
        val ok = waiting(solved = 1)
        // The challenge is solved: the save cannot hold an undo and then the same move again.
        val last = ok.history[0].last() as HistoryEvent.Play
        val undone = ok.history.toMutableList().also { it[0] = it[0] + listOf(HistoryEvent.Undo, last) }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = undone)) }
        assertTrue("Undo after the target" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `GUIA 6 and 8 a move of the player that returns the last applied move is saved as undo, never as a move`() {
        val ok = progress(solved = 1)
        fun withCurrent(events: List<HistoryEvent>) = ok.copy(history = ok.history.toMutableList().also { it[1] = events })
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        val back = Move(move.to, move.from)
        // The move and its way back by hand, in challenge 2.
        val error = assertFailsWith<IllegalArgumentException> { withCurrent(plays(listOf(move, back))) }
        assertTrue("Challenge 2" in error.message.orEmpty() && "undo" in error.message.orEmpty(), error.message)
        // Also when the last applied move was a hint.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move, hint = true), HistoryEvent.Play(back)))
        }
        // The text form is a SaveException.
        val text = SaveFormat.encode(withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo)))
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"<\"", "\"$back\"")) }
        // A hint may take the way back: it is not a move by hand.
        val viaHint = withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Play(back, hint = true)))
        assertEquals(viaHint, SaveFormat.decode(SaveFormat.encode(viaHint)))
        SaveFormat.restore(viaHint)
    }

    @Test
    fun `an unknown version is a SaveException, a lower or a higher one (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 1))
        for (version in listOf(0, SaveFormat.VERSION + 1)) {
            assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"formatVersion\":${SaveFormat.VERSION}", "\"formatVersion\":$version")) }
        }
    }

    @Test
    fun `a game keeps its ranges, so its save never has other ranges (GUIA 5 and 8, finding 1)`() {
        val ranges = listOf(1..2, 2..3, 3..4)
        val custom = GameGenerator.generate(3, GeneratorConfig(ranges))
        assertEquals(ranges, custom.ranges)
        val saved = GameSession.start(custom).toSaved()
        assertEquals(ranges, saved.ranges)
        assertEquals(custom, SaveFormat.restore(SaveFormat.decode(SaveFormat.encode(saved))))
        assertEquals(GeneratorConfig.DEFAULT.ranges, game.ranges)
    }

    @Test
    fun `a game made with pieces in another order of the config restores equal (finding 4)`() {
        val types = listOf(PieceType.KNIGHT, PieceType.ROOK, PieceType.BISHOP, PieceType.QUEEN, PieceType.KING)
        val config = GeneratorConfig(GeneratorConfig.DEFAULT.ranges, types)
        for (seed in 1L..20L) {
            val other = GameGenerator.generate(seed, config)
            assertEquals(other, SaveFormat.restore(SavedGame.start(other)), "seed $seed")
        }
    }

    @Test
    fun `wrong texts in the fields give a SaveException on decode (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 1))
        val board = Regex("\"board\":\"[^\"]*\"").find(text)!!.value
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(board, "\"board\":\"Zz9\"")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("\"ranges\":\\[[^\\]]*\\]"), "\"ranges\":[\"abc\"]")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("[a-c][1-3]-[a-c][1-3]"), "x9-y9")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"WHITE\"", "\"RED\"").replace("\"BLACK\"", "\"RED\"")) }
    }

    @Test
    fun `GUIA 8 unknown fields are ignored and the version stays 1`() {
        val text = SaveFormat.encode(progress(solved = 2, extra = 1)).replaceFirst("{", "{\"somethingNew\":\"x\",\"newField\":[1,2],")
        assertEquals(progress(solved = 2, extra = 1), SaveFormat.decode(text))
    }

    @Test
    fun `GUIA 8 a save keeps working when the generator changes`() {
        // The saved challenges are used, not regenerated: another generator version and a game the current
        // generator would not draw still restore.
        val saved = waiting(solved = 2).copy(generatorVersion = GameGenerator.VERSION + 1)
        val other = SaveFormat.restore(SaveFormat.decode(SaveFormat.encode(saved)))
        assertEquals(game, other)
        assertEquals(GameGenerator.VERSION, SavedGame.start(game).generatorVersion)
    }

    @Test
    fun `GUIA 8 a save with data this version does not know loads and the data is ignored`() {
        // A newer version may add fields, also for new pieces (the pawn). The pieces of a save are plain letters.
        val saved = progress(solved = 2, extra = 1)
        val text = SaveFormat.encode(saved).replaceFirst("{", "{\"pawns\":{\"a2\":\"P\"},")
        val loaded = SaveFormat.decode(text)
        assertEquals(saved, loaded)
        assertEquals(game, SaveFormat.restore(loaded))
        assertEquals(game.pieces, loaded.toGame().pieces)
    }

    private companion object {
        const val SEED = 42L

        // In the companion on purpose: JUnit creates a new instance for every test, so a property of the class
        // would generate the game again in each test.
        val GAME: Game by lazy { GameGenerator.generate(SEED) }
    }

    // GUIA.md section 10, improvement 18: "!" restarts the challenge.

    @Test
    fun `GUIA 9 and 10-18 a restart is saved as the text bang and loads back`() {
        val ok = progress(solved = 1)
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        val events = listOf(HistoryEvent.Play(move), HistoryEvent.Restart, HistoryEvent.Play(move, hint = true))
        val saved = ok.copy(
            history = ok.history.toMutableList().also { it[1] = events },
            board = game.challenges[1].start.move(move),
        )
        val text = SaveFormat.encode(saved)
        assertTrue("\"!\"" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        SaveFormat.restore(saved)
    }

    @Test
    fun `GUIA 8 and 10-18 a restart with no move to restart cannot be built`() {
        val ok = progress(solved = 1)
        fun withCurrent(events: List<HistoryEvent>) = ok.copy(history = ok.history.toMutableList().also { it[1] = events })
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        val error = assertFailsWith<IllegalArgumentException> { withCurrent(listOf(HistoryEvent.Restart)) }
        assertTrue("Challenge 2" in error.message.orEmpty() && "Restart" in error.message.orEmpty(), error.message)
        // After an undo there is nothing applied either.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Restart))
        }
        // Two restarts in a row: the second has nothing to restart.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Restart, HistoryEvent.Restart))
        }
        // The text form is a SaveException.
        val text = SaveFormat.encode(withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Restart)))
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"$move\",\"!\"", "\"!\"")) }
    }

    @Test
    fun `GUIA 8 and 10-18 no restart is allowed once the target is reached`() {
        val ok = waiting(solved = 1)
        val restarted = ok.history.toMutableList().also { it[0] = it[0] + HistoryEvent.Restart }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = restarted)) }
        assertTrue("Restart after the target" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `GUIA 8 and 10-18 the moves after a restart must lead to the saved board`() {
        val ok = progress(solved = 1)
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        // The saved board is the one after the move, but a restart came after it: the board is the start again.
        val saved = ok.copy(
            history = ok.history.toMutableList().also { it[1] = listOf(HistoryEvent.Play(move), HistoryEvent.Restart) },
            board = game.challenges[1].start.move(move),
        )
        assertFailsWith<SaveException> { SaveFormat.restore(saved) }
    }

    // GUIA.md sections 8 and 9, improvement 22: ">" redoes the move that was undone.

    @Test
    fun `GUIA 9 and 10-22 a redo is saved as the text greater-than and loads back`() {
        val ok = progress(solved = 1)
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        val events = listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Redo)
        val saved = ok.copy(history = ok.history.toMutableList().also { it[1] = events }, board = game.challenges[1].start.move(move))
        val text = SaveFormat.encode(saved)
        assertTrue("\"<\",\">\"" in text, text)
        assertEquals(saved, SaveFormat.decode(text))
        SaveFormat.restore(saved)
    }

    @Test
    fun `GUIA 8 and 10-22 a redo with no undone move cannot be built`() {
        val ok = progress(solved = 1)
        fun withCurrent(events: List<HistoryEvent>) = ok.copy(history = ok.history.toMutableList().also { it[1] = events })
        val moves = ok.board.let { b -> BoardShape.SMALL.squares.flatMap { f -> b.legalMoves(f).map { Move(f, it) } } }
        val move = moves[0]
        val other = moves.first { it != move }
        assertFailsWith<IllegalArgumentException> { withCurrent(listOf(HistoryEvent.Redo)) }
        assertFailsWith<IllegalArgumentException> { withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Redo)) }
        // A move after the undo cancels the redo.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Play(other), HistoryEvent.Redo))
        }
        // A restart cancels it too.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Play(other), HistoryEvent.Restart, HistoryEvent.Redo))
        }
        // One redo per undo.
        assertFailsWith<IllegalArgumentException> {
            withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Redo, HistoryEvent.Redo))
        }
        val text = SaveFormat.encode(withCurrent(listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Redo)))
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace("\"<\",\">\"", "\">\"")) }
    }

    @Test
    fun `GUIA 8 and 10-22 the board after redo is the board of the move, and restore checks it`() {
        val ok = progress(solved = 1)
        val from = BoardShape.SMALL.squares.first { ok.board.legalMoves(it).isNotEmpty() }
        val move = Move(from, ok.board.legalMoves(from).first())
        val events = listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Redo)
        // The saved board is the start: the redo would have moved the piece, so the save does not fit.
        val wrong = ok.copy(history = ok.history.toMutableList().also { it[1] = events })
        assertFailsWith<SaveException> { SaveFormat.restore(wrong) }
    }

    @Test
    fun `GUIA 10-22 and 6 the counter of a history with undo and redo`() {
        val move = Move(sq("a1"), sq("b1"))
        assertEquals(1, listOf(HistoryEvent.Play(move), HistoryEvent.Undo, HistoryEvent.Redo).moveCounter())
        assertEquals(0, listOf(HistoryEvent.Play(move), HistoryEvent.Undo).moveCounter())
        assertEquals(1, listOf(HistoryEvent.Play(move, hint = true), HistoryEvent.Undo, HistoryEvent.Redo).moveCounter())
        assertEquals(1, listOf(HistoryEvent.Play(move, hint = true), HistoryEvent.Undo, HistoryEvent.Redo).hintCount())
    }
}
