package com.infinityfe.app.display

import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.withScreenModeAndroidArt
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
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

    @Test
    fun userInteractionThrottleEnforces20SecondIdleSleepAndInstantWake() {
        UserInteractionThrottle.resetForTest(initialActivityMs = 1_000L)
        assertTrue(UserInteractionThrottle.isUserActive(nowMs = 1_000L))
        assertTrue(UserInteractionThrottle.isUserActive(nowMs = 20_999L))
        assertFalse(UserInteractionThrottle.isUserActive(nowMs = 21_000L))

        // General touch/button activity wakes idle state immediately without triggering a 700ms background yield
        UserInteractionThrottle.markUserActivity(nowMs = 25_000L)
        assertTrue(UserInteractionThrottle.isUserActive(nowMs = 25_000L))
        assertFalse(UserInteractionThrottle.isYieldRequested(nowMs = 25_050L))

        // Active scrolling keeps the user active even across long drags
        UserInteractionThrottle.onScrollStart(nowMs = 26_000L)
        assertTrue(UserInteractionThrottle.isUserActive(nowMs = 60_000L))
        UserInteractionThrottle.onScrollEnd(nowMs = 60_000L)
        assertTrue(UserInteractionThrottle.isUserActive(nowMs = 79_999L))
        assertFalse(UserInteractionThrottle.isUserActive(nowMs = 80_000L))

        UserInteractionThrottle.resetForTest()
    }

    @Test
    fun observeUserActiveTransitionsToFalseAfterTimeoutAndWakesImmediately() = runBlocking {
        var fakeNow = 10_000L
        UserInteractionThrottle.resetForTest(initialActivityMs = fakeNow)

        val emissions = mutableListOf<Boolean>()
        val job = launch {
            UserInteractionThrottle.observeUserActive(
                idleTimeoutMs = 20_000L,
                clockMs = { fakeNow },
                sleepFn = { ms ->
                    fakeNow += ms
                    yield()
                }
            ).collect { active ->
                emissions += active
            }
        }

        repeat(6) { yield() }
        assertEquals(listOf(true, false), emissions)

        // Waking from latched idle state emits true immediately
        fakeNow = 35_000L
        UserInteractionThrottle.markUserActivity(nowMs = fakeNow)
        repeat(6) { yield() }
        // Advance through the next 20s sleep cycle as well
        assertEquals(listOf(true, false, true, false), emissions)

        job.cancel()
        UserInteractionThrottle.resetForTest()
    }

    @Test
    fun withScreenModeAndroidArtCachesAndroidSilhouetteWithoutMutatingOtherConsoles() {
        val snes = ConsoleTileInfo(
            id = "snes",
            displayName = "Super Nintendo",
            shortName = "SNES",
            manufacturer = "Nintendo",
            releaseYear = 1990,
            accentHex = "#A855F7",
            gameCount = 12,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList()
        )
        val androidTile = ConsoleTileInfo(
            id = ANDROID_APPS_PLATFORM_ID,
            displayName = "Android Games",
            shortName = "GAMES",
            manufacturer = "Android",
            releaseYear = 2026,
            accentHex = "#22C55E",
            gameCount = 4,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            kind = ConsoleTileKind.ANDROID_GAMES
        )

        val singleArt = androidTile.withScreenModeAndroidArt(ScreenMode.FORCE_SINGLE)
        val dualArt = singleArt.withScreenModeAndroidArt(ScreenMode.AUTO_DUAL)
        val untouchedSnes = snes.withScreenModeAndroidArt(ScreenMode.FORCE_SINGLE)

        assertEquals("android_odin3", singleArt.silhouetteId)
        assertEquals(ANDROID_APPS_PLATFORM_ID, dualArt.silhouetteId)
        assertTrue(snes === untouchedSnes)
    }
}

