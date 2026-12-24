package app.zor.ama

import app.zor.ama.core.Board
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import app.zor.ama.core.HintButton
import app.zor.ama.core.HintFrame
import app.zor.ama.core.RetoFade
import app.zor.ama.core.Square
import app.zor.ama.core.StuckHint
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Share of the Juego board that the Reto board takes when they are one above the other. */
const val RETO_SCALE = 0.75f

/** Height of the message area under the boards. It is always reserved, so the boards never jump. */
private val MESSAGE_HEIGHT = 64.dp

/**
 * Height of the top row (Reto board and cards) as a multiple of the Reto board. The three cards with every option on
 * (minimum and moves left) are taller than the Reto board; the extra height is reserved here, whatever the font.
 */
private const val TOP_ROW_SCALE = 1.4f

/** The largest system font scale the cards panel follows (see [StatCards]). */
private const val CARDS_MAX_FONT_SCALE = 1.0f

/** Time the light takes to cross the banner once (DISENO.md, step 4). */
const val BANNER_SHINE_MILLIS = 900

/** Text size of the small buttons that share a row (Volver, Reiniciar, Enviar). */
private val SMALL_ROW_TEXT = 18.sp

/** Reto small at the top with the cards beside it, Juego big below, then message, buttons and "Volver". */
@Composable
internal fun Portrait(game: GameState, onBack: () -> Unit, onSend: (() -> Unit)?, onRestart: () -> Unit, onAgain: (() -> Unit)?) {
    val p = LocalAmaPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // The time left, top left, and the round "otra vez" button, top right (GUIA.md section 10, improvements 2 and 4).
        TopRow(game, onAgain)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val gap = 12.dp
            // The size of the Juego board: the top row has a fixed height, TOP_ROW_SCALE times the Reto board.
            val wanted = minOf(maxWidth, (maxHeight - gap) / (1f + RETO_SCALE * TOP_ROW_SCALE))
            val reto = minOf(wanted * RETO_SCALE, maxWidth * 0.55f)
            val rowWidth = maxOf(wanted, reto + gap + 120.dp).coerceAtMost(maxWidth)
            // The Juego board is sized from the screen, not from what the cards leave (defect D1 of FASE-8b.md): the top
            // row has a fixed height and the cards scroll inside it. With a big system font the cards grow, but the
            // boards keep their size.
            val topRow = reto * TOP_ROW_SCALE
            val juego = minOf(maxWidth, maxHeight - gap - topRow)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(
                    modifier = Modifier.width(rowWidth).height(topRow),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RetoBoard(game, reto)
                    StatCards(game, pairInRow = false, modifier = Modifier.weight(1f).heightIn(max = topRow).amaVerticalScroll(takeFocus = false))
                }
                Box(modifier = Modifier.fillMaxWidth().height(juego), contentAlignment = Alignment.Center) {
                    JuegoBoard(game, juego)
                }
            }
        }
        MessageArea(game)
        Controls(game, vertical = false, height = 64.dp)
        // The small row: Volver, Reiniciar and Enviar. The text is smaller so three buttons fit in 360 dp.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val small = Modifier.weight(1f)
            AmaButton("Volver", onBack, p.back, p.onBack, small, height = 44.dp, fontSize = SMALL_ROW_TEXT, horizontalPadding = 4.dp)
            AmaButton("Reiniciar", onRestart, p.card, p.onCard, small, enabled = game.canRestart, height = 44.dp, fontSize = SMALL_ROW_TEXT, horizontalPadding = 4.dp)
            if (onSend != null) AmaButton("Enviar", onSend, p.card, p.onCard, small, height = 44.dp, fontSize = SMALL_ROW_TEXT, horizontalPadding = 4.dp)
        }
    }
}

