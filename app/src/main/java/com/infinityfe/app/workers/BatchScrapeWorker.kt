package com.infinityfe.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.infinityfe.app.InfinityApplication
import com.infinityfe.app.diagnostics.LogCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class BatchScrapeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val onlyMissingCover = inputData.getBoolean(KEY_ONLY_MISSING_COVER, true)
        val container = (applicationContext as InfinityApplication).container

        runCatching {
            setForeground(
                TransferNotificationHelper.createForegroundInfo(
                    context = applicationContext,
                    notificationId = TransferNotificationHelper.NOTIFICATION_ID_SCRAPE,
                    title = "Infinity Launcher Media Scraper",
                    text = "Preparing batch metadata scrape...",
                    indeterminate = true
                )
            )
        }.onFailure { err ->
            container.diagnosticsLogStore.warn(
                category = LogCategory.SCRAPER,
                tag = "ForegroundService",
                message = "Foreground notification unavailable for scraper: ${err.message}"
            )
        }

        var lastNotificationAtMs = 0L
        return try {
            val settings = container.settingsRepository.settingsFlow.first()
            val games = container.libraryRepository.getAllGames().filter { !it.isHidden }
            val platformsById = container.libraryRepository.getAllPlatforms().associateBy { it.id }

            container.metadataScraperManager.scrapeBatch(
                games = games,
                platformsById = platformsById,
                settings = settings,
                onlyMissingCover = onlyMissingCover,
                onProgress = { progress ->
                    val now = System.currentTimeMillis()
                    if (!progress.isScraping || now - lastNotificationAtMs >= 750L) {
                        lastNotificationAtMs = now
                        val total = progress.total.coerceAtLeast(1)
                        val pct = if (progress.total > 0) ((progress.completed * 100) / total).coerceIn(0, 100) else -1
                        val statusText = if (progress.isScraping) {
                            "${progress.completed}/${progress.total}: ${progress.currentTitle}"
                        } else {
                            progress.lastMessage ?: "Scraping complete"
                        }
                        runCatching {
                            setForeground(
                                TransferNotificationHelper.createForegroundInfo(
                                    context = applicationContext,
                                    notificationId = TransferNotificationHelper.NOTIFICATION_ID_SCRAPE,
                                    title = "Infinity Launcher Media Scraper",
                                    text = statusText,
                                    progress = pct,
                                    max = 100,
                                    indeterminate = pct < 0
                                )
                            )
                        }
                    }
                }
            )
            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            container.diagnosticsLogStore.error(
                category = LogCategory.SCRAPER,
                tag = "ScrapeWorker",
                message = "Background batch scrape failed: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
            Result.failure()
        }
    }

    companion object {
        const val KEY_ONLY_MISSING_COVER = "only_missing_cover"
    }
}
