package com.sanctumlabs.cachey.fifo

import com.sanctumlabs.cachey.BaseCacheTest
import com.sanctumlabs.cachey.perpetual.PerpetualCache
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class FifoCacheTest : BaseCacheTest() {
    override val maximumSize = 31

    init {
        cache = FifoCache(PerpetualCache(), 31)
    }

    @Test
    fun `should only cache number of items set`() {
        assertEquals(31, cache.size)
    }

    @Test
    fun `should only cache latest items`() {
        for (i in 0..99) {
            if (i < 100 - 31) {
                // only last 31 items should be cached
                assertNull(cache[i])
            } else {
                assertNotNull(cache[i])
            }
        }
    }

    @Test
    override fun `Should remove entry`() {
        assertNotNull(cache[69])
        cache.remove(69)
        assertNull(cache[69])
    }

    @Test
    fun `removed entries should not count towards maximum size`() {
        val fifo = FifoCache<Int, Int>(PerpetualCache(), 2)
        fifo[1] = 1
        fifo[2] = 2
        fifo.remove(2)
        fifo[3] = 3

        assertEquals(2, fifo.size)
        assertEquals(1, fifo[1])
        assertEquals(3, fifo[3])
    }

    @Test
    fun `reading a missing key should not evict an entry`() {
        val fifo = FifoCache<Int, Int>(PerpetualCache(), 2)
        fifo[1] = 1
        fifo[2] = 2
        assertNull(fifo[42])
        fifo[2] = 20

        assertEquals(2, fifo.size)
        assertEquals(1, fifo[1])
        assertEquals(20, fifo[2])
    }

    @Test
    fun `should evict the first inserted entry regardless of reads`() {
        val fifo = FifoCache<Int, Int>(PerpetualCache(), 2)
        fifo[1] = 1
        fifo[2] = 2
        fifo[1]
        fifo[3] = 3

        assertNull(fifo[1])
        assertEquals(2, fifo[2])
        assertEquals(3, fifo[3])
    }
}
