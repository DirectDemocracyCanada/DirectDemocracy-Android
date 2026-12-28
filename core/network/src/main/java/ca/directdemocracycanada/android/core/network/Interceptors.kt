package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Attaches the user's JWT bearer token and standard DirectDemocracy Android User-Agent.
 */
class JwtAuthInterceptor(
    private val tokenStore: SecureTokenStore,
    private val sessionExpiryBus: SessionExpiryBus? = null,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runBlocking { tokenStore.getToken() }
        val builder = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("User-Agent", "DirectDemocracy-Android/1.0.0")
        if (!token.isNullOrBlank() && chain.request().header("Authorization") == null) {
            builder.header("Authorization", "Bearer $token")
        }
        val response = chain.proceed(builder.build())
        if (response.code == 401 && !token.isNullOrBlank()) {
            // A password change replaces the token; a slower request still holding
            // the old one must not sign the person out.
            if (runBlocking { tokenStore.getToken() } == token) {
                // Preserve session metadata for soft-reauth while dropping expired JWT.
                runBlocking { tokenStore.clearTokenOnly() }
                sessionExpiryBus?.notifyExpired()
            }
        }
        return response
    }
}

/**
 * Backoff retry (1s, 2s) for transient GET failures: gateway errors (408/502/503/504) and dropped
 * connections. Deliberately NEVER retries:
 * - HTTP 429 (rate-limit windows are 10-15 minutes; retrying burns the remaining quota)
 * - HTTP 500 (a server bug answers the same way again; retrying only multiplies the load)
 * - No network / DNS failure / refused connection (offline: fail at once so the screen can say so)
 * - Timeouts (a slow server gets slower if every client repeats the request)
 * - Non-GET methods such as POST /votes (ballot integrity: never double-submit a vote)
 */
class SafeRetryInterceptor(
    private val maxRetries: Int = 2,
    private val baseDelayMillis: Long = 1_000L,
) : Interceptor {

    private val retryableCodes = setOf(408, 502, 503, 504)

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.method.equals("GET", ignoreCase = true)) {
            return chain.proceed(request)
        }

        var attempt = 0
        var lastException: IOException? = null
        while (attempt <= maxRetries) {
            try {
                val response = chain.proceed(request)
                if (response.code !in retryableCodes || attempt == maxRetries) {
                    return response
                }
                response.close()
            } catch (e: IOException) {
                if (e is UnknownHostException || e is ConnectException || e is SocketTimeoutException || e is SSLException) throw e
                lastException = e
                if (attempt == maxRetries) throw e
            }
            val sleepMs = baseDelayMillis * (1L shl attempt)
            try {
                Thread.sleep(sleepMs)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw lastException ?: IOException("Retry interrupted")
            }
            attempt++
        }
        throw lastException ?: IOException("Request failed after retries")
    }
}
