package com.infinityfe.app.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.readAllStorageVolumes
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
import java.io.File
import java.util.Locale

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
            AnimatedContent(
                targetState = inActiveCompanion,
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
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

                        var lastStatus by remember { mutableStateOf("") }
                        if (!coord.statusMessage.isNullOrBlank()) {
                            lastStatus = coord.statusMessage
                        }
                        AnimatedVisibility(
                            visible = !coord.statusMessage.isNullOrBlank(),
                            enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(animationSpec = ConsoleMotion.FastFadeSpec),
                            exit = shrinkVertically(animationSpec = tween(100)) + fadeOut(animationSpec = tween(90))
                        ) {
                            Surface(
                                color = InfinityColors.ObsidianElevated.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lastStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onDismissStatus,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .focusProperties { canFocus = false }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss",
                                            tint = InfinityColors.TextSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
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

            if (!isCompanionBlackout) {
                SecondaryBottomDock(
                    dockPackages = uiState.settings.bottomDockPackages,
                    installedApps = uiState.androidApps,
                    isDrawerOpen = coord.isAppDrawerOpen,
                    isDualScreenActive = uiState.isDualScreenActive,
                    onToggleAppDrawer = {
                        if (coord.isAppDrawerOpen) {
                            onCloseAppDrawer()
                        } else {
                            onOpenAppDrawer(false, null)
                        }
                    },
                    onOpenAppDrawerSwipeUp = { onOpenAppDrawer(false, null) },
                    onLaunchAppSmart = onLaunchAppSmart,
                    onOpenDockSlotAssign = { slot -> onOpenAppDrawer(false, slot) },
                    onOpenAppActionMenu = { pkg, slot -> onOpenAppActionMenu(pkg, slot) }
                )
            }
        }

        AnimatedVisibility(
            visible = coord.isAppDrawerOpen && !isCompanionBlackout,
            enter = ConsoleMotion.sheetSlideEnterTransition(),
            exit = ConsoleMotion.sheetSlideExitTransition()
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

        val actionMenuPkg = coord.appDrawerActionMenuPackage
        val currentActionApp = if (!isCompanionBlackout && actionMenuPkg != null) {
            uiState.androidApps.firstOrNull { it.packageName == actionMenuPkg }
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
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgModel = artworkModel(game.heroArtPath ?: game.screenshotPath ?: game.coverArtPath)
        if (bgModel != null) {
            AsyncImage(
                model = bgModel,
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val companionMetrics = LocalThorDisplayMetrics.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (companionMetrics.heightDp < 380) 126.dp else 168.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tappable artwork frame cycling cover / screenshot / fanart
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.5.dp, platAccent.copy(alpha = 0.55f)),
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                tint = Color(0xFFF43F5E),
                                modifier = Modifier.size(15.dp)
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
                                .height(40.dp)
                                .fillMaxWidth(0.9f)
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
                shape = RoundedCornerShape(12.dp),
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
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            text = "No synopsis scraped yet — press Y (Details) on Primary to scrape metadata or verify ROM checksums.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextMuted
                        )
                    }
                    if (game.notes.isNotBlank()) {
                        Text(
                            text = "PERSONAL NOTES",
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
                    shape = RoundedCornerShape(10.dp),
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RETROACHIEVEMENTS PROGRESS",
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
                                .height(5.dp)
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
                    label = "LAUNCH",
                    onClick = { onLaunchGame(game) },
                    accent = platAccent,
                    primary = true,
                    leadingIcon = Icons.Rounded.PlayArrow,
                    buttonGlyph = glyphs.confirm,
                    isFocused = uiState.coordinator.inputMode == InputMode.CONTROLLER,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_launch_button")
                )
                ConsoleOsActionButton(
                    label = if (game.isFavorite) "Saved" else "Fav",
                    onClick = { onToggleFavorite(game.id) },
                    accent = Color(0xFFF43F5E),
                    primary = false,
                    leadingIcon = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    buttonGlyph = glyphs.favorite,
                    compact = true,
                    modifier = Modifier.testTag("companion_favorite_button")
                )
                ConsoleOsActionButton(
                    label = "Details",
                    onClick = { onOpenDetails(game.id) },
                    accent = accent,
                    primary = false,
                    leadingIcon = Icons.Rounded.Info,
                    buttonGlyph = glyphs.details,
                    compact = true,
                    modifier = Modifier.testTag("companion_details_button")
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
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgModel = artworkModel(console?.previewCovers?.firstOrNull())
        if (bgModel != null) {
            AsyncImage(
                model = bgModel,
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (console == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                            Text(
                                text = "Infinity-FE Companion Ready",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                        Text(
                            text = "Select a ROM folder in Settings on the Primary screen or tap Apps in the Dock below to launch your favorite Android apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompanionStatCard(
                                label = "Local Games",
                                value = "${uiState.allGamesCount}",
                                color = accent,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionStatCard(
                                label = "Total Playtime",
                                value = formatPlaytime(totalPlaytime),
                                color = InfinityColors.Success,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                // Console Header & Artwork Collage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompanionBadge(text = console.shortName, color = platAccent, filled = true)
                            if (console.usesDualScreen) {
                                CompanionBadge(text = "DUAL-SCREEN", color = InfinityColors.Success)
                            }
                        }
                        Text(
                            text = console.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (console.kind) {
                                ConsoleTileKind.FAVORITES_FOLDER -> "${console.subtitle ?: "${console.gameCount} games"} • Pinned favorites"
                                ConsoleTileKind.RECENT_FOLDER -> "${console.subtitle ?: ""} • Recently launched titles"
                                ConsoleTileKind.COLLECTIONS_FOLDER -> "${console.subtitle ?: ""} • Curated custom game sets"
                                ConsoleTileKind.CONSOLES_FOLDER -> "${console.subtitle ?: "Sorted Consoles"} • ${console.gameCount} total games"
                                ConsoleTileKind.CONSOLE_CATEGORY -> "${console.subtitle ?: console.displayName} • ${console.gameCount} games"
                                ConsoleTileKind.ANDROID_GAMES -> "Detected & selected Android games"
                                ConsoleTileKind.CUSTOM_FOLDER -> "Custom app console folder"
                                ConsoleTileKind.ROM_PLATFORM -> "${console.manufacturer} • ${console.releaseYear}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        defaultEmu?.let { emu ->
                            CompanionBadge(text = "Emulator: ${emu.name}", color = accent)
                        }
                    }

                    if (console.previewCovers.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InfinityColors.SurfaceElevated)
                                    )
                                }
                            }
                        }
                    }
                }

                // Library & System Stats Grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .focusProperties { canFocus = false },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionStatCard(
                            label = if (console.isAndroidApps) "Apps in Folder" else "System Games",
                            value = "${console.gameCount}",
                            color = platAccent,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = if (console.isAndroidApps) "All Android Apps" else "System Playtime",
                            value = if (console.isAndroidApps) "${uiState.androidApps.count { !it.isHidden }}" else formatPlaytime(console.totalPlaytimeSeconds),
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionStatCard(
                            label = "Library Favorites",
                            value = "$favCount",
                            color = Color(0xFFF43F5E),
                            modifier = Modifier.weight(1f)
                        )
                        CompanionStatCard(
                            label = "Total Library Playtime",
                            value = formatPlaytime(totalPlaytime),
                            color = InfinityColors.Success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                ConsoleOsActionButton(
                    label = "OPEN ${console.shortName.uppercase()}",
                    onClick = { onOpenConsole(console.id) },
                    accent = platAccent,
                    primary = true,
                    leadingIcon = Icons.Rounded.FolderOpen,
                    buttonGlyph = glyphs.confirm,
                    isFocused = uiState.coordinator.inputMode == InputMode.CONTROLLER,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_open_console_button")
                )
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
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$folderTitle Inspector",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (selected != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfinityColors.ObsidianContainer,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val bitmap = remember(selected.packageName, selected.icon) {
                        selected.icon?.let { drawableToImageBitmap(it) }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = selected.label,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = accent, modifier = Modifier.size(44.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(selected.label, style = MaterialTheme.typography.titleLarge, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selected.packageName, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompanionStatCard(label = "Folder Items", value = "${apps.size}", color = accent, modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Launches", value = "${selected?.launchCount ?: 0}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
        }
        if (selected != null) {
            ConsoleOsActionButton(
                label = "LAUNCH ${selected.label.uppercase()}",
                onClick = { onLaunchAndroidApp(selected) },
                accent = accent,
                primary = true,
                leadingIcon = Icons.Rounded.PlayArrow,
                buttonGlyph = glyphs.confirm,
                isFocused = uiState.coordinator.inputMode == InputMode.CONTROLLER,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_launch_android_button")
            )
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
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Server Health Strip
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, if (romm.isConnected) InfinityColors.Success.copy(alpha = 0.45f) else InfinityColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (romm.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = if (romm.isConnected) InfinityColors.Success else InfinityColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (romm.isConnected) "RomM Server Connected" else "RomM Server Disconnected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (romm.isConnected) {
                            "${romm.user?.username ?: "User"} @ ${romm.serverUrl}"
                        } else {
                            "Sign in on the Primary screen to browse & download remote ROMs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (romm.isConnected) {
                    CompanionBadge(text = "${romm.platforms.size} sys", color = accent)
                }
            }
        }

        if (!romm.isConnected) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionStatCard(label = "Local ROMs", value = "${uiState.allGamesCount}", color = accent, modifier = Modifier.weight(1f))
                CompanionStatCard(label = "Downloads Queued", value = "${uiState.downloads.count { it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING }}", color = InfinityColors.Warning, modifier = Modifier.weight(1f))
            }
            return
        }

        val showRomDetail = (romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) && romm.selectedRom != null
        if (showRomDetail && romm.selectedRom != null) {
            val rom = romm.selectedRom!!
            val coverReq = rommImageRequest(context, rom.coverUrl, romm.authHeader)
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == rom.id }
            val localInstalled = remember(rom, uiState.allGames) {
                uiState.allGames.any {
                    it.fileName.equals(rom.fileName.trim(), ignoreCase = true) ||
                        (it.title.equals(rom.name.trim(), ignoreCase = true) && it.platformId.equals(rom.platformSlug, ignoreCase = true))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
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
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(rom.platformName, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
                    Text(rom.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompanionBadge(text = formatBytes(rom.sizeBytes), color = InfinityColors.TextSecondary)
                        rom.releaseYear?.let { CompanionBadge(text = "$it", color = InfinityColors.TextSecondary) }
                        rom.regions.firstOrNull()?.takeIf { it.isNotBlank() }?.let { region ->
                            CompanionBadge(text = region.uppercase(), color = InfinityColors.TextSecondary)
                        }
                        if (rom.raGameId != null) {
                            CompanionBadge(text = "RA Trophies", color = InfinityColors.Warning)
                        }
                        if (localInstalled) {
                            CompanionBadge(text = "Installed Locally", color = InfinityColors.Success)
                        }
                        if (activeDl != null && (activeDl.statusEnum == DownloadStatus.DOWNLOADING || activeDl.statusEnum == DownloadStatus.QUEUED)) {
                            CompanionBadge(text = "Downloading ${(activeDl.fraction * 100).toInt()}%", color = accent)
                        }
                    }
                    val metaSubline = buildList {
                        rom.companies.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (rom.genres.isNotEmpty()) add(rom.genres.take(2).joinToString(" • "))
                    }.joinToString("  •  ")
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
                shape = RoundedCornerShape(12.dp),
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
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("REMOTE ROM METADATA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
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
                        maxLines = 2,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionStatCard(label = "Remote ROMs", value = "$totalServerRoms", color = accent, modifier = Modifier.weight(1f))
                CompanionStatCard(label = "Server Archive", value = formatBytes(totalServerBytes), color = InfinityColors.Success, modifier = Modifier.weight(1f))
            }
            if (highlighted != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SELECTED REMOTE CONSOLE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
                        Text(highlighted.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompanionBadge(text = "${highlighted.romCount} Remote ROMs", color = accent)
                            CompanionBadge(text = formatBytes(highlighted.sizeBytes), color = InfinityColors.TextSecondary)
                            CompanionBadge(
                                text = "Local: ${matchedLocalPlatform?.gameCount ?: 0}",
                                color = if ((matchedLocalPlatform?.gameCount ?: 0) > 0) InfinityColors.Success else InfinityColors.TextMuted
                            )
                            CompanionBadge(
                                text = "Folder: ${matchedLocalPlatform?.platform?.primaryEsdeFolder() ?: highlighted.fsSlug}",
                                color = InfinityColors.TextSecondary
                            )
                        }
                        Text(
                            text = if (matchedLocalPlatform != null) {
                                "Downloads from ${highlighted.name} sync directly into your local ${matchedLocalPlatform.platform.displayName} library folder."
                            } else {
                                "Folder slug '${highlighted.fsSlug}' — downloaded games will automatically map into your ROM directory."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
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
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!ra.isLoggedIn) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(28.dp))
                    Text("RetroAchievements Companion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary)
                    Text("Sign in on the Primary screen to see your points, mastery progress, badge wall, and Next Up achievements here.", style = MaterialTheme.typography.bodySmall, color = InfinityColors.TextSecondary)
                }
            }
            return
        }

        // Profile Summary
        val profile = ra.profile
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!profile?.userPicUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = profile?.userPicUrl,
                        contentDescription = ra.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(32.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile?.username ?: ra.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary)
                    val rankText = profile?.rank?.let { "#$it" } ?: "Unranked"
                    Text("${profile?.totalPoints ?: 0} pts • ${profile?.totalTruePoints ?: 0} True • Rank $rankText", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompanionStatCard(label = "Mastered", value = "${ra.masteredCount}", color = Color(0xFFFBBF24), modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Beaten", value = "${ra.beatenCount}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Planned", value = "${ra.activePlannedCount}", color = accent, modifier = Modifier.weight(1f))
        }

        val detail = ra.selectedGameDetail
        val highlightedGame = ra.completionGames.firstOrNull { it.gameId == uiState.coordinator.highlightedRaGameId }
            ?: ra.completionGames.firstOrNull()
        val highlightedAch = detail?.achievements?.firstOrNull { it.id == uiState.coordinator.selectedRaAchievementId }

        if (detail != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        if (!artUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = artUrl,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(detail.consoleName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                            Text(detail.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AsyncImage(
                                    model = highlightedAch.badgeUrl,
                                    contentDescription = highlightedAch.title,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${highlightedAch.title} (${highlightedAch.points} pts)", style = MaterialTheme.typography.labelLarge, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(highlightedAch.description, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    val badges = detail.achievements.take(18)
                    if (badges.isNotEmpty()) {
                        Text("BADGE WALL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextMuted)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                        ) {
                            items(badges, key = { it.id }) { ach ->
                                val badgeUrl = raBadgeUrl(ach.badgeName, ach.isEarned)
                                AsyncImage(
                                    model = badgeUrl,
                                    contentDescription = ach.title,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(InfinityColors.SurfaceElevated)
                                )
                            }
                        }
                    }
                }
            }
        } else if (highlightedGame != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!highlightedGame.imageIconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = highlightedGame.imageIconUrl,
                            contentDescription = highlightedGame.title,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(highlightedGame.consoleName, style = MaterialTheme.typography.labelSmall, color = accent)
                        Text(highlightedGame.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

    val storageVolumes = remember(
        uiState.settings.romRootPath,
        uiState.settings.romRootTreeUri,
        completedCount
    ) {
        readAllStorageVolumes(
            context = context,
            romRootPath = uiState.settings.romRootPath,
            romRootTreeUri = uiState.settings.romRootTreeUri
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompanionStatCard(label = "Active / Queue", value = "${activeList.size}", color = accent, modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Completed", value = "$completedCount", color = InfinityColors.Success, modifier = Modifier.weight(1f))
            CompanionStatCard(
                label = "Throughput",
                value = if (totalSpeed > 0L) "${formatBytes(totalSpeed)}/s" else "Idle",
                color = if (totalSpeed > 0L) accent else InfinityColors.TextMuted,
                modifier = Modifier.weight(1f)
            )
        }

        // Live rolling download speeds graph
        LiveDownloadSpeedGraphCard(
            samples = uiState.downloadSpeedHistory,
            currentBytesPerSec = totalSpeed,
            isActive = activeList.isNotEmpty() || totalSpeed > 0L,
            accent = accent
        )

        // Internal Storage & SD Card usage bars
        MultiStorageVolumesCard(
            volumes = storageVolumes,
            accent = accent
        )

        // Selected Download Card
        if (selectedDownload != null) {
            val e = selectedDownload.entity
            val coverReq = rommImageRequest(context, e.coverUrl, uiState.rommState.authHeader)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (coverReq != null) {
                            AsyncImage(model = coverReq, contentDescription = e.title, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)))
                        } else {
                            Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.platformName, style = MaterialTheme.typography.labelSmall, color = accent)
                            Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${formatBytes(selectedDownload.effectiveDownloaded)} / ${formatBytes(selectedDownload.effectiveTotal)} • ${selectedDownload.statusEnum.name}", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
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
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Batch Media Scrape Running", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent)
                    Text("${scrape.completed}/${scrape.total} • ${scrape.currentTitle.ifBlank { "Working..." }}", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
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
    val freeBytes = remember(uiState.settings.romRootPath) {
        readStorageHeadroom(uiState.settings.romRootPath)?.first
    }
    val focusedCategory = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val activeSubpage = coord.selectedSettingsSubcategory
    val meta = coord.focusedSettingsItemMeta
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val isEditingText = coord.activeTextEditId != null && meta?.fieldId == coord.activeTextEditId

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .verticalScroll(rememberScrollState())
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Telemetry Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompanionStatCard(
                label = if (telemetry.isCharging) "Battery (Charging)" else "Battery",
                value = "${telemetry.batteryPercent}%",
                color = if (telemetry.batteryPercent <= 15) InfinityColors.Danger else InfinityColors.Success,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "Thermal",
                value = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                color = if (telemetry.batteryTempCelsius >= 45f) InfinityColors.Warning else InfinityColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "RAM Used",
                value = if (telemetry.ramTotalMb > 0) "${telemetry.ramUsedMb}/${telemetry.ramTotalMb}MB" else "N/A",
                color = accent,
                modifier = Modifier.weight(1f)
            )
        }

        // Animated Plain-English Live Guide Inspector Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isEditingText) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
            border = BorderStroke(
                width = if (isEditingText) 1.5.dp else 1.dp,
                color = accent.copy(alpha = if (isEditingText) 0.9f else 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_settings_plain_english_guide")
        ) {
            AnimatedContent(
                targetState = Triple(focusedCategory, activeSubpage, meta?.key ?: ""),
                transitionSpec = { ConsoleMotion.crossfadeTransition() },
                label = "companionSettingsInspector"
            ) { (cat, sub, _) ->
                val guide = plainEnglishGuideFor(
                    category = cat,
                    subcategory = sub,
                    focusedMeta = meta,
                    isDetailFocused = coord.settingsDetailFocused,
                    isEditingText = isEditingText,
                    glyphs = glyphs
                )
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = buildString {
                                append(cat.label)
                                if (sub != null) append(" › ${sub.label}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (coord.settingsDetailFocused && meta != null) {
                            val badgeLabel = when {
                                isEditingText -> "EDITING TEXT"
                                meta.opensSubpage -> "SUB-PAGE"
                                meta.kind == SettingsControlKind.TEXT_FIELD -> "TEXT INPUT"
                                meta.kind == SettingsControlKind.STEPPER -> "STEPPER"
                                meta.kind == SettingsControlKind.TOGGLE -> "TOGGLE"
                                meta.kind == SettingsControlKind.ACTION -> "ACTION"
                                else -> "INFO"
                            }
                            CompanionBadge(
                                text = badgeLabel,
                                color = if (isEditingText) InfinityColors.Success else accent,
                                filled = true
                            )
                        }
                    }

                    Text(
                        text = guide.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = guide.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextPrimary.copy(alpha = 0.88f)
                    )

                    if (coord.settingsDetailFocused && meta != null && meta.currentValue.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Current Setting:",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextMuted
                            )
                            CompanionBadge(
                                text = meta.currentValue,
                                color = accent,
                                filled = false
                            )
                        }
                    }

                    val tipLine = guide.tip
                    if (!tipLine.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InfinityColors.SurfaceElevated,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tipLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextPrimary.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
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
                    val glyphStyleLabel = when (uiState.settings.buttonGlyphStyle) {
                        com.infinityfe.app.data.prefs.ButtonGlyphStyle.XBOX -> "Xbox"
                        com.infinityfe.app.data.prefs.ButtonGlyphStyle.NINTENDO -> "Nintendo"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Canvas(modifier = Modifier.size(62.dp)) {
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$glyphStyleLabel Glyphs • Deadzone $deadzonePct%",
                                        style = MaterialTheme.typography.labelLarge,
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
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CompanionBadge(text = "${glyphs.confirm}: OK", color = accent, filled = true)
                                    CompanionBadge(text = "${glyphs.back}: Back", color = InfinityColors.TextSecondary, filled = false)
                                    CompanionBadge(text = "${glyphs.favorite}: Sec", color = InfinityColors.TextSecondary, filled = false)
                                    CompanionBadge(text = "${glyphs.details}: Opts", color = InfinityColors.TextSecondary, filled = false)
                                }
                            }
                        }
                    }
                }

                SettingsCategory.DISPLAY -> {
                    val activeHex = meta?.accentHex ?: uiState.settings.fixedAccentHex
                    val dockApps = uiState.settings.bottomDockPackages
                    val modeEnum = uiState.settings.screenMode
                    val swapped = uiState.settings.isScreenSwapped
                    val activeMode = when {
                        uiState.isVerticalTestActive -> "Portrait Test"
                        modeEnum == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL -> "Dual Screen"
                        else -> "Single Screen"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Clamshell Role & 5-Slot Dock",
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

                                // Mini Clamshell Dual-Screen Diagram
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = accent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.2.dp, accent),
                                            modifier = Modifier.size(width = 76.dp, height = 40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        uiState.isVerticalTestActive -> "TOP / BTM"
                                                        swapped -> "COMPANION"
                                                        else -> "PRIMARY"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(62.dp)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(InfinityColors.BorderSubtle)
                                        )
                                        val bottomActive = uiState.isDualSimulatedOrActive
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (bottomActive) InfinityColors.SurfaceElevated else InfinityColors.OledBlack,
                                            border = BorderStroke(
                                                1.dp,
                                                if (bottomActive) accent.copy(alpha = 0.7f) else InfinityColors.BorderSubtle.copy(alpha = 0.4f)
                                            ),
                                            modifier = Modifier.size(width = 58.dp, height = 36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = when {
                                                        !bottomActive -> "OFF"
                                                        swapped -> "PRIMARY"
                                                        else -> "DOCK"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (bottomActive) InfinityColors.TextPrimary else InfinityColors.TextMuted
                                                )
                                            }
                                        }
                                    }

                                    // 5 Circular Dock Slot Badges
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        dockApps.forEachIndexed { idx, pkg ->
                                            val appLabel = uiState.androidApps.firstOrNull { it.packageName == pkg }?.label
                                            val isPinned = appLabel != null
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isPinned) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
                                                    border = BorderStroke(
                                                        width = if (isPinned) 1.5.dp else 1.dp,
                                                        color = if (isPinned) accent else InfinityColors.BorderSubtle
                                                    ),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = appLabel?.firstOrNull()?.uppercaseChar()?.toString() ?: "${idx + 1}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isPinned) accent else InfinityColors.TextMuted
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = appLabel ?: "Empty",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPinned) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Glowing Neon Accent Swatches Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (uiState.settings.dynamicAccentEnabled) "Theme • Dynamic Artwork" else "OLED Neon Accent",
                                        style = MaterialTheme.typography.labelLarge,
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
                                        val swatchColor = DynamicPaletteExtractor.parseColorSafe(hex, accent)
                                        val selected = !uiState.settings.dynamicAccentEnabled &&
                                            activeHex.equals(hex, ignoreCase = true)
                                        val swatchSize by animateDpAsState(
                                            targetValue = if (selected) 28.dp else 20.dp,
                                            animationSpec = ConsoleMotion.DpFocusSpring,
                                            label = "companionSwatchSize"
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = swatchColor,
                                            border = BorderStroke(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) InfinityColors.TextPrimary else InfinityColors.BorderSubtle
                                            ),
                                            modifier = Modifier.size(swatchSize)
                                        ) {}
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    accent.copy(alpha = 0.25f),
                                                    accent,
                                                    InfinityColors.NeonMagenta.copy(alpha = 0.75f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    val hasScraperKeys = uiState.settings.steamGridDbApiKey.isNotBlank() ||
                        uiState.settings.screenScraperUser.isNotBlank()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Connected Service Status",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompanionStatCard(
                                    label = "RomM Server",
                                    value = if (uiState.rommState.isConnected) "Online" else "Offline",
                                    color = if (uiState.rommState.isConnected) InfinityColors.Success else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "RetroAchievements",
                                    value = if (uiState.raState.isLoggedIn) "${uiState.raState.profile?.totalPoints ?: 0} pts" else "Signed Out",
                                    color = if (uiState.raState.isLoggedIn) accent else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Scrapers",
                                    value = if (hasScraperKeys) "Custom Keys" else "Libretro",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                SettingsCategory.LIBRARY -> {
                    val populatedCount = uiState.platforms.count { it.gameCount > 0 }
                    val customFolders = uiState.platforms.count {
                        it.platform.customFolderPath != null || it.platform.customTreeUri != null
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Local Library Overview",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionStatCard(
                                    label = "Indexed ROMs",
                                    value = "${uiState.allGamesCount}",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Systems",
                                    value = "$populatedCount / ${uiState.platforms.size}",
                                    color = InfinityColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Custom Folders",
                                    value = "$customFolders",
                                    color = if (customFolders > 0) accent else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                SettingsCategory.EMULATORS -> {
                    val explicitEmuCount = uiState.platforms.count { it.platform.defaultEmulatorId != null }
                    val scan = uiState.emulatorScanResult
                    val detectedNames = remember(scan.detectedStandaloneApps) {
                        scan.detectedStandaloneApps
                            .take(4)
                            .joinToString(" • ") { it.displayName.substringBefore(" (") }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.SurfaceObsidian,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionStatCard(
                                    label = "RA Cores",
                                    value = "${scan.detectedCoreCount}",
                                    color = if (scan.detectedCoreCount > 0) InfinityColors.Success else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Standalone Apps",
                                    value = "${scan.detectedStandaloneCount}",
                                    color = if (scan.detectedStandaloneCount > 0) InfinityColors.NeonCyan else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Assigned",
                                    value = "$explicitEmuCount",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (detectedNames.isNotBlank()) {
                                Text(
                                    text = "Detected apps: $detectedNames",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                SettingsCategory.SYSTEM -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionStatCard(
                                    label = "Installed Apps",
                                    value = "${uiState.androidApps.size}",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "App Folders",
                                    value = "${uiState.appFolders.size}",
                                    color = InfinityColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Home Mode",
                                    value = if (uiState.isDefaultHomeLauncher) "Default" else "Ready",
                                    color = if (uiState.isDefaultHomeLauncher) InfinityColors.Success else InfinityColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompanionStatCard(
                                    label = "Collections",
                                    value = "${uiState.collections.size}",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "RA Plan Items",
                                    value = "${uiState.raState.plannedAchievements.size}",
                                    color = InfinityColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionStatCard(
                                    label = "Diagnostic Logs",
                                    value = "${uiState.diagnosticLogs.size}/250",
                                    color = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Displays & Storage Health
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text("System & Service Health", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary)
                }
                val dualLabel = when {
                    uiState.isVerticalTestActive -> "Portrait Test"
                    uiState.isDualScreenActive -> "Active"
                    else -> "Off"
                }
                Text(
                    text = "Displays: ${uiState.topology.allDisplays.size} connected • Dual-Screen: $dualLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary
                )
                Text(
                    text = "ROM Root: ${formatReadableStoragePath(uiState.settings.romRootPath, uiState.settings.romRootTreeUri)}" +
                        (freeBytes?.let { " (${formatBytes(it)} free)" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "RomM: ${if (uiState.rommState.isConnected) "Online" else "Offline"} • RA: ${if (uiState.raState.isLoggedIn) "Signed In" else "Signed Out"} • Logs: ${uiState.diagnosticLogs.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun CompanionStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.ObsidianContainer,
        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        shape = RoundedCornerShape(6.dp),
        color = if (filled) color.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
        border = BorderStroke(1.dp, color.copy(alpha = if (filled) 0.55f else 0.35f))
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
