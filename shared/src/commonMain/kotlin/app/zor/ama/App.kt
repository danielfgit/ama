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
import app.zor.ama.core.PieceType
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
    val challenge = Board.of(mapOf(Square.parse("a1") to PieceType.QUEEN))
    val game = Board.of(mapOf(Square.parse("c3") to PieceType.QUEEN))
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
                    LabelledBoard("Juego", game, side, highlighted = true)
                }
            } else {
                // Portrait: one above the other.
                val side = minOf(maxWidth, (maxHeight - gap) / 2 - labelHeight)
                Column(verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
                    LabelledBoard("Reto", challenge, side, highlighted = false)
                    LabelledBoard("Juego", game, side, highlighted = true)
                }
            }
        }
        Button(onClick = onBack) { Text("Volver") }
    }
}

@Composable
private fun LabelledBoard(
    title: String,
    board: Board,
    side: Dp,
    highlighted: Boolean,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 8.dp))
        BoardView(
            board = board,
            pieceColor = PieceColor.WHITE,
            highlighted = highlighted,
            modifier = Modifier.size(side),
        )
    }
}
