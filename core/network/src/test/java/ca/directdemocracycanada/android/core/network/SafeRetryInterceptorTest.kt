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
import org.junit.Assert.fail
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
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

    private fun countingClient(attempts: AtomicInteger, answer: (Request) -> Response) = OkHttpClient.Builder()
        .addInterceptor(SafeRetryInterceptor(baseDelayMillis = 1L))
        .addInterceptor { chain -> attempts.incrementAndGet(); answer(chain.request()) }
        .build()

    private val get = Request.Builder().url("https://api.directdemocracycanada.ca/bills").get().build()

    private fun respond(req: Request, code: Int) = Response.Builder()
        .request(req).protocol(Protocol.HTTP_1_1).code(code).message("x")
        .body("{}".toResponseBody("application/json".toMediaType())).build()

    @Test
    fun `offline fails at once instead of retrying`() {
        for (offline in listOf(UnknownHostException("no dns"), ConnectException("refused"), SocketTimeoutException("slow"))) {
            val attempts = AtomicInteger(0)
            val client = countingClient(attempts) { throw offline }
            try {
                client.newCall(get).execute()
                fail("expected ${offline::class.simpleName}")
            } catch (_: IOException) {
            }
            assertEquals("${offline::class.simpleName} is not retried", 1, attempts.get())
        }
    }

    @Test
    fun `server errors from a bug (500) are not retried`() {
        val attempts = AtomicInteger(0)
        val res = countingClient(attempts) { respond(it, 500) }.newCall(get).execute()
        assertEquals(500, res.code)
        assertEquals(1, attempts.get())
    }

    @Test
    fun `an outage costs at most three calls by default`() {
        val attempts = AtomicInteger(0)
        val res = countingClient(attempts) { respond(it, 503) }.newCall(get).execute()
        assertEquals(503, res.code)
        assertEquals(3, attempts.get())
    }
}
