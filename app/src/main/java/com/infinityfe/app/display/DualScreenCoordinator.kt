package com.infinityfe.app.display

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
    RELEASE_DATE("Release Date")
}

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
    val emulatorUsesDualScreen: Boolean
)

data class CompletedSession(
    val gameId: Long,
    val title: String,
    val elapsedSeconds: Long
)

data class DualScreenUiState(
    val activeSection: FrontendSection = FrontendSection.LOCAL_LIBRARY,
    val localLibraryViewMode: LocalLibraryViewMode = LocalLibraryViewMode.CONSOLES,
    val openedConsoleId: String? = null,
    val highlightedConsoleId: String? = null,
    val showEmptyConsoles: Boolean = false,
    val selectedPlatformId: String? = null,
    val selectedGameId: Long? = null,
    val selectedCollectionId: Long? = null,
    val searchQuery: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
    val filterRegion: String? = null,
    val filterOnlyFavorites: Boolean = false,
    val detailModalGameId: Long? = null,
    val selectedSettingsCategory: SettingsCategory? = null,
    val selectedSettingsSubcategory: SettingsSubcategory? = null,
    val selectedDownloadTab: DownloadsFilterTab = DownloadsFilterTab.ALL,
    val selectedDownloadId: Long? = null,
    val activeSession: ActiveGameSession? = null,
    val isCompanionBlackout: Boolean = false,
    val secondaryActivityAlive: Boolean = false,
    val secondarySuppressedForSession: Boolean = false,
    val userDismissedSecondary: Boolean = false,
    val reopenSecondaryNonce: Int = 0,
    val dynamicAccentColorArgb: Long = 0xFF38BDF8L,
    val statusMessage: String? = null
)

class DualScreenCoordinator {
    private val _state = MutableStateFlow(DualScreenUiState())
    val state: StateFlow<DualScreenUiState> = _state.asStateFlow()

    fun selectSection(section: FrontendSection) {
        _state.update { it.copy(activeSection = section) }
    }

    fun cycleSection(delta: Int) {
        val sections = FrontendSection.entries
        _state.update { current ->
            val idx = sections.indexOf(current.activeSection)
            val nextIdx = (idx + delta).mod(sections.size)
            current.copy(activeSection = sections[nextIdx])
        }
    }

    fun setLocalLibraryViewMode(mode: LocalLibraryViewMode) {
        _state.update { current ->
            current.copy(
                activeSection = FrontendSection.LOCAL_LIBRARY,
                localLibraryViewMode = mode,
                openedConsoleId = if (mode == LocalLibraryViewMode.CONSOLES) current.openedConsoleId else null
            )
        }
    }

    fun highlightConsole(consoleId: String?) {
        _state.update { current ->
            current.copy(
                highlightedConsoleId = consoleId,
                selectedPlatformId = if (consoleId != null && consoleId != ANDROID_APPS_PLATFORM_ID) {
                    consoleId
                } else {
                    current.selectedPlatformId
                }
            )
        }
    }

    fun openConsole(consoleId: String) {
        _state.update { current ->
            current.copy(
                activeSection = FrontendSection.LOCAL_LIBRARY,
                localLibraryViewMode = LocalLibraryViewMode.CONSOLES,
                openedConsoleId = consoleId,
                highlightedConsoleId = consoleId,
                selectedPlatformId = if (consoleId != ANDROID_APPS_PLATFORM_ID) consoleId else current.selectedPlatformId
            )
        }
    }

    fun closeOpenedConsole() {
        _state.update { it.copy(openedConsoleId = null) }
    }

    fun toggleShowEmptyConsoles() {
        _state.update { it.copy(showEmptyConsoles = !it.showEmptyConsoles) }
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
        _state.update { it.copy(sortOrder = order) }
    }

    fun cycleSortOrder() {
        val values = GameSortOrder.entries
        _state.update { current ->
            val next = values[(values.indexOf(current.sortOrder) + 1) % values.size]
            current.copy(sortOrder = next)
        }
    }

    fun setFilterRegion(region: String?) {
        _state.update { it.copy(filterRegion = region) }
    }

    fun toggleFilterFavorites() {
        _state.update { it.copy(filterOnlyFavorites = !it.filterOnlyFavorites) }
    }

    fun openDetailModal(gameId: Long) {
        _state.update { it.copy(detailModalGameId = gameId) }
    }

    fun closeDetailModal() {
        _state.update { it.copy(detailModalGameId = null) }
    }

    fun selectSettingsCategory(category: SettingsCategory?) {
        _state.update { current ->
            val keepSub = if (category != null && current.selectedSettingsSubcategory in category.subcategories) {
                current.selectedSettingsSubcategory
            } else {
                null
            }
            current.copy(
                selectedSettingsCategory = category,
                selectedSettingsSubcategory = keepSub
            )
        }
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        _state.update { current ->
            current.copy(
                selectedSettingsCategory = subcategory?.let { SettingsCategory.parentOf(it) } ?: current.selectedSettingsCategory,
                selectedSettingsSubcategory = subcategory
            )
        }
    }

    fun navigateSettingsBack(): Boolean {
        val current = _state.value
        return when {
            current.selectedSettingsSubcategory != null -> {
                _state.update { it.copy(selectedSettingsSubcategory = null) }
                true
            }
            current.selectedSettingsCategory != null -> {
                _state.update { it.copy(selectedSettingsCategory = null) }
                true
            }
            else -> false
        }
    }

    fun setDownloadTab(tab: DownloadsFilterTab) {
        _state.update { it.copy(selectedDownloadTab = tab) }
    }

    fun selectDownloadItem(downloadId: Long?) {
        _state.update { it.copy(selectedDownloadId = downloadId) }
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
        nowMs: Long = System.currentTimeMillis()
    ) {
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
                    startedAtMs = nowMs,
                    emulatorName = emulatorName,
                    emulatorUsesDualScreen = emulatorUsesDualScreen
                ),
                secondarySuppressedForSession = shouldYield,
                isCompanionBlackout = initialBlackout,
                userDismissedSecondary = if (!shouldYield) false else it.userDismissedSecondary
            )
        }
    }

    fun endGameSession(nowMs: Long = System.currentTimeMillis()): CompletedSession? {
        val session = _state.value.activeSession ?: return null
        val elapsedSeconds = ((nowMs - session.startedAtMs).coerceAtLeast(0L)) / 1000L
        _state.update {
            it.copy(
                activeSession = null,
                secondarySuppressedForSession = false,
                isCompanionBlackout = false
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

    fun markUserDismissedSecondary(dismissed: Boolean) {
        _state.update { it.copy(userDismissedSecondary = dismissed) }
    }

    fun requestReopenSecondary() {
        _state.update {
            it.copy(
                userDismissedSecondary = false,
                reopenSecondaryNonce = it.reopenSecondaryNonce + 1
            )
        }
    }

    fun setDynamicAccentColor(argb: Long) {
        _state.update { it.copy(dynamicAccentColorArgb = argb) }
    }

    fun postStatus(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }
}
