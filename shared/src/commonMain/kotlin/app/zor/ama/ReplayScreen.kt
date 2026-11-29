package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.zor.ama.core.GameStatus
import app.zor.ama.core.Square
import app.zor.ama.core.Solver
import app.zor.ama.core.Board
import app.zor.ama.core.HistoryEvent
import app.zor.ama.core.PieceColor
import app.zor.ama.core.SavedGame
import app.zor.ama.core.replaySteps
import app.zor.ama.core.toAlgebraic
import kotlinx.coroutines.delay

/** Milliseconds between two steps while the viewer plays (GUIA.md section 10, improvement 4: one step per second). */
private const val PLAY_MILLIS = 1000L

/**
 * What the player did at a step: "Jugada Dc2", "Pista Dc2", "Deshacer" or "Reiniciar", and "Inicio del reto" for step 0
 * ([event] null). [before] is the board before the event, which the algebraic notation needs.
 */
internal fun replayEventText(event: HistoryEvent?, before: Board?): String = when (event) {
    null -> "Inicio del reto"
    is HistoryEvent.Play -> (if (event.hint) "Pista " else "Jugada ") + event.move.toAlgebraic(requireNotNull(before))
    HistoryEvent.Undo -> "Deshacer"
    HistoryEvent.Restart -> "Reiniciar"
    HistoryEvent.Redo -> "Rehacer"
    HistoryEvent.Look -> "Mirar"
    HistoryEvent.SoftHint -> "Pista suave"
}

/**
 * The viewer does not show the Reto of the challenge being played in a blind game: that would be a free look
 * (GUIA.md section 10, improvement 30).
 */
internal fun viewerCoversReto(saved: SavedGame, challenge: Int): Boolean =
    saved.blind && saved.status == GameStatus.PLAYING && challenge == saved.currentChallenge - 1

/** The text on the covered Reto of the viewer (GUIA.md section 10, improvement 30). */
internal const val RETO_COVERED_TEXT = "Reto tapado"

/** "2 / 7" for the challenge with 0-based [index]. */
internal fun replayChallengeValue(index: Int, count: Int): String = "${index + 1} / $count"

/** "5 de 12", "Inicio" for step 0, and "—" when the challenge has no event. */
internal fun replayStepValue(step: Int, lastStep: Int): String = when {
    lastStep == 0 -> "—"
    step == 0 -> "Inicio"
    else -> "$step de $lastStep"
}

/**
 * The viewer of a saved game (GUIA.md section 10, improvement 4): the Reto and the Juego of a challenge, step by step.
 * "Anterior" and "Siguiente" move one step, "Reproducir" plays one step per second, and "Reto anterior" and "Reto
 * siguiente" change the challenge. The pieces slide as they do in the game when [animations] is on. It does not change
 * the game. [saved] must restore ([SaveFormat.restore]). [initialChallenge] and [initialStep] choose where it opens.
 */
