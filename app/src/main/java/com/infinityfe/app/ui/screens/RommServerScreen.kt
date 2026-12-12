package com.infinityfe.app.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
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
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.romm.isRommQuickViewId
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.ConsoleSilhouette
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.HolographicRommCoverflowStage
import com.infinityfe.app.ui.components.HolographicRommPosterGrid
import com.infinityfe.app.ui.components.LOCKED_LIST_ROWS
import com.infinityfe.app.ui.components.LockedPagedListStage
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

fun rommImageRequest(
    context: Context,
    url: String?,
    authHeader: String?,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null
): Any? {
    if (url.isNullOrBlank()) return null
    val builder = ImageRequest.Builder(context)
        .data(url)
        .crossfade(160)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
    if (targetWidthPx != null && targetHeightPx != null && targetWidthPx > 0 && targetHeightPx > 0) {
        builder.size(targetWidthPx, targetHeightPx)
        builder.precision(coil.size.Precision.INEXACT)
    }
    if (!authHeader.isNullOrBlank()) {
        builder.addHeader("Authorization", authHeader)
    }
    return builder.build()
}

@Composable
fun RommNavigatorPane(
    uiState: InfinityUiState,
    singleClickOpensPlatform: Boolean,
    filterHorizontalPadding: Dp = 10.dp,
    showSortIcon: Boolean = false,
    showCollectionsStrip: Boolean = false,
    onConnect: (serverUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshPlatforms: () -> Unit,
    onHighlightPlatform: (Int) -> Unit,
    onOpenPlatform: (Int) -> Unit,
    onClosePlatform: () -> Unit,
    onSearchRoms: (String) -> Unit,
    onCycleSortOrder: () -> Unit = {},
    onToggleFilterLocal: () -> Unit = {},
    onSelectRegionFilter: (String?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onLoadMoreRoms: () -> Unit,
    onSelectRom: (Int) -> Unit,
    onSelectCollection: (Int) -> Unit = {},
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onSetLoginItemCount: (Int) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
    onSelectBrandFilter: (String?) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCycleBrowseLayoutMode: () -> Unit = {},
    showInlineSearchBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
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
                            .padding(horizontal = 12.dp),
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
                            placeholder = if (romm.openedPlatform != null) "Search ${romm.openedPlatform?.name}..." else "Search all RomM games...",
                            activeTextEditId = coord.activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && coord.pageSearchBarFocused,
                            buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                            onTouchInput = onTouchInput,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!romm.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = InfinityColors.Danger.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, InfinityColors.Danger.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = romm.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.Danger,
                            modifier = Modifier.padding(8.dp)
                        )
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
                        // Level 1: 3D Coverflow RomM consoles stage
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (romm.isLoadingPlatforms && romm.platforms.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = accent)
                                }
                            } else if (uiState.rommConsoleTiers.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "No consoles found on this RomM server",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = InfinityColors.TextMuted
                                    )
                                }
                            } else {
                                val rememberedTileByTier = remember(romm.rememberedPlatformIdByTier) {
                                    romm.rememberedPlatformIdByTier.mapValues { (_, pid) -> rommPlatformTileId(pid) }
                                }
                                val highlightedTileId = romm.highlightedPlatform?.id?.let(::rommPlatformTileId)
                                TieredConsolesCarouselView(
                                    tiers = uiState.rommConsoleTiers,
                                    highlightedTileId = highlightedTileId,
                                    rememberedTileIdByTier = rememberedTileByTier,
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
                                    testTagPrefix = "romm",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Subtle touch-only server sync/disconnect capsule at bottom-right
                            if (!isControllerMode) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.86f),
                                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .zIndex(3f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = "RomM Connected",
                                            tint = InfinityColors.Success,
                                            modifier = Modifier.size(13.dp)
                                        )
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
                        }
                    } else {
                        // Level 2: Mirrored Local Library filter pills + single-instance paged ROM stage
                        val displayedRoms = uiState.displayedRommRoms
                        val downloadsByRomId = remember(uiState.downloads) {
                            uiState.downloads.associateBy { it.entity.rommRomId }
                        }
                        val selectedRomIdx = remember(displayedRoms, romm.selectedRom?.id) {
                            displayedRoms.indexOfFirst { it.id == romm.selectedRom?.id }.coerceAtLeast(0)
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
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
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(16.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = emptyMessage,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = InfinityColors.TextSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                            if (hasClientFilter && !isControllerMode) {
                                                Spacer(Modifier.height(10.dp))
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
                                                    start = UiTokens.GameListHorizontalInset,
                                                    end = 8.dp,
                                                    top = UiTokens.GameListVerticalPadding,
                                                    bottom = 10.dp
                                                ),
                                                rowSpacing = 6.dp,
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
                                                    onSelectFocus = { onSelectRom(rom.id) },
                                                    onClick = {
                                                        if (selected) {
                                                            if (matchedLocal != null) onLaunchLocalGame(matchedLocal.id)
                                                            else onDownloadRom(rom)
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
    collections: List<com.infinityfe.app.romm.RommCollection>,
    selectedCollectionId: Int?,
    accent: Color = LocalAccentColor.current,
    onSelectCollection: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (collections.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        collections.forEach { col ->
            val selected = col.id == selectedCollectionId
            val label = if (col.romCount > 0) "${col.name} (${col.romCount})" else col.name
            ConsoleOsPill(
                label = label,
                selected = selected,
                onClick = { onSelectCollection(col.id) },
                accent = accent,
                modifier = Modifier.testTag("romm_collection_pill_${col.id}")
            )
        }
    }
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
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                InfinityCard(
                    isHighlighted = true,
                    accent = accent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        InfinityIconBadge(
                            icon = Icons.Rounded.CloudDownload,
                            accent = accent,
                            isFocused = true,
                            size = 56.dp,
                            iconSize = 30.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Text("RomM Game Server", style = MaterialTheme.typography.headlineMedium, color = InfinityColors.TextPrimary)
                        Text(
                            text = "Sign in to your home RomM server on the control panel to browse your consoles, search games, and download them straight to your device library.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
        } else if (targetKey == "rom_empty") {
            InfinityCard(
                accent = accent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Pick a game on the left to inspect or download",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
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

            // Exact mirror of SingleScreenLandscapeShowcasePane with unified obsidian accent & download/play actions
            InfinityCard(
                isHighlighted = true,
                accent = accent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val coverReq = rommImageRequest(context, selectedRom.coverUrl, romm.authHeader)
                    if (coverReq != null) {
                        AsyncImage(
                            model = coverReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().alpha(0.24f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        InfinityColors.SurfaceObsidian.copy(alpha = 0.72f),
                                        InfinityColors.SurfaceObsidian.copy(alpha = 0.96f)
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
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .height(104.dp)
                                    .aspectRatio(0.70f)
                            ) {
                                if (coverReq != null) {
                                    AsyncImage(
                                        model = coverReq,
                                        contentDescription = selectedRom.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = selectedRom.platformSlug.take(5).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = selectedRom.platformName.ifBlank { selectedRom.platformSlug.uppercase() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedRom.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOfNotNull(
                                    selectedRom.regions.firstOrNull()?.takeIf { it.isNotBlank() },
                                    selectedRom.releaseYear?.toString(),
                                    if (selectedRom.sizeBytes > 0L) formatBytes(selectedRom.sizeBytes) else null,
                                    selectedRom.genres.firstOrNull()?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (localMatch != null || selectedRom.raGameId != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (localMatch != null) {
                                            RommBadge("IN LOCAL LIBRARY", InfinityColors.Success, filled = true)
                                        }
                                        if (selectedRom.raGameId != null) {
                                            RommBadge("RA", accent, filled = false)
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!selectedRom.summary.isNullOrBlank()) {
                                Text(
                                    text = selectedRom.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            Text(
                                text = "File: ${selectedRom.fileName}${if (selectedRom.isMultiFile) " (Multi-File)" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = InfinityColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (activeDownload != null) {
                            LinearProgressIndicator(
                                progress = { activeDownload.fraction },
                                color = accent,
                                trackColor = InfinityColors.TrackGraphite,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val speedStr = activeDownload.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                            Text(
                                text = "Downloading ${formatBytes(activeDownload.effectiveDownloaded)} / ${formatBytes(activeDownload.effectiveTotal)} $speedStr",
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
                                        else -> "Download Game"
                                    },
                                    leadingIcon = Icons.Rounded.Download,
                                    accent = accent,
                                    primary = localMatch == null,
                                    enabled = !isDownloading,
                                    onClick = { onDownloadRom(selectedRom) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (localMatch != null) {
                                    ConsoleOsActionButton(
                                        label = "Play Now",
                                        leadingIcon = Icons.Rounded.PlayArrow,
                                        accent = accent,
                                        primary = true,
                                        onClick = { onLaunchLocalGame(localMatch.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Level 1 Platform Overview: Exact mirror of SingleScreenConsoleOverviewPane
            val platform = romm.highlightedPlatform
            val highlightedTile = remember(platform?.id, uiState.rommConsoleTiers) {
                val targetId = platform?.id?.let(::rommPlatformTileId)
                uiState.rommConsoleTiers.asSequence().flatMap { it.tiles.asSequence() }
                    .firstOrNull { it.id == targetId }
            }
            if (platform == null || highlightedTile == null) {
                InfinityCard(
                    accent = accent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Select a RomM console on the right to inspect or browse",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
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

                InfinityCard(
                    isHighlighted = true,
                    accent = accent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Subtle hardware silhouette watermark in bottom-right background
                        ConsoleSilhouette(
                            consoleId = highlightedTile.silhouetteId,
                            kind = highlightedTile.kind,
                            accentColor = accent,
                            isFocused = true,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 48.dp)
                                .size(112.dp)
                                .alpha(0.24f)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF07090F),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .width(62.dp)
                                        .height(44.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 3.dp, vertical = 2.dp)
                                    ) {
                                        ConsoleSilhouette(
                                            consoleId = highlightedTile.silhouetteId,
                                            kind = highlightedTile.kind,
                                            accentColor = accent,
                                            isFocused = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                InfinityPillBadge(
                                    text = highlightedTile.shortName.uppercase(),
                                    accent = accent,
                                    filled = true,
                                    monospace = true
                                )
                                InfinityPillBadge(
                                    text = "ROMM SERVER",
                                    accent = InfinityColors.TextSecondary,
                                    filled = false,
                                    monospace = true
                                )
                            }

                            Text(
                                text = platform.name,
                                style = MaterialTheme.typography.headlineSmall,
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
                                    "${mappedLocal.manufacturer} • ${mappedLocal.releaseYear}"
                                } else {
                                    "${highlightedTile.manufacturer} • Online Console"
                                }
                            }
                            Text(
                                text = subtitleLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val firstLabel = if (platform.id == ROMM_COLLECTIONS_ID) "LISTS" else "GAMES"
                                val firstValue = when (platform.id) {
                                    ROMM_COLLECTIONS_ID -> "${romm.collections.size}"
                                    ROMM_FAVORITES_ID -> if (romm.openedPlatformId == ROMM_FAVORITES_ID) "${romm.totalRoms}" else "FAVS"
                                    else -> "${platform.romCount}"
                                }
                                InfinityCard(
                                    accent = accent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(firstLabel, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
                                        Text(
                                            text = firstValue,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                }
                                val secondLabel = if (platform.id == ROMM_ALL_PLATFORMS_ID) "CONSOLES" else "SIZE"
                                val secondValue = when {
                                    platform.id == ROMM_ALL_PLATFORMS_ID -> "${romm.platforms.size}"
                                    platform.sizeBytes > 0L -> formatBytes(platform.sizeBytes)
                                    else -> "—"
                                }
                                InfinityCard(
                                    accent = accent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(secondLabel, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted)
                                        Text(
                                            text = secondValue,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (destFolder != null) {
                                Text(
                                    text = "Folder: $destFolder/",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextSecondary,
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
}

@Composable
private fun RommLoginCard(
    initialUrl: String,
    initialAuthMode: RommAuthMode,
    initialUsername: String,
    initialPassword: String,
    initialToken: String,
    isConnecting: Boolean,
    errorMessage: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    focusIndex: Int,
    activateNonce: Int,
    stepNonce: Int,
    activeTextEditId: String?,
    onSetItemCount: (Int) -> Unit,
    onBeginTextEdit: (String) -> Unit,
    onEndTextEdit: (String?) -> Unit,
    onTouchInput: () -> Unit,
    onConnect: (String, RommAuthMode, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var serverUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var authMode by remember(initialAuthMode) { mutableStateOf(initialAuthMode) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember(initialPassword) { mutableStateOf(initialPassword) }
    var apiToken by remember(initialToken) { mutableStateOf(initialToken) }

    val itemCount = if (authMode == RommAuthMode.CREDENTIALS) 5 else 4
    val safeFocus = focusIndex.coerceIn(0, itemCount - 1)
    LaunchedEffect(itemCount) {
        onSetItemCount(itemCount)
    }

    val currentSafeFocus by rememberUpdatedState(safeFocus)
    val currentAuthMode by rememberUpdatedState(authMode)
    val currentServerUrl by rememberUpdatedState(serverUrl)
    val currentUsername by rememberUpdatedState(username)
    val currentPassword by rememberUpdatedState(password)
    val currentApiToken by rememberUpdatedState(apiToken)
    val currentIsConnecting by rememberUpdatedState(isConnecting)
    val currentOnBeginTextEdit by rememberUpdatedState(onBeginTextEdit)
    val currentOnConnect by rememberUpdatedState(onConnect)

    var handledActivateNonce by remember { mutableIntStateOf(activateNonce) }
    LaunchedEffect(activateNonce) {
        if (activateNonce > handledActivateNonce) {
            handledActivateNonce = activateNonce
            val focus = currentSafeFocus
            val mode = currentAuthMode
            when {
                focus == 0 -> currentOnBeginTextEdit("romm_login_url")
                focus == 1 -> authMode = if (mode == RommAuthMode.CREDENTIALS) RommAuthMode.API_TOKEN else RommAuthMode.CREDENTIALS
                mode == RommAuthMode.CREDENTIALS && focus == 2 -> currentOnBeginTextEdit("romm_login_user")
                mode == RommAuthMode.CREDENTIALS && focus == 3 -> currentOnBeginTextEdit("romm_login_pass")
                mode == RommAuthMode.API_TOKEN && focus == 2 -> currentOnBeginTextEdit("romm_login_token")
                else -> if (!currentIsConnecting) {
                    currentOnConnect(currentServerUrl, mode, currentUsername, currentPassword, currentApiToken)
                }
            }
        }
    }

    var handledStepNonce by remember { mutableIntStateOf(stepNonce) }
    LaunchedEffect(stepNonce) {
        if (stepNonce > handledStepNonce) {
            handledStepNonce = stepNonce
            if (currentSafeFocus == 1) {
                authMode = if (currentAuthMode == RommAuthMode.CREDENTIALS) RommAuthMode.API_TOKEN else RommAuthMode.CREDENTIALS
            }
        }
    }

    val secondaryAccent = com.infinityfe.app.ui.theme.LocalSecondaryAccentColor.current
    val connectIdx = itemCount - 1
    val liveStatus = when {
        isConnecting -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.CONNECTING,
            message = "Saving and connecting to ${serverUrl.ifBlank { "RomM server" }}..."
        )
        !errorMessage.isNullOrBlank() -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.ERROR,
            message = errorMessage
        )
        else -> com.infinityfe.app.ui.components.ServiceConnectionStatus(
            phase = com.infinityfe.app.ui.components.ConnectionTestPhase.IDLE,
            message = "Credentials save automatically and verify against your RomM server"
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent, secondaryAccent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val isSplitLayout = maxWidth >= 560.dp

        @Composable
        fun RommHeroPanel(panelModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.55f),
                            secondaryAccent.copy(alpha = 0.28f),
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = panelModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.semanticGlassTop(accent, 0.20f),
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSplitLayout) 50.dp else 42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.34f),
                                            secondaryAccent.copy(alpha = 0.14f),
                                            InfinityColors.ObsidianBase
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxSize()
                            ) {}
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(if (isSplitLayout) 26.dp else 22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            com.infinityfe.app.ui.components.InfinityPillBadge(
                                text = "SELF-HOSTED LIBRARY",
                                accent = accent,
                                filled = false,
                                compact = true,
                                monospace = true
                            )
                            Text(
                                text = "RomM Server",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }

                    Text(
                        text = "Browse your home collection, pull box art automatically, and download ROMs directly to your console folders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )

                    // URL Format Hints card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfinityColors.ObsidianBase.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "URL FORMAT HINTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "LAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextMuted
                                )
                                Text(
                                    text = "http://192.168.1.50:8080",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TLS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextMuted
                                )
                                Text(
                                    text = "https://romm.example.com",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = InfinityMonoFont,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Live status chip on Hero Panel
                    val statusTint = when (liveStatus.phase) {
                        com.infinityfe.app.ui.components.ConnectionTestPhase.CONNECTING -> accent
                        com.infinityfe.app.ui.components.ConnectionTestPhase.ERROR -> InfinityColors.Danger
                        else -> InfinityColors.TextMuted
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusTint.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusTint)
                            )
                        }
                        Text(
                            text = when {
                                isConnecting -> "Connecting to server..."
                                !errorMessage.isNullOrBlank() -> "Connection failed — check URL or sign-in"
                                else -> "Ready to connect • Supports OAuth & rmm_ tokens"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!errorMessage.isNullOrBlank()) InfinityColors.Danger else InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        @Composable
        fun RommGlassForm(formModifier: Modifier) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                modifier = formModifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    InfinityColors.GlassSurfaceTop,
                                    InfinityColors.GlassSurfaceBottom
                                )
                            )
                        )
                        .padding(if (isSplitLayout) 18.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SERVER SIGN-IN",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        com.infinityfe.app.ui.components.InfinityPillBadge(
                            text = if (authMode == RommAuthMode.CREDENTIALS) "PASSWORD" else "API TOKEN",
                            accent = InfinityColors.ActiveSelectionPaleYellow,
                            filled = false,
                            compact = true,
                            monospace = true
                        )
                    }

                    val nextAfterUrl = if (authMode == RommAuthMode.CREDENTIALS) "romm_login_user" else "romm_login_token"
                    ControllerTextFieldRow(
                        fieldId = "romm_login_url",
                        label = "Server Web Address",
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 0,
                        buttonGlyphStyle = buttonGlyphStyle,
                        leadingIcon = Icons.Rounded.Edit,
                        placeholder = UiTokens.RommUrlPlaceholder,
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                        nextFieldId = nextAfterUrl,
                        onTouchInput = onTouchInput
                    )

                    // Segmented Auth Pill Switcher (focus index 1)
                    val isAuthSwitcherFocused = isControllerMode && safeFocus == 1
                    ConsoleFocusItem(
                        focusKey = "romm_auth_mode_switcher",
                        isSelected = isAuthSwitcherFocused,
                        isControllerMode = isControllerMode,
                        accent = accent,
                        shape = RoundedCornerShape(12.dp),
                        focusedScale = 1.015f,
                        containerColor = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                        containerBottomColor = InfinityColors.ObsidianBase.copy(alpha = 0.84f),
                        restingBorderColor = InfinityColors.HairlineBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("romm_auth_pill_switcher")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                RommAuthMode.CREDENTIALS to ("Credentials" to Icons.Rounded.Person),
                                RommAuthMode.API_TOKEN to ("API Token (rmm_...)" to Icons.Rounded.VpnKey)
                            ).forEach { (mode, labelAndIcon) ->
                                val (pillLabel, pillIcon) = labelAndIcon
                                val isModeActive = authMode == mode
                                val pillBg by animateColorAsState(
                                    targetValue = if (isModeActive) accent.copy(alpha = 0.22f) else Color.Transparent,
                                    label = "rommAuthPillBg"
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (isModeActive) accent.copy(alpha = 0.75f) else Color.Transparent,
                                    label = "rommAuthPillBorder"
                                )
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = pillBg,
                                    border = BorderStroke(1.dp, pillBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            onTouchInput()
                                            authMode = mode
                                        }
                                        .testTag("romm_auth_pill_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(
                                            imageVector = pillIcon,
                                            contentDescription = null,
                                            tint = if (isModeActive) accent else InfinityColors.TextMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isModeActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isModeActive) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (authMode == RommAuthMode.CREDENTIALS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ControllerTextFieldRow(
                                fieldId = "romm_login_user",
                                label = "Username",
                                value = username,
                                onValueChange = { username = it },
                                activeTextEditId = activeTextEditId,
                                onBeginEdit = onBeginTextEdit,
                                onEndEdit = onEndTextEdit,
                                isFocused = isControllerMode && safeFocus == 2,
                                buttonGlyphStyle = buttonGlyphStyle,
                                leadingIcon = Icons.Rounded.Person,
                                placeholder = "RomM username",
                                nextFieldId = "romm_login_pass",
                                onTouchInput = onTouchInput,
                                modifier = Modifier.weight(1f)
                            )
                            ControllerTextFieldRow(
                                fieldId = "romm_login_pass",
                                label = "Password",
                                value = password,
                                onValueChange = { password = it },
                                activeTextEditId = activeTextEditId,
                                onBeginEdit = onBeginTextEdit,
                                onEndEdit = onEndTextEdit,
                                isFocused = isControllerMode && safeFocus == 3,
                                buttonGlyphStyle = buttonGlyphStyle,
                                leadingIcon = Icons.Rounded.Lock,
                                isPassword = true,
                                placeholder = "Enter password",
                                onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                                onTouchInput = onTouchInput,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ControllerTextFieldRow(
                            fieldId = "romm_login_token",
                            label = "Personal Access Token",
                            value = apiToken,
                            onValueChange = { apiToken = it },
                            activeTextEditId = activeTextEditId,
                            onBeginEdit = onBeginTextEdit,
                            onEndEdit = onEndTextEdit,
                            isFocused = isControllerMode && safeFocus == 2,
                            buttonGlyphStyle = buttonGlyphStyle,
                            leadingIcon = Icons.Rounded.VpnKey,
                            isPassword = true,
                            placeholder = "rmm_...",
                            onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                            onTouchInput = onTouchInput
                        )
                    }

                    com.infinityfe.app.ui.components.InlineServiceConnectBar(
                        buttonLabel = "Connect to RomM",
                        status = liveStatus,
                        isFocused = isControllerMode && safeFocus == connectIdx,
                        accent = accent,
                        onTouchInput = onTouchInput,
                        onConnect = {
                            onConnect(serverUrl, authMode, username, password, apiToken)
                        }
                    )
                }
            }
        }

        if (isSplitLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 940.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RommHeroPanel(Modifier.weight(0.41f))
                RommGlassForm(Modifier.weight(0.59f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RommHeroPanel(Modifier.fillMaxWidth())
                RommGlassForm(Modifier.fillMaxWidth())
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
    onSelectFocus: () -> Unit,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val activeDownload = downloadEntry?.takeIf {
        it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
    }
    val isDownloading = activeDownload != null
    val thumbWidth = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactWidth else UiTokens.GameListThumbWidth
    val thumbHeight = if (compact || fillLockedSlot) UiTokens.GameListThumbCompactHeight else UiTokens.GameListThumbHeight
    val platShort = rom.platformSlug.ifBlank { rom.platformName }.take(6).uppercase()

    // Exact structural & visual parity with GameListRow under unified obsidian accent
    ConsoleFocusItem(
        focusKey = rom.id,
        isSelected = isSelected,
        isControllerMode = isControllerMode,
        accent = accent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = if (fillLockedSlot) 1.008f else UiTokens.GameListFocusedScale,
        containerColor = InfinityColors.GlassSurfaceTop,
        focusedContainerColor = InfinityColors.GlassSurfaceFocusedTop,
        canAutoRequestFocus = false,
        bringIntoViewOnFocus = !fillLockedSlot,
        onFocused = onSelectFocus,
        modifier = Modifier
            .padding(horizontal = UiTokens.GameListFocusInset)
            .then(if (fillLockedSlot) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
            .testTag("romm_rom_row_${rom.id}")
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (fillLockedSlot) Modifier.fillMaxSize()
                    else Modifier.fillMaxWidth().heightIn(min = UiTokens.GameListRowMinHeight)
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        if (matchedLocalGame != null) onPlayLocal() else onDownload()
                    }
                )
                .padding(
                    horizontal = UiTokens.GameListRowHorizontalPadding,
                    vertical = when {
                        fillLockedSlot -> 4.dp
                        compact -> UiTokens.GameListRowCompactVerticalPadding
                        else -> UiTokens.GameListRowVerticalPadding
                    }
                ),
            verticalArrangement = if (fillLockedSlot) Arrangement.Center else Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            .fillMaxHeight()
                            .aspectRatio(0.76f)
                            .widthIn(min = 24.dp, max = 38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(InfinityColors.ObsidianBase)
                    } else {
                        Modifier
                            .width(thumbWidth)
                            .height(thumbHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(InfinityColors.ObsidianBase)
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
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            accent.copy(alpha = 0.30f),
                                            InfinityColors.ObsidianContainer
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = platShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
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
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeDownload != null) {
                            InfinityPillBadge(
                                text = "${(activeDownload.fraction * 100).toInt()}%",
                                accent = accent,
                                monospace = true
                            )
                        }
                        if (matchedLocalGame != null) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "On Device",
                                tint = InfinityColors.Success,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InfinityPillBadge(
                            text = platShort,
                            accent = accent,
                            monospace = true,
                            shape = RoundedCornerShape(6.dp)
                        )

                        val meta = listOfNotNull(
                            rom.regions.firstOrNull()?.takeIf { it.isNotBlank() },
                            rom.releaseYear?.toString(),
                            rom.genres.firstOrNull()?.takeIf { it.isNotBlank() },
                            if (rom.sizeBytes > 0L) formatBytes(rom.sizeBytes) else null
                        ).joinToString(" • ")

                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!isControllerMode) {
                    if (matchedLocalGame != null) {
                        Surface(
                            shape = CircleShape,
                            color = InfinityColors.ObsidianBase,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onPlayLocal() }
                                .testTag("romm_row_play_${rom.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Local",
                                    tint = accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDownloading) accent.copy(alpha = 0.20f) else InfinityColors.ObsidianBase,
                        border = BorderStroke(1.dp, if (isDownloading) accent else InfinityColors.HairlineBorder),
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isDownloading) { onDownload() }
                            .testTag("romm_row_download_${rom.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = if (matchedLocalGame != null) "Redownload Game" else "Download Game",
                                tint = if (isDownloading || matchedLocalGame == null) accent else InfinityColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (activeDownload != null) {
                LinearProgressIndicator(
                    progress = { activeDownload.fraction },
                    color = accent,
                    trackColor = InfinityColors.TrackGraphite,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RommBadge(text: String, color: Color, filled: Boolean = false) {
    InfinityPillBadge(
        text = text,
        accent = color,
        filled = filled
    )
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
