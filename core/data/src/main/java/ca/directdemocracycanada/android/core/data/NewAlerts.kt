package ca.directdemocracycanada.android.core.data

import ca.directdemocracycanada.android.core.model.ApiNotification

/** Alerts to show as phone notifications, and the marker to save for the next check. */
data class NewAlerts(val toShow: List<ApiNotification>, val lastSeenAt: String)

/**
 * Picks which of the server's in-app notifications (newest 30, from `GET /notifications`)
 * are new since the last background check. The first check shows nothing and only records
 * where it's up to, so installing or signing in never replays old alerts.
 *
 * Timestamps are the server's ISO-8601 UTC strings, which sort correctly as text. Only
 * server times are compared, never the phone's clock. An empty marker means "the first
 * check found no alerts", so every later alert is new.
 */
fun pickNewAlerts(list: List<ApiNotification>, lastSeenAt: String?): NewAlerts {
    val newest = list.maxOfOrNull { it.createdAt }
    if (lastSeenAt == null) return NewAlerts(emptyList(), newest ?: "")
    val fresh = list.filter { !it.isRead && it.createdAt > lastSeenAt }.sortedBy { it.createdAt }
    return NewAlerts(fresh, maxOf(lastSeenAt, newest ?: lastSeenAt))
}
