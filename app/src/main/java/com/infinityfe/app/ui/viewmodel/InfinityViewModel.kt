package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.AppContainer
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.db.deduplicateGameList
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
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.SystemPermissionsStatus
import com.infinityfe.app.display.buildRommConsoleTiles
import com.infinityfe.app.display.classifyBrandTier
import com.infinityfe.app.display.customFolderTileId
import com.infinityfe.app.display.groupConsolesIntoBrandTiers
import com.infinityfe.app.display.isSmartLibraryFolderId
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.display.parseRommPlatformTileId
import com.infinityfe.app.display.resolveHorizontalTierMove
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.display.resolveVerticalTierMove
import com.infinityfe.app.display.resolveWrappedTierJump
import com.infinityfe.app.display.rommPlatformTileId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.LaunchResult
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
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.DismissFallbackAction
import com.infinityfe.app.ui.components.FallbackDialogAction
import com.infinityfe.app.ui.components.LaunchWithProfileAction
import com.infinityfe.app.ui.components.OpenGameDetailsAction
import com.infinityfe.app.ui.components.OpenStorageSettingsAction
import com.infinityfe.app.ui.components.OpenStoreForPackageAction
import com.infinityfe.app.ui.components.buildFallbackActionItems
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.handleSettingsGamepadAction
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

enum class ConsoleTileKind {
    ALL_GAMES_FOLDER,
    FAVORITES_FOLDER,
    RECENT_FOLDER,
    COLLECTIONS_FOLDER,
    CONSOLES_FOLDER,
    CONSOLE_CATEGORY,
    ROM_PLATFORM,
    ANDROID_GAMES,
    CUSTOM_FOLDER
}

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
    val kind: ConsoleTileKind = ConsoleTileKind.ROM_PLATFORM,
    val subtitle: String? = null,
    val silhouetteId: String = id
) {
    val isAndroidApps: Boolean
        get() = kind == ConsoleTileKind.ANDROID_GAMES || kind == ConsoleTileKind.CUSTOM_FOLDER

    val isSmartFolder: Boolean
        get() = kind == ConsoleTileKind.ALL_GAMES_FOLDER ||
            kind == ConsoleTileKind.FAVORITES_FOLDER ||
            kind == ConsoleTileKind.RECENT_FOLDER ||
            kind == ConsoleTileKind.COLLECTIONS_FOLDER

    val isFolderTile: Boolean
        get() = isSmartFolder ||
            kind == ConsoleTileKind.CONSOLES_FOLDER ||
            kind == ConsoleTileKind.CONSOLE_CATEGORY
}

data class AppFolderInfo(
    val entity: AppFolderEntity,
    val apps: List<AndroidAppInfo>,
    val visibleAppCount: Int
)

data class AppQuickActionItem(
    val id: String,
    val label: String,
    val slotIndex: Int? = null
)

fun appDisplayModeLabel(app: AndroidAppInfo): String {
    return when (app.preferredDisplayMode.uppercase()) {
        "TOP" -> "Always Top (120Hz)"
        "BOTTOM" -> "Always Bottom"
        else -> if (app.isGame) "Auto (Game → Top)" else "Auto (App → Bottom)"
    }
}

fun buildAppQuickActions(
    app: AndroidAppInfo,
    isDualScreen: Boolean,
    dockSlots: List<String>,
    contextSlotIndex: Int? = null,
    dockSlotCount: Int = BOTTOM_DOCK_SLOT_COUNT
): List<AppQuickActionItem> {
    val safeSlotCount = dockSlotCount.coerceIn(MIN_BOTTOM_DOCK_SLOT_COUNT, MAX_BOTTOM_DOCK_SLOT_COUNT)
    val activeDockSlots = dockSlots.take(safeSlotCount)
    val actions = mutableListOf<AppQuickActionItem>()
    actions += AppQuickActionItem(
        id = "launch_top",
        label = if (isDualScreen) "Launch on Top Screen (120Hz)" else "Open App"
    )
    if (isDualScreen) {
        actions += AppQuickActionItem(
            id = "launch_bottom",
            label = "Launch on Bottom Screen"
        )
    }
    actions += AppQuickActionItem(
        id = "cycle_default",
        label = "Default Screen: ${appDisplayModeLabel(app)}"
    )
    actions += AppQuickActionItem(
        id = "toggle_favorite",
        label = if (app.isFavorite) "Remove from Favorites" else "Add to Favorites"
    )
    if (contextSlotIndex != null && contextSlotIndex in 0 until safeSlotCount) {
        actions += AppQuickActionItem(
            id = "replace_dock_slot",
            label = "Replace Dock Slot ${contextSlotIndex + 1}",
            slotIndex = contextSlotIndex
        )
        actions += AppQuickActionItem(
            id = "clear_dock_slot",
            label = "Remove from Dock Slot ${contextSlotIndex + 1}",
            slotIndex = contextSlotIndex
        )
    } else {
        val existingSlot = activeDockSlots.indexOf(app.packageName)
        if (existingSlot >= 0) {
            actions += AppQuickActionItem(
                id = "clear_dock_slot",
                label = "Remove from Dock Slot ${existingSlot + 1}",
                slotIndex = existingSlot
            )
        } else {
            val targetSlot = activeDockSlots.indexOfFirst { it.isBlank() }.let { if (it >= 0) it else 0 }
            actions += AppQuickActionItem(
                id = "pin_next_dock_slot",
                label = "Pin to Bottom Dock (Slot ${targetSlot + 1})",
                slotIndex = targetSlot
            )
        }
    }
    actions += AppQuickActionItem(
        id = "close",
        label = "Close"
    )
    return actions
}

