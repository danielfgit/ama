package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.zor.ama.core.Prize
import app.zor.ama.core.EarnedMedal
import app.zor.ama.core.Medal
import app.zor.ama.core.Settings
import kotlinx.coroutines.delay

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
    newMedals: List<EarnedMedal> = emptyList(),
    countsForMedals: Boolean = true,
    onChallenge: (() -> Unit)? = null,
    onCompare: (() -> Unit)? = null,
    newMarks: Map<Medal, List<String>> = emptyMap(),
    newPrizes: List<Prize> = emptyList(),
) {
    // "¿Reiniciar el reto?" is open. It survives turning the phone (GUIA.md section 10, improvement 18).
    // It belongs to one game: another game never inherits it.
    var askingRestart by rememberSaveable(game?.id) { mutableStateOf(false) }
    // "¿Empezar esta partida otra vez desde el reto 1?" is open (GUIA.md section 10, improvement 4).
    // It belongs to one game too: a game that arrives while it is open must not inherit it.
    var askingAgain by rememberSaveable(game?.id) { mutableStateOf(false) }
    CompositionLocalProvider(LocalAmaPalette provides palette, LocalSettings provides settings) {
        Box(
            modifier = Modifier
                .amaBackground(palette)
                .safeDrawingPadding()
                .fillMaxSize()
                .padding(16.dp),
        ) {
            if (game == null) {
                AmaButton("Volver", onBack, palette.back, palette.onBack, Modifier.align(Alignment.Center))
            } else {
                ChallengeClock(game)
                GameTicker(game)
                // The restart dialog closes when the game cannot restart any more (the time ran out while it was open).
                LaunchedEffect(game.canRestart) { if (!game.canRestart) askingRestart = false }
                // The time of a look at the Reto (improvement 30). Here, above the choice of layout, so that resizing
                // the window does not start it again. The fade of the pieces counts from the same moment.
                LaunchedEffect(game, game.lookId) {
                    if (game.blind) {
                        game.restartLookTime()
                        delay(game.lookMillis)
                        game.hideReto()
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
    }
}
