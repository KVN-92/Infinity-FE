package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.components.ConsoleSilhouette
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.blurredAmbientBackdropRequest
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.components.rememberAppIconBitmap
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import java.util.Locale

@Composable
internal fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDetails: (Long) -> Unit = {},
    onSetOverviewShowStats: (Boolean) -> Unit = {},
    onOpenLibraryStatsModal: () -> Unit = {},
    onResumeLastGame: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val console = uiState.highlightedConsole
    val totalPlaytime = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }
    val recentGames = remember(uiState.allGames) {
        val played = uiState.allGames
            .filter { (it.lastPlayedAt ?: 0L) > 0L || it.playtimeSeconds > 0L }
            .sortedWith(
                compareByDescending<GameEntity> { it.lastPlayedAt ?: 0L }
                    .thenByDescending { it.playtimeSeconds }
            )
        if (played.size >= 3) {
            played.take(3)
        } else {
            val remaining = uiState.allGames
                .filterNot { candidate -> played.any { it.id == candidate.id } }
                .sortedWith(
                    compareByDescending<GameEntity> { !it.coverArtPath.isNullOrBlank() }
                        .thenBy { it.title.lowercase() }
                )
            (played + remaining).take(3)
        }
    }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgPath = console?.previewCovers?.firstOrNull()
            ?: recentGames.firstOrNull { !it.coverArtPath.isNullOrBlank() }?.coverArtPath
        val bgRequest = remember(context, bgPath) {
            blurredAmbientBackdropRequest(context, bgPath)
        }
        if (bgRequest != null) {
            AsyncImage(
                model = bgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.24f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            InfinityColors.ObsidianBase.copy(alpha = 0.76f),
                            InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
                            InfinityColors.ObsidianBase
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Highlighted Console Summary Card
            val consoleTitle = when {
                console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> "All Games"
                else -> console.displayName
            }
            val consoleCount = when {
                console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> uiState.allGamesCount
                else -> console.gameCount
            }
            val totalPlaytimeFormatted = remember(totalPlaytime) {
                when {
                    totalPlaytime >= 3600L -> String.format(Locale.US, "%.1f hrs played across library", totalPlaytime / 3600.0)
                    totalPlaytime > 0L -> "${formatPlaytime(totalPlaytime)} played across library"
                    else -> "Highlight a console above or tap below to jump back in"
                }
            }
            val subtitleText = console?.subtitle?.takeIf { it.isNotBlank() }?.let { "$it • $totalPlaytimeFormatted" }
                ?: totalPlaytimeFormatted

            BentoDashboardCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val targetId = console?.id ?: ALL_GAMES_FOLDER_ID
                        onOpenConsole(targetId)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF07090F),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(68.dp)
                            .height(50.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                        ) {
                            ConsoleSilhouette(
                                consoleId = console?.silhouetteId ?: ALL_GAMES_FOLDER_ID,
                                accentColor = accent,
                                isFocused = true,
                                kind = console?.kind ?: ConsoleTileKind.ALL_GAMES_FOLDER,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = consoleTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CompanionBadge(
                        text = "${String.format(Locale.US, "%,d", consoleCount)} ${if (consoleCount == 1) "Game" else "Games"}",
                        color = accent,
                        filled = true
                    )
                }
            }

            // 2. Recent Games | Library Stats Toggle Card
            val showStats = uiState.coordinator.companionOverviewShowStats
            val hasLastPlayed = remember(uiState.allGames) {
                uiState.allGames.any { (it.lastPlayedAt ?: 0L) > 0L || it.playtimeSeconds > 0L }
            }
            BentoDashboardCard(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (!showStats) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, if (!showStats) accent else InfinityColors.HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSetOverviewShowStats(false) }
                            ) {
                                Text(
                                    text = "RECENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!showStats) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (showStats) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, if (showStats) accent else InfinityColors.HairlineBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSetOverviewShowStats(true) }
                            ) {
                                Text(
                                    text = "STATS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (showStats) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (hasLastPlayed) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = InfinityColors.EnabledGreen.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, InfinityColors.EnabledGreen.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onResumeLastGame() }
                                ) {
                                    Text(
                                        text = "▶ RESUME",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InfinityColors.EnabledGreen,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                                    )
                                }
                            }
                            if (showStats) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = secondaryAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onOpenLibraryStatsModal() }
                                ) {
                                    Text(
                                        text = "FULL STATS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showStats) {
                        val stats = uiState.libraryStats
                        val beatenCount = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.BEATEN] ?: 0
                        val completed100Count = stats.statusCounts[com.infinityfe.app.data.prefs.GameCompletionStatus.COMPLETED_100] ?: 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStatTile(
                                    label = "PLAYED",
                                    value = "${stats.playedPercentInt}% (${stats.playedGamesCount}/${stats.totalGames})",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatTile(
                                    label = "PLAYTIME",
                                    value = if (stats.totalPlaytimeSeconds >= 3600L) {
                                        String.format(Locale.US, "%.1f hrs", stats.totalPlaytimeSeconds / 3600.0)
                                    } else {
                                        formatPlaytime(stats.totalPlaytimeSeconds)
                                    },
                                    accent = secondaryAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                MiniStatTile(
                                    label = "BEATEN / 100%",
                                    value = "$beatenCount / $completed100Count",
                                    accent = InfinityColors.TrophyGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (stats.topConsoles.isNotEmpty()) {
                                val topLine = stats.topConsoles.take(3).joinToString("  •  ") { c ->
                                    "${c.platformName}: ${c.gameCount}g"
                                }
                                Text(
                                    text = "Top Consoles: $topLine",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (slotIdx in 0..2) {
                                val recentGame = recentGames.getOrNull(slotIdx)
                                BentoRecentCoverCard(
                                    game = recentGame,
                                    onClick = {
                                        if (recentGame != null) {
                                            onOpenDetails(recentGame.id)
                                        } else {
                                            onOpenConsole(RECENT_FOLDER_ID)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.ObsidianElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = InfinityColors.TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InfinityMonoFont,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BentoDashboardCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val accent = LocalAccentColor.current
    val secondary = LocalSecondaryAccentColor.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                listOf(accent.copy(alpha = 0.52f), secondary.copy(alpha = 0.34f))
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.tintedGlassTop(accent),
                        InfinityColors.tintedGlassBottom(accent, secondary)
                    )
                )
            )
    ) {
        content()
    }
}

@Composable
private fun BentoRecentCoverCard(
    game: GameEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val cardShape = RoundedCornerShape(11.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = if (game != null) {
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.48f),
                        secondaryAccent.copy(alpha = 0.30f)
                    )
                )
            } else {
                Brush.linearGradient(listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder))
            }
        ),
        modifier = modifier
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        InfinityColors.GlassInnerChamberTop,
                        InfinityColors.GlassInnerChamberBottom
                    )
                )
            )
            .clickable(onClick = onClick)
    ) {
        if (game != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                val context = LocalContext.current
                val model = remember(context, game.coverArtPath, game.screenshotPath) {
                    artworkImageRequest(context, game.coverArtPath ?: game.screenshotPath, 220, 300)
                }
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        InfinityColors.ObsidianElevated,
                                        InfinityColors.ObsidianBase
                                    )
                                )
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val badgeLabel = remember(game.playtimeSeconds) {
                    if (game.playtimeSeconds >= 3600L) {
                        String.format(Locale.US, "%.1f hrs", game.playtimeSeconds / 3600.0)
                    } else if (game.playtimeSeconds > 0L) {
                        formatPlaytime(game.playtimeSeconds)
                    } else {
                        "Ready"
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InfinityColors.ObsidianBase.copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, InfinityColors.HairlineBorderFocus),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 4.dp, vertical = 5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = "No Recent Game",
                    tint = InfinityColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    @Suppress("UNUSED_PARAMETER") onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .focusProperties { canFocus = false },
        contentAlignment = Alignment.Center
    ) {
        InfinityCard(
            accent = accent,
            isSelected = true,
            cornerRadius = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = folderTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    CompanionBadge(
                        text = "${apps.size} ${if (apps.size == 1) "App" else "Apps"}",
                        color = accent,
                        filled = true
                    )
                }

                if (selected != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val bitmap = rememberAppIconBitmap(selected.packageName, selected.icon)
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = selected.label,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                                if (selected.launchCount > 0) {
                                    CompanionBadge(
                                        text = "Opened ${selected.launchCount}x",
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No Android apps in this collection yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                }
            }
        }
    }
}
