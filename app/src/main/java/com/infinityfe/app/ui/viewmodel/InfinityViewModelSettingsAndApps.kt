package com.infinityfe.app.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.FavoriteHoldOverlayState
import com.infinityfe.app.display.FavoriteHoldPhase
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.customFolderTileId
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.retroachievements.RaGameFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun InfinityViewModel.executePageOptionImpl(kind: PageOptionsMenuKind, optionId: String) {
    val state = uiState.value
    coordinator.closePageOptionsMenu()
    if (optionId == "shortcut_map") {
        openThorShortcutMap()
        return
    }
    if (optionId == "library_stats") {
        openLibraryStatsModal()
        return
    }
    if (optionId == "scan_library") {
        triggerLibraryScan(forceFullRescan = false)
        return
    }
    when (kind) {
        PageOptionsMenuKind.LOCAL_LIBRARY -> when (optionId) {
            "cycle_view" -> {
                val onConsoleLevel1 = state.coordinator.localLibraryViewMode == com.infinityfe.app.display.LocalLibraryViewMode.CONSOLES &&
                    state.coordinator.openedConsoleId == null
                if (onConsoleLevel1) cycleConsoleBrowseLayoutMode(1) else cycleGameBrowseLayoutMode(1)
            }
            "cycle_sort" -> cycleSortOrder()
            "toggle_favorites" -> toggleFilterFavorites()
            "cycle_completion_status" -> cycleFilterCompletionStatus()
            "cycle_region" -> {
                val regions: List<String?> = listOf(null) + state.availableRegions
                if (regions.size > 1) {
                    val idx = regions.indexOf(state.coordinator.filterRegion).let { if (it >= 0) it else 0 }
                    setFilterRegion(regions[(idx + 1) % regions.size])
                }
            }
            "clear_filters" -> {
                setSearchQuery("")
                if (state.coordinator.filterOnlyFavorites) toggleFilterFavorites()
                setFilterRegion(null)
                coordinator.setFilterCompletionStatus(null)
            }
            "toggle_hide_clones" -> setHideRegionClones(!state.settings.hideRegionClones)
            "toggle_selected_favorite" -> state.selectedGame?.let { toggleFavorite(it.id) }
            "quick_collections" -> state.selectedGame?.let { coordinator.setQuickCollectionPickerGameId(it.id) }
            "hide_selected_game" -> state.selectedGame?.let { game ->
                toggleHidden(game.id)
                coordinator.postStatus("Hidden \"${game.title}\" (unhide in Settings → Library)")
            }
            "az_quick_jump" -> coordinator.setActiveOverlayModal("az_jump_modal")
            "search" -> {
                coordinator.setPageSearchBarFocused(true)
                coordinator.beginTextEdit("library_search")
            }
        }
        PageOptionsMenuKind.ANDROID_FOLDER -> when (optionId) {
            "toggle_tab" -> {
                val nextTab = if (state.coordinator.androidAppTab == AndroidAppFilterTab.FAVORITES) {
                    AndroidAppFilterTab.ALL
                } else {
                    AndroidAppFilterTab.FAVORITES
                }
                coordinator.setAndroidAppTab(nextTab)
                coordinator.selectAndroidAppPackage(null)
            }
            "refresh_apps" -> refreshAndroidApps()
        }
        PageOptionsMenuKind.ROMM -> when (optionId) {
            "cycle_sort" -> cycleRommSortOrder()
            "toggle_local" -> toggleRommFilterLocal()
            "cycle_region" -> {
                val regions: List<String?> = listOf(null) + state.availableRommRegions
                if (regions.size > 1) {
                    val idx = regions.indexOf(state.coordinator.rommFilterRegion).let { if (it >= 0) it else 0 }
                    setRommFilterRegion(regions[(idx + 1) % regions.size])
                }
            }
            "clear_filters" -> {
                if (state.rommState.searchQuery.isNotBlank()) searchRommRoms("")
                clearRommFilters()
            }
            "download_batch" -> enqueueSelectedRommBatchDownloads()
            "clear_batch" -> coordinator.clearRommBatchSelection()
            "toggle_selected_batch" -> state.rommState.selectedRom?.let { coordinator.toggleRommBatchSelection(it.id) }
            "az_quick_jump" -> coordinator.setActiveOverlayModal("az_jump_modal")
            "import_romm_favorites_collections" -> importRommFavoritesAndCollections()
            "refresh" -> refreshRommPlatforms()
            "load_more" -> loadMoreRommRoms()
            "disconnect" -> disconnectRomm()
        }
        PageOptionsMenuKind.RETRO_ACHIEVEMENTS -> when (optionId) {
            "cycle_filter" -> {
                val filters = RaGameFilter.entries
                val curIdx = filters.indexOf(state.raState.gameFilter).let { if (it >= 0) it else 0 }
                setRaGameFilter(filters[(curIdx + 1) % filters.size])
            }
            "refresh" -> refreshRetroAchievements()
            "logout" -> logoutRetroAchievements()
        }
        PageOptionsMenuKind.DOWNLOADS -> when (optionId) {
            "cancel_scrape" -> cancelBatchScrape()
            "scrape_missing" -> triggerBatchScrape(onlyMissingCover = true)
            "rescrape_all" -> triggerBatchScrape(onlyMissingCover = false)
            "clear_finished" -> {
                clearFinishedDownloads()
                clearScrapeHistory()
            }
        }
        PageOptionsMenuKind.SETTINGS -> when (optionId) {
            "settings_search" -> coordinator.openSettingsSearch()
            "open_all_apps" -> {
                val isDual = state.isDualSimulatedOrActive
                openAppDrawer(
                    controllerFocused = !isDual,
                    assignDockSlot = null,
                    showOnPrimaryTop = !isDual
                )
            }
        }
    }
}

