package com.infinityfe.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.GameSwitchPromptState
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.ParentalPinPurpose
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.domain.isSmartCollectionId
import com.infinityfe.app.emulator.BiosReadinessState
import com.infinityfe.app.ui.components.AlphabetQuickJumpHostModal
import com.infinityfe.app.ui.components.AmoledBlackoutAndNightScrimOverlay
import com.infinityfe.app.ui.components.ChildBatchAllowlistHostModal
import com.infinityfe.app.ui.components.ChildModeHandoffHostModal
import com.infinityfe.app.ui.components.ChildPortalTransitionOverlay
import com.infinityfe.app.ui.components.ChildScreenTimeLockedHostOverlay
import com.infinityfe.app.ui.components.ChildScreenTimeWarningBanner
import com.infinityfe.app.ui.components.ColdBootWakeSplashOverlay
import com.infinityfe.app.ui.components.ConsoleNotificationPillOverlay
import com.infinityfe.app.ui.components.ConsoleOptionsOverlay
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.CoverZoomLaunchIgnitionOverlay
import com.infinityfe.app.ui.components.FavoriteHoldHeartOverlay
import com.infinityfe.app.ui.components.GameDetailDialog
import com.infinityfe.app.ui.components.GameDetailPowerSections
import com.infinityfe.app.ui.components.GameSwitchConfirmDialog
import com.infinityfe.app.ui.components.HiddenGamesUnhideHostModal
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.KidFriendlyLaunchErrorModal
import com.infinityfe.app.ui.components.LaunchFallbackDialog
import com.infinityfe.app.ui.components.LibraryStatsHostModal
import com.infinityfe.app.ui.components.ParentPinPadHostModal
import com.infinityfe.app.ui.components.PreLaunchPromptHostModal
import com.infinityfe.app.ui.components.QuickCollectionPickerHostModal
import com.infinityfe.app.ui.components.RommGameOptionsHostModal
import com.infinityfe.app.ui.components.ThorControllerShortcutMapHostModal
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.attachGameReferenceImageFromUri
import com.infinityfe.app.ui.viewmodel.buildPageOptions
import com.infinityfe.app.ui.viewmodel.deleteGameRomAndRecord
import com.infinityfe.app.ui.viewmodel.moveDetailGameBetweenRoots
import com.infinityfe.app.ui.viewmodel.openMatchedRaGameInAchievementsTab
import com.infinityfe.app.ui.viewmodel.removeGameReferenceImage
import com.infinityfe.app.ui.viewmodel.requestParentalPinModal
import com.infinityfe.app.ui.viewmodel.saveGameCustomMetadata
import com.infinityfe.app.ui.viewmodel.setAmoledBlackoutActive
import com.infinityfe.app.ui.viewmodel.setGameCompletionStatus
import com.infinityfe.app.ui.viewmodel.setGamePreferredDisplayTarget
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
        val missingBiosWarning = remember(detailGame.platformId, uiState.biosReadinessByPlatform) {
            uiState.biosReadinessByPlatform[detailGame.platformId]
                ?.takeIf { it.state == BiosReadinessState.MISSING }
                ?.let { readiness ->
                    val missing = readiness.missingGroupLabels.joinToString(", ")
                    if (missing.isNotBlank()) "Missing BIOS: $missing" else "Missing required BIOS"
                }
        }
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
            onToggleFavorite = { viewModel.toggleFavorite(detailGame.id) },
            onToggleHidden = { viewModel.toggleHidden(detailGame.id) },
            onUpdateNotes = { notes -> viewModel.updateNotes(detailGame.id, notes) },
            onOpenEmulatorPicker = { viewModel.openEmulatorPickerForGame(detailGame.id) },
            onOpenQuickCollectionPicker = { viewModel.openQuickCollectionPicker(detailGame.id) },
            emulatorScanResult = uiState.emulatorScanResult,
            onToggleCollection = { colId, member -> viewModel.toggleGameInCollection(colId, detailGame.id, member) },
            onCreateCollection = { name -> viewModel.createCollection(name) },
            onScrapeGame = { query -> viewModel.scrapeSingleGame(detailGame.id, query) },
            onPickCustomArtwork = { kind -> callbacks.onPickCustomArtwork(detailGame.id, kind) },
            heroScreenshotPath = uiState.detailGameplayScreenshots.firstOrNull(),
            missingBiosWarning = missingBiosWarning,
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
                    onDeleteRomAndRecord = { viewModel.deleteGameRomAndRecord(detailGame.id) },
                    onSaveCustomMetadata = { title, sortTitle, genre, year, dev, reg ->
                        viewModel.saveGameCustomMetadata(detailGame.id, title, sortTitle, genre, year, dev, reg)
                    }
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
        LaunchedEffect(uiState.telemetry, uiState.isHydrated, uiState.settings.onboardingComplete) {
            if (uiState.isHydrated && uiState.settings.onboardingComplete) {
                viewModel.onHardwareTelemetryUpdated(uiState.telemetry)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isSecondaryCompanionOnly) {
            AlphabetQuickJumpHostModal(uiState = uiState, viewModel = viewModel)
            ThorControllerShortcutMapHostModal(uiState = uiState, viewModel = viewModel)
            LibraryStatsHostModal(uiState = uiState, viewModel = viewModel)
            QuickCollectionPickerHostModal(uiState = uiState, viewModel = viewModel)
            RommGameOptionsHostModal(uiState = uiState, viewModel = viewModel)
            HiddenGamesUnhideHostModal(uiState = uiState, viewModel = viewModel)
            PreLaunchPromptHostModal(uiState = uiState, viewModel = viewModel)
            ChildModeHandoffHostModal(
                uiState = uiState,
                viewModel = viewModel,
                onRequestDefaultHomeRole = callbacks.onRequestDefaultHomeRole
            )
            ChildBatchAllowlistHostModal(uiState = uiState, viewModel = viewModel)
            CompletedDownloadDeleteConfirmHostModal(uiState = uiState, viewModel = viewModel)
            DownloadCompletionToastOverlay(
                message = uiState.coordinator.downloadCompletionToastMessage,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 52.dp)
            )
            ConsoleNotificationPillOverlay(
                banner = uiState.coordinator.consoleAlertBanner,
                onDismiss = viewModel::dismissConsoleAlert,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 14.dp)
            )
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
            nightModeDimEnabled = uiState.settings.effectiveNightModeDim || uiState.coordinator.quickNightDimEnabled,
            clockText = uiState.telemetry.clockText,
            showWakePrompt = !isSecondaryCompanionOnly,
            onWakeFromBlackout = {
                UserInteractionThrottle.markUserActivity()
                viewModel.setAmoledBlackoutActive(false)
            }
        )

        ChildPortalTransitionOverlay(
            transition = uiState.coordinator.childPortalTransition
        )

        ColdBootWakeSplashOverlay(
            visible = uiState.coordinator.isColdBootSplashVisible,
            isSecondaryCompanionOnly = isSecondaryCompanionOnly,
            onDismiss = viewModel::dismissColdBootSplash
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
            PageOptionsMenuKind.LOCAL_LIBRARY ->
                "Library Options" to "${uiState.allGamesCount} indexed games · Sort, filters, collections & scan"
            PageOptionsMenuKind.ANDROID_FOLDER ->
                "Folder Options" to (uiState.openedFolderTile?.displayName ?: "Android Apps")
            PageOptionsMenuKind.ROMM ->
                "RomM Server Options" to uiState.rommState.serverUrl.ifBlank { "Remote ROM catalog" }
            PageOptionsMenuKind.RETRO_ACHIEVEMENTS ->
                "RetroAchievements Options" to uiState.raState.username.ifBlank { "My Games & Want to Play" }
            PageOptionsMenuKind.DOWNLOADS ->
                "Downloads & Scraper Options" to "${uiState.allGamesCount} indexed ROMs · Transfers & cover art"
            PageOptionsMenuKind.SETTINGS ->
                "Settings Quick Options" to "Search settings and quick library scan"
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
private fun DownloadCompletionToastOverlay(
    message: String?,
    modifier: Modifier = Modifier
) {
    var lastMessage by remember { mutableStateOf("") }
    if (!message.isNullOrBlank()) {
        lastMessage = message
    }
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier.testTag("download_completion_toast")
    ) {
        Surface(
            color = InfinityColors.SmokedGlassTop.copy(alpha = 0.96f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Download finished",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = lastMessage,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = InfinityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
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
                shape = RoundedCornerShape(14.dp),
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
                        fontWeight = FontWeight.Bold,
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
