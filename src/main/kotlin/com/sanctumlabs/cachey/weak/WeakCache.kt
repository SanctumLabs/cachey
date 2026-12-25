package com.sanctumlabs.cachey.weak

import com.sanctumlabs.cachey.GenericCache
import java.lang.ref.ReferenceQueue
import java.lang.ref.WeakReference

/**
 * A [WeakCache] caches items with a [WeakReference] wrapper.
 *
 * Values are held through a [WeakReference], so the garbage collector may clear them; [get] then returns `null`.
 * The [cache] it wraps stores those references, which is why it holds `Any` values.
 *
 * It is thread-safe: each operation, including purging collected entries, runs under one lock. Only access the
 * wrapped cache through this one.
 */
class WeakCache<K, V : Any>(private val cache: GenericCache<K, Any>) : GenericCache<K, V> {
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
            cache[key] = WeakEntry(key, value, referenceQueue)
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
        val weakEntry = cache.remove(key) as? WeakEntry<K, V>
        removeUnreachableItems()
        weakEntry?.get()
    }

    override fun clear() {
        synchronized(lock) {
            cache.clear()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun entryAt(key: K): WeakEntry<K, V>? = cache[key] as? WeakEntry<K, V>

    @Suppress("UNCHECKED_CAST")
    private fun pollCollected(): WeakEntry<K, V>? = referenceQueue.poll() as WeakEntry<K, V>?

    /** Must be called while holding [lock]. */
    private fun removeUnreachableItems() {
        var weakEntry = pollCollected()

        while (weakEntry != null) {
            val key = weakEntry.key
            if (cache[key] === weakEntry) {
                cache.remove(key)
            }
            weakEntry = pollCollected()
        }
    }
}
