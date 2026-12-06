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
import androidx.compose.foundation.layout.height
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
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.GameCoverCard
import com.infinityfe.app.ui.components.PlatformRail
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun ControlDeckBottomScreen(
    uiState: InfinityUiState,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectPlatform: (String) -> Unit,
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
    onCyclePreset: () -> Unit,
    onDismissStatus: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platformsById = uiState.platforms.associate { it.platform.id to it.platform }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
    ) {
        StatusHudBar(
            activeSection = uiState.coordinator.activeSection,
            onSelectSection = onSelectSection,
            telemetry = uiState.telemetry,
            isDualScreen = uiState.isDualScreenActive,
            isSplitPreview = uiState.isSplitPreviewActive,
            compact = true,
            statusMessage = uiState.coordinator.statusMessage,
            onDismissStatus = onDismissStatus
        )

        when (uiState.coordinator.activeSection) {
            FrontendSection.ANDROID_APPS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    androidAppsContent()
                }
            }
            FrontendSection.SETTINGS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    settingsContent()
                }
            }
            else -> {
                // Search + sort + view controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.coordinator.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search games...", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (uiState.coordinator.searchQuery.isNotEmpty()) {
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

                // Filter strip (Sort label, Fav filter, Regions)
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
                        label = { Text(uiState.coordinator.sortOrder.label, style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = uiState.coordinator.filterOnlyFavorites,
                        onClick = onToggleFilterFavorites,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = if (uiState.coordinator.filterOnlyFavorites) Color(0xFFF43F5E) else InfinityColors.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        },
                        label = { Text("Favs", style = MaterialTheme.typography.labelSmall) }
                    )
                    if (uiState.availableRegions.isNotEmpty()) {
                        FilterChip(
                            selected = uiState.coordinator.filterRegion == null,
                            onClick = { onSelectRegionFilter(null) },
                            label = { Text("All Regions", style = MaterialTheme.typography.labelSmall) }
                        )
                        uiState.availableRegions.forEach { region ->
                            FilterChip(
                                selected = uiState.coordinator.filterRegion == region,
                                onClick = {
                                    onSelectRegionFilter(if (uiState.coordinator.filterRegion == region) null else region)
                                },
                                label = { Text(region, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (uiState.coordinator.activeSection == FrontendSection.PLATFORMS) {
                    PlatformRail(
                        platforms = uiState.platforms,
                        selectedPlatformId = uiState.coordinator.selectedPlatformId,
                        onSelectPlatform = onSelectPlatform,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else if (uiState.coordinator.activeSection == FrontendSection.COLLECTIONS) {
                    CollectionsHeaderStrip(
                        collections = uiState.collections,
                        selectedCollectionId = uiState.coordinator.selectedCollectionId,
                        onSelectCollection = onSelectCollection,
                        onCreateCollection = onCreateCollection,
                        onRenameCollection = onRenameCollection,
                        onDeleteCollection = onDeleteCollection
                    )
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
