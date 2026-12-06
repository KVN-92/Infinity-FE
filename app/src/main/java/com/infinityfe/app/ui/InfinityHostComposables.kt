package com.infinityfe.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.GameDetailDialog
import com.infinityfe.app.ui.screens.AndroidAppsScreen
import com.infinityfe.app.ui.screens.CompanionDetailsBottomScreen
import com.infinityfe.app.ui.screens.ControlDeckBottomScreen
import com.infinityfe.app.ui.screens.LibraryTopScreen
import com.infinityfe.app.ui.screens.SettingsScreen
import com.infinityfe.app.ui.screens.ShowcaseTopScreen
import com.infinityfe.app.ui.screens.SingleScreenHomeScreen
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

data class ActivityCallbacks(
    val onPickRomRootTree: () -> Unit,
    val onPickPlatformFolder: (String) -> Unit,
    val onPickCustomArtwork: (Long, String) -> Unit,
    val onRequestAllFilesAccess: () -> Unit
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

    when (uiState.settings.dualScreenPreset) {
        DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM -> {
            ShowcaseTopScreen(
                uiState = uiState,
                resolvedEmulator = resolvedEmu,
                onSelectSection = viewModel::selectSection,
                onLaunchGame = viewModel::launchGame,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenDetails = viewModel::openDetails,
                onSwapScreens = viewModel::toggleScreenSwap,
                onCyclePreset = viewModel::cycleDualScreenPreset,
                onLoadDemoLibrary = viewModel::loadDemoLibrary,
                onOpenSettings = { viewModel.selectSection(com.infinityfe.app.display.FrontendSection.SETTINGS) },
                onDismissStatus = viewModel::dismissStatus,
                modifier = modifier
            )
        }
        DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM -> {
            LibraryTopScreen(
                uiState = uiState,
                onSelectSection = viewModel::selectSection,
                onSelectPlatform = viewModel::selectPlatform,
                onSelectGame = viewModel::selectGame,
                onLaunchGame = viewModel::launchGame,
                onOpenDetails = viewModel::openDetails,
                onSelectCollection = viewModel::selectCollection,
                onCreateCollection = viewModel::createCollection,
                onRenameCollection = viewModel::renameCollection,
                onDeleteCollection = viewModel::deleteCollection,
                onLoadDemoLibrary = viewModel::loadDemoLibrary,
                onDismissStatus = viewModel::dismissStatus,
                androidAppsContent = {
                    SharedAndroidAppsContent(uiState, viewModel)
                },
                settingsContent = {
                    SharedSettingsContent(uiState, viewModel, callbacks)
                },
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

    when (uiState.settings.dualScreenPreset) {
        DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM -> {
            ControlDeckBottomScreen(
                uiState = uiState,
                onSelectSection = viewModel::selectSection,
                onSelectPlatform = viewModel::selectPlatform,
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
                onCyclePreset = viewModel::cycleDualScreenPreset,
                onDismissStatus = viewModel::dismissStatus,
                androidAppsContent = {
                    SharedAndroidAppsContent(uiState, viewModel)
                },
                settingsContent = {
                    SharedSettingsContent(uiState, viewModel, callbacks)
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
                onToggleFilterFavorites = viewModel::toggleFilterFavorites,
                onSwapScreens = viewModel::toggleScreenSwap,
                onCyclePreset = viewModel::cycleDualScreenPreset,
                onLaunchGame = viewModel::launchGame,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenDetails = viewModel::openDetails,
                onUpdateNotes = viewModel::updateNotes,
                onSelectEmulatorOverride = viewModel::setGameEmulatorOverride,
                onScrapeGame = { gameId -> viewModel.scrapeSingleGame(gameId, null) },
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

    SingleScreenHomeScreen(
        uiState = uiState,
        resolvedEmulator = resolvedEmu,
        onSelectSection = viewModel::selectSection,
        onSelectPlatform = viewModel::selectPlatform,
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
        onLoadDemoLibrary = viewModel::loadDemoLibrary,
        onOpenSettings = { viewModel.selectSection(com.infinityfe.app.display.FrontendSection.SETTINGS) },
        onDismissStatus = viewModel::dismissStatus,
        androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
        settingsContent = { SharedSettingsContent(uiState, viewModel, callbacks) },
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        Box(modifier = Modifier.weight(0.52f).fillMaxWidth()) {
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
        Box(modifier = Modifier.weight(0.48f).fillMaxWidth()) {
            if (uiState.settings.isScreenSwapped) {
                TopRoleContent(uiState, viewModel, callbacks)
            } else {
                BottomRoleContent(uiState, viewModel, callbacks)
            }
        }
    }
}

@Composable
fun SharedAndroidAppsContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    AndroidAppsScreen(
        apps = uiState.androidApps,
        isDualScreenActive = uiState.isDualScreenActive,
        onRefresh = viewModel::refreshAndroidApps,
        onLaunchApp = viewModel::launchAndroidApp,
        onToggleFavorite = viewModel::toggleAppFavorite,
        onToggleHidden = viewModel::toggleAppHidden,
        onTogglePinnedGame = viewModel::toggleAppPinnedGame
    )
}

@Composable
fun SharedSettingsContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks
) {
    SettingsScreen(
        uiState = uiState,
        onPickRomRootTree = callbacks.onPickRomRootTree,
        onSetManualRomRootPath = { path -> viewModel.setRomRootAndScan(path, null) },
        onPickPlatformFolder = callbacks.onPickPlatformFolder,
        onRequestAllFilesAccess = callbacks.onRequestAllFilesAccess,
        onTriggerScan = viewModel::triggerLibraryScan,
        onLoadDemoLibrary = viewModel::loadDemoLibrary,
        onClearDemoLibrary = viewModel::clearDemoLibrary,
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
        onSetButtonGlyphStyle = viewModel::setButtonGlyphStyle,
        onSetDynamicAccentEnabled = viewModel::setDynamicAccentEnabled,
        onSetFixedAccentHex = viewModel::setFixedAccentHex,
        onSetShowHiddenGames = viewModel::setShowHiddenGames,
        onSetHomeLauncherEnabled = viewModel::setHomeLauncherEnabled,
        onOpenSystemHomeSettings = viewModel::openSystemHomeSettings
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
        onDismiss = viewModel::closeDetails,
        onLaunch = { viewModel.launchGame(detailGame) },
        onToggleFavorite = { viewModel.toggleFavorite(detailGame.id) },
        onToggleHidden = { viewModel.toggleHidden(detailGame.id) },
        onUpdateNotes = { notes -> viewModel.updateNotes(detailGame.id, notes) },
        onSelectEmulatorOverride = { emuId -> viewModel.setGameEmulatorOverride(detailGame.id, emuId) },
        onToggleCollection = { colId, member -> viewModel.toggleGameInCollection(colId, detailGame.id, member) },
        onCreateCollection = { name -> viewModel.createCollection(name) },
        onScrapeGame = { query -> viewModel.scrapeSingleGame(detailGame.id, query) },
        onPickCustomArtwork = { kind -> callbacks.onPickCustomArtwork(detailGame.id, kind) }
    )
}
