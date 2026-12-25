package com.sanctumlabs.cachey.weak

import java.lang.ref.ReferenceQueue
import java.lang.ref.WeakReference

internal class WeakEntry<K, V : Any>(val key: K, value: V, referenceQueue: ReferenceQueue<V>) :
    WeakReference<V>(value, referenceQueue)
