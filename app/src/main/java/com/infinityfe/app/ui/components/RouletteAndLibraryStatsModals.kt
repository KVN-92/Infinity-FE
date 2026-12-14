package com.infinityfe.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.domain.isSmartCollectionId
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.toggleRommBatchSelection

@Composable
fun LibraryStatsHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.activeOverlayModalKey == "library_stats_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.setActiveOverlayModal(null) }
        val accent = LocalAccentColor.current
        val stats = uiState.libraryStats

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.BACK, ModalGamepadCommand.CONFIRM -> {
                    viewModel.setActiveOverlayModal(null)
                }
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.setActiveOverlayModal(null) }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 650.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("library_stats_modal")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfinityIconBadge(icon = Icons.Rounded.BarChart, accent = accent, isFocused = true)
                            Column {
                                Text(
                                    text = "Library & Playtime Stats",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "Collection overview, backlog status, and top played consoles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Stats",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val favoritesCount = remember(uiState.allGames) { uiState.allGames.count { it.isFavorite } }
                    val playingCount = stats.statusCounts[GameCompletionStatus.PLAYING] ?: 0
                    val beatenCount = stats.statusCounts[GameCompletionStatus.BEATEN] ?: 0
                    val completed100Count = stats.statusCounts[GameCompletionStatus.COMPLETED_100] ?: 0
                    val droppedCount = stats.statusCounts[GameCompletionStatus.DROPPED] ?: 0
                    val shortNamesByPlatform = remember(uiState.platforms) {
                        uiState.platforms.associate { it.platform.id to it.platform.shortName }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatMetricTile(
                            label = "Total Games",
                            value = stats.totalGames.toString(),
                            sub = "$favoritesCount favorites · ${stats.totalConsolesWithGames} consoles",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "Played",
                            value = "${stats.playedPercentInt}%",
                            sub = "${stats.playedGamesCount} played / ${stats.unplayedGamesCount} unplayed",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "Playtime",
                            value = formatPlaytime(stats.totalPlaytimeSeconds),
                            sub = "$beatenCount beaten · $completed100Count 100%",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        InfinityPillBadge(text = "Playing $playingCount", accent = accent, filled = true, monospace = true)
                        InfinityPillBadge(text = "Beaten $beatenCount", accent = InfinityColors.TextSecondary, monospace = true)
                        InfinityPillBadge(text = "Completed $completed100Count", accent = InfinityColors.TextSecondary, monospace = true)
                        InfinityPillBadge(text = "Unplayed ${stats.unplayedGamesCount}", accent = InfinityColors.TextMuted, monospace = true)
                        if (droppedCount > 0) {
                            InfinityPillBadge(text = "Dropped $droppedCount", accent = InfinityColors.TextMuted, monospace = true)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            InfinitySectionHeader(title = "Top Consoles", accent = accent)
                            if (stats.topConsoles.isEmpty()) {
                                Text(
                                    text = "No games indexed yet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextMuted
                                )
                            } else {
                                stats.topConsoles.forEach { con ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(InfinityColors.ObsidianContainer.copy(alpha = 0.82f))
                                            .clickable {
                                                viewModel.setActiveOverlayModal(null)
                                                viewModel.openConsole(con.platformId)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = con.platformName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InfinityColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${con.gameCount} games",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                        InfinityPillBadge(
                                            text = formatPlaytime(con.totalPlaytimeSeconds),
                                            accent = accent,
                                            compact = true,
                                            monospace = true
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            InfinitySectionHeader(title = "Most Played", accent = accent)
                            if (stats.topGames.isEmpty()) {
                                Text(
                                    text = "Launch games to track play sessions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextMuted
                                )
                            } else {
                                stats.topGames.forEach { topGame ->
                                    val platLabel = shortNamesByPlatform[topGame.platformId]
                                        ?: topGame.platformId.uppercase()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(InfinityColors.ObsidianContainer.copy(alpha = 0.82f))
                                            .clickable {
                                                viewModel.setActiveOverlayModal(null)
                                                if (!uiState.settings.isChildModeActive) {
                                                    viewModel.openDetails(topGame.id)
                                                } else {
                                                    viewModel.launchLocalGameById(topGame.id)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = topGame.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InfinityColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$platLabel · ${topGame.launchCount}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                        InfinityPillBadge(
                                            text = formatPlaytime(topGame.playtimeSeconds),
                                            accent = accent,
                                            compact = true,
                                            monospace = true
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

@Composable
fun StatMetricTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(InfinityColors.ObsidianContainer)
            .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = InfinityMonoFont,
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Quick multi-check "Add to Collections" SteamOS sheet accessible from [Select] and Game Details.
 */
@Composable
fun QuickCollectionPickerHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val gameId = uiState.coordinator.quickCollectionPickerGameId
    val visible = gameId != null && uiState.coordinator.activeOverlayModalKey == "quick_collection_picker"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val activeGameId = gameId ?: return@AnimatedVisibility
        BackHandler { viewModel.closeQuickCollectionPicker() }
        val accent = LocalAccentColor.current
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val crossRefs by viewModel.libraryRepo.collectionCrossRefs.collectAsState(initial = emptyList())
        val manualCollections = remember(uiState.collections) {
            uiState.collections.filterNot { isSmartCollectionId(it.collection.id) }
        }
        val memberSet = remember(crossRefs, activeGameId) {
            crossRefs.asSequence()
                .filter { it.gameId == activeGameId }
                .map { it.collectionId }
                .toSet()
        }
        val gameTitle = remember(activeGameId, uiState.allGames, uiState.detailGame) {
            uiState.detailGame?.takeIf { it.id == activeGameId }?.title
                ?: uiState.allGames.firstOrNull { it.id == activeGameId }?.title
                ?: "Selected Game"
        }
        // Total rows = manualCollections + 1 ("Create new collection")
        val totalRows = manualCollections.size + 1
        var focusedIdx by remember(activeGameId, totalRows) { mutableIntStateOf(0) }

        fun activateRow(index: Int) {
            if (index in manualCollections.indices) {
                val col = manualCollections[index].collection
                val currentlyMember = col.id in memberSet
                viewModel.toggleGameInCollection(col.id, activeGameId, !currentlyMember)
            } else {
                val nextNum = manualCollections.size + 1
                viewModel.createCollection("Collection $nextNum")
            }
        }

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.UP -> focusedIdx = (focusedIdx - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusedIdx = (focusedIdx + 1).coerceAtMost((totalRows - 1).coerceAtLeast(0))
                ModalGamepadCommand.CONFIRM -> activateRow(focusedIdx)
                ModalGamepadCommand.BACK -> viewModel.closeQuickCollectionPicker()
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.closeQuickCollectionPicker() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("quick_collection_picker_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add to Collections",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = gameTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.closeQuickCollectionPicker() },
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = InfinityColors.HairlineBorder, thickness = 0.75.dp)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        manualCollections.forEachIndexed { idx, colWithCount ->
                            val isMember = colWithCount.collection.id in memberSet
                            ConsoleActionRow(
                                title = colWithCount.collection.name,
                                subtitle = "${colWithCount.gameCount} games",
                                icon = if (isMember) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                valueBadge = if (isMember) "Added" else null,
                                isFocused = isControllerMode && focusedIdx == idx,
                                accent = accent,
                                actionBadgeLabel = if (isMember) "Remove" else "Add",
                                onClick = {
                                    focusedIdx = idx
                                    activateRow(idx)
                                }
                            )
                        }

                        val newIdx = manualCollections.size
                        ConsoleActionRow(
                            title = "Create Quick Collection",
                            subtitle = "Adds Collection ${manualCollections.size + 1} immediately",
                            icon = Icons.Rounded.Add,
                            isFocused = isControllerMode && focusedIdx == newIdx,
                            accent = accent,
                            actionBadgeLabel = "Create",
                            onClick = {
                                focusedIdx = newIdx
                                activateRow(newIdx)
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class RommOptionAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onRun: () -> Unit
)

/**
 * Clean SteamOS options modal when pressing [A] or tapping a RomM server game.
 */
@Composable
fun RommGameOptionsHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val romId = uiState.coordinator.rommOptionsRomId
    val visible = romId != null && uiState.coordinator.activeOverlayModalKey == "romm_game_options"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val activeRomId = romId ?: return@AnimatedVisibility
        BackHandler { viewModel.closeRommGameOptions() }
        val accent = LocalAccentColor.current
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val rom = remember(activeRomId, uiState.rommState.roms, uiState.globalSearchRommResults) {
            uiState.rommState.roms.firstOrNull { it.id == activeRomId }
                ?: uiState.globalSearchRommResults.firstOrNull { it.id == activeRomId }
        }
        if (rom == null) return@AnimatedVisibility

        val matchedLocal = uiState.matchedLocalGameByRomId[rom.id]
        val isBatchSelected = rom.id in uiState.coordinator.selectedRommBatchIds
        val focusIdx = uiState.coordinator.rommOptionsFocusIndex

        val actions = remember(rom, matchedLocal, isBatchSelected) {
            buildList {
                if (matchedLocal != null) {
                    add(
                        RommOptionAction(
                            id = "play_local",
                            title = "Play Installed Copy",
                            subtitle = "Launch ${matchedLocal.title} immediately",
                            icon = Icons.Rounded.PlayArrow,
                            onRun = {
                                viewModel.closeRommGameOptions()
                                viewModel.launchGame(matchedLocal)
                            }
                        )
                    )
                    add(
                        RommOptionAction(
                            id = "local_details",
                            title = "Open Local Game Details",
                            subtitle = "View playtime, achievements, and artwork",
                            icon = Icons.Rounded.Info,
                            onRun = {
                                viewModel.closeRommGameOptions()
                                viewModel.openDetails(matchedLocal.id)
                            }
                        )
                    )
                }
                add(
                    RommOptionAction(
                        id = "download_rom",
                        title = if (matchedLocal != null) "Re-Download ROM" else "Download ROM",
                        subtitle = "${rom.fileName} · ${rom.platformName}",
                        icon = Icons.Rounded.CloudDownload,
                        onRun = {
                            viewModel.closeRommGameOptions()
                            viewModel.downloadRommRom(rom)
                        }
                    )
                )
                add(
                    RommOptionAction(
                        id = "toggle_batch",
                        title = if (isBatchSelected) "Remove from Batch Queue" else "Add to Batch Queue",
                        subtitle = "Queue multiple server ROMs before downloading",
                        icon = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                        onRun = {
                            viewModel.toggleRommBatchSelection(rom.id)
                            viewModel.closeRommGameOptions()
                        }
                    )
                )
            }
        }

        val safeFocus = focusIdx.coerceIn(0, (actions.size - 1).coerceAtLeast(0))

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0 || actions.isEmpty()) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.UP -> viewModel.coordinator.moveRommOptionsFocus(-1, actions.size)
                ModalGamepadCommand.DOWN -> viewModel.coordinator.moveRommOptionsFocus(1, actions.size)
                ModalGamepadCommand.CONFIRM -> actions.getOrNull(safeFocus)?.onRun?.invoke()
                ModalGamepadCommand.BACK -> viewModel.closeRommGameOptions()
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.closeRommGameOptions() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("romm_game_options_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rom.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = rom.platformName,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.closeRommGameOptions() },
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = InfinityColors.HairlineBorder, thickness = 0.75.dp)

                    actions.forEachIndexed { idx, action ->
                        ConsoleActionRow(
                            title = action.title,
                            subtitle = action.subtitle,
                            icon = action.icon,
                            isFocused = isControllerMode && idx == safeFocus,
                            accent = accent,
                            actionBadgeLabel = "Select",
                            onClick = action.onRun
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean SteamOS "Hidden Games" manager modal opened from Library Settings to unhide games one-tap.
 */
@Composable
fun HiddenGamesUnhideHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val visible = uiState.coordinator.isHiddenGamesModalOpen &&
        uiState.coordinator.activeOverlayModalKey == "hidden_games_modal"
    AnimatedVisibility(
        visible = visible,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        BackHandler { viewModel.closeHiddenGamesModal() }
        val accent = LocalAccentColor.current
        val isControllerMode = uiState.coordinator.inputMode == InputMode.CONTROLLER
        val allIncludingHidden by viewModel.libraryRepo.allGamesIncludingHidden.collectAsState(initial = emptyList())
        val hiddenGames = remember(allIncludingHidden) {
            allIncludingHidden.filter { it.isHidden }.sortedBy { it.sortTitle.lowercase() }
        }
        val platformLabels = remember(uiState.platforms) {
            uiState.platforms.associate { it.platform.id to it.platform.shortName }
        }
        var focusedIdx by remember(hiddenGames.size) {
            mutableIntStateOf(0)
        }
        val safeFocus = focusedIdx.coerceIn(0, (hiddenGames.size - 1).coerceAtLeast(0))

        LaunchedEffect(uiState.coordinator.overlayModalActionNonce) {
            if (uiState.coordinator.overlayModalActionNonce == 0) return@LaunchedEffect
            when (uiState.coordinator.overlayModalLastAction) {
                ModalGamepadCommand.UP -> focusedIdx = (safeFocus - 1).coerceAtLeast(0)
                ModalGamepadCommand.DOWN -> focusedIdx = (safeFocus + 1).coerceAtMost((hiddenGames.size - 1).coerceAtLeast(0))
                ModalGamepadCommand.CONFIRM -> {
                    val target = hiddenGames.getOrNull(safeFocus)
                    if (target != null) {
                        viewModel.toggleHidden(target.id)
                    } else {
                        viewModel.closeHiddenGamesModal()
                    }
                }
                ModalGamepadCommand.BACK -> viewModel.closeHiddenGamesModal()
                else -> Unit
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.closeHiddenGamesModal() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("hidden_games_unhide_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hidden Games",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                            Text(
                                text = if (hiddenGames.isEmpty()) {
                                    "No games are currently hidden"
                                } else {
                                    "${hiddenGames.size} hidden · Select any game to restore it to your library"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        InfinityCard(
                            onClick = { viewModel.closeHiddenGamesModal() },
                            cornerRadius = 8.dp,
                            contentPadding = PaddingValues(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = InfinityColors.HairlineBorder, thickness = 0.75.dp)

                    if (hiddenGames.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 18.dp, horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = InfinityColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Games hidden from Details appear here so you can restore them anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            hiddenGames.forEachIndexed { idx, hiddenGame ->
                                val plat = platformLabels[hiddenGame.platformId] ?: hiddenGame.platformId.uppercase()
                                ConsoleActionRow(
                                    title = hiddenGame.title,
                                    subtitle = "$plat · ${hiddenGame.fileName}",
                                    icon = Icons.Rounded.Visibility,
                                    isFocused = isControllerMode && idx == safeFocus,
                                    accent = accent,
                                    actionBadgeLabel = "Unhide",
                                    onClick = { viewModel.toggleHidden(hiddenGame.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
