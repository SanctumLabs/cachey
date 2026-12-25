package com.sanctumlabs.cachey.expirable

import com.sanctumlabs.cachey.Cache
import com.sanctumlabs.cachey.GenericCache
import java.util.concurrent.TimeUnit

/**
 * [ExpirableCache] is a [Cache] that clears all of its entries once every [flushInterval] milliseconds.
 * The flush is checked lazily on [set], [get], [remove] and [size]; there is no background thread.
 *
 * It is thread-safe: each operation, including the flush check, runs under one lock. Only access the wrapped
 * [delegate] through this cache.
 */
class ExpirableCache<K, V>(
    private val delegate: GenericCache<K, V>,
    private val flushInterval: Long = TimeUnit.MINUTES.toMillis(1)
) : GenericCache<K, V> {
    private val lock = Any()
    private var lastFlushTime = System.nanoTime()

    override val size: Int
        get() = synchronized(lock) {
            recycle()
            delegate.size
        }

    override fun set(key: K, value: V) {
        synchronized(lock) {
            recycle()
            delegate[key] = value
        }
    }

    override fun remove(key: K): V? = synchronized(lock) {
        recycle()
        delegate.remove(key)
    }

    override fun get(key: K): V? = synchronized(lock) {
        recycle()
        delegate[key]
    }

    override fun clear() {
        synchronized(lock) {
            delegate.clear()
        }
    }

    /** Must be called while holding [lock]. */
    private fun recycle() {
        val shouldRecycle = System.nanoTime() - lastFlushTime >= TimeUnit.MILLISECONDS.toNanos(flushInterval)
        if (shouldRecycle) {
            delegate.clear()
            lastFlushTime = System.nanoTime()
        }
    }
}
