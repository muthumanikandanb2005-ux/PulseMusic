package com.manikandan.data.service

import platform.Foundation.NSRecursiveLock

internal actual fun <K, V> createSynchronizedMap(): MutableMap<K, V> = IosSynchronizedMutableMap()

private class IosSynchronizedMutableMap<K, V> : MutableMap<K, V> {
    private val lock = NSRecursiveLock()
    private val delegate = HashMap<K, V>()

    private inline fun <T> withLock(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    override val size: Int
        get() = withLock { delegate.size }

    override fun isEmpty(): Boolean = withLock { delegate.isEmpty() }

    override fun containsKey(key: K): Boolean = withLock { delegate.containsKey(key) }

    override fun containsValue(value: V): Boolean = withLock { delegate.containsValue(value) }

    override fun get(key: K): V? = withLock { delegate[key] }

    override fun put(key: K, value: V): V? = withLock { delegate.put(key, value) }

    override fun remove(key: K): V? = withLock { delegate.remove(key) }

    override fun putAll(from: Map<out K, V>) = withLock { delegate.putAll(from) }

    override fun clear() = withLock { delegate.clear() }

    override val keys: MutableSet<K>
        get() = withLock { delegate.keys.toMutableSet() }

    override val values: MutableCollection<V>
        get() = withLock { delegate.values.toMutableList() }

    override val entries: MutableSet<MutableMap.MutableEntry<K, V>>
        get() = withLock { delegate.entries.toMutableSet() }
}
