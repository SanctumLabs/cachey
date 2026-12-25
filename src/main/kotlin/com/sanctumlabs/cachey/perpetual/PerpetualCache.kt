package com.sanctumlabs.cachey.perpetual

import com.sanctumlabs.cachey.GenericCache
import java.util.concurrent.ConcurrentHashMap

/**
 * [PerpetualCache] keeps every entry until it is removed or cleared. It is backed by a [ConcurrentHashMap], so it is
 * safe to share between threads; like that map, it does not accept `null` keys or values.
 */
class PerpetualCache<K : Any, V : Any> : GenericCache<K, V> {
    private val cache = ConcurrentHashMap<K, V>()

    override val size: Int
        get() = cache.size

    override fun clear() {
        cache.clear()
    }

    override fun remove(key: K): V? = cache.remove(key)

    override fun get(key: K): V? = cache[key]

    override fun set(key: K, value: V) {
        cache[key] = value
    }
}
