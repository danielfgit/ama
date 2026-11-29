package app.zor.ama

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.zor.ama.core.BoardTheme
import kotlin.math.PI
import kotlin.math.sin

/** The board theme of the screens (GUIA.md section 10, improvement 32). [App] provides the one the player earned. */
val LocalBoardTheme = staticCompositionLocalOf { BoardTheme.BLUE }

/**
 * The squares of a theme: each colour as lit, base and edge for the polished board; the flat board and the light mode
 * use the base. The light squares keep enough contrast with both sides of pieces, which keep their outline.
 */
internal class SquareLook(val light: List<Color>, val dark: List<Color>)

internal fun squareLook(theme: BoardTheme): SquareLook = when (theme) {
    BoardTheme.BLUE -> SquareLook(
        listOf(AmaTokens.IvoryLit, AmaTokens.Ivory, AmaTokens.IvoryEdge),
        listOf(AmaTokens.SquareDarkLit, AmaTokens.SquareDark, AmaTokens.SquareDarkEdge),
    )
    BoardTheme.WOOD -> SquareLook(
        listOf(Color(0xFFF6DDB0), Color(0xFFE6C08A), Color(0xFFD0A56C)),
        listOf(Color(0xFFA56B35), Color(0xFF845022), Color(0xFF643A17)),
    )
    BoardTheme.MARBLE -> SquareLook(
        listOf(Color(0xFFFAF9F6), Color(0xFFE8E5DD), Color(0xFFD3CFC4)),
        listOf(Color(0xFF6E8F84), Color(0xFF4E6E64), Color(0xFF385249)),
    )
    BoardTheme.STEEL_BRONZE -> SquareLook(
        listOf(Color(0xFFEEF1F4), Color(0xFFD3D8DE), Color(0xFFB4BBC4)),
        listOf(Color(0xFFA8723C), Color(0xFF8C5A2B), Color(0xFF5E3A18)),
    )
    BoardTheme.NACRE_EBONY -> SquareLook(
        listOf(Color(0xFFFFFDF8), Color(0xFFF2EEE6), Color(0xFFDDD7CC)),
        listOf(Color(0xFF4E3A2F), Color(0xFF3A2A22), Color(0xFF261A15)),
    )
}

/**
 * The drawing on top of one square of a theme, so the themes differ in more than colour: grain on wood, veins on
 * marble, brushed lines on metal, a soft rainbow on nacre and grain on ebony. [at] is the top left corner and [cell] the side. [variant] is the place of the
 * square, so neighbours do not look the same. The usual theme has none (null).
 *
 * It builds the paths now and returns only the painting: the caller keeps it in the cache of `drawWithCache`, so a frame
 * of an animation creates no `Path` (review 3.2, point 18).
 */
