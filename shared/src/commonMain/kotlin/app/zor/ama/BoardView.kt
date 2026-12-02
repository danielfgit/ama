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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlinx.coroutines.launch
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import app.zor.ama.core.Board
import app.zor.ama.core.BoardShape
import app.zor.ama.core.BoardTheme
import app.zor.ama.core.PieceColor
import app.zor.ama.core.PieceType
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
    // The piece a soft hint points at: orange, apart from the gold of the selection and the green of "en su sitio".
    val Marked = Color(0xFFFF7A00)

    fun piecesOf(color: PieceColor): Color = if (color == PieceColor.WHITE) WhitePieces else BlackPieces

    /** The polished look of the pieces of [color] (DISENO.md step 3, option A): ivory gets a warm brown outline. */
    fun shadingOf(color: PieceColor): PieceShading =
        if (color == PieceColor.WHITE) PieceShading(outline = AmaTokens.IvoryInk) else PieceShading()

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

/** Width of the orange frame of the piece a soft hint points at (improvement 31). */
val MARKED_BORDER = 6.dp

/** Width of the green border of a piece in place (improvement 15). One value to tune the mark. */
val PLACED_BORDER = 5.dp

/**
 * The square shown at [displayRow] (0 = top of the screen) and [col]. Row 3 is at the top and a1 at the bottom left
 * (GUIA.md section 1), so the screen row counts the other way round than [Square.row].
 */
fun squareAt(displayRow: Int, col: Int, n: Int = BoardShape.SMALL_SIDE): Square = Square(col, n - 1 - displayRow)

/**
 * The square under [position], a point inside the squares area of [size] (the board without its frame). Null when
 * the point is outside the board.
 */
fun squareAtPosition(position: Offset, size: IntSize, n: Int = BoardShape.SMALL_SIDE): Square? {
    if (size.width <= 0 || size.height <= 0) return null
    if (position.x < 0 || position.y < 0 || position.x >= size.width || position.y >= size.height) return null
    val col = (position.x * n / size.width).toInt()
    val displayRow = (position.y * n / size.height).toInt()
    return squareAt(displayRow, col, n)
}

/** The Spanish name of a piece, in lower case: «rey», «dama», «torre», «alfil», «caballo» or «peón». */
internal fun pieceName(type: PieceType): String = when (type) {
    PieceType.KING -> "rey"
    PieceType.QUEEN -> "dama"
    PieceType.ROOK -> "torre"
    PieceType.BISHOP -> "alfil"
    PieceType.KNIGHT -> "caballo"
    PieceType.PAWN -> "peón"
}

/**
 * What the screen reader says for a piece on the board, for example «Torre en a1» or «Torre en a1, en su sitio» with
 * the mark of improvement 15. The name is in Spanish, never the name of [PieceType].
 */
internal fun pieceDescription(type: PieceType, square: Square, placed: Boolean): String =
    pieceName(type).replaceFirstChar { it.uppercase() } + " en $square" + if (placed) ", en su sitio" else ""

/** A square is dark when column + row is even (a1 is dark, as on a real board). */
fun isDarkSquare(square: Square): Boolean = (square.col + square.row) % 2 == 0

