package app.zor.ama

import app.zor.ama.core.LogLevel
import kotlin.coroutines.cancellation.CancellationException

/**
 * The error log, to give support from a distance (GUIA.md section 10, improvement 25). The author reads it when
 * something fails on the phone of the parents. Each platform keeps it in a file ([FileAppLog]).
 *
 * **Privacy rule.** Never pass the name of the player (or of who challenges), the text of a game, a move, a file name,
 * a path or the message of an exception. Pass codes: ids, names of enums and numbers. The seed is allowed: it is not
 * personal and it lets the author play the same game. Of an exception the log keeps only the class and the trace.
 *
 * Every method never throws: a log that fails must not break the app.
 */
interface AppLog {
    /** Sets what is written ([level]) and the most KB of each of the two files ([maxKb]). A smaller size applies from the next entry. */
    fun configure(level: LogLevel, maxKb: Int)

    /** A line that is written at any level, as INFO: the start of the app. */
    fun always(event: String, vararg fields: Pair<String, Any?>)

    /** An entry of DEBUG level: a game that is won or lost. [main] is the main datum, with no key. */
    fun debug(event: String, main: String? = null, vararg fields: Pair<String, Any?>)

    /** An entry of INFO level: an event such as a medal, or a challenge sent or received. */
    fun info(event: String, main: String? = null, vararg fields: Pair<String, Any?>)

    /** A failure, written at every level. [error] gives the class and the trace (never the message). */
    fun error(event: String, error: Throwable? = null)

    /** The whole log, the old file before the current one. Empty if there is none. */
    fun read(): String

    /** The last [lines] lines of the log, oldest first. */
    fun tail(lines: Int): List<String>

    /** Deletes the log. */
    fun clear()
}

/** The codes of the events of the log (GUIA.md section 10, improvement 25). */
object LogEvent {
    const val START = "start"
    const val CRASH = "crash"

    // ERROR: something failed.
    const val SAVE_GAME = "save-game"
    const val SAVE_STATS = "save-stats"
    const val SAVE_SETTINGS = "save-settings"
    const val READ_SETTINGS = "read-settings"
    const val READ_STATS = "read-stats"
    const val OPEN_SAVED = "open-saved"
    const val LIST_LIBRARY = "list-library"
    const val RECEIVE_FILE = "receive-file"
    const val READ_FILE = "read-file"
    const val SEND_FILE = "send-file"
    const val SEND_LOG = "send-log"
    const val NEW_GAME = "new-game"
    const val MIGRATE = "migrate"
    const val READ_PERSONAL = "read-personal"

    // INFO: something happened.
    const val MEDAL = "medal"
    const val CHALLENGE_SENT = "challenge-sent"
    const val CHALLENGE_RECEIVED = "challenge-received"

    // DEBUG: a game ended.
    const val WON = "won"
    const val LOST = "lost"
}

/** A log that writes nothing, for tests and previews. */
object NoAppLog : AppLog {
    override fun configure(level: LogLevel, maxKb: Int) = Unit

    override fun always(event: String, vararg fields: Pair<String, Any?>) = Unit

    override fun debug(event: String, main: String?, vararg fields: Pair<String, Any?>) = Unit

    override fun info(event: String, main: String?, vararg fields: Pair<String, Any?>) = Unit

    override fun error(event: String, error: Throwable?) = Unit

    override fun read(): String = ""

    override fun tail(lines: Int): List<String> = emptyList()

    override fun clear() = Unit
}

/**
 * What the two logs share: the level filter and the format of a line. A subclass keeps the text: [write], [read] and
 * [clear]. [now] gives the time of an entry as ISO 8601 (tests give a fixed one).
 */
abstract class LineAppLog(private val now: () -> String = { isoTime(nowMillis()) }) : AppLog {
    private var level = LogLevel.ERROR
    private var maxKb = DEFAULT_MAX_KB

    /** Adds [text] (one entry, its lines end with a line break) to the log. It never throws. [maxKb]: the size of each file. */
    protected abstract fun write(text: String, maxKb: Int)

