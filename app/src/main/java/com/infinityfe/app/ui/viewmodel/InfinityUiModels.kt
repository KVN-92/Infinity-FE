package com.infinityfe.app.ui.viewmodel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Immutable
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.MAX_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.MIN_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.diagnostics.DiagnosticLogEntry
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.AndroidAppFilterTab
import com.infinityfe.app.display.ConsoleCategory
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.DisplayTopology
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SystemPermissionsStatus
import com.infinityfe.app.display.parseCustomFolderId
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
import com.infinityfe.app.ui.input.buttonGlyphsFor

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
    val continuePlayingGame: GameEntity? = null,
    val globalSearchRommResults: List<RommRom> = emptyList(),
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

fun resolveActivePageOptionsMenuKind(state: InfinityUiState): PageOptionsMenuKind {
    val coord = state.coordinator
    return when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val isAndroidFolder = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                parseCustomFolderId(coord.openedConsoleId) != null
            if (isAndroidFolder) PageOptionsMenuKind.ANDROID_FOLDER else PageOptionsMenuKind.LOCAL_LIBRARY
        }
        FrontendSection.ROMM_SERVER -> PageOptionsMenuKind.ROMM
        FrontendSection.RETRO_ACHIEVEMENTS -> PageOptionsMenuKind.RETRO_ACHIEVEMENTS
        FrontendSection.DOWNLOADS -> PageOptionsMenuKind.DOWNLOADS
        FrontendSection.SETTINGS -> PageOptionsMenuKind.SETTINGS
    }
}