/**
 * The board, 3x3 or 4x4 like [board]. [highlighted] draws a brighter frame on the board the player moves on; it breathes slowly so it
 * does not distract. [dimmed] puts a navy veil over the board (the Reto). The squares in [placed] get a green border:
 * their piece is already in place (GUIA.md section 10, improvement 15). [pieceAlpha] gives the alpha of the piece on
 * a square; it is read in the drawing layer, so a fade does not compose the board again (improvement 30).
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
    marked: Square? = null,
    onSquareTap: ((Square) -> Unit)? = null,
    onDragStart: ((Square) -> Boolean)? = null,
    onDrop: ((Square?) -> Unit)? = null,
    animations: Boolean = true,
    slideMillis: Int = SLIDE_MILLIS,
    celebration: Celebration = Celebration.NONE,
    pieceAlpha: (Square) -> Float = { 1f },
) {
    // Squares on each side of this board.
    val n = board.shape.side
    // The squares of the theme the player earned (improvement 32).
    val theme = LocalBoardTheme.current
    val look = squareLook(theme)
    var dragFrom by remember { mutableStateOf<Square?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val startDrag by rememberUpdatedState(onDragStart)
    val drop by rememberUpdatedState(onDrop)
    val draggable = onDragStart != null && onDrop != null
    val fill = BoardColors.piecesOf(pieceColor)
    val outline = BoardColors.outlineOf(pieceColor)
    // High contrast keeps the flat board (GUIA.md section 10, improvement 20; DISENO.md section 8).
    val flat = !LocalAmaPalette.current.polished
    val shading = if (flat) null else BoardColors.shadingOf(pieceColor)
    val frameWidth = when {
        flat -> if (highlighted) 6.dp else 3.dp
        highlighted -> AmaTokens.FrameActiveWidth
        else -> AmaTokens.FrameIdleWidth
    }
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
    // The light of the celebration (DISENO.md, step 5): sparkles for a solved challenge, confetti for the end.
    val effectProgress = remember { Animatable(1f) }
    val firstCelebration = remember { booleanArrayOf(true) }
    LaunchedEffect(celebration, animations) {
        val skip = firstCelebration[0]
        firstCelebration[0] = false
        if (celebration != Celebration.NONE && animations && !skip) {
            celebrateProgress.snapTo(0f)
            effectProgress.snapTo(0f)
            val finished = celebration == Celebration.FINISHED
            launch { effectProgress.animateTo(1f, tween(if (finished) CONFETTI_MILLIS else SPARKLE_MILLIS, easing = LinearEasing)) }
            celebrateProgress.animateTo(1f, tween(if (finished) DANCE_MILLIS else HOP_MILLIS, easing = LinearEasing))
        } else {
            celebrateProgress.snapTo(1f)
            effectProgress.snapTo(1f)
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
            .drawWithContent {
                drawContent()
                when (celebration) {
                    Celebration.SOLVED -> drawSparkles(effectProgress.value)
                    Celebration.FINISHED -> drawConfetti(effectProgress.value)
                    Celebration.NONE -> Unit
                }
            }
            .drawBehind {
                if (highlighted) {
                    // Inviting (defect D4 of FASE-8b.md): a wider, stronger glow that is also on without animations.
                    val grow = (if (inviting) INVITE_GLOW_GROW else 4.dp).toPx()
                    val strength = if (inviting) 0.6f + 0.4f * pulse else pulse
                    val color = if (inviting) BoardColors.FrameActive else BoardColors.FrameGlow
                    val alpha = (if (inviting) INVITE_GLOW_ALPHA else FRAME_GLOW_ALPHA) * strength
                    if (flat) {
                        drawRoundRect(
                            color = color.copy(alpha = alpha),
                            topLeft = Offset(-grow, -grow),
                            size = Size(size.width + 2 * grow, size.height + 2 * grow),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = 2 * grow),
                        )
                    } else {
                        softHalo(color, alpha, grow * HALO_SPREAD, AmaTokens.BoardRadius.toPx())
                    }
                }
            }
            .let { if (flat) it else it.shadow(BOARD_ELEVATION, RoundedCornerShape(AmaTokens.BoardRadius), clip = false, ambientColor = AmaTokens.Shadow, spotColor = AmaTokens.Shadow) }
            .drawWithContent {
                drawContent()
                if (dimmed) {
                    if (flat) {
                        drawRect(BoardColors.Dim.copy(alpha = RETO_DIM_ALPHA))
                    } else {
                        // A lighter veil with a vignette: the centre of the Reto stays readable, the edges sink.
                        drawRoundRect(BoardColors.Dim.copy(alpha = RETO_VEIL_ALPHA), cornerRadius = CornerRadius(AmaTokens.BoardRadius.toPx()))
                        drawRoundRect(
                            Brush.radialGradient(
                                0.55f to Color.Transparent,
                                1f to BoardColors.Dim.copy(alpha = RETO_VIGNETTE_ALPHA),
                                center = center,
                                radius = size.minDimension * 0.75f,
                            ),
                            cornerRadius = CornerRadius(AmaTokens.BoardRadius.toPx()),
                        )
                    }
                }
            }
            .let {
                if (flat) {
                    it.border(frameWidth, frameColor, RoundedCornerShape(6.dp))
                } else {
                    it.drawWithCache {
                        val frame = goldFrame(highlighted, frameWidth.toPx(), AmaTokens.BoardRadius.toPx())
                        onDrawBehind {
                            frame(this)
                            // The breath of the active frame: a glint that comes and goes over the gold.
                            if (highlighted && pulse > 0f) {
                                val fw = frameWidth.toPx()
                                drawRoundRect(
                                    AmaTokens.GoldGlint.copy(alpha = FRAME_GLINT_ALPHA * pulse),
                                    topLeft = Offset(fw / 2, fw / 2),
                                    size = Size(size.width - fw, size.height - fw),
                                    cornerRadius = CornerRadius(AmaTokens.BoardRadius.toPx() - fw / 2),
                                    style = Stroke(width = fw * 0.6f),
                                )
                            }
                        }
                    }
                }
            }
            .padding(frameWidth)
            .let { if (flat) it else it.drawWithCache { val squares = polishedSquares(n, selected, theme); onDrawBehind { squares(this) } } }
            .onSizeChanged { gridSize = it }
            .let { inner ->
                if (!draggable) return@let inner
                inner.pointerInput(n) {
                    detectDragGestures(
                        onDragStart = { start ->
                            gridSize = size
                            val square = squareAtPosition(start, size, n)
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
                                drop?.invoke(squareAtPosition(dragPosition, size, n))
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
            for (displayRow in 0 until n) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until n) {
                        val square = squareAt(displayRow, col, n)
                        val hole = square in board.shape.holes
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .let {
                                    // A hole is not a square (improvement 29): it hides the square drawn below.
                                    if (hole) it.drawWithContent { drawHole(flat); drawContent() }.semantics { contentDescription = "Agujero en $square" } else it
                                }
                                .let {
                                    if (hole) return@let it
                                    // The polished board draws its squares in one go (polishedSquares); the flat one per square.
                                    if (!flat) it else it.background(
                                        when {
                                            square == selected -> BoardColors.Selected
                                            isDarkSquare(square) -> look.dark[1]
                                            else -> look.light[1]
                                        },
                                    )
                                }
                                .let {
                                    when {
                                        square !in placed -> it
                                        flat -> it.border(PLACED_BORDER, BoardColors.Placed)
                                        // A soft green light inside the border. On the other themes, a dark line too:
                                        // green on green marble or on light wood is hard to see (improvement 32).
                                        else -> it.drawBehind {
                                            val w = PLACED_BORDER.toPx()
                                            if (theme != BoardTheme.BLUE) {
                                                val line = 2.dp.toPx()
                                                drawRect(Color.Black.copy(alpha = 0.75f), Offset(w + line / 2, w + line / 2), Size(size.width - 2 * w - line, size.height - 2 * w - line), style = Stroke(line))
                                            }
                                            drawRect(BoardColors.Placed.copy(alpha = 0.35f), topLeft = Offset(w, w), size = Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(width = w))
                                        }.border(PLACED_BORDER, BoardColors.Placed)
                                    }
                                }
                                // The piece a soft hint points at (improvement 31): a thick orange frame, with a dark line
                                // inside so it also reads on the light squares.
                                .let {
                                    // Drawn over the square, with no change of layout: the piece and the touch area stay whole.
                                    if (square != marked) it
                                    else it.drawWithContent {
                                        drawContent()
                                        val w = MARKED_BORDER.toPx()
                                        val line = 2.dp.toPx()
                                        drawRect(BoardColors.Marked, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w))
                                        drawRect(Color.Black, Offset(w + line / 2, w + line / 2), Size(size.width - 2 * w - line, size.height - 2 * w - line), style = Stroke(line))
                                    }.semantics { contentDescription = "Pista: pieza en $square" }
                                }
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
                                        .let {
                                            if (flat) it.background(BoardColors.Target)
                                            else it.background(Brush.radialGradient(listOf(AmaTokens.TargetLit, BoardColors.Target), center = Offset(18f, 14f)))
                                        },
                                )
                            }
                            val type = board.pieceAt(square).takeIf { square != dragFrom && square != sliding?.to }
                            val picture = type?.let { PieceIcons.piece(it, fill, outline, shading) }
                            if (picture != null) {
                                // The order of the piece on the board, so the dance goes from piece to piece.
                                val order = (displayRow * n + col) / (n * n - 1f)
                                Image(
                                    painter = rememberVectorPainter(picture),
                                    contentDescription = pieceDescription(type, square, square in placed),
                                    modifier = Modifier
                                        .fillMaxSize(PIECE_SIZE_FRACTION)
                                        .graphicsLayer {
                                            alpha = pieceAlpha(square)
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
            val cell = gridSize.width / n.toFloat()
            val side = cell * PIECE_SIZE_FRACTION
            val type = board.pieceAt(sliding.to)
            val picture = type?.let { PieceIcons.piece(it, fill, outline, shading) }
            if (picture != null) {
                fun centre(square: Square, row: Boolean): Float =
                    ((if (row) n - 1 - square.row else square.col) + 0.5f) * cell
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
        val dragged = dragFrom?.let { board.pieceAt(it) }?.let { PieceIcons.piece(it, fill, outline, shading) }
        if (dragged != null && gridSize.width > 0) {
            val pieceSide = gridSize.width / n.toFloat() * PIECE_SIZE_FRACTION * DRAG_SCALE
            val pieceDp = with(LocalDensity.current) { pieceSide.toDp() }
            Image(
                painter = rememberVectorPainter(dragged),
                contentDescription = null,
                modifier = Modifier
                    .offset {
                        IntOffset((dragPosition.x - pieceSide / 2).roundToInt(), (dragPosition.y - pieceSide / 2).roundToInt())
                    }
                    .size(pieceDp)
                    // A lifted piece (DISENO.md step 3): a wider, softer shadow lower down, as if it were off the board.
                    .let {
                        if (flat) it else it.drawBehind {
                            for (i in 0 until 3) {
                                val grow = i * size.width * 0.06f
                                drawOval(
                                    AmaTokens.Shadow.copy(alpha = LIFT_SHADOW_ALPHA / (i + 1)),
                                    topLeft = Offset(size.width * 0.12f - grow, size.height * 0.94f - grow / 3),
                                    size = Size(size.width * 0.76f + 2 * grow, size.height * 0.12f + grow / 1.5f),
                                )
                            }
                        }
                    },
            )
        }
    }
}


/**
 * A hole of a 4x4 board (GUIA.md section 10, improvement 29): a dark pit with a rim, so it does not look like a dark
 * square. Flat (high contrast): black with a white cross.
 */
