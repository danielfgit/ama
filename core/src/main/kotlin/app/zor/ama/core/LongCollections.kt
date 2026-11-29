package app.zor.ama.core

// Compact collections of board codes for the search (docs/ESTUDIO-RIESGOS-3.0.md section 4.1). A 4x4 search visits
// hundreds of thousands of boards: a HashSet of Board objects does not fit in the memory of a phone.

/** A growable list of Longs. */
internal class LongList {
    private var data = LongArray(16)
    var size = 0
        private set

    fun add(value: Long) {
        if (size == data.size) data = data.copyOf(size * 2)
        data[size++] = value
    }

    operator fun get(index: Int): Long = data[index]
}

/** A growable list of Ints. */
internal class IntList {
    private var data = IntArray(16)
    var size = 0
        private set

    fun add(value: Int) {
        if (size == data.size) data = data.copyOf(size * 2)
        data[size++] = value
    }

    operator fun get(index: Int): Int = data[index]
}

/**
 * A set of Longs with open addressing. A slot with 0 is free, so every key is stored with its top bit set: a board
 * code uses at most 48 bits.
 */
internal class LongSet(capacity: Int = 64) {
    // A power of two: the slot is found with a mask.
    private var table = LongArray(capacity)
    var size = 0
        private set

    operator fun contains(value: Long): Boolean = table[slot(table, value or USED)] != 0L

    /** Adds [value]; false if it was already there. */
    fun add(value: Long): Boolean {
        val key = value or USED
        val i = slot(table, key)
        if (table[i] == key) return false
        table[i] = key
        // Grow at 70 % full.
        if (++size * 10 > table.size * 7) {
            val bigger = LongArray(table.size * 2)
            for (k in table) if (k != 0L) bigger[slot(bigger, k)] = k
            table = bigger
        }
        return true
    }

    /** The slot of [key], or the free slot where it goes. */
    private fun slot(t: LongArray, key: Long): Int {
        var i = ((key * MIX) ushr 32).toInt() and (t.size - 1)
        while (t[i] != 0L && t[i] != key) i = (i + 1) and (t.size - 1)
        return i
    }

    private companion object {
        const val USED = Long.MIN_VALUE
        // 2^64 divided by the golden ratio (Fibonacci hashing).
        const val MIX = -0x61c8864680b583ebL
    }
}
