package app.zor.ama

import app.zor.ama.core.Medal
import app.zor.ama.core.MedalTier
import kotlin.test.Test
import kotlin.test.assertEquals

/** The text of the Medallas screen (GUIA.md section 10, improvement 11). */
class MedalsScreenTest {
    @Test
    fun theCountSaysHowManyMedalsAreEarnedOfAll() {
        assertEquals("0 de ${Medal.entries.size} medallas", medalCountText(0))
        assertEquals("4 de 16 medallas", medalCountText(4))
    }

    @Test
    fun theMedalsOfOneSeriesShareTheEmblemAndDifferByMetal() {
        assertEquals(setOf(MedalEmblem.BOARD), setOf(Medal.GAMES_1, Medal.GAMES_10, Medal.GAMES_50).map { it.emblem }.toSet())
        assertEquals(setOf(MedalEmblem.FLAME), setOf(Medal.DAILY_STREAK_3, Medal.DAILY_STREAK_7).map { it.emblem }.toSet())
        assertEquals(MedalEmblem.entries.toSet(), Medal.entries.map { it.emblem }.toSet())
    }

    @Test
    fun theScreenReaderSaysTheMetalAndIfTheMedalIsNotEarned() {
        assertEquals("Medalla de platino", medalIconDescription(MedalTier.PLATINUM, earned = true))
        assertEquals("Medalla de diamante, sin ganar", medalIconDescription(MedalTier.DIAMOND, earned = false))
        assertEquals("Insignia", medalIconDescription(MedalTier.BADGE, earned = true))
        assertEquals("Medalla según el nivel, sin ganar", medalIconDescription(null, earned = false))
    }
}
