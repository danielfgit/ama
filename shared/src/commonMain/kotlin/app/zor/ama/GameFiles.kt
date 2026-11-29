package app.zor.ama

/**
 * Sending and opening a game as a file (GUIA.md section 8). Android uses the Share menu and the file picker
 * ([AndroidGameFiles]); desktop uses save and open dialogs ([DesktopGameFiles]).
 */
interface GameFiles {
    /** Sends the save [text]: Share menu on Android, a file chosen by the player on desktop. False on an error. */
    fun send(text: String): Boolean

    /**
     * Asks the player for a file. The chosen file arrives in [AppEvents.received] (also the files that other apps
     * give to AMA). If the player cancels, nothing arrives.
     */
    fun open()

    /**
     * Shares the text of a result (GUIA.md section 10, improvement 17): the Share menu on Android, the clipboard on
     * desktop. It never throws: it tells what happened.
     */
    fun shareText(text: String): ShareResult

    /**
     * Sends the error log as the file [LOG_FILE_NAME] (GUIA.md section 10, improvement 25): the Share menu on Android, a
     * file chosen by the player on desktop. It is a file, not text: the log is too long for a message. False on an error.
     */
    fun sendLog(text: String): Boolean
}

/** What [GameFiles.shareText] did. [SHARED]: the Share menu opened. [COPIED]: the text is in the clipboard. */
enum class ShareResult { SHARED, COPIED, FAILED }

/** No sending and no opening, for tests and previews. */
object NoGameFiles : GameFiles {
    override fun send(text: String) = true

    override fun open() = Unit

    override fun shareText(text: String) = ShareResult.SHARED

    override fun sendLog(text: String) = true
}

/** Name of the file that is sent: a game as JSON text, with the extension of the game (GUIA.md section 8). */
const val SEND_FILE_NAME = "ama-partida.ama"

/**
 * MIME type of a game file. Android does not know the extension `.ama`, so the app names the type itself: in the
 * Share intent, in the FileProvider (`GameFileProvider`) and in the filters of the manifest.
 */
const val GAME_MIME = "application/vnd.zor.ama+json"

/** Name of the file of the error log that is sent. */
const val LOG_FILE_NAME = "ama.log"
