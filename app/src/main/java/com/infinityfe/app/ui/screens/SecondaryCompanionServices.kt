package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun CompanionRommOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val romm = uiState.rommState

    if (!romm.isConnected) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .focusProperties { canFocus = false },
            contentAlignment = Alignment.Center
        ) {
            CompanionEmptyServiceCard(
                icon = Icons.Rounded.CloudDownload,
                title = "RomM Game Server",
                description = "Sign in on the top screen to browse your personal game server and download titles straight to your device.",
                accent = accent
            )
        }
        return
    }

    val displayedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
        ?: uiState.displayedRommRoms.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if ((romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) && displayedRom != null) {
            val rom = displayedRom
            val coverReq = remember(rom.coverUrl, romm.authHeader) {
                rommImageRequest(context, rom.coverUrl, romm.authHeader, 260, 340)
            }
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == rom.id }
            val localInstalled = uiState.matchedLocalGameByRomId.containsKey(rom.id)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f)
                ) {
                    if (coverReq != null) {
                        AsyncImage(
                            model = coverReq,
                            contentDescription = rom.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = InfinityColors.TextMuted)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompanionBadge(text = rom.platformName, color = accent, filled = true)
                        if (localInstalled) {
                            CompanionBadge(text = "On Device", color = InfinityColors.Success, filled = true)
                        } else if (activeDl != null && (activeDl.statusEnum == DownloadStatus.DOWNLOADING || activeDl.statusEnum == DownloadStatus.QUEUED)) {
                            CompanionBadge(text = "${(activeDl.fraction * 100).toInt()}%", color = accent)
                        } else if (rom.sizeBytes > 0L) {
                            CompanionBadge(text = formatBytes(rom.sizeBytes), color = InfinityColors.TextSecondary)
                        }
                    }

                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metaSubline = buildList {
                        rom.companies.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        rom.releaseYear?.let { add("$it") }
                        if (rom.genres.isNotEmpty()) add(rom.genres.take(2).joinToString(" • "))
                    }.joinToString(" • ")
                    if (metaSubline.isNotBlank()) {
                        Text(
                            text = metaSubline,
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Server Status & File Size sub-pill row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val serverHost = remember(romm.serverUrl) {
                            romm.serverUrl
                                .removePrefix("https://")
                                .removePrefix("http://")
                                .substringBefore("/")
                                .ifBlank { "RomM" }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InfinityColors.Success.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, InfinityColors.Success.copy(alpha = 0.48f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = InfinityColors.Success,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Online • $serverHost",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = InfinityColors.Success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rom.sizeBytes > 0L && localInstalled) {
                            CompanionBadge(text = formatBytes(rom.sizeBytes), color = InfinityColors.TextSecondary)
                        }
                    }
                }
            }

            InfinityCard(
                accent = accent,
                cornerRadius = 14.dp,
                containerColor = InfinityColors.SmokedGlassTop,
                containerBottomColor = InfinityColors.SmokedGlassBottom,
                restingBorderColor = InfinityColors.TopLitGlassEdge,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .focusProperties { canFocus = false }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = rom.summary?.takeIf { it.isNotBlank() } ?: "No game summary available on your server.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = InfinityColors.TextPrimary.copy(alpha = 0.90f)
                    )
                }
            }
        } else {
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

            val shortMonogram = remember(highlighted?.slug, highlighted?.name, matchedLocalPlatform?.platform?.shortName) {
                matchedLocalPlatform?.platform?.shortName
                    ?: highlighted?.slug?.take(6)?.uppercase()
                    ?: "ROMM"
            }

            Box(
                modifier = Modifier.fillMaxSize(),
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InfinityColors.ObsidianElevated,
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (highlighted == null) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = InfinityColors.TextPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Text(
                                            text = shortMonogram,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = highlighted?.name ?: "Server Library",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${romm.user?.username ?: "Connected"} • ${romm.platforms.size} server consoles",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val romCount = highlighted?.romCount ?: totalServerRoms
                            val byteSize = highlighted?.sizeBytes ?: totalServerBytes
                            CompanionBadge(
                                text = "$romCount ${if (romCount == 1) "Game" else "Games"}",
                                color = accent,
                                filled = true
                            )
                            if (byteSize > 0L) {
                                CompanionBadge(
                                    text = formatBytes(byteSize),
                                    color = InfinityColors.TextSecondary
                                )
                            }
                            if (highlighted != null && !com.infinityfe.app.romm.isRommQuickViewId(highlighted.id)) {
                                val localCount = matchedLocalPlatform?.gameCount ?: 0
                                CompanionBadge(
                                    text = "$localCount on device",
                                    color = if (localCount > 0) InfinityColors.Success else InfinityColors.TextMuted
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
internal fun CompanionRaOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val ra = uiState.raState

    if (!ra.isLoggedIn) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .focusProperties { canFocus = false },
            contentAlignment = Alignment.Center
        ) {
            CompanionEmptyServiceCard(
                icon = Icons.Rounded.EmojiEvents,
                title = "RetroAchievements",
                description = "Sign in on the top screen to track game trophies, mastery progress, and points.",
                accent = accent
            )
        }
        return
    }

    val context = LocalContext.current
    val profile = ra.profile
    val detail = ra.selectedGameDetail
    val highlightedGame = ra.completionGames.firstOrNull { it.gameId == uiState.coordinator.highlightedRaGameId }
        ?: ra.completionGames.firstOrNull()
    val highlightedAch = detail?.achievements?.firstOrNull { it.id == uiState.coordinator.selectedRaAchievementId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Compact Profile Summary Card
        InfinityCard(
            accent = accent,
            cornerRadius = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = profile?.username ?: ra.username,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val rankText = profile?.rank?.let { "Rank #$it" } ?: "Unranked"
                    Text(
                        text = "${profile?.totalPoints ?: 0} pts • $rankText • ${ra.masteredCount} Mastered • ${ra.beatenCount} Beaten",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Highlighted Game Progress Card
        if (detail != null) {
            InfinityCard(
                accent = accent,
                isSelected = true,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        val detailArtReq = remember(artUrl) {
                            artworkImageRequest(context, artUrl, 160, 160)
                        }
                        if (detailArtReq != null) {
                            AsyncImage(
                                model = detailArtReq,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = detail.consoleName,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${detail.earnedCount} / ${detail.numAchievements} unlocked • ${detail.earnedPoints} / ${detail.totalPoints} pts",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }

                    val progressFraction = if (detail.numAchievements > 0) {
                        (detail.earnedCount.toFloat() / detail.numAchievements.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    ThinGlowingProgressBar(
                        fraction = progressFraction,
                        startColor = if (progressFraction >= 1f) Color(0xFFF59E0B) else InfinityColors.DownloadsPrimary,
                        endColor = if (progressFraction >= 1f) InfinityColors.TrophyGold else InfinityColors.DownloadsSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (highlightedAch != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val highlightedBadgeReq = remember(highlightedAch.badgeUrl) {
                                    artworkImageRequest(context, highlightedAch.badgeUrl, 96, 96)
                                }
                                AsyncImage(
                                    model = highlightedBadgeReq,
                                    contentDescription = highlightedAch.title,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${highlightedAch.title} (${highlightedAch.points} pts)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = highlightedAch.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InfinityColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (highlightedGame != null) {
            InfinityCard(
                accent = accent,
                isSelected = true,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val highlightedIconReq = remember(highlightedGame.imageIconUrl) {
                            artworkImageRequest(context, highlightedGame.imageIconUrl, 160, 160)
                        }
                        if (highlightedIconReq != null) {
                            AsyncImage(
                                model = highlightedIconReq,
                                contentDescription = highlightedGame.title,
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
                                text = highlightedGame.consoleName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = highlightedGame.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${highlightedGame.bestEarnedCount} / ${highlightedGame.maxPossible} unlocked",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        RaMasteryRing(
                            progress = highlightedGame.completionFraction,
                            ringColor = if (highlightedGame.completionFraction >= 1f) InfinityColors.TrophyGold else accent,
                            size = 46.dp,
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

@Composable
internal fun CompanionDownloadsOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Transfer Speed / Scraping Rate Sparkline Chart (backed by shared ViewModel history)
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

        // Active-transfer / scrape status strip with glowing progress bar & clear Estimated Time Remaining (ETA)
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

            InfinityCard(
                accent = accent,
                isHighlighted = true,
                cornerRadius = 14.dp,
                containerColor = InfinityColors.SmokedGlassTop,
                containerBottomColor = InfinityColors.SmokedGlassBottom,
                restingBorderColor = InfinityColors.TopLitGlassEdge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = e.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionBadge(
                                text = "${(activeTransfer.fraction * 100f).toInt()}%",
                                color = accent,
                                filled = true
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
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Est. Time: ${formatCompanionEta(activeEtaSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                            if (queueEtaSec != null && activeEtaSec != null && queueEtaSec > activeEtaSec + 2L) {
                                Text(
                                    text = "Queue ETA: ${formatCompanionEta(queueEtaSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary
                                )
                            } else if (activeTransfer.effectiveTotal > 0L) {
                                Text(
                                    text = "${formatBytes(activeTransfer.effectiveDownloaded)} / ${formatBytes(activeTransfer.effectiveTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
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
                                text = "Box Art ${scrape.completed}/${scrape.total} • ${scrape.currentTitle.ifBlank { "Working..." }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.DownloadsSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(scrapeFrac * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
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
            }
        } else {
            InfinityCard(
                accent = accent,
                cornerRadius = 14.dp,
                containerColor = InfinityColors.SmokedGlassTop,
                containerBottomColor = InfinityColors.SmokedGlassBottom,
                restingBorderColor = InfinityColors.TopLitGlassEdge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfinityIconBadge(
                        icon = Icons.Rounded.Download,
                        accent = InfinityColors.TextPrimary,
                        isFocused = false,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Transfers & Scraper Ready",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (completedCount > 0) {
                                "$completedCount completed • Queue ROMs from RomM or scan missing art"
                            } else {
                                "Queue ROMs from RomM or scan missing box art on the top screen"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Dual Storage Bars (Internal Storage + SD Card)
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
private fun CompanionEmptyServiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    accent: Color
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.SmokedGlassTop,
                        InfinityColors.SmokedGlassBottom
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            InfinityIconBadge(
                icon = icon,
                accent = accent,
                isFocused = false,
                size = 52.dp,
                iconSize = 26.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = InfinityColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
