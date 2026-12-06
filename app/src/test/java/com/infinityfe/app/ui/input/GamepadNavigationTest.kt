package com.infinityfe.app.ui.input

import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.ui.screens.SettingsDetailFocusRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadNavigationTest {

    @Test
    fun settingsThreeLevelGamepadNavigationStepsBackWithoutLeavingSettings() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)

        // Level 1: Categories
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.DISPLAY_DUAL_SCREEN, coordinator.state.value.focusedSettingsCategory)

        // LEFT is consumed without leaving Categories
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertNull(coordinator.state.value.selectedSettingsCategory)

        // BACK at Categories stays in Settings Categories (does not jump to Local Library)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)
        assertNull(coordinator.state.value.selectedSettingsCategory)

        // CONFIRM or RIGHT opens Level 2: Subcategories
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertEquals(SettingsCategory.DISPLAY_DUAL_SCREEN, coordinator.state.value.selectedSettingsCategory)
        assertFalse(coordinator.state.value.settingsDetailFocused)

        // Navigate Subcategories UP/DOWN
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(
            SettingsCategory.DISPLAY_DUAL_SCREEN.subcategories[1],
            coordinator.state.value.focusedSettingsSubcategory
        )

        // RIGHT enters Level 3: Menus / Detail items
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(
            SettingsCategory.DISPLAY_DUAL_SCREEN.subcategories[1],
            coordinator.state.value.selectedSettingsSubcategory
        )

        coordinator.setSettingsDetailItemCount(3)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.RIGHT))
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.LEFT))
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.CONFIRM))
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        // Single BACK from Menus returns to Subcategories (keeping highlighted subcategory)
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.DISPLAY_DUAL_SCREEN, coordinator.state.value.selectedSettingsCategory)
        assertEquals(
            SettingsCategory.DISPLAY_DUAL_SCREEN.subcategories[1],
            coordinator.state.value.focusedSettingsSubcategory
        )

        // Single BACK from Subcategories returns to Categories
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsCategory.DISPLAY_DUAL_SCREEN, coordinator.state.value.focusedSettingsCategory)

        // BACK again at Categories stays on Settings Categories
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.BACK))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)
        assertNull(coordinator.state.value.selectedSettingsCategory)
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
}
