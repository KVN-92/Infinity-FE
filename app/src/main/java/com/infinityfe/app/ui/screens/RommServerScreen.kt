package com.infinityfe.app.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.infinityfe.app.R
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.parseRommPlatformTileId
import com.infinityfe.app.display.rommPlatformTileId
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.romm.ROMM_ALL_PLATFORMS_ID
import com.infinityfe.app.romm.ROMM_COLLECTIONS_ID
import com.infinityfe.app.romm.ROMM_FAVORITES_ID
import com.infinityfe.app.romm.RommCollection
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.isRommQuickViewId
import com.infinityfe.app.ui.components.CartridgeFallbackCover
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineFocusRow
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.HolographicRommCoverflowStage
import com.infinityfe.app.ui.components.HolographicRommPosterGrid
import com.infinityfe.app.ui.components.LOCKED_GRID_COLUMNS
import com.infinityfe.app.ui.components.LOCKED_GRID_ROWS
import com.infinityfe.app.ui.components.LOCKED_LIST_ROWS
import com.infinityfe.app.ui.components.LockedPagedListStage
import com.infinityfe.app.ui.components.RommInstalledMintPip
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_COLUMNS
import com.infinityfe.app.ui.components.SINGLE_SCREEN_SPLIT_GRID_ROWS
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.resolveBoxArtAspectRatio
import com.infinityfe.app.ui.components.resolveConsoleStudioArt
import com.infinityfe.app.ui.components.resolvePlatformSignatureColor
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun RommNavigatorPane(
    uiState: InfinityUiState,
    singleClickOpensPlatform: Boolean,
    showCollectionsStrip: Boolean = false,
    onConnect: (serverUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshPlatforms: () -> Unit,
    onHighlightPlatform: (Int) -> Unit,
    onOpenPlatform: (Int) -> Unit,
    onClosePlatform: () -> Unit,
    onSearchRoms: (String) -> Unit,
    onClearFilters: () -> Unit = {},
    onLoadMoreRoms: () -> Unit,
    onSelectRom: (Int) -> Unit,
    onSelectCollection: (Int) -> Unit = {},
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onSetLoginItemCount: (Int) -> Unit = {},
    onSetLoginAuthMode: (RommAuthMode) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelectBrandFilter: (String?) -> Unit = {},
    onToggleBatchSelectRom: (Int) -> Unit = {},
    onDownloadSelectedBatch: () -> Unit = {},
    onClearBatchSelection: () -> Unit = {},
    onImportFavoritesAndCollections: () -> Unit = {},
    showInlineSearchBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val romm = uiState.rommState
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

    AnimatedContent(
        targetState = romm.isConnected,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        modifier = modifier.fillMaxSize(),
        label = "rommConnectState"
    ) { isConnected ->
        if (!isConnected) {
            RommLoginCard(
                initialUrl = uiState.settings.rommServerUrl,
                initialAuthMode = uiState.settings.rommAuthMode,
                initialUsername = uiState.settings.rommUsername,
                initialPassword = uiState.settings.rommPassword,
                initialToken = uiState.settings.rommApiToken,
                isConnecting = romm.isConnecting,
                errorMessage = romm.errorMessage,
                isControllerMode = isControllerMode,
                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                focusIndex = coord.rommLoginFocusIndex,
                activateNonce = coord.rommLoginActivateNonce,
                stepNonce = coord.rommLoginStepNonce,
                activeTextEditId = coord.activeTextEditId,
                onSetItemCount = onSetLoginItemCount,
                onBeginTextEdit = onBeginTextEdit,
                onEndTextEdit = onEndTextEdit,
                onTouchInput = onTouchInput,
                onConnect = onConnect,
                authModeOverride = coord.rommLoginAuthModeOverride,
                onSelectAuthMode = onSetLoginAuthMode,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val context = LocalContext.current
            var searchDraft by remember(romm.searchQuery) { mutableStateOf(romm.searchQuery) }
            val showRomsList = romm.openedPlatformId != null || romm.searchQuery.isNotBlank()

            Column(modifier = Modifier.fillMaxSize()) {
                if (showInlineSearchBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (romm.openedPlatformId != null && !isControllerMode) {
                            ConsoleOsActionButton(
                                label = "Library",
                                leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                                accent = accent,
                                primary = false,
                                compact = true,
                                onClick = onClosePlatform
                            )
                        }
                        ControllerSearchBar(
                            fieldId = "romm_search",
                            query = searchDraft,
                            onQueryChange = {
                                searchDraft = it
                                onSearchRoms(it)
                            },
                            placeholder = romm.openedPlatform?.name?.let { "Search $it..." } ?: "Search all RomM games...",
                            activeTextEditId = coord.activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && coord.pageSearchBarFocused,
                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FramelessHairlineDivider(alpha = 0.08f)
                }

                if (!romm.errorMessage.isNullOrBlank()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = romm.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.Danger,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        FramelessHairlineDivider(accent = InfinityColors.Danger, alpha = 0.14f)
                    }
                }

                AnimatedContent(
                    targetState = showRomsList,
                    transitionSpec = { ConsoleMotion.drillTransition(forward = targetState) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds(),
                    label = "rommDrillLevel"
                ) { inRomsList ->
                    if (!inRomsList) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (romm.isLoadingPlatforms && romm.platforms.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = accent)
                                }
                            } else if (uiState.rommConsoleTiers.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FramelessIllustratedEmptyState(
                                        drawableRes = R.drawable.img_studio_romm_cloud_blade,
                                        title = "No consoles found on this RomM server",
                                        subtitle = "Add ROMs to your RomM server library or press Select → Refresh Consoles.",
                                        accent = accent,
                                        secondaryAccent = secondaryAccent
                                    )
                                }
                            } else {
                                val highlightedTileId = romm.highlightedPlatform?.id?.let(::rommPlatformTileId)
                                TieredConsolesCarouselView(
                                    tiers = uiState.rommConsoleTiers,
                                    highlightedTileId = highlightedTileId,
                                    isControllerMode = isControllerMode,
                                    buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                    accentOverride = accent,
                                    secondaryAccentOverride = InfinityColors.HolographicViolet,
                                    activeBrandFilterId = coord.rommBrandFilterId,
                                    onSelectBrandFilter = onSelectBrandFilter,
                                    layoutMode = coord.consoleBrowseLayoutMode,
                                    onHighlightTile = { tileId ->
                                        parseRommPlatformTileId(tileId)?.let(onHighlightPlatform)
                                    },
                                    onOpenTile = { tileId ->
                                        parseRommPlatformTileId(tileId)?.let { pid ->
                                            if (singleClickOpensPlatform || pid == romm.highlightedPlatform?.id) {
                                                onOpenPlatform(pid)
                                            } else {
                                                onHighlightPlatform(pid)
                                            }
                                        }
                                    },
                                    topInsetOverride = 4.dp,
                                    testTagPrefix = "romm",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Subtle borderless frosted-glass touch server sync/disconnect capsule
                            if (!isControllerMode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .zIndex(3f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(InfinityColors.ObsidianContainer.copy(alpha = 0.82f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = "RomM Connected",
                                        tint = InfinityColors.DownloadsSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (!uiState.settings.isDestructiveActionsLocked) {
                                        IconButton(
                                            onClick = onImportFavoritesAndCollections,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .focusProperties { canFocus = false }
                                                .testTag("romm_import_favs_collections_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.CloudSync,
                                                contentDescription = "Import RomM Favorites & Collections",
                                                tint = accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onRefreshPlatforms,
                                        modifier = Modifier.size(26.dp).focusProperties { canFocus = false }
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = accent, modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(
                                        onClick = onDisconnect,
                                        modifier = Modifier.size(26.dp).focusProperties { canFocus = false }
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Disconnect", tint = InfinityColors.TextSecondary, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        val displayedRoms = uiState.displayedRommRoms
                        val downloadsByRomId = remember(uiState.downloads) {
                            uiState.downloads.associateBy { it.entity.rommRomId }
                        }
                        val selectedRomIdx = remember(displayedRoms, romm.selectedRom?.id) {
                            displayedRoms.indexOfFirst { it.id == romm.selectedRom?.id }.coerceAtLeast(0)
                        }

                        val batchIds = coord.selectedRommBatchIds
                        val batchBytes = remember(batchIds, romm.roms, displayedRoms) {
                            if (batchIds.isEmpty()) 0L
                            else {
                                val pool = (romm.roms + displayedRoms).distinctBy { it.id }
                                pool.asSequence().filter { it.id in batchIds }.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            if (batchIds.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(accent.copy(alpha = 0.08f))
                                        .testTag("romm_batch_download_bar")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = buildString {
                                                append("${batchIds.size} selected for batch queue")
                                                if (batchBytes > 0L) append(" · ${formatBytes(batchBytes)}")
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ConsoleOsActionButton(
                                                label = "Queue Batch",
                                                leadingIcon = Icons.Rounded.Download,
                                                accent = accent,
                                                primary = true,
                                                compact = true,
                                                onClick = onDownloadSelectedBatch
                                            )
                                            ConsoleOsActionButton(
                                                label = "Clear",
                                                leadingIcon = Icons.Rounded.Close,
                                                accent = InfinityColors.TextSecondary,
                                                primary = false,
                                                compact = true,
                                                onClick = onClearBatchSelection
                                            )
                                        }
                                    }
                                    FramelessHairlineDivider(accent = accent, alpha = 0.16f)
                                }
                            }
                            if (showCollectionsStrip &&
                                romm.openedPlatformId == ROMM_COLLECTIONS_ID &&
                                romm.collections.isNotEmpty()
                            ) {
                                RommCollectionsHeaderStrip(
                                    collections = romm.collections,
                                    selectedCollectionId = romm.selectedCollectionId,
                                    accent = accent,
                                    onSelectCollection = onSelectCollection
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                when {
                                    romm.isLoadingRoms && romm.roms.isEmpty() -> {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = accent)
                                        }
                                    }
                                    displayedRoms.isEmpty() -> {
                                        val hasClientFilter = coord.rommFilterOnlyLocal || coord.rommFilterRegion != null
                                        val emptyMessage = when {
                                            hasClientFilter -> "No matching games for active filters"
                                            romm.openedPlatformId == ROMM_COLLECTIONS_ID -> if (romm.collections.isEmpty()) {
                                                "No lists found on this RomM server"
                                            } else {
                                                "No games in this list"
                                            }
                                            romm.openedPlatformId == ROMM_FAVORITES_ID -> "No favorite games found on server"
                                            else -> "No matching games on server"
                                        }
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            FramelessIllustratedEmptyState(
                                                drawableRes = R.drawable.img_studio_romm_cloud_blade,
                                                title = emptyMessage,
                                                subtitle = if (hasClientFilter) {
                                                    "Clear active region or installed-only filters to browse your full cloud shelf."
                                                } else {
                                                    "Upload ROMs to this platform on your RomM server or refresh your catalog."
                                                },
                                                accent = accent,
                                                secondaryAccent = secondaryAccent,
                                                actionContent = if (hasClientFilter && !isControllerMode) {
                                                    {
                                                        ConsoleOsActionButton(
                                                            label = "Reset Filters",
                                                            accent = accent,
                                                            primary = false,
                                                            compact = true,
                                                            onClick = {
                                                                onTouchInput()
                                                                onClearFilters()
                                                            }
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                    coord.gameBrowseLayoutMode == GameBrowseLayoutMode.COVERFLOW_3D -> {
                                        HolographicRommCoverflowStage(
                                            roms = displayedRoms,
                                            authHeader = romm.authHeader,
                                            selectedRomId = romm.selectedRom?.id,
                                            matchedLocalGameByRomId = uiState.matchedLocalGameByRomId,
                                            downloadsByRomId = downloadsByRomId,
                                            canLoadMore = romm.canLoadMore,
                                            isLoadingMore = romm.isLoadingMore,
                                            accent = accent,
                                            onSelectRom = onSelectRom,
                                            onDownloadRom = onDownloadRom,
                                            onLaunchLocalGame = onLaunchLocalGame,
                                            onLoadMoreRoms = onLoadMoreRoms,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    coord.gameBrowseLayoutMode == GameBrowseLayoutMode.POSTER_GRID -> {
                                        HolographicRommPosterGrid(
                                            roms = displayedRoms,
                                            authHeader = romm.authHeader,
                                            selectedRomId = romm.selectedRom?.id,
                                            matchedLocalGameByRomId = uiState.matchedLocalGameByRomId,
                                            downloadsByRomId = downloadsByRomId,
                                            canLoadMore = romm.canLoadMore,
                                            isLoadingMore = romm.isLoadingMore,
                                            accent = accent,
                                            onSelectRom = onSelectRom,
                                            onDownloadRom = onDownloadRom,
                                            onLaunchLocalGame = onLaunchLocalGame,
                                            onLoadMoreRoms = onLoadMoreRoms,
                                            columns = if (uiState.isDualSimulatedOrActive) LOCKED_GRID_COLUMNS else SINGLE_SCREEN_SPLIT_GRID_COLUMNS,
                                            rows = if (uiState.isDualSimulatedOrActive) LOCKED_GRID_ROWS else SINGLE_SCREEN_SPLIT_GRID_ROWS,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            LockedPagedListStage(
                                                items = displayedRoms,
                                                selectedIndex = selectedRomIdx,
                                                stageTestTag = "romm_roms_vertical_list",
                                                rowsPerPage = LOCKED_LIST_ROWS,
                                                contentPadding = PaddingValues(
                                                    start = 12.dp,
                                                    end = 10.dp,
                                                    top = 2.dp,
                                                    bottom = 6.dp
                                                ),
                                                rowSpacing = 0.dp,
                                                accent = accent,
                                                onSelectIndex = { idx ->
                                                    displayedRoms.getOrNull(idx)?.let { onSelectRom(it.id) }
                                                },
                                                onNearEndPage = {
                                                    if (romm.canLoadMore && !romm.isLoadingMore) {
                                                        onLoadMoreRoms()
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            ) { rom, _ ->
                                                val selected = rom.id == romm.selectedRom?.id
                                                val matchedLocal = uiState.matchedLocalGameByRomId[rom.id]
                                                val activeDownload = downloadsByRomId[rom.id]
                                                RommRomRow(
                                                    context = context,
                                                    rom = rom,
                                                    authHeader = romm.authHeader,
                                                    isSelected = selected,
                                                    isControllerMode = isControllerMode,
                                                    compact = true,
                                                    fillLockedSlot = true,
                                                    matchedLocalGame = matchedLocal,
                                                    downloadEntry = activeDownload,
                                                    isInBatch = rom.id in batchIds,
                                                    onToggleBatch = { onToggleBatchSelectRom(rom.id) },
                                                    onSelectFocus = { onSelectRom(rom.id) },
                                                    onClick = {
                                                        if (selected) {
                                                            onDownloadRom(rom)
                                                        } else {
                                                            onSelectRom(rom.id)
                                                        }
                                                    },
                                                    onDownload = { onDownloadRom(rom) },
                                                    onPlayLocal = { matchedLocal?.let { onLaunchLocalGame(it.id) } }
                                                )
                                            }

                                            if (romm.isLoadingMore) {
                                                CircularProgressIndicator(
                                                    color = accent,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(end = 30.dp, bottom = 10.dp)
                                                        .size(16.dp)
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
        }
    }
}

@Composable
fun RommCollectionsHeaderStrip(
    collections: List<RommCollection>,
    selectedCollectionId: Int?,
    onSelectCollection: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current
) {
    if (collections.isEmpty()) return
    val secondaryAccent = LocalSecondaryAccentColor.current
    val deduplicatedCollections = remember(collections) { collections.distinctBy { it.id } }
    val selectedIndex = remember(deduplicatedCollections, selectedCollectionId) {
        deduplicatedCollections.indexOfFirst { it.id == selectedCollectionId }.coerceAtLeast(0)
    }
    val tabs = remember(deduplicatedCollections) {
        deduplicatedCollections.map { col ->
            FramelessTabItem(
                id = col.id,
                label = col.name,
                countText = col.romCount.takeIf { it > 0 }?.toString(),
                testTag = "romm_collection_pill_${col.id}"
            )
        }
    }
    val effectiveSelectedId = deduplicatedCollections.getOrNull(selectedIndex)?.id ?: return

    FramelessUnderlineTabBar(
        tabs = tabs,
        selectedId = effectiveSelectedId,
        onSelect = onSelectCollection,
        accent = accent,
        secondaryAccent = secondaryAccent,
        showShoulderBumpers = true,
        onStepPrevious = {
            if (selectedIndex > 0) {
                onSelectCollection(deduplicatedCollections[selectedIndex - 1].id)
            }
        },
        onStepNext = {
            if (selectedIndex < deduplicatedCollections.lastIndex) {
                onSelectCollection(deduplicatedCollections[selectedIndex + 1].id)
            }
        },
        lbTestTag = "romm_collections_lb",
        rbTestTag = "romm_collections_rb",
        compact = true,
        drawBottomHairline = true,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
    )
}

@Composable
fun RommTopShowcasePane(
    uiState: InfinityUiState,
    onOpenPlatform: (Int) -> Unit,
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val glyphs = buttonGlyphsFor(
        generation = uiState.settings.resolvedGlyphGeneration,
        swapConfirmBack = uiState.settings.swapConfirmBackButtons
    )
    val romm = uiState.rommState
    val context = LocalContext.current
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER

    val showRomHeaderFilter = romm.openedPlatformId != null || romm.searchQuery.isNotBlank()
    val currentSelectedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
        ?: uiState.displayedRommRoms.firstOrNull()
    val showcaseKey = when {
        !romm.isConnected -> "disconnected"
        showRomHeaderFilter && currentSelectedRom != null -> "rom_${currentSelectedRom.id}"
        showRomHeaderFilter -> "rom_empty"
        else -> "plat_${romm.highlightedPlatform?.id}"
    }

    AnimatedContent(
        targetState = showcaseKey,
        transitionSpec = { ConsoleMotion.crossfadeTransition() },
        modifier = modifier.fillMaxSize(),
        label = "rommTopShowcase"
    ) { targetKey ->
        if (targetKey == "disconnected") {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StudioVignetteIllustration(
                    drawableRes = R.drawable.img_studio_romm_cloud_blade,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "RomM Game Server",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = InfinityDisplayFont),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "Sign in to browse cloud consoles, stream box art, and pull games to your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else if (targetKey == "rom_empty") {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Pick a cloud game to inspect or download",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else if (targetKey.startsWith("rom_")) {
            val selectedRom = currentSelectedRom ?: return@AnimatedContent
            val localMatch = uiState.matchedLocalGameByRomId[selectedRom.id]
                ?: findMatchingLocalGame(selectedRom, uiState.allGames)
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == selectedRom.id }
            val activeDownload = activeDl?.takeIf {
                it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
            }
            val isDownloading = activeDownload != null

            Box(modifier = Modifier.fillMaxSize()) {
                val coverReq = remember(selectedRom.coverUrl, romm.authHeader) {
                    rommImageRequest(context, selectedRom.coverUrl, romm.authHeader, 360, 480)
                }
                if (coverReq != null) {
                    AsyncImage(
                        model = coverReq,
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
                                    listOf(Color.Transparent, InfinityColors.ObsidianBase)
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
                        Box(
                            modifier = Modifier
                                .height(96.dp)
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(InfinityColors.ObsidianElevated)
                        ) {
                            if (coverReq != null) {
                                AsyncImage(
                                    model = coverReq,
                                    contentDescription = selectedRom.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CartridgeFallbackCover(
                                    title = selectedRom.name,
                                    platformShortName = selectedRom.platformSlug.take(5).uppercase(),
                                    consoleColor = accent,
                                    compact = true
                                )
                            }
                            if (localMatch != null) {
                                RommInstalledMintPip(
                                    compact = true,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = selectedRom.platformName.ifBlank { selectedRom.platformSlug.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedRom.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = InfinityDisplayFont),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (localMatch != null) {
                                Text(
                                    text = "ON DEVICE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.DownloadsSecondary
                                )
                            }
                        }
                    }

                    FramelessHairlineDivider(alpha = 0.08f)

                    FramelessHairlineStatStrip(
                        compact = true,
                        stats = listOf(
                            Triple("YEAR", selectedRom.releaseYear?.toString() ?: "—", null),
                            Triple("SIZE", if (selectedRom.sizeBytes > 0L) formatBytes(selectedRom.sizeBytes) else "—", accent),
                            Triple("REGION", selectedRom.regions.firstOrNull()?.takeIf { it.isNotBlank() } ?: "—", null)
                        )
                    )

                    FramelessHairlineDivider(alpha = 0.08f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!selectedRom.summary.isNullOrBlank()) {
                            Text(
                                text = selectedRom.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        Text(
                            text = selectedRom.fileName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            color = InfinityColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeDownload != null) {
                        ThinGlowingProgressBar(
                            fraction = activeDownload.fraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            startColor = accent,
                            endColor = InfinityColors.DownloadsSecondary
                        )
                        val speedStr = activeDownload.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                        Text(
                            text = "${formatBytes(activeDownload.effectiveDownloaded)} / ${formatBytes(activeDownload.effectiveTotal)} $speedStr",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isControllerMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ConsoleOsActionButton(
                                label = when {
                                    isDownloading -> "Downloading..."
                                    localMatch != null -> "Redownload"
                                    else -> "Get"
                                },
                                leadingIcon = Icons.Rounded.Download,
                                accent = accent,
                                primary = localMatch == null,
                                compact = true,
                                enabled = !isDownloading,
                                onClick = { onDownloadRom(selectedRom) },
                                modifier = Modifier.weight(1f)
                            )
                            if (localMatch != null) {
                                ConsoleOsActionButton(
                                    label = "Play",
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    accent = accent,
                                    primary = true,
                                    compact = true,
                                    onClick = { onLaunchLocalGame(localMatch.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val platform = romm.highlightedPlatform
            val highlightedTile = remember(platform?.id, uiState.rommConsoleTiers) {
                val targetId = platform?.id?.let(::rommPlatformTileId)
                uiState.rommConsoleTiers.asSequence().flatMap { it.tiles.asSequence() }
                    .firstOrNull { it.id == targetId }
            }
            if (platform == null || highlightedTile == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Select a RomM console to inspect or browse",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val isQuickView = isRommQuickViewId(platform.id)
                val mappedLocal = if (isQuickView) null else RommPlatformMapper.resolveLocalPlatform(
                    rommSlug = platform.slug,
                    rommFsSlug = platform.fsSlug,
                    rommName = platform.name,
                    localPlatforms = uiState.platforms.map { it.platform }
                )
                val destFolder = if (isQuickView) null else RommPlatformMapper.preferredFolderName(
                    platform.slug,
                    platform.fsSlug,
                    mappedLocal
                )
                val studioRes = remember(highlightedTile.silhouetteId) {
                    resolveConsoleStudioArt(highlightedTile.silhouetteId)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (studioRes != null) {
                        Image(
                            painter = painterResource(studioRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .alpha(0.20f)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${highlightedTile.shortName.uppercase()} · ROMM CLOUD",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        Text(
                            text = platform.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = InfinityDisplayFont),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleLine = when (platform.id) {
                            ROMM_ALL_PLATFORMS_ID -> "Full online library across ${romm.platforms.size} consoles"
                            ROMM_FAVORITES_ID -> "Starred games on your RomM server"
                            ROMM_COLLECTIONS_ID -> "${romm.collections.size} saved game lists"
                            else -> if (mappedLocal != null && mappedLocal.releaseYear > 0) {
                                "${mappedLocal.manufacturer} · ${mappedLocal.releaseYear}"
                            } else {
                                "${highlightedTile.manufacturer} · Cloud Console"
                            }
                        }
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )

                        FramelessHairlineDivider(alpha = 0.08f)

                        val firstLabel = if (platform.id == ROMM_COLLECTIONS_ID) "LISTS" else "GAMES"
                        val firstValue = when (platform.id) {
                            ROMM_COLLECTIONS_ID -> "${romm.collections.size}"
                            ROMM_FAVORITES_ID -> if (romm.openedPlatformId == ROMM_FAVORITES_ID) "${romm.totalRoms}" else "FAVS"
                            else -> "${platform.romCount}"
                        }
                        val secondLabel = if (platform.id == ROMM_ALL_PLATFORMS_ID) "CONSOLES" else "SIZE"
                        val secondValue = when {
                            platform.id == ROMM_ALL_PLATFORMS_ID -> "${romm.platforms.size}"
                            platform.sizeBytes > 0L -> formatBytes(platform.sizeBytes)
                            else -> "—"
                        }
                        FramelessHairlineStatStrip(
                            compact = true,
                            stats = listOf(
                                Triple(firstLabel, firstValue, accent),
                                Triple(secondLabel, secondValue, null)
                            )
                        )

                        if (destFolder != null) {
                            Text(
                                text = "Folder: $destFolder/",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = InfinityColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        ConsoleOsActionButton(
                            label = "OPEN ${highlightedTile.shortName.uppercase()}",
                            onClick = { onOpenPlatform(platform.id) },
                            accent = accent,
                            primary = true,
                            leadingIcon = Icons.Rounded.FolderOpen,
                            buttonGlyph = glyphs.confirm,
                            isFocused = isControllerMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("romm_open_platform_button")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RommRomRow(
    context: Context,
    rom: RommRom,
    authHeader: String?,
    isSelected: Boolean,
    isControllerMode: Boolean,
    compact: Boolean = true,
    fillLockedSlot: Boolean = false,
    matchedLocalGame: GameEntity?,
    downloadEntry: DownloadUiEntry?,
    isInBatch: Boolean = false,
    onToggleBatch: () -> Unit = {},
    onSelectFocus: () -> Unit,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val activeDownload = downloadEntry?.takeIf {
        it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
    }
    val isDownloading = activeDownload != null
    val thumbWidth = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactWidth else UiTokens.GameListThumbWidth
    val thumbHeight = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactHeight else UiTokens.GameListThumbHeight
    val platShort = rom.platformSlug.ifBlank { rom.platformName }.take(6).uppercase()
    val boxAspect = remember(rom.platformSlug) {
        resolveBoxArtAspectRatio(rom.platformSlug).coerceIn(0.64f, 1.32f)
    }
    val cartridgeColor = remember(rom.platformSlug, accent) {
        resolvePlatformSignatureColor(rom.platformSlug, null, accent)
    }

    FramelessHairlineFocusRow(
        focusKey = rom.id,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        secondaryAccent = secondaryAccent,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = !fillLockedSlot,
        drawBottomHairline = true,
        minHeight = if (compact) 48.dp else UiTokens.GameListRowMinHeight,
        onFocused = onSelectFocus,
        modifier = Modifier
            .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("romm_rom_row_${rom.id}")
    ) { isFocused ->
        Column(
            modifier = Modifier
                .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (matchedLocalGame != null) onPlayLocal() else onDownload()
                    }
                ),
            verticalArrangement = if (fillLockedSlot) Arrangement.Center else Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = if (fillLockedSlot) Modifier.weight(1f) else Modifier.fillMaxWidth()
            ) {
                val density = LocalDensity.current
                val targetWPx = remember(thumbWidth, density) { with(density) { thumbWidth.roundToPx() } }
                val targetHPx = remember(thumbHeight, density) { with(density) { thumbHeight.roundToPx() } }
                val coverReq = remember(rom.coverUrl, authHeader, targetWPx, targetHPx) {
                    rommImageRequest(context, rom.coverUrl, authHeader, targetWPx, targetHPx)
                }
                Box(
                    modifier = if (fillLockedSlot) {
                        Modifier
                            .fillMaxHeight(0.88f)
                            .aspectRatio(boxAspect)
                            .widthIn(min = 28.dp, max = 56.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF121620))
                    } else {
                        Modifier
                            .width(thumbWidth)
                            .height(thumbHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF121620))
                    },
                    contentAlignment = Alignment.Center
                ) {
                    if (coverReq != null) {
                        AsyncImage(
                            model = coverReq,
                            contentDescription = rom.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CartridgeFallbackCover(
                            title = rom.name,
                            platformShortName = platShort,
                            consoleColor = cartridgeColor,
                            compact = true
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rom.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = InfinityDisplayFont),
                            fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeDownload != null) {
                            Text(
                                text = "${(activeDownload.fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        if (matchedLocalGame != null) {
                            RommInstalledMintPip(compact = true)
                        }
                    }

                    val meta = remember(
                        platShort,
                        rom.regions,
                        rom.releaseYear,
                        rom.genres,
                        rom.sizeBytes
                    ) {
                        listOfNotNull(
                            platShort,
                            rom.regions.firstOrNull()?.takeIf { it.isNotBlank() },
                            rom.releaseYear?.toString(),
                            rom.genres.firstOrNull()?.takeIf { it.isNotBlank() },
                            if (rom.sizeBytes > 0L) formatBytes(rom.sizeBytes) else null
                        ).joinToString(" · ")
                    }

                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isFocused || isSelected) InfinityColors.TextSecondary else InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isControllerMode) {
                    if (matchedLocalGame == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (isInBatch) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                                .clickable { onToggleBatch() }
                                .testTag("romm_row_batch_${rom.id}")
                        ) {
                            Icon(
                                imageVector = if (isInBatch) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = if (isInBatch) "Remove from Batch" else "Add to Batch Queue",
                                tint = if (isInBatch) accent else InfinityColors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    if (matchedLocalGame != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .clickable { onPlayLocal() }
                                .testTag("romm_row_play_${rom.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play Local",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (isDownloading) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                            .clickable(enabled = !isDownloading) { onDownload() }
                            .testTag("romm_row_download_${rom.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = if (matchedLocalGame != null) "Redownload Game" else "Download Game",
                            tint = if (isDownloading || matchedLocalGame == null) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (activeDownload != null) {
                ThinGlowingProgressBar(
                    fraction = activeDownload.fraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    startColor = accent,
                    endColor = InfinityColors.DownloadsSecondary
                )
            }
        }
    }
}

private fun findMatchingLocalGame(rom: RommRom, allGames: List<GameEntity>): GameEntity? {
    val romFile = rom.fileName.trim()
    val romTitle = rom.name.trim()
    return allGames.firstOrNull { g ->
        g.fileName.equals(romFile, ignoreCase = true) ||
            (g.title.equals(romTitle, ignoreCase = true) &&
                (rom.platformSlug.isBlank() || g.platformId.equals(rom.platformSlug, ignoreCase = true)))
    }
}
