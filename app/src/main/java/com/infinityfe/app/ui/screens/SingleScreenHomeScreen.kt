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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.contextButtonPromptsFor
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
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platformsById = uiState.platforms.associate { it.platform.id to it.platform }
    val selectedGame = uiState.selectedGame
    val selectedPlatform = selectedGame?.let { platformsById[it.platformId] } ?: uiState.selectedPlatform
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER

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
                val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                    parseCustomFolderId(coord.openedConsoleId) != null

                LocalLibraryModeStrip(
                    viewMode = coord.localLibraryViewMode,
                    onSelectViewMode = onSelectLocalViewMode
                )

                if (isAtConsoleLevel1) {
                    ConsolesCarouselView(
                        consoles = uiState.consoleTiles,
                        highlightedConsoleId = uiState.highlightedConsole?.id,
                        allGamesCount = uiState.allGamesCount,
                        isControllerMode = isControllerMode,
                        inConsolesFolder = coord.inConsolesFolder,
                        openedCategory = coord.openedConsoleCategory,
                        onHighlightConsole = onHighlightConsole,
                        onOpenConsole = onOpenConsole,
                        onNavigateBack = onCloseOpenedConsole,
                        onOpenSettings = onOpenSettings,
                        onOpenRommServer = onOpenRommServer,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else if (coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES && isAndroidOrCustomFolderOpen) {
                    val folderTile = uiState.openedFolderTile
                    if (folderTile != null) {
                        ConsoleDetailHeaderBar(
                            console = folderTile,
                            isControllerMode = isControllerMode,
                            onBackToConsoles = onCloseOpenedConsole,
                            backLabel = "Back"
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        androidAppsContent()
                    }
                } else {
                    if (coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES && coord.openedConsoleId != null) {
                        val openedTile = uiState.openedFolderTile ?: uiState.consoleTiles.firstOrNull { it.id == coord.openedConsoleId }
                        if (openedTile != null) {
                            ConsoleDetailHeaderBar(
                                console = openedTile,
                                isControllerMode = isControllerMode,
                                onBackToConsoles = onCloseOpenedConsole,
                                backLabel = uiState.openedConsoleCategory?.displayName ?: "Back"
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
                                    if (!isControllerMode) {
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

                    // Vertical Game List
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (uiState.allGamesCount == 0) EMPTY_GAMES_MESSAGE else "No matching games",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InfinityColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (uiState.allGamesCount == 0 && !isControllerMode) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onOpenSettings,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = InfinityColors.OledBlack
                                        )
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Settings", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            GameListView(
                                games = uiState.displayedGames,
                                platformsById = platformsById,
                                selectedGameId = uiState.selectedGame?.id,
                                isControllerMode = isControllerMode,
                                compact = false,
                                onSelectGame = onSelectGame,
                                onLaunchGame = onLaunchGame,
                                onOpenDetails = onOpenDetails
                            )
                        }
                    }
                }
            }
        }

        if (isControllerMode) {
            ButtonPromptBar(
                prompts = contextButtonPromptsFor(uiState)
            )
        }
    }
}
