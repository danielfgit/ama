package app.zor.ama

import java.io.File

/**
 * The saved games as files: one `<id>.json` in [dir] per game (GUIA.md section 8, Mis partidas). Each file is written
 * through [FileTextStore], a temporary file first and then moved over the old one, so a crash while saving never
 * leaves half a game. An id that is not valid ([isValidGameId]) never reaches the file system.
 *
 * The order of [list] uses the modification time of the file: the save format has no save time. If two games have the
 * same time (for example after a backup restore), the id decides: `p-<milliseconds>-<4 digits>` sorts by creation.
 */
class FileGameLibrary(private val dir: File) : GameLibrary {
    private fun fileOf(id: String): File? = if (isValidGameId(id)) File(dir, "$id.json") else null

    override fun list(): List<LibraryEntry> = (dir.listFiles() ?: emptyArray())
        .filter { it.isFile && it.name.endsWith(".json") && isValidGameId(it.name.removeSuffix(".json")) }
        .map { LibraryEntry(it.name.removeSuffix(".json"), it.lastModified()) }
        .sortedWith(compareByDescending<LibraryEntry> { it.modifiedMillis }.thenByDescending { it.id })

    override fun load(id: String): String? = fileOf(id)?.let { FileTextStore(it).load() }

    override fun save(id: String, text: String) {
        val file = requireNotNull(fileOf(id)) { "Invalid game id: $id" }
        FileTextStore(file).save(text)
    }

    override fun delete(id: String) {
        val file = fileOf(id) ?: return
        file.delete()
        // A save that failed after writing its temporary file leaves it behind: [list] does not show it.
        File(file.parentFile, file.name + ".tmp").delete()
    }
}
