package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import com.infinityfe.app.R
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.romm.isRommQuickViewId
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.StudioVignetteIllustration
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.companionHingeBridgedBackdrop
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Display 1 (3.92" Companion) RomM Cloud Server view:
 * - Unlinked: Moody dark-studio personal cloud server blade artwork + plain-English connection guide.
 * - Platform Root: Frameless editorial server/console hero with glowing completion accent ring & hairline stats.
 * - Cloud ROM Selected: Strictly read-only frameless cloud hero, server host pill, hairline specs, and
 *   3-line tap-to-expand summary (downloading stays strictly controller-driven on Display 0).
 */
@Composable
internal fun CompanionRommOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val context = LocalContext.current
    val romm = uiState.rommState

    if (!romm.isConnected) {
        CompanionServiceSetupGuide(
            drawableRes = R.drawable.img_studio_romm_cloud_blade,
            eyebrow = "ROMM PERSONAL CLOUD",
            title = "Connect Your RomM Server",
            steps = listOf(
                "1. Enter your http:// or https:// RomM server URL on the top screen.",
                "2. Switch between Credentials and API Token with LB / RB.",
                "3. Press Test & Connect to browse cloud consoles and stream box art."
            ),
            accent = accent,
            secondaryAccent = secondaryAccent,
            modifier = modifier
        )
        return
    }

    val serverHost = remember(romm.serverUrl) {
        romm.serverUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .ifBlank { "RomM" }
    }
    val displayedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
        ?: uiState.displayedRommRoms.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
    ) {
        if ((romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) && displayedRom != null) {
            val rom = displayedRom
            val coverReq = remember(rom.coverUrl, romm.authHeader) {
                rommImageRequest(context, rom.coverUrl, romm.authHeader, 360, 460)
            }
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == rom.id }
            val localInstalled = uiState.matchedLocalGameByRomId.containsKey(rom.id)
            var summaryExpanded by remember(rom.id) { mutableStateOf(false) }

            // Frameless editorial cloud game hero with glowing completion/status accent ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                if (coverReq != null) {
                    val baseBg = InfinityColors.ObsidianBase
                    AsyncImage(
                        model = coverReq,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.28f,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to baseBg.copy(alpha = 0.22f),
                                            0.62f to baseBg.copy(alpha = 0.78f),
                                            1.0f to baseBg
                                        )
                                    )
                                )
                            }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(InfinityColors.ObsidianElevated)
                    ) {
                        if (coverReq != null) {
                            AsyncImage(
                                model = coverReq,
                                contentDescription = rom.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = InfinityColors.TextMuted
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = InfinityColors.Success,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = serverHost.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.Success,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = rom.name,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = 21.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subline = buildList {
                            if (rom.genres.isNotEmpty()) add(rom.genres.take(2).joinToString(" · "))
                            if (localInstalled) add("Installed on Device")
                        }.joinToString("  •  ")
                        if (subline.isNotBlank()) {
                            Text(
                                text = subline,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = if (localInstalled) InfinityColors.DownloadsSecondary else InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Glowing status ring (100% mint when installed, live % when downloading, subtle cloud ring otherwise)
                    val ringProgress = when {
                        localInstalled -> 1f
                        activeDl != null && (activeDl.statusEnum == DownloadStatus.DOWNLOADING || activeDl.statusEnum == DownloadStatus.QUEUED) ->
                            activeDl.fraction.coerceIn(0.05f, 1f)
                        else -> 0.16f
                    }
                    val ringColor = when {
                        localInstalled -> InfinityColors.DownloadsSecondary
                        activeDl != null -> InfinityColors.DownloadsPrimary
                        else -> accent
                    }
                    RaMasteryRing(
                        progress = ringProgress,
                        ringColor = ringColor,
                        size = 44.dp,
                        strokeWidth = 3.5.dp
                    )
                }
            }

            FramelessHairlineDivider(accent = accent, alpha = 0.09f)

            // Unboxed Monospace Cloud Specs (Read-only)
            FramelessHairlineStatStrip(
                stats = listOf(
                    Triple("PLATFORM", rom.platformName.ifBlank { "Cloud" }, accent),
                    Triple("YEAR", rom.releaseYear?.toString() ?: "—", null),
                    Triple("STUDIO", rom.companies.firstOrNull()?.takeIf { it.isNotBlank() } ?: "—", null),
                    Triple(
                        "CLOUD SIZE",
                        if (rom.sizeBytes > 0L) formatBytes(rom.sizeBytes) else "—",
                        if (localInstalled) InfinityColors.DownloadsSecondary else null
                    )
                ),
                compact = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            )
            FramelessHairlineDivider(alpha = 0.07f)

            // Clean 3-line fade-masked summary with tap-to-expand
            val summaryText = rom.summary?.takeIf { it.isNotBlank() }
                ?: "No cloud summary available on your RomM server."
            val canExpand = summaryText.length > 150
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .clickable(enabled = canExpand) { summaryExpanded = !summaryExpanded }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val baseBg = InfinityColors.ObsidianBase
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp
                    ),
                    color = InfinityColors.TextSecondary,
                    maxLines = if (summaryExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (!summaryExpanded && canExpand) {
                        Modifier.drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.55f to Color.Transparent,
                                        1.0f to baseBg.copy(alpha = 0.88f)
                                    )
                                )
                            )
                        }
                    } else Modifier
                )
                if (canExpand) {
                    Text(
                        text = if (summaryExpanded) "TAP TO COLLAPSE" else "TAP TO READ MORE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent.copy(alpha = 0.85f)
                    )
                }
            }
        } else {
            // Connected RomM Platform / Server Root Overview
            val highlighted = romm.highlightedPlatform
            val totalServerRoms = remember(romm.platforms) { romm.platforms.sumOf { it.romCount } }
            val totalServerBytes = remember(romm.platforms) { romm.platforms.sumOf { it.sizeBytes } }
            val matchedLocalPlatform = remember(highlighted, uiState.platforms) {
                if (highlighted == null) null
                else uiState.platforms.firstOrNull { entry ->
                    entry.platform.id.equals(highlighted.fsSlug, ignoreCase = true) ||
                        entry.platform.id.equals(highlighted.slug, ignoreCase = true) ||
                        entry.platform.folderAliases().any { folder ->
                            folder.equals(highlighted.fsSlug, ignoreCase = true) ||
                                folder.equals(highlighted.slug, ignoreCase = true)
                        }
                }
            }
            val romCount = highlighted?.romCount ?: totalServerRoms
            val byteSize = highlighted?.sizeBytes ?: totalServerBytes
            val localCount = if (highlighted != null && !isRommQuickViewId(highlighted.id)) {
                matchedLocalPlatform?.gameCount ?: 0
            } else {
                uiState.matchedLocalGameByRomId.size
            }
            val syncedRatio = if (romCount > 0) {
                (localCount.toFloat() / romCount.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                StudioVignetteIllustration(
                    drawableRes = R.drawable.img_studio_romm_cloud_blade,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    imageAlpha = 0.24f,
                    tintStrength = 0.16f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxWidth(0.58f)
                        .fillMaxHeight(0.82f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = InfinityColors.Success,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${romm.user?.username ?: "ONLINE"} · $serverHost".uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = InfinityMonoFont,
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.Success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = highlighted?.name ?: "RomM Cloud Library",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 25.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${romm.platforms.size} cloud consoles available • Press Confirm on top screen to browse",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = InfinityColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        RaMasteryRing(
                            progress = syncedRatio,
                            ringColor = if (localCount > 0) InfinityColors.DownloadsSecondary else accent,
                            size = 52.dp,
                            strokeWidth = 4.dp
                        )
                    }
                }
            }

            FramelessHairlineDivider(accent = accent, alpha = 0.10f)
            FramelessHairlineStatStrip(
                stats = listOf(
                    Triple("CLOUD ROMS", String.format(Locale.US, "%,d", romCount), accent),
                    Triple("ARCHIVE SIZE", if (byteSize > 0L) formatBytes(byteSize) else "—", null),
                    Triple(
                        "ON DEVICE",
                        "$localCount Installed",
                        if (localCount > 0) InfinityColors.DownloadsSecondary else null
                    )
                ),
                compact = false,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

/**
 * Display 1 (3.92" Companion) RetroAchievements view:
 * - Unlinked: Dark-studio obsidian & gold trophy monolith render + Web API Key setup guide.
 * - Root Grid: Global rank, total points, mastered/beaten stats, and highlighted game with glowing ring.
 * - Inside Game Trophy List (`detail != null`): Spotlights the currently focused individual achievement
 *   with high-res glowing badge, points, unlock status, and full unlock criteria.
 */
@Composable
internal fun CompanionRaOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val ra = uiState.raState

    if (!ra.isLoggedIn) {
        CompanionServiceSetupGuide(
            drawableRes = R.drawable.img_studio_ra_trophy_monolith,
            eyebrow = "RETROACHIEVEMENTS",
            title = "Track Classic Trophies",
            steps = listOf(
                "1. Open retroachievements.org → Settings → Keys on your browser.",
                "2. Copy your personal Web API Key.",
                "3. Enter your Username and Web API Key on the top screen."
            ),
            accent = accent,
            secondaryAccent = secondaryAccent,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val profile = ra.profile
    val detail = ra.selectedGameDetail
    val highlightedGame = ra.completionGames.firstOrNull { it.gameId == uiState.coordinator.highlightedRaGameId }
        ?: ra.completionGames.firstOrNull()
    val spotlightAch = detail?.achievements?.firstOrNull { it.id == uiState.coordinator.selectedRaAchievementId }
        ?: detail?.achievements?.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
    ) {
        if (detail != null) {
            // Drill-down mode: Slim game mastery bar + Full Focused Trophy Spotlight
            val progressFraction = if (detail.numAchievements > 0) {
                (detail.earnedCount.toFloat() / detail.numAchievements.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.consoleName.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 19.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${detail.earnedCount}/${detail.numAchievements} · ${detail.earnedPoints}/${detail.totalPoints} pts",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TrophyGold
                )
            }
            ThinGlowingProgressBar(
                fraction = progressFraction,
                startColor = if (progressFraction >= 1f) Color(0xFFF59E0B) else InfinityColors.DownloadsPrimary,
                endColor = if (progressFraction >= 1f) InfinityColors.TrophyGold else InfinityColors.DownloadsSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FramelessHairlineDivider(accent = accent, alpha = 0.09f)

            if (spotlightAch != null) {
                val isHardcore = spotlightAch.isEarnedHardcore
                val isEarned = spotlightAch.isEarned
                val isMissable = spotlightAch.type?.equals("missable", ignoreCase = true) == true
                val statusColor = when {
                    isHardcore -> InfinityColors.TrophyGold
                    isEarned -> InfinityColors.DownloadsSecondary
                    isMissable -> InfinityColors.Warning
                    else -> InfinityColors.TextSecondary
                }
                val statusLabel = when {
                    isHardcore -> "Hardcore Unlocked"
                    isEarned -> "Unlocked"
                    else -> "Locked"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val badgeReq = remember(spotlightAch.badgeUrl) {
                        artworkImageRequest(context, spotlightAch.badgeUrl, 160, 160)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(InfinityColors.ObsidianElevated)
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        statusColor.copy(alpha = 0.85f),
                                        accent.copy(alpha = 0.35f)
                                    )
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        if (badgeReq != null) {
                            AsyncImage(
                                model = badgeReq,
                                contentDescription = spotlightAch.title,
                                contentScale = ContentScale.Crop,
                                alpha = if (isEarned) 1f else 0.72f,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Icon(
                                imageVector = if (isEarned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "FOCUSED TROPHY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                        Text(
                            text = spotlightAch.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = InfinityDisplayFont,
                                fontSize = 21.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FramelessHairlineDivider(alpha = 0.07f)
                FramelessHairlineStatStrip(
                    stats = listOf(
                        Triple("POINTS", "${spotlightAch.points} pts", InfinityColors.TrophyGold),
                        Triple("STATUS", statusLabel, statusColor),
                        Triple(
                            "TYPE",
                            spotlightAch.type?.replaceFirstChar { it.uppercase() } ?: "Standard",
                            if (isMissable) InfinityColors.Warning else null
                        )
                    ),
                    compact = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
                FramelessHairlineDivider(alpha = 0.07f)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = spotlightAch.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp
                        ),
                        color = InfinityColors.TextPrimary.copy(alpha = 0.92f)
                    )
                }
            }
        } else {
            // RA Root: Global Rank, Points & Mastery Monospace Columns + Highlighted Game Ring
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val userPicReq = remember(profile?.userPicUrl) {
                    artworkImageRequest(context, profile?.userPicUrl, 128, 128)
                }
                if (userPicReq != null) {
                    AsyncImage(
                        model = userPicReq,
                        contentDescription = ra.username,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = InfinityColors.TrophyGold,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RETROACHIEVEMENTS PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Text(
                        text = profile?.username ?: ra.username,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = InfinityDisplayFont,
                            fontSize = 22.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FramelessHairlineDivider(accent = accent, alpha = 0.09f)
            FramelessHairlineStatStrip(
                stats = listOf(
                    Triple("GLOBAL RANK", profile?.rank?.let { "#${String.format(Locale.US, "%,d", it)}" } ?: "Unranked", accent),
                    Triple("POINTS", String.format(Locale.US, "%,d", profile?.totalPoints ?: 0), InfinityColors.TrophyGold),
                    Triple("MASTERED", "${ra.masteredCount}", InfinityColors.TrophyGold),
                    Triple("BEATEN", "${ra.beatenCount}", null)
                ),
                compact = true,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            FramelessHairlineDivider(alpha = 0.08f)

            if (highlightedGame != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val highlightedIconReq = remember(highlightedGame.imageIconUrl) {
                            artworkImageRequest(context, highlightedGame.imageIconUrl, 160, 160)
                        }
                        if (highlightedIconReq != null) {
                            AsyncImage(
                                model = highlightedIconReq,
                                contentDescription = highlightedGame.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = highlightedGame.consoleName.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = InfinityMonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.7.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = highlightedGame.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = InfinityDisplayFont,
                                    fontSize = 20.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${highlightedGame.bestEarnedCount} / ${highlightedGame.maxPossible} trophies unlocked",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = InfinityColors.TextSecondary
                            )
                        }
                        RaMasteryRing(
                            progress = highlightedGame.completionFraction,
                            ringColor = if (highlightedGame.completionFraction >= 1f) InfinityColors.TrophyGold else accent,
                            size = 50.dp,
                            strokeWidth = 4.dp
                        )
                    }

                    ThinGlowingProgressBar(
                        fraction = highlightedGame.completionFraction,
                        startColor = if (highlightedGame.completionFraction >= 1f) Color(0xFFF59E0B) else InfinityColors.DownloadsPrimary,
                        endColor = if (highlightedGame.completionFraction >= 1f) InfinityColors.TrophyGold else InfinityColors.DownloadsSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Display 1 (3.92" Companion) Downloads & Artwork Scraper telemetry deck:
 * - Full-width frameless Cyan-to-Mint speed / scrape waveform
 * - Hairline-divided active transfer / artwork scrape progress zone
 * - Slim full-width Internal + SD storage meters
 */
@Composable
internal fun CompanionDownloadsOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val context = LocalContext.current
    val downloads = uiState.downloads
    val scrape = uiState.scrapeProgress
    val activeList = remember(downloads) {
        downloads.filter { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }
    }
    val completedCount = remember(downloads) {
        downloads.count { it.statusEnum == DownloadStatus.COMPLETED }
    }
    val totalSpeed = remember(downloads) {
        downloads
            .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
            .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }
    }
    val isDownloadingActive = activeList.any { it.statusEnum == DownloadStatus.DOWNLOADING }
    val activeTransfer = activeList.firstOrNull { it.statusEnum == DownloadStatus.DOWNLOADING }
        ?: activeList.firstOrNull()
    val latestHistorySpeed = uiState.downloadSpeedHistory.lastOrNull() ?: 0L
    val effectiveCurrentSpeed = when {
        totalSpeed > 0L -> totalSpeed
        isDownloadingActive -> latestHistorySpeed
        else -> 0L
    }

    val romRootPath = uiState.settings.romRootPath
    val romRootTreeUri = uiState.settings.romRootTreeUri
    val secondaryRomRootPath = uiState.settings.secondaryRomRootPath
    val secondaryRomRootTreeUri = uiState.settings.secondaryRomRootTreeUri
    var storageVolumes by remember { mutableStateOf<List<StorageVolumeInfo>>(emptyList()) }
    LaunchedEffect(
        romRootPath,
        secondaryRomRootPath,
        romRootTreeUri,
        secondaryRomRootTreeUri,
        completedCount
    ) {
        storageVolumes = withContext(Dispatchers.IO) {
            readAllStorageVolumes(
                context = context,
                romRootPath = romRootPath,
                romRootTreeUri = romRootTreeUri,
                secondaryRomRootPath = secondaryRomRootPath,
                secondaryRomRootTreeUri = secondaryRomRootTreeUri
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Full-Width Cyan-to-Mint Speed / Scrape Waveform
        LiveDownloadSpeedGraphCard(
            samples = uiState.downloadSpeedHistory,
            currentBytesPerSec = effectiveCurrentSpeed,
            isActive = isDownloadingActive || activeTransfer != null,
            accent = accent,
            compact = false,
            etaSeconds = activeTransfer?.liveProgress?.etaSeconds,
            downloadedBytes = activeTransfer?.effectiveDownloaded ?: 0L,
            totalBytes = activeTransfer?.effectiveTotal ?: 0L,
            isScraping = scrape.isScraping,
            scrapeRateSamples = uiState.scrapeRateHistory,
            scrapeCompleted = scrape.completed,
            scrapeTotal = scrape.total
        )

        // 2. Flush Hairline Active Transfer / Artwork Scrape Progress Zone
        if (activeTransfer != null || scrape.isScraping) {
            val activeEtaSec = activeTransfer?.liveProgress?.etaSeconds
                ?: run {
                    val remaining = ((activeTransfer?.effectiveTotal ?: 0L) - (activeTransfer?.effectiveDownloaded ?: 0L)).coerceAtLeast(0L)
                    if (remaining > 0L && effectiveCurrentSpeed > 0L) remaining / effectiveCurrentSpeed else null
                }
            val queuedRemainingBytes = remember(uiState.downloads) {
                uiState.downloads
                    .filter { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }
                    .sumOf { (it.effectiveTotal - it.effectiveDownloaded).coerceAtLeast(0L) }
            }
            val queueEtaSec = if (queuedRemainingBytes > 0L && effectiveCurrentSpeed > 0L) {
                queuedRemainingBytes / effectiveCurrentSpeed
            } else activeEtaSec

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (activeTransfer != null) {
                    val e = activeTransfer.entity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Downloading,
                            contentDescription = null,
                            tint = InfinityColors.DownloadsPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = e.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(activeTransfer.fraction * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.DownloadsSecondary
                        )
                    }
                    ThinGlowingProgressBar(
                        fraction = activeTransfer.fraction,
                        startColor = InfinityColors.DownloadsPrimary,
                        endColor = InfinityColors.DownloadsSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Estimated time remaining",
                                tint = InfinityColors.DownloadsSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Est. Time: ${formatCompanionEta(activeEtaSec)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = InfinityMonoFont),
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                        if (queueEtaSec != null && activeEtaSec != null && queueEtaSec > activeEtaSec + 2L) {
                            Text(
                                text = "Queue ETA ${formatCompanionEta(queueEtaSec)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = InfinityMonoFont),
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                }
                if (scrape.isScraping) {
                    val scrapeFrac = if (scrape.total > 0) scrape.completed.toFloat() / scrape.total.toFloat() else 0f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Artwork ${scrape.completed}/${scrape.total} · ${scrape.currentTitle.ifBlank { "Scanning…" }}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.DownloadsSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(scrapeFrac * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = InfinityMonoFont,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.DownloadsSecondary
                        )
                    }
                    ThinGlowingProgressBar(
                        fraction = scrapeFrac,
                        startColor = InfinityColors.DownloadsPrimary,
                        endColor = InfinityColors.DownloadsSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            FramelessHairlineDivider(alpha = 0.07f)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "QUEUE IDLE · READY FOR TRANSFERS & SCRAPING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextMuted
                )
                if (completedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.DownloadsSecondary.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, InfinityColors.DownloadsSecondary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "$completedCount Done",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = InfinityMonoFont,
                                fontSize = 11.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.DownloadsSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            FramelessHairlineDivider(alpha = 0.07f)
        }

        // 3. Frameless Full-Width Internal & SD Storage Bars
        MultiStorageVolumesCard(
            volumes = storageVolumes,
            accent = accent,
            compact = false
        )
    }
}

private fun formatCompanionEta(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Calculating..."
    val hrs = seconds / 3600L
    val mins = (seconds % 3600L) / 60L
    val secs = seconds % 60L
    return when {
        hrs > 0L -> "${hrs}h ${mins}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

@Composable
private fun CompanionServiceSetupGuide(
    drawableRes: Int,
    eyebrow: String,
    title: String,
    steps: List<String>,
    accent: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .companionHingeBridgedBackdrop(accent = accent, secondaryAccent = secondaryAccent)
            .focusProperties { canFocus = false }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StudioVignetteIllustration(
            drawableRes = drawableRes,
            accent = accent,
            secondaryAccent = secondaryAccent,
            imageAlpha = 0.88f,
            tintStrength = 0.18f,
            modifier = Modifier
                .fillMaxWidth(0.36f)
                .fillMaxHeight(0.84f)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.9.sp
                ),
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 23.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary
            )
            FramelessHairlineDivider(accent = accent, alpha = 0.12f)
            steps.forEach { step ->
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 20.5.sp
                    ),
                    color = InfinityColors.TextSecondary
                )
            }
        }
    }
}
