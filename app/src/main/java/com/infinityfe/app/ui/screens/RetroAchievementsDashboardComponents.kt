package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.infinityfe.app.R
import com.infinityfe.app.retroachievements.AchievementPlanner
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaAchievementSort
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.retroachievements.RaUiState
import com.infinityfe.app.retroachievements.RaWantToPlayGame
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessIllustratedEmptyState
import com.infinityfe.app.ui.components.FramelessTabItem
import com.infinityfe.app.ui.components.FramelessUnderlineTabBar
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.LazyLayoutKeys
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
 * Slim borderless mastery hairline header anchoring the post-login RetroAchievements hub.
 */
@Composable
fun RaTrophyGoldHeroBanner(
    ra: RaUiState,
    isControllerMode: Boolean,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalTracked = (ra.completionGames.size).coerceAtLeast(1)
    val masteryFraction = if (ra.completionGames.isNotEmpty()) {
        (ra.masteredCount.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val stats = remember(ra.profile, ra.masteredCount, ra.beatenCount) {
        buildList {
            ra.profile?.rank?.let { rank ->
                add(Triple("RANK", "#$rank", RaWarmAmber))
            }
            add(
                Triple(
                    "POINTS",
                    String.format(Locale.US, "%,d", ra.profile?.totalPoints ?: 0),
                    RaTrophyGold
                )
            )
            add(Triple("MASTERED", "${ra.masteredCount}", RaTrophyGold))
            add(Triple("BEATEN", "${ra.beatenCount}", InfinityColors.Success))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ra_profile_hero_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(InfinityColors.ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.4.dp, RaTrophyGold.copy(alpha = 0.86f)),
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
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ra.profile?.username ?: ra.username,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 16.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "HARDCORE PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = RaTrophyGold,
                        maxLines = 1
                    )
                }
                val motto = ra.profile?.motto?.takeIf { it.isNotBlank() }
                if (motto != null) {
                    Text(
                        text = motto,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FramelessHairlineStatStrip(
                stats = stats,
                compact = true,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            RaMasteryRing(
                progress = masteryFraction,
                ringColor = RaTrophyGold,
                size = 38.dp,
                strokeWidth = 3.dp
            )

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
        FramelessHairlineDivider(accent = RaTrophyGold, alpha = 0.09f)
    }
}

/**
 * Circular Mastery Progress Ring drawn cleanly on Canvas with centered monospace percentage.
 */
@Composable
fun RaMasteryRing(
    progress: Float,
    modifier: Modifier = Modifier,
    ringColor: Color = RaTrophyGold,
    size: Dp = 42.dp,
    strokeWidth: Dp = 3.5.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val pct = (clamped * 100f).roundToInt()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.72f)),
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
                drawArc(
                    color = ringColor.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round)
                )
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
 * Frameless studio trophy tile for the RetroAchievements "My Games" grid.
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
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
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = game.consoleName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMastered) RaTrophyGold else InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 13.sp,
                            lineHeight = 15.5.sp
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
                    text = "${game.bestEarnedCount}/${game.maxPossible} · $pct%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontFamily = InfinityMonoFont,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
                val awardText = when (game.highestAwardKind?.lowercase()) {
                    "mastered" -> "MASTERED"
                    "completed" -> "COMPLETED"
                    "beaten-hardcore" -> "BEATEN HC"
                    "beaten-softcore" -> "BEATEN"
                    else -> null
                }
                if (awardText != null) {
                    Text(
                        text = awardText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.5.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isMastered) RaTrophyGold else InfinityColors.Success,
                        maxLines = 1
                    )
                }
            }

            ThinGlowingProgressBar(
                fraction = game.completionFraction.coerceIn(0f, 1f),
                startColor = if (isMastered) RaWarmAmber else InfinityColors.DownloadsPrimary,
                endColor = if (isMastered) RaTrophyGold else InfinityColors.DownloadsSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Frameless studio tile for the RetroAchievements "Want to Play" grid.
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
        shape = RoundedCornerShape(10.dp),
        focusedScale = 1.035f,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ra_wtp_card_${game.gameId}")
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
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
                            Icons.Rounded.Stars,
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
                    Text(
                        text = game.consoleName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.6.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = RaWarmAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 13.sp,
                            lineHeight = 15.5.sp
                        ),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FramelessHairlineDivider(alpha = 0.07f)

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
                Text(
                    text = "${game.pointsTotal} PTS",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.Bold,
                    color = RaTrophyGold
                )
            }
        }
    }
}

/**
 * Frameless Game Trophy List View: slim game mastery header + glowing underline filter tabs
 * + optional missables/easiest hairline strip + full-width flush hairline achievement rows.
 */
