package app.zor.ama

import android.net.Uri
import androidx.core.content.FileProvider

/**
 * The FileProvider of "Enviar". It gives the file of a game the type [GAME_MIME]: the base class deduces the type
 * from the extension, does not know `.ama` and would answer `application/octet-stream`. Other files (the log) keep
 * the type of the base class.
 */
class GameFileProvider : FileProvider() {
    override fun getType(uri: Uri): String? =
        if (uri.lastPathSegment?.endsWith(".ama", ignoreCase = true) == true) GAME_MIME else super.getType(uri)
}
