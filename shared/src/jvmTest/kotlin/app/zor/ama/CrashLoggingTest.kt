package app.zor.ama

import app.zor.ama.core.LogLevel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** GUIA.md section 10, improvement 25: an exception that nothing handles goes to the log, and the app closes as before. */
class CrashLoggingTest {
    private var saved: Thread.UncaughtExceptionHandler? = null

    @BeforeTest
    fun save() {
        saved = Thread.getDefaultUncaughtExceptionHandler()
    }

    @AfterTest
    fun restore() {
        Thread.setDefaultUncaughtExceptionHandler(saved)
    }

    @Test
    fun theCrashIsLoggedAndThePreviousHandlerStillRuns() {
        val log = MemoryAppLog { "t" }.also { it.configure(LogLevel.ERROR, 200) }
        var previousGot: Throwable? = null
        Thread.setDefaultUncaughtExceptionHandler { _, e -> previousGot = e }
        installCrashLogging(log)
        val error = IllegalStateException("secret Maica")
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), error)
        assertSame(error, previousGot)
        assertTrue(log.read().startsWith("t ERROR crash java.lang.IllegalStateException"))
        assertFalse("Maica" in log.read())
    }

    @Test
    fun installingAgainReplacesTheLogAndNeverStacksHandlers() {
        val first = MemoryAppLog { "t" }.also { it.configure(LogLevel.ERROR, 200) }
        val second = MemoryAppLog { "t" }.also { it.configure(LogLevel.ERROR, 200) }
        var previousCalls = 0
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> previousCalls++ }
        installCrashLogging(first)
        installCrashLogging(second) // The phone turns: a new activity builds a new log.
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), IllegalStateException())
        assertEquals("", first.read())
        assertEquals(1, second.read().lines().count { it.startsWith("t ERROR crash") })
        assertEquals(1, previousCalls)
    }

    @Test
    fun aLogThatFailsNeverHidesTheCrash() {
        val broken = object : AppLog by NoAppLog {
            override fun error(event: String, error: Throwable?) = throw IllegalStateException("the log fails")
        }
        var previousCalls = 0
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> previousCalls++ }
        installCrashLogging(broken)
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), IllegalStateException())
        assertEquals(1, previousCalls)
    }
}
