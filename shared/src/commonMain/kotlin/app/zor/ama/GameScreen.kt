package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.zor.ama.core.Prize
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.Medal
import app.zor.ama.core.ClockRule
import app.zor.ama.core.Settings
import kotlinx.coroutines.delay

/** Milliseconds that a short notice stays on screen (GUIA.md section 6). */
private const val NOTICE_MILLIS = 1500L

/** How often the screen reads the clock for the notice of a stuck player (GUIA.md section 10, improvement 8). */
private const val STUCK_CHECK_MILLIS = 500L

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
    newMedals: List<EarnedMedal> = emptyList(),
    countsForMedals: Boolean = true,
    onChallenge: (() -> Unit)? = null,
    onCompare: (() -> Unit)? = null,
    newMarks: Map<Medal, List<String>> = emptyMap(),
    marksOfOlderMedals: Map<Medal, List<String>> = emptyMap(),
    newPrizes: List<Prize> = emptyList(),
    showTutorial: Boolean = false,
    onTutorialDone: () -> Unit = {},
    /** The step the explanation opens on. Only the design shots change it, to draw every step. */
    firstTutorialStep: Int = 0,
) {
    // "¿Reiniciar el reto?" is open. It survives turning the phone (GUIA.md section 10, improvement 18).
    // It belongs to one game: another game never inherits it.
    var askingRestart by rememberSaveable(game?.id) { mutableStateOf(false) }
    // "¿Empezar esta partida otra vez desde el reto 1?" is open (GUIA.md section 10, improvement 4).
    // It belongs to one game too: a game that arrives while it is open must not inherit it.
    var askingAgain by rememberSaveable(game?.id) { mutableStateOf(false) }
    // The explanation of the first game (GUIA.md section 10, improvement 8): only in challenge 1 with no event. The step
    // survives turning the phone.
    var tutorialStep by rememberSaveable(game?.id) { mutableStateOf(firstTutorialStep) }
    val tutorial = showTutorial && game != null && !game.showingSummary && !game.locked && game.challengeNumber == 1 && game.noEvents
    val targets = remember { TutorialTargets() }
    CompositionLocalProvider(LocalAmaPalette provides palette, LocalSettings provides settings, LocalTutorialTargets provides if (tutorial) targets else null) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .amaBackground(palette)
                    .safeDrawingPadding()
                    .fillMaxSize()
                    .padding(16.dp)
                    // TalkBack reads only the explanation while it is open, and the keyboard cannot reach the game under it
                    // (Tab and Enter would play a move: review of 1-12-2026, finding 6). A group that nothing enters: canFocus
                    // alone does not reach the buttons inside a column that scrolls (the panel of a wide window).
                    .then(
                        if (tutorial) Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()
                        else Modifier,
                    ),
            ) {
                if (game == null) {
                    AmaButton("Volver", onBack, palette.back, palette.onBack, Modifier.align(Alignment.Center))
                } else {
                    // GUIA.md section 7 (ClockRule): the explanation removes the clock, so it stops, and closing it starts it again.
                    // The session ignores the time of a solved challenge, and ChallengeClock follows whether the app is visible.
                    if (ClockRule.runs(playing = true, visible = true, explaining = tutorial)) ChallengeClock(game)
                    GameTicker(game)
                    // The restart dialog closes when the game cannot restart any more (the time ran out while it was open).
                    LaunchedEffect(game.canRestart) { if (!game.canRestart) askingRestart = false }
                    // The time of a look at the Reto (improvement 30). Here, above the choice of layout, so that resizing
                    // the window does not start it again. The fade of the pieces counts from the same moment.
                    // Not while the explanation is open: the Reto it lights stays visible, and closing it starts a new look.
                    LaunchedEffect(game, game.lookId, tutorial) {
                        if (game.blind && !tutorial) {
                            game.restartLookTime()
                            delay(game.lookMillis)
                            game.hideReto()
                        }
                    }
                    // The notice "Toque una pieza para moverla" (improvement 8): the time of the clock is read while it can come.
                    LaunchedEffect(game, game.mayGetStuck) {
                        while (game.mayGetStuck) {
                            game.refreshStuckClock()
                            delay(STUCK_CHECK_MILLIS)
                        }
                    }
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
                                side = game.side,
                                // The text is made when the player taps, with the name of the settings at that moment.
                                onShare = onShareResult?.let { share ->
                                    { share(resultText(game.summary, game.dailyDate, settings.playerName, game.level, game.side)) }
                                },
                                onAgain = onAgain,
                                newMedals = newMedals,
                                newMarks = newMarks,
                                marksOfOlderMedals = marksOfOlderMedals,
                                newPrizes = newPrizes,
                                countsForMedals = countsForMedals,
                                onChallenge = onChallenge,
                                challengeFrom = game.challengeFrom,
                                onCompare = onCompare,
                                notice = game.notice,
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
            if (tutorial) {
                val step = TutorialStep.entries[tutorialStep.coerceIn(0, TutorialStep.entries.size - 1)]
                TutorialOverlay(step, targets) {
                    if (step.ordinal == TutorialStep.entries.size - 1) {
                        tutorialStep = 0
                        onTutorialDone()
                    } else {
                        tutorialStep = step.ordinal + 1
                    }
                }
            }
        }
    }
}
