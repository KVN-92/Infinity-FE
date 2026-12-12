package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import android.os.Environment
import android.os.SystemClock
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.AppContainer
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.data.repository.visibleAppDrawerApps
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.CONSOLES_FOLDER_ID
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.FavoriteHoldOverlayState
import com.infinityfe.app.display.FavoriteHoldPhase
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.GameSwitchPromptState
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.SuspendedEmulatorSession
import com.infinityfe.app.display.SuspendedLaunchDecision
import com.infinityfe.app.display.SystemPermissionsStatus
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.display.buildRommConsoleTiles
import com.infinityfe.app.display.classifyBrandTier
import com.infinityfe.app.display.customFolderTileId
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.display.isSmartLibraryFolderId
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.display.parseRommPlatformTileId
import com.infinityfe.app.display.resolveActiveUiDisplayId
import com.infinityfe.app.display.resolveHorizontalTierMove
import com.infinityfe.app.display.resolveSuspendedLaunchDecision
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.display.resolveVerticalTierMove
import com.infinityfe.app.display.resolveWrappedTierJump
import com.infinityfe.app.display.rommPlatformTileId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.emulator.LaunchResult
import com.infinityfe.app.emulator.LaunchUriMode
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.retroachievements.AchievementPlanner
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.diagnostics.DiagnosticLogEntry
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.scanner.ScanProgress
import com.infinityfe.app.scraper.ScrapeProgress
import com.infinityfe.app.emulator.EmulatorProfile
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.emulator.RomVerifier
import com.infinityfe.app.session.PlaytimePolicy
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.DismissFallbackAction
import com.infinityfe.app.ui.components.FallbackDialogAction
import com.infinityfe.app.ui.components.LaunchWithProfileAction
import com.infinityfe.app.ui.components.OpenGameDetailsAction
import com.infinityfe.app.ui.components.OpenStorageSettingsAction
import com.infinityfe.app.ui.components.OpenStoreForPackageAction
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.components.buildFallbackActionItems
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.handleSettingsGamepadAction
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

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
    val androidApps: List<AndroidAppInfo>,
    val appFolders: List<AppFolderEntity>
)

private data class OpsBundle(
    val scanProgress: ScanProgress,
    val scrapeProgress: ScrapeProgress,
    val telemetry: DeviceTelemetry,
    val diagnosticLogs: List<DiagnosticLogEntry>
)

private data class RemoteServicesBundle(
    val rommState: RommUiState,
    val raState: RaUiState,
    val downloads: List<DownloadUiEntry>,
    val isBackgroundWorkerActive: Boolean
)

private data class AuxUiBundle(
    val detailRomVerification: RomVerificationReport?,
    val isVerifyingDetailRom: Boolean,
    val systemPermissions: SystemPermissionsStatus,
    val downloadSpeedHistory: List<Long>,
    val emulatorScanResult: com.infinityfe.app.emulator.SystemEmulatorScanResult,
    val isScanningEmulators: Boolean,
    val steamGridDbTestStatus: ServiceConnectionStatus,
    val screenScraperTestStatus: ServiceConnectionStatus
)

@OptIn(ExperimentalCoroutinesApi::class)
class InfinityViewModel(internal val container: AppContainer) : ViewModel() {

    internal val settingsRepo = container.settingsRepository
    internal val libraryRepo = container.libraryRepository
    internal val appsRepo = container.androidAppsRepository
    internal val coordinator = container.dualScreenCoordinator
    internal val rommRepo = container.rommRepository
    internal val downloadManager = container.romDownloadManager
    internal val raRepo = container.raRepository

    private data class PendingRetroArchSwitchRetry(
        val gameId: Long,
        val explicitProfileOverrideId: String?,
        val launchedAtElapsedMs: Long
    )

    private var pendingRetroArchSwitchRetry: PendingRetroArchSwitchRetry? = null
    private var favoriteCompletionClearJob: Job? = null
    private var favoriteCompletionSeq: Int = 0