@Composable
fun ReplayScreen(
    saved: SavedGame,
    animations: Boolean,
    onBack: () -> Unit,
    onAgain: () -> Unit,
    message: String? = null,
    busy: Boolean = false,
    initialChallenge: Int = 0,
    initialStep: Int = 0,
) {
    val p = LocalAmaPalette.current
    PlatformBackHandler(enabled = true, onBack = onBack)
    var challengeIndex by rememberSaveable { mutableIntStateOf(initialChallenge) }
    var stepIndex by rememberSaveable { mutableIntStateOf(initialStep) }
    var playing by remember { mutableStateOf(false) }
    val lastChallenge = saved.history.lastIndex
    val challenge = challengeIndex.coerceIn(0, lastChallenge)
    val steps = remember(saved, challenge) { saved.replaySteps(challenge) }
    val lastStep = steps.lastIndex
    val shown = stepIndex.coerceIn(0, lastStep)
    val step = steps[shown]
    val view = ReplayView(
        reto = saved.challenges[challenge].target.let { if (viewerCoversReto(saved, challenge)) Board.of(emptyMap(), it.shape) else it },
        retoCovered = viewerCoversReto(saved, challenge),
        juego = step.board,
        color = saved.color,
        animations = animations,
        challengeValue = replayChallengeValue(challenge, saved.ranges.size),
        stepValue = replayStepValue(shown, lastStep),
        eventText = replayEventText(step.event, steps.getOrNull(shown - 1)?.board),
        message = message,
        sizeLabel = boardLabel(saved.shape.side),
        // A soft hint changes nothing on the board: the step shows the piece it marked (improvement 31).
        marked = if (step.event == HistoryEvent.SoftHint) {
            remember(saved, challenge, shown) { Solver.solve(step.board, saved.challenges[challenge].target)?.moves?.firstOrNull()?.from }
        } else {
            null
        },
    )

    LaunchedEffect(playing, challenge) {
        while (playing) {
            delay(PLAY_MILLIS)
            if (stepIndex < lastStep) stepIndex++ else playing = false
        }
    }

    val actions = ReplayActions(
        canPrevious = shown > 0,
        canNext = shown < lastStep,
        canPlay = lastStep > 0,
        playing = playing,
        canPreviousChallenge = challenge > 0,
        canNextChallenge = challenge < lastChallenge,
        onPrevious = { playing = false; stepIndex = (shown - 1).coerceAtLeast(0) },
        onNext = { playing = false; stepIndex = (shown + 1).coerceAtMost(lastStep) },
        onPlay = {
            if (playing) {
                playing = false
            } else {
                if (shown >= lastStep) stepIndex = 0
                playing = lastStep > 0
            }
        },
        onPreviousChallenge = { playing = false; challengeIndex = challenge - 1; stepIndex = 0 },
        onNextChallenge = { playing = false; challengeIndex = challenge + 1; stepIndex = 0 },
        onBack = onBack,
        onAgain = onAgain,
        canAgain = !busy,
    )

    BoxWithConstraints(
        modifier = Modifier
            .amaBackground(p)
            .safeDrawingPadding()
            .fillMaxSize()
            .padding(16.dp),
    ) {
        if (maxWidth > maxHeight) ReplayLandscape(view, actions) else ReplayPortrait(view, actions)
    }
}

/**
 * The Reto of the viewer. Covered, it looks like the covered Reto of the game (the empty board under the veil) with
 * the text [RETO_COVERED_TEXT] instead of "Mirar" (GUIA.md section 10, improvement 30).
 */
