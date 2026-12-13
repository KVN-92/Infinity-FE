package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.COLLECTIONS_FOLDER_ID
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.romm.ROMM_COLLECTIONS_ID
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.ConsoleCornerHud
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.HolographicGameCoverflowStage
import com.infinityfe.app.ui.components.HolographicGamePosterGrid
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.ui.components.IdleRevealFloatingPromptBar
import com.infinityfe.app.ui.components.LEFT_DRAWER_ALL_APPS_INDEX
import com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
import com.infinityfe.app.ui.components.LOCKED_GRID_ROWS
import com.infinityfe.app.ui.components.LeftEdgeDrawerSwipeZone
import com.infinityfe.app.ui.components.LeftSlideOutPageDrawerOverlay
import com.infinityfe.app.ui.components.LivingFullBleedArtworkBackdrop
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_COLUMNS
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_ROWS
import com.infinityfe.app.ui.components.drawerBackdropBlur

@Composable
fun SingleScreenHomeScreen(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectLocalViewMode: (LocalLibraryViewMode) -> Unit,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseOpenedConsole: () -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCycleSortOrder: () -> Unit,
    onToggleFilterFavorites: () -> Unit,
    onSelectRegionFilter: (String?) -> Unit,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    onDismissStatus: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    rommContent: @Composable () -> Unit,
    raContent: @Composable () -> Unit,
    downloadsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onAndroidAppSearchQueryChange: (String) -> Unit = {},
    onCycleRommSortOrder: () -> Unit = {},
    onToggleAndroidAppSortOrder: () -> Unit = {},
    onCloseRommPlatform: () -> Unit = {},
    onSearchRommRoms: (String) -> Unit = {},
    onSelectRommCollection: (Int) -> Unit = {},
    onDownloadRommRom: (RommRom) -> Unit = {},
    onLaunchLocalGameById: (Long) -> Unit = {},
    onSelectConsoleBrandFilter: (String?) -> Unit = {},
    onSelectRommBrandFilter: (String?) -> Unit = {},
    onCycleConsoleBrowseLayoutMode: () -> Unit = {},
    onCycleGameBrowseLayoutMode: () -> Unit = {},
    rommDetailContent: (@Composable () -> Unit)? = null,
    raDetailContent: (@Composable () -> Unit)? = null,
    downloadsDetailContent: (@Composable () -> Unit)? = null,
    settingsDetailContent: (@Composable () -> Unit)? = null,
    isDualScreenPrimary: Boolean = false,
    onOpenAppDrawer: (() -> Unit)? = null,
    onOpenPageDrawer: () -> Unit = {},
    onClosePageDrawer: () -> Unit = {},
    onSetPageDrawerFocusIndex: (Int) -> Unit = {},
    onActivatePageDrawerSelection: () -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onSetActiveOverlayModal: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onOpenAzQuickJump: () -> Unit = {},
    onOpenSurpriseMe: () -> Unit = {},
    onCycleCompletionStatusFilter: () -> Unit = {},
    onRequestParentUnlockPin: () -> Unit = {},
    onSelectKidShelfTab: (KidShelfTab) -> Unit = {},
    onStepKidShelfTab: (Int) -> Unit = {},
    onToggleKidBrowseMode: () -> Unit = {},
    onSpinKidMysteryGame: () -> Unit = {},
    onSelectKidAppIndex: (Int, Int) -> Unit = { _, _ -> },
    onLaunchKidAndroidApp: (AndroidAppInfo) -> Unit = {}
) {
    val activeChildProfile = uiState.settings.activeChildProfile
    if (activeChildProfile != null && activeChildProfile.usesKidOsChrome) {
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
            modifier = modifier
        )
        return
    }

    val accent = LocalAccentColor.current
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

    val hudHeaderMeta: Triple<String?, String?, Color?> = when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val openedId = coord.openedConsoleId
            if (openedId == null) {
                Triple(null, null, null)
            } else {
                val openedTile = uiState.openedFolderTile
                    ?: uiState.consoleTiles.firstOrNull { it.id == openedId }
                if (openedTile != null) {
                    Triple(
                        openedTile.displayName,
                        formatConsoleHeaderCount(openedTile),
                        DynamicPaletteExtractor.parseColorSafe(openedTile.accentHex, accent)
                    )
                } else {
                    Triple(null, null, null)
                }
            }
        }
        FrontendSection.ROMM_SERVER -> {
            val romm = uiState.rommState
            if (!romm.isConnected) {
                Triple(null, null, null)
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
                        Triple(openedPlat.name, "$count ${if (count == 1) "game" else "games"}", accent)
                    }
                    romm.searchQuery.isNotBlank() -> {
                        val count = if (hasClientFilter) {
                            uiState.displayedRommRoms.size
                        } else {
                            romm.totalRoms.takeIf { it > 0 } ?: uiState.displayedRommRoms.size
                        }
                        Triple("RomM Search", "$count ${if (count == 1) "game" else "games"}", accent)
                    }
                    else -> Triple(null, null, null)
                }
            }
        }
        else -> Triple(null, null, null)
    }
    val primaryRefreshHz = uiState.topology.primaryDisplay?.refreshRateHz?.toInt()?.takeIf { it > 0 } ?: 120
    val context = LocalContext.current

    // Living full-bleed blurred game backdrop inside Local consoles & RomM platforms; soft console glow wash elsewhere
    val livingBackdropLocalPath = remember(
        coord.activeSection,
        coord.openedConsoleId,
        selectedGame?.heroArtPath,
        selectedGame?.coverArtPath,
        selectedGame?.screenshotPath
    ) {
        if (coord.activeSection == FrontendSection.LOCAL_LIBRARY && coord.openedConsoleId != null) {
            selectedGame?.heroArtPath ?: selectedGame?.coverArtPath ?: selectedGame?.screenshotPath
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

    // Single-Screen auto-hide left info panel: hides while browsing, glides in to peek after ~1.1s pause
    val isUserActivelyBrowsing by UserInteractionThrottle.observeUserActive(idleTimeoutMs = 1_100L)
        .collectAsState(initial = false)
    val shouldPeekSingleScreenInfo = showInlineSidePreview && !isUserActivelyBrowsing &&
        !coord.isPageDrawerOpen && !coord.isAppDrawerOpen

    val isDrawerBackdropActive = coord.isPageDrawerOpen || coord.isAppDrawerOpen

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Layer 0: Living dreamy blurred game art backdrop (or soft console color wash at root)
        LivingFullBleedArtworkBackdrop(
            artworkPath = livingBackdropLocalPath,
            customArtworkModel = livingBackdropRommModel,
            accent = accent,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 1: Full-bleed edge-to-edge active page canvas (dims & blurs when left page drawer opens)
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
                                Box(modifier = Modifier.fillMaxSize()) {
                                    rommContent()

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
                                        overlayFloatingSearch = true,
                                        browseLayoutMode = coord.consoleBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleConsoleBrowseLayoutMode,
                                        brandFilterTiers = uiState.rommConsoleTiers,
                                        activeBrandFilterId = coord.rommBrandFilterId,
                                        onSelectBrandFilter = onSelectRommBrandFilter,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .zIndex(4f)
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LocalLibraryHeaderBar(
                                        title = hudHeaderMeta.first.orEmpty(),
                                        subtitle = hudHeaderMeta.second,
                                        showInlineTitle = true,
                                        stylizedConsoleId = romm.openedPlatform?.slug
                                            ?: if (romm.openedPlatformId == ROMM_COLLECTIONS_ID) "collections_folder" else null,
                                        stylizedConsoleKind = if (romm.openedPlatformId == ROMM_COLLECTIONS_ID) {
                                            com.infinityfe.app.ui.viewmodel.ConsoleTileKind.COLLECTIONS_FOLDER
                                        } else {
                                            com.infinityfe.app.ui.viewmodel.ConsoleTileKind.ROM_PLATFORM
                                        },
                                        isAtRoot = romm.openedPlatformId == null,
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
                                        sortOrder = coord.rommSortOrder,
                                        isSortActive = coord.rommSortOrder != GameSortOrder.TITLE_ASC,
                                        onCycleSortOrder = onCycleRommSortOrder,
                                        onOpenAzQuickJump = onOpenAzQuickJump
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
                                                    enter = fadeIn(tween(180)) + expandHorizontally(
                                                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                                        expandFrom = Alignment.Start
                                                    ),
                                                    exit = fadeOut(tween(130)) + shrinkHorizontally(
                                                        animationSpec = tween(150),
                                                        shrinkTowards = Alignment.Start
                                                    )
                                                ) {
                                                    Row(modifier = Modifier.fillMaxHeight()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(248.dp)
                                                                .fillMaxHeight()
                                                                .padding(start = 10.dp, top = 4.dp, bottom = 8.dp, end = 6.dp)
                                                        ) {
                                                            rommDetailContent()
                                                        }
                                                        VerticalDivider(
                                                            thickness = 0.8.dp,
                                                            color = InfinityColors.HairlineBorder,
                                                            modifier = Modifier
                                                                .fillMaxHeight()
                                                                .width(0.8.dp)
                                                        )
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
                                            // Compact single-column fallback mirroring Local Library 104dp banner
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                            ) {
                                                val selectedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
                                                    ?: uiState.displayedRommRoms.firstOrNull()
                                                if (selectedRom != null) {
                                                    val context = LocalContext.current
                                                    val localMatch = uiState.matchedLocalGameByRomId[selectedRom.id]
                                                    val activeDl = uiState.downloads.firstOrNull {
                                                        it.entity.rommRomId == selectedRom.id
                                                    }
                                                    val activeDownload = activeDl?.takeIf {
                                                        it.statusEnum == DownloadStatus.QUEUED ||
                                                            it.statusEnum == DownloadStatus.DOWNLOADING
                                                    }
                                                    val isDownloading = activeDownload != null

                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = InfinityColors.ObsidianContainer,
                                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                                            .height(104.dp)
                                                    ) {
                                                        Box(modifier = Modifier.fillMaxSize()) {
                                                            val bgReq = remember(selectedRom.coverUrl, romm.authHeader) {
                                                                rommImageRequest(context, selectedRom.coverUrl, romm.authHeader, 320, 180)
                                                            }
                                                            if (bgReq != null) {
                                                                AsyncImage(
                                                                    model = bgReq,
                                                                    contentDescription = null,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .alpha(0.28f)
                                                                )
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(
                                                                        Brush.horizontalGradient(
                                                                            listOf(
                                                                                InfinityColors.ObsidianContainer.copy(alpha = 0.96f),
                                                                                InfinityColors.ObsidianContainer.copy(alpha = 0.72f)
                                                                            )
                                                                        )
                                                                    )
                                                            )
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                if (bgReq != null) {
                                                                    AsyncImage(
                                                                        model = bgReq,
                                                                        contentDescription = selectedRom.name,
                                                                        contentScale = ContentScale.Crop,
                                                                        modifier = Modifier
                                                                            .fillMaxHeight()
                                                                            .aspectRatio(0.70f)
                                                                            .clip(RoundedCornerShape(8.dp))
                                                                    )
                                                                }
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = selectedRom.platformName.ifBlank {
                                                                            selectedRom.platformSlug.uppercase()
                                                                        },
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = accent,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                    Text(
                                                                        text = selectedRom.name,
                                                                        style = MaterialTheme.typography.titleMedium,
                                                                        color = InfinityColors.TextPrimary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = listOfNotNull(
                                                                            selectedRom.regions.firstOrNull()?.takeIf { it.isNotBlank() },
                                                                            selectedRom.releaseYear?.toString(),
                                                                            if (selectedRom.sizeBytes > 0L) formatBytes(selectedRom.sizeBytes) else null,
                                                                            if (localMatch != null) "Installed" else null
                                                                        ).joinToString(" • "),
                                                                        style = MaterialTheme.typography.labelSmall,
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
                                                                                localMatch != null -> ""
                                                                                else -> "Get"
                                                                            },
                                                                            leadingIcon = Icons.Rounded.Download,
                                                                            accent = accent,
                                                                            primary = localMatch == null,
                                                                            compact = true,
                                                                            enabled = !isDownloading,
                                                                            onClick = { onDownloadRommRom(selectedRom) }
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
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
                    // Full-width everywhere in both Dual-Screen and Single-Screen; tap/open game for full achievement list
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
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    ConsolesCarouselView(
                                        consoles = uiState.consoleTiles,
                                        consoleTiers = uiState.consoleTiers,
                                        highlightedConsoleId = uiState.highlightedConsole?.id,
                                        activeBrandFilterId = coord.consoleBrandFilterId,
                                        onSelectBrandFilter = onSelectConsoleBrandFilter,
                                        layoutMode = coord.consoleBrowseLayoutMode,
                                        allGamesCount = uiState.allGamesCount,
                                        isControllerMode = isControllerMode,
                                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                        inConsolesFolder = false,
                                        openedCategory = coord.openedConsoleCategory,
                                        onHighlightConsole = onHighlightConsole,
                                        onOpenConsole = onOpenConsole,
                                        onNavigateBack = onCloseOpenedConsole,
                                        onOpenSettings = onOpenSettings,
                                        onOpenRommServer = onOpenRommServer,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    LocalLibraryHeaderBar(
                                        title = if (coord.inConsolesFolder && coord.openedConsoleCategory != null) coord.openedConsoleCategory.displayName else "Consoles",
                                        subtitle = "${uiState.allGamesCount} games",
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
                                        searchPlaceholder = "Search library...",
                                        accentColor = accent,
                                        overlayFloatingSearch = true,
                                        browseLayoutMode = coord.consoleBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleConsoleBrowseLayoutMode,
                                        onOpenSurpriseMe = if (uiState.allGamesCount > 0) onOpenSurpriseMe else null,
                                        brandFilterTiers = uiState.consoleTiers,
                                        activeBrandFilterId = coord.consoleBrandFilterId,
                                        onSelectBrandFilter = onSelectConsoleBrandFilter,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .zIndex(4f)
                                    )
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
                                        sortOrder = if (coord.androidAppSortDescending) GameSortOrder.TITLE_DESC else GameSortOrder.TITLE_ASC,
                                        isSortActive = coord.androidAppSortDescending,
                                        onCycleSortOrder = onToggleAndroidAppSortOrder
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    androidAppsContent()
                                }
                            } else {
                                val openedTile = uiState.openedFolderTile?.takeIf { it.id == tier.openedConsoleId }
                                    ?: uiState.consoleTiles.firstOrNull { it.id == tier.openedConsoleId }
                                val isRecentFolderUntouched = tier.openedConsoleId == RECENT_FOLDER_ID && !coord.recentFolderSortOverridden
                                val effectiveLocalSortOrder = if (isRecentFolderUntouched) {
                                    GameSortOrder.RECENTLY_PLAYED
                                } else {
                                    coord.sortOrder
                                }
                                val isLocalSortHighlighted = !isRecentFolderUntouched && coord.sortOrder != GameSortOrder.TITLE_ASC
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
                                        searchPlaceholder = "Search games...",
                                        browseLayoutMode = coord.gameBrowseLayoutMode,
                                        onCycleBrowseLayoutMode = onCycleGameBrowseLayoutMode,
                                        sortOrder = effectiveLocalSortOrder,
                                        isSortActive = isLocalSortHighlighted,
                                        onCycleSortOrder = onCycleSortOrder,
                                        onOpenAzQuickJump = if (uiState.displayedGames.size > 1) onOpenAzQuickJump else null,
                                        onOpenSurpriseMe = if (uiState.displayedGames.isNotEmpty()) onOpenSurpriseMe else null,
                                        activeCompletionFilterLabel = coord.filterCompletionStatus?.shortBadge,
                                        onCycleCompletionFilter = if (!uiState.settings.isChildModeActive) onCycleCompletionStatusFilter else null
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

                                // Strictly ONE authoritative browse view mounted per layout mode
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
                                        // Single-Screen Grid/List split: Auto-hide smoked-glass info panel on LEFT (peeks when paused), 4x3 grid/list on RIGHT
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            AnimatedVisibility(
                                                visible = shouldPeekSingleScreenInfo && selectedGame != null,
                                                enter = fadeIn(tween(180)) + expandHorizontally(
                                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                                    expandFrom = Alignment.Start
                                                ),
                                                exit = fadeOut(tween(130)) + shrinkHorizontally(
                                                    animationSpec = tween(150),
                                                    shrinkTowards = Alignment.Start
                                                )
                                            ) {
                                                Row(modifier = Modifier.fillMaxHeight()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(248.dp)
                                                            .fillMaxHeight()
                                                            .padding(start = 10.dp, top = 4.dp, bottom = 8.dp, end = 6.dp)
                                                    ) {
                                                        SingleScreenLandscapeShowcasePane(
                                                            selectedGame = selectedGame,
                                                            selectedPlatform = selectedPlatform,
                                                            resolvedEmulator = resolvedEmulator,
                                                            isControllerMode = isControllerMode,
                                                            isChildMode = uiState.settings.isChildModeActive,
                                                            accent = accent,
                                                            onLaunchGame = onLaunchGame,
                                                            onToggleFavorite = onToggleFavorite,
                                                            onOpenDetails = onOpenDetails
                                                        )
                                                    }
                                                    VerticalDivider(
                                                        thickness = 0.8.dp,
                                                        color = InfinityColors.HairlineBorder,
                                                        modifier = Modifier
                                                            .fillMaxHeight()
                                                            .width(0.8.dp)
                                                    )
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
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = InfinityColors.ObsidianContainer,
                                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                                        .height(104.dp)
                                                ) {
                                                    Box(modifier = Modifier.fillMaxSize()) {
                                                        val bgModel = artworkModel(selectedGame.heroArtPath ?: selectedGame.screenshotPath ?: selectedGame.coverArtPath)
                                                        if (bgModel != null) {
                                                            AsyncImage(
                                                                model = bgModel,
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize().alpha(0.28f)
                                                            )
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        listOf(
                                                                            InfinityColors.ObsidianContainer.copy(alpha = 0.96f),
                                                                            InfinityColors.ObsidianContainer.copy(alpha = 0.72f)
                                                                        )
                                                                    )
                                                                )
                                                        )
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            val coverModel = artworkModel(selectedGame.coverArtPath ?: selectedGame.screenshotPath)
                                                            if (coverModel != null) {
                                                                AsyncImage(
                                                                    model = coverModel,
                                                                    contentDescription = selectedGame.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .fillMaxHeight()
                                                                        .aspectRatio(0.70f)
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                )
                                                            }
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = selectedPlatform?.displayName ?: selectedGame.platformId.uppercase(),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = accent,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(
                                                                    text = selectedGame.title,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    color = InfinityColors.TextPrimary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = listOfNotNull(
                                                                        selectedGame.region,
                                                                        formatPlaytime(selectedGame.playtimeSeconds),
                                                                        resolvedEmulator?.profile?.name
                                                                    ).joinToString(" • "),
                                                                    style = MaterialTheme.typography.labelSmall,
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
                                                                            label = "",
                                                                            leadingIcon = Icons.Rounded.Info,
                                                                            accent = accent,
                                                                            primary = false,
                                                                            compact = true,
                                                                            onClick = { onOpenDetails(selectedGame.id) }
                                                                        )
                                                                    }
                                                                    ConsoleOsActionButton(
                                                                        label = "Play",
                                                                        leadingIcon = Icons.Rounded.PlayArrow,
                                                                        accent = accent,
                                                                        primary = true,
                                                                        compact = true,
                                                                        onClick = { onLaunchGame(selectedGame) }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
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

        // Layer 2: Borderless floating top-right Wi-Fi, Battery, and Clock with soft shadow
        ConsoleCornerHud(
            telemetry = uiState.telemetry,
            activeChildProfileName = uiState.settings.activeChildProfile?.name,
            childRemainingTimeLabel = uiState.childPlaytimeStatus?.formattedRemaining(),
            isGuestModeLocked = uiState.settings.guestModeLocked,
            onRequestParentPinExit = onRequestParentUnlockPin,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(8f)
        )

        // Layer 3: 4-second idle-reveal floating frosted controller prompt pills (hidden while actively navigating)
        val suppressIdlePrompts = coord.isPageDrawerOpen ||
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

        // Layer 4: Invisible 24dp left-edge swipe trigger for touch users (zero chrome)
        LeftEdgeDrawerSwipeZone(
            enabled = !uiState.settings.isChildModeActive && !coord.isPageDrawerOpen && !coord.isAppDrawerOpen,
            onOpenDrawer = onOpenPageDrawer,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .zIndex(9f)
        )

        // Layer 5: Full-height edge-anchored deep smoked-glass Left Slide-Out Page Drawer
        LeftSlideOutPageDrawerOverlay(
            visible = coord.isPageDrawerOpen && !uiState.settings.isChildModeActive,
            activeSection = coord.activeSection,
            focusedIndex = coord.pageDrawerFocusIndex,
            activeActivityCount = uiState.activeActivityCount,
            isDualScreenActive = isDualScreenPrimary || uiState.isDualScreenActive,
            isControllerMode = isControllerMode,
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
    onLaunchGame: (GameEntity) -> Unit,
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
                    text = "Pick a game on the left to see its cover and details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
            return@AnimatedContent
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InfinityColors.GlassSurfaceTop,
            border = BorderStroke(
                width = 0.85.dp,
                brush = Brush.verticalGradient(listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim))
            ),
            modifier = Modifier.fillMaxSize()
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bgModel = artworkModel(targetGame.heroArtPath ?: targetGame.screenshotPath ?: targetGame.coverArtPath)
            if (bgModel != null) {
                AsyncImage(
                    model = bgModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.22f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                InfinityColors.DrawerSheetTop.copy(alpha = 0.72f),
                                InfinityColors.DrawerSheetBottom.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val coverModel = artworkModel(targetGame.coverArtPath ?: targetGame.screenshotPath)
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = targetGame.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(104.dp)
                                .aspectRatio(0.70f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = selectedPlatform?.displayName ?: targetGame.platformId.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = targetGame.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                targetGame.region,
                                targetGame.releaseDate?.take(4),
                                formatPlaytime(targetGame.playtimeSeconds),
                                resolvedEmulator?.profile?.name
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!targetGame.synopsis.isNullOrBlank()) {
                        Text(
                            text = targetGame.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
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
                            label = "Launch",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            accent = accent,
                            primary = true,
                            onClick = { onLaunchGame(targetGame) },
                            modifier = Modifier.weight(1f)
                        )
                        ConsoleOsActionButton(
                            label = "",
                            leadingIcon = if (targetGame.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            accent = InfinityColors.Danger,
                            primary = false,
                            onClick = { onToggleFavorite(targetGame.id) }
                        )
                        if (!isChildMode) {
                            ConsoleOsActionButton(
                                label = "",
                                leadingIcon = Icons.Rounded.Info,
                                accent = accent,
                                primary = false,
                                onClick = { onOpenDetails(targetGame.id) }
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
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (allGamesCount == 0) EMPTY_GAMES_MESSAGE else "No matching games",
            style = MaterialTheme.typography.titleLarge,
            color = InfinityColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (allGamesCount == 0 && !isControllerMode) {
            Spacer(Modifier.height(10.dp))
            ConsoleOsActionButton(
                label = "Open Settings",
                leadingIcon = Icons.Rounded.FolderOpen,
                accent = accent,
                primary = true,
                onClick = onOpenSettings
            )
        }
    }
}
