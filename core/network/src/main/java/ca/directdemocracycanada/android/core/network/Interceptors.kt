package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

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
            // Preserve session metadata for 7-day soft-reauth while dropping expired JWT.
            runBlocking { tokenStore.clearTokenOnly() }
            sessionExpiryBus?.notifyExpired()
        }
        return response
    }
}

/**
 * Exponential backoff retry (1s, 2s, 4s) for transient GET failures (408/500/502/503/504).
 * Deliberately NEVER retries:
 * - HTTP 429 (rate-limit windows are 10-15 minutes; retrying burns the remaining quota)
 * - Non-GET methods such as POST /votes (ballot integrity: never double-submit a vote)
 */
class SafeRetryInterceptor(
    private val maxRetries: Int = 3,
    private val baseDelayMillis: Long = 1_000L,
) : Interceptor {

    private val retryableCodes = setOf(408, 500, 502, 503, 504)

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
