package app.zor.ama.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SeededRandomTest {
    @Test
    fun `GUIA 5 SplitMix64 gives the reference values for seed 0`() {
        // Reference values of SplitMix64 with state 0. They must never change: saved games depend on them.
        val random = SeededRandom(0)
        assertEquals(0xE220A8397B1DCDAFuL, random.nextLong().toULong())
        assertEquals(0x6E789E6AA1B965F4uL, random.nextLong().toULong())
        assertEquals(0x06C45D188009454FuL, random.nextLong().toULong())
    }

    @Test
    fun `GUIA 5 same seed gives the same sequence`() {
        val a = SeededRandom(42)
        val b = SeededRandom(42)
        repeat(100) { assertEquals(a.nextInt(7), b.nextInt(7)) }
    }

    @Test
    fun `nextInt stays in range and reaches every value`() {
        val random = SeededRandom(7)
        val seen = (1..500).map { random.nextInt(5) }.toSet()
        assertEquals(setOf(0, 1, 2, 3, 4), seen)
        assertFailsWith<IllegalArgumentException> { random.nextInt(0) }
        assertTrue((1..100).all { random.nextInt(1) == 0 })
    }
}
