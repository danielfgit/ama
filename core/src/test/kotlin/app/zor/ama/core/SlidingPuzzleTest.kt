package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 34: the sliding puzzle of the secret corner. */
class SlidingPuzzleTest {
    @Test
    fun `GUIA 10-34 the solved puzzle has the hole at the bottom right`() {
        val solved = SlidingPuzzle.SOLVED
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 0), solved.tiles)
        assertEquals(8, solved.hole)
        assertTrue(solved.isSolved)
        assertEquals(0, solved.distance)
        assertNull(solved.hint())
    }

    @Test
    fun `GUIA 10-34 only a tile next to the hole moves`() {
        val solved = SlidingPuzzle.SOLVED
        // The hole is the last square (index 8): the tiles above (6) and on the left (8) touch it.
        assertEquals(listOf(6, 8), solved.moves())
        val moved = solved.move(6)
        assertEquals(listOf(1, 2, 3, 4, 5, 0, 7, 8, 6), moved.tiles)
        assertEquals(5, moved.hole)
        for (tile in listOf(1, 2, 3, 4, 5, 7)) {
            assertFalse(solved.canMove(tile))
            assertFailsWith<IllegalArgumentException> { solved.move(tile) }
        }
        assertFailsWith<IllegalArgumentException> { solved.move(0) }
        assertFailsWith<IllegalArgumentException> { solved.move(9) }
    }

    @Test
    fun `GUIA 10-34 a move does not change the puzzle it comes from`() {
        val solved = SlidingPuzzle.SOLVED
        solved.move(8)
        assertTrue(solved.isSolved)
        assertEquals(SlidingPuzzle.SOLVED, solved)
    }

    @Test
    fun `GUIA 10-34 moves never go diagonally or wrap around a row`() {
        // The hole is at index 3 (second row, first column): its neighbours are the indexes 0, 4 and 6, never 2.
        val puzzle = SlidingPuzzle.of(listOf(1, 2, 3, 0, 4, 5, 7, 8, 6))
        assertEquals(listOf(0, 4, 6), SlidingPuzzle.neighbours(3))
        assertEquals(listOf(1, 4, 7), puzzle.moves())
    }

    @Test
    fun `GUIA 10-34 the same seed gives the same shuffle`() {
        for (seed in listOf(1L, 2L, 99L, -5L)) {
            assertEquals(SlidingPuzzle.shuffled(seed), SlidingPuzzle.shuffled(seed))
        }
        val many = (1L..50L).map { SlidingPuzzle.shuffled(it) }.toSet()
        assertTrue(many.size > 40, "seeds give few different shuffles: ${many.size}")
    }

    @Test
    fun `GUIA 10-34 a shuffle is never solved and always has a solution`() {
        for (seed in 1L..500L) {
            val puzzle = SlidingPuzzle.shuffled(seed)
            assertFalse(puzzle.isSolved, "seed $seed")
            assertTrue(puzzle.distance in 1..SlidingPuzzle.MAX_DISTANCE, "seed $seed")
        }
        // Also with very few steps, where the solution is close.
        for (seed in 1L..200L) for (steps in 0..12) assertFalse(SlidingPuzzle.shuffled(seed, steps).isSolved, "seed $seed, $steps steps")
    }

    @Test
    fun `GUIA 10-34 a shuffle is the result of moves from the solution`() {
        // Replaying the same random draws by hand gives the same puzzle: 60 steps, never undoing the step before.
        val random = SeededRandom(7L)
        var puzzle = SlidingPuzzle.SOLVED
        var previousHole = -1
        repeat(SlidingPuzzle.SHUFFLE_STEPS) {
            val choices = SlidingPuzzle.neighbours(puzzle.hole).filter { it != previousHole }
            val square = choices[random.nextInt(choices.size)]
            previousHole = puzzle.hole
            puzzle = puzzle.move(puzzle.tiles[square])
        }
        check(!puzzle.isSolved) { "seed 7 ends solved: pick another seed for this test" }
        assertEquals(puzzle, SlidingPuzzle.shuffled(7L))
    }

    @Test
    fun `GUIA 10-34 the hint brings the puzzle one move closer`() {
        for (seed in 1L..200L) {
            val puzzle = SlidingPuzzle.shuffled(seed)
            val tile = assertNotNull(puzzle.hint())
            assertTrue(puzzle.canMove(tile))
            assertEquals(puzzle.distance - 1, puzzle.move(tile).distance, "seed $seed")
        }
    }

    @Test
    fun `GUIA 10-34 with several good moves the hint takes the lowest square`() {
        for (seed in 1L..300L) {
            val puzzle = SlidingPuzzle.shuffled(seed)
            val good = SlidingPuzzle.neighbours(puzzle.hole).filter { puzzle.move(puzzle.tiles[it]).distance < puzzle.distance }
            assertEquals(puzzle.tiles[good.first()], puzzle.hint(), "seed $seed")
        }
    }

    @Test
    fun `GUIA 10-34 following the hints solves the puzzle by a shortest way`() {
        for (seed in 1L..100L) {
            var puzzle = SlidingPuzzle.shuffled(seed)
            val start = puzzle.distance
            var moves = 0
            while (!puzzle.isSolved) {
                puzzle = puzzle.move(assertNotNull(puzzle.hint()))
                moves++
                assertTrue(moves <= SlidingPuzzle.MAX_DISTANCE, "seed $seed does not end")
            }
            assertEquals(start, moves, "seed $seed")
        }
    }

    @Test
    fun `GUIA 10-34 the BFS reaches 181440 states and the farthest is 31 moves away`() {
        val distances = SlidingPuzzle.distanceTable()
        assertEquals(362_880, distances.size)
        assertEquals(SlidingPuzzle.REACHABLE, distances.count { it >= 0 })
        assertEquals(SlidingPuzzle.MAX_DISTANCE, distances.max().toInt())
    }

    @Test
    fun `GUIA 10-34 an arrangement with no solution or no valid tiles is rejected`() {
        // Two tiles swapped: no sequence of moves reaches the solution.
        assertFailsWith<IllegalArgumentException> { SlidingPuzzle.of(listOf(2, 1, 3, 4, 5, 6, 7, 8, 0)) }
        assertFailsWith<IllegalArgumentException> { SlidingPuzzle.of(listOf(1, 2, 3, 4, 5, 6, 7, 8)) }
        assertFailsWith<IllegalArgumentException> { SlidingPuzzle.of(listOf(1, 1, 3, 4, 5, 6, 7, 8, 0)) }
        assertFailsWith<IllegalArgumentException> { SlidingPuzzle.of(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9)) }
    }

    @Test
    fun `GUIA 10-34 the solvable check agrees with the BFS`() {
        val random = SeededRandom(3L)
        val distances = SlidingPuzzle.distanceTable()
        repeat(2000) {
            val tiles = (0..8).toMutableList()
            for (i in tiles.indices.reversed()) {
                val j = random.nextInt(i + 1)
                tiles[i] = tiles[j].also { tiles[j] = tiles[i] }
            }
            val reachable = distances[SlidingPuzzle.rank(tiles)] >= 0
            assertEquals(reachable, SlidingPuzzle.isSolvable(tiles), "$tiles")
        }
    }

    @Test
    fun `GUIA 10-34 the puzzle survives turning the phone as text`() {
        val puzzle = SlidingPuzzle.shuffled(11L)
        val text = puzzle.encode()
        assertEquals(9, text.length)
        assertEquals(puzzle, SlidingPuzzle.decode(text))
        assertNull(SlidingPuzzle.decode(""))
        assertNull(SlidingPuzzle.decode("12345678"))
        assertNull(SlidingPuzzle.decode("213456780"))
        assertNull(SlidingPuzzle.decode("12345678x"))
        assertNotEquals(SlidingPuzzle.SOLVED, puzzle)
    }
}
