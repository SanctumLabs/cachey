package com.sanctumlabs.cachey.weak

import com.sanctumlabs.cachey.GenericCache
import java.lang.ref.ReferenceQueue
import java.lang.ref.WeakReference

/**
 * A [WeakCache] caches items with a [WeakReference] wrapper.
 *
 * Values are held through a [WeakReference], so the garbage collector may clear them; [get] then returns `null`.
 * The [cache] it wraps stores those references, which is why it holds `Any` values.
 */
class WeakCache<K, V : Any>(private val cache: GenericCache<K, Any>) : GenericCache<K, V> {
    private val referenceQueue = ReferenceQueue<V>()

    override val size: Int
        get() {
            removeUnreachableItems()
            return cache.size
        }

    override fun set(key: K, value: V) {
        removeUnreachableItems()
        cache[key] = WeakEntry(key, value, referenceQueue)
    }

    override fun get(key: K): V? {
        val weakEntry = entryAt(key)
        weakEntry?.get()?.let { return it }
        cache.remove(key)
        return null
    }

    override fun remove(key: K): V? {
        @Suppress("UNCHECKED_CAST")
        val weakEntry = cache.remove(key) as? WeakEntry<K, V>
        removeUnreachableItems()
        return weakEntry?.get()
    }

    override fun clear() {
        cache.clear()
    }

    @Suppress("UNCHECKED_CAST")
    private fun entryAt(key: K): WeakEntry<K, V>? = cache[key] as? WeakEntry<K, V>

    @Suppress("UNCHECKED_CAST")
    private fun pollCollected(): WeakEntry<K, V>? = referenceQueue.poll() as WeakEntry<K, V>?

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