data class InfinityUiState(
    val settings: AppSettings = AppSettings(),
    val topology: DisplayTopology = DisplayTopology(),
    val coordinator: DualScreenUiState = DualScreenUiState(),
    val platforms: List<PlatformWithCount> = emptyList(),
    val consoleTiles: List<ConsoleTileInfo> = emptyList(),
    val consoleTiers: List<ConsoleTierGroup> = emptyList(),
    val rommConsoleTiers: List<ConsoleTierGroup> = emptyList(),
    val highlightedConsole: ConsoleTileInfo? = null,
    val openedFolderTile: ConsoleTileInfo? = null,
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
    val appFolders: List<AppFolderInfo> = emptyList(),
    val currentAndroidFolderApps: List<AndroidAppInfo> = emptyList(),
    val consolesFolderOpen: Boolean = false,
    val openedConsoleCategory: ConsoleCategory? = null,
    val scanProgress: ScanProgress = ScanProgress(),
    val scrapeProgress: ScrapeProgress = ScrapeProgress(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val availableRegions: List<String> = emptyList(),
    val rommState: RommUiState = RommUiState(),
    val displayedRommRoms: List<RommRom> = emptyList(),
    val availableRommRegions: List<String> = emptyList(),
    val matchedLocalGameByRomId: Map<Int, GameEntity> = emptyMap(),
    val raState: RaUiState = RaUiState(),
    val downloads: List<DownloadUiEntry> = emptyList(),
    val activeActivityCount: Int = 0,
    val diagnosticLogs: List<DiagnosticLogEntry> = emptyList(),
    val isBackgroundDownloadActive: Boolean = false,
    val detailRomVerification: RomVerificationReport? = null,
    val isVerifyingDetailRom: Boolean = false,
    val isDefaultHomeLauncher: Boolean = false,
    val systemPermissions: SystemPermissionsStatus = SystemPermissionsStatus(),
    val downloadSpeedHistory: List<Long> = emptyList(),
    val emulatorScanResult: com.infinityfe.app.emulator.SystemEmulatorScanResult = com.infinityfe.app.emulator.SystemEmulatorScanResult(),
    val isScanningEmulators: Boolean = false,
    val isHydrated: Boolean = false
) {
    val isDualScreenActive: Boolean
        get() = settings.screenMode == ScreenMode.AUTO_DUAL &&
            topology.hasDualDisplays &&
            !coordinator.isPortraitTestMode

    val isVerticalTestActive: Boolean
        get() = coordinator.isPortraitTestMode

    val isDualSimulatedOrActive: Boolean
        get() = isDualScreenActive || isVerticalTestActive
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
    val androidApps: List<AndroidAppInfo>,
    val appFolders: List<AppFolderEntity>
)

private data class OpsBundle(
    val scanProgress: ScanProgress,
    val scrapeProgress: ScrapeProgress,
    val telemetry: DeviceTelemetry,
    val collectionGames: List<GameEntity>,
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
    val isScanningEmulators: Boolean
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
        .map { deduplicateGameList(it) }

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
        .map { deduplicateGameList(it) }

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
            accentHex = "#A855F7",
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
    private var verifyRomJob: Job? = null

    private val emulatorScanPairFlow = combine(
        container.emulatorScanResult,
        container.isScanningEmulators
    ) { scanResult, scanning -> scanResult to scanning }

    private val auxStateFlow = combine(
        _detailRomVerification,
        _isVerifyingDetailRom,
        _systemPermissions,
        _downloadSpeedHistory,
        emulatorScanPairFlow
    ) { report, verifying, permissions, speedHistory, scanPair ->
        AuxUiBundle(
            detailRomVerification = report,
            isVerifyingDetailRom = verifying,
            systemPermissions = permissions,
            downloadSpeedHistory = speedHistory,
            emulatorScanResult = scanPair.first,
            isScanningEmulators = scanPair.second
        )
    }

    private val opsDataFlow = combine(
        container.romScanner.progress,
        container.metadataScraperManager.progress,
        container.deviceTelemetryMonitor.observeTelemetry(),
        collectionGamesFlow,
        container.diagnosticsLogStore.entries
    ) { scan, scrape, telemetry, colGames, diagLogs ->
        OpsBundle(scan, scrape, telemetry, colGames, diagLogs)
    }

    private val remoteServicesFlow = combine(
        rommRepo.state,
        raRepo.state,
        downloadManager.downloads,
        downloadManager.isBackgroundWorkerActive
    ) { romm, ra, downloads, workerActive ->
        RemoteServicesBundle(romm, ra, downloads, workerActive)
    }

    private val opsAndRemoteFlow = combine(
        opsDataFlow,
        remoteServicesFlow,
        rommConsoleTiersFlow
    ) { ops, remote, rommTiers ->
        Triple(ops, remote, rommTiers)
    }

    val uiState: StateFlow<InfinityUiState> = combine(
        baseDataFlow,
        secondaryDataFlow,
        derivedLibraryIndexFlow,
        opsAndRemoteFlow,
        auxStateFlow
    ) { base, sec, index, opsRemote, aux ->
        val (ops, remote, rommConsoleTiers) = opsRemote
        val coord = base.coordinator
        val platformsList = base.platforms

        val effectiveInConsolesFolder = false
        val effectiveCategory: ConsoleCategory? = null

        val consoleTiers = index.consoleTiers
        val consoleTiles = index.consoleTiles

        val highlightedConsole = coord.highlightedConsoleId?.let { index.consoleTilesById[it] }
            ?: coord.openedConsoleId?.let { index.consoleTilesById[it] }
            ?: consoleTiles.firstOrNull()

        val openedFolderTile = coord.openedConsoleId?.let { openId ->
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

        val currentAndroidFolderApps = when {
            coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID -> index.androidGamesApps
            parseCustomFolderId(coord.openedConsoleId) != null -> {
                val fid = parseCustomFolderId(coord.openedConsoleId)
                index.appFolderInfos.firstOrNull { it.entity.id == fid }
                    ?.apps
                    ?.filter { !it.isHidden }
                    .orEmpty()
            }
            else -> emptyList()
        }

        val openedRomId = coord.openedConsoleId?.takeIf { it in index.populatedPlatformIds }
        val highlightedRomId = highlightedConsole?.takeIf { it.kind == ConsoleTileKind.ROM_PLATFORM }?.id

        val effectivePlatformId = when {
            openedRomId != null -> openedRomId
            highlightedRomId != null -> highlightedRomId
            else -> coord.selectedPlatformId?.takeIf { it in index.populatedPlatformIds }
                ?: index.populatedPlatformTiles.firstOrNull()?.id
        }

        val selectedPlatform = effectivePlatformId?.let { index.platformsById[it] }

        val sectionGames = when (coord.activeSection) {
            FrontendSection.LOCAL_LIBRARY -> when (coord.openedConsoleId) {
                ALL_GAMES_FOLDER_ID -> base.allGames
                FAVORITES_FOLDER_ID -> index.favoriteGames
                RECENT_FOLDER_ID -> index.recentGames
                COLLECTIONS_FOLDER_ID -> ops.collectionGames
                null -> when (coord.localLibraryViewMode) {
                    LocalLibraryViewMode.FAVORITES -> index.favoriteGames
                    LocalLibraryViewMode.RECENT -> index.recentGames
                    LocalLibraryViewMode.COLLECTIONS -> ops.collectionGames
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
                if (effectivePlatformId == null) base.allGames
                else index.gamesByPlatform[effectivePlatformId].orEmpty()
            }
        }

        val availableRegions = sectionGames
            .mapNotNull { it.region?.trim()?.takeIf { r -> r.isNotEmpty() } }
            .distinct()
            .sorted()

        val query = coord.searchQuery.trim()
        val filtered = if (query.isEmpty() && !coord.filterOnlyFavorites && coord.filterRegion == null) {
            sectionGames
        } else {
            sectionGames.filter { game ->
                val matchesQuery = query.isEmpty() ||
                    game.title.contains(query, ignoreCase = true) ||
                    (game.genre?.contains(query, ignoreCase = true) == true) ||
                    (game.developer?.contains(query, ignoreCase = true) == true)
                val matchesFav = !coord.filterOnlyFavorites || game.isFavorite
                val matchesRegion = coord.filterRegion == null ||
                    game.region.equals(coord.filterRegion, ignoreCase = true)
                matchesQuery && matchesFav && matchesRegion
            }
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

        val rawRommRoms = remote.rommState.roms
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
        val matchedLocalByRomId: Map<Int, GameEntity> = if (dedupedRommRoms.isEmpty() || base.allGames.isEmpty()) {
            emptyMap()
        } else {
            val byFile = HashMap<String, GameEntity>(base.allGames.size)
            val byTitle = HashMap<String, MutableList<GameEntity>>(base.allGames.size)
            for (g in base.allGames) {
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
        val filteredRommRoms = if (!coord.rommFilterOnlyLocal && coord.rommFilterRegion == null) {
            dedupedRommRoms
        } else {
            dedupedRommRoms.filter { rom ->
                val matchesLocal = !coord.rommFilterOnlyLocal || matchedLocalByRomId.containsKey(rom.id)
                val matchesRegion = coord.rommFilterRegion == null ||
                    rom.regions.any { it.equals(coord.rommFilterRegion, ignoreCase = true) }
                matchesLocal && matchesRegion
            }
        }
        val sortedRommRoms = when (coord.rommSortOrder) {
            GameSortOrder.TITLE_DESC -> filteredRommRoms.sortedByDescending { it.name.lowercase() }
            GameSortOrder.RELEASE_DATE -> filteredRommRoms.sortedWith(
                compareBy<RommRom> { it.releaseYear ?: 9999 }.thenBy { it.name.lowercase() }
            )
            else -> filteredRommRoms.sortedBy { it.name.lowercase() }
        }
        val effectiveRommSelected = sortedRommRoms.firstOrNull { it.id == remote.rommState.selectedRomId }
            ?: sortedRommRoms.firstOrNull()
        val effectiveRommState = if (effectiveRommSelected?.id == remote.rommState.selectedRomId) {
            remote.rommState
        } else {
            remote.rommState.copy(selectedRomId = effectiveRommSelected?.id)
        }

        InfinityUiState(
            settings = base.settings,
            topology = base.topology,
            coordinator = coord.copy(
                inConsolesFolder = effectiveInConsolesFolder,
                openedConsoleCategory = effectiveCategory,
                selectedPlatformId = effectivePlatformId,
                highlightedConsoleId = highlightedConsole?.id,
                selectedGameId = selectedGame?.id
            ),
            platforms = platformsList,
            consoleTiles = consoleTiles,
            consoleTiers = consoleTiers,
            rommConsoleTiers = rommConsoleTiers,
            highlightedConsole = highlightedConsole,
            openedFolderTile = openedFolderTile,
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
            appFolders = index.appFolderInfos,
            currentAndroidFolderApps = currentAndroidFolderApps,
            consolesFolderOpen = effectiveInConsolesFolder,
            openedConsoleCategory = effectiveCategory,
            scanProgress = ops.scanProgress,
            scrapeProgress = ops.scrapeProgress,
            telemetry = ops.telemetry,
            availableRegions = availableRegions,
            rommState = effectiveRommState,
            displayedRommRoms = sortedRommRoms,
            availableRommRegions = availableRommRegions,
            matchedLocalGameByRomId = matchedLocalByRomId,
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
                isScanningEmulators = container.isScanningEmulators.value
            )
        )

    // Side effects: permissions snapshot, dynamic accent color & rolling live download throughput history
    init {
        refreshSystemPermissions()
        viewModelScope.launch {
            while (true) {
                val activeSpeed = uiState.value.downloads
                    .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
                    .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }
                val current = _downloadSpeedHistory.value
                if (activeSpeed > 0L || current.any { it > 0L }) {
                    _downloadSpeedHistory.value = (current.drop(1) + activeSpeed)
                }
                kotlinx.coroutines.delay(500L)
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
                    val consoleAccent = when {
                        activeSection != FrontendSection.LOCAL_LIBRARY -> null
                        onConsoleLevel1 -> state.highlightedConsole?.accentHex
                        else -> state.selectedPlatform?.accentHex
                    }
                    Triple(activeSection, artPath, consoleAccent) to
                        Pair(state.settings.dynamicAccentEnabled, state.settings.fixedAccentHex)
                }
                .distinctUntilChanged()
                .collectLatest { (tuple, accentSettings) ->
                    val (activeSection, artPath, platformAccent) = tuple
                    if (activeSection != FrontendSection.LOCAL_LIBRARY) {
                        coordinator.setDynamicAccentColor(InfinityColors.sectionSignatureArgb(activeSection))
                        return@collectLatest
                    }
                    val (dynamicEnabled, fixedHex) = accentSettings
                    if (dynamicEnabled) {
                        kotlinx.coroutines.delay(110L)
                    }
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

    fun onTouchInput() {
        coordinator.setInputMode(InputMode.TOUCH)
    }

    fun onControllerInput() {
        coordinator.setInputMode(InputMode.CONTROLLER)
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

    fun cycleLocalLibraryViewMode(delta: Int) {
        val modes = LocalLibraryViewMode.entries
        val current = uiState.value.coordinator.localLibraryViewMode
        val next = modes[(modes.indexOf(current) + delta).mod(modes.size)]
        coordinator.setLocalLibraryViewMode(next)
    }

    fun jumpLocalLibraryCarouselGroup(delta: Int) {
        val state = uiState.value
        val target = resolveWrappedTierJump(
            tiers = state.consoleTiers,
            currentTileId = state.highlightedConsole?.id,
            rememberedTileIdByTier = state.coordinator.rememberedConsoleIdByTier,
            deltaTier = delta
        ) ?: return
        coordinator.highlightConsole(target.first, target.second)
    }

    fun moveLocalLibraryCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val target = resolveHorizontalTierMove(
            tiers = state.consoleTiers,
            currentTileId = state.highlightedConsole?.id,
            deltaX = deltaX
        ) ?: return
        coordinator.highlightConsole(target.first, target.second)
    }

    fun moveLocalLibraryCarouselTier(deltaTier: Int) {
        val state = uiState.value
        val target = resolveVerticalTierMove(
            tiers = state.consoleTiers,
            currentTileId = state.highlightedConsole?.id,
            rememberedTileIdByTier = state.coordinator.rememberedConsoleIdByTier,
            deltaTier = deltaTier
        ) ?: return
        coordinator.highlightConsole(target.first, target.second)
    }

    fun moveRommCarouselHorizontal(deltaX: Int) {
        val state = uiState.value
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val target = resolveHorizontalTierMove(
            tiers = state.rommConsoleTiers,
            currentTileId = currentTileId,
            deltaX = deltaX
        ) ?: return
        parseRommPlatformTileId(target.first)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, target.second)
        }
    }

    fun moveRommCarouselTier(deltaTier: Int) {
        val state = uiState.value
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val rememberedTileIds = state.rommState.rememberedPlatformIdByTier.mapValues { (_, pid) ->
            rommPlatformTileId(pid)
        }
        val target = resolveVerticalTierMove(
            tiers = state.rommConsoleTiers,
            currentTileId = currentTileId,
            rememberedTileIdByTier = rememberedTileIds,
            deltaTier = deltaTier
        ) ?: return
        parseRommPlatformTileId(target.first)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, target.second)
        }
    }

    fun jumpRommCarouselTier(deltaTier: Int) {
        val state = uiState.value
        val currentTileId = state.rommState.highlightedPlatform?.id?.let(::rommPlatformTileId)
        val rememberedTileIds = state.rommState.rememberedPlatformIdByTier.mapValues { (_, pid) ->
            rommPlatformTileId(pid)
        }
        val target = resolveWrappedTierJump(
            tiers = state.rommConsoleTiers,
            currentTileId = currentTileId,
            rememberedTileIdByTier = rememberedTileIds,
            deltaTier = deltaTier
        ) ?: return
        parseRommPlatformTileId(target.first)?.let { platformId ->
            rommRepo.highlightPlatform(platformId, target.second)
        }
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
        val tile = consoleId?.let { id -> uiState.value.consoleTiles.firstOrNull { it.id == id } }
        coordinator.highlightConsole(consoleId, tile?.let { classifyBrandTier(it).id })
    }

    fun openConsole(consoleId: String) {
        val tile = uiState.value.consoleTiles.firstOrNull { it.id == consoleId }
        coordinator.openConsole(consoleId, tile?.let { classifyBrandTier(it).id })
    }

    fun closeOpenedConsole() {
        coordinator.closeOpenedConsole()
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
        val games = uiState.value.displayedGames
        if (games.isEmpty()) return
        val currentId = uiState.value.selectedGame?.id
        val currentIdx = games.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val step = deltaX + deltaY * columns.coerceAtLeast(1)
        val nextIdx = (currentIdx + step).coerceIn(0, games.lastIndex)
        coordinator.selectGame(games[nextIdx].id)
    }

    fun handleCompanionGamepadAction(action: GamepadAction): Boolean {
        val coord = uiState.value.coordinator
        val activeSession = coord.activeSession ?: return false
        if (coord.secondarySuppressedForSession) return false

        if (coord.activeTextEditId != null) {
            if (action == GamepadAction.BACK) {
                coordinator.endTextEdit()
            }
            return true
        }

        if (coord.isCompanionBlackout) {
            coordinator.setCompanionBlackout(false)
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

    fun openSearchFromController(): Boolean {
        val state = uiState.value
        val coord = state.coordinator

        if (coord.activeTextEditId != null) return true

        if (coord.emulatorPickerTarget != null) {
            coordinator.beginTextEdit("emulator_picker_search")
            return true
        }

        if (coord.activeOverlayModalKey != null) {
            return false
        }

        if (state.isHydrated && !state.settings.onboardingComplete) {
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
                        val console = state.highlightedConsole ?: state.consoleTiles.firstOrNull()
                        if (console != null) {
                            openConsole(console.id)
                            coordinator.setPageSearchBarFocused(true)
                            coordinator.beginTextEdit("library_search")
                            true
                        } else false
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
                when (coord.selectedSettingsSubcategory) {
                    SettingsSubcategory.MANAGE_ALL_EMULATORS -> {
                        coordinator.beginTextEdit("settings_manage_emulators_search")
                        true
                    }
                    SettingsSubcategory.PLATFORM_FOLDERS -> {
                        coordinator.beginTextEdit("settings_platform_folder_search")
                        true
                    }
                    SettingsSubcategory.DIAGNOSTICS_LOGS -> {
                        coordinator.beginTextEdit("settings_diagnostics_search")
                        true
                    }
                    else -> false
                }
            }
            FrontendSection.DOWNLOADS -> false
        }
    }

    fun handleGamepadAction(action: GamepadAction, gridColumns: Int = 4): Boolean {
        val state = uiState.value

        // 1. Active text edit IME Guard: swallow navigation behind keyboard, BACK ends edit
        if (state.coordinator.activeTextEditId != null) {
            if (action == GamepadAction.BACK ||
                (action == GamepadAction.SEARCH && state.coordinator.activeTextEditId == "emulator_picker_search")
            ) {
                coordinator.endTextEdit()
            }
            return true
        }

        // Exit Bottom Dock wiggle edit mode on [B] press
        if (state.coordinator.isBottomDockEditMode && action == GamepadAction.BACK) {
            coordinator.setBottomDockEditMode(false)
            return true
        }

        // 2. Exclusive SEARCH action (bound solely to tapping Y across all screens)
        if (action == GamepadAction.SEARCH) {
            val searchHandled = openSearchFromController()
            if (searchHandled) return true
        }

        // 3. Active in-window overlay dialog (CustomEmulator, CollectionEditor, FolderEditor, FolderAppPicker)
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
            }
            return true
        }

        // 3b. Active Startup Setup Wizard (gates Home until onboardingComplete == true)
        if (state.isHydrated && !state.settings.onboardingComplete && state.coordinator.emulatorPickerTarget == null) {
            return handleWizardGamepadAction(state, action)
        }

        // 4. Emulator Launch Fallback overlay
        val activeFallback = state.coordinator.launchFallback
        if (activeFallback != null) {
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

        // 5. Page Options Menu overlay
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
                GamepadAction.BACK -> {
                    coordinator.closePageOptionsMenu()
                    true
                }
                else -> true
            }
        }

        // 6. Game Detail modal
        val detailGame = state.detailGame
        if (detailGame != null) {
            // Fixed focus slots: 0 = Launch Game, 1 = Emulator Override (opens grouped picker),
            // 2 = Verify ROM, 3 = Notes field, 4 = Scrape Title field
            val focusItemCount = 5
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
                        0 -> launchGame(detailGame)
                        1 -> openEmulatorPickerForGame(detailGame.id)
                        2 -> verifyDetailGameRom()
                        3 -> coordinator.beginTextEdit("detail_notes_${detailGame.id}")
                        4 -> coordinator.beginTextEdit("detail_scrape_query_${detailGame.id}")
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

        // 6. App Drawer toggle & controller navigation
        if (action == GamepadAction.TOGGLE_APP_DRAWER) {
            if (!state.isDualSimulatedOrActive || (state.coordinator.isAppDrawerOpen && state.coordinator.appDrawerOnPrimaryTop)) {
                coordinator.toggleAppDrawerFromController()
                return true
            }
            return false
        }

        if (state.coordinator.isAppDrawerOpen &&
            (state.coordinator.appDrawerOnPrimaryTop || (!state.isDualSimulatedOrActive && state.coordinator.appDrawerControllerFocused))
        ) {
            if (state.coordinator.appDrawerOnPrimaryTop && !state.coordinator.appDrawerControllerFocused) {
                coordinator.setAppDrawerControllerFocused(true)
            }
            return handleAppDrawerGamepad(state, action)
        }

        // 7. Global shortcuts available regardless of section
        when (action) {
            GamepadAction.PREV_SECTION -> {
                cycleSection(-1)
                return true
            }
            GamepadAction.NEXT_SECTION -> {
                cycleSection(1)
                return true
            }
            GamepadAction.SWAP_SCREENS -> {
                toggleScreenSwap()
                return true
            }
            GamepadAction.SETTINGS -> {
                if (state.coordinator.activeSection == FrontendSection.SETTINGS) {
                    selectSection(FrontendSection.LOCAL_LIBRARY)
                } else {
                    selectSection(FrontendSection.SETTINGS)
                }
                return true
            }
            else -> Unit
        }

        val coord = state.coordinator
        return when (coord.activeSection) {
            FrontendSection.LOCAL_LIBRARY -> handleLocalLibraryGamepad(state, action, gridColumns)
            FrontendSection.ROMM_SERVER -> handleRommGamepad(state, action, gridColumns)
            FrontendSection.RETRO_ACHIEVEMENTS -> handleRetroAchievementsGamepad(state, action)
            FrontendSection.DOWNLOADS -> handleDownloadsGamepad(state, action)
            FrontendSection.SETTINGS -> handleSettingsGamepad(action)
        }
    }

    private fun handleAppDrawerGamepad(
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
                    if (action == GamepadAction.UP) {
                        coordinator.setPageSearchBarFocused(true)
                    }
                    return true
                }
                val idx = apps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                if (action == GamepadAction.UP && idx < drawerCols) {
                    coordinator.setPageSearchBarFocused(true)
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
                coordinator.selectAppDrawerPackage(apps[nextIdx].packageName)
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

    private fun handleLocalLibraryGamepad(
        state: InfinityUiState,
        action: GamepadAction,
        gridColumns: Int
    ): Boolean {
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
                    if (filteredApps.isEmpty() || idx == 0) {
                        coordinator.setPageSearchBarFocused(true)
                    } else {
                        coordinator.selectAndroidAppPackage(filteredApps[idx - 1].packageName)
                    }
                    true
                }
                GamepadAction.LEFT -> {
                    if (filteredApps.isEmpty()) false
                    else {
                        val idx = filteredApps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                        coordinator.selectAndroidAppPackage(filteredApps[(idx - 1).coerceAtLeast(0)].packageName)
                        true
                    }
                }
                GamepadAction.DOWN, GamepadAction.RIGHT -> {
                    if (filteredApps.isEmpty()) false
                    else {
                        val idx = filteredApps.indexOfFirst { it.packageName == selectedApp?.packageName }.coerceAtLeast(0)
                        val next = filteredApps[(idx + 1).coerceAtMost(filteredApps.lastIndex)]
                        coordinator.selectAndroidAppPackage(next.packageName)
                        true
                    }
                }
                GamepadAction.PREV_PLATFORM -> {
                    cycleOpenedLibraryFolder(-1)
                    true
                }
                GamepadAction.NEXT_PLATFORM -> {
                    cycleOpenedLibraryFolder(1)
                    true
                }
                GamepadAction.CONFIRM -> {
                    selectedApp?.let { launchAndroidAppSmart(it.packageName); true } ?: false
                }
                GamepadAction.FAVORITE -> {
                    selectedApp?.let { toggleAppFavorite(it.packageName); true } ?: false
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

        val onConsoleLevel1 = coord.openedConsoleId == null

        if (onConsoleLevel1) {
            return when (action) {
                GamepadAction.LEFT -> { moveLocalLibraryCarouselHorizontal(-1); true }
                GamepadAction.RIGHT -> { moveLocalLibraryCarouselHorizontal(1); true }
                GamepadAction.UP -> { moveLocalLibraryCarouselTier(-1); true }
                GamepadAction.DOWN -> { moveLocalLibraryCarouselTier(1); true }
                GamepadAction.CONFIRM -> state.highlightedConsole?.let { openConsole(it.id); true } ?: false
                GamepadAction.PREV_PLATFORM -> { jumpLocalLibraryCarouselGroup(-1); true }
                GamepadAction.NEXT_PLATFORM -> { jumpLocalLibraryCarouselGroup(1); true }
                GamepadAction.BACK -> when {
                    coord.searchQuery.isNotEmpty() -> { setSearchQuery(""); true }
                    coord.inConsolesFolder || coord.openedConsoleCategory != null -> { closeOpenedConsole(); true }
                    else -> true
                }
                else -> false
            }
        }

        if (coord.pageSearchBarFocused) {
            return when (action) {
                GamepadAction.CONFIRM -> {
                    coordinator.beginTextEdit("library_search")
                    true
                }
                GamepadAction.DOWN -> {
                    coordinator.setPageSearchBarFocused(false)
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
                else -> true
            }
        }

        return when (action) {
            GamepadAction.LEFT -> { moveGameSelection(-1, 0, 1); true }
            GamepadAction.RIGHT -> { moveGameSelection(1, 0, 1); true }
            GamepadAction.UP -> {
                val games = state.displayedGames
                val currentIdx = games.indexOfFirst { it.id == state.selectedGame?.id }.coerceAtLeast(0)
                if (games.isEmpty() || currentIdx == 0) {
                    coordinator.setPageSearchBarFocused(true)
                } else {
                    moveGameSelection(0, -1, 1)
                }
                true
            }
            GamepadAction.DOWN -> { moveGameSelection(0, 1, 1); true }
            GamepadAction.CONFIRM -> state.selectedGame?.let { launchGame(it); true } ?: false
            GamepadAction.FAVORITE -> state.selectedGame?.let { toggleFavorite(it.id); true } ?: false
            GamepadAction.PREV_PLATFORM -> {
                cycleOpenedLibraryFolder(-1)
                true
            }
            GamepadAction.NEXT_PLATFORM -> {
                cycleOpenedLibraryFolder(1)
                true
            }
            GamepadAction.BACK -> when {
                coord.searchQuery.isNotEmpty() -> { setSearchQuery(""); true }
                coord.openedConsoleId != null -> { closeOpenedConsole(); true }
                coord.localLibraryViewMode != LocalLibraryViewMode.CONSOLES -> {
                    setLocalLibraryViewMode(LocalLibraryViewMode.CONSOLES)
                    true
                }
                else -> true
            }
            else -> false
        }
    }

    private fun handleRommGamepad(
        state: InfinityUiState,
        action: GamepadAction,
        gridColumns: Int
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
                GamepadAction.LEFT, GamepadAction.RIGHT -> {
                    coordinator.stepRommLogin()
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
                GamepadAction.BACK -> {
                    if (romm.searchQuery.isNotBlank()) {
                        searchRommRoms("")
                    } else {
                        coordinator.setPageSearchBarFocused(false)
                    }
                    true
                }
                else -> true
            }
        }

        val showRomsList = romm.openedPlatformId != null || romm.searchQuery.isNotBlank()
        if (!showRomsList) {
            return when (action) {
                GamepadAction.LEFT -> { moveRommCarouselHorizontal(-1); true }
                GamepadAction.RIGHT -> { moveRommCarouselHorizontal(1); true }
                GamepadAction.UP -> { moveRommCarouselTier(-1); true }
                GamepadAction.DOWN -> { moveRommCarouselTier(1); true }
                GamepadAction.PREV_PLATFORM -> { jumpRommCarouselTier(-1); true }
                GamepadAction.NEXT_PLATFORM -> { jumpRommCarouselTier(1); true }
                GamepadAction.CONFIRM -> romm.highlightedPlatform?.let { openRommPlatform(it.id); true } ?: false
                GamepadAction.BACK -> true
                else -> false
            }
        }

        val roms = state.displayedRommRoms
        val currentRom = romm.selectedRom
        val romIdx = roms.indexOfFirst { it.id == currentRom?.id }.coerceAtLeast(0)
        return when (action) {
            GamepadAction.UP -> {
                if (roms.isEmpty() || romIdx == 0) {
                    coordinator.setPageSearchBarFocused(true)
                } else {
                    selectRommRom(roms[romIdx - 1].id)
                }
                true
            }
            GamepadAction.LEFT -> {
                if (roms.isEmpty()) false
                else {
                    selectRommRom(roms[(romIdx - 1).coerceAtLeast(0)].id)
                    true
                }
            }
            GamepadAction.DOWN, GamepadAction.RIGHT -> {
                if (roms.isEmpty()) false
                else {
                    val nextIdx = (romIdx + 1).coerceAtMost(roms.lastIndex)
                    selectRommRom(roms[nextIdx].id)
                    if (nextIdx == roms.lastIndex && romm.canLoadMore) {
                        loadMoreRommRoms()
                    }
                    true
                }
            }
            GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                val platforms = romm.platforms
                if (platforms.isEmpty()) false
                else {
                    val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                    val pIdx = platforms.indexOfFirst { it.id == romm.openedPlatformId }.coerceAtLeast(0)
                    openRommPlatform(platforms[(pIdx + delta).mod(platforms.size)].id)
                    true
                }
            }
            GamepadAction.CONFIRM -> {
                if (currentRom == null) false
                else {
                    val localMatch = state.matchedLocalGameByRomId[currentRom.id]
                        ?: findMatchingLocalGame(currentRom, state.allGames)
                    if (localMatch != null) launchGame(localMatch) else downloadRommRom(currentRom)
                    true
                }
            }
            GamepadAction.FAVORITE -> currentRom?.let { downloadRommRom(it); true } ?: false
            GamepadAction.BACK -> {
                if (romm.searchQuery.isNotBlank()) searchRommRoms("")
                else closeOpenedRommPlatform()
                true
            }
            else -> false
        }
    }

    private fun handleRetroAchievementsGamepad(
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
            return when (action) {
                GamepadAction.UP, GamepadAction.LEFT -> {
                    if (filtered.isEmpty()) false
                    else {
                        val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                        coordinator.selectRaAchievement(filtered[(idx - 1).coerceAtLeast(0)].id)
                        true
                    }
                }
                GamepadAction.DOWN, GamepadAction.RIGHT -> {
                    if (filtered.isEmpty()) false
                    else {
                        val idx = filtered.indexOfFirst { it.id == selectedAch?.id }.coerceAtLeast(0)
                        coordinator.selectRaAchievement(filtered[(idx + 1).coerceAtMost(filtered.lastIndex)].id)
                        true
                    }
                }
                GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                    val filters = RaAchievementFilter.entries
                    val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                    val next = filters[(filters.indexOf(ra.achievementFilter) + delta).mod(filters.size)]
                    setRaAchievementFilter(next)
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
                else -> true
            }
        }

        return when (action) {
            GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                val tabs = RaSubTab.entries
                val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                selectRaSubTab(tabs[(tabs.indexOf(ra.activeSubTab) + delta).mod(tabs.size)])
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
                    val highlighted = games.firstOrNull { it.gameId == state.coordinator.highlightedRaGameId }
                        ?: games.firstOrNull()
                    val idx = games.indexOfFirst { it.gameId == highlighted?.gameId }.coerceAtLeast(0)
                    when (action) {
                        GamepadAction.UP -> if (games.isEmpty() || idx == 0) {
                            coordinator.setPageSearchBarFocused(true); true
                        } else {
                            coordinator.highlightRaGame(games[idx - 1].gameId); true
                        }
                        GamepadAction.LEFT -> if (games.isNotEmpty()) {
                            coordinator.highlightRaGame(games[(idx - 1).coerceAtLeast(0)].gameId); true
                        } else false
                        GamepadAction.DOWN, GamepadAction.RIGHT -> if (games.isNotEmpty()) {
                            coordinator.highlightRaGame(games[(idx + 1).coerceAtMost(games.lastIndex)].gameId); true
                        } else false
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
                RaSubTab.PLANNER -> {
                    val plans = ra.plannedAchievements
                    val selectedPlan = plans.firstOrNull { it.achievementId == state.coordinator.selectedPlannedAchievementId }
                        ?: plans.firstOrNull()
                    val idx = plans.indexOfFirst { it.achievementId == selectedPlan?.achievementId }.coerceAtLeast(0)
                    when (action) {
                        GamepadAction.UP, GamepadAction.LEFT -> if (plans.isNotEmpty()) {
                            coordinator.selectPlannedAchievement(plans[(idx - 1).coerceAtLeast(0)].achievementId); true
                        } else false
                        GamepadAction.DOWN, GamepadAction.RIGHT -> if (plans.isNotEmpty()) {
                            coordinator.selectPlannedAchievement(plans[(idx + 1).coerceAtMost(plans.lastIndex)].achievementId); true
                        } else false
                        GamepadAction.CONFIRM -> selectedPlan?.let {
                            coordinator.selectRaAchievement(it.achievementId)
                            selectRaGame(it.gameId)
                            true
                        } ?: false
                        GamepadAction.FAVORITE -> selectedPlan?.let {
                            removePlannedAchievement(it.achievementId)
                            true
                        } ?: false
                        else -> false
                    }
                }
                RaSubTab.WANT_TO_PLAY -> {
                    val games = ra.filteredWantToPlay
                    val highlighted = games.firstOrNull { it.gameId == state.coordinator.highlightedRaGameId }
                        ?: games.firstOrNull()
                    val idx = games.indexOfFirst { it.gameId == highlighted?.gameId }.coerceAtLeast(0)
                    when (action) {
                        GamepadAction.UP -> if (games.isEmpty() || idx == 0) {
                            coordinator.setPageSearchBarFocused(true); true
                        } else {
                            coordinator.highlightRaGame(games[idx - 1].gameId); true
                        }
                        GamepadAction.LEFT -> if (games.isNotEmpty()) {
                            coordinator.highlightRaGame(games[(idx - 1).coerceAtLeast(0)].gameId); true
                        } else false
                        GamepadAction.DOWN, GamepadAction.RIGHT -> if (games.isNotEmpty()) {
                            coordinator.highlightRaGame(games[(idx + 1).coerceAtMost(games.lastIndex)].gameId); true
                        } else false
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

    private fun handleDownloadsGamepad(
        state: InfinityUiState,
        action: GamepadAction
    ): Boolean {
        val coord = state.coordinator
        val downloads = if (coord.selectedDownloadTab == DownloadsFilterTab.MEDIA_SCRAPING) emptyList() else state.downloads
        val selected = downloads.firstOrNull { it.entity.id == coord.selectedDownloadId } ?: downloads.firstOrNull()
        val idx = downloads.indexOfFirst { it.entity.id == selected?.entity?.id }.coerceAtLeast(0)

        return when (action) {
            GamepadAction.PREV_PLATFORM, GamepadAction.NEXT_PLATFORM -> {
                val tabs = DownloadsFilterTab.entries
                val delta = if (action == GamepadAction.PREV_PLATFORM) -1 else 1
                setDownloadTab(tabs[(tabs.indexOf(coord.selectedDownloadTab) + delta).mod(tabs.size)])
                true
            }
            GamepadAction.UP, GamepadAction.LEFT -> if (downloads.isNotEmpty()) {
                selectDownloadItem(downloads[(idx - 1).coerceAtLeast(0)].entity.id)
                true
            } else false
            GamepadAction.DOWN, GamepadAction.RIGHT -> if (downloads.isNotEmpty()) {
                selectDownloadItem(downloads[(idx + 1).coerceAtMost(downloads.lastIndex)].entity.id)
                true
            } else false
            GamepadAction.CONFIRM -> selected?.let { entry ->
                when (entry.statusEnum) {
                    DownloadStatus.COMPLETED -> entry.entity.localGameId?.let { launchLocalGameById(it) }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> retryDownload(entry.entity.id)
                    else -> Unit
                }
                true
            } ?: false
            GamepadAction.FAVORITE -> selected?.let { entry ->
                when (entry.statusEnum) {
                    DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> cancelDownload(entry.entity.id)
                    else -> deleteDownloadRecord(entry.entity.id)
                }
                true
            } ?: false
            GamepadAction.BACK -> true
            else -> false
        }
    }

    private fun handleSettingsGamepad(
        action: GamepadAction
    ): Boolean = handleSettingsGamepadAction(coordinator, action)

    private fun findMatchingLocalGame(rom: RommRom, allGames: List<GameEntity>): GameEntity? {
        val romFile = rom.fileName.trim()
        val romTitle = rom.name.trim()
        return allGames.firstOrNull { g ->
            g.fileName.equals(romFile, ignoreCase = true) ||
                (g.title.equals(romTitle, ignoreCase = true) &&
                    (rom.platformSlug.isBlank() || g.platformId.equals(rom.platformSlug, ignoreCase = true)))
        }
    }

    fun setSearchQuery(query: String) = coordinator.setSearchQuery(query)
    fun setSortOrder(order: GameSortOrder) = coordinator.setSortOrder(order)
    fun cycleSortOrder() = coordinator.cycleSortOrder()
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
                val opened = container.emulatorLauncher.openStoreOrWebForPackage(
                    context = container.appContext,
                    packageName = action.packageName
                )
                if (!opened) {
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

    fun launchGame(game: GameEntity, explicitProfileOverride: EmulatorProfile? = null) {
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
            detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds
        )

        when (result) {
            is LaunchResult.Success -> {
                coordinator.closeLaunchFallback()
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
            container.refreshInstalledPackagesAndApps()
        }
    }

    fun openAppDrawer(
        controllerFocused: Boolean = false,
        assignDockSlot: Int? = null,
        showOnPrimaryTop: Boolean = false
    ) {
        val allowControllerFocus = controllerFocused && (showOnPrimaryTop || !uiState.value.isDualSimulatedOrActive)
        coordinator.openAppDrawer(
            controllerFocused = allowControllerFocus,
            assignDockSlot = assignDockSlot,
            showOnPrimaryTop = showOnPrimaryTop
        )
    }

    fun closeAppDrawer() {
        coordinator.closeAppDrawer()
    }

    fun toggleAppDrawer(controllerFocused: Boolean = false) {
        val current = coordinator.state.value
        if (current.isAppDrawerOpen) {
            coordinator.closeAppDrawer()
        } else {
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

    fun setAutoHideBottomDock(enabled: Boolean) {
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
            if (!onBottomScreen) {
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
        container.displayTopologyManager.refresh()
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

    // --- Settings Categories & Controller Focus ---
    fun selectSettingsCategory(category: SettingsCategory?) {
        coordinator.selectSettingsCategory(category)
    }

    fun focusSettingsCategory(category: SettingsCategory) {
        coordinator.focusSettingsCategory(category)
    }

    fun setSettingsCategoryGridColumns(columns: Int) {
        coordinator.setSettingsCategoryGridColumns(columns)
    }

    fun selectSettingsSubcategory(subcategory: SettingsSubcategory?) {
        coordinator.selectSettingsSubcategory(subcategory)
    }

    fun navigateSettingsBack(): Boolean {
        return coordinator.navigateSettingsBack()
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
                mediaRootTreeUri = s.mediaRootTreeUri
            )
        }
    }

    fun setMediaRoot(path: String?, treeUri: String?) {
        viewModelScope.launch {
            val resolvedPosix = path?.takeIf { it.isNotBlank() }
                ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            settingsRepo.setMediaRoot(resolvedPosix, treeUri)
            val s = uiState.value.settings
            coordinator.postStatus("Scraped Media folder updated")
            if (s.onboardingComplete && s.autoImportLocalMedia && (s.romRootPath != null || s.romRootTreeUri != null)) {
                container.romScanner.scanLibrary(
                    romRootPath = s.romRootPath,
                    romRootTreeUri = s.romRootTreeUri,
                    autoImportLocalMedia = true,
                    mediaRootPath = resolvedPosix,
                    mediaRootTreeUri = treeUri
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
                forceFullRescan = forceFullRescan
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
        if (mode == ScreenMode.FORCE_SINGLE) {
            coordinator.endTextEdit()
            coordinator.closeAppDrawer()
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

    fun setCompanionDimOled(dim: Boolean) {
        viewModelScope.launch { settingsRepo.setCompanionDimOled(dim) }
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
        viewModelScope.launch { libraryRepo.setPlatformDefaultEmulator(platformId, emulatorId) }
    }

    fun autoDetectAndAssignEmulators() {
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
            if (snapshot.allFilesAccess) {
                ensureInfinityDirectoryTreeInternal()
            }
        }
    }

    fun refreshDefaultHomeStatus() {
        refreshSystemPermissions()
    }

    fun openSystemHomeSettings() {
        container.homeLauncherManager.openSystemHomeSettings()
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

    // --- 7-Step Startup Setup Wizard ---
    private suspend fun ensureInfinityDirectoryTreeInternal() {
        withContext(Dispatchers.IO) {
            runCatching {
                val base = File(Environment.getExternalStorageDirectory(), "Infinity FE")
                if (!base.exists()) base.mkdirs()
                INFINITY_SUBFOLDERS.forEach { folder ->
                    val sub = File(base, folder)
                    if (!sub.exists()) sub.mkdirs()
                }
            }
            val current = settingsRepo.settingsFlow.first()
            if (current.romRootPath.isNullOrBlank() && current.romRootTreeUri.isNullOrBlank()) {
                settingsRepo.setRomRoot(DEFAULT_ROM_ROOT_PATH, null)
            }
            if (current.mediaRootPath.isNullOrBlank() && current.mediaRootTreeUri.isNullOrBlank()) {
                settingsRepo.setMediaRoot(DEFAULT_MEDIA_ROOT_PATH, null)
            }
        }
    }

    fun setWizardLayout(itemCount: Int, gridPositions: Map<Int, Pair<Int, Int>>?) {
        coordinator.setWizardLayout(itemCount, gridPositions)
    }

    fun setWizardFocusedIndex(index: Int) {
        coordinator.setWizardFocusedIndex(index)
    }

    fun setWizardCreateConsoleSubfolders(enabled: Boolean) {
        coordinator.setWizardCreateConsoleSubfolders(enabled)
    }

    fun setWizardScanAndScrapeOnLaunch(enabled: Boolean) {
        coordinator.setWizardScanAndScrapeOnLaunch(enabled)
    }

    fun setWizardSaveConfigBackupOnLaunch(enabled: Boolean) {
        coordinator.setWizardSaveConfigBackupOnLaunch(enabled)
    }

    fun openWizardPlatformEditor(platformId: String?) {
        coordinator.openWizardPlatformEditor(platformId)
    }

    fun openWizardOnlineEditor(service: String?) {
        coordinator.openWizardOnlineEditor(service)
    }

    fun setWizardStep(step: Int) {
        coordinator.setWizardStep(step)
    }

    fun resetWizardStoragePath(isRom: Boolean) {
        viewModelScope.launch {
            if (uiState.value.systemPermissions.allFilesAccess) {
                ensureInfinityDirectoryTreeInternal()
            }
            if (isRom) {
                settingsRepo.setRomRoot(DEFAULT_ROM_ROOT_PATH, null)
                coordinator.postStatus("ROMs folder reset to Infinity FE/ROMs")
            } else {
                settingsRepo.setMediaRoot(DEFAULT_MEDIA_ROOT_PATH, null)
                coordinator.postStatus("Scraped Media folder reset to Infinity FE/Media")
            }
        }
    }

    private suspend fun createConsoleSubfoldersInActiveRomRoot() {
        withContext(Dispatchers.IO) {
            val s = uiState.value.settings
            val folderNames = DefaultPlatforms.all.mapNotNull { it.folderAliases().firstOrNull() }.distinct()
            val posix = s.romRootPath?.takeIf { it.isNotBlank() }
                ?: s.romRootTreeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
            if (posix != null) {
                runCatching {
                    val root = File(posix)
                    if (!root.exists()) root.mkdirs()
                    folderNames.forEach { folder ->
                        val dir = File(root, folder)
                        if (!dir.exists()) dir.mkdirs()
                    }
                }
            } else {
                val treeUri = s.romRootTreeUri?.let { Uri.parse(it) } ?: return@withContext
                runCatching {
                    val docRoot = DocumentFile.fromTreeUri(container.appContext, treeUri) ?: return@runCatching
                    folderNames.forEach { folder ->
                        if (docRoot.findFile(folder) == null) {
                            docRoot.createDirectory(folder)
                        }
                    }
                }
            }
        }
    }

    fun advanceWizardStep(skipOptional: Boolean = false) {
        val state = uiState.value
        val wiz = state.coordinator.setupWizard
        val step = wiz.currentStep
        if (step == 3 && !state.systemPermissions.allFilesAccess) {
            coordinator.postStatus("Grant All Files Access before continuing")
            return
        }
        if (step == 4) {
            viewModelScope.launch {
                if (!skipOptional && wiz.createConsoleSubfolders) {
                    createConsoleSubfoldersInActiveRomRoot()
                }
                val latestSettings = settingsRepo.settingsFlow.first()
                container.romScanner.scanLibrary(
                    romRootPath = latestSettings.romRootPath,
                    romRootTreeUri = latestSettings.romRootTreeUri,
                    autoImportLocalMedia = latestSettings.autoImportLocalMedia,
                    mediaRootPath = latestSettings.mediaRootPath,
                    mediaRootTreeUri = latestSettings.mediaRootTreeUri
                )
                container.scanAndAutoAssignEmulators(overwriteExisting = false)
            }
            coordinator.setWizardStep(5)
            return
        }
        if (step in 1..6) {
            coordinator.setWizardStep(step + 1)
        }
    }

    fun stepBackWizard() {
        val wiz = uiState.value.coordinator.setupWizard
        when {
            wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
            wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
            wiz.currentStep > 1 -> coordinator.setWizardStep(wiz.currentStep - 1)
        }
    }

    private suspend fun writeWizardConfigBackupToDefaultFolder(): Boolean = withContext(Dispatchers.IO) {
        val jsonText = container.backupManager.exportBackupJson().getOrNull() ?: return@withContext false
        runCatching {
            val base = File(Environment.getExternalStorageDirectory(), "Infinity FE")
            val configDir = File(base, "Config")
            if (!configDir.exists()) configDir.mkdirs()
            File(configDir, "infinity-fe-backup.json").writeText(jsonText, Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    fun saveConfigBackupToDefaultFolderNow() {
        viewModelScope.launch {
            if (!uiState.value.systemPermissions.allFilesAccess) {
                coordinator.postStatus("All Files Access required to write Infinity FE/Config")
                return@launch
            }
            val ok = writeWizardConfigBackupToDefaultFolder()
            val msg = if (ok) {
                "Saved backup to Infinity FE/Config/infinity-fe-backup.json"
            } else {
                "Unable to write config backup file"
            }
            coordinator.setWizardBackupSavedMessage(msg)
            coordinator.postStatus(msg)
        }
    }

    fun finishSetupWizard() {
        viewModelScope.launch {
            val state = uiState.value
            val wiz = state.coordinator.setupWizard
            if (state.systemPermissions.allFilesAccess) {
                ensureInfinityDirectoryTreeInternal()
                if (wiz.saveConfigBackupOnLaunch) {
                    writeWizardConfigBackupToDefaultFolder()
                }
            }
            settingsRepo.setOnboardingComplete(true)
            coordinator.resetWizardState()
            if (wiz.scanAndScrapeOnLaunch) {
                triggerLibraryScan(forceFullRescan = false)
                container.metadataScraperManager.enqueueBatchScrape(onlyMissingCover = true)
            }
        }
    }

    fun resetAndRerunSetupWizard() {
        viewModelScope.launch {
            settingsRepo.resetWizardFactoryDefaults()
            if (uiState.value.systemPermissions.allFilesAccess) {
                ensureInfinityDirectoryTreeInternal()
            }
            coordinator.resetWizardState()
            coordinator.postStatus("Setup Wizard reset to factory defaults")
        }
    }

    private fun handleWizardGamepadAction(
        state: InfinityUiState,
        action: GamepadAction
    ): Boolean {
        val wiz = state.coordinator.setupWizard
        val step = wiz.currentStep
        return when (action) {
            GamepadAction.SWAP_SCREENS -> {
                toggleScreenSwap()
                true
            }
            GamepadAction.SETTINGS -> {
                val isOptionalStep = step in setOf(2, 4, 5, 6) ||
                    (step == 3 && state.systemPermissions.allFilesAccess)
                if (wiz.editingPlatformId == null && wiz.editingOnlineService == null && isOptionalStep) {
                    advanceWizardStep(skipOptional = true)
                } else if (step == 3 && !state.systemPermissions.allFilesAccess) {
                    coordinator.postStatus("Grant All Files Access to continue")
                }
                true
            }
            GamepadAction.BACK -> {
                when {
                    wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
                    wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
                    step > 1 -> coordinator.setWizardStep(step - 1)
                }
                true
            }
            GamepadAction.UP -> {
                coordinator.moveWizardGridFocus(deltaRow = -1, deltaCol = 0)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
                true
            }
            GamepadAction.LEFT -> {
                coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = -1)
                true
            }
            GamepadAction.RIGHT -> {
                coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
                true
            }
            GamepadAction.CONFIRM -> {
                coordinator.activateWizardFocusedItem()
                true
            }
            else -> true
        }
    }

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

fun buildPageOptions(
    state: InfinityUiState,
    kind: PageOptionsMenuKind
): List<ConsoleOptionItem> = when (kind) {
    PageOptionsMenuKind.LOCAL_LIBRARY -> buildList {
        add(
            ConsoleOptionItem(
                id = "cycle_sort",
                label = "Sort: ${state.coordinator.sortOrder.label}",
                subtitle = "Cycle game list sort order"
            )
        )
        add(
            ConsoleOptionItem(
                id = "toggle_favorites",
                label = if (state.coordinator.filterOnlyFavorites) "Show All Games" else "Favorites Only",
                subtitle = "Toggle favorite filter"
            )
        )
        if (state.availableRegions.isNotEmpty()) {
            add(
                ConsoleOptionItem(
                    id = "cycle_region",
                    label = "Region: ${state.coordinator.filterRegion ?: "All"}",
                    subtitle = "Cycle region filter"
                )
            )
        }
        if (state.coordinator.searchQuery.isNotBlank() ||
            state.coordinator.filterOnlyFavorites ||
            state.coordinator.filterRegion != null
        ) {
            add(
                ConsoleOptionItem(
                    id = "clear_filters",
                    label = "Reset Search & Filters",
                    subtitle = "Clear active search, favorite, and region filters"
                )
            )
        }
        val onConsoleLevel1 = state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
            state.coordinator.openedConsoleId == null
        if (!onConsoleLevel1) {
            add(
                ConsoleOptionItem(
                    id = "search",
                    label = "Search ROMs",
                    subtitle = "Open on-screen keyboard to filter games"
                )
            )
        }
        add(ConsoleOptionItem(id = "close", label = "Close"))
    }

    PageOptionsMenuKind.ANDROID_FOLDER -> listOf(
        ConsoleOptionItem(
            id = "toggle_tab",
            label = if (state.coordinator.androidAppTab == AndroidAppFilterTab.FAVORITES) {
                "Show All Apps"
            } else {
                "Show Favorites Only"
            },
            subtitle = "Switch folder tab"
        ),
        ConsoleOptionItem(
            id = "search",
            label = "Search Folder",
            subtitle = "Open on-screen keyboard to filter apps"
        ),
        ConsoleOptionItem(
            id = "refresh_apps",
            label = "Rescan Installed Apps",
            subtitle = "Refresh app list and icons from Android"
        ),
        ConsoleOptionItem(id = "close", label = "Close")
    )

    PageOptionsMenuKind.ROMM -> buildList {
        val showRommList = state.rommState.openedPlatformId != null || state.rommState.searchQuery.isNotBlank()
        if (showRommList) {
            add(
                ConsoleOptionItem(
                    id = "cycle_sort",
                    label = "Sort: ${state.coordinator.rommSortOrder.label}",
                    subtitle = "Cycle ROM list sort order"
                )
            )
            add(
                ConsoleOptionItem(
                    id = "toggle_local",
                    label = if (state.coordinator.rommFilterOnlyLocal) "Show All Server ROMs" else "On Device Only",
                    subtitle = "Toggle locally installed filter"
                )
            )
            if (state.availableRommRegions.isNotEmpty()) {
                add(
                    ConsoleOptionItem(
                        id = "cycle_region",
                        label = "Region: ${state.coordinator.rommFilterRegion ?: "All"}",
                        subtitle = "Cycle region filter"
                    )
                )
            }
            if (state.rommState.searchQuery.isNotBlank() ||
                state.coordinator.rommFilterOnlyLocal ||
                state.coordinator.rommFilterRegion != null
            ) {
                add(
                    ConsoleOptionItem(
                        id = "clear_filters",
                        label = "Reset Search & Filters",
                        subtitle = "Clear active search, on-device, and region filters"
                    )
                )
            }
            add(
                ConsoleOptionItem(
                    id = "search",
                    label = "Search RomM Server",
                    subtitle = "Open keyboard to search remote ROMs"
                )
            )
        } else {
            add(
                ConsoleOptionItem(
                    id = "search",
                    label = "Search RomM Server",
                    subtitle = "Open keyboard to search remote ROMs"
                )
            )
        }
        add(
            ConsoleOptionItem(
                id = "refresh",
                label = "Refresh Platforms & ROMs",
                subtitle = "Re-fetch server library"
            )
        )
        if (state.rommState.canLoadMore) {
            add(
                ConsoleOptionItem(
                    id = "load_more",
                    label = "Load More ROMs",
                    subtitle = "Fetch the next page of server results"
                )
            )
        }
        add(
            ConsoleOptionItem(
                id = "disconnect",
                label = "Disconnect RomM Server",
                subtitle = "Sign out of ${state.rommState.serverUrl}",
                isDestructive = true
            )
        )
        add(ConsoleOptionItem(id = "close", label = "Close"))
    }

    PageOptionsMenuKind.RETRO_ACHIEVEMENTS -> buildList {
        if (state.raState.activeSubTab == RaSubTab.PLANNER) {
            val selectedPlan = state.raState.plannedAchievements.firstOrNull {
                it.achievementId == state.coordinator.selectedPlannedAchievementId
            } ?: state.raState.plannedAchievements.firstOrNull()
            if (selectedPlan != null) {
                add(
                    ConsoleOptionItem(
                        id = "edit_plan_note",
                        label = "Edit Planner Note",
                        subtitle = selectedPlan.title
                    )
                )
            }
        } else {
            add(
                ConsoleOptionItem(
                    id = "search",
                    label = "Search RetroAchievements",
                    subtitle = "Open keyboard to filter games"
                )
            )
        }
        if (state.raState.activeSubTab == RaSubTab.MY_GAMES) {
            add(
                ConsoleOptionItem(
                    id = "cycle_filter",
                    label = "Filter: ${state.raState.gameFilter.label}",
                    subtitle = "Cycle completion filter"
                )
            )
        }
        add(
            ConsoleOptionItem(
                id = "refresh",
                label = "Refresh Profile & Games",
                subtitle = "Sync latest RetroAchievements progress"
            )
        )
        add(
            ConsoleOptionItem(
                id = "logout",
                label = "Sign Out",
                subtitle = "Disconnect ${state.raState.username}",
                isDestructive = true
            )
        )
        add(ConsoleOptionItem(id = "close", label = "Close"))
    }

    PageOptionsMenuKind.DOWNLOADS -> buildList {
        if (state.scrapeProgress.isScraping) {
            add(
                ConsoleOptionItem(
                    id = "cancel_scrape",
                    label = "Cancel Active Scrape",
                    subtitle = "Stop the current artwork scrape job",
                    isDestructive = true
                )
            )
        } else if (state.allGamesCount > 0) {
            add(
                ConsoleOptionItem(
                    id = "scrape_missing",
                    label = "Scrape Missing Artwork",
                    subtitle = "Fetch box art & metadata for unscraped ROMs"
                )
            )
            add(
                ConsoleOptionItem(
                    id = "rescrape_all",
                    label = "Rescrape All Games",
                    subtitle = "Re-fetch artwork for all ${state.allGamesCount} games"
                )
            )
        }
        add(
            ConsoleOptionItem(
                id = "clear_finished",
                label = "Clear Finished & Scrape History",
                subtitle = "Remove completed/failed download rows and scrape logs"
            )
        )
        add(ConsoleOptionItem(id = "close", label = "Close"))
    }
}

