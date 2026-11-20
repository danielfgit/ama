package app.zor.ama

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import java.io.File

class MainActivity : ComponentActivity() {
    private val events = AppEvents()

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
        // Registers the file picker, so it must be built here, before the activity starts.
        val files = AndroidGameFiles(this)
        // A game received as a file. Only on the first start: after turning the phone the game is already open.
        if (savedInstanceState == null) receivedFile(intent)?.let { uri -> events.received = files.readText(uri) }
        setContent {
            App(store = store, files = files, events = events)
        }
    }

    /** The file of a "VIEW" (Abrir con) or "SEND" (Compartir) intent, or null. */
    private fun receivedFile(intent: Intent?): Uri? = when (intent?.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        else -> null
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