@Composable
fun RaSplitGameDetailView(
    detail: RaGameDetail,
    ra: RaUiState,
    selectedAchId: Int?,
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
    val trophyListState = rememberLazyListState()

    LaunchedEffect(effectiveSelectedId, deduplicatedAchievements.size) {
        val idx = deduplicatedAchievements.indexOfFirst { it.id == effectiveSelectedId }
        if (idx >= 0) {
            trophyListState.smartCenterScrollToItem(idx)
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

    val filterTabs = remember {
        RaAchievementFilter.entries.map { f ->
            FramelessTabItem(id = f, label = f.label)
        }
    }
    val achFilters = RaAchievementFilter.entries
    val selectedFilterIdx = achFilters.indexOf(ra.achievementFilter).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("ra_split_detail_view"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Slim Frameless Game Mastery Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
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
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = detail.consoleName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextMuted
                    )
                    Text(
                        text = "${detail.earnedCount}/${detail.numAchievements} TROPHIES · ${detail.earnedPoints}/${detail.totalPoints} PTS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = RaTrophyGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = detail.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 16.5.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(detail.developer, detail.released).joinToString(" · ")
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

            RaMasteryRing(
                progress = primaryFrac,
                ringColor = RaTrophyGold,
                size = 40.dp,
                strokeWidth = 3.2.dp
            )

            Column(
                modifier = Modifier.width(156.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RaMiniDualProgressBar(
                    label = "Hardcore",
                    percentText = detail.userCompletionHardcoreText,
                    fraction = hcFrac,
                    startColor = if (hcFrac >= 1f) RaWarmAmber else InfinityColors.DownloadsPrimary,
                    endColor = if (hcFrac >= 1f) RaTrophyGold else InfinityColors.DownloadsSecondary
                )
                RaMiniDualProgressBar(
                    label = "Standard",
                    percentText = detail.userCompletionText,
                    fraction = scFrac,
                    startColor = InfinityColors.DownloadsPrimary,
                    endColor = InfinityColors.DownloadsSecondary
                )
            }
        }

        FramelessHairlineDivider(accent = RaTrophyGold, alpha = 0.08f)

        // Glowing Underline Filter Tabs ([LB]/[RB]) + Sort ([L3]) Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FramelessUnderlineTabBar(
                tabs = filterTabs,
                selectedId = ra.achievementFilter,
                onSelect = onSetAchievementFilter,
                accent = RaTrophyGold,
                secondaryAccent = RaWarmAmber,
                showShoulderBumpers = true,
                onStepPrevious = {
                    if (selectedFilterIdx > 0) {
                        onSetAchievementFilter(achFilters[selectedFilterIdx - 1])
                    }
                },
                onStepNext = {
                    if (selectedFilterIdx < achFilters.lastIndex) {
                        onSetAchievementFilter(achFilters[selectedFilterIdx + 1])
                    }
                },
                lbTestTag = "ra_ach_filter_lb",
                rbTestTag = "ra_ach_filter_rb",
                compact = true,
                modifier = Modifier.weight(1f, fill = false)
            )

            Row(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ButtonGlyphCap(
                    key = "L3",
                    accent = RaWarmAmber,
                    highlighted = true,
                    compact = true
                )
                RaAchievementSort.entries.forEach { s ->
                    val isSortActive = ra.achievementSort == s
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 10.5.sp
                        ),
                        fontWeight = if (isSortActive) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSortActive) RaWarmAmber else InfinityColors.TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onSetAchievementSort(s) }
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                    )
                }
            }
        }

        FramelessHairlineDivider(alpha = 0.08f)

        // Slim Frameless Missables & Easiest Next Callout Strip
        if (calloutItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .testTag("ra_missables_easiest_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = null,
                        tint = RaTrophyGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "NEXT UP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.ExtraBold,
                        color = RaTrophyGold
                    )
                }
                FramelessVerticalHairline(height = 16.dp, alpha = 0.12f)
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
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
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isPlanned) tagColor.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { onTogglePlan(detail, ach) }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (tag == "MISSABLE") {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = tagColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = tagColor
                            )
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 128.dp)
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
                                tint = if (isPlanned) RaTrophyGold else InfinityColors.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
            FramelessHairlineDivider(alpha = 0.07f)
        }

        // Full-Width Flush Hairline Achievement Rows
        if (deduplicatedAchievements.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                FramelessIllustratedEmptyState(
                    drawableRes = R.drawable.img_studio_ra_trophy_monolith,
                    title = "No matching achievements",
                    subtitle = "Switch LB / RB trophy filters above to inspect other achievements for ${detail.title}.",
                    accent = RaTrophyGold,
                    secondaryAccent = RaWarmAmber,
                    illustrationHeight = 136.dp
                )
            }
        } else {
            LazyColumn(
                state = trophyListState,
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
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

@Composable
private fun RaMiniDualProgressBar(
    label: String,
    percentText: String,
    fraction: Float,
    startColor: Color,
    endColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                color = endColor
            )
        }
        ThinGlowingProgressBar(
            fraction = fraction.coerceIn(0f, 1f),
            startColor = startColor,
            endColor = endColor,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
