package app.zor.ama.core

/**
 * SplitMix64 pseudo-random generator. Own implementation on purpose: the algorithm of kotlin.random.Random(seed)
 * may change between Kotlin versions, and then a seed would give another game (GUIA.md section 5).
 * This one is fixed forever.
 */
class SeededRandom(seed: Long) {
    private var state = seed

    fun nextLong(): Long {
        state += GAMMA
        var z = state
        z = (z xor (z ushr 30)) * MIX1
        z = (z xor (z ushr 27)) * MIX2
        return z xor (z ushr 31)
    }

    /** Uniform value in 0 until [bound]. Rejection sampling, so there is no modulo bias. */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        val limit = Long.MAX_VALUE - Long.MAX_VALUE % bound
        while (true) {
            val value = nextLong() ushr 1
            if (value < limit) return (value % bound).toInt()
        }
    }

    private companion object {
        const val GAMMA = -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
        const val MIX1 = -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
        const val MIX2 = -0x6b2fb644ecceee15L // 0x94D049BB133111EB
    }
}
