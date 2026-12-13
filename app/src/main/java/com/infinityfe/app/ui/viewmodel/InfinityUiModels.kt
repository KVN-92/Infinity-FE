package com.infinityfe.app.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.diagnostics.DiagnosticLogEntry
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SystemPermissionsStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.emulator.RomVerificationReport
import com.infinityfe.app.emulator.SystemEmulatorScanResult
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.RommUiState
import com.infinityfe.app.scanner.ScanProgress
import com.infinityfe.app.scraper.ScrapeProgress
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ServiceConnectionStatus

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

@Immutable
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

@Immutable
data class AppFolderInfo(
    val entity: AppFolderEntity,
    val apps: List<AndroidAppInfo>,
    val visibleAppCount: Int
)

@Immutable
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
    if (isDualScreen) {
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
    }
    actions += AppQuickActionItem(
        id = "close",
        label = "Close"
    )
    return actions
}

@Immutable
data class ChildAllowlistCountsSummary(
    val profileIndex: Int,
    val consolesCount: Int = 0,
    val collectionsCount: Int = 0,
    val individualGamesCount: Int = 0,
    val androidAppsCount: Int = 0,
    val totalPlayableGamesCount: Int = 0
)

@Immutable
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
    val scrapeRateHistory: List<Int> = emptyList(),
    val emulatorScanResult: SystemEmulatorScanResult = SystemEmulatorScanResult(),
    val isScanningEmulators: Boolean = false,
    val steamGridDbTestStatus: ServiceConnectionStatus = ServiceConnectionStatus(),
    val screenScraperTestStatus: ServiceConnectionStatus = ServiceConnectionStatus(),
    val rawUnfilteredPlatforms: List<PlatformWithCount> = emptyList(),
    val rawUnfilteredGames: List<GameEntity> = emptyList(),
    val rawUnfilteredCollections: List<CollectionWithCount> = emptyList(),
    val rawUnfilteredAndroidApps: List<AndroidAppInfo> = emptyList(),
    val libraryStats: com.infinityfe.app.domain.LibraryStatsSummary = com.infinityfe.app.domain.LibraryStatsSummary(),
    val biosReadinessByPlatform: Map<String, com.infinityfe.app.emulator.PlatformBiosReadiness> = emptyMap(),
    val matchedRaByGameId: Map<Long, com.infinityfe.app.retroachievements.RaGameProgressSummary> = emptyMap(),
    val activeSessionRaDetail: com.infinityfe.app.retroachievements.RaGameDetail? = null,
    val detailMultiDiscSiblings: List<com.infinityfe.app.data.db.MultiDiscEntry> = emptyList(),
    val detailGameplayScreenshots: List<String> = emptyList(),
    val childPlaytimeStatus: com.infinityfe.app.domain.ChildPlaytimeStatus? = null,
    val childAllowlistSummaries: List<ChildAllowlistCountsSummary> = emptyList(),
    val childActivityLedger: com.infinityfe.app.session.ChildActivityLedger = com.infinityfe.app.session.ChildActivityLedger(),
    val libraryHealthReport: com.infinityfe.app.storage.LibraryHealthReport? = null,
    val isAuditingLibraryHealth: Boolean = false,
    val isBusyStorageOperation: Boolean = false,
    val isHydrated: Boolean = false
) {
    val isDualScreenActive: Boolean
        get() = settings.screenMode == ScreenMode.AUTO_DUAL &&
            topology.hasDualDisplays &&
            !coordinator.isPortraitTestMode

    val isVerticalTestActive: Boolean
        get() = coordinator.isPortraitTestMode

    val isDualSimulatedOrActive: Boolean
        get() = isDualScreenActive || (isVerticalTestActive && settings.screenMode != ScreenMode.FORCE_SINGLE)
}

fun RommUiState.toConnectionStatus(idleHint: String = "Saves right away and tests your RomM server login"): ServiceConnectionStatus {
    return when {
        isConnecting -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Connecting to ${serverUrl.ifBlank { "RomM server" }}..."
        )
        !errorMessage.isNullOrBlank() -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        isConnected -> {
            val countLabel = if (platforms.size == 1) "1 console ready" else "${platforms.size} consoles ready"
            ServiceConnectionStatus(
                phase = ConnectionTestPhase.SUCCESS,
                message = "Connected to ${serverUrl.ifBlank { "RomM" }} • $countLabel"
            )
        }
        else -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = idleHint
        )
    }
}

