package com.infinityfe.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.display.AynThorDisplays
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.GameDetailDialog
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.screens.AndroidAppsScreen
import com.infinityfe.app.ui.screens.CompanionDetailsBottomScreen
import com.infinityfe.app.ui.screens.ControlDeckBottomScreen
import com.infinityfe.app.ui.screens.DownloadsNavigatorPane
import com.infinityfe.app.ui.screens.DownloadsTopShowcasePane
import com.infinityfe.app.ui.screens.LibraryTopScreen
import com.infinityfe.app.ui.screens.RaNavigatorPane
import com.infinityfe.app.ui.screens.RaTopDetailPane
import com.infinityfe.app.ui.screens.RommNavigatorPane
import com.infinityfe.app.ui.screens.RommTopShowcasePane
import com.infinityfe.app.ui.screens.SettingsActions
import com.infinityfe.app.ui.screens.SettingsCategoryNavigatorPane
import com.infinityfe.app.ui.screens.SettingsSubcategoryDetailPane
import com.infinityfe.app.ui.screens.ShowcaseTopScreen
import com.infinityfe.app.ui.screens.SingleScreenHomeScreen
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

data class ActivityCallbacks(
    val onPickRomRootTree: () -> Unit,
    val onPickMediaRootTree: () -> Unit,
    val onPickPlatformFolder: (String) -> Unit,
    val onPickCustomArtwork: (Long, String) -> Unit,
    val onRequestAllFilesAccess: () -> Unit,
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onExportDiagnosticsLog: () -> Unit
)

@Composable
fun TopRoleContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier
) {
    val selectedGame = uiState.selectedGame
    val selectedPlatform = uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
        ?: uiState.selectedPlatform
    val resolvedEmu: ResolvedEmulator? = if (selectedGame != null && selectedPlatform != null) {
        viewModel.resolveEmulator(selectedGame, selectedPlatform)
    } else null
    val settingsActions = rememberSettingsActions(viewModel, callbacks)

    when (uiState.settings.dualScreenPreset) {
        DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM -> {
            ShowcaseTopScreen(
                uiState = uiState,
                resolvedEmulator = resolvedEmu,
                onSelectSection = viewModel::selectSection,
                onHighlightConsole = viewModel::highlightConsole,
                onOpenConsole = viewModel::openConsole,
                onCloseOpenedConsole = viewModel::closeOpenedConsole,
                onLaunchGame = viewModel::launchGame,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenDetails = viewModel::openDetails,
                onSwapScreens = viewModel::toggleScreenSwap,
                onCyclePreset = viewModel::cycleDualScreenPreset,
                onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
                onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
                onDismissStatus = viewModel::dismissStatus,
                rommTopContent = { SharedRommTopContent(uiState, viewModel) },
                raTopContent = { SharedRaTopContent(uiState, viewModel) },
                downloadsTopContent = { SharedDownloadsTopContent(uiState, viewModel) },
                settingsTopContent = { SharedSettingsTopContent(uiState, settingsActions) },
                modifier = modifier
            )
        }
        DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM -> {
            LibraryTopScreen(
                uiState = uiState,
                onSelectSection = viewModel::selectSection,
                onSelectLocalViewMode = viewModel::setLocalLibraryViewMode,
                onHighlightConsole = viewModel::highlightConsole,
                onOpenConsole = viewModel::openConsole,
                onCloseOpenedConsole = viewModel::closeOpenedConsole,
                onSelectGame = viewModel::selectGame,
                onLaunchGame = viewModel::launchGame,
                onOpenDetails = viewModel::openDetails,
                onSelectCollection = viewModel::selectCollection,
                onCreateCollection = viewModel::createCollection,
                onRenameCollection = viewModel::renameCollection,
                onDeleteCollection = viewModel::deleteCollection,
                onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
                onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
                onDismissStatus = viewModel::dismissStatus,
                androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
                rommTopContent = { SharedRommTopContent(uiState, viewModel) },
                raTopContent = { SharedRaTopContent(uiState, viewModel) },
                downloadsTopContent = { SharedDownloadsTopContent(uiState, viewModel) },
                settingsTopContent = { SharedSettingsTopContent(uiState, settingsActions) },
                modifier = modifier
            )
        }
    }
}

