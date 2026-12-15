package com.infinityfe.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.ConsoleAlertKind
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FavoriteHoldOverlayState
import com.infinityfe.app.display.FavoriteHoldPhase
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.customFolderTileId
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.display.startExternalActivityOnDisplay
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.ui.components.QuickControlItemId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
        coord.isQuickControlsOpen ||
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
    if (index in sections.indices) {
        selectSection(sections[index])
    } else {
        coordinator.closePageDrawer()
        val isDual = state.isDualSimulatedOrActive
        openAppDrawer(
            controllerFocused = !isDual,
            assignDockSlot = null,
            showOnPrimaryTop = !isDual
        )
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

internal fun InfinityViewModel.openQuickControlsImpl() {
    val state = uiState.value
    if (!state.settings.onboardingComplete) return
    refreshQuickSystemVolumeImpl()
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
    }
    coordinator.openQuickControls()
}

internal fun InfinityViewModel.closeQuickControlsImpl() {
    quickSliderHoldAccelerator.reset()
    if (coordinator.state.value.isQuickControlsOpen && coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    coordinator.closeQuickControls()
}

internal fun InfinityViewModel.toggleQuickControlsImpl(fromController: Boolean = false): Boolean {
    val state = uiState.value
    if (!state.settings.onboardingComplete) return false
    if (fromController) {
        val nowNano = System.nanoTime()
        if (lastControllerQuickControlsToggleNano != 0L &&
            (nowNano - lastControllerQuickControlsToggleNano) in 0L..180_000_000L
        ) {
            return true
        }
        lastControllerQuickControlsToggleNano = nowNano
    }
    val willOpen = !coordinator.state.value.isQuickControlsOpen
    if (willOpen) {
        refreshQuickSystemVolumeImpl()
    }
    val opened = coordinator.toggleQuickControls()
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(if (opened) UiSoundKind.TAB_NEXT else UiSoundKind.BACK)
    }
    return true
}

internal fun InfinityViewModel.visibleQuickControlItems(): List<QuickControlItemId> {
    val state = uiState.value
    val coord = state.coordinator
    return QuickControlItemId.visibleItems(
        isChildModeActive = state.settings.isChildModeActive,
        isDualScreenActive = state.isDualSimulatedOrActive,
        brightnessExpanded = coord.isQuickBrightnessExpanded,
        volumeExpanded = coord.isQuickVolumeExpanded
    )
}

internal class QuickSliderHoldAccelerator(
    private val resetGapMs: Long = 320L
) {
    private var lastItem: QuickControlItemId? = null
    private var lastDirection: Int = 0
    private var lastStepTimeMs: Long = Long.MIN_VALUE
    private var consecutiveRepeats: Int = 0

    fun nextStepPercent(
        item: QuickControlItemId,
        direction: Int,
        nowMs: Long
    ): Int {
        val sign = if (direction >= 0) 1 else -1
        val elapsed = if (lastStepTimeMs == Long.MIN_VALUE) Long.MAX_VALUE else nowMs - lastStepTimeMs
        val isContinuation = item == lastItem &&
            sign == lastDirection &&
            elapsed in 0L..resetGapMs
        consecutiveRepeats = if (isContinuation) consecutiveRepeats + 1 else 0
        lastItem = item
        lastDirection = sign
        lastStepTimeMs = nowMs
        return when {
            consecutiveRepeats <= 1 -> 1
            consecutiveRepeats == 2 -> 2
            consecutiveRepeats == 3 -> 3
            else -> 5
        }
    }

    fun reset() {
        lastItem = null
        lastDirection = 0
        lastStepTimeMs = Long.MIN_VALUE
        consecutiveRepeats = 0
    }
}

private fun quickStepNowMs(): Long =
    runCatching { SystemClock.elapsedRealtime() }.getOrDefault(System.currentTimeMillis())

internal fun InfinityViewModel.setQuickControlsFocusIndexImpl(index: Int) {
    quickSliderHoldAccelerator.reset()
    val items = visibleQuickControlItems()
    coordinator.setQuickControlsFocusIndex(index, items.size)
}

internal fun InfinityViewModel.setQuickBrightnessImpl(fraction: Float) {
    val clamped = fraction.coerceIn(0.0f, 1.0f)
    coordinator.setQuickBrightnessOverride(clamped)
    applyBottomScreenHardwareBrightness(clamped)
}

internal fun InfinityViewModel.setQuickTopBrightnessImpl(fraction: Float) {
    val clamped = fraction.coerceIn(0.0f, 1.0f)
    coordinator.setQuickTopBrightnessOverride(clamped)
}

