package app.zor.ama

import app.zor.ama.core.BoardTheme
import app.zor.ama.core.Journey
import app.zor.ama.core.Variant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 32: the texts of the journey and of the locked options. */
class JourneyTextTest {
    @Test
    fun aLockedOptionSaysTheStarsThatAreMissing() {
        assertEquals("Faltan 50 estrellas", lockedText(Journey(0), Variant.LARGE_BOARD))
        assertEquals("Falta 1 estrella", lockedText(Journey(74), Variant.HOLES))
        assertNull(lockedText(Journey(75), Variant.HOLES))
        assertNull(lockedText(Journey(0, openAll = true), Variant.BLIND))
    }

    @Test
    fun aVariantOfTheLadderSaysWhereToTurnItOn() {
        assertEquals("Faltan 20 estrellas", variantText(Journey(10), Variant.SIX_PIECES))
        assertEquals("Abierto. Se activa en «Ajustes».", variantText(Journey(30), Variant.SIX_PIECES))
    }

    @Test
    fun aThemeSaysIfItIsChosenOrHowToEarnIt() {
        assertEquals("Elegido", themeText(Journey(15), BoardTheme.WOOD, BoardTheme.WOOD))
        assertEquals("Sin elegir", themeText(Journey(20), BoardTheme.BLUE, BoardTheme.WOOD))
        assertEquals("Se gana con 100 estrellas", themeText(Journey(10), BoardTheme.MARBLE, BoardTheme.BLUE))
    }

    /** GUIA.md section 10, improvement 32: a locked theme is a surprise, without its name. */
    @Test
    fun aLockedThemeHidesItsName() {
        assertEquals("Nuevo tema", themeTitle(Journey(219), BoardTheme.STEEL_BRONZE))
        assertEquals("Tema Acero y bronce", themeTitle(Journey(220), BoardTheme.STEEL_BRONZE))
        assertEquals("Tema Nácar y ébano", themeTitle(Journey(0, openAll = true), BoardTheme.NACRE_EBONY))
        assertEquals("Tema Azul", themeTitle(Journey(0), BoardTheme.BLUE))
    }
}
