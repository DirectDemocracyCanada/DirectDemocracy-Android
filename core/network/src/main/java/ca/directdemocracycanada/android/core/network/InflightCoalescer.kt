package ca.directdemocracycanada.android.core.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure Kotlin port of iOS InflightCoalescer.
 * Deduplicates identical concurrent GET requests so tab switches and
 * launch prefetches never double-hit the backend.
 */
@Singleton
class InflightCoalescer @Inject constructor() {
    private val mutex = Mutex()
    private val inflight = mutableMapOf<String, CompletableDeferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> run(key: String, block: suspend () -> T): T {
        val existing: CompletableDeferred<Any?>?
        val created: CompletableDeferred<Any?>?
        mutex.withLock {
            val current = inflight[key]
            if (current != null) {
                existing = current
                created = null
            } else {
                val deferred = CompletableDeferred<Any?>()
                inflight[key] = deferred
                existing = null
                created = deferred
            }
        }

        if (existing != null) {
            return existing.await() as T
        }

        val ours = created!!
        return try {
            val result = block()
            ours.complete(result)
            result
        } catch (t: Throwable) {
            ours.completeExceptionally(t)
            throw t
        } finally {
            mutex.withLock {
                if (inflight[key] === ours) {
                    inflight.remove(key)
                }
            }
        }
    }
}
