package app.zor.ama.core

/** Minimum-move range of each challenge (GUIA.md section 5). The number of challenges is the number of ranges. */
data class GeneratorConfig(val ranges: List<IntRange>) {
    init {
        require(ranges.isNotEmpty()) { "At least one challenge is needed" }
        require(ranges.all { it.first >= 1 && !it.isEmpty() }) { "Every range must start at 1 or more: $ranges" }
        // The minimum never goes down, so a range must not end below the previous one.
        require(ranges.zipWithNext().all { (a, b) -> b.last >= a.last }) { "Range maxima must not go down: $ranges" }
    }

    companion object {
        val DEFAULT = GeneratorConfig(listOf(2..3, 2..4, 3..5, 4..6, 4..7, 5..8, 6..9))
    }
}
