package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.retroachievements.AchievementPlanner
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.retroachievements.RaWantToPlayGame
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleOsActionButton
import com.infinityfe.app.ui.components.ConsoleOsPill
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.components.ShoulderBumperStepCap
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import java.util.Locale
import kotlin.math.roundToInt

private val RaTrophyGold = InfinityColors.TrophyGold
private val RaWarmAmber = Color(0xFFF59E0B)

/**
 * Compact Trophy Gold hero banner anchoring the top of the post-login RetroAchievements hub.
 */
@Composable
fun RaTrophyGoldHeroBanner(
    ra: RaUiState,
    isControllerMode: Boolean,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bannerShape = RoundedCornerShape(14.dp)
    Surface(
        shape = bannerShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 0.85.dp,
            brush = Brush.verticalGradient(
                listOf(InfinityColors.TopLitRimWhite, RaTrophyGold.copy(alpha = 0.24f), InfinityColors.HairlineBorder)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        RaTrophyGold.copy(alpha = 0.14f),
                        InfinityColors.SmokedGlassTop.copy(alpha = 0.86f),
                        InfinityColors.SmokedGlassBottom.copy(alpha = 0.90f)
                    )
                )
            )
            .testTag("ra_profile_hero_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean profile avatar
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(InfinityColors.ObsidianBase)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.6.dp, RaTrophyGold),
                    modifier = Modifier.fillMaxSize()
                ) {}
                val pic = ra.profile?.userPicUrl
                if (pic != null) {
                    AsyncImage(
                        model = pic,
                        contentDescription = ra.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = RaTrophyGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ra.profile?.username ?: ra.username,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 16.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    InfinityPillBadge(
                        text = "TROPHY HUB",
                        accent = RaTrophyGold,
                        filled = false,
                        compact = true,
                        monospace = true
                    )
                }
                val motto = ra.profile?.motto?.takeIf { it.isNotBlank() }
                if (motto != null) {
                    Text(
                        text = motto,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Compact Hero Stat Pills: Rank, Points, Masteries, Beaten
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ra.profile?.rank?.let { rank ->
                    RaHeroStatChip(label = "RANK", value = "#$rank", tint = RaWarmAmber)
                }
                RaHeroStatChip(
                    label = "POINTS",
                    value = String.format(Locale.US, "%,d", ra.profile?.totalPoints ?: 0),
                    tint = RaTrophyGold
                )
                RaHeroStatChip(
                    label = "MASTERED",
                    value = "${ra.masteredCount}",
                    tint = RaTrophyGold
                )
                RaHeroStatChip(
                    label = "BEATEN",
                    value = "${ra.beatenCount}",
                    tint = InfinityColors.Success
                )
            }

            if (!isControllerMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh RetroAchievements",
                            tint = RaTrophyGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign Out",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RaHeroStatChip(
    label: String,
    value: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.ExtraBold,
                color = tint,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * Circular Mastery Progress Ring drawn cleanly on Canvas with centered monospace percentage.
 */
@Composable
fun RaMasteryRing(
    progress: Float,
    ringColor: Color = RaTrophyGold,
    size: Dp = 42.dp,
    strokeWidth: Dp = 3.5.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val pct = (clamped * 100f).roundToInt()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.76f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 1.15f
            val arcSize = Size(
                (this.size.width - inset * 2f).coerceAtLeast(1f),
                (this.size.height - inset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(inset, inset)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (clamped > 0f) {
                // Soft outer gold halo glow
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round)
                )
                // Crisp thin glowing gold arc
                drawArc(
                    brush = Brush.sweepGradient(listOf(ringColor, RaWarmAmber, Color(0xFFFFF3B0), ringColor)),
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = when {
                    size >= 54.dp -> 12.5.sp
                    size >= 38.dp -> 9.sp
                    else -> 8.sp
                }
            ),
            fontFamily = InfinityMonoFont,
            fontWeight = FontWeight.ExtraBold,
            color = if (pct >= 100) RaTrophyGold else InfinityColors.TextPrimary,
            maxLines = 1
        )
    }
}

/**
 * Poster card for the RetroAchievements "My Games" grid with a clean thin SteamOS bottom progress bar.
 */
@Composable
fun RaPosterGameCard(
    game: RaGameProgressSummary,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isMastered = game.highestAwardKind?.equals("mastered", ignoreCase = true) == true
    val cardAccent = if (isMastered) RaTrophyGold else InfinityColors.SteamCoolBlue
    val pct = (game.completionFraction.coerceIn(0f, 1f) * 100f).roundToInt()
    val iconReq = remember(game.imageIconUrl) {
        artworkImageRequest(context, game.imageIconUrl, 256, 256)
    }

    InfinityCard(
        isFocused = isSelected,
        isHighlighted = isMastered,
        accent = cardAccent,
        shape = RoundedCornerShape(10.dp),
        focusedScale = 1.04f,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ra_poster_card_${game.gameId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(InfinityColors.ObsidianElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconReq != null) {
                        AsyncImage(
                            model = iconReq,
                            contentDescription = game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    InfinityPillBadge(
                        text = game.consoleName,
                        accent = InfinityColors.TextSecondary,
                        filled = false,
                        compact = true
                    )
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 15.sp
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${game.bestEarnedCount}/${game.maxPossible} • $pct%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontFamily = InfinityMonoFont,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
                val awardText = when (game.highestAwardKind?.lowercase()) {
                    "mastered" -> "Mastered"
                    "completed" -> "Completed"
                    "beaten-hardcore" -> "Beaten HC"
                    "beaten-softcore" -> "Beaten"
                    else -> null
                }
                if (awardText != null) {
                    InfinityPillBadge(
                        text = awardText,
                        accent = if (isMastered) RaTrophyGold else InfinityColors.Success,
                        filled = isMastered,
                        compact = true
                    )
                }
            }

            // Thin SteamOS bottom progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(InfinityColors.TrackGraphite)
            ) {
                if (game.completionFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(game.completionFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (isMastered) RaTrophyGold else InfinityColors.SteamCoolBlue)
                    )
                }
            }
        }
    }
}

/**
 * Poster card for the RetroAchievements "Want to Play" grid.
 */
@Composable
fun RaWantToPlayPosterCard(
    game: RaWantToPlayGame,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iconReq = remember(game.imageIconUrl) {
        artworkImageRequest(context, game.imageIconUrl, 256, 256)
    }

    InfinityCard(
        isFocused = isSelected,
        accent = RaTrophyGold,
        shape = RoundedCornerShape(13.dp),
        focusedScale = 1.035f,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ra_wtp_card_${game.gameId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(InfinityColors.ObsidianElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconReq != null) {
                        AsyncImage(
                            model = iconReq,
                            contentDescription = game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Stars,
                            contentDescription = null,
                            tint = RaTrophyGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    InfinityPillBadge(
                        text = game.consoleName,
                        accent = RaWarmAmber,
                        filled = false,
                        compact = true
                    )
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 15.5.sp
                        ),
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${game.achievementsPublished} trophies",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    color = InfinityColors.TextSecondary
                )
                InfinityPillBadge(
                    text = "${game.pointsTotal} PTS",
                    accent = RaTrophyGold,
                    filled = false,
                    compact = true,
                    monospace = true
                )
            }
        }
    }
}

