package com.infinityfe.app.ui.viewmodel

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.FocusTravelDirection
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.KidBrowseMode
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.ParentalPinPurpose
import com.infinityfe.app.display.PreLaunchPromptState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.ui.components.QuickControlItemId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.retroachievements.AchievementPlanner
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.romm.ROMM_COLLECTIONS_ID
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.components.buildFallbackActionItems
import com.infinityfe.app.ui.input.ClampedStepOutcome
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.handleSettingsGamepadAction
import com.infinityfe.app.ui.input.stepClampedIndex

internal fun InfinityViewModel.handleCompanionGamepadActionImpl(action: GamepadAction): Boolean {
    val coord = uiState.value.coordinator
    val activeSession = coord.activeSession ?: return false
    if (coord.secondarySuppressedForSession) return false

    if (coord.activeTextEditId != null) {
        if (action == GamepadAction.BACK) {
            coordinator.endTextEdit()
        }
        return true
    }

    if (action == GamepadAction.TOGGLE_APP_DRAWER) {
        coordinator.toggleAppDrawerFromController()
        return true
    }
    return when (action) {
        GamepadAction.FAVORITE -> {
            toggleActiveSessionPaused()
            true
        }
        GamepadAction.BACK -> {
            endActiveSession()
            true
        }
        GamepadAction.CONFIRM -> {
            coordinator.beginTextEdit("companion_notes_${activeSession.gameId}")
            true
        }
        else -> false
    }
}

internal fun InfinityViewModel.openSearchFromControllerImpl(): Boolean {
    val state = uiState.value
    val coord = state.coordinator

    if (coord.activeTextEditId != null) return true

    if (coord.emulatorPickerTarget != null) {
        coordinator.beginTextEdit("emulator_picker_search")
        return true
    }

    if (coord.activeOverlayModalKey != null) {
        if (coord.activeOverlayModalKey == "settings_search_modal" && coord.isSettingsSearchOpen) {
            coordinator.beginTextEdit("settings_global_search")
            return true
        }
        return false
    }

    if (state.isHydrated && !state.settings.onboardingComplete) {
        return false
    }

    if (coord.isPageDrawerOpen || coord.isQuickControlsOpen) {
        return false
    }

    if (coord.isAppDrawerOpen) {
        coordinator.setPageSearchBarFocused(true)
        coordinator.beginTextEdit("app_drawer_search")
        return true
    }

    return when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                parseCustomFolderId(coord.openedConsoleId) != null
            when {
                isAndroidOrCustomFolderOpen -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("android_apps_search")
                    true
                }
                coord.openedConsoleId != null -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("library_search")
                    true
                }
                else -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("library_search")
                    true
                }
            }
        }
        FrontendSection.ROMM_SERVER -> {
            if (state.rommState.isConnected) {
                coordinator.setPageSearchBarFocused(true)
                coordinator.beginTextEdit("romm_search")
                true
            } else false
        }
        FrontendSection.RETRO_ACHIEVEMENTS -> {
            if (state.raState.isLoggedIn) {
                coordinator.setPageSearchBarFocused(true)
                coordinator.beginTextEdit("ra_search")
                true
            } else false
        }
        FrontendSection.SETTINGS -> {
            val activeSub = coord.selectedSettingsSubcategory
                ?: (coord.selectedSettingsCategory ?: coord.focusedSettingsCategory).primarySubcategory
            when (activeSub) {
                SettingsSubcategory.EMULATORS_TAB -> {
                    coordinator.beginTextEdit("settings_manage_emulators_search")
                    true
                }
                SettingsSubcategory.ABOUT_OVERVIEW -> {
                    coordinator.beginTextEdit("settings_about_logs_search")
                    true
                }
                else -> {
                    coordinator.openSettingsSearch()
                    true
                }
            }
        }
        FrontendSection.DOWNLOADS -> false
    }
}

