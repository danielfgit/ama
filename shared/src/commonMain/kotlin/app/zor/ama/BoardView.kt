package app.zor.ama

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
import androidx.compose.ui.graphics.Color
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

/** The 3x3 board. [highlighted] draws a brighter frame on the board the player moves on. */
@Composable
fun BoardView(
    board: Board,
    pieceColor: PieceColor,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    selected: Square? = null,
    targets: Set<Square> = emptySet(),
    onSquareTap: ((Square) -> Unit)? = null,
) {
    val fill = BoardColors.piecesOf(pieceColor)
    val outline = BoardColors.outlineOf(pieceColor)
    val frameWidth = if (highlighted) 6.dp else 3.dp
    val frameColor = if (highlighted) BoardColors.FrameActive else BoardColors.FrameIdle
    Column(
        modifier = modifier
            .aspectRatio(1f)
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
