package app.zor.ama

import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.GeneratorConfig
import app.zor.ama.core.SaveFormat
import app.zor.ama.core.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 5: sending a challenge. */
class ChallengeTest {
    private val game = GameGenerator.generate(7L, GeneratorConfig.forChallenges(3))

    @Test
    fun `GUIA 10-5 a challenge text carries the name of who sends it and no moves`() {
        val s = GameSession.start(game, player = "Maica")
        s.hint(); s.hint()
        val text = challengeText(s.toSaved(), "Maica")
        assertNotNull(text)
        val saved = SaveFormat.decode(text)
        assertEquals("Maica", saved.challengeFrom)
        assertNull(saved.player)
        assertEquals(1, saved.currentChallenge)
        assertEquals(listOf(emptyList()), saved.history)
        assertEquals(game.challenges, saved.challenges)
    }

    @Test
    fun `GUIA 10-5 without a name in the settings there is no challenge`() {
        val saved = GameSession.start(game).toSaved()
        assertNull(challengeText(saved, ""))
        assertNull(challengeText(saved, "   "))
        assertEquals("Para desafiar, escribe tu nombre en Ajustes", NEED_NAME_TO_CHALLENGE)
    }

    @Test
    fun `GUIA 10-5 the name of the settings is cleaned like in the result`() {
        val saved = GameSession.start(game).toSaved()
        assertEquals("Maica", SaveFormat.decode(challengeText(saved, "  Maica ")!!).challengeFrom)
        assertEquals(Settings.NAME_MAX, SaveFormat.decode(challengeText(saved, "x".repeat(40))!!).challengeFrom!!.length)
    }

    @Test
    fun `GUIA 10-5 the player of a new game is the name of the settings, or none`() {
        assertEquals("Maica", playerNameOf(Settings(playerName = " Maica ")))
        assertNull(playerNameOf(Settings(playerName = "")))
        assertNull(playerNameOf(Settings(playerName = "   ")))
    }

    @Test
    fun `GUIA 10-5 playing again writes the name of who plays now, not the one of the original`() {
        val s = GameSession.start(game, player = "Maica")
        assertEquals("Ángel", playAgain(s.toSaved(), "p-3-3333", "Ángel").toSaved().player)
        assertNull(playAgain(s.toSaved(), "p-3-3333", null).toSaved().player)
    }

    @Test
    fun `GUIA 10-5 a game received as a challenge says who sent it`() {
        val saved = GameSession.start(game).toSaved().asChallenge("Maica")
        val card = libraryCard(LibraryRow("p-1-1", 0L, saved), formatDate = { "hoy" })
        assertEquals("Desafío de Maica · Fácil", card.title)
        assertEquals("Reto 1 / 3", card.status)
        assertEquals("Desafío de Maica", challengeLine(saved.challengeFrom))
        assertNull(challengeLine(null))
    }

    @Test
    fun `GUIA 10-5 every game of Mis partidas can be challenged`() {
        val card = libraryCard(LibraryRow("p-1-1", 0L, GameSession.start(game).toSaved()), formatDate = { "hoy" })
        assertTrue(LibraryAction.CHALLENGE in libraryActions(card))
        assertEquals("Desafiar", libraryActionText(LibraryAction.CHALLENGE, card))
        assertTrue(LibraryAction.CHALLENGE !in libraryActions(libraryCard(LibraryRow("p-2-2", 0L, null), formatDate = { "hoy" })))
    }
}
