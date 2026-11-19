package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import org.jetbrains.compose.resources.painterResource

/** The app picture (chess pieces on a 3x3 board). The desktop window also uses it as its icon. */
@Composable
fun appPicture(): Painter = painterResource(Res.drawable.presentation)

/** Entry screen. Shows the presentation picture and a button that starts a game with a random seed. */
@Composable
@Preview
fun App() {
    MaterialTheme {
        // The seed is saved so that turning the phone does not change the game. It is null on the entry screen.
        var seed by rememberSaveable { mutableStateOf<Long?>(null) }
        val current = seed
        if (current != null) {
            GameScreen(seed = current, onBack = { seed = null })
        } else {
            PresentationScreen(onPlay = { seed = Random.nextLong() })
        }
    }
}

@Composable
private fun PresentationScreen(onPlay: () -> Unit) {
    val palette = AmaPalettes.Noche
    Column(
        modifier = Modifier
            .background(palette.background)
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
        CompositionLocalProvider(LocalAmaPalette provides palette) {
            AmaButton("Jugar", onPlay, palette.back, palette.onBack, Modifier.fillMaxWidth(0.6f).padding(bottom = 16.dp))
        }
    }
}
