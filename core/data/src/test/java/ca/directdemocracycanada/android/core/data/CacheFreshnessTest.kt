package ca.directdemocracycanada.android.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheFreshnessTest {

    @Test
    fun `missing when expiresAt is null`() {
        val result = CacheFreshness.classify(expiresAtMillis = null, nowMillis = 10_000L, maxStaleMillis = 5_000L)
        assertEquals(CacheFreshness.MISSING, result)
        assertFalse(result.canServe)
    }

    @Test
    fun `fresh when expiresAt is at or after now`() {
        val result = CacheFreshness.classify(expiresAtMillis = 10_000L, nowMillis = 10_000L, maxStaleMillis = 5_000L)
        assertEquals(CacheFreshness.FRESH, result)
        assertTrue(result.canServe)
    }

    @Test
    fun `stale when expired within maxStale window`() {
        val result = CacheFreshness.classify(expiresAtMillis = 10_000L, nowMillis = 14_500L, maxStaleMillis = 5_000L)
        assertEquals(CacheFreshness.STALE, result)
        assertTrue(result.canServe)
    }

    @Test
    fun `too old when expired past maxStale window`() {
        val result = CacheFreshness.classify(expiresAtMillis = 10_000L, nowMillis = 15_001L, maxStaleMillis = 5_000L)
        assertEquals(CacheFreshness.TOO_OLD, result)
        assertFalse(result.canServe)
    }

    @Test
    fun `too old when saved while the clock was set far ahead`() {
        val result = CacheFreshness.classify(expiresAtMillis = 100_000L, nowMillis = 10_000L, maxStaleMillis = 5_000L)
        assertEquals(CacheFreshness.TOO_OLD, result)
    }
}