internal fun InfinityViewModel.canHoldXToToggleFavoriteImpl(state: InfinityUiState): GameEntity? {
    if (!state.isHydrated || !state.settings.onboardingComplete) return null
    val coord = state.coordinator
    val inModalOrEdit = coord.activeTextEditId != null ||
        coord.activeOverlayModalKey != null ||
        coord.gameSwitchPrompt != null ||
        coord.launchFallback != null ||
        coord.preLaunchPrompt != null ||
        coord.pinModalRequest != null ||
        coord.activePageOptionsMenu != null ||
        coord.emulatorPickerTarget != null ||
        coord.isPageDrawerOpen ||
        state.detailGame != null ||
        (coord.isAppDrawerOpen && (coord.appDrawerOnPrimaryTop || (!state.isDualSimulatedOrActive && coord.appDrawerControllerFocused)))
    if (inModalOrEdit || coord.pageSearchBarFocused) return null
    if (coord.activeSection != FrontendSection.LOCAL_LIBRARY || coord.openedConsoleId == null) return null
    if (coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(coord.openedConsoleId) != null) {
        return null
    }
    return state.selectedGame
}

internal fun InfinityViewModel.updateFavoriteHoldProgressImpl(
    gameId: Long,
    gameTitle: String,
    isFavoriting: Boolean,
    progress: Float
) {
    favoriteCompletionClearJob?.cancel()
    coordinator.setFavoriteHoldOverlay(
        FavoriteHoldOverlayState(
            gameId = gameId,
            gameTitle = gameTitle,
            isFavoriting = isFavoriting,
            phase = FavoriteHoldPhase.HOLDING,
            progress = progress.coerceIn(0f, 1f)
        )
    )
}

internal fun InfinityViewModel.cancelFavoriteHoldOverlayImpl() {
    if (coordinator.state.value.favoriteHoldOverlay?.phase == FavoriteHoldPhase.HOLDING) {
        coordinator.setFavoriteHoldOverlay(null)
    }
}

internal fun InfinityViewModel.completeFavoriteHoldImpl(
    gameId: Long,
    gameTitle: String,
    targetIsFavorite: Boolean
) {
    val current = uiState.value.allGames.firstOrNull { it.id == gameId }
        ?: uiState.value.selectedGame?.takeIf { it.id == gameId }
    if (current != null && current.isFavorite != targetIsFavorite) {
        toggleFavorite(gameId)
    }
    val seq = ++favoriteCompletionSeq
    favoriteCompletionClearJob?.cancel()
    coordinator.setFavoriteHoldOverlay(
        FavoriteHoldOverlayState(
            gameId = gameId,
            gameTitle = gameTitle,
            isFavoriting = targetIsFavorite,
            phase = FavoriteHoldPhase.COMPLETED,
            progress = 1f,
            completionNonce = seq
        )
    )
    favoriteCompletionClearJob = viewModelScope.launch {
        delay(720L)
        val currentOverlay = coordinator.state.value.favoriteHoldOverlay
        if (currentOverlay?.phase == FavoriteHoldPhase.COMPLETED && currentOverlay.completionNonce == seq) {
            coordinator.setFavoriteHoldOverlay(null)
        }
    }
}

internal fun InfinityViewModel.openAppDrawerImpl(
    controllerFocused: Boolean,
    assignDockSlot: Int?,
    showOnPrimaryTop: Boolean
) {
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
    }
    val allowControllerFocus = controllerFocused && (showOnPrimaryTop || !uiState.value.isDualSimulatedOrActive)
    coordinator.openAppDrawer(
        controllerFocused = allowControllerFocus,
        assignDockSlot = assignDockSlot,
        showOnPrimaryTop = showOnPrimaryTop
    )
}

