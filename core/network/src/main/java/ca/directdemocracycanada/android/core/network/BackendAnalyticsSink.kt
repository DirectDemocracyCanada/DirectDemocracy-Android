package ca.directdemocracycanada.android.core.network

import ca.directdemocracycanada.android.core.analytics.AnalyticsEvent
import ca.directdemocracycanada.android.core.analytics.AnalyticsSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject
import javax.inject.Singleton

/**
 * First-party batched analytics sink posting directly to POST /analytics/events with client = "android".
 * Respects user privacy opt-out (`isEnabled`) and batches events to reduce radio wakeups.
 */
@Singleton
class BackendAnalyticsSink @Inject constructor(
    private val analyticsApi: AnalyticsApi,
) : AnalyticsSink {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = ConcurrentLinkedQueue<AnalyticsEventBody>()
    private var flushJob: Job? = null

    @Volatile
    var isEnabled: Boolean = true

    override fun send(sessionId: String, event: AnalyticsEvent) {
        if (!isEnabled) return
        queue.add(
            AnalyticsEventBody(
                name = event.name,
                category = event.category,
                sessionId = sessionId,
                properties = event.properties,
                client = "android",
            ),
        )
        if (queue.size >= 5) {
            flushNow()
        } else {
            scheduleFlush()
        }
    }

    @Synchronized
    private fun scheduleFlush() {
        if (flushJob?.isActive == true) return
        flushJob = scope.launch {
            delay(2_000L)
            flushNow()
        }
    }

    fun flushNow() {
        val batch = mutableListOf<AnalyticsEventBody>()
        while (batch.size < 25) {
            val next = queue.poll() ?: break
            batch += next
        }
        if (batch.isEmpty()) return
        scope.launch {
            runCatching {
                analyticsApi.sendEvents(AnalyticsBatchBody(events = batch))
            }
        }
    }
}
