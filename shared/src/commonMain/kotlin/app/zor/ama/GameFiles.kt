package app.zor.ama

/**
 * Sending and opening a game as a file (GUIA.md section 8). Android uses the Share menu and the file picker
 * ([AndroidGameFiles]); desktop uses save and open dialogs ([DesktopGameFiles]).
 */
interface GameFiles {
    /** Sends the save [text]: Share menu on Android, a file chosen by the player on desktop. False on an error. */
    fun send(text: String): Boolean

    /** Asks the player for a file and calls [onText] with its text, or with null if the player cancels. */
    fun open(onText: (String?) -> Unit)
}

/** No sending and no opening, for tests and previews. */
object NoGameFiles : GameFiles {
    override fun send(text: String) = true

    override fun open(onText: (String?) -> Unit) = onText(null)
}

/** Name of the file that is sent. */
const val SEND_FILE_NAME = "ama-partida.json"
