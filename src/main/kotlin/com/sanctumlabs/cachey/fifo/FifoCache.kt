package com.sanctumlabs.cachey.fifo

import com.sanctumlabs.cachey.GenericCache

/**
 * [FifoCache] caches at most [maximumSize] items that are recently [set].
 *
 * It is thread-safe: each operation runs under one lock, so the insertion-order bookkeeping and the wrapped [cache]
 * are always updated together. Only access the wrapped cache through this one.
 */
class FifoCache<K, V>(private val cache: GenericCache<K, V>, private val maximumSize: Int = DEFAULT_SIZE) :
    GenericCache<K, V> {

    private val lock = Any()

    private val keyMap = object : LinkedHashMap<K, Boolean>(maximumSize, LOAD_FACTOR) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Boolean>): Boolean {
            val hasTooManyCachedItems = size > maximumSize
            if (hasTooManyCachedItems) {
                oldestKeyToRemove = eldest.key
            }
            return hasTooManyCachedItems
        }
    }

    private var oldestKeyToRemove: K? = null

    override val size: Int
        get() = synchronized(lock) { cache.size }

    override fun set(key: K, value: V) {
        synchronized(lock) {
            cache[key] = value
            cycleKeyMap(key)
        }
    }

    override fun get(key: K): V? = synchronized(lock) { cache[key] }

    override fun remove(key: K): V? = synchronized(lock) {
        keyMap.remove(key)
        cache.remove(key)
    }

    override fun clear() {
        synchronized(lock) {
            keyMap.clear()
            cache.clear()
        }
    }

    /** Must be called while holding [lock]. */
    private fun cycleKeyMap(key: K) {
        keyMap[key] = PRESENT
        oldestKeyToRemove?.let { cache.remove(it) }
        oldestKeyToRemove = null
    }

    companion object {
        private const val DEFAULT_SIZE = 100
        private const val PRESENT = true
    }
}
