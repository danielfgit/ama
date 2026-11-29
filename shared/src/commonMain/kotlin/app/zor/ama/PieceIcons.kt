package app.zor.ama

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import app.zor.ama.core.PieceType

/**
 * Chess piece pictures as vectors drawn in code, on a 45 x 45 grid.
 * Each piece is one filled silhouette with a dark outline, so the game colour
 * (chosen per game, GUIA §2) only changes the fill. The shapes are simple on purpose:
 * they must be easy to read on a small phone screen.
 */
object PieceIcons {
    /** Default outline: dark navy, good contrast on light and dark squares. */
    val Outline = AmaTokens.Ink

    /** One piece: [parts] take the game colour, [details] take the outline colour. */
    internal class Shape(val parts: List<String>, val details: List<String> = emptyList())

    /** Base and band shared by every piece, so all pieces stand on the same line. */
    private val FOOT = listOf(
        "M8.5 35 L36.5 35 L36.5 41 L8.5 41 Z",
        "M11.5 31 L33.5 31 L33.5 35 L11.5 35 Z",
    )

    /** Queen: five-point crown with a ball on each point (the middle point is as high as the middle ball). */
    internal val QUEEN = Shape(
        listOf(
            "M11.5 31 L7 15 L14 23 L15 11 L19.5 21 L22.5 10 L25.5 21 L30 11 L31 23 L38 15 L33.5 31 Z",
            circle(7f, 12f, 3f),
            circle(15f, 8f, 3f),
            circle(22.5f, 7f, 3f),
            circle(30f, 8f, 3f),
            circle(38f, 12f, 3f),
        ) + FOOT,
    )

    /** King: tapered body, a cap and a cross on top. */
    internal val KING = Shape(
        listOf(
            "M12 31 L15 18 L30 18 L33 31 Z",
            "M13 14 L32 14 L32 18 L13 18 Z",
            "M20.5 2.5 L24.5 2.5 L24.5 6 L28.5 6 L28.5 10 L24.5 10 L24.5 14 L20.5 14 L20.5 10 L16.5 10 L16.5 6 L20.5 6 Z",
        ) + FOOT,
    )

    /** Rook: slightly tapered tower with three merlons on top. */
    internal val ROOK = Shape(
        listOf(
            "M13 31 L15 16 L30 16 L32 31 Z",
            "M11 16 L11 6 L16 6 L16 10 L20 10 L20 6 L25 6 L25 10 L29 10 L29 6 L34 6 L34 16 Z",
        ) + FOOT,
    )

    /** Bishop: drop-shaped mitre with a ball on top and a diagonal slit. */
    internal val BISHOP = Shape(
        listOf(
            "M22.5 8 C32.5 13 35 23 30.5 31 L14.5 31 C10 23 12.5 13 22.5 8 Z",
            circle(22.5f, 5.5f, 3.2f),
        ) + FOOT,
        details = listOf("M26 13.5 L27.6 15.1 L21.6 21.1 L20 19.5 Z"),
    )

    /** Knight: horse head in profile, looking left, with an ear and an eye. */
    internal val KNIGHT = Shape(
        listOf(
            "M14 31 C14 26 17 23 19 21 L12 22 C9 22 7 20 7.5 17.5 L14 9.5 L18 7 L19.5 3 L22.5 6.5 " +
                "C31 7.5 35.5 16 33 31 Z",
        ) + FOOT,
        details = listOf(circle(17f, 12f, 1.4f)),
    )

    /** Pawn (GUIA.md section 10, improvement 7): round head, collar and a bell-shaped body. The simplest piece. */
    internal val PAWN = Shape(
        listOf(
            circle(22.5f, 11f, 5.5f),
            "M18.5 17 L26.5 17 L26.5 20.5 L18.5 20.5 Z",
            "M19.5 20.5 L25.5 20.5 L29 31 L16 31 Z",
        ) + FOOT,
    )

    internal val SHAPES: Map<PieceType, Shape> = mapOf(
        PieceType.QUEEN to QUEEN,
        PieceType.KING to KING,
        PieceType.ROOK to ROOK,
        PieceType.BISHOP to BISHOP,
        PieceType.KNIGHT to KNIGHT,
        PieceType.PAWN to PAWN,
    )

    /**
     * The picture of [type], or null while that piece is not drawn yet. With [shading] the piece is "plano premium"
     * (docs/DISENO.md, step 3, option A chosen on 29-11-2026): a flat colour, its outline and a soft shadow cast down and
     * to the right. Without it the piece has no shadow, as with high contrast. The pictures are kept, so a board does not build them on every frame.
     */
    fun piece(type: PieceType, fill: Color, outline: Color = Outline, shading: PieceShading? = null): ImageVector? {
        val shape = SHAPES[type] ?: return null
        val ink = shading?.outline ?: outline
        return cache.getOrPut(Key(type, fill, ink, shading)) { build(type.name, shape, fill, ink, shading) }
    }

    private data class Key(val type: PieceType, val fill: Color, val outline: Color, val shading: PieceShading?)

    /** Pictures already built: at most 6 pieces x a few colours, so it never grows much. */
    private val cache = HashMap<Key, ImageVector>()


    fun queen(fill: Color, outline: Color = Outline): ImageVector = build("QUEEN", QUEEN, fill, outline)

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} $cy A$r $r 0 1 1 ${cx + r} $cy A$r $r 0 1 1 ${cx - r} $cy Z"

    private fun build(name: String, shape: Shape, fill: Color, outline: Color, shading: PieceShading? = null): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 45.dp,
            defaultHeight = 45.dp,
            viewportWidth = 45f,
            viewportHeight = 45f,
        ).apply {
            if (shading != null) {
                // A soft shadow cast down and to the right (DISENO.md: one light at the top left). The silhouette is
                // drawn three times, wider and fainter, because blur is not available on every platform.
                val silhouette = addPathNodes(shape.parts.joinToString(" "))
                addGroup(name = "shadow", translationX = SHADOW_DX, translationY = SHADOW_DY)
                addPath(pathData = silhouette, stroke = SolidColor(AmaTokens.Shadow), strokeAlpha = 0.06f, strokeLineWidth = 3.2f, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = silhouette, stroke = SolidColor(AmaTokens.Shadow), strokeAlpha = 0.08f, strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round)
                addPath(pathData = silhouette, fill = SolidColor(AmaTokens.Shadow), fillAlpha = 0.16f)
                clearGroup()
            }
            for (data in shape.parts) {
                addPath(
                    pathData = addPathNodes(data),
                    fill = SolidColor(fill),
                    stroke = SolidColor(outline),
                    strokeLineWidth = 1f,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            for (data in shape.details) {
                addPath(pathData = addPathNodes(data), fill = SolidColor(outline))
            }
        }.build()
}

/**
 * The polished look of a piece (docs/DISENO.md, step 3, option A): a soft cast shadow and, when set, an [outline] that
 * replaces the one of the flat piece (a warm brown for ivory).
 */
data class PieceShading(val outline: Color? = null)

/** How far the soft shadow of a polished piece falls, in units of the 45 x 45 grid: down and to the right. */
const val SHADOW_DX = 1.6f
const val SHADOW_DY = 2.0f
