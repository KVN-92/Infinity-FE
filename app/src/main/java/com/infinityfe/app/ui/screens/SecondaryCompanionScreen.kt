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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.normalizeBottomDockSlotCount
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.StorageVolumeInfo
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
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> CompanionConsoleOverview(
                            uiState = uiState,
                            onOpenConsole = onOpenConsole,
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
                            val artModel = artworkModel(media?.second)
                            if (artModel != null) {
                                AsyncImage(
                                    model = artModel,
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
                                tint = Color(0xFFF43F5E),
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
                                text = "${game.launchCount} launches",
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
                            text = "No synopsis scraped yet — open Details to fetch metadata.",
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
                    accent = Color(0xFFF43F5E),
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
private fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val console = uiState.highlightedConsole
    val platWithCount = console?.let { tile ->
        uiState.platforms.firstOrNull { it.platform.id == tile.id }
    }
    val platAccent = console?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent
    val totalPlaytime = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }
    val favCount = remember(uiState.allGames) { uiState.allGames.count { it.isFavorite } }
    val defaultEmu = remember(platWithCount, uiState.customEmulators) {
        EmulatorCatalog.findById(platWithCount?.platform?.defaultEmulatorId, uiState.customEmulators)
    }

    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgPath = console?.previewCovers?.firstOrNull()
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
                    .blur(20.dp)
                    .alpha(0.28f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                            InfinityColors.ObsidianBase.copy(alpha = 0.90f),
                            InfinityColors.ObsidianBase
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (console == null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                InfinityColors.AuroraCyan.copy(alpha = 0.72f),
                                InfinityColors.AuroraViolet.copy(alpha = 0.58f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.GlassSurfaceTop,
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = InfinityColors.AuroraCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Infinity-FE Companion",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                        Text(
                            text = "Set your ROM folder in Settings or launch pinned apps from the dock below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CompanionStatCard(
                                label = "Local Games",
                                value = "${uiState.allGamesCount}",
                                color = InfinityColors.AuroraCyan,
                                icon = Icons.Rounded.SportsEsports,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Total Playtime",
                                value = formatPlaytime(totalPlaytime),
                                color = InfinityColors.AuroraEmerald,
                                icon = Icons.Rounded.History,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                val heroShape = RoundedCornerShape(18.dp)
                Surface(
                    shape = heroShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.48f),
                                InfinityColors.AuroraCyan.copy(alpha = 0.78f),
                                platAccent.copy(alpha = 0.72f),
                                InfinityColors.AuroraViolet.copy(alpha = 0.65f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.GlassSurfaceTop,
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Console Header & Artwork Collage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompanionBadge(text = console.shortName, color = platAccent, filled = true)
                                    if (console.usesDualScreen) {
                                        CompanionBadge(text = "DUAL-SCREEN", color = InfinityColors.AuroraEmerald, filled = true)
                                    }
                                    defaultEmu?.let { emu ->
                                        CompanionBadge(text = emu.name, color = InfinityColors.AuroraCyan)
                                    }
                                }
                                Text(
                                    text = console.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (console.kind) {
                                        ConsoleTileKind.ALL_GAMES_FOLDER -> "${console.subtitle ?: "${console.gameCount} games"} • All local games"
                                        ConsoleTileKind.FAVORITES_FOLDER -> "${console.subtitle ?: "${console.gameCount} games"} • Favorites"
                                        ConsoleTileKind.RECENT_FOLDER -> "${console.subtitle ?: ""} • Recently launched"
                                        ConsoleTileKind.COLLECTIONS_FOLDER -> "${console.subtitle ?: ""} • Custom collections"
                                        ConsoleTileKind.CONSOLES_FOLDER -> "${console.subtitle ?: "Consoles"} • ${console.gameCount} games"
                                        ConsoleTileKind.CONSOLE_CATEGORY -> "${console.subtitle ?: console.displayName} • ${console.gameCount} games"
                                        ConsoleTileKind.ANDROID_GAMES -> "Detected & pinned Android games"
                                        ConsoleTileKind.CUSTOM_FOLDER -> "Custom app folder"
                                        ConsoleTileKind.ROM_PLATFORM -> "${console.manufacturer} • ${console.releaseYear}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (console.previewCovers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.height(68.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    console.previewCovers.take(2).forEach { coverPath ->
                                        val model = artworkModel(coverPath)
                                        if (model != null) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .aspectRatio(0.70f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(InfinityColors.SurfaceElevated)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Library & System Stats 2x2 Frosted Glass Grid
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .focusProperties { canFocus = false },
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                CompanionStatCard(
                                    label = if (console.isAndroidApps) "Folder Apps" else "System Games",
                                    value = "${console.gameCount}",
                                    color = InfinityColors.AuroraCyan,
                                    icon = Icons.Rounded.SportsEsports,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                CompanionStatCard(
                                    label = if (console.isAndroidApps) "Visible Apps" else "System Playtime",
                                    value = if (console.isAndroidApps) "${uiState.androidApps.count { !it.isHidden }}" else formatPlaytime(console.totalPlaytimeSeconds),
                                    color = InfinityColors.AuroraViolet,
                                    icon = Icons.Rounded.Schedule,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                CompanionStatCard(
                                    label = "Favorites",
                                    value = "$favCount",
                                    color = Color(0xFFF43F5E),
                                    icon = Icons.Rounded.Favorite,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                CompanionStatCard(
                                    label = "Total Playtime",
                                    value = formatPlaytime(totalPlaytime),
                                    color = InfinityColors.AuroraEmerald,
                                    icon = Icons.Rounded.History,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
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
private fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = folderTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (selected != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.ObsidianContainer,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bitmap = remember(selected.packageName, selected.icon) {
                        selected.icon?.let { drawableToImageBitmap(it) }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = selected.label,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(selected.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selected.packageName, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CompanionStatCard(label = "Folder Items", value = "${apps.size}", color = accent, modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Launches", value = "${selected?.launchCount ?: 0}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanionRommOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val romm = uiState.rommState

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Frosted Glass Server Health Banner
        val statusAccent = if (romm.isConnected) InfinityColors.AuroraEmerald else InfinityColors.AuroraCoral
        val bannerShape = RoundedCornerShape(15.dp)
        Surface(
            shape = bannerShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.35.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        InfinityColors.GlassRimHighlight,
                        statusAccent.copy(alpha = 0.62f),
                        InfinityColors.AuroraCyan.copy(alpha = 0.35f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(bannerShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassSurfaceTop,
                            InfinityColors.GlassSurfaceBottom
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (romm.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (romm.isConnected) InfinityColors.AuroraEmerald else InfinityColors.AuroraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (romm.isConnected) "RomM Connected" else "RomM Disconnected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (romm.isConnected) {
                            "${romm.user?.username ?: "User"} @ ${romm.serverUrl}"
                        } else {
                            "Sign in on top screen to browse remote ROMs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (romm.isConnected) {
                    CompanionBadge(text = "${romm.platforms.size} sys", color = InfinityColors.AuroraEmerald, filled = true)
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.AuroraCoral.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, InfinityColors.AuroraCoral.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = InfinityColors.AuroraCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.AuroraCoral
                            )
                        }
                    }
                }
            }
        }

        if (!romm.isConnected) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionStatCard(
                    label = "Local ROMs",
                    value = "${uiState.allGamesCount}",
                    color = InfinityColors.AuroraEmerald,
                    icon = Icons.Rounded.Folder,
                    trailingIcon = Icons.Rounded.Memory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                CompanionStatCard(
                    label = "Queued",
                    value = "${uiState.downloads.count { it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING }}",
                    color = InfinityColors.AuroraGold,
                    icon = Icons.Rounded.Downloading,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            return
        }

        val displayedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
            ?: uiState.displayedRommRoms.firstOrNull()
        val showRomDetail = (romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) && displayedRom != null
        if (showRomDetail && displayedRom != null) {
            val rom = displayedRom
            val coverReq = rommImageRequest(context, rom.coverUrl, romm.authHeader)
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == rom.id }
            val localInstalled = uiState.matchedLocalGameByRomId.containsKey(rom.id)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f)
                ) {
                    if (coverReq != null) {
                        AsyncImage(model = coverReq, contentDescription = rom.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = InfinityColors.TextMuted)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(rom.platformName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                    Text(rom.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        CompanionBadge(text = formatBytes(rom.sizeBytes), color = InfinityColors.TextSecondary)
                        rom.releaseYear?.let { CompanionBadge(text = "$it", color = InfinityColors.TextSecondary) }
                        rom.regions.firstOrNull()?.takeIf { it.isNotBlank() }?.let { region ->
                            CompanionBadge(text = region.uppercase(), color = InfinityColors.TextSecondary)
                        }
                        if (rom.raGameId != null) {
                            CompanionBadge(text = "RA", color = InfinityColors.Warning)
                        }
                        if (localInstalled) {
                            CompanionBadge(text = "Installed", color = InfinityColors.Success)
                        }
                        if (activeDl != null && (activeDl.statusEnum == DownloadStatus.DOWNLOADING || activeDl.statusEnum == DownloadStatus.QUEUED)) {
                            CompanionBadge(text = "${(activeDl.fraction * 100).toInt()}%", color = accent)
                        }
                    }
                    val metaSubline = buildList {
                        rom.companies.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (rom.genres.isNotEmpty()) add(rom.genres.take(2).joinToString(" • "))
                    }.joinToString(" • ")
                    if (metaSubline.isNotBlank()) {
                        Text(
                            text = metaSubline,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .focusProperties { canFocus = false }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rom.summary?.takeIf { it.isNotBlank() } ?: "No synopsis provided on server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )
                    Text(
                        text = "File: ${rom.fileName}${if (rom.isMultiFile) " (Multi-File)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            val totalServerRoms = remember(romm.platforms) { romm.platforms.sumOf { it.romCount } }
            val totalServerBytes = remember(romm.platforms) { romm.platforms.sumOf { it.sizeBytes } }
            val highlighted = romm.highlightedPlatform
            val matchedLocalPlatform = remember(highlighted, uiState.platforms) {
                if (highlighted == null) null
                else uiState.platforms.firstOrNull { entry ->
                    entry.platform.id.equals(highlighted.fsSlug, ignoreCase = true) ||
                        entry.platform.id.equals(highlighted.slug, ignoreCase = true) ||
                        entry.platform.folderAliases().any { folder ->
                            folder.equals(highlighted.fsSlug, ignoreCase = true) ||
                                folder.equals(highlighted.slug, ignoreCase = true)
                        }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CompanionStatCard(label = "Remote ROMs", value = "$totalServerRoms", color = accent, modifier = Modifier.weight(1f))
                CompanionStatCard(label = "Archive Size", value = formatBytes(totalServerBytes), color = InfinityColors.Success, modifier = Modifier.weight(1f))
            }
            if (highlighted != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(highlighted.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val isQuickView = com.infinityfe.app.romm.isRommQuickViewId(highlighted.id)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (isQuickView) {
                                CompanionBadge(text = "QUICK VIEW", color = accent)
                                if (highlighted.romCount > 0) {
                                    CompanionBadge(text = "${highlighted.romCount} ROMs", color = InfinityColors.TextSecondary)
                                }
                                if (highlighted.sizeBytes > 0L) {
                                    CompanionBadge(text = formatBytes(highlighted.sizeBytes), color = InfinityColors.TextSecondary)
                                }
                            } else {
                                CompanionBadge(text = "${highlighted.romCount} ROMs", color = accent)
                                CompanionBadge(text = formatBytes(highlighted.sizeBytes), color = InfinityColors.TextSecondary)
                                CompanionBadge(
                                    text = "Local: ${matchedLocalPlatform?.gameCount ?: 0}",
                                    color = if ((matchedLocalPlatform?.gameCount ?: 0) > 0) InfinityColors.Success else InfinityColors.TextMuted
                                )
                                CompanionBadge(
                                    text = matchedLocalPlatform?.platform?.primaryEsdeFolder() ?: highlighted.fsSlug,
                                    color = InfinityColors.TextSecondary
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
private fun CompanionRaOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val ra = uiState.raState

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (!ra.isLoggedIn) {
            val raShape = RoundedCornerShape(18.dp)
            Surface(
                shape = raShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            InfinityColors.AuroraGold.copy(alpha = 0.82f),
                            InfinityColors.AuroraEmerald.copy(alpha = 0.58f)
                        )
                    )
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(raShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceTop,
                                InfinityColors.GlassSurfaceBottom
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Geometric circuit lines, hexagonal laurel crest & golden stardust backdrop
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.40f
                        val r = size.minDimension * 0.24f

                        // Soft golden radial aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InfinityColors.AuroraGold.copy(alpha = 0.28f),
                                    InfinityColors.AuroraEmerald.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = r * 2.4f
                            ),
                            radius = r * 2.4f,
                            center = Offset(cx, cy)
                        )

                        // Horizontal circuit traces radiating left and right from the crest
                        val traceColor = InfinityColors.AuroraGold.copy(alpha = 0.24f)
                        drawLine(
                            color = traceColor,
                            start = Offset(cx - r * 2.6f, cy),
                            end = Offset(cx - r * 1.15f, cy),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        drawLine(
                            color = traceColor,
                            start = Offset(cx + r * 1.15f, cy),
                            end = Offset(cx + r * 2.6f, cy),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.55f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(cx - r * 2.6f, cy)
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.55f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(cx + r * 2.6f, cy)
                        )

                        // Outer hexagonal crest
                        val hexPath = Path().apply {
                            for (i in 0 until 6) {
                                val angle = Math.toRadians((60.0 * i) - 90.0)
                                val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                                val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(
                            path = hexPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    InfinityColors.AuroraGold.copy(alpha = 0.85f),
                                    InfinityColors.AuroraEmerald.copy(alpha = 0.55f)
                                )
                            ),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.32f),
                            radius = r * 1.25f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = InfinityColors.AuroraGold,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "RetroAchievements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.AuroraGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Sign in on the top screen to track mastery, points, and unlock badges.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
            return
        }

        // Combined Profile & Stats Card
        val profile = ra.profile
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (!profile?.userPicUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.userPicUrl,
                            contentDescription = ra.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.username ?: ra.username, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val rankText = profile?.rank?.let { "#$it" } ?: "Unranked"
                        Text("${profile?.totalPoints ?: 0} pts • ${profile?.totalTruePoints ?: 0} True • Rank $rankText", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanionStatCard(label = "Mastered", value = "${ra.masteredCount}", color = Color(0xFFFBBF24), modifier = Modifier.weight(1f))
                    CompanionStatCard(label = "Beaten", value = "${ra.beatenCount}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
                    CompanionStatCard(label = "Planned", value = "${ra.activePlannedCount}", color = accent, modifier = Modifier.weight(1f))
                }
            }
        }

        val detail = ra.selectedGameDetail
        val highlightedGame = ra.completionGames.firstOrNull { it.gameId == uiState.coordinator.highlightedRaGameId }
            ?: ra.completionGames.firstOrNull()
        val highlightedAch = detail?.achievements?.firstOrNull { it.id == uiState.coordinator.selectedRaAchievementId }

        if (detail != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        if (!artUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = artUrl,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(detail.consoleName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                            Text(detail.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${detail.earnedCount}/${detail.numAchievements} Earned • ${detail.earnedPoints}/${detail.totalPoints} pts", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                        }
                    }

                    if (highlightedAch != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InfinityColors.SurfaceElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                AsyncImage(
                                    model = highlightedAch.badgeUrl,
                                    contentDescription = highlightedAch.title,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${highlightedAch.title} (${highlightedAch.points} pts)", style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(highlightedAch.description, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    val badges = remember(detail.achievements) { detail.achievements.take(12).distinctBy { it.id } }
                    if (badges.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                        ) {
                            items(badges, key = { "companion_badge_${it.id}" }) { ach ->
                                val badgeUrl = raBadgeUrl(ach.badgeName, ach.isEarned)
                                AsyncImage(
                                    model = badgeUrl,
                                    contentDescription = ach.title,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(InfinityColors.SurfaceElevated)
                                )
                            }
                        }
                    }
                }
            }
        } else if (highlightedGame != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (!highlightedGame.imageIconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = highlightedGame.imageIconUrl,
                            contentDescription = highlightedGame.title,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(highlightedGame.consoleName, style = MaterialTheme.typography.labelSmall, color = accent)
                        Text(highlightedGame.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${highlightedGame.bestEarnedCount}/${highlightedGame.maxPossible} (${highlightedGame.completionPercentInt}%)", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                        LinearProgressIndicator(progress = { highlightedGame.completionFraction }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionDownloadsOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val downloads = uiState.downloads
    val scrape = uiState.scrapeProgress
    val activeList = downloads.filter { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }
    val completedCount = downloads.count { it.statusEnum == DownloadStatus.COMPLETED }
    val totalSpeed = downloads
        .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
        .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }

    val selectedDownload = downloads.firstOrNull { it.entity.id == uiState.coordinator.selectedDownloadId }
        ?: activeList.firstOrNull()
        ?: downloads.firstOrNull()

    val romRootPath = uiState.settings.romRootPath
    val romRootTreeUri = uiState.settings.romRootTreeUri
    val storageVolumes by produceState<List<StorageVolumeInfo>>(
        initialValue = emptyList(),
        key1 = romRootPath,
        key2 = romRootTreeUri,
        key3 = completedCount
    ) {
        value = withContext(Dispatchers.IO) {
            readAllStorageVolumes(
                context = context,
                romRootPath = romRootPath,
                romRootTreeUri = romRootTreeUri
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CompanionStatCard(
                label = "Active / Queue",
                value = "${activeList.size}",
                color = InfinityColors.AuroraGold,
                icon = Icons.Rounded.Downloading,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "Completed",
                value = "$completedCount",
                color = InfinityColors.AuroraEmerald,
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "Speed",
                value = if (totalSpeed > 0L) "${formatBytes(totalSpeed)}/s" else "Idle",
                color = InfinityColors.AuroraCyan,
                icon = Icons.Rounded.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        LiveDownloadSpeedGraphCard(
            samples = uiState.downloadSpeedHistory,
            currentBytesPerSec = totalSpeed,
            isActive = activeList.isNotEmpty() || totalSpeed > 0L,
            accent = accent,
            compact = true
        )

        MultiStorageVolumesCard(
            volumes = storageVolumes,
            accent = accent,
            compact = true
        )

        if (selectedDownload != null) {
            val e = selectedDownload.entity
            val coverReq = rommImageRequest(context, e.coverUrl, uiState.rommState.authHeader)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (coverReq != null) {
                            AsyncImage(model = coverReq, contentDescription = e.title, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)))
                        } else {
                            Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${e.platformName} • ${formatBytes(selectedDownload.effectiveDownloaded)} / ${formatBytes(selectedDownload.effectiveTotal)} • ${selectedDownload.statusEnum.name}", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (selectedDownload.statusEnum == DownloadStatus.DOWNLOADING || selectedDownload.statusEnum == DownloadStatus.QUEUED) {
                        LinearProgressIndicator(progress = { selectedDownload.fraction }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (scrape.isScraping) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Scraping ${scrape.completed}/${scrape.total} • ${scrape.currentTitle.ifBlank { "Working..." }}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val frac = if (scrape.total > 0) (scrape.completed.toFloat() / scrape.total.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun SettingsTopShowcasePane(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val telemetry = uiState.telemetry
    val romRootPath = uiState.settings.romRootPath
    val freeBytes by produceState<Long?>(initialValue = null, key1 = romRootPath) {
        value = withContext(Dispatchers.IO) {
            readStorageHeadroom(romRootPath)?.first
        }
    }
    val focusedCategory = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val activeSubpage = coord.selectedSettingsSubcategory
    val meta = coord.focusedSettingsItemMeta
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val isEditingText = coord.activeTextEditId != null && meta?.fieldId == coord.activeTextEditId

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // 4-Pill Frosted Glass Hardware Telemetry Strip (Battery / Thermal / RAM / Storage Free)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val batColor = if (telemetry.batteryPercent <= 15) InfinityColors.Danger else InfinityColors.AuroraEmerald
            CompanionTelemetryPill(
                icon = Icons.Rounded.BatteryStd,
                iconTint = batColor,
                text = "${if (telemetry.isCharging) "CHG " else "BAT "}${telemetry.batteryPercent}%",
                textColor = batColor
            )
            val tempColor = if (telemetry.batteryTempCelsius >= 45f) InfinityColors.Warning else InfinityColors.AuroraCoral
            CompanionTelemetryPill(
                icon = Icons.Rounded.DeviceThermostat,
                iconTint = tempColor,
                text = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                textColor = InfinityColors.TextPrimary
            )
            CompanionTelemetryPill(
                icon = Icons.Rounded.Equalizer,
                iconTint = InfinityColors.AuroraCyan,
                text = if (telemetry.ramTotalMb > 0) "RAM ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB" else "RAM —",
                textColor = InfinityColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            freeBytes?.let { free ->
                CompanionTelemetryPill(
                    icon = Icons.Rounded.Storage,
                    iconTint = InfinityColors.AuroraCyan,
                    text = "${formatBytes(free)} FREE",
                    textColor = InfinityColors.TextPrimary
                )
            }
        }

        // Animated Plain-English Live Guide Inspector Card
        val emulatorTarget = coord.emulatorPickerTarget
        val targetStateKey = Triple(emulatorTarget != null, coord.focusedEmulatorPickerTitle ?: "", Triple(focusedCategory, activeSubpage, meta?.key ?: ""))
        val guideAccent = if (isEditingText) InfinityColors.AuroraEmerald else settingsCategoryAccentColor(focusedCategory)
        val guideShape = RoundedCornerShape(16.dp)

        Surface(
            shape = guideShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.58f),
                        guideAccent,
                        InfinityColors.AuroraCyan.copy(alpha = 0.72f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                guideAccent.copy(alpha = 0.30f),
                                InfinityColors.AuroraCyan.copy(alpha = 0.16f)
                            )
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
                .clip(guideShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassSurfaceFocusedTop,
                            InfinityColors.GlassSurfaceFocusedBottom
                        )
                    )
                )
                .testTag("companion_settings_plain_english_guide")
        ) {
            AnimatedContent(
                targetState = targetStateKey,
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                label = "companionSettingsInspector"
            ) { (_, _, _) ->
                val guide = if (emulatorTarget != null) {
                    friendlyExplanationForEmulator(
                        title = coord.focusedEmulatorPickerTitle ?: "Emulator Core / App",
                        subtitle = coord.focusedEmulatorPickerSubtitle ?: ""
                    )
                } else {
                    plainEnglishGuideFor(
                        category = focusedCategory,
                        subcategory = activeSubpage,
                        focusedMeta = meta,
                        isDetailFocused = coord.settingsDetailFocused,
                        isEditingText = isEditingText,
                        glyphs = glyphs
                    )
                }
                val headerTitle = if (emulatorTarget != null) {
                    "Emulator Manager › Picker"
                } else {
                    buildString {
                        append(focusedCategory.label)
                        if (activeSubpage != null) append(" › ${activeSubpage.label}")
                    }
                }
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = guideAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = guide.headline.ifBlank { headerTitle },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (emulatorTarget != null) {
                            CompanionBadge(text = "EMULATOR", color = guideAccent, filled = true)
                        } else if (coord.settingsDetailFocused && meta != null) {
                            val badgeLabel = when {
                                isEditingText -> "EDITING"
                                meta.opensSubpage -> "SUB-PAGE"
                                meta.kind == SettingsControlKind.TEXT_FIELD -> "TEXT"
                                meta.kind == SettingsControlKind.STEPPER -> "STEPPER"
                                meta.kind == SettingsControlKind.TOGGLE -> "TOGGLE"
                                meta.kind == SettingsControlKind.ACTION -> "ACTION"
                                else -> "INFO"
                            }
                            CompanionBadge(
                                text = badgeLabel,
                                color = if (isEditingText) InfinityColors.AuroraEmerald else guideAccent,
                                filled = true
                            )
                        }
                    }

                    Text(
                        text = guide.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextPrimary.copy(alpha = 0.88f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Value:",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextMuted
                            )
                            CompanionBadge(
                                text = meta.currentValue,
                                color = guideAccent,
                                filled = false
                            )
                        }
                    }

                    val tipLine = guide.tip
                    if (!tipLine.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, guideAccent.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = guideAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tipLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Contextual Visual Preview Card per Section
        AnimatedContent(
            targetState = focusedCategory,
            transitionSpec = { ConsoleMotion.crossfadeTransition() },
            label = "companionSettingsCategoryPreview"
        ) { previewCategory ->
            when (previewCategory) {
                SettingsCategory.CONTROLS -> {
                    val deadzoneFraction = (meta?.deadzoneFraction ?: uiState.settings.analogDeadzone).coerceIn(0.05f, 0.90f)
                    val deadzonePct = (deadzoneFraction * 100f).toInt()
                    val glyphStyleLabel = uiState.settings.resolvedGlyphGeneration.shortLabel
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val outerRadius = size.minDimension / 2f - 4.dp.toPx()
                                val dzRadius = outerRadius * deadzoneFraction
                                drawCircle(
                                    color = InfinityColors.SurfaceElevated,
                                    radius = outerRadius,
                                    center = center
                                )
                                drawCircle(
                                    color = InfinityColors.BorderSubtle,
                                    radius = outerRadius,
                                    center = center,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                drawCircle(
                                    color = accent.copy(alpha = 0.26f),
                                    radius = dzRadius,
                                    center = center
                                )
                                drawCircle(
                                    color = accent,
                                    radius = dzRadius,
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                drawLine(
                                    color = accent.copy(alpha = 0.65f),
                                    start = Offset(center.x - outerRadius, center.y),
                                    end = Offset(center.x + outerRadius, center.y),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = accent.copy(alpha = 0.65f),
                                    start = Offset(center.x, center.y - outerRadius),
                                    end = Offset(center.x, center.y + outerRadius),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$glyphStyleLabel Glyphs • Deadzone $deadzonePct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    if (uiState.settings.swapConfirmBackButtons) {
                                        CompanionBadge(text = "SWAPPED", color = InfinityColors.Warning, filled = false)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { deadzoneFraction },
                                    color = accent,
                                    trackColor = InfinityColors.SurfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    CompanionBadge(text = "${glyphs.confirm}: OK", color = accent, filled = true)
                                    CompanionBadge(text = "${glyphs.back}: Back", color = InfinityColors.TextSecondary, filled = false)
                                    CompanionBadge(text = "${glyphs.search}: Search", color = InfinityColors.TextSecondary, filled = false)
                                }
                            }
                        }
                    }
                }

                SettingsCategory.DISPLAY -> {
                    val activeHex = meta?.accentHex ?: uiState.settings.fixedAccentHex
                    val activeSlotCount = normalizeBottomDockSlotCount(uiState.settings.bottomDockSlotCount)
                    val dockApps = uiState.settings.bottomDockPackages
                    val modeEnum = uiState.settings.screenMode
                    val swapped = uiState.settings.isScreenSwapped
                    val activeMode = when {
                        uiState.isVerticalTestActive -> "Portrait Test"
                        modeEnum == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL -> "Dual Screen"
                        else -> "Single Screen"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Clamshell & ${activeSlotCount}-Slot Deck",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    CompanionBadge(
                                        text = if (swapped) "$activeMode (Swapped)" else activeMode,
                                        color = accent,
                                        filled = true
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = accent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, accent),
                                            modifier = Modifier.size(width = 58.dp, height = 30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        uiState.isVerticalTestActive -> "TOP/BTM"
                                                        swapped -> "COMP"
                                                        else -> "PRIMARY"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                        }
                                        val bottomActive = uiState.isDualSimulatedOrActive
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (bottomActive) InfinityColors.SurfaceElevated else InfinityColors.OledBlack,
                                            border = BorderStroke(
                                                1.dp,
                                                if (bottomActive) accent.copy(alpha = 0.7f) else InfinityColors.BorderSubtle.copy(alpha = 0.4f)
                                            ),
                                            modifier = Modifier.size(width = 46.dp, height = 26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        !bottomActive -> "OFF"
                                                        swapped -> "MAIN"
                                                        else -> if (uiState.settings.autoHideBottomDock) "AUTO" else "DECK"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (bottomActive) InfinityColors.TextPrimary else InfinityColors.TextMuted
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val previewSize = if (activeSlotCount > 6) 24.dp else 28.dp
                                        for (idx in 0 until activeSlotCount) {
                                            val pkg = dockApps.getOrNull(idx).orEmpty()
                                            val appLabel = uiState.androidApps.firstOrNull { it.packageName == pkg }?.label
                                            val isPinned = appLabel != null
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isPinned) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                                                    border = BorderStroke(
                                                        width = if (isPinned) 1.5.dp else 1.dp,
                                                        color = if (isPinned) accent else InfinityColors.BorderSubtle
                                                    ),
                                                    modifier = Modifier.size(previewSize)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = appLabel?.firstOrNull()?.uppercaseChar()?.toString() ?: "${idx + 1}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isPinned) accent else InfinityColors.TextMuted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Glowing Neon Accent Swatches Card
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (uiState.settings.dynamicAccentEnabled) "Theme • Dynamic Artwork" else "OLED Neon Accent",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary
                                    )
                                    CompanionBadge(
                                        text = if (uiState.settings.dynamicAccentEnabled) "DYNAMIC" else activeHex.uppercase(),
                                        color = accent,
                                        filled = true
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NEON_THEME_SWATCHES.forEach { (hex, _) ->
                                        val swatchColor = remember(hex, accent) {
                                            DynamicPaletteExtractor.parseColorSafe(hex, accent)
                                        }
                                        val selected = !uiState.settings.dynamicAccentEnabled &&
                                            activeHex.equals(hex, ignoreCase = true)
                                        val swatchScaleState = animateFloatAsState(
                                            targetValue = if (selected) 1f else 0.75f,
                                            animationSpec = ConsoleMotion.FocusSpring,
                                            label = "companionSwatchScale"
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = swatchColor,
                                            border = BorderStroke(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) InfinityColors.TextPrimary else InfinityColors.BorderSubtle
                                            ),
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer {
                                                    val s = swatchScaleState.value
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                        ) {}
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    val hasScraperKeys = uiState.settings.steamGridDbApiKey.isNotBlank() ||
                        uiState.settings.screenScraperUser.isNotBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompanionStatCard(
                            label = "RomM",
                            value = if (uiState.rommState.isConnected) "Online" else "Offline",
                            color = if (uiState.rommState.isConnected) InfinityColors.AuroraEmerald else InfinityColors.TextMuted,
                            icon = Icons.Rounded.CloudDownload,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "RA",
                            value = if (uiState.raState.isLoggedIn) "${uiState.raState.profile?.totalPoints ?: 0} pts" else "Signed Out",
                            color = if (uiState.raState.isLoggedIn) InfinityColors.AuroraGold else InfinityColors.TextMuted,
                            icon = Icons.Rounded.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Scrapers",
                            value = if (hasScraperKeys) "Custom" else "Libretro",
                            color = InfinityColors.AuroraCyan,
                            icon = Icons.Rounded.Image,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsCategory.LIBRARY -> {
                    val populatedCount = uiState.platforms.count { it.gameCount > 0 }
                    val customFolders = uiState.platforms.count {
                        it.platform.customFolderPath != null || it.platform.customTreeUri != null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompanionStatCard(
                            label = "ROMs",
                            value = "${uiState.allGamesCount}",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.Folder,
                            trailingIcon = Icons.Rounded.Memory,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Systems",
                            value = "$populatedCount / ${uiState.platforms.size}",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.SportsEsports,
                            iconTint = InfinityColors.AuroraViolet,
                            badgeText = "SYSTEM",
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Overrides",
                            value = "$customFolders",
                            color = InfinityColors.AuroraEmerald,
                            icon = Icons.Rounded.Memory,
                            iconTint = InfinityColors.AuroraGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingsCategory.EMULATORS -> {
                    val explicitEmuCount = uiState.platforms.count { it.platform.defaultEmulatorId != null }
                    val scan = uiState.emulatorScanResult
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CompanionStatCard(
                            label = "RA Cores",
                            value = "${scan.detectedCoreCount}",
                            color = if (scan.detectedCoreCount > 0) InfinityColors.AuroraEmerald else InfinityColors.TextMuted,
                            icon = Icons.Rounded.Memory,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Android Apps",
                            value = "${uiState.androidApps.size}",
                            color = InfinityColors.AuroraCyan,
                            icon = Icons.Rounded.SportsEsports,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Assigned",
                            value = "$explicitEmuCount",
                            color = InfinityColors.AuroraViolet,
                            icon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionTelemetryPill(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    InfinityColors.GlassRimHighlight,
                    iconTint.copy(alpha = 0.35f),
                    InfinityColors.GlassRimShadow
                )
            )
        ),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.GlassSurfaceTop,
                        InfinityColors.GlassSurfaceBottom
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
private fun CompanionStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = color,
    badgeText: String? = null,
    trailingIcon: ImageVector? = null
) {
    val cardShape = RoundedCornerShape(13.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    InfinityColors.GlassRimHighlight,
                    color.copy(alpha = 0.34f),
                    InfinityColors.GlassRimShadow
                )
            )
        ),
        modifier = modifier
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.GlassSurfaceTop,
                        InfinityColors.GlassSurfaceBottom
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
private fun CompanionBadge(
    text: String,
    color: Color,
    filled: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (filled) color.copy(alpha = 0.22f) else InfinityColors.GlassSurfaceTop,
        border = BorderStroke(1.dp, color.copy(alpha = if (filled) 0.65f else 0.38f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (filled) color else InfinityColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun readStorageHeadroom(romRootPath: String?): Pair<Long, Long>? = runCatching {
    val target = romRootPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        ?: Environment.getExternalStorageDirectory()
    val stat = StatFs(target.absolutePath)
    stat.availableBytes to stat.totalBytes
}.getOrNull()
