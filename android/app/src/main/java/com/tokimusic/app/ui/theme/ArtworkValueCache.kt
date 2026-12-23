package com.tokimusic.app.ui.theme

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Small, process-local LRU for derived artwork values, not for image data. */
internal class ArtworkValueCache<K : Any, V : Any>(private val capacity: Int) {
    init { require(capacity > 0) }

    private class Flight {
        val mutex = Mutex()
        var readers = 0
    }

    private val values = LinkedHashMap<K, V>(capacity, 0.75f, true)
    private val flights = HashMap<K, Flight>()

    fun peek(key: K): V? = synchronized(values) { values[key] }

    /** One successful extraction per artwork even when more than one surface requests it. */
    suspend fun getOrLoad(key: K, load: suspend () -> V?): V? {
        val flight = synchronized(values) {
            values[key]?.let { return it }
            flights.getOrPut(key, ::Flight).also { it.readers++ }
        }
        return try {
            flight.mutex.withLock {
                peek(key) ?: load()?.also { value ->
                    synchronized(values) {
                        values[key] = value
                        if (values.size > capacity) values.remove(values.keys.first())
                    }
                }
            }
        } finally {
            synchronized(values) {
                if (--flight.readers == 0) flights.remove(key)
            }
        }
    }
}
