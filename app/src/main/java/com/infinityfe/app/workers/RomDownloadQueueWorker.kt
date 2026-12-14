package com.infinityfe.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.infinityfe.app.InfinityApplication
import com.infinityfe.app.diagnostics.LogCategory
import kotlinx.coroutines.CancellationException

class RomDownloadQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as InfinityApplication).container
        runCatching {
            setForeground(
                TransferNotificationHelper.createForegroundInfo(
                    context = applicationContext,
                    notificationId = TransferNotificationHelper.NOTIFICATION_ID_DOWNLOADS,
                    title = "Infinity Launcher Downloads",
                    text = "Preparing ROM download queue...",
                    indeterminate = true
                )
            )
        }.onFailure { err ->
            container.diagnosticsLogStore.warn(
                category = LogCategory.DOWNLOAD,
                tag = "ForegroundService",
                message = "Foreground notification unavailable for downloads: ${err.message}"
            )
        }

        return try {
            container.romDownloadManager.drainPendingQueue(
                authHeaderProvider = { settings -> container.rommRepository.ensureAuthHeader(settings) },
                authRefreshProvider = { container.rommRepository.refreshAuthHeader() },
                onForegroundUpdate = { activeCount, summary, percent ->
                    runCatching {
                        setForeground(
                            TransferNotificationHelper.createForegroundInfo(
                                context = applicationContext,
                                notificationId = TransferNotificationHelper.NOTIFICATION_ID_DOWNLOADS,
                                title = if (activeCount > 1) "Downloading $activeCount ROMs" else "Downloading ROM",
                                text = summary,
                                progress = percent.coerceIn(0, 100),
                                max = 100,
                                indeterminate = percent < 0
                            )
                        )
                    }
                }
            )
            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            container.diagnosticsLogStore.error(
                category = LogCategory.DOWNLOAD,
                tag = "DownloadWorker",
                message = "Background download worker failed: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
            Result.retry()
        }
    }
}