/** Boards side by side on the left; the panel with cards and buttons on the right. */
@Composable
internal fun Landscape(game: GameState, onBack: () -> Unit, onSend: (() -> Unit)?, onRestart: () -> Unit, onAgain: (() -> Unit)?) {
    val p = LocalAmaPalette.current
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val gap = 16.dp
                val side = minOf((maxWidth - gap) / 2, maxHeight)
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                    RetoBoard(game, side)
                    JuegoBoard(game, side)
                }
            }
            MessageArea(game)
        }
        Column(
            modifier = Modifier.width(200.dp).fillMaxSize().amaVerticalScroll(takeFocus = false),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            TopRow(game, onAgain)
            StatCards(game, pairInRow = true)
            Controls(game, vertical = true, height = 52.dp)
            // Reiniciar and Enviar share a row, so the panel needs less height on a phone turned sideways.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val half = Modifier.weight(1f)
                AmaButton("Reiniciar", onRestart, p.card, p.onCard, half, enabled = game.canRestart, height = 52.dp, fontSize = SMALL_ROW_TEXT, horizontalPadding = 4.dp)
                if (onSend != null) AmaButton("Enviar", onSend, p.card, p.onCard, half, height = 52.dp, fontSize = SMALL_ROW_TEXT, horizontalPadding = 4.dp)
            }
            AmaButton("Volver", onBack, p.back, p.onBack, Modifier.fillMaxWidth(), height = 52.dp)
        }
    }
}

/**
 * The time left (with a time limit) on the left and the "otra vez" button on the right. Nothing without either. The
 * button is measured first, so it keeps its size; the time gets the rest of the row (the landscape panel is narrow).
 */
@Composable
private fun TopRow(game: GameState, onAgain: (() -> Unit)?) {
    val timed = game.hasTimeLimit
    if (!timed && onAgain == null) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) {
            if (timed) TimePill(game, Modifier.shrinkToFit())
        }
        if (onAgain != null) AgainButton(onAgain)
    }
}

/**
 * Draws the content at its natural size, or scaled down as a whole when it is wider than the space: a long time or a big
 * system font never cuts it.
 */
