package app.zor.ama

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.sin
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import app.zor.ama.core.Board
import app.zor.ama.core.PieceColor
import app.zor.ama.core.Square

object BoardColors {
    val LightSquare = AmaTokens.Ivory
    val DarkSquare = AmaTokens.SquareDark
    /** Frame of the board the player is not moving on. */
    val FrameIdle = Color(0xFF8A6A1E)

    /** Frame of the board the player moves on: brighter gold. */
    val FrameActive = AmaTokens.GoldBright

    /** The frame of the active board breathes between [FrameActive] and this lighter gold. */
    val FrameGlow = Color(0xFFFFEFA8)

    /** Navy veil over the Reto board while the player has not solved it: it looks dimmer than the Juego board. */
    val Dim = AmaTokens.NavyNight
    val WhitePieces = AmaTokens.IvoryLit

    /**
     * The dark side is a deep red, not black: black is lost on the navy squares (contrast 1.1:1). Its outline is
     * cream, so the shape shows on navy squares too; on cream squares the red fill shows (6.4:1).
     */
    val BlackPieces = AmaTokens.Garnet
    val BlackPiecesOutline = AmaTokens.IvoryLit

    /** Dot on a legal destination. Green with a white ring: visible on light and on dark squares. */
    val Target = Color(0xFF2E9E4F)
    val TargetRing = Color(0xFFFFFFFF)

    /** Background of the selected piece's square. */
    val Selected = AmaTokens.GoldBright

    /**
     * Border of a square whose piece is already in place (GUIA.md section 10, improvement 15). A bright green, so it
     * shows on cream and on navy squares and is not the gold of the selection.
     */
    val Placed = Color(0xFF34C759)

    fun piecesOf(color: PieceColor): Color = if (color == PieceColor.WHITE) WhitePieces else BlackPieces

    /** Outline of the pieces of [color]. The white side keeps the default navy outline of [PieceIcons]. */
    fun outlineOf(color: PieceColor): Color = if (color == PieceColor.WHITE) PieceIcons.Outline else BlackPiecesOutline
}

/** Opacity of the navy veil over the Reto board (see [BoardColors.Dim]). One value to tune how dim it is. */
const val RETO_DIM_ALPHA = 0.45f

/** Seconds of one breath of the active frame, and how strong the glow around it gets (0 to 1). One place to tune it. */
const val FRAME_PULSE_MILLIS = 1600
const val FRAME_GLOW_ALPHA = 0.16f

/** Glow of the Juego board before the first move, so a new player sees where to tap (defect D4 of FASE-8b.md). */
const val INVITE_GLOW_ALPHA = 0.55f
val INVITE_GLOW_GROW = 7.dp

/** Share of a square that a piece fills. One value to tune the piece size. */
const val PIECE_SIZE_FRACTION = 0.95f

/** The dragged piece is a bit bigger than on its square, so it shows around the finger. */
const val DRAG_SCALE = 1.15f

/** A board change this soon after a drag is the drop itself: the piece is already there, so it does not slide. */
val AFTER_DRAG = 400.milliseconds

/** Share of a square that the destination dot fills. One value to tune the highlight. */
const val TARGET_DOT_FRACTION = 0.34f

/** Width of the green border of a piece in place (improvement 15). One value to tune the mark. */
val PLACED_BORDER = 5.dp

/**
 * The square shown at [displayRow] (0 = top of the screen) and [col]. Row 3 is at the top and a1 at the bottom left
 * (GUIA.md section 1), so the screen row counts the other way round than [Square.row].
 */
fun squareAt(displayRow: Int, col: Int): Square = Square(col, Square.SIZE - 1 - displayRow)

/**
 * The square under [position], a point inside the squares area of [size] (the board without its frame). Null when
 * the point is outside the board.
 */
fun squareAtPosition(position: Offset, size: IntSize): Square? {
    if (size.width <= 0 || size.height <= 0) return null
    if (position.x < 0 || position.y < 0 || position.x >= size.width || position.y >= size.height) return null
    val col = (position.x * Square.SIZE / size.width).toInt()
    val displayRow = (position.y * Square.SIZE / size.height).toInt()
    return squareAt(displayRow, col)
}

