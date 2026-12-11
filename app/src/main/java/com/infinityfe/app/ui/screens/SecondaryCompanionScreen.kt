package com.infinityfe.app.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.input.buttonGlyphDisplayName
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.AppQuickActionItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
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
    onSwapBottomDockSlots: (fromSlotIndex: Int, toSlotIndex: Int) -> Unit = { _, _ -> },
    onSetBottomDockEditMode: (Boolean) -> Unit = {},
    onOpenAppActionMenu: (packageName: String, slotIndex: Int?) -> Unit,
    onCloseAppActionMenu: () -> Unit,
    onExecuteAppQuickAction: (AndroidAppInfo, AppQuickActionItem) -> Unit,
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
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val activeSession = coord.activeSession
    val inActiveCompanion = activeSession != null && !coord.secondarySuppressedForSession
    val isCompanionBlackout = inActiveCompanion && coord.isCompanionBlackout
    val isBottomDrawerVisible = coord.isAppDrawerOpen && !coord.appDrawerOnPrimaryTop && !isCompanionBlackout
    val autoHideDock = uiState.settings.autoHideBottomDock
    var isDockRevealed by remember(autoHideDock) { mutableStateOf(!autoHideDock) }
    var dockInteractionNonce by remember { mutableIntStateOf(0) }
    val keepDockOpen = !autoHideDock || coord.isBottomDockEditMode || isBottomDrawerVisible

    LaunchedEffect(autoHideDock, isDockRevealed, dockInteractionNonce, keepDockOpen) {
        if (autoHideDock && isDockRevealed && !keepDockOpen) {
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
            isEditMode = coord.isBottomDockEditMode,
            onEnterEditMode = { onSetBottomDockEditMode(true) },
            onExitEditMode = { onSetBottomDockEditMode(false) },
            onClearDockSlot = { slot -> onSetBottomDockSlot(slot, null) },
            onSwapDockSlots = onSwapBottomDockSlots,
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
            onOpenDockSlotAssign = { slot -> onOpenAppDrawer(false, slot) },
            onOpenAppActionMenu = { pkg, slot -> onOpenAppActionMenu(pkg, slot) },
            modifier = dockModifier
        )
    }

    Box(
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
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = inActiveCompanion,
                    transitionSpec = { ConsoleMotion.crossfadeTransition() },
                    modifier = Modifier.fillMaxSize(),
                    label = "companionActiveSessionSwitch"
                ) { isCompanionMode ->
                if (isCompanionMode && activeSession != null) {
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
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = coord.yHoldProgress > 0.01f,
                            enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(80)),
                            exit = shrinkVertically(animationSpec = tween(90)) + fadeOut(tween(80))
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



                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            SecondaryPageCompanionContent(
                                uiState = uiState,
                                resolvedEmulator = resolvedEmulator,
                                onOpenConsole = onOpenConsole,
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite,
                                onOpenDetails = onOpenDetails,
                                onLaunchAndroidApp = onLaunchAndroidApp,
                                rommNavigatorContent = rommNavigatorContent,
                                raNavigatorContent = raNavigatorContent,
                                downloadsNavigatorContent = downloadsNavigatorContent,
                                settingsNavigatorContent = settingsNavigatorContent
                            )
                        }
                    }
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

            if (!isCompanionBlackout && !autoHideDock) {
                renderBottomDock(Modifier)
            }
        }

        AnimatedVisibility(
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

        if (!isCompanionBlackout && autoHideDock) {
            val showOverlayDock = isDockRevealed || coord.isBottomDockEditMode || isBottomDrawerVisible
            AnimatedVisibility(
                visible = showOverlayDock,
                enter = slideInVertically { it } + fadeIn(tween(150)),
                exit = slideOutVertically { it } + fadeOut(tween(120)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
            ) {
                renderBottomDock(Modifier)
            }

            AnimatedVisibility(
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

        val actionMenuPkg = coord.appDrawerActionMenuPackage
        val currentActionApp = if (!isCompanionBlackout && !coord.appDrawerOnPrimaryTop && actionMenuPkg != null) {
            uiState.androidApps.firstOrNull { it.packageName == actionMenuPkg }
        } else null
        var lastActionApp by remember { mutableStateOf<AndroidAppInfo?>(null) }
        if (currentActionApp != null) {
            lastActionApp = currentActionApp
        }
        AnimatedVisibility(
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
}

@Composable
private fun CompanionHudSectionHeader(
    activeSection: FrontendSection,
    openedConsoleId: String?,
    accent: Color,
    secondaryAccent: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val sectionLabel = when (activeSection) {
        FrontendSection.LOCAL_LIBRARY -> if (openedConsoleId == null) "CONSOLES" else "GAMES"
        FrontendSection.ROMM_SERVER -> "ROM SERVER"
        FrontendSection.RETRO_ACHIEVEMENTS -> "ACHIEVEMENTS"
        FrontendSection.DOWNLOADS -> "DOWNLOADS"
        FrontendSection.SETTINGS -> "SETTINGS"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                InfinityBrandMark(
                    width = 22.dp,
                    height = 12.dp,
                    accent = accent
                )
                Text(
                    text = "COMPANION HUD",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accent
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.65f), secondaryAccent.copy(alpha = 0.45f))
                    )
                )
            ) {
                Text(
                    text = sectionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InfinityColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.72f),
                            secondaryAccent.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun SecondaryPageCompanionContent(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onOpenConsole: (String) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    rommNavigatorContent: (@Composable () -> Unit)?,
    raNavigatorContent: (@Composable () -> Unit)?,
    downloadsNavigatorContent: (@Composable () -> Unit)?,
    settingsNavigatorContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val coord = uiState.coordinator
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val isCompactHud = LocalThorDisplayMetrics.current.heightDp < 380
    val isSwappedNavigator = (coord.activeSection == FrontendSection.ROMM_SERVER && rommNavigatorContent != null) ||
        (coord.activeSection == FrontendSection.RETRO_ACHIEVEMENTS && raNavigatorContent != null) ||
        (coord.activeSection == FrontendSection.DOWNLOADS && downloadsNavigatorContent != null) ||
        (coord.activeSection == FrontendSection.SETTINGS && settingsNavigatorContent != null)

    Column(modifier = modifier.fillMaxSize()) {
        if (!isSwappedNavigator) {
            CompanionHudSectionHeader(
                activeSection = coord.activeSection,
                openedConsoleId = coord.openedConsoleId,
                accent = accent,
                secondaryAccent = secondaryAccent,
                compact = isCompactHud
            )
        }
        AnimatedContent(
            targetState = coord.activeSection,
            transitionSpec = {
                ConsoleMotion.directionalPageTransition(
                    forward = targetState.ordinal >= initialState.ordinal
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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
                                    resolvedEmulator = resolvedEmulator,
                                    onLaunchGame = onLaunchGame,
                                    onToggleFavorite = onToggleFavorite,
                                    onOpenDetails = onOpenDetails,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CompanionConsoleOverview(
                                    uiState = uiState,
                                    onOpenConsole = onOpenConsole,
                                    onOpenDetails = onOpenDetails,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> CompanionConsoleOverview(
                            uiState = uiState,
                            onOpenConsole = onOpenConsole,
                            onOpenDetails = onOpenDetails,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanionLocalGameShowcase(
    game: GameEntity,
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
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
    val matchedRa = remember(game.title, uiState.raState.completionGames) {
        if (!uiState.raState.isLoggedIn) null
        else uiState.raState.completionGames.firstOrNull {
            it.title.equals(game.title, ignoreCase = true)
        }
    }

    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgPath = game.heroArtPath ?: game.screenshotPath ?: game.coverArtPath
        val bgRequest = remember(context, bgPath) {
            artworkModel(bgPath)?.let { model ->
                ImageRequest.Builder(context)
                    .data(model)
                    .size(256, 256)
                    .crossfade(160)
                    .build()
            }
        }
        if (bgRequest != null) {
            AsyncImage(
                model = bgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(18.dp)
                    .alpha(0.32f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            InfinityColors.ObsidianBase.copy(alpha = 0.62f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.86f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val companionMetrics = LocalThorDisplayMetrics.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (companionMetrics.heightDp < 380) 114.dp else 132.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tappable artwork frame cycling cover / screenshot / fanart
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.5.dp, platAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f)
                        .clip(RoundedCornerShape(10.dp))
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
                                        .padding(6.dp),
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
                                shape = RoundedCornerShape(5.dp),
                                color = Color.Black.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(3.dp)
                            ) {
                                Text(
                                    text = "${activeMedia.first} ${(mediaIndex % mediaGallery.size) + 1}/${mediaGallery.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                                modifier = Modifier.size(14.dp)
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
                                .height(34.dp)
                                .fillMaxWidth(0.9f)
                        )
                    } else {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val devYear = listOfNotNull(
                        game.developer?.takeIf { it.isNotBlank() },
                        game.releaseDate?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (devYear.isNotBlank()) {
                        Text(
                            text = devYear,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompanionBadge(
                            text = "Play: ${formatPlaytime(game.playtimeSeconds)}",
                            color = accent
                        )
                        if (game.launchCount > 0) {
                            CompanionBadge(
                                text = "Opened ${game.launchCount}x",
                                color = InfinityColors.TextSecondary
                            )
                        }
                        if (game.fileSizeBytes > 0L) {
                            CompanionBadge(
                                text = formatBytes(game.fileSizeBytes),
                                color = InfinityColors.TextSecondary
                            )
                        }
                        resolvedEmulator?.let { emu ->
                            CompanionBadge(
                                text = if (emu.isInstalled) emu.profile.name else "${emu.profile.name} (Missing)",
                                color = if (emu.isInstalled) InfinityColors.Success else InfinityColors.Warning
                            )
                        }
                        matchedRa?.let { ra ->
                            CompanionBadge(
                                text = "RA ${ra.bestEarnedCount}/${ra.maxPossible}",
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                }
            }

            // Scrollable synopsis & notes (touch-only scroll)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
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
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!game.synopsis.isNullOrBlank()) {
                        Text(
                            text = "SYNOPSIS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = platAccent
                        )
                        Text(
                            text = game.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    } else {
                        Text(
                            text = "No summary saved yet — open Details to download cover art and game info.",
                            style = MaterialTheme.typography.bodySmall,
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

            if (matchedRa != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RETROACHIEVEMENTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                text = "${matchedRa.bestEarnedCount}/${matchedRa.maxPossible} (${matchedRa.completionPercentInt}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                (matchedRa.bestEarnedCount.toFloat() / matchedRa.maxPossible.coerceAtLeast(1).toFloat())
                                    .coerceIn(0f, 1f)
                            },
                            color = Color(0xFFFBBF24),
                            trackColor = InfinityColors.ObsidianElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Tactical Companion Deck Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleOsActionButton(
                    label = if (game.isFavorite) "Saved" else "Fav",
                    onClick = { onToggleFavorite(game.id) },
                    accent = InfinityColors.Danger,
                    primary = true,
                    compact = true,
                    leadingIcon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    buttonGlyph = glyphs.favorite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_favorite_button")
                )
                ConsoleOsActionButton(
                    label = "Details",
                    onClick = { onOpenDetails(game.id) },
                    accent = accent,
                    primary = false,
                    compact = true,
                    leadingIcon = Icons.Rounded.Info,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_details_button")
                )
            }
        }
    }
}

@Composable
internal fun CompanionTelemetryPill(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier,
    surfaceAlpha: Float = 1f
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    iconTint.copy(alpha = 0.62f),
                    InfinityColors.HolographicViolet.copy(alpha = 0.38f),
                    iconTint.copy(alpha = 0.22f)
                )
            )
        ),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.GlassSurfaceTop.copy(alpha = (InfinityColors.GlassSurfaceTop.alpha * surfaceAlpha).coerceIn(0f, 1f)),
                        InfinityColors.GlassSurfaceBottom.copy(alpha = (InfinityColors.GlassSurfaceBottom.alpha * surfaceAlpha).coerceIn(0f, 1f))
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CompanionStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = color,
    badgeText: String? = null,
    trailingIcon: ImageVector? = null,
    surfaceAlpha: Float = 1f
) {
    val cardShape = RoundedCornerShape(13.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    color.copy(alpha = 0.64f),
                    InfinityColors.HolographicViolet.copy(alpha = 0.42f),
                    color.copy(alpha = 0.24f)
                )
            )
        ),
        modifier = modifier
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.GlassSurfaceTop.copy(alpha = (InfinityColors.GlassSurfaceTop.alpha * surfaceAlpha).coerceIn(0f, 1f)),
                        InfinityColors.GlassSurfaceBottom.copy(alpha = (InfinityColors.GlassSurfaceBottom.alpha * surfaceAlpha).coerceIn(0f, 1f))
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = InfinityColors.ObsidianBase.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, InfinityColors.GlassRimHighlight)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                } else if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = color.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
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

internal fun readStorageHeadroom(romRootPath: String?): Pair<Long, Long>? = runCatching {
    val target = romRootPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        ?: Environment.getExternalStorageDirectory()
    val stat = StatFs(target.absolutePath)
    stat.availableBytes to stat.totalBytes
}.getOrNull()
