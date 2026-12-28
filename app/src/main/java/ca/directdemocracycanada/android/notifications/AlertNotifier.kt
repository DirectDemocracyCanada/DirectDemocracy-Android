package ca.directdemocracycanada.android.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ca.directdemocracycanada.android.MainActivity
import ca.directdemocracycanada.android.R
import ca.directdemocracycanada.android.core.model.ApiNotification

private const val CHANNEL_ID = "updates"
private const val KEY_ASKED = "asked_post_notifications"
private const val WEB_BASE = "https://www.directdemocracycanada.ca"

private fun canNotify(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

object AlertNotifier {
    /** Shows each alert (newest five at most; the bell keeps the full list). Tapping opens its link in the app. */
    fun show(context: Context, alerts: List<ApiNotification>) {
        if (alerts.isEmpty() || !canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("Bill updates and reminders")
                .build(),
        )
        alerts.takeLast(5).forEach { alert ->
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                alert.link?.takeIf { it.isNotBlank() }?.let {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(if (it.startsWith("http")) it else WEB_BASE + it)
                }
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("DirectDemocracy")
                .setContentText(alert.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
                .setAutoCancel(true)
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        alert.id.hashCode(),
                        open,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
                .build()
            try {
                manager.notify(alert.id.hashCode(), notification)
            } catch (_: SecurityException) {
                return // permission was revoked between the check and now
            }
        }
    }
}

/** Asks once, after sign-in, for Android 13+'s notification permission. Never asks again. */
@Composable
fun AskForNotificationsOnce(enabled: Boolean) {
    if (!enabled || Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences(NotificationCheckWorker.PREFS, Context.MODE_PRIVATE)
        if (!canNotify(context) && !prefs.getBoolean(KEY_ASKED, false)) {
            prefs.edit().putBoolean(KEY_ASKED, true).apply()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