    private val collectionGamesFlow: StateFlow<List<GameEntity>> = coordinator.state
        .map { it.selectedCollectionId }
        .distinctUntilChanged()
        .flatMapLatest { colId ->
            if (colId == null) flowOf(emptyList())
            else libraryRepo.observeGamesInCollection(colId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val detailCollectionIdsFlow = coordinator.state
        .map { it.detailModalGameId }
        .distinctUntilChanged()
        .flatMapLatest { gameId ->
            if (gameId == null) flowOf(emptySet())
            else libraryRepo.observeCollectionIdsForGame(gameId).map { it.toSet() }
        }
        .distinctUntilChanged()

    private val allGamesFlow: StateFlow<List<GameEntity>> = settingsRepo.settingsFlow
        .map { it.showHiddenGames }
        .distinctUntilChanged()
        .flatMapLatest { showHidden ->
            if (showHidden) libraryRepo.allGamesIncludingHidden else libraryRepo.allVisibleGames
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val baseDataFlow = combine(
        settingsRepo.settingsFlow,
        container.displayTopologyManager.topology,
        coordinator.state,
        libraryRepo.platformsWithCount,
        allGamesFlow
    ) { settings, topology, coord, platforms, allGames ->
        BaseDataBundle(settings, topology, coord, platforms, allGames)
    }

    private val appsAndFoldersFlow = combine(
        appsRepo.appsFlow,
        appsRepo.foldersFlow
    ) { apps, folders ->
        apps to folders
    }

    private val secondaryDataFlow = combine(
        libraryRepo.collectionsWithCount,
        detailCollectionIdsFlow,
        libraryRepo.customEmulators,
        container.installedPackages,
        appsAndFoldersFlow
    ) { collections, detailColIds, customEmus, installed, appsPair ->
        SecondaryDataBundle(
            collections = collections,
            detailCollectionIds = detailColIds,
            customEmulators = customEmus,
            installedPackages = installed,
            androidApps = appsPair.first,
            appFolders = appsPair.second
        )
    }

    private data class DerivedLibraryIndex(
        val gamesByPlatform: Map<String, List<GameEntity>> = emptyMap(),
        val populatedPlatformTiles: List<ConsoleTileInfo> = emptyList(),
        val populatedPlatformIds: Set<String> = emptySet(),
        val platformsById: Map<String, PlatformEntity> = emptyMap(),
        val androidGamesApps: List<AndroidAppInfo> = emptyList(),
        val appFolderInfos: List<AppFolderInfo> = emptyList(),
        val favoriteGames: List<GameEntity> = emptyList(),
        val recentGames: List<GameEntity> = emptyList(),
        val consoleTiers: List<ConsoleTierGroup> = emptyList(),
        val consoleTiles: List<ConsoleTileInfo> = emptyList(),
        val consoleTilesById: Map<String, ConsoleTileInfo> = emptyMap()
    )

    private val derivedLibraryIndexFlow: StateFlow<DerivedLibraryIndex> = combine(
        libraryRepo.platformsWithCount,
        allGamesFlow,
        appsAndFoldersFlow,
        libraryRepo.collectionsWithCount,
        collectionGamesFlow
    ) { platformsList, allGames, appsPair, collections, collectionGames ->
        val (androidApps, appFolders) = appsPair
        val gamesByPlatform = allGames.groupBy { it.platformId }
        val platformsById = platformsList.associate { it.platform.id to it.platform }

        val populatedPlatformTiles = platformsList
            .filter { pwc -> pwc.gameCount > 0 }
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
                    kind = ConsoleTileKind.ROM_PLATFORM,
                    subtitle = "${pwc.gameCount} ${if (pwc.gameCount == 1) "game" else "games"}"
                )
            }

        val androidGamesApps = androidApps.filter { app ->
            !app.isHidden && (app.isAutoDetectedGame || app.isPinnedGame)
        }
        val androidGamesTile = if (androidGamesApps.isNotEmpty()) {
            ConsoleTileInfo(
                id = ANDROID_APPS_PLATFORM_ID,
                displayName = "Android Games",
                shortName = "GAMES",
                manufacturer = "Android",
                releaseYear = 2026,
                accentHex = "#22C55E",
                gameCount = androidGamesApps.size,
                totalPlaytimeSeconds = 0L,
                usesDualScreen = false,
                previewCovers = emptyList(),
                kind = ConsoleTileKind.ANDROID_GAMES,
                subtitle = "${androidGamesApps.size} ${if (androidGamesApps.size == 1) "game" else "games"}"
            )
        } else {
            null
        }

        val appFolderInfos = appFolders.map { folder ->
            val appsInFolder = androidApps.filter { folder.id in it.folderIds }
            val visibleCount = appsInFolder.count { !it.isHidden }
            AppFolderInfo(
                entity = folder,
                apps = appsInFolder,
                visibleAppCount = visibleCount
            )
        }

        val customFolderTiles = appFolderInfos
            .filter { it.visibleAppCount > 0 }
            .map { info ->
                ConsoleTileInfo(
                    id = customFolderTileId(info.entity.id),
                    displayName = info.entity.name,
                    shortName = info.entity.name.take(8).uppercase(),
                    manufacturer = "Custom Folder",
                    releaseYear = 2026,
                    accentHex = info.entity.accentHex,
                    gameCount = info.visibleAppCount,
                    totalPlaytimeSeconds = 0L,
                    usesDualScreen = false,
                    previewCovers = emptyList(),
                    kind = ConsoleTileKind.CUSTOM_FOLDER,
                    subtitle = "${info.visibleAppCount} ${if (info.visibleAppCount == 1) "app" else "apps"}"
                )
            }

        val favoriteGames = allGames.filter { it.isFavorite }
        val recentGames = allGames
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }

        val allGamesTile = ConsoleTileInfo(
            id = ALL_GAMES_FOLDER_ID,
            displayName = "All",
            shortName = "ALL",
            manufacturer = "Complete Library",
            releaseYear = 2026,
            accentHex = "#38BDF8",
            gameCount = allGames.size,
            totalPlaytimeSeconds = allGames.sumOf { it.playtimeSeconds },
            usesDualScreen = false,
            previewCovers = allGames.mapNotNull {
                it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
            }.take(3),
            kind = ConsoleTileKind.ALL_GAMES_FOLDER,
            subtitle = "${allGames.size} ${if (allGames.size == 1) "game" else "games"}"
        )

        val favoritesTile = ConsoleTileInfo(
            id = FAVORITES_FOLDER_ID,
            displayName = "Favorites",
            shortName = "FAV",
            manufacturer = "Pinned Games",
            releaseYear = 2026,
            accentHex = "#E879F9",
            gameCount = favoriteGames.size,
            totalPlaytimeSeconds = favoriteGames.sumOf { it.playtimeSeconds },
            usesDualScreen = false,
            previewCovers = favoriteGames.mapNotNull {
                it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
            }.take(3),
            kind = ConsoleTileKind.FAVORITES_FOLDER,
            subtitle = "${favoriteGames.size} ${if (favoriteGames.size == 1) "game" else "games"}"
        )

        val recentTile = if (recentGames.isNotEmpty()) {
            ConsoleTileInfo(
                id = RECENT_FOLDER_ID,
                displayName = "Recent",
                shortName = "RECENT",
                manufacturer = "Play History",
                releaseYear = 2026,
                accentHex = "#22D3EE",
                gameCount = recentGames.size,
                totalPlaytimeSeconds = recentGames.sumOf { it.playtimeSeconds },
                usesDualScreen = false,
                previewCovers = recentGames.mapNotNull {
                    it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
                }.take(3),
                kind = ConsoleTileKind.RECENT_FOLDER,
                subtitle = "${recentGames.size} played"
            )
        } else {
            null
        }

        val collectionsTile = ConsoleTileInfo(
            id = COLLECTIONS_FOLDER_ID,
            displayName = "Collections",
            shortName = "LISTS",
            manufacturer = "Custom Sets",
            releaseYear = 2026,
            accentHex = "#9366E8",
            gameCount = collections.size,
            totalPlaytimeSeconds = collectionGames.sumOf { it.playtimeSeconds },
            usesDualScreen = false,
            previewCovers = collectionGames.mapNotNull {
                it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
            }.take(3),
            kind = ConsoleTileKind.COLLECTIONS_FOLDER,
            subtitle = "${collections.size} ${if (collections.size == 1) "list" else "lists"}"
        )

        val rawConsoleTiles = (listOfNotNull(
            allGamesTile,
            favoritesTile,
            collectionsTile,
            recentTile
        ) + listOfNotNull(androidGamesTile) + customFolderTiles + populatedPlatformTiles).distinctBy { it.id }

        val consoleTiers = groupConsolesIntoBrandTiers(rawConsoleTiles)
        val consoleTiles = consoleTiers.flatMap { it.tiles }

        DerivedLibraryIndex(
            gamesByPlatform = gamesByPlatform,
            populatedPlatformTiles = populatedPlatformTiles,
            populatedPlatformIds = populatedPlatformTiles.mapTo(HashSet(populatedPlatformTiles.size)) { it.id },
            platformsById = platformsById,
            androidGamesApps = androidGamesApps,
            appFolderInfos = appFolderInfos,
            favoriteGames = favoriteGames,
            recentGames = recentGames,
            consoleTiers = consoleTiers,
            consoleTiles = consoleTiles,
            consoleTilesById = consoleTiles.associateBy { it.id }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DerivedLibraryIndex()
        )

    private val rommConsoleTiersFlow: StateFlow<List<ConsoleTierGroup>> = combine(
        rommRepo.state.map { it.platforms to it.isConnected }.distinctUntilChanged(),
        libraryRepo.platformsWithCount
    ) { _, platformsList ->
        groupConsolesIntoBrandTiers(
            buildRommConsoleTiles(
                rommState = rommRepo.state.value,
                localPlatforms = platformsList.map { it.platform }
            )
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _detailRomVerification = MutableStateFlow<RomVerificationReport?>(null)
    private val _isVerifyingDetailRom = MutableStateFlow(false)
    private val _systemPermissions = MutableStateFlow(SystemPermissionsStatus())
    private val _downloadSpeedHistory = MutableStateFlow<List<Long>>(List(36) { 0L })
    private val _steamGridDbTestStatus = MutableStateFlow(
        ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Saves right away and checks your SteamGridDB key"
        )
    )
    private val _screenScraperTestStatus = MutableStateFlow(
        ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Saves right away and tests your ScreenScraper login"
        )
    )
    private var verifyRomJob: Job? = null

    private val emulatorScanAndScraperPairFlow = combine(
        container.emulatorScanResult,
        container.isScanningEmulators,
        _steamGridDbTestStatus,
        _screenScraperTestStatus
    ) { scanResult, scanning, steamStatus, ssStatus ->
        Pair(scanResult to scanning, steamStatus to ssStatus)
    }

    private val auxStateFlow = combine(
        _detailRomVerification,
        _isVerifyingDetailRom,
        _systemPermissions,
        _downloadSpeedHistory,
        emulatorScanAndScraperPairFlow
    ) { report, verifying, permissions, speedHistory, pairs ->
        val (scanPair, scraperPair) = pairs
        AuxUiBundle(
            detailRomVerification = report,
            isVerifyingDetailRom = verifying,
            systemPermissions = permissions,
            downloadSpeedHistory = speedHistory,
            emulatorScanResult = scanPair.first,
            isScanningEmulators = scanPair.second,
            steamGridDbTestStatus = scraperPair.first,
            screenScraperTestStatus = scraperPair.second
        )
    }

    private data class LibraryViewSlice(
        val activeSection: FrontendSection = FrontendSection.LOCAL_LIBRARY,
        val localLibraryViewMode: LocalLibraryViewMode = LocalLibraryViewMode.CONSOLES,
        val openedConsoleId: String? = null,
        val highlightedConsoleId: String? = null,
        val selectedPlatformId: String? = null,
        val searchQuery: String = "",
        val filterOnlyFavorites: Boolean = false,
        val filterRegion: String? = null,
        val sortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
        val recentFolderSortOverridden: Boolean = false,
        val androidAppSortDescending: Boolean = false
    )

    private data class LibrarySelectionSlice(
        val selectedGameId: Long? = null,
        val detailModalGameId: Long? = null
    )

    private data class SortedDisplayedLibrary(
        val highlightedConsole: ConsoleTileInfo? = null,
        val openedFolderTile: ConsoleTileInfo? = null,
        val currentAndroidFolderApps: List<AndroidAppInfo> = emptyList(),
        val effectivePlatformId: String? = null,
        val selectedPlatform: PlatformEntity? = null,
        val availableRegions: List<String> = emptyList(),
        val displayedGames: List<GameEntity> = emptyList(),
        val displayedGamesById: Map<Long, GameEntity> = emptyMap()
    )

    private data class DerivedDisplayedLibrary(
        val highlightedConsole: ConsoleTileInfo? = null,
        val openedFolderTile: ConsoleTileInfo? = null,
        val currentAndroidFolderApps: List<AndroidAppInfo> = emptyList(),
        val effectivePlatformId: String? = null,
        val selectedPlatform: PlatformEntity? = null,
        val availableRegions: List<String> = emptyList(),
        val displayedGames: List<GameEntity> = emptyList(),
        val selectedGame: GameEntity? = null,
        val detailGame: GameEntity? = null
    )

    private data class DerivedRommView(
        val displayedRommRoms: List<RommRom> = emptyList(),
        val availableRommRegions: List<String> = emptyList(),
        val matchedLocalByRomId: Map<Int, GameEntity> = emptyMap(),
        val effectiveSelectedRomId: Int? = null
    )

    private val libraryFilterSortSliceFlow: Flow<LibraryViewSlice> = coordinator.state
        .map { coord ->
            LibraryViewSlice(
                activeSection = coord.activeSection,
                localLibraryViewMode = coord.localLibraryViewMode,
                openedConsoleId = coord.openedConsoleId,
                highlightedConsoleId = coord.highlightedConsoleId,
                selectedPlatformId = coord.selectedPlatformId,
                searchQuery = coord.searchQuery,
                filterOnlyFavorites = coord.filterOnlyFavorites,
                filterRegion = coord.filterRegion,
                sortOrder = coord.sortOrder,
                recentFolderSortOverridden = coord.recentFolderSortOverridden,
                androidAppSortDescending = coord.androidAppSortDescending
            )
        }
        .distinctUntilChanged()

    private val librarySelectionSliceFlow: Flow<LibrarySelectionSlice> = coordinator.state
        .map { coord ->
            LibrarySelectionSlice(
                selectedGameId = coord.selectedGameId,
                detailModalGameId = coord.detailModalGameId
            )
        }
        .distinctUntilChanged()

    private val sortedDisplayedLibraryFlow: StateFlow<SortedDisplayedLibrary> = combine(
        allGamesFlow,
        derivedLibraryIndexFlow,
        collectionGamesFlow,
        libraryFilterSortSliceFlow
    ) { allGames, index, collectionGames, slice ->
        val consoleTiles = index.consoleTiles

        val highlightedConsole = slice.highlightedConsoleId?.let { index.consoleTilesById[it] }
            ?: slice.openedConsoleId?.let { index.consoleTilesById[it] }
            ?: consoleTiles.firstOrNull()

        val openedFolderTile = slice.openedConsoleId?.let { openId ->
            index.consoleTilesById[openId]
                ?: parseCustomFolderId(openId)?.let { fid ->
                    index.appFolderInfos.firstOrNull { it.entity.id == fid }?.let { info ->
                        ConsoleTileInfo(
                            id = openId,
                            displayName = info.entity.name,
                            shortName = info.entity.name.take(8).uppercase(),
                            manufacturer = "Custom Folder",
                            releaseYear = 2026,
                            accentHex = info.entity.accentHex,
                            gameCount = info.visibleAppCount,
                            totalPlaytimeSeconds = 0L,
                            usesDualScreen = false,
                            previewCovers = emptyList(),
                            kind = ConsoleTileKind.CUSTOM_FOLDER,
                            subtitle = "${info.visibleAppCount} ${if (info.visibleAppCount == 1) "app" else "apps"}"
                        )
                    }
                }
        }

        val baseAndroidFolderApps = when {
            slice.openedConsoleId == ANDROID_APPS_PLATFORM_ID -> index.androidGamesApps
            parseCustomFolderId(slice.openedConsoleId) != null -> {
                val fid = parseCustomFolderId(slice.openedConsoleId)
                index.appFolderInfos.firstOrNull { it.entity.id == fid }
                    ?.apps
                    ?.filter { !it.isHidden }
                    .orEmpty()
            }
            else -> emptyList()
        }
        val currentAndroidFolderApps = if (baseAndroidFolderApps.size <= 1) {
            baseAndroidFolderApps
        } else if (slice.androidAppSortDescending) {
            baseAndroidFolderApps.sortedByDescending { it.label.lowercase() }
        } else {
            baseAndroidFolderApps.sortedBy { it.label.lowercase() }
        }

        val openedRomId = slice.openedConsoleId?.takeIf { it in index.populatedPlatformIds }
        val highlightedRomId = highlightedConsole?.takeIf { it.kind == ConsoleTileKind.ROM_PLATFORM }?.id

        val effectivePlatformId = when {
            openedRomId != null -> openedRomId
            highlightedRomId != null -> highlightedRomId
            else -> slice.selectedPlatformId?.takeIf { it in index.populatedPlatformIds }
                ?: index.populatedPlatformTiles.firstOrNull()?.id
        }

        val selectedPlatform = effectivePlatformId?.let { index.platformsById[it] }

        val sectionGames = when (slice.activeSection) {
            FrontendSection.LOCAL_LIBRARY -> when (slice.openedConsoleId) {
                ALL_GAMES_FOLDER_ID -> allGames
                FAVORITES_FOLDER_ID -> index.favoriteGames
                RECENT_FOLDER_ID -> index.recentGames
                COLLECTIONS_FOLDER_ID -> collectionGames
                null -> when (slice.localLibraryViewMode) {
                    LocalLibraryViewMode.FAVORITES -> index.favoriteGames
                    LocalLibraryViewMode.RECENT -> index.recentGames
                    LocalLibraryViewMode.COLLECTIONS -> collectionGames
                    LocalLibraryViewMode.CONSOLES -> {
                        if (highlightedRomId == null) emptyList()
                        else index.gamesByPlatform[highlightedRomId].orEmpty()
                    }
                }
                else -> {
                    val targetRomId = openedRomId ?: highlightedRomId
                    if (targetRomId == null) emptyList()
                    else index.gamesByPlatform[targetRomId].orEmpty()
                }
            }
            else -> {
                if (effectivePlatformId == null) allGames
                else index.gamesByPlatform[effectivePlatformId].orEmpty()
            }
        }

        val availableRegions = sectionGames
            .mapNotNull { it.region?.trim()?.takeIf { r -> r.isNotEmpty() } }
            .distinct()
            .sorted()

        val query = slice.searchQuery.trim()
        val filtered = if (query.isEmpty() && !slice.filterOnlyFavorites && slice.filterRegion == null) {
            sectionGames
        } else {
            sectionGames.filter { game ->
                val matchesQuery = query.isEmpty() ||
                    game.title.contains(query, ignoreCase = true) ||
                    (game.genre?.contains(query, ignoreCase = true) == true) ||
                    (game.developer?.contains(query, ignoreCase = true) == true)
                val matchesFav = !slice.filterOnlyFavorites || game.isFavorite
                val matchesRegion = slice.filterRegion == null ||
                    game.region.equals(slice.filterRegion, ignoreCase = true)
                matchesQuery && matchesFav && matchesRegion
            }
        }

        val isInRecentSmartView = slice.openedConsoleId == RECENT_FOLDER_ID ||
            (slice.openedConsoleId == null && slice.localLibraryViewMode == LocalLibraryViewMode.RECENT)
        val effectiveSortOrder = if (isInRecentSmartView && !slice.recentFolderSortOverridden) {
            GameSortOrder.RECENTLY_PLAYED
        } else {
            slice.sortOrder
        }

        val sorted = when (effectiveSortOrder) {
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

        SortedDisplayedLibrary(
            highlightedConsole = highlightedConsole,
            openedFolderTile = openedFolderTile,
            currentAndroidFolderApps = currentAndroidFolderApps,
            effectivePlatformId = effectivePlatformId,
            selectedPlatform = selectedPlatform,
            availableRegions = availableRegions,
            displayedGames = sorted,
            displayedGamesById = sorted.associateBy { it.id }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SortedDisplayedLibrary()
        )

    private val derivedDisplayedLibraryFlow: StateFlow<DerivedDisplayedLibrary> = combine(
        sortedDisplayedLibraryFlow,
        allGamesFlow,
        librarySelectionSliceFlow
    ) { sortedLib, allGames, selection ->
        val selectedGame = selection.selectedGameId?.let { sortedLib.displayedGamesById[it] }
            ?: sortedLib.displayedGames.firstOrNull()

        val detailGame = selection.detailModalGameId?.let { id ->
            sortedLib.displayedGamesById[id] ?: allGames.firstOrNull { it.id == id }
        }

        DerivedDisplayedLibrary(
            highlightedConsole = sortedLib.highlightedConsole,
            openedFolderTile = sortedLib.openedFolderTile,
            currentAndroidFolderApps = sortedLib.currentAndroidFolderApps,
            effectivePlatformId = sortedLib.effectivePlatformId,
            selectedPlatform = sortedLib.selectedPlatform,
            availableRegions = sortedLib.availableRegions,
            displayedGames = sortedLib.displayedGames,
            selectedGame = selectedGame,
            detailGame = detailGame
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DerivedDisplayedLibrary()
        )

    private val derivedRommViewFlow: StateFlow<DerivedRommView> = combine(
        rommRepo.state.map { it.roms to it.selectedRomId }.distinctUntilChanged(),
        allGamesFlow,
        coordinator.state
            .map { Triple(it.rommFilterOnlyLocal, it.rommFilterRegion, it.rommSortOrder) }
            .distinctUntilChanged()
    ) { (rawRommRoms, selectedRomId), allGames, (onlyLocal, filterRegion, sortOrder) ->
        val dedupedRommRoms = if (rawRommRoms.size <= 1) {
            rawRommRoms
        } else {
            val seenIds = HashSet<Int>(rawRommRoms.size)
            val seenKeys = HashSet<String>(rawRommRoms.size)
            val acc = ArrayList<RommRom>(rawRommRoms.size)
            for (rom in rawRommRoms) {
                if (rom.id > 0 && !seenIds.add(rom.id)) continue
                val fallbackKey = "${rom.platformId}:${rom.fileName.trim().lowercase()}"
                if (rom.fileName.isNotBlank() && !seenKeys.add(fallbackKey)) continue
                acc.add(rom)
            }
            acc
        }

        val matchedLocalByRomId: Map<Int, GameEntity> = if (dedupedRommRoms.isEmpty() || allGames.isEmpty()) {
            emptyMap()
        } else {
            val byFile = HashMap<String, GameEntity>(allGames.size)
            val byTitle = HashMap<String, MutableList<GameEntity>>(allGames.size)
            for (g in allGames) {
                val fn = g.fileName.trim().lowercase()
                if (fn.isNotEmpty() && !byFile.containsKey(fn)) {
                    byFile[fn] = g
                }
                val title = g.title.trim().lowercase()
                if (title.isNotEmpty()) {
                    byTitle.getOrPut(title) { ArrayList(1) }.add(g)
                }
            }
            val map = HashMap<Int, GameEntity>(dedupedRommRoms.size)
            for (rom in dedupedRommRoms) {
                val fn = rom.fileName.trim().lowercase()
                val match = (if (fn.isNotEmpty()) byFile[fn] else null) ?: run {
                    val t = rom.name.trim().lowercase()
                    val cands = if (t.isNotEmpty()) byTitle[t] else null
                    if (cands == null) null
                    else if (rom.platformSlug.isBlank()) cands.firstOrNull()
                    else cands.firstOrNull { it.platformId.equals(rom.platformSlug, ignoreCase = true) }
                }
                if (match != null) {
                    map[rom.id] = match
                }
            }
            map
        }

        val availableRommRegions = dedupedRommRoms
            .flatMap { it.regions }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val filteredRommRoms = if (!onlyLocal && filterRegion == null) {
            dedupedRommRoms
        } else {
            dedupedRommRoms.filter { rom ->
                val matchesLocal = !onlyLocal || matchedLocalByRomId.containsKey(rom.id)
                val matchesRegion = filterRegion == null ||
                    rom.regions.any { it.equals(filterRegion, ignoreCase = true) }
                matchesLocal && matchesRegion
            }
        }

        val sortedRommRoms = when (sortOrder) {
            GameSortOrder.TITLE_DESC -> filteredRommRoms.sortedByDescending { it.name.lowercase() }
            GameSortOrder.RECENTLY_PLAYED -> filteredRommRoms.sortedWith(
                compareByDescending<RommRom> { matchedLocalByRomId[it.id]?.lastPlayedAt ?: 0L }
                    .thenBy { it.name.lowercase() }
            )
            GameSortOrder.RELEASE_DATE -> filteredRommRoms.sortedWith(
                compareBy<RommRom> { it.releaseYear ?: 9999 }.thenBy { it.name.lowercase() }
            )
            else -> filteredRommRoms.sortedBy { it.name.lowercase() }
        }

        val effectiveSelectedRomId = sortedRommRoms.firstOrNull { it.id == selectedRomId }?.id
            ?: sortedRommRoms.firstOrNull()?.id

        DerivedRommView(
            displayedRommRoms = sortedRommRoms,
            availableRommRegions = availableRommRegions,
            matchedLocalByRomId = matchedLocalByRomId,
            effectiveSelectedRomId = effectiveSelectedRomId
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DerivedRommView()
        )

    private data class DerivedViewsBundle(
        val index: DerivedLibraryIndex,
        val displayed: DerivedDisplayedLibrary,
        val rommView: DerivedRommView,
        val rommConsoleTiers: List<ConsoleTierGroup>
    )

    private val opsDataFlow = combine(
        container.romScanner.progress,
        container.metadataScraperManager.progress,
        container.deviceTelemetryMonitor.observeHudTelemetry(),
        container.diagnosticsLogStore.entries
    ) { scan, scrape, telemetry, diagLogs ->
        OpsBundle(scan, scrape, telemetry, diagLogs)
    }

    private val remoteServicesFlow = combine(
        rommRepo.state,
        raRepo.state,
        downloadManager.downloads,
        downloadManager.isBackgroundWorkerActive
    ) { romm, ra, downloads, workerActive ->
        RemoteServicesBundle(romm, ra, downloads, workerActive)
    }

    private val derivedViewsFlow = combine(
        derivedLibraryIndexFlow,
        derivedDisplayedLibraryFlow,
        derivedRommViewFlow,
        rommConsoleTiersFlow
    ) { index, displayed, rommView, rommTiers ->
        DerivedViewsBundle(index, displayed, rommView, rommTiers)
    }

    private val opsAndRemoteFlow = combine(
        opsDataFlow,
        remoteServicesFlow,
        auxStateFlow
    ) { ops, remote, aux ->
        Triple(ops, remote, aux)
    }

    val uiState: StateFlow<InfinityUiState> = combine(
        baseDataFlow,
        secondaryDataFlow,
        derivedViewsFlow,
        opsAndRemoteFlow
    ) { base, sec, derived, opsRemoteAux ->
        val (ops, remote, aux) = opsRemoteAux
        val coord = base.coordinator
        val index = derived.index
        val displayed = derived.displayed
        val rommView = derived.rommView

        val activeDownloadsCount = remote.downloads.count {
            it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
        }
        val activeScrapeCount = if (ops.scrapeProgress.isScraping) 1 else 0

        val effectiveRommState = if (rommView.effectiveSelectedRomId == remote.rommState.selectedRomId) {
            remote.rommState
        } else {
            remote.rommState.copy(selectedRomId = rommView.effectiveSelectedRomId)
        }

        val screenMode = base.settings.screenMode
        fun ConsoleTileInfo.withScreenModeAndroidArt(): ConsoleTileInfo {
            val isAndroidPlatform = kind == ConsoleTileKind.ANDROID_GAMES ||
                id == ANDROID_APPS_PLATFORM_ID ||
                silhouetteId.equals("android", ignoreCase = true) ||
                silhouetteId.equals("android_odin3", ignoreCase = true) ||
                silhouetteId.equals(ANDROID_APPS_PLATFORM_ID, ignoreCase = true)
            if (!isAndroidPlatform) return this
            val targetSilhouette = if (screenMode == ScreenMode.FORCE_SINGLE) "android_odin3" else ANDROID_APPS_PLATFORM_ID
            return if (silhouetteId == targetSilhouette) this else copy(silhouetteId = targetSilhouette)
        }
        fun List<ConsoleTierGroup>.withScreenModeAndroidArt(): List<ConsoleTierGroup> = map { group ->
            val mapped = group.tiles.map { it.withScreenModeAndroidArt() }
            if (mapped == group.tiles) group else group.copy(tiles = mapped)
        }

        InfinityUiState(
            settings = base.settings,
            topology = base.topology,
            coordinator = coord.copy(
                inConsolesFolder = false,
                openedConsoleCategory = null,
                selectedPlatformId = displayed.effectivePlatformId,
                highlightedConsoleId = displayed.highlightedConsole?.id,
                selectedGameId = displayed.selectedGame?.id
            ),
            platforms = base.platforms,
            consoleTiles = index.consoleTiles.map { it.withScreenModeAndroidArt() },
            consoleTiers = index.consoleTiers.withScreenModeAndroidArt(),
            rommConsoleTiers = derived.rommConsoleTiers.withScreenModeAndroidArt(),
            highlightedConsole = displayed.highlightedConsole?.withScreenModeAndroidArt(),
            openedFolderTile = displayed.openedFolderTile?.withScreenModeAndroidArt(),
            allGames = base.allGames,
            allGamesCount = base.allGames.size,
            displayedGames = displayed.displayedGames,
            selectedGame = displayed.selectedGame,
            selectedPlatform = displayed.selectedPlatform,
            detailGame = displayed.detailGame,
            detailGameCollectionIds = sec.detailCollectionIds,
            collections = sec.collections,
            customEmulators = sec.customEmulators,
            installedPackages = sec.installedPackages,
            androidApps = sec.androidApps,
            appFolders = index.appFolderInfos,
            currentAndroidFolderApps = displayed.currentAndroidFolderApps,
            consolesFolderOpen = false,
            openedConsoleCategory = null,
            scanProgress = ops.scanProgress,
            scrapeProgress = ops.scrapeProgress,
            telemetry = ops.telemetry,
            availableRegions = displayed.availableRegions,
            rommState = effectiveRommState,
            displayedRommRoms = rommView.displayedRommRoms,
            availableRommRegions = rommView.availableRommRegions,
            matchedLocalGameByRomId = rommView.matchedLocalByRomId,
            raState = remote.raState,
            downloads = remote.downloads,
            activeActivityCount = activeDownloadsCount + activeScrapeCount,
            diagnosticLogs = ops.diagnosticLogs,
            isBackgroundDownloadActive = remote.isBackgroundWorkerActive || activeDownloadsCount > 0,
            detailRomVerification = aux.detailRomVerification,
            isVerifyingDetailRom = aux.isVerifyingDetailRom,
            isDefaultHomeLauncher = aux.systemPermissions.defaultHomeLauncher,
            systemPermissions = aux.systemPermissions,
            downloadSpeedHistory = aux.downloadSpeedHistory,
            emulatorScanResult = aux.emulatorScanResult,
            isScanningEmulators = aux.isScanningEmulators,
            steamGridDbTestStatus = aux.steamGridDbTestStatus,
            screenScraperTestStatus = aux.screenScraperTestStatus,
            isHydrated = true
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = InfinityUiState(
                topology = container.displayTopologyManager.topology.value,
                coordinator = container.dualScreenCoordinator.state.value,
                isDefaultHomeLauncher = _systemPermissions.value.defaultHomeLauncher,
                systemPermissions = _systemPermissions.value,
                downloadSpeedHistory = _downloadSpeedHistory.value,
                emulatorScanResult = container.emulatorScanResult.value,
                isScanningEmulators = container.isScanningEmulators.value,
                steamGridDbTestStatus = _steamGridDbTestStatus.value,
                screenScraperTestStatus = _screenScraperTestStatus.value
            )
        )

    // Side effects: permissions snapshot, dynamic accent color & event-driven live download throughput history
    init {
        refreshSystemPermissions()
        viewModelScope.launch {
            downloadManager.downloads
                .map { list -> list.any { it.statusEnum == DownloadStatus.DOWNLOADING } }
                .distinctUntilChanged()
                .collectLatest { hasActiveDownload ->
                    while (hasActiveDownload || _downloadSpeedHistory.value.any { it > 0L }) {
                        val activeSpeed = uiState.value.downloads
                            .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
                            .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }
                        val current = _downloadSpeedHistory.value
                        if (activeSpeed > 0L || current.any { it > 0L }) {
                            _downloadSpeedHistory.value = current.drop(1) + activeSpeed
                        } else {
                            break
                        }
                        kotlinx.coroutines.delay(500L)
                    }
                }
        }
        viewModelScope.launch {
            uiState
                .map { state ->
                    val activeSection = state.coordinator.activeSection
                    val onConsoleLevel1 = activeSection == FrontendSection.LOCAL_LIBRARY &&
                        state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                        state.coordinator.openedConsoleId == null
                    val artPath = when {
                        activeSection != FrontendSection.LOCAL_LIBRARY -> null
                        onConsoleLevel1 -> state.highlightedConsole?.previewCovers?.firstOrNull()
                        else -> state.selectedGame?.coverArtPath ?: state.selectedGame?.heroArtPath
                    }
                    Triple(activeSection, artPath, state.settings.dynamicAccentEnabled) to
                        state.settings.fixedAccentHex
                }
                .distinctUntilChanged()
                .collectLatest { (tuple, fixedHex) ->
                    val (activeSection, artPath, dynamicEnabled) = tuple
                    val (primaryArgb, secondaryArgb) = if (com.infinityfe.app.ui.theme.InfinityColors.isPerPageAuto(fixedHex)) {
                        val palette = com.infinityfe.app.ui.theme.InfinityColors.sectionPalette(activeSection)
                        palette.primaryArgb to palette.secondaryArgb
                    } else {
                        val customPrimary = DynamicPaletteExtractor.parseColorArgb(fixedHex)
                        val customSecondary = com.infinityfe.app.ui.theme.InfinityColors.complementarySecondaryArgb(fixedHex)
                        customPrimary to customSecondary
                    }
                    if (activeSection != FrontendSection.LOCAL_LIBRARY || !dynamicEnabled) {
                        coordinator.setAccentColors(
                            unifiedArgb = primaryArgb,
                            secondaryArgb = secondaryArgb,
                            backdropGlowArgb = primaryArgb
                        )
                        return@collectLatest
                    }
                    // Immediately apply page neon pair while softly updating Library box-art backdrop bloom
                    coordinator.setAccentColors(
                        unifiedArgb = primaryArgb,
                        secondaryArgb = secondaryArgb,
                        backdropGlowArgb = coordinator.state.value.dynamicAccentColorArgb
                    )
                    kotlinx.coroutines.delay(110L)
                    val backdropArgb = if (artPath.isNullOrBlank()) {
                        primaryArgb
                    } else {
                        DynamicPaletteExtractor.extractAccentArgb(
                            context = container.appContext,
                            imagePathOrUri = artPath,
                            fallbackHex = com.infinityfe.app.ui.theme.InfinityColors.DefaultAccentHex,
                            dynamicEnabled = true
                        )
                    }
                    coordinator.setAccentColors(
                        unifiedArgb = primaryArgb,
                        secondaryArgb = secondaryArgb,
                        backdropGlowArgb = backdropArgb
                    )
                }
        }
    }

    fun onTouchInput() {
        coordinator.setInputMode(InputMode.TOUCH)
    }

    fun onControllerInput() {
        coordinator.setInputMode(InputMode.CONTROLLER)
    }

    fun selectSection(section: FrontendSection) {
        val current = coordinator.state.value.activeSection
        if (section != current && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(
                if (section.ordinal >= current.ordinal) UiSoundKind.TAB_NEXT else UiSoundKind.TAB_PREV
            )
        }
        coordinator.selectSection(section)
    }

    fun cycleSection(delta: Int) {
        coordinator.cycleSection(delta)
    }

    fun setLocalLibraryViewMode(mode: LocalLibraryViewMode) {
        coordinator.setLocalLibraryViewMode(mode)
    }

    fun cycleLocalLibraryViewMode(delta: Int) {
        val modes = LocalLibraryViewMode.entries
        val current = uiState.value.coordinator.localLibraryViewMode
        val next = modes[(modes.indexOf(current) + delta).mod(modes.size)]
        coordinator.setLocalLibraryViewMode(next)
    }

    fun setConsoleBrandFilter(filterId: String?) {
        coordinator.setConsoleBrandFilter(filterId)
        val state = uiState.value
        val filteredTiles = if (filterId == null) {
            state.consoleTiles
        } else {
            state.consoleTiers.firstOrNull { it.tier.id == filterId }?.tiles.orEmpty()
        }
        val highlighted = state.highlightedConsole
        if (filteredTiles.isNotEmpty() && (highlighted == null || filteredTiles.none { it.id == highlighted.id })) {
            val target = filteredTiles.first()
            coordinator.highlightConsole(target.id, classifyBrandTier(target).id)
        }
    }

    fun cycleConsoleBrandFilter(delta: Int) {
        val state = uiState.value
        val filterIds = state.consoleTiers.filter { it.tiles.isNotEmpty() }.map { it.tier.id }
        val nextFilter = coordinator.cycleConsoleBrandFilter(filterIds, delta)
        val filteredTiles = if (nextFilter == null) {
            state.consoleTiles
        } else {
            state.consoleTiers.firstOrNull { it.tier.id == nextFilter }?.tiles.orEmpty()
        }
        val highlighted = state.highlightedConsole
        if (filteredTiles.isNotEmpty() && (highlighted == null || filteredTiles.none { it.id == highlighted.id })) {
            val target = filteredTiles.first()
            coordinator.highlightConsole(target.id, classifyBrandTier(target).id)
        }
    }

    fun setRommBrandFilter(filterId: String?) {
        coordinator.setRommBrandFilter(filterId)
        val state = uiState.value
        val filteredTiles = if (filterId == null) {
            state.rommConsoleTiers.flatMap { it.tiles }
        } else {
            state.rommConsoleTiers.firstOrNull { it.tier.id == filterId }?.tiles.orEmpty()
        }
        val curTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        if (filteredTiles.isNotEmpty() && (curTileId == null || filteredTiles.none { it.id == curTileId })) {
            val firstTile = filteredTiles.first()
            parseRommPlatformTileId(firstTile.id)?.let { pid ->
                rommRepo.highlightPlatform(pid, classifyBrandTier(firstTile).id)
            }
        }
    }

    fun cycleRommBrandFilter(delta: Int) {
        val state = uiState.value
        val filterIds = state.rommConsoleTiers.filter { it.tiles.isNotEmpty() }.map { it.tier.id }
        val nextFilter = coordinator.cycleRommBrandFilter(filterIds, delta)
        val filteredTiles = if (nextFilter == null) {
            state.rommConsoleTiers.flatMap { it.tiles }
        } else {
            state.rommConsoleTiers.firstOrNull { it.tier.id == nextFilter }?.tiles.orEmpty()
        }
        val curTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        if (filteredTiles.isNotEmpty() && (curTileId == null || filteredTiles.none { it.id == curTileId })) {
            val firstTile = filteredTiles.first()
            parseRommPlatformTileId(firstTile.id)?.let { pid ->
                rommRepo.highlightPlatform(pid, classifyBrandTier(firstTile).id)
            }
        }
    }

    fun setConsoleBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        coordinator.setConsoleBrowseLayoutMode(mode)
    }

    fun cycleConsoleBrowseLayoutMode(delta: Int = 1) {
        coordinator.cycleConsoleBrowseLayoutMode(delta)
    }

    fun setGameBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        coordinator.setGameBrowseLayoutMode(mode)
    }

    fun cycleGameBrowseLayoutMode(delta: Int = 1) {
        coordinator.cycleGameBrowseLayoutMode(delta)
    }

    fun jumpLocalLibraryCarouselGroup(delta: Int) {
        cycleConsoleBrandFilter(delta)
    }

    fun moveLocalLibraryCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val tiles = com.infinityfe.app.ui.components.orderFlatCoverflowTiles(
            tiers = state.consoleTiers,
            activeBrandFilterId = state.coordinator.consoleBrandFilterId
        )
        if (tiles.isEmpty()) return
        val curIdx = tiles.indexOfFirst { it.id == state.highlightedConsole?.id }.coerceAtLeast(0)
        val layoutMode = state.coordinator.consoleBrowseLayoutMode
        val nextIdx = when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID ->
                com.infinityfe.app.ui.components.stepLockedGridIndex(
                    currentIndex = curIdx,
                    itemCount = tiles.size,
                    deltaCol = deltaX,
                    deltaRow = 0,
                    columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                )
            GameBrowseLayoutMode.COVERFLOW_3D ->
                if (com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap(tiles.size)) {
                    (curIdx + deltaX).mod(tiles.size)
                } else {
                    (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
                }
            GameBrowseLayoutMode.COMPACT_LIST ->
                (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
        }
        if (nextIdx == curIdx) return
        val next = tiles[nextIdx]
        coordinator.highlightConsole(next.id, classifyBrandTier(next).id)
    }

    fun moveLocalLibraryCarouselTier(deltaTier: Int) {
        cycleConsoleBrandFilter(deltaTier)
    }

    fun moveLocalLibraryConsoleGridVertical(deltaRow: Int, columns: Int) {
        val state = uiState.value
        val tiles = com.infinityfe.app.ui.components.orderFlatCoverflowTiles(
            tiers = state.consoleTiers,
            activeBrandFilterId = state.coordinator.consoleBrandFilterId
        )
        if (tiles.isEmpty()) return
        val safeCols = columns.coerceAtLeast(1)
        val curIdx = tiles.indexOfFirst { it.id == state.highlightedConsole?.id }.coerceAtLeast(0)
        val nextIdx = if (safeCols > 1) {
            com.infinityfe.app.ui.components.stepLockedGridIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                deltaCol = 0,
                deltaRow = deltaRow,
                columns = safeCols
            )
        } else {
            com.infinityfe.app.ui.components.stepLockedListIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                delta = deltaRow
            )
        }
        val next = tiles[nextIdx]
        coordinator.highlightConsole(next.id, classifyBrandTier(next).id)
    }

    fun moveRommCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val tiles = com.infinityfe.app.ui.components.orderFlatCoverflowTiles(
            tiers = state.rommConsoleTiers,
            activeBrandFilterId = state.coordinator.rommBrandFilterId
        )
        if (tiles.isEmpty()) return
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val curIdx = tiles.indexOfFirst { it.id == currentTileId }.coerceAtLeast(0)
        val layoutMode = state.coordinator.consoleBrowseLayoutMode
        val nextIdx = when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID ->
                com.infinityfe.app.ui.components.stepLockedGridIndex(
                    currentIndex = curIdx,
                    itemCount = tiles.size,
                    deltaCol = deltaX,
                    deltaRow = 0,
                    columns = com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
                )
            GameBrowseLayoutMode.COVERFLOW_3D ->
                if (com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap(tiles.size)) {
                    (curIdx + deltaX).mod(tiles.size)
                } else {
                    (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
                }
            GameBrowseLayoutMode.COMPACT_LIST ->
                (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
        }
        if (nextIdx == curIdx) return
        val next = tiles[nextIdx]
        parseRommPlatformTileId(next.id)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, classifyBrandTier(next).id)
        }
    }

    fun moveRommCarouselTier(deltaTier: Int) {
        cycleRommBrandFilter(deltaTier)
    }

    fun moveRommConsoleGridVertical(deltaRow: Int, columns: Int) {
        val state = uiState.value
        val tiles = com.infinityfe.app.ui.components.orderFlatCoverflowTiles(
            tiers = state.rommConsoleTiers,
            activeBrandFilterId = state.coordinator.rommBrandFilterId
        )
        if (tiles.isEmpty()) return
        val safeCols = columns.coerceAtLeast(1)
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val curIdx = tiles.indexOfFirst { it.id == currentTileId }.coerceAtLeast(0)
        val nextIdx = if (safeCols > 1) {
            com.infinityfe.app.ui.components.stepLockedGridIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                deltaCol = 0,
                deltaRow = deltaRow,
                columns = safeCols
            )
        } else {
            com.infinityfe.app.ui.components.stepLockedListIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                delta = deltaRow
            )
        }
        val next = tiles[nextIdx]
        parseRommPlatformTileId(next.id)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, classifyBrandTier(next).id)
        }
    }

    fun jumpRommCarouselTier(deltaTier: Int) {
        cycleRommBrandFilter(deltaTier)
    }

    fun cycleOpenedLibraryFolder(delta: Int) {
        val state = uiState.value
        val tiles = state.consoleTiles
        if (tiles.isEmpty()) return
        val currentId = state.coordinator.openedConsoleId ?: state.highlightedConsole?.id
        val idx = tiles.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = tiles[(idx + delta).mod(tiles.size)]
        coordinator.openConsole(next.id, classifyBrandTier(next).id)
    }

    fun setAndroidAppTab(tab: AndroidAppFilterTab) {
        coordinator.setAndroidAppTab(tab)
    }

    fun setAndroidAppSearchQuery(query: String) {
        coordinator.setAndroidAppSearchQuery(query)
    }

    fun selectAndroidApp(packageName: String?) {
        coordinator.selectAndroidAppPackage(packageName)
    }

    fun setSettingsDetailItemCount(count: Int) {
        coordinator.setSettingsDetailItemCount(count)
    }

    fun highlightConsole(consoleId: String?) {
        val current = coordinator.state.value.highlightedConsoleId
        if (consoleId != null && consoleId != current && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.MOVE)
        }
        val tile = consoleId?.let { id -> uiState.value.consoleTiles.firstOrNull { it.id == id } }
        coordinator.highlightConsole(consoleId, tile?.let { classifyBrandTier(it).id })
    }

    fun openConsole(consoleId: String) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
        }
        val tile = uiState.value.consoleTiles.firstOrNull { it.id == consoleId }
        coordinator.openConsole(consoleId, tile?.let { classifyBrandTier(it).id })
    }

    fun closeOpenedConsole() {
        if (coordinator.state.value.openedConsoleId != null && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        coordinator.closeOpenedConsole()
    }

    fun selectPlatform(platformId: String) {
        coordinator.selectPlatform(platformId)
    }

    fun selectGame(gameId: Long?) {
        if (gameId != null && gameId != coordinator.state.value.selectedGameId &&
            coordinator.state.value.inputMode == InputMode.TOUCH
        ) {
            InfinityAudioBridge.playUiSound(UiSoundKind.MOVE)
        }
        coordinator.selectGame(gameId)
    }

    fun selectCollection(collectionId: Long?) {
        coordinator.selectCollection(collectionId)
    }

    fun cyclePlatform(delta: Int) {
        val state = uiState.value
        val tiles = state.consoleTiles.filter { it.kind == ConsoleTileKind.ROM_PLATFORM }
        if (tiles.isEmpty()) return
        val currentId = state.coordinator.openedConsoleId ?: state.coordinator.selectedPlatformId
        val idx = tiles.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = tiles[(idx + delta).mod(tiles.size)]
        val tierId = classifyBrandTier(next).id
        if (state.coordinator.openedConsoleId != null) {
            coordinator.openConsole(next.id, tierId)
        } else {
            coordinator.highlightConsole(next.id, tierId)
        }
    }

    fun moveConsoleSelection(deltaX: Int, deltaY: Int, columns: Int) {
        if (deltaY != 0) {
            moveLocalLibraryCarouselTier(if (deltaY > 0) 1 else -1)
        } else if (deltaX != 0) {
            moveLocalLibraryCarouselHorizontal(deltaX)
        }
    }

    fun moveGameSelection(deltaX: Int, deltaY: Int, columns: Int) {
        val state = uiState.value
        val games = state.displayedGames
        if (games.isEmpty()) return
        val currentId = state.selectedGame?.id
        val currentIdx = games.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val wrapCircularly = deltaY == 0 &&
            state.coordinator.gameBrowseLayoutMode == GameBrowseLayoutMode.COVERFLOW_3D &&
            com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap(games.size)
        val nextIdx = when {
            wrapCircularly -> (currentIdx + deltaX).mod(games.size)
            state.coordinator.gameBrowseLayoutMode == GameBrowseLayoutMode.POSTER_GRID ->
                com.infinityfe.app.ui.components.stepLockedGridIndex(
                    currentIndex = currentIdx,
                    itemCount = games.size,
                    deltaCol = deltaX,
                    deltaRow = deltaY,
                    columns = columns.coerceAtLeast(1)
                )
            else ->
                com.infinityfe.app.ui.components.stepLockedListIndex(
                    currentIndex = currentIdx,
                    itemCount = games.size,
                    delta = deltaX + deltaY
                )
        }
        if (nextIdx != currentIdx) {
            coordinator.selectGame(games[nextIdx].id)
        }
    }

    fun handleCompanionGamepadAction(action: GamepadAction): Boolean =
        handleCompanionGamepadActionImpl(action)

    fun openSearchFromController(): Boolean =
        openSearchFromControllerImpl()

    @Suppress("UNUSED_PARAMETER")
    fun handleGamepadAction(action: GamepadAction, gridColumns: Int = 4): Boolean {
        when (action) {
            GamepadAction.UP,
            GamepadAction.DOWN,
            GamepadAction.LEFT,
            GamepadAction.RIGHT,
            GamepadAction.PREV_PLATFORM,
            GamepadAction.NEXT_PLATFORM,
            GamepadAction.PREV_SECTION,
            GamepadAction.NEXT_SECTION -> UserInteractionThrottle.markNavigationBurst()
            else -> Unit
        }
        return handleGamepadActionImpl(action)
    }

    fun setSearchQuery(query: String) {
        val coord = uiState.value.coordinator
        if (query.isNotBlank() &&
            coord.activeSection == FrontendSection.LOCAL_LIBRARY &&
            coord.openedConsoleId == null
        ) {
            openConsole(ALL_GAMES_FOLDER_ID)
        }
        coordinator.setSearchQuery(query)
    }
    fun setSortOrder(order: GameSortOrder) = coordinator.setSortOrder(order)
    fun cycleSortOrder() = coordinator.cycleSortOrder()
    fun toggleAndroidAppSortOrder() = coordinator.toggleAndroidAppSortOrder()
    fun setFilterRegion(region: String?) = coordinator.setFilterRegion(region)
    fun toggleFilterFavorites() = coordinator.toggleFilterFavorites()

    fun openDetails(gameId: Long) {
        coordinator.openDetailModal(gameId)
        verifyRomJob?.cancel()
        _detailRomVerification.value = null
        _isVerifyingDetailRom.value = false
        val game = uiState.value.allGames.firstOrNull { it.id == gameId } ?: return
        verifyRomJob = viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                RomVerifier.checkQuickAccess(container.appContext, game)
            }
            if (uiState.value.coordinator.detailModalGameId == gameId) {
                _detailRomVerification.value = report
            }
        }
    }

    fun closeDetails() {
        verifyRomJob?.cancel()
        verifyRomJob = null
        _detailRomVerification.value = null
        _isVerifyingDetailRom.value = false
        coordinator.closeEmulatorPicker()
        coordinator.closeDetailModal()
    }

    fun verifyDetailGameRom() {
        val game = uiState.value.detailGame ?: return
        if (_isVerifyingDetailRom.value) return
        verifyRomJob?.cancel()
        _isVerifyingDetailRom.value = true
        coordinator.postStatus("Verifying ROM integrity for ${game.title}...")
        verifyRomJob = viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) {
                    RomVerifier.verifyWithChecksums(container.appContext, game)
                }
                if (uiState.value.coordinator.detailModalGameId == game.id) {
                    _detailRomVerification.value = report
                }
                container.diagnosticsLogStore.info(
                    category = LogCategory.SCAN,
                    tag = "RomVerify",
                    message = "${game.title}: ${report.status.label} (${report.message})"
                )
                coordinator.postStatus(report.message)
            } finally {
                _isVerifyingDetailRom.value = false
            }
        }
    }

    fun dismissLaunchFallback() {
        coordinator.closeLaunchFallback()
    }

    fun executeLaunchFallbackAction(action: FallbackDialogAction) {
        val fallback = uiState.value.coordinator.launchFallback
        when (action) {
            is LaunchWithProfileAction -> {
                val game = uiState.value.allGames.firstOrNull { it.id == (fallback?.gameId ?: -1L) }
                coordinator.closeLaunchFallback()
                if (game != null) {
                    launchGame(game, explicitProfileOverride = action.candidate.profile)
                }
            }
            is OpenStoreForPackageAction -> {
                val state = uiState.value
                val targetDisplayId = activeUiDisplayId(state)
                val (launchCtx, _) = container.resolveLaunchContext(preferredDisplayId = targetDisplayId)
                coordinator.setSecondaryExternalActivityOpen(true)
                val opened = container.emulatorLauncher.openStoreOrWebForPackage(
                    context = launchCtx,
                    packageName = action.packageName,
                    targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
                )
                if (!opened) {
                    coordinator.setSecondaryExternalActivityOpen(false)
                    coordinator.postStatus("Unable to open store listing for ${action.packageName}")
                }
            }
            is OpenStorageSettingsAction -> {
                coordinator.closeLaunchFallback()
                coordinator.selectSection(FrontendSection.SETTINGS)
                coordinator.selectSettingsCategory(SettingsCategory.LIBRARY)
            }
            is OpenGameDetailsAction -> {
                coordinator.closeLaunchFallback()
                openDetails(action.gameId)
            }
            is DismissFallbackAction -> {
                coordinator.closeLaunchFallback()
            }
        }
    }

    fun resolveEmulator(game: GameEntity, platform: PlatformEntity): ResolvedEmulator? {
        return container.emulatorLauncher.resolveEmulatorForGame(
            game = game,
            platform = platform,
            customEmulators = uiState.value.customEmulators,
            installedPackages = uiState.value.installedPackages,
            detectedCoreProfileIds = uiState.value.emulatorScanResult.detectedCoreProfileIds
        )
    }

    private fun resolveTargetEmulator(
        state: InfinityUiState,
        game: GameEntity,
        platform: PlatformEntity,
        explicitProfileOverride: EmulatorProfile?
    ): ResolvedEmulator? {
        return explicitProfileOverride?.let { overrideProfile ->
            val matchedPkg = overrideProfile.allCandidatePackages().firstOrNull { it in state.installedPackages }
            ResolvedEmulator(
                profile = overrideProfile,
                installedPackageName = matchedPkg,
                isInstalled = matchedPkg != null
            )
        } ?: container.emulatorLauncher.resolveEmulatorForGame(
            game = game,
            platform = platform,
            customEmulators = state.customEmulators,
            installedPackages = state.installedPackages,
            detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds
        )
    }

    fun dismissGameSwitchPrompt() {
        coordinator.closeGameSwitchPrompt()
    }

    fun executeGameSwitchPromptAction(index: Int = uiState.value.coordinator.gameSwitchPromptFocusIndex) {
        val prompt = uiState.value.coordinator.gameSwitchPrompt ?: return
        when (index) {
            0 -> {
                coordinator.closeGameSwitchPrompt()
                val overrideProfile = prompt.explicitProfileOverrideId?.let { id ->
                    EmulatorCatalog.findById(id, uiState.value.customEmulators)
                }
                val nextGame = uiState.value.allGames.firstOrNull { it.id == prompt.nextGameId }
                if (nextGame != null) {
                    switchAndLaunchNewGame(
                        previous = prompt.suspendedSession,
                        nextGame = nextGame,
                        explicitProfileOverride = overrideProfile
                    )
                } else {
                    viewModelScope.launch {
                        val loaded = libraryRepo.getGameById(prompt.nextGameId) ?: return@launch
                        switchAndLaunchNewGame(
                            previous = prompt.suspendedSession,
                            nextGame = loaded,
                            explicitProfileOverride = overrideProfile
                        )
                    }
                }
            }
            1 -> {
                coordinator.closeGameSwitchPrompt()
                resumeSuspendedGameSession(prompt.suspendedSession)
            }
            else -> {
                coordinator.closeGameSwitchPrompt()
            }
        }
    }

    fun launchGame(game: GameEntity, explicitProfileOverride: EmulatorProfile? = null) {
        val state = uiState.value
        val platform = state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform ?: return
        val resolved = resolveTargetEmulator(state, game, platform, explicitProfileOverride)
        val targetPackage = resolved?.installedPackageName
        if (resolved == null || !resolved.isInstalled || targetPackage == null ||
            (game.romPath.isNullOrBlank() && game.romUri.isNullOrBlank())
        ) {
            performDirectGameLaunch(
                game = game,
                explicitProfileOverride = explicitProfileOverride,
                resumeExistingSession = false
            )
            return
        }

        val suspended = coordinator.state.value.suspendedSession
        val exited = suspended != null && (
            suspended.packageName !in state.installedPackages ||
                container.emulatorLauncher.hasPackageExitedSince(
                    context = container.appContext,
                    packageName = suspended.packageName,
                    sinceWallMs = suspended.launchedAtWallMs,
                    hasUsageStatsPermission = state.systemPermissions.usageStatsAccess
                )
            )
        if (exited) {
            coordinator.setSuspendedSession(null)
        }

        when (
            resolveSuspendedLaunchDecision(
                suspended = suspended,
                hasSuspendedPackageExited = exited,
                targetGameId = game.id,
                targetProfileId = resolved.profile.id,
                confirmGameSwitchEnabled = state.settings.confirmGameSwitch
            )
        ) {
            SuspendedLaunchDecision.COLD_LAUNCH -> {
                performDirectGameLaunch(
                    game = game,
                    explicitProfileOverride = explicitProfileOverride,
                    resumeExistingSession = false
                )
            }
            SuspendedLaunchDecision.RESUME_SAME_GAME -> {
                resumeSuspendedGameSession(
                    suspended = suspended!!,
                    fallbackGame = game,
                    explicitProfileOverride = explicitProfileOverride
                )
            }
            SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH -> {
                coordinator.openGameSwitchPrompt(
                    GameSwitchPromptState(
                        suspendedSession = suspended!!,
                        nextGameId = game.id,
                        nextGameTitle = game.title,
                        nextPlatformId = platform.id,
                        nextPlatformName = platform.displayName,
                        nextEmulatorName = resolved.profile.name,
                        explicitProfileOverrideId = explicitProfileOverride?.id
                    )
                )
            }
            SuspendedLaunchDecision.IMMEDIATE_SWITCH -> {
                switchAndLaunchNewGame(
                    previous = suspended!!,
                    nextGame = game,
                    explicitProfileOverride = explicitProfileOverride
                )
            }
        }
    }

    private fun switchAndLaunchNewGame(
        previous: SuspendedEmulatorSession,
        nextGame: GameEntity,
        explicitProfileOverride: EmulatorProfile?
    ) {
        val state = uiState.value
        val platform = state.platforms.firstOrNull { it.platform.id == nextGame.platformId }?.platform ?: return
        val nextResolved = resolveTargetEmulator(state, nextGame, platform, explicitProfileOverride)
        val nextIsRetroArch = nextResolved?.profile?.uriMode == LaunchUriMode.RETROARCH_CORE
        val packagesToKill = buildSet {
            if (previous.packageName.isNotBlank()) add(previous.packageName)
            if (previous.isRetroArch || nextIsRetroArch) {
                addAll(EmulatorLauncher.RETROARCH_PACKAGES)
            }
        }
        coordinator.setSuspendedSession(null)
        viewModelScope.launch {
            if (packagesToKill.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    container.emulatorLauncher.killBackgroundEmulatorPackages(
                        context = container.appContext,
                        packageNames = packagesToKill
                    )
                    delay(140L)
                }
            }
            if (previous.isRetroArch && nextIsRetroArch) {
                pendingRetroArchSwitchRetry = PendingRetroArchSwitchRetry(
                    gameId = nextGame.id,
                    explicitProfileOverrideId = explicitProfileOverride?.id,
                    launchedAtElapsedMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
                )
            } else {
                pendingRetroArchSwitchRetry = null
            }
            performDirectGameLaunch(
                game = nextGame,
                explicitProfileOverride = explicitProfileOverride,
                resumeExistingSession = false
            )
        }
    }

    private fun resumeSuspendedGameSession(
        suspended: SuspendedEmulatorSession,
        fallbackGame: GameEntity? = null,
        explicitProfileOverride: EmulatorProfile? = null
    ) {
        val state = uiState.value
        val resolvedOverride = explicitProfileOverride
            ?: suspended.profileId.takeIf { it.isNotBlank() }?.let { id ->
                EmulatorCatalog.findById(id, state.customEmulators)
            }
        val game = fallbackGame ?: state.allGames.firstOrNull { it.id == suspended.gameId }
        if (game == null) {
            viewModelScope.launch {
                val loaded = libraryRepo.getGameById(suspended.gameId) ?: return@launch
                resumeSuspendedGameSession(
                    suspended = suspended,
                    fallbackGame = loaded,
                    explicitProfileOverride = resolvedOverride
                )
            }
            return
        }
        val platform = state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        if (!suspended.isRetroArch && suspended.packageName.isNotBlank() && platform != null) {
            val primaryDisplayId = state.topology.primaryDisplay?.id
            val (launchCtx, hostDisplayId) = container.resolveLaunchContext(preferredDisplayId = primaryDisplayId)
            val broughtToFront = container.emulatorLauncher.bringRunningPackageToFront(
                context = launchCtx,
                packageName = suspended.packageName,
                targetDisplayId = if (state.isDualScreenActive) primaryDisplayId else null,
                hostDisplayId = hostDisplayId
            )
            if (broughtToFront) {
                InfinityAudioBridge.onGameLaunching()
                container.onExternalGameLaunched()
                coordinator.closeLaunchFallback()
                val nowWall = System.currentTimeMillis()
                val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(nowWall)
                coordinator.setSuspendedSession(
                    suspended.copy(
                        launchedAtWallMs = nowWall,
                        launchedAtElapsedMs = nowElapsed
                    )
                )
                viewModelScope.launch(Dispatchers.IO) {
                    container.playtimeSessionTracker.startSession(
                        gameId = game.id,
                        title = game.title,
                        platformId = platform.id,
                        emulatorName = suspended.emulatorName
                    )
                }
                coordinator.startGameSession(
                    gameId = game.id,
                    title = game.title,
                    platformId = platform.id,
                    platformName = platform.displayName,
                    coverArtPath = game.coverArtPath,
                    heroArtPath = game.heroArtPath,
                    notes = game.notes,
                    emulatorName = suspended.emulatorName,
                    emulatorUsesDualScreen = suspended.emulatorUsesDualScreen,
                    companionEnabled = state.settings.companionEnabled,
                    autoYieldDualScreenEmulators = state.settings.autoYieldDualScreenEmulators,
                    initialBlackout = state.settings.companionDimOled
                )
                return
            }
        }
        performDirectGameLaunch(
            game = game,
            explicitProfileOverride = resolvedOverride,
            resumeExistingSession = true
        )
    }

    fun onHostResumedCheckRetroArchSwitchBounce() {
        val pending = pendingRetroArchSwitchRetry ?: return
        pendingRetroArchSwitchRetry = null
        val elapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L) - pending.launchedAtElapsedMs
        if (elapsed !in 40L..1600L) return
        viewModelScope.launch {
            delay(160L)
            val latestState = uiState.value
            if (coordinator.state.value.activeSession != null) return@launch
            val game = latestState.allGames.firstOrNull { it.id == pending.gameId }
                ?: libraryRepo.getGameById(pending.gameId)
                ?: return@launch
            val overrideProfile = pending.explicitProfileOverrideId?.let { id ->
                EmulatorCatalog.findById(id, latestState.customEmulators)
            }
            performDirectGameLaunch(
                game = game,
                explicitProfileOverride = overrideProfile,
                resumeExistingSession = false
            )
        }
    }

    private fun performDirectGameLaunch(
        game: GameEntity,
        explicitProfileOverride: EmulatorProfile?,
        resumeExistingSession: Boolean
    ) {
        val state = uiState.value
        val platform = state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform ?: return
        val primaryDisplayId = state.topology.primaryDisplay?.id
        val (launchCtx, hostDisplayId) = container.resolveLaunchContext(preferredDisplayId = primaryDisplayId)

        val result = container.emulatorLauncher.launchGame(
            context = launchCtx,
            game = game,
            platform = platform,
            customEmulators = state.customEmulators,
            targetDisplayId = if (state.isDualScreenActive) primaryDisplayId else null,
            hostDisplayId = hostDisplayId,
            explicitProfileOverride = explicitProfileOverride,
            detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds,
            resumeExistingSession = resumeExistingSession
        )

        when (result) {
            is LaunchResult.Success -> {
                InfinityAudioBridge.onGameLaunching()
                container.onExternalGameLaunched()
                coordinator.closeLaunchFallback()
                val pkg = result.packageName.orEmpty()
                if (pkg.isNotBlank()) {
                    val nowWall = System.currentTimeMillis()
                    val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(nowWall)
                    coordinator.setSuspendedSession(
                        SuspendedEmulatorSession(
                            gameId = game.id,
                            gameTitle = game.title,
                            platformId = platform.id,
                            platformName = platform.displayName,
                            profileId = result.profileId,
                            emulatorName = result.emulatorName,
                            packageName = pkg,
                            isRetroArch = result.isRetroArch,
                            corePath = result.corePath,
                            emulatorUsesDualScreen = result.emulatorUsesDualScreen,
                            launchedAtWallMs = nowWall,
                            launchedAtElapsedMs = nowElapsed
                        )
                    )
                }
                viewModelScope.launch {
                    libraryRepo.recordGameLaunch(game.id)
                }
                viewModelScope.launch(Dispatchers.IO) {
                    container.playtimeSessionTracker.startSession(
                        gameId = game.id,
                        title = game.title,
                        platformId = platform.id,
                        emulatorName = result.emulatorName
                    )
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
                pendingRetroArchSwitchRetry = null
                val fallbackCandidates = container.emulatorLauncher.buildFallbackCandidates(
                    platform = platform,
                    customEmulators = state.customEmulators,
                    installedPackages = state.installedPackages,
                    excludeProfileId = explicitProfileOverride?.id
                )
                val compatible = EmulatorCatalog.profilesForPlatform(platform.id, state.customEmulators)
                val missingName = result.missingPackage?.let { pkg ->
                    compatible.firstOrNull { pkg in it.allCandidatePackages() }?.name
                }
                coordinator.openLaunchFallback(
                    LaunchFallbackState(
                        gameId = game.id,
                        gameTitle = game.title,
                        platformId = platform.id,
                        platformName = platform.displayName,
                        failureKind = result.kind,
                        failureReason = result.reason,
                        missingPackage = result.missingPackage,
                        missingEmulatorName = missingName,
                        fallbackCandidates = fallbackCandidates,
                        romVerification = state.detailRomVerification?.takeIf { state.detailGame?.id == game.id }
                    )
                )
            }
        }
    }

    fun toggleActiveSessionPaused() {
        val updated = coordinator.toggleActiveSessionPaused() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            container.playtimeSessionTracker.saveSessionSnapshot(updated)
        }
    }

    fun recordActiveSessionHeartbeat() {
        val updated = coordinator.recordActiveSessionHeartbeat() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            container.playtimeSessionTracker.recordHeartbeat(updated)
        }
    }

    fun endActiveSession() {
        val completed = coordinator.endGameSession() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            container.playtimeSessionTracker.clearSession()
            if (PlaytimePolicy.isRecordable(completed.elapsedSeconds)) {
                container.playtimeSessionTracker.recordDailyPlaytime(completed.elapsedSeconds)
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
            val bytes = runCatching {
                container.appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.takeIf { it.isNotEmpty() }

            if (bytes == null) {
                coordinator.postStatus("Unable to read selected image")
                return@launch
            }

            val mime = container.appContext.contentResolver.getType(uri).orEmpty().lowercase()
            val ext = when {
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                mime.contains("webp") -> "webp"
                else -> "png"
            }
            val bucket = when (kind) {
                "cover" -> "covers"
                "hero" -> "fanart"
                else -> "marquees"
            }
            val romStem = File(game.fileName).nameWithoutExtension.ifBlank { game.title }
            val esdeFolder = uiState.value.platforms
                .firstOrNull { it.platform.id == game.platformId }
                ?.platform
                ?.primaryEsdeFolder()
                ?: game.platformId
            val savedPath = container.metadataScraperManager.saveArtworkBytes(
                platformId = esdeFolder,
                mediaBucket = bucket,
                romStem = romStem,
                gameId = game.id,
                fallbackKind = "custom_$kind",
                ext = ext,
                bytes = bytes,
                settings = uiState.value.settings
            )

            if (savedPath != null) {
                when (kind) {
                    "cover" -> libraryRepo.updateGameArtwork(gameId, coverPath = savedPath)
                    "hero" -> libraryRepo.updateGameArtwork(gameId, heroPath = savedPath)
                    "logo" -> libraryRepo.updateGameArtwork(gameId, logoPath = savedPath)
                }
                coordinator.postStatus("Updated $kind artwork")
            } else {
                coordinator.postStatus("Unable to save selected image")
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
        container.metadataScraperManager.enqueueBatchScrape(onlyMissingCover)
        coordinator.postStatus("Scheduled background media scrape")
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
            container.refreshInstalledPackagesAndApps(force = true)
        }
    }

    fun openAppDrawer(
        controllerFocused: Boolean = false,
        assignDockSlot: Int? = null,
        showOnPrimaryTop: Boolean = false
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

    fun closeAppDrawer() {
        if (coordinator.state.value.isAppDrawerOpen && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        coordinator.closeAppDrawer()
    }

    fun toggleAppDrawer(controllerFocused: Boolean = false) {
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

    fun setAppDrawerSearchQuery(query: String) {
        coordinator.setAppDrawerSearchQuery(query)
    }

    fun selectAppDrawerPackage(packageName: String?) {
        coordinator.selectAppDrawerPackage(packageName)
    }

    fun openAppDrawerActionMenu(packageName: String, slotIndex: Int? = null) {
        coordinator.openAppDrawerActionMenu(packageName = packageName, slotIndex = slotIndex)
    }

    fun closeAppDrawerActionMenu() {
        coordinator.closeAppDrawerActionMenu()
    }

    fun setBottomDockEnabled(enabled: Boolean) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(2)
        }
        if (!enabled) {
            coordinator.setBottomDockEditMode(false)
        }
        viewModelScope.launch { settingsRepo.setBottomDockEnabled(enabled) }
    }

    fun setAutoHideBottomDock(enabled: Boolean) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(2)
        }
        viewModelScope.launch { settingsRepo.setAutoHideBottomDock(enabled) }
    }

    fun setBottomDockSlotCount(count: Int) {
        val safe = normalizeBottomDockSlotCount(count)
        viewModelScope.launch {
            settingsRepo.setBottomDockSlotCount(safe)
        }
    }

    fun swapBottomDockSlots(fromIndex: Int, toIndex: Int) {
        val maxSlots = uiState.value.settings.bottomDockSlotCount.coerceIn(
            MIN_BOTTOM_DOCK_SLOT_COUNT,
            MAX_BOTTOM_DOCK_SLOT_COUNT
        )
        if (fromIndex == toIndex || fromIndex !in 0 until maxSlots || toIndex !in 0 until maxSlots) return
        viewModelScope.launch {
            settingsRepo.swapBottomDockSlots(fromIndex, toIndex)
        }
    }

    fun setBottomDockEditMode(enabled: Boolean) {
        coordinator.setBottomDockEditMode(enabled)
    }

    fun setBottomDockSlot(slotIndex: Int, packageName: String?) {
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

    fun clearAllBottomDockSlots() {
        viewModelScope.launch {
            settingsRepo.setBottomDockPackages(List(MAX_BOTTOM_DOCK_SLOT_COUNT) { "" })
            coordinator.postStatus("Cleared all Bottom Dock shortcuts")
        }
    }

    fun launchAndroidAppSmart(packageName: String, explicitOnBottom: Boolean? = null) {
        val app = uiState.value.androidApps.firstOrNull { it.packageName == packageName }
        val onBottom = if (app != null) {
            resolveAppLaunchOnBottomScreen(app, explicitOnBottom)
        } else {
            explicitOnBottom ?: false
        }
        coordinator.closeAppDrawer()
        launchAndroidApp(packageName = packageName, onBottomScreen = onBottom)
    }

    fun launchAndroidApp(packageName: String, onBottomScreen: Boolean) {
        val state = uiState.value
        val hostId = state.topology.primaryDisplay?.id ?: 0
        val secondaryTargetId = resolveTargetSecondaryDisplay(state.topology, hostId)?.id
            ?: state.topology.secondaryDisplay?.id
        val targetDisplayId = when {
            !state.isDualScreenActive -> null
            onBottomScreen -> secondaryTargetId
            else -> hostId
        }
        val (launchCtx, activeHostDisplayId) = container.resolveLaunchContext(
            preferredDisplayId = if (onBottomScreen) null else hostId
        )
        if (onBottomScreen && state.isDualScreenActive && secondaryTargetId != null) {
            coordinator.markUserDismissedSecondary(true)
        }
        val launched = container.emulatorLauncher.launchAndroidApp(
            context = launchCtx,
            packageName = packageName,
            targetDisplayId = targetDisplayId,
            hostDisplayId = activeHostDisplayId
        )
        if (launched) {
            InfinityAudioBridge.onGameLaunching()
            if (!onBottomScreen) {
                container.onExternalGameLaunched()
                coordinator.markExternalLaunchHandoff()
            }
            viewModelScope.launch { appsRepo.recordLaunch(packageName) }
        } else {
            coordinator.postStatus("Unable to launch $packageName")
        }
    }

    fun executeAppQuickAction(app: AndroidAppInfo, action: AppQuickActionItem) {
        when (action.id) {
            "launch_top" -> {
                coordinator.closeAppDrawerActionMenu()
                launchAndroidAppSmart(app.packageName, explicitOnBottom = false)
            }
            "launch_bottom" -> {
                coordinator.closeAppDrawerActionMenu()
                launchAndroidAppSmart(app.packageName, explicitOnBottom = true)
            }
            "cycle_default" -> {
                val nextMode = when (app.preferredDisplayMode.uppercase()) {
                    "AUTO" -> "TOP"
                    "TOP" -> "BOTTOM"
                    else -> "AUTO"
                }
                setAppPreferredDisplayMode(app.packageName, nextMode)
                coordinator.postStatus("${app.label} default: $nextMode")
            }
            "toggle_favorite" -> {
                toggleAppFavorite(app.packageName)
            }
            "replace_dock_slot" -> {
                val slot = action.slotIndex ?: 0
                coordinator.openAppDrawer(
                    controllerFocused = coordinator.state.value.inputMode == InputMode.CONTROLLER,
                    assignDockSlot = slot,
                    showOnPrimaryTop = coordinator.state.value.appDrawerOnPrimaryTop
                )
            }
            "clear_dock_slot" -> {
                val slot = action.slotIndex ?: return
                setBottomDockSlot(slot, null)
                coordinator.closeAppDrawerActionMenu()
            }
            "pin_next_dock_slot" -> {
                val slot = action.slotIndex ?: 0
                setBottomDockSlot(slot, app.packageName)
                coordinator.closeAppDrawerActionMenu()
            }
            "close" -> {
                coordinator.closeAppDrawerActionMenu()
            }
        }
    }

    fun onHomeButtonPressed() {
        pendingRetroArchSwitchRetry = null
        container.displayTopologyManager.refresh()
        endActiveSession()
        coordinator.handleHomeIntentReset()
    }

    fun toggleAppFavorite(packageName: String) {
        viewModelScope.launch { appsRepo.toggleFavorite(packageName) }
    }

    fun toggleAppHidden(packageName: String) {
        viewModelScope.launch { appsRepo.toggleHidden(packageName) }
    }

    fun setAppPinnedGame(packageName: String, pinned: Boolean) {
        viewModelScope.launch { appsRepo.setPinnedGame(packageName, pinned) }
    }

    fun createAppFolder(name: String, accentHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            appsRepo.createFolder(name, accentHex)
            coordinator.postStatus("Created folder \"${name.trim()}\"")
        }
    }

    fun renameAppFolder(folderId: Long, name: String, accentHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            appsRepo.renameFolder(folderId, name, accentHex)
        }
    }

    fun deleteAppFolder(folderId: Long) {
        viewModelScope.launch {
            appsRepo.deleteFolder(folderId)
            if (coordinator.state.value.openedConsoleId == customFolderTileId(folderId)) {
                coordinator.closeOpenedConsole()
            }
            coordinator.postStatus("Deleted custom folder")
        }
    }

    fun setAppInFolder(folderId: Long, packageName: String, member: Boolean) {
        viewModelScope.launch {
            appsRepo.setAppInFolder(folderId, packageName, member)
        }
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
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(6)
        }
        viewModelScope.launch {
            runCatching {
                val ok = rommRepo.login(serverUrl, authMode, username, password, apiToken)
                if (ok) {
                    coordinator.postStatus("Connected to RomM server")
                }
            }.onFailure { err ->
                coordinator.postStatus("RomM connection failed: ${err.localizedMessage ?: "error"}")
            }
        }
    }

    fun disconnectRomm() {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(6)
        }
        viewModelScope.launch {
            runCatching {
                rommRepo.disconnect()
                coordinator.postStatus("Disconnected from RomM server")
            }
        }
    }

    fun refreshRommPlatforms() {
        viewModelScope.launch {
            runCatching { rommRepo.refreshPlatforms() }
        }
    }

    fun highlightRommPlatform(platformId: Int?) {
        val tierId = platformId?.let { pid ->
            val tileId = rommPlatformTileId(pid)
            uiState.value.rommConsoleTiers
                .firstOrNull { grp -> grp.tiles.any { it.id == tileId } }
                ?.tier?.id
        }
        rommRepo.highlightPlatform(platformId, tierId)
    }

    fun openRommPlatform(platformId: Int) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
        }
        val tierId = uiState.value.rommConsoleTiers
            .firstOrNull { grp -> grp.tiles.any { it.id == rommPlatformTileId(platformId) } }
            ?.tier?.id
        viewModelScope.launch {
            runCatching { rommRepo.openPlatform(platformId, tierId) }
        }
    }

    fun selectRommCollection(collectionId: Int) {
        viewModelScope.launch {
            runCatching { rommRepo.selectCollection(collectionId) }
        }
    }

    fun closeOpenedRommPlatform() {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        rommRepo.closeOpenedPlatform()
    }

    fun searchRommRoms(query: String) {
        viewModelScope.launch {
            runCatching { rommRepo.searchRoms(query) }
        }
    }

    fun loadMoreRommRoms() {
        viewModelScope.launch {
            runCatching { rommRepo.loadMoreRoms() }
        }
    }

    fun selectRommRom(romId: Int?) {
        if (romId != null && romId != rommRepo.state.value.selectedRomId &&
            coordinator.state.value.inputMode == InputMode.TOUCH
        ) {
            InfinityAudioBridge.playUiSound(UiSoundKind.MOVE)
        }
        rommRepo.selectRom(romId)
    }

    fun cycleRommSortOrder() = coordinator.cycleRommSortOrder()
    fun setRommFilterRegion(region: String?) = coordinator.setRommFilterRegion(region)
    fun toggleRommFilterLocal() = coordinator.toggleRommFilterLocal()
    fun clearRommFilters() = coordinator.clearRommFilters()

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
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(6)
        }
        viewModelScope.launch {
            val ok = raRepo.login(username, webApiKey)
            if (ok) {
                coordinator.postStatus("Signed in to RetroAchievements as $username")
            }
        }
    }

    fun logoutRetroAchievements() {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(6)
        }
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

    // --- Settings Categories & Controller Focus ---
    fun selectSettingsCategory(category: SettingsCategory?) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(if (category == null) UiSoundKind.BACK else UiSoundKind.CONFIRM)
        }
        coordinator.selectSettingsCategory(category)
    }

    fun focusSettingsCategory(category: SettingsCategory) {
        coordinator.focusSettingsCategory(category)
    }

    fun setSettingsCategoryGridColumns(columns: Int) {
        coordinator.setSettingsCategoryGridColumns(columns)
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(if (subcategory == null) UiSoundKind.BACK else UiSoundKind.CONFIRM)
        }
        coordinator.selectSettingsSubcategory(subcategory)
    }

    fun focusSettingsDetailItem(index: Int) {
        coordinator.focusSettingsDetailItem(index)
    }

    fun navigateSettingsBack(): Boolean {
        val navigated = coordinator.navigateSettingsBack()
        if (navigated && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        return navigated
    }

    fun openSettingsSearch() {
        coordinator.openSettingsSearch()
    }

    fun closeSettingsSearch() {
        coordinator.closeSettingsSearch()
    }

    fun setSettingsSearchQuery(query: String) {
        coordinator.setSettingsSearchQuery(query)
    }

    fun setSettingsSearchFocusIndex(index: Int, totalCount: Int) {
        coordinator.setSettingsSearchFocusIndex(index, totalCount)
    }

    fun moveSettingsSearchFocus(delta: Int, totalCount: Int) {
        coordinator.moveSettingsSearchFocus(delta, totalCount)
    }

    fun jumpToSettingsSearchSubcategory(subcategory: SettingsSubcategory) {
        coordinator.jumpToSettingsSearchSubcategory(subcategory)
    }

    fun beginTextEdit(fieldId: String) {
        coordinator.beginTextEdit(fieldId)
    }

    fun endTextEdit(fieldId: String? = null) {
        coordinator.endTextEdit(fieldId)
    }

    fun setFocusedSettingsItemMeta(meta: FocusedSettingsItemMeta?) {
        coordinator.setFocusedSettingsItemMeta(meta)
    }

    fun setSettingsGridPositions(positions: Map<Int, Pair<Int, Int>>?) {
        coordinator.setSettingsGridPositions(positions)
    }

    fun setPageSearchBarFocused(focused: Boolean) {
        coordinator.setPageSearchBarFocused(focused)
    }

    fun openPageOptionsMenu(kind: PageOptionsMenuKind) {
        coordinator.openPageOptionsMenu(kind)
    }

    fun closePageOptionsMenu() {
        coordinator.closePageOptionsMenu()
    }

    fun setActiveOverlayModal(key: String?) {
        coordinator.setActiveOverlayModal(key)
    }

    fun setRommLoginItemCount(count: Int) {
        coordinator.setRommLoginItemCount(count)
    }

    fun executePageOption(kind: PageOptionsMenuKind, optionId: String) {
        val state = uiState.value
        coordinator.closePageOptionsMenu()
        when (kind) {
            PageOptionsMenuKind.LOCAL_LIBRARY -> when (optionId) {
                "cycle_sort" -> cycleSortOrder()
                "toggle_favorites" -> toggleFilterFavorites()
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
                }
                "toggle_selected_favorite" -> state.selectedGame?.let { toggleFavorite(it.id) }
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
                "search" -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("android_apps_search")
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
                "search" -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("romm_search")
                }
                "refresh" -> refreshRommPlatforms()
                "load_more" -> loadMoreRommRoms()
                "disconnect" -> disconnectRomm()
            }
            PageOptionsMenuKind.RETRO_ACHIEVEMENTS -> when (optionId) {
                "search" -> {
                    coordinator.setPageSearchBarFocused(true)
                    coordinator.beginTextEdit("ra_search")
                }
                "edit_plan_note" -> {
                    val plans = state.raState.plannedAchievements
                    val selectedPlan = plans.firstOrNull { it.achievementId == state.coordinator.selectedPlannedAchievementId }
                        ?: plans.firstOrNull()
                    selectedPlan?.let { coordinator.beginTextEdit("ra_plan_note_${it.achievementId}") }
                }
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
        }
    }

    fun setRommAutoScrapeAfterDownload(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setRommAutoScrapeAfterDownload(enabled) }
    }

    fun setRomRootAndScan(path: String?, treeUri: String?) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(4)
        }
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            settingsRepo.setRomRoot(resolvedPosix, treeUri)
            val s = uiState.value.settings
            if (!s.onboardingComplete) {
                coordinator.postStatus("ROMs folder updated")
                return@launch
            }
            container.romScanner.scanLibrary(
                romRootPath = resolvedPosix,
                romRootTreeUri = treeUri,
                autoImportLocalMedia = s.autoImportLocalMedia,
                mediaRootPath = s.mediaRootPath,
                mediaRootTreeUri = s.mediaRootTreeUri,
                secondaryRomRootPath = s.secondaryRomRootPath,
                secondaryRomRootTreeUri = s.secondaryRomRootTreeUri
            )
        }
    }

    fun setSecondaryRomRootAndScan(path: String?, treeUri: String?) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(4)
        }
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            settingsRepo.setSecondaryRomRoot(resolvedPosix, treeUri)
            val s = uiState.value.settings
            if (!s.onboardingComplete) {
                coordinator.postStatus("Optional 2nd ROM folder updated")
                return@launch
            }
            coordinator.postStatus("2nd ROM folder linked — scanning unified library")
            container.romScanner.scanLibrary(
                romRootPath = s.romRootPath,
                romRootTreeUri = s.romRootTreeUri,
                autoImportLocalMedia = s.autoImportLocalMedia,
                mediaRootPath = s.mediaRootPath,
                mediaRootTreeUri = s.mediaRootTreeUri,
                secondaryRomRootPath = resolvedPosix,
                secondaryRomRootTreeUri = treeUri
            )
        }
    }

    fun clearSecondaryRomRoot() {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(4)
        }
        viewModelScope.launch {
            settingsRepo.setSecondaryRomRoot(null, null)
            coordinator.postStatus("2nd ROM folder cleared (RomM downloads set to Primary Folder 1)")
            val s = uiState.value.settings
            if (s.onboardingComplete && (s.romRootPath != null || s.romRootTreeUri != null)) {
                container.romScanner.scanLibrary(
                    romRootPath = s.romRootPath,
                    romRootTreeUri = s.romRootTreeUri,
                    autoImportLocalMedia = s.autoImportLocalMedia,
                    mediaRootPath = s.mediaRootPath,
                    mediaRootTreeUri = s.mediaRootTreeUri,
                    secondaryRomRootPath = null,
                    secondaryRomRootTreeUri = null
                )
            }
        }
    }

    fun setRommDownloadTargetSlot(slot: Int) {
        viewModelScope.launch {
            settingsRepo.setRommDownloadTargetSlot(slot)
            val label = if (slot == 2 && uiState.value.settings.hasSecondaryRomRoot) {
                "Secondary Folder 2"
            } else {
                "Primary Folder 1"
            }
            coordinator.postStatus("RomM downloads target: $label")
        }
    }

    fun setMediaRoot(path: String?, treeUri: String?) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(4)
        }
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            settingsRepo.setMediaRoot(resolvedPosix, treeUri)
            val s = uiState.value.settings
            coordinator.postStatus("Scraped Media folder updated")
            if (s.onboardingComplete && s.autoImportLocalMedia && (s.romRootPath != null || s.romRootTreeUri != null || s.hasSecondaryRomRoot)) {
                container.romScanner.scanLibrary(
                    romRootPath = s.romRootPath,
                    romRootTreeUri = s.romRootTreeUri,
                    autoImportLocalMedia = true,
                    mediaRootPath = resolvedPosix,
                    mediaRootTreeUri = treeUri,
                    secondaryRomRootPath = s.secondaryRomRootPath,
                    secondaryRomRootTreeUri = s.secondaryRomRootTreeUri
                )
            }
        }
    }

    fun clearMediaRoot() {
        viewModelScope.launch {
            settingsRepo.setMediaRoot(null, null)
            coordinator.postStatus("Scraped Media folder cleared (using app storage)")
        }
    }

    fun setUseSortedConsolesFolder(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setUseSortedConsolesFolder(enabled)
            coordinator.resetConsoleNavigation()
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

    fun clearPlatformCustomFolder(platformId: String) {
        viewModelScope.launch {
            libraryRepo.clearPlatformCustomFolder(platformId)
            coordinator.postStatus("Reset console folder to ES-DE default")
            triggerLibraryScan()
        }
    }

    fun triggerLibraryScan(forceFullRescan: Boolean = false) {
        viewModelScope.launch {
            val s = uiState.value.settings
            container.romScanner.scanLibrary(
                romRootPath = s.romRootPath,
                romRootTreeUri = s.romRootTreeUri,
                autoImportLocalMedia = s.autoImportLocalMedia,
                mediaRootPath = s.mediaRootPath,
                mediaRootTreeUri = s.mediaRootTreeUri,
                forceFullRescan = forceFullRescan,
                secondaryRomRootPath = s.secondaryRomRootPath,
                secondaryRomRootTreeUri = s.secondaryRomRootTreeUri
            )
        }
    }

    fun triggerFullLibraryRescan() {
        triggerLibraryScan(forceFullRescan = true)
    }

    fun cancelLibraryScan() {
        container.romScanner.cancelScan()
    }

    fun setScreenMode(mode: ScreenMode) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(2)
        }
        container.homeLauncherManager.syncSecondaryHomeComponentEnabled(mode == ScreenMode.AUTO_DUAL)
        if (mode == ScreenMode.FORCE_SINGLE) {
            coordinator.endTextEdit()
            coordinator.closeAppDrawer()
            coordinator.setBottomDockEditMode(false)
            if (coordinator.state.value.selectedSettingsSubcategory == SettingsSubcategory.SECONDARY_BOTTOM_DOCK) {
                coordinator.selectSettingsSubcategory(null)
            }
            coordinator.setInputMode(InputMode.CONTROLLER)
        }
        viewModelScope.launch { settingsRepo.setScreenMode(mode) }
    }

    fun setPortraitTestMode(active: Boolean) {
        coordinator.setPortraitTestMode(active)
    }

    fun setYHoldProgress(progress: Float) {
        coordinator.setYHoldProgress(progress)
    }

    fun canHoldXToToggleFavorite(state: InfinityUiState = uiState.value): GameEntity? {
        if (!state.isHydrated || !state.settings.onboardingComplete) return null
        val coord = state.coordinator
        val inModalOrEdit = coord.activeTextEditId != null ||
            coord.activeOverlayModalKey != null ||
            coord.gameSwitchPrompt != null ||
            coord.launchFallback != null ||
            coord.activePageOptionsMenu != null ||
            coord.emulatorPickerTarget != null ||
            state.detailGame != null ||
            (coord.isAppDrawerOpen && (coord.appDrawerOnPrimaryTop || (!state.isDualSimulatedOrActive && coord.appDrawerControllerFocused)))
        if (inModalOrEdit || coord.pageSearchBarFocused) return null
        if (coord.activeSection != FrontendSection.LOCAL_LIBRARY || coord.openedConsoleId == null) return null
        if (coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(coord.openedConsoleId) != null) {
            return null
        }
        return state.selectedGame
    }

    fun updateFavoriteHoldProgress(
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

    fun cancelFavoriteHoldOverlay() {
        if (coordinator.state.value.favoriteHoldOverlay?.phase == FavoriteHoldPhase.HOLDING) {
            coordinator.setFavoriteHoldOverlay(null)
        }
    }

    fun completeFavoriteHold(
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

    fun toggleScreenSwap() {
        val next = !uiState.value.settings.isScreenSwapped
        viewModelScope.launch {
            settingsRepo.setScreenSwapped(next)
            coordinator.postStatus(
                if (next) "Swapped Top Showcase ↔ Bottom Deck"
                else "Restored Top Showcase & Bottom Deck"
            )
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

    fun setConfirmGameSwitch(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setConfirmGameSwitch(enabled) }
    }

    fun setCompanionDimOled(dim: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionDimOled(dim) }
    }

    fun setCompanionTelemetryBarEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionTelemetryBarEnabled(enabled) }
    }

    fun setCompanionTelemetryMetricEnabled(metric: com.infinityfe.app.data.prefs.CompanionTelemetryMetric, enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionTelemetryMetricEnabled(metric, enabled) }
    }

    fun setRaGridColumns(columns: Int) {
        coordinator.setRaGridColumns(columns)
    }

    fun setDownloadsActionFocusIndex(index: Int?) {
        coordinator.setDownloadsActionFocusIndex(index)
    }

    fun toggleCompanionBlackout() {
        coordinator.toggleCompanionBlackout()
    }

    fun setButtonGlyphStyle(style: ButtonGlyphStyle) {
        viewModelScope.launch { settingsRepo.setButtonGlyphStyle(style) }
    }

    fun setButtonGlyphGeneration(generation: ButtonGlyphGeneration) {
        viewModelScope.launch { settingsRepo.setButtonGlyphGeneration(generation) }
    }

    fun setSwapConfirmBackButtons(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSwapConfirmBackButtons(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHapticFeedbackEnabled(enabled) }
    }

    fun setUiSoundVolume(volume: Float) {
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

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        viewModelScope.launch { settingsRepo.setMusicVolume(clamped) }
    }

    fun setHomeMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHomeMusicEnabled(enabled) }
    }

    fun setAnalogDeadzone(deadzone: Float) {
        viewModelScope.launch { settingsRepo.setAnalogDeadzone(deadzone) }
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
            settingsRepo.setScraperCredentials(steamGridKey.trim(), ssUser.trim(), ssPass)
            coordinator.postStatus("Scraper credentials saved")
        }
    }

    fun testAndSaveSteamGridDb(steamGridKey: String, ssUser: String, ssPass: String) {
        viewModelScope.launch {
            val cleanKey = steamGridKey.trim()
            settingsRepo.setScraperCredentials(cleanKey, ssUser.trim(), ssPass)
            _steamGridDbTestStatus.value = ServiceConnectionStatus(
                phase = ConnectionTestPhase.CONNECTING,
                message = "Saving key and checking SteamGridDB..."
            )
            val result = container.metadataScraperManager.verifySteamGridDbKey(cleanKey)
            result.fold(
                onSuccess = { msg ->
                    _steamGridDbTestStatus.value = ServiceConnectionStatus(
                        phase = ConnectionTestPhase.SUCCESS,
                        message = msg
                    )
                    coordinator.postStatus(msg)
                },
                onFailure = { err ->
                    val msg = err.message?.takeIf { it.isNotBlank() }
                        ?: "Saved, but could not verify SteamGridDB key."
                    _steamGridDbTestStatus.value = ServiceConnectionStatus(
                        phase = ConnectionTestPhase.ERROR,
                        message = msg
                    )
                }
            )
        }
    }

    fun testAndSaveScreenScraper(steamGridKey: String, ssUser: String, ssPass: String) {
        viewModelScope.launch {
            val cleanUser = ssUser.trim()
            settingsRepo.setScraperCredentials(steamGridKey.trim(), cleanUser, ssPass)
            _screenScraperTestStatus.value = ServiceConnectionStatus(
                phase = ConnectionTestPhase.CONNECTING,
                message = "Saving login and connecting to ScreenScraper..."
            )
            val result = container.metadataScraperManager.verifyScreenScraperCredentials(cleanUser, ssPass)
            result.fold(
                onSuccess = { msg ->
                    _screenScraperTestStatus.value = ServiceConnectionStatus(
                        phase = ConnectionTestPhase.SUCCESS,
                        message = msg
                    )
                    coordinator.postStatus(msg)
                },
                onFailure = { err ->
                    val msg = err.message?.takeIf { it.isNotBlank() }
                        ?: "Saved, but could not verify ScreenScraper login."
                    _screenScraperTestStatus.value = ServiceConnectionStatus(
                        phase = ConnectionTestPhase.ERROR,
                        message = msg
                    )
                }
            )
        }
    }

    fun setDeckCompactListMode(compact: Boolean) {
        viewModelScope.launch { settingsRepo.setDeckCompactListMode(compact) }
    }

    fun setShowHiddenGames(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowHiddenGames(show) }
    }

    fun openEmulatorPickerForPlatform(platformId: String) {
        coordinator.openEmulatorPickerForPlatform(platformId)
    }

    fun openEmulatorPickerForGame(gameId: Long) {
        coordinator.openEmulatorPickerForGame(gameId)
    }

    fun closeEmulatorPicker() {
        coordinator.closeEmulatorPicker()
    }

    fun setFocusedEmulatorPickerItem(title: String?, subtitle: String?) {
        coordinator.setFocusedEmulatorPickerItem(title, subtitle)
    }

    fun setPlatformDefaultEmulator(platformId: String, emulatorId: String?) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(5)
        }
        viewModelScope.launch { libraryRepo.setPlatformDefaultEmulator(platformId, emulatorId) }
    }

    fun resetAllPlatformEmulatorOverrides() {
        viewModelScope.launch {
            val updates = uiState.value.platforms
                .filter { it.platform.defaultEmulatorId != null }
                .associate { it.platform.id to null }
            if (updates.isNotEmpty()) {
                libraryRepo.setPlatformDefaultEmulators(updates)
                coordinator.postStatus("Reset ${updates.size} console emulator override(s)")
            } else {
                coordinator.postStatus("All consoles already use auto-detected defaults")
            }
        }
    }

    fun autoDetectAndAssignEmulators() {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(5)
        }
        viewModelScope.launch {
            coordinator.postStatus("Scanning RetroArch cores and standalone emulators...")
            val (scan, applied) = container.scanAndAutoAssignEmulators(overwriteExisting = true)
            val summary = when {
                scan.detectedCoreCount > 0 && scan.detectedStandaloneCount > 0 ->
                    "Auto-detected ${scan.detectedCoreCount} RetroArch core(s) & ${scan.detectedStandaloneCount} standalone app(s) — assigned ${scan.assignedPlatformCount} console(s)"
                scan.detectedCoreCount > 0 ->
                    "Auto-detected ${scan.detectedCoreCount} RetroArch core(s) — assigned ${scan.assignedPlatformCount} console(s)"
                scan.detectedStandaloneCount > 0 ->
                    "No RetroArch cores found; detected ${scan.detectedStandaloneCount} standalone app(s) — assigned ${scan.assignedPlatformCount} console(s)"
                scan.hasRetroArchInstalled ->
                    "RetroArch detected (cores sandboxed) — pick cores manually or install standalone apps like Azahar or Eden Duo"
                else ->
                    "No RetroArch cores or standalone emulators detected ($applied updated)"
            }
            coordinator.postStatus(summary)
        }
    }

    fun assignManualAppToPlatform(platformId: String, app: AndroidAppInfo) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(5)
        }
        viewModelScope.launch {
            val profileId = ensureProfileIdForManualApp(platformId, app)
            libraryRepo.setPlatformDefaultEmulator(platformId, profileId)
            coordinator.postStatus("Assigned ${app.label} to ${platformId.uppercase()}")
        }
    }

    fun assignManualAppToGame(gameId: Long, platformId: String, app: AndroidAppInfo) {
        viewModelScope.launch {
            val profileId = ensureProfileIdForManualApp(platformId, app)
            libraryRepo.setGameEmulatorOverride(gameId, profileId)
            coordinator.postStatus("Set game override to ${app.label}")
        }
    }

    fun assignManualCoreToPlatform(platformId: String, corePath: String, coreLabel: String? = null) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(5)
        }
        viewModelScope.launch {
            val profileId = ensureProfileIdForManualCore(platformId, corePath, coreLabel)
            libraryRepo.setPlatformDefaultEmulator(platformId, profileId)
            val display = coreLabel?.takeIf { it.isNotBlank() } ?: corePath.substringAfterLast('/')
            coordinator.postStatus("Assigned $display to ${platformId.uppercase()}")
        }
    }

    fun assignManualCoreToGame(gameId: Long, platformId: String, corePath: String, coreLabel: String? = null) {
        viewModelScope.launch {
            val profileId = ensureProfileIdForManualCore(platformId, corePath, coreLabel)
            libraryRepo.setGameEmulatorOverride(gameId, profileId)
            val display = coreLabel?.takeIf { it.isNotBlank() } ?: corePath.substringAfterLast('/')
            coordinator.postStatus("Set game core override to $display")
        }
    }

    private suspend fun ensureProfileIdForManualApp(platformId: String, app: AndroidAppInfo): String {
        val builtInMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
            profile.uriMode != com.infinityfe.app.emulator.LaunchUriMode.RETROARCH_CORE &&
                app.packageName in profile.allCandidatePackages() &&
                (profile.supportedPlatformIds.isEmpty() || platformId in profile.supportedPlatformIds)
        }
        if (builtInMatch != null) return builtInMatch.id

        val anyCatalogMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
            profile.uriMode != com.infinityfe.app.emulator.LaunchUriMode.RETROARCH_CORE &&
                app.packageName in profile.allCandidatePackages()
        }
        val cleanPkg = app.packageName.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val customId = "manual_app_${platformId}_$cleanPkg"
        val entity = CustomEmulatorEntity(
            id = customId,
            name = app.label.ifBlank { app.packageName },
            packageName = app.packageName,
            activityName = anyCatalogMatch?.activityName.orEmpty(),
            action = anyCatalogMatch?.action ?: "android.intent.action.VIEW",
            uriMode = (anyCatalogMatch?.uriMode ?: com.infinityfe.app.emulator.LaunchUriMode.CONTENT_URI_DATA).name,
            pathExtraKey = anyCatalogMatch?.pathExtraKey,
            corePath = null,
            supportedPlatformIdsCsv = platformId,
            usesDualScreen = anyCatalogMatch?.usesDualScreen ?: (platformId in setOf("nds", "n3ds", "wiiu"))
        )
        libraryRepo.saveCustomEmulator(entity)
        return customId
    }

    private suspend fun ensureProfileIdForManualCore(
        platformId: String,
        corePath: String,
        coreLabel: String?
    ): String {
        val base = com.infinityfe.app.emulator.EmulatorAutoDetector.extractCoreBaseName(corePath)
        val builtInMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
            profile.uriMode == com.infinityfe.app.emulator.LaunchUriMode.RETROARCH_CORE &&
                profile.corePath?.let { com.infinityfe.app.emulator.EmulatorAutoDetector.extractCoreBaseName(it) == base } == true &&
                platformId in profile.supportedPlatformIds
        }
        if (builtInMatch != null) return builtInMatch.id

        val preferredRaPkg = uiState.value.emulatorScanResult.preferredRetroArchPackage
            ?: com.infinityfe.app.emulator.EmulatorAutoDetector.RETROARCH_PACKAGES.firstOrNull { it in uiState.value.installedPackages }
            ?: "com.retroarch.aarch64"
        val cleanBase = base.ifBlank { "core" }.replace(Regex("[^a-z0-9]+"), "_")
        val customId = "manual_core_${platformId}_$cleanBase"
        val prettyName = coreLabel?.takeIf { it.isNotBlank() }
            ?: "RetroArch (${base.replace('_', ' ').replaceFirstChar { it.uppercase() }})"
        val entity = CustomEmulatorEntity(
            id = customId,
            name = if (prettyName.startsWith("RetroArch", ignoreCase = true)) prettyName else "RetroArch ($prettyName)",
            packageName = preferredRaPkg,
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            action = "android.intent.action.MAIN",
            uriMode = com.infinityfe.app.emulator.LaunchUriMode.RETROARCH_CORE.name,
            pathExtraKey = null,
            corePath = corePath,
            supportedPlatformIdsCsv = platformId,
            usesDualScreen = false
        )
        libraryRepo.saveCustomEmulator(entity)
        return customId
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

    fun refreshSystemPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = container.systemPermissionsManager.snapshot()
            _systemPermissions.value = snapshot
            coordinator.syncWizardStep3PermSnapshot(snapshot.wizardPermMask())
            if (snapshot.allFilesAccess) {
                ensureInfinityDirectoryTreeInternal()
            }
        }
    }

    fun refreshDefaultHomeStatus() {
        refreshSystemPermissions()
    }

    private fun activeUiDisplayId(state: InfinityUiState): Int = resolveActiveUiDisplayId(
        isDualScreenActive = state.isDualScreenActive,
        isScreenSwapped = state.settings.isScreenSwapped,
        primaryDisplayId = state.topology.primaryDisplay?.id,
        secondaryDisplayId = state.topology.secondaryDisplay?.id
    )

    fun openSystemHomeSettings() {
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

    fun requestReopenSecondaryScreen() {
        container.displayTopologyManager.refresh()
        coordinator.requestReopenSecondary()
    }

    fun dismissStatus() {
        coordinator.clearStatus()
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = container.backupManager.exportBackupJson().getOrThrow()
                withContext(Dispatchers.IO) {
                    val out = container.appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: container.appContext.contentResolver.openOutputStream(uri)
                        ?: error("Unable to open backup destination")
                    out.use { stream ->
                        stream.write(jsonText.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
            }.onSuccess {
                coordinator.postStatus("Backup exported (no passwords or API keys included)")
            }.onFailure { err ->
                coordinator.postStatus("Backup export failed: ${err.localizedMessage ?: err::class.java.simpleName}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    val input = container.appContext.contentResolver.openInputStream(uri)
                        ?: error("Unable to open backup file")
                    input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                container.backupManager.importBackupJson(rawJson).getOrThrow()
            }.onSuccess { summary ->
                val skippedSuffix = if (summary.missingGamesSkipped > 0) {
                    " (${summary.missingGamesSkipped} un-scanned skipped)"
                } else ""
                coordinator.postStatus(
                    "Backup restored: ${summary.gameStatesRestored} game states, ${summary.collectionsRestored} collections, ${summary.customEmulatorsRestored} emulators$skippedSuffix"
                )
            }.onFailure { err ->
                coordinator.postStatus("Backup import failed: ${err.localizedMessage ?: err::class.java.simpleName}")
            }
        }
    }

    fun exportDiagnosticsLogToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val plainText = container.diagnosticsLogStore.exportPlainText()
                withContext(Dispatchers.IO) {
                    val out = container.appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: container.appContext.contentResolver.openOutputStream(uri)
                        ?: error("Unable to open log destination")
                    out.use { stream ->
                        stream.write(plainText.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    }
                }
            }.onSuccess {
                coordinator.postStatus("Diagnostics log exported")
            }.onFailure { err ->
                coordinator.postStatus("Log export failed: ${err.localizedMessage ?: err::class.java.simpleName}")
            }
        }
    }

    fun clearDiagnosticLogs() {
        container.diagnosticsLogStore.clear()
        coordinator.postStatus("Diagnostics log cleared")
    }

    // --- 7-Step Startup Setup Wizard (implementations in InfinityViewModelSetupWizard.kt) ---
    fun setWizardLayout(itemCount: Int, gridPositions: Map<Int, Pair<Int, Int>>?) =
        coordinator.setWizardLayout(itemCount, gridPositions)

    fun setWizardFocusedIndex(index: Int) =
        coordinator.setWizardFocusedIndex(index)

    fun setWizardCreateConsoleSubfolders(enabled: Boolean) =
        coordinator.setWizardCreateConsoleSubfolders(enabled)

    fun setWizardScanAndScrapeOnLaunch(enabled: Boolean) =
        coordinator.setWizardScanAndScrapeOnLaunch(enabled)

    fun setWizardSaveConfigBackupOnLaunch(enabled: Boolean) =
        coordinator.setWizardSaveConfigBackupOnLaunch(enabled)

    fun openWizardPlatformEditor(platformId: String?) =
        coordinator.openWizardPlatformEditor(platformId)

    fun openWizardOnlineEditor(service: String?) =
        coordinator.openWizardOnlineEditor(service)

    fun setWizardStep(step: Int) =
        coordinator.setWizardStep(step)

    fun markWizardStepEdited(step: Int) =
        coordinator.markWizardStepEdited(step)

    fun syncWizardStep3PermSnapshot(mask: Int) =
        coordinator.syncWizardStep3PermSnapshot(mask)

    fun resetWizardStoragePath(isRom: Boolean) =
        resetWizardStoragePathImpl(isRom)

    fun advanceWizardStep(skipOptional: Boolean = false) =
        advanceWizardStepImpl(skipOptional)

    fun stepBackWizard() =
        stepBackWizardImpl()

    fun saveConfigBackupToDefaultFolderNow() =
        saveConfigBackupToDefaultFolderNowImpl()

    fun finishSetupWizard() =
        finishSetupWizardImpl()

    fun startWizardIntroTransition() =
        startWizardIntroTransitionImpl()

    fun completeWizardIntroTransition() =
        completeWizardIntroTransitionImpl()

    fun devSkipSetupWizardToHome() =
        devSkipSetupWizardToHomeImpl()

    fun resetAndRerunSetupWizard() =
        resetAndRerunSetupWizardImpl()

    companion object {
        const val DEFAULT_INFINITY_BASE_DIR = "/storage/emulated/0/Infinity FE"
        const val DEFAULT_ROM_ROOT_PATH = "$DEFAULT_INFINITY_BASE_DIR/ROMs"
        const val DEFAULT_MEDIA_ROOT_PATH = "$DEFAULT_INFINITY_BASE_DIR/Media"
        val INFINITY_SUBFOLDERS = listOf("ROMs", "Media", "Saves", "BIOS", "Config", "Logs")
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InfinityViewModel(container) as T
        }
    }
}