internal fun InfinityViewModel.setQuickBottomBrightnessImpl(fraction: Float) {
    val clamped = fraction.coerceIn(0.0f, 1.0f)
    coordinator.setQuickBottomBrightnessOverride(clamped)
    applyBottomScreenHardwareBrightness(clamped)
}

private fun InfinityViewModel.applyBottomScreenHardwareBrightness(fraction: Float) {
    val byteVal = (fraction.coerceIn(0.0f, 1.0f) * 255f).roundToInt().coerceIn(1, 255)
    runCatching {
        val resolver = container.appContext.contentResolver
        if (Settings.System.canWrite(container.appContext)) {
            listOf(
                "ayn_bottom_screen_brightness",
                "sub_screen_brightness",
                "secondary_screen_brightness",
                "screen_brightness_sub"
            ).forEach { key ->
                runCatching { Settings.System.putInt(resolver, key, byteVal) }
            }
        }
    }
}

internal fun InfinityViewModel.stepQuickBrightnessImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.BRIGHTNESS, sign, quickStepNowMs())
    val coord = coordinator.state.value
    val fallback = readSystemScreenBrightnessFraction()
    val current = coord.quickBrightnessOverride ?: run {
        val top = coord.quickTopBrightnessOverride ?: fallback
        val bottom = coord.quickBottomBrightnessOverride ?: fallback
        (top + bottom) * 0.5f
    }
    val currentPct = (current * 100f).roundToInt()
    val nextPct = (currentPct + sign * stepPct).coerceIn(0, 100)
    setQuickBrightnessImpl(nextPct / 100f)
}

internal fun InfinityViewModel.stepQuickTopBrightnessImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.BRIGHTNESS_TOP, sign, quickStepNowMs())
    val coord = coordinator.state.value
    val current = coord.quickTopBrightnessOverride ?: coord.quickBrightnessOverride ?: readSystemScreenBrightnessFraction()
    val nextPct = ((current * 100f).roundToInt() + sign * stepPct).coerceIn(0, 100)
    setQuickTopBrightnessImpl(nextPct / 100f)
}

internal fun InfinityViewModel.stepQuickBottomBrightnessImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.BRIGHTNESS_BOTTOM, sign, quickStepNowMs())
    val coord = coordinator.state.value
    val current = coord.quickBottomBrightnessOverride ?: coord.quickBrightnessOverride ?: readSystemScreenBrightnessFraction()
    val nextPct = ((current * 100f).roundToInt() + sign * stepPct).coerceIn(0, 100)
    setQuickBottomBrightnessImpl(nextPct / 100f)
}

private fun InfinityViewModel.readSystemScreenBrightnessFraction(): Float {
    return runCatching {
        val raw = Settings.System.getInt(container.appContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 160)
        (raw / 255f).coerceIn(0.0f, 1.0f)
    }.getOrDefault(0.65f)
}

