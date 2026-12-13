package com.infinityfe.app.ui

import android.graphics.RectF
import android.net.Uri
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode as ComposeInputMode
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.EmulatorPickerTarget
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.WizardTransitionPhase
import com.infinityfe.app.display.computeVerticalTestViewports
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.buildGroupedEmulatorOptions
import com.infinityfe.app.ui.components.ScreenModeTransitionOverlay
import com.infinityfe.app.ui.components.SetupWizardIntroOverlay
import com.infinityfe.app.ui.components.SetupWizardOutroOverlay
import com.infinityfe.app.ui.components.VirtualThorControllerDeck
import com.infinityfe.app.ui.components.dismissTextEditOnOutsideTap
import com.infinityfe.app.ui.screens.AndroidAppsScreen
import com.infinityfe.app.ui.screens.AppDrawerSheetContent
import com.infinityfe.app.ui.screens.AppQuickActionOverlay
import com.infinityfe.app.ui.screens.EmulatorPickerScreen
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
import com.infinityfe.app.ui.screens.SetupWizardBottomPreview
import com.infinityfe.app.ui.screens.SetupWizardScreen
import com.infinityfe.app.ui.screens.SingleScreenHomeScreen
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

import com.infinityfe.app.ui.viewmodel.addChildProfileBonusMinutesNow
import com.infinityfe.app.ui.viewmodel.attachGameReferenceImageFromUri
import com.infinityfe.app.ui.viewmodel.cleanMissingRomsFromAudit
import com.infinityfe.app.ui.viewmodel.clearCustomMusicFolder
import com.infinityfe.app.ui.viewmodel.clearRommBatchSelection
import com.infinityfe.app.ui.viewmodel.cycleFilterCompletionStatus
import com.infinityfe.app.ui.viewmodel.dismissSessionBreakReminder
import com.infinityfe.app.ui.viewmodel.enqueueSelectedRommBatchDownloads
import com.infinityfe.app.ui.viewmodel.exportEsdeGamelistsNow
import com.infinityfe.app.ui.viewmodel.importRommFavoritesAndCollections
import com.infinityfe.app.ui.viewmodel.openAzQuickJump
import com.infinityfe.app.ui.viewmodel.openChildBatchAllowlistModal
import com.infinityfe.app.ui.viewmodel.openChildModeHandoffSheet
import com.infinityfe.app.ui.viewmodel.openLibraryStatsModal
import com.infinityfe.app.ui.viewmodel.openMatchedRaGameInAchievementsTab
import com.infinityfe.app.ui.viewmodel.openSurpriseMeRoulette
import com.infinityfe.app.ui.viewmodel.openThorShortcutMap
import com.infinityfe.app.ui.viewmodel.purgeOrphanedArtworkFromAudit
import com.infinityfe.app.ui.viewmodel.refreshBiosReadinessNow
import com.infinityfe.app.ui.viewmodel.requestChangeParentPinModal
import com.infinityfe.app.ui.viewmodel.requestParentPinToExitChildMode
import com.infinityfe.app.ui.viewmodel.resetChildProfileActivityStats
import com.infinityfe.app.ui.viewmodel.resetChildProfileRemainingTimeNow
import com.infinityfe.app.ui.viewmodel.resumeLastPlayedGame
import com.infinityfe.app.ui.viewmodel.runLibraryHealthAudit
import com.infinityfe.app.ui.viewmodel.selectChildSettingsTab
import com.infinityfe.app.ui.viewmodel.selectKidAppIndex
import com.infinityfe.app.ui.viewmodel.setAmoledSaverTimeoutMinutes
import com.infinityfe.app.ui.viewmodel.setChildAutoMidnightResetEnabled
import com.infinityfe.app.ui.viewmodel.setCompanionOverviewShowStats
import com.infinityfe.app.ui.viewmodel.setGuestModeLocked
import com.infinityfe.app.ui.viewmodel.setHomeMusicSource
import com.infinityfe.app.ui.viewmodel.setInGameCompanionTabIndex
import com.infinityfe.app.ui.viewmodel.setKidShelfTab
import com.infinityfe.app.ui.viewmodel.setLaunchZoomAnimationEnabled
import com.infinityfe.app.ui.viewmodel.setNightModeDimEnabled
import com.infinityfe.app.ui.viewmodel.setSaveVaultFoldersCsv
import com.infinityfe.app.ui.viewmodel.setSessionBreakTimerMinutes
import com.infinityfe.app.ui.viewmodel.spinKidMysteryGame
import com.infinityfe.app.ui.viewmodel.stepChildSettingsTabClamped
import com.infinityfe.app.ui.viewmodel.stepKidShelfTabClamped
import com.infinityfe.app.ui.viewmodel.closeKidsStatsPage
import com.infinityfe.app.ui.viewmodel.openKidsStatsPage
import com.infinityfe.app.ui.viewmodel.selectKidsStatsTab
import com.infinityfe.app.ui.viewmodel.stepKidsStatsTabClamped
import com.infinityfe.app.ui.viewmodel.toggleKidBrowseMode
import com.infinityfe.app.ui.viewmodel.toggleRommBatchSelection
import com.infinityfe.app.ui.viewmodel.updateChildProfileConfig

data class ActivityCallbacks(
    val onPickRomRootTree: () -> Unit,
    val onPickRomRootForVolume: (Uri?) -> Unit = { onPickRomRootTree() },
    val onPickSecondaryRomRootTree: () -> Unit = {},
    val onPickSecondaryRomRootForVolume: (Uri?) -> Unit = { onPickSecondaryRomRootTree() },
    val onPickMediaRootTree: () -> Unit,
    val onPickMediaRootForVolume: (Uri?) -> Unit = { onPickMediaRootTree() },
    val onPickPlatformFolder: (String) -> Unit,
    val onPickCustomArtwork: (Long, String) -> Unit,
    val onRequestDefaultHomeRole: () -> Unit,
    val onRequestAllFilesAccess: () -> Unit,
    val onRequestOverlayPermission: () -> Unit,
    val onRequestUsageStatsPermission: () -> Unit,
    val onRequestNotificationPermission: () -> Unit,
    val onRequestUnrestrictedBattery: () -> Unit,
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onExportDiagnosticsLog: () -> Unit,
    val onPickCustomMusicFolder: () -> Unit = {},
    val onExportSaveVaultZip: () -> Unit = {},
    val onRestoreSaveVaultZip: () -> Unit = {},
    val onExportKidsStatsExcel: () -> Unit = {}
)

