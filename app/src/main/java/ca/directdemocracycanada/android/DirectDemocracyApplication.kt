package ca.directdemocracycanada.android

import android.app.Application
import ca.directdemocracycanada.android.core.analytics.AnalyticsTracker
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import ca.directdemocracycanada.android.core.network.BackendAnalyticsSink
import ca.directdemocracycanada.android.notifications.NotificationCheckWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class DirectDemocracyApplication : Application() {
    @Inject lateinit var analyticsTracker: AnalyticsTracker
    @Inject lateinit var backendAnalyticsSink: BackendAnalyticsSink
    @Inject lateinit var sessionMetadataStore: SessionMetadataStore

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        analyticsTracker.sink = backendAnalyticsSink
        NotificationCheckWorker.schedule(this)
        appScope.launch {
            sessionMetadataStore.analyticsConsentFlow.collect { enabled ->
                backendAnalyticsSink.isEnabled = enabled
            }
        }
    }
}
