package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Save format (GUIA.md section 8). */
class SaveFormatTest {
    private val seed = 42L
    private val game = GameGenerator.generate(seed)

    /** Plays the optimal solution of the first [solved] challenges, then [extra] moves of the next one. */
    private fun progress(solved: Int, extra: Int = 0): SavedGame {
        val history = mutableListOf<List<HistoryEntry>>()
        for (challenge in game.challenges.take(solved)) {
            history += Solver.solve(challenge.start, challenge.target)!!.moves.map { HistoryEntry(it) }
        }
        var board = game.challenges.getOrNull(solved)?.start ?: game.challenges.last().target
        if (solved < game.challenges.size) {
            val current = Solver.solve(board, game.challenges[solved].target)!!.moves.take(extra)
            for (move in current) board = board.move(move.from, move.to)
            history += current.map { HistoryEntry(it) }
        }
        return SavedGame(
            seed = seed,
            ranges = GeneratorConfig.DEFAULT.ranges,
            currentChallenge = minOf(solved + 1, game.challenges.size),
            board = board,
            history = history,
            timesMillis = history.indices.map { 1000L * (it + 1) },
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
        val first = Solver.solve(game.challenges[0].start, game.challenges[0].target)!!.moves
        val history = listOf(listOf(HistoryEntry(first[0], undone = true)) + first.map { HistoryEntry(it) })
        val saved = SavedGame(seed, GeneratorConfig.DEFAULT.ranges, 1, game.challenges[0].target, history, listOf(5000))
        val loaded = SaveFormat.decode(SaveFormat.encode(saved))
        assertEquals(history, loaded.history)
        assertEquals(first.size, loaded.totalMoves)
        assertEquals(listOf(first.size), loaded.movesPerChallenge)
        SaveFormat.restore(loaded)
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
    fun `inconsistent progress is rejected on restore (GUIA 8)`() {
        val ok = progress(solved = 2, extra = 1)
        // Current challenge number outside the game.
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(currentChallenge = 8)) }
        // Board that the history does not produce.
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(board = game.challenges[0].start)) }
        // History and times of different length.
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(timesMillis = listOf(1L))) }
        // A completed challenge whose moves do not reach the target.
        val broken = ok.history.toMutableList().also { it[0] = it[0].dropLast(1) }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = broken)) }
    }

    @Test
    fun `invalid challenge ranges are rejected on restore (GUIA 8)`() {
        val ok = progress(solved = 2, extra = 1)
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(ranges = emptyList())) }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(ranges = listOf(0..2))) }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(ranges = listOf(3..4, 1..2))) }
    }

    @Test
    fun `a negative time is rejected on restore (GUIA 8)`() {
        val ok = progress(solved = 2, extra = 1)
        val times = ok.timesMillis.toMutableList().also { it[0] = -1L }
        assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(timesMillis = times)) }
    }

    @Test
    fun `an illegal move in the history is rejected on restore (GUIA 3, 8)`() {
        val ok = progress(solved = 2, extra = 1)
        // A move from a square with no piece, or a move the piece cannot make.
        val empty = Square.ALL.first { ok.board.pieceAt(it) == null }
        val illegal = HistoryEntry(Move(empty, empty))
        val broken = ok.history.toMutableList().also { it[0] = listOf(illegal) + it[0] }
        val error = assertFailsWith<SaveException> { SaveFormat.restore(ok.copy(history = broken)) }
        assertTrue("Illegal move in challenge 1" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `wrong texts in the fields give a SaveException on decode (GUIA 8)`() {
        val text = SaveFormat.encode(progress(solved = 1))
        val board = Regex("\"board\":\"[^\"]*\"").find(text)!!.value
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(board, "\"board\":\"Zz9\"")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("\"ranges\":\\[[^\\]]*\\]"), "\"ranges\":[\"abc\"]")) }
        assertFailsWith<SaveException> { SaveFormat.decode(text.replace(Regex("[a-c][1-3]-[a-c][1-3]"), "x9-y9")) }
    }
}
