package com.infinityfe.app.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadResumePolicyTest {

    @Test
    fun `parseContentRange handles explicit total, wildcard total, and invalid headers`() {
        val exact = DownloadResumePolicy.parseContentRange("bytes 1024-2047/4096")
        assertEquals(1024L, exact?.start)
        assertEquals(2047L, exact?.end)
        assertEquals(4096L, exact?.totalLength)

        val unknownTotal = DownloadResumePolicy.parseContentRange("BYTES 0-99/*")
        assertEquals(0L, unknownTotal?.start)
        assertEquals(99L, unknownTotal?.end)
        assertNull(unknownTotal?.totalLength)

        assertNull(DownloadResumePolicy.parseContentRange(null))
        assertNull(DownloadResumePolicy.parseContentRange("invalid"))
        assertNull(DownloadResumePolicy.parseContentRange("bytes 500-100/1000"))
    }

    @Test
    fun `decideResponseHandling selects RESUME_APPEND, RESTART_TRUNCATE, and RANGE_NOT_SATISFIABLE cleanly`() {
        val resumed = DownloadResumePolicy.decideResponseHandling(
            httpCode = 206,
            requestedOffset = 1024L,
            contentRangeHeader = "bytes 1024-4095/4096",
            contentLength = 3072L,
            fallbackTotalBytes = 4096L
        )
        assertEquals(ResumeResponseMode.RESUME_APPEND, resumed.mode)
        assertEquals(1024L, resumed.initialOffsetBytes)
        assertEquals(4096L, resumed.resolvedTotalBytes)

        val mismatchedRange = DownloadResumePolicy.decideResponseHandling(
            httpCode = 206,
            requestedOffset = 1024L,
            contentRangeHeader = "bytes 0-4095/4096",
            contentLength = 4096L,
            fallbackTotalBytes = 4096L
        )
        assertEquals(ResumeResponseMode.RESTART_TRUNCATE, mismatchedRange.mode)
        assertEquals(0L, mismatchedRange.initialOffsetBytes)

        val okFallback = DownloadResumePolicy.decideResponseHandling(
            httpCode = 200,
            requestedOffset = 1024L,
            contentRangeHeader = null,
            contentLength = 8192L,
            fallbackTotalBytes = 4096L
        )
        assertEquals(ResumeResponseMode.RESTART_TRUNCATE, okFallback.mode)
        assertEquals(0L, okFallback.initialOffsetBytes)
        assertEquals(8192L, okFallback.resolvedTotalBytes)

        val rangeNotSatisfiable = DownloadResumePolicy.decideResponseHandling(
            httpCode = 416,
            requestedOffset = 9999L,
            contentRangeHeader = "bytes */4096",
            contentLength = 0L,
            fallbackTotalBytes = 4096L
        )
        assertEquals(ResumeResponseMode.RANGE_NOT_SATISFIABLE, rangeNotSatisfiable.mode)
    }

    @Test
    fun `hasSufficientDiskSpace enforces headroom and computeSessionRateAndEta uses session delta`() {
        val headroom = DownloadResumePolicy.MIN_FREE_SPACE_HEADROOM_BYTES
        val remaining = 100L * 1024L * 1024L

        assertFalse(DownloadResumePolicy.hasSufficientDiskSpace(usableBytes = remaining + 1024L, remainingBytes = remaining))
        assertTrue(DownloadResumePolicy.hasSufficientDiskSpace(usableBytes = remaining + headroom, remainingBytes = remaining))
        assertTrue(DownloadResumePolicy.hasSufficientDiskSpace(usableBytes = 1024L, remainingBytes = 0L))

        val (bps, eta) = DownloadResumePolicy.computeSessionRateAndEta(
            transferredThisSession = 500_000L,
            currentTotalDownloaded = 1_500_000L,
            totalBytes = 2_500_000L,
            elapsedMs = 1000L
        )
        assertEquals(500_000L, bps)
        assertEquals(2L, eta)
    }
}
