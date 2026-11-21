package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.GeneratorConfig
import app.zor.ama.core.SavedGame
import app.zor.ama.core.Side
import app.zor.ama.core.compare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 5: which game a finished game is compared with, and the texts of the comparison. */
class ComparePickTest {
    private val game = GameGenerator.generate(7L, GeneratorConfig.forChallenges(2))
    private val other = GameGenerator.generate(8L, GeneratorConfig.forChallenges(2))

    private fun finished(player: String?, g: app.zor.ama.core.Game = game, hints: Boolean = true): SavedGame {
        val s = GameSession.start(g, player = player)
        repeat(g.challenges.size) {
            repeat(s.challenge.minMoves) { s.hint() }
            if (s.status == GameStatus.CHALLENGE_SOLVED) s.next()
        }
        return s.toSaved()
    }

    private fun row(id: String, saved: SavedGame?) = LibraryRow(id, 0L, saved)

    @Test
    fun `GUIA 10-5 the opponent has the same challenges and is finished`() {
        val mine = finished("Maica")
        val rows = listOf(
            row("p-3", SavedGame.start(game)),
            row("p-2", finished(null, other)),
            row("p-1", finished("Ángel")),
        )
        assertEquals("p-1", findOpponent(rows, "p-0", mine)?.id)
    }

    @Test
    fun `GUIA 10-5 the game itself is never its own opponent`() {
        val mine = finished("Maica")
        assertNull(findOpponent(listOf(row("p-0", mine)), "p-0", mine))
    }

    @Test
    fun `GUIA 10-5 another person is better than an earlier game of the same player, and the newest comes first`() {
        val mine = finished("Maica")
        val rows = listOf(row("p-3", finished("Maica")), row("p-2", finished("Ángel")), row("p-1", finished("Ángel")))
        assertEquals("p-2", findOpponent(rows, "p-0", mine)?.id)
        // With nobody else, an earlier game of the same player still works (a game played again).
        assertEquals("p-3", findOpponent(listOf(row("p-3", finished("Maica"))), "p-0", mine)?.id)
    }

    @Test
    fun `GUIA 10-5 a damaged game or an unfinished one is skipped`() {
        val mine = finished("Maica")
        assertNull(findOpponent(listOf(row("p-1", null), row("p-2", SavedGame.start(game))), "p-0", mine))
    }

    @Test
    fun `GUIA 10-5 a card offers Comparar only with an opponent`() {
        val saved = finished("Maica")
        val withOpponent = libraryCard(row("p-0", saved), formatDate = { "hoy" }, opponentId = "p-1")
        assertEquals("p-1", withOpponent.opponentId)
        assertTrue(LibraryAction.COMPARE in libraryActions(withOpponent))
        assertEquals("Comparar", libraryActionText(LibraryAction.COMPARE, withOpponent))
        val without = libraryCard(row("p-0", saved), formatDate = { "hoy" })
        assertTrue(LibraryAction.COMPARE !in libraryActions(without))
        assertNull(without.opponentId)
    }

    @Test
    fun `GUIA 10-5 the cards of a library know the opponent of each finished game`() {
        val rows = listOf(row("p-2", finished("Ángel")), row("p-1", finished("Maica")), row("p-0", SavedGame.start(game)))
        val cards = libraryCards(rows, formatDate = { "hoy" })
        assertEquals(listOf("p-1", "p-2", null), cards.map { it.opponentId })
    }

    @Test
    fun `GUIA 10-5 the ids of a comparison survive turning the phone as one text`() {
        assertEquals("p-1-1111 p-2-2222", comparisonKey("p-1-1111", "p-2-2222"))
        assertEquals("p-1-1111" to "p-2-2222", parseComparisonKey("p-1-1111 p-2-2222"))
        assertNull(parseComparisonKey("p-1-1111"))
        assertNull(parseComparisonKey(""))
    }

    @Test
    fun `GUIA 10-5 the text of who wins`() {
        val a = finished("Maica")
        val comparison = compare(a, a.copy(player = "Ángel"))!!
        assertEquals(Side.TIE, comparison.winner)
        assertEquals("Empate", winnerText(comparison))
        // Another player who needed one move more in the first challenge loses.
        val slower = GameSession.start(game, player = "Ángel")
        val c = slower.challenge
        val wrong = c.start.successorsWithMoves().first { (_, b) -> app.zor.ama.core.Solver.solve(b, c.target)!!.moves.size >= c.minMoves }.first
        slower.play(wrong.from, wrong.to)
        repeat(game.challenges.size) {
            while (slower.status == GameStatus.PLAYING) slower.hint()
            if (slower.status == GameStatus.CHALLENGE_SOLVED) slower.next()
        }
        assertEquals("Gana Maica", winnerText(compare(a, slower.toSaved())!!))
        assertEquals("Gana Maica", winnerText(compare(slower.toSaved(), a)!!))
    }
}
