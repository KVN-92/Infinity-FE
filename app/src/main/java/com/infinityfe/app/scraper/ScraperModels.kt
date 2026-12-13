package com.infinityfe.app.scraper

data class ScrapeResult(
    val coverUrl: String? = null,
    val heroUrl: String? = null,
    val logoUrl: String? = null,
    val screenshotUrl: String? = null,
    val synopsis: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val releaseDate: String? = null,
    val genre: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val ageRating: String? = null,
    val sourceLabel: String = ""
)

enum class ScrapeItemStatus {
    QUEUED,
    SCRAPING,
    SUCCEEDED,
    NO_MATCH,
    FAILED,
    CANCELLED
}

data class ScrapeJobItem(
    val gameId: Long,
    val title: String,
    val platformName: String,
    val status: ScrapeItemStatus,
    val sourceLabel: String = "",
    val detail: String = ""
)

data class ScrapeProgress(
    val isScraping: Boolean = false,
    val currentTitle: String = "",
    val currentPlatform: String = "",
    val completed: Int = 0,
    val total: Int = 0,
    val succeeded: Int = 0,
    val lastMessage: String? = null,
    val items: List<ScrapeJobItem> = emptyList()
)

object ScrapeBackoffPolicy {
    const val INTER_GAME_PACING_MS = 250L
    const val DEFAULT_BASE_DELAY_MS = 1000L
    const val DEFAULT_MAX_DELAY_MS = 15000L

    fun computeDelayMs(
        attempt: Int,
        retryAfterHeader: String? = null,
        baseDelayMs: Long = DEFAULT_BASE_DELAY_MS,
        maxDelayMs: Long = DEFAULT_MAX_DELAY_MS
    ): Long {
        val cappedMax = maxDelayMs.coerceAtLeast(baseDelayMs)
        val parsedRetryAfterSec = retryAfterHeader?.trim()?.toLongOrNull()
        if (parsedRetryAfterSec != null && parsedRetryAfterSec > 0L) {
            return (parsedRetryAfterSec * 1000L).coerceIn(baseDelayMs, cappedMax)
        }
        val exponent = attempt.coerceIn(0, 4)
        val delay = baseDelayMs.coerceAtLeast(1L) * (1L shl exponent)
        return delay.coerceAtMost(cappedMax)
    }
}
