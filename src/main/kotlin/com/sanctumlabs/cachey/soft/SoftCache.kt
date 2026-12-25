package com.sanctumlabs.cachey.soft

import com.sanctumlabs.cachey.GenericCache
import java.lang.ref.ReferenceQueue
import java.lang.ref.SoftReference

/**
 * [SoftCache] caches items with a [SoftReference] wrapper.
 *
 * Values are held through a [SoftReference], so the garbage collector may clear them; [get] then returns `null`.
 * The [cache] it wraps stores those references, which is why it holds `Any` values.
 *
 * It is thread-safe: each operation, including purging collected entries, runs under one lock. Only access the
 * wrapped cache through this one.
 */
class SoftCache<K, V : Any>(private val cache: GenericCache<K, Any>) : GenericCache<K, V> {
    private val lock = Any()
    private val referenceQueue = ReferenceQueue<V>()

    override val size: Int
        get() = synchronized(lock) {
            removeUnreachableItems()
            cache.size
        }

    override fun set(key: K, value: V) {
        synchronized(lock) {
            removeUnreachableItems()
            cache[key] = SoftEntry(key, value, referenceQueue)
        }
    }

    override fun get(key: K): V? = synchronized(lock) {
        val value = entryAt(key)?.get()
        if (value == null) {
            cache.remove(key)
        }
        value
    }

    override fun remove(key: K): V? = synchronized(lock) {
        @Suppress("UNCHECKED_CAST")
        val softEntry = cache.remove(key) as? SoftEntry<K, V>
        removeUnreachableItems()
        softEntry?.get()
    }

    override fun clear() {
        synchronized(lock) {
            cache.clear()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun entryAt(key: K): SoftEntry<K, V>? = cache[key] as? SoftEntry<K, V>

    @Suppress("UNCHECKED_CAST")
    private fun pollCollected(): SoftEntry<K, V>? = referenceQueue.poll() as SoftEntry<K, V>?

    /** Must be called while holding [lock]. */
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
