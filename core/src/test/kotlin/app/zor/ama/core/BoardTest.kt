package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardTest {
    @Test
    fun `GUIA 9 example challenge parses into 5 pieces`() {
        val b = board("Ta1 Ca2 Ab2 Db3 Rc1")
        assertEquals(PieceType.ROOK, b.pieceAt(sq("a1")))
        assertEquals(PieceType.KNIGHT, b.pieceAt(sq("a2")))
        assertEquals(PieceType.BISHOP, b.pieceAt(sq("b2")))
        assertEquals(PieceType.QUEEN, b.pieceAt(sq("b3")))
        assertEquals(PieceType.KING, b.pieceAt(sq("c1")))
        assertNull(b.pieceAt(sq("c3")))
    }

    @Test
    fun `GUIA 3 move returns a new board and leaves the original unchanged`() {
        val before = board("Ta1 Rc3")
        val after = before.move(sq("a1"), sq("a3"))
        assertEquals(PieceType.ROOK, before.pieceAt(sq("a1")))
        assertNull(after.pieceAt(sq("a1")))
        assertEquals(PieceType.ROOK, after.pieceAt(sq("a3")))
    }

    @Test
    fun `GUIA 3 illegal move is rejected`() {
        assertFailsWith<IllegalArgumentException> { board("Ta1").move(sq("a1"), sq("b2")) }
        assertFailsWith<IllegalArgumentException> { board("Ta1").move(sq("b1"), sq("b2")) }
    }

    @Test
    fun `GUIA 4 boards with swapped identical pieces are equal`() {
        // Two rooks are interchangeable: the board only records the type on each square.
        assertEquals(board("Ta1 Tc3 Rb2"), board("Tc3 Ta1 Rb2"))
        assertEquals(board("Ta1 Tc3 Rb2").hashCode(), board("Tc3 Ta1 Rb2").hashCode())
    }

    @Test
    fun `GUIA 4 boards with different pieces differ`() {
        assertNotEquals(board("Ta1 Rb2"), board("Aa1 Rb2"))
    }

    @Test
    fun `GUIA 2 maximum pieces per type`() {
        assertEquals(1, PieceType.KING.maxPerGame)
        assertEquals(1, PieceType.QUEEN.maxPerGame)
        assertEquals(2, PieceType.ROOK.maxPerGame)
        assertEquals(2, PieceType.BISHOP.maxPerGame)
        assertEquals(2, PieceType.KNIGHT.maxPerGame)
    }

    @Test
    fun `GUIA 3 no check, king may step onto squares the queen attacks`() {
        // There are no enemy pieces and no check. The queen on a1 attacks b1 and b2.
        // The king on c1 may still move to both squares.
        val b = board("Rc1 Da1")
        val attacked = b.legalMoves(sq("a1")) // squares the queen reaches
        val kingMoves = b.legalMoves(sq("c1"))
        assertEquals(squares("b1", "b2"), attacked.intersect(kingMoves))
        assertEquals(squares("b1", "b2", "c2"), kingMoves)
    }

    @Test
    fun `GUIA 3 player can move any piece in any order, no turns`() {
        // The same player moves the rook, then the knight, then the rook again. No piece or colour has a turn.
        val b = board("Ta1 Cc1").move(sq("a1"), sq("a2")).move(sq("c1"), sq("b3")).move(sq("a2"), sq("a3"))
        assertEquals(board("Ta3 Cb3"), b)
    }

    @Test
    fun `GUIA 9 letters are Spanish`() {
        assertEquals(listOf('R', 'D', 'T', 'A', 'C'),
            listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).map { it.letter })
    }

    @Test
    fun `GUIA 2 board rejects more pieces of a type than the maximum`() {
        assertFailsWith<IllegalArgumentException> { board("Ta1 Tb1 Tc1") }
        assertFailsWith<IllegalArgumentException> { board("Ra1 Rb1") }
        assertFailsWith<IllegalArgumentException> { board("Da1 Db1") }
        assertFailsWith<IllegalArgumentException> { board("Aa1 Ab1 Ac1") }
        assertFailsWith<IllegalArgumentException> { board("Ca1 Cb1 Cc1") }
        assertFailsWith<IllegalArgumentException> {
            Board.of(mapOf(sq("a1") to PieceType.ROOK, sq("b1") to PieceType.ROOK, sq("c1") to PieceType.ROOK))
        }
    }

    @Test
    fun `GUIA 2 board accepts the maximum of every type`() {
        assertEquals(2, board("Ta1 Tb1").occupied.size)
        assertEquals(2, board("Aa1 Ab1").occupied.size)
        assertEquals(2, board("Ca1 Cb1").occupied.size)
    }

    @Test
    fun `GUIA 2 board rejects more than 6 pieces`() {
        // 7 pieces: R D T T A C C is legal per type but exceeds the most pieces of a game (improvement 29).
        assertFailsWith<IllegalArgumentException> { board("Ra1 Db1 Tc1 Ta2 Ab2 Cc2 Ca3") }
    }

    @Test
    fun `occupied map cannot be used to mutate the board`() {
        // Two pieces, and one board built by move(): a single-piece map would already be immutable by itself.
        for (b in listOf(board("Ta1 Rc3"), board("Ta1 Rb3").move(sq("b3"), sq("c3")))) {
            val before = b.toString()
            @Suppress("UNCHECKED_CAST")
            val m = b.occupied as? MutableMap<Square, PieceType>
            if (m != null) m[sq("b2")] = PieceType.QUEEN
            assertTrue(b.isEmpty(sq("b2")), "board mutated through occupied")
            assertEquals(before, b.toString())
        }
    }

    @Test
    fun `hashCode is stable between JVM runs`() {
        // Literal values: they depend only on square coordinates and enum ordinals, never on identity hashes.
        // The hash comes from the packed board: 3 bits per square (index row * 4 + col), value = PieceType ordinal + 1.
        // Ta1: square 0, ROOK(2) + 1 = 3. Ta1 Cb2: plus square 5 (shift 15), KNIGHT(4) + 1 = 5.
        assertEquals(3, board("Ta1").hashCode())
        assertEquals(3 + (5 shl 15), board("Ta1 Cb2").hashCode())
        assertEquals(board("Cb2 Ta1").hashCode(), board("Ta1 Cb2").hashCode())
    }

    @Test
    fun `GUIA 9 parse accepts any Unicode space between pieces`() {
        // Non-breaking space, as in text pasted from WhatsApp or email, plus tab and newline.
        assertEquals(board("Ta1 Ca2 Ab2"), board("Ta1\u00A0Ca2\tAb2\n"))
        assertEquals(board("Ta1 Ca2"), board("\u00A0Ta1\u2007Ca2\u202F"))
        // GUIA 9: zero-width space and direction marks, from pasted chat text.
        assertEquals(board("Ta1 Ca2"), board("\u200BTa1\u200BCa2\u200E\u200F"))
        assertEquals(board("Ta1 Ca2"), board("\uFEFFTa1 Ca2"))
    }

    @Test
    fun `GUIA 9 parse explains lowercase piece letter`() {
        val e = assertFailsWith<IllegalArgumentException> { board("ta1") }
        assertContains(e.message.orEmpty(), "uppercase")
    }

    @Test
    fun `GUIA 9 parse explains uppercase column`() {
        val e = assertFailsWith<IllegalArgumentException> { board("TA1") }
        assertContains(e.message.orEmpty(), "lowercase")
    }

    @Test
    fun `GUIA 9 parse explains the expected format for a wrong token`() {
        val e = assertFailsWith<IllegalArgumentException> { board("T a1") }
        assertContains(e.message.orEmpty(), "Ta1")
        assertContains(e.message.orEmpty(), "'T'")
        assertContains(assertFailsWith<IllegalArgumentException> { board("Ta10") }.message.orEmpty(), "Ta1")
    }

    @Test
    fun `GUIA 9 parse names the token with an invalid square`() {
        val e = assertFailsWith<IllegalArgumentException> { board("Td4") }
        assertContains(e.message.orEmpty(), "'Td4'")
    }

    @Test
    fun `GUIA 3 successors lists one board per legal move of every piece`() {
        val b = board("Ta1 Cc1 Rb3")
        val expected = BoardShape.SMALL.squares.flatMap { from -> b.legalMoves(from).map { to -> b.move(from, to) } }
        assertEquals(expected.size, b.successors().size)
        assertEquals(expected.toSet(), b.successors().toSet())
    }

    @Test
    fun `GUIA 3 successors is empty when no piece can move`() {
        // A knight on the centre square has no jumps inside a 3x3 board.
        assertTrue(board("Cb2").successors().isEmpty())
        assertTrue(Board.of(emptyMap()).successors().isEmpty())
    }

    @Test
    fun `GUIA 3 successors skip a blocked piece`() {
        // The rook on a1 is blocked by b1 and a2. Only the king and the knight give successors.
        val b = board("Ta1 Rb1 Ca2")
        assertTrue(b.legalMoves(sq("a1")).isEmpty())
        val expected = b.legalMoves(sq("b1")).size + b.legalMoves(sq("a2")).size
        assertEquals(expected, b.successors().size)
    }

    @Test
    fun `successors order depends only on the board value`() {
        val parsed = board("Ta1 Cb3 Rc2")
        val viaMoves = board("Ta1 Cb3 Rc1").move(sq("c1"), sq("c2"))
        val reversed = Board.of(linkedMapOf(sq("c2") to PieceType.KING, sq("b3") to PieceType.KNIGHT, sq("a1") to PieceType.ROOK))
        assertEquals(parsed, viaMoves)
        assertEquals(parsed.successors(), viaMoves.successors())
        assertEquals(parsed.successors(), reversed.successors())
    }

    @Test
    fun `successors come in a fixed order, squares a1 to c3 and then the directions of each piece`() {
        // Rook on a1: east b1 c1, then north a2 a3. Knight on b3: only c1 is free (a1 is taken).
        val expected = listOf("a1-b1", "a1-c1", "a1-a2", "a1-a3", "b3-c1")
        assertEquals(expected, board("Ta1 Cb3").successorsWithMoves().map { it.first.toString() })
        // The same order for the sets that legalMoves returns.
        assertEquals(listOf("b1", "c1", "a2", "a3"), board("Ta1 Cb3").legalMoves(sq("a1")).map { it.toString() })
        // Queen on b2: east, west, north, south, then the diagonals (1,1) (1,-1) (-1,1) (-1,-1).
        assertEquals(
            listOf("c2", "a2", "b3", "b1", "c3", "c1", "a3", "a1"),
            board("Db2").legalMoves(sq("b2")).map { it.toString() },
        )
    }

    @Test
    fun `GUIA 3 successors leave the original board unchanged`() {
        val b = board("Ta1 Rc3")
        b.successors()
        assertEquals(board("Ta1 Rc3"), b)
    }

    @Test
    fun `GUIA 9 toString uses the notation order of the example`() {
        assertEquals("Ta1 Ca2 Ab2 Db3 Rc1", board("Rc1 Db3 Ab2 Ca2 Ta1").toString())
    }

    @Test
    fun `GUIA 9 parse and toString round trip`() {
        for (text in listOf("Ta1 Ca2 Ab2 Db3 Rc1", "Ta1 Tb1 Ac3 Aa3 Rb2", "Ca1 Cb1 Tc3 Aa3 Db2", "Rb2")) {
            val b = board(text)
            assertEquals(b, board(b.toString()))
            assertEquals(b.toString(), board(b.toString()).toString())
        }
        assertEquals("", Board.of(emptyMap()).toString())
        assertEquals(Board.of(emptyMap()), board(""))
    }
}
