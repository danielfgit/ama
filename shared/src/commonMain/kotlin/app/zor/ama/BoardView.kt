package app.zor.ama

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import app.zor.ama.core.Board
import app.zor.ama.core.PieceColor
import app.zor.ama.core.Square

object BoardColors {
    val LightSquare = Color(0xFFF3E6C4)
    val DarkSquare = Color(0xFF1E2E66)
    /** Frame of the board the player is not moving on. */
    val FrameIdle = Color(0xFF8A6A1E)

    /** Frame of the board the player moves on: brighter gold. */
    val FrameActive = Color(0xFFFFD54F)

    /** The frame of the active board breathes between [FrameActive] and this lighter gold. */
    val FrameGlow = Color(0xFFFFEFA8)

    /** Navy veil over the Reto board while the player has not solved it: it looks dimmer than the Juego board. */
    val Dim = Color(0xFF0A1238)
    val WhitePieces = Color(0xFFFFF8E7)

    /**
     * The dark side is a deep red, not black: black is lost on the navy squares (contrast 1.1:1). Its outline is
     * cream, so the shape shows on navy squares too; on cream squares the red fill shows (6.4:1).
     */
    val BlackPieces = Color(0xFF9E1B32)
    val BlackPiecesOutline = Color(0xFFFFF8E7)

    /** Dot on a legal destination. Green with a white ring: visible on light and on dark squares. */
    val Target = Color(0xFF2E9E4F)
    val TargetRing = Color(0xFFFFFFFF)

    /** Background of the selected piece's square. */
    val Selected = Color(0xFFFFD54F)

    fun piecesOf(color: PieceColor): Color = if (color == PieceColor.WHITE) WhitePieces else BlackPieces

    /** Outline of the pieces of [color]. The white side keeps the default navy outline of [PieceIcons]. */
    fun outlineOf(color: PieceColor): Color = if (color == PieceColor.WHITE) PieceIcons.Outline else BlackPiecesOutline
}

/** Opacity of the navy veil over the Reto board (see [BoardColors.Dim]). One value to tune how dim it is. */
const val RETO_DIM_ALPHA = 0.45f

/** Seconds of one breath of the active frame, and how strong the glow around it gets (0 to 1). One place to tune it. */
const val FRAME_PULSE_MILLIS = 1600
const val FRAME_GLOW_ALPHA = 0.16f

/** Share of a square that a piece fills. One value to tune the piece size. */
const val PIECE_SIZE_FRACTION = 0.95f

/** Share of a square that the destination dot fills. One value to tune the highlight. */
const val TARGET_DOT_FRACTION = 0.34f

/**
 * The square shown at [displayRow] (0 = top of the screen) and [col]. Row 3 is at the top and a1 at the bottom left
 * (GUIA.md section 1), so the screen row counts the other way round than [Square.row].
 */
fun squareAt(displayRow: Int, col: Int): Square = Square(col, Square.SIZE - 1 - displayRow)

/** A square is dark when column + row is even (a1 is dark, as on a real board). */
fun isDarkSquare(square: Square): Boolean = (square.col + square.row) % 2 == 0

/**
 * The 3x3 board. [highlighted] draws a brighter frame on the board the player moves on; it breathes slowly so it
 * does not distract. [dimmed] puts a navy veil over the board (the Reto).
 */
@Composable
fun BoardView(
    board: Board,
    pieceColor: PieceColor,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    dimmed: Boolean = false,
    selected: Square? = null,
    targets: Set<Square> = emptySet(),
    onSquareTap: ((Square) -> Unit)? = null,
) {
    val fill = BoardColors.piecesOf(pieceColor)
    val outline = BoardColors.outlineOf(pieceColor)
    val frameWidth = if (highlighted) 6.dp else 3.dp
    val pulse = if (highlighted) {
        val transition = rememberInfiniteTransition(label = "frame")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(FRAME_PULSE_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse",
        ).value
    } else {
        0f
    }
    val frameColor = if (highlighted) lerp(BoardColors.FrameActive, BoardColors.FrameGlow, pulse) else BoardColors.FrameIdle
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                if (highlighted) {
                    val grow = 4.dp.toPx()
                    drawRoundRect(
                        color = BoardColors.FrameGlow.copy(alpha = FRAME_GLOW_ALPHA * pulse),
                        topLeft = Offset(-grow, -grow),
                        size = Size(size.width + 2 * grow, size.height + 2 * grow),
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(width = 2 * grow),
                    )
                }
            }
            .drawWithContent {
                drawContent()
                if (dimmed) drawRect(BoardColors.Dim.copy(alpha = RETO_DIM_ALPHA))
            }
            .border(frameWidth, frameColor, RoundedCornerShape(6.dp))
            .padding(frameWidth),
    ) {
        for (displayRow in 0 until Square.SIZE) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until Square.SIZE) {
                    val square = squareAt(displayRow, col)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(
                                when {
                                    square == selected -> BoardColors.Selected
                                    isDarkSquare(square) -> BoardColors.DarkSquare
                                    else -> BoardColors.LightSquare
                                },
                            )
                            .let { if (onSquareTap != null) it.clickable { onSquareTap(square) } else it }
                            .semantics { if (square in targets) contentDescription = "Destino $square" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (square in targets) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize(TARGET_DOT_FRACTION)
                                    .clip(CircleShape)
                                    .background(BoardColors.TargetRing)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(BoardColors.Target),
                            )
                        }
                        val type = board.pieceAt(square)
                        val picture = type?.let { PieceIcons.piece(it, fill, outline) }
                        if (picture != null) {
                            Image(
                                painter = rememberVectorPainter(picture),
                                contentDescription = "$type en $square",
                                modifier = Modifier.fillMaxSize(PIECE_SIZE_FRACTION),
                            )
                        }
                    }
                }
            }
        }
    }
}
