package app.zor.ama.core

import kotlinx.serialization.Serializable

/**
 * How much the error log writes (GUIA.md section 10, improvement 25). From the most to the least verbose: DEBUG writes
 * everything, INFO leaves out DEBUG, ERROR writes only the failures. The order of the entries is the order of that list.
 */
@Serializable
enum class LogLevel {
    DEBUG,
    INFO,
    ERROR,
    ;

    /** True if a log set to this level writes an entry of [entry] level. */
    fun allows(entry: LogLevel): Boolean = entry.ordinal >= ordinal
}
