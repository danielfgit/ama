package app.zor.ama

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android: "Enviar" opens the Share menu with the save as a file (WhatsApp, email). "Abrir partida" opens the file
 * picker. Build it in `onCreate`, before the activity starts: it registers the picker.
 * The file goes through a FileProvider with the authority `<applicationId>.files` (see the app manifest).
 */
class AndroidGameFiles(private val activity: ComponentActivity) : GameFiles {
    private var pending: ((String?) -> Unit)? = null

    private val picker = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val callback = pending ?: return@registerForActivityResult
        pending = null
        callback(uri?.let(::readText))
    }

    override fun send(text: String): Boolean = try {
        val dir = File(activity.cacheDir, "enviar").apply { mkdirs() }
        val file = File(dir, SEND_FILE_NAME).apply { writeText(text, Charsets.UTF_8) }
        val uri = FileProvider.getUriForFile(activity, activity.packageName + ".files", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(SEND_FILE_NAME, uri) // Lets the Share menu read the file for its preview.
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(Intent.createChooser(share, "Enviar la partida"))
        true
    } catch (e: Exception) {
        false
    }

    override fun open(onText: (String?) -> Unit) {
        pending = onText
        // Any type: WhatsApp and email apps do not always keep application/json.
        picker.launch(arrayOf("*/*"))
    }

    /** The text of a file that another app gives (picker, "Abrir con", Share). Null if it cannot be read. */
    fun readText(uri: Uri): String? = try {
        activity.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
    } catch (e: Exception) {
        null
    }
}
