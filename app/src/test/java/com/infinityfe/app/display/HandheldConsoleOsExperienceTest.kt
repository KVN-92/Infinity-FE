package com.infinityfe.app.display

import com.infinityfe.app.computeBottomScreenDimVeilAlpha
import com.infinityfe.app.audio.MoveDirectionTone
import com.infinityfe.app.audio.PlayfulUiSoundSynthesizer
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.audio.resolveConsoleEntrySoundKind
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.components.FOLDER_HOVER_ANIMATION_DELAY_MS
import com.infinityfe.app.ui.components.QuickControlItemId
import com.infinityfe.app.ui.components.formatConsoleCompanyLabel
import com.infinityfe.app.ui.components.formatConsoleMetaLine
import com.infinityfe.app.ui.components.formatHudClockText
import com.infinityfe.app.ui.screens.selectQuickResumeGames
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.QuickSliderHoldAccelerator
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
        coordinator.setQuickBottomBrightnessOverride(0.0f)
        assertEquals(0.90f, coordinator.state.value.quickTopBrightnessOverride ?: -1f, 0.001f)
        assertEquals(0.0f, coordinator.state.value.quickBottomBrightnessOverride ?: -1f, 0.001f)
        // Adjusting Top/Bottom independently must not alter the Both override or each other
        assertEquals(0.70f, coordinator.state.value.quickBrightnessOverride ?: -1f, 0.001f)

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
    fun subtleTickDefaultAndHandheldChimesSynthesizeCleanAudibleWavs() {
        assertEquals(UiSoundProfile.SUBTLE_TICK, AppSettings().uiSoundProfile)
        assertEquals(2, AppSettings().amoledSaverTimeoutMinutes)
        assertFalse(AppSettings().use24HourClock)

        val subtleTickWavs = listOf(
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.DOWN),
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.LEFT),
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.RIGHT),
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.UP),
            PlayfulUiSoundSynthesizer.buildSubtleTickConfirmWav(),
            PlayfulUiSoundSynthesizer.buildSubtleTickBackWav(),
            PlayfulUiSoundSynthesizer.buildSubtleTickTabSwitchWav(brightForward = true),
            PlayfulUiSoundSynthesizer.buildSubtleTickTabSwitchWav(brightForward = false),
            PlayfulUiSoundSynthesizer.buildSubtleTickGameLaunchWav()
        )
        subtleTickWavs.forEach { wav ->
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
            assertTrue("Expected crisp subtle watch-tick peak ($peak)", peak in 600..26_000)
        }
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.DOWN).toList(),
            PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(MoveDirectionTone.UP).toList()
        )
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildSubtleTickConfirmWav().toList(),
            PlayfulUiSoundSynthesizer.buildSubtleTickBackWav().toList()
        )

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

    @Test
    fun quickSliderRampBottomVeilClockFormatHakuXAndWizardNavigationBehaveAccurately() {
        // 1. D-pad Quick Controls ramp: 1 -> 1 -> 2 -> 3 -> 5, resetting after release or direction/slider change
        val ramp = QuickSliderHoldAccelerator(resetGapMs = 320L)
        assertEquals(1, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_000L))
        assertEquals(1, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_120L))
        assertEquals(2, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_240L))
        assertEquals(3, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_360L))
        assertEquals(5, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_480L))
        assertEquals(5, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, +1, 1_600L))
        // Direction reversal resets to 1%
        assertEquals(1, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, -1, 1_700L))
        // Release gap (>320ms) resets to 1%
        assertEquals(1, ramp.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, -1, 2_200L))
        // Switching sliders resets to 1%
        assertEquals(1, ramp.nextStepPercent(QuickControlItemId.VOLUME_BOTTOM, -1, 2_280L))

        // 2. Bottom screen OLED dim veil alpha maps cleanly from 1.0 -> 0f down to 0.0 -> 0.88f
        assertEquals(0f, computeBottomScreenDimVeilAlpha(null), 0.0001f)
        assertEquals(0f, computeBottomScreenDimVeilAlpha(1.0f), 0.0001f)
        assertEquals(0.88f, computeBottomScreenDimVeilAlpha(0.0f), 0.001f)
        assertTrue(computeBottomScreenDimVeilAlpha(0.30f) > computeBottomScreenDimVeilAlpha(0.70f))

        // 3. 12-hour default vs 24-hour HUD clock formatting
        assertEquals("12:05 AM", formatHudClockText("00:05", use24HourClock = false))
        assertEquals("9:15 AM", formatHudClockText("09:15", use24HourClock = false))
        assertEquals("12:00 PM", formatHudClockText("12:00", use24HourClock = false))
        assertEquals("2:30 PM", formatHudClockText("14:30", use24HourClock = false))
        assertEquals("14:30", formatHudClockText("14:30", use24HourClock = true))
        assertEquals("", formatHudClockText("", use24HourClock = false))

        // 4. hakuX is Original Xbox only and hidden in picker until installed
        val hakux = EmulatorCatalog.findById("hakux", emptyList())
        assertNotNull(hakux)
        assertTrue(hakux!!.onlyShowWhenInstalled)
        assertEquals(setOf("xbox"), hakux.supportedPlatformIds)
        val uninstalledOptions = buildGroupedEmulatorOptions(
            platformId = "xbox",
            customEmulators = emptyList(),
            installedPackages = emptySet()
        )
        assertFalse(uninstalledOptions.flatItems.any { it.profile.id == "hakux" })
        val installedOptions = buildGroupedEmulatorOptions(
            platformId = "xbox",
            customEmulators = emptyList(),
            installedPackages = setOf(hakux.packageName)
        )
        assertTrue(installedOptions.flatItems.any { it.profile.id == "hakux" && it.isInstalled })

        // 5. Console folder hover delay (0.3s) + company name & Year | Total Games formatting
        assertEquals(300L, FOLDER_HOVER_ANIMATION_DELAY_MS)
        val samplePlatform = ConsoleTileInfo(
            id = "ps2",
            displayName = "PlayStation 2",
            shortName = "PS2",
            manufacturer = "Sony",
            releaseYear = 2000,
            accentHex = "#3B82F6",
            gameCount = 12,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            kind = ConsoleTileKind.ROM_PLATFORM
        )
        assertEquals("SONY", formatConsoleCompanyLabel(samplePlatform))
        assertEquals("2000 | 12 games", formatConsoleMetaLine(samplePlatform))

        // 6. Setup Wizard Final Step return flag & Step 4 non-skipping vertical navigation
        val coordinator = DualScreenCoordinator()
        coordinator.setWizardStep(8)
        assertFalse(coordinator.state.value.setupWizard.returnToFinalStepAfterBack)
        coordinator.setWizardStep(4)
        assertTrue(coordinator.state.value.setupWizard.returnToFinalStepAfterBack)
        // Simulate Step 4 grid: row 0 = Primary Folder (idx 0, 1), row 1 = Optional Folder (idx 2, 3), row 2 = Artwork (idx 4, 5)
        coordinator.setWizardLayout(
            itemCount = 6,
            gridPositions = mapOf(
                0 to (0 to 0), 1 to (0 to 1),
                2 to (1 to 0), 3 to (1 to 1),
                4 to (2 to 0), 5 to (2 to 1)
            )
        )
        coordinator.setWizardFocusedIndex(1) // Primary Folder -> Pick Folder
        coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
        assertEquals("Down from Primary Pick Folder must land on Optional Folder row (not skip it)", 3, coordinator.state.value.setupWizard.focusedIndex)
    }
}