internal fun squarePattern(theme: BoardTheme, at: Offset, cell: Float, variant: Int, dark: Boolean): (DrawScope.() -> Unit)? {
    fun p(x: Float, y: Float) = Offset(at.x + cell * x, at.y + cell * y)
    return when (theme) {
        BoardTheme.BLUE -> null
        BoardTheme.WOOD -> {
            val ink = if (dark) Color(0x40200C00) else Color(0x38804A12)
            val stroke = Stroke(width = cell * 0.018f)
            val grain = (0..3).map { i ->
                val y = 0.14f + 0.24f * i + 0.03f * ((variant + i) % 3)
                val bend = 0.07f * (((variant + 2 * i) % 3) - 1)
                Path().apply {
                    moveTo(p(0f, y).x, p(0f, y).y)
                    quadraticTo(p(0.5f, y + bend).x, p(0.5f, y + bend).y, p(1f, y).x, p(1f, y).y)
                }
            }
            val draw: DrawScope.() -> Unit = { for (path in grain) drawPath(path, ink, style = stroke) }
            draw
        }
        BoardTheme.MARBLE -> {
            val ink = if (dark) Color(0x45E8F4EE) else Color(0x40706A5C)
            val shift = 0.18f * (variant % 4)
            val vein = Path().apply {
                moveTo(p(shift, 0f).x, p(shift, 0f).y)
                cubicTo(p(shift + 0.3f, 0.3f).x, p(shift + 0.3f, 0.3f).y, p(0.2f, 0.6f).x, p(0.2f, 0.6f).y, p(1f - shift, 1f).x, p(1f - shift, 1f).y)
            }
            val stroke = Stroke(width = cell * 0.022f)
            val from = p(0f, 0.3f + shift / 2)
            val to = p(0.35f, 0.5f + shift / 3)
            val draw: DrawScope.() -> Unit = {
                drawPath(vein, ink, style = stroke)
                drawLine(ink, from, to, strokeWidth = cell * 0.01f)
            }
            draw
        }
        BoardTheme.STEEL_BRONZE -> {
            // Brushed metal: fine horizontal lines, some lit and some dark. Bronze has warm lines and a little patina.
            val lit = Path()
            val shade = Path()
            for (i in 0 until 60) {
                val y = noise(variant, i, 0)
                val from = -0.3f + 0.9f * noise(variant, i, 1)
                val to = (from + 0.3f + 0.7f * noise(variant, i, 2)).coerceAtMost(1f)
                val path = if (noise(variant, i, 3) < 0.5f) lit else shade
                path.moveTo(p(from.coerceAtLeast(0f), y).x, p(0f, y).y)
                path.lineTo(p(to, y).x, p(0f, y).y)
            }
            val litInk = if (dark) Color(0x40FFE6AA) else Color(0x48FFFFFF)
            val shadeInk = if (dark) Color(0x42281400) else Color(0x30000000)
            val stroke = Stroke(width = cell * 0.005f)
            val patina = if (dark) (0 until 3).map { i -> p(noise(variant, i, 4), noise(variant, i, 5)) to cell * (0.05f + 0.06f * noise(variant, i, 6)) } else emptyList()
            val patinaInk = Color(0x1A468C78)
            val draw: DrawScope.() -> Unit = {
                drawPath(lit, litInk, style = stroke)
                drawPath(shade, shadeInk, style = stroke)
                for ((centre, r) in patina) drawCircle(patinaInk, r, centre)
            }
            draw
        }
        BoardTheme.NACRE_EBONY -> if (dark) {
            // Ebony: thin dark grain that waves a little.
            val grain = Path()
            for (i in 0 until 9) {
                val y = 0.05f + 0.11f * i + 0.03f * noise(variant, i, 0)
                val wave = 0.05f * (noise(variant, i, 1) - 0.5f)
                for (k in 0..20) {
                    val x = k / 20f
                    val at = p(x, y + wave * sin(x * 2 * PI.toFloat()))
                    if (k == 0) grain.moveTo(at.x, at.y) else grain.lineTo(at.x, at.y)
                }
            }
            val ink = Color(0x46000000)
            val stroke = Stroke(width = cell * 0.009f)
            val draw: DrawScope.() -> Unit = { drawPath(grain, ink, style = stroke) }
            draw
        } else {
            // Nacre: soft diagonal bands of pink, blue and green that repeat, a little shifted on each square.
            val shift = 0.15f * (variant % 3)
            val rainbow = Brush.linearGradient(
                listOf(
                    Color(0x46FFBED2), Color(0x00FFFAEB), Color(0x46AACDFF), Color(0x3CBEF0D7), Color(0x00FFFAEB),
                    Color(0x3CFFC8E1), Color(0x46FFBED2),
                ),
                start = p(shift, shift),
                end = p(shift + 0.6f, shift + 0.6f),
                tileMode = TileMode.Repeated,
            )
            val square = androidx.compose.ui.geometry.Size(cell, cell)
            val draw: DrawScope.() -> Unit = { drawRect(rainbow, topLeft = at, size = square) }
            draw
        }
    }
}

/**
 * A number from 0 to 1 that depends only on the square [variant], the line [i] and the use [k]: the same square always
 * gets the same drawing, on every platform.
 */
private fun noise(variant: Int, i: Int, k: Int): Float {
    var h = variant * 73856093 xor (i + 1) * 19349663 xor (k + 7) * 83492791
    h = h xor (h ushr 13)
    h *= 0x5bd1e995
    h = h xor (h ushr 15)
    return (h and 0xFFFF) / 65536f
}
