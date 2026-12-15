package com.infinityfe.app.display

import com.infinityfe.app.audio.MoveDirectionTone
import com.infinityfe.app.audio.PlayfulUiSoundSynthesizer
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.audio.resolveConsoleEntrySoundKind
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.ui.components.QuickControlItemId
import com.infinityfe.app.ui.screens.selectQuickResumeGames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HandheldConsoleOsExperienceTest {

    @Test
    fun dualDrawersAreMutuallyExclusiveAndRespectChildModeFiltering() {
        val coordinator = DualScreenCoordinator()
        assertFalse(coordinator.state.value.isPageDrawerOpen)
        assertFalse(coordinator.state.value.isQuickControlsOpen)

        // Open Left Page Drawer ([Select])
        coordinator.openPageDrawer()
        assertTrue(coordinator.state.value.isPageDrawerOpen)
        assertFalse(coordinator.state.value.isQuickControlsOpen)

        // Opening Right Quick Controls ([Start]) automatically closes Left Page Drawer
        coordinator.openQuickControls()
        assertFalse(coordinator.state.value.isPageDrawerOpen)
        assertTrue(coordinator.state.value.isQuickControlsOpen)

        // Opening Left Page Drawer again closes Right Quick Controls seamlessly
        coordinator.openPageDrawer()
        assertTrue(coordinator.state.value.isPageDrawerOpen)
        assertFalse(coordinator.state.value.isQuickControlsOpen)

        // Quick Controls items filter down cleanly in Child Mode
        val fullItems = QuickControlItemId.visibleItems(isChildModeActive = false)
        val kidItems = QuickControlItemId.visibleItems(isChildModeActive = true)
        assertEquals(8, fullItems.size)
        assertEquals(
            listOf(QuickControlItemId.BRIGHTNESS, QuickControlItemId.VOLUME, QuickControlItemId.DIM_SCREENS),
            kidItems
        )

        // Single-screen mode never exposes Top/Bottom sub-rows even when expanded flags are true
        val singleScreenExpanded = QuickControlItemId.visibleItems(
            isChildModeActive = false,
            isDualScreenActive = false,
            brightnessExpanded = true,
            volumeExpanded = true
        )
        assertEquals(fullItems, singleScreenExpanded)

        // Dual-screen mode expands Top & Bottom Brightness and Volume sub-sliders cleanly
        val dualExpanded = QuickControlItemId.visibleItems(
            isChildModeActive = false,
            isDualScreenActive = true,
            brightnessExpanded = true,
            volumeExpanded = true
        )
        assertEquals(12, dualExpanded.size)
        assertEquals(
            listOf(
                QuickControlItemId.BRIGHTNESS,
                QuickControlItemId.BRIGHTNESS_TOP,
                QuickControlItemId.BRIGHTNESS_BOTTOM,
                QuickControlItemId.VOLUME,
                QuickControlItemId.VOLUME_TOP,
                QuickControlItemId.VOLUME_BOTTOM
            ),
            dualExpanded.take(6)
        )

        // Coordinator syncs Both/Top/Bottom brightness & volume independently
        coordinator.setQuickBrightnessOverride(0.70f)
        assertEquals(0.70f, coordinator.state.value.quickBrightnessOverride ?: -1f, 0.001f)
        assertEquals(0.70f, coordinator.state.value.quickTopBrightnessOverride ?: -1f, 0.001f)
        assertEquals(0.70f, coordinator.state.value.quickBottomBrightnessOverride ?: -1f, 0.001f)
        coordinator.setQuickTopBrightnessOverride(0.90f)
        coordinator.setQuickBottomBrightnessOverride(0.30f)
        assertEquals(0.90f, coordinator.state.value.quickTopBrightnessOverride ?: -1f, 0.001f)
        assertEquals(0.30f, coordinator.state.value.quickBottomBrightnessOverride ?: -1f, 0.001f)
        assertEquals(0.60f, coordinator.state.value.quickBrightnessOverride ?: -1f, 0.001f)

        coordinator.setQuickSystemVolumePercent(80)
        assertEquals(80, coordinator.state.value.quickTopVolumePercent)
        assertEquals(80, coordinator.state.value.quickBottomVolumePercent)
        coordinator.setQuickTopVolumePercent(100)
        coordinator.setQuickBottomVolumePercent(40)
        assertEquals(100, coordinator.state.value.quickTopVolumePercent)
        assertEquals(40, coordinator.state.value.quickBottomVolumePercent)
        assertEquals(70, coordinator.state.value.quickSystemVolumePercent)

        // Closing Quick Controls clears the drawer cleanly
        coordinator.openQuickControls()
        assertTrue(coordinator.state.value.isQuickControlsOpen)
        coordinator.closeQuickControls()
        assertFalse(coordinator.state.value.isQuickControlsOpen)
    }

    @Test
    fun airySweepDefaultAndHandheldChimesSynthesizeCleanAudibleWavs() {
        assertEquals(UiSoundProfile.AIRY_SWEEP, AppSettings().uiSoundProfile)
        assertEquals(2, AppSettings().amoledSaverTimeoutMinutes)

        val airyWavs = listOf(
            PlayfulUiSoundSynthesizer.buildAirySweepDirectionalWav(MoveDirectionTone.UP),
            PlayfulUiSoundSynthesizer.buildAirySweepDirectionalWav(MoveDirectionTone.DOWN),
            PlayfulUiSoundSynthesizer.buildAirySweepDirectionalWav(MoveDirectionTone.LEFT),
            PlayfulUiSoundSynthesizer.buildAirySweepDirectionalWav(MoveDirectionTone.RIGHT),
            PlayfulUiSoundSynthesizer.buildAirySweepConfirmWav(),
            PlayfulUiSoundSynthesizer.buildAirySweepBackWav(),
            PlayfulUiSoundSynthesizer.buildAirySweepTabSwitchWav(brightForward = true),
            PlayfulUiSoundSynthesizer.buildAirySweepTabSwitchWav(brightForward = false),
            PlayfulUiSoundSynthesizer.buildAirySweepGameLaunchWav()
        )
        airyWavs.forEach { wav ->
            assertTrue("Expected valid PCM WAV header (> 44 bytes)", wav.size > 44)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            var peak = 0
            var i = 44
            while (i + 1 < wav.size) {
                val lo = wav[i].toInt() and 0xFF
                val hi = wav[i + 1].toInt()
                val sample = (hi shl 8) or lo
                peak = maxOf(peak, abs(sample))
                i += 2
            }
            assertTrue("Expected soft, audible non-clipping airy swoosh peak ($peak)", peak in 800..26_000)
        }
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildAirySweepConfirmWav().toList(),
            PlayfulUiSoundSynthesizer.buildSwitchCrispConfirmWav().toList()
        )

        val switchWavs = listOf(
            PlayfulUiSoundSynthesizer.buildSwitchCrispDirectionalClickWav(MoveDirectionTone.RIGHT),
            PlayfulUiSoundSynthesizer.buildSwitchCrispConfirmWav(),
            PlayfulUiSoundSynthesizer.buildSwitchCrispBackWav(),
            PlayfulUiSoundSynthesizer.buildSwitchCrispTabSwitchWav(brightForward = true),
            PlayfulUiSoundSynthesizer.buildSwitchCrispTabSwitchWav(brightForward = false),
            PlayfulUiSoundSynthesizer.buildSwitchCrispGameLaunchWav(),
            PlayfulUiSoundSynthesizer.buildBootWakeChimeWav(),
            PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_RETRO),
            PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_HANDHELD),
            PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_MODERN),
            PlayfulUiSoundSynthesizer.buildConsoleAlertPingWav()
        )
        switchWavs.forEach { wav ->
            assertTrue("Expected valid PCM WAV header (> 44 bytes)", wav.size > 44)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            var peak = 0
            var i = 44
            while (i + 1 < wav.size) {
                val lo = wav[i].toInt() and 0xFF
                val hi = wav[i + 1].toInt()
                val sample = (hi shl 8) or lo
                peak = maxOf(peak, abs(sample))
                i += 2
            }
            assertTrue("Expected audible non-clipping handheld chime peak ($peak)", peak in 1_000..30_000)
        }
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildSwitchCrispConfirmWav().toList(),
            PlayfulUiSoundSynthesizer.buildSteamMatteConfirmWav().toList()
        )

        // Console era entry sound mapping
        assertEquals(UiSoundKind.CONSOLE_ENTER_RETRO, resolveConsoleEntrySoundKind("snes"))
        assertEquals(UiSoundKind.CONSOLE_ENTER_RETRO, resolveConsoleEntrySoundKind("nes"))
        assertEquals(UiSoundKind.CONSOLE_ENTER_HANDHELD, resolveConsoleEntrySoundKind("gba"))
        assertEquals(UiSoundKind.CONSOLE_ENTER_HANDHELD, resolveConsoleEntrySoundKind("n3ds"))
        assertEquals(UiSoundKind.CONSOLE_ENTER_MODERN, resolveConsoleEntrySoundKind("ps2"))
        assertEquals(UiSoundKind.CONSOLE_ENTER_MODERN, resolveConsoleEntrySoundKind("switch"))
    }

    @Test
    fun hardwareAlertEvaluatorHandlesLowBatteryChargingThermalCooldownAndPlaytimeFormat() {
        val evaluator = ConsoleHardwareAlertEvaluator(thermalCooldownMs = 60_000L)

        // 1. First telemetry sample seeds baseline silently (no alert on cold launch)
        assertNull(
            evaluator.evaluate(
                DeviceTelemetry(batteryPercent = 40, isCharging = false, batteryTempCelsius = 34f),
                nowMs = 1_000L
            )
        )

        // 2. Dropping below 15% unplugged triggers Low Battery once
        val lowBatt = evaluator.evaluate(
            DeviceTelemetry(batteryPercent = 14, isCharging = false, batteryTempCelsius = 34f),
            nowMs = 5_000L
        )
        assertNotNull(lowBatt)
        assertEquals(ConsoleAlertKind.LOW_BATTERY, lowBatt?.kind)

        // Repeated low battery telemetry in same discharge cycle does NOT spam
        assertNull(
            evaluator.evaluate(
                DeviceTelemetry(batteryPercent = 12, isCharging = false, batteryTempCelsius = 34f),
                nowMs = 10_000L
            )
        )

        // 3. Plugging in charger emits Charging Connected and resets discharge cycle latch
        val charging = evaluator.evaluate(
            DeviceTelemetry(batteryPercent = 12, isCharging = true, batteryTempCelsius = 35f),
            nowMs = 15_000L
        )
        assertNotNull(charging)
        assertEquals(ConsoleAlertKind.CHARGING_CONNECTED, charging?.kind)

        // 4. Thermal spike >= 44C triggers Handheld Warm once per cooldown window
        val warm = evaluator.evaluate(
            DeviceTelemetry(batteryPercent = 20, isCharging = true, batteryTempCelsius = 45.2f),
            nowMs = 20_000L
        )
        assertNotNull(warm)
        assertEquals(ConsoleAlertKind.THERMAL_WARM, warm?.kind)

        // Within cooldown window -> suppressed
        assertNull(
            evaluator.evaluate(
                DeviceTelemetry(batteryPercent = 21, isCharging = true, batteryTempCelsius = 46.0f),
                nowMs = 50_000L
            )
        )

        // After cooldown window -> allowed again
        val warmAgain = evaluator.evaluate(
            DeviceTelemetry(batteryPercent = 22, isCharging = true, batteryTempCelsius = 45.5f),
            nowMs = 90_000L
        )
        assertEquals(ConsoleAlertKind.THERMAL_WARM, warmAgain?.kind)

        // Playtime return pill formatting
        assertEquals("+45s played", formatPlaytimeGainLabel(45L))
        assertEquals("+18 min played", formatPlaytimeGainLabel(18 * 60L))
        assertEquals("+1h played", formatPlaytimeGainLabel(3600L))
        assertEquals("+2h 15m played", formatPlaytimeGainLabel(2 * 3600L + 15 * 60L))
    }

    @Test
    fun focusTravelDirectionNonceAndQuickResumeSelectionWorkCorrectly() {
        val coordinator = DualScreenCoordinator()
        assertEquals(0, coordinator.state.value.focusMoveNonce)
        coordinator.recordFocusMoveDirection(FocusTravelDirection.RIGHT)
        assertEquals(FocusTravelDirection.RIGHT, coordinator.state.value.lastFocusMoveDirection)
        assertEquals(1, coordinator.state.value.focusMoveNonce)
        coordinator.recordFocusMoveDirection(FocusTravelDirection.DOWN)
        assertEquals(FocusTravelDirection.DOWN, coordinator.state.value.lastFocusMoveDirection)
        assertEquals(2, coordinator.state.value.focusMoveNonce)

        // Quick Resume picks only last 3 played games sorted by lastPlayedAt descending
        fun sampleGame(id: Long, title: String, lastPlayedAt: Long, playtime: Long = 0L) = GameEntity(
            id = id,
            platformId = "gba",
            uniqueKey = "gba:/roms/$id.gba",
            title = title,
            sortTitle = title,
            romPath = "/roms/$id.gba",
            fileName = "$id.gba",
            lastPlayedAt = lastPlayedAt,
            playtimeSeconds = playtime
        )

        val library = listOf(
            sampleGame(1L, "Unplayed A", 0L),
            sampleGame(2L, "Played Oldest", 1000L, 120L),
            sampleGame(3L, "Played Second", 3000L, 300L),
            sampleGame(4L, "Played Most Recent", 5000L, 600L),
            sampleGame(5L, "Played Third", 2000L, 200L),
            sampleGame(6L, "Unplayed B", 0L)
        )
        val resume = selectQuickResumeGames(library, limit = 3)
        assertEquals(listOf(4L, 3L, 5L), resume.map { it.id })
    }
}
