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

        // Root: Level 1 Settings single locked 3x2 Grid (3 columns × 2 rows = 6 categories)
        // Row 0: LIBRARY(0), DISPLAY(1), ACCOUNTS(2)
        // Row 1: EMULATORS(3), CONTROLS(4), ABOUT(5)
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)

        // L1/R1 are inactive on Level 1 Categories (only active inside Level 3 menus with filter tabs)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.PREV_PLATFORM))
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)

        // Move right to ACCOUNTS (index 2) via D-pad RIGHT × 2
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.focusedSettingsCategory)

        // Compact 2-column check: DOWN from ACCOUNTS(2) moves by 2 columns to CONTROLS(4), UP restores ACCOUNTS(2)
        coordinator.setSettingsCategoryGridColumns(2)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.focusedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.focusedSettingsCategory)
        coordinator.setSettingsCategoryGridColumns(3)

        // BACK on Level 1 grid does not leave Settings
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)

        // CONFIRM enters Level 2 Subcategories 3x2 Grid for ACCOUNTS (4 working tiles)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(4, coordinator.state.value.settingsDetailItemCount)

        // Level 2 3x2 Grid navigation across 4 tiles (Row 0: 0,1,2; Row 1: 3)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.UP))
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // CONFIRM activates focused subcategory tile
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        // L1/R1 are inactive on Level 2 Subcategories (no multi-page category cycling)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.selectedSettingsCategory)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.PREV_PLATFORM))
        assertEquals(SettingsCategory.ACCOUNTS, coordinator.state.value.selectedSettingsCategory)

        // Level 3 menu WITHOUT filter tabs ignores L1/R1
        coordinator.selectSettingsSubcategory(SettingsSubcategory.DISPLAY_MODE)
        assertEquals(SettingsSubcategory.DISPLAY_MODE, coordinator.state.value.selectedSettingsSubcategory)
        assertFalse(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(0, coordinator.state.value.settingsJumpNonce)

        // Level 3 menu WITH filter tabs (PLATFORM_FOLDERS = index 1 in LIBRARY) triggers L1/R1 filter jump and B pops back
        coordinator.selectSettingsSubcategory(SettingsSubcategory.PLATFORM_FOLDERS)
        assertEquals(SettingsSubcategory.PLATFORM_FOLDERS, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.NEXT_PLATFORM))
        assertEquals(1, coordinator.state.value.settingsJumpNonce)
        assertEquals(1, coordinator.state.value.settingsJumpDelta)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.selectedSettingsCategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // Global [Y] Settings search jumps straight to any of the 20 Level 3 menus
        coordinator.openSettingsSearch()
        assertTrue(coordinator.state.value.isSettingsSearchOpen)
        coordinator.setSettingsSearchQuery("dock")
        val searchMatches = SettingsSubcategory.search(coordinator.state.value.settingsSearchQuery)
        assertTrue(searchMatches.isNotEmpty())
        coordinator.moveSettingsSearchFocus(1, searchMatches.size)
        coordinator.jumpToSettingsSearchSubcategory(SettingsSubcategory.SECONDARY_BOTTOM_DOCK)
        assertFalse(coordinator.state.value.isSettingsSearchOpen)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SECONDARY_BOTTOM_DOCK, coordinator.state.value.selectedSettingsSubcategory)

        // BACK to Level 2 (SECONDARY_BOTTOM_DOCK is index 2 in DISPLAY) then BACK to Level 1 grid
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)

        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.focusedSettingsCategory)

        // Re-entering via CONFIRM restores remembered index 2
        coordinator.setSettingsDetailItemCount(0)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)

        // Condensed single-page ABOUT skips Level 2 directly into ABOUT_OVERVIEW and single BACK returns to Level 1
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        coordinator.focusSettingsCategory(SettingsCategory.ABOUT)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.ABOUT, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.ABOUT_OVERVIEW, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.ABOUT, coordinator.state.value.focusedSettingsCategory)
    }

    @Test
    fun settingsImeGuardFocusMemoryAndSmartWrappingBehaveConsistently() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.CONTROLLER_MAPPING)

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

        // Focus memory restores subcategory row index across back navigation
        coordinator.navigateSettingsBack()
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.selectedSettingsCategory)

        coordinator.selectSettingsSubcategory(SettingsSubcategory.CONTROLLER_MAPPING)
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
    fun controllerButtonYHoldTrackerTracks2sSwapProgressAndShortPressDistinction() {
        val tracker = ControllerButtonYHoldTracker(holdDurationMs = 2000L)
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(1000L), 0.0001f)
        assertEquals(ButtonYReleaseOutcome.NONE, tracker.onUp())

        // Short press (< 2000ms) yields SHORT_PRESS_SEARCH on release
        assertTrue(tracker.onDown(1000L))
        assertFalse(tracker.onDown(1100L)) // repeat down ignored while held
        assertTrue(tracker.isHolding())
        assertEquals(0.5f, tracker.progress(2000L), 0.0001f)
        assertFalse(tracker.pollSwapReady(2999L))
        assertEquals(ButtonYReleaseOutcome.SHORT_PRESS_SEARCH, tracker.onUp())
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
    fun controllerButtonSelectHoldTrackerTracks2sSwapProgressAndShortPressDistinction() {
        val tracker = ControllerButtonSelectHoldTracker(holdDurationMs = 2000L)
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(1000L), 0.0001f)
        assertEquals(ButtonSelectReleaseOutcome.NONE, tracker.onUp())

        // Short press (< 2000ms) yields SHORT_PRESS_APP_DRAWER on release
        assertTrue(tracker.onDown(1000L))
        assertFalse(tracker.onDown(1100L))
        assertTrue(tracker.isHolding())
        assertEquals(0.5f, tracker.progress(2000L), 0.0001f)
        assertFalse(tracker.pollSwapReady(2999L))
        assertEquals(ButtonSelectReleaseOutcome.SHORT_PRESS_APP_DRAWER, tracker.onUp())
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(3100L), 0.0001f)

        // Full 2000ms hold triggers swap exactly once, then returns SWAPPED_ALREADY on release
        assertTrue(tracker.onDown(5000L))
        assertEquals(1f, tracker.progress(7200L), 0.0001f)
        assertTrue(tracker.pollSwapReady(7000L))
        assertFalse(tracker.pollSwapReady(7500L))
        assertEquals(ButtonSelectReleaseOutcome.SWAPPED_ALREADY, tracker.onUp())

        // cancel() clears pending hold cleanly without triggering short press
        assertTrue(tracker.onDown(8000L))
        tracker.cancel()
        assertFalse(tracker.isHolding())
        assertEquals(0f, tracker.progress(8500L), 0.0001f)
        assertEquals(ButtonSelectReleaseOutcome.NONE, tracker.onUp())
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

        // PlayStation default (PS5 DualSense): ✕/○/□/△ Frosted Crystal White; L1/R1, L2/R2, Create/Opt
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
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF1F5F9), psConfirm.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF1F5F9), psBack.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF1F5F9), psFav.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF1F5F9), psSearch.accentColor)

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

        // Generic: Neutral non-system colors, non-circular pills; L1/R1, L2/R2, Select/Start
        val gen = buttonGlyphsFor(ButtonGlyphStyle.GENERIC)
        assertEquals("L1/R1", gen.bumpers)
        assertEquals("L2/R2", gen.triggers)
        assertEquals("Select", gen.select)
        assertEquals("Start", gen.start)
        val genConfirm = buttonGlyphVisualSpec(gen.confirm, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        val genBack = buttonGlyphVisualSpec(gen.back, ButtonGlyphStyle.GENERIC, fallbackAccent, highlighted = false)
        assertFalse(genConfirm.isCircularCap)
        assertNull(genConfirm.psSymbol)
        assertEquals(genConfirm.accentColor, genBack.accentColor)
    }

    @Test
    fun allFourteenConsoleGenerationsExposeAuthenticShapesColorsAndLabels() {
        val fallbackAccent = androidx.compose.ui.graphics.Color(0xFF38BDF8)

        assertEquals(7, ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.NINTENDO).size)
        assertEquals(3, ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.PLAYSTATION).size)
        assertEquals(3, ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.XBOX).size)
        assertEquals(1, ButtonGlyphGeneration.generationsFor(ButtonGlyphStyle.GENERIC).size)
        assertEquals(
            ButtonGlyphGeneration.XBOX_SERIES,
            ButtonGlyphGeneration.resolveFor(ButtonGlyphStyle.XBOX, ButtonGlyphGeneration.NINTENDO_GAMECUBE)
        )

        // NES: square beveled frame + crimson inset circle, Select/Start
        val nesLabels = buttonGlyphsFor(ButtonGlyphGeneration.NINTENDO_NES)
        assertEquals("Select", nesLabels.select)
        assertEquals("Start", nesLabels.start)
        val nesConfirm = buttonGlyphVisualSpec("B", ButtonGlyphGeneration.NINTENDO_NES, fallbackAccent)
        assertEquals(ButtonGlyphCapShape.BEVEL_NES_FRAME, nesConfirm.capShape)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFDC2626), nesConfirm.accentColor)

        // SNES JP/EU: 4-color face caps
        val sfcConfirm = buttonGlyphVisualSpec("B", ButtonGlyphGeneration.NINTENDO_SNES_JP, fallbackAccent)
        val sfcBack = buttonGlyphVisualSpec("A", ButtonGlyphGeneration.NINTENDO_SNES_JP, fallbackAccent)
        val sfcFav = buttonGlyphVisualSpec("Y", ButtonGlyphGeneration.NINTENDO_SNES_JP, fallbackAccent)
        val sfcSearch = buttonGlyphVisualSpec("X", ButtonGlyphGeneration.NINTENDO_SNES_JP, fallbackAccent)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF22C55E), sfcConfirm.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEF4444), sfcBack.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF3B82F6), sfcFav.accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEAB308), sfcSearch.accentColor)

        // SNES US: deep violet convex B/A + concave lilac Y/X
        val snesUsConfirm = buttonGlyphVisualSpec("B", ButtonGlyphGeneration.NINTENDO_SNES_US, fallbackAccent)
        val snesUsConcave = buttonGlyphVisualSpec("X", ButtonGlyphGeneration.NINTENDO_SNES_US, fallbackAccent)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF6D28D9), snesUsConfirm.capContainerColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF4C3A7A), snesUsConcave.capContainerColor)
        assertTrue(snesUsConcave.secondarySurfaceColor != null)

        // N64: A cobalt, B forest, C-buttons yellow, Start crimson, ZL/Z triggers
        val n64Labels = buttonGlyphsFor(ButtonGlyphGeneration.NINTENDO_N64)
        assertEquals("A", n64Labels.confirm)
        assertEquals("B", n64Labels.back)
        assertEquals("C◀", n64Labels.favorite)
        assertEquals("C▲", n64Labels.search)
        assertEquals("ZL/Z", n64Labels.triggers)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF2563EB), buttonGlyphVisualSpec("A", ButtonGlyphGeneration.NINTENDO_N64, fallbackAccent).accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF16A34A), buttonGlyphVisualSpec("B", ButtonGlyphGeneration.NINTENDO_N64, fallbackAccent).accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFACC15), buttonGlyphVisualSpec("C◀", ButtonGlyphGeneration.NINTENDO_N64, fallbackAccent).accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEF4444), buttonGlyphVisualSpec("Start", ButtonGlyphGeneration.NINTENDO_N64, fallbackAccent).accentColor)

        // GameCube: Emerald A, Ruby B, Horizontal Kidney Y, Vertical Kidney X, Indigo Z
        val gcLabels = buttonGlyphsFor(ButtonGlyphGeneration.NINTENDO_GAMECUBE)
        assertEquals("A", gcLabels.confirm)
        assertEquals("B", gcLabels.back)
        assertEquals("Y", gcLabels.favorite)
        assertEquals("X", gcLabels.search)
        assertEquals("Z", gcLabels.rightTrigger)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF10B981), buttonGlyphVisualSpec("A", ButtonGlyphGeneration.NINTENDO_GAMECUBE, fallbackAccent).accentColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFEF4444), buttonGlyphVisualSpec("B", ButtonGlyphGeneration.NINTENDO_GAMECUBE, fallbackAccent).accentColor)
        assertEquals(ButtonGlyphCapShape.KIDNEY_HORIZONTAL, buttonGlyphVisualSpec("Y", ButtonGlyphGeneration.NINTENDO_GAMECUBE, fallbackAccent).capShape)
        assertEquals(ButtonGlyphCapShape.KIDNEY_VERTICAL, buttonGlyphVisualSpec("X", ButtonGlyphGeneration.NINTENDO_GAMECUBE, fallbackAccent).capShape)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF7C3AED), buttonGlyphVisualSpec("Z", ButtonGlyphGeneration.NINTENDO_GAMECUBE, fallbackAccent).accentColor)

        // Wii: frosted pearl/cyan
        assertEquals(ButtonGlyphCapShape.FROSTED_CIRCLE, buttonGlyphVisualSpec("A", ButtonGlyphGeneration.NINTENDO_WII, fallbackAccent).capShape)

        // PS1/PS2 & PS3/PS4 generations
        val ps1Labels = buttonGlyphsFor(ButtonGlyphGeneration.PLAYSTATION_PS1_PS2)
        assertEquals("Select", ps1Labels.select)
        assertEquals("Start", ps1Labels.start)
        assertEquals(ButtonGlyphCapShape.CIRCLE, buttonGlyphVisualSpec("✕", ButtonGlyphGeneration.PLAYSTATION_PS1_PS2, fallbackAccent).capShape)

        val ps3Labels = buttonGlyphsFor(ButtonGlyphGeneration.PLAYSTATION_PS3_PS4)
        assertEquals("Share", ps3Labels.select)
        assertEquals("Opt", ps3Labels.start)
        assertEquals(ButtonGlyphCapShape.JEWEL_DOME, buttonGlyphVisualSpec("✕", ButtonGlyphGeneration.PLAYSTATION_PS3_PS4, fallbackAccent).capShape)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF60A5FA), buttonGlyphVisualSpec("✕", ButtonGlyphGeneration.PLAYSTATION_PS3_PS4, fallbackAccent).accentColor)

        // Xbox Original & Xbox 360 generations
        val xboxOgLabels = buttonGlyphsFor(ButtonGlyphGeneration.XBOX_ORIGINAL)
        assertEquals("BLK/WHT", xboxOgLabels.bumpers)
        assertEquals("L/R", xboxOgLabels.triggers)
        assertEquals("Back", xboxOgLabels.select)
        assertEquals("Start", xboxOgLabels.start)
        assertEquals(ButtonGlyphRole.BUMPER, resolveButtonGlyphRole("BLK/WHT", ButtonGlyphGeneration.XBOX_ORIGINAL))
        assertEquals(ButtonGlyphCapShape.JEWEL_DOME, buttonGlyphVisualSpec("A", ButtonGlyphGeneration.XBOX_ORIGINAL, fallbackAccent).capShape)
        assertEquals(ButtonGlyphCapShape.JEWEL_DOME, buttonGlyphVisualSpec("A", ButtonGlyphGeneration.XBOX_360, fallbackAccent).capShape)
        assertEquals("Back", buttonGlyphsFor(ButtonGlyphGeneration.XBOX_360).select)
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
        coordinator.selectSettingsSubcategory(SettingsSubcategory.MANAGE_ALL_EMULATORS)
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
}

