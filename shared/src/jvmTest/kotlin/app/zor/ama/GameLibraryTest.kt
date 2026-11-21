package app.zor.ama

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 8 (Mis partidas) and section 10, improvement 3: every game is a file of its own. */
class GameLibraryTest {
    /** A library that shows the order: the clock moves 1 second with every call. */
    private fun memory(): GameLibrary {
        var now = 1_000L
        return MemoryGameLibrary { now.also { now += 1_000 } }
    }

    private fun file(): FileGameLibrary {
        // Inside the build folder of the module (Gradle runs the tests there), never in the system temp folder.
        val dir = File("build/test-files/library")
        dir.deleteRecursively()
        return FileGameLibrary(dir)
    }

    private fun contract(library: GameLibrary, newest: (GameLibrary, String) -> Unit = { l, id -> l.save(id, "again") }) {
        assertEquals(emptyList(), library.list())
        assertNull(library.load("p-1-1111"))
        library.save("p-1-1111", "uno")
        library.save("p-2-2222", "dos")
        assertEquals("uno", library.load("p-1-1111"))
        assertEquals("dos", library.load("p-2-2222"))
        // The newest saved is first.
        assertEquals(listOf("p-2-2222", "p-1-1111"), library.list().map { it.id })
        newest(library, "p-1-1111")
        assertEquals(listOf("p-1-1111", "p-2-2222"), library.list().map { it.id })
        assertEquals("again", library.load("p-1-1111"), "saving replaces the text")
        library.delete("p-1-1111")
        assertNull(library.load("p-1-1111"))
        assertEquals(listOf("p-2-2222"), library.list().map { it.id })
        library.delete("p-1-1111") // Deleting what is not there is not an error.
        library.delete("p-2-2222")
        assertEquals(emptyList(), library.list())
    }

    @Test
    fun theMemoryLibrarySavesListsAndDeletes() = contract(memory())

    @Test
    fun theFileLibrarySavesListsAndDeletes() {
        val library = file()
        // File dates can be equal in a fast test: set them by hand, one second apart.
        contract(library) { l, id ->
            l.save(id, "again")
            File("build/test-files/library/$id.json").setLastModified(System.currentTimeMillis() + 60_000)
        }
        File("build/test-files/library").deleteRecursively()
    }

    @Test
    fun theFileLibraryKeepsOneJsonFilePerGameAndWritesAtomically() {
        val library = file()
        library.save("p-5-5555", "{}")
        val dir = File("build/test-files/library")
        assertEquals(listOf("p-5-5555.json"), dir.list()!!.toList(), "no temporary file is left")
        dir.deleteRecursively()
    }

    @Test
    fun deletingAGameAlsoDeletesItsLeftoverTemporaryFile() {
        val library = file()
        val dir = File("build/test-files/library")
        library.save("p-8-8888", "{}")
        // A save that failed between writing the temporary file and moving it leaves this file.
        dir.resolve("p-8-8888.json.tmp").writeText("half")
        dir.resolve("p-9-9999.json.tmp").writeText("other game")
        library.delete("p-8-8888")
        assertEquals(listOf("p-9-9999.json.tmp"), dir.list()!!.toList(), "only the temporary file of another game stays")
        dir.deleteRecursively()
    }

    @Test
    fun theFileLibraryIgnoresOtherFilesAndUnsafeNames() {
        val library = file()
        val dir = File("build/test-files/library").apply { mkdirs() }
        dir.resolve("notas.txt").writeText("x")
        dir.resolve("p-6-6666.json.tmp").writeText("x")
        dir.resolve("sub").mkdirs()
        library.save("p-7-7777", "{}")
        assertEquals(listOf("p-7-7777"), library.list().map { it.id })
        // An id that could leave the folder is never read, written or deleted.
        File("build/test-files/fuera.json").writeText("secreto")
        assertNull(library.load("../fuera"))
        assertFailsWith<IllegalArgumentException> { library.save("../fuera", "no") }
        library.delete("../fuera")
        assertEquals("secreto", File("build/test-files/fuera.json").readText())
        assertEquals(listOf("p-7-7777"), library.list().map { it.id })
        File("build/test-files/fuera.json").delete()
        dir.deleteRecursively()
    }

    @Test
    fun anIdOfAGameHasTheShapeOfTheGuide() {
        val id = newGameId()
        assertTrue(Regex("p-\\d+-\\d{4}").matches(id), id)
        assertTrue(isValidGameId(id))
        assertFalse(isValidGameId("../x"))
        assertFalse(isValidGameId(""))
        assertFalse(isValidGameId("a/b"))
        assertFalse(isValidGameId("a b"))
        assertEquals(50, (1..50).map { newGameId() }.size)
    }
}
