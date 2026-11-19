package app.zor.ama

import ama.shared.generated.resources.Res
import ama.shared.generated.resources.presentation
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

/** The app picture (chess pieces on a 3x3 board). The desktop window also uses it as its icon. */
@Composable
fun appPicture(): Painter = painterResource(Res.drawable.presentation)

/** Entry screen. Shows the presentation picture until phase 6 builds the game UI. */
@Composable
@Preview
fun App() {
    MaterialTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .safeContentPadding()
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = appPicture(),
                contentDescription = "Ajedrez Maestro y Aprendiz",
                contentScale = ContentScale.Fit,
                modifier = Modifier.padding(24.dp).widthIn(max = 480.dp),
            )
        }
    }
}
