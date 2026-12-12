package com.infinityfe.app.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerOptimizationTest {

    @Test
    fun selectPreferred60HzDisplayModePicks60HzAtNativeResolutionOver120Hz() {
        val thorModes = listOf(
            DisplayModeCandidate(modeId = 1, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 120.0f),
            DisplayModeCandidate(modeId = 2, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 60.0f),
            DisplayModeCandidate(modeId = 3, physicalWidth = 1280, physicalHeight = 720, refreshRateHz = 60.0f)
        )
        assertEquals(
            2,
            selectPreferred60HzDisplayModeId(
                modes = thorModes,
                currentWidth = 1920,
                currentHeight = 1080
            )
        )

        val fractionalModes = listOf(
            DisplayModeCandidate(modeId = 10, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 119.88f),
            DisplayModeCandidate(modeId = 11, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 59.94f)
        )
        assertEquals(
            11,
            selectPreferred60HzDisplayModeId(
                modes = fractionalModes,
                currentWidth = 1920,
                currentHeight = 1080
            )
        )

        val highOnlyModes = listOf(
            DisplayModeCandidate(modeId = 20, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 90.0f),
            DisplayModeCandidate(modeId = 21, physicalWidth = 1920, physicalHeight = 1080, refreshRateHz = 120.0f)
        )
        assertEquals(
            20,
            selectPreferred60HzDisplayModeId(
                modes = highOnlyModes,
                currentWidth = 1920,
                currentHeight = 1080
            )
        )

        assertNull(selectPreferred60HzDisplayModeId(emptyList(), 1920, 1080))
    }

    @Test
    fun telemetryQuantizationAndHudProjectionSuppressSubtleNoise() {
        assertEquals(0L, quantizeRamMb(0L))
        assertEquals(512L, quantizeRamMb(500L, bucketMb = 64L))
        assertEquals(512L, quantizeRamMb(520L, bucketMb = 64L))
        assertEquals(576L, quantizeRamMb(550L, bucketMb = 64L))

        assertEquals(0f, quantizeBatteryTempC(0), 0.001f)
        assertEquals(36.5f, quantizeBatteryTempC(364), 0.001f)
        assertEquals(36.5f, quantizeBatteryTempC(366), 0.001f)
        assertEquals(37.0f, quantizeBatteryTempC(368), 0.001f)

        val full = DeviceTelemetry(
            batteryPercent = 82,
            isCharging = true,
            batteryTempCelsius = 41.5f,
            ramUsedMb = 4096L,
            ramTotalMb = 8192L,
            isWifiConnected = true,
            clockText = "18:45"
        )
        val hud = full.hudOnlyProjection()
        assertEquals(82, hud.batteryPercent)
        assertTrue(hud.isCharging)
        assertTrue(hud.isWifiConnected)
        assertEquals("18:45", hud.clockText)
        assertEquals(0f, hud.batteryTempCelsius, 0.001f)
        assertEquals(0L, hud.ramUsedMb)
        assertEquals(0L, hud.ramTotalMb)
    }

    @Test
    fun userInteractionThrottleYieldsDuringScrollAndSettleWindow() {
        UserInteractionThrottle.resetForTest()
        assertFalse(UserInteractionThrottle.isYieldRequested(nowMs = 1_000L))

        UserInteractionThrottle.onScrollStart(nowMs = 1_000L)
        assertTrue(UserInteractionThrottle.isScrolling.value)
        assertTrue(UserInteractionThrottle.isYieldRequested(nowMs = 2_500L))

        UserInteractionThrottle.onScrollEnd(nowMs = 3_000L)
        assertFalse(UserInteractionThrottle.isScrolling.value)
        assertTrue(UserInteractionThrottle.isYieldRequested(nowMs = 3_300L, settleWindowMs = 700L))
        assertFalse(UserInteractionThrottle.isYieldRequested(nowMs = 3_750L, settleWindowMs = 700L))

        UserInteractionThrottle.markNavigationBurst(nowMs = 5_000L)
        assertTrue(UserInteractionThrottle.isYieldRequested(nowMs = 5_200L, settleWindowMs = 700L))
        assertFalse(UserInteractionThrottle.isYieldRequested(nowMs = 5_800L, settleWindowMs = 700L))

        UserInteractionThrottle.resetForTest()
    }
}
