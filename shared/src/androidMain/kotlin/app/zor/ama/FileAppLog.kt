package app.zor.ama

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/**
 * The error log in two files, `ama.log` and `ama.1.log` (GUIA.md section 10, improvement 25). When the current file
 * would pass the size chosen in the settings, it becomes `ama.1.log` (the old one is lost) and a new one starts: at most
 * two files, each of at most that size. It adds no permission: [dir] is a folder the app already owns.
 */
class FileAppLog(private val dir: File, now: () -> String = { isoTime(nowMillis()) }) : LineAppLog(now) {
    private val lock = Any()
    private val current get() = File(dir, "ama.log")
    private val old get() = File(dir, "ama.1.log")

    override fun write(text: String, maxKb: Int) {
        synchronized(lock) {
            dir.mkdirs()
            val bytes = text.toByteArray(Charsets.UTF_8)
            val size = current.length()
            if (size > 0 && size + bytes.size > maxKb * 1024L) {
                Files.move(current.toPath(), old.toPath(), REPLACE_EXISTING)
            }
            current.appendBytes(bytes)
        }
    }

    override fun read(): String = synchronized(lock) {
        try {
            listOf(old, current).filter { it.isFile }.joinToString("") { String(Files.readAllBytes(it.toPath()), Charsets.UTF_8) }
        } catch (e: Exception) {
            ""
        }
    }

    override fun clear() {
        synchronized(lock) {
            old.delete()
            current.delete()
        }
    }
}
