package app.zor.ama

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.zor.ama.core.PieceColor
import app.zor.ama.core.PieceType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkImage
import java.io.File
import kotlin.test.Test

/**
 * Design tool, not a test of the game: draws the rendered 3D pieces (docs/piezas-3d) on polished boards, next
 * to the "plano premium" vectors. It only runs with AMA_DESIGN set, so ./gradlew test skips it.
 */
class Piece3dShots {
    private val dir = File(System.getenv("AMA_3D_DIR") ?: "../docs/piezas-3d")
    private val names = mapOf(
        PieceType.KING to "rey", PieceType.QUEEN to "dama", PieceType.ROOK to "torre",
        PieceType.BISHOP to "alfil", PieceType.KNIGHT to "caballo", PieceType.PAWN to "peon",
    )
    private val cache = HashMap<String, ImageBitmap?>()

    private fun bitmap(t: PieceType, c: PieceColor, outline: Boolean): ImageBitmap? {
        val folder = if (outline) dir else File(dir, "sin-contorno")
        val f = File(folder, (if (c == PieceColor.WHITE) "marfil-" else "granate-") + names.getValue(t) + ".png")
        return cache.getOrPut(f.path) { if (f.exists()) SkImage.makeFromEncoded(f.readBytes()).toComposeImageBitmap() else null }
    }

    /** How a piece is drawn on a sheet. */
    private fun interface Look { @Composable fun Draw(t: PieceType, c: PieceColor, modifier: Modifier) }

    private fun rendered(outline: Boolean = true, quality: FilterQuality = FilterQuality.Medium) = Look { t, c, m ->
        bitmap(t, c, outline)?.let { Image(BitmapPainter(it, filterQuality = quality), null, m) }
    }
    private val plano = Look { t, c, m ->
        Image(rememberVectorPainter(PieceIcons.piece(t, BoardColors.piecesOf(c), BoardColors.outlineOf(c), BoardColors.shadingOf(c))!!), null, m)
    }

    private val isDark = { n: Int, r: Int, c: Int -> (c + n - 1 - r) % 2 == 0 }

    @Composable
    private fun board(n: Int, side: Dp, look: Look, pieces: Map<Pair<Int, Int>, Pair<PieceType, PieceColor>>, sel: Pair<Int, Int>?) {
        val frame = AmaTokens.FrameActiveWidth
        Box(
            Modifier.size(side)
                .shadow(BOARD_ELEVATION, RoundedCornerShape(AmaTokens.BoardRadius), clip = false)
                .drawWithCache { val f = goldFrame(true, frame.toPx(), AmaTokens.BoardRadius.toPx()); onDrawBehind { f(this) } }
                .padding(frame)
                .drawWithCache { val s = polishedSquares(n) { r, c -> (r to c) == sel }; onDrawBehind { s(this) } },
        ) {
            Column(Modifier.fillMaxSize()) {
                for (r in 0 until n) Row(Modifier.weight(1f)) {
                    for (c in 0 until n) Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                        pieces[r to c]?.let { (t, col) -> look.Draw(t, col, Modifier.fillMaxSize(PIECE_SIZE_FRACTION)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun tile(dark: Boolean, side: Dp, content: @Composable () -> Unit) {
        val colors = if (dark) listOf(AmaTokens.SquareDarkLit, AmaTokens.SquareDark, AmaTokens.SquareDarkEdge) else listOf(AmaTokens.IvoryLit, AmaTokens.Ivory, AmaTokens.IvoryEdge)
        Box(Modifier.size(side).background(Brush.radialGradient(colors, center = Offset(70f, 58f), radius = 260f)), contentAlignment = Alignment.Center) { content() }
    }

    /** Text without Material (desktopApp tests do not see material3): the fonts of the design. */
    @Composable
    private fun text(t: String, color: Color, size: Int, bold: Boolean = false, title: Boolean = false, modifier: Modifier = Modifier) =
        BasicText(t, modifier, style = TextStyle(color = color, fontSize = size.sp, fontFamily = if (title) AmaFonts.title() else AmaFonts.text(), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))

    @Composable
    private fun label(t: String, palette: AmaPalette) = text(t, palette.onBackground, 16, modifier = Modifier.padding(top = 4.dp))

    @Composable
    private fun header(title: String, about: String) =
        Row(Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            text(title, AmaTokens.GoldBright, 28, bold = true, title = true)
            text("   $about", AmaTokens.Ivory, 16)
        }

    // Pilot: only the pawn, in both finishes, on light, dark and gold squares; the same board with the vectors.
    private val W = PieceColor.WHITE
    private val B = PieceColor.BLACK
    private fun pawns(selColor: PieceColor) = mapOf(
        (0 to 0) to (PieceType.PAWN to W), (0 to 1) to (PieceType.PAWN to W),
        (1 to 1) to (PieceType.PAWN to selColor),
        (2 to 1) to (PieceType.PAWN to B), (2 to 2) to (PieceType.PAWN to B),
    )

    @Composable
    private fun pilotHalf(palette: AmaPalette, modifier: Modifier) {
        val selColor = if (palette === AmaPalettes.Noche) W else B
        Column(modifier.background(palette.background).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            text(if (palette === AmaPalettes.Noche) "Modo oscuro (Noche)" else "Modo claro (Día)", palette.onBackground, 16, bold = true)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                for ((name, look) in listOf("3D renderizado" to rendered(), "Plano premium (A)" to plano)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        board(3, 168.dp, look, pawns(selColor), 1 to 1)
                        label(name, palette)
                    }
                }
            }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in listOf(W, B)) for (dark in listOf(false, true)) tile(dark, 78.dp) {
                    rendered().Draw(PieceType.PAWN, c, Modifier.fillMaxSize(PIECE_SIZE_FRACTION))
                }
            }
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun shot(file: String, width: Int, height: Int, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width, height, Density(3f)) { AmaTheme { content() } }
        try {
            scene.render(0)
            Thread.sleep(300)
            scene.render(100_000_000L)
            val png = scene.render(700_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File(dir, file).writeBytes(png)
        } finally {
            scene.close()
        }
    }

    @Test
    fun writePilot() {
        if (System.getenv("AMA_DESIGN") == null) return
        shot("hoja-piloto-peon.png", 2160, 1300) {
            Column(Modifier.fillMaxSize().background(AmaTokens.NavyDeep)) {
                header("Piloto · Peón 3D", "Render de Blender con contorno, junto al peón plano premium")
                Row(Modifier.fillMaxSize()) {
                    pilotHalf(AmaPalettes.Noche, Modifier.weight(1f).fillMaxHeight())
                    pilotHalf(AmaPalettes.Dia, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}
