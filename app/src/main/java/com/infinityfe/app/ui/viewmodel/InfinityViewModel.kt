package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.AppContainer
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.emulator.LaunchResult
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.scanner.ScanProgress
import com.infinityfe.app.scraper.ScrapeProgress
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class ConsoleTileInfo(
    val id: String,
    val displayName: String,
    val shortName: String,
    val manufacturer: String,
    val releaseYear: Int,
    val accentHex: String,
    val gameCount: Int,
    val totalPlaytimeSeconds: Long,
    val usesDualScreen: Boolean,
    val previewCovers: List<String>,
    val isAndroidApps: Boolean = false
)

data class InfinityUiState(
    val settings: AppSettings = AppSettings(),
    val topology: DisplayTopology = DisplayTopology(),
    val coordinator: DualScreenUiState = DualScreenUiState(),
    val platforms: List<PlatformWithCount> = emptyList(),
    val consoleTiles: List<ConsoleTileInfo> = emptyList(),
    val highlightedConsole: ConsoleTileInfo? = null,
    val allGames: List<GameEntity> = emptyList(),
    val allGamesCount: Int = 0,
    val displayedGames: List<GameEntity> = emptyList(),
    val selectedGame: GameEntity? = null,
    val selectedPlatform: PlatformEntity? = null,
    val detailGame: GameEntity? = null,
    val detailGameCollectionIds: Set<Long> = emptySet(),
    val collections: List<CollectionWithCount> = emptyList(),
    val customEmulators: List<CustomEmulatorEntity> = emptyList(),
    val installedPackages: Set<String> = emptySet(),
    val androidApps: List<AndroidAppInfo> = emptyList(),
    val scanProgress: ScanProgress = ScanProgress(),
    val scrapeProgress: ScrapeProgress = ScrapeProgress(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val availableRegions: List<String> = emptyList(),
    val rommState: RommUiState = RommUiState(),
    val raState: RaUiState = RaUiState(),
    val downloads: List<DownloadUiEntry> = emptyList(),
    val activeActivityCount: Int = 0
) {
    val isDualScreenActive: Boolean
        get() = settings.screenMode == ScreenMode.AUTO_DUAL && topology.hasDualDisplays

    val isSplitPreviewActive: Boolean
        get() = settings.screenMode == ScreenMode.SPLIT_PREVIEW
}

private data class BaseDataBundle(
    val settings: AppSettings,
    val topology: DisplayTopology,
    val coordinator: DualScreenUiState,
    val platforms: List<PlatformWithCount>,
    val allGames: List<GameEntity>
)

private data class SecondaryDataBundle(
    val collections: List<CollectionWithCount>,
    val detailCollectionIds: Set<Long>,
    val customEmulators: List<CustomEmulatorEntity>,
    val installedPackages: Set<String>,
    val androidApps: List<AndroidAppInfo>
)

private data class OpsBundle(
    val scanProgress: ScanProgress,
    val scrapeProgress: ScrapeProgress,
    val telemetry: DeviceTelemetry,
    val collectionGames: List<GameEntity>
)

private data class RemoteServicesBundle(
    val rommState: RommUiState,
    val raState: RaUiState,
    val downloads: List<DownloadUiEntry>
)

@OptIn(ExperimentalCoroutinesApi::class)
class InfinityViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsRepo = container.settingsRepository
    private val libraryRepo = container.libraryRepository
    private val appsRepo = container.androidAppsRepository
    private val coordinator = container.dualScreenCoordinator
    private val rommRepo = container.rommRepository
    private val downloadManager = container.romDownloadManager
    private val raRepo = container.raRepository

    private val collectionGamesFlow = coordinator.state
        .map { it.selectedCollectionId }
        .distinctUntilChanged()
        .flatMapLatest { colId ->
            if (colId == null) flowOf(emptyList())
            else libraryRepo.observeGamesInCollection(colId)
        }

    private val detailCollectionIdsFlow = coordinator.state
        .map { it.detailModalGameId }
        .distinctUntilChanged()
        .flatMapLatest { gameId ->
            if (gameId == null) flowOf(emptySet())
            else libraryRepo.observeCollectionIdsForGame(gameId).map { it.toSet() }
        }

    private val allGamesFlow = settingsRepo.settingsFlow
        .map { it.showHiddenGames }
        .distinctUntilChanged()
        .flatMapLatest { showHidden ->
            if (showHidden) libraryRepo.allGamesIncludingHidden else libraryRepo.allVisibleGames
        }

    private val baseDataFlow = combine(
        settingsRepo.settingsFlow,
        container.displayTopologyManager.topology,
        coordinator.state,
        libraryRepo.platformsWithCount,
        allGamesFlow
    ) { settings, topology, coord, platforms, allGames ->
        BaseDataBundle(settings, topology, coord, platforms, allGames)
    }

    private val secondaryDataFlow = combine(
        libraryRepo.collectionsWithCount,
        detailCollectionIdsFlow,
        libraryRepo.customEmulators,
        container.installedPackages,
        appsRepo.appsFlow
    ) { collections, detailColIds, customEmus, installed, apps ->
        SecondaryDataBundle(collections, detailColIds, customEmus, installed, apps)
    }

    private val opsDataFlow = combine(
        container.romScanner.progress,
        container.metadataScraperManager.progress,
        container.deviceTelemetryMonitor.observeTelemetry(),
        collectionGamesFlow
    ) { scan, scrape, telemetry, colGames ->
        OpsBundle(scan, scrape, telemetry, colGames)
    }

    private val remoteServicesFlow = combine(
        rommRepo.state,
        raRepo.state,
        downloadManager.downloads
    ) { romm, ra, downloads ->
        RemoteServicesBundle(romm, ra, downloads)
    }

    val uiState: StateFlow<InfinityUiState> = combine(
        baseDataFlow,
        secondaryDataFlow,
        opsDataFlow,
        remoteServicesFlow
    ) { base, sec, ops, remote ->
        val coord = base.coordinator
        val platformsList = base.platforms
        val gamesByPlatform = base.allGames.groupBy { it.platformId }

        val visibleAndroidAppsCount = sec.androidApps.count { !it.isHidden }
        val platformConsoleTiles = platformsList
            .filter { pwc ->
                coord.showEmptyConsoles || pwc.gameCount > 0 || base.allGames.isEmpty()
            }
            .map { pwc ->
                val pGames = gamesByPlatform[pwc.platform.id].orEmpty()
                val covers = pGames.mapNotNull {
                    it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
                }.take(3)
                ConsoleTileInfo(
                    id = pwc.platform.id,
                    displayName = pwc.platform.displayName,
                    shortName = pwc.platform.shortName,
                    manufacturer = pwc.platform.manufacturer,
                    releaseYear = pwc.platform.releaseYear,
                    accentHex = pwc.platform.accentHex,
                    gameCount = pwc.gameCount,
                    totalPlaytimeSeconds = pGames.sumOf { it.playtimeSeconds },
                    usesDualScreen = pwc.platform.usesDualScreenByDefault,
                    previewCovers = covers,
                    isAndroidApps = false
                )
            }

        val androidAppsTile = ConsoleTileInfo(
            id = ANDROID_APPS_PLATFORM_ID,
            displayName = "Android Apps & Games",
            shortName = "ANDROID",
            manufacturer = "Android",
            releaseYear = 2026,
            accentHex = "#22C55E",
            gameCount = visibleAndroidAppsCount,
            totalPlaytimeSeconds = 0L,
            usesDualScreen = false,
            previewCovers = emptyList(),
            isAndroidApps = true
        )

        val consoleTiles = platformConsoleTiles + androidAppsTile
        val highlightedConsole = consoleTiles.firstOrNull { it.id == coord.highlightedConsoleId }
            ?: consoleTiles.firstOrNull { it.id == coord.openedConsoleId }
            ?: consoleTiles.firstOrNull()

        val effectivePlatformId = when {
            coord.openedConsoleId != null && coord.openedConsoleId != ANDROID_APPS_PLATFORM_ID -> coord.openedConsoleId
            highlightedConsole != null && !highlightedConsole.isAndroidApps -> highlightedConsole.id
            else -> coord.selectedPlatformId
                ?: platformsList.firstOrNull { it.gameCount > 0 }?.platform?.id
                ?: platformsList.firstOrNull()?.platform?.id
        }

        val selectedPlatform = platformsList.firstOrNull { it.platform.id == effectivePlatformId }?.platform

        val sectionGames = when (coord.activeSection) {
            FrontendSection.LOCAL_LIBRARY -> when (coord.localLibraryViewMode) {
                LocalLibraryViewMode.CONSOLES -> {
                    val targetConsoleId = coord.openedConsoleId ?: highlightedConsole?.id
                    if (targetConsoleId == null || targetConsoleId == ANDROID_APPS_PLATFORM_ID) {
                        emptyList()
                    } else {
                        base.allGames.filter { it.platformId == targetConsoleId }
                    }
                }
                LocalLibraryViewMode.FAVORITES -> base.allGames.filter { it.isFavorite }
                LocalLibraryViewMode.RECENT -> base.allGames
                    .filter { it.lastPlayedAt > 0L }
                    .sortedByDescending { it.lastPlayedAt }
                LocalLibraryViewMode.COLLECTIONS -> ops.collectionGames
            }
            else -> {
                if (effectivePlatformId == null) base.allGames
                else base.allGames.filter { it.platformId == effectivePlatformId }
            }
        }

        val availableRegions = sectionGames
            .mapNotNull { it.region?.trim()?.takeIf { r -> r.isNotEmpty() } }
            .distinct()
            .sorted()

        val query = coord.searchQuery.trim()
        val filtered = sectionGames.filter { game ->
            val matchesQuery = query.isEmpty() ||
                game.title.contains(query, ignoreCase = true) ||
                (game.genre?.contains(query, ignoreCase = true) == true) ||
                (game.developer?.contains(query, ignoreCase = true) == true)
            val matchesFav = !coord.filterOnlyFavorites || game.isFavorite
            val matchesRegion = coord.filterRegion == null ||
                game.region.equals(coord.filterRegion, ignoreCase = true)
            matchesQuery && matchesFav && matchesRegion
        }

        val sorted = when (coord.sortOrder) {
            GameSortOrder.TITLE_ASC -> filtered.sortedBy { it.sortTitle.lowercase() }
            GameSortOrder.TITLE_DESC -> filtered.sortedByDescending { it.sortTitle.lowercase() }
            GameSortOrder.RECENTLY_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.lastPlayedAt }
                    .thenBy { it.sortTitle.lowercase() }
            )
            GameSortOrder.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.playtimeSeconds }
                    .thenBy { it.sortTitle.lowercase() }
            )
            GameSortOrder.RELEASE_DATE -> filtered.sortedWith(
                compareBy<GameEntity> { it.releaseDate ?: "9999" }
                    .thenBy { it.sortTitle.lowercase() }
            )
        }

        val selectedGame = sorted.firstOrNull { it.id == coord.selectedGameId }
            ?: sorted.firstOrNull()

        val detailGame = coord.detailModalGameId?.let { id ->
            base.allGames.firstOrNull { it.id == id }
        }

        val activeDownloadsCount = remote.downloads.count {
            it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
        }
        val activeScrapeCount = if (ops.scrapeProgress.isScraping) 1 else 0

        InfinityUiState(
            settings = base.settings,
            topology = base.topology,
            coordinator = coord.copy(
                selectedPlatformId = effectivePlatformId,
                highlightedConsoleId = highlightedConsole?.id,
                selectedGameId = selectedGame?.id
            ),
            platforms = platformsList,
            consoleTiles = consoleTiles,
            highlightedConsole = highlightedConsole,
            allGames = base.allGames,
            allGamesCount = base.allGames.size,
            displayedGames = sorted,
            selectedGame = selectedGame,
            selectedPlatform = selectedPlatform,
            detailGame = detailGame,
            detailGameCollectionIds = sec.detailCollectionIds,
            collections = sec.collections,
            customEmulators = sec.customEmulators,
            installedPackages = sec.installedPackages,
            androidApps = sec.androidApps,
            scanProgress = ops.scanProgress,
            scrapeProgress = ops.scrapeProgress,
            telemetry = ops.telemetry,
            availableRegions = availableRegions,
            rommState = remote.rommState,
            raState = remote.raState,
            downloads = remote.downloads,
            activeActivityCount = activeDownloadsCount + activeScrapeCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = InfinityUiState()
    )

    // Side effect: update dynamic accent color whenever selected game/console or accent setting changes
    init {
        viewModelScope.launch {
            uiState
                .map { state ->
                    val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
                        state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                        state.coordinator.openedConsoleId == null
                    val artPath = if (onConsoleLevel1) {
                        state.highlightedConsole?.previewCovers?.firstOrNull()
                    } else {
                        state.selectedGame?.coverArtPath ?: state.selectedGame?.heroArtPath
                    }
                    val consoleAccent = if (onConsoleLevel1) {
                        state.highlightedConsole?.accentHex
                    } else {
                        state.selectedPlatform?.accentHex
                    }
                    Triple(state.selectedGame?.id, artPath, consoleAccent) to
                        Pair(state.settings.dynamicAccentEnabled, state.settings.fixedAccentHex)
                }
                .distinctUntilChanged()
                .collect { (tuple, accentSettings) ->
                    val (_, artPath, platformAccent) = tuple
                    val (dynamicEnabled, fixedHex) = accentSettings
                    val fallback = if (dynamicEnabled) (platformAccent ?: fixedHex) else fixedHex
                    val argb = DynamicPaletteExtractor.extractAccentArgb(
                        context = container.appContext,
                        imagePathOrUri = artPath,
                        fallbackHex = fallback,
                        dynamicEnabled = dynamicEnabled
                    )
                    coordinator.setDynamicAccentColor(argb)
                }
        }
    }

    fun selectSection(section: FrontendSection) {
        coordinator.selectSection(section)
    }

    fun cycleSection(delta: Int) {
        coordinator.cycleSection(delta)
    }

    fun setLocalLibraryViewMode(mode: LocalLibraryViewMode) {
        coordinator.setLocalLibraryViewMode(mode)
    }

    fun highlightConsole(consoleId: String?) {
        coordinator.highlightConsole(consoleId)
    }

    fun openConsole(consoleId: String) {
        coordinator.openConsole(consoleId)
    }

    fun closeOpenedConsole() {
        coordinator.closeOpenedConsole()
    }

    fun toggleShowEmptyConsoles() {
        coordinator.toggleShowEmptyConsoles()
    }

    fun selectPlatform(platformId: String) {
        coordinator.selectPlatform(platformId)
    }

    fun selectGame(gameId: Long?) {
        coordinator.selectGame(gameId)
    }

    fun selectCollection(collectionId: Long?) {
        coordinator.selectCollection(collectionId)
    }

    fun cyclePlatform(delta: Int) {
        val state = uiState.value
        val tiles = state.consoleTiles.filter { !it.isAndroidApps }
        if (tiles.isEmpty()) return
        val currentId = state.coordinator.openedConsoleId ?: state.coordinator.selectedPlatformId
        val idx = tiles.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = tiles[(idx + delta).mod(tiles.size)]
        if (state.coordinator.openedConsoleId != null) {
            coordinator.openConsole(next.id)
        } else {
            coordinator.highlightConsole(next.id)
        }
    }

    fun moveConsoleSelection(deltaX: Int, deltaY: Int, columns: Int) {
        val tiles = uiState.value.consoleTiles
        if (tiles.isEmpty()) return
        val currentId = uiState.value.highlightedConsole?.id
        val currentIdx = tiles.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val step = deltaX + deltaY * columns.coerceAtLeast(1)
        val nextIdx = (currentIdx + step).coerceIn(0, tiles.lastIndex)
        coordinator.highlightConsole(tiles[nextIdx].id)
    }

    fun moveGameSelection(deltaX: Int, deltaY: Int, columns: Int) {
        val games = uiState.value.displayedGames
        if (games.isEmpty()) return
        val currentId = uiState.value.selectedGame?.id
        val currentIdx = games.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val step = deltaX + deltaY * columns.coerceAtLeast(1)
        val nextIdx = (currentIdx + step).coerceIn(0, games.lastIndex)
        coordinator.selectGame(games[nextIdx].id)
    }

    fun handleGamepadAction(action: GamepadAction, gridColumns: Int = 4): Boolean {
        val state = uiState.value
        if (state.detailGame != null) {
            if (action == GamepadAction.BACK) {
                closeDetails()
                return true
            }
            if (action == GamepadAction.CONFIRM) {
                launchGame(state.detailGame)
                return true
            }
            if (action == GamepadAction.FAVORITE) {
                toggleFavorite(state.detailGame.id)
                return true
            }
            return false
        }

        val coord = state.coordinator
        val inLocalLibrary = coord.activeSection == FrontendSection.LOCAL_LIBRARY
        val onConsoleLevel1 = inLocalLibrary &&
            coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
            coord.openedConsoleId == null
        val inGameBrowse = inLocalLibrary && (
            coord.localLibraryViewMode != LocalLibraryViewMode.CONSOLES ||
                (coord.openedConsoleId != null && coord.openedConsoleId != ANDROID_APPS_PLATFORM_ID)
            )

        return when (action) {
            GamepadAction.LEFT -> when {
                onConsoleLevel1 -> {
                    moveConsoleSelection(-1, 0, gridColumns)
                    true
                }
                inGameBrowse -> {
                    moveGameSelection(-1, 0, gridColumns)
                    true
                }
                else -> false
            }
            GamepadAction.RIGHT -> when {
                onConsoleLevel1 -> {
                    moveConsoleSelection(1, 0, gridColumns)
                    true
                }
                inGameBrowse -> {
                    moveGameSelection(1, 0, gridColumns)
                    true
                }
                else -> false
            }
            GamepadAction.UP -> when {
                onConsoleLevel1 -> {
                    moveConsoleSelection(0, -1, gridColumns)
                    true
                }
                inGameBrowse -> {
                    moveGameSelection(0, -1, gridColumns)
                    true
                }
                else -> false
            }
            GamepadAction.DOWN -> when {
                onConsoleLevel1 -> {
                    moveConsoleSelection(0, 1, gridColumns)
                    true
                }
                inGameBrowse -> {
                    moveGameSelection(0, 1, gridColumns)
                    true
                }
                else -> false
            }
            GamepadAction.CONFIRM -> when {
                onConsoleLevel1 -> {
                    state.highlightedConsole?.let { openConsole(it.id); true } ?: false
                }
                inGameBrowse -> {
                    state.selectedGame?.let { launchGame(it); true } ?: false
                }
                else -> false
            }
            GamepadAction.BACK -> when {
                coord.searchQuery.isNotEmpty() -> {
                    setSearchQuery("")
                    true
                }
                inLocalLibrary && coord.openedConsoleId != null -> {
                    closeOpenedConsole()
                    true
                }
                inLocalLibrary && coord.localLibraryViewMode != LocalLibraryViewMode.CONSOLES -> {
                    setLocalLibraryViewMode(LocalLibraryViewMode.CONSOLES)
                    true
                }
                coord.activeSection == FrontendSection.ROMM_SERVER && state.rommState.openedPlatformId != null -> {
                    closeOpenedRommPlatform()
                    true
                }
                coord.activeSection == FrontendSection.RETRO_ACHIEVEMENTS && state.raState.selectedGameId != null -> {
                    closeSelectedRaGame()
                    true
                }
                coord.activeSection == FrontendSection.SETTINGS && navigateSettingsBack() -> true
                coord.activeSection != FrontendSection.LOCAL_LIBRARY -> {
                    selectSection(FrontendSection.LOCAL_LIBRARY)
                    true
                }
                else -> false
            }
            GamepadAction.FAVORITE -> {
                if (inGameBrowse) state.selectedGame?.let { toggleFavorite(it.id); true } ?: false
                else false
            }
            GamepadAction.DETAILS -> {
                if (inGameBrowse) state.selectedGame?.let { openDetails(it.id); true } ?: false
                else false
            }
            GamepadAction.PREV_PLATFORM -> {
                cyclePlatform(-1)
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                cyclePlatform(1)
                true
            }
            GamepadAction.PREV_SECTION -> {
                cycleSection(-1)
                true
            }
            GamepadAction.NEXT_SECTION -> {
                cycleSection(1)
                true
            }
            GamepadAction.SETTINGS -> {
                selectSection(FrontendSection.SETTINGS)
                true
            }
            GamepadAction.SWAP_OR_PRESET -> {
                if (state.isDualScreenActive || state.isSplitPreviewActive) {
                    toggleScreenSwap()
                } else {
                    cycleDualScreenPreset()
                }
                true
            }
        }
    }

    fun setSearchQuery(query: String) = coordinator.setSearchQuery(query)
    fun setSortOrder(order: GameSortOrder) = coordinator.setSortOrder(order)
    fun cycleSortOrder() = coordinator.cycleSortOrder()
    fun setFilterRegion(region: String?) = coordinator.setFilterRegion(region)
    fun toggleFilterFavorites() = coordinator.toggleFilterFavorites()

    fun openDetails(gameId: Long) = coordinator.openDetailModal(gameId)
    fun closeDetails() = coordinator.closeDetailModal()

    fun resolveEmulator(game: GameEntity, platform: PlatformEntity): ResolvedEmulator? {
        return container.emulatorLauncher.resolveEmulatorForGame(
            game = game,
            platform = platform,
            customEmulators = uiState.value.customEmulators,
            installedPackages = uiState.value.installedPackages
        )
    }

    fun launchGame(game: GameEntity) {
        val state = uiState.value
        val platform = state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform ?: return
        val primaryDisplayId = state.topology.primaryDisplay?.id

        val result = container.emulatorLauncher.launchGame(
            context = container.appContext,
            game = game,
            platform = platform,
            customEmulators = state.customEmulators,
            targetDisplayId = if (state.isDualScreenActive) primaryDisplayId else null
        )

        when (result) {
            is LaunchResult.Success -> {
                viewModelScope.launch {
                    libraryRepo.recordGameLaunch(game.id)
                }
                coordinator.startGameSession(
                    gameId = game.id,
                    title = game.title,
                    platformId = platform.id,
                    platformName = platform.displayName,
                    coverArtPath = game.coverArtPath,
                    heroArtPath = game.heroArtPath,
                    notes = game.notes,
                    emulatorName = result.emulatorName,
                    emulatorUsesDualScreen = result.emulatorUsesDualScreen,
                    companionEnabled = state.settings.companionEnabled,
                    autoYieldDualScreenEmulators = state.settings.autoYieldDualScreenEmulators,
                    initialBlackout = state.settings.companionDimOled
                )
            }
            is LaunchResult.Failure -> {
                coordinator.postStatus(result.reason)
            }
        }
    }

    fun endActiveSession() {
        val completed = coordinator.endGameSession() ?: return
        if (completed.elapsedSeconds >= 2L) {
            viewModelScope.launch {
                libraryRepo.addPlaytime(completed.gameId, completed.elapsedSeconds)
            }
        }
    }

    fun toggleFavorite(gameId: Long) {
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            libraryRepo.setGameFavorite(gameId, !game.isFavorite)
        }
    }

    fun toggleHidden(gameId: Long) {
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            libraryRepo.setGameHidden(gameId, !game.isHidden)
        }
    }

    fun updateNotes(gameId: Long, notes: String) {
        viewModelScope.launch {
            libraryRepo.updateGameNotes(gameId, notes)
            if (coordinator.state.value.activeSession?.gameId == gameId) {
                coordinator.updateActiveSessionNotes(notes)
            }
        }
    }

    fun setGameEmulatorOverride(gameId: Long, emulatorId: String?) {
        viewModelScope.launch {
            libraryRepo.setGameEmulatorOverride(gameId, emulatorId)
        }
    }

    fun setCustomArtworkFromUri(gameId: Long, kind: String, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            val artDir = File(container.appContext.filesDir, "artwork/${game.platformId}").apply { mkdirs() }
            val target = File(artDir, "${game.id}_custom_$kind.png")
            val copied = runCatching {
                container.appContext.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 0L
            }.getOrDefault(false)

            if (copied) {
                when (kind) {
                    "cover" -> libraryRepo.updateGameArtwork(gameId, coverPath = target.absolutePath)
                    "hero" -> libraryRepo.updateGameArtwork(gameId, heroPath = target.absolutePath)
                    "logo" -> libraryRepo.updateGameArtwork(gameId, logoPath = target.absolutePath)
                }
                coordinator.postStatus("Updated $kind artwork")
            } else {
                coordinator.postStatus("Unable to read selected image")
            }
        }
    }

    fun scrapeSingleGame(gameId: Long, customQuery: String? = null) {
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            val platform = uiState.value.platforms.firstOrNull { it.platform.id == game.platformId }?.platform ?: return@launch
            coordinator.postStatus("Scraping artwork for ${game.title}...")
            val ok = container.metadataScraperManager.scrapeSingleGame(
                game = game,
                platform = platform,
                settings = uiState.value.settings,
                customQuery = customQuery,
                trackInProgress = true
            )
            coordinator.postStatus(
                if (ok) "Artwork updated for ${game.title}" else "No new artwork found for ${game.title}"
            )
        }
    }

    fun triggerBatchScrape(onlyMissingCover: Boolean) {
        if (uiState.value.scrapeProgress.isScraping) return
        val job = viewModelScope.launch {
            val games = libraryRepo.getAllGames().filter { !it.isHidden }
            val platformsById = uiState.value.platforms.associate { it.platform.id to it.platform }
            container.metadataScraperManager.scrapeBatch(
                games = games,
                platformsById = platformsById,
                settings = uiState.value.settings,
                onlyMissingCover = onlyMissingCover
            )
        }
        container.metadataScraperManager.setActiveBatchJob(job)
    }

    fun cancelBatchScrape() {
        container.metadataScraperManager.cancelBatch()
    }

    fun clearScrapeHistory() {
        container.metadataScraperManager.clearHistory()
    }

    fun createCollection(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = libraryRepo.createCollection(name, description)
            coordinator.selectCollection(id)
        }
    }

    fun renameCollection(collectionId: Long, name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            libraryRepo.renameCollection(collectionId, name, description)
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            libraryRepo.deleteCollection(collectionId)
            if (coordinator.state.value.selectedCollectionId == collectionId) {
                coordinator.selectCollection(null)
            }
        }
    }

    fun toggleGameInCollection(collectionId: Long, gameId: Long, member: Boolean) {
        viewModelScope.launch {
            libraryRepo.setGameInCollection(collectionId, gameId, member)
        }
    }

    fun refreshAndroidApps() {
        viewModelScope.launch {
            container.refreshInstalledPackagesAndApps()
        }
    }

    fun launchAndroidApp(packageName: String, onBottomScreen: Boolean) {
        val state = uiState.value
        val targetDisplayId = when {
            !state.isDualScreenActive -> null
            onBottomScreen -> state.topology.secondaryDisplay?.id
            else -> state.topology.primaryDisplay?.id
        }
        if (onBottomScreen && state.isDualScreenActive) {
            coordinator.markUserDismissedSecondary(true)
        }
        val launched = container.emulatorLauncher.launchAndroidApp(
            context = container.appContext,
            packageName = packageName,
            targetDisplayId = targetDisplayId
        )
        if (launched) {
            viewModelScope.launch { appsRepo.recordLaunch(packageName) }
        } else {
            coordinator.postStatus("Unable to launch $packageName")
        }
    }

    fun toggleAppFavorite(packageName: String) {
        viewModelScope.launch { appsRepo.toggleFavorite(packageName) }
    }

    fun toggleAppHidden(packageName: String) {
        viewModelScope.launch { appsRepo.toggleHidden(packageName) }
    }

    fun toggleAppPinnedGame(packageName: String) {
        viewModelScope.launch { appsRepo.togglePinnedGame(packageName) }
    }

    fun setAppPreferredDisplayMode(packageName: String, mode: String) {
        viewModelScope.launch { appsRepo.setPreferredDisplayMode(packageName, mode) }
    }

    // --- RomM Server ---
    fun connectRomm(
        serverUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ) {
        viewModelScope.launch {
            val ok = rommRepo.login(serverUrl, authMode, username, password, apiToken)
            if (ok) {
                coordinator.postStatus("Connected to RomM server")
            }
        }
    }

    fun disconnectRomm() {
        viewModelScope.launch {
            rommRepo.disconnect()
            coordinator.postStatus("Disconnected from RomM server")
        }
    }

    fun refreshRommPlatforms() {
        viewModelScope.launch { rommRepo.refreshPlatforms() }
    }

    fun highlightRommPlatform(platformId: Int?) {
        rommRepo.highlightPlatform(platformId)
    }

    fun openRommPlatform(platformId: Int) {
        viewModelScope.launch { rommRepo.openPlatform(platformId) }
    }

    fun closeOpenedRommPlatform() {
        rommRepo.closeOpenedPlatform()
    }

    fun searchRommRoms(query: String) {
        viewModelScope.launch { rommRepo.searchRoms(query) }
    }

    fun loadMoreRommRoms() {
        viewModelScope.launch { rommRepo.loadMoreRoms() }
    }

    fun selectRommRom(romId: Int?) {
        rommRepo.selectRom(romId)
    }

    fun downloadRommRom(rom: RommRom) {
        val state = uiState.value
        val baseUrl = state.rommState.serverUrl
        if (baseUrl.isBlank()) {
            coordinator.postStatus("Connect to a RomM server first")
            return
        }
        viewModelScope.launch {
            downloadManager.enqueueDownload(
                rom = rom,
                baseUrl = baseUrl,
                authHeader = state.rommState.authHeader,
                settings = state.settings,
                platforms = state.platforms.map { it.platform }
            )
            coordinator.postStatus("Queued download: ${rom.name}")
        }
    }

    // --- Downloads ---
    fun setDownloadTab(tab: DownloadsFilterTab) {
        coordinator.setDownloadTab(tab)
    }

    fun selectDownloadItem(downloadId: Long?) {
        coordinator.selectDownloadItem(downloadId)
    }

    fun cancelDownload(downloadId: Long) {
        downloadManager.cancelDownload(downloadId)
    }

    fun retryDownload(downloadId: Long) {
        val state = uiState.value
        downloadManager.retryDownload(
            downloadId = downloadId,
            authHeader = state.rommState.authHeader,
            settings = state.settings,
            platforms = state.platforms.map { it.platform }
        )
    }

    fun clearFinishedDownloads() {
        downloadManager.clearFinishedDownloads()
    }

    fun deleteDownloadRecord(downloadId: Long) {
        downloadManager.deleteDownloadRecord(downloadId)
    }

    fun launchLocalGameById(gameId: Long) {
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId)
            if (game != null) {
                launchGame(game)
            } else {
                coordinator.postStatus("Local game entry not found; try rescanning library")
            }
        }
    }

    // --- RetroAchievements ---
    fun loginRetroAchievements(username: String, webApiKey: String) {
        viewModelScope.launch {
            val ok = raRepo.login(username, webApiKey)
            if (ok) {
                coordinator.postStatus("Signed in to RetroAchievements as $username")
            }
        }
    }

    fun logoutRetroAchievements() {
        viewModelScope.launch {
            raRepo.logout()
            coordinator.postStatus("Signed out of RetroAchievements")
        }
    }

    fun refreshRetroAchievements() {
        viewModelScope.launch { raRepo.refreshAll() }
    }

    fun selectRaSubTab(tab: RaSubTab) {
        raRepo.selectSubTab(tab)
    }

    fun setRaGameFilter(filter: RaGameFilter) {
        raRepo.setGameFilter(filter)
    }

    fun setRaSearchQuery(query: String) {
        raRepo.setSearchQuery(query)
    }

    fun selectRaGame(gameId: Int) {
        viewModelScope.launch { raRepo.selectGame(gameId) }
    }

    fun closeSelectedRaGame() {
        raRepo.closeSelectedGame()
    }

    fun setRaAchievementFilter(filter: RaAchievementFilter) {
        raRepo.setAchievementFilter(filter)
    }

    fun setRaAchievementSort(sort: RaAchievementSort) {
        raRepo.setAchievementSort(sort)
    }

    fun togglePlanAchievement(gameDetail: RaGameDetail, achievement: RaAchievement) {
        viewModelScope.launch {
            val added = raRepo.togglePlanAchievement(gameDetail, achievement)
            coordinator.postStatus(
                if (added) "Added '${achievement.title}' to Next Up Plan"
                else "Removed '${achievement.title}' from plan"
            )
        }
    }

    fun updatePlannedPriority(achievementId: Int, priority: Int) {
        viewModelScope.launch { raRepo.updatePlannedPriority(achievementId, priority) }
    }

    fun updatePlannedNote(achievementId: Int, note: String) {
        viewModelScope.launch { raRepo.updatePlannedNote(achievementId, note) }
    }

    fun removePlannedAchievement(achievementId: Int) {
        viewModelScope.launch { raRepo.removePlannedAchievement(achievementId) }
    }

    // --- Settings Categories ---
    fun selectSettingsCategory(category: SettingsCategory?) {
        coordinator.selectSettingsCategory(category)
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        coordinator.selectSettingsSubcategory(subcategory)
    }

    fun navigateSettingsBack(): Boolean {
        return coordinator.navigateSettingsBack()
    }

    fun setRommAutoScrapeAfterDownload(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setRommAutoScrapeAfterDownload(enabled) }
    }

    fun setRomRootAndScan(path: String?, treeUri: String?) {
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            settingsRepo.setRomRoot(resolvedPosix, treeUri)
            val s = uiState.value.settings
            container.romScanner.scanLibrary(resolvedPosix, treeUri, s.autoImportLocalMedia)
        }
    }

    fun setPlatformCustomFolder(platformId: String, path: String?, treeUri: String?) {
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            libraryRepo.setPlatformCustomFolder(platformId, resolvedPosix, treeUri)
            triggerLibraryScan()
        }
    }

    fun triggerLibraryScan() {
        viewModelScope.launch {
            val s = uiState.value.settings
            container.romScanner.scanLibrary(s.romRootPath, s.romRootTreeUri, s.autoImportLocalMedia)
        }
    }

    fun loadDemoLibrary() {
        viewModelScope.launch {
            libraryRepo.loadSampleDemoLibrary()
            coordinator.postStatus("Sample demo library loaded")
        }
    }

    fun clearDemoLibrary() {
        viewModelScope.launch {
            libraryRepo.clearDemoLibrary()
            coordinator.postStatus("Sample demo entries cleared")
        }
    }

    fun setScreenMode(mode: ScreenMode) {
        viewModelScope.launch { settingsRepo.setScreenMode(mode) }
    }

    fun setDualScreenPreset(preset: DualScreenPreset) {
        viewModelScope.launch { settingsRepo.setDualScreenPreset(preset) }
    }

    fun cycleDualScreenPreset() {
        val next = when (uiState.value.settings.dualScreenPreset) {
            DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM -> DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM
            DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM -> DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM
        }
        setDualScreenPreset(next)
    }

    fun toggleScreenSwap() {
        viewModelScope.launch {
            settingsRepo.setScreenSwapped(!uiState.value.settings.isScreenSwapped)
        }
    }

    fun setPreferredSecondaryDisplayId(displayId: Int?) {
        viewModelScope.launch { settingsRepo.setPreferredSecondaryDisplayId(displayId) }
    }

    fun setCompanionEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionEnabled(enabled) }
    }

    fun setAutoYieldDualScreenEmulators(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoYieldDualScreenEmulators(enabled) }
    }

    fun setCompanionDimOled(dim: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionDimOled(dim) }
    }

    fun toggleCompanionBlackout() {
        coordinator.toggleCompanionBlackout()
    }

    fun setButtonGlyphStyle(style: ButtonGlyphStyle) {
        viewModelScope.launch { settingsRepo.setButtonGlyphStyle(style) }
    }

    fun setDynamicAccentEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDynamicAccentEnabled(enabled) }
    }

    fun setFixedAccentHex(hex: String) {
        viewModelScope.launch { settingsRepo.setFixedAccentHex(hex) }
    }

    fun setAutoImportLocalMedia(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoImportLocalMedia(enabled) }
    }

    fun saveScraperCredentials(steamGridKey: String, ssUser: String, ssPass: String) {
        viewModelScope.launch {
            settingsRepo.setScraperCredentials(steamGridKey, ssUser, ssPass)
            coordinator.postStatus("Scraper credentials saved")
        }
    }

    fun setDeckCompactListMode(compact: Boolean) {
        viewModelScope.launch { settingsRepo.setDeckCompactListMode(compact) }
    }

    fun setShowHiddenGames(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowHiddenGames(show) }
    }

    fun setPlatformDefaultEmulator(platformId: String, emulatorId: String?) {
        viewModelScope.launch { libraryRepo.setPlatformDefaultEmulator(platformId, emulatorId) }
    }

    fun saveCustomEmulator(emulator: CustomEmulatorEntity) {
        viewModelScope.launch {
            libraryRepo.saveCustomEmulator(emulator)
            coordinator.postStatus("Saved custom emulator ${emulator.name}")
        }
    }

    fun deleteCustomEmulator(id: String) {
        viewModelScope.launch { libraryRepo.deleteCustomEmulator(id) }
    }

    fun setHomeLauncherEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.homeLauncherManager.setHomeAliasEnabled(enabled)
            settingsRepo.setHomeLauncherEnabled(enabled)
        }
    }

    fun openSystemHomeSettings() {
        container.homeLauncherManager.openSystemHomeSettings()
    }

    fun requestReopenSecondaryScreen() {
        coordinator.requestReopenSecondary()
    }

    fun dismissStatus() {
        coordinator.clearStatus()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InfinityViewModel(container) as T
        }
    }
}