@Composable
fun BottomRoleContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier
) {
    val selectedGame = uiState.selectedGame
    val selectedPlatform = uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
        ?: uiState.selectedPlatform
    val resolvedEmu: ResolvedEmulator? = if (selectedGame != null && selectedPlatform != null) {
        viewModel.resolveEmulator(selectedGame, selectedPlatform)
    } else null
    val settingsActions = rememberSettingsActions(viewModel, callbacks)

    when (uiState.settings.dualScreenPreset) {
        DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM -> {
            ControlDeckBottomScreen(
                uiState = uiState,
                onSelectSection = viewModel::selectSection,
                onSelectLocalViewMode = viewModel::setLocalLibraryViewMode,
                onHighlightConsole = viewModel::highlightConsole,
                onOpenConsole = viewModel::openConsole,
                onCloseOpenedConsole = viewModel::closeOpenedConsole,
                onSelectGame = viewModel::selectGame,
                onLaunchGame = viewModel::launchGame,
                onOpenDetails = viewModel::openDetails,
                onSearchQueryChange = viewModel::setSearchQuery,
                onCycleSortOrder = viewModel::cycleSortOrder,
                onToggleFilterFavorites = viewModel::toggleFilterFavorites,
                onSelectRegionFilter = viewModel::setFilterRegion,
                onToggleCompactList = {
                    viewModel.setDeckCompactListMode(!uiState.settings.deckCompactListMode)
                },
                onSelectCollection = viewModel::selectCollection,
                onCreateCollection = viewModel::createCollection,
                onRenameCollection = viewModel::renameCollection,
                onDeleteCollection = viewModel::deleteCollection,
                onSwapScreens = viewModel::toggleScreenSwap,
                onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
                onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
                onDismissStatus = viewModel::dismissStatus,
                androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
                rommBottomContent = {
                    SharedRommNavigatorContent(uiState, viewModel, singleClickOpensPlatform = false)
                },
                raBottomContent = {
                    SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = false)
                },
                downloadsBottomContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
                settingsBottomContent = {
                    SharedSettingsNavigatorContent(uiState, settingsActions, inlineDetail = false)
                },
                modifier = modifier
            )
        }
        DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM -> {
            CompanionDetailsBottomScreen(
                uiState = uiState,
                resolvedEmulator = resolvedEmu,
                onSearchQueryChange = viewModel::setSearchQuery,
                onCycleSortOrder = viewModel::cycleSortOrder,
                onSwapScreens = viewModel::toggleScreenSwap,
                onCyclePreset = viewModel::cycleDualScreenPreset,
                onOpenConsole = viewModel::openConsole,
                onLaunchGame = viewModel::launchGame,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenDetails = viewModel::openDetails,
                onUpdateNotes = viewModel::updateNotes,
                onSelectEmulatorOverride = viewModel::setGameEmulatorOverride,
                onScrapeGame = { gameId -> viewModel.scrapeSingleGame(gameId, null) },
                rommBottomContent = {
                    SharedRommNavigatorContent(uiState, viewModel, singleClickOpensPlatform = false)
                },
                raBottomContent = {
                    SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = false)
                },
                downloadsBottomContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
                settingsBottomContent = {
                    SharedSettingsNavigatorContent(uiState, settingsActions, inlineDetail = false)
                },
                modifier = modifier
            )
        }
    }
}

