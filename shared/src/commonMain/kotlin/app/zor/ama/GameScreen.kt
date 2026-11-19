package app.zor.ama

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.zor.ama.core.Board
import app.zor.ama.core.GameGenerator
import app.zor.ama.core.GameSession
import app.zor.ama.core.PieceColor
import app.zor.ama.core.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Game screen (phase 6, step 2): a real challenge generated from [seed]. The Reto board is fixed; the Juego board
 * moves by tap and tap. Generating blocks the thread (about 150 ms on a phone), so it runs on [Dispatchers.Default].
 */
@Composable
@Preview
fun GameScreen(seed: Long = 1L, onBack: () -> Unit = {}) {
    var state by remember(seed) { mutableStateOf<GameState?>(null) }
    LaunchedEffect(seed) {
        state = withContext(Dispatchers.Default) {
            GameState(GameSession.start(GameGenerator.generate(seed)))
        }
    }
    val game = state
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (game != null) {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                val gap = 16.dp
                val labelHeight = 48.dp
                val target = game.challenge.target
                if (maxWidth > maxHeight) {
                    // Landscape: side by side. Each board fits half the width and the height under its label.
                    val side = minOf((maxWidth - gap) / 2, maxHeight - labelHeight)
                    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                        Boards(game, target, side)
                    }
                } else {
                    // Portrait: one above the other.
                    val side = minOf(maxWidth, (maxHeight - gap) / 2 - labelHeight)
                    Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
                        Boards(game, target, side)
                    }
                }
            }
            Status(game)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(onClick = game::undo, enabled = game.canUndo) { Text("Deshacer") }
                Button(onClick = onBack) { Text("Volver") }
            }
        } else {
            Button(onClick = onBack) { Text("Volver") }
        }
    }
}

@Composable
private fun Boards(game: GameState, target: Board, side: Dp) {
    LabelledBoard("Reto", target, game.pieceColor, side, highlighted = false)
    LabelledBoard(
        "Juego", game.board, game.pieceColor, side, highlighted = !game.solved,
        selected = game.selected, targets = game.targets,
        onSquareTap = if (game.solved) null else game::onTap,
    )
}

/** Move counter, or the congratulation with the minimum when the challenge is solved (GUIA.md section 3). */
@Composable
private fun Status(game: GameState) {
    if (game.solved) {
        Text("¡Reto completado!", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Movimientos: ${game.moveCounter} · Mínimo: ${game.challenge.minMoves}",
            style = MaterialTheme.typography.titleLarge,
        )
    } else {
        Text("Movimientos: ${game.moveCounter}", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun LabelledBoard(
    title: String,
    board: Board,
    pieceColor: PieceColor,
    side: Dp,
    highlighted: Boolean,
    selected: Square? = null,
    targets: Set<Square> = emptySet(),
    onSquareTap: ((Square) -> Unit)? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
        BoardView(
            board = board,
            pieceColor = pieceColor,
            highlighted = highlighted,
            selected = selected,
            targets = targets,
            onSquareTap = onSquareTap,
            modifier = Modifier.size(side),
        )
    }
}
