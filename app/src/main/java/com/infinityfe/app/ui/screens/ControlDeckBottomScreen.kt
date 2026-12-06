package com.infinityfe.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.GameCoverCard
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun ControlDeckBottomScreen(
    uiState: InfinityUiState,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectLocalViewMode: (LocalLibraryViewMode) -> Unit,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseOpenedConsole: () -> Unit,
    onToggleShowEmptyConsoles: () -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCycleSortOrder: () -> Unit,
    onToggleFilterFavorites: () -> Unit,
    onSelectRegionFilter: (String?) -> Unit,
    onToggleCompactList: () -> Unit,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onSwapScreens: () -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    onDismissStatus: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    rommBottomContent: @Composable () -> Unit,
    raBottomContent: @Composable () -> Unit,
    downloadsBottomContent: @Composable () -> Unit,
    settingsBottomContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platformsById = uiState.platforms.associate { it.platform.id to it.platform }
    val coord = uiState.coordinator

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        StatusHudBar(
            activeSection = coord.activeSection,
            onSelectSection = onSelectSection,
            telemetry = uiState.telemetry,
            isDualScreen = uiState.isDualScreenActive,
            isSplitPreview = uiState.isSplitPreviewActive,
            compact = true,
            activeActivityCount = uiState.activeActivityCount,
            statusMessage = coord.statusMessage,
            onDismissStatus = onDismissStatus
        )

        when (coord.activeSection) {
            FrontendSection.ROMM_SERVER -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { rommBottomContent() }
            }
            FrontendSection.RETRO_ACHIEVEMENTS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { raBottomContent() }
            }
            FrontendSection.DOWNLOADS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { downloadsBottomContent() }
            }
            FrontendSection.SETTINGS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { settingsBottomContent() }
            }
            FrontendSection.LOCAL_LIBRARY -> {
                val isAtConsoleLevel1 = coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                    coord.openedConsoleId == null

                LocalLibraryModeStrip(
                    viewMode = coord.localLibraryViewMode,
                    showEmptyConsoles = coord.showEmptyConsoles,
                    isAtConsoleLevel1 = isAtConsoleLevel1,
                    onSelectViewMode = onSelectLocalViewMode,
                    onToggleShowEmpty = onToggleShowEmptyConsoles
                )

                if (isAtConsoleLevel1) {
                    ConsolesGridView(
                        consoles = uiState.consoleTiles,
                        highlightedConsoleId = uiState.highlightedConsole?.id,
                        allGamesCount = uiState.allGamesCount,
                        columns = 2,
                        singleClickOpens = false,
                        onHighlightConsole = onHighlightConsole,
                        onOpenConsole = onOpenConsole,
                        onOpenSettings = onOpenSettings,
                        onLoadDemoLibrary = onLoadDemoLibrary,
                        onOpenRommServer = onOpenRommServer,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )

                    uiState.highlightedConsole?.let { selConsole ->
                        Surface(
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selConsole.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Tap again or press Open to view games",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextMuted
                                    )
                                }
                                IconButton(onClick = onSwapScreens) {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = "Swap Screens", tint = InfinityColors.TextSecondary)
                                }
                                Button(
                                    onClick = { onOpenConsole(selConsole.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = InfinityColors.OledBlack
                                    )
                                ) {
                                    Text("Open", fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                } else if (coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
                    coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID
                ) {
                    val androidTile = uiState.consoleTiles.firstOrNull { it.isAndroidApps }
                    if (androidTile != null) {
                        ConsoleDetailHeaderBar(
                            console = androidTile,
                            onBackToConsoles = onCloseOpenedConsole
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        androidAppsContent()
                    }
                } else {
                    if (coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES && coord.openedConsoleId != null) {
                        val openedTile = uiState.consoleTiles.firstOrNull { it.id == coord.openedConsoleId }
                        if (openedTile != null) {
                            ConsoleDetailHeaderBar(
                                console = openedTile,
                                onBackToConsoles = onCloseOpenedConsole
                            )
                        }
                    } else if (coord.localLibraryViewMode == LocalLibraryViewMode.COLLECTIONS) {
                        CollectionsHeaderStrip(
                            collections = uiState.collections,
                            selectedCollectionId = coord.selectedCollectionId,
                            onSelectCollection = onSelectCollection,
                            onCreateCollection = onCreateCollection,
                            onRenameCollection = onRenameCollection,
                            onDeleteCollection = onDeleteCollection
                        )
                    }

                    // Search + sort + view controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = coord.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Search games...", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (coord.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(20.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(onClick = onCycleSortOrder) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = accent)
                        }
                        IconButton(onClick = onToggleCompactList) {
                            Icon(
                                imageVector = if (uiState.settings.deckCompactListMode) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                contentDescription = "Toggle Grid/List",
                                tint = InfinityColors.TextPrimary
                            )
                        }
                        IconButton(onClick = onSwapScreens) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = "Swap Screens", tint = InfinityColors.TextSecondary)
                        }
                    }

                    // Filter strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = onCycleSortOrder,
                            label = { Text(coord.sortOrder.label, style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = coord.filterOnlyFavorites,
                            onClick = onToggleFilterFavorites,
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (coord.filterOnlyFavorites) Color(0xFFF43F5E) else InfinityColors.TextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            },
                            label = { Text("Favs", style = MaterialTheme.typography.labelSmall) }
                        )
                        if (uiState.availableRegions.isNotEmpty()) {
                            FilterChip(
                                selected = coord.filterRegion == null,
                                onClick = { onSelectRegionFilter(null) },
                                label = { Text("All Regions", style = MaterialTheme.typography.labelSmall) }
                            )
                            uiState.availableRegions.forEach { region ->
                                FilterChip(
                                    selected = coord.filterRegion == region,
                                    onClick = {
                                        onSelectRegionFilter(if (coord.filterRegion == region) null else region)
                                    },
                                    label = { Text(region, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    // Games grid or compact list
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No games match current filter",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InfinityColors.TextMuted
                                )
                            }
                        } else if (uiState.settings.deckCompactListMode) {
                            val listState = rememberLazyListState()
                            LaunchedEffect(uiState.selectedGame?.id, uiState.displayedGames.size) {
                                val idx = uiState.displayedGames.indexOfFirst { it.id == uiState.selectedGame?.id }
                                if (idx >= 0) listState.animateScrollToItem(idx)
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(uiState.displayedGames, key = { it.id }) { game ->
                                    val selected = game.id == uiState.selectedGame?.id
                                    val plat = platformsById[game.platformId]
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) accent.copy(alpha = 0.16f) else InfinityColors.SurfaceObsidian,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) accent else InfinityColors.BorderSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (selected) onLaunchGame(game) else onSelectGame(game.id)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = game.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = InfinityColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = listOfNotNull(
                                                        plat?.shortName,
                                                        game.region,
                                                        formatPlaytime(game.playtimeSeconds)
                                                    ).joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InfinityColors.TextSecondary
                                                )
                                            }
                                            IconButton(onClick = { onOpenDetails(game.id) }) {
                                                Icon(Icons.Rounded.Info, contentDescription = "Details", tint = InfinityColors.TextSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val gridState = rememberLazyGridState()
                            LaunchedEffect(uiState.selectedGame?.id, uiState.displayedGames.size) {
                                val idx = uiState.displayedGames.indexOfFirst { it.id == uiState.selectedGame?.id }
                                if (idx >= 0) gridState.animateScrollToItem(idx)
                            }
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(uiState.displayedGames, key = { it.id }) { game ->
                                    val plat = platformsById[game.platformId]
                                    GameCoverCard(
                                        game = game,
                                        platformShortName = plat?.shortName ?: game.platformId.uppercase(),
                                        platformAccentHex = plat?.accentHex ?: "#38BDF8",
                                        isSelected = game.id == uiState.selectedGame?.id,
                                        onClick = {
                                            if (game.id == uiState.selectedGame?.id) {
                                                onLaunchGame(game)
                                            } else {
                                                onSelectGame(game.id)
                                            }
                                        },
                                        onLongClick = { onOpenDetails(game.id) }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom quick launch dock
                    uiState.selectedGame?.let { sel ->
                        Surface(
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sel.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Tap again or press Play to launch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextMuted
                                    )
                                }
                                OutlinedButton(onClick = { onOpenDetails(sel.id) }) {
                                    Text("Info")
                                }
                                Button(
                                    onClick = { onLaunchGame(sel) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = InfinityColors.OledBlack
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
