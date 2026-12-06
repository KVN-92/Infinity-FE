package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.GameCoverCard
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun LibraryTopScreen(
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
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onLoadDemoLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRommServer: () -> Unit,
    onDismissStatus: () -> Unit,
    androidAppsContent: @Composable () -> Unit,
    rommTopContent: @Composable () -> Unit,
    raTopContent: @Composable () -> Unit,
    downloadsTopContent: @Composable () -> Unit,
    settingsTopContent: @Composable () -> Unit,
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
            activeActivityCount = uiState.activeActivityCount,
            statusMessage = coord.statusMessage,
            onDismissStatus = onDismissStatus
        )

        when (coord.activeSection) {
            FrontendSection.ROMM_SERVER -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { rommTopContent() }
            }
            FrontendSection.RETRO_ACHIEVEMENTS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { raTopContent() }
            }
            FrontendSection.DOWNLOADS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { downloadsTopContent() }
            }
            FrontendSection.SETTINGS -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) { settingsTopContent() }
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
                        columns = 4,
                        singleClickOpens = false,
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

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No games in this view yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InfinityColors.TextSecondary
                                )
                                if (uiState.allGamesCount == 0) {
                                    Button(
                                        onClick = onLoadDemoLibrary,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = InfinityColors.OledBlack
                                        ),
                                        modifier = Modifier.padding(top = 12.dp)
                                    ) {
                                        Text("Load Sample Library", fontWeight = FontWeight.Bold)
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
                                columns = GridCells.Fixed(5),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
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