@Composable
fun TopRoleContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier,
    showScreenModeTransition: Boolean = true
) {
    val selectedGame = uiState.selectedGame
    val selectedPlatform = remember(uiState.platforms, selectedGame?.platformId, uiState.selectedPlatform) {
        uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
            ?: uiState.selectedPlatform
    }
    val resolvedEmu: ResolvedEmulator? = remember(
        selectedGame?.id,
        selectedGame?.emulatorOverrideId,
        selectedPlatform?.id,
        selectedPlatform?.defaultEmulatorId,
        uiState.customEmulators,
        uiState.installedPackages,
        uiState.emulatorScanResult
    ) {
        if (selectedGame != null && selectedPlatform != null) {
            viewModel.resolveEmulator(selectedGame, selectedPlatform)
        } else null
    }
    val settingsActions = rememberSettingsActions(viewModel, callbacks)
    val metrics = LocalThorDisplayMetrics.current
    val topRootFocusRequester = remember { FocusRequester() }
    var topHasFocus by remember { mutableStateOf(false) }
    var hasPlayedInitialWizardIntro by remember { mutableStateOf(false) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val wizardTransitionPhase = uiState.coordinator.setupWizard.transitionPhase

    LaunchedEffect(uiState.isHydrated, uiState.settings.onboardingComplete) {
        if (uiState.isHydrated && !uiState.settings.onboardingComplete && !hasPlayedInitialWizardIntro) {
            hasPlayedInitialWizardIntro = true
            viewModel.startWizardIntroTransition()
        }
    }

    LaunchedEffect(
        uiState.isDualScreenActive,
        uiState.settings.screenMode,
        uiState.settings.isScreenSwapped
    ) {
        delay(245L)
        if (!topHasFocus) {
            runCatching { topRootFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .dismissTextEditOnOutsideTap(
                activeTextEditId = uiState.coordinator.activeTextEditId,
                onEndTextEdit = viewModel::endTextEdit
            )
            .focusRequester(topRootFocusRequester)
            .onFocusChanged { topHasFocus = it.hasFocus }
            .focusable()
    ) {
        if (uiState.coordinator.emulatorPickerTarget != null) {
            FullScreenEmulatorPickerHost(
                uiState = uiState,
                viewModel = viewModel
            )
        } else if (uiState.isHydrated && !uiState.settings.onboardingComplete) {
            SetupWizardScreen(
                uiState = uiState,
                viewModel = viewModel,
                callbacks = callbacks,
                modifier = Modifier.fillMaxSize()
            )
        } else if (uiState.isHydrated) {
            saveableStateHolder.SaveableStateProvider("top_home_shell") {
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
                    onAndroidAppSearchQueryChange = viewModel::setAndroidAppSearchQuery,
                    onCycleSortOrder = viewModel::cycleSortOrder,
                    onCycleRommSortOrder = viewModel::cycleRommSortOrder,
                    onToggleAndroidAppSortOrder = viewModel::toggleAndroidAppSortOrder,
                    onToggleFilterFavorites = viewModel::toggleFilterFavorites,
                    onSelectRegionFilter = viewModel::setFilterRegion,
                    onSelectCollection = viewModel::selectCollection,
                    onCreateCollection = viewModel::createCollection,
                    onRenameCollection = viewModel::renameCollection,
                    onDeleteCollection = viewModel::deleteCollection,
                    onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
                    onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
                    onCloseRommPlatform = viewModel::closeOpenedRommPlatform,
                    onSearchRommRoms = viewModel::searchRommRoms,
                    onSelectRommCollection = viewModel::selectRommCollection,
                    onDownloadRommRom = viewModel::downloadRommRom,
                    onLaunchLocalGameById = viewModel::launchLocalGameById,
                    onSelectConsoleBrandFilter = viewModel::setConsoleBrandFilter,
                    onCycleConsoleBrowseLayoutMode = viewModel::cycleConsoleBrowseLayoutMode,
                    onCycleGameBrowseLayoutMode = viewModel::cycleGameBrowseLayoutMode,
                    onDismissStatus = viewModel::dismissStatus,
                    androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
                    rommContent = {
                        SharedRommNavigatorContent(
                            uiState = uiState,
                            viewModel = viewModel,
                            singleClickOpensPlatform = true,
                            filterHorizontalPadding = 14.dp,
                            showSortIcon = false
                        )
                    },
                    raContent = {
                        SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = true)
                    },
                    downloadsContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
                    settingsContent = {
                        SharedSettingsNavigatorContent(uiState, settingsActions)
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
                    onOpenAzQuickJump = viewModel::openAzQuickJump,
                    onOpenSurpriseMe = { viewModel.openSurpriseMeRoulette() },
                    onCycleCompletionStatusFilter = viewModel::cycleFilterCompletionStatus,
                    onRequestParentUnlockPin = viewModel::requestParentPinToExitChildMode,
                    onSelectKidShelfTab = viewModel::setKidShelfTab,
                    onStepKidShelfTab = { delta -> viewModel.stepKidShelfTabClamped(delta) },
                    onToggleKidBrowseMode = viewModel::toggleKidBrowseMode,
                    onSpinKidMysteryGame = viewModel::spinKidMysteryGame,
                    onSelectKidAppIndex = viewModel::selectKidAppIndex,
                    onLaunchKidAndroidApp = { app -> viewModel.launchAndroidAppSmart(app.packageName) },
                    modifier = Modifier.fillMaxSize()
                )

                AppDrawerHostOverlay(
                    uiState = uiState,
                    viewModel = viewModel,
                    visible = uiState.coordinator.isAppDrawerOpen && uiState.coordinator.appDrawerOnPrimaryTop,
                    gridColumns = 5
                )
            }
        }

        if (wizardTransitionPhase == WizardTransitionPhase.INTRO) {
            SetupWizardIntroOverlay(
                isCompanion = false,
                onFinished = viewModel::completeWizardIntroTransition
            )
        } else if (wizardTransitionPhase == WizardTransitionPhase.OUTRO) {
            SetupWizardOutroOverlay(isCompanion = false)
        }

        if (showScreenModeTransition) {
            ScreenModeTransitionOverlay(targetMode = uiState.coordinator.screenModeTransitionTarget)
        }
    }
}

@Composable
fun BottomRoleContent(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier,
    showScreenModeTransition: Boolean = true
) {
    if (!uiState.isHydrated) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(InfinityColors.OledBlack)
        )
        return
    }

    val selectedGame = uiState.selectedGame
    val selectedPlatform = remember(uiState.platforms, selectedGame?.platformId, uiState.selectedPlatform) {
        uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
            ?: uiState.selectedPlatform
    }
    val resolvedEmu: ResolvedEmulator? = remember(
        selectedGame?.id,
        selectedGame?.emulatorOverrideId,
        selectedPlatform?.id,
        selectedPlatform?.defaultEmulatorId,
        uiState.customEmulators,
        uiState.installedPackages,
        uiState.emulatorScanResult
    ) {
        if (selectedGame != null && selectedPlatform != null) {
            viewModel.resolveEmulator(selectedGame, selectedPlatform)
        } else null
    }

    val wizardTransitionPhase = uiState.coordinator.setupWizard.transitionPhase

    Box(modifier = modifier.fillMaxSize()) {
        if (!uiState.settings.onboardingComplete) {
            SetupWizardBottomPreview(
                uiState = uiState,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SecondaryCompanionHost(
                uiState = uiState,
                resolvedEmulator = resolvedEmu,
                onToggleBlackout = viewModel::toggleCompanionBlackout,
                onSaveNotes = viewModel::updateNotes,
                onEndSession = viewModel::endActiveSession,
                onTogglePause = viewModel::toggleActiveSessionPaused,
                onHeartbeat = viewModel::recordActiveSessionHeartbeat,
                onOpenAppDrawer = { _, slot ->
                    viewModel.openAppDrawer(controllerFocused = false, assignDockSlot = slot)
                },
                onCloseAppDrawer = viewModel::closeAppDrawer,
                onAppDrawerSearchChange = viewModel::setAppDrawerSearchQuery,
                onSelectAppDrawerPackage = viewModel::selectAppDrawerPackage,
                onLaunchAppSmart = { pkg -> viewModel.launchAndroidAppSmart(pkg) },
                onSetBottomDockSlot = viewModel::setBottomDockSlot,
                onSwapBottomDockSlots = viewModel::swapBottomDockSlots,
                onSetBottomDockEditMode = viewModel::setBottomDockEditMode,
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
                rommNavigatorContent = null,
                raNavigatorContent = null,
                downloadsNavigatorContent = null,
                settingsNavigatorContent = null,
                onBeginTextEdit = viewModel::beginTextEdit,
                onEndTextEdit = viewModel::endTextEdit,
                onTouchInput = {},
                onSelectCompanionTab = viewModel::setInGameCompanionTabIndex,
                onAttachReferenceImage = viewModel::attachGameReferenceImageFromUri,
                onDismissBreakReminder = viewModel::dismissSessionBreakReminder,
                onSetOverviewShowStats = viewModel::setCompanionOverviewShowStats,
                onOpenLibraryStatsModal = viewModel::openLibraryStatsModal,
                onResumeLastGame = viewModel::resumeLastPlayedGame,
                onOpenMatchedRaSet = viewModel::openMatchedRaGameInAchievementsTab,
                onRequestParentUnlockPin = viewModel::requestParentPinToExitChildMode,
                onSpinKidMysteryGame = viewModel::spinKidMysteryGame,
                modifier = Modifier
                    .fillMaxSize()
                    .dismissTextEditOnOutsideTap(
                        activeTextEditId = uiState.coordinator.activeTextEditId,
                        onEndTextEdit = viewModel::endTextEdit
                    )
            )
        }

        if (wizardTransitionPhase == WizardTransitionPhase.INTRO) {
            SetupWizardIntroOverlay(isCompanion = true)
        } else if (wizardTransitionPhase == WizardTransitionPhase.OUTRO) {
            SetupWizardOutroOverlay(isCompanion = true)
        }

        if (showScreenModeTransition) {
            ScreenModeTransitionOverlay(targetMode = uiState.coordinator.screenModeTransitionTarget)
        }
    }
}

@Composable
fun SingleScreenRootHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    modifier: Modifier = Modifier,
    showScreenModeTransition: Boolean = true
) {
    val selectedGame = uiState.selectedGame
    val selectedPlatform = remember(uiState.platforms, selectedGame?.platformId, uiState.selectedPlatform) {
        uiState.platforms.firstOrNull { it.platform.id == selectedGame?.platformId }?.platform
            ?: uiState.selectedPlatform
    }
    val resolvedEmu: ResolvedEmulator? = remember(
        selectedGame?.id,
        selectedGame?.emulatorOverrideId,
        selectedPlatform?.id,
        selectedPlatform?.defaultEmulatorId,
        uiState.customEmulators,
        uiState.installedPackages,
        uiState.emulatorScanResult
    ) {
        if (selectedGame != null && selectedPlatform != null) {
            viewModel.resolveEmulator(selectedGame, selectedPlatform)
        } else null
    }
    val settingsActions = rememberSettingsActions(viewModel, callbacks)
    val metrics = LocalThorDisplayMetrics.current
    val coord = uiState.coordinator
    val singleRootFocusRequester = remember { FocusRequester() }
    var singleHasFocus by remember { mutableStateOf(false) }
    var hasPlayedSingleWizardIntro by remember { mutableStateOf(false) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val wizardTransitionPhase = coord.setupWizard.transitionPhase

    LaunchedEffect(uiState.isHydrated, uiState.settings.onboardingComplete) {
        if (uiState.isHydrated && !uiState.settings.onboardingComplete && !hasPlayedSingleWizardIntro) {
            hasPlayedSingleWizardIntro = true
            viewModel.startWizardIntroTransition()
        }
    }

    LaunchedEffect(uiState.isDualScreenActive, uiState.settings.screenMode) {
        if (!singleHasFocus) {
            runCatching { singleRootFocusRequester.requestFocus() }
        }
        withFrameNanos { }
        if (!singleHasFocus) {
            runCatching { singleRootFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .dismissTextEditOnOutsideTap(
                activeTextEditId = uiState.coordinator.activeTextEditId,
                onEndTextEdit = viewModel::endTextEdit
            )
            .focusRequester(singleRootFocusRequester)
            .onFocusChanged { singleHasFocus = it.hasFocus }
            .focusable()
    ) {
        if (coord.emulatorPickerTarget != null) {
            FullScreenEmulatorPickerHost(
                uiState = uiState,
                viewModel = viewModel
            )
        } else if (uiState.isHydrated && !uiState.settings.onboardingComplete) {
            SetupWizardScreen(
                uiState = uiState,
                viewModel = viewModel,
                callbacks = callbacks,
                modifier = Modifier.fillMaxSize()
            )
        } else if (uiState.isHydrated) {
            saveableStateHolder.SaveableStateProvider("single_home_shell") {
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
                    onAndroidAppSearchQueryChange = viewModel::setAndroidAppSearchQuery,
                    onCycleSortOrder = viewModel::cycleSortOrder,
                    onCycleRommSortOrder = viewModel::cycleRommSortOrder,
                    onToggleAndroidAppSortOrder = viewModel::toggleAndroidAppSortOrder,
                    onToggleFilterFavorites = viewModel::toggleFilterFavorites,
                    onSelectRegionFilter = viewModel::setFilterRegion,
                    onSelectCollection = viewModel::selectCollection,
                    onCreateCollection = viewModel::createCollection,
                    onRenameCollection = viewModel::renameCollection,
                    onDeleteCollection = viewModel::deleteCollection,
                    onOpenSettings = { viewModel.selectSection(FrontendSection.SETTINGS) },
                    onOpenRommServer = { viewModel.selectSection(FrontendSection.ROMM_SERVER) },
                    onCloseRommPlatform = viewModel::closeOpenedRommPlatform,
                    onSearchRommRoms = viewModel::searchRommRoms,
                    onSelectRommCollection = viewModel::selectRommCollection,
                    onDownloadRommRom = viewModel::downloadRommRom,
                    onLaunchLocalGameById = viewModel::launchLocalGameById,
                    onSelectConsoleBrandFilter = viewModel::setConsoleBrandFilter,
                    onCycleConsoleBrowseLayoutMode = viewModel::cycleConsoleBrowseLayoutMode,
                    onCycleGameBrowseLayoutMode = viewModel::cycleGameBrowseLayoutMode,
                    onDismissStatus = viewModel::dismissStatus,
                    androidAppsContent = { SharedAndroidAppsContent(uiState, viewModel) },
                    rommContent = {
                        SharedRommNavigatorContent(
                            uiState = uiState,
                            viewModel = viewModel,
                            singleClickOpensPlatform = !metrics.useTwoPaneLandscape,
                            filterHorizontalPadding = if (metrics.useTwoPaneLandscape) 10.dp else 14.dp,
                            showSortIcon = !metrics.useTwoPaneLandscape
                        )
                    },
                    raContent = {
                        SharedRaNavigatorContent(uiState, viewModel, showInlineDetail = !metrics.useTwoPaneLandscape)
                    },
                    downloadsContent = { SharedDownloadsNavigatorContent(uiState, viewModel) },
                    settingsContent = {
                        SharedSettingsNavigatorContent(uiState, settingsActions)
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
                    onOpenAzQuickJump = viewModel::openAzQuickJump,
                    onOpenSurpriseMe = { viewModel.openSurpriseMeRoulette() },
                    onCycleCompletionStatusFilter = viewModel::cycleFilterCompletionStatus,
                    onRequestParentUnlockPin = viewModel::requestParentPinToExitChildMode,
                    onSelectKidShelfTab = viewModel::setKidShelfTab,
                    onStepKidShelfTab = { delta -> viewModel.stepKidShelfTabClamped(delta) },
                    onToggleKidBrowseMode = viewModel::toggleKidBrowseMode,
                    onSpinKidMysteryGame = viewModel::spinKidMysteryGame,
                    onSelectKidAppIndex = viewModel::selectKidAppIndex,
                    onLaunchKidAndroidApp = { app -> viewModel.launchAndroidAppSmart(app.packageName) },
                    modifier = Modifier.fillMaxSize()
                )

                AppDrawerHostOverlay(
                    uiState = uiState,
                    viewModel = viewModel,
                    visible = coord.isAppDrawerOpen,
                    gridColumns = 5
                )
            }
        }

        if (wizardTransitionPhase == WizardTransitionPhase.INTRO) {
            SetupWizardIntroOverlay(
                isCompanion = false,
                onFinished = viewModel::completeWizardIntroTransition
            )
        } else if (wizardTransitionPhase == WizardTransitionPhase.OUTRO) {
            SetupWizardOutroOverlay(isCompanion = false)
        }

        if (showScreenModeTransition) {
            ScreenModeTransitionOverlay(targetMode = uiState.coordinator.screenModeTransitionTarget)
        }
    }
}

@Composable
private fun AppDrawerHostOverlay(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    visible: Boolean,
    gridColumns: Int
) {
    val coord = uiState.coordinator
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(enabled = visible) { viewModel.closeAppDrawer() },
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
                    gridColumns = gridColumns,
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
    val currentActionApp = if (visible) {
        actionMenuPkg?.let { pkg -> uiState.androidApps.firstOrNull { it.packageName == pkg } }
    } else null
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
                dockSlotCount = uiState.settings.bottomDockSlotCount,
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


private fun Modifier.consumeDeadSpacePointers(
    onDownSwallowed: (() -> Unit)? = null
): Modifier = this
    .focusProperties { canFocus = false }
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                var sawDown = false
                event.changes.forEach { change ->
                    if (change.changedToDownIgnoreConsumed()) {
                        sawDown = true
                    }
                    change.consume()
                }
                if (sawDown) {
                    onDownSwallowed?.invoke()
                }
            }
        }
    }

/**
 * Portrait phone dual-screen test host: renders the AYN Thor Top display (1920x1080, 16:9) full
 * edge-to-edge across the phone width with the Bottom display (1240x1080, 31:27) centered beneath
 * at the hardware's exact 1240:1920 width ratio. Both viewports run at exact virtual 420dpi logical
 * resolution (731x411 dp Top, 472x411 dp Bottom) above the unscaled virtual AYN Thor gamepad deck.
 * Touch events are strictly clipped to the two simulated display containers; outer frame dead space
 * swallows stray pointer events without affecting focus or displays.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VerticalTestHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    onDispatchVirtualKeyEvent: (KeyEvent) -> Boolean,
    onDispatchVirtualMotionEvent: (MotionEvent) -> Boolean,
    modifier: Modifier = Modifier,
    onViewportBoundsChanged: (top: RectF?, bottom: RectF?, controller: RectF?) -> Unit = { _, _, _ -> }
) {
    val composeInputModeManager = LocalInputModeManager.current
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
    val currentIsControllerMode by rememberUpdatedState(isControllerMode)
    val currentOnViewportBoundsChanged by rememberUpdatedState(onViewportBoundsChanged)
    val boundsHolder = remember { arrayOfNulls<RectF>(3) }

    val preserveControllerModeOnDeadSpace = remember(composeInputModeManager) {
        {
            if (currentIsControllerMode) {
                runCatching { composeInputModeManager.requestInputMode(ComposeInputMode.Keyboard) }
            }
            Unit
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            boundsHolder[0] = null
            boundsHolder[1] = null
            boundsHolder[2] = null
            currentOnViewportBoundsChanged(null, null, null)
        }
    }

    Column(
        modifier = modifier
            .testTag("vertical_test_host")
            .fillMaxSize()
            .clipToBounds()
            .background(InfinityColors.OledBlack)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            // Outer vertical testing frame dead-space barrier (behind both simulated displays)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vertical_test_dead_space")
                    .consumeDeadSpacePointers(onDownSwallowed = preserveControllerModeOnDeadSpace)
            )

            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
            ) {
                val viewports = computeVerticalTestViewports(
                    availableWidthDp = maxWidth.value,
                    availableHeightDp = maxHeight.value,
                    dividerDp = 1f
                )
                val topWidth = viewports.topWidthDp.dp
                val topHeight = viewports.topHeightDp.dp
                val bottomWidth = viewports.bottomWidthDp.dp
                val bottomHeight = viewports.bottomHeightDp.dp

                val isForcedSingle = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
                val effectiveSwapped = !isForcedSingle && uiState.settings.isScreenSwapped

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VirtualThorDisplayViewport(
                        physicalWidthDp = topWidth,
                        physicalHeightDp = topHeight,
                        virtualDensityScale = viewports.virtualDensityScale,
                        onViewportTouchDown = if (effectiveSwapped) null else viewModel::onTouchInput,
                        modifier = Modifier
                            .testTag("vertical_test_top_viewport")
                            .onGloballyPositioned { coords ->
                                if (coords.isAttached) {
                                    val r = coords.boundsInWindow()
                                    if (r.width > 0f && r.height > 0f) {
                                        boundsHolder[0] = RectF(r.left, r.top, r.right, r.bottom)
                                        currentOnViewportBoundsChanged(
                                            boundsHolder[0],
                                            boundsHolder[1],
                                            boundsHolder[2]
                                        )
                                    }
                                }
                            }
                    ) {
                        if (isForcedSingle) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds()
                            ) {
                                SingleScreenRootHost(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    callbacks = callbacks,
                                    showScreenModeTransition = false
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = effectiveSwapped,
                                transitionSpec = { ConsoleMotion.screenSwapTransition() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                                label = "verticalTestTopSwap"
                            ) { swapped ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds()
                                ) {
                                    if (swapped) {
                                        BottomRoleContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            callbacks = callbacks,
                                            showScreenModeTransition = false
                                        )
                                    } else {
                                        TopRoleContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            callbacks = callbacks,
                                            showScreenModeTransition = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(topWidth)
                            .height(1.dp)
                            .background(InfinityColors.HairlineBorder)
                            .consumeDeadSpacePointers(onDownSwallowed = preserveControllerModeOnDeadSpace)
                    )

                    VirtualThorDisplayViewport(
                        physicalWidthDp = bottomWidth,
                        physicalHeightDp = bottomHeight,
                        virtualDensityScale = viewports.virtualDensityScale,
                        onViewportTouchDown = if (effectiveSwapped) viewModel::onTouchInput else null,
                        modifier = Modifier
                            .testTag("vertical_test_bottom_viewport")
                            .border(1.dp, InfinityColors.HairlineBorder)
                            .onGloballyPositioned { coords ->
                                if (coords.isAttached) {
                                    val r = coords.boundsInWindow()
                                    if (r.width > 0f && r.height > 0f) {
                                        boundsHolder[1] = RectF(r.left, r.top, r.right, r.bottom)
                                        currentOnViewportBoundsChanged(
                                            boundsHolder[0],
                                            boundsHolder[1],
                                            boundsHolder[2]
                                        )
                                    }
                                }
                            }
                    ) {
                        if (isForcedSingle) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black)
                                    .consumeDeadSpacePointers(onDownSwallowed = preserveControllerModeOnDeadSpace)
                                    .testTag("vertical_test_bottom_single_blackout"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SINGLE-SCREEN MODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.6.sp,
                                    color = Color.White.copy(alpha = 0.24f)
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = effectiveSwapped,
                                transitionSpec = { ConsoleMotion.screenSwapTransition() },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clipToBounds(),
                                label = "verticalTestBottomSwap"
                            ) { swapped ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds()
                                ) {
                                    if (swapped) {
                                        TopRoleContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            callbacks = callbacks,
                                            showScreenModeTransition = false
                                        )
                                    } else {
                                        BottomRoleContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            callbacks = callbacks,
                                            showScreenModeTransition = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ScreenModeTransitionOverlay(targetMode = uiState.coordinator.screenModeTransitionTarget)

            // Render active modals strictly inside the upper screen area so the gamepad stays reachable
            GameDetailHostModal(uiState, viewModel, callbacks)
            GameSwitchConfirmHostModal(uiState, viewModel)
            LaunchFallbackHostModal(uiState, viewModel)
            PageOptionsHostOverlay(uiState, viewModel)
            FavoriteHoldHeartHostOverlay(uiState)
            InfinityPowerOverlaysHost(
                uiState = uiState,
                viewModel = viewModel,
                callbacks = callbacks,
                isSecondaryCompanionOnly = false
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(InfinityColors.HairlineBorder)
                .consumeDeadSpacePointers(onDownSwallowed = preserveControllerModeOnDeadSpace)
        )

        VirtualThorControllerDeck(
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            buttonGlyphGeneration = uiState.settings.resolvedGlyphGeneration,
            swapConfirmBackButtons = uiState.settings.swapConfirmBackButtons,
            analogDeadzone = uiState.settings.analogDeadzone,
            yHoldProgress = uiState.coordinator.yHoldProgress,
            isControllerMode = isControllerMode,
            onDispatchKeyEvent = onDispatchVirtualKeyEvent,
            onDispatchMotionEvent = onDispatchVirtualMotionEvent,
            onControllerInput = viewModel::onControllerInput,
            modifier = Modifier.onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val r = coords.boundsInWindow()
                    if (r.width > 0f && r.height > 0f) {
                        boundsHolder[2] = RectF(r.left, r.top, r.right, r.bottom)
                        currentOnViewportBoundsChanged(
                            boundsHolder[0],
                            boundsHolder[1],
                            boundsHolder[2]
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun VirtualThorDisplayViewport(
    physicalWidthDp: Dp,
    physicalHeightDp: Dp,
    virtualDensityScale: Float,
    onViewportTouchDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val parentDensity = LocalDensity.current
    val currentOnViewportTouchDown by rememberUpdatedState(onViewportTouchDown)
    val virtualDensity = remember(parentDensity, virtualDensityScale) {
        Density(
            density = (parentDensity.density * virtualDensityScale).coerceAtLeast(0.1f),
            fontScale = 1f
        )
    }
    Box(
        modifier = modifier
            .width(physicalWidthDp)
            .height(physicalHeightDp)
            .clipToBounds()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val maxW = size.width.toFloat()
                        val maxH = size.height.toFloat()
                        var hasInBoundsDown = false
                        event.changes.forEach { change ->
                            if (change.changedToDownIgnoreConsumed()) {
                                val pos = change.position
                                val inBounds = pos.x in 0f..maxW && pos.y in 0f..maxH
                                if (inBounds) {
                                    hasInBoundsDown = true
                                } else {
                                    change.consume()
                                }
                            }
                        }
                        if (hasInBoundsDown) {
                            currentOnViewportTouchDown?.invoke()
                        }
                    }
                }
            }
    ) {
        CompositionLocalProvider(LocalDensity provides virtualDensity) {
            ProvideThorDisplayMetrics(modifier = Modifier.fillMaxSize().clipToBounds()) {
                content()
            }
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
    singleClickOpensPlatform: Boolean,
    filterHorizontalPadding: androidx.compose.ui.unit.Dp = 10.dp,
    showSortIcon: Boolean = false,
    showCollectionsStrip: Boolean = false
) {
    RommNavigatorPane(
        uiState = uiState,
        singleClickOpensPlatform = singleClickOpensPlatform,
        filterHorizontalPadding = filterHorizontalPadding,
        showSortIcon = showSortIcon,
        showCollectionsStrip = showCollectionsStrip,
        onConnect = viewModel::connectRomm,
        onDisconnect = viewModel::disconnectRomm,
        onRefreshPlatforms = viewModel::refreshRommPlatforms,
        onHighlightPlatform = viewModel::highlightRommPlatform,
        onOpenPlatform = viewModel::openRommPlatform,
        onClosePlatform = viewModel::closeOpenedRommPlatform,
        onSearchRoms = viewModel::searchRommRoms,
        onCycleSortOrder = viewModel::cycleRommSortOrder,
        onToggleFilterLocal = viewModel::toggleRommFilterLocal,
        onSelectRegionFilter = viewModel::setRommFilterRegion,
        onClearFilters = viewModel::clearRommFilters,
        onLoadMoreRoms = viewModel::loadMoreRommRoms,
        onSelectRom = viewModel::selectRommRom,
        onSelectCollection = viewModel::selectRommCollection,
        onDownloadRom = viewModel::downloadRommRom,
        onLaunchLocalGame = viewModel::launchLocalGameById,
        onSetLoginItemCount = viewModel::setRommLoginItemCount,
        onSetLoginAuthMode = viewModel::setRommLoginAuthMode,
        onBeginTextEdit = viewModel::beginTextEdit,
        onEndTextEdit = viewModel::endTextEdit,
        onTouchInput = viewModel::onTouchInput,
        onSelectBrandFilter = viewModel::setRommBrandFilter,
        onToggleBatchSelectRom = viewModel::toggleRommBatchSelection,
        onDownloadSelectedBatch = viewModel::enqueueSelectedRommBatchDownloads,
        onClearBatchSelection = viewModel::clearRommBatchSelection,
        onImportFavoritesAndCollections = viewModel::importRommFavoritesAndCollections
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
        onUpdateGridColumns = viewModel::setRaGridColumns,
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
        onDeleteDownload = viewModel::requestDeleteDownload,
        onClearFinishedDownloads = viewModel::clearFinishedDownloads,
        onLaunchLocalGame = viewModel::launchLocalGameById,
        onTriggerBatchScrape = viewModel::triggerBatchScrape,
        onCancelBatchScrape = viewModel::cancelBatchScrape,
        onClearScrapeHistory = viewModel::clearScrapeHistory,
        onPauseDownload = viewModel::pauseDownload,
        onResumeDownload = viewModel::resumeDownload,
        onSelectScrapeItem = viewModel::selectScrapeItem,
        onRemoveScrapeItem = viewModel::removeScrapeItem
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
            onFocusCategory = viewModel::focusSettingsCategory,
            onSetSettingsCategoryGridColumns = viewModel::setSettingsCategoryGridColumns,
            onSelectSubcategory = viewModel::selectSettingsSubcategory,
            onFocusSettingsDetailItem = viewModel::focusSettingsDetailItem,
            onNavigateBack = { viewModel.navigateSettingsBack() },
            onSetSettingsDetailItemCount = viewModel::setSettingsDetailItemCount,
            onPickRomRootTree = callbacks.onPickRomRootTree,
            onPickSecondaryRomRootTree = callbacks.onPickSecondaryRomRootTree,
            onClearSecondaryRomRoot = viewModel::clearSecondaryRomRoot,
            onSetRommDownloadTargetSlot = viewModel::setRommDownloadTargetSlot,
            onPickMediaRootTree = callbacks.onPickMediaRootTree,
            onClearMediaRoot = viewModel::clearMediaRoot,
            onPickPlatformFolder = callbacks.onPickPlatformFolder,
            onClearPlatformFolder = viewModel::clearPlatformCustomFolder,
            onSetUseSortedConsolesFolder = viewModel::setUseSortedConsolesFolder,
            onRequestDefaultHomeRole = callbacks.onRequestDefaultHomeRole,
            onRequestAllFilesAccess = callbacks.onRequestAllFilesAccess,
            onRequestOverlayPermission = callbacks.onRequestOverlayPermission,
            onRequestUsageStatsPermission = callbacks.onRequestUsageStatsPermission,
            onRequestNotificationPermission = callbacks.onRequestNotificationPermission,
            onRequestUnrestrictedBattery = callbacks.onRequestUnrestrictedBattery,
            onRefreshPermissions = viewModel::refreshSystemPermissions,
            onTriggerScan = { viewModel.triggerLibraryScan() },
            onTriggerFullRescan = viewModel::triggerFullLibraryRescan,
            onCancelScan = viewModel::cancelLibraryScan,
            onSetScreenMode = viewModel::setScreenMode,
            onToggleScreenSwap = viewModel::toggleScreenSwap,
            onOpenDockSlotPicker = { slot ->
                val isCtrl = viewModel.uiState.value.coordinator.inputMode == InputMode.CONTROLLER
                viewModel.openAppDrawer(
                    controllerFocused = isCtrl,
                    assignDockSlot = slot,
                    showOnPrimaryTop = true
                )
            },
            onClearBottomDockSlot = { slot -> viewModel.setBottomDockSlot(slot, null) },
            onClearAllBottomDockSlots = viewModel::clearAllBottomDockSlots,
            onSetBottomDockEnabled = viewModel::setBottomDockEnabled,
            onSetAutoHideBottomDock = viewModel::setAutoHideBottomDock,
            onSetBottomDockSlotCount = viewModel::setBottomDockSlotCount,
            onSetPreferredSecondaryDisplayId = viewModel::setPreferredSecondaryDisplayId,
            onReopenSecondaryScreen = viewModel::requestReopenSecondaryScreen,
            onSetCompanionEnabled = viewModel::setCompanionEnabled,
            onSetAutoYieldDualScreenEmulators = viewModel::setAutoYieldDualScreenEmulators,
            onSetConfirmGameSwitch = viewModel::setConfirmGameSwitch,
            onSetCompanionDimOled = viewModel::setCompanionDimOled,
            onSetCompanionTelemetryBarEnabled = viewModel::setCompanionTelemetryBarEnabled,
            onSetCompanionTelemetryMetricEnabled = viewModel::setCompanionTelemetryMetricEnabled,
            onSetAutoImportLocalMedia = viewModel::setAutoImportLocalMedia,
            onSaveScraperCredentials = viewModel::saveScraperCredentials,
            onTestAndSaveSteamGridDb = viewModel::testAndSaveSteamGridDb,
            onTestAndSaveScreenScraper = viewModel::testAndSaveScreenScraper,
            onTriggerBatchScrape = viewModel::triggerBatchScrape,
            onCancelBatchScrape = viewModel::cancelBatchScrape,
            onSetPlatformDefaultEmulator = viewModel::setPlatformDefaultEmulator,
            onOpenPlatformEmulatorPicker = viewModel::openEmulatorPickerForPlatform,
            onAutoDetectEmulators = viewModel::autoDetectAndAssignEmulators,
            onAssignManualAppToPlatform = viewModel::assignManualAppToPlatform,
            onAssignManualCoreToPlatform = viewModel::assignManualCoreToPlatform,
            onResetAllPlatformEmulatorOverrides = viewModel::resetAllPlatformEmulatorOverrides,
            onRefreshInstalledApps = viewModel::refreshAndroidApps,
            onSetAppPinnedGame = viewModel::setAppPinnedGame,
            onToggleAppHidden = viewModel::toggleAppHidden,
            onCreateAppFolder = viewModel::createAppFolder,
            onRenameAppFolder = viewModel::renameAppFolder,
            onDeleteAppFolder = viewModel::deleteAppFolder,
            onSetAppInFolder = viewModel::setAppInFolder,
            onSetButtonGlyphStyle = viewModel::setButtonGlyphStyle,
            onSetButtonGlyphGeneration = viewModel::setButtonGlyphGeneration,
            onSetSwapConfirmBackButtons = viewModel::setSwapConfirmBackButtons,
            onSetHapticFeedbackEnabled = viewModel::setHapticFeedbackEnabled,
            onSetHapticVibrationStrength = viewModel::setHapticVibrationStrength,
            onSetUiSoundVolume = viewModel::setUiSoundVolume,
            onSetMusicVolume = viewModel::setMusicVolume,
            onSetHomeMusicEnabled = viewModel::setHomeMusicEnabled,
            onSetAnalogDeadzone = viewModel::setAnalogDeadzone,
            onSetDynamicAccentEnabled = viewModel::setDynamicAccentEnabled,
            onSetFixedAccentHex = viewModel::setFixedAccentHex,
            onSetShowHiddenGames = viewModel::setShowHiddenGames,
            onOpenSystemHomeSettings = viewModel::openSystemHomeSettings,
            onConnectRomm = viewModel::connectRomm,
            onDisconnectRomm = viewModel::disconnectRomm,
            onSetRommAutoScrapeAfterDownload = viewModel::setRommAutoScrapeAfterDownload,
            onLoginRa = viewModel::loginRetroAchievements,
            onLogoutRa = viewModel::logoutRetroAchievements,
            onRefreshRa = viewModel::refreshRetroAchievements,
            onRetryDownload = viewModel::retryDownload,
            onClearFinishedDownloads = viewModel::clearFinishedDownloads,
            onClearScrapeHistory = viewModel::clearScrapeHistory,
            onExportBackup = callbacks.onExportBackup,
            onImportBackup = callbacks.onImportBackup,
            onExportDiagnosticsLog = callbacks.onExportDiagnosticsLog,
            onClearDiagnosticLogs = viewModel::clearDiagnosticLogs,
            onTouchInput = viewModel::onTouchInput,
            onBeginTextEdit = viewModel::beginTextEdit,
            onEndTextEdit = viewModel::endTextEdit,
            onUpdateFocusedSettingsMeta = viewModel::setFocusedSettingsItemMeta,
            onUpdateSettingsGridPositions = viewModel::setSettingsGridPositions,
            onUpdateAsymmetricSettingsGridPositions = { positions ->
                viewModel.setSettingsGridPositions(positions, allowCrossRowColumnJump = true)
            },
            onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
            onResetAndRerunWizard = viewModel::resetAndRerunSetupWizard,
            onOpenSettingsSearch = viewModel::openSettingsSearch,
            onCloseSettingsSearch = viewModel::closeSettingsSearch,
            onSetSettingsSearchQuery = viewModel::setSettingsSearchQuery,
            onSetSettingsSearchFocusIndex = viewModel::setSettingsSearchFocusIndex,
            onMoveSettingsSearchFocus = viewModel::moveSettingsSearchFocus,
            onJumpToSettingsSearchSubcategory = viewModel::jumpToSettingsSearchSubcategory,
            onRunLibraryHealthAudit = viewModel::runLibraryHealthAudit,
            onCleanMissingRoms = viewModel::cleanMissingRomsFromAudit,
            onPurgeOrphanedArtwork = viewModel::purgeOrphanedArtworkFromAudit,
            onExportEsdeGamelists = viewModel::exportEsdeGamelistsNow,
            onExportSaveVaultZip = callbacks.onExportSaveVaultZip,
            onRestoreSaveVaultZip = callbacks.onRestoreSaveVaultZip,
            onSetSaveVaultFoldersCsv = viewModel::setSaveVaultFoldersCsv,
            onRefreshBiosReadiness = viewModel::refreshBiosReadinessNow,
            onOpenChildModeHandoff = viewModel::openChildModeHandoffSheet,
            onOpenChangeParentPin = viewModel::requestChangeParentPinModal,
            onOpenChildBatchAllowlist = { viewModel.openChildBatchAllowlistModal() },
            onOpenChildBatchAllowlistForProfile = { idx -> viewModel.openChildBatchAllowlistModal(idx) },
            onSelectChildSettingsTab = viewModel::selectChildSettingsTab,
            onStepChildSettingsTabClamped = viewModel::stepChildSettingsTabClamped,
            onOpenKidsStatsPage = viewModel::openKidsStatsPage,
            onCloseKidsStatsPage = viewModel::closeKidsStatsPage,
            onSelectKidsStatsTab = viewModel::selectKidsStatsTab,
            onStepKidsStatsTabClamped = viewModel::stepKidsStatsTabClamped,
            onExportKidsStatsExcel = callbacks.onExportKidsStatsExcel,
            onSetChildAutoMidnightResetEnabled = viewModel::setChildAutoMidnightResetEnabled,
            onResetChildProfileTimeNow = viewModel::resetChildProfileRemainingTimeNow,
            onAddChildProfileBonusMinutes = viewModel::addChildProfileBonusMinutesNow,
            onResetChildProfileStats = viewModel::resetChildProfileActivityStats,
            onUpdateChildProfileConfig = { idx, updated ->
                viewModel.updateChildProfileConfig(idx) { updated }
            },
            onSetKidMusicEnabled = viewModel::setKidMusicEnabled,
            onSetKidMusicVolume = viewModel::setKidMusicVolume,
            onAutoFillChildGamesByRating = viewModel::autoFillChildGamesByRating,
            onSetGuestModeLocked = viewModel::setGuestModeLocked,
            onSetHomeMusicSource = viewModel::setHomeMusicSource,
            onPickCustomMusicFolder = callbacks.onPickCustomMusicFolder,
            onClearCustomMusicFolder = viewModel::clearCustomMusicFolder,
            onSetLaunchZoomAnimationEnabled = viewModel::setLaunchZoomAnimationEnabled,
            onSetAmoledSaverTimeoutMinutes = viewModel::setAmoledSaverTimeoutMinutes,
            onSetNightModeDimEnabled = viewModel::setNightModeDimEnabled,
            onSetSessionBreakTimerMinutes = viewModel::setSessionBreakTimerMinutes,
            onOpenThorShortcutMap = viewModel::openThorShortcutMap,
            onOpenLibraryStatsModal = viewModel::openLibraryStatsModal
        )
    }
}

@Composable
fun SharedSettingsNavigatorContent(
    uiState: InfinityUiState,
    settingsActions: SettingsActions
) {
    SettingsCategoryNavigatorPane(
        uiState = uiState,
        actions = settingsActions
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
private fun FullScreenEmulatorPickerHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val target = uiState.coordinator.emulatorPickerTarget ?: return
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val scanResult = uiState.emulatorScanResult

    when (target) {
        is EmulatorPickerTarget.Platform -> {
            val platform = uiState.platforms
                .firstOrNull { it.platform.id == target.platformId }
                ?.platform ?: return
            val options = remember(
                platform.id,
                uiState.customEmulators,
                uiState.installedPackages,
                scanResult
            ) {
                buildGroupedEmulatorOptions(
                    platformId = platform.id,
                    customEmulators = uiState.customEmulators,
                    installedPackages = uiState.installedPackages,
                    platformDefaultId = null,
                    autoTitle = "Auto-Detect (Core → App)",
                    scanResult = scanResult
                )
            }
            EmulatorPickerScreen(
                title = platform.displayName,
                subtitle = "Core Selector & App Picker",
                options = options,
                selectedEmulatorId = platform.defaultEmulatorId,
                isControllerMode = isControllerMode,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                scanResult = scanResult,
                installedAndroidApps = uiState.androidApps,
                customEmulators = uiState.customEmulators,
                modalKey = "settings_emulator_picker",
                closeOnSelect = true,
                confirmExitToSettings = false,
                activeTextEditId = coord.activeTextEditId,
                modalActionNonce = coord.overlayModalActionNonce,
                modalLastAction = coord.overlayModalLastAction,
                onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
                onBeginTextEdit = viewModel::beginTextEdit,
                onEndTextEdit = viewModel::endTextEdit,
                onTouchInput = viewModel::onTouchInput,
                onSelect = { chosenId ->
                    viewModel.setPlatformDefaultEmulator(platform.id, chosenId)
                },
                onSelectManualCore = { corePath, coreLabel ->
                    viewModel.assignManualCoreToPlatform(platform.id, corePath, coreLabel)
                },
                onSelectManualApp = { app ->
                    viewModel.assignManualAppToPlatform(platform.id, app)
                },
                onFocusedItemChanged = { t, sub -> viewModel.setFocusedEmulatorPickerItem(t, sub) },
                onDismiss = {
                    viewModel.setFocusedEmulatorPickerItem(null, null)
                    viewModel.closeEmulatorPicker()
                },
                biosReadiness = uiState.biosReadinessByPlatform[platform.id]
            )
        }

        is EmulatorPickerTarget.Game -> {
            val game = uiState.detailGame?.takeIf { it.id == target.gameId }
                ?: uiState.allGames.firstOrNull { it.id == target.gameId }
                ?: return
            val platform = uiState.platforms
                .firstOrNull { it.platform.id == game.platformId }
                ?.platform
            val options = remember(
                game.platformId,
                platform?.defaultEmulatorId,
                uiState.customEmulators,
                uiState.installedPackages,
                scanResult
            ) {
                buildGroupedEmulatorOptions(
                    platformId = game.platformId,
                    platformDefaultId = platform?.defaultEmulatorId,
                    customEmulators = uiState.customEmulators,
                    installedPackages = uiState.installedPackages,
                    autoTitle = "Platform Default",
                    scanResult = scanResult
                )
            }
            EmulatorPickerScreen(
                title = "Emulator for ${game.title}",
                subtitle = platform?.displayName ?: game.platformId.uppercase(),
                options = options,
                selectedEmulatorId = game.emulatorOverrideId,
                isControllerMode = isControllerMode,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                scanResult = scanResult,
                installedAndroidApps = uiState.androidApps,
                customEmulators = uiState.customEmulators,
                modalKey = "detail_emulator_picker",
                activeTextEditId = coord.activeTextEditId,
                modalActionNonce = coord.overlayModalActionNonce,
                modalLastAction = coord.overlayModalLastAction,
                onSetActiveOverlayModal = viewModel::setActiveOverlayModal,
                onBeginTextEdit = viewModel::beginTextEdit,
                onEndTextEdit = viewModel::endTextEdit,
                onTouchInput = viewModel::onTouchInput,
                onSelect = { chosenId ->
                    viewModel.setGameEmulatorOverride(game.id, chosenId)
                },
                onSelectManualCore = { corePath, coreLabel ->
                    viewModel.assignManualCoreToGame(game.id, game.platformId, corePath, coreLabel)
                },
                onSelectManualApp = { app ->
                    viewModel.assignManualAppToGame(game.id, game.platformId, app)
                },
                onFocusedItemChanged = { t, sub -> viewModel.setFocusedEmulatorPickerItem(t, sub) },
                onDismiss = {
                    viewModel.setFocusedEmulatorPickerItem(null, null)
                    viewModel.closeEmulatorPicker()
                },
                biosReadiness = uiState.biosReadinessByPlatform[game.platformId]
            )
        }
    }
}
