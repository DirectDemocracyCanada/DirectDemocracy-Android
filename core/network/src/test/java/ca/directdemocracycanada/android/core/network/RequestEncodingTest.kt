package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.model.RegisterRequest
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The server's RegisterSchema requires `agreedToPolicies: true`. It is a default value in
 * RegisterRequest, so it vanished from the JSON unless the app's Json encodes defaults,
 * and every Android sign-up failed with "Invalid input".
 */
class RequestEncodingTest {
    private val json = NetworkModule.provideJson()

    @Test fun `register sends agreedToPolicies`() {
        val body = json.encodeToString(RegisterRequest("a@b.ca", "abc", "password1", "Ab"))
        assertTrue(body, body.contains("\"agreedToPolicies\":true"))
    }

    @Test fun `null optional fields are still left out`() {
        val body = json.encodeToString(RegisterRequest("a@b.ca", "abc", "password1", "Ab"))
        assertFalse(body, body.contains("districtId"))
    }
}
