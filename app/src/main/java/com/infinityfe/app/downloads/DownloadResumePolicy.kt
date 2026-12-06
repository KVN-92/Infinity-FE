package com.infinityfe.app.downloads

data class ContentRangeSpec(
    val start: Long,
    val end: Long,
    val totalLength: Long?
)

enum class ResumeResponseMode {
    RESUME_APPEND,
    RESTART_TRUNCATE,
    RANGE_NOT_SATISFIABLE
}

data class ResumeDecision(
    val mode: ResumeResponseMode,
    val initialOffsetBytes: Long,
    val resolvedTotalBytes: Long
)

object DownloadResumePolicy {

    const val MIN_FREE_SPACE_HEADROOM_BYTES = 64L * 1024L * 1024L

    private val CONTENT_RANGE_REGEX = Regex(
        """^\s*bytes\s+(\d+)-(\d+)/(\d+|\*)\s*$""",
        RegexOption.IGNORE_CASE
    )

    fun parseContentRange(header: String?): ContentRangeSpec? {
        if (header.isNullOrBlank()) return null
        val match = CONTENT_RANGE_REGEX.matchEntire(header) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        if (start < 0L || end < start) return null
        val totalRaw = match.groupValues[3]
        val total = if (totalRaw == "*") null else totalRaw.toLongOrNull()
        return ContentRangeSpec(start = start, end = end, totalLength = total)
    }

    fun decideResponseHandling(
        httpCode: Int,
        requestedOffset: Long,
        contentRangeHeader: String?,
        contentLength: Long,
        fallbackTotalBytes: Long
    ): ResumeDecision {
        if (httpCode == 416) {
            return ResumeDecision(
                mode = ResumeResponseMode.RANGE_NOT_SATISFIABLE,
                initialOffsetBytes = 0L,
                resolvedTotalBytes = fallbackTotalBytes.coerceAtLeast(0L)
            )
        }
        if (httpCode == 206 && requestedOffset > 0L) {
            val parsed = parseContentRange(contentRangeHeader)
            if (parsed == null || parsed.start == requestedOffset) {
                val resolvedTotal = parsed?.totalLength
                    ?: if (contentLength > 0L) requestedOffset + contentLength else fallbackTotalBytes
                return ResumeDecision(
                    mode = ResumeResponseMode.RESUME_APPEND,
                    initialOffsetBytes = requestedOffset,
                    resolvedTotalBytes = resolvedTotal.coerceAtLeast(requestedOffset)
                )
            }
        }
        val resolvedTotal = if (contentLength > 0L) contentLength else fallbackTotalBytes
        return ResumeDecision(
            mode = ResumeResponseMode.RESTART_TRUNCATE,
            initialOffsetBytes = 0L,
            resolvedTotalBytes = resolvedTotal.coerceAtLeast(0L)
        )
    }

    fun hasSufficientDiskSpace(
        usableBytes: Long,
        remainingBytes: Long,
        headroomBytes: Long = MIN_FREE_SPACE_HEADROOM_BYTES
    ): Boolean {
        if (remainingBytes <= 0L) return true
        return usableBytes >= remainingBytes + headroomBytes.coerceAtLeast(0L)
    }

    fun computeSessionRateAndEta(
        transferredThisSession: Long,
        currentTotalDownloaded: Long,
        totalBytes: Long,
        elapsedMs: Long
    ): Pair<Long, Long?> {
        val elapsedSec = elapsedMs.coerceAtLeast(1L) / 1000.0
        val bps = (transferredThisSession.coerceAtLeast(0L) / elapsedSec)
            .toLong()
            .coerceAtLeast(0L)
        val remaining = (totalBytes - currentTotalDownloaded).coerceAtLeast(0L)
        val eta = if (totalBytes > 0L && bps > 0L) remaining / bps else null
        return bps to eta
    }
}
