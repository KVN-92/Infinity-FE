package com.infinityfe.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.infinityfe.app.R
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.romm.ROMM_COLLECTIONS_ID
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.ConsoleCornerHud
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.HolographicGameCoverflowStage
import com.infinityfe.app.ui.components.HolographicGamePosterGrid
import com.infinityfe.app.ui.components.IdleRevealFloatingPromptBar
import com.infinityfe.app.ui.components.LEFT_DRAWER_ALL_APPS_INDEX
import com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
import com.infinityfe.app.ui.components.LOCKED_GRID_ROWS
import com.infinityfe.app.ui.components.LeftEdgeDrawerSwipeZone
import com.infinityfe.app.ui.components.LeftSlideOutPageDrawerOverlay
import com.infinityfe.app.ui.components.LivingFullBleedArtworkBackdrop
import com.infinityfe.app.ui.components.RightEdgeQuickControlsSwipeZone
import com.infinityfe.app.ui.components.RightQuickControlsDrawerOverlay
import com.infinityfe.app.ui.components.RommInstalledMintPip
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_COLUMNS
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_ROWS
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.components.downloadsStudioIllustrationRes
import com.infinityfe.app.ui.components.drawerBackdropBlur
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalFocusMoveNonce
import com.infinityfe.app.ui.theme.LocalFocusTravelDirection
import com.infinityfe.app.ui.theme.LocalIsDualScreenActive
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun SingleScreenHomeScreen(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onSelectSection: (FrontendSection) -> Unit,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseOpenedConsole: () -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    rommContent: @Composable () -> Unit,
    raContent: @Composable () -> Unit,
    downloadsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onAndroidAppSearchQueryChange: (String) -> Unit = {},
    onCloseRommPlatform: () -> Unit = {},
    onSearchRommRoms: (String) -> Unit = {},
    onSelectRommCollection: (Int) -> Unit = {},
    onDownloadRommRom: (RommRom) -> Unit = {},
    onOpenRommGameOptions: ((RommRom) -> Unit)? = null,
    onLaunchLocalGameById: (Long) -> Unit = {},
    onSelectConsoleBrandFilter: (String?) -> Unit = {},
    onSelectRommBrandFilter: (String?) -> Unit = {},
    onCycleConsoleBrowseLayoutMode: () -> Unit = {},
    onCycleGameBrowseLayoutMode: () -> Unit = {},
    rommDetailContent: (@Composable () -> Unit)? = null,
    isDualScreenPrimary: Boolean = false,
    onOpenPageDrawer: () -> Unit = {},
    onClosePageDrawer: () -> Unit = {},
    onSetPageDrawerFocusIndex: (Int) -> Unit = {},
    onActivatePageDrawerSelection: () -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onRequestParentUnlockPin: () -> Unit = {},
    onSelectKidShelfTab: (KidShelfTab) -> Unit = {},
    onStepKidShelfTab: (Int) -> Unit = {},
    onToggleKidBrowseMode: () -> Unit = {},
    onSpinKidMysteryGame: () -> Unit = {},
    onSelectKidAppIndex: (Int, Int) -> Unit = { _, _ -> },
    onLaunchKidAndroidApp: (AndroidAppInfo) -> Unit = {},
    onOpenPageActions: (() -> Unit)? = null,
    onOpenQuickControls: () -> Unit = {},
    onCloseQuickControls: () -> Unit = {},
    onSetQuickControlsFocusIndex: (Int) -> Unit = {},
    onSetQuickBrightness: (Float) -> Unit = {},
    onSetQuickTopBrightness: (Float) -> Unit = {},
    onSetQuickBottomBrightness: (Float) -> Unit = {},
    onSetQuickSystemVolumePercent: (Int) -> Unit = {},
    onSetQuickTopVolumePercent: (Int) -> Unit = {},
    onSetQuickBottomVolumePercent: (Int) -> Unit = {},
    onToggleQuickBrightnessExpanded: () -> Unit = {},
    onToggleQuickVolumeExpanded: () -> Unit = {},
    onToggleQuickMenuMusic: () -> Unit = {},
    onToggleQuickNightDim: () -> Unit = {},
    onCycleQuickShelfView: () -> Unit = {},
    onOpenWifiSettings: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    onTriggerQuickInstantDim: () -> Unit = {}
) {
    val activeChildProfile = uiState.settings.activeChildProfile
    if (activeChildProfile != null && activeChildProfile.usesKidOsChrome) {
        val coordKid = uiState.coordinator
        Box(modifier = modifier.fillMaxSize()) {
            KidOsPrimaryScreen(
                uiState = uiState,
                profile = activeChildProfile,
                onSelectGame = onSelectGame,
                onLaunchGame = onLaunchGame,
                onToggleFavorite = onToggleFavorite,
                onSelectKidShelfTab = onSelectKidShelfTab,
                onStepKidShelfTab = onStepKidShelfTab,
                onToggleKidBrowseMode = onToggleKidBrowseMode,
                onSpinKidMysteryGame = onSpinKidMysteryGame,
                onSelectKidAppIndex = onSelectKidAppIndex,
                onLaunchKidAndroidApp = onLaunchKidAndroidApp,
                onRequestParentUnlockPin = onRequestParentUnlockPin,
                onTouchInput = onTouchInput,
                modifier = Modifier
                    .fillMaxSize()
                    .drawerBackdropBlur(coordKid.isQuickControlsOpen)
            )
            RightEdgeQuickControlsSwipeZone(
                enabled = !coordKid.isQuickControlsOpen && !coordKid.isAppDrawerOpen,
                onOpenQuickControls = onOpenQuickControls,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(9f)
            )
            RightQuickControlsDrawerOverlay(
                visible = coordKid.isQuickControlsOpen,
                focusedIndex = coordKid.quickControlsFocusIndex,
                isControllerMode = coordKid.inputMode == InputMode.CONTROLLER,
                isChildModeActive = true,
                isDualScreenActive = uiState.isDualSimulatedOrActive,
                brightnessFraction = run {
                    val top = coordKid.quickTopBrightnessOverride ?: coordKid.quickBrightnessOverride ?: 0.65f
                    val bot = coordKid.quickBottomBrightnessOverride ?: coordKid.quickBrightnessOverride ?: 0.65f
                    if (uiState.isDualSimulatedOrActive) ((top + bot) * 0.5f) else top
                },
                topBrightnessFraction = coordKid.quickTopBrightnessOverride ?: coordKid.quickBrightnessOverride ?: 0.65f,
                bottomBrightnessFraction = coordKid.quickBottomBrightnessOverride ?: coordKid.quickBrightnessOverride ?: 0.65f,
                systemVolumePercent = coordKid.quickSystemVolumePercent,
                topVolumePercent = coordKid.quickTopVolumePercent,
                bottomVolumePercent = coordKid.quickBottomVolumePercent,
                isBrightnessExpanded = coordKid.isQuickBrightnessExpanded,
                isVolumeExpanded = coordKid.isQuickVolumeExpanded,
                musicEnabled = uiState.settings.homeMusicEnabled,
                nightDimEnabled = uiState.settings.effectiveNightModeDim || coordKid.quickNightDimEnabled,
                activeShelfViewMode = coordKid.gameBrowseLayoutMode,
                telemetry = uiState.telemetry,
                onFocusIndex = onSetQuickControlsFocusIndex,
                onSetBrightness = onSetQuickBrightness,
                onSetTopBrightness = onSetQuickTopBrightness,
                onSetBottomBrightness = onSetQuickBottomBrightness,
                onSetSystemVolumePercent = onSetQuickSystemVolumePercent,
                onSetTopVolumePercent = onSetQuickTopVolumePercent,
                onSetBottomVolumePercent = onSetQuickBottomVolumePercent,
                onToggleBrightnessExpanded = onToggleQuickBrightnessExpanded,
                onToggleVolumeExpanded = onToggleQuickVolumeExpanded,
                onToggleMusic = onToggleQuickMenuMusic,
                onToggleNightDim = onToggleQuickNightDim,
                onCycleShelfView = onCycleQuickShelfView,
                onOpenWifiSettings = onOpenWifiSettings,
                onOpenBluetoothSettings = onOpenBluetoothSettings,
                onTriggerInstantDim = onTriggerQuickInstantDim,
                onDismiss = onCloseQuickControls,
                modifier = Modifier.zIndex(10f)
            )
        }
        return
    }

    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val useTwoPane = metrics.useTwoPaneLandscape
    val showInlineSidePreview = useTwoPane && !isDualScreenPrimary
    val platformsById = remember(uiState.platforms) {
        uiState.platforms.associate { it.platform.id to it.platform }
    }
    val selectedGame = uiState.selectedGame
    val selectedPlatform = selectedGame?.let { platformsById[it.platformId] } ?: uiState.selectedPlatform
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    val hudHeaderMeta: Pair<String?, String?> = when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val openedId = coord.openedConsoleId
            if (openedId == null) {
                if (coord.searchQuery.isNotBlank()) {
                    "Search results" to "${uiState.displayedGames.size} local"
                } else {
                    null to null
                }
            } else {
                val openedTile = uiState.openedFolderTile
                    ?: uiState.consoleTiles.firstOrNull { it.id == openedId }
                if (openedTile != null) {
                    openedTile.displayName to formatConsoleHeaderCount(openedTile)
                } else {
                    null to null
                }
            }
        }
        FrontendSection.ROMM_SERVER -> {
            val romm = uiState.rommState
            if (!romm.isConnected) {
                null to null
            } else {
                val openedPlat = romm.openedPlatform
                val hasClientFilter = coord.rommFilterOnlyLocal || coord.rommFilterRegion != null
                when {
                    openedPlat != null -> {
                        val count = if (hasClientFilter) {
                            uiState.displayedRommRoms.size
                        } else {
                            romm.totalRoms.takeIf { it > 0 } ?: openedPlat.romCount
                        }
                        openedPlat.name to "$count ${if (count == 1) "game" else "games"}"
                    }
                    romm.searchQuery.isNotBlank() -> {
                        val count = if (hasClientFilter) {
                            uiState.displayedRommRoms.size
                        } else {
                            romm.totalRoms.takeIf { it > 0 } ?: uiState.displayedRommRoms.size
                        }
                        "RomM Search" to "$count ${if (count == 1) "game" else "games"}"
                    }
                    else -> null to null
                }
            }
        }
        else -> null to null
    }
    val context = LocalContext.current

    // Soft deeply dimmed blur of focused game cover art behind grids and carousels
    val livingBackdropLocalPath = remember(
        coord.activeSection,
        coord.openedConsoleId,
        coord.searchQuery,
        selectedGame?.coverArtPath,
        selectedGame?.heroArtPath,
        selectedGame?.screenshotPath
    ) {
        val inLocalGames = coord.activeSection == FrontendSection.LOCAL_LIBRARY &&
            (coord.openedConsoleId != null || coord.searchQuery.isNotBlank())
        if (inLocalGames) {
            selectedGame?.coverArtPath ?: selectedGame?.heroArtPath ?: selectedGame?.screenshotPath
        } else null
    }
    val selectedRomForBackdrop = uiState.rommState.selectedRom
    val livingBackdropRommModel = remember(
        coord.activeSection,
        uiState.rommState.openedPlatformId,
        uiState.rommState.searchQuery,
        selectedRomForBackdrop?.coverUrl,
        uiState.rommState.authHeader,
        context
    ) {
        val inRommGames = coord.activeSection == FrontendSection.ROMM_SERVER &&
            uiState.rommState.isConnected &&
            (uiState.rommState.openedPlatformId != null || uiState.rommState.searchQuery.isNotBlank())
        if (inRommGames && selectedRomForBackdrop != null) {
            rommImageRequest(context, selectedRomForBackdrop.coverUrl, uiState.rommState.authHeader, 160, 160)
        } else null
    }

    val isUserActivelyBrowsing by UserInteractionThrottle.observeUserActive(idleTimeoutMs = 1_100L)
        .collectAsState(initial = false)
    val shouldPeekSingleScreenInfo = showInlineSidePreview && !isUserActivelyBrowsing &&
        !coord.isPageDrawerOpen && !coord.isQuickControlsOpen && !coord.isAppDrawerOpen

    val isDrawerBackdropActive = coord.isPageDrawerOpen || coord.isQuickControlsOpen || coord.isAppDrawerOpen

    CompositionLocalProvider(
        LocalFocusTravelDirection provides coord.lastFocusMoveDirection,
        LocalFocusMoveNonce provides coord.focusMoveNonce
    ) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        LivingFullBleedArtworkBackdrop(
            artworkPath = livingBackdropLocalPath,
            customArtworkModel = livingBackdropRommModel,
            accent = accent,
            secondaryAccent = secondaryAccent,
            modifier = Modifier.fillMaxSize()
        )

        AnimatedContent(
            targetState = coord.activeSection,
            transitionSpec = {
                ConsoleMotion.directionalPageTransition(
                    forward = targetState.ordinal >= initialState.ordinal
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .drawerBackdropBlur(isDrawerBackdropActive),
            label = "singleScreenSectionTransition"
        ) { targetSection ->
            when (targetSection) {
                FrontendSection.ROMM_SERVER -> {
                    val romm = uiState.rommState
                    if (!romm.isConnected) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            rommContent()
                        }
                    } else {
                        val isRommSearchOpen = (coord.activeSection == FrontendSection.ROMM_SERVER && coord.pageSearchBarFocused) ||
                            coord.activeTextEditId == "romm_search" ||
                            (coord.activeSection == FrontendSection.ROMM_SERVER && romm.searchQuery.isNotBlank())
                        val isRommAtConsoleLevel1 = romm.openedPlatformId == null && romm.searchQuery.isBlank()

                        AnimatedContent(
                            targetState = !isRommAtConsoleLevel1,
                            transitionSpec = { ConsoleMotion.drillTransition(forward = targetState) },
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds(),
                            label = "rommSectionDrillTransition"
                        ) { inRomsList ->
                            if (!inRomsList) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LocalLibraryHeaderBar(
                                        title = hudHeaderMeta.first.orEmpty(),
                                        subtitle = hudHeaderMeta.second,
                                        isAtRoot = true,
                                        isControllerMode = isControllerMode,
                                        onBack = onCloseRommPlatform,
                                        backLabel = "Library",
                                        searchQuery = romm.searchQuery,
                                        onSearchQueryChange = onSearchRommRoms,
                                        isSearchOpen = isRommSearchOpen,
                                        onOpenSearch = {
                                            onTouchInput()
                                            onBeginTextEdit("romm_search")
                                        },
                                        onCloseSearch = {
                                            onTouchInput()
                                            onSearchRommRoms("")
                                            onEndTextEdit(null)
                                        },
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        searchFieldId = "romm_search",
                                        searchPlaceholder = "Search all RomM games...",
                                        accentColor = accent,
                                        browseLayoutMode = coord.consoleBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleConsoleBrowseLayoutMode,
                                        onOpenPageActions = onOpenPageActions,
                                        brandFilterTiers = uiState.rommConsoleTiers,
                                        activeBrandFilterId = coord.rommBrandFilterId,
                                        onSelectBrandFilter = onSelectRommBrandFilter,
                                        pageCornerName = "RomM"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) {
                                        rommContent()
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LocalLibraryHeaderBar(
                                        title = hudHeaderMeta.first.orEmpty(),
                                        subtitle = hudHeaderMeta.second,
                                        showInlineTitle = true,
                                        isAtRoot = romm.openedPlatformId == null,
                                        pageCornerName = "RomM",
                                        isControllerMode = isControllerMode,
                                        onBack = onCloseRommPlatform,
                                        backLabel = "Library",
                                        searchQuery = romm.searchQuery,
                                        onSearchQueryChange = onSearchRommRoms,
                                        isSearchOpen = isRommSearchOpen,
                                        onOpenSearch = {
                                            onTouchInput()
                                            onBeginTextEdit("romm_search")
                                        },
                                        onCloseSearch = {
                                            onTouchInput()
                                            onSearchRommRoms("")
                                            onEndTextEdit(null)
                                        },
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        searchFieldId = "romm_search",
                                        searchPlaceholder = romm.openedPlatform?.let {
                                            "Search ${it.name}..."
                                        } ?: "Search all RomM games...",
                                        accentColor = accent,
                                        browseLayoutMode = coord.gameBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleGameBrowseLayoutMode,
                                        onOpenPageActions = onOpenPageActions
                                    )

                                    if (romm.openedPlatformId == ROMM_COLLECTIONS_ID && romm.collections.isNotEmpty()) {
                                        RommCollectionsHeaderStrip(
                                            collections = romm.collections,
                                            selectedCollectionId = romm.selectedCollectionId,
                                            accent = accent,
                                            onSelectCollection = onSelectRommCollection
                                        )
                                    }

                                    when {
                                        isDualScreenPrimary || coord.gameBrowseLayoutMode == GameBrowseLayoutMode.COVERFLOW_3D -> {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            ) {
                                                rommContent()
                                            }
                                        }

                                        showInlineSidePreview && rommDetailContent != null -> {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            ) {
                                                AnimatedVisibility(
                                                    visible = shouldPeekSingleScreenInfo && uiState.rommState.selectedRom != null,
                                                    enter = fadeIn(tween(180, easing = ConsoleMotion.GentleEase)) + expandHorizontally(
                                                        animationSpec = ConsoleMotion.IntSizeSpring,
                                                        expandFrom = Alignment.Start
                                                    ),
                                                    exit = fadeOut(tween(150, easing = ConsoleMotion.GentleEase)) + shrinkHorizontally(
                                                        animationSpec = tween(190, easing = ConsoleMotion.EmphasizedEase),
                                                        shrinkTowards = Alignment.Start
                                                    )
                                                ) {
                                                    Row(modifier = Modifier.fillMaxHeight()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(252.dp)
                                                                .fillMaxHeight()
                                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            rommDetailContent()
                                                        }
                                                        FramelessVerticalHairline(alpha = 0.09f)
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                ) {
                                                    rommContent()
                                                }
                                            }
                                        }

                                        else -> {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            ) {
                                                val selectedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
                                                    ?: uiState.displayedRommRoms.firstOrNull()
                                                if (selectedRom != null) {
                                                    val localMatch = uiState.matchedLocalGameByRomId[selectedRom.id]
                                                    val activeDl = uiState.downloads.firstOrNull {
                                                        it.entity.rommRomId == selectedRom.id
                                                    }
                                                    val activeDownload = activeDl?.takeIf {
                                                        it.statusEnum == DownloadStatus.QUEUED ||
                                                            it.statusEnum == DownloadStatus.DOWNLOADING
                                                    }
                                                    val isDownloading = activeDownload != null

                                                    Column(modifier = Modifier.fillMaxWidth()) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(86.dp)
                                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            val bgReq = remember(selectedRom.coverUrl, romm.authHeader) {
                                                                rommImageRequest(context, selectedRom.coverUrl, romm.authHeader, 240, 180)
                                                            }
                                                            if (bgReq != null) {
                                                                Box {
                                                                    AsyncImage(
                                                                        model = bgReq,
                                                                        contentDescription = selectedRom.name,
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier
                                                                            .fillMaxHeight()
                                                                            .aspectRatio(0.72f)
                                                                            .clip(RoundedCornerShape(7.dp))
                                                                    )
                                                                    if (localMatch != null) {
                                                                        RommInstalledMintPip(
                                                                            compact = true,
                                                                            modifier = Modifier
                                                                                .align(Alignment.TopEnd)
                                                                                .padding(3.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = selectedRom.platformName.ifBlank {
                                                                        selectedRom.platformSlug.uppercase()
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontFamily = InfinityMonoFont,
                                                                    color = accent,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                                Text(
                                                                    text = selectedRom.name,
                                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                                        fontFamily = InfinityDisplayFont
                                                                    ),
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = InfinityColors.TextPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = listOfNotNull(
                                                                        selectedRom.regions.firstOrNull()?.takeIf { it.isNotBlank() },
                                                                        selectedRom.releaseYear?.toString(),
                                                                        if (selectedRom.sizeBytes > 0L) formatBytes(selectedRom.sizeBytes) else null,
                                                                        if (localMatch != null) "On Device" else null
                                                                    ).joinToString(" · "),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontFamily = InfinityMonoFont,
                                                                    color = InfinityColors.TextSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (!isControllerMode) {
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    if (localMatch != null) {
                                                                        ConsoleOsActionButton(
                                                                            label = "Play",
                                                                            leadingIcon = Icons.Rounded.PlayArrow,
                                                                            accent = accent,
                                                                            primary = true,
                                                                            compact = true,
                                                                            onClick = { onLaunchLocalGameById(localMatch.id) }
                                                                        )
                                                                    }
                                                                    ConsoleOsActionButton(
                                                                        label = when {
                                                                            activeDownload != null -> "${(activeDownload.fraction * 100).toInt()}%"
                                                                            localMatch != null -> "Options"
                                                                            else -> "Get"
                                                                        },
                                                                        leadingIcon = Icons.Rounded.Download,
                                                                        accent = accent,
                                                                        primary = localMatch == null,
                                                                        compact = true,
                                                                        enabled = !isDownloading,
                                                                        onClick = {
                                                                            (onOpenRommGameOptions ?: onDownloadRommRom).invoke(selectedRom)
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        FramelessHairlineDivider(alpha = 0.08f)
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                ) {
                                                    rommContent()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                FrontendSection.RETRO_ACHIEVEMENTS -> {
                    Box(modifier = Modifier.fillMaxSize()) { raContent() }
                }
                FrontendSection.DOWNLOADS -> {
                    Box(modifier = Modifier.fillMaxSize()) { downloadsContent() }
                }
                FrontendSection.SETTINGS -> {
                    Box(modifier = Modifier.fillMaxSize()) { settingsContent() }
                }
                FrontendSection.LOCAL_LIBRARY -> {
                    val drillTier = remember(coord.openedConsoleId, coord.openedConsoleCategory, coord.inConsolesFolder) {
                        LibraryDrillTier(
                            depth = when {
                                coord.openedConsoleId != null -> 3
                                coord.openedConsoleCategory != null -> 2
                                coord.inConsolesFolder -> 1
                                else -> 0
                            },
                            openedConsoleId = coord.openedConsoleId,
                            inConsolesFolder = coord.inConsolesFolder,
                            categoryId = coord.openedConsoleCategory?.id
                        )
                    }
                    AnimatedContent(
                        targetState = drillTier,
                        transitionSpec = {
                            ConsoleMotion.drillTransition(
                                forward = targetState.depth >= initialState.depth
                            )
                        },
                        contentKey = { "${it.depth}_${it.openedConsoleId.orEmpty()}_${it.categoryId.orEmpty()}" },
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds(),
                        label = "localLibraryDrillTransition"
                    ) { tier ->
                        val isAtConsoleLevel1 = tier.openedConsoleId == null
                        val isAndroidOrCustomFolderOpen = tier.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                            parseCustomFolderId(tier.openedConsoleId) != null

                        val isSearchOpen = coord.pageSearchBarFocused ||
                            coord.activeTextEditId == "library_search" ||
                            (coord.activeSection == FrontendSection.LOCAL_LIBRARY && coord.searchQuery.isNotBlank())
                        val isAndroidSearchOpen = coord.pageSearchBarFocused ||
                            coord.activeTextEditId == "android_apps_search" ||
                            (coord.activeSection == FrontendSection.LOCAL_LIBRARY && coord.androidAppSearchQuery.isNotBlank())

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (isAtConsoleLevel1) {
                                val isGlobalQueryActive = coord.searchQuery.isNotBlank()
                                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    LocalLibraryHeaderBar(
                                        title = if (isGlobalQueryActive) "Search results" else "Consoles",
                                        subtitle = if (isGlobalQueryActive) {
                                            "${uiState.displayedGames.size} local"
                                        } else {
                                            "${uiState.allGamesCount} games"
                                        },
                                        showInlineTitle = isGlobalQueryActive,
                                        isAtRoot = !coord.inConsolesFolder,
                                        isControllerMode = isControllerMode,
                                        onBack = onCloseOpenedConsole,
                                        backLabel = "Library",
                                        searchQuery = coord.searchQuery,
                                        onSearchQueryChange = onSearchQueryChange,
                                        isSearchOpen = isSearchOpen,
                                        onOpenSearch = {
                                            onTouchInput()
                                            onBeginTextEdit("library_search")
                                        },
                                        onCloseSearch = {
                                            onTouchInput()
                                            onSearchQueryChange("")
                                            onEndTextEdit(null)
                                        },
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        searchPlaceholder = if (uiState.rommState.isConnected && uiState.settings.globalSearchIncludeRomm) {
                                            "Search all local & RomM games..."
                                        } else {
                                            "Search all local games..."
                                        },
                                        accentColor = accent,
                                        browseLayoutMode = if (isGlobalQueryActive) coord.gameBrowseLayoutMode else coord.consoleBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = if (isGlobalQueryActive) onCycleGameBrowseLayoutMode else onCycleConsoleBrowseLayoutMode,
                                        onOpenPageActions = onOpenPageActions,
                                        brandFilterTiers = if (isGlobalQueryActive) emptyList() else uiState.consoleTiers,
                                        activeBrandFilterId = coord.consoleBrandFilterId,
                                        onSelectBrandFilter = onSelectConsoleBrandFilter
                                    )

                                    if (isGlobalQueryActive) {
                                        if (uiState.globalSearchRommResults.isNotEmpty()) {
                                            GlobalSearchRommMatchesStrip(
                                                hits = uiState.globalSearchRommResults,
                                                onSelectRommHit = { rom ->
                                                    (onOpenRommGameOptions ?: onDownloadRommRom).invoke(rom)
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        LocalLibraryGameListPane(
                                            games = uiState.displayedGames,
                                            allGamesCount = uiState.allGamesCount,
                                            platformsById = platformsById,
                                            selectedGameId = uiState.selectedGame?.id,
                                            layoutMode = coord.gameBrowseLayoutMode,
                                            gridColumns = LOCKED_GRID_COLUMNS,
                                            gridRows = LOCKED_GRID_ROWS,
                                            isControllerMode = isControllerMode,
                                            accent = accent,
                                            onSelectGame = onSelectGame,
                                            onLaunchGame = onLaunchGame,
                                            onOpenDetails = onOpenDetails,
                                            onOpenSettings = onOpenSettings,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )
                                    } else {
                                        ConsolesCarouselView(
                                            consoles = uiState.consoleTiles,
                                            consoleTiers = uiState.consoleTiers,
                                            highlightedConsoleId = uiState.highlightedConsole?.id,
                                            activeBrandFilterId = coord.consoleBrandFilterId,
                                            onSelectBrandFilter = onSelectConsoleBrandFilter,
                                            layoutMode = coord.consoleBrowseLayoutMode,
                                            isControllerMode = isControllerMode,
                                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                            inConsolesFolder = false,
                                            openedCategory = coord.openedConsoleCategory,
                                            topInsetOverride = 6.dp,
                                            onHighlightConsole = onHighlightConsole,
                                            onOpenConsole = onOpenConsole,
                                            onNavigateBack = onCloseOpenedConsole,
                                            onOpenSettings = onOpenSettings,
                                            onOpenRommServer = onOpenRommServer,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )
                                    }
                                }
                            } else if (isAndroidOrCustomFolderOpen) {
                                val folderTile = uiState.openedFolderTile
                                if (folderTile != null) {
                                    ConsoleDetailHeaderBar(
                                        console = folderTile,
                                        isControllerMode = isControllerMode,
                                        onBackToConsoles = onCloseOpenedConsole,
                                        backLabel = "Library",
                                        searchQuery = coord.androidAppSearchQuery,
                                        onSearchQueryChange = onAndroidAppSearchQueryChange,
                                        isSearchOpen = isAndroidSearchOpen,
                                        onOpenSearch = {
                                            onTouchInput()
                                            onBeginTextEdit("android_apps_search")
                                        },
                                        onCloseSearch = {
                                            onTouchInput()
                                            onAndroidAppSearchQueryChange("")
                                            onEndTextEdit(null)
                                        },
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        searchFieldId = "android_apps_search",
                                        searchPlaceholder = "Search ${folderTile.displayName}...",
                                        onOpenPageActions = onOpenPageActions
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    androidAppsContent()
                                }
                            } else {
                                val openedTile = uiState.openedFolderTile?.takeIf { it.id == tier.openedConsoleId }
                                    ?: uiState.consoleTiles.firstOrNull { it.id == tier.openedConsoleId }
                                if (openedTile != null) {
                                    ConsoleDetailHeaderBar(
                                        console = openedTile,
                                        isControllerMode = isControllerMode,
                                        onBackToConsoles = onCloseOpenedConsole,
                                        backLabel = "Library",
                                        searchQuery = coord.searchQuery,
                                        onSearchQueryChange = onSearchQueryChange,
                                        isSearchOpen = isSearchOpen,
                                        onOpenSearch = {
                                            onTouchInput()
                                            onBeginTextEdit("library_search")
                                        },
                                        onCloseSearch = {
                                            onTouchInput()
                                            onSearchQueryChange("")
                                            onEndTextEdit(null)
                                        },
                                        activeTextEditId = coord.activeTextEditId,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        onTouchInput = onTouchInput,
                                        searchFieldId = "library_search",
                                        searchPlaceholder = "Search ${openedTile.shortName}...",
                                        browseLayoutMode = coord.gameBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleGameBrowseLayoutMode,
                                        onOpenPageActions = onOpenPageActions
                                    )
                                }
                                if (tier.openedConsoleId == COLLECTIONS_FOLDER_ID ||
                                    coord.localLibraryViewMode == LocalLibraryViewMode.COLLECTIONS
                                ) {
                                    CollectionsHeaderStrip(
                                        collections = uiState.collections,
                                        selectedCollectionId = coord.selectedCollectionId,
                                        onSelectCollection = onSelectCollection,
                                        onCreateCollection = onCreateCollection,
                                        onRenameCollection = onRenameCollection,
                                        onDeleteCollection = onDeleteCollection,
                                        isControllerMode = isControllerMode,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        activeTextEditId = coord.activeTextEditId,
                                        modalActionNonce = coord.overlayModalActionNonce,
                                        modalLastAction = coord.overlayModalLastAction,
                                        onSetActiveOverlayModal = onSetActiveOverlayModal,
                                        onBeginTextEdit = onBeginTextEdit,
                                        onEndTextEdit = onEndTextEdit,
                                        onTouchInput = onTouchInput,
                                        isEditLocked = uiState.settings.isDestructiveActionsLocked
                                    )
                                }

                                when {
                                    isDualScreenPrimary || coord.gameBrowseLayoutMode == GameBrowseLayoutMode.COVERFLOW_3D -> {
                                        LocalLibraryGameListPane(
                                            games = uiState.displayedGames,
                                            allGamesCount = uiState.allGamesCount,
                                            platformsById = platformsById,
                                            selectedGameId = uiState.selectedGame?.id,
                                            layoutMode = coord.gameBrowseLayoutMode,
                                            gridColumns = LOCKED_GRID_COLUMNS,
                                            gridRows = LOCKED_GRID_ROWS,
                                            isControllerMode = isControllerMode,
                                            accent = accent,
                                            onSelectGame = onSelectGame,
                                            onLaunchGame = onLaunchGame,
                                            onOpenDetails = onOpenDetails,
                                            onOpenSettings = onOpenSettings,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )
                                    }

                                    useTwoPane -> {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            AnimatedVisibility(
                                                visible = shouldPeekSingleScreenInfo && selectedGame != null,
                                                enter = fadeIn(tween(180, easing = ConsoleMotion.GentleEase)) + expandHorizontally(
                                                    animationSpec = ConsoleMotion.IntSizeSpring,
                                                    expandFrom = Alignment.Start
                                                ),
                                                exit = fadeOut(tween(150, easing = ConsoleMotion.GentleEase)) + shrinkHorizontally(
                                                    animationSpec = tween(190, easing = ConsoleMotion.EmphasizedEase),
                                                    shrinkTowards = Alignment.Start
                                                )
                                            ) {
                                                Row(modifier = Modifier.fillMaxHeight()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(252.dp)
                                                            .fillMaxHeight()
                                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        SingleScreenLandscapeShowcasePane(
                                                            selectedGame = selectedGame,
                                                            selectedPlatform = selectedPlatform,
                                                            resolvedEmulator = resolvedEmulator,
                                                            isControllerMode = isControllerMode,
                                                            isChildMode = uiState.settings.isChildModeActive,
                                                            accent = accent,
                                                            onToggleFavorite = onToggleFavorite,
                                                            onOpenDetails = onOpenDetails
                                                        )
                                                    }
                                                    FramelessVerticalHairline(alpha = 0.09f)
                                                }
                                            }

                                            LocalLibraryGameListPane(
                                                games = uiState.displayedGames,
                                                allGamesCount = uiState.allGamesCount,
                                                platformsById = platformsById,
                                                selectedGameId = uiState.selectedGame?.id,
                                                layoutMode = coord.gameBrowseLayoutMode,
                                                gridColumns = SINGLE_SCREEN_SPLIT_GRID_COLUMNS,
                                                gridRows = SINGLE_SCREEN_SPLIT_GRID_ROWS,
                                                isControllerMode = isControllerMode,
                                                accent = accent,
                                                onSelectGame = onSelectGame,
                                                onLaunchGame = onLaunchGame,
                                                onOpenDetails = onOpenDetails,
                                                onOpenSettings = onOpenSettings,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }

                                    else -> {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            if (selectedGame != null) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(86.dp)
                                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        val coverModel = artworkModel(selectedGame.coverArtPath ?: selectedGame.screenshotPath)
                                                        if (coverModel != null) {
                                                            AsyncImage(
                                                                model = coverModel,
                                                                contentDescription = selectedGame.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxHeight()
                                                                    .aspectRatio(0.72f)
                                                                    .clip(RoundedCornerShape(7.dp))
                                                            )
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = selectedPlatform?.displayName ?: selectedGame.platformId.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontFamily = InfinityMonoFont,
                                                                color = accent,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                text = selectedGame.title,
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    fontFamily = InfinityDisplayFont
                                                                ),
                                                                fontWeight = FontWeight.Bold,
                                                                color = InfinityColors.TextPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = listOfNotNull(
                                                                    selectedGame.region,
                                                                    formatPlaytime(selectedGame.playtimeSeconds),
                                                                    resolvedEmulator?.profile?.name
                                                                ).joinToString(" · "),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontFamily = InfinityMonoFont,
                                                                color = InfinityColors.TextSecondary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (!isControllerMode) {
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                ConsoleOsActionButton(
                                                                    label = "",
                                                                    leadingIcon = if (selectedGame.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                                    accent = InfinityColors.Danger,
                                                                    primary = false,
                                                                    compact = true,
                                                                    onClick = { onToggleFavorite(selectedGame.id) }
                                                                )
                                                                if (!uiState.settings.isChildModeActive) {
                                                                    ConsoleOsActionButton(
                                                                        label = "Details",
                                                                        leadingIcon = Icons.Rounded.Info,
                                                                        accent = accent,
                                                                        primary = false,
                                                                        compact = true,
                                                                        onClick = { onOpenDetails(selectedGame.id) }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    FramelessHairlineDivider(alpha = 0.08f)
                                                }
                                            }

                                            LocalLibraryGameListPane(
                                                games = uiState.displayedGames,
                                                allGamesCount = uiState.allGamesCount,
                                                platformsById = platformsById,
                                                selectedGameId = uiState.selectedGame?.id,
                                                layoutMode = coord.gameBrowseLayoutMode,
                                                isControllerMode = isControllerMode,
                                                accent = accent,
                                                onSelectGame = onSelectGame,
                                                onLaunchGame = onLaunchGame,
                                                onOpenDetails = onOpenDetails,
                                                onOpenSettings = onOpenSettings,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ConsoleCornerHud(
            telemetry = uiState.telemetry,
            hasActiveTransfers = uiState.activeActivityCount > 0,
            activeChildProfileName = uiState.settings.activeChildProfile?.name,
            childRemainingTimeLabel = uiState.childPlaytimeStatus?.formattedRemaining(),
            isGuestModeLocked = uiState.settings.guestModeLocked,
            onRequestParentPinExit = onRequestParentUnlockPin,
            onOpenQuickControls = onOpenQuickControls,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(8f)
        )

        val suppressIdlePrompts = coord.isPageDrawerOpen ||
            coord.isQuickControlsOpen ||
            coord.isAppDrawerOpen ||
            coord.activeOverlayModalKey != null ||
            coord.activeTextEditId != null ||
            uiState.detailGame != null
        IdleRevealFloatingPromptBar(
            prompts = contextButtonPromptsFor(uiState),
            forceHidden = suppressIdlePrompts,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(8f)
        )

        LeftEdgeDrawerSwipeZone(
            enabled = !uiState.settings.isChildModeActive &&
                !coord.isPageDrawerOpen &&
                !coord.isQuickControlsOpen &&
                !coord.isAppDrawerOpen,
            onOpenDrawer = onOpenPageDrawer,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .zIndex(9f)
        )

        RightEdgeQuickControlsSwipeZone(
            enabled = !coord.isQuickControlsOpen &&
                !coord.isPageDrawerOpen &&
                !coord.isAppDrawerOpen,
            onOpenQuickControls = onOpenQuickControls,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .zIndex(9f)
        )

        val drawerBadges = remember(
            uiState.allGamesCount,
            uiState.rommState.isConnected,
            uiState.raState.profile?.totalPoints,
            uiState.activeActivityCount
        ) {
            buildMap {
                if (uiState.allGamesCount > 0) put(FrontendSection.LOCAL_LIBRARY, "${uiState.allGamesCount}")
                if (uiState.rommState.isConnected) put(FrontendSection.ROMM_SERVER, "Live")
                uiState.raState.profile?.totalPoints?.takeIf { it > 0 }?.let {
                    put(FrontendSection.RETRO_ACHIEVEMENTS, "${it}p")
                }
                if (uiState.activeActivityCount > 0) {
                    put(FrontendSection.DOWNLOADS, "${uiState.activeActivityCount}")
                }
            }
        }
        LeftSlideOutPageDrawerOverlay(
            visible = coord.isPageDrawerOpen && !uiState.settings.isChildModeActive,
            activeSection = coord.activeSection,
            focusedIndex = coord.pageDrawerFocusIndex,
            activeActivityCount = uiState.activeActivityCount,
            isControllerMode = isControllerMode,
            pageBadgeCounts = drawerBadges,
            onSelectSection = { section ->
                onClosePageDrawer()
                onSelectSection(section)
            },
            onOpenAllApps = {
                onSetPageDrawerFocusIndex(LEFT_DRAWER_ALL_APPS_INDEX)
                onActivatePageDrawerSelection()
            },
            onFocusIndex = onSetPageDrawerFocusIndex,
            onDismiss = onClosePageDrawer,
            modifier = Modifier.zIndex(10f)
        )

        val activeShelfViewMode = if (coord.activeSection == FrontendSection.LOCAL_LIBRARY && coord.openedConsoleId == null) {
            coord.consoleBrowseLayoutMode
        } else {
            coord.gameBrowseLayoutMode
        }
        RightQuickControlsDrawerOverlay(
            visible = coord.isQuickControlsOpen,
            focusedIndex = coord.quickControlsFocusIndex,
            isControllerMode = isControllerMode,
            isChildModeActive = uiState.settings.isChildModeActive,
            isDualScreenActive = uiState.isDualSimulatedOrActive,
            brightnessFraction = run {
                val top = coord.quickTopBrightnessOverride ?: coord.quickBrightnessOverride ?: 0.65f
                val bot = coord.quickBottomBrightnessOverride ?: coord.quickBrightnessOverride ?: 0.65f
                if (uiState.isDualSimulatedOrActive) ((top + bot) * 0.5f) else top
            },
            topBrightnessFraction = coord.quickTopBrightnessOverride ?: coord.quickBrightnessOverride ?: 0.65f,
            bottomBrightnessFraction = coord.quickBottomBrightnessOverride ?: coord.quickBrightnessOverride ?: 0.65f,
            systemVolumePercent = coord.quickSystemVolumePercent,
            topVolumePercent = coord.quickTopVolumePercent,
            bottomVolumePercent = coord.quickBottomVolumePercent,
            isBrightnessExpanded = coord.isQuickBrightnessExpanded,
            isVolumeExpanded = coord.isQuickVolumeExpanded,
            musicEnabled = uiState.settings.homeMusicEnabled,
            nightDimEnabled = uiState.settings.effectiveNightModeDim || coord.quickNightDimEnabled,
            activeShelfViewMode = activeShelfViewMode,
            telemetry = uiState.telemetry,
            onFocusIndex = onSetQuickControlsFocusIndex,
            onSetBrightness = onSetQuickBrightness,
            onSetTopBrightness = onSetQuickTopBrightness,
            onSetBottomBrightness = onSetQuickBottomBrightness,
            onSetSystemVolumePercent = onSetQuickSystemVolumePercent,
            onSetTopVolumePercent = onSetQuickTopVolumePercent,
            onSetBottomVolumePercent = onSetQuickBottomVolumePercent,
            onToggleBrightnessExpanded = onToggleQuickBrightnessExpanded,
            onToggleVolumeExpanded = onToggleQuickVolumeExpanded,
            onToggleMusic = onToggleQuickMenuMusic,
            onToggleNightDim = onToggleQuickNightDim,
            onCycleShelfView = onCycleQuickShelfView,
            onOpenWifiSettings = onOpenWifiSettings,
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            onTriggerInstantDim = onTriggerQuickInstantDim,
            onDismiss = onCloseQuickControls,
            modifier = Modifier.zIndex(10f)
        )
    }
    }
}

@Composable
private fun GlobalSearchRommMatchesStrip(
    hits: List<RommRom>,
    onSelectRommHit: (RommRom) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("global_search_romm_matches_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = InfinityColors.RommAccent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "RomM (${hits.size})",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.RommAccent
            )
            hits.take(10).forEach { rom ->
                val chipShape = RoundedCornerShape(7.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(chipShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onSelectRommHit(rom) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("global_romm_hit_${rom.id}")
                ) {
                    Text(
                        text = rom.platformSlug.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextMuted
                    )
                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        FramelessHairlineDivider(alpha = 0.07f)
    }
}

@Immutable
private data class LibraryDrillTier(
    val depth: Int,
    val openedConsoleId: String?,
    val inConsolesFolder: Boolean,
    val categoryId: String?
)

@Composable
private fun SingleScreenLandscapeShowcasePane(
    selectedGame: GameEntity?,
    selectedPlatform: PlatformEntity?,
    resolvedEmulator: ResolvedEmulator?,
    isControllerMode: Boolean,
    isChildMode: Boolean = false,
    accent: Color,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit
) {
    AnimatedContent(
        targetState = selectedGame,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        contentKey = { it?.id ?: -1L },
        label = "singleScreenShowcaseGameCrossfade"
    ) { targetGame ->
        if (targetGame == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Select a game to view details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
            return@AnimatedContent
        }

        Box(modifier = Modifier.fillMaxSize()) {
            val bgModel = artworkModel(targetGame.screenshotPath ?: targetGame.heroArtPath ?: targetGame.coverArtPath)
            if (bgModel != null) {
                AsyncImage(
                    model = bgModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .alpha(0.20f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    InfinityColors.ObsidianBase
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val coverModel = artworkModel(targetGame.coverArtPath ?: targetGame.screenshotPath)
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = targetGame.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(96.dp)
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = selectedPlatform?.displayName ?: targetGame.platformId.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = targetGame.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = InfinityDisplayFont
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FramelessHairlineDivider(alpha = 0.08f)

                FramelessHairlineStatStrip(
                    compact = true,
                    stats = listOf(
                        Triple("YEAR", targetGame.releaseDate?.take(4)?.ifBlank { "—" } ?: "—", null),
                        Triple("PLAYTIME", formatPlaytime(targetGame.playtimeSeconds), accent),
                        Triple("EMULATOR", resolvedEmulator?.profile?.name ?: "Auto", null)
                    )
                )

                FramelessHairlineDivider(alpha = 0.08f)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!targetGame.synopsis.isNullOrBlank()) {
                        Text(
                            text = targetGame.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }

                if (!isControllerMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConsoleOsActionButton(
                            label = if (targetGame.isFavorite) "Favorited" else "Favorite",
                            leadingIcon = if (targetGame.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            accent = if (targetGame.isFavorite) InfinityColors.Danger else accent,
                            primary = targetGame.isFavorite,
                            compact = true,
                            onClick = { onToggleFavorite(targetGame.id) },
                            modifier = Modifier.weight(1f)
                        )
                        if (!isChildMode) {
                            ConsoleOsActionButton(
                                label = "Details",
                                leadingIcon = Icons.Rounded.Info,
                                accent = accent,
                                primary = false,
                                compact = true,
                                onClick = { onOpenDetails(targetGame.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalLibraryGameListPane(
    games: List<GameEntity>,
    allGamesCount: Int,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    layoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    gridColumns: Int = LOCKED_GRID_COLUMNS,
    gridRows: Int = LOCKED_GRID_ROWS,
    isControllerMode: Boolean,
    accent: Color,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                games.isEmpty() -> SingleScreenEmptyGamesState(
                    allGamesCount = allGamesCount,
                    isControllerMode = isControllerMode,
                    accent = accent,
                    onOpenSettings = onOpenSettings
                )
                layoutMode == GameBrowseLayoutMode.COVERFLOW_3D -> HolographicGameCoverflowStage(
                    games = games,
                    platformsById = platformsById,
                    selectedGameId = selectedGameId,
                    accent = accent,
                    onSelectGame = onSelectGame,
                    onLaunchGame = onLaunchGame,
                    onOpenDetails = onOpenDetails,
                    modifier = Modifier.fillMaxSize()
                )
                layoutMode == GameBrowseLayoutMode.POSTER_GRID -> HolographicGamePosterGrid(
                    games = games,
                    platformsById = platformsById,
                    selectedGameId = selectedGameId,
                    columns = gridColumns,
                    rows = gridRows,
                    isControllerMode = isControllerMode,
                    accent = accent,
                    onSelectGame = onSelectGame,
                    onLaunchGame = onLaunchGame,
                    onOpenDetails = onOpenDetails,
                    modifier = Modifier.fillMaxSize()
                )
                else -> GameListView(
                    games = games,
                    platformsById = platformsById,
                    selectedGameId = selectedGameId,
                    isControllerMode = isControllerMode,
                    compact = true,
                    onSelectGame = onSelectGame,
                    onLaunchGame = onLaunchGame,
                    onOpenDetails = onOpenDetails,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun SingleScreenEmptyGamesState(
    allGamesCount: Int,
    isControllerMode: Boolean,
    accent: Color,
    onOpenSettings: () -> Unit
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        FramelessIllustratedEmptyState(
            drawableRes = downloadsStudioIllustrationRes(LocalIsDualScreenActive.current),
            title = if (allGamesCount == 0) EMPTY_GAMES_MESSAGE else "No matching games",
            subtitle = if (allGamesCount == 0) {
                "Select your ROM folder in Settings or press Select for options."
            } else {
                "Clear your search or active filter to see more games."
            },
            accent = accent,
            secondaryAccent = secondaryAccent,
            actionContent = if (allGamesCount == 0 && !isControllerMode) {
                {
                    ConsoleOsActionButton(
                        label = "Open Settings",
                        leadingIcon = Icons.Rounded.FolderOpen,
                        accent = accent,
                        primary = true,
                        onClick = onOpenSettings
                    )
                }
            } else null
        )
    }
}
