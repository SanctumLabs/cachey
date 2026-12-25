package com.sanctumlabs.cachey.soft

import com.sanctumlabs.cachey.GenericCache
import java.lang.ref.ReferenceQueue
import java.lang.ref.SoftReference

/**
 * [SoftCache] caches items with a [SoftReference] wrapper.
 *
 * Values are held through a [SoftReference], so the garbage collector may clear them; [get] then returns `null`.
 * The [cache] it wraps stores those references, which is why it holds `Any` values.
 */
class SoftCache<K, V : Any>(private val cache: GenericCache<K, Any>) : GenericCache<K, V> {
    private val referenceQueue = ReferenceQueue<V>()

    override val size: Int
        get() {
            removeUnreachableItems()
            return cache.size
        }

    override fun set(key: K, value: V) {
        removeUnreachableItems()
        cache[key] = SoftEntry(key, value, referenceQueue)
    }

    override fun get(key: K): V? {
        val softEntry = entryAt(key)
        softEntry?.get()?.let { return it }
        cache.remove(key)
        return null
    }

    override fun remove(key: K): V? {
        @Suppress("UNCHECKED_CAST")
        val softEntry = cache.remove(key) as? SoftEntry<K, V>
        removeUnreachableItems()
        return softEntry?.get()
    }

    override fun clear() {
        cache.clear()
    }

    @Suppress("UNCHECKED_CAST")
    private fun entryAt(key: K): SoftEntry<K, V>? = cache[key] as? SoftEntry<K, V>

    @Suppress("UNCHECKED_CAST")
    private fun pollCollected(): SoftEntry<K, V>? = referenceQueue.poll() as SoftEntry<K, V>?

    private fun removeUnreachableItems() {
        var softEntry = pollCollected()

        while (softEntry != null) {
            val key = softEntry.key
            if (cache[key] === softEntry) {
                cache.remove(key)
            }
            softEntry = pollCollected()
        }
    }
}
