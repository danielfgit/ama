package app.zor.ama

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark navy (phase 6 design), so the system bars always use light icons, also when the
        // phone is in light mode. The default style follows the system mode and would give dark icons on navy.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        // The saved game lives in the private files of the app (GUIA.md section 8).
        val store = FileGameStore(File(filesDir, "partida.json"))
        setContent {
            App(store = store)
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}