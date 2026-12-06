package com.infinityfe.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.EMPTY_GAMES_MESSAGE
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.ui.components.ButtonPromptBar
import com.infinityfe.app.ui.components.CollectionsHeaderStrip
import com.infinityfe.app.ui.components.StatusHudBar
import com.infinityfe.app.ui.components.contextButtonPromptsFor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
fun LibraryTopScreen(
    uiState: InfinityUiState,
    onSelectSection: (FrontendSection) -> Unit,
    onSelectLocalViewMode: (LocalLibraryViewMode) -> Unit,
    onHighlightConsole: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseOpenedConsole: () -> Unit,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    onSelectCollection: (Long) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (Long, String, String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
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
            activeActivityCount = uiState.activeActivityCount,
            statusMessage = coord.statusMessage,
            onDismissStatus = onDismissStatus,
            inputMode = coord.inputMode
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

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (uiState.displayedGames.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (uiState.allGamesCount == 0) EMPTY_GAMES_MESSAGE else "No games in this view yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InfinityColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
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
