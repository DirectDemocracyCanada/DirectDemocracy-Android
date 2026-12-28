package ca.directdemocracycanada.android.core.datastore

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class PendingFirstVoteTest {

    // Without the kotlin-serialization plugin on this module, encoding throws
    // "Serializer for class 'PendingFirstVote' is not found" and the app crashes
    // the moment a guest votes.
    @Test
    fun `held vote survives a JSON round trip`() {
        val vote = PendingFirstVote(
            billId = "uuid-1",
            externalBillId = "C-303",
            choice = "NO",
            title = "An Act",
            parliamentSession = "45-1",
        )
        val json = Json { ignoreUnknownKeys = true }
        assertEquals(vote, json.decodeFromString<PendingFirstVote>(json.encodeToString(vote)))
    }
}
