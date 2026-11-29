package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 7: the pawn, an optional piece. */
class PawnTest {
    private val withPawns = GeneratorConfig.forLevel(Difficulty.EASY, 7, GeneratorConfig.WITH_PAWNS)

    @Test
    fun `GUIA 10-7 the pawn moves one square up or down`() {
        assertEquals(listOf("b2"), board("Pb1").legalMoves(sq("b1")).map { it.toString() })
        assertEquals(squares("b1", "b3"), board("Pb2").legalMoves(sq("b2")))
        assertEquals(squares("a2"), board("Pa3").legalMoves(sq("a3")))
        assertEquals(squares("c2"), board("Pc1").legalMoves(sq("c1")))
    }

    @Test
    fun `GUIA 10-7 the pawn never moves sideways or diagonally`() {
        for (from in BoardShape.SMALL.squares) for (to in board("P$from").legalMoves(from)) {
            assertEquals(from.col, to.col, "$from-$to")
            assertEquals(1, kotlin.math.abs(from.row - to.row), "$from-$to")
        }
    }

    @Test
    fun `GUIA 10-7 another piece blocks the pawn, and there are no captures`() {
        assertEquals(squares("b3"), board("Pb2 Tb1").legalMoves(sq("b2")))
        assertEquals(emptySet(), board("Pb2 Tb1 Cb3").legalMoves(sq("b2")))
        assertFailsWith<IllegalArgumentException> { board("Pb2 Tb3").move(sq("b2"), sq("b3")) }
    }

    @Test
    fun `GUIA 10-7 every pawn move can be undone with the opposite move`() {
        for (from in BoardShape.SMALL.squares - sq("a1")) for (to in board("P$from Ra1").legalMoves(from)) {
            val start = board("P$from Ra1")
            val moved = start.move(from, to)
            assertEquals(start, moved.move(to, from), "$from-$to")
        }
    }

    @Test
    fun `GUIA 10-7 a pawn can be played by a Move and read back from text`() {
        assertEquals("Pb3", board("Pb2").move(Move.parse("b2-b3")).toString())
        assertEquals(PieceType.PAWN, board("Pb3").pieceAt(sq("b3")))
        assertEquals('P', PieceType.PAWN.letter)
        assertEquals(PieceType.PAWN, PieceType.fromLetter('P'))
    }

    @Test
    fun `GUIA 10-7 at most 2 pawns, and two pawns are interchangeable`() {
        assertEquals(2, PieceType.PAWN.maxPerGame)
        assertFailsWith<IllegalArgumentException> { board("Pa1 Pa2 Pa3") }
        assertEquals(board("Pa1 Pc3"), board("Pc3 Pa1"))
        // Two pawns swapped give the same board: the same state for the BFS.
        assertEquals(1, Solver.solve(board("Pa1 Pb3 Rc1"), board("Pa1 Pb3 Rc2"))!!.moves.size)
    }

    @Test
    fun `GUIA 10-7 the pawn adds to the piece limit like any piece`() {
        assertFailsWith<IllegalArgumentException> { board("Ra1 Db1 Tc1 Aa2 Cb2 Pc2 Ta3") }
    }

    @Test
    fun `GUIA 10-7 the algebraic notation of a pawn move uses the letter P`() {
        assertEquals("Pb3", Move.parse("b2-b3").toAlgebraic(board("Pb2")))
        // Two pawns that can reach the same square: the origin is added.
        assertEquals("P1a2", Move.parse("a1-a2").toAlgebraic(board("Pa1 Pa3")))
    }

    @Test
    fun `GUIA 10-7 with pawns there are 70 sets of 5 pieces, 48 with a pawn`() {
        val sets = withPawns.pieceSets
        assertEquals(70, sets.size)
        assertEquals(48, sets.count { PieceType.PAWN in it })
        assertTrue(sets.all { it.size == 5 && it.count { t -> t == PieceType.PAWN } <= 2 })
    }

    @Test
    fun `GUIA 10-7 without pawns nothing changes, the seed 1 stays the same game`() {
        assertEquals(22, GeneratorConfig.DEFAULT.pieceSets.size)
        assertEquals(GameGenerator.generate(1L), GameGenerator.generate(1L, GeneratorConfig.forLevel(Difficulty.EASY, 7)))
        assertTrue(GameGenerator.generate(1L).pieces.none { it == PieceType.PAWN })
    }

    @Test
    fun `GUIA 10-7 a game with pawns is determined by its seed, solvable and inside its ranges`() {
        var withPawn = 0
        for (seed in 1L..40L) {
            val game = GameGenerator.generate(seed, withPawns)
            assertEquals(game, GameGenerator.generate(seed, withPawns), "seed $seed")
            if (PieceType.PAWN in game.pieces) withPawn++
            for (c in game.challenges) {
                assertEquals(c.minMoves, Solver.solve(c.start, c.target)!!.moves.size, "seed $seed")
                assertTrue(c.minMoves in withPawns.ranges[c.number - 1], "seed $seed challenge ${c.number}")
            }
        }
        // 48 of 70 sets have a pawn, so about two games out of three.
        assertTrue(withPawn in 15..38, "games with a pawn: $withPawn of 40")
    }

    @Test
    fun `GUIA 10-7 a pawn game can be played, saved, read and restored`() {
        val seedWithPawn = (1L..200L).first { PieceType.PAWN in GameGenerator.generate(it, withPawns).pieces }
        val pawnGame = GameGenerator.generate(seedWithPawn, withPawns)
        assertTrue(PieceType.PAWN in pawnGame.pieces)
        val session = GameSession.start(pawnGame)
        val first = Solver.solve(pawnGame.challenges[0].start, pawnGame.challenges[0].target)!!.moves
        for (move in first) session.play(move.from, move.to)
        val text = SaveFormat.encode(session.toSaved())
        assertTrue("P" in text)
        val back = SaveFormat.restore(SaveFormat.decode(text))
        assertEquals(pawnGame, back)
    }

    @Test
    fun `GUIA 8 a save without pawns loads the same with pawns known`() {
        val game = GameGenerator.generate(1L)
        val text = SaveFormat.encode(SavedGame.start(game))
        assertEquals(game, SaveFormat.restore(SaveFormat.decode(text)))
    }

    @Test
    fun `GUIA 10-28 hard levels with pawns are drawn without trouble`() {
        for (level in Difficulty.entries) {
            val config = GeneratorConfig.forLevel(level, level.packChallenges, GeneratorConfig.WITH_PAWNS)
            val game = GameGenerator.generate(5L, config)
            assertEquals(level.packChallenges, game.challenges.size)
        }
    }
}
