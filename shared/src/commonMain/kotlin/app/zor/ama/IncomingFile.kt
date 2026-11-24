package app.zor.ama

/** The result of reading a file that the player gives to the app (GUIA.md section 8, "Abrir un fichero"). */
sealed interface OpenedFile {
    class Text(val text: String) : OpenedFile

    /** The file is rejected or cannot be read. [message] is for the player. */
    class Error(val message: String) : OpenedFile
}

/** A real save weighs a few KB, so a bigger file is not a game (GUIA.md section 8). */
const val MAX_FILE_BYTES = 1_000_000

internal const val FILE_TOO_BIG = "Ese fichero es demasiado grande para ser una partida de AMA"
internal const val FILE_UNREADABLE = "No se pudo leer el fichero"

/**
 * Checks a file before reading it. Null if it can be read; otherwise the message for the player.
 * [name] and [size] are null when the platform does not know them. A name with no extension passes, because chat and
 * email apps sometimes remove it: the check of the save decides then.
 */
fun checkFile(name: String?, size: Long?): String? {
    if (size != null && size > MAX_FILE_BYTES) return FILE_TOO_BIG
    val extension = name?.substringAfterLast('.', "").orEmpty()
    if (extension.isNotEmpty() && !extension.equals("ama", ignoreCase = true)) return NOT_A_GAME
    return null
}

/**
 * True if a file that another app gives to AMA may be read: its address is `content://` and does not belong to AMA
 * itself ([ownAuthority], the FileProvider). Another app could send `file:///data/data/...` or a `content://` address of
 * the AMA provider, and AMA would read its own private files as a received game (security review 8c, finding S1).
 */
fun isReadableSource(scheme: String?, authority: String?, ownAuthority: String): Boolean =
    scheme.equals("content", ignoreCase = true) && !authority.equals(ownAuthority, ignoreCase = true)

/**
 * Reads text with a limit, from a source like `InputStream.read(buffer, offset, length)` (-1 at the end). It stops
 * at [MAX_FILE_BYTES] + 1 bytes, so a huge file never fills the memory, also when its size is unknown.
 */
fun readBounded(read: (buffer: ByteArray, offset: Int, length: Int) -> Int): OpenedFile {
    val buffer = ByteArray(MAX_FILE_BYTES + 1)
    var total = 0
    while (total < buffer.size) {
        val count = read(buffer, total, buffer.size - total)
        if (count < 0) break
        total += count
    }
    if (total > MAX_FILE_BYTES) return OpenedFile.Error(FILE_TOO_BIG)
    return OpenedFile.Text(buffer.decodeToString(0, total))
}
