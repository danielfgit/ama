package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.nunito_bold
import ama.shared.generated.resources.nunito_regular
import ama.shared.generated.resources.nunito_semibold
import ama.shared.generated.resources.playfair_display_bold
import ama.shared.generated.resources.playfair_display_bold_italic
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font

/**
 * The fonts of the design (docs/DISENO.md section 6). Both are under the SIL Open Font License (docs/licencias).
 * [text]: Nunito, a rounded sans with a plain zero, for every number and text (Atkinson Hyperlegible was tried first:
 * its zero has a slash, which can look strange to the players). [title]: Playfair Display, a classic serif, for
 * titles and messages such as "¡Reto completado!".
 */
object AmaFonts {
    @Composable
    fun text(): FontFamily = FontFamily(
        Font(Res.font.nunito_regular, FontWeight.Normal),
        Font(Res.font.nunito_semibold, FontWeight.SemiBold),
        Font(Res.font.nunito_bold, FontWeight.Bold),
    )

    @Composable
    fun title(): FontFamily = FontFamily(
        Font(Res.font.playfair_display_bold, FontWeight.Bold),
        Font(Res.font.playfair_display_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )
}

/**
 * The Material typography with the fonts of [AmaFonts]: the display and headline styles use the title serif, every
 * other style the legible text font. A [androidx.compose.material3.Text] without a style takes bodyLarge, and a button
 * labelLarge, so the whole app gets the text font. The sizes stay the Material ones; the screens set their own.
 */
@Composable
fun amaTypography(): Typography {
    val text = AmaFonts.text()
    val title = AmaFonts.title()
    // Built once per pair of fonts: a new Typography on every recomposition of App would redraw every text.
    return remember(text, title) { buildTypography(text, title) }
}

private fun buildTypography(text: FontFamily, title: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.with(family: FontFamily) = copy(fontFamily = family)
    return Typography(
        displayLarge = base.displayLarge.with(title),
        displayMedium = base.displayMedium.with(title),
        displaySmall = base.displaySmall.with(title),
        headlineLarge = base.headlineLarge.with(title),
        headlineMedium = base.headlineMedium.with(title),
        headlineSmall = base.headlineSmall.with(title),
        titleLarge = base.titleLarge.with(text),
        titleMedium = base.titleMedium.with(text),
        titleSmall = base.titleSmall.with(text),
        bodyLarge = base.bodyLarge.with(text),
        bodyMedium = base.bodyMedium.with(text),
        bodySmall = base.bodySmall.with(text),
        labelLarge = base.labelLarge.with(text),
        labelMedium = base.labelMedium.with(text),
        labelSmall = base.labelSmall.with(text),
    )
}

/**
 * The Material theme of AMA: the typography of [amaTypography]. [App] and the design pictures (DesignShots) use it. With
 * [LocalFocusRing] (desktop) it also gives the focus ring. It must be inside: MaterialTheme sets its own LocalIndication.
 */
@Composable
fun AmaTheme(content: @Composable () -> Unit) {
    val keyboard = LocalFocusRing.current
    MaterialTheme(typography = amaTypography()) {
        if (keyboard == null) content()
        else CompositionLocalProvider(LocalIndication provides FocusRingIndication(keyboard, pill = false), content = content)
    }
}