internal fun InfinityViewModel.closeAppDrawerImpl() {
    if (coordinator.state.value.isAppDrawerOpen && coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    coordinator.closeAppDrawer()
}

internal fun InfinityViewModel.toggleAppDrawerImpl(controllerFocused: Boolean) {
    val current = coordinator.state.value
    if (current.isAppDrawerOpen) {
        if (current.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        coordinator.closeAppDrawer()
    } else {
        if (current.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
        }
        val allowControllerFocus = controllerFocused && !uiState.value.isDualSimulatedOrActive
        coordinator.openAppDrawer(controllerFocused = allowControllerFocus)
    }
}

internal fun InfinityViewModel.openPageDrawerImpl() {
    val state = uiState.value
    if (state.settings.isChildModeActive || !state.settings.onboardingComplete) return
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
    }
    coordinator.openPageDrawer()
}

internal fun InfinityViewModel.closePageDrawerImpl() {
    if (coordinator.state.value.isPageDrawerOpen && coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    coordinator.closePageDrawer()
}

internal fun InfinityViewModel.togglePageDrawerImpl(fromController: Boolean = false): Boolean {
    val state = uiState.value
    if (state.settings.isChildModeActive || !state.settings.onboardingComplete) return false
    if (fromController) {
        val nowNano = System.nanoTime()
        if (lastControllerPageDrawerToggleNano != 0L &&
            (nowNano - lastControllerPageDrawerToggleNano) in 0L..180_000_000L
        ) {
            return true
        }
        lastControllerPageDrawerToggleNano = nowNano
    }
    val opened = coordinator.togglePageDrawer()
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(if (opened) UiSoundKind.TAB_NEXT else UiSoundKind.BACK)
    }
    return true
}

internal fun InfinityViewModel.activatePageDrawerSelectionImpl(index: Int) {
    val state = uiState.value
    if (state.settings.isChildModeActive) {
        coordinator.closePageDrawer()
        return
    }
    val sections = FrontendSection.entries
    when {
        index == -1 && state.continuePlayingGame != null -> {
            val continueGame = state.continuePlayingGame
            coordinator.closePageDrawer()
            launchGame(continueGame)
        }
        index in sections.indices -> selectSection(sections[index])
        index == com.infinityfe.app.ui.components.LEFT_DRAWER_SHORTCUT_MAP_INDEX -> {
            coordinator.closePageDrawer()
            openThorShortcutMap()
        }
        else -> {
            coordinator.closePageDrawer()
            val isDual = state.isDualSimulatedOrActive
            openAppDrawer(
                controllerFocused = !isDual,
                assignDockSlot = null,
                showOnPrimaryTop = !isDual
            )
        }
    }
}

internal fun InfinityViewModel.setBottomDockEnabledImpl(enabled: Boolean) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(2)
    }
    if (!enabled) {
        coordinator.setBottomDockEditMode(false)
    }
    viewModelScope.launch { settingsRepo.setBottomDockEnabled(enabled) }
}

internal fun InfinityViewModel.setAutoHideBottomDockImpl(enabled: Boolean) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(2)
    }
    viewModelScope.launch { settingsRepo.setAutoHideBottomDock(enabled) }
}

internal fun InfinityViewModel.setBottomDockSlotCountImpl(count: Int) {
    val safe = normalizeBottomDockSlotCount(count)
    viewModelScope.launch {
        settingsRepo.setBottomDockSlotCount(safe)
    }
}

internal fun InfinityViewModel.swapBottomDockSlotsImpl(fromIndex: Int, toIndex: Int) {
    val maxSlots = uiState.value.settings.bottomDockSlotCount.coerceIn(
        MIN_BOTTOM_DOCK_SLOT_COUNT,
        MAX_BOTTOM_DOCK_SLOT_COUNT
    )
    if (fromIndex == toIndex || fromIndex !in 0 until maxSlots || toIndex !in 0 until maxSlots) return
    viewModelScope.launch {
        settingsRepo.swapBottomDockSlots(fromIndex, toIndex)
    }
}

internal fun InfinityViewModel.setBottomDockSlotImpl(slotIndex: Int, packageName: String?) {
    if (slotIndex !in 0 until MAX_BOTTOM_DOCK_SLOT_COUNT) return
    val wasAssigning = coordinator.state.value.appDrawerAssigningDockSlot != null
    viewModelScope.launch {
        settingsRepo.setBottomDockSlot(slotIndex, packageName)
        if (packageName.isNullOrBlank()) {
            coordinator.postStatus("Cleared Dock Slot ${slotIndex + 1}")
        } else {
            val label = uiState.value.androidApps.firstOrNull { it.packageName == packageName }?.label ?: packageName
            coordinator.postStatus("Pinned $label to Dock Slot ${slotIndex + 1}")
        }
    }
    if (wasAssigning) {
        coordinator.closeAppDrawer()
    }
}

