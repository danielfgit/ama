package app.zor.ama

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The design tokens of the "Azul y oro pulido" look (docs/DISENO.md). Every colour, radius and width of the new design
 * comes from here, so the look can be tuned in one place. The names are the ones of DISENO.md section 3.
 *
 * One light, at the top left (DISENO.md section 2): gradients go from the lit colour at the top to the shade at the
 * bottom.
 */
object AmaTokens {
    // Gold: frame, borders, main button.
    val GoldShadow = Color(0xFF7A5A12)
    val GoldBase = Color(0xFFB8892B)
    val GoldMid = Color(0xFFE0B04A)
    val GoldBright = Color(0xFFFFD54F)
    val GoldGlint = Color(0xFFFFF1B8)

    // Navy: background and dark squares.
    val NavyDeep = Color(0xFF050A24)
    val NavyNight = Color(0xFF0A1238)
    val NavyRoyal = Color(0xFF14246B)
    val SquareDark = Color(0xFF1E2E66)
    val SquareDarkLit = Color(0xFF2B3F86)
    /** The far corner of a dark square, away from the light. */
    val SquareDarkEdge = Color(0xFF172457)
    // The rim of a hole of the 4x4 board: its centre is black.
    val HoleEdge = Color(0xFF14100A)

    // Ivory: light squares, cards, white pieces.
    val IvoryShade = Color(0xFFD9C79A)
    val Ivory = Color(0xFFF3E6C4)
    val IvoryLit = Color(0xFFFFF8E7)
    /** The far corner of a light square, away from the light. */
    val IvoryEdge = Color(0xFFE6D5AA)
    /** Outline of the polished ivory pieces: a warm dark brown, like the grain of turned wood. */
    val IvoryInk = Color(0xFF4A3414)

    // Garnet: black pieces.
    val GarnetShade = Color(0xFF5E0F1E)
    val Garnet = Color(0xFF9E1B32)
    val GarnetLit = Color(0xFFC8344F)

    /** Dark ink of the outlines and of the text on ivory. */
    val Ink = Color(0xFF1B2440)

    /** The green of a legal destination, lit (DISENO.md: same meaning colours, better finish). */
    val TargetLit = Color(0xFF5BD47E)

    /** Shadow of objects on the background. */
    val Shadow = Color(0xFF000000)

    // Shapes (DISENO.md section 5).
    val BoardRadius = 10.dp
    val CardRadius = 14.dp
    val FrameActiveWidth = 8.dp
    val FrameIdleWidth = 6.dp
    val CardBorderWidth = 2.dp
    val ButtonPressDepth = 2.dp

    /** Polished gold, lit at the top: glint, bright, mid, base, shadow. For frames and gold borders. */
    val GoldStops: List<Color> = listOf(GoldGlint, GoldBright, GoldMid, GoldBase, GoldShadow)

    /** [GoldStops] as a vertical brush over [height] pixels (0 = the top of the object). */
    fun goldBrush(height: Float): Brush = Brush.verticalGradient(GoldStops, startY = 0f, endY = height)
}
