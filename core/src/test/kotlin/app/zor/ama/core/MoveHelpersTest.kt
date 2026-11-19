package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MoveHelpersTest {
    private val a1a2 = Move(sq("a1"), sq("a2"))
    private val a2a3 = Move(sq("a2"), sq("a3"))

    @Test
    fun `move with a Move equals move with two squares`() {
        val b = board("Ta1 Rc3")
        assertEquals(b.move(sq("a1"), sq("a2")), b.move(a1a2))
    }

    @Test
    fun `play applies the moves in order`() {
        assertEquals(board("Ta3 Rc3"), board("Ta1 Rc3").play(listOf(a1a2, a2a3)))
    }

    @Test
    fun `play with no moves returns the same board`() {
        val b = board("Ta1 Rc3")
        assertEquals(b, b.play(emptyList()))
    }

    @Test
    fun `play throws on an illegal move (GUIA 3)`() {
        assertFailsWith<IllegalArgumentException> { board("Ta1 Ta2").play(listOf(a1a2)) }
    }

    @Test
    fun `GUIA 7 the total is the sum of the counted moves of all challenges`() {
        val b = board("Ta1 Rc3")
        val history = listOf(
            listOf(HistoryEntry(a1a2), HistoryEntry(a2a3, undone = true), HistoryEntry(a2a3)),
            listOf(HistoryEntry(a1a2, undone = true)),
            listOf(HistoryEntry(a1a2), HistoryEntry(a2a3)),
        )
        val saved = SavedGame(1, GeneratorConfig.DEFAULT.ranges, 3, b, history, listOf(1L, 2L, 3L))
        assertEquals(listOf(2, 0, 2), saved.movesPerChallenge)
        assertEquals(4, saved.totalMoves)
        assertEquals(saved.movesPerChallenge.sum(), saved.totalMoves)
    }

    @Test
    fun `an undone move does not count (GUIA 6)`() {
        val history = listOf(HistoryEntry(a1a2, undone = true), HistoryEntry(a1a2), HistoryEntry(a2a3))
        assertEquals(listOf(a1a2, a2a3), history.countedMoves())
    }
}
