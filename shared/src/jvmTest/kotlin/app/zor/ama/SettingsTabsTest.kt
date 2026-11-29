package app.zor.ama

import androidx.compose.runtime.saveable.SaverScope
import app.zor.ama.core.BoardShape
import app.zor.ama.core.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: the three tabs of the settings and the rows of each one. */
class SettingsTabsTest {
    private fun state(restored: Restored = Restored()) = AppState(
        MemoryGameLibrary(), MemoryTextStore(), MemoryTextStore(), MemoryTextStore(), NoGameFiles,
        CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined, restored,
    )

    private val saver = appStateSaver { state(restored = it) }

    private fun save(s: AppState): List<String> = SaverScope { true }.run { with(saver) { save(s) } }!!

    private fun titles(tab: SettingsTab, settings: Settings = Settings(), showVibration: Boolean = false) =
        settingsRows(tab, settings, showVibration).map { it.title }

    // ---- Help lines ----

    @Test
    fun personalizadoSaysWhenItLosesTheMedals() {
        // GUIA.md section 10, improvement 25: Personalizado with the values of the level still gives medals.
        assertEquals("Elegir retos y tiempo. Si cambian, sin medallas.", rowHelp(SettingsRow.CUSTOM, Settings()))
        assertEquals("Elegir el tiempo. Si cambia, sin medallas.", rowHelp(SettingsRow.CUSTOM, Settings(boardSize = BoardShape.LARGE_SIDE)))
    }

    // ---- The chosen tab ----

    @Test
    fun theSettingsOpenOnTheGameTab() {
        val s = state()
        s.openSettings()
        assertEquals(SettingsTab.GAME, s.settingsTab)
        s.selectSettingsTab(SettingsTab.LOOK)
        s.leaveSettings()
        s.openSettings()
        assertEquals(SettingsTab.GAME, s.settingsTab)
    }

    @Test
    fun theTabStaysAfterTheAdvancedScreen() {
        val s = state()
        s.openSettings()
        s.selectSettingsTab(SettingsTab.LOOK)
        s.openAdvanced()
        s.leaveAdvanced()
        assertEquals(SettingsTab.LOOK, s.settingsTab)
    }

    @Test
    fun theTabSurvivesTurningThePhone() {
        val s = state()
        s.openSettings()
        s.selectSettingsTab(SettingsTab.HELP)
        assertEquals(SettingsTab.HELP, saver.restore(save(s))!!.settingsTab)
    }

    @Test
    fun aShortOrUnknownSavedTabGivesTheGameTab() {
        val texts = save(state())
        assertEquals(SettingsTab.GAME, saver.restore(texts.take(7))!!.settingsTab)
        assertEquals(SettingsTab.GAME, saver.restore(texts.take(7) + "NOPE")!!.settingsTab)
    }

    // ---- The rows ----

    @Test
    fun eachTabHasItsRowsInOrder() {
        assertEquals(listOf("Tablero", "Piezas", "Dificultad", "Personalizado", "Peones", "A ciegas", "Tu nombre"), titles(SettingsTab.GAME))
        assertEquals(listOf("En su sitio", "Mínimo", "Faltan", "Pista suave", "Explicación"), titles(SettingsTab.HELP))
        assertEquals(listOf("Sonido", "Animaciones", "Modo claro", "Alto contraste"), titles(SettingsTab.LOOK))
    }

    @Test
    fun theOptionsByHandOnlyShowWithPersonalizado() {
        assertEquals(
            listOf("Tablero", "Piezas", "Dificultad", "Personalizado", "Retos", "Tiempo", "Peones", "A ciegas", "Tu nombre"),
            titles(SettingsTab.GAME, Settings(custom = true)),
        )
        assertEquals(
            listOf("Tablero", "Piezas", "Dificultad", "Personalizado", "Retos", "Tiempo", "Ritmo", "Peones", "A ciegas", "Tu nombre"),
            titles(SettingsTab.GAME, Settings(custom = true, timeLimitOn = true)),
        )
        // The time by hand does not count without Personalizado.
        assertEquals(
            listOf("Tablero", "Piezas", "Dificultad", "Personalizado", "Peones", "A ciegas", "Tu nombre"),
            titles(SettingsTab.GAME, Settings(timeLimitOn = true)),
        )
    }

    @Test
    fun on4x4ThereAreNoPiecesNorChallengesToChoose() {
        // GUIA.md section 10, improvement 29.
        assertEquals(
            listOf("Tablero", "Agujeros", "Dificultad", "Personalizado", "Tiempo", "Peones", "A ciegas", "Tu nombre"),
            titles(SettingsTab.GAME, Settings(boardSize = 4, custom = true)),
        )
    }

    @Test
    fun vibrationOnlyShowsWhereTheDeviceCanVibrate() {
        assertEquals(
            listOf("Sonido", "Animaciones", "Vibración", "Modo claro", "Alto contraste"),
            titles(SettingsTab.LOOK, showVibration = true),
        )
    }

    @Test
    fun everyRowHasATitleAndAHelpLine() {
        for (row in SettingsRow.entries) assertTrue(row.title.isNotBlank() && row.help.isNotBlank(), row.name)
    }
}
