package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** GUIA.md section 10, improvement 32: the texts of the journey and of the locked options. */
class JourneyTextTest {
    @Test
    fun `GUIA 10-32 a locked option says the stars that are missing`() {
        assertEquals("Faltan 50 estrellas", JourneyText.locked(Journey(0), Variant.LARGE_BOARD))
        assertEquals("Falta 1 estrella", JourneyText.locked(Journey(74), Variant.HOLES))
        assertNull(JourneyText.locked(Journey(75), Variant.HOLES))
        assertNull(JourneyText.locked(Journey(0, openAll = true), Variant.BLIND))
    }

    @Test
    fun `GUIA 10-32 the screen reader says a locked option is locked and the stars missing`() {
        assertEquals("Bloqueado. Faltan 50 estrellas", JourneyText.lockedState("Faltan 50 estrellas"))
    }

    @Test
    fun `GUIA 10-32 a variant of the ladder says where to turn it on`() {
        assertEquals("Faltan 20 estrellas", JourneyText.variant(Journey(10), Variant.SIX_PIECES))
        assertEquals("Abierto. Se activa en «Ajustes».", JourneyText.variant(Journey(30), Variant.SIX_PIECES))
    }

    @Test
    fun `GUIA 10-32 a theme says if it is chosen or how to earn it`() {
        assertEquals("Elegido", JourneyText.theme(Journey(15), BoardTheme.WOOD, BoardTheme.WOOD))
        assertEquals("Sin elegir", JourneyText.theme(Journey(20), BoardTheme.BLUE, BoardTheme.WOOD))
        assertEquals("Se gana con 100 estrellas", JourneyText.theme(Journey(10), BoardTheme.MARBLE, BoardTheme.BLUE))
    }

    @Test
    fun `GUIA 10-32 a locked theme is a surprise without its name`() {
        assertEquals("Nuevo tema", JourneyText.themeTitle(Journey(219), BoardTheme.STEEL_BRONZE))
        assertEquals("Tema Acero y bronce", JourneyText.themeTitle(Journey(220), BoardTheme.STEEL_BRONZE))
        assertEquals("Tema Nácar y ébano", JourneyText.themeTitle(Journey(0, openAll = true), BoardTheme.NACRE_EBONY))
        assertEquals("Tema Azul", JourneyText.themeTitle(Journey(0), BoardTheme.BLUE))
    }

    @Test
    fun `GUIA 10-32 one star and many stars`() {
        assertEquals("1 estrella", JourneyText.stars(1))
        assertEquals("0 estrellas", JourneyText.stars(0))
        assertEquals("150 estrellas", JourneyText.stars(150))
    }
}
