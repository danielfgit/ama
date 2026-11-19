package app.zor.ama

import app.zor.ama.core.PieceType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Chess piece pictures as vectors drawn in code, on a 45 x 45 grid.
 * Each piece is one filled silhouette with a dark outline, so the game colour
 * (chosen per game, GUIA §2) only changes [fill]. The shapes are simple on purpose:
 * they must be easy to read on a small phone screen.
 */
object PieceIcons {
    /** Default outline: dark navy, good contrast on light and dark squares. */
    val Outline = Color(0xFF1B2440)

    /** Queen: five-point crown with a ball on each point, a band and a base. */
    internal val QUEEN_PATHS = listOf(
        // Crown body: zigzag top with five points.
        "M11.5 31 L7 15 L14 23 L15 11 L22.5 22 L30 11 L31 23 L38 15 L33.5 31 Z",
        // Base.
        "M8.5 35 L36.5 35 L36.5 41 L8.5 41 Z",
        // Band between the body and the base.
        "M11.5 31 L33.5 31 L33.5 35 L11.5 35 Z",
        // Balls on the points.
        circle(7f, 12f, 3f),
        circle(15f, 8f, 3f),
        circle(22.5f, 7f, 3f),
        circle(30f, 8f, 3f),
        circle(38f, 12f, 3f),
    )

    fun queen(fill: Color, outline: Color = Outline): ImageVector = piece("Dama", QUEEN_PATHS, fill, outline)

    /** The picture of [type], or null while that piece is not drawn yet (only the queen so far). */
    fun piece(type: PieceType, fill: Color, outline: Color = Outline): ImageVector? = when (type) {
        PieceType.QUEEN -> queen(fill, outline)
        else -> null
    }

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} $cy A$r $r 0 1 0 ${cx + r} $cy A$r $r 0 1 0 ${cx - r} $cy Z"

    private fun piece(name: String, paths: List<String>, fill: Color, outline: Color): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 45.dp,
            defaultHeight = 45.dp,
            viewportWidth = 45f,
            viewportHeight = 45f,
        ).apply {
            for (data in paths) {
                addPath(
                    pathData = addPathNodes(data),
                    fill = SolidColor(fill),
                    stroke = SolidColor(outline),
                    strokeLineWidth = 1.5f,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