    override fun configure(level: LogLevel, maxKb: Int) {
        this.level = level
        this.maxKb = maxKb
    }

    override fun always(event: String, vararg fields: Pair<String, Any?>) = put(LogLevel.INFO, event, null, fields.asList(), emptyList())

    override fun debug(event: String, main: String?, vararg fields: Pair<String, Any?>) {
        if (level.allows(LogLevel.DEBUG)) put(LogLevel.DEBUG, event, main, fields.asList(), emptyList())
    }

    override fun info(event: String, main: String?, vararg fields: Pair<String, Any?>) {
        if (level.allows(LogLevel.INFO)) put(LogLevel.INFO, event, main, fields.asList(), emptyList())
    }

    override fun error(event: String, error: Throwable?) =
        put(LogLevel.ERROR, event, error?.let { errorClassName(it) }, emptyList(), error?.let(::errorTrace).orEmpty())

    override fun tail(lines: Int): List<String> = read().lineSequence().filter { it.isNotEmpty() }.toList().takeLast(lines)

    private fun put(entryLevel: LogLevel, event: String, main: String?, fields: List<Pair<String, Any?>>, trace: List<String>) {
        try {
            write(logEntry(now(), entryLevel, event, main, fields, trace), maxKb)
        } catch (e: Exception) {
            // A log that fails must never break the app.
        }
    }

    private companion object {
        const val DEFAULT_MAX_KB = 200
    }
}

/** A log in memory, for tests and previews. */
class MemoryAppLog(now: () -> String = { isoTime(nowMillis()) }) : LineAppLog(now) {
    private val text = StringBuilder()

    override fun write(text: String, maxKb: Int) {
        this.text.append(text)
    }

    override fun read(): String = text.toString()

    override fun clear() {
        text.clear()
    }
}

/**
 * One entry of the log: the head line `time LEVEL event main key=value ...` and, for an error, the lines of the trace.
 * Every line ends with a line break. A [fields] value that is null is left out.
 */
internal fun logEntry(
    time: String,
    level: LogLevel,
    event: String,
    main: String?,
    fields: List<Pair<String, Any?>>,
    trace: List<String> = emptyList(),
): String = buildString {
    append(time).append(' ').append(level.name).append(' ').append(logValue(event))
    if (main != null) append(' ').append(logValue(main))
    for ((key, value) in fields) if (value != null) append(' ').append(logValue(key)).append('=').append(logValue(value))
    append('\n')
    for (line in trace) append(line).append('\n')
}

/** [value] as text for a line: a space, a tab or a line break becomes `_`, so a value never breaks the line. An empty value is `-`. */
internal fun logValue(value: Any): String =
    value.toString().map { if (it.isWhitespace() || it.isISOControl()) '_' else it }.joinToString("").ifEmpty { "-" }

internal const val TRACE_MAX_FRAMES = 30
internal const val TRACE_MAX_CAUSES = 5

/**
 * The trace of [error] as lines that start with a tab: the frames of the error, and `Caused by: <class>` with the frames
 * of each cause. At most [TRACE_MAX_FRAMES] frames per exception and [TRACE_MAX_CAUSES] causes. Never the message.
 */
internal fun errorTrace(error: Throwable): List<String> {
    val lines = mutableListOf<String>()
    var current: Throwable? = error
    var depth = 0
    while (current != null && depth <= TRACE_MAX_CAUSES) {
        if (depth > 0) lines += "\tCaused by: ${logValue(errorClassName(current))}"
        stackFrames(current).take(TRACE_MAX_FRAMES).forEach { lines += "\tat ${logValue(it)}" }
        current = current.cause?.takeIf { it !== current }
        depth++
    }
    return lines
}

/**
 * Runs [block]. If it fails, writes [event] with the error to the log and gives null. A cancelled job is not a failure:
 * it gives null and writes nothing. It catches what `runCatching` caught before, so the app behaves as it did.
 */
inline fun <T> AppLog.attempt(event: String, block: () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    null
} catch (e: Throwable) {
    error(event, e)
    null
}
