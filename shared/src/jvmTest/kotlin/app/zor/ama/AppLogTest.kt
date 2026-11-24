package app.zor.ama

import app.zor.ama.core.LogLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: the error log. One line per entry, fixed order, no field names for the main data. */
class AppLogTest {
    private val time = "2026-11-24T14:23:05.120+01:00"

    private fun log(level: LogLevel = LogLevel.DEBUG) = MemoryAppLog { time }.also { it.configure(level, 200) }

    private fun deep(depth: Int, message: String = "Maica"): Nothing =
        if (depth == 0) throw IllegalStateException(message) else deep(depth - 1, message)

    @Test
    fun anEntryIsTimeLevelEventAndData() {
        val log = log()
        log.info(LogEvent.MEDAL, "perfect-easy")
        assertEquals(listOf("$time INFO medal perfect-easy"), log.read().lines().filter { it.isNotEmpty() })
    }

    @Test
    fun optionalDataGoAsKeyValueInTheOrderGivenAndNullsAreLeftOut() {
        val log = log()
        log.debug(LogEvent.WON, null, "seed" to 81723L, "level" to "EASY", "hints" to null, "moves" to 52)
        assertEquals("$time DEBUG won seed=81723 level=EASY moves=52\n", log.read())
    }

    @Test
    fun aValueNeverBreaksTheLine() {
        val log = log()
        log.info("medal", "two words\nand a line", "k" to "a b\tc\r\nd")
        val lines = log.read().lines().filter { it.isNotEmpty() }
        assertEquals(1, lines.size)
        assertEquals("$time INFO medal two_words_and_a_line k=a_b_c__d", lines[0])
    }

    @Test
    fun anEmptyMainValueIsADash() {
        val log = log()
        log.info("medal", "")
        assertEquals("$time INFO medal -\n", log.read())
    }

    @Test
    fun theLevelDecidesWhatIsWritten() {
        val error = log(LogLevel.ERROR)
        error.debug("won"); error.info("medal"); error.error("save-game", null)
        assertEquals("$time ERROR save-game\n", error.read())

        val info = log(LogLevel.INFO)
        info.debug("won"); info.info("medal"); info.error("save-game", null)
        assertEquals(listOf("INFO medal", "ERROR save-game"), info.read().lines().filter { it.isNotEmpty() }.map { it.substringAfter("$time ") })

        val debug = log(LogLevel.DEBUG)
        debug.debug("won"); debug.info("medal"); debug.error("save-game", null)
        assertEquals(3, debug.read().lines().count { it.isNotEmpty() })
    }

    @Test
    fun theStartIsWrittenAtAnyLevel() {
        val log = log(LogLevel.ERROR)
        log.always(LogEvent.START, "app" to "2.1.7", "system" to "Android 15")
        assertEquals("$time INFO start app=2.1.7 system=Android_15\n", log.read())
    }

    @Test
    fun anErrorHasTheClassAndTheTraceButNeverTheMessage() {
        val log = log()
        val error = try {
            deep(3, "Maica")
        } catch (e: IllegalStateException) {
            IllegalArgumentException("Angel 12345", e)
        }
        log.error(LogEvent.SAVE_GAME, error)
        val text = log.read()
        assertFalse("Maica" in text || "Angel" in text || "12345" in text, text)
        val lines = text.lines().filter { it.isNotEmpty() }
        assertEquals("$time ERROR save-game java.lang.IllegalArgumentException", lines[0])
        assertTrue(lines.drop(1).all { it.startsWith("\t") }, "the trace lines start with a tab")
        assertTrue("\tCaused by: java.lang.IllegalStateException" in lines)
        assertTrue(lines.any { it.startsWith("\tat app.zor.ama.AppLogTest.deep(") })
    }

    @Test
    fun theTraceHasAtMost30FramesAndFiveCauses() {
        var error: Throwable = IllegalStateException()
        repeat(9) { error = RuntimeException(error) }
        val log = log()
        log.error("save-game", error)
        val lines = log.read().lines().filter { it.isNotEmpty() }
        assertEquals(5, lines.count { it.startsWith("\tCaused by:") })
        assertTrue(lines.size <= 1 + 6 * 31, "30 frames and one 'Caused by' line per exception, at most")

        val deepError = try { deep(100) } catch (e: IllegalStateException) { e }
        assertTrue(deepError.stackTrace.size > 100)
        val other = log()
        other.error("save-game", deepError)
        assertEquals(30, other.read().lines().count { it.startsWith("\tat ") })
    }

    @Test
    fun anErrorWithoutAnExceptionHasNoMainData() {
        val log = log()
        log.error("send-file", null)
        assertEquals("$time ERROR send-file\n", log.read())
    }

    @Test
    fun attemptGivesTheValueOrLogsAndGivesNull() {
        val log = log(LogLevel.ERROR)
        assertEquals(7, log.attempt("open-saved") { 7 })
        assertEquals("", log.read())
        assertNull(log.attempt("open-saved") { error("secret Maica") })
        assertTrue(log.read().startsWith("$time ERROR open-saved java.lang.IllegalStateException"))
        assertFalse("Maica" in log.read())
    }

    @Test
    fun aCancelledJobIsNotAnError() {
        val log = log(LogLevel.ERROR)
        assertNull(log.attempt("new-game") { throw kotlin.coroutines.cancellation.CancellationException("cancelled") })
        assertEquals("", log.read())
    }

    @Test
    fun tailGivesTheLastLinesInOrder() {
        val log = log()
        repeat(5) { log.info("medal", "m$it") }
        assertEquals(listOf("$time INFO medal m3", "$time INFO medal m4"), log.tail(2))
        assertEquals(5, log.tail(100).size)
    }

    @Test
    fun clearEmptiesTheLog() {
        val log = log()
        log.info("medal", "m")
        log.clear()
        assertEquals("", log.read())
        assertEquals(emptyList(), log.tail(10))
    }

    @Test
    fun theRealTimeIsIso8601WithMillisecondsAndZone() {
        val text = isoTime(1_764_000_000_123L)
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.123(Z|[+-]\d{2}:\d{2})""").matches(text), text)
    }
}
