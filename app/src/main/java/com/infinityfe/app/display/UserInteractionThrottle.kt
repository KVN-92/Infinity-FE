package com.infinityfe.app.display

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight scroll & rapid-navigation yield coordinator so background scraping / sync loops
 * pause cleanly while the user is actively flicking carousels or paging grids, preventing CPU
 * contention and heat spikes during interactive browsing.
 */
object UserInteractionThrottle {
    const val DEFAULT_SETTLE_WINDOW_MS: Long = 700L

    private val activeScrollDepth = AtomicInteger(0)
    private val lastInteractionMs = AtomicLong(0L)
    private val _isScrolling = MutableStateFlow(false)
    val isScrolling: StateFlow<Boolean> = _isScrolling.asStateFlow()

    private fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

    fun onScrollStart(nowMs: Long = monotonicNowMs()) {
        lastInteractionMs.set(nowMs)
        activeScrollDepth.incrementAndGet()
        _isScrolling.value = true
    }

    fun onScrollEnd(nowMs: Long = monotonicNowMs()) {
        lastInteractionMs.set(nowMs)
        val remaining = activeScrollDepth.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
        if (remaining == 0) {
            _isScrolling.value = false
        }
    }

    fun markNavigationBurst(nowMs: Long = monotonicNowMs()) {
        lastInteractionMs.set(nowMs)
    }

    fun isYieldRequested(
        nowMs: Long = monotonicNowMs(),
        settleWindowMs: Long = DEFAULT_SETTLE_WINDOW_MS
    ): Boolean {
        if (activeScrollDepth.get() > 0) return true
        val last = lastInteractionMs.get()
        if (last <= 0L) return false
        val elapsed = nowMs - last
        return elapsed in 0L until settleWindowMs
    }

    /**
     * Suspends background batch loops briefly while scrolling or within [settleWindowMs] of the
     * last navigation burst, bounded by [maxWaitMs] so background jobs always make progress.
     */
    suspend fun awaitIdleIfScrolling(
        settleWindowMs: Long = DEFAULT_SETTLE_WINDOW_MS,
        maxWaitMs: Long = 3_000L,
        pollStepMs: Long = 120L
    ) {
        val startMs = monotonicNowMs()
        while (isYieldRequested(monotonicNowMs(), settleWindowMs)) {
            if (monotonicNowMs() - startMs >= maxWaitMs) break
            delay(pollStepMs)
        }
    }

    internal fun resetForTest() {
        activeScrollDepth.set(0)
        lastInteractionMs.set(0L)
        _isScrolling.value = false
    }
}