@Composable
fun SingleScreenRootHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier
) {
    val selectedGame = uiState.selectedGame
    val selectedPlatform = uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
        ?: uiState.selectedPlatform
    val resolvedEmu: ResolvedEmulator? = if (selectedGame != null && selectedPlatform != null) {
        viewModel.resolveEmulator(selectedGame, selectedPlatform)
    } else null
    val settingsActions = rememberSettingsActions(viewModel, callbacks)
    val metrics = LocalThorDisplayMetrics.current

    SingleScreenHomeScreen(
        uiState = uiState,
        resolvedEmulator = resolvedEmu,
        onSelectSection = viewModel::selectSection,
        onSelectLocalViewMode = viewModel::setLocalLibraryViewMode,
        onHighlightConsole = viewModel::highlightConsole,
        onOpenConsole = viewModel::openConsole,
        onCloseOpenedConsole = viewModel::closeOpenedConsole,
        onSelectGame = viewModel::selectGame,
        onLaunchGame = viewModel::launchGame,
        onToggleFavorite = viewModel::toggleFavorite,
        onOpenDetails = viewModel::openDetails,
        onSearchQueryChange = viewModel::setSearchQuery,
        onCycleSortOrder = viewModel::cycleSortOrder,
        onToggleFilterFavorites = viewModel::toggleFilterFavorites,
        onSelectRegionFilter = viewModel::setFilterRegion,
        onSelectCollection = viewModel::selectCollection,
        onCreateCollection = viewModel::createCollection,
        onRenameCollection = viewModel::renameCollection,
        onDeleteCollection = viewModel::deleteCollection,
        onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
        onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
        onDismissStatus = viewModel::dismissStatus,
        androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
        rommContent = {
            SharedRommNavigatorContent(uiState, viewModel, singleClickOpensPlatform = !metrics.useTwoPaneLandscape)
        },
        raContent = {
            SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = !metrics.useTwoPaneLandscape)
        },
        downloadsContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
        settingsContent = {
            SharedSettingsNavigatorContent(uiState, settingsActions, inlineDetail = !metrics.useTwoPaneLandscape)
        },
        rommDetailContent = { SharedRommTopContent(uiState, viewModel) },
        raDetailContent = { SharedRaTopContent(uiState, viewModel) },
        downloadsDetailContent = { SharedDownloadsTopContent(uiState, viewModel) },
        settingsDetailContent = { SharedSettingsTopContent(uiState, settingsActions) },
        modifier = modifier
    )
}

