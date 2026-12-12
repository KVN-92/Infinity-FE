package com.infinityfe.app.display

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Unified, lock-free user activity and rapid-navigation governor:
 *
 * 1. **Navigation Burst Throttling ([DEFAULT_SETTLE_WINDOW_MS] = 700ms)**:
 *    Background ROM scanning, metadata scraping, and dynamic palette extraction yield while the
 *    user is actively flicking carousels, holding D-pad, or switching sections/consoles.
 * 2. **20-Second Idle Sleep Governor ([DEFAULT_IDLE_SLEEP_TIMEOUT_MS] = 20,000ms)**:
 *    Tracks monotonic elapsed time since the latest controller button, analog stick, touch, or
 *    scroll event across both displays. Exposes [observeUserActive] with **zero periodic polling**:
 *    schedules at most a single sleeping timer while active, drops to `0` wakeups once idle so
 *    continuous animations unmount (`0 FPS`) and Display 1 telemetry slows from `1s` to `3s`, and
 *    wakes in `0ms` on the next input event.
 */
object UserInteractionThrottle {
    const val DEFAULT_SETTLE_WINDOW_MS: Long = 700L
    const val DEFAULT_IDLE_SLEEP_TIMEOUT_MS: Long = 20_000L

    private val activeScrollDepth = AtomicInteger(0)
    private val lastInteractionMs = AtomicLong(0L)
    private val lastUserActivityMs = AtomicLong(monotonicNowMs())
    private val idleSleepLatched = AtomicBoolean(false)
    private val wakeGeneration = MutableStateFlow(0L)
    private val _isScrolling = MutableStateFlow(false)
    val isScrolling: StateFlow<Boolean> = _isScrolling.asStateFlow()

    internal fun monotonicNowMs(): Long = (System.nanoTime() / 1_000_000L).coerceAtLeast(1L)

    private fun recordUserActivity(nowMs: Long, isNavigationBurst: Boolean) {
        val safeNow = nowMs.coerceAtLeast(1L)
        lastUserActivityMs.set(safeNow)
        if (isNavigationBurst) {
            lastInteractionMs.set(safeNow)
        }
        if (idleSleepLatched.compareAndSet(true, false)) {
            wakeGeneration.value = wakeGeneration.value + 1L
        }
    }

    /**
     * Marks any general user interaction (touch tap, button press) that wakes idle animations and
     * restores 1s active telemetry without necessarily triggering a 700ms scroll-yield burst.
     */
    fun markUserActivity(nowMs: Long = monotonicNowMs()) {
        recordUserActivity(nowMs = nowMs, isNavigationBurst = false)
    }

    /**
     * Marks an active UI navigation step (D-pad, shoulder switch, analog movement, search paging)
     * that both resets the 20s idle sleep clock and requests background workers to yield briefly.
     */
    fun markNavigationBurst(nowMs: Long = monotonicNowMs()) {
        recordUserActivity(nowMs = nowMs, isNavigationBurst = true)
    }

    fun onScrollStart(nowMs: Long = monotonicNowMs()) {
        activeScrollDepth.incrementAndGet()
        _isScrolling.value = true
        recordUserActivity(nowMs = nowMs, isNavigationBurst = true)
    }

