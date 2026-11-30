package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 8: the first steps (the explanation in 3 steps and the notice when the player is stuck). */
class FirstStepsTest {
    @Test
    fun `GUIA 10-8 a new installation has not seen the explanation`() {
        assertFalse(Settings().tutorialSeen)
    }

    @Test
    fun `GUIA 10-8 a settings file without the field shows the explanation`() {
        assertFalse(SettingsFormat.decode("""{"markPlaced": true}""").tutorialSeen)
    }

    @Test
    fun `GUIA 10-8 the explanation seen is saved`() {
        val seen = Settings(tutorialSeen = true)
        assertEquals(seen, SettingsFormat.decode(SettingsFormat.encode(seen)))
    }

    @Test
    fun `GUIA 10-8 restoring the settings keeps the explanation seen`() {
        assertTrue(Settings(tutorialSeen = true, markPlaced = true).resetKeepingName().tutorialSeen)
    }

    @Test
    fun `GUIA 10-8 the notice comes after 20 s without events in challenge 1`() {
        assertEquals(20_000L, StuckHint.STUCK_MILLIS)
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 19_999))
        assertTrue(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 20_000))
    }

    @Test
    fun `GUIA 10-8 the notice is only for challenge 1`() {
        assertFalse(StuckHint.show(challengeNumber = 2, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 60_000))
    }

    @Test
    fun `GUIA 10-8 an event or a chosen piece takes the notice away`() {
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = false, pieceChosen = false, playing = true, elapsedMillis = 60_000))
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = true, playing = true, elapsedMillis = 60_000))
    }

    @Test
    fun `GUIA 10-8 the 20 s count from the last piece released`() {
        // A piece chosen at 10 s and released at 25 s: the notice waits until 45 s.
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 26_000, releasedAtMillis = 25_000))
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 44_999, releasedAtMillis = 25_000))
        assertTrue(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = true, elapsedMillis = 45_000, releasedAtMillis = 25_000))
    }

    @Test
    fun `GUIA 10-8 the text of the notice`() {
        assertEquals("Toque una pieza para moverla", StuckHint.TEXT)
    }

    @Test
    fun `GUIA 10-8 a stuck player's Pista beats with animations and always has a gold frame`() {
        assertEquals(HintFrame.GOLD, HintButton.frame(marking = false, stuck = true))
        assertTrue(HintButton.pulses(stuck = true, animations = true))
        assertFalse(HintButton.pulses(stuck = true, animations = false))
        assertFalse(HintButton.pulses(stuck = false, animations = true))
        assertEquals(HintFrame.NONE, HintButton.frame(marking = false, stuck = false))
    }

    @Test
    fun `GUIA 10-8 no notice when the challenge is not being played`() {
        assertFalse(StuckHint.show(challengeNumber = 1, noEvents = true, pieceChosen = false, playing = false, elapsedMillis = 60_000))
    }
}
