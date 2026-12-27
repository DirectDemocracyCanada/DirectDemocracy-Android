package ca.directdemocracycanada.android.core.network

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class InflightCoalescerTest {

    @Test
    fun `concurrent callers with same key execute upstream block only once`() = runTest {
        val coalescer = InflightCoalescer()
        val invocations = AtomicInteger(0)

        val d1 = async {
            coalescer.run("GET:/bills") {
                invocations.incrementAndGet()
                delay(50)
                "payload"
            }
        }
        val d2 = async {
            coalescer.run("GET:/bills") {
                invocations.incrementAndGet()
                delay(50)
                "payload"
            }
        }

        assertEquals("payload", d1.await())
        assertEquals("payload", d2.await())
        assertEquals(1, invocations.get())
    }

    @Test
    fun `rate limit wait suffix formats seconds and minutes`() {
        assertEquals(" Try again in about 45s.", ApiErrorMapper.rateLimitWaitSuffix("45"))
        assertEquals(" Try again in about 1 minute.", ApiErrorMapper.rateLimitWaitSuffix("60"))
        assertEquals(" Try again in about 4 minutes.", ApiErrorMapper.rateLimitWaitSuffix("240"))
        assertEquals("", ApiErrorMapper.rateLimitWaitSuffix(null))
    }
}
