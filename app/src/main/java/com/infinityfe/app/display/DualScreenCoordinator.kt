package com.infinityfe.app.display

import android.os.SystemClock
import android.view.Display
import com.infinityfe.app.emulator.LaunchFailureKind
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.session.PlaytimePolicy

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class FrontendSection(val label: String, val shortLabel: String) {
    LOCAL_LIBRARY("Local Library", "Library"),
    ROMM_SERVER("RomM Server", "RomM"),
    RETRO_ACHIEVEMENTS("RetroAchievements", "Achievements"),
    DOWNLOADS("Downloads", "Downloads"),
    SETTINGS("Settings", "Settings")
}

enum class GameSortOrder(val label: String) {
    TITLE_ASC("Title A–Z"),
    TITLE_DESC("Title Z–A"),
    RECENTLY_PLAYED("Recently Played"),
    MOST_PLAYED("Most Played"),
    RELEASE_DATE("Release Date");

    companion object {
        val L3_CYCLE: List<GameSortOrder> = listOf(
            TITLE_ASC,
            TITLE_DESC,
            RECENTLY_PLAYED,
            RELEASE_DATE
        )

        fun nextInL3Cycle(current: GameSortOrder): GameSortOrder {
            val idx = L3_CYCLE.indexOf(current)
            return if (idx < 0) TITLE_ASC else L3_CYCLE[(idx + 1) % L3_CYCLE.size]
        }
    }
}

enum class GameBrowseLayoutMode(val label: String) {
    COVERFLOW_3D("3D Stage"),
    POSTER_GRID("Grid"),
    COMPACT_LIST("List")
}

data class LaunchFallbackState(
    val gameId: Long,
    val gameTitle: String,
    val platformId: String,
    val platformName: String,
    val failureKind: LaunchFailureKind,
    val failureReason: String,
    val missingPackage: String? = null,
    val missingEmulatorName: String? = null,
    val fallbackCandidates: List<ResolvedEmulator> = emptyList(),
    val romVerification: RomVerificationReport? = null
)

data class SuspendedEmulatorSession(
    val gameId: Long,
    val gameTitle: String,
    val platformId: String,
    val platformName: String,
    val profileId: String,
    val emulatorName: String,
    val packageName: String,
    val isRetroArch: Boolean,
    val corePath: String? = null,
    val emulatorUsesDualScreen: Boolean = false,
    val launchedAtWallMs: Long = 0L,
    val launchedAtElapsedMs: Long = 0L
)

data class GameSwitchPromptState(
    val suspendedSession: SuspendedEmulatorSession,
    val nextGameId: Long,
    val nextGameTitle: String,
    val nextPlatformId: String,
    val nextPlatformName: String,
    val nextEmulatorName: String,
    val explicitProfileOverrideId: String? = null
)

data class ActiveGameSession(
    val gameId: Long,
    val title: String,
    val platformId: String,
    val platformName: String,
    val coverArtPath: String?,
    val heroArtPath: String?,
    val notes: String,
    val startedAtMs: Long,
    val emulatorName: String,
    val emulatorUsesDualScreen: Boolean,
    val startedElapsedMs: Long = startedAtMs,
    val accumulatedActiveSeconds: Long = 0L,
    val isPaused: Boolean = false,
    val lastResumedWallMs: Long = startedAtMs,
    val lastResumedElapsedMs: Long = startedAtMs
) {
    fun currentActiveSeconds(
        nowElapsedMs: Long,
        nowWallMs: Long = nowElapsedMs
    ): Long {
        return PlaytimePolicy.computeTotalSeconds(
            accumulatedSeconds = accumulatedActiveSeconds,
            isPaused = isPaused,
            lastElapsedMs = lastResumedElapsedMs,
            nowElapsedMs = nowElapsedMs,
            lastWallMs = lastResumedWallMs,
            nowWallMs = nowWallMs
        ).totalSeconds
    }
}

data class CompletedSession(
    val gameId: Long,
    val title: String,
    val elapsedSeconds: Long
)

enum class InputMode {
    CONTROLLER,
    TOUCH
}

enum class SettingsControlKind {
    ACTION,
    TOGGLE,
    STEPPER,
    TEXT_FIELD,
    INFO
}

data class FocusedSettingsItemMeta(
    val key: String,
    val title: String,
    val description: String = "",
    val currentValue: String = "",
    val kind: SettingsControlKind = SettingsControlKind.ACTION,
    val confirmLabel: String? = null,
    val secondaryLabel: String? = null,
    val optionsLabel: String? = null,
    val hint: String? = null,
    val fieldId: String? = null,
    val accentHex: String? = null,
    val deadzoneFraction: Float? = null,
    val opensSubpage: Boolean = false
)

enum class PageOptionsMenuKind {
    LOCAL_LIBRARY,
    ROMM,
    RETRO_ACHIEVEMENTS,
    DOWNLOADS,
    ANDROID_FOLDER
}

enum class ModalGamepadCommand {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    BACK,
    SECONDARY,
    OPTIONS,
    PREV_TAB,
    NEXT_TAB
}

enum class FavoriteHoldPhase {
    HOLDING,
    COMPLETED
}

data class FavoriteHoldOverlayState(
    val gameId: Long,
    val gameTitle: String,
    val isFavoriting: Boolean,
    val phase: FavoriteHoldPhase,
    val progress: Float,
    val completionNonce: Int = 0
)

