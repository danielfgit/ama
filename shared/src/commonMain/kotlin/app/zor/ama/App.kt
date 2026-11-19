package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.zor.ama.core.Board
import app.zor.ama.core.PieceColor
import app.zor.ama.core.Square
import org.jetbrains.compose.resources.painterResource

/** The app picture (chess pieces on a 3x3 board). The desktop window also uses it as its icon. */
@Composable
fun appPicture(): Painter = painterResource(Res.drawable.presentation)

/** Entry screen. Shows the presentation picture and a button to the provisional boards screen. */
@Composable
@Preview
fun App() {
    MaterialTheme {
        var showBoards by rememberSaveable { mutableStateOf(false) }
        if (showBoards) {
            BoardsScreen(onBack = { showBoards = false })
        } else {
            PresentationScreen(onShowBoards = { showBoards = true })
        }
    }
}

@Composable
private fun PresentationScreen(onShowBoards: () -> Unit) {
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = appPicture(),
            contentDescription = "Ajedrez Maestro y Aprendiz",
            contentScale = ContentScale.Fit,
            modifier = Modifier.weight(1f, fill = false).padding(24.dp).widthIn(max = 480.dp),
        )
        Button(onClick = onShowBoards) { Text("Ver tableros") }
    }
}

/** Provisional boards screen (phase 6): the Reto and the Juego boards with a queen, to tune sizes. */
@Composable
@Preview
fun BoardsScreen(onBack: () -> Unit = {}) {
    // All five pieces, on dark and light squares, to tune the piece pictures.
    val challenge = Board.parse("Ra1 Db1 Tc1 Aa3 Cc3")
    var game by remember { mutableStateOf(Board.parse("Rb2 Da2 Tc2 Ab3 Cb1")) }
    var selected by remember { mutableStateOf<Square?>(null) }
    var targets by remember { mutableStateOf(emptySet<Square>()) }
    var moves by remember { mutableStateOf(0) }
    val onTap = { square: Square ->
        when (val result = tap(selected, square, game) { game.legalMoves(it) }) {
            is TapResult.Select -> { selected = result.square; targets = result.targets }
            is TapResult.Move -> {
                game = game.move(result.from, result.to)
                moves++
                selected = null; targets = emptySet()
            }
            TapResult.Deselect -> { selected = null; targets = emptySet() }
            TapResult.Ignore -> Unit
        }
    }
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
            val gap = 16.dp
            val labelHeight = 48.dp
            if (maxWidth > maxHeight) {
                // Landscape: side by side. Each board fits half the width and the height under its label.
                val side = minOf((maxWidth - gap) / 2, maxHeight - labelHeight)
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                    LabelledBoard("Reto", challenge, side, highlighted = false)
                    LabelledBoard("Juego", game, side, highlighted = true, selected = selected, targets = targets, onSquareTap = onTap)
                }
            } else {
                // Portrait: one above the other.
                val side = minOf(maxWidth, (maxHeight - gap) / 2 - labelHeight)
                Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
                    LabelledBoard("Reto", challenge, side, highlighted = false)
                    LabelledBoard("Juego", game, side, highlighted = true, selected = selected, targets = targets, onSquareTap = onTap)
                }
            }
        }
        Text("Movimientos: $moves", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = onBack) { Text("Volver") }
    }
}

@Composable
private fun LabelledBoard(
    title: String,
    board: Board,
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
            pieceColor = PieceColor.WHITE,
            highlighted = highlighted,
            selected = selected,
            targets = targets,
            onSquareTap = onSquareTap,
            modifier = Modifier.size(side),
        )
    }
}
