package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.UserVoteRecord
import ca.directdemocracycanada.android.core.model.VoteChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CivicVoteStoreTest {

    @Test
    fun `matches aliases case-insensitively and purges cleanly on sign-out`() {
        val store = CivicVoteStore()
        store.replaceFromHistory(
            listOf(
                UserVoteRecord(
                    id = "v-1",
                    billId = "uuid-bill-1",
                    externalBillId = "C-5",
                    choice = "YES",
                    billTitle = "Test Act",
                ),
            ),
        )

        assertTrue(store.hasVoted("c-5"))
        assertTrue(store.hasVoted("UUID-BILL-1"))
        assertEquals(VoteChoice.YES, store.choiceFor("C-5"))

        store.markLocalVote(billId = "uuid-bill-2", externalBillId = "S-12", choice = VoteChoice.NO, title = "Senate Bill")
        assertEquals(VoteChoice.NO, store.choiceFor("s-12"))

        store.clear()
        assertFalse(store.hasVoted("C-5"))
        assertNull(store.choiceFor("S-12"))
        assertTrue(store.records.value.isEmpty())
    }
}