internal fun InfinityViewModel.refreshQuickSystemVolumeImpl() {
    val pct = runCatching {
        val audio = container.appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching 60
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        ((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }.getOrDefault(60)
    val coord = coordinator.state.value
    // Preserve custom Top/Bottom split if the user already tuned them separately on AYN Thor
    if (coord.quickTopVolumePercent == coord.quickBottomVolumePercent) {
        coordinator.setQuickSystemVolumePercent(pct)
    }
}

private fun InfinityViewModel.applyMasterStreamVolume(percent: Int) {
    runCatching {
        val audio = container.appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIndex = ((percent.coerceIn(0, 100) / 100f) * max).roundToInt().coerceIn(0, max)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
    }
}

/**
 * Writes AYN Thor firmware per-screen volume HAL parameters & Settings.System keys (when available)
 * while simultaneously synchronizing InfinityAudioEngine per-screen gains & STREAM_MUSIC so both
 * Top and Bottom volume sliders respond immediately and audibly.
 */
private fun InfinityViewModel.applyDualScreenVolumeChannels(
    topPercent: Int,
    bottomPercent: Int,
    previewBottomChannel: Boolean = false
) {
    val topClamped = topPercent.coerceIn(0, 100)
    val bottomClamped = bottomPercent.coerceIn(0, 100)
    // Apply master hardware stream volume so speaker headroom matches the louder active screen
    applyMasterStreamVolume(maxOf(topClamped, bottomClamped))
    // Scale Infinity launcher Top vs Bottom audio mix
    InfinityAudioBridge.setPerScreenVolumeMultipliers(topClamped, bottomClamped)
    // Safe AYN Thor AudioManager HAL parameter hints for dual-screen audio routing
    runCatching {
        val audio = container.appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio != null) {
            listOf(
                "primary_volume=$topClamped",
                "main_screen_volume=$topClamped",
                "top_screen_volume=$topClamped",
                "ayn_main_volume=$topClamped",
                "secondary_volume=$bottomClamped",
                "sub_screen_volume=$bottomClamped",
                "bottom_screen_volume=$bottomClamped",
                "dual_screen_sub_volume=$bottomClamped",
                "ayn_sub_volume=$bottomClamped"
            ).forEach { param ->
                runCatching { audio.setParameters(param) }
            }
        }
    }
    // Safe probe for AYN Thor vendor per-screen volume keys without crashing on non-Thor ROMs
    runCatching {
        val resolver = container.appContext.contentResolver
        if (Settings.System.canWrite(container.appContext)) {
            listOf("ayn_top_screen_volume", "thor_top_volume", "main_screen_volume", "display0_volume").forEach { key ->
                runCatching { Settings.System.putInt(resolver, key, topClamped) }
            }
            listOf("ayn_bottom_screen_volume", "thor_bottom_volume", "sub_screen_volume", "display1_volume").forEach { key ->
                runCatching { Settings.System.putInt(resolver, key, bottomClamped) }
            }
        }
    }
    if (previewBottomChannel && bottomClamped > 0) {
        val nowMs = quickStepNowMs()
        if (nowMs - lastQuickVolumePreviewMs >= 110L) {
            lastQuickVolumePreviewMs = nowMs
            InfinityAudioBridge.playUiSound(
                kind = UiSoundKind.MOVE_RIGHT,
                previewVolumeOverride = (bottomClamped / 100f).coerceIn(0.06f, 1.0f),
                fromBottomScreen = true
            )
        }
    }
}

internal fun InfinityViewModel.setQuickSystemVolumePercentImpl(percent: Int) {
    val clamped = percent.coerceIn(0, 100)
    coordinator.setQuickSystemVolumePercent(clamped)
    applyDualScreenVolumeChannels(topPercent = clamped, bottomPercent = clamped)
}

internal fun InfinityViewModel.setQuickTopVolumePercentImpl(percent: Int) {
    val clamped = percent.coerceIn(0, 100)
    coordinator.setQuickTopVolumePercent(clamped)
    val bottom = coordinator.state.value.quickBottomVolumePercent
    applyDualScreenVolumeChannels(topPercent = clamped, bottomPercent = bottom)
}

internal fun InfinityViewModel.setQuickBottomVolumePercentImpl(percent: Int) {
    val clamped = percent.coerceIn(0, 100)
    coordinator.setQuickBottomVolumePercent(clamped)
    val top = coordinator.state.value.quickTopVolumePercent
    applyDualScreenVolumeChannels(topPercent = top, bottomPercent = clamped, previewBottomChannel = true)
}

internal fun InfinityViewModel.stepQuickSystemVolumeImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.VOLUME, sign, quickStepNowMs())
    val cur = coordinator.state.value.quickSystemVolumePercent
    val next = (cur + sign * stepPct).coerceIn(0, 100)
    setQuickSystemVolumePercentImpl(next)
}

internal fun InfinityViewModel.stepQuickTopVolumeImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.VOLUME_TOP, sign, quickStepNowMs())
    val cur = coordinator.state.value.quickTopVolumePercent
    val next = (cur + sign * stepPct).coerceIn(0, 100)
    setQuickTopVolumePercentImpl(next)
}

internal fun InfinityViewModel.stepQuickBottomVolumeImpl(delta: Int) {
    val sign = if (delta >= 0) 1 else -1
    val stepPct = quickSliderHoldAccelerator.nextStepPercent(QuickControlItemId.VOLUME_BOTTOM, sign, quickStepNowMs())
    val cur = coordinator.state.value.quickBottomVolumePercent
    val next = (cur + sign * stepPct).coerceIn(0, 100)
    setQuickBottomVolumePercentImpl(next)
}

internal fun InfinityViewModel.toggleQuickBrightnessExpandedImpl() {
    val state = uiState.value
    if (!state.isDualSimulatedOrActive) return
    val nextCount = QuickControlItemId.visibleItems(
        isChildModeActive = state.settings.isChildModeActive,
        isDualScreenActive = true,
        brightnessExpanded = !state.coordinator.isQuickBrightnessExpanded,
        volumeExpanded = state.coordinator.isQuickVolumeExpanded
    ).size
    coordinator.toggleQuickBrightnessExpanded(maxItemsAfterToggle = nextCount)
}