    fun onScrollEnd(nowMs: Long = monotonicNowMs()) {
        val remaining = activeScrollDepth.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
        recordUserActivity(nowMs = nowMs, isNavigationBurst = true)
        if (remaining == 0) {
            _isScrolling.value = false
            // Ensure any coroutine waiting for scroll end re-evaluates its 20s countdown
            wakeGeneration.value = wakeGeneration.value + 1L
        }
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
     * Returns true when the user has interacted or scrolled within [idleTimeoutMs] (default 20s).
     */
    fun isUserActive(
        nowMs: Long = monotonicNowMs(),
        idleTimeoutMs: Long = DEFAULT_IDLE_SLEEP_TIMEOUT_MS
    ): Boolean {
        if (activeScrollDepth.get() > 0) return true
        val last = lastUserActivityMs.get()
        if (last <= 0L) return false
        val elapsed = (nowMs - last).coerceAtLeast(0L)
        val active = elapsed < idleTimeoutMs
        if (!active) {
            idleSleepLatched.set(true)
        }
        return active
    }

    /**
     * Event-driven active/idle stream (`true` while active within [idleTimeoutMs], `false` once
     * untouched for [idleTimeoutMs], snapping back to `true` immediately on input).
     * Uses zero periodic polling timers while idle.
     */
    fun observeUserActive(
        idleTimeoutMs: Long = DEFAULT_IDLE_SLEEP_TIMEOUT_MS,
        clockMs: () -> Long = ::monotonicNowMs,
        sleepFn: suspend (Long) -> Unit = { ms -> withContext(Dispatchers.Default) { delay(ms) } }
    ): Flow<Boolean> = channelFlow {
        val safeTimeout = idleTimeoutMs.coerceAtLeast(250L)

        fun remainingActiveMs(): Long {
            if (activeScrollDepth.get() > 0) return safeTimeout
            val last = lastUserActivityMs.get()
            if (last <= 0L) return 0L
            val elapsed = (clockMs() - last).coerceAtLeast(0L)
            return (safeTimeout - elapsed).coerceAtLeast(0L)
        }

        var emittedActive = remainingActiveMs() > 0L
        if (!emittedActive) {
            idleSleepLatched.set(true)
        }
        send(emittedActive)

        wakeGeneration.collectLatest {
            while (true) {
                if (activeScrollDepth.get() > 0) {
                    idleSleepLatched.set(false)
                    if (!emittedActive) {
                        emittedActive = true
                        send(true)
                    }
                    // Wait until scrolling ends; onScrollEnd bumps wakeGeneration
                    return@collectLatest
                }
                val remaining = remainingActiveMs()
                if (remaining <= 0L) {
                    idleSleepLatched.set(true)
                    // Double-check no concurrent activity arrived right before latching
                    if (remainingActiveMs() <= 0L && activeScrollDepth.get() == 0) {
                        if (emittedActive) {
                            emittedActive = false
                            send(false)
                        }
                        return@collectLatest
                    }
                    idleSleepLatched.set(false)
                } else {
                    idleSleepLatched.set(false)
                    if (!emittedActive) {
                        emittedActive = true
                        send(true)
                    }
                    sleepFn(remaining)
                }
            }
        }
    }.distinctUntilChanged()

    /**
     * Sleeps for [idleIntervalMs] while untouched, or wakes early the instant user activity
     * breaks idle sleep so adaptive collectors (like Display 1 hardware telemetry) snap back
     * from `3s` idle cadence to `1s` active cadence without lag.
     */
    suspend fun delayOrWakeOnUserActivity(
        activeIntervalMs: Long,
        idleIntervalMs: Long,
        idleTimeoutMs: Long = DEFAULT_IDLE_SLEEP_TIMEOUT_MS,
        clockMs: () -> Long = ::monotonicNowMs
    ) {
        if (isUserActive(nowMs = clockMs(), idleTimeoutMs = idleTimeoutMs)) {
            delay(activeIntervalMs.coerceAtLeast(250L))
            return
        }
        val baselineGen = wakeGeneration.value
        if (isUserActive(nowMs = clockMs(), idleTimeoutMs = idleTimeoutMs)) {
            delay(activeIntervalMs.coerceAtLeast(250L))
            return
        }
        withTimeoutOrNull(idleIntervalMs.coerceAtLeast(activeIntervalMs)) {
            wakeGeneration.first { it != baselineGen }
        }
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

    internal fun resetForTest(initialActivityMs: Long = 0L) {
        activeScrollDepth.set(0)
        lastInteractionMs.set(0L)
        lastUserActivityMs.set(initialActivityMs)
        idleSleepLatched.set(initialActivityMs <= 0L)
        wakeGeneration.value = 0L
        _isScrolling.value = false
    }
}
