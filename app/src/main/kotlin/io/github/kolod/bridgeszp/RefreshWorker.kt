package io.github.kolod.bridgeszp

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Background check: refreshes the cache and notifies about bridges that opened or closed. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as BridgesApp
        return when (val result = app.repository.refresh()) {
            is RefreshResult.Failure -> Result.success() // the next period retries anyway
            is RefreshResult.Success -> {
                result.changes.filter(TrafficRules::isNotifiable).forEach { notify(it) }
                Result.success()
            }
        }
    }

    private fun notify(entry: HistoryEntry) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val status = statusLabel(context, entry.toStatusId, entry.toStatus)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(entry.location)
            .setContentText(status)
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(status, entry.direction, entry.detourDescription, entry.comm).joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            // One notification per location: a newer change replaces the older one.
            NotificationManagerCompat.from(context).notify(entry.locationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
        }
    }

    companion object {
        const val CHANNEL_ID = "bridge_status"
        const val WORK_NAME = "bridge_status_check"
    }
}