private fun DrawScope.drawHole(flat: Boolean) {
    val inset = size.minDimension * 0.06f
    val inner = Size(size.width - 2 * inset, size.height - 2 * inset)
    val corner = CornerRadius(size.minDimension * 0.18f)
    if (flat) {
        drawRect(Color.Black)
        val a = size.minDimension * 0.28f
        val width = size.minDimension * 0.06f
        drawLine(Color.White, Offset(a, a), Offset(size.width - a, size.height - a), width)
        drawLine(Color.White, Offset(size.width - a, a), Offset(a, size.height - a), width)
    } else {
        drawRect(AmaTokens.GoldShadow)
        drawRoundRect(
            Brush.radialGradient(listOf(Color.Black, AmaTokens.HoleEdge), center = center, radius = size.minDimension * 0.6f),
            topLeft = Offset(inset, inset), size = inner, cornerRadius = corner,
        )
        drawRoundRect(AmaTokens.GoldBase, topLeft = Offset(inset, inset), size = inner, cornerRadius = corner, style = Stroke(width = inset * 0.5f))
    }
}

/** How dark the shadow under a dragged (lifted) polished piece is. */
const val LIFT_SHADOW_ALPHA = 0.30f

/** Elevation of the shadow under a polished board. */
val BOARD_ELEVATION = 10.dp