/** A square is dark when column + row is even (a1 is dark, as on a real board). */
fun isDarkSquare(square: Square): Boolean = (square.col + square.row) % 2 == 0

/**
 * The 3x3 board. [highlighted] draws a brighter frame on the board the player moves on; it breathes slowly so it
 * does not distract. [dimmed] puts a navy veil over the board (the Reto). The squares in [placed] get a green border:
 * their piece is already in place (GUIA.md section 10, improvement 15).
 *
 * With [onDragStart] and [onDrop] a piece can be dragged (GUIA.md section 6). [onDragStart] says if the piece under
 * the finger can move. While it moves, the piece follows the finger and its square shows empty. [onDrop] gets the
 * square under the finger when it is let go, or null outside the board. A tap still goes to [onSquareTap].
 */
@Composable
fun BoardView(
    board: Board,
    pieceColor: PieceColor,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    inviting: Boolean = false,
    dimmed: Boolean = false,
    selected: Square? = null,
    targets: Set<Square> = emptySet(),
    placed: Set<Square> = emptySet(),
    onSquareTap: ((Square) -> Unit)? = null,
    onDragStart: ((Square) -> Boolean)? = null,
    onDrop: ((Square?) -> Unit)? = null,
    animations: Boolean = true,
    slideMillis: Int = SLIDE_MILLIS,
    celebration: Celebration = Celebration.NONE,
) {
    var dragFrom by remember { mutableStateOf<Square?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val startDrag by rememberUpdatedState(onDragStart)
    val drop by rememberUpdatedState(onDrop)
    val draggable = onDragStart != null && onDrop != null
    val fill = BoardColors.piecesOf(pieceColor)
    val outline = BoardColors.outlineOf(pieceColor)
    val frameWidth = if (highlighted) 6.dp else 3.dp
    // A piece slides to its square when one piece moved (improvement 9). A drag already moved the piece, so after a
    // drop it does not slide. The board is compared during composition, so the first frame already hides the piece.
    var lastBoard by remember { mutableStateOf(board) }
    var slide by remember { mutableStateOf<Slide?>(null) }
    var dragEnded by remember { mutableStateOf<ComparableTimeMark?>(null) }
    if (board != lastBoard) {
        val afterDrag = dragEnded?.let { it.elapsedNow() < AFTER_DRAG } == true
        slide = if (animations && !afterDrag) singleMove(lastBoard, board) else null
        lastBoard = board
    }
    // The celebration of the pieces (defect D3): 0 at its start, 1 when it is over or when there is none. A board that
    // already shows a solved challenge when it appears (turning the phone) does not celebrate again.
    val celebrateProgress = remember { Animatable(1f) }
    val firstCelebration = remember { booleanArrayOf(true) }
    LaunchedEffect(celebration, animations) {
        val skip = firstCelebration[0]
        firstCelebration[0] = false
        if (celebration != Celebration.NONE && animations && !skip) {
            celebrateProgress.snapTo(0f)
            celebrateProgress.animateTo(1f, tween(if (celebration == Celebration.FINISHED) DANCE_MILLIS else HOP_MILLIS, easing = LinearEasing))
        } else {
            celebrateProgress.snapTo(1f)
        }
    }
    val sliding = slide
    val slideProgress = remember(sliding) { Animatable(0f) }
    LaunchedEffect(sliding) {
        if (sliding != null) {
            slideProgress.animateTo(1f, tween(slideMillis, easing = FastOutSlowInEasing))
            slide = null
        }
    }
    val pulse = if (highlighted && animations) {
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
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                if (highlighted) {
                    // Inviting (defect D4 of FASE-8b.md): a wider, stronger glow that is also on without animations.
                    val grow = (if (inviting) INVITE_GLOW_GROW else 4.dp).toPx()
                    val strength = if (inviting) 0.6f + 0.4f * pulse else pulse
                    drawRoundRect(
                        color = (if (inviting) BoardColors.FrameActive else BoardColors.FrameGlow).copy(alpha = (if (inviting) INVITE_GLOW_ALPHA else FRAME_GLOW_ALPHA) * strength),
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
            .padding(frameWidth)
            .onSizeChanged { gridSize = it }
            .let { inner ->
                if (!draggable) return@let inner
                inner.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            gridSize = size
                            val square = squareAtPosition(start, size)
                            if (square != null && startDrag?.invoke(square) == true) {
                                dragFrom = square
                                dragPosition = start
                            }
                        },
                        onDrag = { change, amount ->
                            if (dragFrom != null) {
                                change.consume()
                                dragPosition += amount
                            }
                        },
                        onDragEnd = {
                            if (dragFrom != null) {
                                dragEnded = TimeSource.Monotonic.markNow()
                                drop?.invoke(squareAtPosition(dragPosition, size))
                            }
                            dragFrom = null
                        },
                        onDragCancel = {
                            if (dragFrom != null) drop?.invoke(null)
                            dragFrom = null
                        },
                    )
                }
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                                .let { if (square in placed) it.border(PLACED_BORDER, BoardColors.Placed) else it }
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
                            val type = board.pieceAt(square).takeIf { square != dragFrom && square != sliding?.to }
                            val picture = type?.let { PieceIcons.piece(it, fill, outline) }
                            if (picture != null) {
                                // The order of the piece on the board, so the dance goes from piece to piece.
                                val order = (displayRow * Square.SIZE + col) / (Square.SIZE * Square.SIZE - 1f)
                                Image(
                                    painter = rememberVectorPainter(picture),
                                    contentDescription = "$type en $square" + if (square in placed) ", en su sitio" else "",
                                    modifier = Modifier
                                        .fillMaxSize(PIECE_SIZE_FRACTION)
                                        .graphicsLayer {
                                            val p = celebrateProgress.value
                                            when (celebration) {
                                                Celebration.SOLVED -> translationY = -size.height * HOP_HEIGHT * sin(PI.toFloat() * p)
                                                Celebration.FINISHED -> {
                                                    val q = ((p - order * 0.45f) / 0.55f).coerceIn(0f, 1f)
                                                    rotationY = if (q >= 1f) 0f else 360f * q
                                                    translationY = -size.height * HOP_HEIGHT * sin(PI.toFloat() * q)
                                                    cameraDistance = 12f * density
                                                }
                                                Celebration.NONE -> Unit
                                            }
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (sliding != null && gridSize.width > 0) {
            val cell = gridSize.width / Square.SIZE.toFloat()
            val side = cell * PIECE_SIZE_FRACTION
            val type = board.pieceAt(sliding.to)
            val picture = type?.let { PieceIcons.piece(it, fill, outline) }
            if (picture != null) {
                fun centre(square: Square, row: Boolean): Float =
                    ((if (row) Square.SIZE - 1 - square.row else square.col) + 0.5f) * cell
                val t = slideProgress.value
                val x = centre(sliding.from, false) + (centre(sliding.to, false) - centre(sliding.from, false)) * t
                val y = centre(sliding.from, true) + (centre(sliding.to, true) - centre(sliding.from, true)) * t
                Image(
                    painter = rememberVectorPainter(picture),
                    contentDescription = null,
                    modifier = Modifier
                        .offset { IntOffset((x - side / 2).roundToInt(), (y - side / 2).roundToInt()) }
                        .size(with(LocalDensity.current) { side.toDp() }),
                )
            }
        }
        val dragged = dragFrom?.let { board.pieceAt(it) }?.let { PieceIcons.piece(it, fill, outline) }
        if (dragged != null && gridSize.width > 0) {
            val pieceSide = gridSize.width / Square.SIZE.toFloat() * PIECE_SIZE_FRACTION * DRAG_SCALE
            val pieceDp = with(LocalDensity.current) { pieceSide.toDp() }
            Image(
                painter = rememberVectorPainter(dragged),
                contentDescription = null,
                modifier = Modifier
                    .offset {
                        IntOffset((dragPosition.x - pieceSide / 2).roundToInt(), (dragPosition.y - pieceSide / 2).roundToInt())
                    }
                    .size(pieceDp),
            )
        }
    }
}
