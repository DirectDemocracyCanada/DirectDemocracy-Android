package ca.directdemocracycanada.android.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ca.directdemocracycanada.android.core.data.UserCivicRepository
import ca.directdemocracycanada.android.core.data.pickNewAlerts
import ca.directdemocracycanada.android.core.datastore.SecureTokenStore
import ca.directdemocracycanada.android.core.datastore.SessionMetadataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Every few hours, reads the user's in-app notifications from our own API
 * (`GET /notifications`) and shows the new ones as phone notifications.
 *
 * ponytail: polling instead of push. Alerts can arrive up to ~3h late (Android
 * also delays background work to save battery). Real-time push needs Firebase
 * Cloud Messaging, deferred on purpose: see the launch plan, Task 8.
 */
class NotificationCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Deps {
        fun tokenStore(): SecureTokenStore
        fun userCivicRepository(): UserCivicRepository
        fun metadataStore(): SessionMetadataStore
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Deps::class.java)
        if (deps.tokenStore().getToken().isNullOrBlank()) return Result.success()
        if (!deps.metadataStore().phoneAlertsFlow.first()) return Result.success() // switched off in Account
        // A failed check just waits for the next run; no retries needed.
        val list = deps.userCivicRepository().fetchNotifications().getOrElse { return Result.success() }
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val picked = pickNewAlerts(list, prefs.getString(KEY_LAST_SEEN, null))
        AlertNotifier.show(applicationContext, picked.toShow)
        prefs.edit().putString(KEY_LAST_SEEN, picked.lastSeenAt).apply()
        return Result.success()
    }

    companion object {
        internal const val PREFS = "dd_alerts"
        private const val KEY_LAST_SEEN = "last_seen_at"
        private const val WORK_NAME = "notification-check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NotificationCheckWorker>(3, TimeUnit.HOURS)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
