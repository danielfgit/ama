package app.zor.ama

import app.zor.ama.core.BoardTheme
import app.zor.ama.core.Journey
import app.zor.ama.core.JourneyStage
import kotlin.test.Test
import kotlin.test.assertEquals

/** GUIA.md section 10, improvement 32: the texts of the journey. */
class JourneyTextTest {
    @Test
    fun aClosedStageSaysTheStarsThatAreMissing() {
        assertEquals("Abierta", stageText(Journey(0), JourneyStage.SMALL))
        assertEquals("Faltan 50 estrellas", stageText(Journey(0), JourneyStage.LARGE))
        assertEquals("Falta 1 estrella", stageText(Journey(149), JourneyStage.HOLES))
    }

    @Test
    fun aThemeSaysIfItIsChosenOrHowToEarnIt() {
        assertEquals("Elegido", themeText(Journey(15), BoardTheme.WOOD, BoardTheme.WOOD))
        assertEquals("Sin elegir", themeText(Journey(20), BoardTheme.BLUE, BoardTheme.WOOD))
        assertEquals("Se gana con 100 estrellas", themeText(Journey(10), BoardTheme.MARBLE, BoardTheme.BLUE))
    }
}
