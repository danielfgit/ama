package app.zor.ama

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.zor.ama.core.BoardTheme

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
    BoardTheme.TILE -> SquareLook(
        listOf(Color(0xFFFFFFFF), Color(0xFFF2F0E6), Color(0xFFDEDBCB)),
        listOf(Color(0xFF3D86C6), Color(0xFF22649F), Color(0xFF164A7A)),
    )
}

/**
 * The drawing on top of one square of a theme, so the themes differ in more than colour: grain on wood, veins on
 * marble, a painted motif on tiles. [at] is the top left corner and [cell] the side. [variant] is the place of the
 * square, so neighbours do not look the same. The usual theme has none.
 */
internal fun DrawScope.squarePattern(theme: BoardTheme, at: Offset, cell: Float, variant: Int, dark: Boolean) {
    fun p(x: Float, y: Float) = Offset(at.x + cell * x, at.y + cell * y)
    when (theme) {
        BoardTheme.BLUE -> Unit
        BoardTheme.WOOD -> {
            val ink = if (dark) Color(0x40200C00) else Color(0x38804A12)
            for (i in 0..3) {
                val y = 0.14f + 0.24f * i + 0.03f * ((variant + i) % 3)
                val bend = 0.07f * (((variant + 2 * i) % 3) - 1)
                val path = Path().apply {
                    moveTo(p(0f, y).x, p(0f, y).y)
                    quadraticTo(p(0.5f, y + bend).x, p(0.5f, y + bend).y, p(1f, y).x, p(1f, y).y)
                }
                drawPath(path, ink, style = Stroke(width = cell * 0.018f))
            }
        }
        BoardTheme.MARBLE -> {
            val ink = if (dark) Color(0x45E8F4EE) else Color(0x40706A5C)
            val shift = 0.18f * (variant % 4)
            val vein = Path().apply {
                moveTo(p(shift, 0f).x, p(shift, 0f).y)
                cubicTo(p(shift + 0.3f, 0.3f).x, p(shift + 0.3f, 0.3f).y, p(0.2f, 0.6f).x, p(0.2f, 0.6f).y, p(1f - shift, 1f).x, p(1f - shift, 1f).y)
            }
            drawPath(vein, ink, style = Stroke(width = cell * 0.022f))
            drawLine(ink, p(0f, 0.3f + shift / 2), p(0.35f, 0.5f + shift / 3), strokeWidth = cell * 0.01f)
        }
        BoardTheme.TILE -> {
            val ink = if (dark) Color(0x55FFFFFF) else Color(0x5522649F)
            // A quarter circle in each corner: four tiles together make a ring.
            val r = cell * 0.2f
            for ((x, y) in listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)) {
                val centre = p(x, y)
                val start = when {
                    x == 0f && y == 0f -> 0f
                    x == 1f && y == 0f -> 90f
                    x == 1f && y == 1f -> 180f
                    else -> 270f
                }
                drawArc(ink, start, 90f, useCenter = false, topLeft = Offset(centre.x - r, centre.y - r),
                    size = androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(width = cell * 0.035f))
            }
            drawRect(Color(0x40000000), topLeft = at, size = androidx.compose.ui.geometry.Size(cell, cell), style = Stroke(width = cell * 0.015f))
        }
    }
}