fun RaUiState.toConnectionStatus(idleHint: String = "Saves right away and verifies your RetroAchievements key"): ServiceConnectionStatus {
    return when {
        isLoadingAuth -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Signing in as ${username.ifBlank { "player" }}..."
        )
        !errorMessage.isNullOrBlank() -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        isLoggedIn -> {
            val pts = profile?.totalPoints
            val ptsSuffix = if (pts != null) " • $pts pts" else ""
            ServiceConnectionStatus(
                phase = ConnectionTestPhase.SUCCESS,
                message = "Connected as ${profile?.username?.ifBlank { username } ?: username}$ptsSuffix"
            )
        }
        else -> ServiceConnectionStatus(
            phase = ConnectionTestPhase.IDLE,
            message = idleHint
        )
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
        if (!state.settings.isChildModeActive) {
            add(
                ConsoleOptionItem(
                    id = "cycle_completion_status",
                    label = "Status: ${state.coordinator.filterCompletionStatus?.displayLabel ?: "All"}",
                    subtitle = "Filter by backlog completion tag"
                )
            )
        }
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
            state.coordinator.filterRegion != null ||
            state.coordinator.filterCompletionStatus != null
        ) {
            add(
                ConsoleOptionItem(
                    id = "clear_filters",
                    label = "Reset Search & Filters",
                    subtitle = "Clear active search, favorite, status, and region filters"
                )
            )
        }
        val onConsoleLevel1 = state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
            state.coordinator.openedConsoleId == null
        val selectedGame = state.selectedGame
        if (!onConsoleLevel1 && selectedGame != null) {
            add(
                ConsoleOptionItem(
                    id = "toggle_selected_favorite",
                    label = if (selectedGame.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    subtitle = selectedGame.title
                )
            )
        }
        if (!onConsoleLevel1 && state.displayedGames.size > 8) {
            add(
                ConsoleOptionItem(
                    id = "az_quick_jump",
                    label = "Jump A–Z",
                    subtitle = "Open alphabet quick-jump grid (or press R3)"
                )
            )
        }
        if (state.allGamesCount > 0) {
            add(
                ConsoleOptionItem(
                    id = "surprise_me",
                    label = "Surprise Me Roulette",
                    subtitle = "Spin a random game from current view or unplayed backlog"
                )
            )
        }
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
        if (state.coordinator.selectedRommBatchIds.isNotEmpty()) {
            add(
                ConsoleOptionItem(
                    id = "download_batch",
                    label = "Download Batch (${state.coordinator.selectedRommBatchIds.size} ROMs)",
                    subtitle = "Enqueue all selected RomM games"
                )
            )
            add(
                ConsoleOptionItem(
                    id = "clear_batch",
                    label = "Clear Batch Selection",
                    subtitle = "Uncheck ${state.coordinator.selectedRommBatchIds.size} selected ROM(s)"
                )
            )
        }
        val selRom = state.rommState.selectedRom
        if (showRommList && selRom != null) {
            val inBatch = selRom.id in state.coordinator.selectedRommBatchIds
            add(
                ConsoleOptionItem(
                    id = "toggle_selected_batch",
                    label = if (inBatch) "Remove from Batch Queue" else "Add to Batch Queue",
                    subtitle = selRom.name
                )
            )
        }
        if (showRommList && state.displayedRommRoms.size > 8) {
            add(
                ConsoleOptionItem(
                    id = "az_quick_jump",
                    label = "Jump A–Z",
                    subtitle = "Open alphabet quick-jump grid (or press R3)"
                )
            )
        }
        if (state.rommState.isConnected && !state.settings.isDestructiveActionsLocked) {
            add(
                ConsoleOptionItem(
                    id = "import_romm_favorites_collections",
                    label = "Import RomM Favorites & Collections",
                    subtitle = "Sync server favorites & collections onto matching local ROMs"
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
        if (!state.settings.isDestructiveActionsLocked) {
            add(
                ConsoleOptionItem(
                    id = "disconnect",
                    label = "Disconnect RomM Server",
                    subtitle = "Sign out of ${state.rommState.serverUrl}",
                    isDestructive = true
                )
            )
        }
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
