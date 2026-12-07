package com.infinityfe.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.AynThorDisplays
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.computeVerticalTestViewports
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.GameDetailDialog
import com.infinityfe.app.ui.components.VirtualThorControllerDeck
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.screens.AndroidAppsScreen
import com.infinityfe.app.ui.screens.AppDrawerSheetContent
import com.infinityfe.app.ui.screens.AppQuickActionOverlay
import com.infinityfe.app.ui.screens.DownloadsNavigatorPane
import com.infinityfe.app.ui.screens.DownloadsTopShowcasePane
import com.infinityfe.app.ui.screens.RaNavigatorPane
import com.infinityfe.app.ui.screens.RaTopDetailPane
import com.infinityfe.app.ui.screens.RommNavigatorPane
import com.infinityfe.app.ui.screens.RommTopShowcasePane
import com.infinityfe.app.ui.screens.SecondaryCompanionHost
import com.infinityfe.app.ui.screens.SettingsActions
import com.infinityfe.app.ui.screens.SettingsCategoryNavigatorPane
import com.infinityfe.app.ui.screens.SettingsSubcategoryDetailPane
import com.infinityfe.app.ui.screens.SettingsTopShowcasePane
import com.infinityfe.app.ui.screens.SingleScreenHomeScreen
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.buildPageOptions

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
            SharedRommNavigatorContent(uiState, viewModel, singleClickOpensPlatform = true)
        },
        raContent = {
            SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = true)
        },
        downloadsContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
        settingsContent = {
            SharedSettingsNavigatorContent(uiState, settingsActions, inlineDetail = !metrics.useTwoPaneLandscape)
        },
        rommDetailContent = { SharedRommTopContent(uiState, viewModel) },
        raDetailContent = { SharedRaTopContent(uiState, viewModel) },
        downloadsDetailContent = { SharedDownloadsTopContent(uiState, viewModel) },
        settingsDetailContent = { SettingsTopShowcasePane(uiState) },
        isDualScreenPrimary = true,
        onOpenAppDrawer = { viewModel.openAppDrawer(controllerFocused = false) },
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
        onTouchInput = viewModel::onTouchInput,
        modifier = modifier
    )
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
    val metrics = LocalThorDisplayMetrics.current

    SecondaryCompanionHost(
        uiState = uiState,
        resolvedEmulator = resolvedEmu,
        onToggleBlackout = viewModel::toggleCompanionBlackout,
        onSaveNotes = viewModel::updateNotes,
        onEndSession = viewModel::endActiveSession,
        onTogglePause = viewModel::toggleActiveSessionPaused,
        onHeartbeat = viewModel::recordActiveSessionHeartbeat,
        onOpenAppDrawer = { controllerFocused, slot ->
            viewModel.openAppDrawer(controllerFocused = controllerFocused, assignDockSlot = slot)
        },
        onCloseAppDrawer = viewModel::closeAppDrawer,
        onAppDrawerSearchChange = viewModel::setAppDrawerSearchQuery,
        onSelectAppDrawerPackage = viewModel::selectAppDrawerPackage,
        onLaunchAppSmart = { pkg -> viewModel.launchAndroidAppSmart(pkg) },
        onSetBottomDockSlot = viewModel::setBottomDockSlot,
        onOpenAppActionMenu = viewModel::openAppDrawerActionMenu,
        onCloseAppActionMenu = viewModel::closeAppDrawerActionMenu,
        onExecuteAppQuickAction = viewModel::executeAppQuickAction,
        onSelectSection = viewModel::selectSection,
        onOpenConsole = viewModel::openConsole,
        onLaunchGame = viewModel::launchGame,
        onToggleFavorite = viewModel::toggleFavorite,
        onOpenDetails = viewModel::openDetails,
        onLaunchAndroidApp = { app -> viewModel.launchAndroidAppSmart(app.packageName) },
        onDismissStatus = viewModel::dismissStatus,
        rommNavigatorContent = {
            SharedRommNavigatorContent(uiState, viewModel, singleClickOpensPlatform = true)
        },
        raNavigatorContent = {
            SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = false)
        },
        downloadsNavigatorContent = {
            SharedDownloadsNavigatorContent(uiState, viewModel)
        },
        settingsNavigatorContent = {
            SharedSettingsNavigatorContent(
                uiState = uiState,
                settingsActions = settingsActions,
                inlineDetail = !metrics.useTwoPaneLandscape
            )
        },
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onTouchInput = viewModel::onTouchInput,
        modifier = modifier
    )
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
    val coord = uiState.coordinator

    Box(modifier = modifier.fillMaxSize()) {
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
            isDualScreenPrimary = false,
            onOpenAppDrawer = { viewModel.openAppDrawer(controllerFocused = false) },
            onBeginTextEdit = viewModel::beginTextEdit,
            onEndTextEdit = viewModel::endTextEdit,
            onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
            onTouchInput = viewModel::onTouchInput,
            modifier = Modifier.fillMaxSize()
        )

        AnimatedVisibility(
            visible = coord.isAppDrawerOpen,
            enter = ConsoleMotion.backdropEnterTransition(),
            exit = ConsoleMotion.backdropExitTransition()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(enabled = coord.isAppDrawerOpen) { viewModel.closeAppDrawer() }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .animateEnterExit(
                            enter = ConsoleMotion.sheetSlideEnterTransition(),
                            exit = ConsoleMotion.sheetSlideExitTransition()
                        )
                        .clickable(enabled = false) {}
                ) {
                    AppDrawerSheetContent(
                        uiState = uiState,
                        gridColumns = 5,
                        onSearchQueryChange = viewModel::setAppDrawerSearchQuery,
                        onSelectPackage = viewModel::selectAppDrawerPackage,
                        onLaunchAppSmart = { pkg -> viewModel.launchAndroidAppSmart(pkg) },
                        onAssignDockSlot = viewModel::setBottomDockSlot,
                        onOpenAppActionMenu = viewModel::openAppDrawerActionMenu,
                        onCloseDrawer = viewModel::closeAppDrawer,
                        onBeginTextEdit = viewModel::beginTextEdit,
                        onEndTextEdit = viewModel::endTextEdit,
                        onTouchInput = viewModel::onTouchInput,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        val actionMenuPkg = coord.appDrawerActionMenuPackage
        val currentActionApp = actionMenuPkg?.let { pkg ->
            uiState.androidApps.firstOrNull { it.packageName == pkg }
        }
        var lastActionApp by remember { mutableStateOf<AndroidAppInfo?>(null) }
        if (currentActionApp != null) {
            lastActionApp = currentActionApp
        }
        AnimatedVisibility(
            visible = currentActionApp != null,
            enter = ConsoleMotion.backdropEnterTransition(),
            exit = ConsoleMotion.backdropExitTransition()
        ) {
            val app = lastActionApp
            if (app != null) {
                AppQuickActionOverlay(
                    app = app,
                    dockSlots = uiState.settings.bottomDockPackages,
                    isDualScreenActive = uiState.isDualScreenActive,
                    isControllerFocused = coord.isAppDrawerOpen && coord.appDrawerControllerFocused,
                    focusedIndex = coord.appDrawerActionMenuFocusIndex,
                    contextSlotIndex = coord.appDrawerActionMenuSlotIndex,
                    onExecuteAction = viewModel::executeAppQuickAction,
                    onSetDockSlot = viewModel::setBottomDockSlot,
                    onDismiss = viewModel::closeAppDrawerActionMenu
                )
            }
        }
    }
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
            .background(InfinityColors.ObsidianBase)
    ) {
        val isLandscape = maxWidth >= maxHeight
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                val leftLabel = if (uiState.settings.isScreenSwapped) {
                    "COMPANION ROLE • 1920×1080 (16:9)"
                } else {
                    "PRIMARY • 1920×1080 (16:9)"
                }
                val rightLabel = if (uiState.settings.isScreenSwapped) {
                    "PRIMARY ROLE • 1240×1080 (31:27)"
                } else {
                    "COMPANION • 1240×1080 (31:27)"
                }

                Column(
                    modifier = Modifier
                        .weight(AynThorDisplays.SPLIT_PREVIEW_TOP_WEIGHT)
                        .fillMaxHeight()
                ) {
                    SplitPreviewPaneHeader(label = leftLabel)
                    ProvideThorDisplayMetrics(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = uiState.settings.isScreenSwapped,
                            transitionSpec = { ConsoleMotion.crossfadeTransition() },
                            label = "splitPreviewLeftRole"
                        ) { swapped ->
                            if (swapped) {
                                BottomRoleContent(uiState, viewModel, callbacks)
                            } else {
                                TopRoleContent(uiState, viewModel, callbacks)
                            }
                        }
                    }
                }

                VerticalDivider(
                    thickness = 1.dp,
                    color = InfinityColors.HairlineBorder,
                    modifier = Modifier.fillMaxHeight().width(1.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(AynThorDisplays.SPLIT_PREVIEW_BOTTOM_WEIGHT)
                        .fillMaxHeight()
                ) {
                    SplitPreviewPaneHeader(label = rightLabel)
                    ProvideThorDisplayMetrics(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AnimatedContent(
                            targetState = uiState.settings.isScreenSwapped,
                            transitionSpec = { ConsoleMotion.crossfadeTransition() },
                            label = "splitPreviewRightRole"
                        ) { swapped ->
                            if (swapped) {
                                TopRoleContent(uiState, viewModel, callbacks)
                            } else {
                                BottomRoleContent(uiState, viewModel, callbacks)
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                ProvideThorDisplayMetrics(modifier = Modifier.weight(0.52f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = uiState.settings.isScreenSwapped,
                        transitionSpec = { ConsoleMotion.crossfadeTransition() },
                        label = "splitPreviewPortraitTopRole"
                    ) { swapped ->
                        if (swapped) {
                            BottomRoleContent(uiState, viewModel, callbacks)
                        } else {
                            TopRoleContent(uiState, viewModel, callbacks)
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = InfinityColors.HairlineBorder,
                    modifier = Modifier.fillMaxWidth().height(1.dp)
                )
                ProvideThorDisplayMetrics(modifier = Modifier.weight(0.48f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = uiState.settings.isScreenSwapped,
                        transitionSpec = { ConsoleMotion.crossfadeTransition() },
                        label = "splitPreviewPortraitBottomRole"
                    ) { swapped ->
                        if (swapped) {
                            TopRoleContent(uiState, viewModel, callbacks)
                        } else {
                            BottomRoleContent(uiState, viewModel, callbacks)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Portrait phone dual-screen test host: stacks Top (16:9) and Bottom (31:27) simulated displays
 * at exact aspect proportions above the virtual AYN Thor gamepad deck, keeping modals scoped to the
 * simulated screen area so virtual controls stay unobstructed.
 */
@Composable
fun VerticalTestHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    gridColumns: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag("vertical_test_host")
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                val viewports = computeVerticalTestViewports(
                    availableWidthDp = maxWidth.value,
                    availableHeightDp = maxHeight.value,
                    dividerDp = 1f
                )
                val sharedWidth = viewports.sharedWidthDp.dp
                val topHeight = viewports.topHeightDp.dp
                val bottomHeight = viewports.bottomHeightDp.dp

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.width(sharedWidth)
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("vertical_test_top_viewport")
                            .width(sharedWidth)
                            .height(topHeight)
                            .clipToBounds()
                            .border(1.dp, InfinityColors.HairlineBorder)
                    ) {
                        ProvideThorDisplayMetrics(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = uiState.settings.isScreenSwapped,
                                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                                label = "verticalTestTopSwap"
                            ) { swapped ->
                                if (swapped) {
                                    BottomRoleContent(uiState, viewModel, callbacks)
                                } else {
                                    TopRoleContent(uiState, viewModel, callbacks)
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = InfinityColors.HairlineBorder,
                        modifier = Modifier.width(sharedWidth)
                    )

                    Box(
                        modifier = Modifier
                            .testTag("vertical_test_bottom_viewport")
                            .width(sharedWidth)
                            .height(bottomHeight)
                            .clipToBounds()
                            .border(1.dp, InfinityColors.HairlineBorder)
                    ) {
                        ProvideThorDisplayMetrics(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = uiState.settings.isScreenSwapped,
                                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                                label = "verticalTestBottomSwap"
                            ) { swapped ->
                                if (swapped) {
                                    TopRoleContent(uiState, viewModel, callbacks)
                                } else {
                                    BottomRoleContent(uiState, viewModel, callbacks)
                                }
                            }
                        }
                    }
                }
            }

            // Render active modals strictly inside the upper screen area so the gamepad stays reachable
            GameDetailHostModal(uiState, viewModel, callbacks)
            LaunchFallbackHostModal(uiState, viewModel)
            PageOptionsHostOverlay(uiState, viewModel)
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = InfinityColors.HairlineBorder,
            modifier = Modifier.fillMaxWidth()
        )

        VirtualThorControllerDeck(
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            swapConfirmBackButtons = uiState.settings.swapConfirmBackButtons,
            analogDeadzone = uiState.settings.analogDeadzone,
            hapticFeedbackEnabled = uiState.settings.hapticFeedbackEnabled,
            yHoldProgress = uiState.coordinator.yHoldProgress,
            onAction = { action -> viewModel.handleGamepadAction(action, gridColumns) },
            onSwapScreens = viewModel::toggleScreenSwap,
            onYHoldProgress = viewModel::setYHoldProgress,
            onControllerInput = viewModel::onControllerInput
        )
    }
}

@Composable
private fun SplitPreviewPaneHeader(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = InfinityColors.ObsidianBase,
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
                fontFamily = InfinityMonoFont,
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
        onToggleFavorite = viewModel::toggleAppFavorite,
        activeTextEditId = coord.activeTextEditId,
        isSearchBarFocused = coord.pageSearchBarFocused,
        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onTouchInput = viewModel::onTouchInput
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
        onLaunchLocalGame = viewModel::launchLocalGameById,
        onSetLoginItemCount = viewModel::setRommLoginItemCount,
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onTouchInput = viewModel::onTouchInput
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
        onRemovePlan = viewModel::removePlannedAchievement,
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onTouchInput = viewModel::onTouchInput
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
            onToggleScreenSwap = viewModel::toggleScreenSwap,
            onOpenDockSlotPicker = { slot -> viewModel.openAppDrawer(controllerFocused = true, assignDockSlot = slot) },
            onClearBottomDockSlot = { slot -> viewModel.setBottomDockSlot(slot, null) },
            onClearAllBottomDockSlots = viewModel::clearAllBottomDockSlots,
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
            onTouchInput = viewModel::onTouchInput,
            onBeginTextEdit = viewModel::beginTextEdit,
            onEndTextEdit = viewModel::endTextEdit,
            onUpdateFocusedSettingsMeta = viewModel::setFocusedSettingsItemMeta,
            onSetActiveOverlayModal = viewModel::setActiveOverlayModal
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
    val activeGame = uiState.detailGame
    var lastGame by remember { mutableStateOf<GameEntity?>(null) }
    if (activeGame != null) {
        lastGame = activeGame
    }
    AnimatedVisibility(
        visible = activeGame != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val detailGame = lastGame ?: return@AnimatedVisibility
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
            onVerifyRom = viewModel::verifyDetailGameRom,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            activeTextEditId = uiState.coordinator.activeTextEditId,
            modalActionNonce = uiState.coordinator.overlayModalActionNonce,
            modalLastAction = uiState.coordinator.overlayModalLastAction,
            onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
            onBeginTextEdit = viewModel::beginTextEdit,
            onEndTextEdit = viewModel::endTextEdit
        )
    }
}

@Composable
fun LaunchFallbackHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val activeFallback = uiState.coordinator.launchFallback
    var lastFallback by remember { mutableStateOf<LaunchFallbackState?>(null) }
    if (activeFallback != null) {
        lastFallback = activeFallback
    }
    AnimatedVisibility(
        visible = activeFallback != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val fallback = lastFallback ?: return@AnimatedVisibility
        com.infinityfe.app.ui.components.LaunchFallbackDialog(
            fallback = fallback,
            focusIndex = uiState.coordinator.launchFallbackFocusIndex,
            isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onExecuteAction = viewModel::executeLaunchFallbackAction,
            onDismiss = viewModel::dismissLaunchFallback
        )
    }
}

@Composable
fun PageOptionsHostOverlay(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val coord = uiState.coordinator
    val activeMenuKind = coord.activePageOptionsMenu
    var lastMenuKind by remember { mutableStateOf<PageOptionsMenuKind?>(null) }
    if (activeMenuKind != null) {
        lastMenuKind = activeMenuKind
    }
    AnimatedVisibility(
        visible = activeMenuKind != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val menuKind = lastMenuKind ?: return@AnimatedVisibility
        val options = remember(uiState, menuKind) { buildPageOptions(uiState, menuKind) }
        val (title, subtitle) = when (menuKind) {
            PageOptionsMenuKind.LOCAL_LIBRARY -> "Library Options" to "Sort, filter, and search controls"
            PageOptionsMenuKind.ANDROID_FOLDER -> "Folder Options" to (uiState.openedFolderTile?.displayName ?: "Android Apps")
            PageOptionsMenuKind.ROMM -> "RomM Options" to (uiState.rommState.serverUrl.ifBlank { "RomM Server" })
            PageOptionsMenuKind.RETRO_ACHIEVEMENTS -> "RetroAchievements Options" to uiState.raState.username.ifBlank { "Account" }
            PageOptionsMenuKind.DOWNLOADS -> "Downloads & Scraping" to "${uiState.allGamesCount} indexed ROMs"
        }
        ConsoleOptionsOverlay(
            title = title,
            subtitle = subtitle,
            options = options,
            isControllerMode = coord.inputMode == InputMode.CONTROLLER,
            focusedIndex = coord.pageOptionsFocusIndex,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onSelectOption = { opt -> viewModel.executePageOption(menuKind, opt.id) },
            onDismiss = viewModel::closePageOptionsMenu,
            onTouchInput = viewModel::onTouchInput
        )
    }
}
