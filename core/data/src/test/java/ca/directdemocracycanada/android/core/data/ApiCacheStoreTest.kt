package ca.directdemocracycanada.android.core.data

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class ApiCacheStoreTest {

    private class FakeDao : CacheDao {
        val rows = mutableMapOf<String, CacheEntryEntity>()
        override suspend fun get(key: String) = rows[key]
        override suspend fun upsert(entry: CacheEntryEntity) { rows[entry.cacheKey] = entry }
        override suspend fun delete(key: String) { rows.remove(key) }
        override suspend fun deleteByPrefix(prefix: String) { rows.keys.removeAll { it.startsWith(prefix) } }
        override suspend fun clearAll() = rows.clear()
    }

    private val dao = FakeDao()
    private val store = ApiCacheStore(dao, Json)
    private val minute = 60_000L
    private var calls = 0
    private suspend fun fetch(v: String): String { calls++; return v }

    @Test
    fun `fresh copy is served without a network call`() = runTest {
        store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 0) { fetch("a") }
        val v = store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 5 * minute) { fetch("b") }
        assertEquals("a", v)
        assertEquals(1, calls)
    }

    @Test
    fun `expired copy is refetched and replaced`() = runTest {
        store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 0) { fetch("a") }
        val v = store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 11 * minute) { fetch("b") }
        assertEquals("b", v)
        assertEquals(2, calls)
    }

    @Test
    fun `force refresh skips a fresh copy`() = runTest {
        store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 0) { fetch("a") }
        val v = store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, forceRefresh = true, nowMillis = 1) { fetch("b") }
        assertEquals("b", v)
    }

    @Test
    fun `offline falls back to the old copy`() = runTest {
        store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 0) { fetch("a") }
        val v = store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute, nowMillis = 60 * minute) {
            throw IOException("offline")
        }
        assertEquals("a", v)
    }

    @Test
    fun `offline with nothing saved still fails`() = runTest {
        try {
            store.cachedOrFetch("k", String.serializer(), ttlMillis = 10 * minute) { throw IOException("offline") }
            fail("expected IOException")
        } catch (_: IOException) {
        }
    }
}
