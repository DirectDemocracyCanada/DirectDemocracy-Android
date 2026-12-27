package ca.directdemocracycanada.android.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SafeRetryInterceptorTest {

    @Test
    fun `never retries POST votes to protect ballot integrity`() {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor(SafeRetryInterceptor(maxRetries = 3, baseDelayMillis = 1L))
            .addInterceptor { chain ->
                attempts.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Service Unavailable")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val req = Request.Builder()
            .url("https://api.directdemocracycanada.ca/votes")
            .post("""{"externalBillId":"C-5","choice":"YES"}""".toRequestBody("application/json".toMediaType()))
            .build()

        val res = client.newCall(req).execute()
        assertEquals(503, res.code)
        assertEquals(1, attempts.get())
    }

    @Test
    fun `never retries HTTP 429 rate limits on GET`() {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor(SafeRetryInterceptor(maxRetries = 3, baseDelayMillis = 1L))
            .addInterceptor { chain ->
                attempts.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(429)
                    .message("Too Many Requests")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val req = Request.Builder().url("https://api.directdemocracycanada.ca/bills").get().build()
        val res = client.newCall(req).execute()
        assertEquals(429, res.code)
        assertEquals(1, attempts.get())
    }

    @Test
    fun `retries transient 503 on GET until success`() {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor(SafeRetryInterceptor(maxRetries = 3, baseDelayMillis = 1L))
            .addInterceptor { chain ->
                val count = attempts.incrementAndGet()
                val code = if (count < 3) 503 else 200
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (code == 200) "OK" else "Unavailable")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val req = Request.Builder().url("https://api.directdemocracycanada.ca/bills").get().build()
        val res = client.newCall(req).execute()
        assertEquals(200, res.code)
        assertEquals(3, attempts.get())
    }
}
