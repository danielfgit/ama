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

    /**
     * docs/DISENO.md section 4: a piece shows on every square with a contrast of 3:1 or more, by its fill or by its
     * outline (the outline is what shows a garnet piece on a navy square).
     */
    @Test
    fun everyPieceShowsOnEverySquare() {
        for (color in app.zor.ama.core.PieceColor.entries) {
            // The flat squares and the lit and far corners of the polished squares (DISENO.md section 4: the least
            // favourable tone of a gradient counts).
            // Every theme of the journey (GUIA.md section 10, improvement 32).
            val squares = listOf(BoardColors.LightSquare, BoardColors.DarkSquare) +
                app.zor.ama.core.BoardTheme.entries.flatMap { squareLook(it).light + squareLook(it).dark }
            for (square in squares) {
                val outline = BoardColors.shadingOf(color).outline ?: BoardColors.outlineOf(color)
                val ratio = maxOf(contrast(BoardColors.piecesOf(color), square), contrast(BoardColors.outlineOf(color), square))
                val polished = maxOf(contrast(BoardColors.piecesOf(color), square), contrast(outline, square))
                assertTrue(polished >= 3.0, "polished $color on $square: contrast ${"%.2f".format(polished)} is under 3")
                assertTrue(ratio >= 3.0, "$color on $square: contrast ${"%.2f".format(ratio)} is under 3")
            }
        }
    }

    /** docs/DISENO.md section 4: the lit tones of the polished cards and banner keep the contrast of their texts. */
    @Test
    fun thePolishedTonesAreReadable() {
        for (palette in listOf(AmaPalettes.Noche, AmaPalettes.Dia)) {
            val pairs = mapOf(
                "card top" to (palette.onCard to cardTop(palette)),
                "banner top" to (palette.onBackground to bannerTop(palette)),
                "banner title" to (palette.bannerTitle to palette.banner),
                "banner title on top" to (palette.bannerTitle to bannerTop(palette)),
                // Step 6: the screen titles and the menu dedication use the same colour on the background.
                "title on top of background" to (palette.bannerTitle to palette.backgroundTop),
                "title on bottom of background" to (palette.bannerTitle to palette.backgroundBottom),
            )
            for ((name, colors) in pairs) {
                val ratio = contrast(colors.first, colors.second)
                assertTrue(ratio >= 4.5, "${palette.name}, $name: contrast ${"%.2f".format(ratio)} is under 4.5")
            }
        }
        assertTrue(!AmaPalettes.AltoContraste.polished, "high contrast stays flat (GUIA.md section 10, improvement 20)")
    }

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
