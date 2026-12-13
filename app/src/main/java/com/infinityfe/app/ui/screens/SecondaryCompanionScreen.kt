package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.KidWorldCanvasBackdrop
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.blurredAmbientBackdropRequest
import com.infinityfe.app.ui.components.childProfileAvatarIcon
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.components.rememberKidWorldPalette
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.delay

@Composable
fun SecondaryCompanionHost(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onToggleBlackout: () -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onEndSession: () -> Unit,
    onTogglePause: () -> Unit,
    onHeartbeat: () -> Unit,
    onOpenAppDrawer: (controllerFocused: Boolean, assignDockSlot: Int?) -> Unit,
    onCloseAppDrawer: () -> Unit,
    onAppDrawerSearchChange: (String) -> Unit,
    onSelectAppDrawerPackage: (String?) -> Unit,
    onLaunchAppSmart: (String) -> Unit,
    onSetBottomDockSlot: (slotIndex: Int, packageName: String?) -> Unit,
    onOpenAppActionMenu: (packageName: String, slotIndex: Int?) -> Unit,
    onCloseAppActionMenu: () -> Unit,
    onExecuteAppQuickAction: (AndroidAppInfo, AppQuickActionItem) -> Unit,
    modifier: Modifier = Modifier,
    onSwapBottomDockSlots: (fromSlotIndex: Int, toSlotIndex: Int) -> Unit = { _, _ -> },
    onSetBottomDockEditMode: (Boolean) -> Unit = {},
    onSelectSection: (FrontendSection) -> Unit = {},
    onOpenConsole: (String) -> Unit = {},
    onLaunchGame: (GameEntity) -> Unit = {},
    onToggleFavorite: (Long) -> Unit = {},
    onOpenDetails: (Long) -> Unit = {},
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit = {},
    onDismissStatus: () -> Unit = {},
    rommNavigatorContent: (@Composable () -> Unit)? = null,
    raNavigatorContent: (@Composable () -> Unit)? = null,
    downloadsNavigatorContent: (@Composable () -> Unit)? = null,
    settingsNavigatorContent: (@Composable () -> Unit)? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelectCompanionTab: (Int) -> Unit = {},
    onAttachReferenceImage: (Long, android.net.Uri) -> Unit = { _, _ -> },
    onDismissBreakReminder: () -> Unit = {},
    onSetOverviewShowStats: (Boolean) -> Unit = {},
    onOpenLibraryStatsModal: () -> Unit = {},
    onResumeLastGame: () -> Unit = {},
    onOpenMatchedRaSet: (Int) -> Unit = {},
    onRequestParentUnlockPin: () -> Unit = {},
    onSpinKidMysteryGame: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val coord = uiState.coordinator
    val activeSession = coord.activeSession
    val activeChildProfile = uiState.settings.activeChildProfile
    val isChildMode = activeChildProfile != null
    val inActiveCompanion = activeSession != null && !coord.secondarySuppressedForSession
    val isCompanionBlackout = inActiveCompanion && coord.isCompanionBlackout
    val isBottomDrawerVisible = coord.isAppDrawerOpen && !coord.appDrawerOnPrimaryTop && !isCompanionBlackout && !isChildMode
    val isDualMode = uiState.settings.screenMode == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL
    val dockEnabled = isDualMode && uiState.settings.bottomDockEnabled && !isChildMode
    val autoHideDock = uiState.settings.autoHideBottomDock
    val dockAlwaysOnReserved = dockEnabled && !autoHideDock && !isCompanionBlackout
    val dockAutoHideOverlay = dockEnabled && autoHideDock && !isCompanionBlackout
    var isDockRevealed by remember(autoHideDock, dockEnabled) { mutableStateOf(!autoHideDock) }
    var dockInteractionNonce by remember { mutableIntStateOf(0) }
    val keepDockOpen = !autoHideDock || coord.isBottomDockEditMode || isBottomDrawerVisible

    // Reuse shared application DeviceTelemetryMonitor and gate polling strictly on Lifecycle.State.RESUMED
    // + Dual-Screen + enabled settings: 1s while active, slows to 3s when idle > 20s, 0 wakeups when hidden/paused.
    val sharedMonitor = com.infinityfe.app.display.LocalDeviceTelemetryMonitor.current
    val hardwareMonitor = remember(sharedMonitor, context) {
        sharedMonitor ?: com.infinityfe.app.display.DeviceTelemetryMonitor(context.applicationContext)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val telemetryMask = remember(
        uiState.settings.companionTelemetryShowTemp,
        uiState.settings.companionTelemetryShowFan,
        uiState.settings.companionTelemetryShowCpu,
        uiState.settings.companionTelemetryShowGpu,
        uiState.settings.companionTelemetryShowPower,
        uiState.settings.companionTelemetryShowRam
    ) {
        com.infinityfe.app.display.CompanionTelemetryMask(
            showTemp = uiState.settings.companionTelemetryShowTemp,
            showFan = uiState.settings.companionTelemetryShowFan,
            showCpu = uiState.settings.companionTelemetryShowCpu,
            showGpu = uiState.settings.companionTelemetryShowGpu,
            showPower = uiState.settings.companionTelemetryShowPower,
            showRam = uiState.settings.companionTelemetryShowRam
        )
    }
    val shouldPollTelemetry = isDualMode &&
        !isCompanionBlackout &&
        uiState.settings.companionTelemetryBarEnabled &&
        telemetryMask.hasAnyEnabled
    var hardwareTelemetry by remember {
        mutableStateOf(com.infinityfe.app.display.CompanionHardwareTelemetry())
    }
    LaunchedEffect(shouldPollTelemetry, telemetryMask, lifecycleOwner) {
        if (!shouldPollTelemetry) {
            hardwareTelemetry = com.infinityfe.app.display.CompanionHardwareTelemetry()
        } else {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                hardwareMonitor.observeCompanionHardwareStrip(
                    activeIntervalMs = com.infinityfe.app.display.ACTIVE_COMPANION_TELEMETRY_INTERVAL_MS,
                    idleIntervalMs = com.infinityfe.app.display.IDLE_COMPANION_TELEMETRY_INTERVAL_MS,
                    mask = telemetryMask
                ).collect { sample ->
                    hardwareTelemetry = sample
                }
            }
        }
    }

    LaunchedEffect(autoHideDock, dockEnabled, isDockRevealed, dockInteractionNonce, keepDockOpen) {
        if (dockEnabled && autoHideDock && isDockRevealed && !keepDockOpen) {
            delay(4000L)
            isDockRevealed = false
        }
    }

    val renderBottomDock: @Composable (Modifier) -> Unit = { dockModifier ->
        SecondaryBottomDock(
            dockPackages = uiState.settings.bottomDockPackages,
            slotCount = uiState.settings.bottomDockSlotCount,
            installedApps = uiState.androidApps,
            isDrawerOpen = isBottomDrawerVisible,
            isDualScreenActive = uiState.isDualScreenActive,
            isEditMode = !isChildMode && coord.isBottomDockEditMode,
            onEnterEditMode = { if (!isChildMode) onSetBottomDockEditMode(true) },
            onExitEditMode = { onSetBottomDockEditMode(false) },
            onClearDockSlot = { slot -> if (!isChildMode) onSetBottomDockSlot(slot, null) },
            onSwapDockSlots = { a, b -> if (!isChildMode) onSwapBottomDockSlots(a, b) },
            onDockInteraction = { dockInteractionNonce++ },
            onHideDock = if (autoHideDock) { { isDockRevealed = false } } else null,
            onToggleAppDrawer = {
                if (isBottomDrawerVisible) {
                    onCloseAppDrawer()
                } else {
                    onOpenAppDrawer(false, null)
                }
            },
            onOpenAppDrawerSwipeUp = { onOpenAppDrawer(false, null) },
            onLaunchAppSmart = onLaunchAppSmart,
            onOpenDockSlotAssign = { slot -> if (!isChildMode) onOpenAppDrawer(false, slot) },
            onOpenAppActionMenu = { pkg, slot -> if (!isChildMode) onOpenAppActionMenu(pkg, slot) },
            modifier = dockModifier
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isCompanionBlackout) {
                    Modifier.background(InfinityColors.OledBlack)
                } else {
                    Modifier.neonAmbientBackdrop(accent)
                }
            )
    ) {
        // 1. Dedicated enlarged Hardware Telemetry Bar at top of Display 1 (never overlaps cards)
        if (shouldPollTelemetry && hardwareTelemetry.hasAnyReadableMetric) {
            com.infinityfe.app.ui.components.CompanionHardwareTelemetryBar(
                telemetry = hardwareTelemetry,
                accent = accent
            )
        }

        // 2. Primary Companion stage (fills remaining space above reserved Always-On Dock)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = inActiveCompanion,
                    transitionSpec = { ConsoleMotion.crossfadeTransition() },
                    modifier = Modifier.fillMaxSize(),
                    label = "companionActiveSessionSwitch"
                ) { isCompanionMode ->
                    if (isCompanionMode && activeSession != null) {
                        val sessionGame = remember(activeSession.gameId, uiState.allGames) {
                            uiState.allGames.firstOrNull { it.id == activeSession.gameId }
                        }
                        val plannedRaIds = remember(uiState.raState.plannedAchievements) {
                            uiState.raState.plannedAchievements.map { it.achievementId }.toSet()
                        }
                        InGameCompanionScreen(
                            session = activeSession,
                            telemetry = uiState.telemetry,
                            isBlackout = coord.isCompanionBlackout,
                            inputMode = coord.inputMode,
                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                            onToggleBlackout = onToggleBlackout,
                            onSaveNotes = onSaveNotes,
                            onEndSession = onEndSession,
                            onTogglePause = onTogglePause,
                            onHeartbeat = onHeartbeat,
                            activeTextEditId = coord.activeTextEditId,
                            onBeginTextEdit = onBeginTextEdit,
                            onEndTextEdit = onEndTextEdit,
                            onTouchInput = onTouchInput,
                            tabIndex = coord.inGameCompanionTabIndex,
                            onSelectTab = onSelectCompanionTab,
                            raDetail = uiState.activeSessionRaDetail,
                            plannedAchievementIds = plannedRaIds,
                            referenceImagePathsRaw = sessionGame?.referenceImagePathsCsv,
                            matchedScreenshots = if (uiState.detailGame?.id == activeSession.gameId) uiState.detailGameplayScreenshots else emptyList(),
                            onAttachReferenceImage = { uri -> onAttachReferenceImage(activeSession.gameId, uri) },
                            sessionBreakReminderVisible = coord.sessionBreakReminderVisible,
                            onDismissBreakReminder = onDismissBreakReminder,
                            activeChildProfile = activeChildProfile,
                            childPlaytimeStatus = uiState.childPlaytimeStatus,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        SecondaryPageCompanionContent(
                            uiState = uiState,
                            onOpenConsole = onOpenConsole,
                            onLaunchGame = onLaunchGame,
                            onToggleFavorite = onToggleFavorite,
                            onOpenDetails = onOpenDetails,
                            onLaunchAndroidApp = onLaunchAndroidApp,
                            onSetOverviewShowStats = onSetOverviewShowStats,
                            onOpenLibraryStatsModal = onOpenLibraryStatsModal,
                            onResumeLastGame = onResumeLastGame,
                            onOpenMatchedRaSet = onOpenMatchedRaSet,
                            onRequestParentUnlockPin = onRequestParentUnlockPin,
                            onSpinKidMysteryGame = onSpinKidMysteryGame,
                            rommNavigatorContent = rommNavigatorContent,
                            raNavigatorContent = raNavigatorContent,
                            downloadsNavigatorContent = downloadsNavigatorContent,
                            settingsNavigatorContent = settingsNavigatorContent
                        )
                    }
                }

                if (coord.isBottomDockEditMode && !isCompanionBlackout) {
                    val currentExitEdit by rememberUpdatedState(onSetBottomDockEditMode)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .pointerInput(Unit) {
                                detectTapGestures { currentExitEdit(false) }
                            }
                    )
                }
            }

            // Top overlay: 2.5dp Y-hold screen-swap progress bar
            androidx.compose.animation.AnimatedVisibility(
                visible = !inActiveCompanion && coord.yHoldProgress > 0.01f,
                enter = fadeIn(tween(80)),
                exit = fadeOut(tween(80)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(2.5f)
            ) {
                LinearProgressIndicator(
                    progress = { coord.yHoldProgress.coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = InfinityColors.HairlineBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isBottomDrawerVisible,
                enter = ConsoleMotion.sheetSlideEnterTransition(),
                exit = ConsoleMotion.sheetSlideExitTransition(),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1.5f)
            ) {
                AppDrawerSheetContent(
                    uiState = uiState,
                    gridColumns = 4,
                    onSearchQueryChange = onAppDrawerSearchChange,
                    onSelectPackage = onSelectAppDrawerPackage,
                    onLaunchAppSmart = onLaunchAppSmart,
                    onAssignDockSlot = onSetBottomDockSlot,
                    onOpenAppActionMenu = onOpenAppActionMenu,
                    onCloseDrawer = onCloseAppDrawer,
                    onBeginTextEdit = onBeginTextEdit,
                    onEndTextEdit = onEndTextEdit,
                    onTouchInput = onTouchInput,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Overlay Dock ONLY when Dual-Screen + Dock Enabled + Auto-Hide is ON
            if (dockAutoHideOverlay) {
                val showOverlayDock = isDockRevealed || coord.isBottomDockEditMode || isBottomDrawerVisible
                androidx.compose.animation.AnimatedVisibility(
                    visible = showOverlayDock,
                    enter = slideInVertically { it } + fadeIn(tween(150)),
                    exit = slideOutVertically { it } + fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(2f)
                ) {
                    renderBottomDock(Modifier)
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !showOverlayDock,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(100)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .zIndex(2f)
                ) {
                    var revealDrag by remember { mutableFloatStateOf(0f) }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.ObsidianElevated.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                isDockRevealed = true
                                dockInteractionNonce++
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { revealDrag = 0f },
                                    onVerticalDrag = { _, dy ->
                                        revealDrag += dy
                                        if (revealDrag < -18f) {
                                            revealDrag = 0f
                                            isDockRevealed = true
                                            dockInteractionNonce++
                                        }
                                    }
                                )
                            }
                            .testTag("dock_reveal_handle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Show Bottom Dock",
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Dock",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                }
            }

            // Dual-Screen + Bottom Dock OFF: small corner Apps button only
            if (isDualMode && !dockEnabled && !isCompanionBlackout && !isBottomDrawerVisible) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.ObsidianElevated.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(999.dp))
                        .focusProperties { canFocus = false }
                        .clickable { onOpenAppDrawer(false, null) }
                        .testTag("companion_corner_apps_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Open Apps",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Apps",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }

            val actionMenuPkg = coord.appDrawerActionMenuPackage
            val currentActionApp = if (!isCompanionBlackout && !coord.appDrawerOnPrimaryTop && actionMenuPkg != null) {
                uiState.androidApps.firstOrNull { it.packageName == actionMenuPkg }
            } else null
            var lastActionApp by remember { mutableStateOf<AndroidAppInfo?>(null) }
            if (currentActionApp != null) {
                lastActionApp = currentActionApp
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = currentActionApp != null,
                enter = ConsoleMotion.backdropEnterTransition(),
                exit = ConsoleMotion.backdropExitTransition(),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3f)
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
                        onExecuteAction = onExecuteAppQuickAction,
                        onSetDockSlot = onSetBottomDockSlot,
                        onDismiss = onCloseAppActionMenu
                    )
                }
            }
        }

        // 3. Dedicated Reserved Bottom Dock ONLY when Dual-Screen + Dock Enabled + Always On (zero overlap!)
        if (dockAlwaysOnReserved) {
            renderBottomDock(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SecondaryPageCompanionContent(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    onSetOverviewShowStats: (Boolean) -> Unit,
    onOpenLibraryStatsModal: () -> Unit,
    onResumeLastGame: () -> Unit,
    onOpenMatchedRaSet: (Int) -> Unit,
    onRequestParentUnlockPin: () -> Unit,
    onSpinKidMysteryGame: () -> Unit,
    rommNavigatorContent: (@Composable () -> Unit)?,
    raNavigatorContent: (@Composable () -> Unit)?,
    downloadsNavigatorContent: (@Composable () -> Unit)?,
    settingsNavigatorContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val activeChildProfile = uiState.settings.activeChildProfile
    if (activeChildProfile != null) {
        KidCompanionDeck(
            uiState = uiState,
            childProfile = activeChildProfile,
            onOpenConsole = onOpenConsole,
            onLaunchGame = onLaunchGame,
            onToggleFavorite = onToggleFavorite,
            onLaunchAndroidApp = onLaunchAndroidApp,
            onRequestParentUnlockPin = onRequestParentUnlockPin,
            onSpinKidMysteryGame = onSpinKidMysteryGame,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    val coord = uiState.coordinator

    AnimatedContent(
        targetState = coord.activeSection,
        transitionSpec = {
            ConsoleMotion.directionalPageTransition(
                forward = targetState.ordinal >= initialState.ordinal
            )
        },
        modifier = modifier.fillMaxSize(),
        label = "companionPageSectionTransition"
    ) { section ->
        when (section) {
            FrontendSection.LOCAL_LIBRARY -> {
                val isAtConsoleCarousel = coord.openedConsoleId == null
                val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                    parseCustomFolderId(coord.openedConsoleId) != null
                val localModeKey = when {
                    isAtConsoleCarousel -> 0
                    isAndroidOrCustomFolderOpen -> 1
                    uiState.selectedGame != null -> 2
                    else -> 0
                }
                AnimatedContent(
                    targetState = localModeKey,
                    transitionSpec = { ConsoleMotion.crossfadeTransition() },
                    modifier = Modifier.fillMaxSize(),
                    label = "companionLocalModeTransition"
                ) { mode ->
                    when (mode) {
                        1 -> CompanionAndroidFolderOverview(
                            uiState = uiState,
                            onLaunchAndroidApp = onLaunchAndroidApp,
                            modifier = Modifier.fillMaxSize()
                        )
                        2 -> {
                            val game = uiState.selectedGame
                            if (game != null) {
                                CompanionLocalGameShowcase(
                                    game = game,
                                    uiState = uiState,
                                    onLaunchGame = onLaunchGame,
                                    onOpenMatchedRaSet = onOpenMatchedRaSet,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CompanionConsoleOverview(
                                    uiState = uiState,
                                    onOpenConsole = onOpenConsole,
                                    onOpenDetails = onOpenDetails,
                                    onSetOverviewShowStats = onSetOverviewShowStats,
                                    onOpenLibraryStatsModal = onOpenLibraryStatsModal,
                                    onResumeLastGame = onResumeLastGame,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> CompanionConsoleOverview(
                            uiState = uiState,
                            onOpenConsole = onOpenConsole,
                            onOpenDetails = onOpenDetails,
                            onSetOverviewShowStats = onSetOverviewShowStats,
                            onOpenLibraryStatsModal = onOpenLibraryStatsModal,
                            onResumeLastGame = onResumeLastGame,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            FrontendSection.ROMM_SERVER -> {
                if (rommNavigatorContent != null) {
                    Box(modifier = Modifier.fillMaxSize()) { rommNavigatorContent() }
                } else {
                    CompanionRommOverview(uiState = uiState, modifier = Modifier.fillMaxSize())
                }
            }
            FrontendSection.RETRO_ACHIEVEMENTS -> {
                if (raNavigatorContent != null) {
                    Box(modifier = Modifier.fillMaxSize()) { raNavigatorContent() }
                } else {
                    CompanionRaOverview(uiState = uiState, modifier = Modifier.fillMaxSize())
                }
            }
            FrontendSection.DOWNLOADS -> {
                if (downloadsNavigatorContent != null) {
                    Box(modifier = Modifier.fillMaxSize()) { downloadsNavigatorContent() }
                } else {
                    CompanionDownloadsOverview(uiState = uiState, modifier = Modifier.fillMaxSize())
                }
            }
            FrontendSection.SETTINGS -> {
                if (settingsNavigatorContent != null) {
                    Box(modifier = Modifier.fillMaxSize()) { settingsNavigatorContent() }
                } else {
                    SettingsTopShowcasePane(uiState = uiState, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun KidCompanionDeck(
    uiState: InfinityUiState,
    childProfile: com.infinityfe.app.data.prefs.ChildProfileConfig,
    onOpenConsole: (String) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    onRequestParentUnlockPin: () -> Unit,
    onSpinKidMysteryGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val usesKidWorld = childProfile.usesKidOsChrome
    val palette = rememberKidWorldPalette(
        world = childProfile.resolvedKidWorld,
        profileAccentHex = childProfile.accentHex
    )
    val childAccent = palette.primaryAccent
    val coord = uiState.coordinator
    val approvedApps = remember(uiState.androidApps) {
        uiState.androidApps.filter { !it.isHidden }
    }
    val selectedGame = when {
        usesKidWorld && coord.kidShelfTab == KidShelfTab.APPS -> null
        usesKidWorld -> uiState.selectedGame ?: uiState.displayedGames.firstOrNull()
        coord.openedConsoleId == null -> null
        coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(coord.openedConsoleId) != null -> null
        else -> uiState.selectedGame
    }
    val selectedApp = when {
        usesKidWorld && coord.kidShelfTab == KidShelfTab.APPS -> {
            approvedApps.getOrNull(coord.kidSelectedAppIndex) ?: approvedApps.firstOrNull()
        }
        !usesKidWorld && (coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(coord.openedConsoleId) != null) -> {
            uiState.currentAndroidFolderApps.firstOrNull { it.packageName == coord.selectedAndroidAppPackage }
                ?: uiState.currentAndroidFolderApps.firstOrNull()
        }
        else -> null
    }
    val highlightedConsole = uiState.highlightedConsole

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
            .testTag("kid_companion_deck")
    ) {
        if (usesKidWorld) {
            KidWorldCanvasBackdrop(world = childProfile.resolvedKidWorld, palette = palette)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Kid Profile Avatar + Time Remaining + Parent PIN Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (usesKidWorld) palette.surfaceTop.copy(alpha = 0.92f) else InfinityColors.ObsidianElevated,
                    border = BorderStroke(1.5.dp, childAccent.copy(alpha = 0.72f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = childProfileAvatarIcon(childProfile.resolvedIcon),
                            contentDescription = null,
                            tint = childAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${childProfile.name} • ${uiState.childPlaytimeStatus?.formattedRemaining() ?: "Free Play"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.ObsidianElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onRequestParentUnlockPin() }
                        .testTag("kid_companion_parent_unlock")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Parent Unlock",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Parent PIN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }

            // 2. Brightness (Lockable) + Safe Volume Strip
            CompanionQuickControlsAndMediaStrip(
                activeChildProfile = childProfile,
                showMediaButtons = false,
                compact = true
            )

            // 3. Giant Kid Play & Star Stage Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (usesKidWorld) palette.surfaceTop.copy(alpha = 0.90f) else InfinityColors.GlassSurfaceTop,
                border = BorderStroke(2.dp, childAccent.copy(alpha = 0.62f)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    when {
                        selectedGame != null -> {
                            val isFav = selectedGame.isFavorite
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val artReq = remember(context, selectedGame.coverArtPath, selectedGame.screenshotPath) {
                                    artworkImageRequest(context, selectedGame.coverArtPath ?: selectedGame.screenshotPath, 340, 440)
                                }
                                if (artReq != null) {
                                    AsyncImage(
                                        model = artReq,
                                        contentDescription = selectedGame.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .aspectRatio(0.78f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(2.dp, childAccent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .aspectRatio(0.78f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(childAccent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = childAccent,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = selectedGame.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Giant Bouncy PLAY! Button
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.playGreen,
                                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.72f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { onLaunchGame(selectedGame) }
                                            .testTag("kid_companion_play_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color(0xFF031910),
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "PLAY!",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF031910)
                                            )
                                        }
                                    }
                                    // Giant Gold Star Favorite Toggle Button
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isFav) palette.starGold else palette.surfaceBottom.copy(alpha = 0.85f),
                                        border = BorderStroke(2.dp, palette.starGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onToggleFavorite(selectedGame.id) }
                                            .testTag("kid_companion_favorite_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = null,
                                                tint = if (isFav) Color(0xFF1A1100) else palette.starGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (isFav) "STARRED!" else "ADD STAR",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isFav) Color(0xFF1A1100) else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        selectedApp != null -> {
                            val iconBitmap = rememberAppIconBitmap(selectedApp.packageName, selectedApp.icon)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = selectedApp.label,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    text = selectedApp.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.playGreen,
                                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.72f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onLaunchAndroidApp(selectedApp) }
                                        .testTag("kid_companion_open_app_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = Color(0xFF031910),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "OPEN APP!",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF031910)
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = highlightedConsole?.displayName ?: "Pick a Game Above!",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(10.dp))
                                if (!usesKidWorld && highlightedConsole != null) {
                                    ConsoleOsActionButton(
                                        label = "OPEN ${highlightedConsole.shortName}",
                                        leadingIcon = Icons.Rounded.PlayArrow,
                                        accent = childAccent,
                                        primary = true,
                                        onClick = { onOpenConsole(highlightedConsole.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Tappable Approved Kid App Bubbles + Mystery Spin Bubble (Kid OS Mode)
            if (usesKidWorld && (approvedApps.isNotEmpty() || uiState.allGames.size > 1)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("kid_companion_bubbles_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.allGames.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.starGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, palette.starGold.copy(alpha = 0.80f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSpinKidMysteryGame() }
                                .testTag("kid_companion_mystery_bubble")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = "Mystery Game",
                                    tint = palette.starGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mystery!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    approvedApps.take(8).forEach { app ->
                        val iconBitmap = rememberAppIconBitmap(app.packageName, app.icon)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceTop.copy(alpha = 0.88f),
                            border = BorderStroke(1.5.dp, palette.secondaryAccent.copy(alpha = 0.50f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onLaunchAndroidApp(app) }
                                .testTag("kid_companion_app_bubble_${app.packageName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = palette.secondaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionLocalGameShowcase(
    game: GameEntity,
    uiState: InfinityUiState,
    modifier: Modifier = Modifier,
    onLaunchGame: (GameEntity) -> Unit = {},
    onOpenMatchedRaSet: (Int) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val platform = uiState.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: uiState.selectedPlatform
    val platAccent = platform?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent

    val mediaGallery = remember(game.id, game.coverArtPath, game.screenshotPath, game.heroArtPath) {
        listOfNotNull(
            game.coverArtPath?.takeIf { it.isNotBlank() }?.let { "Cover" to it },
            game.screenshotPath?.takeIf { it.isNotBlank() }?.let { "Screenshot" to it },
            game.heroArtPath?.takeIf { it.isNotBlank() }?.let { "Fanart" to it }
        )
    }
    var mediaIndex by remember(game.id) { mutableIntStateOf(0) }
    val activeMedia = mediaGallery.getOrNull(mediaIndex % mediaGallery.size.coerceAtLeast(1))

    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgPath = game.heroArtPath ?: game.screenshotPath ?: game.coverArtPath
        val bgRequest = remember(context, bgPath) {
            blurredAmbientBackdropRequest(context, bgPath)
        }
        if (bgRequest != null) {
            AsyncImage(
                model = bgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            InfinityColors.ObsidianBase.copy(alpha = 0.64f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.88f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val companionMetrics = LocalThorDisplayMetrics.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (companionMetrics.heightDp < 380) 118.dp else 138.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.5.dp, platAccent.copy(alpha = 0.58f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f)
                        .clip(RoundedCornerShape(12.dp))
                        .focusProperties { canFocus = false }
                        .clickable(enabled = mediaGallery.size > 1) {
                            mediaIndex = (mediaIndex + 1) % mediaGallery.size
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = activeMedia,
                            transitionSpec = { ConsoleMotion.crossfadeTransition() },
                            modifier = Modifier.fillMaxSize(),
                            label = "companionArtworkCycle"
                        ) { media ->
                            val artRequest = remember(context, media?.second) {
                                artworkImageRequest(context, media?.second, 320, 420)
                            }
                            if (artRequest != null) {
                                AsyncImage(
                                    model = artRequest,
                                    contentDescription = game.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = platform?.shortName ?: game.platformId.uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = platAccent
                                    )
                                }
                            }
                        }
                        if (mediaGallery.size > 1 && activeMedia != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = "${activeMedia.first} ${(mediaIndex % mediaGallery.size) + 1}/${mediaGallery.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompanionBadge(
                            text = platform?.shortName ?: game.platformId.uppercase(),
                            color = platAccent,
                            filled = true
                        )
                        game.region?.takeIf { it.isNotBlank() }?.let { region ->
                            CompanionBadge(text = region, color = InfinityColors.TextSecondary)
                        }
                        if (game.isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Favorite",
                                tint = InfinityColors.Danger,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    val logoModel = artworkModel(game.logoPath)
                    if (logoModel != null) {
                        AsyncImage(
                            model = logoModel,
                            contentDescription = game.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(42.dp)
                                .fillMaxWidth(0.92f)
                        )
                    } else {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val coreInfo = listOfNotNull(
                        game.developer?.takeIf { it.isNotBlank() },
                        game.releaseDate?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (coreInfo.isNotBlank()) {
                        Text(
                            text = coreInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val matchedRa = uiState.matchedRaByGameId[game.id]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConsoleOsActionButton(
                            label = "Play",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            accent = platAccent,
                            primary = true,
                            compact = true,
                            onClick = { onLaunchGame(game) }
                        )
                        if (matchedRa != null && matchedRa.maxPossible > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = InfinityColors.TrophyGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, InfinityColors.TrophyGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onOpenMatchedRaSet(matchedRa.gameId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = InfinityColors.TrophyGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${matchedRa.bestEarnedCount}/${matchedRa.maxPossible}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TrophyGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            InfinityCard(
                accent = platAccent,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .focusProperties { canFocus = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .focusProperties { canFocus = false }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!game.synopsis.isNullOrBlank()) {
                        Text(
                            text = game.synopsis,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = InfinityColors.TextPrimary.copy(alpha = 0.90f)
                        )
                    } else {
                        Text(
                            text = "No summary saved yet. Open game details on the top screen to fetch cover art and description.",
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = InfinityColors.TextMuted
                        )
                    }
                    if (game.notes.isNotBlank()) {
                        Text(
                            text = "NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = game.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompanionBadge(
    text: String,
    color: Color,
    filled: Boolean = false
) {
    InfinityPillBadge(
        text = text,
        accent = color,
        filled = filled,
        compact = true
    )
}
