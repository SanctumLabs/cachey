package com.sanctumlabs.cachey.weak

import com.sanctumlabs.cachey.Cache
import java.lang.ref.ReferenceQueue

/**
 * A [WeakCache] caches items with a [WeakReference] wrapper
 */
class WeakCache(private val cache: Cache) : Cache by cache {
    private val referenceQueue = ReferenceQueue<Any>()

    override val size: Int
        get() {
            removeUnreachableItems()
            return cache.size
        }

    override fun set(key: Any, value: Any) {
        removeUnreachableItems()
        val weakEntry = WeakEntry(key, value, referenceQueue)
        cache[key] = weakEntry
    }

    override fun get(key: Any): Any? {
        val weakEntry = cache[key] as? WeakEntry
        weakEntry?.get()?.let { return it }
        cache.remove(key)
        return null
    }

    override fun remove(key: Any): Any? {
        val weakEntry = cache.remove(key) as? WeakEntry
        removeUnreachableItems()
        return weakEntry?.get()
    }

    private fun removeUnreachableItems() {
        var weakEntry = referenceQueue.poll() as WeakEntry?

        while (weakEntry != null) {
            val key = weakEntry.key
            if (cache[key] === weakEntry) {
                cache.remove(key)
            }
            weakEntry = referenceQueue.poll() as WeakEntry?
        }
    }
}