/** The polished Reto board: a lighter veil than [RETO_DIM_ALPHA] plus a vignette at the edges. */
const val RETO_VEIL_ALPHA = 0.30f
const val RETO_VIGNETTE_ALPHA = 0.40f

/** How strong the glint of the breathing frame gets, and how far the soft halo spreads (times the glow width). */
const val FRAME_GLINT_ALPHA = 0.45f
const val HALO_SPREAD = 1.6f

/**
 * A soft halo around the board: several rings, fainter as they go out, because blur is not available on every
 * platform. [spread] is how far it goes, [radius] the corner radius of the board.
 */
private fun DrawScope.softHalo(color: Color, alpha: Float, spread: Float, radius: Float) {
    val rings = 5
    for (i in 0 until rings) {
        val outer = spread * (i + 1) / rings
        val ring = spread / rings
        val g = outer - ring / 2
        drawRoundRect(
            color = color.copy(alpha = (alpha * (1f - i / rings.toFloat())).coerceIn(0f, 1f)),
            topLeft = Offset(-g, -g),
            size = Size(size.width + 2 * g, size.height + 2 * g),
            cornerRadius = CornerRadius(radius + g),
            style = Stroke(width = ring),
        )
    }
}

/**
 * The polished gold frame (DISENO.md section 5): bevelled metal lit from the top, a bright edge outside and a dark lip
 * inside where the squares sit. The Reto frame (not [active]) is a darker, quieter gold. [width] is the frame width.
 */
