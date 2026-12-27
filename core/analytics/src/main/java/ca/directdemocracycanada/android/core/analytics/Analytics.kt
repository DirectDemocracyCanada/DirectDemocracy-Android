package ca.directdemocracycanada.android.core.analytics

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface AnalyticsSink {
    fun send(sessionId: String, event: AnalyticsEvent)
}

class NoOpAnalyticsSink : AnalyticsSink {
    override fun send(sessionId: String, event: AnalyticsEvent) = Unit
}

class RecordingAnalyticsSink : AnalyticsSink {
    private val _events = mutableListOf<AnalyticsEvent>()
    val events: List<AnalyticsEvent> get() = _events.toList()
    val names: List<String> get() = _events.map { it.name }

    override fun send(sessionId: String, event: AnalyticsEvent) {
        _events += event
    }

    fun reset() = _events.clear()
}

/**
 * App-wide analytics facade mirroring iOS Analytics.swift.
 * Automatically derives `daily_action_completed` and `time_to_first_vote`
 * from habit-loop call sites without third-party SDKs.
 */
@Singleton
class AnalyticsTracker @Inject constructor() {
    @Volatile
    var sink: AnalyticsSink = NoOpAnalyticsSink()

    val sessionId: String = UUID.randomUUID().toString().take(32)

    private var pendingDailyActionType: String? = null
    private var sessionStartMillis: Long? = null
    private var firstVoteRecorded = false

    @Synchronized
    fun markSessionStart(nowMillis: Long = System.currentTimeMillis()) {
        if (sessionStartMillis != null) return
        sessionStartMillis = nowMillis
        firstVoteRecorded = false
        sink.send(sessionId, AnalyticsEvent.SessionStarted)
    }

    @Synchronized
    fun track(event: AnalyticsEvent, nowMillis: Long = System.currentTimeMillis()) {
        when (event) {
            is AnalyticsEvent.DailyActionStarted -> {
                pendingDailyActionType = event.type
            }
            is AnalyticsEvent.ActionCompleteShown -> {
                pendingDailyActionType?.let { type ->
                    pendingDailyActionType = null
                    sink.send(sessionId, AnalyticsEvent.DailyActionCompleted(type))
                }
            }
            is AnalyticsEvent.VoteCast -> {
                recordTimeToFirstVoteIfNeeded("vote:${event.choice}", nowMillis)
            }
            is AnalyticsEvent.PollAnswered -> {
                recordTimeToFirstVoteIfNeeded("poll:${event.choice}", nowMillis)
            }
            else -> Unit
        }
        sink.send(sessionId, event)
    }

    private fun recordTimeToFirstVoteIfNeeded(kind: String, nowMillis: Long) {
        if (firstVoteRecorded) return
        if (sessionStartMillis == null) {
            markSessionStart(nowMillis)
        }
        val start = sessionStartMillis ?: return
        firstVoteRecorded = true
        val elapsed = (nowMillis - start).coerceAtLeast(0L)
        sink.send(sessionId, AnalyticsEvent.TimeToFirstVote(elapsed, kind))
    }

    @Synchronized
    fun resetForTesting() {
        pendingDailyActionType = null
        sessionStartMillis = null
        firstVoteRecorded = false
    }
}
