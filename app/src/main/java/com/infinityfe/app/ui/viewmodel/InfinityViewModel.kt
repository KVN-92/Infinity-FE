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
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.emulator.LaunchResult
import com.infinityfe.app.emulator.ResolvedEmulator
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

data class InfinityUiState(
    val settings: AppSettings = AppSettings(),
    val topology: DisplayTopology = DisplayTopology(),
    val coordinator: DualScreenUiState = DualScreenUiState(),
    val platforms: List<PlatformWithCount> = emptyList(),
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
    val availableRegions: List<String> = emptyList()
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

@OptIn(ExperimentalCoroutinesApi::class)
class InfinityViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsRepo = container.settingsRepository
    private val libraryRepo = container.libraryRepository
    private val appsRepo = container.androidAppsRepository
    private val coordinator = container.dualScreenCoordinator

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

    val uiState: StateFlow<InfinityUiState> = combine(
        baseDataFlow,
        secondaryDataFlow,
        opsDataFlow
    ) { base, sec, ops ->
        val coord = base.coordinator
        val platformsList = base.platforms

        val effectivePlatformId = coord.selectedPlatformId
            ?: platformsList.firstOrNull { it.gameCount > 0 }?.platform?.id
            ?: platformsList.firstOrNull()?.platform?.id

        val selectedPlatform = platformsList.firstOrNull { it.platform.id == effectivePlatformId }?.platform

        val sectionGames = when (coord.activeSection) {
            FrontendSection.PLATFORMS -> {
                if (effectivePlatformId == null) base.allGames
                else base.allGames.filter { it.platformId == effectivePlatformId }
            }
            FrontendSection.FAVORITES -> base.allGames.filter { it.isFavorite }
            FrontendSection.RECENT -> base.allGames
                .filter { it.lastPlayedAt > 0L }
                .sortedByDescending { it.lastPlayedAt }
            FrontendSection.COLLECTIONS -> ops.collectionGames
            FrontendSection.ANDROID_APPS,
            FrontendSection.SETTINGS -> {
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

        InfinityUiState(
            settings = base.settings,
            topology = base.topology,
            coordinator = coord.copy(selectedPlatformId = effectivePlatformId, selectedGameId = selectedGame?.id),
            platforms = platformsList,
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
            availableRegions = availableRegions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = InfinityUiState()
    )

    // Side effect: update dynamic accent color whenever selected game or accent setting changes
    init {
        viewModelScope.launch {
            uiState
                .map { Triple(it.selectedGame?.id, it.selectedGame?.coverArtPath ?: it.selectedGame?.heroArtPath, it.selectedPlatform?.accentHex) to Pair(it.settings.dynamicAccentEnabled, it.settings.fixedAccentHex) }
                .distinctUntilChanged()
                .collect { (gameTuple, accentSettings) ->
                    val (_, artPath, platformAccent) = gameTuple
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
        val list = uiState.value.platforms
        if (list.isEmpty()) return
        val nonEmpty = list.filter { it.gameCount > 0 }.ifEmpty { list }
        val currentId = uiState.value.coordinator.selectedPlatformId
        val idx = nonEmpty.indexOfFirst { it.platform.id == currentId }.coerceAtLeast(0)
        val next = nonEmpty[(idx + delta).mod(nonEmpty.size)]
        coordinator.selectPlatform(next.platform.id)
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

        return when (action) {
            GamepadAction.LEFT -> {
                if (state.coordinator.activeSection in listOf(
                        FrontendSection.PLATFORMS,
                        FrontendSection.FAVORITES,
                        FrontendSection.RECENT,
                        FrontendSection.COLLECTIONS
                    )
                ) {
                    moveGameSelection(-1, 0, gridColumns)
                    true
                } else false
            }
            GamepadAction.RIGHT -> {
                if (state.coordinator.activeSection in listOf(
                        FrontendSection.PLATFORMS,
                        FrontendSection.FAVORITES,
                        FrontendSection.RECENT,
                        FrontendSection.COLLECTIONS
                    )
                ) {
                    moveGameSelection(1, 0, gridColumns)
                    true
                } else false
            }
            GamepadAction.UP -> {
                if (state.coordinator.activeSection in listOf(
                        FrontendSection.PLATFORMS,
                        FrontendSection.FAVORITES,
                        FrontendSection.RECENT,
                        FrontendSection.COLLECTIONS
                    )
                ) {
                    moveGameSelection(0, -1, gridColumns)
                    true
                } else false
            }
            GamepadAction.DOWN -> {
                if (state.coordinator.activeSection in listOf(
                        FrontendSection.PLATFORMS,
                        FrontendSection.FAVORITES,
                        FrontendSection.RECENT,
                        FrontendSection.COLLECTIONS
                    )
                ) {
                    moveGameSelection(0, 1, gridColumns)
                    true
                } else false
            }
            GamepadAction.CONFIRM -> {
                state.selectedGame?.let { launchGame(it); true } ?: false
            }
            GamepadAction.BACK -> {
                when {
                    state.coordinator.searchQuery.isNotEmpty() -> {
                        setSearchQuery("")
                        true
                    }
                    state.coordinator.activeSection != FrontendSection.PLATFORMS -> {
                        selectSection(FrontendSection.PLATFORMS)
                        true
                    }
                    else -> false
                }
            }
            GamepadAction.FAVORITE -> {
                state.selectedGame?.let { toggleFavorite(it.id); true } ?: false
            }
            GamepadAction.DETAILS -> {
                state.selectedGame?.let { openDetails(it.id); true } ?: false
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
                customQuery = customQuery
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