fun androidx.compose.ui.draw.CacheDrawScope.goldFrame(active: Boolean, width: Float, radius: Float): DrawScope.() -> Unit {
    // Bevel: the top band is lit, the sides are mid gold and the bottom band is in shadow. The stops follow the bands.
    val top = width / size.height
    val stops = if (active) {
        arrayOf(0f to AmaTokens.GoldGlint, top to AmaTokens.GoldBright, 0.5f to AmaTokens.GoldMid, 1f - top to AmaTokens.GoldBase, 1f to AmaTokens.GoldShadow)
    } else {
        arrayOf(0f to AmaTokens.GoldMid, top to AmaTokens.GoldBase, 0.5f to AmaTokens.GoldBase, 1f - top to AmaTokens.GoldShadow, 1f to AmaTokens.GoldShadow)
    }
    val metal = Brush.verticalGradient(*stops, startY = 0f, endY = size.height)
    val edge = Brush.verticalGradient(listOf(AmaTokens.GoldGlint.copy(alpha = if (active) 0.9f else 0.5f), Color.Transparent), startY = 0f, endY = size.height * 0.6f)
    val lip = 1.5f * density
    return {
        drawRoundRect(metal, cornerRadius = CornerRadius(radius))
        drawRoundRect(edge, topLeft = Offset(lip / 2, lip / 2), size = Size(size.width - lip, size.height - lip), cornerRadius = CornerRadius(radius), style = Stroke(width = lip))
        // The dark lip around the squares.
        val inset = width - lip / 2
        drawRect(AmaTokens.GoldShadow, topLeft = Offset(inset, inset), size = Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(width = lip))
    }
}

/**
 * The squares of the polished board, all in one drawing (DISENO.md section 9). Each square has a soft light from the
 * top left; the frame casts a shadow on the top and left edges, so the squares sit lower than the gold. [selected] is
 * the gold square of the chosen piece.
 */
fun androidx.compose.ui.draw.CacheDrawScope.polishedSquares(n: Int, selected: Square?, theme: BoardTheme = BoardTheme.BLUE): DrawScope.() -> Unit =
    polishedSquares(n, theme) { displayRow, col -> squareAt(displayRow, col, n) == selected }

/**
 * The squares of a polished board of [n] x [n] (DISENO.md section 9). [isSelected] gets the screen row (0 = top) and
 * the column. a1, at the bottom left, is dark. The size is a parameter so the drawing serves the 4x4 board too.
 */
fun androidx.compose.ui.draw.CacheDrawScope.polishedSquares(n: Int, theme: BoardTheme = BoardTheme.BLUE, isSelected: (Int, Int) -> Boolean): DrawScope.() -> Unit {
    val cell = size.width / n
    val look = squareLook(theme)
    val squares = buildList {
        for (displayRow in 0 until n) for (col in 0 until n) {
            val topLeft = Offset(col * cell, displayRow * cell)
            val colors = when {
                isSelected(displayRow, col) -> listOf(AmaTokens.GoldGlint, AmaTokens.GoldBright, AmaTokens.GoldMid)
                (col + n - 1 - displayRow) % 2 == 0 -> look.dark
                else -> look.light
            }
            val brush = Brush.radialGradient(colors, center = topLeft + Offset(cell * 0.3f, cell * 0.25f), radius = cell * 1.1f)
            add(Triple(topLeft, brush, Size(cell + 0.5f, cell + 0.5f)))
        }
    }
    val depth = 7f * density
    val topShade = Brush.verticalGradient(listOf(AmaTokens.Shadow.copy(alpha = 0.40f), Color.Transparent), startY = 0f, endY = depth)
    val leftShade = Brush.horizontalGradient(listOf(AmaTokens.Shadow.copy(alpha = 0.25f), Color.Transparent), startX = 0f, endX = depth)
    // The theme drawing of each square, built here in the cache, not in every frame (review 3.2, point 18).
    val patterns = squares.mapIndexed { i, (topLeft, _, _) ->
        val col = i % n
        val displayRow = i / n
        if (isSelected(displayRow, col)) null else squarePattern(theme, topLeft, cell, variant = displayRow * n + col, dark = (col + n - 1 - displayRow) % 2 == 0)
    }
    return {
        for ((i, square) in squares.withIndex()) {
            val (topLeft, brush, side) = square
            drawRect(brush, topLeft = topLeft, size = side)
            patterns[i]?.invoke(this)
        }
        drawRect(topShade, size = Size(size.width, depth))
        drawRect(leftShade, size = Size(depth, size.height))
    }
}
