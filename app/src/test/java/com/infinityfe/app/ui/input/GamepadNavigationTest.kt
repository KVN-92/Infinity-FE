package com.infinityfe.app.ui.input

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.DisplayDescriptor
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.screens.SettingsDetailFocusRegistry
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadNavigationTest {

    @Test
    fun settingsTwoTierAndSubpageGamepadNavigationStepsCleanlyWithoutLeavingSettings() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)

        // Root: Sidebar focused across 6 sections
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.PREV_PLATFORM))
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // LEFT & BACK on sidebar do not leave Settings
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)

        // CONFIRM or RIGHT enters inline right-hand settings pane for DISPLAY
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)

        // Inside inline pane: STEPPER handles LEFT/RIGHT directly; ACTION + LEFT returns to sidebar
        coordinator.setSettingsDetailItemCount(4)
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(key = "mode", title = "Mode", kind = SettingsControlKind.STEPPER)
        )
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.settingsStepNonce)
        assertEquals(1, coordinator.state.value.settingsStepDelta)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(2, coordinator.state.value.settingsStepNonce)
        assertEquals(-1, coordinator.state.value.settingsStepDelta)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        // Move down to a sub-page card: RIGHT activates it, L1/R1 flips categories while staying focused right
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "disp_diag",
                title = "Connected Displays",
                kind = SettingsControlKind.ACTION,
                opensSubpage = true
            )
        )
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        // L1/R1 cycles categories directly while keeping right pane focused + preserving row index
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.selectedSettingsCategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.PREV_PLATFORM))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // Opening slide-in sub-page supports L1/R1 filter jumps and B pops back to parent inline row
        coordinator.selectSettingsSubcategory(SettingsSubcategory.DISPLAY_DIAGNOSTICS)
        assertEquals(SettingsSubcategory.DISPLAY_DIAGNOSTICS, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(1, coordinator.state.value.settingsJumpNonce)
        assertEquals(1, coordinator.state.value.settingsJumpDelta)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // Non-stepper LEFT returns cleanly to left sidebar (without overwriting remembered row 1)
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(key = "swap", title = "Swap", kind = SettingsControlKind.TOGGLE)
        )
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // Re-entering restores remembered index 1 even if sidebar set item count
        coordinator.setSettingsDetailItemCount(0)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun settingsImeGuardFocusMemoryAndSmartWrappingBehaveConsistently() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.CONTROLS)

        // Short menu (<= 5): wraps cleanly
        coordinator.setSettingsDetailItemCount(3)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // Long list (> 5): clamps at top & bottom boundaries
        coordinator.setSettingsDetailItemCount(8)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)
        repeat(10) { assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN)) }
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)

        // Active text edit IME guard swallows directional nav & closes keyboard on BACK without exiting menu
        coordinator.beginTextEdit("settings_romm_url")
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)
        assertEquals("settings_romm_url", coordinator.state.value.activeTextEditId)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertNull(coordinator.state.value.activeTextEditId)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        // Focus memory restores inline category row index across sidebar back and sub-page return
        coordinator.navigateSettingsBack()
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)

        coordinator.selectSettingsCategory(SettingsCategory.CONTROLS)
        coordinator.setSettingsDetailItemCount(8)
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)

        // Slide-in sub-page also remembers its own index separately
        coordinator.selectSettingsSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
        coordinator.setSettingsDetailItemCount(6)
        coordinator.moveSettingsDetailFocus(3)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)
        coordinator.navigateSettingsBack()
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.selectedSettingsCategory)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
        coordinator.setSettingsDetailItemCount(6)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun analogLtRtTriggersUseHysteresisNoRepeatAndDeduplicateDigitalTriggers() {
        val repeater = AnalogStickRepeater()

        // Pulling LT emits PREV_SECTION once
        assertEquals(
            GamepadAction.PREV_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.8f, rightTrigger = 0f, nowMs = 100L)
        )
        // Holding LT does NOT auto-repeat
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.9f, rightTrigger = 0f, nowMs = 350L)
        )
        // Digital L2 arriving within 250ms of analog LT is deduplicated
        assertFalse(repeater.shouldAcceptDigitalTrigger(GamepadAction.PREV_SECTION, nowMs = 200L))
        // Still inside hysteresis zone (> 0.25f): does not reset pressed latch
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.30f, rightTrigger = 0f, nowMs = 400L)
        )
        // Releasing LT <= 0.25f resets latch
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.10f, rightTrigger = 0f, nowMs = 450L)
        )
        // Pulling LT again fires once more
        assertEquals(
            GamepadAction.PREV_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.75f, rightTrigger = 0f, nowMs = 500L)
        )

        // Reverse direction: digital R2 accepted at t=1000ms suppresses analog RT at t=1100ms
        assertTrue(repeater.shouldAcceptDigitalTrigger(GamepadAction.NEXT_SECTION, nowMs = 1000L))
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.85f, nowMs = 1100L)
        )
        // Releasing and pulling RT past 250ms window emits NEXT_SECTION
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.0f, nowMs = 1200L)
        )
        assertEquals(
            GamepadAction.NEXT_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.9f, nowMs = 1300L)
        )
    }

    @Test
    fun settingsDetailFocusRegistryPreservesOrderUpdatesLambdasAndHandlesRemoval() {
        val registry = SettingsDetailFocusRegistry()
        val calls = mutableListOf<String>()

        // Register out of order
        registry.register("third", order = 30) { calls += "third" }
        registry.register("first", order = 10) { calls += "first" }
        registry.register("second", order = 20) { calls += "second-v1" }

        assertEquals(3, registry.itemCount)
        assertEquals(0, registry.indexOf("first"))
        assertEquals(1, registry.indexOf("second"))
        assertEquals(2, registry.indexOf("third"))
        val versionAfterInitial = registry.version

        // Updating action lambda for an existing key with the same order preserves order cleanly
        registry.register("second", order = 20) { calls += "second-v2" }
        assertEquals(versionAfterInitial, registry.version)
        assertEquals(3, registry.itemCount)
        assertTrue(registry.activate(1))
        assertEquals(listOf("second-v2"), calls)

        // Removing a dynamic item updates count and shifts subsequent indices
        registry.unregister("second")
        assertTrue(registry.version > versionAfterInitial)
        assertEquals(2, registry.itemCount)
        assertEquals(0, registry.indexOf("first"))
        assertEquals(-1, registry.indexOf("second"))
        assertEquals(1, registry.indexOf("third"))

        assertTrue(registry.activate(1))
        assertEquals(listOf("second-v2", "third"), calls)
        assertFalse(registry.activate(5))

        // Extended callbacks: step, secondary, options, and metadata tracking
        var stepperValue = 10
        var secondaryCount = 0
        var optionsCount = 0
        val sampleMeta = FocusedSettingsItemMeta(
            key = "deadzone",
            title = "Analog Deadzone",
            currentValue = "55%",
            kind = SettingsControlKind.STEPPER,
            secondaryLabel = "Reset",
            optionsLabel = "More"
        )
        registry.register(
            key = "deadzone",
            order = 40,
            meta = sampleMeta,
            onStep = { delta -> stepperValue += delta },
            onSecondary = { secondaryCount++ },
            onOptions = { optionsCount++ },
            action = { calls += "deadzone" }
        )
        assertEquals(sampleMeta, registry.metaAt(2))
        assertTrue(registry.step(2, -1))
        assertEquals(9, stepperValue)
        assertTrue(registry.secondary(2))
        assertEquals(1, secondaryCount)
        assertTrue(registry.options(2))
        assertEquals(1, optionsCount)
    }

    @Test
    fun mapKeyCodeSwapsABWithoutAlteringSystemKeys() {
        assertEquals(GamepadAction.CONFIRM, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_A, swapConfirmBack = false))
        assertEquals(GamepadAction.BACK, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_B, swapConfirmBack = false))

        assertEquals(GamepadAction.BACK, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_A, swapConfirmBack = true))
        assertEquals(GamepadAction.CONFIRM, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_B, swapConfirmBack = true))

        // Android system BACK, ENTER, and DPAD_CENTER must remain unchanged regardless of swap setting
        assertEquals(GamepadAction.BACK, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BACK, swapConfirmBack = true))
        assertEquals(GamepadAction.CONFIRM, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_ENTER, swapConfirmBack = true))
        assertEquals(GamepadAction.CONFIRM, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_DPAD_CENTER, swapConfirmBack = true))
        assertEquals(GamepadAction.TOGGLE_APP_DRAWER, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_SELECT))
    }

    @Test
    fun analogStickRepeaterSetDeadzoneClampsAndUpdatesThreshold() {
        val repeater = AnalogStickRepeater()
        assertEquals(0.55f, repeater.currentDeadzone(), 0.0001f)

        repeater.setDeadzone(0.05f)
        assertEquals(AnalogStickRepeater.MIN_DEADZONE, repeater.currentDeadzone(), 0.0001f)

        repeater.setDeadzone(0.99f)
        assertEquals(AnalogStickRepeater.MAX_DEADZONE, repeater.currentDeadzone(), 0.0001f)

        repeater.setDeadzone(0.75f)
        assertNull(repeater.evaluateAxes(0.60f, 0f, 0f, 0f, 0f, 0f, nowMs = 100L))
        assertEquals(GamepadAction.RIGHT, repeater.evaluateAxes(0.80f, 0f, 0f, 0f, 0f, 0f, nowMs = 200L))

        // Center stick, tighten deadzone to 0.35f, and confirm moderate tilt activates
        assertNull(repeater.evaluateAxes(0f, 0f, 0f, 0f, 0f, 0f, nowMs = 300L))
        repeater.setDeadzone(0.35f)
        assertEquals(GamepadAction.RIGHT, repeater.evaluateAxes(0.42f, 0f, 0f, 0f, 0f, 0f, nowMs = 400L))
    }

    @Test
    fun controllerButtonYHoldTrackerTracks2sSwapProgressAndShortPressDistinction() {
        val tracker = ControllerButtonYHoldTracker(holdDurationMs = 2000L)
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(1000L), 0.0001f)
        assertEquals(ButtonYReleaseOutcome.NONE, tracker.onUp())

        // Short press (< 2000ms) yields SHORT_PRESS_DETAILS on release
        assertTrue(tracker.onDown(1000L))
        assertFalse(tracker.onDown(1100L)) // repeat down ignored while held
        assertTrue(tracker.isHolding())
        assertEquals(0.5f, tracker.progress(2000L), 0.0001f)
        assertFalse(tracker.pollSwapReady(2999L))
        assertEquals(ButtonYReleaseOutcome.SHORT_PRESS_DETAILS, tracker.onUp())
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(3100L), 0.0001f)

        // Full 2000ms hold triggers swap exactly once, then returns SWAPPED_ALREADY on release
        assertTrue(tracker.onDown(5000L))
        assertEquals(1f, tracker.progress(7200L), 0.0001f)
        assertTrue(tracker.pollSwapReady(7000L))
        assertFalse(tracker.pollSwapReady(7500L))
        assertEquals(ButtonYReleaseOutcome.SWAPPED_ALREADY, tracker.onUp())

        // cancel() clears pending hold cleanly without triggering short press
        assertTrue(tracker.onDown(8000L))
        tracker.cancel()
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(8500L), 0.0001f)
        assertEquals(ButtonYReleaseOutcome.NONE, tracker.onUp())
    }

    @Test
    fun dualScreenSwapProgressAndContextPromptsActivateInPortraitTestAndHardwareDual() {
        val coordinator = DualScreenCoordinator()
        coordinator.setYHoldProgress(0.65f)
        assertEquals(0.65f, coordinator.state.value.yHoldProgress, 0.0001f)
        coordinator.setYHoldProgress(1.5f)
        assertEquals(1f, coordinator.state.value.yHoldProgress, 0.0001f)
        coordinator.setYHoldProgress(-0.2f)
        assertEquals(0f, coordinator.state.value.yHoldProgress, 0.0001f)

        // Single-screen landscape mode omits Hold Y/X -> Swap Screens
        val singleState = InfinityUiState(
            settings = AppSettings(screenMode = ScreenMode.FORCE_SINGLE),
            coordinator = coordinator.state.value
        )
        assertFalse(singleState.isVerticalTestActive)
        assertFalse(singleState.isDualSimulatedOrActive)
        assertFalse(contextButtonPromptsFor(singleState).any { it.label == "Swap Screens" })

        // AUTO_DUAL on a 1-display phone in landscape falls back cleanly to Single Screen
        val landscapeSinglePhoneDualPref = InfinityUiState(
            settings = AppSettings(screenMode = ScreenMode.AUTO_DUAL),
            coordinator = coordinator.state.value,
            topology = DisplayTopology(
                primaryDisplay = DisplayDescriptor(0, "Phone", 2400, 1080, 120f, 420, isDefault = true, isPresentation = false),
                secondaryDisplay = null
            )
        )
        assertFalse(landscapeSinglePhoneDualPref.isDualScreenActive)
        assertFalse(landscapeSinglePhoneDualPref.isVerticalTestActive)
        assertFalse(landscapeSinglePhoneDualPref.isDualSimulatedOrActive)
        assertFalse(contextButtonPromptsFor(landscapeSinglePhoneDualPref).any { it.label == "Swap Screens" })

        // Portrait orientation ALWAYS enables dual-screen testing mode, even when Single Screen is selected
        coordinator.setPortraitTestMode(true)
        val portraitXbox = InfinityUiState(
            settings = AppSettings(
                screenMode = ScreenMode.FORCE_SINGLE,
                buttonGlyphStyle = ButtonGlyphStyle.XBOX
            ),
            coordinator = coordinator.state.value
        )
        assertTrue(portraitXbox.isVerticalTestActive)
        assertTrue(portraitXbox.isDualSimulatedOrActive)
        assertFalse(portraitXbox.isDualScreenActive)
        assertTrue(contextButtonPromptsFor(portraitXbox).any { it.key == "Hold Y" && it.label == "Swap Screens" })

        val portraitNintendo = InfinityUiState(
            settings = AppSettings(
                screenMode = ScreenMode.FORCE_SINGLE,
                buttonGlyphStyle = ButtonGlyphStyle.NINTENDO
            ),
            coordinator = coordinator.state.value
        )
        assertTrue(contextButtonPromptsFor(portraitNintendo).any { it.key == "Hold X" && it.label == "Swap Screens" })
        coordinator.setPortraitTestMode(false)

        // Connected dual-screen hardware in landscape with AUTO_DUAL activates Dual Screen & Swap prompt
        val dualState = InfinityUiState(
            settings = AppSettings(screenMode = ScreenMode.AUTO_DUAL),
            coordinator = coordinator.state.value,
            topology = DisplayTopology(
                primaryDisplay = DisplayDescriptor(0, "Top", 1920, 1080, 120f, 369, isDefault = true, isPresentation = false),
                secondaryDisplay = DisplayDescriptor(1, "Bottom", 1240, 1080, 60f, 369, isDefault = false, isPresentation = true)
            )
        )
        assertTrue(dualState.isDualScreenActive)
        assertTrue(dualState.isDualSimulatedOrActive)
        assertTrue(contextButtonPromptsFor(dualState).any { it.key == "Hold Y" && it.label == "Swap Screens" })
    }

    @Test
    fun progressiveRepeatCurveAndKeyHoldRepeatTrackerAccelerateAndResetCleanly() {
        assertEquals(ProgressiveRepeatCurve.INITIAL_HOLD_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(0))
        assertEquals(ProgressiveRepeatCurve.FAST_STAGE_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(1))
        assertEquals(ProgressiveRepeatCurve.FAST_STAGE_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(4))
        assertEquals(ProgressiveRepeatCurve.ACCEL_STAGE_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(5))
        assertEquals(ProgressiveRepeatCurve.ACCEL_STAGE_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(10))
        assertEquals(ProgressiveRepeatCurve.TURBO_STAGE_DELAY_MS, ProgressiveRepeatCurve.delayAfterStep(11))

        val tracker = KeyHoldRepeatTracker()
        val downCode = android.view.KeyEvent.KEYCODE_DPAD_DOWN
        val upCode = android.view.KeyEvent.KEYCODE_DPAD_UP
        val confirmCode = android.view.KeyEvent.KEYCODE_BUTTON_A

        // Non-repeatable action does not start hold
        assertFalse(tracker.startHold(confirmCode, GamepadAction.CONFIRM))
        assertNull(tracker.nextRepeatDelayMs(confirmCode))

        // Start DPAD_DOWN hold -> initial delay, then steps ramp through curve
        assertTrue(tracker.startHold(downCode, GamepadAction.DOWN))
        assertFalse(tracker.startHold(downCode, GamepadAction.DOWN))
        assertEquals(ProgressiveRepeatCurve.INITIAL_HOLD_DELAY_MS, tracker.nextRepeatDelayMs(downCode))
        assertEquals(GamepadAction.DOWN, tracker.advanceRepeat(downCode))
        assertEquals(ProgressiveRepeatCurve.FAST_STAGE_DELAY_MS, tracker.nextRepeatDelayMs(downCode))
        repeat(4) { assertEquals(GamepadAction.DOWN, tracker.advanceRepeat(downCode)) }
        assertEquals(ProgressiveRepeatCurve.ACCEL_STAGE_DELAY_MS, tracker.nextRepeatDelayMs(downCode))
        repeat(6) { assertEquals(GamepadAction.DOWN, tracker.advanceRepeat(downCode)) }
        assertEquals(ProgressiveRepeatCurve.TURBO_STAGE_DELAY_MS, tracker.nextRepeatDelayMs(downCode))

        // Switching direction resets completed steps back to step 0
        assertTrue(tracker.startHold(upCode, GamepadAction.UP))
        assertEquals(0, tracker.currentStepCount())
        assertEquals(ProgressiveRepeatCurve.INITIAL_HOLD_DELAY_MS, tracker.nextRepeatDelayMs(upCode))
        assertNull(tracker.advanceRepeat(downCode))

        // Releasing wrong key keeps hold; releasing active key clears
        assertFalse(tracker.release(downCode))
        assertTrue(tracker.release(upCode))
        assertNull(tracker.currentAction())
    }

    @Test
    fun analogStickRepeaterAcceleratesHeldAxisAndPollsSteadyHold() {
        val repeater = AnalogStickRepeater()

        // First cross emits immediately at t=0
        assertEquals(GamepadAction.RIGHT, repeater.evaluateAxes(0f, 0f, stickX = 0.9f, stickY = 0f, nowMs = 0L))
        // Before 210ms initial hold delay, pollHeldAction does not fire
        assertNull(repeater.pollHeldAction(nowMs = 150L))
        // At 210ms, initial hold repeat fires (step becomes 1 -> fast stage 110ms)
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = 210L))
        assertNull(repeater.pollHeldAction(nowMs = 300L))
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = 320L))

        // Reach turbo stage after enough steps
        var t = 320L
        repeat(10) {
            t += 120L
            assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = t))
        }
        // Now in turbo stage (42ms)
        assertNull(repeater.pollHeldAction(nowMs = t + 30L))
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = t + 42L))

        // Reversing direction resets delay back to instant tap + 210ms initial hold
        t += 50L
        assertEquals(GamepadAction.LEFT, repeater.evaluateAxes(0f, 0f, stickX = -0.9f, stickY = 0f, nowMs = t))
        assertNull(repeater.pollHeldAction(nowMs = t + 100L))
        assertEquals(GamepadAction.LEFT, repeater.pollHeldAction(nowMs = t + 210L))
    }

    @Test
    fun emulatorManagerGrid2DNavigationAndRowEdgeStopping() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.MANAGE_ALL_EMULATORS)
        coordinator.setSettingsDetailItemCount(8)

        // 4-column layout with 2 rows:
        // row 1: items 0, 1, 2, 3 (col 0, 1, 2, 3)
        // row 2: items 4, 5, 6, 7 (col 0, 1, 2, 3)
        val positions = mapOf(
            0 to Pair(1, 0),
            1 to Pair(1, 1),
            2 to Pair(1, 2),
            3 to Pair(1, 3),
            4 to Pair(2, 0),
            5 to Pair(2, 1),
            6 to Pair(2, 2),
            7 to Pair(2, 3)
        )
        coordinator.setSettingsGridPositions(positions)

        // Start at item 0 (row 1, col 0)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // LEFT at edge of row stops (remains at item 0)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // RIGHT moves horizontally within the same row
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // DOWN moves straight down into same column in next row: (row 2, col 1) -> item 5 (NO ZIGZAG)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(5, coordinator.state.value.focusedSettingsItemIndex)

        // UP moves straight up to previous row, same column: (row 1, col 1) -> item 1
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // Move to right edge: items 2, 3
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // RIGHT at edge of row stops at the edge (no wrap to item 4)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // DOWN from right edge moves straight down into col 3 of row 2 -> item 7
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)

        // L1/R1 trigger scope jumps for Show All toggle
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(1, coordinator.state.value.settingsJumpNonce)
    }
}
