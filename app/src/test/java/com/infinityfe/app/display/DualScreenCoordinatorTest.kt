package com.infinityfe.app.display

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualScreenCoordinatorTest {

    @Test
    fun resolvesPreferredSecondaryDisplayAndFallsBackWhenDisconnected() {
        val top = DisplayDescriptor(0, "Built-in Top", 1920, 1080, 120f, 360, isDefault = true, isPresentation = false)
        val bottom = DisplayDescriptor(4, "Screen-2", 1240, 1080, 60f, 290, isDefault = false, isPresentation = false)
        val external = DisplayDescriptor(5, "HDMI", 1920, 1080, 60f, 320, isDefault = false, isPresentation = true)

        assertNull(resolveSecondaryDisplay(listOf(top), null))
        assertEquals(bottom, resolveSecondaryDisplay(listOf(top, bottom, external), null))
        assertEquals(external, resolveSecondaryDisplay(listOf(top, bottom, external), 5))
        assertEquals(bottom, resolveSecondaryDisplay(listOf(top, bottom), 99))
    }

    @Test
    fun suppressesCompanionWhenDualScreenEmulatorLaunchesWithAutoYield() {
        val coordinator = DualScreenCoordinator()
        coordinator.startGameSession(
            gameId = 10L,
            title = "Castlevania: Order of Ecclesia",
            platformId = "nds",
            platformName = "Nintendo DS",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "melonDS",
            emulatorUsesDualScreen = true,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true,
            nowMs = 1000L
        )
        assertTrue(coordinator.state.value.secondarySuppressedForSession)

        val completed = coordinator.endGameSession(nowMs = 61_000L)
        assertNotNull(completed)
        assertEquals(60L, completed?.elapsedSeconds)
        assertFalse(coordinator.state.value.secondarySuppressedForSession)
        assertNull(coordinator.state.value.activeSession)
    }

    @Test
    fun enablesCompanionAndInitialBlackoutForSingleScreenGame() {
        val coordinator = DualScreenCoordinator()
        coordinator.startGameSession(
            gameId = 20L,
            title = "Super Metroid",
            platformId = "snes",
            platformName = "Super Nintendo",
            coverArtPath = null,
            heroArtPath = null,
            notes = "Check Brinstar map",
            emulatorName = "RetroArch (Snes9x)",
            emulatorUsesDualScreen = false,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true,
            initialBlackout = true,
            nowMs = 5_000L
        )
        assertFalse(coordinator.state.value.secondarySuppressedForSession)
        assertTrue(coordinator.state.value.isCompanionBlackout)

        coordinator.toggleCompanionBlackout()
        assertFalse(coordinator.state.value.isCompanionBlackout)
    }

    @Test
    fun requestReopenSecondaryClearsDismissedStateAndIncrementsNonce() {
        val coordinator = DualScreenCoordinator()
        assertEquals(0, coordinator.state.value.reopenSecondaryNonce)

        coordinator.markUserDismissedSecondary(true)
        assertTrue(coordinator.state.value.userDismissedSecondary)

        coordinator.requestReopenSecondary()
        assertFalse(coordinator.state.value.userDismissedSecondary)
        assertEquals(1, coordinator.state.value.reopenSecondaryNonce)

        coordinator.requestReopenSecondary()
        assertEquals(2, coordinator.state.value.reopenSecondaryNonce)
    }

    @Test
    fun cyclesThroughFiveFundamentalPagesInOrder() {
        val coordinator = DualScreenCoordinator()
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)

        coordinator.cycleSection(1)
        assertEquals(FrontendSection.ROMM_SERVER, coordinator.state.value.activeSection)
        coordinator.cycleSection(1)
        assertEquals(FrontendSection.RETRO_ACHIEVEMENTS, coordinator.state.value.activeSection)
        coordinator.cycleSection(1)
        assertEquals(FrontendSection.DOWNLOADS, coordinator.state.value.activeSection)
        coordinator.cycleSection(1)
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)
        coordinator.cycleSection(1)
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)
    }

    @Test
    fun localLibraryConsolesDrillDownAndAndroidTileWork() {
        val coordinator = DualScreenCoordinator()
        assertNull(coordinator.state.value.openedConsoleId)

        coordinator.openConsole("snes")
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)
        assertEquals("snes", coordinator.state.value.openedConsoleId)
        assertEquals("snes", coordinator.state.value.selectedPlatformId)

        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleId)

        coordinator.openConsole(ANDROID_APPS_PLATFORM_ID)
        assertEquals(ANDROID_APPS_PLATFORM_ID, coordinator.state.value.openedConsoleId)
        assertEquals("snes", coordinator.state.value.selectedPlatformId)
    }

    @Test
    fun settingsCategoryAndSubcategoryNavigationStepsBackCleanly() {
        val coordinator = DualScreenCoordinator()
        assertFalse(coordinator.navigateSettingsBack())

        coordinator.selectSettingsSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
        assertEquals(SettingsCategory.ACCOUNTS_SERVICES, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.ROMM_ACCOUNT, coordinator.state.value.selectedSettingsSubcategory)

        assertTrue(coordinator.navigateSettingsBack())
        assertEquals(SettingsCategory.ACCOUNTS_SERVICES, coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)

        assertTrue(coordinator.navigateSettingsBack())
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertFalse(coordinator.navigateSettingsBack())
    }
}
