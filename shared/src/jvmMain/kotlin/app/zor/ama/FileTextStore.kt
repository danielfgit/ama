package app.zor.ama

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/**
 * A text in a file. It writes a temporary file next to it and then moves it over the old save in one step,
 * so a crash while writing never leaves half a save, and never leaves no save.
 */
class FileTextStore(private val file: File) : TextStore {
    // NIO opens the file with delete sharing on Windows, so a save that moves a new file over it never fails because
    // another thread is reading it. `File.readText` does not share.
    override fun load(): String? = if (file.isFile) String(Files.readAllBytes(file.toPath()), Charsets.UTF_8) else null

    override fun delete() {
        file.delete()
    }

    override fun save(text: String) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(text, Charsets.UTF_8)
        try {
            Files.move(temp.toPath(), file.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
        } catch (e: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), REPLACE_EXISTING)
        }
    }
}
