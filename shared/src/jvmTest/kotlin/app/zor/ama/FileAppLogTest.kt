package app.zor.ama

import app.zor.ama.core.LogLevel
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: the log files `ama.log` and `ama.1.log`, at most two. */
class FileAppLogTest {
    private fun dir(): File {
        // Inside the build folder of the module (Gradle runs the tests there), never in the system temp folder.
        val dir = File("build/test-files/log")
        dir.deleteRecursively()
        return dir
    }

    private fun log(dir: File, maxKb: Int = 100) = FileAppLog(dir) { "2026-11-24T14:23:05.120+01:00" }.also { it.configure(LogLevel.DEBUG, maxKb) }

    private fun writeKb(log: AppLog, kb: Int) = repeat(kb) { log.info("medal", "x".repeat(1000)) }

    @Test
    fun itWritesAndReadsInOrder() {
        val dir = dir()
        val log = log(dir)
        log.info("medal", "first")
        log.info("medal", "second")
        assertEquals(listOf("first", "second"), log.read().lines().filter { it.isNotEmpty() }.map { it.substringAfterLast(' ') })
        assertEquals(listOf("ama.log"), dir.list()!!.toList())
        dir.deleteRecursively()
    }

    @Test
    fun aLogThatDoesNotExistYetReadsEmpty() {
        val dir = dir()
        assertEquals("", log(dir).read())
        assertEquals(emptyList(), log(dir).tail(10))
    }

    @Test
    fun whenTheFileIsFullItMovesToTheOldOneAndNeverMakesAThird() {
        for (maxKb in listOf(100, 200, 500, 1000)) {
            val dir = dir()
            val log = log(dir, maxKb)
            writeKb(log, maxKb * 5)
            assertEquals(setOf("ama.log", "ama.1.log"), dir.list()!!.toSet(), "size $maxKb")
            for (file in dir.listFiles()!!) assertTrue(file.length() <= maxKb * 1024L, "${file.name} has ${file.length()} bytes, size $maxKb")
            dir.deleteRecursively()
        }
    }

    @Test
    fun theOldFileComesBeforeTheCurrentOneAndTheNewestEntryIsLast() {
        val dir = dir()
        val log = log(dir, 100)
        repeat(300) { log.info("medal", "n$it", "pad" to "x".repeat(900)) }
        val names = log.read().lines().filter { it.isNotEmpty() }.map { it.substringAfter("medal ").substringBefore(' ') }
        assertEquals("n299", names.last())
        assertEquals(names.map { it.drop(1).toInt() }.sorted(), names.map { it.drop(1).toInt() }, "in order")
        assertTrue(names.size < 300, "the oldest entries are gone")
        dir.deleteRecursively()
    }

    @Test
    fun aSmallerSizeAppliesToTheNextWrite() {
        val dir = dir()
        val log = log(dir, 1000)
        writeKb(log, 150)
        assertFalse(File(dir, "ama.1.log").exists())
        log.configure(LogLevel.DEBUG, 100)
        log.info("medal", "after")
        assertTrue(File(dir, "ama.1.log").exists())
        assertTrue(File(dir, "ama.log").length() < 1024)
        dir.deleteRecursively()
    }

    @Test
    fun clearDeletesBothFiles() {
        val dir = dir()
        val log = log(dir, 100)
        writeKb(log, 300)
        log.clear()
        assertEquals("", log.read())
        assertEquals(emptyList(), dir.list()!!.toList())
        log.info("medal", "again")
        assertEquals(1, log.tail(10).size)
        dir.deleteRecursively()
    }

    @Test
    fun aFolderThatCannotBeWrittenNeverThrows() {
        val dir = dir()
        dir.parentFile.mkdirs()
        // A file where the folder should be: mkdirs and the append fail.
        dir.writeText("not a folder")
        val log = log(dir)
        log.info("medal", "lost")
        log.error("save-game", IllegalStateException())
        assertEquals("", log.read())
        log.clear()
        dir.delete()
    }

    @Test
    fun threadsNeverMixTheLines() {
        val dir = dir()
        val log = log(dir, 1000)
        val start = CountDownLatch(1)
        val threads = List(4) { t -> thread { start.await(); repeat(200) { log.info("medal", "t$t", "n" to it) } } }
        start.countDown()
        threads.forEach { it.join() }
        val lines = log.read().lines().filter { it.isNotEmpty() }
        assertEquals(800, lines.size)
        assertTrue(lines.all { Regex("""2026-11-24T14:23:05\.120\+01:00 INFO medal t[0-3] n=\d+""").matches(it) })
        dir.deleteRecursively()
    }
}
