package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 1: the minimum of the challenge is an option, off by default. */
class StatCardsTest {
    @Test
    fun withoutTheOptionThereAreMovesAndHints() {
        assertEquals(
            listOf(StatCard("Movimientos", "3"), StatCard("Pistas", "1", inline = true)),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = false, movesLeft = null),
        )
    }

    @Test
    fun withTheOptionTheMovesCardShowsTheMinimum() {
        assertEquals(
            listOf(StatCard("Movimientos", "3", "Mínimo: 4"), StatCard("Pistas", "1", inline = true)),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = true, movesLeft = null),
        )
    }

    @Test
    fun withTheMovesLeftOptionTheMovesCardShowsThem() {
        // GUIA.md section 10, improvement 19.
        assertEquals(
            listOf(StatCard("Movimientos", "3", "Faltan: 2"), StatCard("Pistas", "1", inline = true)),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = false, movesLeft = 2),
        )
    }

    @Test
    fun whileTheFirstSearchRunsTheLineKeepsItsPlace() {
        // GUIA.md section 10, improvement 19: the search runs off the main thread; the card does not jump.
        assertEquals(
            listOf(StatCard("Movimientos", "3", "Faltan: …"), StatCard("Pistas", "1", inline = true)),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = false, movesLeft = null, showMovesLeft = true),
        )
    }

    @Test
    fun bothOptionsGiveTwoLines() {
        assertEquals(
            listOf(StatCard("Movimientos", "3", "Mínimo: 4\nFaltan: 2"), StatCard("Pistas", "1", inline = true)),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = true, movesLeft = 2),
        )
    }
}
