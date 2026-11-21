package app.zor.ama

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * GUIA.md section 10, improvement 13: light and dark mode. Every text of both palettes must be easy to read for
 * elderly players: a WCAG contrast of 4.5:1 or more on its background.
 */
class PaletteTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertReadable(palette: AmaPalette, minimum: Double = 4.5) {
        val pairs = mapOf(
            "text on top of background" to (palette.onBackground to palette.backgroundTop),
            "text on bottom of background" to (palette.onBackground to palette.backgroundBottom),
            "text on banner" to (palette.onBackground to palette.banner),
            "card" to (palette.onCard to palette.card),
            "undo" to (palette.onUndo to palette.undo),
            "back" to (palette.onBack to palette.back),
            "hint" to (palette.onHint to palette.hint),
            "disabled" to (palette.onDisabled to palette.disabled),
            "danger" to (palette.onDanger to palette.danger),
        )
        for ((name, colors) in pairs) {
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= minimum, "${palette.name}, $name: contrast ${"%.2f".format(ratio)} is under $minimum")
        }
    }

    @Test
    fun theDarkPaletteIsReadable() = assertReadable(AmaPalettes.Noche)

    @Test
    fun theLightPaletteIsReadable() = assertReadable(AmaPalettes.Dia)

    @Test
    fun theHighContrastPaletteHasAContrastOfSevenOrMore() = assertReadable(AmaPalettes.AltoContraste, minimum = 7.0)

    @Test
    fun theSettingsChooseThePalette() {
        assertTrue(AmaPalettes.of(lightMode = false) === AmaPalettes.Noche)
        assertTrue(AmaPalettes.of(lightMode = true) === AmaPalettes.Dia)
        assertTrue(AmaPalettes.of(lightMode = false, highContrast = true) === AmaPalettes.AltoContraste)
        // GUIA.md section 10, improvement 20: high contrast wins over the light mode.
        assertTrue(AmaPalettes.of(lightMode = true, highContrast = true) === AmaPalettes.AltoContraste)
    }

    @Test
    fun theStatusBarIconsAreDarkOnlyWithTheLightPalette() {
        assertTrue(isLightBackground(lightMode = true, highContrast = false))
        assertTrue(!isLightBackground(lightMode = true, highContrast = true), "high contrast is black")
        assertTrue(!isLightBackground(lightMode = false, highContrast = false))
    }
}
