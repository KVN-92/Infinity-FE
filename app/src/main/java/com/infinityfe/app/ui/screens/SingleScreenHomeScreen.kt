package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.GameCoverCard
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun SingleScreenHomeScreen(
    uiState: InfinityUiState,
    resolvedEmulator: ResolvedEmulator?,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectLocalViewMode: (LocalLibraryViewMode) -> Unit,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseOpenedConsole: () -> Unit,
    onToggleShowEmptyConsoles: () -> Unit,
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
    onLoadDemoLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    onDismissStatus: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    rommContent: @Composable () -> Unit,
    raContent: @Composable () -> Unit,
    downloadsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platformsById = uiState.platforms.associate { it.platform.id to it.platform }
    val selectedGame = uiState.selectedGame
    val selectedPlatform = selectedGame?.let { platformsById[it.platformId] } ?: uiState.selectedPlatform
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
            activeActivityCount = uiState.activeActivityCount,
            statusMessage = coord.statusMessage,
            onDismissStatus = onDismissStatus
        )

        when (coord.activeSection) {
            FrontendSection.ROMM_SERVER -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { rommContent() }
            }
            FrontendSection.RETRO_ACHIEVEMENTS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { raContent() }
            }
            FrontendSection.DOWNLOADS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { downloadsContent() }
            }
            FrontendSection.SETTINGS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { settingsContent() }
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
                        columns = 0,
                        singleClickOpens = true,
                        onHighlightConsole = onHighlightConsole,
                        onOpenConsole = onOpenConsole,
                        onOpenSettings = onOpenSettings,
                        onLoadDemoLibrary = onLoadDemoLibrary,
                        onOpenRommServer = onOpenRommServer,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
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

                    // Compact Hero Banner for Selected Game
                    if (selectedGame != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InfinityColors.SurfaceObsidian,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .height(126.dp)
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
                                                    InfinityColors.SurfaceObsidian.copy(alpha = 0.96f),
                                                    InfinityColors.SurfaceObsidian.copy(alpha = 0.72f)
                                                )
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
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
                                            style = MaterialTheme.typography.titleLarge,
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
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InfinityColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!selectedGame.synopsis.isNullOrBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = selectedGame.synopsis,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = InfinityColors.TextMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(onClick = { onToggleFavorite(selectedGame.id) }) {
                                            Icon(
                                                imageVector = if (selectedGame.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Favorite",
                                                tint = if (selectedGame.isFavorite) Color(0xFFF43F5E) else InfinityColors.TextPrimary
                                            )
                                        }
                                        OutlinedButton(onClick = { onOpenDetails(selectedGame.id) }) {
                                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Button(
                                            onClick = { onLaunchGame(selectedGame) },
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

                    // Search & Filters row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = coord.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Search ROMs...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (coord.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = onCycleSortOrder,
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text(coord.sortOrder.label) }
                            )
                            FilterChip(
                                selected = coord.filterOnlyFavorites,
                                onClick = onToggleFilterFavorites,
                                label = { Text("Favorites") }
                            )
                            if (uiState.availableRegions.isNotEmpty()) {
                                uiState.availableRegions.take(4).forEach { region ->
                                    FilterChip(
                                        selected = coord.filterRegion == region,
                                        onClick = {
                                            onSelectRegionFilter(if (coord.filterRegion == region) null else region)
                                        },
                                        label = { Text(region) }
                                    )
                                }
                            }
                        }
                    }

                    // Cover Grid
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (uiState.allGamesCount == 0) "No ROMs indexed yet" else "No matching games",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InfinityColors.TextSecondary
                                )
                                if (uiState.allGamesCount == 0) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = onOpenSettings,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = InfinityColors.OledBlack
                                            )
                                        ) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add ROM Folder", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(onClick = onLoadDemoLibrary) {
                                            Text("Load Sample Library")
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
                                columns = GridCells.Adaptive(minSize = 132.dp),
                                contentPadding = PaddingValues(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                }
            }
        }

        ButtonPromptBar(
            glyphStyle = uiState.settings.buttonGlyphStyle,
            isDualScreen = uiState.isDualScreenActive
        )
    }
}