private fun Modifier.shrinkToFit(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val scale = if (placeable.width > constraints.maxWidth) constraints.maxWidth.toFloat() / placeable.width else 1f
    layout((placeable.width * scale).roundToInt(), (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/** "Tiempo 2:30": what is left of the challenge. It turns red in the last 15 seconds (improvements 2 and 10). */
@Composable
private fun TimePill(game: GameState, modifier: Modifier = Modifier) {
    val p = LocalAmaPalette.current
    val remaining = game.remainingMillis
    val urgent = isUrgent(remaining)
    val background = if (urgent) p.danger else p.banner
    val text = if (urgent) p.onDanger else p.onBackground
    Row(
        modifier = modifier
            .background(background, RoundedCornerShape(24.dp))
            .border(2.dp, if (p.polished) goldBorderBrush(p) else SolidColor(p.cardBorder), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Tiempo", color = text, fontSize = 18.sp)
        Text(formatRemaining(remaining ?: 0L), color = text, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun RetoBoard(game: GameState, side: Dp) {
    val animations = LocalSettings.current.animations
    // A new challenge: the Reto board appears (improvement 9). The box stays while the Reto is covered and uncovered,
    // so each «Mirar» does not fade in again and loses no time of the look (review of 1-12-2026, finding 1).
    Box(Modifier.appear(game.challengeNumber, animations).size(side)) {
        if (game.retoHidden) CoveredReto(game) else UncoveredReto(game, animations)
    }
}

@Composable
private fun UncoveredReto(game: GameState, animations: Boolean) {
    val pieceAlpha = rememberRetoFade(game, animations)
    BoardView(
        board = game.challenge.target,
        pieceColor = game.pieceColor,
        dimmed = !game.locked,
        animations = animations,
        pieceAlpha = pieceAlpha,
        modifier = Modifier.fillMaxSize().tutorialTarget { reto = it },
    )
}

/**
 * The fade of the pieces at the end of a look of a blind game (GUIA.md section 10, improvement 30). The time comes
 * from [GameState.lookElapsedMillis], so a new layout (turning the phone, resizing the window) does not start it
 * again. The frame loop stops when the fade is over. Without animations, or with the challenge solved, every piece
 * stays visible until the Reto is covered.
 */
@Composable
private fun rememberRetoFade(game: GameState, animations: Boolean): (Square) -> Float {
    // Not while the explanation is open: the look starts again when it closes.
    val active = RetoFade.fades(game.blind, game.locked, animations, explanationOpen = LocalTutorialTargets.current != null)
    // From the real time of the look, so a new layout does not draw the faded pieces for one frame.
    val elapsed = remember(game, game.lookId) { mutableLongStateOf(game.lookElapsedMillis()) }
    LaunchedEffect(game, game.lookId, active) {
        if (!active) return@LaunchedEffect
        val end = game.lookMillis
        val start = end - RetoFade.WINDOW_MILLIS
        // Wait without frames until the fade starts.
        val wait = start - game.lookElapsedMillis()
        if (wait > 0) delay(wait)
        while (true) {
            withFrameMillis { }
            elapsed.longValue = game.lookElapsedMillis()
            if (elapsed.longValue >= end) break
        }
    }
    if (!active) return { 1f }
    val board = game.challenge.target
    val lookMillis = game.lookMillis
    val order = remember(board) { RetoFade.order(board) }
    return remember(order, lookMillis, elapsed) {
        { square ->
            val i = order.indexOf(square)
            if (i < 0) 1f else RetoFade.alpha(i, order.size, elapsed.longValue, lookMillis)
        }
    }
}

/** The covered Reto of a blind game: an empty board (with its holes) and the button "Mirar" on it. */
@Composable
private fun CoveredReto(game: GameState) {
    val p = LocalAmaPalette.current
    Box(modifier = Modifier.fillMaxSize().tutorialTarget { reto = it }, contentAlignment = Alignment.Center) {
        BoardView(
            board = Board.of(emptyMap(), game.challenge.target.shape),
            pieceColor = game.pieceColor,
            dimmed = true,
            animations = false,
            modifier = Modifier.fillMaxSize(),
        )
        AmaButton("Mirar", game::look, p.hint, p.onHint, Modifier.fillMaxWidth(0.82f), height = 56.dp, horizontalPadding = 4.dp)
    }
}

@Composable
private fun JuegoBoard(game: GameState, side: Dp) {
    val animations = LocalSettings.current.animations
    BoardView(
        board = game.board,
        pieceColor = game.pieceColor,
        highlighted = !game.locked,
        // Before the first move of the game the frame glows more, so a new player sees where to tap (defect D4).
        inviting = !game.locked && game.challengeNumber == 1 && game.untouched,
        selected = game.selected,
        targets = game.targets,
        marked = rememberMarkedSquare(game),
        // Improvement 15 (GUIA.md section 10): only while playing; a solved board has every piece in place.
        placed = if (LocalSettings.current.markPlaced && !game.locked) game.board.placedSquares(game.challenge.target) else emptySet(),
        onSquareTap = if (game.locked) null else game::onTap,
        onDragStart = if (game.locked) null else game::onDragStart,
        onDrop = if (game.locked) null else game::onDrop,
        animations = animations,
        slideMillis = if (game.slowSlide) SLIDE_ASSISTED_MILLIS else SLIDE_MILLIS,
        celebration = when {
            game.finished -> Celebration.FINISHED
            game.solved -> Celebration.SOLVED
            else -> Celebration.NONE
        },
        // The Juego board pops when the challenge is solved, and more when the game is finished.
        modifier = Modifier
            .appear(game.challengeNumber, animations)
            .pop(game.solved, if (game.finished) POP_FINISHED else POP_SOLVED, animations)
            .size(side)
            .tutorialTarget { juego = it },
    )
}

/** Challenge number with progress, moves and hints. */
@Composable
private fun StatCards(game: GameState, pairInRow: Boolean, modifier: Modifier = Modifier) {
    val settings = LocalSettings.current
    val cards = statCards(
        game.moveCounter,
        game.hintCount,
        game.challenge.minMoves,
        settings.showMinimum,
        // The BFS runs only with the option on (GUIA.md section 10, improvement 19).
        rememberMovesLeft(game, settings.showMovesLeft),
        settings.showMovesLeft,
    )
    // The panel has a fixed height (defect D1 of FASE-8b.md), so its text follows the system font only up to
    // CARDS_MAX_FONT_SCALE. Past that the panel scrolls.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, minOf(density.fontScale, CARDS_MAX_FONT_SCALE))) {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProgressCard(game.challengeNumber, game.challengeCount, Modifier.fillMaxWidth())
            if (pairInRow) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (card in cards) InfoCard(card.label, card.value, Modifier.weight(1f), card.detail)
                }
            } else {
                for (card in cards) InfoCard(card.label, card.value, Modifier.fillMaxWidth(), card.detail, card.inline)
            }
        }
    }
}

/** One card of the panel: a label, a big value and an optional small line under it. */
internal data class StatCard(val label: String, val value: String, val detail: String? = null, val inline: Boolean = false)

/**
 * The cards beside the boards: moves and hints. With the option of GUIA.md section 10, improvement 1 (off by
 * default, because it gives information), the moves card also shows the minimum of the challenge. A line inside the
 * card, not a card of its own: in portrait the panel beside the small Reto has no room for a third card.
 */
internal fun statCards(
    moves: Int,
    hints: Int,
    minMoves: Int,
    showMinimum: Boolean,
    movesLeft: Int?,
    // With the option on and no number yet (the search runs), the line keeps its place with "…".
    showMovesLeft: Boolean = movesLeft != null,
): List<StatCard> = listOf(
    StatCard(
        "Movimientos",
        moves.toString(),
        listOfNotNull(if (showMinimum) "Mínimo: $minMoves" else null, if (showMovesLeft) "Faltan: ${movesLeft ?: "…"}" else null)
            .joinToString("\n").ifEmpty { null },
    ),
    StatCard("Pistas", hints.toString(), inline = true),
)

/**
 * "Deshacer", "Rehacer", and "Pista" or, with the challenge solved, "Siguiente" (GUIA.md sections 6 and 10, improvement
 * 22). With the game finished or lost "Pista" stays off; the notice opens the summary. "Deshacer" and "Rehacer" are icons
 * drawn in code, so they never get cut on a narrow phone. "Pista" and "Siguiente" are text and get a double width. In
 * portrait the three share a line; in the panel of a phone turned sideways the two icons share a line and the third
 * button is below.
 */
@Composable
private fun Controls(game: GameState, vertical: Boolean, height: Dp) {
    val p = LocalAmaPalette.current
    val softHint = LocalSettings.current.softHint
    val animations = LocalSettings.current.animations
    // A soft hint mark is on (improvement 31): "Pista" will move the marked piece. It comes from the history, no search.
    val search = game.search
    // Not tied to the option: the mark is drawn from the history, so the button must agree with it (GUIA.md improvement 31).
    val marking = search.playing && search.marking
    val undo: @Composable (Modifier) -> Unit = {
        AmaIconButton("Deshacer", game::undo, p.undo, p.onUndo, it, enabled = game.canUndo, height = height, icon = { drawUndoIcon(it) })
    }
    val redo: @Composable (Modifier) -> Unit = {
        AmaIconButton("Rehacer", game::redo, p.undo, p.onUndo, it, enabled = game.canRedo, height = height, icon = { drawRedoIcon(it) })
    }
    val third: @Composable (Modifier) -> Unit = {
        if (game.canNext) {
            AmaButton("Siguiente", game::next, p.back, p.onBack, it, height = height)
        } else {
            AmaButton(
                HintButton.text(marking), { game.hint(softHint) }, p.hint, p.onHint,
                // A stuck player (improvement 8): "Pista" beats with animations and always has a gold frame.
                it.pulse(HintButton.pulses(game.stuck, animations), animations), enabled = !game.locked, height = height,
                frame = when (HintButton.frame(marking, game.stuck)) {
                    HintFrame.MARKED -> BoardColors.Marked
                    HintFrame.GOLD -> AmaTokens.GoldBright
                    HintFrame.NONE -> null
                },
            )
        }
    }
    if (vertical) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                undo(Modifier.weight(1f))
                redo(Modifier.weight(1f))
            }
            third(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            undo(Modifier.weight(1f))
            redo(Modifier.weight(1f))
            third(Modifier.weight(2f))
        }
    }
}

/**
 * Under the boards: the congratulation when the challenge is solved (GUIA.md section 4), or a short notice for an
 * illegal tap (section 6). The area keeps its height when it is empty.
 */
@Composable
private fun MessageArea(game: GameState) {
    val p = LocalAmaPalette.current
    Box(modifier = Modifier.fillMaxWidth().height(MESSAGE_HEIGHT), contentAlignment = Alignment.Center) {
        val notice = game.notice
        when {
            // GUIA.md section 10, improvement 8: a short notice wins, it lasts 1.5 s. Also over a banner: with the board locked
            // it can only be an error, such as a game that could not be saved or sent.
            notice != null || game.stuck -> Text(
                notice ?: StuckHint.TEXT,
                color = p.onBack,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(p.back, RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            )
            game.finished -> Banner(
                "¡Partida terminada!",
                "Total: ${game.totalMoves} movimientos",
                // No stars here: "¡Partida terminada!" needs the whole line, and the summary shows every challenge.
                onClick = game::openSummary,
            )
            game.lost -> Banner("¡Se acabó el tiempo!", "Has perdido la partida", mark = "!", onClick = game::openSummary)
            game.solved -> Banner("¡Reto completado!", solvedDetail(game.challenge.minMoves, game.hintCount), game.challengeStars)
        }
    }
}

/**
 * Detail of the congratulation (GUIA.md sections 4 and 7): the minimum and the hints used. The moves are on the
 * "Movimientos" card beside it, so the line stays short.
 */
internal fun solvedDetail(minMoves: Int, hints: Int): String = "Mínimo: $minMoves · Pistas: $hints"

@Composable
private fun Banner(title: String, detail: String, stars: Int? = null, mark: String = "✓", onClick: (() -> Unit)? = null) {
    val p = LocalAmaPalette.current
    val shape = RoundedCornerShape(30.dp)
    // A light that crosses the ribbon once when it appears (DISENO.md, step 4). Only with Animaciones.
    val animations = LocalSettings.current.animations
    val shine = remember(title) { Animatable(if (animations && p.polished) 0f else 1f) }
    LaunchedEffect(title, animations) {
        if (animations && p.polished) shine.animateTo(1f, tween(BANNER_SHINE_MILLIS, easing = FastOutSlowInEasing)) else shine.snapTo(1f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (p.polished) it.shadow(CARD_ELEVATION, shape, clip = false) else it }
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .let {
                if (!p.polished) it.background(p.banner, shape).border(2.dp, p.cardBorder, shape)
                else it.background(Brush.verticalGradient(listOf(bannerTop(p), p.banner)), shape)
                    .border(2.5.dp, goldBorderBrush(p), shape)
            }
            .drawWithContent {
                drawContent()
                val t = shine.value
                if (t < 1f) {
                    val band = size.width * 0.35f
                    val x = -band + (size.width + 2 * band) * t
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent), start = Offset(x - band / 2, 0f), end = Offset(x + band / 2, size.height)))
                }
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The stars of the challenge just solved (GUIA.md section 10, improvement 14) take the place of the tick, so
        // the title keeps its whole line.
        if (stars != null) {
            StarRow(stars, starSize = 20.dp, outline = p.onBackground)
        } else {
            Box(
                modifier = Modifier.size(40.dp).let {
                    if (p.polished) it.background(Brush.radialGradient(listOf(AmaTokens.GoldGlint, p.back, AmaTokens.GoldBase), center = Offset(14f * LocalDensity.current.density, 12f * LocalDensity.current.density)), CircleShape)
                    else it.background(p.back, CircleShape)
                },
                contentAlignment = Alignment.Center,
            ) {
                Text(mark, color = p.onBack, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            // The title in the classic serif (DISENO.md section 6): gold on the navy ribbon.
            Text(title, color = p.bannerTitle, fontSize = 23.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontFamily = AmaFonts.title(), maxLines = 1)
            Text(detail, color = p.onBackground, fontSize = 16.sp, maxLines = 1)
        }
        Spacer(Modifier.width(2.dp))
    }
}
