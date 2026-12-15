package com.infinityfe.app.display

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DualScreenCoordinator(
    private val wallClockMs: () -> Long = { System.currentTimeMillis() },
    private val elapsedClockMs: () -> Long = {
        runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
    }
) {
    private val _state = MutableStateFlow(DualScreenUiState())
    val state: StateFlow<DualScreenUiState> = _state.asStateFlow()

    fun setInputMode(mode: InputMode) {
        if (_state.value.inputMode != mode) {
            _state.update { it.copy(inputMode = mode) }
        }
    }

    fun selectSection(section: FrontendSection) {
        _state.update { current ->
            val targetSection = if (current.childModeLocked) FrontendSection.LOCAL_LIBRARY else section
            current.copy(
                activeSection = targetSection,
                isPageDrawerOpen = false,
                isQuickControlsOpen = false,
                pageDrawerFocusIndex = targetSection.ordinal,
                emulatorPickerTarget = null,
                isBottomDockEditMode = false,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                pageSearchBarFocused = false,
                activePageOptionsMenu = null,
                downloadsActionFocusIndex = null
            )
        }
    }

    fun openPageDrawer() {
        _state.update { current ->
            if (current.childModeLocked) {
                current
            } else {
                current.copy(
                    isPageDrawerOpen = true,
                    isQuickControlsOpen = false,
                    pageDrawerFocusIndex = current.activeSection.ordinal.coerceIn(0, 4),
                    activeTextEditId = null,
                    textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                    pageSearchBarFocused = false,
                    activePageOptionsMenu = null
                )
            }
        }
    }

    fun closePageDrawer() {
        _state.update { current ->
            if (!current.isPageDrawerOpen) current
            else current.copy(isPageDrawerOpen = false)
        }
    }

    fun openQuickControls() {
        _state.update { current ->
            current.copy(
                isQuickControlsOpen = true,
                isPageDrawerOpen = false,
                quickControlsFocusIndex = 0,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                pageSearchBarFocused = false,
                activePageOptionsMenu = null
            )
        }
    }

    fun closeQuickControls() {
        _state.update { current ->
            if (!current.isQuickControlsOpen) current
            else current.copy(isQuickControlsOpen = false)
        }
    }

    fun toggleQuickControls(): Boolean {
        val current = _state.value
        return if (current.isQuickControlsOpen) {
            closeQuickControls()
            false
        } else {
            openQuickControls()
            true
        }
    }

    fun setQuickControlsFocusIndex(index: Int, itemCount: Int) {
        val safeMax = (itemCount.coerceAtLeast(1) - 1).coerceAtLeast(0)
        val clamped = index.coerceIn(0, safeMax)
        _state.update { current ->
            if (current.quickControlsFocusIndex == clamped) current
            else current.copy(quickControlsFocusIndex = clamped)
        }
    }

    fun moveQuickControlsFocus(
        delta: Int,
        itemCount: Int
    ): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val safeMax = (itemCount.coerceAtLeast(1) - 1).coerceAtLeast(0)
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val cur = current.quickControlsFocusIndex.coerceIn(0, safeMax)
            val next = (cur + delta).coerceIn(0, safeMax)
            outcome = if (next != cur) {
                com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
            } else {
                com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
            }
            if (next != cur) current.copy(quickControlsFocusIndex = next) else current
        }
        return outcome
    }

    fun setQuickNightDimEnabled(enabled: Boolean) {
        _state.update { current ->
            if (current.quickNightDimEnabled == enabled) current
            else current.copy(quickNightDimEnabled = enabled)
        }
    }

    fun setQuickBrightnessOverride(brightness: Float?) {
        val clamped = brightness?.coerceIn(0.08f, 1.0f)
        _state.update { current ->
            if (current.quickBrightnessOverride == clamped &&
                current.quickTopBrightnessOverride == clamped &&
                current.quickBottomBrightnessOverride == clamped
            ) {
                current
            } else {
                current.copy(
                    quickBrightnessOverride = clamped,
                    quickTopBrightnessOverride = clamped,
                    quickBottomBrightnessOverride = clamped
                )
            }
        }
    }

    fun setQuickTopBrightnessOverride(brightness: Float?) {
        val clamped = brightness?.coerceIn(0.08f, 1.0f)
        _state.update { current ->
            val bottom = current.quickBottomBrightnessOverride ?: current.quickBrightnessOverride ?: clamped ?: 0.65f
            val avg = if (clamped != null) ((clamped + bottom) * 0.5f).coerceIn(0.08f, 1.0f) else current.quickBrightnessOverride
            current.copy(
                quickTopBrightnessOverride = clamped,
                quickBrightnessOverride = avg
            )
        }
    }

    fun setQuickBottomBrightnessOverride(brightness: Float?) {
        val clamped = brightness?.coerceIn(0.08f, 1.0f)
        _state.update { current ->
            val top = current.quickTopBrightnessOverride ?: current.quickBrightnessOverride ?: clamped ?: 0.65f
            val avg = if (clamped != null) ((top + clamped) * 0.5f).coerceIn(0.08f, 1.0f) else current.quickBrightnessOverride
            current.copy(
                quickBottomBrightnessOverride = clamped,
                quickBrightnessOverride = avg
            )
        }
    }

    fun setQuickSystemVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _state.update { current ->
            if (current.quickSystemVolumePercent == clamped &&
                current.quickTopVolumePercent == clamped &&
                current.quickBottomVolumePercent == clamped
            ) {
                current
            } else {
                current.copy(
                    quickSystemVolumePercent = clamped,
                    quickTopVolumePercent = clamped,
                    quickBottomVolumePercent = clamped
                )
            }
        }
    }

    fun setQuickTopVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _state.update { current ->
            val avg = ((clamped + current.quickBottomVolumePercent) / 2).coerceIn(0, 100)
            current.copy(
                quickTopVolumePercent = clamped,
                quickSystemVolumePercent = avg
            )
        }
    }

    fun setQuickBottomVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _state.update { current ->
            val avg = ((current.quickTopVolumePercent + clamped) / 2).coerceIn(0, 100)
            current.copy(
                quickBottomVolumePercent = clamped,
                quickSystemVolumePercent = avg
            )
        }
    }

    fun toggleQuickBrightnessExpanded(maxItemsAfterToggle: Int? = null) {
        _state.update { current ->
            val nextExpanded = !current.isQuickBrightnessExpanded
            val safeFocus = if (maxItemsAfterToggle != null) {
                current.quickControlsFocusIndex.coerceIn(0, (maxItemsAfterToggle - 1).coerceAtLeast(0))
            } else {
                current.quickControlsFocusIndex
            }
            current.copy(
                isQuickBrightnessExpanded = nextExpanded,
                quickControlsFocusIndex = safeFocus
            )
        }
    }

    fun toggleQuickVolumeExpanded(maxItemsAfterToggle: Int? = null) {
        _state.update { current ->
            val nextExpanded = !current.isQuickVolumeExpanded
            val safeFocus = if (maxItemsAfterToggle != null) {
                current.quickControlsFocusIndex.coerceIn(0, (maxItemsAfterToggle - 1).coerceAtLeast(0))
            } else {
                current.quickControlsFocusIndex
            }
            current.copy(
                isQuickVolumeExpanded = nextExpanded,
                quickControlsFocusIndex = safeFocus
            )
        }
    }

    fun recordFocusMoveDirection(direction: FocusTravelDirection) {
        _state.update { current ->
            current.copy(
                lastFocusMoveDirection = direction,
                focusMoveNonce = current.focusMoveNonce + 1
            )
        }
    }

    fun showConsoleAlert(kind: ConsoleAlertKind, title: String, detail: String): Int {
        var nextNonce = 0
        _state.update { current ->
            nextNonce = (current.consoleAlertBanner?.nonce ?: 0) + 1
            current.copy(
                consoleAlertBanner = ConsoleAlertBanner(
                    kind = kind,
                    title = title,
                    detail = detail,
                    nonce = nextNonce
                )
            )
        }
        return nextNonce
    }

    fun dismissConsoleAlert(expectedNonce: Int? = null) {
        _state.update { current ->
            val active = current.consoleAlertBanner ?: return@update current
            if (expectedNonce != null && active.nonce != expectedNonce) {
                current
            } else {
                current.copy(consoleAlertBanner = null)
            }
        }
    }

    fun setColdBootSplashVisible(visible: Boolean) {
        _state.update { current ->
            if (current.isColdBootSplashVisible == visible) current
            else current.copy(isColdBootSplashVisible = visible)
        }
    }

    fun togglePageDrawer(): Boolean {
        val current = _state.value
        if (current.childModeLocked) return false
        return if (current.isPageDrawerOpen) {
            closePageDrawer()
            false
        } else {
            openPageDrawer()
            true
        }
    }

    fun setPageDrawerFocusIndex(index: Int, itemCount: Int = 6, minIndex: Int = 0) {
        val safeMax = (itemCount.coerceAtLeast(1) - 1).coerceAtLeast(minIndex)
        val clamped = index.coerceIn(minIndex, safeMax)
        _state.update { current ->
            if (current.pageDrawerFocusIndex == clamped) current
            else current.copy(pageDrawerFocusIndex = clamped)
        }
    }

    fun movePageDrawerFocus(
        delta: Int,
        itemCount: Int = 6,
        minIndex: Int = 0
    ): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val safeMax = (itemCount.coerceAtLeast(1) - 1).coerceAtLeast(minIndex)
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val cur = current.pageDrawerFocusIndex.coerceIn(minIndex, safeMax)
            val next = (cur + delta).coerceIn(minIndex, safeMax)
            outcome = if (next != cur) {
                com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
            } else {
                com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
            }
            if (next != cur) current.copy(pageDrawerFocusIndex = next) else current
        }
        return outcome
    }

    fun cycleSection(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val sections = FrontendSection.entries
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            if (current.childModeLocked) {
                outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
                current.copy(activeSection = FrontendSection.LOCAL_LIBRARY)
            } else {
                val idx = sections.indexOf(current.activeSection).coerceAtLeast(0)
                val step = com.infinityfe.app.ui.input.stepClampedIndex(
                    currentIndex = idx,
                    itemCount = sections.size,
                    delta = delta
                )
                outcome = step.outcome
                if (!step.didMove) {
                    current
                } else {
                    current.copy(
                        activeSection = sections[step.nextIndex],
                        emulatorPickerTarget = null,
                        isBottomDockEditMode = false,
                        activeTextEditId = null,
                        textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                        pageSearchBarFocused = false,
                        activePageOptionsMenu = null
                    )
                }
            }
        }
        return outcome
    }

    fun setLocalLibraryViewMode(mode: LocalLibraryViewMode) {
        _state.update { current ->
            current.copy(
                activeSection = FrontendSection.LOCAL_LIBRARY,
                localLibraryViewMode = mode,
                openedConsoleId = if (mode == LocalLibraryViewMode.CONSOLES) current.openedConsoleId else null,
                recentFolderSortOverridden = if (mode == LocalLibraryViewMode.RECENT) false else current.recentFolderSortOverridden
            )
        }
    }

    fun setConsoleBrandFilter(filterId: String?) {
        _state.update { it.copy(consoleBrandFilterId = filterId) }
    }

    fun stepConsoleBrandFilterClamped(
        availableFilterIds: List<String>,
        delta: Int
    ): Pair<String?, com.infinityfe.app.ui.input.ClampedStepOutcome> {
        val options: List<String?> = listOf(null) + availableFilterIds.distinct()
        if (options.size <= 1) {
            return null to com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        }
        var chosen: String? = _state.value.consoleBrandFilterId
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val curIdx = options.indexOf(current.consoleBrandFilterId).coerceAtLeast(0)
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = curIdx,
                itemCount = options.size,
                delta = delta
            )
            outcome = step.outcome
            chosen = options[step.nextIndex]
            if (step.didMove) current.copy(consoleBrandFilterId = chosen) else current
        }
        return chosen to outcome
    }

    fun cycleConsoleBrandFilter(availableFilterIds: List<String>, delta: Int): String? =
        stepConsoleBrandFilterClamped(availableFilterIds, delta).first

    fun setRommBrandFilter(filterId: String?) {
        _state.update { it.copy(rommBrandFilterId = filterId) }
    }

    fun stepRommBrandFilterClamped(
        availableFilterIds: List<String>,
        delta: Int
    ): Pair<String?, com.infinityfe.app.ui.input.ClampedStepOutcome> {
        val options: List<String?> = listOf(null) + availableFilterIds.distinct()
        if (options.size <= 1) {
            return null to com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        }
        var chosen: String? = _state.value.rommBrandFilterId
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val curIdx = options.indexOf(current.rommBrandFilterId).coerceAtLeast(0)
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = curIdx,
                itemCount = options.size,
                delta = delta
            )
            outcome = step.outcome
            chosen = options[step.nextIndex]
            if (step.didMove) current.copy(rommBrandFilterId = chosen) else current
        }
        return chosen to outcome
    }

    fun cycleRommBrandFilter(availableFilterIds: List<String>, delta: Int): String? =
        stepRommBrandFilterClamped(availableFilterIds, delta).first

    fun setConsoleBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        _state.update { it.copy(consoleBrowseLayoutMode = mode) }
    }

    fun cycleConsoleBrowseLayoutMode(delta: Int = 1) {
        val modes = GameBrowseLayoutMode.entries
        _state.update { current ->
            val idx = modes.indexOf(current.consoleBrowseLayoutMode).coerceAtLeast(0)
            val next = modes[(idx + delta).mod(modes.size)]
            current.copy(consoleBrowseLayoutMode = next)
        }
    }

    fun setGameBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        _state.update { it.copy(gameBrowseLayoutMode = mode) }
    }

    fun cycleGameBrowseLayoutMode(delta: Int = 1) {
        val modes = GameBrowseLayoutMode.entries
        _state.update { current ->
            val idx = modes.indexOf(current.gameBrowseLayoutMode).coerceAtLeast(0)
            val next = modes[(idx + delta).mod(modes.size)]
            current.copy(gameBrowseLayoutMode = next)
        }
    }

    fun highlightConsole(consoleId: String?, tierId: String? = null) {
        val isFolderTile = consoleId == null ||
            consoleId == ANDROID_APPS_PLATFORM_ID ||
            consoleId == CONSOLES_FOLDER_ID ||
            isSmartLibraryFolderId(consoleId) ||
            ConsoleCategory.fromId(consoleId) != null ||
            parseCustomFolderId(consoleId) != null
        _state.update { current ->
            val updatedTierMemory = if (consoleId != null && !tierId.isNullOrBlank()) {
                current.rememberedConsoleIdByTier + (tierId to consoleId)
            } else {
                current.rememberedConsoleIdByTier
            }
            current.copy(
                highlightedConsoleId = consoleId,
                rememberedConsoleIdByTier = updatedTierMemory,
                selectedPlatformId = if (!isFolderTile) consoleId else current.selectedPlatformId
            )
        }
    }

    fun openConsole(consoleId: String, tierId: String? = null) {
        val isFolderTile = consoleId == ANDROID_APPS_PLATFORM_ID ||
            isSmartLibraryFolderId(consoleId) ||
            parseCustomFolderId(consoleId) != null
        val targetViewMode = when (consoleId) {
            FAVORITES_FOLDER_ID -> LocalLibraryViewMode.FAVORITES
            RECENT_FOLDER_ID -> LocalLibraryViewMode.RECENT
            COLLECTIONS_FOLDER_ID -> LocalLibraryViewMode.COLLECTIONS
            else -> LocalLibraryViewMode.CONSOLES
        }
        _state.update { current ->
            val updatedTierMemory = if (!tierId.isNullOrBlank()) {
                current.rememberedConsoleIdByTier + (tierId to consoleId)
            } else {
                current.rememberedConsoleIdByTier
            }
            current.copy(
                activeSection = FrontendSection.LOCAL_LIBRARY,
                localLibraryViewMode = targetViewMode,
                inConsolesFolder = false,
                openedConsoleCategory = null,
                openedConsoleId = consoleId,
                highlightedConsoleId = consoleId,
                rememberedConsoleIdByTier = updatedTierMemory,
                selectedPlatformId = if (!isFolderTile) consoleId else current.selectedPlatformId,
                recentFolderSortOverridden = if (consoleId == RECENT_FOLDER_ID) false else current.recentFolderSortOverridden
            )
        }
    }

    fun closeOpenedConsole() {
        _state.update { current ->
            when {
                current.openedConsoleId != null -> current.copy(
                    highlightedConsoleId = current.openedConsoleId,
                    openedConsoleId = null,
                    localLibraryViewMode = LocalLibraryViewMode.CONSOLES,
                    recentFolderSortOverridden = false
                )
                current.openedConsoleCategory != null -> current.copy(
                    highlightedConsoleId = current.openedConsoleCategory.id,
                    openedConsoleCategory = null,
                    inConsolesFolder = false
                )
                current.inConsolesFolder -> current.copy(
                    highlightedConsoleId = CONSOLES_FOLDER_ID,
                    inConsolesFolder = false
                )
                else -> current
            }
        }
    }

    fun resetConsoleNavigation() {
        _state.update { current ->
            current.copy(
                inConsolesFolder = false,
                openedConsoleCategory = null,
                openedConsoleId = null,
                highlightedConsoleId = null,
                localLibraryViewMode = LocalLibraryViewMode.CONSOLES,
                recentFolderSortOverridden = false
            )
        }
    }

    fun selectPlatform(platformId: String?) {
        _state.update { current ->
            val updateOpened = current.openedConsoleId != null && platformId != null
            current.copy(
                selectedPlatformId = platformId,
                highlightedConsoleId = platformId ?: current.highlightedConsoleId,
                openedConsoleId = if (updateOpened) platformId else current.openedConsoleId,
                activeSection = if (current.activeSection == FrontendSection.SETTINGS) FrontendSection.LOCAL_LIBRARY else current.activeSection
            )
        }
    }

    fun selectGame(gameId: Long?) {
        _state.update { it.copy(selectedGameId = gameId) }
    }

    fun selectCollection(collectionId: Long?) {
        _state.update { it.copy(selectedCollectionId = collectionId) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun setSortOrder(order: GameSortOrder) {
        _state.update { current ->
            val inRecent = current.openedConsoleId == RECENT_FOLDER_ID ||
                (current.openedConsoleId == null && current.localLibraryViewMode == LocalLibraryViewMode.RECENT)
            current.copy(
                sortOrder = order,
                recentFolderSortOverridden = if (inRecent) true else current.recentFolderSortOverridden
            )
        }
    }

    fun cycleSortOrder() {
        _state.update { current ->
            val inRecent = current.openedConsoleId == RECENT_FOLDER_ID ||
                (current.openedConsoleId == null && current.localLibraryViewMode == LocalLibraryViewMode.RECENT)
            if (inRecent && !current.recentFolderSortOverridden) {
                current.copy(
                    sortOrder = GameSortOrder.TITLE_ASC,
                    recentFolderSortOverridden = true
                )
            } else {
                current.copy(
                    sortOrder = GameSortOrder.nextInL3Cycle(current.sortOrder),
                    recentFolderSortOverridden = if (inRecent) true else current.recentFolderSortOverridden
                )
            }
        }
    }

    fun toggleAndroidAppSortOrder() {
        _state.update { it.copy(androidAppSortDescending = !it.androidAppSortDescending) }
    }

    fun setFilterRegion(region: String?) {
        _state.update { it.copy(filterRegion = region) }
    }

    fun toggleFilterFavorites() {
        _state.update { it.copy(filterOnlyFavorites = !it.filterOnlyFavorites) }
    }

    fun setRommSortOrder(order: GameSortOrder) {
        _state.update { it.copy(rommSortOrder = order) }
    }

    fun cycleRommSortOrder() {
        _state.update { current ->
            current.copy(rommSortOrder = GameSortOrder.nextInL3Cycle(current.rommSortOrder))
        }
    }

    fun setRommFilterRegion(region: String?) {
        _state.update { it.copy(rommFilterRegion = region) }
    }

    fun toggleRommFilterLocal() {
        _state.update { it.copy(rommFilterOnlyLocal = !it.rommFilterOnlyLocal) }
    }

    fun clearRommFilters() {
        _state.update {
            it.copy(
                rommSortOrder = GameSortOrder.TITLE_ASC,
                rommFilterRegion = null,
                rommFilterOnlyLocal = false,
                selectedRommBatchIds = emptySet()
            )
        }
    }

    fun setFilterCompletionStatus(status: com.infinityfe.app.data.prefs.GameCompletionStatus?) {
        _state.update { it.copy(filterCompletionStatus = status) }
    }

    fun cycleFilterCompletionStatus() {
        val cycle: List<com.infinityfe.app.data.prefs.GameCompletionStatus?> =
            listOf(null) + com.infinityfe.app.data.prefs.GameCompletionStatus.entries
        _state.update { current ->
            val idx = cycle.indexOf(current.filterCompletionStatus).coerceAtLeast(0)
            val next = cycle[(idx + 1) % cycle.size]
            current.copy(filterCompletionStatus = next)
        }
    }

    fun toggleRommBatchSelection(romId: Int) {
        _state.update { current ->
            val updated = if (romId in current.selectedRommBatchIds) {
                current.selectedRommBatchIds - romId
            } else {
                current.selectedRommBatchIds + romId
            }
            current.copy(selectedRommBatchIds = updated)
        }
    }

    fun clearRommBatchSelection() {
        _state.update { it.copy(selectedRommBatchIds = emptySet()) }
    }

    fun openDetailModal(gameId: Long) {
        _state.update { current ->
            if (current.childModeLocked) {
                current
            } else {
                current.copy(
                    detailModalGameId = gameId,
                    detailModalFocusIndex = 0,
                    activeTextEditId = null,
                    textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                    activePageOptionsMenu = null
                )
            }
        }
    }

    fun closeDetailModal() {
        _state.update { current ->
            current.copy(
                detailModalGameId = null,
                detailModalFocusIndex = 0,
                emulatorPickerTarget = if (current.emulatorPickerTarget is EmulatorPickerTarget.Game) null else current.emulatorPickerTarget,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce
            )
        }
    }

    fun moveDetailModalFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.detailModalFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(detailModalFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun openLaunchFallback(fallback: LaunchFallbackState) {
        _state.update { current ->
            current.copy(
                launchFallback = fallback,
                launchFallbackFocusIndex = 0,
                kidErrorParentFixAuthorized = false,
                activeTextEditId = null,
                activePageOptionsMenu = null,
                statusMessage = fallback.failureReason
            )
        }
    }

    fun closeLaunchFallback() {
        _state.update {
            it.copy(
                launchFallback = null,
                launchFallbackFocusIndex = 0,
                kidErrorParentFixAuthorized = false
            )
        }
    }

    fun setKidErrorParentFixAuthorized(authorized: Boolean) {
        _state.update { it.copy(kidErrorParentFixAuthorized = authorized) }
    }

    fun moveLaunchFallbackFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.launchFallbackFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(launchFallbackFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setSuspendedSession(session: SuspendedEmulatorSession?) {
        _state.update { current ->
            if (current.suspendedSession == session) current
            else current.copy(suspendedSession = session)
        }
    }

    fun openGameSwitchPrompt(prompt: GameSwitchPromptState) {
        _state.update { current ->
            current.copy(
                gameSwitchPrompt = prompt,
                gameSwitchPromptFocusIndex = 2,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                activePageOptionsMenu = null
            )
        }
    }

    fun closeGameSwitchPrompt() {
        _state.update { current ->
            if (current.gameSwitchPrompt == null) current
            else current.copy(gameSwitchPrompt = null, gameSwitchPromptFocusIndex = 2)
        }
    }

    fun moveGameSwitchPromptFocus(delta: Int, itemCount: Int = 3) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.gameSwitchPromptFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(gameSwitchPromptFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setAndroidAppTab(tab: AndroidAppFilterTab) {
        _state.update { it.copy(androidAppTab = tab) }
    }

    fun cycleAndroidAppTab(delta: Int) {
        val tabs = AndroidAppFilterTab.entries
        _state.update { current ->
            val next = (tabs.indexOf(current.androidAppTab) + delta).mod(tabs.size)
            current.copy(androidAppTab = tabs[next], selectedAndroidAppPackage = null)
        }
    }

    fun setAndroidAppSearchQuery(query: String) {
        _state.update { it.copy(androidAppSearchQuery = query) }
    }

    fun selectAndroidAppPackage(packageName: String?) {
        _state.update { it.copy(selectedAndroidAppPackage = packageName) }
    }

    fun highlightRaGame(gameId: Int?) {
        _state.update { it.copy(highlightedRaGameId = gameId) }
    }

    fun selectRaAchievement(achievementId: Int?) {
        _state.update { it.copy(selectedRaAchievementId = achievementId) }
    }

    fun selectPlannedAchievement(achievementId: Int?) {
        _state.update { it.copy(selectedPlannedAchievementId = achievementId) }
    }

    fun beginTextEdit(fieldId: String) {
        _state.update { it.copy(activeTextEditId = fieldId) }
    }

    fun endTextEdit(fieldId: String? = null) {
        _state.update { current ->
            if (current.activeTextEditId == null || (fieldId != null && current.activeTextEditId != fieldId)) {
                current
            } else {
                current.copy(
                    activeTextEditId = null,
                    textEditCloseNonce = current.textEditCloseNonce + 1
                )
            }
        }
    }

    fun setPageSearchBarFocused(focused: Boolean) {
        _state.update { it.copy(pageSearchBarFocused = focused) }
    }

    fun activatePageSearchBar() {
        _state.update { it.copy(pageSearchBarFocused = true, pageSearchActivateNonce = it.pageSearchActivateNonce + 1) }
    }

    fun setRommLoginItemCount(count: Int) {
        _state.update { current ->
            val safe = count.coerceAtLeast(1)
            val clamped = current.rommLoginFocusIndex.coerceIn(0, safe - 1)
            if (current.rommLoginItemCount == safe && current.rommLoginFocusIndex == clamped) current
            else current.copy(rommLoginItemCount = safe, rommLoginFocusIndex = clamped)
        }
    }

    fun moveRommLoginFocus(delta: Int, itemCount: Int = _state.value.rommLoginItemCount) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.rommLoginFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(rommLoginFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun activateRommLogin() {
        _state.update { it.copy(rommLoginActivateNonce = it.rommLoginActivateNonce + 1) }
    }

    fun stepRommLogin() {
        _state.update { it.copy(rommLoginStepNonce = it.rommLoginStepNonce + 1) }
    }

    fun setRommLoginAuthMode(mode: com.infinityfe.app.data.prefs.RommAuthMode) {
        val nextCount = if (mode == com.infinityfe.app.data.prefs.RommAuthMode.CREDENTIALS) 5 else 4
        _state.update { current ->
            current.copy(
                rommLoginAuthModeOverride = mode,
                rommLoginItemCount = nextCount,
                rommLoginFocusIndex = current.rommLoginFocusIndex.coerceIn(0, nextCount - 1)
            )
        }
    }

    fun stepRommLoginAuthModeClamped(
        fallbackInitial: com.infinityfe.app.data.prefs.RommAuthMode,
        delta: Int
    ): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val modes = com.infinityfe.app.data.prefs.RommAuthMode.entries
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val active = current.rommLoginAuthModeOverride ?: fallbackInitial
            val curIdx = modes.indexOf(active).coerceAtLeast(0)
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = curIdx,
                itemCount = modes.size,
                delta = delta
            )
            outcome = step.outcome
            if (!step.didMove) {
                current
            } else {
                val nextMode = modes[step.nextIndex]
                val nextCount = if (nextMode == com.infinityfe.app.data.prefs.RommAuthMode.CREDENTIALS) 5 else 4
                current.copy(
                    rommLoginAuthModeOverride = nextMode,
                    rommLoginItemCount = nextCount,
                    rommLoginFocusIndex = current.rommLoginFocusIndex.coerceIn(0, nextCount - 1)
                )
            }
        }
        return outcome
    }

    fun moveRaLoginFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.raLoginFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(raLoginFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun activateRaLogin() {
        _state.update { it.copy(raLoginActivateNonce = it.raLoginActivateNonce + 1) }
    }

    fun openPageOptionsMenu(kind: PageOptionsMenuKind) {
        _state.update { current ->
            current.copy(
                activePageOptionsMenu = kind,
                pageOptionsFocusIndex = 0,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce
            )
        }
    }

    fun closePageOptionsMenu() {
        _state.update { it.copy(activePageOptionsMenu = null, pageOptionsFocusIndex = 0) }
    }

    fun movePageOptionsFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.pageOptionsFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(pageOptionsFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setActiveOverlayModal(key: String?) {
        _state.update { current ->
            if (current.activeOverlayModalKey == key) {
                current
            } else {
                current.copy(
                    activeOverlayModalKey = key,
                    activeTextEditId = if (key == null) null else current.activeTextEditId,
                    textEditCloseNonce = if (key == null && current.activeTextEditId != null) {
                        current.textEditCloseNonce + 1
                    } else {
                        current.textEditCloseNonce
                    }
                )
            }
        }
    }

    fun openEmulatorPickerForPlatform(platformId: String) {
        _state.update { current ->
            current.copy(
                emulatorPickerTarget = EmulatorPickerTarget.Platform(platformId),
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce
            )
        }
    }

    fun openEmulatorPickerForGame(gameId: Long) {
        _state.update { current ->
            current.copy(
                emulatorPickerTarget = EmulatorPickerTarget.Game(gameId),
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce
            )
        }
    }

    fun closeEmulatorPicker() {
        _state.update { current ->
            if (current.emulatorPickerTarget == null) current
            else current.copy(
                emulatorPickerTarget = null,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce
            )
        }
    }

    fun dispatchOverlayModalCommand(command: ModalGamepadCommand) {
        _state.update { current ->
            if (current.activeOverlayModalKey == null &&
                current.pinModalRequest == null &&
                !current.childModeLocked
            ) {
                current
            } else {
                current.copy(
                    overlayModalActionNonce = current.overlayModalActionNonce + 1,
                    overlayModalLastAction = command
                )
            }
        }
    }

    fun selectSettingsCategory(category: SettingsCategory?) {
        _state.update { current ->
            if (category == null) {
                current.copy(
                    selectedSettingsCategory = null,
                    selectedSettingsSubcategory = null,
                    settingsDetailFocused = false,
                    settingsDetailItemCount = 0,
                    focusedSettingsItemIndex = 0,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            } else {
                val activeSub = current.selectedSettingsSubcategory
                val updatedSubMem = if (current.settingsDetailFocused && activeSub != null) {
                    current.rememberedDetailIndexBySubcategory + (activeSub to current.focusedSettingsItemIndex)
                } else {
                    current.rememberedDetailIndexBySubcategory
                }
                val primarySub = category.primarySubcategory
                val restoredSubIdx = updatedSubMem[primarySub] ?: 0
                current.copy(
                    selectedSettingsCategory = category,
                    selectedSettingsSubcategory = primarySub,
                    isKidsStatsPageOpen = false,
                    focusedSettingsCategory = category,
                    rememberedDetailIndexBySubcategory = updatedSubMem,
                    settingsDetailFocused = true,
                    focusedSettingsItemIndex = restoredSubIdx,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            }
        }
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        _state.update { current ->
            if (subcategory == null) {
                val activeSub = current.selectedSettingsSubcategory
                if (activeSub != null) {
                    val parent = SettingsCategory.parentOf(activeSub)
                    val updatedSubMem = current.rememberedDetailIndexBySubcategory + (activeSub to current.focusedSettingsItemIndex)
                    if (activeSub != parent.primarySubcategory) {
                        val primarySub = parent.primarySubcategory
                        val restoredIdx = updatedSubMem[primarySub] ?: 0
                        current.copy(
                            selectedSettingsCategory = parent,
                            selectedSettingsSubcategory = primarySub,
                            isKidsStatsPageOpen = false,
                            focusedSettingsCategory = parent,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = true,
                            focusedSettingsItemIndex = restoredIdx,
                            focusedSettingsItemMeta = null,
                            settingsGridPositions = null,
                            activeTextEditId = null
                        )
                    } else {
                        current.copy(
                            selectedSettingsCategory = null,
                            selectedSettingsSubcategory = null,
                            focusedSettingsCategory = parent,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = false,
                            settingsDetailItemCount = 0,
                            focusedSettingsItemIndex = 0,
                            focusedSettingsItemMeta = null,
                            settingsGridPositions = null,
                            activeTextEditId = null
                        )
                    }
                } else {
                    current.copy(
                        selectedSettingsSubcategory = null,
                        settingsGridPositions = null,
                        activeTextEditId = null
                    )
                }
            } else {
                val parent = SettingsCategory.parentOf(subcategory)
                val prevSub = current.selectedSettingsSubcategory
                val updatedSubMem = if (current.settingsDetailFocused && prevSub != null) {
                    current.rememberedDetailIndexBySubcategory + (prevSub to current.focusedSettingsItemIndex)
                } else {
                    current.rememberedDetailIndexBySubcategory
                }
                val restoredIdx = updatedSubMem[subcategory] ?: 0
                current.copy(
                    selectedSettingsCategory = parent,
                    selectedSettingsSubcategory = subcategory,
                    isKidsStatsPageOpen = false,
                    focusedSettingsCategory = parent,
                    rememberedDetailIndexBySubcategory = updatedSubMem,
                    settingsDetailFocused = true,
                    focusedSettingsItemIndex = restoredIdx,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            }
        }
    }

    fun setSettingsCategoryGridColumns(columns: Int) {
        val safeCols = columns.coerceIn(1, 4)
        _state.update { current ->
            if (current.settingsCategoryGridColumns == safeCols) current
            else current.copy(settingsCategoryGridColumns = safeCols)
        }
    }

    fun focusSettingsCategory(category: SettingsCategory) {
        _state.update { current ->
            if (current.focusedSettingsCategory == category &&
                current.selectedSettingsCategory == null &&
                !current.settingsDetailFocused
            ) {
                current
            } else {
                current.copy(
                    focusedSettingsCategory = category,
                    selectedSettingsCategory = null,
                    selectedSettingsSubcategory = null,
                    settingsDetailFocused = false,
                    settingsDetailItemCount = 0,
                    focusedSettingsItemIndex = 0,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            }
        }
    }

    fun moveFocusedSettingsCategory(delta: Int) {
        val categories = SettingsCategory.entries
        _state.update { current ->
            val idx = categories.indexOf(current.focusedSettingsCategory).coerceAtLeast(0)
            val next = categories[(idx + delta).mod(categories.size)]
            current.copy(
                focusedSettingsCategory = next,
                selectedSettingsCategory = null,
                selectedSettingsSubcategory = null,
                settingsDetailFocused = false,
                settingsDetailItemCount = 0,
                focusedSettingsItemIndex = 0,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                activeTextEditId = null
            )
        }
    }

    fun moveFocusedSettingsCategoryRail(delta: Int) {
        val categories = SettingsCategory.entries
        if (categories.isEmpty()) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val idx = categories.indexOf(current.focusedSettingsCategory).coerceAtLeast(0)
            val nextIdx = (idx + delta).coerceIn(0, categories.lastIndex)
            val next = categories[nextIdx]
            if (next == current.focusedSettingsCategory &&
                current.selectedSettingsCategory == null &&
                !current.settingsDetailFocused
            ) {
                hitBoundary = true
                current
            } else {
                current.copy(
                    focusedSettingsCategory = next,
                    selectedSettingsCategory = null,
                    selectedSettingsSubcategory = null,
                    settingsDetailFocused = false,
                    settingsDetailItemCount = 0,
                    focusedSettingsItemIndex = 0,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun openSettingsSearch() {
        _state.update { current ->
            current.copy(
                isSettingsSearchOpen = true,
                settingsSearchQuery = "",
                settingsSearchFocusIndex = 0,
                activeOverlayModalKey = "settings_search_modal",
                activeTextEditId = null
            )
        }
    }

    fun closeSettingsSearch() {
        _state.update { current ->
            current.copy(
                isSettingsSearchOpen = false,
                settingsSearchQuery = "",
                settingsSearchFocusIndex = 0,
                activeOverlayModalKey = if (current.activeOverlayModalKey == "settings_search_modal") {
                    null
                } else {
                    current.activeOverlayModalKey
                },
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) {
                    current.textEditCloseNonce + 1
                } else {
                    current.textEditCloseNonce
                }
            )
        }
    }

    fun setSettingsSearchQuery(query: String) {
        _state.update { current ->
            current.copy(
                settingsSearchQuery = query,
                settingsSearchFocusIndex = 0
            )
        }
    }

    fun setSettingsSearchFocusIndex(index: Int, totalCount: Int) {
        _state.update { current ->
            val clamped = if (totalCount <= 0) 0 else index.coerceIn(0, totalCount - 1)
            if (current.settingsSearchFocusIndex == clamped) current
            else current.copy(settingsSearchFocusIndex = clamped)
        }
    }

    fun moveSettingsSearchFocus(delta: Int, totalCount: Int) {
        if (totalCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.settingsSearchFocusIndex.coerceIn(0, totalCount - 1)
            val next = (cur + delta).coerceIn(0, totalCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(settingsSearchFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun jumpToSettingsSearchSubcategory(subcategory: SettingsSubcategory) {
        closeSettingsSearch()
        selectSettingsSubcategory(subcategory)
    }

    fun cycleSettingsCategoryWhileInDetail(delta: Int) {
        val categories = SettingsCategory.entries
        _state.update { current ->
            val currentCat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val activeSub = current.selectedSettingsSubcategory
            val updatedSubMem = if (current.settingsDetailFocused && activeSub != null) {
                current.rememberedDetailIndexBySubcategory + (activeSub to current.focusedSettingsItemIndex)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            val idx = categories.indexOf(currentCat).coerceAtLeast(0)
            val next = categories[(idx + delta).mod(categories.size)]
            val primarySub = next.primarySubcategory
            val restoredSubIdx = updatedSubMem[primarySub] ?: 0
            current.copy(
                selectedSettingsCategory = next,
                focusedSettingsCategory = next,
                selectedSettingsSubcategory = primarySub,
                isKidsStatsPageOpen = false,
                rememberedDetailIndexBySubcategory = updatedSubMem,
                settingsDetailFocused = true,
                focusedSettingsItemIndex = restoredSubIdx,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                activeTextEditId = null
            )
        }
    }

    fun enterSettingsDetailFocus() {
        _state.update { current ->
            val category = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val targetSub = current.selectedSettingsSubcategory ?: category.primarySubcategory
            val parent = SettingsCategory.parentOf(targetSub)
            val restoredIdx = current.rememberedDetailIndexBySubcategory[targetSub] ?: 0
            current.copy(
                selectedSettingsCategory = parent,
                selectedSettingsSubcategory = targetSub,
                focusedSettingsCategory = parent,
                settingsDetailFocused = true,
                focusedSettingsItemIndex = restoredIdx,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                activeTextEditId = null
            )
        }
    }

    fun setFocusedEmulatorPickerItem(title: String?, subtitle: String?) {
        _state.update { it.copy(focusedEmulatorPickerTitle = title, focusedEmulatorPickerSubtitle = subtitle) }
    }

    fun exitSettingsDetailFocus() {
        _state.update { current ->
            val category = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val activeSub = current.selectedSettingsSubcategory
            val updatedSubMem = if (activeSub != null && current.settingsDetailFocused) {
                current.rememberedDetailIndexBySubcategory + (activeSub to current.focusedSettingsItemIndex)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            current.copy(
                selectedSettingsCategory = null,
                selectedSettingsSubcategory = null,
                isKidsStatsPageOpen = false,
                focusedSettingsCategory = category,
                rememberedDetailIndexBySubcategory = updatedSubMem,
                settingsDetailFocused = false,
                settingsDetailItemCount = 0,
                focusedSettingsItemIndex = 0,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                emulatorPickerTarget = null,
                activeTextEditId = null
            )
        }
    }

    fun setSettingsDetailItemCount(count: Int) {
        _state.update { current ->
            val safeCount = count.coerceAtLeast(0)
            val clampedIdx = if (safeCount == 0) 0 else current.focusedSettingsItemIndex.coerceIn(0, safeCount - 1)
            val sub = current.selectedSettingsSubcategory
            val cat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedSubMem = if (current.settingsDetailFocused && sub != null && safeCount > 0) {
                current.rememberedDetailIndexBySubcategory + (sub to clampedIdx)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            val updatedCatMem = if (current.settingsDetailFocused && sub == null && safeCount > 0) {
                current.rememberedDetailIndexByCategory + (cat to clampedIdx)
            } else {
                current.rememberedDetailIndexByCategory
            }
            if (current.settingsDetailItemCount == safeCount &&
                current.focusedSettingsItemIndex == clampedIdx &&
                current.rememberedDetailIndexBySubcategory == updatedSubMem &&
                current.rememberedDetailIndexByCategory == updatedCatMem
            ) {
                current
            } else {
                current.copy(
                    settingsDetailItemCount = safeCount,
                    focusedSettingsItemIndex = clampedIdx,
                    rememberedDetailIndexByCategory = updatedCatMem,
                    rememberedDetailIndexBySubcategory = updatedSubMem
                )
            }
        }
    }

    fun moveSettingsDetailFocus(delta: Int) {
        var hitBoundary = false
        _state.update { current ->
            val count = current.settingsDetailItemCount
            if (count <= 0) {
                hitBoundary = true
                return@update current
            }
            val cur = current.focusedSettingsItemIndex.coerceIn(0, count - 1)
            val next = (cur + delta).coerceIn(0, count - 1)
            if (next == cur) {
                hitBoundary = true
                return@update current
            }
            val sub = current.selectedSettingsSubcategory
            val cat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedSubMem = if (sub != null) {
                current.rememberedDetailIndexBySubcategory + (sub to next)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            val updatedCatMem = if (sub == null) {
                current.rememberedDetailIndexByCategory + (cat to next)
            } else {
                current.rememberedDetailIndexByCategory
            }
            current.copy(
                focusedSettingsItemIndex = next,
                rememberedDetailIndexByCategory = updatedCatMem,
                rememberedDetailIndexBySubcategory = updatedSubMem
            )
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun focusSettingsDetailItem(index: Int) {
        _state.update { current ->
            val count = current.settingsDetailItemCount
            if (count <= 0) return@update current
            val clamped = index.coerceIn(0, count - 1)
            if (current.focusedSettingsItemIndex == clamped) return@update current
            val sub = current.selectedSettingsSubcategory
            val cat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedSubMem = if (sub != null) {
                current.rememberedDetailIndexBySubcategory + (sub to clamped)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            val updatedCatMem = if (sub == null) {
                current.rememberedDetailIndexByCategory + (cat to clamped)
            } else {
                current.rememberedDetailIndexByCategory
            }
            current.copy(
                focusedSettingsItemIndex = clamped,
                rememberedDetailIndexByCategory = updatedCatMem,
                rememberedDetailIndexBySubcategory = updatedSubMem
            )
        }
    }

    fun setSettingsGridPositions(
        positions: Map<Int, Pair<Int, Int>>?,
        allowCrossRowColumnJump: Boolean = false
    ) {
        _state.update {
            it.copy(
                settingsGridPositions = positions,
                settingsGridAllowCrossRowColumnJump = positions != null && allowCrossRowColumnJump
            )
        }
    }

    fun setAdjustingSettingsControl(adjusting: Boolean) {
        _state.update { current ->
            if (current.isAdjustingSettingsControl == adjusting) current
            else current.copy(isAdjustingSettingsControl = adjusting)
        }
    }

    fun moveSettingsGridFocus(deltaRow: Int, deltaCol: Int, columns: Int = 3) {
        var hitBoundary = false
        _state.update { current ->
            val count = current.settingsDetailItemCount
            if (count <= 0) {
                hitBoundary = true
                return@update current
            }
            val positions = current.settingsGridPositions
            val currentIdx = current.focusedSettingsItemIndex.coerceIn(0, count - 1)
            val nextIdx: Int
            if (positions != null && positions.isNotEmpty()) {
                val currentPos = positions[currentIdx] ?: Pair(currentIdx / columns, currentIdx % columns)
                val (curRow, curCol) = currentPos
                if (deltaCol != 0) {
                    val targetCol = curCol + deltaCol
                    val sameRowMatch = positions.entries
                        .filter { it.value.first == curRow && it.value.second == targetCol }
                        .minByOrNull { it.key }
                    val match = sameRowMatch ?: if (current.settingsGridAllowCrossRowColumnJump) {
                        positions.entries
                            .filter { it.value.second == targetCol }
                            .minWithOrNull(
                                compareBy<Map.Entry<Int, Pair<Int, Int>>> {
                                    kotlin.math.abs(it.value.first - curRow)
                                }.thenBy { it.key }
                            )
                    } else {
                        null
                    }
                    nextIdx = match?.key ?: currentIdx
                } else if (deltaRow != 0) {
                    val rowsPool = if (current.settingsGridAllowCrossRowColumnJump && curRow > 0 && deltaRow > 0) {
                        positions.values.filter { it.second == curCol }.map { it.first }.distinct().sorted()
                    } else {
                        positions.values.map { it.first }.distinct().sorted()
                    }
                    val curRowIndex = rowsPool.indexOf(curRow)
                    val targetRow = when {
                        deltaRow > 0 && curRowIndex >= 0 && curRowIndex < rowsPool.size - 1 ->
                            rowsPool[curRowIndex + 1]
                        deltaRow < 0 && curRowIndex > 0 ->
                            rowsPool[curRowIndex - 1]
                        else -> null
                    }
                    if (targetRow != null) {
                        val candidateEntries = positions.entries.filter { it.value.first == targetRow }
                        val best = candidateEntries.minByOrNull { kotlin.math.abs(it.value.second - curCol) }
                        nextIdx = best?.key ?: currentIdx
                    } else {
                        nextIdx = currentIdx
                    }
                } else {
                    nextIdx = currentIdx
                }
            } else {
                val curRow = currentIdx / columns
                val curCol = currentIdx % columns
                if (deltaCol != 0) {
                    val targetCol = curCol + deltaCol
                    if (targetCol in 0 until columns) {
                        val candidate = curRow * columns + targetCol
                        nextIdx = if (candidate in 0 until count) candidate else currentIdx
                    } else {
                        nextIdx = currentIdx
                    }
                } else if (deltaRow != 0) {
                    val targetRow = curRow + deltaRow
                    val candidate = targetRow * columns + curCol
                    nextIdx = if (candidate in 0 until count) {
                        candidate
                    } else if (targetRow >= 0 && targetRow * columns < count) {
                        (count - 1)
                    } else {
                        currentIdx
                    }
                } else {
                    nextIdx = currentIdx
                }
            }

            if (nextIdx == current.focusedSettingsItemIndex) {
                hitBoundary = true
                return@update current
            }

            val sub = current.selectedSettingsSubcategory
            val cat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedSubMem = if (sub != null) {
                current.rememberedDetailIndexBySubcategory + (sub to nextIdx)
            } else {
                current.rememberedDetailIndexBySubcategory
            }
            val updatedCatMem = if (sub == null) {
                current.rememberedDetailIndexByCategory + (cat to nextIdx)
            } else {
                current.rememberedDetailIndexByCategory
            }
            current.copy(
                focusedSettingsItemIndex = nextIdx,
                isAdjustingSettingsControl = false,
                rememberedDetailIndexByCategory = updatedCatMem,
                rememberedDetailIndexBySubcategory = updatedSubMem
            )
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun activateFocusedSettingsItem() {
        _state.update { current ->
            if (!current.settingsDetailFocused || current.settingsDetailItemCount <= 0) return@update current
            current.copy(settingsActivateNonce = current.settingsActivateNonce + 1)
        }
    }

    fun stepFocusedSettingsItem(delta: Int) {
        _state.update { current ->
            if (!current.settingsDetailFocused || current.settingsDetailItemCount <= 0) return@update current
            current.copy(
                settingsStepNonce = current.settingsStepNonce + 1,
                settingsStepDelta = delta
            )
        }
    }

    fun secondaryFocusedSettingsItem() {
        _state.update { current ->
            if (!current.settingsDetailFocused || current.settingsDetailItemCount <= 0) return@update current
            current.copy(settingsSecondaryNonce = current.settingsSecondaryNonce + 1)
        }
    }

    fun optionsFocusedSettingsItem() {
        _state.update { current ->
            if (!current.settingsDetailFocused || current.settingsDetailItemCount <= 0) return@update current
            current.copy(settingsOptionsNonce = current.settingsOptionsNonce + 1)
        }
    }

    fun jumpSettingsDetail(delta: Int) {
        _state.update { current ->
            if (!current.settingsDetailFocused) return@update current
            current.copy(
                settingsJumpNonce = current.settingsJumpNonce + 1,
                settingsJumpDelta = delta
            )
        }
    }

    fun setFocusedSettingsItemMeta(meta: FocusedSettingsItemMeta?) {
        _state.update { current ->
            if (current.focusedSettingsItemMeta == meta) current
            else current.copy(focusedSettingsItemMeta = meta)
        }
    }

    fun navigateSettingsBack(): Boolean {
        val current = _state.value
        if (current.activeTextEditId != null) {
            endTextEdit()
            return true
        }
        return when {
            current.isKidsStatsPageOpen -> {
                closeKidsStatsPage()
                true
            }
            current.selectedSettingsSubcategory != null -> {
                val savedSub = current.selectedSettingsSubcategory
                val parent = SettingsCategory.parentOf(savedSub)
                if (savedSub != parent.primarySubcategory) {
                    _state.update {
                        val updatedSubMem = it.rememberedDetailIndexBySubcategory + (savedSub to it.focusedSettingsItemIndex)
                        val primarySub = parent.primarySubcategory
                        val restoredIdx = updatedSubMem[primarySub] ?: 0
                        it.copy(
                            selectedSettingsCategory = parent,
                            focusedSettingsCategory = parent,
                            selectedSettingsSubcategory = primarySub,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = true,
                            focusedSettingsItemIndex = restoredIdx,
                            focusedSettingsItemMeta = null,
                            settingsGridPositions = null,
                            activeTextEditId = null
                        )
                    }
                } else {
                    exitSettingsDetailFocus()
                }
                true
            }
            current.settingsDetailFocused || current.selectedSettingsCategory != null -> {
                exitSettingsDetailFocus()
                true
            }
            else -> false
        }
    }

    fun setDownloadTab(tab: DownloadsFilterTab) {
        _state.update {
            it.copy(
                selectedDownloadTab = tab,
                downloadsActionFocusIndex = null
            )
        }
    }

    fun selectDownloadItem(downloadId: Long?) {
        _state.update {
            it.copy(
                selectedDownloadId = downloadId,
                selectedScrapeGameId = if (downloadId != null) null else it.selectedScrapeGameId
            )
        }
    }

    fun selectScrapeItem(gameId: Long?) {
        _state.update {
            it.copy(
                selectedScrapeGameId = gameId,
                selectedDownloadId = if (gameId != null) null else it.selectedDownloadId
            )
        }
    }

    fun setDownloadsActionFocusIndex(index: Int?) {
        _state.update { it.copy(downloadsActionFocusIndex = index) }
    }

    fun openCompletedDownloadDeletePrompt(downloadId: Long) {
        _state.update {
            it.copy(
                pendingCompletedDownloadDeleteId = downloadId,
                pendingCompletedDownloadDeleteFocusIndex = 0
            )
        }
    }

    fun closeCompletedDownloadDeletePrompt() {
        _state.update {
            it.copy(
                pendingCompletedDownloadDeleteId = null,
                pendingCompletedDownloadDeleteFocusIndex = 0
            )
        }
    }

    fun moveCompletedDownloadDeleteFocus(delta: Int, itemCount: Int = 3) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.pendingCompletedDownloadDeleteFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(pendingCompletedDownloadDeleteFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setScreenModeTransitionTarget(mode: com.infinityfe.app.data.prefs.ScreenMode?) {
        _state.update { current ->
            if (current.screenModeTransitionTarget == mode) current
            else current.copy(screenModeTransitionTarget = mode)
        }
    }

    fun setRaGridColumns(columns: Int) {
        val safe = columns.coerceIn(1, 6)
        _state.update { current ->
            if (current.raGridColumns == safe) current else current.copy(raGridColumns = safe)
        }
    }

    fun setWizardTransitionPhase(phase: WizardTransitionPhase) {
        _state.update { current ->
            if (current.setupWizard.transitionPhase == phase) current
            else {
                val outroStart = if (phase == WizardTransitionPhase.OUTRO) {
                    runCatching { android.os.SystemClock.elapsedRealtime() }.getOrDefault(0L)
                } else {
                    0L
                }
                current.copy(
                    setupWizard = current.setupWizard.copy(
                        transitionPhase = phase,
                        outroStartElapsedMs = outroStart
                    )
                )
            }
        }
    }

    fun startGameSession(
        gameId: Long,
        title: String,
        platformId: String,
        platformName: String,
        coverArtPath: String?,
        heroArtPath: String?,
        notes: String,
        emulatorName: String,
        emulatorUsesDualScreen: Boolean,
        companionEnabled: Boolean,
        autoYieldDualScreenEmulators: Boolean,
        childProfileIndex: Int = -1,
        androidPackageName: String? = null,
        nowMs: Long = Long.MIN_VALUE,
        nowElapsedMs: Long = Long.MIN_VALUE
    ) {
        val (wall, elapsed) = resolveTimestamps(nowMs, nowElapsedMs)
        val shouldYield = !companionEnabled || (emulatorUsesDualScreen && autoYieldDualScreenEmulators)
        _state.update {
            it.copy(
                activeSession = ActiveGameSession(
                    gameId = gameId,
                    title = title,
                    platformId = platformId,
                    platformName = platformName,
                    coverArtPath = coverArtPath,
                    heroArtPath = heroArtPath,
                    notes = notes,
                    startedAtMs = wall,
                    emulatorName = emulatorName,
                    emulatorUsesDualScreen = emulatorUsesDualScreen,
                    startedElapsedMs = elapsed,
                    accumulatedActiveSeconds = 0L,
                    isPaused = false,
                    lastResumedWallMs = wall,
                    lastResumedElapsedMs = elapsed,
                    childProfileIndex = childProfileIndex,
                    androidPackageName = androidPackageName
                ),
                launchFallback = null,
                launchFallbackFocusIndex = 0,
                gameSwitchPrompt = null,
                gameSwitchPromptFocusIndex = 2,
                secondarySuppressedForSession = shouldYield,
                lastExternalLaunchElapsedMs = elapsed,
                externalLaunchGraceUntilElapsedMs = elapsed + DEFAULT_EXTERNAL_LAUNCH_GRACE_MS,
                userDismissedSecondary = if (!shouldYield) false else it.userDismissedSecondary
            )
        }
    }

    fun markExternalLaunchHandoff(graceDurationMs: Long = DEFAULT_EXTERNAL_LAUNCH_GRACE_MS) {
        val (_, elapsed) = resolveTimestamps(Long.MIN_VALUE, Long.MIN_VALUE)
        val safeGrace = graceDurationMs.coerceAtLeast(0L)
        _state.update {
            it.copy(
                lastExternalLaunchElapsedMs = elapsed,
                externalLaunchGraceUntilElapsedMs = elapsed + safeGrace
            )
        }
    }

    fun clearExternalLaunchGrace() {
        _state.update {
            if (it.externalLaunchGraceUntilElapsedMs == 0L) it
            else it.copy(externalLaunchGraceUntilElapsedMs = 0L)
        }
    }

    private fun resolveTimestamps(nowMs: Long, nowElapsedMs: Long): Pair<Long, Long> {
        val resolvedWall = if (nowMs == Long.MIN_VALUE) wallClockMs() else nowMs
        val resolvedElapsed = when {
            nowElapsedMs != Long.MIN_VALUE -> nowElapsedMs
            nowMs != Long.MIN_VALUE -> nowMs
            else -> {
                val raw = elapsedClockMs()
                if (raw > 0L) raw else resolvedWall
            }
        }
        return resolvedWall to resolvedElapsed
    }

    fun toggleActiveSessionPaused(
        nowMs: Long = Long.MIN_VALUE,
        nowElapsedMs: Long = Long.MIN_VALUE
    ): ActiveGameSession? {
        val (wall, elapsed) = resolveTimestamps(nowMs, nowElapsedMs)
        var updated: ActiveGameSession? = null
        _state.update { current ->
            val session = current.activeSession ?: return@update current
            val next = if (session.isPaused) {
                session.copy(
                    isPaused = false,
                    lastResumedWallMs = wall,
                    lastResumedElapsedMs = elapsed
                )
            } else {
                val activeSoFar = session.currentActiveSeconds(nowElapsedMs = elapsed, nowWallMs = wall)
                session.copy(
                    isPaused = true,
                    accumulatedActiveSeconds = activeSoFar,
                    lastResumedWallMs = wall,
                    lastResumedElapsedMs = elapsed
                )
            }
            updated = next
            current.copy(
                activeSession = next,
                statusMessage = if (next.isPaused) "Session paused (${next.title})" else "Session resumed (${next.title})"
            )
        }
        return updated
    }

    fun recordActiveSessionHeartbeat(
        nowMs: Long = Long.MIN_VALUE,
        nowElapsedMs: Long = Long.MIN_VALUE
    ): ActiveGameSession? {
        val (wall, elapsed) = resolveTimestamps(nowMs, nowElapsedMs)
        var updated: ActiveGameSession? = null
        _state.update { current ->
            val session = current.activeSession ?: return@update current
            val next = if (session.isPaused) {
                session.copy(
                    lastResumedWallMs = wall,
                    lastResumedElapsedMs = elapsed
                )
            } else {
                val activeSoFar = session.currentActiveSeconds(nowElapsedMs = elapsed, nowWallMs = wall)
                session.copy(
                    accumulatedActiveSeconds = activeSoFar,
                    lastResumedWallMs = wall,
                    lastResumedElapsedMs = elapsed
                )
            }
            updated = next
            current.copy(activeSession = next)
        }
        return updated
    }

    fun endGameSession(
        nowMs: Long = Long.MIN_VALUE,
        nowElapsedMs: Long = Long.MIN_VALUE
    ): CompletedSession? {
        val session = _state.value.activeSession ?: return null
        val (wall, elapsed) = resolveTimestamps(nowMs, nowElapsedMs)
        val elapsedSeconds = session.currentActiveSeconds(nowElapsedMs = elapsed, nowWallMs = wall)
        _state.update {
            it.copy(
                activeSession = null,
                secondarySuppressedForSession = false,
                lastExternalLaunchElapsedMs = 0L,
                externalLaunchGraceUntilElapsedMs = 0L
            )
        }
        return CompletedSession(
            gameId = session.gameId,
            title = session.title,
            elapsedSeconds = elapsedSeconds,
            platformId = session.platformId,
            platformName = session.platformName,
            startedAtMs = session.startedAtMs,
            childProfileIndex = session.childProfileIndex,
            androidPackageName = session.androidPackageName
        )
    }

    fun updateActiveSessionNotes(notes: String) {
        _state.update { current ->
            val session = current.activeSession ?: return@update current
            current.copy(activeSession = session.copy(notes = notes))
        }
    }

    fun setSecondaryAlive(alive: Boolean) {
        _state.update { it.copy(secondaryActivityAlive = alive) }
    }

    fun setSecondaryResumed(resumed: Boolean) {
        _state.update { it.copy(secondaryActivityResumed = resumed) }
    }

    fun markUserDismissedSecondary(dismissed: Boolean) {
        _state.update { it.copy(userDismissedSecondary = dismissed) }
    }

    fun setSecondaryExternalActivityOpen(open: Boolean) {
        _state.update { it.copy(secondaryExternalActivityOpen = open) }
    }

    fun setSecondaryHiddenForBackground(hidden: Boolean) {
        _state.update { it.copy(secondaryHiddenForBackground = hidden) }
    }

    fun setBottomDockEditMode(enabled: Boolean) {
        _state.update { current ->
            if (current.isBottomDockEditMode == enabled) current
            else current.copy(isBottomDockEditMode = enabled)
        }
    }

    fun setAppDrawerControllerFocused(focused: Boolean) {
        _state.update { current ->
            if (current.appDrawerControllerFocused == focused) current
            else current.copy(appDrawerControllerFocused = focused)
        }
    }

    fun openAppDrawer(
        controllerFocused: Boolean,
        assignDockSlot: Int? = null,
        showOnPrimaryTop: Boolean = false
    ) {
        _state.update { current ->
            val needsReopen = current.userDismissedSecondary && !showOnPrimaryTop
            current.copy(
                isPageDrawerOpen = false,
                isQuickControlsOpen = false,
                isAppDrawerOpen = true,
                appDrawerControllerFocused = controllerFocused,
                appDrawerOnPrimaryTop = showOnPrimaryTop,
                appDrawerAssigningDockSlot = assignDockSlot,
                isBottomDockEditMode = false,
                appDrawerActionMenuPackage = null,
                appDrawerActionMenuSlotIndex = null,
                appDrawerActionMenuFocusIndex = 0,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                pageSearchBarFocused = false,
                activePageOptionsMenu = null,
                userDismissedSecondary = if (showOnPrimaryTop) current.userDismissedSecondary else false,
                reopenSecondaryNonce = if (needsReopen) current.reopenSecondaryNonce + 1 else current.reopenSecondaryNonce
            )
        }
    }

    fun closeAppDrawer() {
        _state.update {
            it.copy(
                isAppDrawerOpen = false,
                appDrawerControllerFocused = false,
                appDrawerOnPrimaryTop = false,
                appDrawerSearchQuery = "",
                appDrawerActionMenuPackage = null,
                appDrawerActionMenuSlotIndex = null,
                appDrawerActionMenuFocusIndex = 0,
                appDrawerAssigningDockSlot = null,
                activeTextEditId = null,
                textEditCloseNonce = if (it.activeTextEditId != null) it.textEditCloseNonce + 1 else it.textEditCloseNonce,
                pageSearchBarFocused = false
            )
        }
    }

    fun toggleAppDrawerFromController() {
        val current = _state.value
        if (current.isAppDrawerOpen && current.appDrawerControllerFocused) {
            closeAppDrawer()
        } else {
            openAppDrawer(controllerFocused = true)
        }
    }

    fun setAppDrawerSearchQuery(query: String) {
        _state.update { it.copy(appDrawerSearchQuery = query) }
    }

    fun selectAppDrawerPackage(packageName: String?) {
        _state.update { it.copy(selectedAppDrawerPackage = packageName) }
    }

    fun openAppDrawerActionMenu(packageName: String, slotIndex: Int? = null) {
        _state.update {
            it.copy(
                selectedAppDrawerPackage = packageName,
                appDrawerActionMenuPackage = packageName,
                appDrawerActionMenuSlotIndex = slotIndex,
                appDrawerActionMenuFocusIndex = 0
            )
        }
    }

    fun closeAppDrawerActionMenu() {
        _state.update {
            it.copy(
                appDrawerActionMenuPackage = null,
                appDrawerActionMenuSlotIndex = null,
                appDrawerActionMenuFocusIndex = 0
            )
        }
    }

    fun moveAppDrawerActionMenuFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) {
            com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
            return
        }
        var hitBoundary = false
        _state.update { current ->
            val cur = current.appDrawerActionMenuFocusIndex.coerceIn(0, itemCount - 1)
            val next = (cur + delta).coerceIn(0, itemCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(appDrawerActionMenuFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    /**
     * Handles a Home button intent while preserving the user's current page and navigation position:
     * clears transient text-input locks and secondary-hide/dismissal blockers and requests secondary
     * display restoration.
     */
    fun handleHomeIntentReset() {
        _state.update {
            it.copy(
                activeTextEditId = null,
                textEditCloseNonce = if (it.activeTextEditId != null) it.textEditCloseNonce + 1 else it.textEditCloseNonce,
                pageSearchBarFocused = false,
                detailModalGameId = null,
                activePageOptionsMenu = null,
                launchFallback = null,
                gameSwitchPrompt = null,
                gameSwitchPromptFocusIndex = 2,
                emulatorPickerTarget = null,
                activeOverlayModalKey = null,
                isSettingsSearchOpen = false,
                settingsSearchQuery = "",
                settingsSearchFocusIndex = 0,
                isPageDrawerOpen = false,
                isQuickControlsOpen = false,
                isAppDrawerOpen = false,
                appDrawerControllerFocused = false,
                appDrawerOnPrimaryTop = false,
                appDrawerSearchQuery = "",
                appDrawerActionMenuPackage = null,
                appDrawerActionMenuSlotIndex = null,
                appDrawerActionMenuFocusIndex = 0,
                appDrawerAssigningDockSlot = null,
                isBottomDockEditMode = false,
                favoriteHoldOverlay = null,
                quickCollectionPickerGameId = null,
                rommOptionsRomId = null,
                isHiddenGamesModalOpen = false,
                secondarySuppressedForSession = false,
                userDismissedSecondary = false,
                secondaryHiddenForBackground = false,
                secondaryExternalActivityOpen = false,
                externalLaunchGraceUntilElapsedMs = 0L,
                reopenSecondaryNonce = it.reopenSecondaryNonce + 1,
                setupWizard = it.setupWizard.copy(
                    editingPlatformId = null,
                    editingOnlineService = null
                )
            )
        }
    }

    /**
     * Restores Display 1 (Companion screen) on a Home button press while keeping Display 0
     * (Top screen) completely untouched—preserving the active page, console, game selection,
     * and any open Top-screen modals/overlays.
     */
    fun onHomeRestoreCompanionOnly() {
        _state.update {
            val closeBottomDrawer = it.isAppDrawerOpen && !it.appDrawerOnPrimaryTop
            it.copy(
                activeTextEditId = if (closeBottomDrawer && it.activeTextEditId == "app_drawer_search") {
                    null
                } else {
                    it.activeTextEditId
                },
                textEditCloseNonce = if (closeBottomDrawer && it.activeTextEditId == "app_drawer_search") {
                    it.textEditCloseNonce + 1
                } else {
                    it.textEditCloseNonce
                },
                isAppDrawerOpen = if (closeBottomDrawer) false else it.isAppDrawerOpen,
                appDrawerActionMenuPackage = if (!it.appDrawerOnPrimaryTop) null else it.appDrawerActionMenuPackage,
                appDrawerActionMenuSlotIndex = if (!it.appDrawerOnPrimaryTop) null else it.appDrawerActionMenuSlotIndex,
                appDrawerAssigningDockSlot = if (closeBottomDrawer) null else it.appDrawerAssigningDockSlot,
                isBottomDockEditMode = false,
                secondarySuppressedForSession = false,
                userDismissedSecondary = false,
                secondaryHiddenForBackground = false,
                secondaryExternalActivityOpen = false,
                externalLaunchGraceUntilElapsedMs = 0L,
                reopenSecondaryNonce = it.reopenSecondaryNonce + 1
            )
        }
    }

    fun requestReopenSecondary() {
        _state.update {
            it.copy(
                secondarySuppressedForSession = false,
                userDismissedSecondary = false,
                secondaryHiddenForBackground = false,
                secondaryExternalActivityOpen = false,
                externalLaunchGraceUntilElapsedMs = 0L,
                reopenSecondaryNonce = it.reopenSecondaryNonce + 1
            )
        }
    }

    fun setDynamicAccentColor(argb: Long) {
        _state.update { it.copy(dynamicAccentColorArgb = argb) }
    }

    fun setAccentColors(
        unifiedArgb: Long,
        secondaryArgb: Long = unifiedArgb,
        backdropGlowArgb: Long = unifiedArgb
    ) {
        _state.update { current ->
            if (current.unifiedAccentColorArgb == unifiedArgb &&
                current.secondaryAccentColorArgb == secondaryArgb &&
                current.dynamicAccentColorArgb == backdropGlowArgb
            ) {
                current
            } else {
                current.copy(
                    unifiedAccentColorArgb = unifiedArgb,
                    secondaryAccentColorArgb = secondaryArgb,
                    dynamicAccentColorArgb = backdropGlowArgb
                )
            }
        }
    }

    fun setFavoriteHoldOverlay(overlay: FavoriteHoldOverlayState?) {
        if (_state.value.favoriteHoldOverlay != overlay) {
            _state.update { it.copy(favoriteHoldOverlay = overlay) }
        }
    }

    fun setPortraitTestMode(active: Boolean) {
        if (_state.value.isPortraitTestMode != active) {
            _state.update { it.copy(isPortraitTestMode = active) }
        }
    }

    fun postStatus(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun setWizardStep(step: Int) {
        val clamped = step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
        _state.update { current ->
            val prevWiz = current.setupWizard
            val returnToFinal = when {
                clamped >= SetupWizardUiState.TOTAL_STEPS -> false
                prevWiz.currentStep == SetupWizardUiState.TOTAL_STEPS && clamped < SetupWizardUiState.TOTAL_STEPS -> true
                else -> prevWiz.returnToFinalStepAfterBack
            }
            current.copy(
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                setupWizard = prevWiz.copy(
                    currentStep = clamped,
                    focusedIndex = 0,
                    itemCount = 1,
                    gridPositions = null,
                    allowCrossRowColumnJump = false,
                    isAdjustingSlider = false,
                    editingPlatformId = null,
                    editingOnlineService = null,
                    returnToFinalStepAfterBack = returnToFinal
                )
            )
        }
    }

    fun isWizardStepUnlocked(step: Int, hasAllFilesAccess: Boolean): Boolean {
        val clamped = step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
        return clamped <= 3 || hasAllFilesAccess
    }

    fun jumpToWizardStep(step: Int, hasAllFilesAccess: Boolean): Boolean {
        val clamped = step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
        if (!isWizardStepUnlocked(clamped, hasAllFilesAccess)) {
            postStatus("Allow Full Folder Access on Step 3 first")
            return false
        }
        setWizardStep(clamped)
        return true
    }

    fun setWizardLayout(
        itemCount: Int,
        gridPositions: Map<Int, Pair<Int, Int>>?,
        allowCrossRowColumnJump: Boolean = false
    ) {
        val safeCount = itemCount.coerceAtLeast(1)
        _state.update { current ->
            val clampedIdx = current.setupWizard.focusedIndex.coerceIn(0, safeCount - 1)
            if (current.setupWizard.itemCount == safeCount &&
                current.setupWizard.focusedIndex == clampedIdx &&
                current.setupWizard.gridPositions == gridPositions &&
                current.setupWizard.allowCrossRowColumnJump == allowCrossRowColumnJump
            ) {
                current
            } else {
                current.copy(
                    setupWizard = current.setupWizard.copy(
                        itemCount = safeCount,
                        focusedIndex = clampedIdx,
                        gridPositions = gridPositions,
                        allowCrossRowColumnJump = allowCrossRowColumnJump,
                        isAdjustingSlider = if (clampedIdx != current.setupWizard.focusedIndex) {
                            false
                        } else {
                            current.setupWizard.isAdjustingSlider
                        }
                    )
                )
            }
        }
    }

    fun setWizardFocusedIndex(index: Int) {
        _state.update { current ->
            val safeCount = current.setupWizard.itemCount.coerceAtLeast(1)
            val clamped = index.coerceIn(0, safeCount - 1)
            if (current.setupWizard.focusedIndex == clamped) current
            else current.copy(
                setupWizard = current.setupWizard.copy(
                    focusedIndex = clamped,
                    isAdjustingSlider = false
                )
            )
        }
    }

    fun setWizardAdjustingSlider(adjusting: Boolean) {
        _state.update { current ->
            if (current.setupWizard.isAdjustingSlider == adjusting) current
            else current.copy(setupWizard = current.setupWizard.copy(isAdjustingSlider = adjusting))
        }
    }

    fun moveWizardGridFocus(deltaRow: Int, deltaCol: Int) {
        var hitBoundary = false
        _state.update { current ->
            val wiz = current.setupWizard
            val count = wiz.itemCount.coerceAtLeast(1)
            val currentIdx = wiz.focusedIndex.coerceIn(0, count - 1)
            val positions = wiz.gridPositions
            val nextIdx = if (positions != null && positions.isNotEmpty()) {
                val curPos = positions[currentIdx] ?: Pair(currentIdx, 0)
                val (curRow, curCol) = curPos
                if (deltaCol != 0) {
                    val sameRow = positions.entries
                        .filter { it.value.first == curRow }
                        .sortedBy { it.value.second }
                    val posInRow = sameRow.indexOfFirst { it.key == currentIdx }
                    val sameRowMatch = if (posInRow >= 0) {
                        val targetPos = posInRow + deltaCol
                        if (targetPos in sameRow.indices) sameRow[targetPos].key else null
                    } else {
                        null
                    }
                    if (sameRowMatch != null) {
                        sameRowMatch
                    } else if (wiz.allowCrossRowColumnJump) {
                        val candidateCols = positions.values
                            .map { it.second }
                            .distinct()
                            .filter { if (deltaCol > 0) it > curCol else it < curCol }
                        val nearestCol = if (deltaCol > 0) candidateCols.minOrNull() else candidateCols.maxOrNull()
                        val crossMatch = nearestCol?.let { targetCol ->
                            positions.entries
                                .filter { it.value.second == targetCol && kotlin.math.abs(it.value.first - curRow) <= 1 }
                                .minWithOrNull(
                                    compareBy<Map.Entry<Int, Pair<Int, Int>>> {
                                        kotlin.math.abs(it.value.first - curRow)
                                    }.thenBy { it.value.first }
                                )
                        }
                        crossMatch?.key ?: currentIdx
                    } else {
                        currentIdx
                    }
                } else if (deltaRow != 0) {
                    val targetRow = if (wiz.allowCrossRowColumnJump) {
                        val sameColRows = positions.entries
                            .filter { it.value.second == curCol }
                            .map { it.value.first }
                            .distinct()
                            .sorted()
                        val sameColTargetRow = if (deltaRow > 0) {
                            sameColRows.firstOrNull { it > curRow }
                        } else {
                            sameColRows.lastOrNull { it < curRow }
                        }
                        sameColTargetRow ?: run {
                            val existingRows = positions.values.map { it.first }.distinct().sorted()
                            val curRowIndex = existingRows.indexOf(curRow)
                            when {
                                deltaRow > 0 && curRowIndex >= 0 && curRowIndex < existingRows.size - 1 ->
                                    existingRows[curRowIndex + 1]
                                deltaRow < 0 && curRowIndex > 0 ->
                                    existingRows[curRowIndex - 1]
                                else -> null
                            }
                        }
                    } else {
                        // Standard stacked rows (e.g. Game Folders): never skip an intermediate row
                        // just because it has fewer columns than the row above/below it.
                        val existingRows = positions.values.map { it.first }.distinct().sorted()
                        val curRowIndex = existingRows.indexOf(curRow)
                        when {
                            deltaRow > 0 && curRowIndex >= 0 && curRowIndex < existingRows.size - 1 ->
                                existingRows[curRowIndex + 1]
                            deltaRow < 0 && curRowIndex > 0 ->
                                existingRows[curRowIndex - 1]
                            else -> null
                        }
                    }
                    if (targetRow != null) {
                        positions.entries
                            .filter { it.value.first == targetRow }
                            .minWithOrNull(
                                compareBy<Map.Entry<Int, Pair<Int, Int>>> {
                                    kotlin.math.abs(it.value.second - curCol)
                                }.thenBy { it.key }
                            )
                            ?.key ?: currentIdx
                    } else {
                        currentIdx
                    }
                } else {
                    currentIdx
                }
            } else {
                val step = when {
                    deltaRow > 0 || deltaCol > 0 -> 1
                    deltaRow < 0 || deltaCol < 0 -> -1
                    else -> 0
                }
                (currentIdx + step).coerceIn(0, count - 1)
            }
            if (nextIdx == currentIdx) {
                hitBoundary = true
                if (wiz.isAdjustingSlider) {
                    current.copy(setupWizard = wiz.copy(isAdjustingSlider = false))
                } else {
                    current
                }
            } else {
                current.copy(
                    setupWizard = wiz.copy(
                        focusedIndex = nextIdx,
                        isAdjustingSlider = false
                    )
                )
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun activateWizardFocusedItem() {
        _state.update { current ->
            current.copy(
                setupWizard = current.setupWizard.copy(
                    activateNonce = current.setupWizard.activateNonce + 1
                )
            )
        }
    }

    fun stepWizardFocusedItem(delta: Int) {
        _state.update { current ->
            current.copy(
                setupWizard = current.setupWizard.copy(
                    stepNonce = current.setupWizard.stepNonce + 1,
                    stepDelta = delta
                )
            )
        }
    }

    fun setWizardCreateConsoleSubfolders(enabled: Boolean) {
        _state.update {
            val wiz = it.setupWizard
            it.copy(
                setupWizard = wiz.copy(
                    createConsoleSubfolders = enabled,
                    editedSteps = wiz.editedSteps + 4
                )
            )
        }
    }

    fun setWizardEsdeFolderTarget(target: EsdeFolderTarget) {
        _state.update {
            val wiz = it.setupWizard
            it.copy(
                setupWizard = wiz.copy(
                    esdeFolderTarget = target,
                    editedSteps = wiz.editedSteps + 4
                )
            )
        }
    }

    fun markWizardStepEdited(step: Int) {
        val clamped = step.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
        _state.update { current ->
            if (clamped in current.setupWizard.editedSteps) {
                current
            } else {
                current.copy(
                    setupWizard = current.setupWizard.copy(
                        editedSteps = current.setupWizard.editedSteps + clamped
                    )
                )
            }
        }
    }

    fun syncWizardStep3PermSnapshot(mask: Int) {
        _state.update { current ->
            val wiz = current.setupWizard
            if (wiz.currentStep != 3) {
                current
            } else if (wiz.step3BaselinePermMask == null) {
                current.copy(setupWizard = wiz.copy(step3BaselinePermMask = mask))
            } else if ((mask and wiz.step3BaselinePermMask.inv()) != 0 && 3 !in wiz.editedSteps) {
                current.copy(setupWizard = wiz.copy(editedSteps = wiz.editedSteps + 3))
            } else {
                current
            }
        }
    }

    fun setWizardScanAndScrapeOnLaunch(enabled: Boolean) {
        _state.update { it.copy(setupWizard = it.setupWizard.copy(scanAndScrapeOnLaunch = enabled)) }
    }

    fun setWizardSaveConfigBackupOnLaunch(enabled: Boolean) {
        _state.update { it.copy(setupWizard = it.setupWizard.copy(saveConfigBackupOnLaunch = enabled)) }
    }

    fun openWizardPlatformEditor(platformId: String?) {
        _state.update { current ->
            current.copy(
                activeTextEditId = null,
                setupWizard = current.setupWizard.copy(
                    editingPlatformId = platformId,
                    editingOnlineService = null,
                    focusedIndex = 0,
                    gridPositions = null,
                    isAdjustingSlider = false
                )
            )
        }
    }

    fun openWizardOnlineEditor(service: String?) {
        _state.update { current ->
            current.copy(
                activeTextEditId = null,
                setupWizard = current.setupWizard.copy(
                    editingOnlineService = service,
                    editingPlatformId = null,
                    focusedIndex = 0,
                    gridPositions = null,
                    isAdjustingSlider = false
                )
            )
        }
    }

    fun setWizardBackupSavedMessage(message: String?) {
        _state.update { it.copy(setupWizard = it.setupWizard.copy(lastBackupSavedMessage = message)) }
    }

    fun resetWizardState() {
        _state.update { current ->
            current.copy(
                activeSection = FrontendSection.LOCAL_LIBRARY,
                emulatorPickerTarget = null,
                activeOverlayModalKey = null,
                activePageOptionsMenu = null,
                isPageDrawerOpen = false,
                isQuickControlsOpen = false,
                isAppDrawerOpen = false,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                setupWizard = SetupWizardUiState()
            )
        }
    }

    fun setChildModeLocked(locked: Boolean) {
        _state.update { current ->
            if (current.childModeLocked == locked && (!locked || (current.activeSection == FrontendSection.LOCAL_LIBRARY && !current.isPageDrawerOpen))) {
                current
            } else {
                current.copy(
                    childModeLocked = locked,
                    activeSection = if (locked) FrontendSection.LOCAL_LIBRARY else current.activeSection,
                    isPageDrawerOpen = if (locked) false else current.isPageDrawerOpen,
                    isQuickControlsOpen = if (locked) false else current.isQuickControlsOpen,
                    kidShelfTab = if (locked) KidShelfTab.ALL_GAMES else current.kidShelfTab,
                    kidSelectedAppIndex = if (locked) 0 else current.kidSelectedAppIndex,
                    detailModalGameId = if (locked) null else current.detailModalGameId,
                    emulatorPickerTarget = if (locked) null else current.emulatorPickerTarget,
                    isBottomDockEditMode = if (locked) false else current.isBottomDockEditMode,
                    activePageOptionsMenu = if (locked) null else current.activePageOptionsMenu
                )
            }
        }
    }

    fun setKidShelfTab(tab: KidShelfTab) {
        _state.update { current ->
            if (current.kidShelfTab == tab) current
            else current.copy(kidShelfTab = tab, kidSelectedAppIndex = 0)
        }
    }

    fun stepKidShelfTabClamped(
        availableTabs: List<KidShelfTab>,
        delta: Int
    ): Pair<KidShelfTab, com.infinityfe.app.ui.input.ClampedStepOutcome> {
        val tabs = availableTabs.ifEmpty { listOf(KidShelfTab.ALL_GAMES) }
        var chosen = _state.value.kidShelfTab
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val curIdx = tabs.indexOf(current.kidShelfTab).coerceAtLeast(0)
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = curIdx,
                itemCount = tabs.size,
                delta = delta
            )
            outcome = step.outcome
            chosen = tabs[step.nextIndex]
            if (step.didMove) {
                current.copy(kidShelfTab = chosen, kidSelectedAppIndex = 0)
            } else {
                current
            }
        }
        return chosen to outcome
    }

    fun setKidBrowseMode(mode: KidBrowseMode) {
        _state.update { current ->
            if (current.kidBrowseMode == mode) current else current.copy(kidBrowseMode = mode)
        }
    }

    fun toggleKidBrowseMode() {
        _state.update { current ->
            val next = if (current.kidBrowseMode == KidBrowseMode.BIG_GRID_3X2) {
                KidBrowseMode.GIANT_CAROUSEL
            } else {
                KidBrowseMode.BIG_GRID_3X2
            }
            current.copy(kidBrowseMode = next)
        }
    }

    fun setKidSelectedAppIndex(index: Int, totalCount: Int) {
        val clamped = if (totalCount <= 0) 0 else index.coerceIn(0, totalCount - 1)
        _state.update { current ->
            if (current.kidSelectedAppIndex == clamped) current
            else current.copy(kidSelectedAppIndex = clamped)
        }
    }

    fun triggerKidMysterySpin() {
        _state.update { current ->
            current.copy(kidMysterySpinNonce = current.kidMysterySpinNonce + 1)
        }
    }

    fun setSelectedChildSettingsTabIndex(index: Int) {
        val clamped = index.coerceIn(0, com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES - 1)
        _state.update { current ->
            if (current.selectedChildSettingsTabIndex == clamped) current
            else current.copy(selectedChildSettingsTabIndex = clamped)
        }
    }

    fun stepSelectedChildSettingsTabClamped(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = current.selectedChildSettingsTabIndex,
                itemCount = com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES,
                delta = delta
            )
            outcome = step.outcome
            if (step.didMove) {
                current.copy(selectedChildSettingsTabIndex = step.nextIndex)
            } else {
                current
            }
        }
        return outcome
    }

    fun openKidsStatsPage(initialTab: Int = 0) {
        val clamped = initialTab.coerceIn(0, com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES)
        _state.update { current ->
            current.copy(
                isKidsStatsPageOpen = true,
                selectedKidsStatsTab = clamped,
                focusedSettingsItemIndex = 0,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                activeTextEditId = null
            )
        }
    }

    fun closeKidsStatsPage() {
        _state.update { current ->
            if (!current.isKidsStatsPageOpen) current
            else current.copy(
                isKidsStatsPageOpen = false,
                focusedSettingsItemIndex = 0,
                focusedSettingsItemMeta = null,
                settingsGridPositions = null,
                activeTextEditId = null
            )
        }
    }

    fun selectKidsStatsTab(tabIndex: Int) {
        val clamped = tabIndex.coerceIn(0, com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES)
        _state.update { current ->
            if (current.selectedKidsStatsTab == clamped) current
            else current.copy(
                selectedKidsStatsTab = clamped,
                focusedSettingsItemIndex = 0,
                settingsGridPositions = null
            )
        }
    }

    fun stepKidsStatsTabClamped(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        var outcome = com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
        _state.update { current ->
            val step = com.infinityfe.app.ui.input.stepClampedIndex(
                currentIndex = current.selectedKidsStatsTab,
                itemCount = com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES + 1,
                delta = delta
            )
            outcome = step.outcome
            if (step.didMove) {
                current.copy(
                    selectedKidsStatsTab = step.nextIndex,
                    focusedSettingsItemIndex = 0,
                    settingsGridPositions = null
                )
            } else {
                current
            }
        }
        return outcome
    }

    fun setChildAllowlistInitialProfileIndex(profileIndex: Int) {
        val clamped = profileIndex.coerceIn(0, com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES - 1)
        _state.update { current ->
            current.copy(childAllowlistInitialProfileIndex = clamped)
        }
    }

    fun triggerChildPortalTransition(
        enteringChildMode: Boolean,
        profileName: String,
        iconKey: String,
        accentHex: String,
        kidWorldKey: String
    ): Int {
        var nextNonce = 0
        _state.update { current ->
            nextNonce = (current.childPortalTransition?.nonce ?: 0) + 1
            current.copy(
                childPortalTransition = ChildPortalTransitionState(
                    enteringChildMode = enteringChildMode,
                    profileName = profileName,
                    iconKey = iconKey,
                    accentHex = accentHex,
                    kidWorldKey = kidWorldKey,
                    nonce = nextNonce
                )
            )
        }
        return nextNonce
    }

    fun clearChildPortalTransition(expectedNonce: Int? = null) {
        _state.update { current ->
            val active = current.childPortalTransition ?: return@update current
            if (expectedNonce != null && active.nonce != expectedNonce) {
                current
            } else {
                current.copy(childPortalTransition = null)
            }
        }
    }

    fun setCompanionOverviewShowStats(showStats: Boolean) {
        _state.update { it.copy(companionOverviewShowStats = showStats) }
    }

    fun setInGameCompanionTabIndex(index: Int) {
        _state.update { it.copy(inGameCompanionTabIndex = index.coerceIn(0, 2)) }
    }

    fun setLaunchIgnitionOverlay(overlay: LaunchIgnitionOverlayState?) {
        _state.update { it.copy(launchIgnitionOverlay = overlay) }
    }

    fun setPreLaunchPrompt(prompt: PreLaunchPromptState?) {
        _state.update {
            it.copy(
                preLaunchPrompt = prompt,
                preLaunchPromptFocusIndex = 0
            )
        }
    }

    fun setPreLaunchPromptFocusIndex(index: Int, itemCount: Int) {
        val safeCount = itemCount.coerceAtLeast(1)
        _state.update {
            it.copy(preLaunchPromptFocusIndex = index.coerceIn(0, safeCount - 1))
        }
    }

    fun movePreLaunchPromptFocus(delta: Int, itemCount: Int) {
        val safeCount = itemCount.coerceAtLeast(1)
        var hitBoundary = false
        _state.update { current ->
            val cur = current.preLaunchPromptFocusIndex.coerceIn(0, safeCount - 1)
            val next = (cur + delta).coerceIn(0, safeCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(preLaunchPromptFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setStandaloneZipExtractProgress(percent: Int?) {
        val clamped = percent?.coerceIn(0, 100)
        if (_state.value.standaloneZipExtractProgressPercent != clamped) {
            _state.update { it.copy(standaloneZipExtractProgressPercent = clamped) }
        }
    }

    fun setQuickCollectionPickerGameId(gameId: Long?) {
        _state.update { current ->
            current.copy(
                quickCollectionPickerGameId = gameId,
                activeOverlayModalKey = when {
                    gameId != null -> "quick_collection_picker"
                    current.activeOverlayModalKey == "quick_collection_picker" -> null
                    else -> current.activeOverlayModalKey
                },
                activePageOptionsMenu = if (gameId != null) null else current.activePageOptionsMenu
            )
        }
    }

    fun setRommOptionsRomId(romId: Int?) {
        _state.update { current ->
            current.copy(
                rommOptionsRomId = romId,
                rommOptionsFocusIndex = 0,
                activeOverlayModalKey = when {
                    romId != null -> "romm_game_options"
                    current.activeOverlayModalKey == "romm_game_options" -> null
                    else -> current.activeOverlayModalKey
                }
            )
        }
    }

    fun moveRommOptionsFocus(delta: Int, itemCount: Int) {
        val safeCount = itemCount.coerceAtLeast(1)
        var hitBoundary = false
        _state.update { current ->
            val cur = current.rommOptionsFocusIndex.coerceIn(0, safeCount - 1)
            val next = (cur + delta).coerceIn(0, safeCount - 1)
            if (next == cur) {
                hitBoundary = true
                current
            } else {
                current.copy(rommOptionsFocusIndex = next)
            }
        }
        if (hitBoundary) com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun setHiddenGamesModalOpen(open: Boolean) {
        _state.update { current ->
            current.copy(
                isHiddenGamesModalOpen = open,
                activeOverlayModalKey = when {
                    open -> "hidden_games_modal"
                    current.activeOverlayModalKey == "hidden_games_modal" -> null
                    else -> current.activeOverlayModalKey
                }
            )
        }
    }

    fun setDownloadCompletionToastMessage(message: String?) {
        if (_state.value.downloadCompletionToastMessage != message) {
            _state.update { it.copy(downloadCompletionToastMessage = message) }
        }
    }

    fun setPinModalRequest(request: ParentalPinModalRequest?) {
        _state.update { it.copy(pinModalRequest = request) }
    }

    fun setAmoledBlackoutActive(active: Boolean) {
        if (_state.value.isAmoledBlackoutActive != active) {
            _state.update { it.copy(isAmoledBlackoutActive = active) }
        }
    }

    companion object {
        const val DEFAULT_EXTERNAL_LAUNCH_GRACE_MS = 2500L
    }
}
