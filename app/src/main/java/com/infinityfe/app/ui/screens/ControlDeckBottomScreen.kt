package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.StatusHudBar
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

                    if (!isControllerMode) {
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
                                            text = "Tap centered card or press Open to browse",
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
                    }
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

                        if (!isControllerMode) {
                            IconButton(onClick = onCycleSortOrder) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = accent)
                            }
                            IconButton(onClick = onToggleCompactList) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ViewList,
                                    contentDescription = "Toggle Compact Rows",
                                    tint = if (uiState.settings.deckCompactListMode) accent else InfinityColors.TextPrimary
                                )
                            }
                            IconButton(onClick = onSwapScreens) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = "Swap Screens", tint = InfinityColors.TextSecondary)
                            }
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

                    // Vertical games list
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No games match current filter",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InfinityColors.TextMuted
                                )
                            }
                        } else {
                            GameListView(
                                games = uiState.displayedGames,
                                platformsById = platformsById,
                                selectedGameId = uiState.selectedGame?.id,
                                isControllerMode = isControllerMode,
                                compact = uiState.settings.deckCompactListMode,
                                onSelectGame = onSelectGame,
                                onLaunchGame = onLaunchGame,
                                onOpenDetails = onOpenDetails
                            )
                        }
                    }

                    // Bottom quick launch dock (Touch mode only)
                    if (!isControllerMode) {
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
}
