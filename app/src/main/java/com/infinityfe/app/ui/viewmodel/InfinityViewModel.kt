package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.AppContainer
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.audio.resolveConsoleEntrySoundKind
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameCollectionCrossRef
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.MultiDiscEntry
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.db.collapseRegionClones
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.data.prefs.hasChildProfile
import com.infinityfe.app.data.prefs.parsePreferredRegionOrder
import com.infinityfe.app.data.prefs.toggleChildProfile
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.diagnostics.DiagnosticLogEntry
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.ConsoleAlertKind
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleHardwareAlertEvaluator
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.formatPlaytimeGainLabel
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.SystemPermissionsStatus
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.display.buildRommConsoleTiles
import com.infinityfe.app.display.classifyBrandTier
import com.infinityfe.app.display.customFolderTileId
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.display.parseRommPlatformTileId
import com.infinityfe.app.display.resolveActiveUiDisplayId
import com.infinityfe.app.display.rommPlatformTileId
import com.infinityfe.app.domain.ChildPlaytimeStatus
import com.infinityfe.app.domain.CrossServiceMatcher
import com.infinityfe.app.domain.LibraryStatsAggregator
import com.infinityfe.app.domain.LibraryStatsSummary
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import com.infinityfe.app.domain.SMART_COLLECTION_CURRENTLY_PLAYING_ID
import com.infinityfe.app.domain.SmartCollectionsEngine
import com.infinityfe.app.domain.SynthesizedSmartCollections
import com.infinityfe.app.domain.isSmartCollectionId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.emulator.EmulatorProfile
import com.infinityfe.app.emulator.PlatformBiosReadiness
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameFilter
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.scanner.ScanProgress
import com.infinityfe.app.scraper.ScrapeProgress
import com.infinityfe.app.session.ChildActivityLedger
import com.infinityfe.app.session.PlaytimePolicy
import com.infinityfe.app.storage.LibraryHealthReport
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.FallbackDialogAction
import com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import com.infinityfe.app.ui.components.orderFlatCoverflowTiles
import com.infinityfe.app.ui.components.shouldUseCircularCarouselWrap
import com.infinityfe.app.ui.components.stepLockedGridIndex
import com.infinityfe.app.ui.components.stepLockedListIndex
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val CURRENTLY_PLAYING_FOLDER_ID = "__currently_playing__"

private data class ChildSandboxSnapshot(
    val rawPlatforms: List<PlatformWithCount> = emptyList(),
    val rawGames: List<GameEntity> = emptyList(),
    val rawCollections: List<CollectionWithCount> = emptyList(),
    val rawAndroidApps: List<AndroidAppInfo> = emptyList(),
    val childAllowlistSummaries: List<ChildAllowlistCountsSummary> = emptyList(),
    val effectiveSettings: AppSettings = AppSettings(),
    val effectivePlatforms: List<PlatformWithCount> = emptyList(),
    val effectiveGames: List<GameEntity> = emptyList(),
    val effectiveCollections: List<CollectionWithCount> = emptyList(),
    val effectiveAndroidApps: List<AndroidAppInfo> = emptyList(),
    val smartCollections: SynthesizedSmartCollections = SynthesizedSmartCollections(emptyList(), emptyMap()),
    val libraryStats: LibraryStatsSummary = LibraryStatsSummary()
)

private data class BaseDataBundle(
    val sandbox: ChildSandboxSnapshot,
    val topology: DisplayTopology,
    val coordinator: DualScreenUiState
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
    val scrapeRateHistory: List<Int>,
    val emulatorScanResult: SystemEmulatorScanResult,
    val isScanningEmulators: Boolean,
    val steamGridDbTestStatus: ServiceConnectionStatus,
    val screenScraperTestStatus: ServiceConnectionStatus
)

private data class PowerUiBundle(
    val biosReadinessByPlatform: Map<String, PlatformBiosReadiness> = emptyMap(),
    val matchedRaByGameId: Map<Long, RaGameProgressSummary> = emptyMap(),
    val activeSessionRaDetail: RaGameDetail? = null,
    val detailMultiDiscSiblings: List<MultiDiscEntry> = emptyList(),
    val detailGameplayScreenshots: List<String> = emptyList(),
    val childPlaytimeStatus: ChildPlaytimeStatus? = null,
    val childActivityLedger: ChildActivityLedger = ChildActivityLedger(),
    val libraryHealthReport: LibraryHealthReport? = null,
    val isAuditingLibraryHealth: Boolean = false,
    val isBusyStorageOperation: Boolean = false
)

internal fun ConsoleTileInfo.withScreenModeAndroidArt(screenMode: ScreenMode): ConsoleTileInfo {
    val isAndroidPlatform = kind == ConsoleTileKind.ANDROID_GAMES ||
        id == ANDROID_APPS_PLATFORM_ID ||
        silhouetteId.equals("android", ignoreCase = true) ||
        silhouetteId.equals("android_odin3", ignoreCase = true) ||
        silhouetteId.equals(ANDROID_APPS_PLATFORM_ID, ignoreCase = true)
    if (!isAndroidPlatform) return this
    val targetSilhouette = if (screenMode == ScreenMode.FORCE_SINGLE) "android_odin3" else ANDROID_APPS_PLATFORM_ID
    return if (silhouetteId == targetSilhouette) this else copy(silhouetteId = targetSilhouette)
}

internal fun List<ConsoleTierGroup>.withScreenModeAndroidArt(screenMode: ScreenMode): List<ConsoleTierGroup> = map { group ->
    val mapped = group.tiles.map { it.withScreenModeAndroidArt(screenMode) }
    if (mapped == group.tiles) group else group.copy(tiles = mapped)
}

@OptIn(ExperimentalCoroutinesApi::class)
class InfinityViewModel(internal val container: AppContainer) : ViewModel() {

    internal val settingsRepo = container.settingsRepository
    internal val libraryRepo = container.libraryRepository
    internal val appsRepo = container.androidAppsRepository
    internal val coordinator = container.dualScreenCoordinator
    internal val rommRepo = container.rommRepository
    internal val downloadManager = container.romDownloadManager
    internal val raRepo = container.raRepository

    internal data class PendingRetroArchSwitchRetry(
        val gameId: Long,
        val explicitProfileOverrideId: String?,
        val launchedAtElapsedMs: Long
    )

    internal data class PendingLaunchAfterForceStop(
        val gameId: Long,
        val explicitProfileOverrideId: String?,
        val closingPackageName: String,
        val armedAtElapsedMs: Long
    )

    internal var pendingRetroArchSwitchRetry: PendingRetroArchSwitchRetry? = null
    internal var pendingLaunchAfterForceStop: PendingLaunchAfterForceStop? = null
    internal var favoriteCompletionClearJob: Job? = null
    internal var favoriteCompletionSeq: Int = 0
    internal val quickSliderHoldAccelerator = QuickSliderHoldAccelerator()
    internal var lastQuickVolumePreviewMs: Long = 0L
    internal var lastControllerPageDrawerToggleNano: Long = 0L
    internal var lastControllerQuickControlsToggleNano: Long = 0L
    internal var lastRememberedMusicVolume: Float = com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
    internal var consoleAlertDismissJob: Job? = null
    internal var coldBootSplashJob: Job? = null
    internal var hasPlayedColdBootSplash: Boolean = false
    internal val hardwareAlertEvaluator = ConsoleHardwareAlertEvaluator()

    private val rawAllGamesFlow: StateFlow<List<GameEntity>> = libraryRepo.allVisibleGames
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val collectionsAndCrossRefsFlow: Flow<Pair<List<CollectionWithCount>, List<GameCollectionCrossRef>>> = combine(
        libraryRepo.collectionsWithCount,
        libraryRepo.collectionCrossRefs
    ) { cols, refs ->
        cols to refs
    }

