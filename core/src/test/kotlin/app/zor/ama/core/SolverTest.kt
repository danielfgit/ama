package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    // Example from notas/AMA.txt.
    private val exampleStart = board("Ca1 Da2 Rb1 Tc2 Ac3")

    /** Applies every move with Board.move, which throws on an illegal move. */
    private fun replay(start: Board, moves: List<Move>): Board = start.play(moves)

    /** Moves in long notation such as "a1-b3". Move.parse rejects anything else, for example "a1-b3-c2". */
    private fun moves(vararg text: String): List<Move> = text.map { Move.parse(it) }

    @Test
    fun `GUIA 5 example from the notes needs 8 moves`() {
        // Hand check (docs/SEGUIMIENTO.md, phase 3): lower bound 3 (knight) + 2 (rook) + 1 + 1 + 1 = 8.
        assertEquals(8, assertNotNull(Solver.solve(exampleStart, EXAMPLE_CHALLENGE)).minMoves)
    }

    @Test
    fun `GUIA 5 solution replays from start to target`() {
        val cases = listOf(
            exampleStart to EXAMPLE_CHALLENGE,
            TWO_ROOKS_TWO_BISHOPS to board("Tc1 Tc2 Aa1 Ab2 Ra3"),
        )
        for ((start, target) in cases) {
            val solution = assertNotNull(Solver.solve(start, target), "No solution for $start -> $target")
            assertEquals(target, replay(start, solution.moves))
        }
    }

    @Test
    fun `GUIA 5 the hand-checked sequence is legal`() {
        val sequence = moves("a1-b3", "b3-c1", "a2-b3", "c2-a2", "a2-a1", "c1-a2", "b1-c1", "c3-b2")
        assertEquals(EXAMPLE_CHALLENGE, replay(exampleStart, sequence))
    }

    // Solver contract, not a GUIA rule: GUIA.md section 5 says a challenge never starts solved.
    // The generator (phase 4) must reject 0-move challenges.
    @Test
    fun `solver returns 0 moves when start equals target`() {
        assertEquals(Solution(emptyList()), Solver.solve(exampleStart, exampleStart))
    }

    @Test
    fun `GUIA 5 one move away needs 1 move`() {
        val solution = Solver.solve(board("Ta1 Rc3"), board("Tb1 Rc3"))
        assertEquals(Solution(moves("a1-b1")), solution)
    }

    @Test
    fun `GUIA 4 swapped identical pieces need 0 moves`() {
        assertEquals(0, assertNotNull(Solver.solve(board("Ta1 Tc3"), board("Tc3 Ta1"))).minMoves)
    }

    @Test
    fun `GUIA 4 the search uses interchangeable pieces to find a shorter path`() {
        // On a 3x3 board the knight moves on the cycle a1-b3-c1-a2-c3-b1-a3-c2, so knights cannot pass each other.
        // The knight on b3 is already on a target square. If it had to stay there, the knight on a1 would need
        // the long way round to c1 (6 moves). Because knights are interchangeable, the b3 knight goes to c1
        // and the a1 knight takes its place: 2 moves.
        val solution = Solver.solve(board("Ca1 Cb3"), board("Cb3 Cc1"))
        assertEquals(Solution(moves("b3-c1", "a1-b3")), solution)
    }

    @Test
    fun `GUIA 5 unreachable target returns null`() {
        // A bishop never changes square colour.
        assertNull(Solver.solve(board("Aa1 Rc3"), board("Ab1 Rc3")))
        // A knight on b2 has no moves on a 3x3 board.
        assertNull(Solver.solve(board("Cb2 Rc3"), board("Ca1 Rc3")))
    }

    @Test
    fun `GUIA 5 solver is deterministic`() {
        // A fixed expected list, not two calls in one JVM: it also catches differences between runs and devices,
        // for example if move order starts to depend on hash iteration order.
        val expected = moves("a1-b3", "b3-c1", "a2-b3", "c2-a2", "a2-a1", "c1-a2", "b1-c1", "c3-b2")
        assertEquals(Solution(expected), Solver.solve(exampleStart, EXAMPLE_CHALLENGE))
    }

    @Test
    fun `GUIA 4 start and target with different pieces are rejected`() {
        assertFailsWith<IllegalArgumentException> { Solver.solve(board("Ta1 Rc3"), board("Ca1 Rc3")) }
        assertFailsWith<IllegalArgumentException> { Solver.solve(board("Ta1 Rc3"), board("Ta1")) }
    }

    @Test
    fun `GUIA 5 levels give the minimum of every board and agree with solve`() {
        val levels = Solver.levels(exampleStart)
        assertEquals(listOf(exampleStart), levels[0])
        assertTrue(EXAMPLE_CHALLENGE in levels[8])
        // Every board appears once, and levels[d] holds boards at exactly d moves.
        assertEquals(levels.sumOf { it.size }, levels.flatten().toSet().size)
        for (d in listOf(1, 4, 8)) for (b in levels[d].take(20)) assertEquals(d, Solver.solve(exampleStart, b)?.minMoves)
    }

    @Test
    fun `GUIA 3 the BFS reaches the known number of boards from 5 starts`() {
        // The number depends only on the movement rules. If it changes, the rules changed.
        val states = SAMPLE_STARTS.sumOf { start -> Solver.levels(start).sumOf { it.size } }
        assertEquals(SAMPLE_STARTS_STATES, states, "Reachable states changed: the movement rules changed")
    }

    @Test
    fun `GUIA 5 levels with maxDepth equal the first levels of the full search, in the same order`() {
        for (start in listOf(exampleStart, TWO_ROOKS_TWO_BISHOPS, TWO_BISHOPS_TWO_KNIGHTS)) {
            val full = Solver.levels(start)
            for (k in listOf(0, 1, 3, 9, full.lastIndex, full.size + 5)) {
                assertEquals(full.take(k + 1), Solver.levels(start, k), "start $start maxDepth $k")
            }
        }
        assertFailsWith<IllegalArgumentException> { Solver.levels(exampleStart, -1) }
    }
}
