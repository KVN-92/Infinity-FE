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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.display.ModalGamepadCommand
import com.infinityfe.app.display.RouletteScope
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.viewmodel.closeSurpriseMeRoulette
import com.infinityfe.app.ui.viewmodel.spinSurpriseMeRoulette
import java.util.Locale

@Composable
fun SurpriseMeRouletteHostModal(
    uiState: InfinityUiState,
    viewModel: InfinityViewModel
) {
    val roulette = uiState.coordinator.rouletteModalState
    AnimatedVisibility(
        visible = roulette != null,
        enter = ConsoleMotion.backdropEnterTransition(),
        exit = ConsoleMotion.backdropExitTransition()
    ) {
        val active = roulette ?: return@AnimatedVisibility
        BackHandler { viewModel.closeSurpriseMeRoulette() }
        val accent = InfinityColors.TrophyGold
        val secondary = LocalSecondaryAccentColor.current
        val context = LocalContext.current
        val pickedGame = remember(active.pickedGameId, uiState.allGames) {
            uiState.allGames.firstOrNull { it.id == active.pickedGameId }
        }
        val platformName = remember(pickedGame?.platformId, uiState.platforms) {
            uiState.platforms.firstOrNull { it.platform.id == pickedGame?.platformId }?.platform?.displayName
                ?: pickedGame?.platformId?.uppercase().orEmpty()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InfinityColors.ModalScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.closeSurpriseMeRoulette() }
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            InfinityCard(
                accent = accent,
                secondaryAccent = secondary,
                containerColor = InfinityColors.ModalSurfaceTop,
                containerBottomColor = InfinityColors.ModalSurfaceBottom,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("surprise_me_roulette_modal")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfinityIconBadge(icon = Icons.Rounded.Casino, accent = accent, isFocused = true)
                            Column {
                                Text(
                                    text = "SURPRISE ME ROULETTE",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "${active.candidateIds.size} games in pool • Use Left/Right to switch pool",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                        InfinityCard(
                            onClick = { viewModel.closeSurpriseMeRoulette() },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Roulette",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        RouletteScope.entries.forEach { scope ->
                            val selected = scope == active.scope
                            InfinityCard(
                                isSelected = selected,
                                accent = accent,
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                onClick = { viewModel.spinSurpriseMeRoulette(scope) },
                                modifier = Modifier.testTag("roulette_scope_${scope.name.lowercase()}")
                            ) {
                                Text(
                                    text = scope.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) accent else InfinityColors.TextSecondary
                                )
                            }
                        }
                    }

                    if (pickedGame != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(InfinityColors.ObsidianContainer.copy(alpha = 0.78f))
                                .border(1.dp, InfinityColors.HairlineBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            InfinityCard(
                                isFocused = true,
                                accent = accent,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(width = 112.dp, height = 148.dp)
                            ) {
                                val art = pickedGame.coverArtPath ?: pickedGame.screenshotPath
                                val req = remember(art) { artworkImageRequest(context, art, 340, 340) }
                                if (req != null) {
                                    AsyncImage(
                                        model = req,
                                        contentDescription = pickedGame.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Gamepad,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InfinityPillBadge(text = platformName, accent = accent, filled = true)
                                    pickedGame.genre?.takeIf { it.isNotBlank() }?.let { g ->
                                        InfinityPillBadge(text = g.split(',').first().trim(), accent = InfinityColors.HolographicCyan)
                                    }
                                }
                                Text(
                                    text = pickedGame.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pickedGame.synopsis?.takeIf { it.isNotBlank() }
                                        ?: "${formatPlaytime(pickedGame.playtimeSeconds)} • ${GameCompletionStatus.fromRaw(pickedGame.completionStatus).displayLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NeonGradientActionPill(
                                label = "Play Now",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                buttonGlyph = "A",
                                accent = InfinityColors.EnabledGreen,
                                onClick = {
                                    val id = pickedGame.id
                                    viewModel.closeSurpriseMeRoulette()
                                    viewModel.launchLocalGameById(id)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("roulette_play_button")
                            )
                            NeonGradientActionPill(
                                label = "Spin Again",
                                leadingIcon = Icons.Rounded.Refresh,
                                buttonGlyph = "X",
                                accent = accent,
                                onClick = { viewModel.spinSurpriseMeRoulette() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("roulette_spin_again_button")
                            )
                            if (!uiState.settings.isChildModeActive) {
                                InfinityCard(
                                    onClick = {
                                        val id = pickedGame.id
                                        viewModel.closeSurpriseMeRoulette()
                                        viewModel.openDetails(id)
                                    },
                                    cornerRadius = 999.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("roulette_details_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = "Details",
                                            tint = InfinityColors.TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "[Y] Info",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InfinityColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No matching games in ${active.scope.label}. Try switching to All Games.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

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
                                    text = "PLAYTIME & LIBRARY STATS RECAP",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                                Text(
                                    text = "Collection mastery, backlog health, and top played consoles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary
                                )
                            }
                        }
                        InfinityCard(
                            onClick = { viewModel.setActiveOverlayModal(null) },
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(8.dp)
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
                    val playingCount = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.PLAYING] ?: 0
                    val beatenCount = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.BEATEN] ?: 0
                    val completed100Count = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.COMPLETED_100] ?: 0
                    val droppedCount = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.DROPPED] ?: 0
                    val shortNamesByPlatform = remember(uiState.platforms) {
                        uiState.platforms.associate { it.platform.id to it.platform.shortName }
                    }

                    // Top KPI Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatMetricTile(
                            label = "TOTAL GAMES",
                            value = stats.totalGames.toString(),
                            sub = "$favoritesCount favorites • ${stats.totalConsolesWithGames} consoles",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "PLAYED %",
                            value = "${stats.playedPercentInt}%",
                            sub = "${stats.playedGamesCount} played / ${stats.unplayedGamesCount} backlog",
                            accent = InfinityColors.EnabledGreen,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            label = "PLAYTIME",
                            value = formatPlaytime(stats.totalPlaytimeSeconds),
                            sub = "$beatenCount beaten • $completed100Count 100%",
                            accent = InfinityColors.TrophyGold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Backlog Breakdown Pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        InfinityPillBadge(
                            text = "PLAYING $playingCount",
                            accent = InfinityColors.HolographicCyan,
                            filled = true,
                            monospace = true
                        )
                        InfinityPillBadge(
                            text = "BEATEN $beatenCount",
                            accent = InfinityColors.EnabledGreen,
                            monospace = true
                        )
                        InfinityPillBadge(
                            text = "100% $completed100Count",
                            accent = InfinityColors.TrophyGold,
                            monospace = true
                        )
                        InfinityPillBadge(
                            text = "UNPLAYED ${stats.unplayedGamesCount}",
                            accent = InfinityColors.TextSecondary,
                            monospace = true
                        )
                        if (droppedCount > 0) {
                            InfinityPillBadge(
                                text = "DROPPED $droppedCount",
                                accent = InfinityColors.Danger,
                                monospace = true
                            )
                        }
                    }

                    // Top Consoles & Top Games side-by-side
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InfinityColors.ObsidianContainer.copy(alpha = 0.72f))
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
                                                text = "${con.gameCount} ROMs",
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
                            InfinitySectionHeader(title = "Most Played Games", accent = InfinityColors.TrophyGold)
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(InfinityColors.ObsidianContainer.copy(alpha = 0.72f))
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
                                                text = "$platLabel • ${topGame.launchCount}x",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InfinityColors.TextSecondary
                                            )
                                        }
                                        InfinityPillBadge(
                                            text = formatPlaytime(topGame.playtimeSeconds),
                                            accent = InfinityColors.TrophyGold,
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
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        InfinityColors.semanticGlassTop(accent, 0.18f),
                        InfinityColors.ObsidianContainer
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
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
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
