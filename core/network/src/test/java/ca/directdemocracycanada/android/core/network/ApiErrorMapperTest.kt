package ca.directdemocracycanada.android.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ApiErrorMapperTest {

    @Test
    fun `fromFailedResponse extracts structured JSON error instead of raw JSON`() {
        val body = """{"success":false,"error":"Voting on this bill has closed."}"""
            .toResponseBody("application/json".toMediaType())
        val response = Response.error<Unit>(400, body)

        val ex = ApiErrorMapper.fromFailedResponse(response, "Fallback")

        assertTrue(ex is ApiException.ServerError)
        assertEquals(400, (ex as ApiException.ServerError).code)
        assertEquals("Voting on this bill has closed.", ex.message)
    }

    @Test
    fun `fromFailedResponse falls back to message field and appends RateLimit-Reset wait suffix on 429`() {
        val rawResponse = okhttp3.Response.Builder()
            .code(429)
            .message("Too Many Requests")
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .request(okhttp3.Request.Builder().url("https://api.directdemocracycanada.ca/votes").build())
            .headers(Headers.headersOf("RateLimit-Reset", "45"))
            .build()
        val body = """{"message":"Too many requests."}"""
            .toResponseBody("application/json".toMediaType())
        val response = Response.error<Unit>(body, rawResponse)

        val ex = ApiErrorMapper.fromFailedResponse(response)

        assertTrue(ex is ApiException.ServerError)
        assertEquals(429, (ex as ApiException.ServerError).code)
        assertEquals("Too many requests. Try again in about 45s.", ex.message)
    }

    @Test
    fun `fromFailedResponse maps 401 to Unauthorized`() {
        val body = """{"error":"Invalid token"}""".toResponseBody("application/json".toMediaType())
        val response = Response.error<Unit>(401, body)

        val ex = ApiErrorMapper.fromFailedResponse(response)

        assertEquals(ApiException.Unauthorized, ex)
    }

    @Test
    fun `runApiCatching rethrows CancellationException`() = runTest {
        var caughtCancellation = false
        try {
            runApiCatching<Unit> {
                throw CancellationException("job cancelled")
            }
        } catch (_: CancellationException) {
            caughtCancellation = true
        }
        assertTrue("CancellationException must propagate", caughtCancellation)
    }

    @Test
    fun `validation errors show the first specific reason`() {
        val body = """{"success":false,"error":"Invalid input","details":[{"message":"Username can only contain letters, numbers, and underscores","path":["username"]}]}"""
        assertEquals("Username can only contain letters, numbers, and underscores", ApiErrorMapper.extractServerMessage(body))
    }
}
