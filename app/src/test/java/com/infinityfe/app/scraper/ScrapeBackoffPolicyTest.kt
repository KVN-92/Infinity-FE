package com.infinityfe.app.scraper

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrapeBackoffPolicyTest {

    @Test
    fun `computeDelayMs grows exponentially with attempt cap and honors Retry-After`() {
        assertEquals(1000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 0))
        assertEquals(2000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 1))
        assertEquals(4000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 2))
        assertEquals(8000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 3))
        assertEquals(15000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 4))
        assertEquals(15000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 10))

        assertEquals(5000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 0, retryAfterHeader = "5"))
        assertEquals(15000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 0, retryAfterHeader = "120"))
        assertEquals(1000L, ScrapeBackoffPolicy.computeDelayMs(attempt = 0, retryAfterHeader = "not-a-number"))
    }
}
