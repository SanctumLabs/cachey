package com.sanctumlabs.cachey.weak

import com.sanctumlabs.cachey.BaseCacheTest
import com.sanctumlabs.cachey.GenericCache
import com.sanctumlabs.cachey.perpetual.PerpetualCache
import org.junit.jupiter.api.Test
import java.lang.ref.ReferenceQueue
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class WeakCacheTest : BaseCacheTest() {
    init {
        cache = WeakCache(PerpetualCache())
    }

    companion object {
        private const val ONE_MEGABYTE = 1024 * 1024
    }

    @Test
    fun `Should remove unreachable items`() {
        val size = 2048
        for (i in 0 until size) {
            cache[i] = ByteArray(ONE_MEGABYTE)
        }

        @Suppress("ExplicitGarbageCollectionCall")
        System.gc()
        assertTrue {
            cache.size < size
        }
    }

    @Test
    fun `remove should return the removed value`() {
        assertEquals(1, cache.remove(1))
        assertNull(cache.remove(1))
    }

    @Test
    fun `collected reference should not remove a newer entry for the same key`() {
        val referenceCache = WeakCache<String, String>(PerpetualCache())
        val liveValue = "live"
        referenceCache["key"] = liveValue

        // simulate an older entry for the same key whose value was collected after it was replaced
        val queueField = WeakCache::class.java.getDeclaredField("referenceQueue").apply { isAccessible = true }

        @Suppress("UNCHECKED_CAST")
        val queue = queueField.get(referenceCache) as ReferenceQueue<String>
        WeakEntry("key", "stale", queue).enqueue()

        referenceCache["other"] = "other"

        assertEquals(liveValue, referenceCache["key"])
    }

    @Test
    fun `should keep the value type without casts`() {
        val typedCache: GenericCache<String, ByteArray> = WeakCache(PerpetualCache())
        val bytes = ByteArray(1)
        typedCache["bytes"] = bytes

        val cached: ByteArray? = typedCache["bytes"]

        assertSame(bytes, cached)
    }
}