@Composable
fun SplitPreviewHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        val isLandscape = maxWidth >= maxHeight
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                val leftLabel = if (uiState.settings.isScreenSwapped) {
                    "BOTTOM ROLE • 1920×1080 (16:9)"
                } else {
                    "TOP • 1920×1080 (16:9)"
                }
                val rightLabel = if (uiState.settings.isScreenSwapped) {
                    "TOP ROLE • 1240×1080 (31:27)"
                } else {
                    "BOTTOM • 1240×1080 (31:27)"
                }

                Column(
                    modifier = Modifier
                        .weight(AynThorDisplays.SPLIT_PREVIEW_TOP_WEIGHT)
                        .fillMaxHeight()
                ) {
                    SplitPreviewPaneHeader(label = leftLabel)
                    ProvideThorDisplayMetrics(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.settings.isScreenSwapped) {
                            BottomRoleContent(uiState, viewModel, callbacks)
                        } else {
                            TopRoleContent(uiState, viewModel, callbacks)
                        }
                    }
                }

                VerticalDivider(
                    thickness = 2.dp,
                    color = InfinityColors.BorderSubtle,
                    modifier = Modifier.fillMaxHeight().width(2.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(AynThorDisplays.SPLIT_PREVIEW_BOTTOM_WEIGHT)
                        .fillMaxHeight()
                ) {
                    SplitPreviewPaneHeader(label = rightLabel)
                    ProvideThorDisplayMetrics(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.settings.isScreenSwapped) {
                            TopRoleContent(uiState, viewModel, callbacks)
                        } else {
                            BottomRoleContent(uiState, viewModel, callbacks)
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                ProvideThorDisplayMetrics(modifier = Modifier.weight(0.52f).fillMaxWidth()) {
                    if (uiState.settings.isScreenSwapped) {
                        BottomRoleContent(uiState, viewModel, callbacks)
                    } else {
                        TopRoleContent(uiState, viewModel, callbacks)
                    }
                }
                HorizontalDivider(
                    thickness = 2.dp,
                    color = InfinityColors.BorderSubtle,
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
                ProvideThorDisplayMetrics(modifier = Modifier.weight(0.48f).fillMaxWidth()) {
                    if (uiState.settings.isScreenSwapped) {
                        TopRoleContent(uiState, viewModel, callbacks)
                    } else {
                        BottomRoleContent(uiState, viewModel, callbacks)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPreviewPaneHeader(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = InfinityColors.SurfaceObsidian,
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextMuted
            )
        }
    }
}

@Composable
fun SharedAndroidAppsContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val coord = uiState.coordinator
    val isCustomFolder = parseCustomFolderId(coord.openedConsoleId) != null
    val folderName = uiState.openedFolderTile?.displayName ?: "Android Games"
    AndroidAppsScreen(
        apps = uiState.currentAndroidFolderApps,
        folderName = folderName,
        isCustomFolder = isCustomFolder,
        selectedTab = coord.androidAppTab,
        searchQuery = coord.androidAppSearchQuery,
        selectedPackageName = coord.selectedAndroidAppPackage,
        isControllerMode = coord.inputMode == InputMode.CONTROLLER,
        isDualScreenActive = uiState.isDualScreenActive,
        onSelectTab = viewModel::setAndroidAppTab,
        onSearchQueryChange = viewModel::setAndroidAppSearchQuery,
        onSelectApp = viewModel::selectAndroidApp,
        onRefresh = viewModel::refreshAndroidApps,
        onLaunchApp = viewModel::launchAndroidApp,
        onToggleFavorite = viewModel::toggleAppFavorite
    )
}

@Composable
fun SharedRommNavigatorContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    singleClickOpensPlatform: Boolean
) {
    RommNavigatorPane(
        uiState = uiState,
        singleClickOpensPlatform = singleClickOpensPlatform,
        onConnect = viewModel::connectRomm,
        onDisconnect = viewModel::disconnectRomm,
        onRefreshPlatforms = viewModel::refreshRommPlatforms,
        onHighlightPlatform = viewModel::highlightRommPlatform,
        onOpenPlatform = viewModel::openRommPlatform,
        onClosePlatform = viewModel::closeOpenedRommPlatform,
        onSearchRoms = viewModel::searchRommRoms,
        onLoadMoreRoms = viewModel::loadMoreRommRoms,
        onSelectRom = viewModel::selectRommRom,
        onDownloadRom = viewModel::downloadRommRom,
        onLaunchLocalGame = viewModel::launchLocalGameById
    )
}

@Composable
fun SharedRommTopContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    RommTopShowcasePane(
        uiState = uiState,
        onOpenPlatform = viewModel::openRommPlatform,
        onDownloadRom = viewModel::downloadRommRom,
        onLaunchLocalGame = viewModel::launchLocalGameById
    )
}

@Composable
fun SharedRaNavigatorContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    showInlineDetail: Boolean
) {
    RaNavigatorPane(
        uiState = uiState,
        showInlineDetail = showInlineDetail,
        onLogin = viewModel::loginRetroAchievements,
        onLogout = viewModel::logoutRetroAchievements,
        onRefresh = viewModel::refreshRetroAchievements,
        onSelectSubTab = viewModel::selectRaSubTab,
        onSetGameFilter = viewModel::setRaGameFilter,
        onSetSearchQuery = viewModel::setRaSearchQuery,
        onSelectGame = viewModel::selectRaGame,
        onCloseGame = viewModel::closeSelectedRaGame,
        onSetAchievementFilter = viewModel::setRaAchievementFilter,
        onSetAchievementSort = viewModel::setRaAchievementSort,
        onTogglePlan = viewModel::togglePlanAchievement,
        onUpdatePlanPriority = viewModel::updatePlannedPriority,
        onUpdatePlanNote = viewModel::updatePlannedNote,
        onRemovePlan = viewModel::removePlannedAchievement
    )
}

@Composable
fun SharedRaTopContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    RaTopDetailPane(
        uiState = uiState,
        onSelectGame = viewModel::selectRaGame,
        onSetAchievementFilter = viewModel::setRaAchievementFilter,
        onSetAchievementSort = viewModel::setRaAchievementSort,
        onTogglePlan = viewModel::togglePlanAchievement
    )
}