sealed interface EmulatorPickerTarget {
    data class Platform(val platformId: String) : EmulatorPickerTarget
    data class Game(val gameId: Long) : EmulatorPickerTarget
}

enum class WizardTransitionPhase {
    NONE,
    INTRO,
    OUTRO
}

data class DualScreenUiState(
    val inputMode: InputMode = InputMode.CONTROLLER,
    val activeSection: FrontendSection = FrontendSection.LOCAL_LIBRARY,
    val localLibraryViewMode: LocalLibraryViewMode = LocalLibraryViewMode.CONSOLES,
    val inConsolesFolder: Boolean = false,
    val openedConsoleCategory: ConsoleCategory? = null,
    val openedConsoleId: String? = null,
    val highlightedConsoleId: String? = null,
    val rememberedConsoleIdByTier: Map<String, String> = emptyMap(),
    val consoleBrandFilterId: String? = null,
    val rommBrandFilterId: String? = null,
    val consoleBrowseLayoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    val gameBrowseLayoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    val selectedPlatformId: String? = null,
    val selectedGameId: Long? = null,
    val selectedCollectionId: Long? = null,
    val searchQuery: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
    val recentFolderSortOverridden: Boolean = false,
    val filterRegion: String? = null,
    val filterOnlyFavorites: Boolean = false,
    val rommSortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
    val rommFilterRegion: String? = null,
    val rommFilterOnlyLocal: Boolean = false,
    val detailModalGameId: Long? = null,
    val detailModalFocusIndex: Int = 0,
    val androidAppTab: AndroidAppFilterTab = AndroidAppFilterTab.ALL,
    val androidAppSearchQuery: String = "",
    val androidAppSortDescending: Boolean = false,
    val selectedAndroidAppPackage: String? = null,
    val highlightedRaGameId: Int? = null,
    val raGridColumns: Int = 3,
    val selectedRaAchievementId: Int? = null,
    val selectedPlannedAchievementId: Int? = null,
    val selectedSettingsCategory: SettingsCategory? = null,
    val selectedSettingsSubcategory: SettingsSubcategory? = null,
    val focusedSettingsCategory: SettingsCategory = SettingsCategory.LIBRARY,
    val settingsCategoryGridColumns: Int = 3,
    val settingsDetailFocused: Boolean = false,
    val isSettingsSearchOpen: Boolean = false,
    val settingsSearchQuery: String = "",
    val settingsSearchFocusIndex: Int = 0,
    val focusedSettingsItemIndex: Int = 0,
    val settingsDetailItemCount: Int = 0,
    val settingsActivateNonce: Int = 0,
    val settingsStepNonce: Int = 0,
    val settingsStepDelta: Int = 0,
    val settingsSecondaryNonce: Int = 0,
    val settingsOptionsNonce: Int = 0,
    val settingsJumpNonce: Int = 0,
    val settingsJumpDelta: Int = 0,
    val focusedSettingsItemMeta: FocusedSettingsItemMeta? = null,
    val rememberedDetailIndexByCategory: Map<SettingsCategory, Int> = emptyMap(),
    val rememberedDetailIndexBySubcategory: Map<SettingsSubcategory, Int> = emptyMap(),
    val settingsGridPositions: Map<Int, Pair<Int, Int>>? = null,
    val activeTextEditId: String? = null,
    val textEditCloseNonce: Int = 0,
    val pageSearchBarFocused: Boolean = false,
    val pageSearchActivateNonce: Int = 0,
    val rommLoginFocusIndex: Int = 0,
    val rommLoginItemCount: Int = 5,
    val rommLoginActivateNonce: Int = 0,
    val rommLoginStepNonce: Int = 0,
    val raLoginFocusIndex: Int = 0,
    val raLoginActivateNonce: Int = 0,
    val activePageOptionsMenu: PageOptionsMenuKind? = null,
    val pageOptionsFocusIndex: Int = 0,
    val activeOverlayModalKey: String? = null,
    val emulatorPickerTarget: EmulatorPickerTarget? = null,
    val overlayModalActionNonce: Int = 0,
    val overlayModalLastAction: ModalGamepadCommand? = null,
    val selectedDownloadTab: DownloadsFilterTab = DownloadsFilterTab.ALL,
    val selectedDownloadId: Long? = null,
    val downloadsActionFocusIndex: Int? = null,
    val activeSession: ActiveGameSession? = null,
    val suspendedSession: SuspendedEmulatorSession? = null,
    val launchFallback: LaunchFallbackState? = null,
    val launchFallbackFocusIndex: Int = 0,
    val gameSwitchPrompt: GameSwitchPromptState? = null,
    val gameSwitchPromptFocusIndex: Int = 2,
    val isCompanionBlackout: Boolean = false,
    val secondaryActivityAlive: Boolean = false,
    val secondaryActivityResumed: Boolean = false,
    val secondarySuppressedForSession: Boolean = false,
    val userDismissedSecondary: Boolean = false,
    val secondaryExternalActivityOpen: Boolean = false,
    val secondaryHiddenForBackground: Boolean = false,
    val lastExternalLaunchElapsedMs: Long = 0L,
    val externalLaunchGraceUntilElapsedMs: Long = 0L,
    val reopenSecondaryNonce: Int = 0,
    val isAppDrawerOpen: Boolean = false,
    val appDrawerControllerFocused: Boolean = false,
    val appDrawerOnPrimaryTop: Boolean = false,
    val isBottomDockEditMode: Boolean = false,
    val appDrawerSearchQuery: String = "",
    val selectedAppDrawerPackage: String? = null,
    val appDrawerActionMenuPackage: String? = null,
    val appDrawerActionMenuSlotIndex: Int? = null,
    val appDrawerActionMenuFocusIndex: Int = 0,
    val appDrawerAssigningDockSlot: Int? = null,
    val unifiedAccentColorArgb: Long = 0xFF22D3EEL,
    val secondaryAccentColorArgb: Long = 0xFFA855F7L,
    val dynamicAccentColorArgb: Long = 0xFF22D3EEL,
    val yHoldProgress: Float = 0f,
    val favoriteHoldOverlay: FavoriteHoldOverlayState? = null,
    val isPortraitTestMode: Boolean = false,
    val focusedEmulatorPickerTitle: String? = null,
    val focusedEmulatorPickerSubtitle: String? = null,
    val setupWizard: SetupWizardUiState = SetupWizardUiState(),
    val statusMessage: String? = null
)