internal fun InfinityViewModel.toggleQuickVolumeExpandedImpl() {
    val state = uiState.value
    if (!state.isDualSimulatedOrActive) return
    val nextCount = QuickControlItemId.visibleItems(
        isChildModeActive = state.settings.isChildModeActive,
        isDualScreenActive = true,
        brightnessExpanded = state.coordinator.isQuickBrightnessExpanded,
        volumeExpanded = !state.coordinator.isQuickVolumeExpanded
    ).size
    coordinator.toggleQuickVolumeExpanded(maxItemsAfterToggle = nextCount)
}

internal fun InfinityViewModel.toggleQuickMenuMusicImpl() {
    val curVol = uiState.value.settings.musicVolume
    if (curVol > 0.005f) {
        lastRememberedMusicVolume = curVol
        setMusicVolume(0f)
    } else {
        val restore = lastRememberedMusicVolume.takeIf { it > 0.05f } ?: DEFAULT_MUSIC_VOLUME
        setMusicVolume(restore)
    }
}

internal fun InfinityViewModel.toggleQuickNightDimImpl() {
    val next = !coordinator.state.value.quickNightDimEnabled
    coordinator.setQuickNightDimEnabled(next)
}

internal fun InfinityViewModel.cycleQuickShelfViewImpl(delta: Int) {
    val coord = coordinator.state.value
    val onConsoleLevel1 = coord.activeSection == FrontendSection.LOCAL_LIBRARY &&
        coord.openedConsoleId == null
    if (onConsoleLevel1) {
        cycleConsoleBrowseLayoutMode(delta)
    } else {
        cycleGameBrowseLayoutMode(delta)
    }
}

internal fun InfinityViewModel.triggerQuickInstantDimImpl() {
    coordinator.closeQuickControls()
    coordinator.setAmoledBlackoutActive(true)
}

internal fun InfinityViewModel.openSystemWifiSettingsImpl() {
    val state = uiState.value
    coordinator.closeQuickControls()
    val targetDisplayId = activeUiDisplayId(state)
    val (launchCtx, _) = container.resolveLaunchContext(preferredDisplayId = targetDisplayId)
    coordinator.setSecondaryExternalActivityOpen(true)
    val opened = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            if (startExternalActivityOnDisplay(
                    launchCtx,
                    panelIntent,
                    targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
                )
            ) {
                return@run true
            }
        }
        startExternalActivityOnDisplay(
            launchCtx,
            Intent(Settings.ACTION_WIFI_SETTINGS),
            targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
        )
    }
    if (!opened) {
        coordinator.setSecondaryExternalActivityOpen(false)
    }
}

internal fun InfinityViewModel.openSystemBluetoothSettingsImpl() {
    val state = uiState.value
    coordinator.closeQuickControls()
    val targetDisplayId = activeUiDisplayId(state)
    val (launchCtx, _) = container.resolveLaunchContext(preferredDisplayId = targetDisplayId)
    coordinator.setSecondaryExternalActivityOpen(true)
    val opened = startExternalActivityOnDisplay(
        launchCtx,
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
        targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
    )
    if (!opened) {
        coordinator.setSecondaryExternalActivityOpen(false)
    }
}

internal fun InfinityViewModel.activateQuickControlItemImpl(item: QuickControlItemId) {
    val isDual = uiState.value.isDualSimulatedOrActive
    when (item) {
        QuickControlItemId.BRIGHTNESS -> {
            if (isDual) {
                toggleQuickBrightnessExpandedImpl()
            } else {
                val cur = coordinator.state.value.quickBrightnessOverride ?: readSystemScreenBrightnessFraction()
                val next = if (cur >= 0.95f) 0.0f else (cur + 0.20f).coerceAtMost(1f)
                setQuickBrightnessImpl(next)
            }
        }
        QuickControlItemId.BRIGHTNESS_TOP -> {
            val coord = coordinator.state.value
            val cur = coord.quickTopBrightnessOverride ?: coord.quickBrightnessOverride ?: readSystemScreenBrightnessFraction()
            val next = if (cur >= 0.95f) 0.0f else (cur + 0.20f).coerceAtMost(1f)
            setQuickTopBrightnessImpl(next)
        }
        QuickControlItemId.BRIGHTNESS_BOTTOM -> {
            val coord = coordinator.state.value
            val cur = coord.quickBottomBrightnessOverride ?: coord.quickBrightnessOverride ?: readSystemScreenBrightnessFraction()
            val next = if (cur >= 0.95f) 0.0f else (cur + 0.20f).coerceAtMost(1f)
            setQuickBottomBrightnessImpl(next)
        }
        QuickControlItemId.VOLUME -> {
            if (isDual) {
                toggleQuickVolumeExpandedImpl()
            } else {
                val cur = coordinator.state.value.quickSystemVolumePercent
                val next = if (cur >= 95) 0 else (cur + 15).coerceAtMost(100)
                setQuickSystemVolumePercentImpl(next)
            }
        }
        QuickControlItemId.VOLUME_TOP -> {
            val cur = coordinator.state.value.quickTopVolumePercent
            val next = if (cur >= 95) 0 else (cur + 15).coerceAtMost(100)
            setQuickTopVolumePercentImpl(next)
        }
        QuickControlItemId.VOLUME_BOTTOM -> {
            val cur = coordinator.state.value.quickBottomVolumePercent
            val next = if (cur >= 95) 0 else (cur + 15).coerceAtMost(100)
            setQuickBottomVolumePercentImpl(next)
        }
        QuickControlItemId.MENU_MUSIC -> toggleQuickMenuMusicImpl()
        QuickControlItemId.NIGHT_DIM -> toggleQuickNightDimImpl()
        QuickControlItemId.SHELF_VIEW -> cycleQuickShelfViewImpl(1)
        QuickControlItemId.WIFI -> openSystemWifiSettingsImpl()
        QuickControlItemId.BLUETOOTH -> openSystemBluetoothSettingsImpl()
        QuickControlItemId.DIM_SCREENS -> triggerQuickInstantDimImpl()
    }
}

