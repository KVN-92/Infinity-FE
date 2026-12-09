package com.infinityfe.app.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.RommAuthMode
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
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleSilhouette
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ControllerSearchBar
import com.infinityfe.app.ui.components.ControllerTextFieldRow
import com.infinityfe.app.ui.components.TieredConsolesCarouselView
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.InfinityUiState

fun rommImageRequest(context: Context, url: String?, authHeader: String?): Any? {
    if (url.isNullOrBlank()) return null
    val builder = ImageRequest.Builder(context)
        .data(url)
        .crossfade(true)
    if (!authHeader.isNullOrBlank()) {
        builder.addHeader("Authorization", authHeader)
    }
    return builder.build()
}

@Composable
fun RommNavigatorPane(
    uiState: InfinityUiState,
    singleClickOpensPlatform: Boolean,
    onConnect: (serverUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshPlatforms: () -> Unit,
    onHighlightPlatform: (Int) -> Unit,
    onOpenPlatform: (Int) -> Unit,
    onClosePlatform: () -> Unit,
    onSearchRoms: (String) -> Unit,
    onLoadMoreRoms: () -> Unit,
    onSelectRom: (Int) -> Unit,
    onSelectCollection: (Int) -> Unit = {},
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onSetLoginItemCount: (Int) -> Unit = {},
    onBeginTextEdit: (String) -> Unit = {},
    onEndTextEdit: (String?) -> Unit = {},
    onTouchInput: () -> Unit = {},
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

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (showRomsList) 4.dp else 0.dp)
            ) {
        // Connection header shown in Level 2 ROM list (Level 1 keeps full vertical space for brand-tiered carousel)
        if (showRomsList) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InfinityColors.SurfaceObsidian,
                border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = InfinityColors.Success, modifier = Modifier.size(15.dp))
                    Text(
                        text = listOfNotNull(
                            romm.user?.username?.takeIf { it.isNotBlank() } ?: "RomM Connected",
                            romm.serverUrl.takeIf { it.isNotBlank() }
                        ).joinToString("  •  "),
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isControllerMode) {
                        IconButton(
                            onClick = onRefreshPlatforms,
                            modifier = Modifier.size(28.dp).focusProperties { canFocus = false }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = accent, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = onDisconnect,
                            modifier = Modifier.size(28.dp).focusProperties { canFocus = false }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Disconnect", tint = InfinityColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Inline search + back bar (disabled when unified top header handles RomM search/back)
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
                        label = "Consoles",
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
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "rommDrillLevel"
        ) { inRomsList ->
            if (!inRomsList) {
                // Level 1: Single-row locked brand-tiered RomM consoles carousel
                Box(modifier = Modifier.fillMaxSize()) {
                    if (romm.isLoadingPlatforms && romm.platforms.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accent)
                        }
                    } else if (uiState.rommConsoleTiers.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No platforms found on this RomM server",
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

                    // Compact floating touch-only server refresh/disconnect capsule tucked in bottom-right corner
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
                // Level 2: RomM ROMs
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (romm.openedPlatformId == ROMM_COLLECTIONS_ID && romm.collections.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            romm.collections.forEach { col ->
                                val selected = col.id == romm.selectedCollectionId
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) accent.copy(alpha = 0.22f) else InfinityColors.SurfaceObsidian,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else InfinityColors.BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectCollection(col.id) }
                                ) {
                                    Text(
                                        text = if (col.romCount > 0) "${col.name} (${col.romCount})" else col.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (romm.isLoadingRoms && romm.roms.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accent)
                        }
                    } else if (romm.roms.isEmpty()) {
                        val emptyMessage = when (romm.openedPlatformId) {
                            ROMM_COLLECTIONS_ID -> if (romm.collections.isEmpty()) {
                                "No collections found on this RomM server"
                            } else {
                                "No ROMs in selected collection"
                            }
                            ROMM_FAVORITES_ID -> "No favorite ROMs found on server"
                            else -> "No matching ROMs on server"
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = InfinityColors.TextMuted
                            )
                        }
                    } else {
                        val deduplicatedRoms = remember(romm.roms) { romm.roms.distinctBy { it.id } }
                        val downloadsByRomId = uiState.downloads.associateBy { it.entity.rommRomId }
                        val romListState = rememberLazyListState()
                        LaunchedEffect(romm.selectedRom?.id, deduplicatedRoms.size) {
                            val idx = deduplicatedRoms.indexOfFirst { it.id == romm.selectedRom?.id }
                            if (idx >= 0) romListState.smartCenterScrollToItem(idx)
                        }
                        LazyColumn(
                            state = romListState,
                            contentPadding = PaddingValues(
                                horizontal = UiTokens.GameListFocusInset,
                                vertical = UiTokens.GameListVerticalPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(UiTokens.GameListItemSpacing),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            items(deduplicatedRoms, key = { rom -> "romm_rom_${rom.id}_${rom.platformId}" }) { rom ->
                                val selected = rom.id == romm.selectedRom?.id
                                val matchedLocal = findMatchingLocalGame(rom, uiState.allGames)
                                val activeDownload = downloadsByRomId[rom.id]
                                RommRomRow(
                                    context = context,
                                    rom = rom,
                                    authHeader = romm.authHeader,
                                    isSelected = selected,
                                    isControllerMode = isControllerMode,
                                    matchedLocalGame = matchedLocal,
                                    downloadEntry = activeDownload,
                                    onSelect = { onSelectRom(rom.id) },
                                    onDownload = { onDownloadRom(rom) },
                                    onPlayLocal = { matchedLocal?.let { onLaunchLocalGame(it.id) } }
                                )
                            }

                            if (romm.canLoadMore || romm.isLoadingMore) {
                                item(key = "load_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (romm.isLoadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accent)
                                        } else if (!isControllerMode) {
                                            ConsoleOsActionButton(
                                                label = "Load More (${romm.roms.size} / ${romm.totalRoms})",
                                                accent = accent,
                                                primary = false,
                                                compact = true,
                                                onClick = onLoadMoreRoms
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
    val romm = uiState.rommState
    val context = LocalContext.current
    val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER

    val showRomHeaderFilter = romm.openedPlatformId != null || romm.searchQuery.isNotBlank()
    val currentSelectedRom = romm.selectedRom
    val showcaseKey = when {
        !romm.isConnected -> "disconnected"
        showRomHeaderFilter && currentSelectedRom != null -> "rom_${currentSelectedRom.id}"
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(0.86f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = accent, modifier = Modifier.size(52.dp))
                        Text("RomM Server Integration", style = MaterialTheme.typography.headlineMedium, color = InfinityColors.TextPrimary)
                        Text(
                            text = "Sign in to your self-hosted RomM server on the control panel to browse your remote consoles, search games, and download ROMs directly into your Infinity-FE local library.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
        } else if (targetKey.startsWith("rom_")) {
            val selectedRom = romm.selectedRom ?: return@AnimatedContent
            val localMatch = findMatchingLocalGame(selectedRom, uiState.allGames)
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == selectedRom.id }
            val isDownloading = activeDl != null &&
                (activeDl.statusEnum == DownloadStatus.QUEUED || activeDl.statusEnum == DownloadStatus.DOWNLOADING)

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
            val coverReq = rommImageRequest(context, selectedRom.coverUrl, romm.authHeader)
            if (coverReq != null) {
                AsyncImage(
                    model = coverReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.24f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                InfinityColors.OledBlack.copy(alpha = 0.94f),
                                InfinityColors.OledBlack.copy(alpha = 0.72f),
                                InfinityColors.OledBlack.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxHeight(0.82f)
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
                                text = selectedRom.platformName.ifBlank { selectedRom.platformSlug.uppercase() },
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RommBadge(selectedRom.platformName.ifBlank { selectedRom.platformSlug.uppercase() }, accent, filled = true)
                        if (selectedRom.sizeBytes > 0L) {
                            RommBadge(formatBytes(selectedRom.sizeBytes), InfinityColors.TextSecondary)
                        }
                        selectedRom.regions.firstOrNull()?.let { RommBadge(it, InfinityColors.TextSecondary) }
                        if (localMatch != null) {
                            RommBadge("IN LOCAL LIBRARY", InfinityColors.Success)
                        }
                    }

                    Text(
                        text = selectedRom.name,
                        style = MaterialTheme.typography.displaySmall,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subLine = listOfNotNull(
                        selectedRom.companies.takeIf { it.isNotEmpty() }?.joinToString(", "),
                        selectedRom.genres.takeIf { it.isNotEmpty() }?.joinToString(" / "),
                        selectedRom.releaseYear?.toString(),
                        selectedRom.fileName
                    ).joinToString("  •  ")
                    if (subLine.isNotBlank()) {
                        Text(
                            text = subLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!selectedRom.summary.isNullOrBlank()) {
                        Text(
                            text = selectedRom.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = InfinityColors.TextSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeDl != null &&
                        (activeDl.statusEnum == DownloadStatus.QUEUED || activeDl.statusEnum == DownloadStatus.DOWNLOADING)
                    ) {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { activeDl.fraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                        val speedStr = activeDl.liveProgress?.bytesPerSecond?.let { "${formatBytes(it)}/s" }.orEmpty()
                        Text(
                            text = "Downloading ${formatBytes(activeDl.effectiveDownloaded)} / ${formatBytes(activeDl.effectiveTotal)} $speedStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }

                    if (!isControllerMode) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ConsoleOsActionButton(
                                label = when {
                                    isDownloading -> "Downloading..."
                                    localMatch != null -> "Redownload ROM"
                                    else -> "Download to Device"
                                },
                                leadingIcon = Icons.Rounded.Download,
                                accent = accent,
                                primary = true,
                                enabled = !isDownloading,
                                onClick = { onDownloadRom(selectedRom) }
                            )
                            if (localMatch != null) {
                                ConsoleOsActionButton(
                                    label = "Play Local",
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    accent = accent,
                                    primary = false,
                                    onClick = { onLaunchLocalGame(localMatch.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
        } else {
            // Level 1 Platform Summary on Top Screen / Single-Screen Overview
            val platform = romm.highlightedPlatform
            val highlightedTile = remember(platform?.id, uiState.rommConsoleTiers) {
                val targetId = platform?.id?.let(::rommPlatformTileId)
                uiState.rommConsoleTiers.asSequence().flatMap { it.tiles.asSequence() }
                    .firstOrNull { it.id == targetId }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (platform == null) {
                    Text(
                        text = "Select a RomM console to browse games",
                        style = MaterialTheme.typography.titleLarge,
                        color = InfinityColors.TextMuted
                    )
                } else {
                    val isQuickView = isRommQuickViewId(platform.id)
                    val tileAccent = highlightedTile?.let {
                        DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent)
                    } ?: accent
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
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InfinityColors.ObsidianContainer,
                        border = BorderStroke(1.5.dp, tileAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (highlightedTile != null) {
                                    ConsoleSilhouette(
                                        consoleId = highlightedTile.silhouetteId,
                                        kind = highlightedTile.kind,
                                        accentColor = tileAccent,
                                        isFocused = true,
                                        modifier = Modifier.size(54.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    RommBadge(
                                        text = highlightedTile?.shortName ?: platform.slug.uppercase(),
                                        color = tileAccent,
                                        filled = true
                                    )
                                    Text(
                                        text = platform.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val statsLine = when (platform.id) {
                                ROMM_ALL_PLATFORMS_ID -> "${romm.platforms.size} consoles  •  ${platform.romCount} ROMs  •  ${formatBytes(platform.sizeBytes)}"
                                ROMM_FAVORITES_ID -> "Starred ROMs across your RomM server"
                                ROMM_COLLECTIONS_ID -> if (romm.collections.isNotEmpty()) {
                                    "${romm.collections.size} curated server collections"
                                } else {
                                    "Server ROM collections"
                                }
                                else -> "${platform.romCount} ROMs on server  •  ${formatBytes(platform.sizeBytes)}"
                            }
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.titleSmall,
                                color = InfinityColors.TextSecondary
                            )
                            if (destFolder != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Downloads map to: ${mappedLocal?.displayName ?: platform.name} ($destFolder/)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InfinityColors.TextMuted
                                )
                            }
                            if (!isControllerMode) {
                                Spacer(Modifier.height(14.dp))
                                ConsoleOsActionButton(
                                    label = "Browse ${platform.name}",
                                    accent = tileAccent,
                                    primary = true,
                                    onClick = { onOpenPlatform(platform.id) }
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
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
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
                else -> if (!currentIsConnecting && currentServerUrl.isNotBlank()) {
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = accent)
                    Text("Connect to RomM Server", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Enter your self-hosted RomM server address and credentials or a Client API Token (rmm_...).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InfinityColors.TextSecondary
                )

                ControllerTextFieldRow(
                    fieldId = "romm_login_url",
                    label = "Server URL",
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    activeTextEditId = activeTextEditId,
                    onBeginEdit = onBeginTextEdit,
                    onEndEdit = onEndTextEdit,
                    isFocused = isControllerMode && safeFocus == 0,
                    buttonGlyphStyle = buttonGlyphStyle,
                    placeholder = UiTokens.RommUrlPlaceholder,
                    onTouchInput = onTouchInput
                )

                val authLabel = if (authMode == RommAuthMode.CREDENTIALS) "Username & Password" else "Client API Token"
                ConsoleStepperRow(
                    title = "Authentication Mode",
                    currentValue = authLabel,
                    subtitle = "Left / Right toggles password vs API token",
                    isFocused = isControllerMode && safeFocus == 1,
                    onStep = {
                        onTouchInput()
                        authMode = if (authMode == RommAuthMode.CREDENTIALS) RommAuthMode.API_TOKEN else RommAuthMode.CREDENTIALS
                    }
                )

                if (authMode == RommAuthMode.CREDENTIALS) {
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
                        placeholder = "RomM username",
                        onTouchInput = onTouchInput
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
                        isPassword = true,
                        placeholder = "Enter password",
                        onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                        onTouchInput = onTouchInput
                    )
                } else {
                    ControllerTextFieldRow(
                        fieldId = "romm_login_token",
                        label = "Client API Token",
                        value = apiToken,
                        onValueChange = { apiToken = it },
                        activeTextEditId = activeTextEditId,
                        onBeginEdit = onBeginTextEdit,
                        onEndEdit = onEndTextEdit,
                        isFocused = isControllerMode && safeFocus == 2,
                        buttonGlyphStyle = buttonGlyphStyle,
                        isPassword = true,
                        placeholder = "rmm_...",
                        onDone = { onConnect(serverUrl, authMode, username, password, apiToken) },
                        onTouchInput = onTouchInput
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.Danger
                    )
                }

                val connectIdx = itemCount - 1
                ConsoleActionRow(
                    title = if (isConnecting) "Connecting to RomM..." else "Connect to RomM",
                    subtitle = serverUrl.ifBlank { "Enter your RomM server URL above" },
                    icon = Icons.Rounded.CloudDownload,
                    isFocused = isControllerMode && safeFocus == connectIdx,
                    enabled = !isConnecting && serverUrl.isNotBlank(),
                    actionBadgeLabel = "${glyphs.confirm} Connect",
                    onClick = {
                        onTouchInput()
                        onConnect(serverUrl, authMode, username, password, apiToken)
                    }
                )
            }
        }
    }
}


@Composable
private fun RommRomRow(
    context: Context,
    rom: RommRom,
    authHeader: String?,
    isSelected: Boolean,
    isControllerMode: Boolean,
    matchedLocalGame: GameEntity?,
    downloadEntry: DownloadUiEntry?,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onPlayLocal: () -> Unit
) {
    val accent = LocalAccentColor.current
    val isDownloading = downloadEntry != null &&
        (downloadEntry.statusEnum == DownloadStatus.QUEUED || downloadEntry.statusEnum == DownloadStatus.DOWNLOADING)
    val scale by animateFloatAsState(
        targetValue = if (isSelected) UiTokens.GameListFocusedScale else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "rommRomScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceObsidian,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "rommRomBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else InfinityColors.BorderSubtle,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "rommRomBorder"
    )
    val rowShape = RoundedCornerShape(10.dp)

    Surface(
        shape = rowShape,
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .zIndex(if (isSelected) 1f else 0f)
            .padding(horizontal = UiTokens.GameListFocusInset)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (isSelected) {
                    val outline = rowShape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.24f),
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
            .clip(rowShape)
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = UiTokens.GameListRowHorizontalPadding,
                vertical = UiTokens.GameListRowVerticalPadding
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val coverReq = rommImageRequest(context, rom.coverUrl, authHeader)
                Box(
                    modifier = Modifier
                        .width(UiTokens.GameListThumbWidth)
                        .height(UiTokens.GameListThumbHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(InfinityColors.SurfaceElevated),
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
                        Text(
                            text = rom.platformSlug.take(4).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            rom.platformName.takeIf { it.isNotBlank() },
                            if (rom.sizeBytes > 0L) formatBytes(rom.sizeBytes) else null,
                            rom.regions.firstOrNull(),
                            rom.fileName
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isControllerMode) {
                    if (matchedLocalGame != null) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "In Local Library", tint = InfinityColors.Success, modifier = Modifier.size(18.dp))
                    }
                } else {
                    if (matchedLocalGame != null) {
                        IconButton(onClick = onPlayLocal, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "In Library (Play)", tint = InfinityColors.Success)
                        }
                    }

                    ConsoleOsActionButton(
                        label = if (isDownloading) "..." else "Get",
                        leadingIcon = Icons.Rounded.Download,
                        accent = accent,
                        primary = true,
                        compact = true,
                        enabled = !isDownloading,
                        onClick = onDownload
                    )
                }
            }

            if (downloadEntry != null &&
                (downloadEntry.statusEnum == DownloadStatus.QUEUED || downloadEntry.statusEnum == DownloadStatus.DOWNLOADING)
            ) {
                LinearProgressIndicator(
                    progress = { downloadEntry.fraction },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RommBadge(text: String, color: Color, filled: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (filled) color.copy(alpha = 0.22f) else InfinityColors.SurfaceElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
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