data class SetupWizardUiState(
    val currentStep: Int = 1,
    val focusedIndex: Int = 0,
    val itemCount: Int = 1,
    val gridPositions: Map<Int, Pair<Int, Int>>? = null,
    val activateNonce: Int = 0,
    val createConsoleSubfolders: Boolean = true,
    val scanAndScrapeOnLaunch: Boolean = true,
    val saveConfigBackupOnLaunch: Boolean = true,
    val editingPlatformId: String? = null,
    val editingOnlineService: String? = null,
    val lastBackupSavedMessage: String? = null,
    val editedSteps: Set<Int> = emptySet(),
    val step3BaselinePermMask: Int? = null,
    val transitionPhase: WizardTransitionPhase = WizardTransitionPhase.NONE
)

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
            current.copy(
                activeSection = section,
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

    fun cycleSection(delta: Int) {
        val sections = FrontendSection.entries
        _state.update { current ->
            val idx = sections.indexOf(current.activeSection)
            val nextIdx = (idx + delta).mod(sections.size)
            current.copy(
                activeSection = sections[nextIdx],
                emulatorPickerTarget = null,
                isBottomDockEditMode = false,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                pageSearchBarFocused = false,
                activePageOptionsMenu = null
            )
        }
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

    fun cycleConsoleBrandFilter(availableFilterIds: List<String>, delta: Int): String? {
        val options: List<String?> = listOf(null) + availableFilterIds.distinct()
        if (options.size <= 1) return null
        var chosen: String? = null
        _state.update { current ->
            val curIdx = options.indexOf(current.consoleBrandFilterId).coerceAtLeast(0)
            val nextIdx = (curIdx + delta).mod(options.size)
            chosen = options[nextIdx]
            current.copy(consoleBrandFilterId = chosen)
        }
        return chosen
    }

    fun setRommBrandFilter(filterId: String?) {
        _state.update { it.copy(rommBrandFilterId = filterId) }
    }

    fun cycleRommBrandFilter(availableFilterIds: List<String>, delta: Int): String? {
        val options: List<String?> = listOf(null) + availableFilterIds.distinct()
        if (options.size <= 1) return null
        var chosen: String? = null
        _state.update { current ->
            val curIdx = options.indexOf(current.rommBrandFilterId).coerceAtLeast(0)
            val nextIdx = (curIdx + delta).mod(options.size)
            chosen = options[nextIdx]
            current.copy(rommBrandFilterId = chosen)
        }
        return chosen
    }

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
                rommFilterOnlyLocal = false
            )
        }
    }

    fun openDetailModal(gameId: Long) {
        _state.update { current ->
            current.copy(
                detailModalGameId = gameId,
                detailModalFocusIndex = 0,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                activePageOptionsMenu = null
            )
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
        if (itemCount <= 0) return
        _state.update { current ->
            val next = if (itemCount <= 5) {
                (current.detailModalFocusIndex + delta).mod(itemCount)
            } else {
                (current.detailModalFocusIndex + delta).coerceIn(0, itemCount - 1)
            }
            current.copy(detailModalFocusIndex = next)
        }
    }

    fun openLaunchFallback(fallback: LaunchFallbackState) {
        _state.update { current ->
            current.copy(
                launchFallback = fallback,
                launchFallbackFocusIndex = 0,
                activeTextEditId = null,
                activePageOptionsMenu = null,
                statusMessage = fallback.failureReason
            )
        }
    }

    fun closeLaunchFallback() {
        _state.update { it.copy(launchFallback = null, launchFallbackFocusIndex = 0) }
    }

    fun moveLaunchFallbackFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) return
        _state.update { current ->
            val next = (current.launchFallbackFocusIndex + delta).mod(itemCount)
            current.copy(launchFallbackFocusIndex = next)
        }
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
        if (itemCount <= 0) return
        _state.update { current ->
            val next = (current.gameSwitchPromptFocusIndex + delta).mod(itemCount)
            current.copy(gameSwitchPromptFocusIndex = next)
        }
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
        if (itemCount <= 0) return
        _state.update { current ->
            val next = (current.rommLoginFocusIndex + delta).coerceIn(0, itemCount - 1)
            current.copy(rommLoginFocusIndex = next)
        }
    }

    fun activateRommLogin() {
        _state.update { it.copy(rommLoginActivateNonce = it.rommLoginActivateNonce + 1) }
    }

    fun stepRommLogin() {
        _state.update { it.copy(rommLoginStepNonce = it.rommLoginStepNonce + 1) }
    }

    fun moveRaLoginFocus(delta: Int, itemCount: Int) {
        if (itemCount <= 0) return
        _state.update { current ->
            val next = (current.raLoginFocusIndex + delta).coerceIn(0, itemCount - 1)
            current.copy(raLoginFocusIndex = next)
        }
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
        if (itemCount <= 0) return
        _state.update { current ->
            val next = if (itemCount <= 6) {
                (current.pageOptionsFocusIndex + delta).mod(itemCount)
            } else {
                (current.pageOptionsFocusIndex + delta).coerceIn(0, itemCount - 1)
            }
            current.copy(pageOptionsFocusIndex = next)
        }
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
            if (current.activeOverlayModalKey == null) current
            else current.copy(
                overlayModalActionNonce = current.overlayModalActionNonce + 1,
                overlayModalLastAction = command
            )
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
                val updatedCatMem = if (current.settingsDetailFocused && current.selectedSettingsSubcategory == null) {
                    val prevCat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
                    current.rememberedDetailIndexByCategory + (prevCat to current.focusedSettingsItemIndex)
                } else {
                    current.rememberedDetailIndexByCategory
                }
                val targetCount = category.subcategories.size
                if (targetCount == 1) {
                    val soleSub = category.subcategories.first()
                    val restoredSubIdx = current.rememberedDetailIndexBySubcategory[soleSub] ?: 0
                    current.copy(
                        selectedSettingsCategory = category,
                        selectedSettingsSubcategory = soleSub,
                        focusedSettingsCategory = category,
                        rememberedDetailIndexByCategory = updatedCatMem,
                        settingsDetailFocused = true,
                        focusedSettingsItemIndex = restoredSubIdx,
                        focusedSettingsItemMeta = null,
                        settingsGridPositions = null,
                        activeTextEditId = null
                    )
                } else {
                    val rawIdx = updatedCatMem[category] ?: 0
                    val restoredIdx = if (targetCount > 0) rawIdx.coerceIn(0, targetCount - 1) else 0
                    current.copy(
                        selectedSettingsCategory = category,
                        selectedSettingsSubcategory = null,
                        focusedSettingsCategory = category,
                        rememberedDetailIndexByCategory = updatedCatMem,
                        settingsDetailFocused = true,
                        settingsDetailItemCount = targetCount,
                        focusedSettingsItemIndex = restoredIdx,
                        focusedSettingsItemMeta = null,
                        settingsGridPositions = null,
                        activeTextEditId = null
                    )
                }
            }
        }
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        _state.update { current ->
            if (subcategory == null) {
                val activeSub = current.selectedSettingsSubcategory
                if (activeSub != null) {
                    val parent = SettingsCategory.parentOf(activeSub)
                    val targetCount = parent.subcategories.size
                    val updatedSubMem = current.rememberedDetailIndexBySubcategory + (activeSub to current.focusedSettingsItemIndex)
                    if (targetCount <= 1) {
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
                    } else {
                        val fallbackSubIdx = parent.subcategories.indexOf(activeSub).coerceAtLeast(0)
                        val rawIdx = current.rememberedDetailIndexByCategory[parent] ?: fallbackSubIdx
                        val restoredIdx = if (targetCount > 0) rawIdx.coerceIn(0, targetCount - 1) else 0
                        current.copy(
                            selectedSettingsCategory = parent,
                            selectedSettingsSubcategory = null,
                            focusedSettingsCategory = parent,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = true,
                            settingsDetailItemCount = targetCount,
                            focusedSettingsItemIndex = restoredIdx,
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
                val openedSubIdx = parent.subcategories.indexOf(subcategory).coerceAtLeast(0)
                val updatedCatMem = current.rememberedDetailIndexByCategory + (parent to openedSubIdx)
                val restoredIdx = current.rememberedDetailIndexBySubcategory[subcategory] ?: 0
                current.copy(
                    selectedSettingsCategory = parent,
                    selectedSettingsSubcategory = subcategory,
                    focusedSettingsCategory = parent,
                    rememberedDetailIndexByCategory = updatedCatMem,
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

    fun moveFocusedSettingsCategoryGrid(deltaRow: Int, deltaCol: Int) {
        val categories = SettingsCategory.entries
        if (categories.isEmpty()) return
        _state.update { current ->
            val cols = current.settingsCategoryGridColumns.coerceAtLeast(1)
            val idx = categories.indexOf(current.focusedSettingsCategory).coerceAtLeast(0)
            val curRow = idx / cols
            val curCol = idx % cols
            val nextIdx = when {
                deltaCol != 0 -> {
                    val targetCol = curCol + deltaCol
                    if (targetCol in 0 until cols) {
                        val candidate = curRow * cols + targetCol
                        if (candidate in categories.indices) candidate else idx
                    } else {
                        idx
                    }
                }
                deltaRow != 0 -> {
                    val totalRows = (categories.size + cols - 1) / cols
                    val targetRow = curRow + deltaRow
                    if (targetRow in 0 until totalRows) {
                        val candidate = targetRow * cols + curCol
                        if (candidate in categories.indices) {
                            candidate
                        } else {
                            // Snap to the last card in a shorter bottom row
                            (categories.size - 1).coerceAtLeast(targetRow * cols)
                        }
                    } else {
                        idx
                    }
                }
                else -> idx
            }
            val next = categories[nextIdx]
            if (next == current.focusedSettingsCategory &&
                current.selectedSettingsCategory == null &&
                !current.settingsDetailFocused
            ) {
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
    }

    fun moveFocusedSettingsCategoryPage(deltaPage: Int, visibleRows: Int = 2) {
        val categories = SettingsCategory.entries
        if (categories.isEmpty()) return
        _state.update { current ->
            val cols = current.settingsCategoryGridColumns.coerceAtLeast(1)
            val pageSize = (cols * visibleRows.coerceAtLeast(1)).coerceAtLeast(1)
            val totalPages = ((categories.size + pageSize - 1) / pageSize).coerceAtLeast(1)
            val idx = categories.indexOf(current.focusedSettingsCategory).coerceAtLeast(0)
            val curPage = idx / pageSize
            val offsetInPage = idx % pageSize
            val nextPage = (curPage + deltaPage).mod(totalPages)
            val nextIdx = (nextPage * pageSize + offsetInPage).coerceIn(0, categories.size - 1)
            val next = categories[nextIdx]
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
        if (totalCount <= 0) return
        _state.update { current ->
            val next = (current.settingsSearchFocusIndex + delta).mod(totalCount)
            current.copy(settingsSearchFocusIndex = next)
        }
    }

    fun jumpToSettingsSearchSubcategory(subcategory: SettingsSubcategory) {
        closeSettingsSearch()
        selectSettingsSubcategory(subcategory)
    }

    fun cycleSettingsCategoryWhileInDetail(delta: Int) {
        val categories = SettingsCategory.entries
        _state.update { current ->
            val currentCat = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedCatMem = if (current.settingsDetailFocused && current.selectedSettingsSubcategory == null) {
                current.rememberedDetailIndexByCategory + (currentCat to current.focusedSettingsItemIndex)
            } else {
                current.rememberedDetailIndexByCategory
            }
            val idx = categories.indexOf(currentCat).coerceAtLeast(0)
            val next = categories[(idx + delta).mod(categories.size)]
            val targetCount = next.subcategories.size
            if (targetCount == 1) {
                val soleSub = next.subcategories.first()
                val restoredSubIdx = current.rememberedDetailIndexBySubcategory[soleSub] ?: 0
                current.copy(
                    selectedSettingsCategory = next,
                    focusedSettingsCategory = next,
                    selectedSettingsSubcategory = soleSub,
                    rememberedDetailIndexByCategory = updatedCatMem,
                    settingsDetailFocused = true,
                    focusedSettingsItemIndex = restoredSubIdx,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            } else {
                val rawIdx = updatedCatMem[next] ?: 0
                val restoredIdx = if (targetCount > 0) rawIdx.coerceIn(0, targetCount - 1) else 0
                current.copy(
                    selectedSettingsCategory = next,
                    focusedSettingsCategory = next,
                    selectedSettingsSubcategory = null,
                    rememberedDetailIndexByCategory = updatedCatMem,
                    settingsDetailFocused = true,
                    settingsDetailItemCount = targetCount,
                    focusedSettingsItemIndex = restoredIdx,
                    focusedSettingsItemMeta = null,
                    settingsGridPositions = null,
                    activeTextEditId = null
                )
            }
        }
    }

    fun enterSettingsDetailFocus() {
        _state.update { current ->
            val activeSub = current.selectedSettingsSubcategory
            if (activeSub != null) {
                val parent = SettingsCategory.parentOf(activeSub)
                val restoredIdx = current.rememberedDetailIndexBySubcategory[activeSub] ?: 0
                current.copy(
                    selectedSettingsCategory = parent,
                    selectedSettingsSubcategory = activeSub,
                    focusedSettingsCategory = parent,
                    settingsDetailFocused = true,
                    focusedSettingsItemIndex = restoredIdx,
                    activeTextEditId = null
                )
            } else {
                val category = current.selectedSettingsCategory ?: current.focusedSettingsCategory
                val targetCount = category.subcategories.size
                if (targetCount == 1) {
                    val soleSub = category.subcategories.first()
                    val restoredSubIdx = current.rememberedDetailIndexBySubcategory[soleSub] ?: 0
                    current.copy(
                        selectedSettingsCategory = category,
                        selectedSettingsSubcategory = soleSub,
                        focusedSettingsCategory = category,
                        settingsDetailFocused = true,
                        focusedSettingsItemIndex = restoredSubIdx,
                        focusedSettingsItemMeta = null,
                        settingsGridPositions = null,
                        activeTextEditId = null
                    )
                } else {
                    val rawIdx = current.rememberedDetailIndexByCategory[category] ?: 0
                    val restoredIdx = if (targetCount > 0) {
                        rawIdx.coerceIn(0, targetCount - 1)
                    } else {
                        rawIdx.coerceAtLeast(0)
                    }
                    current.copy(
                        selectedSettingsCategory = category,
                        selectedSettingsSubcategory = null,
                        focusedSettingsCategory = category,
                        settingsDetailFocused = true,
                        settingsDetailItemCount = targetCount,
                        focusedSettingsItemIndex = restoredIdx,
                        focusedSettingsItemMeta = null,
                        settingsGridPositions = null,
                        activeTextEditId = null
                    )
                }
            }
        }
    }

    fun setFocusedEmulatorPickerItem(title: String?, subtitle: String?) {
        _state.update { it.copy(focusedEmulatorPickerTitle = title, focusedEmulatorPickerSubtitle = subtitle) }
    }

    fun exitSettingsDetailFocus() {
        _state.update { current ->
            val category = current.selectedSettingsCategory ?: current.focusedSettingsCategory
            val updatedCatMem = if (current.selectedSettingsSubcategory == null && current.settingsDetailFocused) {
                current.rememberedDetailIndexByCategory + (category to current.focusedSettingsItemIndex)
            } else {
                current.rememberedDetailIndexByCategory
            }
            current.copy(
                selectedSettingsCategory = null,
                selectedSettingsSubcategory = null,
                focusedSettingsCategory = category,
                rememberedDetailIndexByCategory = updatedCatMem,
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
        _state.update { current ->
            val count = current.settingsDetailItemCount
            if (count <= 0) return@update current
            val next = if (count <= 5) {
                (current.focusedSettingsItemIndex + delta).mod(count)
            } else {
                (current.focusedSettingsItemIndex + delta).coerceIn(0, count - 1)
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

    fun setSettingsGridPositions(positions: Map<Int, Pair<Int, Int>>?) {
        _state.update { it.copy(settingsGridPositions = positions) }
    }

    fun moveSettingsGridFocus(deltaRow: Int, deltaCol: Int, columns: Int = 3) {
        _state.update { current ->
            val count = current.settingsDetailItemCount
            if (count <= 0) return@update current
            val positions = current.settingsGridPositions
            val currentIdx = current.focusedSettingsItemIndex.coerceIn(0, count - 1)
            val nextIdx: Int
            if (positions != null && positions.isNotEmpty()) {
                val currentPos = positions[currentIdx] ?: Pair(currentIdx / columns, currentIdx % columns)
                val (curRow, curCol) = currentPos
                if (deltaCol != 0) {
                    val targetCol = curCol + deltaCol
                    val match = positions.entries
                        .filter { it.value.first == curRow && it.value.second == targetCol }
                        .minByOrNull { it.key }
                    nextIdx = match?.key ?: currentIdx
                } else if (deltaRow != 0) {
                    val existingRows = positions.values.map { it.first }.distinct().sorted()
                    val curRowIndex = existingRows.indexOf(curRow)
                    val targetRow = when {
                        deltaRow > 0 && curRowIndex >= 0 && curRowIndex < existingRows.size - 1 ->
                            existingRows[curRowIndex + 1]
                        deltaRow < 0 && curRowIndex > 0 ->
                            existingRows[curRowIndex - 1]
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

            if (nextIdx == current.focusedSettingsItemIndex) return@update current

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
                rememberedDetailIndexByCategory = updatedCatMem,
                rememberedDetailIndexBySubcategory = updatedSubMem
            )
        }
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
            current.selectedSettingsSubcategory != null -> {
                _state.update {
                    val savedSub = it.selectedSettingsSubcategory!!
                    val parent = SettingsCategory.parentOf(savedSub)
                    val targetCount = parent.subcategories.size
                    val savedSubIdx = it.focusedSettingsItemIndex
                    val updatedSubMem = it.rememberedDetailIndexBySubcategory + (savedSub to savedSubIdx)
                    if (targetCount <= 1) {
                        it.copy(
                            selectedSettingsCategory = null,
                            focusedSettingsCategory = parent,
                            selectedSettingsSubcategory = null,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = false,
                            settingsDetailItemCount = 0,
                            focusedSettingsItemIndex = 0,
                            focusedSettingsItemMeta = null,
                            settingsGridPositions = null,
                            activeTextEditId = null
                        )
                    } else {
                        val fallbackSubIdx = parent.subcategories.indexOf(savedSub).coerceAtLeast(0)
                        val rawCatIdx = it.rememberedDetailIndexByCategory[parent] ?: fallbackSubIdx
                        val restoredCatIdx = if (targetCount > 0) rawCatIdx.coerceIn(0, targetCount - 1) else 0
                        it.copy(
                            selectedSettingsCategory = parent,
                            focusedSettingsCategory = parent,
                            selectedSettingsSubcategory = null,
                            rememberedDetailIndexBySubcategory = updatedSubMem,
                            settingsDetailFocused = true,
                            settingsDetailItemCount = targetCount,
                            focusedSettingsItemIndex = restoredCatIdx,
                            focusedSettingsItemMeta = null,
                            settingsGridPositions = null,
                            activeTextEditId = null
                        )
                    }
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
        _state.update { it.copy(selectedDownloadTab = tab, downloadsActionFocusIndex = null) }
    }

    fun selectDownloadItem(downloadId: Long?) {
        _state.update { it.copy(selectedDownloadId = downloadId) }
    }

    fun setDownloadsActionFocusIndex(index: Int?) {
        _state.update { it.copy(downloadsActionFocusIndex = index) }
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
            else current.copy(setupWizard = current.setupWizard.copy(transitionPhase = phase))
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
        initialBlackout: Boolean = false,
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
                    lastResumedElapsedMs = elapsed
                ),
                launchFallback = null,
                launchFallbackFocusIndex = 0,
                gameSwitchPrompt = null,
                gameSwitchPromptFocusIndex = 2,
                secondarySuppressedForSession = shouldYield,
                isCompanionBlackout = initialBlackout,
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
                isCompanionBlackout = false,
                lastExternalLaunchElapsedMs = 0L,
                externalLaunchGraceUntilElapsedMs = 0L
            )
        }
        return CompletedSession(
            gameId = session.gameId,
            title = session.title,
            elapsedSeconds = elapsedSeconds
        )
    }

    fun updateActiveSessionNotes(notes: String) {
        _state.update { current ->
            val session = current.activeSession ?: return@update current
            current.copy(activeSession = session.copy(notes = notes))
        }
    }

    fun toggleCompanionBlackout() {
        _state.update { it.copy(isCompanionBlackout = !it.isCompanionBlackout) }
    }

    fun setCompanionBlackout(blackout: Boolean) {
        _state.update { it.copy(isCompanionBlackout = blackout) }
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
        if (itemCount <= 0) return
        _state.update { current ->
            val next = (current.appDrawerActionMenuFocusIndex + delta).mod(itemCount)
            current.copy(appDrawerActionMenuFocusIndex = next)
        }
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
                isAppDrawerOpen = false,
                appDrawerControllerFocused = false,
                appDrawerOnPrimaryTop = false,
                appDrawerSearchQuery = "",
                appDrawerActionMenuPackage = null,
                appDrawerActionMenuSlotIndex = null,
                appDrawerActionMenuFocusIndex = 0,
                appDrawerAssigningDockSlot = null,
                isBottomDockEditMode = false,
                yHoldProgress = 0f,
                favoriteHoldOverlay = null,
                isCompanionBlackout = false,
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

    fun requestReopenSecondary() {
        _state.update {
            it.copy(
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

    fun setYHoldProgress(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        if (_state.value.yHoldProgress != clamped) {
            _state.update { it.copy(yHoldProgress = clamped) }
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
        val clamped = step.coerceIn(1, 7)
        _state.update { current ->
            current.copy(
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                setupWizard = current.setupWizard.copy(
                    currentStep = clamped,
                    focusedIndex = 0,
                    itemCount = 1,
                    gridPositions = null,
                    editingPlatformId = null,
                    editingOnlineService = null
                )
            )
        }
    }

    fun setWizardLayout(itemCount: Int, gridPositions: Map<Int, Pair<Int, Int>>?) {
        val safeCount = itemCount.coerceAtLeast(1)
        _state.update { current ->
            val clampedIdx = current.setupWizard.focusedIndex.coerceIn(0, safeCount - 1)
            if (current.setupWizard.itemCount == safeCount &&
                current.setupWizard.focusedIndex == clampedIdx &&
                current.setupWizard.gridPositions == gridPositions
            ) {
                current
            } else {
                current.copy(
                    setupWizard = current.setupWizard.copy(
                        itemCount = safeCount,
                        focusedIndex = clampedIdx,
                        gridPositions = gridPositions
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
            else current.copy(setupWizard = current.setupWizard.copy(focusedIndex = clamped))
        }
    }

    fun moveWizardGridFocus(deltaRow: Int, deltaCol: Int) {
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
                    if (posInRow >= 0) {
                        val targetPos = (posInRow + deltaCol).coerceIn(0, sameRow.lastIndex)
                        sameRow[targetPos].key
                    } else {
                        currentIdx
                    }
                } else if (deltaRow != 0) {
                    val existingRows = positions.values.map { it.first }.distinct().sorted()
                    val curRowIndex = existingRows.indexOf(curRow)
                    val targetRow = when {
                        deltaRow > 0 && curRowIndex >= 0 && curRowIndex < existingRows.size - 1 ->
                            existingRows[curRowIndex + 1]
                        deltaRow < 0 && curRowIndex > 0 ->
                            existingRows[curRowIndex - 1]
                        else -> null
                    }
                    if (targetRow != null) {
                        positions.entries
                            .filter { it.value.first == targetRow }
                            .minByOrNull { kotlin.math.abs(it.value.second - curCol) }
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
            if (nextIdx == currentIdx) current
            else current.copy(setupWizard = wiz.copy(focusedIndex = nextIdx))
        }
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

    fun markWizardStepEdited(step: Int) {
        val clamped = step.coerceIn(1, 7)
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
                    gridPositions = null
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
                    gridPositions = null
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
                isAppDrawerOpen = false,
                activeTextEditId = null,
                textEditCloseNonce = if (current.activeTextEditId != null) current.textEditCloseNonce + 1 else current.textEditCloseNonce,
                setupWizard = SetupWizardUiState()
            )
        }
    }

    companion object {
        const val DEFAULT_EXTERNAL_LAUNCH_GRACE_MS = 2500L
    }
}

fun isWithinExternalLaunchGrace(
    coord: DualScreenUiState,
    nowElapsedMs: Long
): Boolean {
    if (nowElapsedMs <= 0L) return false
    return coord.externalLaunchGraceUntilElapsedMs > 0L &&
        nowElapsedMs <= coord.externalLaunchGraceUntilElapsedMs
}

fun shouldAutoLaunchSecondaryDisplay(
    isHostResumed: Boolean,
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    targetDisplay: DisplayDescriptor?,
    coord: DualScreenUiState,
    nowElapsedMs: Long = 0L
): Boolean {
    return isHostResumed &&
        isHydrated &&
        isDualScreenActive &&
        targetDisplay != null &&
        targetDisplay.isOn &&
        !isWithinExternalLaunchGrace(coord, nowElapsedMs) &&
        !coord.secondarySuppressedForSession &&
        !coord.userDismissedSecondary &&
        !coord.secondaryExternalActivityOpen &&
        !coord.secondaryHiddenForBackground &&
        !coord.secondaryActivityAlive
}

/**
 * Policy for explicitly restoring / bringing SecondaryDisplayActivity to the front on Display 1
 * whenever the primary launcher resumes or receives a Home button intent—even if the secondary
 * activity is still alive behind another app on the secondary screen.
 */
fun shouldRestoreSecondaryOnPrimaryForeground(
    isHostResumed: Boolean,
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    targetDisplay: DisplayDescriptor?,
    coord: DualScreenUiState,
    nowElapsedMs: Long = 0L
): Boolean {
    if (coord.activeSession != null && coord.secondarySuppressedForSession) return false
    if (isWithinExternalLaunchGrace(coord, nowElapsedMs)) return false
    return isHostResumed &&
        isHydrated &&
        isDualScreenActive &&
        targetDisplay != null &&
        targetDisplay.isOn &&
        !coord.secondarySuppressedForSession &&
        !coord.secondaryExternalActivityOpen
}

fun shouldSecondaryMoveToBackground(
    coord: DualScreenUiState,
    isDefaultHomeLauncher: Boolean = false
): Boolean {
    if (coord.secondarySuppressedForSession) return true
    if (isDefaultHomeLauncher) return false
    return coord.secondaryHiddenForBackground && coord.activeSession == null
}

fun shouldRelocateMainToPrimaryDisplay(
    hasDualDisplays: Boolean,
    currentDisplayId: Int,
    primaryDisplayId: Int,
    secondaryDisplayId: Int?
): Boolean {
    return hasDualDisplays &&
        secondaryDisplayId != null &&
        primaryDisplayId != secondaryDisplayId &&
        currentDisplayId == secondaryDisplayId
}

fun shouldSecondaryActivityFinish(
    isHydrated: Boolean,
    isDualScreenActive: Boolean,
    hasDualDisplays: Boolean
): Boolean {
    if (!isHydrated) return false
    return !isDualScreenActive || !hasDualDisplays
}

fun shouldSecondaryOwnTextEdit(
    isScreenSwapped: Boolean,
    activeTextEditId: String?,
    appDrawerOnPrimaryTop: Boolean
): Boolean {
    if (activeTextEditId == null) return false
    if (isScreenSwapped) return true
    if (activeTextEditId.startsWith("companion_notes_")) return true
    if (activeTextEditId == "app_drawer_search" && !appDrawerOnPrimaryTop) return true
    return false
}

fun shouldSecondaryConsumeControllerKey(
    isScreenSwapped: Boolean,
    isAlwaysConsumedControllerKey: Boolean,
    isConfirmAction: Boolean,
    handled: Boolean
): Boolean {
    if (handled) return true
    if (!isAlwaysConsumedControllerKey) return false
    return !isScreenSwapped || !isConfirmAction
}

fun resolveActiveUiDisplayId(
    isDualScreenActive: Boolean,
    isScreenSwapped: Boolean,
    primaryDisplayId: Int?,
    secondaryDisplayId: Int?
): Int {
    val primary = primaryDisplayId?.takeIf { it != Display.INVALID_DISPLAY } ?: Display.DEFAULT_DISPLAY
    if (!isDualScreenActive || !isScreenSwapped) return primary
    return secondaryDisplayId?.takeIf { it != Display.INVALID_DISPLAY } ?: primary
}

fun shouldClearSecondaryExternalOpenOnMainResume(
    wasMainLaunchingExternalIntent: Boolean,
    secondaryActivityAlive: Boolean,
    isScreenSwapped: Boolean
): Boolean {
    return wasMainLaunchingExternalIntent || secondaryActivityAlive || !isScreenSwapped
}

fun shouldSkipSecondaryRestoreOnMainResume(
    returningFromInternalExternalIntent: Boolean,
    secondaryExternalActivityOpen: Boolean,
    secondaryActivityAlive: Boolean,
    isScreenSwapped: Boolean,
    suppressRestore: Boolean
): Boolean {
    if (suppressRestore) return true
    if (!secondaryActivityAlive) return false
    return returningFromInternalExternalIntent || (!isScreenSwapped && secondaryExternalActivityOpen)
}

enum class SuspendedLaunchDecision {
    COLD_LAUNCH,
    RESUME_SAME_GAME,
    PROMPT_BEFORE_SWITCH,
    IMMEDIATE_SWITCH
}

fun resolveSuspendedLaunchDecision(
    suspended: SuspendedEmulatorSession?,
    hasSuspendedPackageExited: Boolean,
    targetGameId: Long,
    targetProfileId: String,
    confirmGameSwitchEnabled: Boolean
): SuspendedLaunchDecision {
    if (suspended == null || hasSuspendedPackageExited) {
        return SuspendedLaunchDecision.COLD_LAUNCH
    }
    if (suspended.gameId == targetGameId && suspended.profileId == targetProfileId) {
        return SuspendedLaunchDecision.RESUME_SAME_GAME
    }
    return if (confirmGameSwitchEnabled) {
        SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH
    } else {
        SuspendedLaunchDecision.IMMEDIATE_SWITCH
    }
}
