package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.ApiNotification
import org.junit.Assert.assertEquals
import org.junit.Test

class NewAlertsTest {
    private fun n(id: String, at: String, read: Boolean = false) =
        ApiNotification(id = id, message = "m$id", isRead = read, createdAt = at)

    @Test
    fun `first run shows nothing and starts from the newest alert`() {
        val list = listOf(n("2", "2026-12-28T10:00:00.000Z"), n("1", "2026-12-27T10:00:00.000Z"))
        val r = pickNewAlerts(list, lastSeenAt = null)
        assertEquals(emptyList<ApiNotification>(), r.toShow)
        assertEquals("2026-12-28T10:00:00.000Z", r.lastSeenAt)
    }

    @Test
    fun `first run with no alerts does not use the phone clock, so the next alert still shows`() {
        val first = pickNewAlerts(emptyList(), lastSeenAt = null)
        assertEquals("", first.lastSeenAt)
        val next = pickNewAlerts(listOf(n("9", "2026-12-28T13:00:00.000Z")), first.lastSeenAt)
        assertEquals(listOf("9"), next.toShow.map { it.id })
    }

    @Test
    fun `shows only unread alerts newer than the last check, oldest first`() {
        val list = listOf(
            n("4", "2026-12-28T11:00:00.000Z"),
            n("3", "2026-12-28T10:30:00.000Z", read = true),
            n("2", "2026-12-28T10:15:00.000Z"),
            n("1", "2026-12-28T09:00:00.000Z"),
        )
        val r = pickNewAlerts(list, lastSeenAt = "2026-12-28T10:00:00.000Z")
        assertEquals(listOf("2", "4"), r.toShow.map { it.id })
        assertEquals("2026-12-28T11:00:00.000Z", r.lastSeenAt)
    }

    @Test
    fun `nothing new keeps the marker`() {
        val r = pickNewAlerts(listOf(n("1", "2026-12-28T09:00:00.000Z")), "2026-12-28T10:00:00.000Z")
        assertEquals(emptyList<ApiNotification>(), r.toShow)
        assertEquals("2026-12-28T10:00:00.000Z", r.lastSeenAt)
    }
}
