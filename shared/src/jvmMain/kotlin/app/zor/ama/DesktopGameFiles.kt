package app.zor.ama

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/**
 * Desktop: "Enviar" saves the game to a file chosen by the player, to attach it to an email.
 * "Abrir partida" reads a file chosen by the player. [window] is the owner of the dialogs.
 */
class DesktopGameFiles(private val window: () -> Frame?) : GameFiles {
    override fun send(text: String): Boolean {
        val dialog = FileDialog(window(), "Enviar la partida", FileDialog.SAVE).apply { file = SEND_FILE_NAME }
        dialog.isVisible = true // Modal: returns when the player closes the dialog.
        val name = dialog.file ?: return true // Cancelled: not an error.
        return runCatching { File(dialog.directory, name).writeText(text, Charsets.UTF_8) }.isSuccess
    }

    override fun open(onText: (String?) -> Unit) {
        val dialog = FileDialog(window(), "Abrir partida", FileDialog.LOAD)
        dialog.isVisible = true
        val name = dialog.file ?: return onText(null)
        onText(runCatching { File(dialog.directory, name).readText(Charsets.UTF_8) }.getOrNull())
    }
}
