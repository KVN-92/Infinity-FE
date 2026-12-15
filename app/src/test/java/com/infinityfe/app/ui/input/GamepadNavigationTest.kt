package com.infinityfe.app.ui.input

import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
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
import com.infinityfe.app.ui.components.shouldSyncSelectionFromPagerSettle
import com.infinityfe.app.ui.screens.SettingsDetailFocusRegistry
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadNavigationTest {

    @Test
    fun settingsDirectSevenTabAndDrillSubpageGamepadNavigationStepsCleanlyWithoutLeavingSettings() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)

        // Root: Level 1 Settings vertical Left Category Rail (7 categories: LIBRARY..SYSTEM)
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)

        // UP/LEFT at top of rail stays on LIBRARY and marks boundary bump
        ControllerFeedback.consumeBoundaryBump()
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)
        assertTrue(ControllerFeedback.consumeBoundaryBump())

        ControllerFeedback.consumeBoundaryBump()
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)
        assertTrue(ControllerFeedback.consumeBoundaryBump())

        // DOWN steps cleanly along the 7-tab rail: LIBRARY -> EMULATORS -> DISPLAY -> SOUND_AND_CONTROLS -> FAMILY -> ONLINE -> SYSTEM
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.SOUND_AND_CONTROLS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // L1/R1 are inactive on Level 1 Left Category Rail
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.PREV_PLATFORM))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // BACK on Level 1 rail does not leave Settings
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)

        // RIGHT from rail enters the Right Detail Pane directly into DISPLAY_TAB (zero intermediate subpage cards!)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.DISPLAY_TAB, coordinator.state.value.selectedSettingsSubcategory)

        // BACK from primary tab returns focus cleanly to the Left Category Rail
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // CONFIRM also enters DISPLAY_TAB directly and activates focused item once inside
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.DISPLAY_TAB, coordinator.state.value.selectedSettingsSubcategory)
        coordinator.setSettingsDetailItemCount(6)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        // Tab WITHOUT scope jump ignores L1/R1 when not on a stepper
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(0, coordinator.state.value.settingsJumpNonce)

        // Tab WITH filter scope jump (EMULATORS_TAB) triggers L1/R1 filter jump and B returns to Rail
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        assertEquals(SettingsSubcategory.EMULATORS_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(1, coordinator.state.value.settingsJumpNonce)
        assertEquals(1, coordinator.state.value.settingsJumpDelta)

        // Drill-down hub (SYSTEM_PERMISSIONS under SYSTEM): first BACK returns to SYSTEM_TAB, second BACK returns to Rail
        coordinator.selectSettingsCategory(SettingsCategory.SYSTEM)
        coordinator.setSettingsDetailItemCount(8)
        coordinator.moveSettingsDetailFocus(2)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_PERMISSIONS)
        assertEquals(SettingsSubcategory.SYSTEM_PERMISSIONS, coordinator.state.value.selectedSettingsSubcategory)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.focusedSettingsCategory)

        // Global [Y] Settings search jumps straight to matching tab or drill-down hub
        coordinator.openSettingsSearch()
        assertTrue(coordinator.state.value.isSettingsSearchOpen)
        coordinator.setSettingsSearchQuery("dock")
        val searchMatches = SettingsSubcategory.search(coordinator.state.value.settingsSearchQuery)
        assertTrue(searchMatches.isNotEmpty())
        coordinator.jumpToSettingsSearchSubcategory(SettingsSubcategory.DISPLAY_TAB)
        assertFalse(coordinator.state.value.isSettingsSearchOpen)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.DISPLAY_TAB, coordinator.state.value.selectedSettingsSubcategory)

        // Re-entering SYSTEM restores remembered row index 2
        coordinator.focusSettingsCategory(SettingsCategory.SYSTEM)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsSubcategory.SYSTEM_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun settingsImeGuardFocusMemoryAndSmartWrappingBehaveConsistently() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_TAB)

        // Short menu (<= 5): clamps cleanly at boundaries and records a dead-end boundary bump
        coordinator.setSettingsDetailItemCount(3)
        ControllerFeedback.consumeBoundaryBump()
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(ControllerFeedback.consumeBoundaryBump())
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        ControllerFeedback.consumeBoundaryBump()
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(ControllerFeedback.consumeBoundaryBump())
        coordinator.focusSettingsDetailItem(0)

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

        // Focus memory restores primary tab row index across back navigation to rail
        coordinator.navigateSettingsBack()
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.focusedSettingsCategory)

        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_TAB)
        coordinator.setSettingsDetailItemCount(8)
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)

        // Drill-down sub-page also remembers its own index separately
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_BACKUPS)
        coordinator.setSettingsDetailItemCount(6)
        coordinator.moveSettingsDetailFocus(3)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)
        coordinator.navigateSettingsBack()
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_TAB, coordinator.state.value.selectedSettingsSubcategory)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_BACKUPS)
        coordinator.setSettingsDetailItemCount(6)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun analogLtRtTriggersUseHysteresisNoRepeatAndDeduplicateDigitalTriggers() {
        val repeater = AnalogStickRepeater(triggerGate = SharedTriggerDebounceGate())

        // Pulling LT >= 0.65f emits PREV_SECTION once
        assertEquals(
            GamepadAction.PREV_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.8f, rightTrigger = 0f, nowMs = 100L)
        )
        // Holding LT does NOT auto-repeat
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.9f, rightTrigger = 0f, nowMs = 350L)
        )
        // Digital L2 arriving while LT is latched/in 400ms cooldown is deduplicated
        assertFalse(repeater.shouldAcceptDigitalTrigger(GamepadAction.PREV_SECTION, nowMs = 200L))
        // Still inside hysteresis zone (> 0.15f): does not reset pressed latch
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.30f, rightTrigger = 0f, nowMs = 400L)
        )
        // Releasing both digital L2 key AND analog LT <= 0.15f resets latch
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_L2)
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.10f, rightTrigger = 0f, nowMs = 450L)
        )
        // Pulling LT again past 400ms cooldown (100 + 400 = 500) fires once more
        assertEquals(
            GamepadAction.PREV_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.75f, rightTrigger = 0f, nowMs = 550L)
        )

        // Reverse direction: digital R2 accepted at t=1000ms suppresses analog RT at t=1100ms
        assertTrue(repeater.shouldAcceptDigitalTrigger(GamepadAction.NEXT_SECTION, nowMs = 1000L))
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.85f, nowMs = 1100L)
        )
        // Releasing both digital R2 and analog RT and pulling past 400ms cooldown emits NEXT_SECTION
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_R2)
        assertNull(
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.0f, nowMs = 1200L)
        )
        assertEquals(
            GamepadAction.NEXT_SECTION,
            repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.9f, nowMs = 1450L)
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
    fun controllerFavoriteHoldTrackerEnforces300msGraceAnd3sCountdown() {
        val tracker = ControllerFavoriteHoldTracker(graceDelayMs = 300L, countdownDurationMs = 3000L)
        assertFalse(tracker.isHolding())
        assertEquals(FavoriteHoldReleaseOutcome.NONE, tracker.onUp(1000L))

        // Short tap (< 300ms grace): countdown never starts and release returns SHORT_PRESS_VIEW_SWITCH
        assertTrue(tracker.onDown(nowMs = 1000L, gameId = 42L, gameTitle = "Chrono Trigger", isFavoriting = true))
        assertFalse(tracker.onDown(nowMs = 1050L, gameId = 42L, gameTitle = "Chrono Trigger", isFavoriting = true))
        assertFalse(tracker.isInCountdown(1150L))
        assertEquals(0f, tracker.countdownProgress(1150L), 0.0001f)
        assertEquals(FavoriteHoldReleaseOutcome.SHORT_PRESS_VIEW_SWITCH, tracker.onUp(1150L))
        assertFalse(tracker.isHolding())

        // Hold past 300ms enters 3s countdown; releasing mid-countdown cancels both view switch and favorite
        assertTrue(tracker.onDown(nowMs = 2000L, gameId = 42L, gameTitle = "Chrono Trigger", isFavoriting = true))
        assertTrue(tracker.isInCountdown(2300L))
        assertEquals(0f, tracker.countdownProgress(2300L), 0.0001f)
        assertEquals(0.5f, tracker.countdownProgress(3800L), 0.0001f)
        assertFalse(tracker.pollCompleted(3800L))
        assertEquals(FavoriteHoldReleaseOutcome.CANCELLED_DURING_COUNTDOWN, tracker.onUp(3800L))
        assertFalse(tracker.isHolding())

        // Full 300ms grace + 3000ms countdown completes once and returns COMPLETED_ALREADY on release
        assertTrue(tracker.onDown(nowMs = 5000L, gameId = 42L, gameTitle = "Chrono Trigger", isFavoriting = false))
        assertFalse(tracker.pollCompleted(8299L))
        assertTrue(tracker.pollCompleted(8300L))
        assertFalse(tracker.pollCompleted(8500L))
        assertFalse(tracker.isInCountdown(8400L))
        assertEquals(1f, tracker.countdownProgress(8400L), 0.0001f)
        assertEquals(FavoriteHoldReleaseOutcome.COMPLETED_ALREADY, tracker.onUp(8600L))
        assertFalse(tracker.isHolding())
    }

    @Test
    fun dualScreenContextPromptsActivateInPortraitTestAndHardwareDual() {
        val coordinator = DualScreenCoordinator()

        // Single-screen landscape mode omits Swap Screens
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

        // Portrait orientation with AUTO_DUAL enables dual-screen testing mode;
        // switching to FORCE_SINGLE keeps VerticalTestHost active while emulating single-screen (black bottom display)
        coordinator.setPortraitTestMode(true)
        val portraitDualXbox = InfinityUiState(
            settings = AppSettings(
                screenMode = ScreenMode.AUTO_DUAL,
                buttonGlyphStyle = ButtonGlyphStyle.XBOX
            ),
            coordinator = coordinator.state.value
        )
        assertTrue(portraitDualXbox.isVerticalTestActive)
        assertTrue(portraitDualXbox.isDualSimulatedOrActive)
        assertFalse(portraitDualXbox.isDualScreenActive)
        assertTrue(contextButtonPromptsFor(portraitDualXbox).any { it.key == "Y" && it.label == "Search" })

        val portraitSingleXbox = InfinityUiState(
            settings = AppSettings(
                screenMode = ScreenMode.FORCE_SINGLE,
                buttonGlyphStyle = ButtonGlyphStyle.XBOX
            ),
            coordinator = coordinator.state.value
        )
        assertTrue(portraitSingleXbox.isVerticalTestActive)
        assertFalse(portraitSingleXbox.isDualSimulatedOrActive)
        assertFalse(portraitSingleXbox.isDualScreenActive)
        assertFalse(contextButtonPromptsFor(portraitSingleXbox).any { it.label == "Swap Screens" })

        val portraitNintendo = InfinityUiState(
            settings = AppSettings(
                screenMode = ScreenMode.AUTO_DUAL,
                buttonGlyphStyle = ButtonGlyphStyle.NINTENDO
            ),
            coordinator = coordinator.state.value
        )
        assertTrue(contextButtonPromptsFor(portraitNintendo).any { it.key == "X" && it.label == "Search" })
        coordinator.setPortraitTestMode(false)

        // Connected dual-screen hardware in landscape with AUTO_DUAL activates Dual Screen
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
        assertTrue(contextButtonPromptsFor(dualState).any { it.key == "A" && it.label == "Open" })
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
        // Before 300ms AnalogRepeatCurve initial hold delay, pollHeldAction does not fire
        assertNull(repeater.pollHeldAction(nowMs = 210L))
        // At 300ms, initial hold repeat fires (step becomes 1 -> steady stage 165ms)
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = 300L))
        assertNull(repeater.pollHeldAction(nowMs = 420L))
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = 465L))

        // Reach cruise stage (102ms) after steps 1..8 complete
        var t = 465L
        repeat(8) {
            t += 165L
            assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = t))
        }
        // Now in cruise stage (102ms — controlled medium speed-up without runaway 42ms turbo jumps)
        assertNull(repeater.pollHeldAction(nowMs = t + 85L))
        assertEquals(GamepadAction.RIGHT, repeater.pollHeldAction(nowMs = t + 102L))

        // Reversing direction resets delay back to instant tap + 300ms initial hold
        t += 50L
        assertEquals(GamepadAction.LEFT, repeater.evaluateAxes(0f, 0f, stickX = -0.9f, stickY = 0f, nowMs = t))
        assertNull(repeater.pollHeldAction(nowMs = t + 220L))
        assertEquals(GamepadAction.LEFT, repeater.pollHeldAction(nowMs = t + 300L))
    }

    @Test
    fun emulatorManagerGrid2DNavigationAndRowEdgeStopping() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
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

        // LEFT at left edge of row (col 0) returns focus to the Left Category Rail
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)

        // RIGHT re-enters EMULATORS_TAB detail focus and restore grid positions for 2D navigation
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        coordinator.setSettingsDetailItemCount(8)
        coordinator.setSettingsGridPositions(positions)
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

    @Test
    fun buttonYMappedExclusivelyToSearch() {
        assertEquals(GamepadAction.SEARCH, GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_Y))
        val xboxGlyphs = buttonGlyphsFor(ButtonGlyphStyle.XBOX)
        assertEquals("Y", xboxGlyphs.search)
        val psGlyphs = buttonGlyphsFor(ButtonGlyphStyle.PLAYSTATION)
        assertEquals("△", psGlyphs.search)
        val nintendoGlyphs = buttonGlyphsFor(ButtonGlyphStyle.NINTENDO)
        assertEquals("X", nintendoGlyphs.search)
        val genericGlyphs = buttonGlyphsFor(ButtonGlyphStyle.GENERIC)
        assertEquals("Y", genericGlyphs.search)
    }

    @Test
    fun allFourButtonGlyphStylesExposeAuthenticLabelsRolesAndVisualSpecs() {
        val fallbackAccent = androidx.compose.ui.graphics.Color(0xFF38BDF8)

        // Xbox: A Green, B Red, X Blue, Y Yellow; LB/RB & LT/RT shoulders; View/Menu
        val xbox = buttonGlyphsFor(ButtonGlyphStyle.XBOX)
        assertEquals("A", xbox.confirm)
        assertEquals("B", xbox.back)
        assertEquals("X", xbox.favorite)
        assertEquals("Y", xbox.search)
        assertEquals("LB/RB", xbox.bumpers)
        assertEquals("LT/RT", xbox.triggers)
        assertEquals("View", xbox.select)
        assertEquals("Menu", xbox.start)
        assertEquals(ButtonGlyphRole.BUMPER, resolveButtonGlyphRole("LB/RB", ButtonGlyphStyle.XBOX))
        assertEquals(ButtonGlyphRole.TRIGGER, resolveButtonGlyphRole("LT/RT", ButtonGlyphStyle.XBOX))
        val xboxConfirm = buttonGlyphVisualSpec(xbox.confirm, ButtonGlyphStyle.XBOX, fallbackAccent)
        val xboxBack = buttonGlyphVisualSpec(xbox.back, ButtonGlyphStyle.XBOX, fallbackAccent)
        val xboxFav = buttonGlyphVisualSpec(xbox.favorite, ButtonGlyphStyle.XBOX, fallbackAccent)
        val xboxSearch = buttonGlyphVisualSpec(xbox.search, ButtonGlyphStyle.XBOX, fallbackAccent)
        assertTrue(xboxConfirm.isCircularCap && xboxBack.isCircularCap && xboxFav.isCircularCap && xboxSearch.isCircularCap)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF22C55E), xboxConfirm.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEF4444), xboxBack.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF3B82F6), xboxFav.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFACC15), xboxSearch.accentColor)

        // PlayStation (PS5 DualSense): ✕ Blue, ○ Coral, □ Pink, △ Mint on frosted caps; L1/R1, L2/R2, Create/Opt
        val ps = buttonGlyphsFor(ButtonGlyphStyle.PLAYSTATION)
        assertEquals("✕", ps.confirm)
        assertEquals("○", ps.back)
        assertEquals("□", ps.favorite)
        assertEquals("△", ps.search)
        assertEquals("L1/R1", ps.bumpers)
        assertEquals("L2/R2", ps.triggers)
        assertEquals("Create", ps.select)
        assertEquals("Opt", ps.start)
        val psConfirm = buttonGlyphVisualSpec(ps.confirm, ButtonGlyphStyle.PLAYSTATION, fallbackAccent)
        val psBack = buttonGlyphVisualSpec(ps.back, ButtonGlyphStyle.PLAYSTATION, fallbackAccent)
        val psFav = buttonGlyphVisualSpec(ps.favorite, ButtonGlyphStyle.PLAYSTATION, fallbackAccent)
        val psSearch = buttonGlyphVisualSpec(ps.search, ButtonGlyphStyle.PLAYSTATION, fallbackAccent)
        assertEquals(PlayStationSymbol.CROSS, psConfirm.psSymbol)
        assertEquals(PlayStationSymbol.CIRCLE, psBack.psSymbol)
        assertEquals(PlayStationSymbol.SQUARE, psFav.psSymbol)
        assertEquals(PlayStationSymbol.TRIANGLE, psSearch.psSymbol)
        assertEquals(ButtonGlyphCapShape.FROSTED_CIRCLE, psConfirm.capShape)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF60A5FA), psConfirm.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFB7185), psBack.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF472B6), psFav.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF34D399), psSearch.accentColor)

        // Nintendo Switch: B/A/Y/X monochrome white on matte slate charcoal; L/R, ZL/ZR, -/+
        val nin = buttonGlyphsFor(ButtonGlyphStyle.NINTENDO)
        assertEquals("B", nin.confirm)
        assertEquals("A", nin.back)
        assertEquals("Y", nin.favorite)
        assertEquals("X", nin.search)
        assertEquals("L/R", nin.bumpers)
        assertEquals("ZL/ZR", nin.triggers)
        assertEquals("-", nin.select)
        assertEquals("+", nin.start)
        val ninConfirm = buttonGlyphVisualSpec(nin.confirm, ButtonGlyphStyle.NINTENDO, fallbackAccent)
        val ninBack = buttonGlyphVisualSpec(nin.back, ButtonGlyphStyle.NINTENDO, fallbackAccent)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), ninConfirm.contentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), ninBack.contentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF232A38), ninConfirm.capContainerColor)
        assertTrue(ninConfirm.isCircularCap)

        // Generic: Physical AYN Thor & AYN Odin dark-matte circular dome face caps with colored letters & rims
        // (A Mint-Emerald, B Coral-Rose, X Electric Sky, Y Warm Amber), AYN L1/R1 bumpers, L2/R2 triggers, Select/Start pills
        val gen = buttonGlyphsFor(ButtonGlyphStyle.GENERIC)
        assertEquals("A", gen.confirm)
        assertEquals("B", gen.back)
        assertEquals("L1/R1", gen.bumpers)
        assertEquals("L2/R2", gen.triggers)
        assertEquals("Select", gen.select)
        assertEquals("Start", gen.start)
        val genSwapped = buttonGlyphsFor(ButtonGlyphStyle.GENERIC, swapConfirmBack = true)
        assertEquals("B", genSwapped.confirm)
        assertEquals("A", genSwapped.back)
        val genConfirm = buttonGlyphVisualSpec(gen.confirm, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genBack = buttonGlyphVisualSpec(gen.back, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genFav = buttonGlyphVisualSpec(gen.favorite, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genSearch = buttonGlyphVisualSpec(gen.search, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genBumper = buttonGlyphVisualSpec(gen.leftBumper, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genTrigger = buttonGlyphVisualSpec(gen.leftTrigger, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genSelect = buttonGlyphVisualSpec(gen.select, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        assertTrue(genConfirm.isCircularCap && genBack.isCircularCap)
        assertEquals(ButtonGlyphCapShape.AYN_MATTE_DOME, genConfirm.capShape)
        assertEquals(ButtonGlyphCapShape.AYN_BUMPER, genBumper.capShape)
        assertEquals(ButtonGlyphCapShape.AYN_TRIGGER, genTrigger.capShape)
        assertEquals(ButtonGlyphCapShape.AYN_SYSTEM_PILL, genSelect.capShape)
        assertNull(genConfirm.psSymbol)
        assertEquals("Android (A / B)", buttonGlyphMenuLabel(ButtonGlyphStyle.GENERIC))
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), genConfirm.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), genBack.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), genFav.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF8FAFC), genSearch.accentColor)
    }

    @Test
    fun allFourCleanControllerGenerationsResolveOneToOnePerStyle() {
        assertEquals(4, ButtonGlyphStyle.entries.size)
        assertEquals(4, ButtonGlyphGeneration.entries.size)
        assertEquals(listOf(ButtonGlyphGeneration.GENERIC_NEUTRAL), ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.GENERIC))
        assertEquals(listOf(ButtonGlyphGeneration.XBOX_SERIES), ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.XBOX))
        assertEquals(listOf(ButtonGlyphGeneration.PLAYSTATION_PS5), ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.PLAYSTATION))
        assertEquals(listOf(ButtonGlyphGeneration.NINTENDO_SWITCH), ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.NINTENDO))

        assertEquals(
            ButtonGlyphGeneration.XBOX_SERIES,
            ButtonGlyphGeneration.resolveFor(ButtonGlyphStyle.XBOX, ButtonGlyphGeneration.NINTENDO_SWITCH)
        )
        assertEquals(
            ButtonGlyphGeneration.GENERIC_NEUTRAL,
            ButtonGlyphGeneration.resolveFor(ButtonGlyphStyle.GENERIC, null)
        )
    }

    @Test
    fun analogAndDigitalTriggerDebounceSinglePullHysteresis() {
        val repeater = AnalogStickRepeater()

        // 1. Analog trigger press crosses 0.50f threshold -> fires once
        val action1 = repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.65f, rightTrigger = 0f, nowMs = 1000L)
        assertEquals(GamepadAction.PREV_SECTION, action1)

        // Still held past threshold in subsequent frame -> does NOT double fire
        val action2 = repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.90f, rightTrigger = 0f, nowMs = 1032L)
        assertNull(action2)

        // Bottoming out digital keycode while analog is still pulled -> suppressed by single-pull lock
        val acceptDigitalWhilePulled = repeater.shouldAcceptDigitalTrigger(
            action = GamepadAction.PREV_SECTION,
            keyCode = android.view.KeyEvent.KEYCODE_BUTTON_L2,
            repeatCount = 0,
            nowMs = 1040L
        )
        assertFalse(acceptDigitalWhilePulled)

        // OS repeat on digital key -> suppressed
        val acceptRepeat = repeater.shouldAcceptDigitalTrigger(
            action = GamepadAction.PREV_SECTION,
            keyCode = android.view.KeyEvent.KEYCODE_BUTTON_L2,
            repeatCount = 1,
            nowMs = 1500L
        )
        assertFalse(acceptRepeat)

        // Hysteresis deadband: releasing to 0.35f (above release threshold 0.20f) does NOT reset pull
        repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.35f, rightTrigger = 0f, nowMs = 1100L)
        val action3 = repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.70f, rightTrigger = 0f, nowMs = 1150L)
        assertNull(action3)

        // Releasing fully below 0.20f AND releasing digital key completes pull
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_L2)
        repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.10f, rightTrigger = 0f, nowMs = 1200L)

        // Second distinct physical pull after dedup window -> fires cleanly
        val action4 = repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0.80f, rightTrigger = 0f, nowMs = 1600L)
        assertEquals(GamepadAction.PREV_SECTION, action4)

        // Test pure digital trigger controller (no analog movement):
        repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0f, nowMs = 2000L)
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_L2)
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_R2)

        // Digital RT press -> fires once
        val acceptRight = repeater.shouldAcceptDigitalTrigger(
            action = GamepadAction.NEXT_SECTION,
            keyCode = android.view.KeyEvent.KEYCODE_BUTTON_R2,
            repeatCount = 0,
            nowMs = 2100L
        )
        assertTrue(acceptRight)

        // Simultaneous axis event following digital key -> suppressed
        val actionRightAnalog = repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.85f, nowMs = 2110L)
        assertNull(actionRightAnalog)

        // Key up + axis release -> reset
        repeater.onDigitalTriggerUp(android.view.KeyEvent.KEYCODE_BUTTON_R2)
        repeater.evaluateAxes(0f, 0f, 0f, 0f, leftTrigger = 0f, rightTrigger = 0.05f, nowMs = 2200L)

        // Next digital press -> fires
        val acceptRight2 = repeater.shouldAcceptDigitalTrigger(
            action = GamepadAction.NEXT_SECTION,
            keyCode = android.view.KeyEvent.KEYCODE_BUTTON_R2,
            repeatCount = 0,
            nowMs = 2500L
        )
        assertTrue(acceptRight2)
    }

    @Test
    fun manageAllEmulatorsTwoColumnTopControlsAndQuickFilterNavigation() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        // Row 0: Toggle (0), Search (1)
        // Row 1: Quick Filters (2, 3, 4)
        // Row 2: Consoles 2-col (5, 6)
        // Row 3: Consoles 2-col (7, 8)
        val positions = mapOf(
            0 to Pair(0, 0),
            1 to Pair(0, 1),
            2 to Pair(1, 0),
            3 to Pair(1, 1),
            4 to Pair(1, 2),
            5 to Pair(2, 0),
            6 to Pair(2, 1),
            7 to Pair(3, 0),
            8 to Pair(3, 1)
        )
        coordinator.setSettingsGridPositions(positions)
        coordinator.setSettingsDetailItemCount(9)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // RIGHT on Row 0 focuses Search Bar (1); DOWN moves into Quick Filters row col 1 (3)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // DOWN moves into 2-column grid col 1 (6), LEFT moves to col 0 (5), DOWN moves to row 3 col 0 (7)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(6, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(5, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(7, coordinator.state.value.focusedSettingsItemIndex)

        // CONFIRM opens Console Selection Modal (nonce increments)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertEquals(1, coordinator.state.value.settingsActivateNonce)
    }

    @Test
    fun l3ThumbClickMapsToCycleSortAndOmitsFromBottomButtonPrompts() {
        assertEquals(
            GamepadAction.CYCLE_SORT,
            GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_THUMBL, swapConfirmBack = false)
        )
        assertEquals(
            GamepadAction.CYCLE_SORT,
            GamepadKeyMapper.mapKeyCode(android.view.KeyEvent.KEYCODE_BUTTON_THUMBL, swapConfirmBack = true)
        )

        val coordinator = DualScreenCoordinator()
        coordinator.openConsole("snes")
        val prompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertFalse("Bottom ButtonPromptBar must not include L3 shortcut", prompts.any { it.key.equals("L3", ignoreCase = true) })
    }

    @Test
    fun analogStickCardinalLockHysteresisSyntheticSuppressionAndPagerSettleGatingPreventSkips() {
        val repeater = AnalogStickRepeater(threshold = 0.55f)

        // 1. Ambiguous 45-degree diagonal push from neutral stays inside deadband (no accidental row+col jump)
        assertNull(repeater.evaluateAxes(0f, 0f, stickX = 0.72f, stickY = 0.70f, nowMs = 0L))

        // 2. Clear horizontal push (>= 1.22x vertical) locks cleanly to RIGHT
        assertEquals(GamepadAction.RIGHT, repeater.evaluateAxes(0f, 0f, stickX = 0.88f, stickY = 0.35f, nowMs = 16L))
        assertEquals(GamepadAction.RIGHT, repeater.activeDirectionAction())

        // 3. Slight thumb wobble across 0.55f threshold down to 0.44f stays latched via 0.72f release hysteresis
        //    so returning back above 0.55f does NOT fire an immediate double-tap step
        assertNull(repeater.evaluateAxes(0f, 0f, stickX = 0.44f, stickY = 0.25f, nowMs = 40L))
        assertEquals(GamepadAction.RIGHT, repeater.activeDirectionAction())
        assertNull(repeater.evaluateAxes(0f, 0f, stickX = 0.82f, stickY = 0.20f, nowMs = 60L))

        // 4. While analog stick is deflected, synthetic DPAD keys from Android ViewRootImpl are suppressed
        assertTrue(
            repeater.shouldSuppressSyntheticJoystickKey(
                keyCode = android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                source = android.view.InputDevice.SOURCE_JOYSTICK,
                nowMs = 70L
            )
        )
        assertFalse(
            repeater.shouldSuppressSyntheticJoystickKey(
                keyCode = android.view.KeyEvent.KEYCODE_BUTTON_A,
                source = android.view.InputDevice.SOURCE_GAMEPAD,
                nowMs = 70L
            )
        )

        // 5. Returning stick to center releases hold; joystick DPAD tail suppresses trailing synthetic key for <95ms
        //    while physical DPAD source remains allowed immediately
        assertNull(repeater.evaluateAxes(0f, 0f, stickX = 0.05f, stickY = 0.02f, nowMs = 100L))
        assertNull(repeater.activeDirectionAction())
        assertTrue(
            repeater.shouldSuppressSyntheticJoystickKey(
                keyCode = android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                source = android.view.InputDevice.SOURCE_JOYSTICK,
                nowMs = 140L
            )
        )
        assertFalse(
            repeater.shouldSuppressSyntheticJoystickKey(
                keyCode = android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                source = android.view.InputDevice.SOURCE_DPAD,
                nowMs = 140L
            )
        )
        assertFalse(
            repeater.shouldSuppressSyntheticJoystickKey(
                keyCode = android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                source = android.view.InputDevice.SOURCE_JOYSTICK,
                nowMs = 220L
            )
        )

        // 6. Programmatic VerticalPager settle (userTouchDragPending == false) never hijacks controller selection
        assertFalse(
            shouldSyncSelectionFromPagerSettle(
                userTouchDragPending = false,
                settledPage = 0,
                targetPage = 1,
                selectedIndex = 15,
                sliceRange = 0..14
            )
        )
        assertTrue(
            shouldSyncSelectionFromPagerSettle(
                userTouchDragPending = true,
                settledPage = 1,
                targetPage = 0,
                selectedIndex = 3,
                sliceRange = 15..29
            )
        )
    }

    @Test
    fun settingsDpadLeftExitsToCategoryRailWhilePreservingSteppersAndHorizontalNeighbors() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.DISPLAY)
        coordinator.setSettingsDetailItemCount(4)

        // 1. Standard toggle / action row -> LEFT exits detail pane back to Left Category Rail
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "disp_use_24h_clock",
                title = "Use 24-Hour Clock",
                kind = SettingsControlKind.TOGGLE
            )
        )
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // Re-enter DISPLAY_TAB
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        coordinator.setSettingsDetailItemCount(4)

        // 2. Stepper / Slider row -> LEFT adjusts value (-1) instead of exiting to rail
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "disp_accent_palette",
                title = "Accent Color Theme",
                kind = SettingsControlKind.STEPPER
            )
        )
        val prevStepNonce = coordinator.state.value.settingsStepNonce
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(prevStepNonce + 1, coordinator.state.value.settingsStepNonce)
        assertEquals(-1, coordinator.state.value.settingsStepDelta)

        // 3. Right-hand card in a side-by-side 2-card row (hasHorizontalLeftNeighbor = true) -> LEFT steps to left card
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "disp_screen_mode_single",
                title = "Single Screen",
                kind = SettingsControlKind.ACTION,
                hasHorizontalLeftNeighbor = true
            )
        )
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(prevStepNonce + 2, coordinator.state.value.settingsStepNonce)
        assertEquals(-1, coordinator.state.value.settingsStepDelta)
    }
}

