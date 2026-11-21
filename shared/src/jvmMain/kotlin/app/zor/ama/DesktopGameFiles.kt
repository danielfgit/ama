package app.zor.ama

import java.awt.AWTError
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

/**
 * Desktop: "Enviar" saves the game to a file chosen by the player, to attach it to an email.
 * "Abrir partida" gives a file chosen by the player to [events]; [App] reads it away from the main thread.
 * [window] is the owner of the dialogs.
 */
class DesktopGameFiles(private val events: AppEvents, private val window: () -> Frame?) : GameFiles {
    override fun send(text: String): Boolean {
        val dialog = FileDialog(window(), "Enviar la partida", FileDialog.SAVE).apply { file = SEND_FILE_NAME }
        dialog.isVisible = true // Modal: returns when the player closes the dialog.
        val name = dialog.file ?: return true // Cancelled: not an error.
        return runCatching { File(dialog.directory, name).writeText(text, Charsets.UTF_8) }.isSuccess
    }

    override fun shareText(text: String): ShareResult = try {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        ShareResult.COPIED
    } catch (e: Exception) { // For example HeadlessException: no screen, no clipboard.
        ShareResult.FAILED
    } catch (e: AWTError) { // The toolkit cannot start, for example with no display.
        ShareResult.FAILED
    }

    override fun open() {
        val dialog = FileDialog(window(), "Abrir partida", FileDialog.LOAD)
        dialog.isVisible = true
        val name = dialog.file ?: return // Cancelled: nothing arrives.
        val file = File(dialog.directory, name)
        events.received = { readFile(file) }
    }

    /** Reads [file] after the checks of GUIA.md section 8 (size, extension). It blocks. */
    private fun readFile(file: File): OpenedFile {
        checkFile(file.name, file.length())?.let { return OpenedFile.Error(it) }
        return try {
            file.inputStream().use { readBounded(it::read) }
        } catch (e: Exception) {
            OpenedFile.Error(FILE_UNREADABLE)
        }
    }
}
