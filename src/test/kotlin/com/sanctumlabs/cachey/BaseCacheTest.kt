package com.sanctumlabs.cachey

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit
import kotlin.test.DefaultAsserter.assertNotNull
import kotlin.test.DefaultAsserter.assertNull
import kotlin.test.DefaultAsserter.assertTrue

@Suppress("UnnecessaryAbstractClass")
internal abstract class BaseCacheTest {
    protected lateinit var cache: GenericCache<Any, Any>

    @BeforeEach
    fun setUp() {
        for (i in 0..99) {
            cache[i] = i
        }
    }

    @AfterEach
    fun tearDown() {
        cache.clear()
    }

    @Test
    fun `Should clear all entries`() {
        assertTrue("Cache size should be greater than 0", cache.size > 0)
        cache.clear()
        assertTrue("cache size should be 0", cache.size == 0)
    }

    @Test
    open fun `Should remove entry`() {
        assertNotNull("value at key 1 should not be null", cache[1])

        cache.remove(1)

        assertNull("value at key 1 should return null", cache[1])
    }

    /** Largest size the cache may report after [concurrent access]; caches with a size bound override this. */
    protected open val maximumSize: Int = Int.MAX_VALUE

    @Test
    fun `should stay consistent under concurrent access`() {
        val executor = Executors.newFixedThreadPool(THREADS)
        try {
            val tasks = List(THREADS) {
                Callable {
                    val random = ThreadLocalRandom.current()
                    repeat(OPERATIONS_PER_THREAD) {
                        val key = random.nextInt(KEY_RANGE)
                        when (random.nextInt(3)) {
                            0 -> cache[key] = key
                            1 -> cache[key]?.let { value -> assertTrue("key $key read $value", value == key) }
                            else -> cache.remove(key)
                        }
                    }
                }
            }
            executor.invokeAll(tasks).forEach { it.get() }
        } finally {
            executor.shutdown()
            executor.awaitTermination(1, TimeUnit.MINUTES)
        }

        assertTrue("size ${cache.size} exceeds $maximumSize", cache.size <= maximumSize)
    }

    private companion object {
        const val THREADS = 8
        const val OPERATIONS_PER_THREAD = 20_000
        const val KEY_RANGE = 200
    }
}