    private val sandboxSnapshotFlow: StateFlow<ChildSandboxSnapshot> = combine(
        settingsRepo.settingsFlow,
        libraryRepo.platformsWithCount,
        rawAllGamesFlow,
        collectionsAndCrossRefsFlow,
        appsRepo.appsFlow
    ) { settings, rawPlatforms, rawGames, (rawCollections, crossRefs), rawApps ->
        val platformsById = rawPlatforms.associate { it.platform.id to it.platform }
        val allowlistSummaries = (0 until MAX_CHILD_PROFILES).map { pIdx ->
            val pAllowedPlatforms = ParentalChildSandboxEngine.resolveAllowedPlatformIds(pIdx, rawPlatforms)
            val pAllowedCollections = ParentalChildSandboxEngine.resolveAllowedCollectionIds(pIdx, rawCollections)
            val playableCount = ParentalChildSandboxEngine.filterGamesForChildProfile(
                profileIndex = pIdx,
                games = rawGames,
                allowedPlatformIds = pAllowedPlatforms,
                allowedCollectionIds = pAllowedCollections,
                collectionCrossRefs = crossRefs
            ).size
            ChildAllowlistCountsSummary(
                profileIndex = pIdx,
                consolesCount = rawPlatforms.count { it.platform.childAllowedMask.hasChildProfile(pIdx) },
                collectionsCount = rawCollections.count { it.collection.childAllowedMask.hasChildProfile(pIdx) },
                individualGamesCount = rawGames.count { !it.isHidden && it.childAllowedMask.hasChildProfile(pIdx) },
                androidAppsCount = rawApps.count { !it.isHidden && it.childAllowedMask.hasChildProfile(pIdx) },
                totalPlayableGamesCount = playableCount
            )
        }
        if (settings.isChildModeActive) {
            val idx = settings.activeChildProfileIndex
            val allowedPlatformIds = ParentalChildSandboxEngine.resolveAllowedPlatformIds(idx, rawPlatforms)
            val allowedCollectionIds = ParentalChildSandboxEngine.resolveAllowedCollectionIds(idx, rawCollections)
            val childGames = ParentalChildSandboxEngine.filterGamesForChildProfile(
                profileIndex = idx,
                games = rawGames,
                allowedPlatformIds = allowedPlatformIds,
                allowedCollectionIds = allowedCollectionIds,
                collectionCrossRefs = crossRefs
            )
            val childApps = ParentalChildSandboxEngine.filterAndroidAppsForChildProfile(idx, rawApps)
            val allowedAndroidPackages = childApps.mapTo(HashSet(childApps.size)) { it.packageName }
            val allowedGameIds = childGames.mapTo(HashSet(childGames.size)) { it.id }
            val childAndroidGamesCount = childApps.count { !it.isHidden && (it.isAutoDetectedGame || it.isPinnedGame) }
            val childPlatforms = ParentalChildSandboxEngine.filterPlatformsForChildProfile(
                platforms = rawPlatforms,
                allowedGames = childGames,
                allowedAndroidAppsCount = childAndroidGamesCount
            )
            val childManualCollections = ParentalChildSandboxEngine.filterCollectionsForChildProfile(
                profileIndex = idx,
                collections = rawCollections,
                allowedGameIds = allowedGameIds,
                collectionCrossRefs = crossRefs
            )
            val smart = SmartCollectionsEngine.synthesize(childGames, platformsById)
            val safeSettings = settings.copy(
                bottomDockPackages = ParentalChildSandboxEngine.filterBottomDockPackagesForChildProfile(
                    dockPackages = settings.bottomDockPackages,
                    allowedAndroidPackages = allowedAndroidPackages
                )
            )
            ChildSandboxSnapshot(
                rawPlatforms = rawPlatforms,
                rawGames = rawGames,
                rawCollections = rawCollections,
                rawAndroidApps = rawApps,
                childAllowlistSummaries = allowlistSummaries,
                effectiveSettings = safeSettings,
                effectivePlatforms = childPlatforms,
                effectiveGames = childGames,
                effectiveCollections = smart.smartCollections + childManualCollections,
                effectiveAndroidApps = childApps,
                smartCollections = smart,
                libraryStats = LibraryStatsAggregator.compute(childGames, platformsById)
            )
        } else {
            val smart = SmartCollectionsEngine.synthesize(rawGames, platformsById)
            ChildSandboxSnapshot(
                rawPlatforms = rawPlatforms,
                rawGames = rawGames,
                rawCollections = rawCollections,
                rawAndroidApps = rawApps,
                childAllowlistSummaries = allowlistSummaries,
                effectiveSettings = settings,
                effectivePlatforms = rawPlatforms,
                effectiveGames = rawGames,
                effectiveCollections = smart.smartCollections + rawCollections,
                effectiveAndroidApps = rawApps,
                smartCollections = smart,
                libraryStats = LibraryStatsAggregator.compute(rawGames, platformsById)
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ChildSandboxSnapshot()
        )

    private val allGamesFlow: StateFlow<List<GameEntity>> = sandboxSnapshotFlow
        .map { it.effectiveGames }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val manualCollectionGamesFlow: Flow<List<GameEntity>> = coordinator.state
        .map { it.selectedCollectionId }
        .distinctUntilChanged()
        .flatMapLatest { colId ->
            if (colId == null || isSmartCollectionId(colId)) flowOf(emptyList())
            else libraryRepo.observeGamesInCollection(colId)
        }

    private val collectionGamesFlow: StateFlow<List<GameEntity>> = combine(
        coordinator.state.map { it.selectedCollectionId }.distinctUntilChanged(),
        manualCollectionGamesFlow,
        sandboxSnapshotFlow
    ) { selectedColId, manualGames, snap ->
        val targetColId = selectedColId ?: snap.effectiveCollections.firstOrNull()?.collection?.id
        when {
            targetColId == null -> emptyList()
            isSmartCollectionId(targetColId) -> snap.smartCollections.gamesBySmartId[targetColId].orEmpty()
            selectedColId == null -> {
                emptyList()
            }
            snap.effectiveSettings.isChildModeActive -> {
                val allowedById = snap.effectiveGames.associateBy { it.id }
                manualGames.mapNotNull { allowedById[it.id] }
            }
            else -> manualGames
        }
    }
        .flowOn(Dispatchers.Default)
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

    private val screenModeFlow: Flow<ScreenMode> = settingsRepo.settingsFlow
        .map { it.screenMode }
        .distinctUntilChanged()

    private val baseDataFlow = combine(
        sandboxSnapshotFlow,
        container.displayTopologyManager.topology,
        coordinator.state
    ) { sandbox, topology, coord ->
        BaseDataBundle(sandbox, topology, coord)
    }

    private val secondaryDataFlow = combine(
        sandboxSnapshotFlow,
        detailCollectionIdsFlow,
        libraryRepo.customEmulators,
        container.installedPackages,
        appsRepo.foldersFlow
    ) { snap, detailColIds, customEmus, installed, folders ->
        SecondaryDataBundle(
            collections = snap.effectiveCollections,
            detailCollectionIds = detailColIds,
            customEmulators = customEmus,
            installedPackages = installed,
            androidApps = snap.effectiveAndroidApps,
            appFolders = folders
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
        val currentlyPlayingGames: List<GameEntity> = emptyList(),
        val consoleTiers: List<ConsoleTierGroup> = emptyList(),
        val consoleTiles: List<ConsoleTileInfo> = emptyList(),
        val consoleTilesById: Map<String, ConsoleTileInfo> = emptyMap()
    )

    private val derivedLibraryIndexFlow: StateFlow<DerivedLibraryIndex> = combine(
        sandboxSnapshotFlow,
        appsRepo.foldersFlow,
        screenModeFlow,
        collectionGamesFlow
    ) { snap, appFolders, screenMode, collectionGames ->
        val platformsList = snap.effectivePlatforms
        val allGames = snap.effectiveGames
        val androidApps = snap.effectiveAndroidApps
        val collections = snap.effectiveCollections
        val gamesByPlatform = allGames.groupBy { it.platformId }
        val platformsById = platformsList.associate { it.platform.id to it.platform }

        val populatedPlatformTiles = platformsList
            .filter { pwc -> pwc.gameCount > 0 && pwc.platform.id != "android" }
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
                    gameCount = pGames.size.takeIf { it > 0 } ?: pwc.gameCount,
                    totalPlaytimeSeconds = pGames.sumOf { it.playtimeSeconds },
                    usesDualScreen = pwc.platform.usesDualScreenByDefault,
                    previewCovers = covers,
                    kind = ConsoleTileKind.ROM_PLATFORM,
                    subtitle = "${pGames.size} ${if (pGames.size == 1) "game" else "games"}"
                ).withScreenModeAndroidArt(screenMode)
            }

        val androidGamesApps = androidApps.filter { app ->
            !app.isHidden && (app.isAutoDetectedGame || app.isPinnedGame)
        }
        val androidGamesTile = if (androidGamesApps.isNotEmpty()) {
            ConsoleTileInfo(
                id = ANDROID_APPS_PLATFORM_ID,
                displayName = "Android Games",
                shortName = "ANDROID",
                manufacturer = "Android",
                releaseYear = 2026,
                accentHex = "#34D399",
                gameCount = androidGamesApps.size,
                totalPlaytimeSeconds = 0L,
                usesDualScreen = false,
                previewCovers = emptyList(),
                kind = ConsoleTileKind.ANDROID_GAMES,
                subtitle = "${androidGamesApps.size} ${if (androidGamesApps.size == 1) "game" else "games"}"
            ).withScreenModeAndroidArt(screenMode)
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

        val favoriteGames = allGames.filter { it.isFavorite }
        val recentGames = allGames
            .filter { it.lastPlayedAt > 0L }
            .sortedByDescending { it.lastPlayedAt }
        val currentlyPlayingGames = snap.smartCollections.gamesBySmartId[SMART_COLLECTION_CURRENTLY_PLAYING_ID].orEmpty()

        val allGamesTile = ConsoleTileInfo(
            id = ALL_GAMES_FOLDER_ID,
            displayName = "All Games",
            shortName = "ALL",
            manufacturer = "Library",
            releaseYear = 2026,
            accentHex = "#00E5FF",
            gameCount = allGames.size,
            totalPlaytimeSeconds = allGames.sumOf { it.playtimeSeconds },
            usesDualScreen = false,
            previewCovers = allGames.mapNotNull {
                it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
            }.take(4),
            kind = ConsoleTileKind.ALL_GAMES_FOLDER,
            subtitle = "${allGames.size} ${if (allGames.size == 1) "game" else "games"}"
        )

        val favoritesTile = ConsoleTileInfo(
            id = FAVORITES_FOLDER_ID,
            displayName = "Favorites",
            shortName = "FAVORITES",
            manufacturer = if (snap.effectiveSettings.isChildModeActive) "Kid Favorites" else "Library",
            releaseYear = 2026,
            accentHex = "#FB7185",
            gameCount = favoriteGames.size,
            totalPlaytimeSeconds = favoriteGames.sumOf { it.playtimeSeconds },
            usesDualScreen = false,
            previewCovers = favoriteGames.mapNotNull {
                it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
            }.take(4),
            kind = ConsoleTileKind.FAVORITES_FOLDER,
            subtitle = "${favoriteGames.size} ${if (favoriteGames.size == 1) "game" else "games"}"
        )

        val collectionsTile = if (!snap.effectiveSettings.isChildModeActive || collections.isNotEmpty()) {
            ConsoleTileInfo(
                id = COLLECTIONS_FOLDER_ID,
                displayName = "Collections",
                shortName = "COLLECTIONS",
                manufacturer = "Library",
                releaseYear = 2026,
                accentHex = "#818CF8",
                gameCount = collections.size,
                totalPlaytimeSeconds = collectionGames.sumOf { it.playtimeSeconds },
                usesDualScreen = false,
                previewCovers = collectionGames.mapNotNull {
                    it.coverArtPath ?: it.screenshotPath ?: it.heroArtPath
                }.take(4),
                kind = ConsoleTileKind.COLLECTIONS_FOLDER,
                subtitle = "${collections.size} ${if (collections.size == 1) "list" else "lists"}"
            )
        } else {
            null
        }

        val rawConsoleTiles = (listOfNotNull(
            allGamesTile,
            favoritesTile,
            collectionsTile,
            androidGamesTile
        ) + populatedPlatformTiles).distinctBy { it.id }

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
            currentlyPlayingGames = currentlyPlayingGames,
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
        libraryRepo.platformsWithCount,
        screenModeFlow
    ) { _, platformsList, screenMode ->
        groupConsolesIntoBrandTiers(
            buildRommConsoleTiles(
                rommState = rommRepo.state.value,
                localPlatforms = platformsList.map { it.platform }
            )
        ).withScreenModeAndroidArt(screenMode)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    internal val _detailRomVerification = MutableStateFlow<RomVerificationReport?>(null)
    internal val _isVerifyingDetailRom = MutableStateFlow(false)
    internal val _systemPermissions = MutableStateFlow(SystemPermissionsStatus())
    private val _downloadSpeedHistory = MutableStateFlow<List<Long>>(List(36) { 0L })
    private val _scrapeRateHistory = MutableStateFlow<List<Int>>(List(36) { 0 })
    internal val _steamGridDbTestStatus = MutableStateFlow(
        ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Saves right away and checks your SteamGridDB key"
        )
    )
    internal val _screenScraperTestStatus = MutableStateFlow(
        ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = "Saves right away and tests your ScreenScraper login"
        )
    )
    internal val _globalSearchRommResults = MutableStateFlow<List<RommRom>>(emptyList())
    internal var verifyRomJob: Job? = null
    internal var downloadToastClearJob: Job? = null

    private val telemetryHistoryPairFlow = combine(
        _downloadSpeedHistory,
        _scrapeRateHistory
    ) { dlHist, scrapeHist -> dlHist to scrapeHist }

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
        telemetryHistoryPairFlow,
        emulatorScanAndScraperPairFlow
    ) { report, verifying, permissions, historyPair, pairs ->
        val (scanPair, scraperPair) = pairs
        AuxUiBundle(
            detailRomVerification = report,
            isVerifyingDetailRom = verifying,
            systemPermissions = permissions,
            downloadSpeedHistory = historyPair.first,
            scrapeRateHistory = historyPair.second,
            emulatorScanResult = scanPair.first,
            isScanningEmulators = scanPair.second,
            steamGridDbTestStatus = scraperPair.first,
            screenScraperTestStatus = scraperPair.second
        )
    }

    internal val _biosReadinessByPlatform = MutableStateFlow<Map<String, PlatformBiosReadiness>>(emptyMap())
    internal val _activeSessionRaDetail = MutableStateFlow<RaGameDetail?>(null)
    internal val _detailMultiDiscSiblings = MutableStateFlow<List<MultiDiscEntry>>(emptyList())
    internal val _detailGameplayScreenshots = MutableStateFlow<List<String>>(emptyList())
    internal val _childPlaytimeStatus = MutableStateFlow<ChildPlaytimeStatus?>(null)
    internal val _libraryHealthReport = MutableStateFlow<LibraryHealthReport?>(null)
    internal val _isAuditingLibraryHealth = MutableStateFlow(false)
    internal val _isBusyStorageOperation = MutableStateFlow(false)

