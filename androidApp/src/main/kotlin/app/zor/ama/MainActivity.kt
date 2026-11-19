package app.zor.ama

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always light (best contrast for elderly players), so the system bars always use dark icons,
        // also when the phone is in dark mode (finding 47). The default style follows the system mode and gives
        // white icons on the light background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(LIGHT_SCRIM, DARK_SCRIM),
        )
        super.onCreate(savedInstanceState)

        setContent {
            App()
        }
    }
}

// The scrims androidx uses for the 3-button navigation bar: almost opaque white, and black on old Android
// versions that cannot draw dark icons.
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}