package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GameStatus
import app.zor.ama.core.TimeLimit
import app.zor.ama.core.timeLimitMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 3: the card of each game in Mis partidas and the buttons of its dialog. */
class LibraryCardTest {
    private fun session(seed: Long) = GameSession.start(GameGenerator.generate(seed))

    private fun GameSession.solveAll() {
        repeat(game.challenges.size) {
            repeat(challenge.minMoves) { hint() }
            if (status == GameStatus.CHALLENGE_SOLVED) next()
        }
    }

    private fun row(s: GameSession?, id: String = "p-1-1111") = LibraryRow(id, 5_000L, s?.toSaved())

    private val date = { millis: Long -> "date($millis)" }

    @Test
    fun aGameInProgressShowsTheChallengeItIsOn() {
        val s = session(1L).also { it.hint() }
        val card = libraryCard(row(s), date)
        assertEquals("Partida · Fácil", card.title)
        assertEquals("date(5000)", card.whenText)
        assertEquals("Reto 1 / 7", card.status)
        assertFalse(card.finished)
        assertFalse(card.damaged)
    }

    @Test
    fun theStatusFollowsTheCurrentChallenge() {
        val s = session(1L)
        repeat(s.challenge.minMoves) { s.hint() }
        s.next()
        assertEquals("Reto 2 / 7", libraryCard(row(s), date).status)
    }

    @Test
    fun aFinishedGameShowsMovesAndStars() {
        val s = session(1L).also { it.solveAll() }
        val summary = s.summary
        val card = libraryCard(row(s), date)
        assertTrue(card.finished)
        assertEquals("Terminada · ${summary.totalMoves} jugadas · ${summary.totalStars} de 21 estrellas", card.status)
    }

    @Test
    fun oneMoveIsSingular() {
        assertEquals("1 jugada", movesText(1))
        assertEquals("2 jugadas", movesText(2))
        assertEquals("0 jugadas", movesText(0))
    }

    @Test
    fun theDailyChallengeNamesItsDate() {
        val s = GameSession.start(app.zor.ama.core.DailyChallenge.game(app.zor.ama.core.DayDate(2026, 11, 20)))
        assertEquals("Reto del día 20-11-2026", libraryCard(row(s), date).title)
    }

    @Test
    fun aDamagedGameSaysSoAndCanOnlyBeDeleted() {
        val card = libraryCard(row(null), date)
        assertTrue(card.damaged)
        assertEquals("Partida dañada", card.title)
        assertEquals("Solo se puede borrar", card.status)
        assertEquals(listOf(LibraryAction.DELETE, LibraryAction.CANCEL), libraryActions(card))
    }

    @Test
    fun theButtonsOfAGameInProgressAndOfAFinishedOne() {
        val playing = libraryCard(row(session(1L)), date)
        assertEquals(
            listOf(LibraryAction.OPEN, LibraryAction.VIEW, LibraryAction.AGAIN, LibraryAction.CHALLENGE, LibraryAction.SEND, LibraryAction.DELETE, LibraryAction.CANCEL),
            libraryActions(playing),
        )
        assertEquals("Continuar", libraryActionText(LibraryAction.OPEN, playing))
        val finished = libraryCard(row(session(1L).also { it.solveAll() }), date)
        assertEquals("Abrir", libraryActionText(LibraryAction.OPEN, finished))
        assertEquals("Ver jugadas", libraryActionText(LibraryAction.VIEW, finished))
        assertEquals("Jugar otra vez", libraryActionText(LibraryAction.AGAIN, finished))
        assertEquals("Enviar", libraryActionText(LibraryAction.SEND, finished))
        assertEquals("Borrar", libraryActionText(LibraryAction.DELETE, finished))
        assertEquals("Cancelar", libraryActionText(LibraryAction.CANCEL, finished))
    }

    @Test
    fun aGameLostByTimeSaysSoAndOpensAsAFinishedOne() {
        val s = GameSession.start(GameGenerator.generate(1L), TimeLimit.NORMAL)
        s.addTime(timeLimitMillis(s.challenge.minMoves, TimeLimit.NORMAL))
        val card = libraryCard(row(s), date)
        assertEquals("Perdida por tiempo", card.status)
        assertTrue(card.lost)
        assertTrue(card.finished, "it is over, so its button says Abrir, not Continuar")
        assertEquals("Abrir", libraryActionText(LibraryAction.OPEN, card))
        assertEquals(
            listOf(LibraryAction.OPEN, LibraryAction.VIEW, LibraryAction.AGAIN, LibraryAction.CHALLENGE, LibraryAction.SEND, LibraryAction.DELETE, LibraryAction.CANCEL),
            libraryActions(card),
        )
    }
}
