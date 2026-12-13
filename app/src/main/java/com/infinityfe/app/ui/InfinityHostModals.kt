package com.infinityfe.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.display.GameSwitchPromptState
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.ParentalPinPurpose
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.domain.isSmartCollectionId
import com.infinityfe.app.ui.components.AlphabetQuickJumpHostModal
import com.infinityfe.app.ui.components.AmoledBlackoutAndNightScrimOverlay
import com.infinityfe.app.ui.components.ChildBatchAllowlistHostModal
import com.infinityfe.app.ui.components.ChildModeHandoffHostModal
import com.infinityfe.app.ui.components.ChildPortalTransitionOverlay
import com.infinityfe.app.ui.components.ChildScreenTimeLockedHostOverlay
import com.infinityfe.app.ui.components.ChildScreenTimeWarningBanner
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.CoverZoomLaunchIgnitionOverlay
import com.infinityfe.app.ui.components.FavoriteHoldHeartOverlay
import com.infinityfe.app.ui.components.GameDetailDialog
import com.infinityfe.app.ui.components.GameDetailPowerSections
import com.infinityfe.app.ui.components.GameSwitchConfirmDialog
import com.infinityfe.app.ui.components.KidFriendlyLaunchErrorModal
import com.infinityfe.app.ui.components.LaunchCommandInspectorHostModal
import com.infinityfe.app.ui.components.LaunchFallbackDialog
import com.infinityfe.app.ui.components.LibraryStatsHostModal
import com.infinityfe.app.ui.components.ParentPinPadHostModal
import com.infinityfe.app.ui.components.PreLaunchPromptHostModal
import com.infinityfe.app.ui.components.StartQuickMenuHostModal
import com.infinityfe.app.ui.components.SurpriseMeRouletteHostModal
import com.infinityfe.app.ui.components.ThorControllerShortcutMapHostModal
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.requestParentalPinModal
import com.infinityfe.app.ui.viewmodel.attachGameReferenceImageFromUri
import com.infinityfe.app.ui.viewmodel.buildPageOptions
import com.infinityfe.app.ui.viewmodel.deleteGameRomAndRecord
import com.infinityfe.app.ui.viewmodel.generateMultiDiscM3u
import com.infinityfe.app.ui.viewmodel.moveDetailGameBetweenRoots
import com.infinityfe.app.ui.viewmodel.openLaunchCommandInspector
import com.infinityfe.app.ui.viewmodel.openMatchedRaGameInAchievementsTab
import com.infinityfe.app.ui.viewmodel.removeGameReferenceImage
import com.infinityfe.app.ui.viewmodel.saveGameCustomMetadata
import com.infinityfe.app.ui.viewmodel.setAmoledBlackoutActive
import com.infinityfe.app.ui.viewmodel.setGameCompletionStatus
import com.infinityfe.app.ui.viewmodel.setGamePreferredDisplayTarget
import com.infinityfe.app.ui.viewmodel.setGameRetroArchConfigPath
import com.infinityfe.app.ui.viewmodel.toggleGameChildAllowed
import kotlinx.coroutines.flow.collectLatest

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
        visible = activeGame != null && uiState.coordinator.emulatorPickerTarget == null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val detailGame = lastGame ?: return@AnimatedVisibility
        val platform = uiState.platforms.firstOrNull { it.platform.id == detailGame.platformId }?.platform
        val manualCollectionsOnly = remember(uiState.collections) {
            uiState.collections.filterNot { isSmartCollectionId(it.collection.id) }
        }
        val matchedRa = uiState.matchedRaByGameId[detailGame.id]
        GameDetailDialog(
            game = detailGame,
            platform = platform,
            collections = manualCollectionsOnly,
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
            onOpenEmulatorPicker = { viewModel.openEmulatorPickerForGame(detailGame.id) },
            emulatorScanResult = uiState.emulatorScanResult,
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
            onEndTextEdit = viewModel::endTextEdit,
            isDestructiveLocked = uiState.settings.isDestructiveActionsLocked,
            powerContent = {
                GameDetailPowerSections(
                    game = detailGame,
                    settings = uiState.settings,
                    matchedRaSummary = matchedRa,
                    raHashStatus = uiState.detailRomVerification?.raHashStatus,
                    multiDiscSiblings = uiState.detailMultiDiscSiblings,
                    gameplayScreenshots = uiState.detailGameplayScreenshots,
                    isBusyStorageOperation = uiState.isBusyStorageOperation,
                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                    activeTextEditId = uiState.coordinator.activeTextEditId,
                    onBeginTextEdit = viewModel::beginTextEdit,
                    onEndTextEdit = viewModel::endTextEdit,
                    onTouchInput = viewModel::onTouchInput,
                    onSetCompletionStatus = { st -> viewModel.setGameCompletionStatus(detailGame.id, st) },
                    onSetDisplayTarget = { target -> viewModel.setGamePreferredDisplayTarget(detailGame.id, target) },
                    onToggleChildAllowed = { profileIdx -> viewModel.toggleGameChildAllowed(detailGame.id, profileIdx) },
                    onOpenMatchedRaSet = {
                        matchedRa?.let { viewModel.openMatchedRaGameInAchievementsTab(it.gameId) }
                    },
                    onAttachReferenceImage = { uri -> viewModel.attachGameReferenceImageFromUri(detailGame.id, uri) },
                    onRemoveReferenceImage = { path -> viewModel.removeGameReferenceImage(detailGame.id, path) },
                    onMoveBetweenRoots = { viewModel.moveDetailGameBetweenRoots(detailGame.id) },
                    onGenerateM3u = { viewModel.generateMultiDiscM3u(detailGame.id) },
                    onDeleteRomAndRecord = { viewModel.deleteGameRomAndRecord(detailGame.id) },
                    onSaveCustomMetadata = { title, sortTitle, genre, year, dev, reg ->
                        viewModel.saveGameCustomMetadata(detailGame.id, title, sortTitle, genre, year, dev, reg)
                    },
                    onSaveRetroArchConfigPath = { cfg -> viewModel.setGameRetroArchConfigPath(detailGame.id, cfg) },
                    onOpenLaunchInspector = { viewModel.openLaunchCommandInspector(detailGame.id) }
                )
            }
        )
    }
}

