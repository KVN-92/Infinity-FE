package com.infinityfe.app.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

interface BackgroundWorkScheduler {
    fun scheduleDownloadQueue(appendIfActive: Boolean = false)
    fun cancelAllDownloads()
    fun scheduleBatchScrape(onlyMissingCover: Boolean)
    fun cancelBatchScrape()
}

class WorkManagerBackgroundScheduler(
    private val context: Context
) : BackgroundWorkScheduler {

    private val workManager: WorkManager by lazy { WorkManager.getInstance(context.applicationContext) }

    override fun scheduleDownloadQueue(appendIfActive: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<RomDownloadQueueWorker>()
            .setConstraints(constraints)
            .build()
        val policy = if (appendIfActive) {
            ExistingWorkPolicy.APPEND_OR_REPLACE
        } else {
            ExistingWorkPolicy.KEEP
        }
        workManager.enqueueUniqueWork(WORK_NAME_ROM_DOWNLOADS, policy, request)
    }

    override fun cancelAllDownloads() {
        workManager.cancelUniqueWork(WORK_NAME_ROM_DOWNLOADS)
    }

    override fun scheduleBatchScrape(onlyMissingCover: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<BatchScrapeWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(BatchScrapeWorker.KEY_ONLY_MISSING_COVER to onlyMissingCover))
            .build()
        workManager.enqueueUniqueWork(WORK_NAME_BATCH_SCRAPE, ExistingWorkPolicy.KEEP, request)
    }

    override fun cancelBatchScrape() {
        workManager.cancelUniqueWork(WORK_NAME_BATCH_SCRAPE)
    }

    companion object {
        const val WORK_NAME_ROM_DOWNLOADS = "infinity_rom_downloads"
        const val WORK_NAME_BATCH_SCRAPE = "infinity_batch_scrape"
    }
}