internal fun InfinityViewModel.stepQuickControlItemImpl(item: QuickControlItemId, delta: Int) {
    when (item) {
        QuickControlItemId.BRIGHTNESS -> stepQuickBrightnessImpl(delta)
        QuickControlItemId.BRIGHTNESS_TOP -> stepQuickTopBrightnessImpl(delta)
        QuickControlItemId.BRIGHTNESS_BOTTOM -> stepQuickBottomBrightnessImpl(delta)
        QuickControlItemId.VOLUME -> stepQuickSystemVolumeImpl(delta)
        QuickControlItemId.VOLUME_TOP -> stepQuickTopVolumeImpl(delta)
        QuickControlItemId.VOLUME_BOTTOM -> stepQuickBottomVolumeImpl(delta)
        QuickControlItemId.MENU_MUSIC -> toggleQuickMenuMusicImpl()
        QuickControlItemId.NIGHT_DIM -> toggleQuickNightDimImpl()
        QuickControlItemId.SHELF_VIEW -> cycleQuickShelfViewImpl(delta)
        QuickControlItemId.WIFI,
        QuickControlItemId.BLUETOOTH,
        QuickControlItemId.DIM_SCREENS -> recordBoundaryBump()
    }
}

internal fun InfinityViewModel.showConsoleAlertImpl(
    kind: ConsoleAlertKind,
    title: String,
    detail: String,
    playChime: Boolean
) {
    val nonce = coordinator.showConsoleAlert(kind, title, detail)
    if (playChime) {
        InfinityAudioBridge.playUiSound(UiSoundKind.CONSOLE_ALERT)
    }
    consoleAlertDismissJob?.cancel()
    consoleAlertDismissJob = viewModelScope.launch {
        delay(3600L)
        coordinator.dismissConsoleAlert(expectedNonce = nonce)
    }
}

internal fun InfinityViewModel.onHardwareTelemetryUpdatedImpl(telemetry: DeviceTelemetry) {
    val state = uiState.value
    if (!state.isHydrated || !state.settings.onboardingComplete) return
    val nowMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(System.currentTimeMillis())
    val draft = hardwareAlertEvaluator.evaluate(telemetry, nowMs) ?: return
    showConsoleAlertImpl(
        kind = draft.kind,
        title = draft.title,
        detail = draft.detail,
        playChime = true
    )
}

internal fun InfinityViewModel.triggerColdBootSplashIfNeededImpl() {
    if (hasPlayedColdBootSplash) return
    val state = uiState.value
    if (!state.isHydrated || !state.settings.onboardingComplete) return
    hasPlayedColdBootSplash = true
    coordinator.setColdBootSplashVisible(true)
    InfinityAudioBridge.playUiSound(UiSoundKind.BOOT_WAKE)
    coldBootSplashJob?.cancel()
    coldBootSplashJob = viewModelScope.launch {
        delay(1050L)
        coordinator.setColdBootSplashVisible(false)
    }
}

internal fun InfinityViewModel.dismissColdBootSplashImpl() {
    coldBootSplashJob?.cancel()
    coldBootSplashJob = null
    coordinator.setColdBootSplashVisible(false)
}