internal fun InfinityViewModel.handleGamepadActionImpl(action: GamepadAction): Boolean {
    val state = uiState.value

    // 0. Dismiss cold-boot wake splash early if user presses any button
    if (state.coordinator.isColdBootSplashVisible) {
        dismissColdBootSplash()
        return true
    }

    // 0a. Wake from Gentle OLED Idle Dim on first controller press without triggering actions
    if (state.coordinator.isAmoledBlackoutActive) {
        coordinator.setAmoledBlackoutActive(false)
        return true
    }

    // Record directional travel for snappy spring-pop micro-tilt focus animation
    when (action) {
        GamepadAction.LEFT -> coordinator.recordFocusMoveDirection(FocusTravelDirection.LEFT)
        GamepadAction.RIGHT -> coordinator.recordFocusMoveDirection(FocusTravelDirection.RIGHT)
        GamepadAction.UP -> coordinator.recordFocusMoveDirection(FocusTravelDirection.UP)
        GamepadAction.DOWN -> coordinator.recordFocusMoveDirection(FocusTravelDirection.DOWN)
        else -> Unit
    }

    // 0b. Active Parent PIN Pad Modal (blocks underlying navigation)
    if (state.coordinator.pinModalRequest != null) {
        val cmd = when (action) {
            GamepadAction.UP -> ModalGamepadCommand.UP
            GamepadAction.DOWN -> ModalGamepadCommand.DOWN
            GamepadAction.LEFT -> ModalGamepadCommand.LEFT
            GamepadAction.RIGHT -> ModalGamepadCommand.RIGHT
            GamepadAction.CONFIRM -> ModalGamepadCommand.CONFIRM
            GamepadAction.BACK -> ModalGamepadCommand.BACK
            GamepadAction.FAVORITE -> ModalGamepadCommand.SECONDARY
            else -> null
        }
        if (cmd != null) {
            coordinator.dispatchOverlayModalCommand(cmd)
        }
        return true
    }

    // 0c. Child Mode Screen-Time Lockout Overlay ("Screen Time Is Up — Ask a Parent")
    if (state.settings.isChildModeActive && state.childPlaytimeStatus?.isLockedOut == true) {
        val cmd = when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> ModalGamepadCommand.LEFT
            GamepadAction.DOWN, GamepadAction.RIGHT -> ModalGamepadCommand.RIGHT
            GamepadAction.CONFIRM -> ModalGamepadCommand.CONFIRM
            GamepadAction.BACK -> ModalGamepadCommand.BACK
            else -> null
        }
        if (cmd != null) {
            coordinator.dispatchOverlayModalCommand(cmd)
        }
        return true
    }

    // 1. Active text edit IME Guard: swallow navigation behind keyboard, BACK ends edit
    if (state.coordinator.activeTextEditId != null) {
        if (action == GamepadAction.BACK ||
            (action == GamepadAction.SEARCH && state.coordinator.activeTextEditId == "emulator_picker_search")
        ) {
            coordinator.endTextEdit()
        }
        return true
    }

    // 1c. Pre-Launch Smart Prompt (Low Battery, Multi-Disc Picker, Standalone ZIP Extract)
    state.coordinator.preLaunchPrompt?.let { prompt ->
        if (state.coordinator.standaloneZipExtractProgressPercent != null) {
            return true
        }
        val optionCount = when (prompt) {
            is PreLaunchPromptState.LowBatteryWarning -> 2
            is PreLaunchPromptState.StandaloneZipExtract -> 2
            is PreLaunchPromptState.MultiDiscPicker -> prompt.discs.size
        }
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.movePreLaunchPromptFocus(-1, optionCount)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.movePreLaunchPromptFocus(1, optionCount)
                true
            }
            GamepadAction.CONFIRM -> {
                confirmPreLaunchPrompt(state.coordinator.preLaunchPromptFocusIndex)
                true
            }
            GamepadAction.BACK -> {
                dismissPreLaunchPrompt()
                true
            }
            else -> false
        }
    }

    // Exit Bottom Dock wiggle edit mode on [B] press
    if (state.coordinator.isBottomDockEditMode && action == GamepadAction.BACK) {
        coordinator.setBottomDockEditMode(false)
        return true
    }

    // 2. Exclusive SEARCH action (bound solely to tapping Y across all screens)
    if (action == GamepadAction.SEARCH) {
        val searchHandled = openSearchFromControllerImpl()
        if (searchHandled) return true
    }

    // 3. Active in-window overlay dialog (CustomEmulator, CollectionEditor, FolderEditor, FolderAppPicker, QuickMenu, A-Z, Stats, ChildHandoff)
    if (state.coordinator.activeOverlayModalKey != null) {
        val cmd = when (action) {
            GamepadAction.UP -> ModalGamepadCommand.UP
            GamepadAction.DOWN -> ModalGamepadCommand.DOWN
            GamepadAction.LEFT -> ModalGamepadCommand.LEFT
            GamepadAction.RIGHT -> ModalGamepadCommand.RIGHT
            GamepadAction.CONFIRM -> ModalGamepadCommand.CONFIRM
            GamepadAction.BACK -> ModalGamepadCommand.BACK
            GamepadAction.FAVORITE -> ModalGamepadCommand.SECONDARY
            GamepadAction.PREV_PLATFORM -> ModalGamepadCommand.PREV_TAB
            GamepadAction.NEXT_PLATFORM -> ModalGamepadCommand.NEXT_TAB
            else -> null
        }
        if (cmd != null) {
            coordinator.dispatchOverlayModalCommand(cmd)
            return true
        }
        return false
    }

    // 3a. Emulator Picker overlay lock (blocks LT/RT background section switching before modal key registers)
    if (state.coordinator.emulatorPickerTarget != null) {
        return false
    }

    // 3b. Active Startup Setup Wizard (gates Home until onboardingComplete == true)
    if (state.isHydrated && !state.settings.onboardingComplete) {
        return handleWizardGamepadAction(state, action)
    }

    // 3c. Running-Game Switch Confirmation overlay
    if (state.coordinator.gameSwitchPrompt != null) {
        val safeCount = 3
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.moveGameSwitchPromptFocus(-1, safeCount)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.moveGameSwitchPromptFocus(1, safeCount)
                true
            }
            GamepadAction.CONFIRM -> {
                executeGameSwitchPromptAction(state.coordinator.gameSwitchPromptFocusIndex)
                true
            }
            GamepadAction.BACK -> {
                dismissGameSwitchPrompt()
                true
            }
            else -> true
        }
    }

    // 3d. Completed Download Delete Confirmation modal
    if (state.coordinator.pendingCompletedDownloadDeleteId != null) {
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.moveCompletedDownloadDeleteFocus(-1, 3)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.moveCompletedDownloadDeleteFocus(1, 3)
                true
            }
            GamepadAction.CONFIRM -> {
                when (state.coordinator.pendingCompletedDownloadDeleteFocusIndex) {
                    0 -> confirmDeleteCompletedDownload(deleteLocalFile = false)
                    1 -> confirmDeleteCompletedDownload(deleteLocalFile = true)
                    else -> dismissDeleteCompletedDownload()
                }
                true
            }
            GamepadAction.BACK -> {
                dismissDeleteCompletedDownload()
                true
            }
            else -> true
        }
    }

    // 4. Emulator Launch Fallback overlay (or Kid-friendly Sleepy Robot screen in Child Mode)
    val activeFallback = state.coordinator.launchFallback
    if (activeFallback != null) {
        if (state.settings.isChildModeActive && !state.coordinator.kidErrorParentFixAuthorized) {
            return when (action) {
                GamepadAction.CONFIRM, GamepadAction.BACK -> {
                    dismissLaunchFallback()
                    true
                }
                GamepadAction.SEARCH -> {
                    requestParentalPinModal(
                        purpose = ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX,
                        targetProfileIndex = state.settings.activeChildProfileIndex.coerceAtLeast(0)
                    )
                    true
                }
                else -> true
            }
        }
        val actions = buildFallbackActionItems(activeFallback)
        val safeCount = actions.size.coerceAtLeast(1)
        val idx = state.coordinator.launchFallbackFocusIndex.coerceIn(0, safeCount - 1)
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.moveLaunchFallbackFocus(-1, safeCount)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.moveLaunchFallbackFocus(1, safeCount)
                true
            }
            GamepadAction.CONFIRM -> {
                actions.getOrNull(idx)?.let(::executeLaunchFallbackAction)
                true
            }
            GamepadAction.BACK -> {
                dismissLaunchFallback()
                true
            }
            else -> true
        }
    }

    // 5. Page Options Menu overlay (Select or B closes)
    state.coordinator.activePageOptionsMenu?.let { menuKind ->
        val options = buildPageOptions(state, menuKind)
        val safeCount = options.size.coerceAtLeast(1)
        val idx = state.coordinator.pageOptionsFocusIndex.coerceIn(0, safeCount - 1)
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.movePageOptionsFocus(-1, safeCount)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.movePageOptionsFocus(1, safeCount)
                true
            }
            GamepadAction.CONFIRM -> {
                options.getOrNull(idx)?.let { executePageOption(menuKind, it.id) }
                true
            }
            GamepadAction.BACK,
            GamepadAction.TOGGLE_APP_DRAWER -> {
                coordinator.closePageOptionsMenu()
                true
            }
            else -> true
        }
    }

    // 6. Game Detail modal
    val detailGame = state.detailGame
    if (detailGame != null) {
        // Fixed focus slots (no launch button): 0 = Emulator Override, 1 = Add to Collections, 2 = Notes field, 3 = Scrape Title field
        val focusItemCount = 4
        val idx = state.coordinator.detailModalFocusIndex.coerceIn(0, focusItemCount - 1)
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.moveDetailModalFocus(-1, focusItemCount)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.moveDetailModalFocus(1, focusItemCount)
                true
            }
            GamepadAction.CONFIRM -> {
                when (idx) {
                    0 -> openEmulatorPickerForGame(detailGame.id)
                    1 -> openQuickCollectionPicker(detailGame.id)
                    2 -> coordinator.beginTextEdit("detail_notes_${detailGame.id}")
                    3 -> coordinator.beginTextEdit("detail_scrape_query_${detailGame.id}")
                }
                true
            }
            GamepadAction.FAVORITE -> {
                toggleFavorite(detailGame.id)
                true
            }
            GamepadAction.PREV_PLATFORM -> {
                toggleHidden(detailGame.id)
                true
            }
            GamepadAction.BACK -> {
                closeDetails()
                true
            }
            else -> false
        }
    }

    // 6b. Left Slide-Out Page Menu (opened via Select) pure 1D vertical navigation
    if (state.coordinator.isPageDrawerOpen) {
        return when (action) {
            GamepadAction.UP -> {
                if (coordinator.movePageDrawerFocus(
                        delta = -1,
                        itemCount = com.infinityfe.app.ui.components.LEFT_DRAWER_TOTAL_ITEMS,
                        minIndex = 0
                    ) == ClampedStepOutcome.AT_BOUNDARY
                ) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.DOWN -> {
                if (coordinator.movePageDrawerFocus(
                        delta = 1,
                        itemCount = com.infinityfe.app.ui.components.LEFT_DRAWER_TOTAL_ITEMS,
                        minIndex = 0
                    ) == ClampedStepOutcome.AT_BOUNDARY
                ) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.LEFT,
            GamepadAction.RIGHT -> {
                recordBoundaryBump()
                true
            }
            GamepadAction.CONFIRM -> {
                activatePageDrawerSelection(state.coordinator.pageDrawerFocusIndex)
                true
            }
            GamepadAction.SETTINGS -> {
                // Pressing Start while Left Page Menu is open glides seamlessly to Right Quick Controls
                openQuickControls()
                true
            }
            GamepadAction.BACK,
            GamepadAction.TOGGLE_APP_DRAWER -> {
                closePageDrawer()
                true
            }
            else -> true
        }
    }

    // 6c. Right Slide-Out Quick Controls Menu (opened via Start) pure 1D vertical navigation + L/R stepping
    if (state.coordinator.isQuickControlsOpen) {
        val visibleItems = QuickControlItemId.visibleItems(state.settings.isChildModeActive)
        val focusedItem = visibleItems.getOrNull(state.coordinator.quickControlsFocusIndex.coerceIn(0, visibleItems.lastIndex))
        return when (action) {
            GamepadAction.UP -> {
                if (coordinator.moveQuickControlsFocus(delta = -1, itemCount = visibleItems.size) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.DOWN -> {
                if (coordinator.moveQuickControlsFocus(delta = 1, itemCount = visibleItems.size) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.LEFT -> {
                focusedItem?.let { stepQuickControlItem(it, -1) }
                true
            }
            GamepadAction.RIGHT -> {
                focusedItem?.let { stepQuickControlItem(it, 1) }
                true
            }
            GamepadAction.CONFIRM -> {
                focusedItem?.let { activateQuickControlItem(it) }
                true
            }
            GamepadAction.TOGGLE_APP_DRAWER -> {
                if (state.settings.isChildModeActive) {
                    closeQuickControls()
                    requestParentalPinModal(
                        purpose = ParentalPinPurpose.EXIT_CHILD_MODE,
                        targetProfileIndex = state.settings.activeChildProfileIndex
                    )
                } else {
                    openPageDrawer()
                }
                true
            }
            GamepadAction.BACK,
            GamepadAction.SETTINGS -> {
                closeQuickControls()
                true
            }
            else -> true
        }
    }

    // Select button: slides out the Left Side Page Menu (or requests Parent PIN exit while Child Mode is locked)
    if (action == GamepadAction.TOGGLE_APP_DRAWER) {
        if (state.settings.isChildModeActive) {
            requestParentalPinModal(
                purpose = ParentalPinPurpose.EXIT_CHILD_MODE,
                targetProfileIndex = state.settings.activeChildProfileIndex
            )
            return true
        }
        if (state.coordinator.isAppDrawerOpen) {
            closeAppDrawer()
            return true
        }
        return togglePageDrawer(fromController = true)
    }

    // Start button: slides out the matching Right Quick Controls Menu on every page
    if (action == GamepadAction.SETTINGS) {
        if (state.coordinator.isAppDrawerOpen) {
            closeAppDrawer()
            return true
        }
        return toggleQuickControls(fromController = true)
    }

    if (state.coordinator.isAppDrawerOpen &&
        (state.coordinator.appDrawerOnPrimaryTop || (!state.isDualSimulatedOrActive && state.coordinator.appDrawerControllerFocused))
    ) {
        if (state.coordinator.appDrawerOnPrimaryTop && !state.coordinator.appDrawerControllerFocused) {
            coordinator.setAppDrawerControllerFocused(true)
        }
        return handleAppDrawerGamepad(state, action)
    }

    // 7. Global trigger guards
    if (action == GamepadAction.PREV_SECTION || action == GamepadAction.NEXT_SECTION) {
        // LT / RT page switching is completely disabled; pages live in the Start left menu.
        return false
    }

    val coord = state.coordinator
    return when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> handleLocalLibraryGamepad(state, action)
        FrontendSection.ROMM_SERVER -> handleRommGamepad(state, action)
        FrontendSection.RETRO_ACHIEVEMENTS -> handleRetroAchievementsGamepad(state, action)
        FrontendSection.DOWNLOADS -> handleDownloadsGamepad(state, action)
        FrontendSection.SETTINGS -> handleSettingsGamepadAction(coordinator, action)
    }
}

private fun InfinityViewModel.handleAppDrawerGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val coord = state.coordinator
    val menuPkg = coord.appDrawerActionMenuPackage
    if (menuPkg != null) {
        val actionApp = state.androidApps.firstOrNull { it.packageName == menuPkg }
        if (actionApp == null) {
            coordinator.closeAppDrawerActionMenu()
            return true
        }
        val actions = buildAppQuickActions(
            app = actionApp,
            isDualScreen = state.isDualScreenActive,
            dockSlots = state.settings.bottomDockPackages,
            contextSlotIndex = coord.appDrawerActionMenuSlotIndex,
            dockSlotCount = state.settings.bottomDockSlotCount
        )
        val idx = coord.appDrawerActionMenuFocusIndex.coerceIn(0, actions.lastIndex)
        return when (action) {
            GamepadAction.UP, GamepadAction.LEFT -> {
                coordinator.moveAppDrawerActionMenuFocus(-1, actions.size)
                true
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                coordinator.moveAppDrawerActionMenuFocus(1, actions.size)
                true
            }
            GamepadAction.CONFIRM -> {
                actions.getOrNull(idx)?.let { executeAppQuickAction(actionApp, it) }
                true
            }
            GamepadAction.BACK -> {
                coordinator.closeAppDrawerActionMenu()
                true
            }
            else -> true
        }
    }

    if (coord.pageSearchBarFocused) {
        return when (action) {
            GamepadAction.CONFIRM -> {
                coordinator.beginTextEdit("app_drawer_search")
                true
            }
            GamepadAction.DOWN -> {
                coordinator.setPageSearchBarFocused(false)
                true
            }
            GamepadAction.BACK -> {
                if (coord.appDrawerSearchQuery.isNotBlank()) {
                    coordinator.setAppDrawerSearchQuery("")
                } else {
                    coordinator.setPageSearchBarFocused(false)
                }
                true
            }
            else -> true
        }
    }

    val apps = visibleAppDrawerApps(state.androidApps, coord.appDrawerSearchQuery)
    val selectedApp = apps.firstOrNull { it.packageName == coord.selectedAppDrawerPackage }
        ?: apps.firstOrNull()
    val drawerCols = if (coord.appDrawerOnPrimaryTop || !state.isDualSimulatedOrActive) 5 else 4

    return when (action) {
        GamepadAction.LEFT, GamepadAction.RIGHT, GamepadAction.UP, GamepadAction.DOWN -> {
            if (apps.isEmpty()) {
                recordBoundaryBump()
                return true
            }
            val idx = apps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
            if (action == GamepadAction.UP && idx < drawerCols) {
                recordBoundaryBump()
                return true
            }
            val step = when (action) {
                GamepadAction.LEFT -> -1
                GamepadAction.RIGHT -> 1
                GamepadAction.UP -> -drawerCols
                GamepadAction.DOWN -> drawerCols
                else -> 0
            }
            val nextIdx = (idx + step).coerceIn(0, apps.lastIndex)
            if (nextIdx == idx) {
                recordBoundaryBump()
            } else {
                coordinator.selectAppDrawerPackage(apps[nextIdx].packageName)
            }
            true
        }
        GamepadAction.CONFIRM -> {
            val target = selectedApp ?: return true
            val assignSlot = coord.appDrawerAssigningDockSlot
            if (assignSlot != null) {
                setBottomDockSlot(assignSlot, target.packageName)
            } else {
                launchAndroidAppSmart(target.packageName)
            }
            true
        }
        GamepadAction.FAVORITE -> {
            selectedApp?.let { toggleAppFavorite(it.packageName) }
            true
        }
        GamepadAction.BACK -> {
            if (coord.appDrawerSearchQuery.isNotBlank()) {
                coordinator.setAppDrawerSearchQuery("")
            } else {
                coordinator.closeAppDrawer()
            }
            true
        }
        else -> true
    }
}

private fun InfinityViewModel.handleLocalLibraryGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    if (state.settings.activeChildProfile?.usesKidOsChrome == true) {
        return handleKidOsGamepad(state, action)
    }
    val coord = state.coordinator
    val isAndroidFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
        parseCustomFolderId(coord.openedConsoleId) != null
    if (isAndroidFolderOpen) {
        if (coord.pageSearchBarFocused) {
            return when (action) {
                GamepadAction.CONFIRM -> {
                    coordinator.beginTextEdit("android_apps_search")
                    true
                }
                GamepadAction.DOWN -> {
                    coordinator.setPageSearchBarFocused(false)
                    true
                }
                GamepadAction.CYCLE_SORT -> {
                    toggleAndroidAppSortOrder()
                    true
                }
                GamepadAction.BACK -> {
                    if (coord.androidAppSearchQuery.isNotEmpty()) {
                        coordinator.setAndroidAppSearchQuery("")
                    } else {
                        coordinator.setPageSearchBarFocused(false)
                    }
                    true
                }
                else -> true
            }
        }

        val filteredApps = state.currentAndroidFolderApps.filter { app ->
            val matchesTab = when (coord.androidAppTab) {
                AndroidAppFilterTab.FAVORITES -> app.isFavorite
                else -> true
            }
            val q = coord.androidAppSearchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
            matchesTab && matchesSearch
        }
        val selectedApp = filteredApps.firstOrNull { it.packageName == coord.selectedAndroidAppPackage }
            ?: filteredApps.firstOrNull()

        return when (action) {
            GamepadAction.UP -> {
                val idx = filteredApps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                if (filteredApps.isNotEmpty() && idx > 0) {
                    coordinator.selectAndroidAppPackage(filteredApps[idx - 1].packageName)
                } else {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.LEFT -> {
                if (filteredApps.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filteredApps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                    val nextIdx = (idx - 1).coerceAtLeast(0)
                    if (nextIdx == idx) recordBoundaryBump()
                    else coordinator.selectAndroidAppPackage(filteredApps[nextIdx].packageName)
                    true
                }
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                if (filteredApps.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filteredApps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                    val nextIdx = (idx + 1).coerceAtMost(filteredApps.lastIndex)
                    if (nextIdx == idx) recordBoundaryBump()
                    else coordinator.selectAndroidAppPackage(filteredApps[nextIdx].packageName)
                    true
                }
            }
            GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                val tabs = AndroidAppFilterTab.entries
                val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                val step = stepClampedIndex(tabs.indexOf(coord.androidAppTab).coerceAtLeast(0), tabs.size, delta)
                if (step.didMove) {
                    val nextTab = tabs[step.nextIndex]
                    setAndroidAppTab(nextTab)
                    val nextApps = state.currentAndroidFolderApps.filter { app ->
                        val matchesTab = when (nextTab) {
                            AndroidAppFilterTab.FAVORITES -> app.isFavorite
                            else -> true
                        }
                        val q = coord.androidAppSearchQuery.trim()
                        val matchesSearch = q.isEmpty() ||
                            app.label.contains(q, ignoreCase = true) ||
                            app.packageName.contains(q, ignoreCase = true)
                        matchesTab && matchesSearch
                    }
                    coordinator.selectAndroidAppPackage(nextApps.firstOrNull()?.packageName)
                } else {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.CONFIRM -> {
                selectedApp?.let { launchAndroidAppSmart(it.packageName); true } ?: false
            }
            GamepadAction.FAVORITE -> {
                selectedApp?.let { toggleAppFavorite(it.packageName); true } ?: false
            }
            GamepadAction.CYCLE_SORT -> {
                toggleAndroidAppSortOrder()
                true
            }
            GamepadAction.BACK -> {
                if (coord.androidAppSearchQuery.isNotEmpty()) {
                    coordinator.setAndroidAppSearchQuery("")
                } else {
                    closeOpenedConsole()
                }
                true
            }
            else -> false
        }
    }

    if (coord.pageSearchBarFocused) {
        return when (action) {
            GamepadAction.CONFIRM -> {
                val targetId = if (coord.openedConsoleId == null) "library_search" else "library_search"
                coordinator.beginTextEdit(targetId)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.setPageSearchBarFocused(false)
                true
            }
            GamepadAction.CYCLE_SORT -> {
                if (coord.openedConsoleId != null) {
                    cycleSortOrder()
                }
                true
            }
            GamepadAction.BACK -> {
                if (coord.searchQuery.isNotEmpty()) {
                    setSearchQuery("")
                } else {
                    coordinator.setPageSearchBarFocused(false)
                }
                true
            }
            else -> false
        }
    }

    val onConsoleLevel1 = coord.openedConsoleId == null

    if (onConsoleLevel1) {
        val consoleLayout = coord.consoleBrowseLayoutMode
        return when (action) {
            GamepadAction.LEFT -> { moveLocalLibraryCarouselHorizontal(-1); true }
            GamepadAction.RIGHT -> { moveLocalLibraryCarouselHorizontal(1); true }
            GamepadAction.UP -> {
                when (consoleLayout) {
                    GameBrowseLayoutMode.COVERFLOW_3D -> {
                        recordBoundaryBump()
                        true
                    }
                    GameBrowseLayoutMode.POSTER_GRID -> {
                        moveLocalLibraryConsoleGridVertical(
                            -1,
                            columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                        )
                        true
                    }
                    GameBrowseLayoutMode.COMPACT_LIST -> {
                        moveLocalLibraryConsoleGridVertical(-1, columns = 1)
                        true
                    }
                }
            }
            GamepadAction.DOWN -> {
                when (consoleLayout) {
                    GameBrowseLayoutMode.COVERFLOW_3D -> {
                        recordBoundaryBump()
                        true
                    }
                    GameBrowseLayoutMode.POSTER_GRID -> {
                        moveLocalLibraryConsoleGridVertical(
                            1,
                            columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                        )
                        true
                    }
                    GameBrowseLayoutMode.COMPACT_LIST -> {
                        moveLocalLibraryConsoleGridVertical(1, columns = 1)
                        true
                    }
                }
            }
            GamepadAction.CONFIRM -> state.highlightedConsole?.let { openConsole(it.id); true } ?: false
            GamepadAction.FAVORITE -> {
                cycleConsoleBrowseLayoutMode(1)
                true
            }
            GamepadAction.PREV_PLATFORM -> {
                if (jumpLocalLibraryCarouselGroup(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                if (jumpLocalLibraryCarouselGroup(1) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.BACK -> when {
                coord.searchQuery.isNotEmpty() -> { setSearchQuery(""); true }
                coord.inConsolesFolder || coord.openedConsoleCategory != null -> { closeOpenedConsole(); true }
                else -> true
            }
            else -> false
        }
    }

    val inCollectionsFolder = coord.openedConsoleId == COLLECTIONS_FOLDER_ID ||
        coord.localLibraryViewMode == LocalLibraryViewMode.COLLECTIONS
    val layoutMode = coord.gameBrowseLayoutMode
    val gameGridCols = if (state.isDualSimulatedOrActive) {
        com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
    } else {
        com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_COLUMNS
    }
    val horizontalCols = if (layoutMode == GameBrowseLayoutMode.POSTER_GRID) {
        gameGridCols
    } else {
        1
    }
    return when (action) {
        GamepadAction.LEFT -> { moveGameSelection(-1, 0, horizontalCols); true }
        GamepadAction.RIGHT -> { moveGameSelection(1, 0, horizontalCols); true }
        GamepadAction.UP -> {
            when (layoutMode) {
                GameBrowseLayoutMode.COVERFLOW_3D -> recordBoundaryBump()
                GameBrowseLayoutMode.POSTER_GRID -> moveGameSelection(0, -1, gameGridCols)
                GameBrowseLayoutMode.COMPACT_LIST -> moveGameSelection(0, -1, 1)
            }
            true
        }
        GamepadAction.DOWN -> {
            when (layoutMode) {
                GameBrowseLayoutMode.COVERFLOW_3D -> recordBoundaryBump()
                GameBrowseLayoutMode.POSTER_GRID -> moveGameSelection(0, 1, gameGridCols)
                GameBrowseLayoutMode.COMPACT_LIST -> moveGameSelection(0, 1, 1)
            }
            true
        }
        GamepadAction.CONFIRM -> state.selectedGame?.let { launchGame(it); true } ?: false
        GamepadAction.FAVORITE -> state.selectedGame?.let { openDetails(it.id); true } ?: false
        GamepadAction.CYCLE_SORT -> {
            cycleSortOrder()
            true
        }
        GamepadAction.QUICK_JUMP_AZ -> {
            if (state.displayedGames.isNotEmpty()) {
                coordinator.setActiveOverlayModal("az_jump_modal")
            }
            true
        }
        GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
            val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
            if (inCollectionsFolder) {
                val cols = state.collections.distinctBy { it.collection.id }
                if (cols.isEmpty()) {
                    recordBoundaryBump()
                } else {
                    val curIdx = cols.indexOfFirst { it.collection.id == coord.selectedCollectionId }.coerceAtLeast(0)
                    val step = stepClampedIndex(curIdx, cols.size, delta)
                    if (step.didMove) {
                        selectCollection(cols[step.nextIndex].collection.id)
                    } else {
                        recordBoundaryBump()
                    }
                }
            } else {
                if (fastSkipGameListPage(forward = delta > 0) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
            }
            true
        }
        GamepadAction.BACK -> {
            if (coord.searchQuery.isNotEmpty()) {
                setSearchQuery("")
            } else {
                closeOpenedConsole()
            }
            true
        }
        else -> false
    }
}

private fun InfinityViewModel.handleRommGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val romm = state.rommState
    if (!romm.isConnected) {
        return when (action) {
            GamepadAction.UP -> {
                coordinator.moveRommLoginFocus(-1)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveRommLoginFocus(1)
                true
            }
            GamepadAction.LEFT -> {
                if (state.coordinator.rommLoginFocusIndex == 1) {
                    val outcome = coordinator.stepRommLoginAuthModeClamped(state.settings.rommAuthMode, -1)
                    if (outcome == ClampedStepOutcome.AT_BOUNDARY) recordBoundaryBump()
                    true
                } else {
                    coordinator.stepRommLogin()
                    true
                }
            }
            GamepadAction.RIGHT -> {
                if (state.coordinator.rommLoginFocusIndex == 1) {
                    val outcome = coordinator.stepRommLoginAuthModeClamped(state.settings.rommAuthMode, 1)
                    if (outcome == ClampedStepOutcome.AT_BOUNDARY) recordBoundaryBump()
                    true
                } else {
                    coordinator.stepRommLogin()
                    true
                }
            }
            GamepadAction.PREV_PLATFORM -> {
                val outcome = coordinator.stepRommLoginAuthModeClamped(state.settings.rommAuthMode, -1)
                if (outcome == ClampedStepOutcome.AT_BOUNDARY) recordBoundaryBump()
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                val outcome = coordinator.stepRommLoginAuthModeClamped(state.settings.rommAuthMode, 1)
                if (outcome == ClampedStepOutcome.AT_BOUNDARY) recordBoundaryBump()
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.activateRommLogin()
                true
            }
            GamepadAction.BACK -> true
            else -> false
        }
    }

    if (state.coordinator.pageSearchBarFocused) {
        return when (action) {
            GamepadAction.CONFIRM -> {
                coordinator.beginTextEdit("romm_search")
                true
            }
            GamepadAction.DOWN -> {
                coordinator.setPageSearchBarFocused(false)
                true
            }
            GamepadAction.CYCLE_SORT -> {
                if (romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) {
                    cycleRommSortOrder()
                }
                true
            }
            GamepadAction.BACK -> {
                if (romm.searchQuery.isNotBlank()) {
                    searchRommRoms("")
                } else {
                    coordinator.setPageSearchBarFocused(false)
                }
                true
            }
            else -> false
        }
    }

    val showRomsList = romm.openedPlatformId != null || romm.searchQuery.isNotBlank()
    if (!showRomsList) {
        val consoleLayout = state.coordinator.consoleBrowseLayoutMode
        return when (action) {
            GamepadAction.LEFT -> { moveRommCarouselHorizontal(-1); true }
            GamepadAction.RIGHT -> { moveRommCarouselHorizontal(1); true }
            GamepadAction.UP -> {
                when (consoleLayout) {
                    GameBrowseLayoutMode.COVERFLOW_3D -> {
                        recordBoundaryBump()
                        true
                    }
                    GameBrowseLayoutMode.POSTER_GRID -> {
                        moveRommConsoleGridVertical(
                            -1,
                            columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                        )
                        true
                    }
                    GameBrowseLayoutMode.COMPACT_LIST -> {
                        moveRommConsoleGridVertical(-1, columns = 1)
                        true
                    }
                }
            }
            GamepadAction.DOWN -> {
                when (consoleLayout) {
                    GameBrowseLayoutMode.COVERFLOW_3D -> {
                        recordBoundaryBump()
                        true
                    }
                    GameBrowseLayoutMode.POSTER_GRID -> {
                        moveRommConsoleGridVertical(
                            1,
                            columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                        )
                        true
                    }
                    GameBrowseLayoutMode.COMPACT_LIST -> {
                        moveRommConsoleGridVertical(1, columns = 1)
                        true
                    }
                }
            }
            GamepadAction.FAVORITE -> {
                cycleConsoleBrowseLayoutMode(1)
                true
            }
            GamepadAction.PREV_PLATFORM -> {
                if (jumpRommCarouselTier(-1) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                if (jumpRommCarouselTier(1) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.CONFIRM -> romm.highlightedPlatform?.let { openRommPlatform(it.id); true } ?: false
            GamepadAction.BACK -> true
            else -> false
        }
    }

    val roms = state.displayedRommRoms
    val currentRom = romm.selectedRom
    val romIdx = roms.indexOfFirst { it.id == currentRom?.id }.coerceAtLeast(0)
    val layoutMode = state.coordinator.gameBrowseLayoutMode
    val rommGridCols = if (state.isDualSimulatedOrActive) {
        com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
    } else {
        com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_COLUMNS
    }
    return when (action) {
        GamepadAction.UP -> {
            if (roms.isEmpty() || layoutMode == GameBrowseLayoutMode.COVERFLOW_3D) {
                recordBoundaryBump()
            } else {
                val nextIdx = if (layoutMode == GameBrowseLayoutMode.POSTER_GRID) {
                    com.infinityfe.app.ui.components.stepLockedGridIndex(
                        currentIndex = romIdx,
                        itemCount = roms.size,
                        deltaCol = 0,
                        deltaRow = -1,
                        columns = rommGridCols
                    )
                } else {
                    com.infinityfe.app.ui.components.stepLockedListIndex(
                        currentIndex = romIdx,
                        itemCount = roms.size,
                        delta = -1
                    )
                }
                if (nextIdx != romIdx) {
                    selectRommRom(roms[nextIdx].id)
                } else {
                    recordBoundaryBump()
                }
            }
            true
        }
        GamepadAction.LEFT -> {
            if (roms.isEmpty()) {
                recordBoundaryBump()
                true
            } else {
                val prevIdx = when (layoutMode) {
                    GameBrowseLayoutMode.POSTER_GRID ->
                        com.infinityfe.app.ui.components.stepLockedGridIndex(
                            currentIndex = romIdx,
                            itemCount = roms.size,
                            deltaCol = -1,
                            deltaRow = 0,
                            columns = rommGridCols
                        )
                    GameBrowseLayoutMode.COVERFLOW_3D ->
                        if (com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap(
                                itemCount = roms.size,
                                hasPendingPagination = romm.canLoadMore
                            )
                        ) {
                            (romIdx - 1).mod(roms.size)
                        } else {
                            (romIdx - 1).coerceAtLeast(0)
                        }
                    GameBrowseLayoutMode.COMPACT_LIST ->
                        (romIdx - 1).coerceAtLeast(0)
                }
                if (prevIdx != romIdx) {
                    selectRommRom(roms[prevIdx].id)
                } else {
                    recordBoundaryBump()
                }
                true
            }
        }
        GamepadAction.RIGHT -> {
            if (roms.isEmpty()) {
                recordBoundaryBump()
                true
            } else {
                val nextIdx = when (layoutMode) {
                    GameBrowseLayoutMode.POSTER_GRID ->
                        com.infinityfe.app.ui.components.stepLockedGridIndex(
                            currentIndex = romIdx,
                            itemCount = roms.size,
                            deltaCol = 1,
                            deltaRow = 0,
                            columns = rommGridCols
                        )
                    GameBrowseLayoutMode.COVERFLOW_3D ->
                        if (com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap(
                                itemCount = roms.size,
                                hasPendingPagination = romm.canLoadMore
                            )
                        ) {
                            (romIdx + 1).mod(roms.size)
                        } else {
                            (romIdx + 1).coerceAtMost(roms.lastIndex)
                        }
                    GameBrowseLayoutMode.COMPACT_LIST ->
                        (romIdx + 1).coerceAtMost(roms.lastIndex)
                }
                if (nextIdx != romIdx) {
                    selectRommRom(roms[nextIdx].id)
                } else {
                    recordBoundaryBump()
                }
                if (nextIdx >= roms.lastIndex - 2 && romm.canLoadMore) {
                    loadMoreRommRoms()
                }
                true
            }
        }
        GamepadAction.DOWN -> {
            if (roms.isEmpty()) {
                recordBoundaryBump()
                true
            } else if (layoutMode == GameBrowseLayoutMode.COVERFLOW_3D) {
                recordBoundaryBump()
                true
            } else {
                val nextIdx = if (layoutMode == GameBrowseLayoutMode.POSTER_GRID) {
                    com.infinityfe.app.ui.components.stepLockedGridIndex(
                        currentIndex = romIdx,
                        itemCount = roms.size,
                        deltaCol = 0,
                        deltaRow = 1,
                        columns = rommGridCols
                    )
                } else {
                    com.infinityfe.app.ui.components.stepLockedListIndex(
                        currentIndex = romIdx,
                        itemCount = roms.size,
                        delta = 1
                    )
                }
                if (nextIdx != romIdx) {
                    selectRommRom(roms[nextIdx].id)
                } else {
                    recordBoundaryBump()
                }
                if (nextIdx >= roms.lastIndex - 4 && romm.canLoadMore) {
                    loadMoreRommRoms()
                }
                true
            }
        }
        GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
            val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
            if (romm.openedPlatformId == ROMM_COLLECTIONS_ID && romm.searchQuery.isBlank()) {
                val cols = romm.collections
                if (cols.isEmpty()) {
                    recordBoundaryBump()
                } else {
                    val curIdx = cols.indexOfFirst { it.id == romm.selectedCollectionId }.coerceAtLeast(0)
                    val step = stepClampedIndex(curIdx, cols.size, delta)
                    if (step.didMove) {
                        selectRommCollection(cols[step.nextIndex].id)
                    } else {
                        recordBoundaryBump()
                    }
                }
            } else {
                if (fastSkipGameListPage(forward = delta > 0) == ClampedStepOutcome.AT_BOUNDARY) {
                    recordBoundaryBump()
                }
            }
            true
        }
        GamepadAction.QUICK_JUMP_AZ -> {
            if (roms.isNotEmpty()) {
                coordinator.setActiveOverlayModal("az_jump_modal")
            }
            true
        }
        GamepadAction.CONFIRM -> {
            if (currentRom == null) false
            else {
                openRommGameOptions(currentRom.id)
                true
            }
        }
        GamepadAction.FAVORITE -> {
            cycleGameBrowseLayoutMode(1)
            true
        }
        GamepadAction.CYCLE_SORT -> {
            cycleRommSortOrder()
            true
        }
        GamepadAction.BACK -> {
            if (romm.searchQuery.isNotBlank()) searchRommRoms("")
            else closeOpenedRommPlatform()
            true
        }
        else -> false
    }
}

private fun InfinityViewModel.handleRetroAchievementsGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val ra = state.raState
    if (!ra.isLoggedIn) {
        return when (action) {
            GamepadAction.UP -> {
                coordinator.moveRaLoginFocus(-1, 3)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveRaLoginFocus(1, 3)
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.activateRaLogin()
                true
            }
            GamepadAction.BACK -> true
            else -> false
        }
    }

    val detail = ra.selectedGameDetail
    if (ra.selectedGameId != null) {
        val filtered = detail?.let {
            AchievementPlanner.filterAndSortAchievements(
                achievements = it.achievements,
                distinctPlayers = it.numDistinctPlayers,
                filter = ra.achievementFilter,
                sort = ra.achievementSort,
                plannedIds = ra.plannedIds
            )
        }.orEmpty()
        val selectedAch = filtered.firstOrNull { it.id == state.coordinator.selectedRaAchievementId }
            ?: filtered.firstOrNull()
        val trophyCols = 1
        return when (action) {
            GamepadAction.LEFT -> {
                if (filtered.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                    val nextIdx = (idx - 1).coerceAtLeast(0)
                    if (nextIdx == idx) recordBoundaryBump()
                    else coordinator.selectRaAchievement(filtered[nextIdx].id)
                    true
                }
            }
            GamepadAction.RIGHT -> {
                if (filtered.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                    val nextIdx = (idx + 1).coerceAtMost(filtered.lastIndex)
                    if (nextIdx == idx) recordBoundaryBump()
                    else coordinator.selectRaAchievement(filtered[nextIdx].id)
                    true
                }
            }
            GamepadAction.UP -> {
                if (filtered.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                    if (idx < trophyCols) {
                        recordBoundaryBump()
                    } else {
                        coordinator.selectRaAchievement(filtered[idx - trophyCols].id)
                    }
                    true
                }
            }
            GamepadAction.DOWN -> {
                if (filtered.isEmpty()) {
                    recordBoundaryBump()
                    true
                } else {
                    val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                    val curRow = idx / trophyCols
                    val lastRow = filtered.lastIndex / trophyCols
                    if (curRow >= lastRow) {
                        recordBoundaryBump()
                    } else {
                        val nextIdx = (idx + trophyCols).coerceAtMost(filtered.lastIndex)
                        coordinator.selectRaAchievement(filtered[nextIdx].id)
                    }
                    true
                }
            }
            GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                val filters = RaAchievementFilter.entries
                val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                val step = stepClampedIndex(filters.indexOf(ra.achievementFilter).coerceAtLeast(0), filters.size, delta)
                if (step.didMove) {
                    val nextFilter = filters[step.nextIndex]
                    setRaAchievementFilter(nextFilter)
                    val nextFiltered = detail?.let {
                        AchievementPlanner.filterAndSortAchievements(
                            achievements = it.achievements,
                            distinctPlayers = it.numDistinctPlayers,
                            filter = nextFilter,
                            sort = ra.achievementSort,
                            plannedIds = ra.plannedIds
                        )
                    }.orEmpty()
                    coordinator.selectRaAchievement(nextFiltered.firstOrNull()?.id)
                } else {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.CYCLE_SORT -> {
                val sorts = RaAchievementSort.entries
                val nextSort = sorts[(sorts.indexOf(ra.achievementSort) + 1) % sorts.size]
                setRaAchievementSort(nextSort)
                val nextFiltered = detail?.let {
                    AchievementPlanner.filterAndSortAchievements(
                        achievements = it.achievements,
                        distinctPlayers = it.numDistinctPlayers,
                        filter = ra.achievementFilter,
                        sort = nextSort,
                        plannedIds = ra.plannedIds
                    )
                }.orEmpty()
                coordinator.selectRaAchievement(nextFiltered.firstOrNull()?.id)
                true
            }
            GamepadAction.CONFIRM, GamepadAction.FAVORITE -> {
                if (detail != null && selectedAch != null && !selectedAch.isEarned) {
                    togglePlanAchievement(detail, selectedAch)
                    true
                } else {
                    false
                }
            }
            GamepadAction.BACK -> {
                closeSelectedRaGame()
                coordinator.selectRaAchievement(null)
                true
            }
            else -> false
        }
    }

    if (state.coordinator.pageSearchBarFocused) {
        return when (action) {
            GamepadAction.CONFIRM -> {
                coordinator.beginTextEdit("ra_search")
                true
            }
            GamepadAction.DOWN -> {
                coordinator.setPageSearchBarFocused(false)
                true
            }
            GamepadAction.BACK -> {
                if (ra.searchQuery.isNotBlank()) {
                    setRaSearchQuery("")
                } else {
                    coordinator.setPageSearchBarFocused(false)
                }
                true
            }
            else -> false
        }
    }

    return when (action) {
        GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
            val tabs = RaSubTab.entries
            val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
            val step = stepClampedIndex(tabs.indexOf(ra.activeSubTab).coerceAtLeast(0), tabs.size, delta)
            if (step.didMove) {
                selectRaSubTab(tabs[step.nextIndex])
            } else {
                recordBoundaryBump()
            }
            true
        }
        GamepadAction.BACK -> {
            if (ra.searchQuery.isNotBlank()) setRaSearchQuery("")
            true
        }
        GamepadAction.UP, GamepadAction.LEFT, GamepadAction.DOWN, GamepadAction.RIGHT,
        GamepadAction.CONFIRM, GamepadAction.FAVORITE -> when (ra.activeSubTab) {
            RaSubTab.MY_GAMES -> {
                val games = ra.filteredGames
                val cols = state.coordinator.raGridColumns.coerceAtLeast(1)
                val highlighted = games.firstOrNull { it.gameId == state.coordinator.highlightedRaGameId }
                    ?: games.firstOrNull()
                val idx = games.indexOfFirst { it.gameId == highlighted?.gameId }.coerceAtLeast(0)
                when (action) {
                    GamepadAction.UP -> if (games.isEmpty() || idx < cols) {
                        coordinator.setPageSearchBarFocused(true); true
                    } else {
                        coordinator.highlightRaGame(games[(idx - cols).coerceAtLeast(0)].gameId); true
                    }
                    GamepadAction.DOWN -> if (games.isNotEmpty()) {
                        val nextIdx = (idx + cols).coerceAtMost(games.lastIndex)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.LEFT -> if (games.isNotEmpty()) {
                        val nextIdx = (idx - 1).coerceAtLeast(0)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.RIGHT -> if (games.isNotEmpty()) {
                        val nextIdx = (idx + 1).coerceAtMost(games.lastIndex)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.CONFIRM -> highlighted?.let {
                        coordinator.selectRaAchievement(null)
                        selectRaGame(it.gameId)
                        true
                    } ?: false
                    GamepadAction.FAVORITE -> {
                        val filters = RaGameFilter.entries
                        setRaGameFilter(filters[(filters.indexOf(ra.gameFilter) + 1) % filters.size])
                        true
                    }
                    else -> false
                }
            }
            RaSubTab.WANT_TO_PLAY -> {
                val games = ra.filteredWantToPlay
                val cols = state.coordinator.raGridColumns.coerceAtLeast(1)
                val highlighted = games.firstOrNull { it.gameId == state.coordinator.highlightedRaGameId }
                    ?: games.firstOrNull()
                val idx = games.indexOfFirst { it.gameId == highlighted?.gameId }.coerceAtLeast(0)
                when (action) {
                    GamepadAction.UP -> if (games.isEmpty() || idx < cols) {
                        coordinator.setPageSearchBarFocused(true); true
                    } else {
                        coordinator.highlightRaGame(games[(idx - cols).coerceAtLeast(0)].gameId); true
                    }
                    GamepadAction.DOWN -> if (games.isNotEmpty()) {
                        val nextIdx = (idx + cols).coerceAtMost(games.lastIndex)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.LEFT -> if (games.isNotEmpty()) {
                        val nextIdx = (idx - 1).coerceAtLeast(0)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.RIGHT -> if (games.isNotEmpty()) {
                        val nextIdx = (idx + 1).coerceAtMost(games.lastIndex)
                        if (nextIdx == idx) recordBoundaryBump()
                        else coordinator.highlightRaGame(games[nextIdx].gameId)
                        true
                    } else {
                        recordBoundaryBump(); true
                    }
                    GamepadAction.CONFIRM -> highlighted?.let {
                        coordinator.selectRaAchievement(null)
                        selectRaGame(it.gameId)
                        true
                    } ?: false
                    else -> false
                }
            }
        }
        else -> false
    }
}

private fun InfinityViewModel.handleDownloadsGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val coord = state.coordinator
    val showDownloads = coord.selectedDownloadTab == DownloadsFilterTab.ALL ||
        coord.selectedDownloadTab == DownloadsFilterTab.ROM_DOWNLOADS
    val showScraping = coord.selectedDownloadTab == DownloadsFilterTab.ALL ||
        coord.selectedDownloadTab == DownloadsFilterTab.MEDIA_SCRAPING

    val downloads = if (showDownloads) state.downloads.distinctBy { it.entity.id } else emptyList()
    val scrapeItems = if (showScraping) state.scrapeProgress.items.distinctBy { it.gameId } else emptyList()

    // Unified navigable row list: ROM Downloads first, then Artwork Scrape items
    val totalRows = downloads.size + scrapeItems.size
    val selectedDl = if (coord.selectedScrapeGameId == null) {
        downloads.firstOrNull { it.entity.id == coord.selectedDownloadId } ?: downloads.firstOrNull()
    } else null
    val selectedScrape = if (selectedDl == null) {
        scrapeItems.firstOrNull { it.gameId == coord.selectedScrapeGameId } ?: scrapeItems.firstOrNull()
    } else null

    val curRowIdx = when {
        selectedDl != null -> downloads.indexOfFirst { it.entity.id == selectedDl.entity.id }.coerceAtLeast(0)
        selectedScrape != null -> downloads.size + scrapeItems.indexOfFirst { it.gameId == selectedScrape.gameId }.coerceAtLeast(0)
        else -> 0
    }

    fun selectRowByIndex(rowIdx: Int) {
        if (rowIdx in downloads.indices) {
            selectDownloadItem(downloads[rowIdx].entity.id)
        } else {
            val sIdx = rowIdx - downloads.size
            if (sIdx in scrapeItems.indices) {
                selectScrapeItem(scrapeItems[sIdx].gameId)
            }
        }
    }

    val hasFinished = state.downloads.any {
        it.statusEnum == DownloadStatus.COMPLETED ||
            it.statusEnum == DownloadStatus.FAILED ||
            it.statusEnum == DownloadStatus.CANCELLED
    } || state.scrapeProgress.items.isNotEmpty()
    val quickActions = com.infinityfe.app.ui.screens.visibleDownloadsQuickActions(
        isScraping = state.scrapeProgress.isScraping,
        hasFinished = hasFinished
    )
    val actionFocus = coord.downloadsActionFocusIndex?.coerceIn(0, quickActions.lastIndex)

    if (action == GamepadAction.PREV_PLATFORM || action == GamepadAction.NEXT_PLATFORM) {
        val tabs = DownloadsFilterTab.entries
        val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
        val step = stepClampedIndex(tabs.indexOf(coord.selectedDownloadTab).coerceAtLeast(0), tabs.size, delta)
        if (step.didMove) {
            val nextTab = tabs[step.nextIndex]
            setDownloadTab(nextTab)
            val nextDownloads = if (nextTab == DownloadsFilterTab.MEDIA_SCRAPING) emptyList() else state.downloads
            val nextScrapes = if (nextTab == DownloadsFilterTab.ROM_DOWNLOADS) emptyList() else state.scrapeProgress.items
            when {
                nextDownloads.isNotEmpty() -> {
                    coordinator.setDownloadsActionFocusIndex(null)
                    selectDownloadItem(nextDownloads.first().entity.id)
                }
                nextScrapes.isNotEmpty() -> {
                    coordinator.setDownloadsActionFocusIndex(null)
                    selectScrapeItem(nextScrapes.first().gameId)
                }
                else -> coordinator.setDownloadsActionFocusIndex(0)
            }
        } else {
            recordBoundaryBump()
        }
        return true
    }

    if (actionFocus != null) {
        return when (action) {
            GamepadAction.UP -> {
                recordBoundaryBump()
                true
            }
            GamepadAction.LEFT -> {
                val next = (actionFocus - 1).coerceAtLeast(0)
                if (next == actionFocus) recordBoundaryBump()
                else coordinator.setDownloadsActionFocusIndex(next)
                true
            }
            GamepadAction.RIGHT -> {
                val next = (actionFocus + 1).coerceAtMost(quickActions.lastIndex)
                if (next == actionFocus) recordBoundaryBump()
                else coordinator.setDownloadsActionFocusIndex(next)
                true
            }
            GamepadAction.DOWN -> {
                if (totalRows > 0) {
                    coordinator.setDownloadsActionFocusIndex(null)
                    if (selectedDl == null && selectedScrape == null) {
                        selectRowByIndex(0)
                    }
                } else {
                    recordBoundaryBump()
                }
                true
            }
            GamepadAction.BACK -> {
                coordinator.setDownloadsActionFocusIndex(null)
                true
            }
            GamepadAction.CONFIRM -> {
                when (quickActions[actionFocus]) {
                    com.infinityfe.app.ui.screens.DownloadsQuickAction.FIND_MISSING_ART -> {
                        if (!state.scrapeProgress.isScraping && state.allGamesCount > 0) {
                            triggerBatchScrape(true)
                        }
                    }
                    com.infinityfe.app.ui.screens.DownloadsQuickAction.REFRESH_ALL_ART -> {
                        if (!state.scrapeProgress.isScraping && state.allGamesCount > 0) {
                            triggerBatchScrape(false)
                        }
                    }
                    com.infinityfe.app.ui.screens.DownloadsQuickAction.STOP_ART_SEARCH -> {
                        cancelBatchScrape()
                    }
                    com.infinityfe.app.ui.screens.DownloadsQuickAction.CLEAR_FINISHED -> {
                        clearFinishedDownloads()
                        clearScrapeHistory()
                        coordinator.setDownloadsActionFocusIndex(null)
                    }
                }
                true
            }
            else -> true
        }
    }

    val isDualColumnAll = coord.selectedDownloadTab == DownloadsFilterTab.ALL
    return when (action) {
        GamepadAction.UP -> {
            if (totalRows == 0) {
                coordinator.setDownloadsActionFocusIndex(0)
            } else if (isDualColumnAll) {
                if (selectedDl != null) {
                    val dIdx = downloads.indexOfFirst { it.entity.id == selectedDl.entity.id }.coerceAtLeast(0)
                    if (dIdx <= 0) coordinator.setDownloadsActionFocusIndex(0)
                    else selectDownloadItem(downloads[dIdx - 1].entity.id)
                } else if (selectedScrape != null) {
                    val sIdx = scrapeItems.indexOfFirst { it.gameId == selectedScrape.gameId }.coerceAtLeast(0)
                    if (sIdx <= 0) coordinator.setDownloadsActionFocusIndex(0)
                    else selectScrapeItem(scrapeItems[sIdx - 1].gameId)
                } else {
                    coordinator.setDownloadsActionFocusIndex(0)
                }
            } else if (curRowIdx <= 0) {
                coordinator.setDownloadsActionFocusIndex(0)
            } else {
                selectRowByIndex(curRowIdx - 1)
            }
            true
        }
        GamepadAction.DOWN -> {
            if (totalRows == 0) {
                coordinator.setDownloadsActionFocusIndex(0)
            } else if (isDualColumnAll) {
                if (selectedDl != null) {
                    val dIdx = downloads.indexOfFirst { it.entity.id == selectedDl.entity.id }.coerceAtLeast(0)
                    val next = (dIdx + 1).coerceAtMost(downloads.lastIndex)
                    if (next == dIdx) recordBoundaryBump()
                    else selectDownloadItem(downloads[next].entity.id)
                } else if (selectedScrape != null) {
                    val sIdx = scrapeItems.indexOfFirst { it.gameId == selectedScrape.gameId }.coerceAtLeast(0)
                    val next = (sIdx + 1).coerceAtMost(scrapeItems.lastIndex)
                    if (next == sIdx) recordBoundaryBump()
                    else selectScrapeItem(scrapeItems[next].gameId)
                } else {
                    recordBoundaryBump()
                }
            } else {
                val nextRow = (curRowIdx + 1).coerceAtMost(totalRows - 1)
                if (nextRow == curRowIdx) recordBoundaryBump()
                else selectRowByIndex(nextRow)
            }
            true
        }
        GamepadAction.LEFT -> {
            if (totalRows == 0) {
                coordinator.setDownloadsActionFocusIndex(0)
            } else if (isDualColumnAll) {
                if (selectedScrape != null && downloads.isNotEmpty()) {
                    val sIdx = scrapeItems.indexOfFirst { it.gameId == selectedScrape.gameId }.coerceAtLeast(0)
                    selectDownloadItem(downloads[sIdx.coerceAtMost(downloads.lastIndex)].entity.id)
                } else {
                    recordBoundaryBump()
                }
            } else if (curRowIdx > 0) {
                selectRowByIndex(curRowIdx - 1)
            } else {
                coordinator.setDownloadsActionFocusIndex(0)
            }
            true
        }
        GamepadAction.RIGHT -> {
            if (totalRows == 0) {
                coordinator.setDownloadsActionFocusIndex(0)
            } else if (isDualColumnAll) {
                if (selectedDl != null && scrapeItems.isNotEmpty()) {
                    val dIdx = downloads.indexOfFirst { it.entity.id == selectedDl.entity.id }.coerceAtLeast(0)
                    selectScrapeItem(scrapeItems[dIdx.coerceAtMost(scrapeItems.lastIndex)].gameId)
                } else {
                    recordBoundaryBump()
                }
            } else {
                val nextRow = (curRowIdx + 1).coerceAtMost(totalRows - 1)
                if (nextRow == curRowIdx) recordBoundaryBump()
                else selectRowByIndex(nextRow)
            }
            true
        }
        GamepadAction.CONFIRM -> when {
            selectedDl != null -> {
                when (selectedDl.statusEnum) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> pauseDownload(selectedDl.entity.id)
                    DownloadStatus.PAUSED -> resumeDownload(selectedDl.entity.id)
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> retryDownload(selectedDl.entity.id)
                    DownloadStatus.COMPLETED -> selectedDl.entity.localGameId?.let { launchLocalGameById(it) }
                }
                true
            }
            selectedScrape != null -> {
                val activeItem = selectedScrape.status == com.infinityfe.app.scraper.ScrapeItemStatus.SCRAPING ||
                    selectedScrape.status == com.infinityfe.app.scraper.ScrapeItemStatus.QUEUED
                if (activeItem && state.scrapeProgress.isScraping) {
                    cancelBatchScrape()
                } else {
                    removeScrapeItem(selectedScrape.gameId)
                }
                true
            }
            else -> false
        }
        GamepadAction.FAVORITE -> when {
            selectedDl != null -> {
                when (selectedDl.statusEnum) {
                    DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING, DownloadStatus.PAUSED -> cancelDownload(selectedDl.entity.id)
                    else -> requestDeleteDownload(selectedDl.entity.id)
                }
                true
            }
            selectedScrape != null -> {
                val activeItem = selectedScrape.status == com.infinityfe.app.scraper.ScrapeItemStatus.SCRAPING ||
                    selectedScrape.status == com.infinityfe.app.scraper.ScrapeItemStatus.QUEUED
                if (activeItem && state.scrapeProgress.isScraping) {
                    cancelBatchScrape()
                } else {
                    removeScrapeItem(selectedScrape.gameId)
                }
                true
            }
            else -> false
        }
        GamepadAction.BACK -> true
        else -> false
    }
}

internal fun findMatchingLocalGame(rom: RommRom, allGames: List<GameEntity>): GameEntity? {
    val romFile = rom.fileName.trim()
    val romTitle = rom.name.trim()
    return allGames.firstOrNull { g ->
        g.fileName.equals(romFile, ignoreCase = true) ||
            (g.title.equals(romTitle, ignoreCase = true) &&
                (rom.platformSlug.isBlank() || g.platformId.equals(rom.platformSlug, ignoreCase = true)))
    }
}

private fun InfinityViewModel.handleKidOsGamepad(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val coord = state.coordinator
    val tabs = availableKidShelfTabs()
    val activeTab = if (coord.kidShelfTab in tabs) coord.kidShelfTab else KidShelfTab.ALL_GAMES

    when (action) {
        GamepadAction.PREV_PLATFORM -> {
            stepKidShelfTabClamped(-1)
            return true
        }
        GamepadAction.NEXT_PLATFORM -> {
            stepKidShelfTabClamped(1)
            return true
        }
        GamepadAction.CYCLE_SORT -> {
            spinKidMysteryGame()
            return true
        }
        GamepadAction.SEARCH -> {
            if (activeTab != KidShelfTab.APPS && state.displayedGames.isNotEmpty()) {
                toggleKidBrowseMode()
            } else {
                recordBoundaryBump()
            }
            return true
        }
        GamepadAction.BACK -> {
            if (activeTab != KidShelfTab.ALL_GAMES) {
                setKidShelfTab(KidShelfTab.ALL_GAMES)
            } else {
                recordBoundaryBump()
            }
            return true
        }
        else -> Unit
    }

    if (activeTab == KidShelfTab.APPS) {
        val apps = state.androidApps.filter { !it.isHidden }
        if (apps.isEmpty()) {
            recordBoundaryBump()
            return true
        }
        val curIdx = coord.kidSelectedAppIndex.coerceIn(0, apps.lastIndex)
        return when (action) {
            GamepadAction.LEFT -> {
                if (curIdx > 0) coordinator.setKidSelectedAppIndex(curIdx - 1, apps.size)
                else recordBoundaryBump()
                true
            }
            GamepadAction.RIGHT -> {
                if (curIdx < apps.lastIndex) coordinator.setKidSelectedAppIndex(curIdx + 1, apps.size)
                else recordBoundaryBump()
                true
            }
            GamepadAction.UP -> {
                if (curIdx >= 4) coordinator.setKidSelectedAppIndex(curIdx - 4, apps.size)
                else recordBoundaryBump()
                true
            }
            GamepadAction.DOWN -> {
                val target = curIdx + 4
                if (target <= apps.lastIndex) coordinator.setKidSelectedAppIndex(target, apps.size)
                else if (curIdx / 4 < apps.lastIndex / 4) coordinator.setKidSelectedAppIndex(apps.lastIndex, apps.size)
                else recordBoundaryBump()
                true
            }
            GamepadAction.CONFIRM -> {
                apps.getOrNull(curIdx)?.let { launchAndroidAppSmart(it.packageName) }
                true
            }
            else -> true
        }
    }

    // Game tabs: ALL_GAMES or FAVORITES
    val games = state.displayedGames
    if (games.isEmpty()) {
        if (action == GamepadAction.LEFT || action == GamepadAction.RIGHT ||
            action == GamepadAction.UP || action == GamepadAction.DOWN ||
            action == GamepadAction.CONFIRM || action == GamepadAction.FAVORITE
        ) {
            recordBoundaryBump()
        }
        return true
    }
    val curIdx = games.indexOfFirst { it.id == state.selectedGame?.id }.coerceAtLeast(0)
    return when (action) {
        GamepadAction.LEFT -> {
            if (curIdx > 0) coordinator.selectGame(games[curIdx - 1].id)
            else recordBoundaryBump()
            true
        }
        GamepadAction.RIGHT -> {
            if (curIdx < games.lastIndex) coordinator.selectGame(games[curIdx + 1].id)
            else recordBoundaryBump()
            true
        }
        GamepadAction.UP -> {
            if (coord.kidBrowseMode == KidBrowseMode.BIG_GRID_3X2 && curIdx >= 4) {
                coordinator.selectGame(games[curIdx - 4].id)
            } else {
                recordBoundaryBump()
            }
            true
        }
        GamepadAction.DOWN -> {
            if (coord.kidBrowseMode == KidBrowseMode.BIG_GRID_3X2) {
                val target = curIdx + 4
                if (target <= games.lastIndex) {
                    coordinator.selectGame(games[target].id)
                } else if (curIdx / 4 < games.lastIndex / 4) {
                    coordinator.selectGame(games[games.lastIndex].id)
                } else {
                    recordBoundaryBump()
                }
            } else {
                recordBoundaryBump()
            }
            true
        }
        GamepadAction.CONFIRM -> {
            games.getOrNull(curIdx)?.let { launchGame(it) }
            true
        }
        GamepadAction.FAVORITE -> {
            games.getOrNull(curIdx)?.let { toggleFavorite(it.id) }
            true
        }
        else -> true
    }
}

