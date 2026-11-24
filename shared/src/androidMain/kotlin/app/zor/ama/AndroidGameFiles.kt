package app.zor.ama

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android: "Enviar" opens the Share menu with the save as a file (WhatsApp, email). "Abrir partida" opens the file
 * picker. Build it in `onCreate`, before the activity starts: it registers the picker.
 * The file goes through a FileProvider with the authority `<applicationId>.files` (see the app manifest).
 * A chosen file goes to [events] as a reading function, not as text: [App] reads it away from the main thread.
 * The picker result goes to [events], not to a field of a request: if Android recreates the activity while the
 * picker is open, the new activity registers the picker again and still receives the file.
 */
class AndroidGameFiles(
    private val activity: ComponentActivity,
    private val events: AppEvents,
    private val log: AppLog = NoAppLog,
) : GameFiles {
    private val picker = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) received(uri)
    }

    override fun send(text: String): Boolean = shareFile(SEND_FILE_NAME, "application/json", text, "Enviar la partida", LogEvent.SEND_FILE)

    override fun sendLog(text: String): Boolean = shareFile(LOG_FILE_NAME, "text/plain", text, "Enviar el registro", LogEvent.SEND_LOG)

    /**
     * Opens the Share menu with [text] as the file [name], from the folder `enviar` of the cache (the only one the
     * FileProvider gives). A failure goes to the log as [event] and gives false.
     */
    private fun shareFile(name: String, mime: String, text: String, title: String, event: String): Boolean = try {
        val dir = File(activity.cacheDir, "enviar").apply { mkdirs() }
        val file = File(dir, name).apply { writeText(text, Charsets.UTF_8) }
        val uri = FileProvider.getUriForFile(activity, activity.packageName + ".files", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(name, uri) // Lets the Share menu read the file for its preview.
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(Intent.createChooser(share, title))
        true
    } catch (e: Exception) {
        log.error(event, e)
        false
    }

    override fun shareText(text: String): ShareResult = try {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activity.startActivity(Intent.createChooser(share, "Compartir el resultado"))
        ShareResult.SHARED
    } catch (e: Exception) {
        ShareResult.FAILED
    }

    override fun open() {
        // Any type: WhatsApp and email apps do not always keep application/json.
        picker.launch(arrayOf("*/*"))
    }

    /**
     * The file that was given to the app and may not be dealt with yet, or null. The activity keeps it when the phone
     * turns and gives it again, because the reading is cancelled with the old activity.
     */
    val pending: Uri? get() = pendingUri.takeIf { events.received != null }

    private var pendingUri: Uri? = null

    /** Gives the file at [uri] to the app (picker, "Abrir con", Share). */
    fun received(uri: Uri) {
        pendingUri = uri
        events.received = { readFile(uri) }
    }

    /**
     * Reads the file at [uri] after the checks of GUIA.md section 8 (size, extension). It blocks, so call it away
     * from the main thread.
     */
    private fun readFile(uri: Uri): OpenedFile = try {
        var name: String? = null
        var size: Long? = null
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0)
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
        val rejected = checkFile(name, size)
        if (rejected != null) {
            // Rejected before the stream is opened, so a big or wrong file never holds a stream (security review 8c).
            OpenedFile.Error(rejected)
        } else {
            val input = activity.contentResolver.openInputStream(uri)
            if (input == null) OpenedFile.Error(FILE_UNREADABLE) else input.use { readBounded(it::read) }
        }
    } catch (e: Exception) {
        log.error(LogEvent.READ_FILE, e)
        OpenedFile.Error(FILE_UNREADABLE)
    }
}
