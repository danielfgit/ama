package app.zor.ama.core

/** A line of fechas.txt (GUIA.md section 10, improvement 35): a day of the year and its greeting. */
data class SurpriseDate(val day: Int, val month: Int, val text: String)

/**
 * The surprise on dates (GUIA.md section 10, improvement 35): the greetings of fechas.txt, the personal file of the
 * author. [forDay] gives the texts of a date.
 */
class SurpriseDates(val dates: List<SurpriseDate>) {
    /** The greetings of [date], in the order of the file. Empty on any other day. */
    fun forDay(date: DayDate): List<String> = dates.filter { it.day == date.day && it.month == date.month }.map { it.text }

    companion object {
        val NONE = SurpriseDates(emptyList())

        private val LINE = Regex("""(\d{1,2})-(\d{1,2})\s+(.+)""")

        /**
         * Reads fechas.txt: one date per line, `dd-mm Texto`. Empty lines and lines that start with `#` do not count. A
         * badly written line (a date that does not exist, no text) is ignored. The 29th of February is valid.
         */
        fun parse(text: String): SurpriseDates = SurpriseDates(text.removePrefix("\uFEFF").lines().mapNotNull(::parseLine))

        private fun parseLine(raw: String): SurpriseDate? {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) return null
            val match = LINE.matchEntire(line) ?: return null
            val day = match.groupValues[1].toInt()
            val month = match.groupValues[2].toInt()
            val greeting = match.groupValues[3].trim()
            // A leap year, so the 29th of February exists.
            val exists = try { DayDate(2028, month, day); true } catch (e: IllegalArgumentException) { false }
            return if (exists && greeting.isNotEmpty()) SurpriseDate(day, month, greeting) else null
        }
    }
}
