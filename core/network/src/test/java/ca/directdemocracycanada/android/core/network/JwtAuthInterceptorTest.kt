package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JwtAuthInterceptorTest {

    private class FakeTokenStore(var token: String?) : SecureTokenStore {
        override suspend fun getToken() = token
        override suspend fun saveToken(token: String) { this.token = token }
        override suspend fun clearTokenOnly() { token = null }
        override suspend fun getSessionCreatedAtEpochMillis(): Long? = null
        override suspend fun isWithinOfflineGraceWindow(nowEpochMillis: Long) = true
        override suspend fun clearSession() { token = null }
    }

    /** Answers 401 after running [whileWaiting]. */
    private fun call(store: FakeTokenStore, whileWaiting: () -> Unit) {
        OkHttpClient.Builder()
            .addInterceptor(JwtAuthInterceptor(store))
            .addInterceptor { chain ->
                whileWaiting()
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(401).message("Unauthorized")
                    .body("{}".toResponseBody("application/json".toMediaType())).build()
            }
            .build()
            .newCall(Request.Builder().url("https://example.test/votes/history").build()).execute().close()
    }

    @Test
    fun `a 401 drops the token it was sent with`() {
        val store = FakeTokenStore("old")
        call(store) {}
        assertNull(store.token)
    }

    @Test
    fun `a 401 for a replaced token keeps the new one`() {
        val store = FakeTokenStore("old")
        call(store) { store.token = "new" }
        assertEquals("new", store.token)
    }
}