internal fun InfinityViewModel.clearAllBottomDockSlotsImpl() {
    viewModelScope.launch {
        settingsRepo.setBottomDockPackages(List(MAX_BOTTOM_DOCK_SLOT_COUNT) { "" })
        coordinator.postStatus("Cleared all Bottom Dock shortcuts")
    }
}

internal fun InfinityViewModel.createAppFolderImpl(name: String, accentHex: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
        appsRepo.createFolder(name, accentHex)
        coordinator.postStatus("Created folder \"${name.trim()}\"")
    }
}

internal fun InfinityViewModel.renameAppFolderImpl(folderId: Long, name: String, accentHex: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
        appsRepo.renameFolder(folderId, name, accentHex)
    }
}

internal fun InfinityViewModel.deleteAppFolderImpl(folderId: Long) {
    viewModelScope.launch {
        appsRepo.deleteFolder(folderId)
        if (coordinator.state.value.openedConsoleId == customFolderTileId(folderId)) {
            coordinator.closeOpenedConsole()
        }
        coordinator.postStatus("Deleted custom folder")
    }
}

internal fun InfinityViewModel.setScreenModeImpl(mode: ScreenMode) {
    val previousMode = uiState.value.settings.screenMode
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(2)
    }
    fun prepareDualScreenRestore() {
        container.displayTopologyManager.refresh()
        container.homeLauncherManager.syncSecondaryHomeComponentEnabled(true)
        coordinator.clearExternalLaunchGrace()
        coordinator.markUserDismissedSecondary(false)
        coordinator.setSecondaryHiddenForBackground(false)
        coordinator.setSecondaryExternalActivityOpen(false)
    }
    if (previousMode == mode) {
        if (mode == ScreenMode.AUTO_DUAL) {
            prepareDualScreenRestore()
        } else {
            container.homeLauncherManager.syncSecondaryHomeComponentEnabled(false)
        }
        viewModelScope.launch { settingsRepo.setScreenMode(mode) }
        if (mode == ScreenMode.AUTO_DUAL && !coordinator.state.value.secondaryActivityResumed) {
            coordinator.requestReopenSecondary()
        }
        return
    }
    viewModelScope.launch {
        coordinator.setScreenModeTransitionTarget(mode)
        if (mode == ScreenMode.AUTO_DUAL) {
            prepareDualScreenRestore()
            settingsRepo.setScreenMode(mode)
            coordinator.requestReopenSecondary()
            delay(360L)
        } else {
            coordinator.endTextEdit()
            coordinator.closeAppDrawer()
            coordinator.setBottomDockEditMode(false)
            coordinator.setInputMode(InputMode.CONTROLLER)
            settingsRepo.setScreenMode(mode)
            delay(280L)
            container.homeLauncherManager.syncSecondaryHomeComponentEnabled(false)
            delay(180L)
        }
        if (coordinator.state.value.screenModeTransitionTarget == mode) {
            coordinator.setScreenModeTransitionTarget(null)
        }
    }
}

internal fun InfinityViewModel.setUiSoundVolumeImpl(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    val previous = uiState.value.settings.uiSoundVolume
    viewModelScope.launch { settingsRepo.setUiSoundVolume(clamped) }
    if (clamped > 0.005f) {
        val previewKind = if (clamped < previous - 0.001f) {
            UiSoundKind.MOVE_LEFT
        } else {
            UiSoundKind.MOVE_RIGHT
        }
        InfinityAudioBridge.playUiSound(
            kind = previewKind,
            previewVolumeOverride = clamped
        )
    }
}

internal fun InfinityViewModel.refreshSystemPermissionsImpl() {
    viewModelScope.launch(Dispatchers.IO) {
        val snapshot = container.systemPermissionsManager.snapshot()
        _systemPermissions.value = snapshot
        coordinator.syncWizardStep3PermSnapshot(snapshot.wizardPermMask())
        if (snapshot.allFilesAccess) {
            ensureInfinityDirectoryTreeInternal()
        }
    }
}

internal fun InfinityViewModel.openSystemHomeSettingsImpl() {
    val state = uiState.value
    val targetDisplayId = activeUiDisplayId(state)
    val (launchCtx, _) = container.resolveLaunchContext(preferredDisplayId = targetDisplayId)
    coordinator.setSecondaryExternalActivityOpen(true)
    val opened = container.homeLauncherManager.openSystemHomeSettings(
        launchContext = launchCtx,
        targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
    )
    if (!opened) {
        coordinator.setSecondaryExternalActivityOpen(false)
    }
}
