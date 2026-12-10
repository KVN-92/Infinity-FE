package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.ALL_GAMES_FOLDER_ID
import com.infinityfe.app.display.FAVORITES_FOLDER_ID
import com.infinityfe.app.display.RECENT_FOLDER_ID
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.artworkModel
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import com.infinityfe.app.ui.viewmodel.appDisplayModeLabel
import java.util.Locale

@Composable
internal fun CompanionConsoleOverview(
    uiState: InfinityUiState,
    onOpenConsole: (String) -> Unit,
    onOpenDetails: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val console = uiState.highlightedConsole
    val platAccent = console?.let { DynamicPaletteExtractor.parseColorSafe(it.accentHex, accent) } ?: accent
    val totalPlaytime = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }
    val favGames = remember(uiState.allGames) {
        uiState.allGames.filter { it.isFavorite }
    }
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
    val mostPlayedGame = remember(uiState.allGames) {
        uiState.allGames.maxByOrNull { it.playtimeSeconds }?.takeIf { it.playtimeSeconds > 0L }
            ?: uiState.allGames.firstOrNull()
    }
    val topSystems = remember(uiState.platforms) {
        val withGames = uiState.platforms.filter { it.gameCount > 0 }.sortedByDescending { it.gameCount }
        if (withGames.isNotEmpty()) {
            withGames.take(6)
        } else {
            uiState.platforms.take(6)
        }
    }
    val maxSystemGames = remember(topSystems) {
        topSystems.maxOfOrNull { it.gameCount }?.coerceAtLeast(1) ?: 1
    }
    val dailyPlaytimeLedger by com.infinityfe.app.session.PlaytimeSessionTracker.globalDailyPlaytimeFlow.collectAsState()
    val weeklyPlaytimeBuckets = remember(dailyPlaytimeLedger, uiState.allGames) {
        com.infinityfe.app.session.PlaytimeSessionTracker.computeCurrentWeekPlaytime(
            dailyLedger = dailyPlaytimeLedger,
            allGames = uiState.allGames
        )
    }
    val maxDaySeconds = remember(weeklyPlaytimeBuckets) {
        weeklyPlaytimeBuckets.maxOfOrNull { it.playtimeSeconds }?.coerceAtLeast(1L) ?: 1L
    }

    var isGridViewSelected by remember { mutableStateOf(true) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        val bgPath = console?.previewCovers?.firstOrNull()
            ?: recentGames.firstOrNull { !it.coverArtPath.isNullOrBlank() }?.coverArtPath
        val bgRequest = remember(context, bgPath) {
            artworkModel(bgPath)?.let { model ->
                ImageRequest.Builder(context)
                    .data(model)
                    .size(256, 256)
                    .crossfade(160)
                    .build()
            }
        }
        if (bgRequest != null) {
            AsyncImage(
                model = bgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(22.dp)
                    .alpha(0.22f)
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
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Top Companion Strip: ALL GAMES • 1,248 TITLES | [Q Search] | [Grid / List]
            val headerTitle = when {
                console == null || console.kind == ConsoleTileKind.ALL_GAMES_FOLDER -> {
                    "ALL GAMES • ${String.format(Locale.US, "%,d", uiState.allGamesCount)} TITLES"
                }
                else -> {
                    "${console.displayName.uppercase()} • ${String.format(Locale.US, "%,d", console.gameCount)} TITLES"
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Frosted Search Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                InfinityColors.AuroraCyan.copy(alpha = 0.42f),
                                InfinityColors.HairlineBorder
                            )
                        )
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    InfinityColors.BentoCardTop,
                                    InfinityColors.BentoCardBottom
                                )
                            )
                        )
                        .clickable {
                            val targetId = console?.id ?: ALL_GAMES_FOLDER_ID
                            onOpenConsole(targetId)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search Games",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Search",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                    }
                }

                // Grid / List View Switch Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(InfinityColors.BentoCardBottom)
                        .clickable { isGridViewSelected = !isGridViewSelected }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isGridViewSelected) {
                                        InfinityColors.AuroraViolet.copy(alpha = 0.34f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "Grid View",
                                tint = if (isGridViewSelected) InfinityColors.AuroraCyan else InfinityColors.TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (!isGridViewSelected) {
                                        InfinityColors.AuroraViolet.copy(alpha = 0.34f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = "List View",
                                tint = if (!isGridViewSelected) InfinityColors.AuroraCyan else InfinityColors.TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            // 2x2 Bento Companion Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Top Row: [SYSTEM GAMES] | [SYSTEM PLAYTIME]
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Top-Left Quadrant: SYSTEM GAMES
                    BentoDashboardCard(
                        borderAccent = InfinityColors.AuroraCyan,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = InfinityColors.AuroraCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "SYSTEM GAMES",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = InfinityColors.TextPrimary
                                )
                            }

                            val pillRows = remember(topSystems) {
                                topSystems.take(6).chunked(2)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                pillRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        rowItems.forEach { item ->
                                            val itemColor = DynamicPaletteExtractor.parseColorSafe(
                                                item.platform.accentHex,
                                                platAccent
                                            )
                                            val progress = (item.gameCount.toFloat() / maxSystemGames.toFloat())
                                                .coerceIn(0.15f, 1f)
                                            BentoSystemGamePill(
                                                shortName = item.platform.shortName,
                                                gameCount = item.gameCount,
                                                progress = progress,
                                                accentColor = itemColor,
                                                onClick = { onOpenConsole(item.platform.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top-Right Quadrant: SYSTEM PLAYTIME
                    BentoDashboardCard(
                        borderAccent = InfinityColors.AuroraViolet,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = InfinityColors.AuroraViolet,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "SYSTEM PLAYTIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = InfinityColors.TextPrimary
                                )
                            }

                            // 7-Bar Mon–Sun Day-of-the-Week Playtime Chart
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    val count = weeklyPlaytimeBuckets.size.coerceAtLeast(1)
                                    val slotWidth = size.width / count.toFloat()
                                    val barWidth = (slotWidth * 0.54f).coerceAtLeast(4f)
                                    val maxBarHeight = (size.height - 3f).coerceAtLeast(8f)

                                    // Subtle horizontal grid lines
                                    for (step in 1..2) {
                                        val y = size.height * (step / 3f)
                                        drawLine(
                                            color = InfinityColors.HairlineBorder.copy(alpha = 0.45f),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1f
                                        )
                                    }

                                    weeklyPlaytimeBuckets.forEachIndexed { idx, bucket ->
                                        val hasTime = bucket.playtimeSeconds > 0L
                                        val ratio = if (hasTime) {
                                            (bucket.playtimeSeconds.toFloat() / maxDaySeconds.toFloat())
                                                .coerceIn(0.18f, 1f)
                                        } else {
                                            0.09f
                                        }
                                        val h = maxBarHeight * ratio
                                        val x = idx * slotWidth + (slotWidth - barWidth) * 0.5f
                                        val topY = size.height - h
                                        val barBrush = when {
                                            bucket.isToday && hasTime -> Brush.verticalGradient(
                                                colors = listOf(
                                                    InfinityColors.AuroraCyan,
                                                    InfinityColors.AuroraMagenta.copy(alpha = 0.92f),
                                                    InfinityColors.AuroraViolet.copy(alpha = 0.65f)
                                                ),
                                                startY = topY,
                                                endY = size.height
                                            )
                                            hasTime -> Brush.verticalGradient(
                                                colors = listOf(
                                                    InfinityColors.AuroraCyan.copy(alpha = 0.92f),
                                                    InfinityColors.AuroraViolet.copy(alpha = 0.85f),
                                                    InfinityColors.AuroraCyan.copy(alpha = 0.40f)
                                                ),
                                                startY = topY,
                                                endY = size.height
                                            )
                                            bucket.isToday -> Brush.verticalGradient(
                                                colors = listOf(
                                                    InfinityColors.AuroraCyan.copy(alpha = 0.55f),
                                                    InfinityColors.AuroraViolet.copy(alpha = 0.35f)
                                                ),
                                                startY = topY,
                                                endY = size.height
                                            )
                                            else -> Brush.verticalGradient(
                                                colors = listOf(
                                                    InfinityColors.HairlineBorder.copy(alpha = 0.75f),
                                                    InfinityColors.HairlineBorder.copy(alpha = 0.35f)
                                                ),
                                                startY = topY,
                                                endY = size.height
                                            )
                                        }
                                        drawRoundRect(
                                            brush = barBrush,
                                            topLeft = Offset(x, topY),
                                            size = Size(barWidth, h),
                                            cornerRadius = CornerRadius(barWidth * 0.42f, barWidth * 0.42f)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    weeklyPlaytimeBuckets.forEach { bucket ->
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = bucket.shortLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 8.5.sp,
                                                    lineHeight = 10.sp
                                                ),
                                                fontWeight = if (bucket.isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = when {
                                                    bucket.isToday -> InfinityColors.AuroraCyan
                                                    bucket.playtimeSeconds > 0L -> InfinityColors.TextPrimary
                                                    else -> InfinityColors.TextMuted
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            val totalHoursFormatted = remember(totalPlaytime) {
                                if (totalPlaytime >= 3600L) {
                                    String.format(Locale.US, "%.1f hrs total", totalPlaytime / 3600.0)
                                } else if (totalPlaytime > 0L) {
                                    "${formatPlaytime(totalPlaytime)} total"
                                } else {
                                    "0.0 hrs total"
                                }
                            }
                            Text(
                                text = totalHoursFormatted,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Most Played: ${mostPlayedGame?.title ?: "None yet"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Bottom Row: [FAVORITES] | [RECENTLY PLAYED]
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Bottom-Left Quadrant: FAVORITES (2x4 Mini Cover Grid + Pink Heart Badges)
                    BentoDashboardCard(
                        borderAccent = Color(0xFFF43F5E),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = Color(0xFFF43F5E),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "FAVORITES",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        color = InfinityColors.TextPrimary
                                    )
                                }
                                Text(
                                    text = "${favGames.size} Titles",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (rowIdx in 0..1) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        for (colIdx in 0..3) {
                                            val cellIdx = rowIdx * 4 + colIdx
                                            val favGame = favGames.getOrNull(cellIdx)
                                            BentoFavoriteCoverCell(
                                                game = favGame,
                                                onClick = {
                                                    if (favGame != null) {
                                                        onOpenDetails(favGame.id)
                                                    } else {
                                                        onOpenConsole(FAVORITES_FOLDER_ID)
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

                    // Bottom-Right Quadrant: RECENTLY PLAYED (3 Vertical Cover Cards with Playtime Badges)
                    BentoDashboardCard(
                        borderAccent = InfinityColors.AuroraCyan,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = InfinityColors.AuroraCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "RECENTLY PLAYED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = InfinityColors.TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
}

@Composable
private fun BentoDashboardCard(
    borderAccent: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    borderAccent.copy(alpha = 0.55f),
                    InfinityColors.HairlineBorder,
                    InfinityColors.AuroraViolet.copy(alpha = 0.35f)
                )
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.BentoCardTop,
                        InfinityColors.BentoCardBottom
                    )
                )
            )
    ) {
        content()
    }
}

@Composable
private fun BentoSystemGamePill(
    shortName: String,
    gameCount: Int,
    progress: Float,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(8.dp)
    Surface(
        shape = pillShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, InfinityColors.HairlineBorder.copy(alpha = 0.9f)),
        modifier = modifier
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        InfinityColors.GlassInnerChamberTop,
                        InfinityColors.GlassInnerChamberBottom
                    )
                )
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 12.dp, height = 8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor.copy(alpha = 0.85f))
                    )
                    Text(
                        text = shortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$gameCount games",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
            }

            // Neon Cyan-to-Violet Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(InfinityColors.ObsidianBase.copy(alpha = 0.85f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.12f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    InfinityColors.AuroraCyan,
                                    accentColor,
                                    InfinityColors.AuroraMagenta
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun BentoFavoriteCoverCell(
    game: GameEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cellShape = RoundedCornerShape(7.dp)
    Surface(
        shape = cellShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (game != null) {
                Color.White.copy(alpha = 0.24f)
            } else {
                InfinityColors.HairlineBorder
            }
        ),
        modifier = modifier
            .clip(cellShape)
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
                    artworkImageRequest(context, game.coverArtPath ?: game.screenshotPath, 160, 220)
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
                                Brush.linearGradient(
                                    listOf(
                                        InfinityColors.AuroraViolet.copy(alpha = 0.42f),
                                        InfinityColors.AuroraCyan.copy(alpha = 0.28f)
                                    )
                                )
                            )
                            .padding(3.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pink heart badge in top-right corner matching photo
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.5.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(InfinityColors.ObsidianBase.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(8.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Favorite",
                    tint = InfinityColors.TextSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun BentoRecentCoverCard(
    game: GameEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(9.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (game != null) {
                Color.White.copy(alpha = 0.26f)
            } else {
                InfinityColors.HairlineBorder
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
                    artworkImageRequest(context, game.coverArtPath ?: game.screenshotPath, 160, 220)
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
                                        InfinityColors.AuroraCyan.copy(alpha = 0.35f),
                                        InfinityColors.AuroraViolet.copy(alpha = 0.45f),
                                        InfinityColors.ObsidianBase
                                    )
                                )
                            )
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom frosted playtime pill overlay matching photo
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
                    color = InfinityColors.ObsidianBase.copy(alpha = 0.86f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 3.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = InfinityColors.AuroraCyan,
                            modifier = Modifier.size(8.5.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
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
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun CompanionAndroidFolderOverview(
    uiState: InfinityUiState,
    onLaunchAndroidApp: (AndroidAppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val apps = uiState.currentAndroidFolderApps
    val selected = apps.firstOrNull { it.packageName == uiState.coordinator.selectedAndroidAppPackage }
        ?: apps.firstOrNull()
    val folderTitle = uiState.openedFolderTile?.displayName ?: "Android Games"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = folderTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (selected != null) {
            InfinityCard(
                accent = accent,
                isSelected = true,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bitmap = remember(selected.packageName, selected.icon) {
                        selected.icon?.let { drawableToImageBitmap(it) }
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = selected.label,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = accent, modifier = Modifier.size(38.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(selected.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selected.packageName, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CompanionBadge(text = appDisplayModeLabel(selected), color = accent)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CompanionStatCard(label = "Folder Items", value = "${apps.size}", color = accent, modifier = Modifier.weight(1f))
            CompanionStatCard(label = "Launches", value = "${selected?.launchCount ?: 0}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
        }
    }
}
