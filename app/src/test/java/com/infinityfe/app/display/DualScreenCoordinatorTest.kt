package com.infinityfe.app.display

import com.infinityfe.app.data.catalog.DefaultPlatforms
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

    @Test
    fun startsInControllerModeAndSwitchesBetweenControllerAndTouch() {
        val coordinator = DualScreenCoordinator()
        assertEquals(InputMode.CONTROLLER, coordinator.state.value.inputMode)

        coordinator.setInputMode(InputMode.TOUCH)
        assertEquals(InputMode.TOUCH, coordinator.state.value.inputMode)

        coordinator.setInputMode(InputMode.CONTROLLER)
        assertEquals(InputMode.CONTROLLER, coordinator.state.value.inputMode)
    }

    @Test
    fun androidAppsTabSearchAndPackageSelectionUpdateState() {
        val coordinator = DualScreenCoordinator()
        assertEquals(AndroidAppFilterTab.ALL, coordinator.state.value.androidAppTab)

        coordinator.cycleAndroidAppTab(1)
        assertEquals(AndroidAppFilterTab.GAMES, coordinator.state.value.androidAppTab)

        coordinator.setAndroidAppSearchQuery("retro")
        coordinator.selectAndroidAppPackage("com.retroarch")
        assertEquals("retro", coordinator.state.value.androidAppSearchQuery)
        assertEquals("com.retroarch", coordinator.state.value.selectedAndroidAppPackage)
    }

    @Test
    fun raAndSettingsThreeLevelFocusNavigateCleanly() {
        val coordinator = DualScreenCoordinator()
        coordinator.highlightRaGame(101)
        coordinator.selectRaAchievement(202)
        coordinator.selectPlannedAchievement(303)
        assertEquals(101, coordinator.state.value.highlightedRaGameId)
        assertEquals(202, coordinator.state.value.selectedRaAchievementId)
        assertEquals(303, coordinator.state.value.selectedPlannedAchievementId)

        assertEquals(SettingsCategory.LIBRARY_STORAGE, coordinator.state.value.focusedSettingsCategory)
        coordinator.moveFocusedSettingsCategory(1)
        assertEquals(SettingsCategory.DISPLAY_DUAL_SCREEN, coordinator.state.value.focusedSettingsCategory)

        coordinator.selectSettingsCategory(SettingsCategory.DISPLAY_DUAL_SCREEN)
        coordinator.moveFocusedSettingsSubcategory(1)
        assertEquals(SettingsSubcategory.DUAL_SCREEN_LAYOUT, coordinator.state.value.focusedSettingsSubcategory)

        coordinator.enterSettingsDetailFocus()
        assertTrue(coordinator.state.value.settingsDetailFocused)
        coordinator.setSettingsDetailItemCount(4)
        coordinator.moveSettingsDetailFocus(1)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        coordinator.activateFocusedSettingsItem()
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        assertTrue(coordinator.navigateSettingsBack())
        assertFalse(coordinator.state.value.settingsDetailFocused)
    }

    @Test
    fun sortedConsolesFolderMultiTierNavigationStepsBackThroughAllTiers() {
        val coordinator = DualScreenCoordinator()

        coordinator.openConsole(CONSOLES_FOLDER_ID)
        assertTrue(coordinator.state.value.inConsolesFolder)
        assertNull(coordinator.state.value.openedConsoleCategory)
        assertNull(coordinator.state.value.openedConsoleId)

        coordinator.openConsole(ConsoleCategory.HANDHELD.id)
        assertTrue(coordinator.state.value.inConsolesFolder)
        assertEquals(ConsoleCategory.HANDHELD, coordinator.state.value.openedConsoleCategory)
        assertNull(coordinator.state.value.openedConsoleId)

        coordinator.openConsole("gba")
        assertTrue(coordinator.state.value.inConsolesFolder)
        assertEquals(ConsoleCategory.HANDHELD, coordinator.state.value.openedConsoleCategory)
        assertEquals("gba", coordinator.state.value.openedConsoleId)
        assertEquals("gba", coordinator.state.value.selectedPlatformId)

        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleId)
        assertEquals(ConsoleCategory.HANDHELD, coordinator.state.value.openedConsoleCategory)
        assertEquals("gba", coordinator.state.value.highlightedConsoleId)

        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleCategory)
        assertTrue(coordinator.state.value.inConsolesFolder)
        assertEquals(ConsoleCategory.HANDHELD.id, coordinator.state.value.highlightedConsoleId)

        coordinator.closeOpenedConsole()
        assertFalse(coordinator.state.value.inConsolesFolder)
        assertEquals(CONSOLES_FOLDER_ID, coordinator.state.value.highlightedConsoleId)

        coordinator.openConsole(CONSOLES_FOLDER_ID)
        coordinator.openConsole(ConsoleCategory.HOME_CONSOLE.id)
        coordinator.openConsole("snes")
        coordinator.resetConsoleNavigation()
        assertFalse(coordinator.state.value.inConsolesFolder)
        assertNull(coordinator.state.value.openedConsoleCategory)
        assertNull(coordinator.state.value.openedConsoleId)
    }

    @Test
    fun customFolderTileNavigationAndCategoryGroupingMatchRules() {
        val coordinator = DualScreenCoordinator()
        coordinator.openConsole("snes")
        val customTile = customFolderTileId(7L)
        coordinator.openConsole(customTile)
        assertEquals(customTile, coordinator.state.value.openedConsoleId)
        assertEquals(7L, parseCustomFolderId(customTile))
        assertEquals("snes", coordinator.state.value.selectedPlatformId)

        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("gba"))
        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("nds"))
        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("psp"))
        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("atarilynx"))
        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("ngpc"))
        assertEquals(ConsoleCategory.HANDHELD, ConsoleCategory.categoryForPlatform("wonderswancolor"))
        assertEquals(ConsoleCategory.HOME_CONSOLE, ConsoleCategory.categoryForPlatform("snes"))
        assertEquals(ConsoleCategory.HOME_CONSOLE, ConsoleCategory.categoryForPlatform("ps2"))
        assertEquals(ConsoleCategory.HOME_CONSOLE, ConsoleCategory.categoryForPlatform("atari2600"))
        assertEquals(ConsoleCategory.HOME_CONSOLE, ConsoleCategory.categoryForPlatform("tg-cd"))
        assertEquals(ConsoleCategory.HYBRID, ConsoleCategory.categoryForPlatform("switch"))
        assertEquals(ConsoleCategory.ARCADE, ConsoleCategory.categoryForPlatform("arcade"))
        assertEquals(ConsoleCategory.ARCADE, ConsoleCategory.categoryForPlatform("fbneo"))
        assertEquals(ConsoleCategory.ARCADE, ConsoleCategory.categoryForPlatform("mame"))
        assertEquals(ConsoleCategory.ARCADE, ConsoleCategory.categoryForPlatform("neogeo"))
        assertEquals(ConsoleCategory.COMPUTERS_PORTS, ConsoleCategory.categoryForPlatform("dos"))
        assertEquals(ConsoleCategory.COMPUTERS_PORTS, ConsoleCategory.categoryForPlatform("scummvm"))
        assertEquals(ConsoleCategory.COMPUTERS_PORTS, ConsoleCategory.categoryForPlatform("pico8"))
        assertEquals(
            "No Games Detected. Add games in settings by selecting a Rom directory.",
            EMPTY_GAMES_MESSAGE
        )
    }

    @Test
    fun esdeCatalogUsesFullUsDisplayNamesAndPrimaryEsdeFolders() {
        val all = DefaultPlatforms.all
        assertEquals(85, all.size)
        assertEquals(85, all.map { it.id }.toSet().size)

        val byId = all.associateBy { it.id }
        assertEquals("Sega Genesis", byId.getValue("megadrive").displayName)
        assertEquals("genesis", byId.getValue("megadrive").primaryEsdeFolder())
        assertEquals("NEC TurboGrafx-16", byId.getValue("pcengine").displayName)
        assertEquals("tg16", byId.getValue("pcengine").primaryEsdeFolder())
        assertEquals("NEC TurboGrafx-CD", byId.getValue("tg-cd").displayName)
        assertEquals("tg-cd", byId.getValue("tg-cd").primaryEsdeFolder())
        assertEquals("Nintendo 3DS", byId.getValue("n3ds").displayName)
        assertEquals("n3ds", byId.getValue("n3ds").primaryEsdeFolder())
        assertEquals("Sony PlayStation", byId.getValue("psx").displayName)
        assertEquals("psx", byId.getValue("psx").primaryEsdeFolder())
        assertEquals("Super Nintendo Entertainment System", byId.getValue("snes").displayName)
        assertEquals("snes", byId.getValue("snes").primaryEsdeFolder())
    }
}
