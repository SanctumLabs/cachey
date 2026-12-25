package com.sanctumlabs.cachey.soft

import java.lang.ref.ReferenceQueue
import java.lang.ref.SoftReference

internal class SoftEntry<K, V : Any>(val key: K, value: V, referenceQueue: ReferenceQueue<V>) :
    SoftReference<V>(value, referenceQueue)
