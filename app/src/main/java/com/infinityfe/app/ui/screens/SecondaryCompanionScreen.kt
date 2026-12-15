package com.infinityfe.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.BiosReadinessState
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.CompanionHardwareTelemetryBar
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.KidWorldCanvasBackdrop
import com.infinityfe.app.ui.components.LEFT_DRAWER_ALL_APPS_INDEX
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.blurredAmbientBackdropRequest
import com.infinityfe.app.ui.components.childProfileAvatarIcon
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.components.rememberKidWorldPalette
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.delay

@Composable
fun SecondaryCompanionHost(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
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
    onOpenConsole: (String) -> Unit = {},
    onSelectGame: (Long) -> Unit = {},
    onLaunchGame: (GameEntity) -> Unit = {},
    onToggleFavorite: (Long) -> Unit = {},
    onOpenDetails: (Long) -> Unit = {},
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit = {},
    rommNavigatorContent: (@Composable () -> Unit)? = null,
    raNavigatorContent: (@Composable () -> Unit)? = null,
    downloadsNavigatorContent: (@Composable () -> Unit)? = null,
    settingsNavigatorContent: (@Composable () -> Unit)? = null,
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelectCompanionTab: (Int) -> Unit = {},
    onAttachReferenceImage: (Long, android.net.Uri) -> Unit = { _, _ -> },
    onPickWalkthroughGuide: (Long, android.net.Uri) -> Unit = { _, _ -> },
    onClearWalkthroughGuide: (Long) -> Unit = {},
    onUpdateWalkthroughScroll: (Long, Int) -> Unit = { _, _ -> },
    onOpenMatchedRaSet: (Int) -> Unit = {},
    onRequestParentUnlockPin: () -> Unit = {},
    onSpinKidMysteryGame: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val context = LocalContext.current
    val coord = uiState.coordinator
    val activeSession = coord.activeSession
    val activeChildProfile = uiState.settings.activeChildProfile
    val isChildMode = activeChildProfile != null
    val inActiveCompanion = activeSession != null && !coord.secondarySuppressedForSession
    val isBottomDrawerVisible = coord.isAppDrawerOpen && !coord.appDrawerOnPrimaryTop && !isChildMode
    val isDualMode = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val dockEnabled = isDualMode && uiState.settings.bottomDockEnabled && !isChildMode
    val autoHideDock = uiState.settings.autoHideBottomDock
    val dockAlwaysOnReserved = dockEnabled && !autoHideDock && !isBottomDrawerVisible
    val dockAutoHideOverlay = dockEnabled && autoHideDock && !isBottomDrawerVisible
    var isDockRevealed by remember(autoHideDock, dockEnabled) { mutableStateOf(!autoHideDock) }
    var dockInteractionNonce by remember { mutableIntStateOf(0) }
    val keepDockOpen = !autoHideDock || coord.isBottomDockEditMode

    // Reuse shared application DeviceTelemetryMonitor and gate polling strictly on Lifecycle.State.RESUMED
    // + Dual-Screen + master toggle: 2.5s while active, slows to 4.0s when idle.
    val sharedMonitor = com.infinityfe.app.display.LocalDeviceTelemetryMonitor.current
    val hardwareMonitor = remember(sharedMonitor, context) {
        sharedMonitor ?: com.infinityfe.app.display.DeviceTelemetryMonitor(context.applicationContext)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val telemetryMask = remember { com.infinityfe.app.display.CompanionTelemetryMask() }
    val shouldPollTelemetry = isDualMode && uiState.settings.companionTelemetryBarEnabled
    var hardwareTelemetry by remember {
        mutableStateOf(com.infinityfe.app.display.CompanionHardwareTelemetry())
    }
    LaunchedEffect(shouldPollTelemetry, lifecycleOwner) {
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
            modifier = dockModifier
        )
    }

    val actionMenuPkg = coord.appDrawerActionMenuPackage
    val currentActionApp = if (!coord.appDrawerOnPrimaryTop && actionMenuPkg != null) {
        uiState.androidApps.firstOrNull { it.packageName == actionMenuPkg }
    } else null
    var lastActionApp by remember { mutableStateOf<AndroidAppInfo?>(null) }
    if (currentActionApp != null) {
        lastActionApp = currentActionApp
    }

    BackHandler(enabled = isBottomDrawerVisible || currentActionApp != null) {
        if (currentActionApp != null) {
            onCloseAppActionMenu()
        } else {
            onCloseAppDrawer()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Flush Borderless Top Hardware Telemetry Ribbon (covered when full-screen App Drawer opens)
            if (shouldPollTelemetry && hardwareTelemetry.hasAnyReadableMetric) {
                CompanionHardwareTelemetryBar(
                    telemetry = hardwareTelemetry,
                    accent = accent
                )
            }

            // 2. Primary Companion Canvas Stage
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
                            val sessionGuide = uiState.settings.walkthroughGuides[activeSession.gameId]
                            InGameCompanionScreen(
                                session = activeSession,
                                telemetry = uiState.telemetry,
                                inputMode = coord.inputMode,
                                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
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
                                walkthroughGuide = sessionGuide,
                                onPickWalkthroughGuide = { uri -> onPickWalkthroughGuide(activeSession.gameId, uri) },
                                onClearWalkthroughGuide = { onClearWalkthroughGuide(activeSession.gameId) },
                                onUpdateWalkthroughScroll = { idx -> onUpdateWalkthroughScroll(activeSession.gameId, idx) },
                                activeChildProfile = activeChildProfile,
                                childPlaytimeStatus = uiState.childPlaytimeStatus,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            SecondaryPageCompanionContent(
                                uiState = uiState,
                                resolvedEmulator = resolvedEmulator,
                                onOpenConsole = onOpenConsole,
                                onSelectGame = onSelectGame,
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite,
                                onOpenDetails = onOpenDetails,
                                onLaunchAndroidApp = onLaunchAndroidApp,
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

                    if (coord.isBottomDockEditMode) {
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

                // Auto-Hide Floating Capsule Dock & Slim Frosted Reveal Handle
                if (dockAutoHideOverlay) {
                    val showOverlayDock = isDockRevealed || coord.isBottomDockEditMode
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOverlayDock,
                        enter = slideInVertically(animationSpec = ConsoleMotion.IntOffsetSpring) { it } +
                            fadeIn(tween(180, easing = ConsoleMotion.GentleEase)),
                        exit = slideOutVertically(animationSpec = tween(180, easing = ConsoleMotion.EmphasizedEase)) { it } +
                            fadeOut(tween(150, easing = ConsoleMotion.GentleEase)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(2f)
                    ) {
                        renderBottomDock(Modifier)
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !showOverlayDock,
                        enter = fadeIn(tween(180, easing = ConsoleMotion.GentleEase)),
                        exit = fadeOut(tween(130, easing = ConsoleMotion.GentleEase)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 5.dp)
                            .zIndex(2f)
                    ) {
                        var revealDrag by remember { mutableFloatStateOf(0f) }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InfinityColors.SmokedGlassTop.copy(alpha = 0.86f),
                            border = BorderStroke(0.9.dp, accent.copy(alpha = 0.38f)),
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(listOf(accent, secondaryAccent))
                                        )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Show Bottom Dock",
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                // Dual-Screen + Bottom Dock OFF: minimal frosted corner Apps icon pill
                if (isDualMode && !dockEnabled && !isBottomDrawerVisible && !isChildMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.SmokedGlassTop.copy(alpha = 0.88f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 12.dp, bottom = 10.dp)
                            .zIndex(2f)
                            .clip(RoundedCornerShape(999.dp))
                            .focusProperties { canFocus = false }
                            .clickable { onOpenAppDrawer(false, null) }
                            .testTag("companion_corner_apps_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // 3. Dedicated Always-On Floating Capsule Dock (when Auto-Hide is OFF)
            if (dockAlwaysOnReserved) {
                renderBottomDock(Modifier.fillMaxWidth())
            }
        }

        // 4. Flush 100% Full-Screen Bottom App Drawer
        AnimatedVisibility(
            visible = isBottomDrawerVisible,
            enter = ConsoleMotion.sheetSlideEnterTransition(),
            exit = ConsoleMotion.sheetSlideExitTransition(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(4f)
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

        // 5. Long-press App Quick Action Menu
        AnimatedVisibility(
            visible = currentActionApp != null,
            enter = ConsoleMotion.backdropEnterTransition(),
            exit = ConsoleMotion.backdropExitTransition(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(5f)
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
}

@Composable
private fun SecondaryPageCompanionContent(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onOpenConsole: (String) -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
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

    if (coord.isPageDrawerOpen) {
        CompanionPageDrawerPreviewCard(
            focusIndex = coord.pageDrawerFocusIndex,
            uiState = uiState,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    AnimatedContent(
        targetState = coord.activeSection,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        modifier = modifier.fillMaxSize(),
        label = "companionPageSectionTransition"
    ) { section ->
        when (section) {
            FrontendSection.LOCAL_LIBRARY -> {
                val isAtConsoleCarousel = coord.openedConsoleId == null
                val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                    parseCustomFolderId(coord.openedConsoleId) != null
                val localModeKey = when {
                    uiState.detailGame != null -> 3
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
                        3 -> {
                            val detailGame = uiState.detailGame
                            if (detailGame != null) {
                                CompanionGameDetailInspector(
                                    game = detailGame,
                                    uiState = uiState,
                                    resolvedEmulator = resolvedEmulator,
                                    onToggleFavorite = onToggleFavorite,
                                    onOpenMatchedRaSet = onOpenMatchedRaSet,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        1 -> CompanionAndroidFolderOverview(
                            uiState = uiState,
                            modifier = Modifier.fillMaxSize()
                        )
                        2 -> {
                            val game = uiState.selectedGame
                            if (game != null) {
                                CompanionLocalGameShowcase(
                                    game = game,
                                    uiState = uiState,
                                    resolvedEmulator = resolvedEmulator,
                                    onToggleFavorite = onToggleFavorite,
                                    onOpenDetails = onOpenDetails,
                                    onOpenMatchedRaSet = onOpenMatchedRaSet,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CompanionConsoleOverview(
                                    uiState = uiState,
                                    onOpenConsole = onOpenConsole,
                                    onSelectGame = onSelectGame,
                                    onLaunchGame = onLaunchGame,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> CompanionConsoleOverview(
                            uiState = uiState,
                            onOpenConsole = onOpenConsole,
                            onSelectGame = onSelectGame,
                            onLaunchGame = onLaunchGame,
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

/**
 * Companion pivot view when Full Game Details (`[X]` / `Details`) is open on Display 0:
 * Showcases matched RetroAchievements progress, personal notes, and Emulator + BIOS readiness.
 */
@Composable
private fun CompanionGameDetailInspector(
    game: GameEntity,
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onToggleFavorite: (Long) -> Unit,
    onOpenMatchedRaSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val platform = uiState.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: uiState.selectedPlatform
    val platAccent = platform?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent
    val matchedRa = uiState.matchedRaByGameId[game.id]
    val biosReadiness = uiState.biosReadinessByPlatform[game.platformId]
    val biosLabel = when (biosReadiness?.state) {
        BiosReadinessState.MISSING -> "Missing BIOS"
        BiosReadinessState.READY -> "BIOS Ready"
        else -> "Standard"
    }
    val readinessWarning = remember(resolvedEmulator, biosReadiness) {
        when {
            resolvedEmulator == null -> "No emulator assigned for this console yet"
            biosReadiness?.state == BiosReadinessState.MISSING -> {
                val missingName = biosReadiness.missingGroupLabels.firstOrNull() ?: "Required BIOS"
                "Missing BIOS: $missingName"
            }
            else -> null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = platAccent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${platform?.shortName ?: game.platformId.uppercase()} · COMPANION INSPECTOR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = platAccent
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 21.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            CompanionGlassActionIconPill(
                icon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Toggle Favorite",
                tint = if (game.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextSecondary,
                onClick = { onToggleFavorite(game.id) }
            )
            if (matchedRa != null && matchedRa.maxPossible > 0) {
                CompanionGlassActionIconPill(
                    icon = Icons.Rounded.EmojiEvents,
                    contentDescription = "Open RetroAchievements Set",
                    tint = InfinityColors.TrophyGold,
                    label = "${matchedRa.bestEarnedCount}/${matchedRa.maxPossible}",
                    onClick = { onOpenMatchedRaSet(matchedRa.gameId) }
                )
            }
        }

        FramelessHairlineDivider(accent = platAccent, alpha = 0.10f)

        // Emulator, BIOS & Trophy Readiness Columns
        FramelessHairlineStatStrip(
            stats = listOf(
                Triple(
                    "EMULATOR",
                    resolvedEmulator?.profile?.name ?: "Unassigned",
                    if (resolvedEmulator == null) InfinityColors.Warning else InfinityColors.DownloadsSecondary
                ),
                Triple(
                    "SYSTEM BIOS",
                    biosLabel,
                    if (biosReadiness?.state == BiosReadinessState.MISSING) InfinityColors.Warning else null
                ),
                Triple(
                    "TROPHIES",
                    if (matchedRa != null && matchedRa.maxPossible > 0) {
                        "${matchedRa.bestEarnedCount} / ${matchedRa.maxPossible}"
                    } else {
                        "Unlinked"
                    },
                    if (matchedRa != null) InfinityColors.TrophyGold else null
                ),
                Triple(
                    "PLAYTIME",
                    if (game.playtimeSeconds > 0L) formatPlaytime(game.playtimeSeconds) else "Unplayed",
                    null
                )
            ),
            compact = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (readinessWarning != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("companion_readiness_warning")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = InfinityColors.Warning,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = readinessWarning,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.Warning,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FramelessHairlineDivider(alpha = 0.08f)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Matched RetroAchievements Zone
            if (matchedRa != null && matchedRa.maxPossible > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMatchedRaSet(matchedRa.gameId) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RaMasteryRing(
                        progress = matchedRa.completionFraction,
                        ringColor = if (matchedRa.completionFraction >= 1f) InfinityColors.TrophyGold else platAccent,
                        size = 46.dp,
                        strokeWidth = 3.8.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "RETROACHIEVEMENTS MASTERY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TrophyGold
                        )
                        Text(
                            text = "${matchedRa.bestEarnedCount} of ${matchedRa.maxPossible} trophies unlocked • Tap to view trophy list",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                        ThinGlowingProgressBar(
                            fraction = matchedRa.completionFraction,
                            startColor = if (matchedRa.completionFraction >= 1f) Color(0xFFF59E0B) else InfinityColors.DownloadsPrimary,
                            endColor = if (matchedRa.completionFraction >= 1f) InfinityColors.TrophyGold else InfinityColors.DownloadsSecondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                FramelessHairlineDivider(alpha = 0.07f)
            }

            // Personal Game Notes & Launch Readiness Summary
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PERSONAL NOTES & FILE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextMuted
                )
                Text(
                    text = if (game.notes.isNotBlank()) {
                        game.notes
                    } else {
                        "No personal notes saved for this title yet. Notes added during gameplay appear here automatically."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    color = if (game.notes.isNotBlank()) InfinityColors.TextPrimary else InfinityColors.TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = if (readinessWarning == null) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (readinessWarning == null) InfinityColors.DownloadsSecondary else InfinityColors.Warning,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = game.fileName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 12.sp
                        ),
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Frameless Selected Game Showcase for Display 1 (3.92" Companion):
 * - Blurred widescreen hero banner at top bleeding smoothly into crisp title & specs below
 * - Minimal borderless glass icon pills in header corner (Favorite, Full Details, Trophies — zero Launch button)
 * - Clean unboxed monospace stat columns separated by vertical hairlines
 * - Clean 3-line fade-masked synopsis preview with tap-to-expand
 */
@Composable
private fun CompanionLocalGameShowcase(
    game: GameEntity,
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    modifier: Modifier = Modifier,
    onToggleFavorite: (Long) -> Unit = {},
    onOpenDetails: (Long) -> Unit = {},
    onOpenMatchedRaSet: (Int) -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val context = LocalContext.current
    val platform = uiState.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: uiState.selectedPlatform
    val platAccent = platform?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent

    val screenshotGallery = remember(game.id, game.heroArtPath, game.screenshotPath, game.coverArtPath) {
        listOfNotNull(
            game.heroArtPath?.takeIf { it.isNotBlank() }?.let { "Fanart" to it },
            game.screenshotPath?.takeIf { it.isNotBlank() }?.let { "Screenshot" to it },
            game.coverArtPath?.takeIf { it.isNotBlank() }?.let { "Cover" to it }
        ).distinctBy { it.second }
    }
    var mediaIndex by remember(game.id) { mutableIntStateOf(0) }
    var isSynopsisExpanded by remember(game.id) { mutableStateOf(false) }
    val activeBanner = screenshotGallery.getOrNull(mediaIndex % screenshotGallery.size.coerceAtLeast(1))

    val biosReadiness = uiState.biosReadinessByPlatform[game.platformId]
    val readinessWarning = remember(resolvedEmulator, biosReadiness) {
        when {
            resolvedEmulator == null -> "No emulator assigned for this console yet"
            biosReadiness?.state == BiosReadinessState.MISSING -> {
                val missingName = biosReadiness.missingGroupLabels.firstOrNull() ?: "Required BIOS"
                "Missing BIOS: $missingName"
            }
            else -> null
        }
    }
    val matchedRa = uiState.matchedRaByGameId[game.id]

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = platAccent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
            .testTag("companion_local_game_showcase")
    ) {
        // 1. Blurred Widescreen Hero Banner Bleeding into Crisp Title & Corner Glass Icon Pills
        val baseBg = InfinityColors.ObsidianBase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clickable(enabled = screenshotGallery.size > 1) {
                    mediaIndex = (mediaIndex + 1) % screenshotGallery.size
                }
        ) {
            val bannerPath = activeBanner?.second
            val bannerReq = remember(context, bannerPath) {
                if (bannerPath != null && activeBanner.first == "Cover") {
                    blurredAmbientBackdropRequest(context, bannerPath)
                } else {
                    artworkImageRequest(context, bannerPath, 760, 380)
                }
            }
            if (bannerReq != null) {
                AsyncImage(
                    model = bannerReq,
                    contentDescription = "${game.title} Hero",
                    contentScale = ContentScale.Crop,
                    alpha = 0.64f,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(if (activeBanner?.first == "Cover") 6.dp else 2.5.dp)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to platAccent.copy(alpha = 0.16f),
                                        0.38f to baseBg.copy(alpha = 0.34f),
                                        0.78f to baseBg.copy(alpha = 0.86f),
                                        1.0f to baseBg
                                    )
                                )
                            )
                        }
                )
            }

            // Minimal borderless smoked-glass icon pills in top-right corner
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (screenshotGallery.size > 1) {
                    Text(
                        text = "${(mediaIndex % screenshotGallery.size) + 1}/${screenshotGallery.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = InfinityColors.TextSecondary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
                if (matchedRa != null && matchedRa.maxPossible > 0) {
                    CompanionGlassActionIconPill(
                        icon = Icons.Rounded.EmojiEvents,
                        contentDescription = "RetroAchievements",
                        tint = InfinityColors.TrophyGold,
                        label = "${matchedRa.bestEarnedCount}/${matchedRa.maxPossible}",
                        onClick = { onOpenMatchedRaSet(matchedRa.gameId) }
                    )
                }
                CompanionGlassActionIconPill(
                    icon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (game.isFavorite) "Remove Favorite" else "Add Favorite",
                    tint = if (game.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextPrimary,
                    onClick = { onToggleFavorite(game.id) }
                )
                CompanionGlassActionIconPill(
                    icon = Icons.Rounded.Info,
                    contentDescription = "Full Details",
                    tint = platAccent,
                    onClick = { onOpenDetails(game.id) }
                )
            }

            // Crisp Editorial Title anchored at bottom of hero bleed
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val eyebrow = buildString {
                    append((platform?.shortName ?: game.platformId).uppercase())
                    game.region?.takeIf { it.isNotBlank() }?.let { append(" · ${it.uppercase()}") }
                }
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.9.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = platAccent
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 23.sp,
                        lineHeight = 27.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FramelessHairlineDivider(accent = platAccent, alpha = 0.10f)

        // 2. Clean Unboxed Monospace Stat Columns with Vertical Hairlines
        val yearValue = game.releaseDate?.trim()?.take(4)?.takeIf { it.isNotBlank() } ?: "—"
        val genreValue = game.genre?.split(",", "/")?.firstOrNull()?.trim()?.takeIf { it.isNotBlank() } ?: "—"
        val devValue = game.developer?.trim()?.takeIf { it.isNotBlank() } ?: "—"
        val playtimeValue = if (game.playtimeSeconds > 0L) formatPlaytime(game.playtimeSeconds) else "Unplayed"
        val statusValue = when {
            readinessWarning != null -> "Setup Needed"
            resolvedEmulator != null -> resolvedEmulator.profile.name
            else -> "Ready"
        }
        FramelessHairlineStatStrip(
            stats = listOf(
                Triple("YEAR", yearValue, null),
                Triple("GENRE", genreValue, null),
                Triple("DEVELOPER", devValue, null),
                Triple("PLAYTIME", playtimeValue, if (game.playtimeSeconds > 0L) platAccent else null),
                Triple(
                    "EMULATOR",
                    statusValue,
                    if (readinessWarning != null) InfinityColors.Warning else InfinityColors.DownloadsSecondary
                )
            ),
            compact = true,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
        )

        if (readinessWarning != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .testTag("companion_readiness_warning")
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = InfinityColors.Warning,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = readinessWarning,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.Warning,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        FramelessHairlineDivider(alpha = 0.07f)

        // 3. Clean 3-Line Fade-Masked Synopsis Preview with Tap-to-Expand (+ Personal Notes)
        val synopsisText = game.synopsis?.takeIf { it.isNotBlank() }
        val canExpandSynopsis = (synopsisText?.length ?: 0) > 155
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .clickable(enabled = canExpandSynopsis) { isSynopsisExpanded = !isSynopsisExpanded }
                .padding(horizontal = 16.dp, vertical = 9.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (synopsisText != null) {
                Text(
                    text = synopsisText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 21.5.sp
                    ),
                    color = InfinityColors.TextPrimary.copy(alpha = 0.90f),
                    maxLines = if (isSynopsisExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (!isSynopsisExpanded && canExpandSynopsis) {
                        Modifier.drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.52f to Color.Transparent,
                                        1.0f to baseBg.copy(alpha = 0.90f)
                                    )
                                )
                            )
                        }
                    } else Modifier
                )
                if (canExpandSynopsis) {
                    Text(
                        text = if (isSynopsisExpanded) "TAP TO COLLAPSE" else "TAP TO READ MORE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = platAccent.copy(alpha = 0.86f)
                    )
                }
            } else {
                Text(
                    text = "No synopsis saved yet. Open Full Details to scrape artwork and game description.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    ),
                    color = InfinityColors.TextMuted
                )
            }

            if (game.notes.isNotBlank()) {
                FramelessHairlineDivider(alpha = 0.06f)
                Text(
                    text = "NOTES",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextMuted
                )
                Text(
                    text = game.notes,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun CompanionGlassActionIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.68f))
            .clickable(onClick = onClick)
            .padding(horizontal = if (label != null) 10.dp else 9.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun CompanionPageDrawerPreviewCard(
    focusIndex: Int,
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val activeAccent = LocalAccentColor.current
    val normalizedIndex = focusIndex.coerceIn(0, LEFT_DRAWER_ALL_APPS_INDEX)
    val backdropAccent = when (val sec = FrontendSection.entries.getOrNull(normalizedIndex)) {
        FrontendSection.LOCAL_LIBRARY -> activeAccent
        null -> InfinityColors.SteamCoolBlue
        else -> InfinityColors.sectionSignatureColor(sec)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = backdropAccent)
            .padding(horizontal = 22.dp, vertical = 18.dp)
            .focusProperties { canFocus = false }
            .testTag("companion_page_drawer_preview"),
        contentAlignment = Alignment.CenterStart
    ) {
        AnimatedContent(
            targetState = normalizedIndex,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "companionDrawerPreviewCard"
        ) { targetIdx ->
            val section = FrontendSection.entries.getOrNull(targetIdx)
            val itemAccent = backdropAccent
            val itemIcon = when (section) {
                FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
                FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
                FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
                FrontendSection.DOWNLOADS -> Icons.Rounded.Download
                FrontendSection.SETTINGS -> Icons.Rounded.Settings
                null -> Icons.Rounded.Apps
            }
            val itemTitle = section?.label ?: "All Apps"
            val itemTagline = when (section) {
                FrontendSection.LOCAL_LIBRARY -> "Frameless console decks, retail cover walls, and local saves."
                FrontendSection.ROMM_SERVER -> "Stream metadata and download titles straight from your personal cloud."
                FrontendSection.RETRO_ACHIEVEMENTS -> "Live global rank, hardcore mastery rings, and classic game sets."
                FrontendSection.DOWNLOADS -> "Clean transfer queue paired with live speed waveforms and storage meters."
                FrontendSection.SETTINGS -> "Library, Emulators, Display, Controls, Audio, Online, and System."
                null -> "Open installed Android apps and games on either screen."
            }
            val itemStat = when (section) {
                FrontendSection.LOCAL_LIBRARY -> "${uiState.allGamesCount} GAMES · ${uiState.platforms.count { it.gameCount > 0 }} CONSOLES"
                FrontendSection.ROMM_SERVER -> if (uiState.rommState.isConnected) {
                    "CONNECTED · ${uiState.rommState.platforms.sumOf { it.romCount }} CLOUD ROMS"
                } else {
                    "UNLINKED · SIGN IN TO CONNECT"
                }
                FrontendSection.RETRO_ACHIEVEMENTS -> if (uiState.raState.isLoggedIn) {
                    "${uiState.raState.profile?.totalPoints ?: 0} PTS · ${uiState.raState.masteredCount} MASTERED"
                } else {
                    "UNLINKED · SIGN IN TO TRACK TROPHIES"
                }
                FrontendSection.DOWNLOADS -> {
                    val activeCount = uiState.downloads.count {
                        it.statusEnum == DownloadStatus.DOWNLOADING ||
                            it.statusEnum == DownloadStatus.QUEUED
                    }
                    if (activeCount > 0) "$activeCount ACTIVE IN QUEUE" else "QUEUE IDLE · READY"
                }
                FrontendSection.SETTINGS -> "7 DIRECT CATEGORIES"
                null -> "${uiState.androidApps.count { !it.isHidden }} INSTALLED APPS"
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = itemIcon,
                        contentDescription = null,
                        tint = itemAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (section == null) "BOTTOM LAUNCHER" else "NAVIGATION PREVIEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.0.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = itemAccent
                    )
                }

                Text(
                    text = itemTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 28.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = itemTagline,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FramelessHairlineDivider(accent = itemAccent, alpha = 0.12f)

                Text(
                    text = itemStat,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum",
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary
                )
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

            CompanionQuickControlsAndMediaStrip(
                activeChildProfile = childProfile,
                showMediaButtons = false,
                compact = true
            )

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