/**
 * Split Trophy Detail View: Left Hero Summary (~36% width: box art, Mastery Ring, Hardcore vs Standard
 * progress bars, filter/sort pills) + Right Trophy Pane (~64% width: Missables & Easiest Next top
 * quick-callout strip + filterable trophy badge list).
 */
@Composable
fun RaSplitGameDetailView(
    detail: RaGameDetail,
    ra: RaUiState,
    selectedAchId: Int?,
    isControllerMode: Boolean,
    onSetAchievementFilter: (RaAchievementFilter) -> Unit,
    onSetAchievementSort: (RaAchievementSort) -> Unit,
    onTogglePlan: (RaGameDetail, RaAchievement) -> Unit,
    renderAchievementRow: @Composable (RaAchievement, Boolean, Boolean, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = remember(detail) { AchievementPlanner.suggestNextUnlocks(detail, limitPerBucket = 3) }
    val filteredAchievements = remember(
        detail,
        ra.achievementFilter,
        ra.achievementSort,
        ra.plannedIds
    ) {
        AchievementPlanner.filterAndSortAchievements(
            achievements = detail.achievements,
            distinctPlayers = detail.numDistinctPlayers,
            filter = ra.achievementFilter,
            sort = ra.achievementSort,
            plannedIds = ra.plannedIds
        )
    }
    val deduplicatedAchievements = remember(filteredAchievements) { filteredAchievements.distinctBy { it.id } }
    val effectiveSelectedId = selectedAchId ?: deduplicatedAchievements.firstOrNull()?.id
    val trophyGridState = rememberLazyGridState()

    LaunchedEffect(effectiveSelectedId, deduplicatedAchievements.size) {
        val idx = deduplicatedAchievements.indexOfFirst { it.id == effectiveSelectedId }
        if (idx >= 0) {
            trophyGridState.animateScrollToItem(idx)
        }
    }

    val total = detail.numAchievements.coerceAtLeast(detail.achievements.size).coerceAtLeast(1)
    val hcFrac = (detail.numAwardedToUserHardcore.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val scFrac = (detail.earnedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val primaryFrac = if (detail.numAwardedToUserHardcore > 0) hcFrac else scFrac

    val calloutItems = remember(suggestions) {
        buildList {
            suggestions.missables.forEach { add("MISSABLE" to it) }
            suggestions.easiest.forEach { add("EASIEST" to it) }
            if (isEmpty()) {
                suggestions.progression.forEach { add("PROGRESSION" to it) }
            }
        }.distinctBy { it.second.id }.take(6)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("ra_split_detail_view")
    ) {
        val useTwoColumnTrophies = maxWidth >= 540.dp
        val achFilters = RaAchievementFilter.entries
        val selectedFilterIdx = achFilters.indexOf(ra.achievementFilter).coerceAtLeast(0)
        val achFilterListState = rememberLazyListState()
        LaunchedEffect(selectedFilterIdx) {
            achFilterListState.smartCenterScrollToItem(selectedFilterIdx)
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Wide Game-Art Mastery Banner across the top
            InfinityCard(
                isHighlighted = true,
                accent = RaTrophyGold,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        Box(
                            modifier = Modifier
                                .size(if (useTwoColumnTrophies) 66.dp else 56.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(InfinityColors.ObsidianElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            if (artUrl != null) {
                                AsyncImage(
                                    model = artUrl,
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = InfinityColors.TextSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                InfinityPillBadge(
                                    text = detail.consoleName,
                                    accent = InfinityColors.TextSecondary,
                                    filled = false,
                                    compact = true
                                )
                                Text(
                                    text = "${detail.earnedCount}/${detail.numAchievements} achievements • ${detail.earnedPoints}/${detail.totalPoints} pts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontFamily = InfinityMonoFont,
                                    fontWeight = FontWeight.Bold,
                                    color = RaTrophyGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (useTwoColumnTrophies) 16.sp else 14.5.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(detail.developer, detail.released).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(if (useTwoColumnTrophies) 186.dp else 132.dp)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                RaMiniDualProgressBar(
                                    label = "Hardcore",
                                    percentText = detail.userCompletionHardcoreText,
                                    fraction = hcFrac,
                                    barColor = RaTrophyGold
                                )
                                RaMiniDualProgressBar(
                                    label = "Standard",
                                    percentText = detail.userCompletionText,
                                    fraction = scFrac,
                                    barColor = InfinityColors.SteamCoolBlue
                                )
                            }
                        }
                    }

                    // Filter ([LB]/[RB]) & Sort ([L3]) Strip inside the Wide Game-Art Banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShoulderBumperStepCap(
                                isLeft = true,
                                canStep = selectedFilterIdx > 0,
                                accent = RaTrophyGold,
                                onStep = {
                                    if (selectedFilterIdx > 0) {
                                        onSetAchievementFilter(achFilters[selectedFilterIdx - 1])
                                    }
                                },
                                testTag = "ra_ach_filter_lb"
                            )
                            LazyRow(
                                state = achFilterListState,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .focusProperties { canFocus = false },
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(
                                    items = achFilters,
                                    key = { LazyLayoutKeys.raAchievementFilterPill(it.name) },
                                    contentType = { "ra_ach_filter_pill" }
                                ) { f ->
                                    ConsoleOsPill(
                                        label = f.label,
                                        selected = ra.achievementFilter == f,
                                        accent = RaTrophyGold,
                                        onClick = { onSetAchievementFilter(f) }
                                    )
                                }
                            }
                            ShoulderBumperStepCap(
                                isLeft = false,
                                canStep = selectedFilterIdx < achFilters.lastIndex,
                                accent = RaTrophyGold,
                                onStep = {
                                    if (selectedFilterIdx < achFilters.lastIndex) {
                                        onSetAchievementFilter(achFilters[selectedFilterIdx + 1])
                                    }
                                },
                                testTag = "ra_ach_filter_rb"
                            )
                        }

                        Row(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ButtonGlyphCap(
                                key = "L3",
                                accent = RaWarmAmber,
                                highlighted = true,
                                compact = true
                            )
                            RaAchievementSort.entries.forEach { s ->
                                ConsoleOsPill(
                                    label = s.label,
                                    selected = ra.achievementSort == s,
                                    accent = RaWarmAmber,
                                    onClick = { onSetAchievementSort(s) }
                                )
                            }
                        }
                    }
                }
            }

            // Slim Missables & Easiest Next Callout Strip
            if (calloutItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, RaTrophyGold.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ra_missables_easiest_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = RaTrophyGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "NEXT UP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                color = RaTrophyGold
                            )
                        }
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(
                                items = calloutItems,
                                key = { (tag, ach) -> LazyLayoutKeys.raCalloutAchievement(tag, ach.id) }
                            ) { (tag, ach) ->
                                val isPlanned = ach.id in ra.plannedIds
                                val tagColor = when (tag) {
                                    "MISSABLE" -> InfinityColors.Danger
                                    "EASIEST" -> InfinityColors.Success
                                    else -> RaTrophyGold
                                }
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = tagColor.copy(alpha = if (isPlanned) 0.16f else 0.08f),
                                    border = BorderStroke(
                                        width = if (isPlanned) 1.25.dp else 0.9.dp,
                                        color = tagColor.copy(alpha = if (isPlanned) 0.76f else 0.36f)
                                    ),
                                    onClick = { onTogglePlan(detail, ach) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (tag == "MISSABLE") {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = tagColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        InfinityPillBadge(
                                            text = tag,
                                            accent = tagColor,
                                            filled = true,
                                            compact = true,
                                            monospace = true
                                        )
                                        Text(
                                            text = ach.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.width(120.dp)
                                        )
                                        Text(
                                            text = "${ach.points}p",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = RaTrophyGold
                                        )
                                        Icon(
                                            imageVector = if (isPlanned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                                            contentDescription = if (isPlanned) "Planned" else "Pin to Plan",
                                            tint = if (isPlanned) RaTrophyGold else InfinityColors.TextSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-Width Two-Column Trophy Cards Grid under Wide Game-Art Banner
            if (deduplicatedAchievements.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No achievements match this filter",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InfinityColors.TextMuted
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (useTwoColumnTrophies) 2 else 1),
                    state = trophyGridState,
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(
                        items = deduplicatedAchievements,
                        key = { LazyLayoutKeys.raTrophyRow(it.id) },
                        contentType = { "ra_ach_row" }
                    ) { ach ->
                        val isPlanned = ach.id in ra.plannedIds
                        renderAchievementRow(
                            ach,
                            isPlanned,
                            ach.id == effectiveSelectedId
                        ) { onTogglePlan(detail, ach) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RaMiniDualProgressBar(
    label: String,
    percentText: String,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = InfinityColors.TextSecondary
            )
            Text(
                text = percentText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(InfinityColors.TrackGraphite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
