package app.zor.ama

import java.io.File

/**
 * The saved game in a file. It writes a temporary file next to it and then renames it, so a crash while writing
 * never leaves half a save.
 */
class FileGameStore(private val file: File) : GameStore {
    override fun load(): String? = if (file.isFile) file.readText(Charsets.UTF_8) else null

    override fun save(text: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(text, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            // On Windows renameTo does not replace an existing file.
            file.delete()
            check(temp.renameTo(file)) { "Cannot write $file" }
        }
    }
}
