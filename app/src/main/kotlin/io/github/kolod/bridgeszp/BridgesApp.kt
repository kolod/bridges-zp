package io.github.kolod.bridgeszp

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.util.concurrent.TimeUnit

class BridgesApp : Application() {
    val repository: BridgeRepository by lazy {
        BridgeRepository(
            source = HttpTrafficSource(userAgent = "bridges-zp/${packageManager.getPackageInfo(packageName, 0).versionName}"),
            store = FileStateStore(File(filesDir, "state.json")),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        scheduleBackgroundCheck()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            RefreshWorker.CHANNEL_ID,
            getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = getString(R.string.notification_channel_description) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** 15 minutes is the shortest period WorkManager allows. */
    private fun scheduleBackgroundCheck() {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(RefreshWorker.WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