    private val matchedRaByGameIdFlow: StateFlow<Map<Long, RaGameProgressSummary>> = combine(
        rawAllGamesFlow,
        libraryRepo.platformsWithCount,
        raRepo.state.map { it.completionGames }.distinctUntilChanged()
    ) { games, platformsList, raGames ->
        if (games.isEmpty() || raGames.isEmpty()) {
            emptyMap()
        } else {
            val platformsById = platformsList.associate { it.platform.id to it.platform }
            val out = HashMap<Long, RaGameProgressSummary>(games.size)
            for (game in games) {
                val match = CrossServiceMatcher.matchLocalGameToRaProgress(
                    game = game,
                    platform = platformsById[game.platformId],
                    raGames = raGames
                )
                if (match != null) {
                    out[game.id] = match
                }
            }
            out
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyMap()
        )

    private val powerDetailAndHealthPairFlow = combine(
        _detailMultiDiscSiblings,
        _detailGameplayScreenshots,
        _libraryHealthReport,
        _isAuditingLibraryHealth,
        _isBusyStorageOperation
    ) { siblings, shots, report, auditing, busy ->
        Pair(siblings to shots, Triple(report, auditing, busy))
    }

    private val childStatsAndTimerFlow = combine(
        _childPlaytimeStatus,
        container.childActivityStatsStore.ledgerFlow
    ) { childTimer, childLedger ->
        childTimer to childLedger
    }

    private val powerUiFlow = combine(
        _biosReadinessByPlatform,
        matchedRaByGameIdFlow,
        _activeSessionRaDetail,
        childStatsAndTimerFlow,
        powerDetailAndHealthPairFlow
    ) { bios, matchedRa, sessionRa, (childTimer, childLedger), detailAndHealth ->
        val (detailPair, healthTriple) = detailAndHealth
        PowerUiBundle(
            biosReadinessByPlatform = bios,
            matchedRaByGameId = matchedRa,
            activeSessionRaDetail = sessionRa,
            detailMultiDiscSiblings = detailPair.first,
            detailGameplayScreenshots = detailPair.second,
            childPlaytimeStatus = childTimer,
            childActivityLedger = childLedger,
            libraryHealthReport = healthTriple.first,
            isAuditingLibraryHealth = healthTriple.second,
            isBusyStorageOperation = healthTriple.third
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
        val filterCompletionStatus: GameCompletionStatus? = null,
        val sortOrder: GameSortOrder = GameSortOrder.TITLE_ASC,
        val recentFolderSortOverridden: Boolean = false,
        val androidAppSortDescending: Boolean = false,
        val usesKidOsChrome: Boolean = false,
        val kidShelfTab: KidShelfTab = KidShelfTab.ALL_GAMES,
        val hideRegionClones: Boolean = false,
        val preferredRegionOrder: String = "USA,World,Europe,Japan"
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
        val effectiveSelectedRomId: Int? = null,
        val globalSearchRommResults: List<RommRom> = emptyList()
    )

    private val librarySettingsSliceFlow: Flow<Triple<Boolean, Boolean, String>> = settingsRepo.settingsFlow
        .map { s ->
            Triple(
                s.activeChildProfile?.usesKidOsChrome == true,
                s.hideRegionClones,
                s.preferredRegionOrder
            )
        }
        .distinctUntilChanged()

    private val libraryFilterSortSliceFlow: Flow<LibraryViewSlice> = combine(
        coordinator.state,
        librarySettingsSliceFlow
    ) { coord, (usesKidChrome, hideClones, regionOrder) ->
        LibraryViewSlice(
            activeSection = coord.activeSection,
            localLibraryViewMode = coord.localLibraryViewMode,
            openedConsoleId = coord.openedConsoleId,
            highlightedConsoleId = coord.highlightedConsoleId,
            selectedPlatformId = coord.selectedPlatformId,
            searchQuery = coord.searchQuery,
            filterOnlyFavorites = coord.filterOnlyFavorites,
            filterRegion = coord.filterRegion,
            filterCompletionStatus = coord.filterCompletionStatus,
            sortOrder = coord.sortOrder,
            recentFolderSortOverridden = coord.recentFolderSortOverridden,
            androidAppSortDescending = coord.androidAppSortDescending,
            usesKidOsChrome = usesKidChrome,
            kidShelfTab = coord.kidShelfTab,
            hideRegionClones = hideClones,
            preferredRegionOrder = regionOrder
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

        val sectionGames = if (slice.usesKidOsChrome) {
            when (slice.kidShelfTab) {
                KidShelfTab.FAVORITES -> index.favoriteGames
                KidShelfTab.ALL_GAMES,
                KidShelfTab.APPS -> allGames
            }
        } else {
            when (slice.activeSection) {
                FrontendSection.LOCAL_LIBRARY -> when (slice.openedConsoleId) {
                    ALL_GAMES_FOLDER_ID -> allGames
                    FAVORITES_FOLDER_ID -> index.favoriteGames
                    RECENT_FOLDER_ID -> index.recentGames
                    CURRENTLY_PLAYING_FOLDER_ID -> index.currentlyPlayingGames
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
        }

        val availableRegions = sectionGames
            .mapNotNull { it.region?.trim()?.takeIf { r -> r.isNotEmpty() } }
            .distinct()
            .sorted()

        val query = slice.searchQuery.trim()
        val filtered = if (
            query.isEmpty() &&
            !slice.filterOnlyFavorites &&
            slice.filterRegion == null &&
            slice.filterCompletionStatus == null
        ) {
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
                val matchesStatus = slice.filterCompletionStatus == null ||
                    GameCompletionStatus.fromRaw(game.completionStatus) == slice.filterCompletionStatus
                matchesQuery && matchesFav && matchesRegion && matchesStatus
            }
        }

        val regionCollapsed = if (slice.hideRegionClones && !slice.usesKidOsChrome && slice.filterRegion == null) {
            collapseRegionClones(filtered, parsePreferredRegionOrder(slice.preferredRegionOrder))
        } else {
            filtered
        }

        val isInRecentSmartView = slice.openedConsoleId == RECENT_FOLDER_ID ||
            slice.openedConsoleId == CURRENTLY_PLAYING_FOLDER_ID ||
            (slice.openedConsoleId == null && slice.localLibraryViewMode == LocalLibraryViewMode.RECENT)
        val effectiveSortOrder = when {
            slice.usesKidOsChrome -> GameSortOrder.TITLE_ASC
            isInRecentSmartView && !slice.recentFolderSortOverridden -> GameSortOrder.RECENTLY_PLAYED
            else -> slice.sortOrder
        }

        val sorted = when (effectiveSortOrder) {
            GameSortOrder.TITLE_ASC -> regionCollapsed.sortedBy { it.sortTitle.lowercase() }
            GameSortOrder.TITLE_DESC -> regionCollapsed.sortedByDescending { it.sortTitle.lowercase() }
            GameSortOrder.RECENTLY_PLAYED -> regionCollapsed.sortedWith(
                compareByDescending<GameEntity> { it.lastPlayedAt }
                    .thenBy { it.sortTitle.lowercase() }
            )
            GameSortOrder.RECENTLY_ADDED -> regionCollapsed.sortedWith(
                compareByDescending<GameEntity> { it.fileLastModifiedMs }
                    .thenByDescending { it.id }
            )
            GameSortOrder.MOST_PLAYED -> regionCollapsed.sortedWith(
                compareByDescending<GameEntity> { it.playtimeSeconds }
                    .thenBy { it.sortTitle.lowercase() }
            )
            GameSortOrder.RELEASE_DATE -> regionCollapsed.sortedWith(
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
            .distinctUntilChanged(),
        _globalSearchRommResults
    ) { (rawRommRoms, selectedRomId), allGames, (onlyLocal, filterRegion, sortOrder), globalSearchRomm ->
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
            GameSortOrder.RECENTLY_ADDED -> filteredRommRoms.sortedByDescending { it.id }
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
            effectiveSelectedRomId = effectiveSelectedRomId,
            globalSearchRommResults = globalSearchRomm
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
        opsAndRemoteFlow,
        powerUiFlow
    ) { base, sec, derived, opsRemoteAux, power ->
        val (ops, remote, aux) = opsRemoteAux
        val snap = base.sandbox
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

        val effectiveSelectedCollectionId = coord.selectedCollectionId
            ?: sec.collections.firstOrNull()?.collection?.id

        InfinityUiState(
            settings = snap.effectiveSettings,
            topology = base.topology,
            coordinator = coord.copy(
                inConsolesFolder = false,
                openedConsoleCategory = null,
                selectedPlatformId = displayed.effectivePlatformId,
                highlightedConsoleId = displayed.highlightedConsole?.id,
                selectedGameId = displayed.selectedGame?.id,
                selectedCollectionId = effectiveSelectedCollectionId
            ),
            platforms = snap.effectivePlatforms,
            consoleTiles = index.consoleTiles,
            consoleTiers = index.consoleTiers,
            rommConsoleTiers = derived.rommConsoleTiers,
            highlightedConsole = displayed.highlightedConsole,
            openedFolderTile = displayed.openedFolderTile,
            allGames = snap.effectiveGames,
            allGamesCount = snap.effectiveGames.size,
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
            scrapeRateHistory = aux.scrapeRateHistory,
            emulatorScanResult = aux.emulatorScanResult,
            isScanningEmulators = aux.isScanningEmulators,
            steamGridDbTestStatus = aux.steamGridDbTestStatus,
            screenScraperTestStatus = aux.screenScraperTestStatus,
            rawUnfilteredPlatforms = snap.rawPlatforms,
            rawUnfilteredGames = snap.rawGames,
            rawUnfilteredCollections = snap.rawCollections,
            rawUnfilteredAndroidApps = snap.rawAndroidApps,
            libraryStats = snap.libraryStats,
            biosReadinessByPlatform = power.biosReadinessByPlatform,
            matchedRaByGameId = power.matchedRaByGameId,
            activeSessionRaDetail = power.activeSessionRaDetail,
            detailMultiDiscSiblings = power.detailMultiDiscSiblings,
            detailGameplayScreenshots = power.detailGameplayScreenshots,
            childPlaytimeStatus = power.childPlaytimeStatus,
            childAllowlistSummaries = snap.childAllowlistSummaries,
            childActivityLedger = power.childActivityLedger,
            libraryHealthReport = power.libraryHealthReport,
            isAuditingLibraryHealth = power.isAuditingLibraryHealth,
            isBusyStorageOperation = power.isBusyStorageOperation,
            continuePlayingGame = index.recentGames.firstOrNull(),
            globalSearchRommResults = rommView.globalSearchRommResults,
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
                scrapeRateHistory = _scrapeRateHistory.value,
                emulatorScanResult = container.emulatorScanResult.value,
                isScanningEmulators = container.isScanningEmulators.value,
                steamGridDbTestStatus = _steamGridDbTestStatus.value,
                screenScraperTestStatus = _screenScraperTestStatus.value
            )
        )

    // Side effects: permissions snapshot, dynamic accent color & event-driven live download + scrape telemetry history
    init {
        refreshSystemPermissions()
        initializePowerFeatureWatchers()
        viewModelScope.launch {
            downloadManager.completedToastEvents.collect { title ->
                downloadToastClearJob?.cancel()
                coordinator.setDownloadCompletionToastMessage("Downloaded $title")
                downloadToastClearJob = launch {
                    delay(3_000L)
                    coordinator.setDownloadCompletionToastMessage(null)
                }
            }
        }
        viewModelScope.launch {
            combine(
                coordinator.state.map { Triple(it.activeSection, it.openedConsoleId, it.searchQuery.trim()) }.distinctUntilChanged(),
                settingsRepo.settingsFlow.map { it.globalSearchIncludeRomm && !it.isChildModeActive }.distinctUntilChanged(),
                rommRepo.state.map { Triple(it.isConnected, it.serverUrl, it.authHeader) }.distinctUntilChanged()
            ) { (section, openedId, query), includeRomm, (connected, baseUrl, authHeader) ->
                val activeGlobalSearch = section == FrontendSection.LOCAL_LIBRARY &&
                    (openedId == null || openedId == ALL_GAMES_FOLDER_ID) &&
                    query.length >= 2 &&
                    includeRomm &&
                    connected &&
                    baseUrl.isNotBlank() &&
                    !authHeader.isNullOrBlank()
                if (activeGlobalSearch) Triple(baseUrl, authHeader.orEmpty(), query) else null
            }
                .distinctUntilChanged()
                .collectLatest { params ->
                    if (params == null) {
                        _globalSearchRommResults.value = emptyList()
                        return@collectLatest
                    }
                    delay(280L)
                    val (baseUrl, authHeader, query) = params
                    val results = kotlinx.coroutines.withContext(Dispatchers.IO) {
                        container.rommClient.fetchRoms(
                            baseUrl = baseUrl,
                            authHeader = authHeader,
                            platformId = null,
                            searchTerm = query,
                            limit = 12,
                            offset = 0
                        ).getOrNull()?.items.orEmpty()
                    }
                    _globalSearchRommResults.value = results
                }
        }
        viewModelScope.launch {
            var latestDownloads: List<DownloadUiEntry> = emptyList()
            var samplerJob: Job? = null
            downloadManager.downloads.collect { list ->
                latestDownloads = list
                val hasActiveDownload = list.any {
                    it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED
                }
                if (hasActiveDownload && samplerJob?.isActive != true) {
                    samplerJob = launch {
                        var prevTotalBytes = latestDownloads
                            .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
                            .sumOf { it.effectiveDownloaded }
                        var prevSampleMs = System.currentTimeMillis()
                        var idleAfterFinishTicks = 0
                        while (isActive) {
                            val nowMs = System.currentTimeMillis()
                            val snapshot = latestDownloads
                            val downloading = snapshot.filter { it.statusEnum == DownloadStatus.DOWNLOADING }
                            val stillActive = snapshot.any {
                                it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED
                            }
                            val liveBps = downloading.sumOf { it.liveProgress?.bytesPerSecond ?: 0L }
                            val curTotalBytes = downloading.sumOf { it.effectiveDownloaded }
                            val deltaMs = (nowMs - prevSampleMs).coerceAtLeast(1L)
                            val deltaBytes = (curTotalBytes - prevTotalBytes).coerceAtLeast(0L)
                            val fallbackBps = if (deltaBytes > 0L) (deltaBytes * 1000L) / deltaMs else 0L
                            val sampleBps = if (liveBps > 0L) liveBps else fallbackBps
                            prevTotalBytes = curTotalBytes
                            prevSampleMs = nowMs

                            if (stillActive) {
                                idleAfterFinishTicks = 0
                                _downloadSpeedHistory.value = _downloadSpeedHistory.value.drop(1) + sampleBps
                            } else if (_downloadSpeedHistory.value.any { it > 0L }) {
                                // Keep curve populated briefly between queued ROMs, then settle smoothly
                                if (idleAfterFinishTicks < 2) {
                                    _downloadSpeedHistory.value = _downloadSpeedHistory.value.drop(1) + 0L
                                    idleAfterFinishTicks++
                                } else {
                                    break
                                }
                            } else {
                                break
                            }
                            delay(750L)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            container.metadataScraperManager.progress
                .map { it.isScraping }
                .distinctUntilChanged()
                .collectLatest { isScraping ->
                    if (!isScraping) return@collectLatest
                    val window = ArrayDeque<Pair<Long, Int>>()
                    val startMs = System.currentTimeMillis()
                    val startCompleted = container.metadataScraperManager.progress.value.completed
                    window.addLast(startMs to startCompleted)
                    while (container.metadataScraperManager.progress.value.isScraping) {
                        val nowMs = System.currentTimeMillis()
                        val completed = container.metadataScraperManager.progress.value.completed
                        window.addLast(nowMs to completed)
                        while (window.size > 2 && nowMs - window.first().first > 15_000L) {
                            window.removeFirst()
                        }
                        val oldest = window.first()
                        val elapsedMs = (nowMs - oldest.first).coerceAtLeast(1_000L)
                        val deltaItems = (completed - oldest.second).coerceAtLeast(0)
                        val itemsPerMin = if (deltaItems > 0) {
                            ((deltaItems.toDouble() * 60_000.0) / elapsedMs.toDouble()).toInt().coerceAtLeast(1)
                        } else if (completed > 0) {
                            val totalElapsed = (nowMs - startMs).coerceAtLeast(1_000L)
                            (((completed - startCompleted).coerceAtLeast(1).toDouble() * 60_000.0) / totalElapsed.toDouble())
                                .toInt()
                                .coerceAtLeast(1)
                        } else {
                            // Active warm-up pulse while first cover request is in flight
                            1
                        }
                        _scrapeRateHistory.value = _scrapeRateHistory.value.drop(1) + itemsPerMin
                        delay(1_000L)
                    }
                }
        }
        viewModelScope.launch {
            uiState
                .map { state ->
                    val activeSection = state.coordinator.activeSection
                    val childProfile = state.settings.activeChildProfile
                    val usesKidChrome = childProfile?.usesKidOsChrome == true
                    val onConsoleLevel1 = !usesKidChrome &&
                        activeSection == FrontendSection.LOCAL_LIBRARY &&
                        state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                        state.coordinator.openedConsoleId == null
                    val artPath = when {
                        activeSection != FrontendSection.LOCAL_LIBRARY -> null
                        onConsoleLevel1 -> null
                        else -> state.selectedGame?.coverArtPath ?: state.selectedGame?.heroArtPath
                    }
                    val consoleSignatureHex = when {
                        usesKidChrome || activeSection != FrontendSection.LOCAL_LIBRARY -> null
                        onConsoleLevel1 -> state.highlightedConsole?.accentHex
                        state.coordinator.openedConsoleId != null ->
                            state.openedFolderTile?.accentHex ?: state.selectedPlatform?.accentHex
                        else -> state.selectedPlatform?.accentHex
                    }?.takeIf { it.isNotBlank() }
                    val accentKey = if (childProfile != null) {
                        "CHILD:${childProfile.accentHex}:${childProfile.resolvedKidWorld.secondaryHex}"
                    } else {
                        state.settings.fixedAccentHex
                    }
                    listOf(
                        activeSection.name,
                        artPath.orEmpty(),
                        state.settings.dynamicAccentEnabled.toString(),
                        accentKey,
                        consoleSignatureHex.orEmpty()
                    )
                }
                .distinctUntilChanged()
                .collectLatest { values ->
                    val activeSection = FrontendSection.valueOf(values[0])
                    val artPath = values[1].ifBlank { null }
                    val dynamicEnabled = values[2].toBoolean()
                    val accentKey = values[3]
                    val consoleSignatureHex = values[4].ifBlank { null }

                    val (primaryArgb, secondaryArgb, fallbackHex) = if (accentKey.startsWith("CHILD:")) {
                        val parts = accentKey.removePrefix("CHILD:").split(':')
                        val pHex = parts.getOrNull(0).orEmpty().ifBlank { InfinityColors.DefaultAccentHex }
                        val sHex = parts.getOrNull(1).orEmpty().ifBlank { pHex }
                        Triple(
                            DynamicPaletteExtractor.parseColorArgb(pHex),
                            DynamicPaletteExtractor.parseColorArgb(sHex),
                            pHex
                        )
                    } else if (InfinityColors.isPerPageAuto(accentKey)) {
                        if (activeSection == FrontendSection.LOCAL_LIBRARY && consoleSignatureHex != null) {
                            val consolePrimary = DynamicPaletteExtractor.parseColorArgb(
                                consoleSignatureHex,
                                InfinityColors.LocalLibraryAccentArgb
                            )
                            val consoleSecondary = InfinityColors.complementarySecondaryArgb(consoleSignatureHex)
                            Triple(consolePrimary, consoleSecondary, consoleSignatureHex)
                        } else {
                            val palette = InfinityColors.sectionPalette(activeSection)
                            Triple(palette.primaryArgb, palette.secondaryArgb, InfinityColors.DefaultAccentHex)
                        }
                    } else {
                        val customPrimary = DynamicPaletteExtractor.parseColorArgb(accentKey)
                        val customSecondary = InfinityColors.complementarySecondaryArgb(accentKey)
                        Triple(customPrimary, customSecondary, accentKey)
                    }
                    if (activeSection != FrontendSection.LOCAL_LIBRARY || !dynamicEnabled) {
                        coordinator.setAccentColors(
                            unifiedArgb = primaryArgb,
                            secondaryArgb = secondaryArgb,
                            backdropGlowArgb = primaryArgb
                        )
                        return@collectLatest
                    }
                    val cachedBackdropArgb = if (artPath.isNullOrBlank()) {
                        primaryArgb
                    } else {
                        DynamicPaletteExtractor.peekCachedAccentArgb(artPath)
                    }
                    if (cachedBackdropArgb != null) {
                        coordinator.setAccentColors(
                            unifiedArgb = primaryArgb,
                            secondaryArgb = secondaryArgb,
                            backdropGlowArgb = cachedBackdropArgb
                        )
                        return@collectLatest
                    }
                    // Cache miss: apply console/page dual-tone pair immediately, then debounce + yield during rapid scroll bursts
                    coordinator.setAccentColors(
                        unifiedArgb = primaryArgb,
                        secondaryArgb = secondaryArgb,
                        backdropGlowArgb = primaryArgb
                    )
                    delay(220L)
                    UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                    val backdropArgb = DynamicPaletteExtractor.extractAccentArgb(
                        context = container.appContext,
                        imagePathOrUri = artPath,
                        fallbackHex = fallbackHex,
                        dynamicEnabled = true
                    )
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

    @Volatile
    var lastGamepadBoundaryBump: Boolean = false
        private set

    internal fun recordBoundaryBump() {
        lastGamepadBoundaryBump = true
        com.infinityfe.app.ui.input.ControllerFeedback.markBoundaryBump()
    }

    fun cycleSection(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        return coordinator.cycleSection(delta)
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

    fun stepConsoleBrandFilterClamped(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val state = uiState.value
        val filterIds = state.consoleTiers.filter { it.tiles.isNotEmpty() }.map { it.tier.id }
        val (nextFilter, outcome) = coordinator.stepConsoleBrandFilterClamped(filterIds, delta)
        if (outcome == com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED) {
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
        return outcome
    }

    fun cycleConsoleBrandFilter(delta: Int) {
        stepConsoleBrandFilterClamped(delta)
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

    fun stepRommBrandFilterClamped(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        val state = uiState.value
        val filterIds = state.rommConsoleTiers.filter { it.tiles.isNotEmpty() }.map { it.tier.id }
        val (nextFilter, outcome) = coordinator.stepRommBrandFilterClamped(filterIds, delta)
        if (outcome == com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED) {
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
        return outcome
    }

    fun cycleRommBrandFilter(delta: Int) {
        stepRommBrandFilterClamped(delta)
    }

    fun setConsoleBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        coordinator.setConsoleBrowseLayoutMode(mode)
    }

    fun cycleConsoleBrowseLayoutMode(delta: Int = 1) {
        coordinator.cycleConsoleBrowseLayoutMode(delta)
    }

    fun setGameBrowseLayoutMode(mode: GameBrowseLayoutMode) {
        coordinator.setGameBrowseLayoutMode(mode)
        rememberCurrentConsoleBrowsePrefs()
    }

    fun cycleGameBrowseLayoutMode(delta: Int = 1) {
        coordinator.cycleGameBrowseLayoutMode(delta)
        rememberCurrentConsoleBrowsePrefs()
    }

    fun jumpLocalLibraryCarouselGroup(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        return stepConsoleBrandFilterClamped(delta)
    }

    fun moveLocalLibraryCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val tiles = orderFlatCoverflowTiles(
            tiers = state.consoleTiers,
            activeBrandFilterId = state.coordinator.consoleBrandFilterId
        )
        if (tiles.isEmpty()) {
            recordBoundaryBump()
            return
        }
        val curIdx = tiles.indexOfFirst { it.id == state.highlightedConsole?.id }.coerceAtLeast(0)
        val layoutMode = state.coordinator.consoleBrowseLayoutMode
        val nextIdx = when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID ->
                stepLockedGridIndex(
                    currentIndex = curIdx,
                    itemCount = tiles.size,
                    deltaCol = deltaX,
                    deltaRow = 0,
                    columns = LOCKED_GRID_COLUMNS
                )
            GameBrowseLayoutMode.COVERFLOW_3D ->
                if (shouldUseCircularCarouselWrap(tiles.size)) {
                    (curIdx + deltaX).mod(tiles.size)
                } else {
                    (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
                }
            GameBrowseLayoutMode.COMPACT_LIST ->
                (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
        }
        if (nextIdx == curIdx) {
            recordBoundaryBump()
            return
        }
        val next = tiles[nextIdx]
        coordinator.highlightConsole(next.id, classifyBrandTier(next).id)
    }

    fun moveLocalLibraryCarouselTier(deltaTier: Int) {
        cycleConsoleBrandFilter(deltaTier)
    }

    fun moveLocalLibraryConsoleGridVertical(deltaRow: Int, columns: Int) {
        val state = uiState.value
        val tiles = orderFlatCoverflowTiles(
            tiers = state.consoleTiers,
            activeBrandFilterId = state.coordinator.consoleBrandFilterId
        )
        if (tiles.isEmpty()) {
            recordBoundaryBump()
            return
        }
        val safeCols = columns.coerceAtLeast(1)
        val curIdx = tiles.indexOfFirst { it.id == state.highlightedConsole?.id }.coerceAtLeast(0)
        val nextIdx = if (safeCols > 1) {
            stepLockedGridIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                deltaCol = 0,
                deltaRow = deltaRow,
                columns = safeCols
            )
        } else {
            stepLockedListIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                delta = deltaRow
            )
        }
        if (nextIdx == curIdx) {
            recordBoundaryBump()
            return
        }
        val next = tiles[nextIdx]
        coordinator.highlightConsole(next.id, classifyBrandTier(next).id)
    }

    fun moveRommCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val tiles = orderFlatCoverflowTiles(
            tiers = state.rommConsoleTiers,
            activeBrandFilterId = state.coordinator.rommBrandFilterId
        )
        if (tiles.isEmpty()) {
            recordBoundaryBump()
            return
        }
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val curIdx = tiles.indexOfFirst { it.id == currentTileId }.coerceAtLeast(0)
        val layoutMode = state.coordinator.consoleBrowseLayoutMode
        val nextIdx = when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID ->
                stepLockedGridIndex(
                    currentIndex = curIdx,
                    itemCount = tiles.size,
                    deltaCol = deltaX,
                    deltaRow = 0,
                    columns = LOCKED_GRID_COLUMNS
                )
            GameBrowseLayoutMode.COVERFLOW_3D ->
                if (shouldUseCircularCarouselWrap(tiles.size)) {
                    (curIdx + deltaX).mod(tiles.size)
                } else {
                    (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
                }
            GameBrowseLayoutMode.COMPACT_LIST ->
                (curIdx + deltaX).coerceIn(0, tiles.lastIndex)
        }
        if (nextIdx == curIdx) {
            recordBoundaryBump()
            return
        }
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
        val tiles = orderFlatCoverflowTiles(
            tiers = state.rommConsoleTiers,
            activeBrandFilterId = state.coordinator.rommBrandFilterId
        )
        if (tiles.isEmpty()) {
            recordBoundaryBump()
            return
        }
        val safeCols = columns.coerceAtLeast(1)
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val curIdx = tiles.indexOfFirst { it.id == currentTileId }.coerceAtLeast(0)
        val nextIdx = if (safeCols > 1) {
            stepLockedGridIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                deltaCol = 0,
                deltaRow = deltaRow,
                columns = safeCols
            )
        } else {
            stepLockedListIndex(
                currentIndex = curIdx,
                itemCount = tiles.size,
                delta = deltaRow
            )
        }
        if (nextIdx == curIdx) {
            recordBoundaryBump()
            return
        }
        val next = tiles[nextIdx]
        parseRommPlatformTileId(next.id)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, classifyBrandTier(next).id)
        }
    }

    fun jumpRommCarouselTier(deltaTier: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
        return stepRommBrandFilterClamped(deltaTier)
    }

    fun cycleOpenedLibraryFolder(delta: Int) {
        val state = uiState.value
        val tiles = state.consoleTiles
        if (tiles.isEmpty()) return
        val currentId = state.coordinator.openedConsoleId ?: state.highlightedConsole?.id
        val idx = tiles.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val next = tiles[(idx + delta).mod(tiles.size)]
        coordinator.openConsole(next.id, classifyBrandTier(next).id)
        restoreConsoleBrowsePrefsFor(next.id)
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
        val tile = uiState.value.consoleTiles.firstOrNull { it.id == consoleId }
        val isHardwareConsoleShelf = tile?.kind == ConsoleTileKind.ROM_PLATFORM
        if (isHardwareConsoleShelf) {
            InfinityAudioBridge.playUiSound(resolveConsoleEntrySoundKind(consoleId))
        } else if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
        }
        coordinator.openConsole(consoleId, tile?.let { classifyBrandTier(it).id })
        restoreConsoleBrowsePrefsFor(consoleId)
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
        if (gameId != null) {
            rememberCurrentConsoleLastGame(gameId)
        }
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
            restoreConsoleBrowsePrefsFor(next.id)
        } else {
            coordinator.highlightConsole(next.id, tierId)
        }
    }

    fun moveGameSelection(deltaX: Int, deltaY: Int, columns: Int) {
        val state = uiState.value
        val games = state.displayedGames
        if (games.isEmpty()) {
            recordBoundaryBump()
            return
        }
        val currentId = state.selectedGame?.id
        val currentIdx = games.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val wrapCircularly = deltaY == 0 &&
            state.coordinator.gameBrowseLayoutMode == GameBrowseLayoutMode.COVERFLOW_3D &&
            shouldUseCircularCarouselWrap(games.size)
        val nextIdx = when {
            wrapCircularly -> (currentIdx + deltaX).mod(games.size)
            state.coordinator.gameBrowseLayoutMode == GameBrowseLayoutMode.POSTER_GRID ->
                stepLockedGridIndex(
                    currentIndex = currentIdx,
                    itemCount = games.size,
                    deltaCol = deltaX,
                    deltaRow = deltaY,
                    columns = columns.coerceAtLeast(1)
                )
            else ->
                stepLockedListIndex(
                    currentIndex = currentIdx,
                    itemCount = games.size,
                    delta = deltaX + deltaY
                )
        }
        if (nextIdx != currentIdx) {
            val nextId = games[nextIdx].id
            coordinator.selectGame(nextId)
            rememberCurrentConsoleLastGame(nextId)
        } else {
            recordBoundaryBump()
        }
    }

    // --- Gamepad Navigation (implementations in InfinityViewModelGamepad.kt) ---
    fun handleCompanionGamepadAction(action: GamepadAction): Boolean =
        handleCompanionGamepadActionImpl(action)

    fun openSearchFromController(): Boolean =
        openSearchFromControllerImpl()

    @Suppress("UNUSED_PARAMETER")
    fun handleGamepadAction(action: GamepadAction, gridColumns: Int = 4): Boolean {
        lastGamepadBoundaryBump = false
        com.infinityfe.app.ui.input.ControllerFeedback.consumeBoundaryBump()
        when (action) {
            GamepadAction.UP,
            GamepadAction.DOWN,
            GamepadAction.LEFT,
            GamepadAction.RIGHT,
            GamepadAction.PREV_PLATFORM,
            GamepadAction.NEXT_PLATFORM,
            GamepadAction.PREV_SECTION,
            GamepadAction.NEXT_SECTION -> UserInteractionThrottle.markNavigationBurst()
            else -> UserInteractionThrottle.markUserActivity()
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

    fun setSortOrder(order: GameSortOrder) {
        coordinator.setSortOrder(order)
        rememberCurrentConsoleBrowsePrefs()
    }
    fun cycleSortOrder() {
        coordinator.cycleSortOrder()
        rememberCurrentConsoleBrowsePrefs()
    }
    fun toggleAndroidAppSortOrder() = coordinator.toggleAndroidAppSortOrder()
    fun setFilterRegion(region: String?) = coordinator.setFilterRegion(region)
    fun toggleFilterFavorites() = coordinator.toggleFilterFavorites()

    // --- ROM Verification, Game/App Launch & Emulators (InfinityViewModelLaunchAndEmulators.kt) ---
    fun openDetails(gameId: Long) = openDetailsImpl(gameId)
    fun closeDetails() = closeDetailsImpl()
    fun verifyDetailGameRom() = verifyDetailGameRomImpl()
    fun dismissLaunchFallback() = coordinator.closeLaunchFallback()
    fun executeLaunchFallbackAction(action: FallbackDialogAction) = executeLaunchFallbackActionImpl(action)
    fun resolveEmulator(game: GameEntity, platform: PlatformEntity): ResolvedEmulator? = resolveEmulatorImpl(game, platform)
    fun dismissGameSwitchPrompt() = coordinator.closeGameSwitchPrompt()
    fun executeGameSwitchPromptAction(index: Int = uiState.value.coordinator.gameSwitchPromptFocusIndex) =
        executeGameSwitchPromptActionImpl(index)
    fun launchGame(game: GameEntity, explicitProfileOverride: EmulatorProfile? = null) =
        launchGameImpl(game, explicitProfileOverride)
    fun onHostResumedCheckRetroArchSwitchBounce() = onHostResumedCheckRetroArchSwitchBounceImpl()
    fun launchLocalGameById(gameId: Long) = launchLocalGameByIdImpl(gameId)
    fun launchAndroidAppSmart(packageName: String, explicitOnBottom: Boolean? = null) =
        launchAndroidAppSmartImpl(packageName, explicitOnBottom)
    fun launchAndroidApp(packageName: String, onBottomScreen: Boolean) =
        launchAndroidAppImpl(packageName, onBottomScreen)
    fun executeAppQuickAction(app: AndroidAppInfo, action: AppQuickActionItem) =
        executeAppQuickActionImpl(app, action)

    fun openEmulatorPickerForPlatform(platformId: String) = coordinator.openEmulatorPickerForPlatform(platformId)
    fun openEmulatorPickerForGame(gameId: Long) = coordinator.openEmulatorPickerForGame(gameId)
    fun closeEmulatorPicker() = coordinator.closeEmulatorPicker()
    fun setFocusedEmulatorPickerItem(title: String?, subtitle: String?) =
        coordinator.setFocusedEmulatorPickerItem(title, subtitle)

    fun setPlatformDefaultEmulator(platformId: String, emulatorId: String?) {
        if (!uiState.value.settings.onboardingComplete) {
            coordinator.markWizardStepEdited(5)
        }
        viewModelScope.launch { libraryRepo.setPlatformDefaultEmulator(platformId, emulatorId) }
    }

    fun resetAllPlatformEmulatorOverrides() = resetAllPlatformEmulatorOverridesImpl()
    fun autoDetectAndAssignEmulators() = autoDetectAndAssignEmulatorsImpl()
    fun assignManualAppToPlatform(platformId: String, app: AndroidAppInfo) =
        assignManualAppToPlatformImpl(platformId, app)
    fun assignManualAppToGame(gameId: Long, platformId: String, app: AndroidAppInfo) =
        assignManualAppToGameImpl(gameId, platformId, app)
    fun assignManualCoreToPlatform(platformId: String, corePath: String, coreLabel: String? = null) =
        assignManualCoreToPlatformImpl(platformId, corePath, coreLabel)
    fun assignManualCoreToGame(gameId: Long, platformId: String, corePath: String, coreLabel: String? = null) =
        assignManualCoreToGameImpl(gameId, platformId, corePath, coreLabel)

    fun saveCustomEmulator(emulator: CustomEmulatorEntity) {
        viewModelScope.launch {
            libraryRepo.saveCustomEmulator(emulator)
            coordinator.postStatus("Saved custom emulator ${emulator.name}")
        }
    }

    fun deleteCustomEmulator(id: String) {
        viewModelScope.launch { libraryRepo.deleteCustomEmulator(id) }
    }

    // --- Active Playtime Session & Game Metadata ---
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

    fun endActiveSession(closeRunningGame: Boolean = false) {
        val stateBeforeEnd = uiState.value
        val suspendedBeforeEnd = stateBeforeEnd.coordinator.suspendedSession
        val activeBeforeEnd = stateBeforeEnd.coordinator.activeSession
        val completed = coordinator.endGameSession()

        if (closeRunningGame) {
            pendingRetroArchSwitchRetry = null
            pendingLaunchAfterForceStop = null
            coordinator.setSuspendedSession(null)

            val targetPkg = suspendedBeforeEnd?.packageName?.takeIf { it.isNotBlank() }
                ?: activeBeforeEnd?.androidPackageName?.takeIf { it.isNotBlank() }
            val targetName = suspendedBeforeEnd?.emulatorName?.takeIf { it.isNotBlank() }
                ?: activeBeforeEnd?.emulatorName?.takeIf { it.isNotBlank() }
                ?: activeBeforeEnd?.title
                ?: "running game"
            val isRetroArch = suspendedBeforeEnd?.isRetroArch == true ||
                targetPkg in com.infinityfe.app.emulator.EmulatorLauncher.RETROARCH_PACKAGES
            val sinceWallMs = suspendedBeforeEnd?.launchedAtWallMs
                ?: activeBeforeEnd?.startedAtMs
                ?: 0L
            val primaryDisplayId = stateBeforeEnd.topology.primaryDisplay?.id
                ?: android.view.Display.DEFAULT_DISPLAY

            // 1. Immediately bring Infinity's Top Screen launcher forward so the game leaves Display 0
            container.emulatorLauncher.bringLauncherToFrontOnDisplay(
                context = container.appContext,
                launcherActivityClass = com.infinityfe.app.MainActivity::class.java,
                primaryDisplayId = primaryDisplayId
            )

            // 2. Try closing the emulator process directly; if Android blocks silent termination,
            //    open Android App Info on Display 0 for 1-tap Force Stop.
            if (!targetPkg.isNullOrBlank()) {
                val packagesToKill = buildSet {
                    add(targetPkg)
                    if (isRetroArch) {
                        addAll(com.infinityfe.app.emulator.EmulatorLauncher.RETROARCH_PACKAGES)
                    }
                }
                viewModelScope.launch {
                    val confirmedExited = withContext(Dispatchers.IO) {
                        delay(180L)
                        container.emulatorLauncher.killBackgroundEmulatorPackages(
                            context = container.appContext,
                            packageNames = packagesToKill
                        )
                        delay(180L)
                        container.emulatorLauncher.hasPackageExitedSince(
                            context = container.appContext,
                            packageName = targetPkg,
                            sinceWallMs = sinceWallMs,
                            hasUsageStatsPermission = stateBeforeEnd.systemPermissions.usageStatsAccess
                        )
                    }
                    if (com.infinityfe.app.display.shouldOpenAppInfoForForceStop(
                            packageName = targetPkg,
                            hasConfirmedExit = confirmedExited,
                            userRequestedClose = true
                        )
                    ) {
                        coordinator.postStatus("Tap Force Stop to finish closing $targetName")
                        container.emulatorLauncher.openAppInfoForForceStop(
                            context = container.appContext,
                            packageName = targetPkg,
                            targetDisplayId = primaryDisplayId
                        )
                    } else {
                        coordinator.postStatus("Closed $targetName")
                    }
                }
            }
        }

        if (completed == null) return
        viewModelScope.launch(Dispatchers.IO) {
            container.playtimeSessionTracker.clearSession()
            if (PlaytimePolicy.isRecordable(completed.elapsedSeconds)) {
                if (completed.childProfileIndex in 0 until MAX_CHILD_PROFILES) {
                    val pkg = completed.androidPackageName
                    if (!pkg.isNullOrBlank()) {
                        container.childActivityStatsStore.recordChildAndroidAppSession(
                            profileIndex = completed.childProfileIndex,
                            packageName = pkg,
                            appLabel = completed.title,
                            elapsedSeconds = completed.elapsedSeconds,
                            startedAtEpochMs = completed.startedAtMs.takeIf { it > 0L }
                                ?: (System.currentTimeMillis() - completed.elapsedSeconds * 1000L)
                        )
                    } else if (completed.gameId > 0L) {
                        container.childActivityStatsStore.recordChildGameSession(
                            profileIndex = completed.childProfileIndex,
                            gameId = completed.gameId,
                            title = completed.title,
                            platformId = completed.platformId,
                            platformName = completed.platformName,
                            elapsedSeconds = completed.elapsedSeconds,
                            startedAtEpochMs = completed.startedAtMs.takeIf { it > 0L }
                                ?: (System.currentTimeMillis() - completed.elapsedSeconds * 1000L)
                        )
                    }
                } else {
                    container.playtimeSessionTracker.recordDailyPlaytime(completed.elapsedSeconds)
                    if (completed.gameId > 0L) {
                        libraryRepo.addPlaytime(completed.gameId, completed.elapsedSeconds)
                    }
                }
                if (completed.elapsedSeconds >= 15L && completed.title.isNotBlank()) {
                    showConsoleAlert(
                        kind = ConsoleAlertKind.PLAYTIME_RETURN,
                        title = completed.title,
                        detail = formatPlaytimeGainLabel(completed.elapsedSeconds),
                        playChime = true
                    )
                }
            }
            val latest = uiState.value
            downloadManager.resumeGameplayPausedDownloads(
                authHeader = latest.rommState.authHeader,
                settings = latest.settings,
                platforms = latest.platforms.map { it.platform }
            )
            runCatching {
                com.infinityfe.app.storage.SaveVaultManager.performRollingAutoBackupIfChanged(
                    context = container.appContext,
                    settings = latest.settings
                )
            }
            if (raRepo.state.value.isLoggedIn) {
                runCatching { raRepo.refreshAll() }
            }
            if (rommRepo.state.value.isConnected) {
                runCatching { rommRepo.refreshPlatforms() }
            }
        }
    }

    fun onHomeButtonPressed() {
        pendingRetroArchSwitchRetry = null
        pendingLaunchAfterForceStop = null
        container.displayTopologyManager.refresh()
        val hadActiveSession = coordinator.state.value.activeSession != null
        endActiveSession(closeRunningGame = false)
        if (!hadActiveSession && uiState.value.isDualScreenActive) {
            coordinator.onHomeRestoreCompanionOnly()
        } else {
            coordinator.handleHomeIntentReset()
        }
    }

    fun toggleFavorite(gameId: Long) {
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            val settings = uiState.value.settings
            if (settings.isChildModeActive) {
                val idx = settings.activeChildProfileIndex
                libraryRepo.setGameChildFavoriteMask(gameId, game.childFavoriteMask.toggleChildProfile(idx))
            } else {
                libraryRepo.setGameFavorite(gameId, !game.isFavorite)
            }
        }
    }

    fun toggleHidden(gameId: Long) {
        if (uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            libraryRepo.setGameHidden(gameId, !game.isHidden)
        }
    }

    fun updateNotes(gameId: Long, notes: String) {
        if (uiState.value.settings.isChildModeActive) return
        viewModelScope.launch {
            libraryRepo.updateGameNotes(gameId, notes)
            if (coordinator.state.value.activeSession?.gameId == gameId) {
                coordinator.updateActiveSessionNotes(notes)
            }
        }
    }

    fun setGameEmulatorOverride(gameId: Long, emulatorId: String?) {
        if (uiState.value.settings.isChildModeActive) return
        viewModelScope.launch {
            libraryRepo.setGameEmulatorOverride(gameId, emulatorId)
        }
    }

    fun createCollection(name: String, description: String = "") {
        if (name.isBlank() || uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch {
            val id = libraryRepo.createCollection(name, description)
            coordinator.selectCollection(id)
        }
    }

    fun renameCollection(collectionId: Long, name: String, description: String = "") {
        if (name.isBlank() || isSmartCollectionId(collectionId) || uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch {
            libraryRepo.renameCollection(collectionId, name, description)
        }
    }

    fun deleteCollection(collectionId: Long) {
        if (isSmartCollectionId(collectionId) || uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch {
            libraryRepo.deleteCollection(collectionId)
            if (coordinator.state.value.selectedCollectionId == collectionId) {
                coordinator.selectCollection(null)
            }
        }
    }

    fun toggleGameInCollection(collectionId: Long, gameId: Long, member: Boolean) {
        if (isSmartCollectionId(collectionId) || uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch {
            libraryRepo.setGameInCollection(collectionId, gameId, member)
        }
    }

    // --- App Drawer, Bottom Dock & Custom App Folders (InfinityViewModelSettingsAndApps.kt) ---
    fun refreshAndroidApps() {
        viewModelScope.launch {
            container.refreshInstalledPackagesAndApps(force = true)
        }
    }

    fun openAppDrawer(
        controllerFocused: Boolean = false,
        assignDockSlot: Int? = null,
        showOnPrimaryTop: Boolean = false
    ) = openAppDrawerImpl(controllerFocused, assignDockSlot, showOnPrimaryTop)

    fun closeAppDrawer() = closeAppDrawerImpl()
    fun toggleAppDrawer(controllerFocused: Boolean = false) = toggleAppDrawerImpl(controllerFocused)
    fun setAppDrawerSearchQuery(query: String) = coordinator.setAppDrawerSearchQuery(query)
    fun selectAppDrawerPackage(packageName: String?) = coordinator.selectAppDrawerPackage(packageName)
    fun openAppDrawerActionMenu(packageName: String, slotIndex: Int? = null) {
        if (uiState.value.settings.isChildModeActive) return
        coordinator.openAppDrawerActionMenu(packageName = packageName, slotIndex = slotIndex)
    }
    fun closeAppDrawerActionMenu() = coordinator.closeAppDrawerActionMenu()

    fun setBottomDockEnabled(enabled: Boolean) = setBottomDockEnabledImpl(enabled)
    fun setAutoHideBottomDock(enabled: Boolean) = setAutoHideBottomDockImpl(enabled)
    fun setBottomDockSlotCount(count: Int) = setBottomDockSlotCountImpl(count)
    fun swapBottomDockSlots(fromIndex: Int, toIndex: Int) = swapBottomDockSlotsImpl(fromIndex, toIndex)
    fun setBottomDockEditMode(enabled: Boolean) {
        if (uiState.value.settings.isChildModeActive) return
        coordinator.setBottomDockEditMode(enabled)
    }
    fun setBottomDockSlot(slotIndex: Int, packageName: String?) {
        if (uiState.value.settings.isChildModeActive) return
        setBottomDockSlotImpl(slotIndex, packageName)
    }
    fun clearAllBottomDockSlots() = clearAllBottomDockSlotsImpl()

    fun toggleAppFavorite(packageName: String) {
        viewModelScope.launch {
            val settings = uiState.value.settings
            if (settings.isChildModeActive) {
                val idx = settings.activeChildProfileIndex
                val app = uiState.value.rawUnfilteredAndroidApps.firstOrNull { it.packageName == packageName }
                    ?: uiState.value.androidApps.firstOrNull { it.packageName == packageName }
                val curMask = app?.childFavoriteMask ?: 0
                appsRepo.setChildFavoriteMask(packageName, curMask.toggleChildProfile(idx))
            } else {
                appsRepo.toggleFavorite(packageName)
            }
        }
    }

    fun toggleAppHidden(packageName: String) {
        if (uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch { appsRepo.toggleHidden(packageName) }
    }

    fun setAppPinnedGame(packageName: String, pinned: Boolean) {
        if (uiState.value.settings.isDestructiveActionsLocked) return
        viewModelScope.launch { appsRepo.setPinnedGame(packageName, pinned) }
    }

    fun createAppFolder(name: String, accentHex: String) = createAppFolderImpl(name, accentHex)
    fun renameAppFolder(folderId: Long, name: String, accentHex: String) = renameAppFolderImpl(folderId, name, accentHex)
    fun deleteAppFolder(folderId: Long) = deleteAppFolderImpl(folderId)

    fun setAppInFolder(folderId: Long, packageName: String, member: Boolean) {
        viewModelScope.launch {
            appsRepo.setAppInFolder(folderId, packageName, member)
        }
    }

    fun setAppPreferredDisplayMode(packageName: String, mode: String) {
        viewModelScope.launch { appsRepo.setPreferredDisplayMode(packageName, mode) }
    }

    // --- Artwork, Scraping, RomM, RetroAchievements & Storage (InfinityViewModelRemoteAndMedia.kt) ---
    fun setCustomArtworkFromUri(gameId: Long, kind: String, uri: Uri) =
        setCustomArtworkFromUriImpl(gameId, kind, uri)
    fun scrapeSingleGame(gameId: Long, customQuery: String? = null) =
        scrapeSingleGameImpl(gameId, customQuery)
    fun triggerBatchScrape(onlyMissingCover: Boolean) = triggerBatchScrapeImpl(onlyMissingCover)
    fun cancelBatchScrape() = container.metadataScraperManager.cancelBatch()
    fun clearScrapeHistory() = container.metadataScraperManager.clearHistory()

    fun saveScraperCredentials(steamGridKey: String, ssUser: String, ssPass: String) =
        saveScraperCredentialsImpl(steamGridKey, ssUser, ssPass)
    fun testAndSaveSteamGridDb(steamGridKey: String, ssUser: String, ssPass: String) =
        testAndSaveSteamGridDbImpl(steamGridKey, ssUser, ssPass)
    fun testAndSaveScreenScraper(steamGridKey: String, ssUser: String, ssPass: String) =
        testAndSaveScreenScraperImpl(steamGridKey, ssUser, ssPass)

    fun connectRomm(
        serverUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ) = connectRommImpl(serverUrl, authMode, username, password, apiToken)

    fun disconnectRomm() = disconnectRommImpl()
    fun refreshRommPlatforms() {
        viewModelScope.launch { runCatching { rommRepo.refreshPlatforms() } }
    }
    fun highlightRommPlatform(platformId: Int?) = highlightRommPlatformImpl(platformId)
    fun openRommPlatform(platformId: Int) = openRommPlatformImpl(platformId)
    fun selectRommCollection(collectionId: Int) {
        viewModelScope.launch { runCatching { rommRepo.selectCollection(collectionId) } }
    }
    fun closeOpenedRommPlatform() = closeOpenedRommPlatformImpl()
    fun searchRommRoms(query: String) {
        viewModelScope.launch { runCatching { rommRepo.searchRoms(query) } }
    }
    fun loadMoreRommRoms() {
        viewModelScope.launch { runCatching { rommRepo.loadMoreRoms() } }
    }
    fun selectRommRom(romId: Int?) = selectRommRomImpl(romId)
    fun cycleRommSortOrder() = coordinator.cycleRommSortOrder()
    fun setRommFilterRegion(region: String?) = coordinator.setRommFilterRegion(region)
    fun toggleRommFilterLocal() = coordinator.toggleRommFilterLocal()
    fun clearRommFilters() = coordinator.clearRommFilters()
    fun downloadRommRom(rom: RommRom) = downloadRommRomImpl(rom)

    fun setDownloadTab(tab: DownloadsFilterTab) = coordinator.setDownloadTab(tab)
    fun selectDownloadItem(downloadId: Long?) = coordinator.selectDownloadItem(downloadId)
    fun selectScrapeItem(gameId: Long?) = coordinator.selectScrapeItem(gameId)
    fun pauseDownload(downloadId: Long) {
        downloadManager.pauseDownload(downloadId)
        coordinator.postStatus("Download paused — partial file kept to resume")
    }
    fun resumeDownload(downloadId: Long) = resumeDownloadImpl(downloadId)
    fun cancelDownload(downloadId: Long) {
        downloadManager.cancelDownload(downloadId)
        coordinator.postStatus("Download stopped")
    }
    fun retryDownload(downloadId: Long) = retryDownloadImpl(downloadId)
    fun clearFinishedDownloads() = downloadManager.clearFinishedDownloads()
    fun deleteDownloadRecord(downloadId: Long, deleteLocalFile: Boolean = false) =
        downloadManager.deleteDownloadRecord(downloadId, deleteLocalFile)

    fun requestDeleteDownload(downloadId: Long) {
        val entry = uiState.value.downloads.firstOrNull { it.entity.id == downloadId }
        if (entry != null && entry.statusEnum == DownloadStatus.COMPLETED) {
            coordinator.openCompletedDownloadDeletePrompt(downloadId)
        } else {
            downloadManager.deleteDownloadRecord(downloadId, deleteLocalFile = false)
            coordinator.postStatus("Removed from Downloads")
        }
    }

    fun confirmDeleteCompletedDownload(deleteLocalFile: Boolean) {
        val id = coordinator.state.value.pendingCompletedDownloadDeleteId ?: return
        coordinator.closeCompletedDownloadDeletePrompt()
        downloadManager.deleteDownloadRecord(id, deleteLocalFile = deleteLocalFile)
        coordinator.postStatus(
            if (deleteLocalFile) "Removed entry and deleted ROM file" else "Removed from Downloads list"
        )
    }

    fun dismissDeleteCompletedDownload() = coordinator.closeCompletedDownloadDeletePrompt()

    fun removeScrapeItem(gameId: Long) {
        container.metadataScraperManager.removeScrapeItem(gameId)
        if (coordinator.state.value.selectedScrapeGameId == gameId) {
            coordinator.selectScrapeItem(null)
        }
    }

    fun loginRetroAchievements(username: String, webApiKey: String) =
        loginRetroAchievementsImpl(username, webApiKey)
    fun logoutRetroAchievements() = logoutRetroAchievementsImpl()
    fun refreshRetroAchievements() {
        viewModelScope.launch { raRepo.refreshAll() }
    }
    fun selectRaSubTab(tab: RaSubTab) = raRepo.selectSubTab(tab)
    fun setRaGameFilter(filter: RaGameFilter) = raRepo.setGameFilter(filter)
    fun setRaSearchQuery(query: String) = raRepo.setSearchQuery(query)
    fun selectRaGame(gameId: Int) {
        viewModelScope.launch { raRepo.selectGame(gameId) }
    }
    fun closeSelectedRaGame() = raRepo.closeSelectedGame()
    fun setRaAchievementFilter(filter: RaAchievementFilter) = raRepo.setAchievementFilter(filter)
    fun setRaAchievementSort(sort: RaAchievementSort) = raRepo.setAchievementSort(sort)
    fun togglePlanAchievement(gameDetail: RaGameDetail, achievement: RaAchievement) =
        togglePlanAchievementImpl(gameDetail, achievement)
    fun updatePlannedPriority(achievementId: Int, priority: Int) {
        viewModelScope.launch { raRepo.updatePlannedPriority(achievementId, priority) }
    }
    fun updatePlannedNote(achievementId: Int, note: String) {
        viewModelScope.launch { raRepo.updatePlannedNote(achievementId, note) }
    }
    fun removePlannedAchievement(achievementId: Int) {
        viewModelScope.launch { raRepo.removePlannedAchievement(achievementId) }
    }

    fun setRommAutoScrapeAfterDownload(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setRommAutoScrapeAfterDownload(enabled) }
    }
    fun setRomRootAndScan(path: String?, treeUri: String?) = setRomRootAndScanImpl(path, treeUri)
    fun setSecondaryRomRootAndScan(path: String?, treeUri: String?) = setSecondaryRomRootAndScanImpl(path, treeUri)
    fun clearSecondaryRomRoot() = clearSecondaryRomRootImpl()
    fun setRommDownloadTargetSlot(slot: Int) = setRommDownloadTargetSlotImpl(slot)
    fun setMediaRoot(path: String?, treeUri: String?) = setMediaRootImpl(path, treeUri)
    fun clearMediaRoot() = clearMediaRootImpl()

    fun setPlatformCustomFolder(platformId: String, path: String?, treeUri: String?) =
        setPlatformCustomFolderImpl(platformId, path, treeUri)
    fun clearPlatformCustomFolder(platformId: String) = clearPlatformCustomFolderImpl(platformId)
    fun triggerLibraryScan(forceFullRescan: Boolean = false) = triggerLibraryScanImpl(forceFullRescan)
    fun triggerFullLibraryRescan() = triggerLibraryScan(forceFullRescan = true)
    fun cancelLibraryScan() = container.romScanner.cancelScan()

    fun exportBackupToUri(uri: Uri) = exportBackupToUriImpl(uri)
    fun importBackupFromUri(uri: Uri) = importBackupFromUriImpl(uri)
    fun exportDiagnosticsLogToUri(uri: Uri) = exportDiagnosticsLogToUriImpl(uri)
    fun clearDiagnosticLogs() = clearDiagnosticLogsImpl()

    // --- Settings Categories, Overlays & System Controls ---
    fun selectSettingsCategory(category: SettingsCategory?) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(if (category == null) UiSoundKind.BACK else UiSoundKind.CONFIRM)
        }
        coordinator.selectSettingsCategory(category)
    }

    fun focusSettingsCategory(category: SettingsCategory) = coordinator.focusSettingsCategory(category)
    fun setSettingsCategoryGridColumns(columns: Int) = coordinator.setSettingsCategoryGridColumns(columns)

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        if (coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(if (subcategory == null) UiSoundKind.BACK else UiSoundKind.CONFIRM)
        }
        coordinator.selectSettingsSubcategory(subcategory)
    }

    fun focusSettingsDetailItem(index: Int) = coordinator.focusSettingsDetailItem(index)

    fun navigateSettingsBack(): Boolean {
        val navigated = coordinator.navigateSettingsBack()
        if (navigated && coordinator.state.value.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        return navigated
    }

    fun openSettingsSearch() = coordinator.openSettingsSearch()
    fun closeSettingsSearch() = coordinator.closeSettingsSearch()
    fun setSettingsSearchQuery(query: String) = coordinator.setSettingsSearchQuery(query)
    fun setSettingsSearchFocusIndex(index: Int, totalCount: Int) = coordinator.setSettingsSearchFocusIndex(index, totalCount)
    fun moveSettingsSearchFocus(delta: Int, totalCount: Int) = coordinator.moveSettingsSearchFocus(delta, totalCount)
    fun jumpToSettingsSearchSubcategory(subcategory: SettingsSubcategory) = coordinator.jumpToSettingsSearchSubcategory(subcategory)
    fun beginTextEdit(fieldId: String) = coordinator.beginTextEdit(fieldId)
    fun endTextEdit(fieldId: String? = null) = coordinator.endTextEdit(fieldId)
    fun setFocusedSettingsItemMeta(meta: FocusedSettingsItemMeta?) = coordinator.setFocusedSettingsItemMeta(meta)
    fun setSettingsGridPositions(
        positions: Map<Int, Pair<Int, Int>>?,
        allowCrossRowColumnJump: Boolean = false
    ) = coordinator.setSettingsGridPositions(positions, allowCrossRowColumnJump)
    fun setPageSearchBarFocused(focused: Boolean) = coordinator.setPageSearchBarFocused(focused)
    fun openPageOptionsMenu(kind: PageOptionsMenuKind) = coordinator.openPageOptionsMenu(kind)
    fun closePageOptionsMenu() = coordinator.closePageOptionsMenu()
    fun setActiveOverlayModal(key: String?) = coordinator.setActiveOverlayModal(key)
    fun setRommLoginItemCount(count: Int) = coordinator.setRommLoginItemCount(count)
    fun setRommLoginAuthMode(mode: com.infinityfe.app.data.prefs.RommAuthMode) = coordinator.setRommLoginAuthMode(mode)
    fun executePageOption(kind: PageOptionsMenuKind, optionId: String) = executePageOptionImpl(kind, optionId)

    fun setScreenMode(mode: ScreenMode) = setScreenModeImpl(mode)
    fun setPortraitTestMode(active: Boolean) = coordinator.setPortraitTestMode(active)

    fun canHoldXToToggleFavorite(state: InfinityUiState = uiState.value): GameEntity? =
        canHoldXToToggleFavoriteImpl(state)
    fun updateFavoriteHoldProgress(gameId: Long, gameTitle: String, isFavoriting: Boolean, progress: Float) =
        updateFavoriteHoldProgressImpl(gameId, gameTitle, isFavoriting, progress)
    fun cancelFavoriteHoldOverlay() = cancelFavoriteHoldOverlayImpl()
    fun completeFavoriteHold(gameId: Long, gameTitle: String, targetIsFavorite: Boolean) =
        completeFavoriteHoldImpl(gameId, gameTitle, targetIsFavorite)

    fun openPageDrawer() = openPageDrawerImpl()
    fun closePageDrawer() = closePageDrawerImpl()
    fun togglePageDrawer(fromController: Boolean = false): Boolean = togglePageDrawerImpl(fromController)
    fun setPageDrawerFocusIndex(index: Int) {
        val minIdx = if (uiState.value.continuePlayingGame != null) -1 else 0
        coordinator.setPageDrawerFocusIndex(index, minIndex = minIdx)
    }
    fun activatePageDrawerSelection(index: Int = coordinator.state.value.pageDrawerFocusIndex) =
        activatePageDrawerSelectionImpl(index)

    fun openQuickControls() = openQuickControlsImpl()
    fun closeQuickControls() = closeQuickControlsImpl()
    fun toggleQuickControls(fromController: Boolean = false): Boolean = toggleQuickControlsImpl(fromController)
    fun setQuickControlsFocusIndex(index: Int) = setQuickControlsFocusIndexImpl(index)
    fun setQuickBrightness(fraction: Float) = setQuickBrightnessImpl(fraction)
    fun setQuickTopBrightness(fraction: Float) = setQuickTopBrightnessImpl(fraction)
    fun setQuickBottomBrightness(fraction: Float) = setQuickBottomBrightnessImpl(fraction)
    fun stepQuickBrightness(delta: Int) = stepQuickBrightnessImpl(delta)
    fun refreshQuickSystemVolume() = refreshQuickSystemVolumeImpl()
    fun setQuickSystemVolumePercent(percent: Int) = setQuickSystemVolumePercentImpl(percent)
    fun setQuickTopVolumePercent(percent: Int) = setQuickTopVolumePercentImpl(percent)
    fun setQuickBottomVolumePercent(percent: Int) = setQuickBottomVolumePercentImpl(percent)
    fun stepQuickSystemVolume(delta: Int) = stepQuickSystemVolumeImpl(delta)
    fun toggleQuickBrightnessExpanded() = toggleQuickBrightnessExpandedImpl()
    fun toggleQuickVolumeExpanded() = toggleQuickVolumeExpandedImpl()
    fun toggleQuickMenuMusic() = toggleQuickMenuMusicImpl()
    fun toggleQuickNightDim() = toggleQuickNightDimImpl()
    fun cycleQuickShelfView(delta: Int = 1) = cycleQuickShelfViewImpl(delta)
    fun triggerQuickInstantDim() = triggerQuickInstantDimImpl()
    fun openSystemWifiSettings() = openSystemWifiSettingsImpl()
    fun openSystemBluetoothSettings() = openSystemBluetoothSettingsImpl()
    fun activateQuickControlItem(item: com.infinityfe.app.ui.components.QuickControlItemId) =
        activateQuickControlItemImpl(item)
    fun stepQuickControlItem(item: com.infinityfe.app.ui.components.QuickControlItemId, delta: Int) =
        stepQuickControlItemImpl(item, delta)

    fun showConsoleAlert(
        kind: ConsoleAlertKind,
        title: String,
        detail: String,
        playChime: Boolean = true
    ) = showConsoleAlertImpl(kind, title, detail, playChime)

    fun dismissConsoleAlert() = coordinator.dismissConsoleAlert()
    fun onHardwareTelemetryUpdated(telemetry: DeviceTelemetry) = onHardwareTelemetryUpdatedImpl(telemetry)
    fun triggerColdBootSplashIfNeeded() = triggerColdBootSplashIfNeededImpl()
    fun dismissColdBootSplash() = dismissColdBootSplashImpl()

    fun setPreferredSecondaryDisplayId(displayId: Int?) {
        viewModelScope.launch { settingsRepo.setPreferredSecondaryDisplayId(displayId) }
    }
    fun resetSecondaryDisplayDetection() {
        viewModelScope.launch {
            settingsRepo.setPreferredSecondaryDisplayId(null)
            container.displayTopologyManager.refresh()
            coordinator.onHomeRestoreCompanionOnly()
            coordinator.postStatus("Reset bottom screen detection")
        }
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
    fun setCompanionTelemetryBarEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionTelemetryBarEnabled(enabled) }
    }
    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setUse24HourClock(enabled) }
    }
    fun setRaGridColumns(columns: Int) = coordinator.setRaGridColumns(columns)
    fun setDownloadsActionFocusIndex(index: Int?) = coordinator.setDownloadsActionFocusIndex(index)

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
        val current = uiState.value.settings.hapticVibrationStrength
        val next = if (enabled) (if (current > 0.005f) current else 0.55f) else 0f
        setHapticVibrationStrength(next)
    }
    fun setHapticVibrationStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        viewModelScope.launch {
            settingsRepo.setHapticVibrationStrength(clamped)
        }
    }
    fun setUiSoundProfile(profile: UiSoundProfile) {
        viewModelScope.launch {
            settingsRepo.setUiSoundProfile(profile)
            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
        }
    }
    fun setUiSoundVolume(volume: Float) = setUiSoundVolumeImpl(volume)
    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        viewModelScope.launch {
            settingsRepo.setMusicVolume(clamped)
        }
    }
    fun setHomeMusicEnabled(enabled: Boolean) {
        val current = uiState.value.settings.musicVolume
        val next = if (enabled) (if (current > 0.005f) current else 0.30f) else 0f
        setMusicVolume(next)
    }
    fun setKidMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setKidMusicEnabled(enabled) }
    }
    fun setKidMusicVolume(volume: Float) {
        viewModelScope.launch { settingsRepo.setKidMusicVolume(volume.coerceIn(0f, 1f)) }
    }
    fun setHideRegionClones(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setHideRegionClones(enabled) }
    }
    fun setPreferredRegionOrder(orderCsv: String) {
        viewModelScope.launch { settingsRepo.setPreferredRegionOrder(orderCsv) }
    }
    fun cyclePreferredRegionOrder() {
        val next = com.infinityfe.app.data.prefs.cycleRegionOrderPreset(uiState.value.settings.preferredRegionOrder)
        viewModelScope.launch { settingsRepo.setPreferredRegionOrder(next) }
    }
    fun setAutoScrapeAfterScan(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoScrapeAfterScan(enabled) }
    }
    fun setGlobalSearchIncludeRomm(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setGlobalSearchIncludeRomm(enabled) }
    }
    fun setPauseDownloadsDuringGameplay(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setPauseDownloadsDuringGameplay(enabled) }
    }
    fun openQuickCollectionPicker(gameId: Long) = coordinator.setQuickCollectionPickerGameId(gameId)
    fun closeQuickCollectionPicker() = coordinator.setQuickCollectionPickerGameId(null)
    fun openRommGameOptions(romId: Int) = coordinator.setRommOptionsRomId(romId)
    fun closeRommGameOptions() = coordinator.setRommOptionsRomId(null)
    fun openHiddenGamesModal() = coordinator.setHiddenGamesModalOpen(true)
    fun closeHiddenGamesModal() = coordinator.setHiddenGamesModalOpen(false)

    fun autoFillChildGamesByRating(profileIndex: Int) {
        val profile = uiState.value.settings.childProfiles
            .firstOrNull { it.index == profileIndex }
            ?: uiState.value.settings.childProfiles.getOrNull(profileIndex)
            ?: return
        viewModelScope.launch {
            val summary = libraryRepo.applyAutoFillByRatingForChild(
                profileIndex = profileIndex,
                maxTier = profile.resolvedAutoFillMaxRating,
                allowUnratedKidGenres = profile.autoFillAllowUnratedKidGenres
            )
            val keptManual = summary.keptManualAllowCount + summary.keptManualBlockCount
            coordinator.postStatus(
                "Auto-Filled ${profile.name} (${profile.resolvedAutoFillMaxRating.canonicalCode}): " +
                    "${summary.matchedTotalCount} matched (+${summary.addedCount} added, ${summary.removedCount} removed, $keptManual manual kept)"
            )
        }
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
    fun setShowHiddenGames(show: Boolean) {
        viewModelScope.launch { settingsRepo.setShowHiddenGames(show) }
    }

    fun refreshSystemPermissions() = refreshSystemPermissionsImpl()
    fun refreshDefaultHomeStatus() = refreshSystemPermissions()

    internal fun activeUiDisplayId(state: InfinityUiState): Int = resolveActiveUiDisplayId(
        primaryDisplayId = state.topology.primaryDisplay?.id
    )

    fun openSystemHomeSettings() = openSystemHomeSettingsImpl()

    fun requestReopenSecondaryScreen() {
        container.displayTopologyManager.refresh()
        coordinator.requestReopenSecondary()
    }

    fun dismissStatus() = coordinator.clearStatus()

    // --- 8-Step Startup Setup Wizard (implementations in InfinityViewModelSetupWizard.kt) ---
    fun setWizardLayout(
        itemCount: Int,
        gridPositions: Map<Int, Pair<Int, Int>>?,
        allowCrossRowColumnJump: Boolean = false
    ) = coordinator.setWizardLayout(itemCount, gridPositions, allowCrossRowColumnJump)
    fun setWizardFocusedIndex(index: Int) = coordinator.setWizardFocusedIndex(index)
    fun setWizardAdjustingSlider(adjusting: Boolean) = coordinator.setWizardAdjustingSlider(adjusting)
    fun setWizardCreateConsoleSubfolders(enabled: Boolean) = coordinator.setWizardCreateConsoleSubfolders(enabled)
    fun setWizardEsdeFolderTarget(target: com.infinityfe.app.display.EsdeFolderTarget) =
        coordinator.setWizardEsdeFolderTarget(target)
    fun setWizardScanAndScrapeOnLaunch(enabled: Boolean) = coordinator.setWizardScanAndScrapeOnLaunch(enabled)
    fun setWizardSaveConfigBackupOnLaunch(enabled: Boolean) = coordinator.setWizardSaveConfigBackupOnLaunch(enabled)
    fun openWizardPlatformEditor(platformId: String?) = coordinator.openWizardPlatformEditor(platformId)
    fun openWizardOnlineEditor(service: String?) = coordinator.openWizardOnlineEditor(service)
    fun setWizardStep(step: Int) = coordinator.setWizardStep(step)
    fun jumpToWizardStep(step: Int) = jumpToWizardStepImpl(step)
    fun markWizardStepEdited(step: Int) = coordinator.markWizardStepEdited(step)
    fun syncWizardStep3PermSnapshot(mask: Int) = coordinator.syncWizardStep3PermSnapshot(mask)
    fun resetWizardStoragePath(isRom: Boolean) = resetWizardStoragePathImpl(isRom)
    fun advanceWizardStep(skipOptional: Boolean = false) = advanceWizardStepImpl(skipOptional)
    fun stepBackWizard() = stepBackWizardImpl()
    fun saveConfigBackupToDefaultFolderNow() = saveConfigBackupToDefaultFolderNowImpl()
    fun finishSetupWizard() = finishSetupWizardImpl()
    fun startWizardIntroTransition() = startWizardIntroTransitionImpl()
    fun completeWizardIntroTransition() = completeWizardIntroTransitionImpl()
    fun devSkipSetupWizardToHome() = devSkipSetupWizardToHomeImpl()
    fun resetAndRerunSetupWizard() = resetAndRerunSetupWizardImpl()

    companion object {
        const val DEFAULT_INFINITY_BASE_DIR = "/storage/emulated/0/Infinity Launcher"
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