@Composable
fun InfinityPowerOverlaysHost(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel,
    callbacks: ActivityCallbacks,
    isSecondaryCompanionOnly: Boolean = false
) {
    if (!isSecondaryCompanionOnly) {
        val timeoutMinutes = uiState.settings.amoledSaverTimeoutMinutes
        val hasActiveSession = uiState.coordinator.activeSession != null
        LaunchedEffect(timeoutMinutes, hasActiveSession, uiState.isHydrated) {
            if (!uiState.isHydrated || timeoutMinutes <= 0 || hasActiveSession) {
                if (uiState.coordinator.isAmoledBlackoutActive) {
                    viewModel.setAmoledBlackoutActive(false)
                }
                return@LaunchedEffect
            }
            val timeoutMs = timeoutMinutes * 60_000L
            UserInteractionThrottle.observeUserActive(idleTimeoutMs = timeoutMs).collectLatest { active ->
                viewModel.setAmoledBlackoutActive(!active)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isSecondaryCompanionOnly) {
            StartQuickMenuHostModal(uiState = uiState, viewModel = viewModel)
            AlphabetQuickJumpHostModal(uiState = uiState, viewModel = viewModel)
            ThorControllerShortcutMapHostModal(uiState = uiState, viewModel = viewModel)
            SurpriseMeRouletteHostModal(uiState = uiState, viewModel = viewModel)
            LibraryStatsHostModal(uiState = uiState, viewModel = viewModel)
            PreLaunchPromptHostModal(uiState = uiState, viewModel = viewModel)
            LaunchCommandInspectorHostModal(uiState = uiState, viewModel = viewModel)
            ChildModeHandoffHostModal(
                uiState = uiState,
                viewModel = viewModel,
                onRequestDefaultHomeRole = callbacks.onRequestDefaultHomeRole
            )
            ChildBatchAllowlistHostModal(uiState = uiState, viewModel = viewModel)
            CompletedDownloadDeleteConfirmHostModal(uiState = uiState, viewModel = viewModel)
            CoverZoomLaunchIgnitionOverlay(overlay = uiState.coordinator.launchIgnitionOverlay)
        }

        ChildScreenTimeWarningBanner(
            status = uiState.childPlaytimeStatus,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        )

        ChildScreenTimeLockedHostOverlay(uiState = uiState, viewModel = viewModel)

        if (!isSecondaryCompanionOnly) {
            ParentPinPadHostModal(uiState = uiState, viewModel = viewModel)
        } else if (uiState.coordinator.pinModalRequest != null) {
            ParentPinPadHostModal(uiState = uiState, viewModel = viewModel)
        }

        AmoledBlackoutAndNightScrimOverlay(
            isAmoledBlackoutActive = uiState.coordinator.isAmoledBlackoutActive,
            nightModeDimEnabled = uiState.settings.effectiveNightModeDim,
            onWakeFromBlackout = {
                UserInteractionThrottle.markUserActivity()
                viewModel.setAmoledBlackoutActive(false)
            }
        )

        ChildPortalTransitionOverlay(
            transition = uiState.coordinator.childPortalTransition
        )
    }
}

@Composable
fun GameSwitchConfirmHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val activePrompt = uiState.coordinator.gameSwitchPrompt
    var lastPrompt by remember { mutableStateOf<GameSwitchPromptState?>(null) }
    if (activePrompt != null) {
        lastPrompt = activePrompt
    }
    AnimatedVisibility(
        visible = activePrompt != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val prompt = lastPrompt ?: return@AnimatedVisibility
        GameSwitchConfirmDialog(
            prompt = prompt,
            focusIndex = uiState.coordinator.gameSwitchPromptFocusIndex,
            isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER,
            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
            onExecuteAction = viewModel::executeGameSwitchPromptAction,
            onDismiss = viewModel::dismissGameSwitchPrompt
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
        if (uiState.settings.isChildModeActive && !uiState.coordinator.kidErrorParentFixAuthorized) {
            KidFriendlyLaunchErrorModal(
                fallback = fallback,
                childProfile = uiState.settings.activeChildProfile,
                onGoBack = viewModel::dismissLaunchFallback,
                onRequestParentFix = {
                    viewModel.requestParentalPinModal(
                        purpose = ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX,
                        targetProfileIndex = uiState.settings.activeChildProfileIndex.coerceAtLeast(0)
                    )
                }
            )
        } else {
            LaunchFallbackDialog(
                fallback = fallback,
                focusIndex = uiState.coordinator.launchFallbackFocusIndex,
                isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                onExecuteAction = viewModel::executeLaunchFallbackAction,
                onDismiss = viewModel::dismissLaunchFallback
            )
        }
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
        val options = remember(
            menuKind,
            coord,
            uiState.availableRegions,
            uiState.selectedGame,
            uiState.openedFolderTile,
            uiState.rommState,
            uiState.availableRommRegions,
            uiState.raState,
            uiState.scrapeProgress.isScraping,
            uiState.allGamesCount
        ) {
            buildPageOptions(uiState, menuKind)
        }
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

@Composable
fun FavoriteHoldHeartHostOverlay(
    uiState: InfinityUiState
) {
    FavoriteHoldHeartOverlay(
        overlay = uiState.coordinator.favoriteHoldOverlay
    )
}

@Composable
private fun CompletedDownloadDeleteConfirmHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val pendingId = uiState.coordinator.pendingCompletedDownloadDeleteId
    val entry = pendingId?.let { id -> uiState.downloads.firstOrNull { it.entity.id == id } }
    AnimatedVisibility(
        visible = entry != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val dl = entry ?: return@AnimatedVisibility
        val accent = LocalAccentColor.current
        val focusIdx = uiState.coordinator.pendingCompletedDownloadDeleteFocusIndex
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(onClick = viewModel::dismissDeleteCompletedDownload),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                isHighlighted = true,
                accent = accent,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(0.88f)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Remove Completed Download?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = "${dl.entity.title} (${dl.entity.fileName}) is already saved on your device. Choose whether to keep the ROM file or delete it too.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    ConsoleOsActionButton(
                        label = "Remove from List Only (Keep ROM)",
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        accent = accent,
                        primary = focusIdx == 0,
                        onClick = { viewModel.confirmDeleteCompletedDownload(deleteLocalFile = false) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsoleOsActionButton(
                        label = "Also Delete ROM File from Storage",
                        leadingIcon = Icons.Rounded.DeleteForever,
                        accent = InfinityColors.Danger,
                        primary = focusIdx == 1,
                        onClick = { viewModel.confirmDeleteCompletedDownload(deleteLocalFile = true) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsoleOsActionButton(
                        label = "Cancel",
                        accent = InfinityColors.TextSecondary,
                        primary = focusIdx == 2,
                        onClick = viewModel::dismissDeleteCompletedDownload,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
