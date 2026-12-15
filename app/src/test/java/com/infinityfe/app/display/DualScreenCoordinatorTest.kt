package com.infinityfe.app.display

import android.content.Intent
import android.content.pm.PackageManager
import android.view.Display
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.assignBottomDockSlot
import com.infinityfe.app.data.prefs.encodeBottomDockSlots
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.prefs.normalizeBottomDockSlots
import com.infinityfe.app.data.prefs.parseBottomDockSlots
import com.infinityfe.app.data.prefs.swapBottomDockSlots
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.LaunchFailureKind
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.session.PlaytimePolicy
import com.infinityfe.app.ui.components.ButtonPrompt
import com.infinityfe.app.ui.components.StorageHealthLevel
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.classifyStorageHealth
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.components.orderFlatCoverflowTiles
import com.infinityfe.app.ui.components.partitionAndOrderBottomPrompts
import com.infinityfe.app.ui.components.summarizeDownloadSpeeds
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.screens.plainEnglishGuideFor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.buildAppQuickActions
import com.infinityfe.app.ui.viewmodel.buildPageOptions
import com.infinityfe.app.ui.viewmodel.resolveActivePageOptionsMenuKind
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
    fun enablesCompanionForSingleScreenGame() {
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
            nowMs = 5_000L
        )
        assertFalse(coordinator.state.value.secondarySuppressedForSession)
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
        assertEquals(
            com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY,
            coordinator.cycleSection(-1)
        )
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)

        assertEquals(com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.ROMM_SERVER, coordinator.state.value.activeSection)
        assertEquals(com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.RETRO_ACHIEVEMENTS, coordinator.state.value.activeSection)
        assertEquals(com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.DOWNLOADS, coordinator.state.value.activeSection)
        assertEquals(com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)
        assertEquals(
            com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY,
            coordinator.cycleSection(1)
        )
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)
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
    fun settingsCategoryAndSubpageNavigationStepsBackCleanly() {
        val coordinator = DualScreenCoordinator()
        assertFalse(coordinator.navigateSettingsBack())

        // Drill-down sub-page opens under SYSTEM
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_PERMISSIONS)
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_PERMISSIONS, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        // First BACK returns from drill-down sub-page to parent category primary tab (SYSTEM_TAB)
        assertTrue(coordinator.navigateSettingsBack())
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        // Second BACK returns from primary tab to left sidebar
        assertTrue(coordinator.navigateSettingsBack())
        assertNull(coordinator.state.value.selectedSettingsCategory)
        assertNull(coordinator.state.value.selectedSettingsSubcategory)
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertFalse(coordinator.navigateSettingsBack())

        // Direct category selection opens LIBRARY_TAB inline immediately
        coordinator.selectSettingsCategory(SettingsCategory.LIBRARY)
        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.LIBRARY_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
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
    fun raAndSettingsTwoTierFocusAndL1R1CyclingNavigateCleanly() {
        val coordinator = DualScreenCoordinator()
        coordinator.highlightRaGame(101)
        coordinator.selectRaAchievement(202)
        coordinator.selectPlannedAchievement(303)
        assertEquals(101, coordinator.state.value.highlightedRaGameId)
        assertEquals(202, coordinator.state.value.selectedRaAchievementId)
        assertEquals(303, coordinator.state.value.selectedPlannedAchievementId)

        assertEquals(SettingsCategory.LIBRARY, coordinator.state.value.focusedSettingsCategory)
        coordinator.moveFocusedSettingsCategory(1)
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.focusedSettingsCategory)

        coordinator.enterSettingsDetailFocus()
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.EMULATORS_TAB, coordinator.state.value.selectedSettingsSubcategory)
        coordinator.setSettingsDetailItemCount(6)
        coordinator.moveSettingsDetailFocus(1)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        coordinator.activateFocusedSettingsItem()
        assertEquals(1, coordinator.state.value.settingsActivateNonce)

        // Coordinator helper preserves per-category row memory across 7-tab rail
        coordinator.cycleSettingsCategoryWhileInDetail(1)
        assertEquals(SettingsCategory.DISPLAY, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.DISPLAY_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        coordinator.cycleSettingsCategoryWhileInDetail(-1)
        assertEquals(SettingsCategory.EMULATORS, coordinator.state.value.selectedSettingsCategory)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        assertTrue(coordinator.navigateSettingsBack())
        assertFalse(coordinator.state.value.settingsDetailFocused)
        assertNull(coordinator.state.value.selectedSettingsCategory)
    }

    @Test
    fun flatSmartFolderAndPlatformNavigationReturnsDirectlyToCarousel() {
        val coordinator = DualScreenCoordinator()

        assertTrue(isSmartLibraryFolderId(FAVORITES_FOLDER_ID))
        assertTrue(isSmartLibraryFolderId(RECENT_FOLDER_ID))
        assertTrue(isSmartLibraryFolderId(COLLECTIONS_FOLDER_ID))
        assertFalse(isSmartLibraryFolderId("snes"))
        assertFalse(isSmartLibraryFolderId(ANDROID_APPS_PLATFORM_ID))

        coordinator.openConsole("snes")
        assertEquals("snes", coordinator.state.value.selectedPlatformId)

        coordinator.openConsole(FAVORITES_FOLDER_ID)
        assertFalse(coordinator.state.value.inConsolesFolder)
        assertNull(coordinator.state.value.openedConsoleCategory)
        assertEquals(FAVORITES_FOLDER_ID, coordinator.state.value.openedConsoleId)
        assertEquals(LocalLibraryViewMode.FAVORITES, coordinator.state.value.localLibraryViewMode)
        assertEquals("snes", coordinator.state.value.selectedPlatformId)

        coordinator.openConsole(RECENT_FOLDER_ID)
        assertEquals(RECENT_FOLDER_ID, coordinator.state.value.openedConsoleId)
        assertEquals(LocalLibraryViewMode.RECENT, coordinator.state.value.localLibraryViewMode)

        coordinator.openConsole(COLLECTIONS_FOLDER_ID)
        assertEquals(COLLECTIONS_FOLDER_ID, coordinator.state.value.openedConsoleId)
        assertEquals(LocalLibraryViewMode.COLLECTIONS, coordinator.state.value.localLibraryViewMode)

        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleId)
        assertEquals(COLLECTIONS_FOLDER_ID, coordinator.state.value.highlightedConsoleId)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)

        coordinator.openConsole("gba")
        assertEquals("gba", coordinator.state.value.openedConsoleId)
        assertEquals("gba", coordinator.state.value.selectedPlatformId)

        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleId)
        assertEquals("gba", coordinator.state.value.highlightedConsoleId)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)

        coordinator.openConsole("snes")
        coordinator.resetConsoleNavigation()
        assertFalse(coordinator.state.value.inConsolesFolder)
        assertNull(coordinator.state.value.openedConsoleCategory)
        assertNull(coordinator.state.value.openedConsoleId)
        assertNull(coordinator.state.value.highlightedConsoleId)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)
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
            "No games found yet. Pick your main games folder in Settings to get started.",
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

    @Test
    fun thorDisplayMetricsClassifiesTopWideAndBottomCompactDimensions() {
        val top420 = computeThorDisplayMetrics(widthDp = 731, heightDp = 411)
        assertEquals(ThorScreenClass.TOP_WIDE, top420.screenClass)
        assertTrue(top420.useTwoPaneLandscape)
        assertTrue(top420.isCompactHeight)
        assertFalse(top420.compactHud)

        val top480 = computeThorDisplayMetrics(widthDp = 640, heightDp = 360)
        assertEquals(ThorScreenClass.TOP_WIDE, top480.screenClass)
        assertTrue(top480.useTwoPaneLandscape)
        assertTrue(top480.isCompactHeight)
        assertTrue(top480.compactHud)

        val bottom420 = computeThorDisplayMetrics(widthDp = 472, heightDp = 411)
        assertEquals(ThorScreenClass.BOTTOM_COMPACT, bottom420.screenClass)
        assertFalse(bottom420.useTwoPaneLandscape)
        assertTrue(bottom420.isCompactHeight)
        assertTrue(bottom420.compactHud)

        val bottom480 = computeThorDisplayMetrics(widthDp = 413, heightDp = 360)
        assertEquals(ThorScreenClass.BOTTOM_COMPACT, bottom480.screenClass)
        assertFalse(bottom480.useTwoPaneLandscape)
        assertTrue(bottom480.isCompactHeight)
        assertTrue(bottom480.compactHud)

        assertEquals(
            1.0f,
            AynThorDisplays.SPLIT_PREVIEW_TOP_WEIGHT + AynThorDisplays.SPLIT_PREVIEW_BOTTOM_WEIGHT,
            0.0001f
        )
        assertEquals(1920f / 3160f, AynThorDisplays.SPLIT_PREVIEW_TOP_WEIGHT, 0.0001f)
        assertEquals(1240f / 3160f, AynThorDisplays.SPLIT_PREVIEW_BOTTOM_WEIGHT, 0.0001f)

        // Vertical Phone Test true AYN Thor clamshell proportions (16:9 full edge-to-edge Top + 31:27 centered Bottom at 1240:1920)
        val tallFit = computeVerticalTestViewports(availableWidthDp = 411f, availableHeightDp = 620f, dividerDp = 1f)
        assertEquals(411f, tallFit.topWidthDp, 0.01f)
        assertEquals(16f / 9f, tallFit.topWidthDp / tallFit.topHeightDp, 0.001f)
        assertEquals(31f / 27f, tallFit.bottomWidthDp / tallFit.bottomHeightDp, 0.001f)
        assertEquals(1240f / 1920f, tallFit.bottomWidthDp / tallFit.topWidthDp, 0.001f)
        assertEquals(tallFit.topHeightDp, tallFit.bottomHeightDp, 0.01f)
        assertEquals(
            tallFit.topWidthDp / AynThorDisplays.TOP_VIRTUAL_WIDTH_DP,
            tallFit.virtualDensityScale,
            0.0001f
        )
        assertEquals(
            tallFit.bottomWidthDp / AynThorDisplays.BOTTOM_VIRTUAL_WIDTH_DP,
            tallFit.virtualDensityScale,
            0.0001f
        )
        assertTrue(tallFit.topHeightDp + 1f + tallFit.bottomHeightDp <= 620.01f)

        val compactFit = computeVerticalTestViewports(availableWidthDp = 360f, availableHeightDp = 360f, dividerDp = 1f)
        assertTrue(compactFit.topWidthDp < 360f)
        assertEquals(16f / 9f, compactFit.topWidthDp / compactFit.topHeightDp, 0.001f)
        assertEquals(31f / 27f, compactFit.bottomWidthDp / compactFit.bottomHeightDp, 0.001f)
        assertEquals(1240f / 1920f, compactFit.bottomWidthDp / compactFit.topWidthDp, 0.001f)
        assertEquals(compactFit.topHeightDp, compactFit.bottomHeightDp, 0.01f)
        assertEquals(360f, compactFit.topHeightDp + 1f + compactFit.bottomHeightDp, 0.05f)
    }

    @Test
    fun displayDescriptorNormalizesPortraitNativeAynThorPanelsToLandscape() {
        val topPanel = DisplayDescriptor(0, "Built-in Top", 1080, 1920, 120f, 420, isDefault = true, isPresentation = false)
        assertEquals(1920, topPanel.landscapeWidthPx)
        assertEquals(1080, topPanel.landscapeHeightPx)
        assertEquals("16:9", topPanel.aspectLabel)
        assertEquals(ThorHardwareRole.THOR_TOP_16_9, classifyThorDisplay(topPanel))

        val bottomPanel = DisplayDescriptor(4, "Built-in Bottom", 1080, 1240, 60f, 420, isDefault = false, isPresentation = false)
        assertEquals(1240, bottomPanel.landscapeWidthPx)
        assertEquals(1080, bottomPanel.landscapeHeightPx)
        assertEquals("31:27 (1.15:1)", bottomPanel.aspectLabel)
        assertEquals(ThorHardwareRole.THOR_BOTTOM_31_27, classifyThorDisplay(bottomPanel))

        val external = DisplayDescriptor(5, "HDMI", 2560, 1440, 60f, 320, isDefault = false, isPresentation = true)
        assertEquals(ThorHardwareRole.EXTERNAL_LANDSCAPE, classifyThorDisplay(external))
    }

    @Test
    fun settingsSubpageSelectionOpensAndSingleBackReturnsToParentPrimaryTab() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSettingsCategory(SettingsCategory.CONTROLS)
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.CONTROLS_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        coordinator.selectSettingsSubcategory(SettingsSubcategory.CHILD_AND_GUEST_MODE)
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsSubcategory.CHILD_AND_GUEST_MODE, coordinator.state.value.selectedSettingsSubcategory)

        assertTrue(coordinator.navigateSettingsBack())
        assertTrue(coordinator.state.value.settingsDetailFocused)
        assertEquals(SettingsSubcategory.CONTROLS_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(SettingsCategory.CONTROLS, coordinator.state.value.selectedSettingsCategory)
    }

    @Test
    fun contextButtonPromptsUseDeclutteredLabelsAndOmitBackAtPageRoots() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)

        // State 1: Settings Left Category Rail root (omits L1/R1 and omits Back at page root)
        val rootPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertFalse(rootPrompts.any { it.key == "L2/R2" })
        assertFalse(rootPrompts.any { it.key == "B" })
        assertFalse(rootPrompts.any { it.key == "L1/R1" })
        assertEquals("Browse", rootPrompts.first { it.highlighted }.label)
        assertTrue(rootPrompts.any { it.key == "Y" && it.label == "Search" })
        assertTrue(rootPrompts.any { it.key == "Start" && it.label == "Controls" })
        assertTrue(rootPrompts.any { it.key == "Select" && it.label == "Pages" })

        // State 2: Direct primary tab focused (LIBRARY_TAB without scope jump omits L1/R1 and returns on B)
        coordinator.selectSettingsCategory(SettingsCategory.LIBRARY)
        val inlinePrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals("Select", inlinePrompts.first { it.highlighted }.label)
        assertFalse(inlinePrompts.any { it.key == "L1/R1" })
        assertTrue(inlinePrompts.any { it.key == "B" && it.label == "Back" })

        // State 3: Filterable tab focused (EMULATORS_TAB shows L1/R1 Filter + Y Search)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        val subpagePrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals("Select", subpagePrompts.first { it.highlighted }.label)
        assertTrue(subpagePrompts.any { it.key == "L1/R1" && it.label == "Filter" })
        assertTrue(subpagePrompts.any { it.key == "Y" && it.label == "Search" })
        assertTrue(subpagePrompts.any { it.key == "B" && it.label == "Back" })

        coordinator.selectSection(FrontendSection.DOWNLOADS)
        val dlPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertTrue(dlPrompts.any { it.key == "L1/R1" && it.label == "Tab" })
        assertFalse(dlPrompts.any { it.key == "B" })
    }

    @Test
    fun contextButtonPromptsAndPartitioningAdaptToAllFourGlyphStyles() {
        val sampleGame = GameEntity(
            id = 5L,
            platformId = "snes",
            uniqueKey = "snes:/roms/snes/Super Metroid.sfc",
            title = "Super Metroid",
            sortTitle = "Super Metroid",
            romPath = "/roms/snes/Super Metroid.sfc",
            fileName = "Super Metroid.sfc"
        )
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.LOCAL_LIBRARY)

        data class ExpectedStyleCase(
            val style: ButtonGlyphStyle,
            val confirm: String,
            val back: String,
            val favorite: String,
            val search: String,
            val leftBumper: String,
            val bumpers: String,
            val triggers: String,
            val select: String,
            val start: String
        )

        val cases = listOf(
            ExpectedStyleCase(ButtonGlyphStyle.XBOX, "A", "B", "X", "Y", "LB", "LB/RB", "LT/RT", "View", "Menu"),
            ExpectedStyleCase(ButtonGlyphStyle.PLAYSTATION, "✕", "○", "□", "△", "L1", "L1/R1", "L2/R2", "Create", "Opt"),
            ExpectedStyleCase(ButtonGlyphStyle.NINTENDO, "B", "A", "Y", "X", "L", "L/R", "ZL/ZR", "-", "+"),
            ExpectedStyleCase(ButtonGlyphStyle.GENERIC, "A", "B", "X", "Y", "L1", "L1/R1", "L2/R2", "Select", "Start")
        )

        cases.forEach { tc ->
            val settings = AppSettings(buttonGlyphStyle = tc.style)
            val prompts = contextButtonPromptsFor(
                InfinityUiState(coordinator = coordinator.state.value, settings = settings)
            )
            assertTrue("${tc.style} confirm", prompts.any { it.key == tc.confirm })
            assertTrue("${tc.style} search", prompts.any { it.key == tc.search })
            assertTrue("${tc.style} view", prompts.any { it.key == tc.favorite && it.label == "View" })
            assertFalse("${tc.style} brand moved to search", prompts.any { it.key == tc.bumpers && it.label == "Brand" })
            assertTrue("${tc.style} start controls", prompts.any { it.key == tc.start && it.label == "Controls" })
            assertTrue("${tc.style} select pages", prompts.any { it.key == tc.select && it.label == "Pages" })

            val modalPrompts = contextButtonPromptsFor(
                InfinityUiState(coordinator = coordinator.state.value, settings = settings, detailGame = sampleGame),
                inDetailModal = true
            )
            assertTrue("${tc.style} modal hide bumper", modalPrompts.any { it.key == tc.leftBumper && it.label == "Hide" })
            assertTrue("${tc.style} modal favorite", modalPrompts.any { it.key == tc.favorite && it.label == "Favorite" })
            assertTrue("${tc.style} modal back", modalPrompts.any { it.key == tc.back && it.label == "Close" })

            val raw = listOf(
                ButtonPrompt(tc.confirm, "Play", highlighted = true),
                ButtonPrompt(tc.select, "Apps"),
                ButtonPrompt(tc.back, "Back"),
                ButtonPrompt(tc.triggers, "Pages"),
                ButtonPrompt(tc.favorite, "Favorite"),
                ButtonPrompt(tc.bumpers, "Brand"),
                ButtonPrompt(tc.search, "Search"),
                ButtonPrompt(tc.start, "Settings")
            )
            val (leftOrdered, rightOrdered) = partitionAndOrderBottomPrompts(raw, tc.style)
            assertEquals(listOf(tc.bumpers, tc.triggers, tc.select), leftOrdered.map { it.key })
            assertEquals(listOf(tc.start, tc.search, tc.favorite, tc.back, tc.confirm), rightOrdered.map { it.key })
        }

        val generationCases = ButtonGlyphGeneration.entries
        generationCases.forEach { gen ->
            val glyphs = buttonGlyphsFor(gen)
            val settings = AppSettings(buttonGlyphStyle = gen.style, buttonGlyphGeneration = gen)
            val prompts = contextButtonPromptsFor(
                InfinityUiState(coordinator = coordinator.state.value, settings = settings)
            )
            assertTrue("$gen confirm", prompts.any { it.key == glyphs.confirm })
            assertTrue("$gen search", prompts.any { it.key == glyphs.search })
            assertTrue("$gen view", prompts.any { it.key == glyphs.favorite && it.label == "View" })
            assertFalse("$gen brand moved to search", prompts.any { it.key == glyphs.bumpers && it.label == "Brand" })
            assertTrue("$gen start controls", prompts.any { it.key == glyphs.start && it.label == "Controls" })
            assertTrue("$gen select pages", prompts.any { it.key == glyphs.select && it.label == "Pages" })

            val raw = listOf(
                ButtonPrompt(glyphs.confirm, "Play", highlighted = true),
                ButtonPrompt(glyphs.select, "Apps"),
                ButtonPrompt(glyphs.back, "Back"),
                ButtonPrompt(glyphs.triggers, "Pages"),
                ButtonPrompt(glyphs.favorite, "Favorite"),
                ButtonPrompt(glyphs.bumpers, "Brand"),
                ButtonPrompt(glyphs.search, "Search"),
                ButtonPrompt(glyphs.start, "Settings")
            )
            val (leftOrdered, rightOrdered) = partitionAndOrderBottomPrompts(raw, gen.style, gen)
            assertEquals(listOf(glyphs.bumpers, glyphs.triggers, glyphs.select), leftOrdered.map { it.key })
            assertEquals(listOf(glyphs.start, glyphs.search, glyphs.favorite, glyphs.back, glyphs.confirm), rightOrdered.map { it.key })
        }
    }

    @Test
    fun pauseResumeAndHeartbeatComputeAccuratePlaytimeAndClampUnattendedGaps() {
        var wallMs = 1_000_000L
        var elapsedMs = 50_000L
        val coordinator = DualScreenCoordinator(
            wallClockMs = { wallMs },
            elapsedClockMs = { elapsedMs }
        )

        coordinator.startGameSession(
            gameId = 42L,
            title = "Chrono Trigger",
            platformId = "snes",
            platformName = "Super Nintendo",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "Snes9x",
            emulatorUsesDualScreen = false,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )

        elapsedMs += 20_000L
        wallMs += 20_000L
        val beat = coordinator.recordActiveSessionHeartbeat()
        assertEquals(20L, beat?.accumulatedActiveSeconds)

        elapsedMs += 10_000L
        wallMs += 10_000L
        val paused = coordinator.toggleActiveSessionPaused()
        assertTrue(paused?.isPaused == true)
        assertEquals(30L, paused?.accumulatedActiveSeconds)

        // Idle time while paused must not accumulate
        elapsedMs += 120_000L
        wallMs += 120_000L
        assertEquals(30L, coordinator.state.value.activeSession?.currentActiveSeconds(elapsedMs, wallMs))

        val resumed = coordinator.toggleActiveSessionPaused()
        assertFalse(resumed?.isPaused ?: true)

        elapsedMs += 15_000L
        wallMs += 15_000L
        val completed = coordinator.endGameSession()
        assertEquals(45L, completed?.elapsedSeconds)

        // Second session with > 4h runaway gap clamps at MAX_UNATTENDED_GAP_SECONDS
        coordinator.startGameSession(
            gameId = 43L,
            title = "EarthBound",
            platformId = "snes",
            platformName = "Super Nintendo",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "Snes9x",
            emulatorUsesDualScreen = false,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )
        elapsedMs += 20_000L * 1000L
        wallMs += 20_000L * 1000L
        val clampedCompleted = coordinator.endGameSession()
        assertEquals(PlaytimePolicy.MAX_UNATTENDED_GAP_SECONDS, clampedCompleted?.elapsedSeconds)
    }

    @Test
    fun launchFallbackStateNavigationAndVerifyPromptsWorkAsExpected() {
        val coordinator = DualScreenCoordinator()
        val fallback = LaunchFallbackState(
            gameId = 77L,
            gameTitle = "Castlevania",
            platformId = "nds",
            platformName = "Nintendo DS",
            failureKind = LaunchFailureKind.EMULATOR_NOT_INSTALLED,
            failureReason = "melonDS missing",
            missingPackage = "me.magnum.melonds"
        )

        coordinator.openLaunchFallback(fallback)
        assertNotNull(coordinator.state.value.launchFallback)
        assertEquals(0, coordinator.state.value.launchFallbackFocusIndex)

        coordinator.moveLaunchFallbackFocus(1, 3)
        assertEquals(1, coordinator.state.value.launchFallbackFocusIndex)
        com.infinityfe.app.ui.input.ControllerFeedback.consumeBoundaryBump()
        coordinator.moveLaunchFallbackFocus(-2, 3)
        assertEquals(0, coordinator.state.value.launchFallbackFocusIndex)
        coordinator.moveLaunchFallbackFocus(-1, 3)
        assertEquals(0, coordinator.state.value.launchFallbackFocusIndex)
        assertTrue(com.infinityfe.app.ui.input.ControllerFeedback.consumeBoundaryBump())

        val fallbackPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals("Select", fallbackPrompts.first { it.highlighted }.label)
        assertTrue(fallbackPrompts.any { it.key == "B" && it.label == "Dismiss" })

        coordinator.closeLaunchFallback()
        assertNull(coordinator.state.value.launchFallback)
        assertEquals(0, coordinator.state.value.launchFallbackFocusIndex)

        val ndsGame = GameEntity(
            id = 77L,
            platformId = "nds",
            uniqueKey = "nds|castlevania.nds",
            title = "Castlevania",
            sortTitle = "castlevania",
            fileName = "castlevania.nds"
        )
        // Fixed 4-slot GameDetailDialog (no launch button): 0=Choose Emu, 1=Collections, 2=Notes, 3=Scrape
        coordinator.openDetailModal(77L)
        val emuPrompts = contextButtonPromptsFor(
            uiState = InfinityUiState(
                coordinator = coordinator.state.value,
                allGames = listOf(ndsGame),
                detailGame = ndsGame
            ),
            inDetailModal = true
        )
        assertEquals("Pick Player", emuPrompts.first { it.highlighted }.label)

        coordinator.moveDetailModalFocus(1, 4)
        val detailPrompts = contextButtonPromptsFor(
            uiState = InfinityUiState(
                coordinator = coordinator.state.value,
                allGames = listOf(ndsGame),
                detailGame = ndsGame
            ),
            inDetailModal = true
        )
        assertEquals("Collections", detailPrompts.first { it.highlighted }.label)
    }

    @Test
    fun resolveTargetSecondaryDisplayHandlesPrimaryOrSwappedHostAndPowerState() {
        val top = DisplayDescriptor(0, "Built-in Top", 1920, 1080, 120f, 369, isDefault = true, isPresentation = false, isOn = true)
        val bottom = DisplayDescriptor(4, "Screen-2", 1240, 1080, 120f, 369, isDefault = false, isPresentation = true, isOn = true)
        val offExternal = DisplayDescriptor(5, "HDMI", 1920, 1080, 60f, 320, isDefault = false, isPresentation = true, isOn = false)

        val singleTopology = DisplayTopology(allDisplays = listOf(top), primaryDisplay = top, secondaryDisplay = null)
        assertNull(resolveTargetSecondaryDisplay(singleTopology, hostDisplayId = 0))

        val dualTopology = DisplayTopology(allDisplays = listOf(top, bottom), primaryDisplay = top, secondaryDisplay = bottom)
        assertEquals(bottom, resolveTargetSecondaryDisplay(dualTopology, hostDisplayId = 0))
        // If host is running on display 4, target flips cleanly to display 0 instead of covering host
        assertEquals(top, resolveTargetSecondaryDisplay(dualTopology, hostDisplayId = 4))

        // Prefers active ON non-default display over an OFF secondary display
        assertEquals(bottom, resolveSecondaryDisplay(listOf(top, offExternal, bottom), preferredDisplayId = null))
    }

    @Test
    fun secondaryLaunchAndFinishGuardsPreventFrame1RaceAndRespectFlags() {
        val bottomOn = DisplayDescriptor(4, "Screen-2", 1240, 1080, 120f, 369, isDefault = false, isPresentation = true, isOn = true)
        val bottomOff = bottomOn.copy(isOn = false)

        // Frame 1 unhydrated state must NEVER trigger self-finish on SecondaryDisplayActivity
        assertFalse(shouldSecondaryActivityFinish(isHydrated = false, isDualScreenActive = false, hasDualDisplays = false))
        assertFalse(shouldSecondaryActivityFinish(isHydrated = true, isDualScreenActive = true, hasDualDisplays = true))
        assertTrue(shouldSecondaryActivityFinish(isHydrated = true, isDualScreenActive = false, hasDualDisplays = true))
        assertTrue(shouldSecondaryActivityFinish(isHydrated = true, isDualScreenActive = true, hasDualDisplays = false))

        val coordinator = DualScreenCoordinator()
        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = false,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
        assertTrue(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = false,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOff,
                coord = coordinator.state.value
            )
        )

        coordinator.setSecondaryExternalActivityOpen(true)
        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )

        coordinator.markUserDismissedSecondary(true)
        coordinator.requestReopenSecondary()
        assertFalse(coordinator.state.value.userDismissedSecondary)
        assertFalse(coordinator.state.value.secondaryExternalActivityOpen)
        assertTrue(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
    }

    @Test
    fun bottomDockSlotsNormalizeDeduplicateAssignClearAndEncodeRoundTrip() {
        val empty = parseBottomDockSlots(null)
        assertEquals(BOTTOM_DOCK_SLOT_COUNT, empty.size)
        assertTrue(empty.all { it.isEmpty() })

        // Deduplicates duplicate packages while preserving first slot position
        val normalized = normalizeBottomDockSlots(listOf(" com.discord ", "com.spotify", "com.discord", "", "com.chrome", "extra.ignored"))
        assertEquals(listOf("com.discord", "com.spotify", "", "", "com.chrome"), normalized)

        // Assigning existing package to a new slot removes duplicate from old slot
        val moved = assignBottomDockSlot(normalized, slotIndex = 3, packageName = "com.discord")
        assertEquals(listOf("", "com.spotify", "", "com.discord", "com.chrome"), moved)

        // Clearing slot and encoding/decoding preserves exact slots
        val cleared = assignBottomDockSlot(moved, slotIndex = 1, packageName = null)
        assertEquals(listOf("", "", "", "com.discord", "com.chrome"), cleared)
        assertEquals(cleared, parseBottomDockSlots(encodeBottomDockSlots(cleared)))

        // Out-of-bounds slot index is a safe no-op
        assertEquals(cleared, assignBottomDockSlot(cleared, slotIndex = 99, packageName = "com.test"))
    }

    @Test
    fun smartAppRoutingDefaultsGamesTopAppsBottomAndFiltersDrawerAlphabetically() {
        val retroGame = AndroidAppInfo(
            packageName = "com.miHoYo.GenshinImpact",
            label = "Genshin Impact",
            isAutoDetectedGame = true,
            isGame = true,
            icon = null,
            isFavorite = true,
            isHidden = false,
            isPinnedGame = false,
            preferredDisplayMode = "AUTO",
            launchCount = 5,
            lastLaunchedAt = 100L
        )
        val utilityApp = AndroidAppInfo(
            packageName = "com.discord",
            label = "Discord",
            isAutoDetectedGame = false,
            isGame = false,
            icon = null,
            isFavorite = false,
            isHidden = false,
            isPinnedGame = false,
            preferredDisplayMode = "AUTO",
            launchCount = 2,
            lastLaunchedAt = 50L
        )
        val hiddenApp = utilityApp.copy(packageName = "com.hidden", label = "Hidden Tool", isHidden = true)

        // AUTO routing: Games -> Top (onBottom=false), Non-games -> Bottom (onBottom=true)
        assertFalse(resolveAppLaunchOnBottomScreen(retroGame))
        assertTrue(resolveAppLaunchOnBottomScreen(utilityApp))

        // Per-app remembered defaults & explicit overrides
        assertTrue(resolveAppLaunchOnBottomScreen(retroGame.copy(preferredDisplayMode = "BOTTOM")))
        assertFalse(resolveAppLaunchOnBottomScreen(utilityApp.copy(preferredDisplayMode = "TOP")))
        assertFalse(resolveAppLaunchOnBottomScreen(utilityApp.copy(preferredDisplayMode = "BOTTOM"), explicitOverride = false))
        assertTrue(resolveAppLaunchOnBottomScreen(retroGame.copy(preferredDisplayMode = "TOP"), explicitOverride = true))

        // Drawer excludes hidden items and sorts alphabetically
        val visible = visibleAppDrawerApps(listOf(retroGame, utilityApp, hiddenApp), query = "")
        assertEquals(listOf("com.discord", "com.miHoYo.GenshinImpact"), visible.map { it.packageName })
        assertEquals(listOf("com.discord"), visibleAppDrawerApps(visible, query = "disc").map { it.packageName })
    }

    @Test
    fun appDrawerSeparatesTouchAndControllerFocusAndBuildsQuickActions() {
        val coordinator = DualScreenCoordinator()

        // Touch open does NOT steal controller focus
        coordinator.openAppDrawer(controllerFocused = false)
        assertTrue(coordinator.state.value.isAppDrawerOpen)
        assertFalse(coordinator.state.value.appDrawerControllerFocused)

        // Select button toggles controller focus cleanly
        coordinator.toggleAppDrawerFromController()
        assertTrue(coordinator.state.value.isAppDrawerOpen)
        assertTrue(coordinator.state.value.appDrawerControllerFocused)

        coordinator.toggleAppDrawerFromController()
        assertFalse(coordinator.state.value.isAppDrawerOpen)
        assertFalse(coordinator.state.value.appDrawerControllerFocused)

        val app = AndroidAppInfo(
            packageName = "com.discord",
            label = "Discord",
            isAutoDetectedGame = false,
            isGame = false,
            icon = null,
            isFavorite = false,
            isHidden = false,
            isPinnedGame = false,
            preferredDisplayMode = "AUTO",
            launchCount = 0,
            lastLaunchedAt = 0L
        )
        val actionsFromDrawer = buildAppQuickActions(
            app = app,
            isDualScreen = true,
            dockSlots = listOf("com.spotify", "", "", "", ""),
            contextSlotIndex = null
        )
        assertTrue(actionsFromDrawer.any { it.id == "launch_top" })
        assertTrue(actionsFromDrawer.any { it.id == "launch_bottom" })
        assertEquals(1, actionsFromDrawer.first { it.id == "pin_next_dock_slot" }.slotIndex)
    }

    @Test
    fun homeIntentResetAndBackgroundHideLifecycleManageSecondarySafely() {
        val bottomOn = DisplayDescriptor(4, "Screen-2", 1240, 1080, 60f, 369, isDefault = false, isPresentation = true, isOn = true)
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.openAppDrawer(controllerFocused = true, assignDockSlot = 2)
        coordinator.markUserDismissedSecondary(true)
        coordinator.setSecondaryHiddenForBackground(true)

        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
        assertTrue(shouldSecondaryMoveToBackground(coordinator.state.value))

        // Active in-game companion keeps bottom screen alive when MainActivity backgrounds
        coordinator.startGameSession(
            gameId = 7L,
            title = "Chrono Trigger",
            platformId = "snes",
            platformName = "SNES",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "Snes9x",
            emulatorUsesDualScreen = false,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )
        assertFalse(shouldSecondaryMoveToBackground(coordinator.state.value))

        // Home button preserves current page/section while clearing transient blockers and re-asserting Secondary
        coordinator.endGameSession()
        coordinator.beginTextEdit("settings_romm_url")
        val prevNonce = coordinator.state.value.reopenSecondaryNonce
        coordinator.handleHomeIntentReset()

        val afterHome = coordinator.state.value
        assertEquals(FrontendSection.SETTINGS, afterHome.activeSection)
        assertNull(afterHome.activeTextEditId)
        assertFalse(afterHome.appDrawerControllerFocused)
        assertFalse(afterHome.userDismissedSecondary)
        assertFalse(afterHome.secondaryHiddenForBackground)
        assertFalse(afterHome.secondaryExternalActivityOpen)
        assertTrue(afterHome.reopenSecondaryNonce > prevNonce)
        assertFalse(shouldSecondaryMoveToBackground(afterHome))

        // Foreground restore brings Secondary back to front even if secondaryActivityAlive is already true
        coordinator.setSecondaryAlive(true)
        assertTrue(
            shouldRestoreSecondaryOnPrimaryForeground(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
        coordinator.setSecondaryExternalActivityOpen(true)
        assertFalse(
            shouldRestoreSecondaryOnPrimaryForeground(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value
            )
        )
    }

    @Test
    fun contextButtonPromptsAdaptForTextEditSearchBarSteppersPageOptionsAndDetailModal() {
        val coordinator = DualScreenCoordinator()

        // 1. Active Text Edit Mode
        coordinator.beginTextEdit("settings_romm_url")
        val editPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals(2, editPrompts.size)
        assertEquals("Done", editPrompts[0].label)
        assertEquals("Close Keyboard", editPrompts[1].label)
        coordinator.endTextEdit()

        // 2. Page Options Menu active
        coordinator.openPageOptionsMenu(PageOptionsMenuKind.LOCAL_LIBRARY)
        val menuPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertTrue(menuPrompts.any { it.label == "Select" })
        assertTrue(menuPrompts.any { it.label == "Close" })
        coordinator.closePageOptionsMenu()

        // 3. Page Search Bar focused (RomM connected)
        coordinator.selectSection(FrontendSection.ROMM_SERVER)
        coordinator.setPageSearchBarFocused(true)
        val rommSearchPrompts = contextButtonPromptsFor(
            InfinityUiState(
                coordinator = coordinator.state.value,
                rommState = RommUiState(isConnected = true)
            )
        )
        assertEquals("Type", rommSearchPrompts.first { it.highlighted }.label)
        assertTrue(rommSearchPrompts.any { it.key == "B" && it.label == "Back" })
        coordinator.setPageSearchBarFocused(false)

        // 4. Settings focused item metadata: TEXT_FIELD and STEPPER
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.CONTROLS)
        val categoryPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertFalse(categoryPrompts.any { it.key == "LB/RB" })

        coordinator.selectSettingsSubcategory(SettingsSubcategory.CONTROLS_TAB)
        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "deadzone",
                title = "Deadzone",
                kind = SettingsControlKind.STEPPER,
                secondaryLabel = "Reset"
            )
        )
        val stepperPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals("Step", stepperPrompts.first { it.highlighted }.label)
        assertTrue(stepperPrompts.any { it.key == "X" && it.label == "Reset" })
        assertTrue(stepperPrompts.any { it.key == "B" && it.label == "Back" })

        coordinator.setFocusedSettingsItemMeta(
            FocusedSettingsItemMeta(
                key = "rom_path",
                title = "ROM Path",
                kind = SettingsControlKind.TEXT_FIELD
            )
        )
        val textFieldPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertEquals("Type", textFieldPrompts.first { it.highlighted }.label)

        // 5. Game Detail Modal Notes & Scrape Title slots (fixed indices 2 and 3)
        val sampleGame = GameEntity(
            id = 5L,
            platformId = "snes",
            uniqueKey = "snes:/roms/snes/Super Metroid.sfc",
            title = "Super Metroid",
            sortTitle = "Super Metroid",
            romPath = "/roms/snes/Super Metroid.sfc",
            fileName = "Super Metroid.sfc"
        )
        coordinator.openDetailModal(5L)
        repeat(2) { coordinator.moveDetailModalFocus(1, 4) }
        val notesModalPrompts = contextButtonPromptsFor(
            InfinityUiState(coordinator = coordinator.state.value, detailGame = sampleGame),
            inDetailModal = true
        )
        assertEquals("Keyboard", notesModalPrompts.first { it.highlighted }.label)
    }

    @Test
    fun buildPageOptionsProducesContextSpecificOptionIds() {
        val base = InfinityUiState(
            allGamesCount = 12,
            availableRegions = listOf("USA", "JPN"),
            rommState = RommUiState(isConnected = true, serverUrl = "https://romm.local", totalRoms = 10),
            raState = RaUiState(isLoggedIn = true, username = "player1", activeSubTab = RaSubTab.MY_GAMES)
        )

        val libraryItems = buildPageOptions(base, PageOptionsMenuKind.LOCAL_LIBRARY)
        val libraryOpts = libraryItems.map { it.id }
        assertTrue(libraryOpts.containsAll(listOf("cycle_sort", "toggle_favorites", "cycle_completion_status", "toggle_hide_clones", "cycle_region", "scan_library")))
        assertFalse(libraryOpts.contains("close"))
        assertFalse(libraryOpts.contains("cycle_view"))
        assertEquals("L3", libraryItems.first { it.id == "cycle_sort" }.assignedButtonGlyph)

        val androidOpts = buildPageOptions(base, PageOptionsMenuKind.ANDROID_FOLDER).map { it.id }
        assertTrue(androidOpts.containsAll(listOf("toggle_tab", "refresh_apps")))
        assertFalse(androidOpts.contains("close"))

        val rommOpts = buildPageOptions(base, PageOptionsMenuKind.ROMM).map { it.id }
        assertTrue(rommOpts.containsAll(listOf("refresh", "load_more", "disconnect")))
        assertFalse(rommOpts.contains("close"))

        val raOpts = buildPageOptions(base, PageOptionsMenuKind.RETRO_ACHIEVEMENTS).map { it.id }
        assertTrue(raOpts.containsAll(listOf("cycle_filter", "refresh", "logout")))
        assertFalse(raOpts.contains("close"))

        val dlOpts = buildPageOptions(base, PageOptionsMenuKind.DOWNLOADS).map { it.id }
        assertTrue(dlOpts.containsAll(listOf("scrape_missing", "rescrape_all", "scan_library", "clear_finished")))
        assertFalse(dlOpts.contains("close"))

        val settingsOpts = buildPageOptions(base, PageOptionsMenuKind.SETTINGS).map { it.id }
        assertTrue(settingsOpts.containsAll(listOf("settings_search", "scan_library", "open_all_apps")))
        assertFalse(settingsOpts.contains("scrape_missing"))
        assertFalse(settingsOpts.contains("close"))

        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        assertEquals(PageOptionsMenuKind.SETTINGS, resolveActivePageOptionsMenuKind(InfinityUiState(coordinator = coordinator.state.value)))
    }

    @Test
    fun companionDownloadSpeedSummaryAndStorageVolumeHealthBehaveDeterministically() {
        val empty = summarizeDownloadSpeeds(emptyList())
        assertEquals(0L, empty.currentBytesPerSec)
        assertEquals(0L, empty.peakBytesPerSec)
        assertEquals(0L, empty.averageActiveBytesPerSec)

        val summary = summarizeDownloadSpeeds(listOf(0L, 1_000_000L, 5_000_000L, 3_000_000L))
        assertEquals(3_000_000L, summary.currentBytesPerSec)
        assertEquals(5_000_000L, summary.peakBytesPerSec)
        assertEquals(3_000_000L, summary.averageActiveBytesPerSec)

        assertEquals(StorageHealthLevel.NORMAL, classifyStorageHealth(0.55f))
        assertEquals(StorageHealthLevel.WARNING, classifyStorageHealth(0.84f))
        assertEquals(StorageHealthLevel.CRITICAL, classifyStorageHealth(0.95f))

        val sdVolume = StorageVolumeInfo(
            id = "sd_1",
            label = "SD Card",
            path = "/storage/1234-ABCD",
            isRemovable = true,
            isRomRoot = true,
            usedBytes = 85L * 1024 * 1024 * 1024,
            freeBytes = 15L * 1024 * 1024 * 1024,
            totalBytes = 100L * 1024 * 1024 * 1024
        )
        assertEquals(85, sdVolume.usedPercentInt)
        assertEquals(StorageHealthLevel.WARNING, sdVolume.healthLevel)
    }

    @Test
    fun plainEnglishSettingsGuideCoversCategoriesSubpagesAndFocusedItems() {
        val glyphs = buttonGlyphsFor(com.infinityfe.app.data.prefs.ButtonGlyphStyle.XBOX)
        SettingsCategory.entries.forEach { cat ->
            val guide = plainEnglishGuideFor(
                category = cat,
                subcategory = null,
                focusedMeta = null,
                isDetailFocused = false,
                isEditingText = false,
                glyphs = glyphs
            )
            assertEquals(cat.label, guide.headline)
            assertTrue(guide.explanation.length > 30)
            assertNotNull(guide.tip)
        }

        SettingsSubcategory.entries.forEach { sub ->
            val guide = plainEnglishGuideFor(
                category = SettingsCategory.entries.firstOrNull { sub in it.subcategories } ?: SettingsCategory.LIBRARY,
                subcategory = sub,
                focusedMeta = null,
                isDetailFocused = false,
                isEditingText = false,
                glyphs = glyphs
            )
            assertEquals(sub.label, guide.headline)
            assertTrue(guide.explanation.length > 30)
        }

        val itemGuide = plainEnglishGuideFor(
            category = SettingsCategory.SYSTEM,
            subcategory = SettingsSubcategory.SYSTEM_PERMISSIONS,
            focusedMeta = FocusedSettingsItemMeta(
                key = "sys_home_settings",
                title = "Default Home Launcher",
                kind = SettingsControlKind.ACTION
            ),
            isDetailFocused = true,
            isEditingText = false,
            glyphs = glyphs
        )
        assertEquals("Default Home Launcher", itemGuide.headline)
        assertTrue(itemGuide.explanation.contains("Home App", ignoreCase = true))
        assertNotNull(itemGuide.tip)

        assertTrue(SettingsSubcategory.EMULATORS_TAB in SettingsCategory.EMULATORS.subcategories)
        assertEquals(SettingsCategory.EMULATORS, SettingsCategory.parentOf(SettingsSubcategory.EMULATORS_TAB))
        listOf("emu_auto_detect", "emu_manage_all", "emu_console_snes").forEach { key ->
            val emuGuide = plainEnglishGuideFor(
                category = SettingsCategory.EMULATORS,
                subcategory = SettingsSubcategory.EMULATORS_TAB,
                focusedMeta = FocusedSettingsItemMeta(
                    key = key,
                    title = key,
                    kind = SettingsControlKind.ACTION
                ),
                isDetailFocused = true,
                isEditingText = false,
                glyphs = glyphs
            )
            assertTrue(emuGuide.explanation.length > 25)
        }
    }

    @Test
    fun fullScreenEmulatorPickerTargetLifecycleCoversPlatformAndGameScopes() {
        val coordinator = DualScreenCoordinator()
        assertNull(coordinator.state.value.emulatorPickerTarget)

        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.EMULATORS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        coordinator.openEmulatorPickerForPlatform("snes")
        assertEquals(EmulatorPickerTarget.Platform("snes"), coordinator.state.value.emulatorPickerTarget)

        coordinator.closeEmulatorPicker()
        assertNull(coordinator.state.value.emulatorPickerTarget)
        assertEquals(SettingsSubcategory.EMULATORS_TAB, coordinator.state.value.selectedSettingsSubcategory)

        coordinator.openEmulatorPickerForPlatform("gba")
        coordinator.exitSettingsDetailFocus()
        assertNull(coordinator.state.value.emulatorPickerTarget)

        coordinator.selectSection(FrontendSection.LOCAL_LIBRARY)
        coordinator.openDetailModal(42L)
        coordinator.openEmulatorPickerForGame(42L)
        assertEquals(EmulatorPickerTarget.Game(42L), coordinator.state.value.emulatorPickerTarget)

        coordinator.closeDetailModal()
        assertNull(coordinator.state.value.emulatorPickerTarget)
        assertNull(coordinator.state.value.detailModalGameId)

        coordinator.openEmulatorPickerForPlatform("psx")
        coordinator.selectSection(FrontendSection.ROMM_SERVER)
        assertNull(coordinator.state.value.emulatorPickerTarget)
    }

    @Test
    fun settingsGridFocusMovementAndBoundaryHandling() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        coordinator.setSettingsDetailItemCount(7)

        // Row 1: items 0, 1, 2, 3 (col 0..3)
        // Row 2: items 4, 5, 6 (col 0..2)
        val positions = mapOf(
            0 to Pair(1, 0),
            1 to Pair(1, 1),
            2 to Pair(1, 2),
            3 to Pair(1, 3),
            4 to Pair(2, 0),
            5 to Pair(2, 1),
            6 to Pair(2, 2)
        )
        coordinator.setSettingsGridPositions(positions)

        // Starting at index 0 (row 1, col 0)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // Moving down goes straight to row 2 col 0 -> item 4
        coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = 4)
        assertEquals(4, coordinator.state.value.focusedSettingsItemIndex)

        // Moving down again at last row does not move
        coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = 4)
        assertEquals(4, coordinator.state.value.focusedSettingsItemIndex)

        // Moving up returns to row 1 col 0 -> item 0
        coordinator.moveSettingsGridFocus(deltaRow = -1, deltaCol = 0, columns = 4)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // Moving left at col 0 stops at edge
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = -1, columns = 4)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // Move to col 3 (item 3)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 4) // 1
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 4) // 2
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 4) // 3
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // Move right at edge of row stops (no wrap)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 4)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // Move down from col 3 to row 2 (which only has cols 0..2): clamps to closest col (col 2 -> item 6)
        coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = 4)
        assertEquals(6, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun settingsGridFocusMovementWithSlot0ToggleAnd3Columns() {
        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.EMULATORS_TAB)
        coordinator.setSettingsDetailItemCount(7) // Slot 0 (Toggle) + 6 consoles

        // Slot 0 (Toggle Card): Row 0, Col 0
        // Row 1 (Consoles 1..3): Cols 0, 1, 2
        // Row 2 (Consoles 4..6): Cols 0, 1, 2
        val positions = mapOf(
            0 to Pair(0, 0),
            1 to Pair(1, 0),
            2 to Pair(1, 1),
            3 to Pair(1, 2),
            4 to Pair(2, 0),
            5 to Pair(2, 1),
            6 to Pair(2, 2)
        )
        coordinator.setSettingsGridPositions(positions)

        // Starts at Slot 0 (Toggle Row)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // D-pad DOWN from Slot 0 moves to Row 1, Col 0 -> item 1
        coordinator.moveSettingsGridFocus(deltaRow = 1, deltaCol = 0, columns = 3)
        assertEquals(1, coordinator.state.value.focusedSettingsItemIndex)

        // D-pad RIGHT moves across the 3 columns: 1 -> 2 -> 3
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 3)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 3)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // D-pad RIGHT at edge of 3-column row stops (no wrap)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 3)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        // D-pad UP from item 3 (Row 1, Col 2) moves up to Row 0 -> Slot 0 (the toggle card)
        coordinator.moveSettingsGridFocus(deltaRow = -1, deltaCol = 0, columns = 3)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)

        // D-pad LEFT at Slot 0 stops (only col 0 exists)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = -1, columns = 3)
        assertEquals(0, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun bottomDockSlotCountSwapTopPickerFlagAndEditModeLifecycleWorkCleanly() {
        assertEquals(2, normalizeBottomDockSlotCount(0))
        assertEquals(2, normalizeBottomDockSlotCount(2))
        assertEquals(5, normalizeBottomDockSlotCount(5))
        assertEquals(6, normalizeBottomDockSlotCount(6))
        assertEquals(6, normalizeBottomDockSlotCount(8))
        assertEquals(6, normalizeBottomDockSlotCount(15))

        val sixSlots = normalizeBottomDockSlots(
            listOf("pkg.a", "pkg.b", "", "pkg.d", "pkg.e", "pkg.f", "pkg.g", "pkg.h"),
            slotCount = 6
        )
        assertEquals(6, sixSlots.size)

        val swapped = swapBottomDockSlots(sixSlots, fromIndex = 0, toIndex = 2, slotCount = 6)
        assertEquals("", swapped[0])
        assertEquals("pkg.b", swapped[1])
        assertEquals("pkg.a", swapped[2])
        assertEquals("pkg.f", swapped[5])

        // Out-of-bounds or same-index swap is a safe no-op
        assertEquals(swapped, swapBottomDockSlots(swapped, fromIndex = 1, toIndex = 1, slotCount = 6))
        assertEquals(swapped, swapBottomDockSlots(swapped, fromIndex = -1, toIndex = 2, slotCount = 6))
        assertEquals(swapped, swapBottomDockSlots(swapped, fromIndex = 0, toIndex = 7, slotCount = 6))

        // Top-screen picker flag sets and clears cleanly; edit mode resets on section change
        val coordinator = DualScreenCoordinator()
        coordinator.setBottomDockEditMode(true)
        assertTrue(coordinator.state.value.isBottomDockEditMode)

        coordinator.openAppDrawer(controllerFocused = true, assignDockSlot = 3, showOnPrimaryTop = true)
        assertTrue(coordinator.state.value.isAppDrawerOpen)
        assertTrue(coordinator.state.value.appDrawerOnPrimaryTop)
        assertEquals(3, coordinator.state.value.appDrawerAssigningDockSlot)
        assertFalse(coordinator.state.value.isBottomDockEditMode)

        coordinator.closeAppDrawer()
        assertFalse(coordinator.state.value.isAppDrawerOpen)
        assertFalse(coordinator.state.value.appDrawerOnPrimaryTop)

        coordinator.setBottomDockEditMode(true)
        coordinator.selectSection(FrontendSection.ROMM_SERVER)
        assertFalse(coordinator.state.value.isBottomDockEditMode)
    }

    @Test
    fun testLocalLibraryHeaderAndSearchLifecycle() {
        val coordinator = DualScreenCoordinator()

        // Default state: Consoles view mode, root carousel (no opened folder), search idle
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)
        assertNull(coordinator.state.value.openedConsoleId)
        assertFalse(coordinator.state.value.pageSearchBarFocused)
        assertEquals("", coordinator.state.value.searchQuery)

        // Opening Favorites sets mode and folder ID
        coordinator.openConsole(FAVORITES_FOLDER_ID)
        assertEquals(FAVORITES_FOLDER_ID, coordinator.state.value.openedConsoleId)
        assertEquals(LocalLibraryViewMode.FAVORITES, coordinator.state.value.localLibraryViewMode)

        // Triggering Search (via Y or top-right search trigger)
        coordinator.setPageSearchBarFocused(true)
        coordinator.beginTextEdit("library_search")
        assertTrue(coordinator.state.value.pageSearchBarFocused)
        assertEquals("library_search", coordinator.state.value.activeTextEditId)

        // Typing query updates search query
        coordinator.setSearchQuery("Zelda")
        assertEquals("Zelda", coordinator.state.value.searchQuery)

        // Dismissing search resets query and focus
        coordinator.endTextEdit("library_search")
        coordinator.setSearchQuery("")
        coordinator.setPageSearchBarFocused(false)
        assertNull(coordinator.state.value.activeTextEditId)
        assertFalse(coordinator.state.value.pageSearchBarFocused)
        assertEquals("", coordinator.state.value.searchQuery)

        // Navigating back closes opened folder
        coordinator.closeOpenedConsole()
        assertNull(coordinator.state.value.openedConsoleId)
        assertEquals(LocalLibraryViewMode.CONSOLES, coordinator.state.value.localLibraryViewMode)
    }

    @Test
    fun permissionsSubcategoryAndStatusSummaryWorkInDirectSevenTabSettings() {
        assertTrue(SettingsSubcategory.SYSTEM_PERMISSIONS in SettingsCategory.SYSTEM.subcategories)
        assertEquals(SettingsCategory.SYSTEM, SettingsCategory.parentOf(SettingsSubcategory.SYSTEM_PERMISSIONS))

        val coordinator = DualScreenCoordinator()
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.SYSTEM)
        coordinator.setSettingsDetailItemCount(8)
        coordinator.moveSettingsDetailFocus(3)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.SYSTEM_PERMISSIONS)
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_PERMISSIONS, coordinator.state.value.selectedSettingsSubcategory)
        assertTrue(coordinator.state.value.settingsDetailFocused)

        assertTrue(coordinator.navigateSettingsBack())
        assertEquals(SettingsCategory.SYSTEM, coordinator.state.value.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.SYSTEM_TAB, coordinator.state.value.selectedSettingsSubcategory)
        assertEquals(3, coordinator.state.value.focusedSettingsItemIndex)

        val emptyPerms = SystemPermissionsStatus()
        assertEquals(0, emptyPerms.grantedCount)
        assertEquals(5, emptyPerms.totalCount)
        assertEquals(1, emptyPerms.requiredMissingCount)

        val partialPerms = SystemPermissionsStatus(
            defaultHomeLauncher = true,
            allFilesAccess = true,
            notifications = true
        )
        assertEquals(3, partialPerms.grantedCount)
        assertEquals(0, partialPerms.requiredMissingCount)

        val glyphs = buttonGlyphsFor(com.infinityfe.app.data.prefs.ButtonGlyphStyle.XBOX)
        listOf(
            "sys_sub_permissions",
            "perm_all_files",
            "perm_home_launcher",
            "perm_usage_stats",
            "perm_notifications",
            "perm_battery"
        ).forEach { key ->
            val guide = plainEnglishGuideFor(
                category = SettingsCategory.SYSTEM,
                subcategory = SettingsSubcategory.SYSTEM_PERMISSIONS,
                focusedMeta = FocusedSettingsItemMeta(
                    key = key,
                    title = key,
                    kind = SettingsControlKind.ACTION
                ),
                isDetailFocused = true,
                isEditingText = false,
                glyphs = glyphs
            )
            assertTrue(guide.explanation.length > 25)
        }
    }

    @Test
    fun externalLaunchGracePreventsSecondaryRelaunchUntilClearedOrExpired() {
        var wallMs = 1_000_000L
        var elapsedMs = 10_000L
        val coordinator = DualScreenCoordinator(
            wallClockMs = { wallMs },
            elapsedClockMs = { elapsedMs }
        )
        val bottomOn = DisplayDescriptor(
            4, "Screen-2", 1240, 1080, 60f, 369,
            isDefault = false, isPresentation = true, isOn = true
        )

        coordinator.startGameSession(
            gameId = 101L,
            title = "Advance Wars",
            platformId = "gba",
            platformName = "Game Boy Advance",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "RetroArch (mGBA)",
            emulatorUsesDualScreen = false,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )

        assertTrue(isWithinExternalLaunchGrace(coordinator.state.value, elapsedMs))
        assertFalse(
            shouldRestoreSecondaryOnPrimaryForeground(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value,
                nowElapsedMs = elapsedMs + 500L
            )
        )
        assertFalse(
            shouldAutoLaunchSecondaryDisplay(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value,
                nowElapsedMs = elapsedMs + 500L
            )
        )

        // Still inside grace window at +2400ms
        assertTrue(isWithinExternalLaunchGrace(coordinator.state.value, elapsedMs + 2400L))
        // After grace window expires (>2500ms)
        assertFalse(isWithinExternalLaunchGrace(coordinator.state.value, elapsedMs + 2600L))
        assertTrue(
            shouldRestoreSecondaryOnPrimaryForeground(
                isHostResumed = true,
                isHydrated = true,
                isDualScreenActive = true,
                targetDisplay = bottomOn,
                coord = coordinator.state.value,
                nowElapsedMs = elapsedMs + 2600L
            )
        )

        // Clearing grace or ending session re-enables immediately
        coordinator.markExternalLaunchHandoff(2500L)
        assertTrue(isWithinExternalLaunchGrace(coordinator.state.value, elapsedMs + 100L))
        coordinator.clearExternalLaunchGrace()
        assertFalse(isWithinExternalLaunchGrace(coordinator.state.value, elapsedMs + 100L))

        coordinator.markExternalLaunchHandoff(2500L)
        coordinator.endGameSession(nowMs = wallMs + 5000L, nowElapsedMs = elapsedMs + 5000L)
        assertEquals(0L, coordinator.state.value.externalLaunchGraceUntilElapsedMs)
    }

    @Test
    fun secondaryTextEditOwnershipMatchesCompanionNotesGuidesAndBottomAppDrawer() {
        assertFalse(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = null,
                appDrawerOnPrimaryTop = false
            )
        )
        assertTrue(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "companion_notes_42",
                appDrawerOnPrimaryTop = false
            )
        )
        assertTrue(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "companion_guide_42",
                appDrawerOnPrimaryTop = false
            )
        )
        assertTrue(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "app_drawer_search",
                appDrawerOnPrimaryTop = false
            )
        )
        assertFalse(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "app_drawer_search",
                appDrawerOnPrimaryTop = true
            )
        )
        assertFalse(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "library_search",
                appDrawerOnPrimaryTop = false
            )
        )
        assertFalse(
            shouldSecondaryOwnTextEdit(
                activeTextEditId = "wiz_romm_url",
                appDrawerOnPrimaryTop = false
            )
        )
    }

    @Test
    fun secondaryControllerKeyConsumptionLocksTouchOnlyBottomCompanion() {
        assertTrue(
            shouldSecondaryConsumeControllerKey(
                isAlwaysConsumedControllerKey = false,
                handled = true
            )
        )
        assertTrue(
            shouldSecondaryConsumeControllerKey(
                isAlwaysConsumedControllerKey = true,
                handled = false
            )
        )
        assertFalse(
            shouldSecondaryConsumeControllerKey(
                isAlwaysConsumedControllerKey = false,
                handled = false
            )
        )
    }

    @Test
    fun resolveActiveUiDisplayIdUsesPrimaryDisplayOrDefaultFallback() {
        assertEquals(0, resolveActiveUiDisplayId(primaryDisplayId = 0))
        assertEquals(2, resolveActiveUiDisplayId(primaryDisplayId = 2))
        assertEquals(Display.DEFAULT_DISPLAY, resolveActiveUiDisplayId(primaryDisplayId = null))
        assertEquals(Display.DEFAULT_DISPLAY, resolveActiveUiDisplayId(primaryDisplayId = Display.INVALID_DISPLAY))
    }

    @Test
    fun shouldAddNewTaskFlagOnlyForNonActivityOrCrossDisplay() {
        assertFalse(
            shouldAddNewTaskFlag(
                isActivityContext = true,
                hostDisplayId = 0,
                targetDisplayId = 0
            )
        )
        assertFalse(
            shouldAddNewTaskFlag(
                isActivityContext = true,
                hostDisplayId = 0,
                targetDisplayId = null
            )
        )
        assertTrue(
            shouldAddNewTaskFlag(
                isActivityContext = true,
                hostDisplayId = 0,
                targetDisplayId = 4
            )
        )
        assertTrue(
            shouldAddNewTaskFlag(
                isActivityContext = false,
                hostDisplayId = null,
                targetDisplayId = 0
            )
        )
    }

    @Test
    fun secondaryExternalOpenClearOnMainResumeAlwaysClearsCleanly() {
        assertTrue(
            shouldClearSecondaryExternalOpenOnMainResume(
                wasMainLaunchingExternalIntent = false,
                secondaryActivityAlive = false
            )
        )
        assertTrue(
            shouldClearSecondaryExternalOpenOnMainResume(
                wasMainLaunchingExternalIntent = true,
                secondaryActivityAlive = true
            )
        )
    }

    @Test
    fun skipSecondaryRestoreOnMainResumeAvoidsBounceWhileKeepingDeadSecondaryRecovery() {
        assertTrue(
            shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = false,
                secondaryExternalActivityOpen = false,
                secondaryActivityAlive = false,
                suppressRestore = true
            )
        )
        assertTrue(
            shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = true,
                secondaryExternalActivityOpen = false,
                secondaryActivityAlive = true,
                suppressRestore = false
            )
        )
        assertTrue(
            shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = false,
                secondaryExternalActivityOpen = true,
                secondaryActivityAlive = true,
                suppressRestore = false
            )
        )
        assertFalse(
            shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = true,
                secondaryExternalActivityOpen = true,
                secondaryActivityAlive = false,
                suppressRestore = false
            )
        )
        assertFalse(
            shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = false,
                secondaryExternalActivityOpen = false,
                secondaryActivityAlive = true,
                suppressRestore = false
            )
        )
    }

    @Test
    fun brandFilterAndBrowseLayoutModeCycleThroughExpectedStates() {
        val coordinator = DualScreenCoordinator()
        val filters = listOf(ConsoleBrandTier.NINTENDO.id, ConsoleBrandTier.PLAYSTATION.id)

        assertNull(coordinator.state.value.consoleBrandFilterId)
        assertNull(coordinator.cycleConsoleBrandFilter(filters, -1))
        assertEquals(ConsoleBrandTier.NINTENDO.id, coordinator.cycleConsoleBrandFilter(filters, +1))
        assertEquals(ConsoleBrandTier.PLAYSTATION.id, coordinator.cycleConsoleBrandFilter(filters, +1))
        assertEquals(ConsoleBrandTier.PLAYSTATION.id, coordinator.cycleConsoleBrandFilter(filters, +1))
        assertEquals(ConsoleBrandTier.NINTENDO.id, coordinator.cycleConsoleBrandFilter(filters, -1))
        assertNull(coordinator.cycleConsoleBrandFilter(filters, -1))
        coordinator.setConsoleBrandFilter(ConsoleBrandTier.NINTENDO.id)
        assertEquals(ConsoleBrandTier.NINTENDO.id, coordinator.state.value.consoleBrandFilterId)

        assertNull(coordinator.state.value.rommBrandFilterId)
        assertEquals(ConsoleBrandTier.NINTENDO.id, coordinator.cycleRommBrandFilter(filters, +1))
        coordinator.setRommBrandFilter(null)
        assertNull(coordinator.state.value.rommBrandFilterId)

        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.gameBrowseLayoutMode)
        coordinator.cycleGameBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.POSTER_GRID, coordinator.state.value.gameBrowseLayoutMode)
        coordinator.cycleGameBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.COMPACT_LIST, coordinator.state.value.gameBrowseLayoutMode)
        coordinator.cycleGameBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.gameBrowseLayoutMode)
        coordinator.setGameBrowseLayoutMode(GameBrowseLayoutMode.POSTER_GRID)
        assertEquals(GameBrowseLayoutMode.POSTER_GRID, coordinator.state.value.gameBrowseLayoutMode)
    }

    @Test
    fun orderFlatCoverflowTilesPutsSmartFoldersBeforePlatformsAndAppliesBrandFilter() {
        fun tile(id: String, kind: ConsoleTileKind) = ConsoleTileInfo(
            id = id,
            displayName = id.uppercase(),
            shortName = id.uppercase(),
            manufacturer = "Test",
            releaseYear = 2001,
            accentHex = "#22D3EE",
            gameCount = 5,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            kind = kind
        )

        val allGamesFolder = tile(ALL_GAMES_FOLDER_ID, ConsoleTileKind.ALL_GAMES_FOLDER)
        val favoritesFolder = tile(FAVORITES_FOLDER_ID, ConsoleTileKind.FAVORITES_FOLDER)
        val collectionsFolder = tile(COLLECTIONS_FOLDER_ID, ConsoleTileKind.COLLECTIONS_FOLDER)
        val androidGamesFolder = tile(ANDROID_APPS_PLATFORM_ID, ConsoleTileKind.ANDROID_GAMES)
        val nintendoGc = tile("gc", ConsoleTileKind.ROM_PLATFORM)
        val playstationPs2 = tile("ps2", ConsoleTileKind.ROM_PLATFORM)

        val tiers = listOf(
            ConsoleTierGroup(
                ConsoleBrandTier.QUICK_VIEWS,
                listOf(allGamesFolder, favoritesFolder, collectionsFolder, androidGamesFolder)
            ),
            ConsoleTierGroup(ConsoleBrandTier.NINTENDO, listOf(nintendoGc)),
            ConsoleTierGroup(ConsoleBrandTier.PLAYSTATION, listOf(playstationPs2))
        )

        val unfiltered = orderFlatCoverflowTiles(tiers, activeBrandFilterId = null)
        assertEquals(
            listOf(
                ALL_GAMES_FOLDER_ID,
                FAVORITES_FOLDER_ID,
                COLLECTIONS_FOLDER_ID,
                ANDROID_APPS_PLATFORM_ID,
                "gc",
                "ps2"
            ),
            unfiltered.map { it.id }
        )

        val nintendoOnly = orderFlatCoverflowTiles(tiers, activeBrandFilterId = ConsoleBrandTier.NINTENDO.id)
        assertEquals(listOf("gc"), nintendoOnly.map { it.id })

        val missingBrandFallsBack = orderFlatCoverflowTiles(tiers, activeBrandFilterId = ConsoleBrandTier.SEGA.id)
        assertEquals(
            listOf(
                ALL_GAMES_FOLDER_ID,
                FAVORITES_FOLDER_ID,
                COLLECTIONS_FOLDER_ID,
                ANDROID_APPS_PLATFORM_ID,
                "gc",
                "ps2"
            ),
            missingBrandFallsBack.map { it.id }
        )
    }

    @Test
    fun homeIntentResetPreservesPageWhileClosingModalsDrawerAndSuppressionFlags() {
        val coordinator = DualScreenCoordinator()
        coordinator.openConsole("snes")
        coordinator.selectGame(99L)
        coordinator.selectSection(FrontendSection.SETTINGS)
        coordinator.selectSettingsCategory(SettingsCategory.DISPLAY)
        coordinator.selectSettingsSubcategory(SettingsSubcategory.DISPLAY_TAB)
        coordinator.setWizardStep(5)
        coordinator.openWizardOnlineEditor("romm")

        coordinator.startGameSession(
            gameId = 99L,
            title = "Super Metroid",
            platformId = "snes",
            platformName = "SNES",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "Azahar Dual",
            emulatorUsesDualScreen = true,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )
        coordinator.openAppDrawer(controllerFocused = true, showOnPrimaryTop = true)
        coordinator.setBottomDockEditMode(true)
        coordinator.openDetailModal(99L)
        coordinator.openPageOptionsMenu(PageOptionsMenuKind.LOCAL_LIBRARY)
        coordinator.openEmulatorPickerForPlatform("snes")
        coordinator.openSettingsSearch()
        coordinator.setActiveOverlayModal("confirm_action")
        coordinator.beginTextEdit("settings_search")
        coordinator.markUserDismissedSecondary(true)
        coordinator.setSecondaryHiddenForBackground(true)
        coordinator.setSecondaryExternalActivityOpen(true)

        val beforeNonce = coordinator.state.value.reopenSecondaryNonce
        coordinator.handleHomeIntentReset()
        val after = coordinator.state.value

        assertEquals(FrontendSection.SETTINGS, after.activeSection)
        assertEquals("snes", after.openedConsoleId)
        assertEquals(99L, after.selectedGameId)
        assertEquals(SettingsCategory.DISPLAY, after.selectedSettingsCategory)
        assertEquals(SettingsSubcategory.DISPLAY_TAB, after.selectedSettingsSubcategory)
        assertEquals(5, after.setupWizard.currentStep)

        assertNull(after.detailModalGameId)
        assertNull(after.activePageOptionsMenu)
        assertNull(after.launchFallback)
        assertNull(after.emulatorPickerTarget)
        assertNull(after.activeOverlayModalKey)
        assertNull(after.activeTextEditId)
        assertNull(after.setupWizard.editingPlatformId)
        assertNull(after.setupWizard.editingOnlineService)
        assertFalse(after.isSettingsSearchOpen)
        assertFalse(after.isAppDrawerOpen)
        assertFalse(after.appDrawerControllerFocused)
        assertFalse(after.appDrawerOnPrimaryTop)
        assertFalse(after.isBottomDockEditMode)
        assertFalse(after.secondarySuppressedForSession)
        assertFalse(after.userDismissedSecondary)
        assertFalse(after.secondaryHiddenForBackground)
        assertFalse(after.secondaryExternalActivityOpen)
        assertEquals(0L, after.externalLaunchGraceUntilElapsedMs)
        assertTrue(after.reopenSecondaryNonce > beforeNonce)
    }

    @Test
    fun defaultHomeLauncherKeepsSecondaryAliveUnlessSuppressedForDualScreenSession() {
        val coordinator = DualScreenCoordinator()
        coordinator.setSecondaryHiddenForBackground(true)

        assertTrue(shouldSecondaryMoveToBackground(coordinator.state.value, isDefaultHomeLauncher = false))
        assertFalse(shouldSecondaryMoveToBackground(coordinator.state.value, isDefaultHomeLauncher = true))

        coordinator.startGameSession(
            gameId = 7L,
            title = "Pokemon Y",
            platformId = "3ds",
            platformName = "Nintendo 3DS",
            coverArtPath = null,
            heroArtPath = null,
            notes = "",
            emulatorName = "Azahar",
            emulatorUsesDualScreen = true,
            companionEnabled = true,
            autoYieldDualScreenEmulators = true
        )
        assertTrue(shouldSecondaryMoveToBackground(coordinator.state.value, isDefaultHomeLauncher = true))
    }

    @Test
    fun homeIntentHelpersSecondaryAliasSyncAndMisplacedPrimaryCheckBehaveProperly() {
        assertTrue(isHomeOrSecondaryHomeIntent(Intent.ACTION_MAIN, setOf(Intent.CATEGORY_HOME)))
        assertTrue(isHomeOrSecondaryHomeIntent(Intent.ACTION_MAIN, setOf(Intent.CATEGORY_SECONDARY_HOME)))
        assertFalse(isHomeOrSecondaryHomeIntent(Intent.ACTION_VIEW, setOf(Intent.CATEGORY_HOME)))
        assertFalse(isHomeOrSecondaryHomeIntent(Intent.ACTION_MAIN, setOf(Intent.CATEGORY_LAUNCHER)))

        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            shouldUpdateSecondaryHomeAliasState(
                enableSecondaryHome = true,
                currentComponentState = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            )
        )
        assertNull(
            shouldUpdateSecondaryHomeAliasState(
                enableSecondaryHome = true,
                currentComponentState = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            )
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            shouldUpdateSecondaryHomeAliasState(
                enableSecondaryHome = false,
                currentComponentState = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            )
        )
        assertNull(
            shouldUpdateSecondaryHomeAliasState(
                enableSecondaryHome = false,
                currentComponentState = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            )
        )

        assertTrue(
            shouldRelocateMainToPrimaryDisplay(
                hasDualDisplays = true,
                currentDisplayId = 4,
                primaryDisplayId = 0,
                secondaryDisplayId = 4
            )
        )
        assertFalse(
            shouldRelocateMainToPrimaryDisplay(
                hasDualDisplays = true,
                currentDisplayId = 0,
                primaryDisplayId = 0,
                secondaryDisplayId = 4
            )
        )
        assertFalse(
            shouldRelocateMainToPrimaryDisplay(
                hasDualDisplays = false,
                currentDisplayId = 4,
                primaryDisplayId = 0,
                secondaryDisplayId = null
            )
        )
    }

    @Test
    fun resolveSuspendedLaunchDecisionHandlesColdResumePromptAndImmediateSwitch() {
        val suspended = SuspendedEmulatorSession(
            gameId = 10L,
            gameTitle = "Super Mario World",
            platformId = "snes",
            platformName = "Super Nintendo",
            profileId = "ra64_snes9x",
            emulatorName = "RetroArch (Snes9x)",
            packageName = "com.retroarch.aarch64",
            isRetroArch = true
        )

        assertEquals(
            SuspendedLaunchDecision.COLD_LAUNCH,
            resolveSuspendedLaunchDecision(
                suspended = null,
                hasSuspendedPackageExited = false,
                targetGameId = 10L,
                targetProfileId = "ra64_snes9x",
                confirmGameSwitchEnabled = true
            )
        )
        assertEquals(
            SuspendedLaunchDecision.COLD_LAUNCH,
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = true,
                targetGameId = 20L,
                targetProfileId = "ra64_snes9x",
                confirmGameSwitchEnabled = true
            )
        )
        assertEquals(
            SuspendedLaunchDecision.RESUME_SAME_GAME,
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = false,
                targetGameId = 10L,
                targetProfileId = "ra64_snes9x",
                confirmGameSwitchEnabled = true
            )
        )
        assertEquals(
            SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH,
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = false,
                targetGameId = 10L,
                targetProfileId = "ra64_bsnes",
                confirmGameSwitchEnabled = true
            )
        )
        assertEquals(
            SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH,
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = false,
                targetGameId = 20L,
                targetProfileId = "ra64_snes9x",
                confirmGameSwitchEnabled = true
            )
        )
        assertEquals(
            SuspendedLaunchDecision.IMMEDIATE_SWITCH,
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = false,
                targetGameId = 20L,
                targetProfileId = "ra64_snes9x",
                confirmGameSwitchEnabled = false
            )
        )
    }

    @Test
    fun gameSwitchPromptDefaultsToCancelWrapsFocusAndHomeResetKeepsSuspendedSession() {
        val coordinator = DualScreenCoordinator()
        val suspended = SuspendedEmulatorSession(
            gameId = 10L,
            gameTitle = "Super Mario World",
            platformId = "snes",
            platformName = "Super Nintendo",
            profileId = "ra64_snes9x",
            emulatorName = "RetroArch (Snes9x)",
            packageName = "com.retroarch.aarch64",
            isRetroArch = true
        )
        coordinator.setSuspendedSession(suspended)
        coordinator.openGameSwitchPrompt(
            GameSwitchPromptState(
                suspendedSession = suspended,
                nextGameId = 20L,
                nextGameTitle = "Chrono Trigger",
                nextPlatformId = "snes",
                nextPlatformName = "Super Nintendo",
                nextEmulatorName = "RetroArch (Snes9x)"
            )
        )

        assertEquals(2, coordinator.state.value.gameSwitchPromptFocusIndex)
        assertNotNull(coordinator.state.value.gameSwitchPrompt)

        com.infinityfe.app.ui.input.ControllerFeedback.consumeBoundaryBump()
        coordinator.moveGameSwitchPromptFocus(1, 3)
        assertEquals(2, coordinator.state.value.gameSwitchPromptFocusIndex)
        assertTrue(com.infinityfe.app.ui.input.ControllerFeedback.consumeBoundaryBump())
        coordinator.moveGameSwitchPromptFocus(-1, 3)
        assertEquals(1, coordinator.state.value.gameSwitchPromptFocusIndex)
        coordinator.moveGameSwitchPromptFocus(-1, 3)
        assertEquals(0, coordinator.state.value.gameSwitchPromptFocusIndex)

        coordinator.handleHomeIntentReset()
        assertNull(coordinator.state.value.gameSwitchPrompt)
        assertEquals(2, coordinator.state.value.gameSwitchPromptFocusIndex)
        assertEquals(suspended, coordinator.state.value.suspendedSession)
    }

    @Test
    fun consoleAndGameBrowseLayoutModesFavoriteOverlayResetAndViewPrompts() {
        val coordinator = DualScreenCoordinator()
        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.consoleBrowseLayoutMode)
        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.gameBrowseLayoutMode)

        // Console shelf cycles List -> 3D Stage -> Grid independently from game browse layout mode
        coordinator.cycleConsoleBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.POSTER_GRID, coordinator.state.value.consoleBrowseLayoutMode)
        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.gameBrowseLayoutMode)

        coordinator.cycleConsoleBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.COMPACT_LIST, coordinator.state.value.consoleBrowseLayoutMode)
        coordinator.cycleConsoleBrowseLayoutMode(+1)
        assertEquals(GameBrowseLayoutMode.COVERFLOW_3D, coordinator.state.value.consoleBrowseLayoutMode)
        coordinator.setConsoleBrowseLayoutMode(GameBrowseLayoutMode.COMPACT_LIST)
        assertEquals(GameBrowseLayoutMode.COMPACT_LIST, coordinator.state.value.consoleBrowseLayoutMode)

        // Context prompts show [X] View on root Local Library & RomM shelves and View / Hold Fav in Local game lists
        val localRootPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertTrue(localRootPrompts.any { it.key == "X" && it.label == "View" })

        coordinator.openConsole("snes")
        val localGamesPrompts = contextButtonPromptsFor(InfinityUiState(coordinator = coordinator.state.value))
        assertTrue(localGamesPrompts.any { it.key == "X" && it.label == "Details / Hold Fav" })

        coordinator.selectSection(FrontendSection.ROMM_SERVER)
        val rommRootPrompts = contextButtonPromptsFor(
            InfinityUiState(
                coordinator = coordinator.state.value,
                rommState = RommUiState(isConnected = true)
            )
        )
        assertTrue(rommRootPrompts.any { it.key == "X" && it.label == "View" })

        // Favorite hold overlay resets cleanly on handleHomeIntentReset
        coordinator.setFavoriteHoldOverlay(
            FavoriteHoldOverlayState(
                gameId = 42L,
                gameTitle = "Super Metroid",
                isFavoriting = true,
                phase = FavoriteHoldPhase.HOLDING,
                progress = 0.45f
            )
        )
        coordinator.handleHomeIntentReset()
        assertNull(coordinator.state.value.favoriteHoldOverlay)
    }

    @Test
    fun l3GameSortCyclingRecentOverrideAndroidToggleAndSetupWizardSmartEditTracking() {
        val coordinator = DualScreenCoordinator()

        // Standard Local Library game view cycles 5 modes: A-Z -> Z-A -> Recently Played -> Recently Added -> Release Date -> A-Z
        coordinator.openConsole("snes")
        assertEquals(GameSortOrder.TITLE_ASC, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.TITLE_DESC, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.RECENTLY_PLAYED, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.RECENTLY_ADDED, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.RELEASE_DATE, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.TITLE_ASC, coordinator.state.value.sortOrder)

        // Recent Smart Folder defaults untouched (recentFolderSortOverridden = false); first L3 switches to A-Z, next to Z-A
        coordinator.openConsole(RECENT_FOLDER_ID)
        assertFalse(coordinator.state.value.recentFolderSortOverridden)
        coordinator.cycleSortOrder()
        assertTrue(coordinator.state.value.recentFolderSortOverridden)
        assertEquals(GameSortOrder.TITLE_ASC, coordinator.state.value.sortOrder)
        coordinator.cycleSortOrder()
        assertEquals(GameSortOrder.TITLE_DESC, coordinator.state.value.sortOrder)

        // Closing and re-opening Recent resets recentFolderSortOverridden back to untouched default
        coordinator.closeOpenedConsole()
        assertFalse(coordinator.state.value.recentFolderSortOverridden)
        coordinator.openConsole(RECENT_FOLDER_ID)
        assertFalse(coordinator.state.value.recentFolderSortOverridden)

        // RomM cycles the same 5 modes: A-Z -> Z-A -> Recently Played -> Recently Added -> Release Date -> A-Z
        assertEquals(GameSortOrder.TITLE_ASC, coordinator.state.value.rommSortOrder)
        coordinator.cycleRommSortOrder()
        assertEquals(GameSortOrder.TITLE_DESC, coordinator.state.value.rommSortOrder)
        coordinator.cycleRommSortOrder()
        assertEquals(GameSortOrder.RECENTLY_PLAYED, coordinator.state.value.rommSortOrder)
        coordinator.cycleRommSortOrder()
        assertEquals(GameSortOrder.RECENTLY_ADDED, coordinator.state.value.rommSortOrder)
        coordinator.cycleRommSortOrder()
        assertEquals(GameSortOrder.RELEASE_DATE, coordinator.state.value.rommSortOrder)
        coordinator.cycleRommSortOrder()
        assertEquals(GameSortOrder.TITLE_ASC, coordinator.state.value.rommSortOrder)

        // Android / Custom Folder A-Z <-> Z-A toggle
        assertFalse(coordinator.state.value.androidAppSortDescending)
        coordinator.toggleAndroidAppSortOrder()
        assertTrue(coordinator.state.value.androidAppSortDescending)
        coordinator.toggleAndroidAppSortOrder()
        assertFalse(coordinator.state.value.androidAppSortDescending)

        // Setup Wizard smart edit tracking & Step 3 baseline permission mask diffing
        assertTrue(coordinator.state.value.setupWizard.editedSteps.isEmpty())
        assertNull(coordinator.state.value.setupWizard.step3BaselinePermMask)
        // Ignored while on Step 1
        coordinator.syncWizardStep3PermSnapshot(0b0001)
        assertNull(coordinator.state.value.setupWizard.step3BaselinePermMask)
        // Entering Step 3 snapshots baseline mask
        coordinator.setWizardStep(3)
        coordinator.syncWizardStep3PermSnapshot(0b0001)
        assertEquals(0b0001, coordinator.state.value.setupWizard.step3BaselinePermMask)
        assertFalse(3 in coordinator.state.value.setupWizard.editedSteps)
        // Same mask -> still untouched ("Skip to Continue")
        coordinator.syncWizardStep3PermSnapshot(0b0001)
        assertFalse(3 in coordinator.state.value.setupWizard.editedSteps)
        // Newly granted optional permission -> marks Step 3 edited ("Continue to Next Step")
        coordinator.syncWizardStep3PermSnapshot(0b0011)
        assertTrue(3 in coordinator.state.value.setupWizard.editedSteps)

        coordinator.markWizardStepEdited(2)
        coordinator.markWizardStepEdited(6)
        assertTrue(setOf(2, 3, 6).all { it in coordinator.state.value.setupWizard.editedSteps })
    }

    @Test
    fun onHomeRestoreCompanionOnlyClearsBottomExternalStateWhilePreservingTopScreenContext() {
        val coordinator = DualScreenCoordinator()
        coordinator.openConsole("snes")
        coordinator.selectGame(42L)
        coordinator.selectSection(FrontendSection.ROMM_SERVER)
        coordinator.openDetailModal(42L)
        coordinator.setSecondaryExternalActivityOpen(true)
        coordinator.openAppDrawer(controllerFocused = false, assignDockSlot = null, showOnPrimaryTop = false)
        val beforeNonce = coordinator.state.value.reopenSecondaryNonce

        coordinator.onHomeRestoreCompanionOnly()

        val after = coordinator.state.value
        assertFalse(after.secondaryExternalActivityOpen)
        assertFalse(after.userDismissedSecondary)
        assertFalse(after.secondarySuppressedForSession)
        assertFalse(after.isAppDrawerOpen)
        assertEquals(beforeNonce + 1, after.reopenSecondaryNonce)
        // Top screen stays right where it was (active page, console, game selection, and open Top modal preserved)
        assertEquals(FrontendSection.ROMM_SERVER, after.activeSection)
        assertEquals("snes", after.openedConsoleId)
        assertEquals(42L, after.selectedGameId)
        assertEquals(42L, after.detailModalGameId)
    }
}

