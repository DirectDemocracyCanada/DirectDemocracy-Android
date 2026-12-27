package ca.directdemocracycanada.android.core.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTrackerTest {

    @Test
    fun `emits daily_action_completed and time_to_first_vote automatically`() {
        val sink = RecordingAnalyticsSink()
        val tracker = AnalyticsTracker().apply { this.sink = sink }

        tracker.markSessionStart(nowMillis = 1_000L)
        tracker.track(AnalyticsEvent.DailyActionStarted("bill"), nowMillis = 2_000L)
        tracker.track(AnalyticsEvent.VoteCast("yes"), nowMillis = 4_500L)
        tracker.track(AnalyticsEvent.ActionCompleteShown("bill"), nowMillis = 4_600L)

        assertEquals(
            listOf(
                "session_started",
                "daily_action_started",
                "time_to_first_vote",
                "vote_cast",
                "daily_action_completed",
                "action_complete_shown",
            ),
            sink.names,
        )
        val ttfv = sink.events.filterIsInstance<AnalyticsEvent.TimeToFirstVote>().single()
        assertEquals(3_500L, ttfv.ms)
        assertTrue(ttfv.properties["seconds"] == "3.50")
    }
}
