package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.network.ApiException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldVoteRuleTest {

    @Test
    fun `keeps the held vote only when the network failed`() {
        assertTrue(keepHeldVoteAfter(Result.failure(ApiException.NetworkError("offline"))))
    }

    @Test
    fun `clears the held vote once the server has answered`() {
        assertFalse(keepHeldVoteAfter(Result.success(Unit)))
        // Already voted, closed bill, bad request: sending again can't help.
        assertFalse(keepHeldVoteAfter(Result.failure(ApiException.ServerError(409, "Already voted"))))
        assertFalse(keepHeldVoteAfter(Result.failure(ApiException.ServerError(400, "Voting closed"))))
        assertFalse(keepHeldVoteAfter(Result.failure(ApiException.Unauthorized)))
    }
}
