package com.infinityfe.app.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import com.infinityfe.app.MainActivity

object TransferNotificationHelper {

    const val CHANNEL_ID_TRANSFERS = "infinity_transfers"
    const val NOTIFICATION_ID_DOWNLOADS = 2001
    const val NOTIFICATION_ID_SCRAPE = 2002

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID_TRANSFERS)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_TRANSFERS,
            "ROM Downloads & Scraping",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Foreground progress notifications for ROM downloads and media scraping"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun createForegroundInfo(
        context: Context,
        notificationId: Int,
        title: String,
        text: String,
        progress: Int = -1,
        max: Int = 100,
        indeterminate: Boolean = false
    ): ForegroundInfo {
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_TRANSFERS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)

        if (progress >= 0 || indeterminate) {
            builder.setProgress(max.coerceAtLeast(1), progress.coerceIn(0, max.coerceAtLeast(1)), indeterminate)
        }

        val notification = builder.build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }
}
