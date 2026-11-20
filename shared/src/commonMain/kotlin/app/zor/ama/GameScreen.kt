package app.zor.ama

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import app.zor.ama.core.Medal
import app.zor.ama.core.Settings

/** Share of the Juego board that the Reto board takes when they are one above the other. */
const val RETO_SCALE = 0.75f

/** Height of the message area under the boards. It is always reserved, so the boards never jump. */
private val MESSAGE_HEIGHT = 64.dp

/** Text size of the small buttons that share a row (Volver, Reiniciar, Enviar). */
private val SMALL_ROW_TEXT = 18.sp

/** Milliseconds between two ticks of the clock while the game has a time limit (GUIA.md section 10, improvement 2). */
private const val TICK_MILLIS = 200L

/** The last milliseconds in which the time turns red (GUIA.md section 10, improvement 2): 15 seconds. */
internal const val URGENT_MILLIS = 15_000L

/** The remaining time as `m:ss`, rounded up to the second, so `0:00` is only when the time is really over. */
internal fun formatRemaining(millis: Long): String = formatTime((millis.coerceAtLeast(0) + 999) / 1000 * 1000)

/**
 * Milliseconds between two tics of the tic-tac when [remainingMillis] are left (GUIA.md section 10, improvement 10):
 * 1000 at 15 s, 250 at the end, in a straight line between them.
 */
internal fun tickIntervalMillis(remainingMillis: Long): Long {
    val left = remainingMillis.coerceIn(0L, URGENT_MILLIS)
    return 250L + 750L * left / URGENT_MILLIS
}

/** The time is in its last 15 seconds (GUIA.md section 10, improvements 2 and 10). False without a time limit. */
internal fun isUrgent(remainingMillis: Long?): Boolean = remainingMillis != null && remainingMillis <= URGENT_MILLIS

/** Milliseconds that a short notice stays on screen (GUIA.md section 6). */
private const val NOTICE_MILLIS = 1500L

/**
 * Game screen: the Reto board is fixed and dimmed; the Juego board moves by tap and tap or by dragging.
 * [game] is null only in previews, before a game is ready.
 */
