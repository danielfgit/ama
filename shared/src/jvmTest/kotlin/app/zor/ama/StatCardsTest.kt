package app.zor.ama

import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 1: the minimum of the challenge is an option, off by default. */
class StatCardsTest {
    @Test
    fun withoutTheOptionThereAreMovesAndHints() {
        assertEquals(
            listOf(StatCard("Movimientos", "3"), StatCard("Pistas", "1")),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = false),
        )
    }

    @Test
    fun withTheOptionTheMovesCardShowsTheMinimum() {
        assertEquals(
            listOf(StatCard("Movimientos", "3", "Mínimo: 4"), StatCard("Pistas", "1")),
            statCards(moves = 3, hints = 1, minMoves = 4, showMinimum = true),
        )
    }
}
