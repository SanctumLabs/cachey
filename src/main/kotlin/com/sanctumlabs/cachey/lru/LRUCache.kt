package com.sanctumlabs.cachey.lru

import com.sanctumlabs.cachey.GenericCache

/**
 * [LRUCache] flushes items that are **Least Recently Used** and keeps at most [maximumSize] items.
 *
 * It is thread-safe: each operation runs under one lock, so the recency bookkeeping and the wrapped [cache] are
 * always updated together. Only access the wrapped cache through this one.
 */
class LRUCache<K, V>(private val cache: GenericCache<K, V>, private val maximumSize: Int = DEFAULT_SIZE) :
    GenericCache<K, V> {

    private val lock = Any()

    private val keyMap = object : LinkedHashMap<K, Boolean>(maximumSize, LOAD_FACTOR, true) {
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

    override fun get(key: K): V? = synchronized(lock) {
        // reading the key moves it to the most recently used end of the access-ordered keyMap
        keyMap[key]
        cache[key]
    }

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
        const val DEFAULT_SIZE = 100
        const val PRESENT = true
    }
}
