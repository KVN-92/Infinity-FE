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
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.GameCoverCard
import com.infinityfe.app.ui.components.PlatformRail
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun LibraryTopScreen(
    uiState: InfinityUiState,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectPlatform: (String) -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onLoadDemoLibrary: () -> Unit,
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
                if (uiState.coordinator.activeSection == FrontendSection.PLATFORMS) {
                    PlatformRail(
                        platforms = uiState.platforms,
                        selectedPlatformId = uiState.coordinator.selectedPlatformId,
                        onSelectPlatform = onSelectPlatform,
                        modifier = Modifier.padding(vertical = 6.dp)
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

        ButtonPromptBar(
            glyphStyle = uiState.settings.buttonGlyphStyle,
            isDualScreen = uiState.isDualScreenActive
        )
    }
}