@Composable
private fun ReplayReto(view: ReplayView, side: Dp) {
    if (!view.retoCovered) {
        BoardView(board = view.reto, pieceColor = view.color, animations = view.animations, modifier = Modifier.size(side))
        return
    }
    val p = LocalAmaPalette.current
    // The text follows the size of the board, not the font size of the phone: the small Reto of a narrow screen is
    // under 100 dp wide, and a large font would cut "tapado" in two.
    val textSize = with(LocalDensity.current) { minOf(side * 0.15f, 20.dp).toSp() }
    Box(
        modifier = Modifier.size(side).clearAndSetSemantics { contentDescription = RETO_COVERED_TEXT },
        contentAlignment = Alignment.Center,
    ) {
        BoardView(board = view.reto, pieceColor = view.color, dimmed = true, animations = false, modifier = Modifier.fillMaxSize())
        Text(
            RETO_COVERED_TEXT,
            color = p.onCard,
            fontSize = textSize,
            lineHeight = textSize * 1.15f,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(4.dp)
                .background(p.card, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

/** What the viewer shows now. */
private class ReplayView(
    val reto: Board,
    val juego: Board,
    val color: PieceColor,
    val animations: Boolean,
    val challengeValue: String,
    val stepValue: String,
    val eventText: String,
    /** A notice for the player (for example, the game could not start again). It takes the place of the event. */
    val message: String? = null,
    /** "4x4" on the large board, else null. */
    val sizeLabel: String? = null,
    /** The piece a soft hint marked at this step, else null. */
    val marked: Square? = null,
    /** The Reto is covered ([viewerCoversReto]): [reto] is the empty board. */
    val retoCovered: Boolean = false,
)

/** What the buttons of the viewer can do and do. */
private class ReplayActions(
    val canPrevious: Boolean,
    val canNext: Boolean,
    val canPlay: Boolean,
    val playing: Boolean,
    val canPreviousChallenge: Boolean,
    val canNextChallenge: Boolean,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onPlay: () -> Unit,
    val onPreviousChallenge: () -> Unit,
    val onNextChallenge: () -> Unit,
    val onBack: () -> Unit,
    val onAgain: () -> Unit,
    val canAgain: Boolean = true,
)

/** The challenge and the step, in a card like the ones of the game screen: a small label and a big value each. */
@Composable
private fun ReplayInfo(view: ReplayView, modifier: Modifier = Modifier, height: Dp? = null) {
    val p = LocalAmaPalette.current
    val label = view.sizeLabel?.let { "Reto · $it" } ?: "Reto"
    if (height != null) {
        // As high as the Reto beside it: with a large font the four lines shrink, so the Juego below keeps its room.
        Column(
            modifier = modifier
                .height(height)
                .amaCard(p, RoundedCornerShape(16.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // One text for the four lines, so the whole block shrinks together to the height of the card.
            val text = buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 0.7.em)) { append(label) }
                append("\n")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(view.challengeValue) }
                append("\n")
                withStyle(SpanStyle(fontSize = 0.7.em)) { append("Paso") }
                append("\n")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(view.stepValue) }
            }
            Text(
                text,
                Modifier.fillMaxSize().wrapContentHeight(),
                color = p.onCard,
                textAlign = TextAlign.Center,
                lineHeight = 1.2.em,
                maxLines = 4,
                autoSize = INFO_SIZE,
            )
        }
        return
    }
    Column(
        modifier = modifier
            .amaCard(p, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = p.onCard, fontSize = 18.sp, maxLines = 1)
        Text(view.challengeValue, color = p.onCard, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("Paso", color = p.onCard, fontSize = 18.sp)
        Text(view.stepValue, color = p.onCard, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The size of the values of the card beside the Reto; the labels are 0.7 of it (18 sp beside 26 sp at most). */
private val INFO_SIZE = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 26.sp)

/** The line under the boards: what the player did at this step. */
@Composable
private fun ReplayEvent(view: ReplayView) {
    val p = LocalAmaPalette.current
    Box(modifier = Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
        Text(
            view.message ?: view.eventText,
            color = p.onBack,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(p.back, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

/**
 * The buttons: step back and forward, play, change the challenge, and go back. With [stacked] every button has its own
 * line (the narrow panel of a phone turned sideways); otherwise "Anterior" and "Siguiente" share a line, and so do the
 * two "Reto" buttons.
 */
@Composable
private fun ReplayButtons(a: ReplayActions, stepHeight: Dp, smallHeight: Dp, stacked: Boolean) {
    val p = LocalAmaPalette.current
    val previous = @Composable { modifier: Modifier ->
        AmaButton("Anterior", a.onPrevious, p.undo, p.onUndo, modifier, enabled = a.canPrevious, height = stepHeight)
    }
    val next = @Composable { modifier: Modifier ->
        AmaButton("Siguiente", a.onNext, p.back, p.onBack, modifier, enabled = a.canNext, height = stepHeight)
    }
    val previousChallenge = @Composable { modifier: Modifier ->
        AmaButton("Reto anterior", a.onPreviousChallenge, p.card, p.onCard, modifier, enabled = a.canPreviousChallenge, height = smallHeight, fontSize = 18.sp, horizontalPadding = 4.dp)
    }
    val nextChallenge = @Composable { modifier: Modifier ->
        AmaButton("Reto siguiente", a.onNextChallenge, p.card, p.onCard, modifier, enabled = a.canNextChallenge, height = smallHeight, fontSize = 18.sp, horizontalPadding = 4.dp)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (stacked) {
            previous(Modifier.fillMaxWidth())
            next(Modifier.fillMaxWidth())
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                previous(Modifier.weight(1f))
                next(Modifier.weight(1f))
            }
        }
        AmaButton(
            if (a.playing) "Pausa" else "Reproducir",
            a.onPlay,
            p.hint,
            p.onHint,
            Modifier.fillMaxWidth(),
            enabled = a.canPlay,
            height = smallHeight,
        )
        if (stacked) {
            previousChallenge(Modifier.fillMaxWidth())
            nextChallenge(Modifier.fillMaxWidth())
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                previousChallenge(Modifier.weight(1f))
                nextChallenge(Modifier.weight(1f))
            }
        }
        // "Jugar otra vez" starts a new game with these challenges (GUIA.md section 10, improvement 4).
        if (stacked) {
            AmaButton("Jugar otra vez", a.onAgain, p.hint, p.onHint, Modifier.fillMaxWidth(), enabled = a.canAgain, height = smallHeight)
            AmaButton("Volver", a.onBack, p.back, p.onBack, Modifier.fillMaxWidth(), height = 44.dp)
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AmaButton("Volver", a.onBack, p.back, p.onBack, Modifier.weight(1f), height = 44.dp, fontSize = 18.sp, horizontalPadding = 4.dp)
                AmaButton("Jugar otra vez", a.onAgain, p.hint, p.onHint, Modifier.weight(1f), enabled = a.canAgain, height = 44.dp, fontSize = 18.sp, horizontalPadding = 4.dp)
            }
        }
    }
}

/** The Reto small at the top with the card beside it, the Juego big below, the event and the buttons. */
@Composable
private fun ReplayPortrait(view: ReplayView, a: ReplayActions) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val gap = 12.dp
            // The size the Juego would have if the card were not taller than the Reto: it only sets the Reto and the row.
            val planned = minOf(maxWidth, (maxHeight - gap) / (1f + RETO_SCALE))
            val reto = minOf(planned * RETO_SCALE, maxWidth * 0.48f)
            val rowWidth = maxOf(planned, reto + gap + 120.dp).coerceAtMost(maxWidth)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier.width(rowWidth),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReplayReto(view, reto)
                    ReplayInfo(view, Modifier.weight(1f), height = reto)
                }
                // The Juego takes the space left under the row. With a large font the card is taller than the Reto,
                // so the Juego gets smaller instead of going under the card or under the event (review 3.x, viewer).
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val juego = minOf(maxWidth, maxHeight)
                    BoardView(board = view.juego, marked = view.marked, pieceColor = view.color, animations = view.animations, modifier = Modifier.size(juego))
                }
            }
        }
        ReplayEvent(view)
        ReplayButtons(a, stepHeight = 60.dp, smallHeight = 48.dp, stacked = false)
    }
}

/** The boards side by side on the left; the card and the buttons on the right. */
@Composable
private fun ReplayLandscape(view: ReplayView, a: ReplayActions) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val gap = 16.dp
                val side = minOf((maxWidth - gap) / 2, maxHeight)
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                    ReplayReto(view, side)
                    BoardView(board = view.juego, marked = view.marked, pieceColor = view.color, animations = view.animations, modifier = Modifier.size(side))
                }
            }
            ReplayEvent(view)
        }
        Column(
            modifier = Modifier.width(250.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            ReplayInfo(view, Modifier.fillMaxWidth())
            ReplayButtons(a, stepHeight = 52.dp, smallHeight = 48.dp, stacked = true)
        }
    }
}
