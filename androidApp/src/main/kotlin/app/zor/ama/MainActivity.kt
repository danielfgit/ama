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
    private lateinit var files: AndroidGameFiles
    private lateinit var sounds: AndroidSoundPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is dark navy by default (phase 6 design), so the system bars start with light icons, also when the
        // phone is in light mode. The default style follows the system mode and would give dark icons on navy.
        // The light mode of the settings (GUIA.md section 10, improvement 13) switches them in setSystemBars.
        setSystemBars(lightMode = false)
        super.onCreate(savedInstanceState)

        // The saved games live in the private files of the app, one file each (GUIA.md section 8, Mis partidas).
        val library = FileGameLibrary(File(filesDir, "partidas"))
        // The only saved game of version 1.3 or older moves to the library the first time.
        val legacyStore = FileTextStore(File(filesDir, "partida.json"))
        // The settings live in another file, so opening a game never changes them (GUIA.md section 10, improvement 25).
        val settingsStore = FileTextStore(File(filesDir, "ajustes.json"))
        // The statistics live in a third file, apart from the games and the settings (improvement 21).
        val statsStore = FileTextStore(File(filesDir, "estadisticas.json"))
        // The error log is in the private files of the app: it adds no permission (GUIA.md section 10, improvement 25).
        val log = FileAppLog(File(filesDir, "registro"))
        installCrashLogging(log)
        // Turning the phone builds the activity again: the start is written once.
        val deviceInfo = androidDeviceInfo(this)
        if (savedInstanceState == null) log.logStart(deviceInfo)
        // Registers the file picker, so it must be built here, before the activity starts.
        files = AndroidGameFiles(this, events, log)
        sounds = AndroidSoundPlayer(this)
        val haptics = AndroidHaptics(this)
        // A game received as a file. Only on the first start: after turning the phone the game is already open.
        // A file that was still being read when the phone turned is given again: its reading was cancelled.
        if (savedInstanceState == null) deliver(intent) else pendingFile(savedInstanceState)?.let(files::received)
        setContent {
            App(
                library = library,
                legacyStore = legacyStore,
                settingsStore = settingsStore,
                statsStore = statsStore,
                files = files,
                events = events,
                sounds = sounds,
                haptics = haptics,
                log = log,
                deviceInfo = deviceInfo,
                onLightModeChange = { setSystemBars(it) },
            )
        }
    }

    /** Keeps the file that is not dealt with yet, so turning the phone does not lose it. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        files.pending?.let { outState.putParcelable(PENDING_FILE, it) }
    }

    private fun pendingFile(state: Bundle): Uri? =
        if (Build.VERSION.SDK_INT >= 33) {
            state.getParcelable(PENDING_FILE, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            state.getParcelable(PENDING_FILE)
        }

    /** The player frees its audio tracks: a new activity (turning the phone) builds a new player. */
    override fun onDestroy() {
        super.onDestroy()
        sounds.release()
    }

    /** Dark icons on the light palette, light icons on the dark one. The bars stay transparent (edge to edge). */
    private fun setSystemBars(lightMode: Boolean) {
        val style = if (lightMode) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    /** AMA is already open and another app gives it a file ("Abrir con", Share): see `launchMode` in the manifest. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deliver(intent)
    }

    /** Gives the file of the intent, if any, to the app. [App] opens it without asking: the open game is already saved. */
    private fun deliver(intent: Intent?) {
        receivedFile(intent)?.let(files::received)
    }

    /**
     * The file of a "VIEW" (Abrir con) or "SEND" (Compartir) intent, or null. Only `content://` addresses of other
     * apps pass: see [isReadableSource].
     */
    private fun receivedFile(intent: Intent?): Uri? = intentFile(intent)?.takeIf {
        isReadableSource(it.scheme, it.authority, "$packageName.files")
    }

    private fun intentFile(intent: Intent?): Uri? = when (intent?.action) {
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

private const val PENDING_FILE = "pending_file"

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
