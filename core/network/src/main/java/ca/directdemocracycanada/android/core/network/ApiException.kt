package ca.directdemocracycanada.android.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

sealed class ApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    data object Unauthorized : ApiException("Please sign in again.")
    class ServerError(val code: Int, message: String) : ApiException(message)
    class NetworkError(message: String, cause: Throwable? = null) : ApiException(message, cause)
}

/**
 * Coroutine-safe API wrapper: always rethrows [CancellationException] so structured
 * concurrency is never broken, and maps all other failures through [ApiErrorMapper].
 */
suspend inline fun <T> runApiCatching(crossinline block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(ApiErrorMapper.map(t))
    }
}

object ApiErrorMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun map(throwable: Throwable): ApiException = when (throwable) {
        is ApiException -> throwable
        is HttpException -> mapHttp(throwable)
        is IOException -> ApiException.NetworkError(
            "Unable to reach DirectDemocracy. Check your connection and try again.",
            throwable,
        )
        else -> ApiException.NetworkError(throwable.message ?: "Unexpected error", throwable)
    }

    fun fromFailedResponse(response: Response<*>, fallbackMessage: String? = null): ApiException {
        val code = response.code()
        if (code == 401) return ApiException.Unauthorized
        val rawBody = runCatching { response.errorBody()?.string() }.getOrNull()
        val serverMsg = extractServerMessage(rawBody) ?: fallbackMessage ?: "Request failed ($code)"
        val suffix = if (code == 429) {
            rateLimitWaitSuffix(response.headers()["RateLimit-Reset"])
        } else {
            ""
        }
        return ApiException.ServerError(code, serverMsg + suffix)
    }

    private fun mapHttp(e: HttpException): ApiException {
        val code = e.code()
        if (code == 401) return ApiException.Unauthorized
        val rawBody = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val serverMsg = extractServerMessage(rawBody) ?: "Request failed ($code)"
        val suffix = if (code == 429) {
            rateLimitWaitSuffix(e.response()?.headers()?.get("RateLimit-Reset"))
        } else {
            ""
        }
        return ApiException.ServerError(code, serverMsg + suffix)
    }

    fun extractServerMessage(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(rawBody) as? JsonObject ?: return null
            // Validation failures say "Invalid input" plus a specific reason per field.
            ((obj["details"] as? JsonArray)?.firstOrNull() as? JsonObject)
                ?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["error"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["message"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun rateLimitWaitSuffix(resetHeader: String?): String {
        val seconds = resetHeader?.trim()?.toIntOrNull() ?: return ""
        if (seconds <= 0) return ""
        if (seconds < 60) return " Try again in about ${seconds}s."
        val minutes = (seconds + 30) / 60
        return " Try again in about $minutes minute${if (minutes == 1) "" else "s"}."
    }
}