fun buildPageOptions(
    state: InfinityUiState,
    kind: PageOptionsMenuKind
): List<ConsoleOptionItem> {
    val glyphs = buttonGlyphsFor(
        generation = ButtonGlyphGeneration.defaultFor(state.settings.buttonGlyphStyle),
        swapConfirmBack = state.settings.swapConfirmBackButtons
    )
    return when (kind) {
        PageOptionsMenuKind.LOCAL_LIBRARY -> buildList {
            val onConsoleLevel1 = state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                state.coordinator.openedConsoleId == null
            add(
                ConsoleOptionItem(
                    id = "cycle_sort",
                    label = "Sort: ${state.coordinator.sortOrder.label}",
                    subtitle = "Cycle Title, Recently Played, Recently Added, or Release Date",
                    icon = Icons.Rounded.SortByAlpha,
                    assignedButtonGlyph = "L3"
                )
            )
            add(
                ConsoleOptionItem(
                    id = "toggle_favorites",
                    label = if (state.coordinator.filterOnlyFavorites) "Favorites Filter: On" else "Favorites Filter: Off",
                    subtitle = "Show only starred games",
                    icon = Icons.Rounded.Favorite
                )
            )
            if (!state.settings.isChildModeActive) {
                add(
                    ConsoleOptionItem(
                        id = "cycle_completion_status",
                        label = "Backlog Filter: ${state.coordinator.filterCompletionStatus?.displayLabel ?: "All"}",
                        subtitle = "Filter by Playing, Beaten, Completed, Dropped, or Unplayed",
                        icon = Icons.Rounded.FilterList
                    )
                )
                add(
                    ConsoleOptionItem(
                        id = "toggle_hide_clones",
                        label = if (state.settings.hideRegionClones) "Hide Region Clones: On" else "Hide Region Clones: Off",
                        subtitle = "Collapse duplicate regional versions into your preferred release",
                        icon = Icons.Rounded.Language
                    )
                )
            }
            if (state.availableRegions.isNotEmpty()) {
                add(
                    ConsoleOptionItem(
                        id = "cycle_region",
                        label = "Region: ${state.coordinator.filterRegion ?: "All"}",
                        subtitle = "Cycle region filter",
                        icon = Icons.Rounded.Language
                    )
                )
            }
            val selectedGame = state.selectedGame
            if (!onConsoleLevel1 && selectedGame != null && !state.settings.isChildModeActive) {
                add(
                    ConsoleOptionItem(
                        id = "quick_collections",
                        label = "Add to Collections",
                        subtitle = selectedGame.title,
                        icon = Icons.Rounded.CollectionsBookmark
                    )
                )
                if (!state.settings.isDestructiveActionsLocked) {
                    add(
                        ConsoleOptionItem(
                            id = "hide_selected_game",
                            label = "Hide Game",
                            subtitle = "Hide ${selectedGame.title} (unhide anytime in Library Settings)",
                            icon = Icons.Rounded.VisibilityOff
                        )
                    )
                }
            }
            if (!onConsoleLevel1 && state.displayedGames.isNotEmpty()) {
                add(
                    ConsoleOptionItem(
                        id = "az_quick_jump",
                        label = "Jump A–Z",
                        subtitle = "Open alphabet quick-jump grid",
                        icon = Icons.Rounded.SortByAlpha,
                        assignedButtonGlyph = "R3"
                    )
                )
            }
            if (!state.settings.isChildModeActive) {
                add(
                    ConsoleOptionItem(
                        id = "scan_library",
                        label = if (state.scanProgress.isScanning) "Library Scan Running..." else "Scan Game Folders",
                        subtitle = "Check game folders for newly added ROMs",
                        icon = Icons.Rounded.FolderOpen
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
                        label = "Clear Active Filters",
                        subtitle = "Reset search, favorites, status, and region filters",
                        icon = Icons.Rounded.ClearAll
                    )
                )
            }
        }

        PageOptionsMenuKind.ANDROID_FOLDER -> listOf(
            ConsoleOptionItem(
                id = "toggle_tab",
                label = if (state.coordinator.androidAppTab == AndroidAppFilterTab.FAVORITES) {
                    "Show All Apps"
                } else {
                    "Show Favorites Only"
                },
                subtitle = "Switch folder tab",
                icon = Icons.Rounded.Favorite,
                assignedButtonGlyph = glyphs.bumpers
            ),
            ConsoleOptionItem(
                id = "refresh_apps",
                label = "Rescan Installed Apps",
                subtitle = "Refresh app list and icons from Android",
                icon = Icons.Rounded.Refresh
            )
        )

        PageOptionsMenuKind.ROMM -> buildList {
            val showRommList = state.rommState.openedPlatformId != null || state.rommState.searchQuery.isNotBlank()
            if (showRommList) {
                add(
                    ConsoleOptionItem(
                        id = "cycle_sort",
                        label = "Sort: ${state.coordinator.rommSortOrder.label}",
                        subtitle = "Cycle ROM list sort order",
                        icon = Icons.Rounded.SortByAlpha,
                        assignedButtonGlyph = "L3"
                    )
                )
                add(
                    ConsoleOptionItem(
                        id = "toggle_local",
                        label = if (state.coordinator.rommFilterOnlyLocal) "Show All Server ROMs" else "Filter: Installed On Device",
                        subtitle = "Toggle locally installed filter",
                        icon = Icons.Rounded.FilterList
                    )
                )
                if (state.availableRommRegions.isNotEmpty()) {
                    add(
                        ConsoleOptionItem(
                            id = "cycle_region",
                            label = "Region: ${state.coordinator.rommFilterRegion ?: "All"}",
                            subtitle = "Cycle region filter",
                            icon = Icons.Rounded.Language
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
                            label = "Clear Active Filters",
                            subtitle = "Reset search, on-device, and region filters",
                            icon = Icons.Rounded.ClearAll
                        )
                    )
                }
            }
            if (state.coordinator.selectedRommBatchIds.isNotEmpty()) {
                add(
                    ConsoleOptionItem(
                        id = "download_batch",
                        label = "Download Batch (${state.coordinator.selectedRommBatchIds.size} ROMs)",
                        subtitle = "Enqueue all selected RomM games",
                        icon = Icons.Rounded.CloudDownload
                    )
                )
                add(
                    ConsoleOptionItem(
                        id = "clear_batch",
                        label = "Clear Batch Selection",
                        subtitle = "Uncheck ${state.coordinator.selectedRommBatchIds.size} selected ROM(s)",
                        icon = Icons.Rounded.ClearAll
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
                        subtitle = selRom.name,
                        icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck
                    )
                )
            }
            if (showRommList && state.displayedRommRoms.isNotEmpty()) {
                add(
                    ConsoleOptionItem(
                        id = "az_quick_jump",
                        label = "Jump A–Z",
                        subtitle = "Open alphabet quick-jump grid",
                        icon = Icons.Rounded.SortByAlpha,
                        assignedButtonGlyph = "R3"
                    )
                )
            }
            if (state.rommState.isConnected && !state.settings.isDestructiveActionsLocked) {
                add(
                    ConsoleOptionItem(
                        id = "import_romm_favorites_collections",
                        label = "Sync RomM Favorites & Collections",
                        subtitle = "Import server favorites & collections onto local ROMs",
                        icon = Icons.Rounded.CloudSync
                    )
                )
            }
            if (state.rommState.isConnected) {
                add(
                    ConsoleOptionItem(
                        id = "refresh",
                        label = "Refresh Catalog",
                        subtitle = "Re-fetch server consoles and ROMs",
                        icon = Icons.Rounded.Refresh
                    )
                )
            }
            if (state.rommState.canLoadMore) {
                add(
                    ConsoleOptionItem(
                        id = "load_more",
                        label = "Load More ROMs",
                        subtitle = "Fetch the next page of server results",
                        icon = Icons.Rounded.CloudDownload
                    )
                )
            }
            if (state.rommState.isConnected && !state.settings.isDestructiveActionsLocked) {
                add(
                    ConsoleOptionItem(
                        id = "disconnect",
                        label = "Disconnect RomM Server",
                        subtitle = "Sign out of ${state.rommState.serverUrl}",
                        isDestructive = true,
                        icon = Icons.AutoMirrored.Rounded.Logout
                    )
                )
            }
        }

        PageOptionsMenuKind.RETRO_ACHIEVEMENTS -> buildList {
            if (state.raState.isLoggedIn) {
                if (state.raState.activeSubTab == RaSubTab.MY_GAMES && state.raState.selectedGameDetail == null) {
                    add(
                        ConsoleOptionItem(
                            id = "cycle_filter",
                            label = "Filter: ${state.raState.gameFilter.label}",
                            subtitle = "Cycle completion filter",
                            icon = Icons.Rounded.FilterList,
                            assignedButtonGlyph = glyphs.favorite
                        )
                    )
                }
                add(
                    ConsoleOptionItem(
                        id = "refresh",
                        label = "Refresh Profile & Trophy Progress",
                        subtitle = "Sync latest RetroAchievements unlocks",
                        icon = Icons.Rounded.Sync
                    )
                )
                add(
                    ConsoleOptionItem(
                        id = "logout",
                        label = "Sign Out",
                        subtitle = "Disconnect ${state.raState.username}",
                        isDestructive = true,
                        icon = Icons.AutoMirrored.Rounded.Logout
                    )
                )
            }
        }

        PageOptionsMenuKind.DOWNLOADS -> buildList {
            if (state.scrapeProgress.isScraping) {
                add(
                    ConsoleOptionItem(
                        id = "cancel_scrape",
                        label = "Stop Active Artwork Scrape",
                        subtitle = "Halt the running artwork scraper queue",
                        isDestructive = true,
                        icon = Icons.Rounded.Close
                    )
                )
            } else if (state.allGamesCount > 0) {
                add(
                    ConsoleOptionItem(
                        id = "scrape_missing",
                        label = "Find Missing Artwork",
                        subtitle = "Fetch box art & metadata for unscraped ROMs",
                        icon = Icons.Rounded.AutoAwesome
                    )
                )
                add(
                    ConsoleOptionItem(
                        id = "rescrape_all",
                        label = "Refresh All Artwork",
                        subtitle = "Re-fetch artwork for all ${state.allGamesCount} games",
                        icon = Icons.Rounded.Refresh
                    )
                )
            }
            add(
                ConsoleOptionItem(
                    id = "scan_library",
                    label = "Scan Game Folders",
                    subtitle = "Index newly downloaded or copied ROMs",
                    icon = Icons.Rounded.FolderOpen
                )
            )
            add(
                ConsoleOptionItem(
                    id = "clear_finished",
                    label = "Clear Finished & Scrape History",
                    subtitle = "Remove completed/failed rows and scrape logs",
                    icon = Icons.Rounded.DeleteSweep
                )
            )
        }

        PageOptionsMenuKind.SETTINGS -> buildList {
            add(
                ConsoleOptionItem(
                    id = "settings_search",
                    label = "Search All Settings",
                    subtitle = "Find any option across the 7 Settings tabs",
                    icon = Icons.Rounded.Search,
                    assignedButtonGlyph = glyphs.search
                )
            )
            add(
                ConsoleOptionItem(
                    id = "scan_library",
                    label = "Scan Game Folders",
                    subtitle = "Index newly added ROM files",
                    icon = Icons.Rounded.FolderOpen
                )
            )
            add(
                ConsoleOptionItem(
                    id = "open_all_apps",
                    label = "Open All Android Apps",
                    subtitle = "Browse installed Android apps & dock shortcuts",
                    icon = Icons.Rounded.Apps
                )
            )
        }
    }
}
