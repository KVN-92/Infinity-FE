package com.infinityfe.app.ui

import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.consoleEncyclopediaFor
import com.infinityfe.app.ui.components.LEFT_DRAWER_ALL_APPS_INDEX
import com.infinityfe.app.ui.input.ClampedStepOutcome
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.handleSettingsGamepadAction
import com.infinityfe.app.ui.theme.InfinityColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MinimalistRedesignTest {

    @Test
    fun leftSlideOutPageDrawerTogglesStepsClampedAndRespectsChildModeLock() {
        val coordinator = DualScreenCoordinator()
        assertFalse(coordinator.state.value.isPageDrawerOpen)
        assertEquals(5, LEFT_DRAWER_ALL_APPS_INDEX)

        // Opening drawer focuses currently active section (LOCAL_LIBRARY -> 0)
        assertTrue(coordinator.togglePageDrawer())
        assertTrue(coordinator.state.value.isPageDrawerOpen)
        assertEquals(0, coordinator.state.value.pageDrawerFocusIndex)

        // Stepping UP at top stops cleanly at index 0
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, coordinator.movePageDrawerFocus(-1))
        assertEquals(0, coordinator.state.value.pageDrawerFocusIndex)

        // Stepping DOWN walks 5 main pages (0..4) + All Apps item at bottom (5), then stops
        for (expected in 1..LEFT_DRAWER_ALL_APPS_INDEX) {
            assertEquals(ClampedStepOutcome.MOVED, coordinator.movePageDrawerFocus(1))
            assertEquals(expected, coordinator.state.value.pageDrawerFocusIndex)
        }
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, coordinator.movePageDrawerFocus(1))
        assertEquals(LEFT_DRAWER_ALL_APPS_INDEX, coordinator.state.value.pageDrawerFocusIndex)

        // Toggling again closes drawer
        assertFalse(coordinator.togglePageDrawer())
        assertFalse(coordinator.state.value.isPageDrawerOpen)

        // Opening drawer while on Settings pre-focuses Settings (index 4)
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.openPageDrawer()
        assertTrue(coordinator.state.value.isPageDrawerOpen)
        assertEquals(FrontendSection.SETTINGS.ordinal, coordinator.state.value.pageDrawerFocusIndex)

        // Child Mode lock immediately closes drawer, resets to Local Library, and blocks re-opening
        coordinator.setChildModeLocked(true)
        assertFalse(coordinator.state.value.isPageDrawerOpen)
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)
        assertFalse(coordinator.togglePageDrawer())
        assertFalse(coordinator.state.value.isPageDrawerOpen)
    }

    @Test
    fun consoleEncyclopediaReturnsRichHistoricalEntriesAndCleanFallbacks() {
        val ps2 = consoleEncyclopediaFor("ps2")
        assertTrue(ps2.isSystemHardware)
        assertTrue(ps2.name.contains("PlayStation 2"))
        assertTrue(ps2.manufacturer.contains("Sony"))
        assertTrue(ps2.releaseDate.isNotBlank())
        assertTrue(ps2.description.length > 40)

        val snes = consoleEncyclopediaFor("snes")
        assertTrue(snes.isSystemHardware)
        assertTrue(snes.manufacturer.contains("Nintendo"))
        assertTrue(snes.releaseDate.isNotBlank())

        val switchEntry = consoleEncyclopediaFor("switch")
        assertTrue(switchEntry.isSystemHardware)
        assertTrue(switchEntry.name.contains("Switch"))

        val nds = consoleEncyclopediaFor("nds")
        assertTrue(nds.isSystemHardware)
        assertTrue(nds.name.contains("DS"))

        val dreamcast = consoleEncyclopediaFor("dreamcast")
        assertTrue(dreamcast.isSystemHardware)
        assertTrue(dreamcast.manufacturer.contains("Sega"))

        val allGames = consoleEncyclopediaFor(ALL_GAMES_FOLDER_ID)
        assertFalse(allGames.isSystemHardware)
        assertEquals("All Games", allGames.name)

        val favorites = consoleEncyclopediaFor(FAVORITES_FOLDER_ID)
        assertFalse(favorites.isSystemHardware)
        assertEquals("Favorites", favorites.name)

        val androidApps = consoleEncyclopediaFor(ANDROID_APPS_PLATFORM_ID)
        assertFalse(androidApps.isSystemHardware)
        assertTrue(androidApps.manufacturer.contains("Android"))

        val fallback = consoleEncyclopediaFor("mystery_system_99", fallbackName = "Mystery Box")
        assertEquals("Mystery Box", fallback.name)
        assertTrue(fallback.description.contains("Mystery Box"))
    }

    @Test
    fun settingsLeftRailClampsTopAndBottomWithBoundaryBumpAndSmokedGlassTokensExist() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)

        // Walk all 6 categories down to ABOUT
        repeat(SettingsCategory.entries.size - 1) {
            assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        }
        assertEquals(SettingsCategory.ABOUT, coordinator.state.value.focusedSettingsCategory)

        // Stepping past bottom clamps at ABOUT and marks boundary bump
        ControllerFeedback.consumeBoundaryBump()
        assertTrue(handleSettingsGamepadAction(coordinator, GamepadAction.DOWN))
        assertEquals(SettingsCategory.ABOUT, coordinator.state.value.focusedSettingsCategory)
        assertTrue(ControllerFeedback.consumeBoundaryBump())

        // Verify smoked-glass tokens & top-lit hairline rims are distinct non-zero OLED tokens
        assertNotEquals(InfinityColors.SmokedGlassTop, InfinityColors.SmokedGlassBottom)
        assertNotEquals(InfinityColors.TopLitGlassEdge, InfinityColors.TopLitGlassEdgeBottom)
        assertNotEquals(InfinityColors.DrawerSheetTop, InfinityColors.OledBlack)
    }
}