@Composable
fun SharedDownloadsNavigatorContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    DownloadsNavigatorPane(
        uiState = uiState,
        onSelectTab = viewModel::setDownloadTab,
        onSelectDownload = viewModel::selectDownloadItem,
        onCancelDownload = viewModel::cancelDownload,
        onRetryDownload = viewModel::retryDownload,
        onDeleteDownload = viewModel::deleteDownloadRecord,
        onClearFinishedDownloads = viewModel::clearFinishedDownloads,
        onLaunchLocalGame = viewModel::launchLocalGameById,
        onTriggerBatchScrape = viewModel::triggerBatchScrape,
        onCancelBatchScrape = viewModel::cancelBatchScrape,
        onClearScrapeHistory = viewModel::clearScrapeHistory
    )
}

@Composable
fun SharedDownloadsTopContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    DownloadsTopShowcasePane(
        uiState = uiState,
        onCancelDownload = viewModel::cancelDownload,
        onRetryDownload = viewModel::retryDownload,
        onLaunchLocalGame = viewModel::launchLocalGameById
    )
}

@Composable
fun rememberSettingsActions(
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks
): SettingsActions {
    return remember(viewModel, callbacks) {
        SettingsActions(
            onSelectCategory = viewModel::selectSettingsCategory,
            onSelectSubcategory = viewModel::selectSettingsSubcategory,
            onNavigateBack = { viewModel.navigateSettingsBack() },
            onSetSettingsDetailItemCount = viewModel::setSettingsDetailItemCount,
            onPickRomRootTree = callbacks.onPickRomRootTree,
            onSetManualRomRootPath = { path -> viewModel.setRomRootAndScan(path, null) },
            onPickMediaRootTree = callbacks.onPickMediaRootTree,
            onSetManualMediaRootPath = { path -> viewModel.setMediaRoot(path, null) },
            onClearMediaRoot = viewModel::clearMediaRoot,
            onPickPlatformFolder = callbacks.onPickPlatformFolder,
            onRequestAllFilesAccess = callbacks.onRequestAllFilesAccess,
            onTriggerScan = { viewModel.triggerLibraryScan() },
            onTriggerFullRescan = viewModel::triggerFullLibraryRescan,
            onCancelScan = viewModel::cancelLibraryScan,
            onSetUseSortedConsolesFolder = viewModel::setUseSortedConsolesFolder,
            onSetScreenMode = viewModel::setScreenMode,
            onSetDualScreenPreset = viewModel::setDualScreenPreset,
            onToggleScreenSwap = viewModel::toggleScreenSwap,
            onSetPreferredSecondaryDisplayId = viewModel::setPreferredSecondaryDisplayId,
            onReopenSecondaryScreen = viewModel::requestReopenSecondaryScreen,
            onSetCompanionEnabled = viewModel::setCompanionEnabled,
            onSetAutoYieldDualScreenEmulators = viewModel::setAutoYieldDualScreenEmulators,
            onSetCompanionDimOled = viewModel::setCompanionDimOled,
            onSetAutoImportLocalMedia = viewModel::setAutoImportLocalMedia,
            onSaveScraperCredentials = viewModel::saveScraperCredentials,
            onTriggerBatchScrape = viewModel::triggerBatchScrape,
            onCancelBatchScrape = viewModel::cancelBatchScrape,
            onSetPlatformDefaultEmulator = viewModel::setPlatformDefaultEmulator,
            onSaveCustomEmulator = viewModel::saveCustomEmulator,
            onDeleteCustomEmulator = viewModel::deleteCustomEmulator,
            onRefreshInstalledApps = viewModel::refreshAndroidApps,
            onSetAppPinnedGame = viewModel::setAppPinnedGame,
            onToggleAppHidden = viewModel::toggleAppHidden,
            onCreateAppFolder = viewModel::createAppFolder,
            onRenameAppFolder = viewModel::renameAppFolder,
            onDeleteAppFolder = viewModel::deleteAppFolder,
            onSetAppInFolder = viewModel::setAppInFolder,
            onSetButtonGlyphStyle = viewModel::setButtonGlyphStyle,
            onSetSwapConfirmBackButtons = viewModel::setSwapConfirmBackButtons,
            onSetHapticFeedbackEnabled = viewModel::setHapticFeedbackEnabled,
            onSetAnalogDeadzone = viewModel::setAnalogDeadzone,
            onSetDynamicAccentEnabled = viewModel::setDynamicAccentEnabled,
            onSetFixedAccentHex = viewModel::setFixedAccentHex,
            onSetShowHiddenGames = viewModel::setShowHiddenGames,
            onSetDeckCompactListMode = viewModel::setDeckCompactListMode,
            onSetHomeLauncherEnabled = viewModel::setHomeLauncherEnabled,
            onOpenSystemHomeSettings = viewModel::openSystemHomeSettings,
            onConnectRomm = viewModel::connectRomm,
            onDisconnectRomm = viewModel::disconnectRomm,
            onSetRommAutoScrapeAfterDownload = viewModel::setRommAutoScrapeAfterDownload,
            onLoginRa = viewModel::loginRetroAchievements,
            onLogoutRa = viewModel::logoutRetroAchievements,
            onExportBackup = callbacks.onExportBackup,
            onImportBackup = callbacks.onImportBackup,
            onExportDiagnosticsLog = callbacks.onExportDiagnosticsLog,
            onClearDiagnosticLogs = viewModel::clearDiagnosticLogs,
            onTouchInput = viewModel::onTouchInput
        )
    }
}