@Composable
fun GameContent(
    game: GameState?,
    onBack: () -> Unit,
    palette: AmaPalette,
    onSend: (() -> Unit)? = null,
    onShareResult: ((String) -> ShareResult)? = null,
    onAgain: (() -> Unit)? = null,
    settings: Settings = Settings(),
    newMedals: List<Medal> = emptyList(),
    onChallenge: (() -> Unit)? = null,
    onCompare: (() -> Unit)? = null,
) {
    // "¿Reiniciar el reto?" is open. It survives turning the phone (GUIA.md section 10, improvement 18).
    // It belongs to one game: another game never inherits it.
    var askingRestart by rememberSaveable(game?.id) { mutableStateOf(false) }
    // "¿Empezar esta partida otra vez desde el reto 1?" is open (GUIA.md section 10, improvement 4).
    var askingAgain by rememberSaveable { mutableStateOf(false) }
    CompositionLocalProvider(LocalAmaPalette provides palette, LocalSettings provides settings) {
        Box(
            modifier = Modifier
                .background(palette.background)
                .safeContentPadding()
                .fillMaxSize()
                .padding(16.dp),
        ) {
            if (game == null) {
                AmaButton("Volver", onBack, palette.back, palette.onBack, Modifier.align(Alignment.Center))
            } else {
                ChallengeClock(game)
                // With a time limit the clock ticks, so the remaining time moves and a lost game is noticed. It ticks
                // only while the app is visible: in the background the clock is stopped (ChallengeClock).
                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(game, lifecycleOwner) {
                    if (game.hasTimeLimit) lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (true) {
                            delay(TICK_MILLIS)
                            game.tick()
                        }
                    }
                }
                // The restart dialog closes when the game cannot restart any more (the time ran out while it was open).
                LaunchedEffect(game.canRestart) { if (!game.canRestart) askingRestart = false }
                // The notice goes away by itself.
                LaunchedEffect(game.noticeId) {
                    if (game.notice != null) {
                        delay(NOTICE_MILLIS)
                        game.clearNotice()
                    }
                }
                if (game.showingSummary) {
                    Box(modifier = Modifier.fillMaxSize().appear(Unit, settings.animations)) {
                        SummaryContent(
                            game.summary,
                            game::closeSummary,
                            game.dailyDate,
                            level = game.level,
                            // The text is made when the player taps, with the name of the settings at that moment.
                            onShare = onShareResult?.let { share ->
                                { share(resultText(game.summary, game.dailyDate, settings.playerName, game.level)) }
                            },
                            onAgain = onAgain,
                            newMedals = newMedals,
                            onChallenge = onChallenge,
                            challengeFrom = game.challengeFrom,
                            onCompare = onCompare,
                        )
                    }
                } else {
                    val onRestart = { askingRestart = true }
                    val onAskAgain = onAgain?.let { { askingAgain = true } }
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        if (maxWidth > maxHeight) {
                            Landscape(game, onBack, onSend, onRestart, onAskAgain)
                        } else {
                            Portrait(game, onBack, onSend, onRestart, onAskAgain)
                        }
                    }
                    if (askingAgain && onAgain != null) {
                        AgainDialog(
                            onAgain = { askingAgain = false; onAgain() },
                            onStay = { askingAgain = false },
                        )
                    }
                    if (askingRestart && game.canRestart) {
                        RestartDialog(
                            onRestart = { askingRestart = false; game.restart() },
                            onStay = { askingRestart = false },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Runs the clock of the challenge while the app is visible (GUIA.md section 7). On Android, ON_STOP comes when the
 * app goes to the background or the screen turns off. On desktop, when the window is minimised. Leaving the screen
 * stops the clock too.
 */
@Composable
private fun ChallengeClock(game: GameState) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(game, owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> game.startClock()
                Lifecycle.Event.ON_STOP -> game.stopClock()
                else -> Unit
            }
        }
        // Adding the observer sends ON_START at once if the app is already visible.
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            game.stopClock()
        }
    }
}

/** Reto small at the top with the cards beside it, Juego big below, then message, buttons and "Volver". */
@Composable
private fun Portrait(game: GameState, onBack: () -> Unit, onSend: (() -> Unit)?, onRestart: () -> Unit, onAgain: (() -> Unit)?) {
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
            val juego = minOf(maxWidth, (maxHeight - gap) / (1f + RETO_SCALE))
            val reto = minOf(juego * RETO_SCALE, maxWidth * 0.55f)
            val rowWidth = maxOf(juego, reto + gap + 120.dp).coerceAtMost(maxWidth)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(
                    modifier = Modifier.width(rowWidth),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RetoBoard(game, reto)
                    StatCards(game, pairInRow = false, modifier = Modifier.weight(1f))
                }
                JuegoBoard(game, juego)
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
private fun Landscape(game: GameState, onBack: () -> Unit, onSend: (() -> Unit)?, onRestart: () -> Unit, onAgain: (() -> Unit)?) {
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
            modifier = Modifier.width(250.dp).fillMaxSize().verticalScroll(rememberScrollState()),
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

/** The time left (with a time limit) on the left and the "otra vez" button on the right. Nothing without either. */
@Composable
private fun TopRow(game: GameState, onAgain: (() -> Unit)?) {
    val timed = game.hasTimeLimit
    if (!timed && onAgain == null) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        if (timed) TimePill(game) else Spacer(Modifier.width(1.dp))
        if (onAgain != null) AgainButton(onAgain)
    }
}

/** "Tiempo 2:30": what is left of the challenge. It turns red in the last 15 seconds (improvements 2 and 10). */
@Composable
private fun TimePill(game: GameState) {
    val p = LocalAmaPalette.current
    val remaining = game.remainingMillis
    val urgent = isUrgent(remaining)
    val background = if (urgent) p.danger else p.banner
    val text = if (urgent) p.onDanger else p.onBackground
    Row(
        modifier = Modifier
            .background(background, RoundedCornerShape(24.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(24.dp))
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
    BoardView(
        board = game.challenge.target,
        pieceColor = game.pieceColor,
        dimmed = !game.locked,
        animations = animations,
        // A new challenge: the Reto board appears (improvement 9).
        modifier = Modifier.appear(game.challengeNumber, animations).size(side),
    )
}

@Composable
private fun JuegoBoard(game: GameState, side: Dp) {
    val animations = LocalSettings.current.animations
    BoardView(
        board = game.board,
        pieceColor = game.pieceColor,
        highlighted = !game.locked,
        selected = game.selected,
        targets = game.targets,
        // Improvement 15 (GUIA.md section 10): only while playing; a solved board has every piece in place.
        placed = if (LocalSettings.current.markPlaced && !game.locked) game.board.placedSquares(game.challenge.target) else emptySet(),
        onSquareTap = if (game.locked) null else game::onTap,
        onDragStart = if (game.locked) null else game::onDragStart,
        onDrop = if (game.locked) null else game::onDrop,
        animations = animations,
        // The Juego board pops when the challenge is solved, and more when the game is finished.
        modifier = Modifier
            .appear(game.challengeNumber, animations)
            .pop(game.solved, if (game.finished) POP_FINISHED else POP_SOLVED, animations)
            .size(side),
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
        if (settings.showMovesLeft) game.movesLeft else null,
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ProgressCard(game.challengeNumber, game.challengeCount, Modifier.fillMaxWidth())
        if (pairInRow) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (card in cards) InfoCard(card.label, card.value, Modifier.weight(1f), card.detail)
            }
        } else {
            for (card in cards) InfoCard(card.label, card.value, Modifier.fillMaxWidth(), card.detail)
        }
    }
}

/** One card of the panel: a label, a big value and an optional small line under it. */
internal data class StatCard(val label: String, val value: String, val detail: String? = null)

/**
 * The cards beside the boards: moves and hints. With the option of GUIA.md section 10, improvement 1 (off by
 * default, because it gives information), the moves card also shows the minimum of the challenge. A line inside the
 * card, not a card of its own: in portrait the panel beside the small Reto has no room for a third card.
 */
internal fun statCards(moves: Int, hints: Int, minMoves: Int, showMinimum: Boolean, movesLeft: Int?): List<StatCard> = listOf(
    StatCard(
        "Movimientos",
        moves.toString(),
        listOfNotNull(if (showMinimum) "Mínimo: $minMoves" else null, movesLeft?.let { "Faltan: $it" })
            .joinToString("\n").ifEmpty { null },
    ),
    StatCard("Pistas", hints.toString()),
)

/**
 * "Deshacer", "Rehacer", and "Pista" or, with the challenge solved, "Siguiente" (GUIA.md sections 6 and 10, improvement
 * 22). With the game finished or lost "Pista" stays off; the notice opens the summary. In portrait the three share a
 * line, so the text is a little smaller than in the panel of a phone turned sideways.
 */
@Composable
private fun Controls(game: GameState, vertical: Boolean, height: Dp) {
    val p = LocalAmaPalette.current
    val size = if (vertical) 22.sp else 19.sp
    val padding = if (vertical) 12.dp else 4.dp
    val undo: @Composable (Modifier) -> Unit = {
        AmaButton("Deshacer", game::undo, p.undo, p.onUndo, it, enabled = game.canUndo, height = height, fontSize = size, horizontalPadding = padding)
    }
    val redo: @Composable (Modifier) -> Unit = {
        AmaButton("Rehacer", game::redo, p.undo, p.onUndo, it, enabled = game.canRedo, height = height, fontSize = size, horizontalPadding = padding)
    }
    val third: @Composable (Modifier) -> Unit = {
        if (game.canNext) {
            AmaButton("Siguiente", game::next, p.back, p.onBack, it, height = height, fontSize = size, horizontalPadding = padding)
        } else {
            AmaButton("Pista", game::hint, p.hint, p.onHint, it, enabled = !game.locked, height = height, fontSize = size, horizontalPadding = padding)
        }
    }
    if (vertical) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            undo(Modifier.fillMaxWidth())
            redo(Modifier.fillMaxWidth())
            third(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            undo(Modifier.weight(1f))
            redo(Modifier.weight(1f))
            third(Modifier.weight(1f))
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
            game.finished -> Banner(
                "¡Partida terminada!",
                "Total: ${game.totalMoves} movimientos",
                // No stars here: "¡Partida terminada!" needs the whole line, and the summary shows every challenge.
                onClick = game::openSummary,
            )
            game.lost -> Banner("¡Se acabó el tiempo!", "Has perdido la partida", mark = "!", onClick = game::openSummary)
            game.solved -> Banner("¡Reto completado!", solvedDetail(game.challenge.minMoves, game.hintCount), game.challengeStars)
            notice != null -> Text(
                notice,
                color = p.onBack,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(p.back, RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            )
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(p.banner, RoundedCornerShape(30.dp))
            .border(2.dp, p.cardBorder, RoundedCornerShape(30.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The stars of the challenge just solved (GUIA.md section 10, improvement 14) take the place of the tick, so
        // the title keeps its whole line.
        if (stars != null) {
            StarRow(stars, starSize = 20.dp, outline = p.onBackground)
        } else {
            Box(modifier = Modifier.size(40.dp).background(p.back, CircleShape), contentAlignment = Alignment.Center) {
                Text(mark, color = p.onBack, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.onBackground, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(detail, color = p.onBackground, fontSize = 16.sp, maxLines = 1)
        }
        Spacer(Modifier.width(2.dp))
    }
}