@Composable
fun SharedSettingsNavigatorContent(
    uiState: InfinityUiState,
    settingsActions: SettingsActions,
    inlineDetail: Boolean
) {
    SettingsCategoryNavigatorPane(
        uiState = uiState,
        actions = settingsActions,
        inlineDetail = inlineDetail
    )
}

@Composable
fun SharedSettingsTopContent(
    uiState: InfinityUiState,
    settingsActions: SettingsActions
) {
    SettingsSubcategoryDetailPane(
        uiState = uiState,
        actions = settingsActions
    )
}

@Composable
fun GameDetailHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks
) {
    val detailGame = uiState.detailGame ?: return
    val platform = uiState.platforms.firstOrNull { it.platform.id == detailGame.platformId }?.platform
    GameDetailDialog(
        game = detailGame,
        platform = platform,
        collections = uiState.collections,
        gameCollectionIds = uiState.detailGameCollectionIds,
        customEmulators = uiState.customEmulators,
        installedPackages = uiState.installedPackages,
        inputMode = uiState.coordinator.inputMode,
        focusIndex = uiState.coordinator.detailModalFocusIndex,
        prompts = contextButtonPromptsFor(uiState, inDetailModal = true),
        onTouchInput = viewModel::onTouchInput,
        onDismiss = viewModel::closeDetails,
        onLaunch = { viewModel.launchGame(detailGame) },
        onToggleFavorite = { viewModel.toggleFavorite(detailGame.id) },
        onToggleHidden = { viewModel.toggleHidden(detailGame.id) },
        onUpdateNotes = { notes -> viewModel.updateNotes(detailGame.id, notes) },
        onSelectEmulatorOverride = { emuId -> viewModel.setGameEmulatorOverride(detailGame.id, emuId) },
        onToggleCollection = { colId, member -> viewModel.toggleGameInCollection(colId, detailGame.id, member) },
        onCreateCollection = { name -> viewModel.createCollection(name) },
        onScrapeGame = { query -> viewModel.scrapeSingleGame(detailGame.id, query) },
        onPickCustomArtwork = { kind -> callbacks.onPickCustomArtwork(detailGame.id, kind) },
        romVerification = uiState.detailRomVerification,
        isVerifyingRom = uiState.isVerifyingDetailRom,
        onVerifyRom = viewModel::verifyDetailGameRom
    )
}

@Composable
fun LaunchFallbackHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val fallback = uiState.coordinator.launchFallback ?: return
    com.infinityfe.app.ui.components.LaunchFallbackDialog(
        fallback = fallback,
        focusIndex = uiState.coordinator.launchFallbackFocusIndex,
        isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER,
        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
        onExecuteAction = viewModel::executeLaunchFallbackAction,
        onDismiss = viewModel::dismissLaunchFallback
    )
}
