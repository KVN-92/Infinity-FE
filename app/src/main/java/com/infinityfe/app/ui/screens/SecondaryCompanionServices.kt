package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.retroachievements.raBadgeUrl
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.LiveDownloadSpeedGraphCard
import com.infinityfe.app.ui.components.MultiStorageVolumesCard
import com.infinityfe.app.ui.components.StorageVolumeInfo
import com.infinityfe.app.ui.components.artworkImageRequest
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.readAllStorageVolumes
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompanionRommOverview(
    uiState: InfinityUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val context = LocalContext.current
    val romm = uiState.rommState

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Frosted Glass Server Health Banner
        val statusAccent = if (romm.isConnected) InfinityColors.AuroraEmerald else InfinityColors.AuroraCoral
        val bannerShape = RoundedCornerShape(15.dp)
        Surface(
            shape = bannerShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.35.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        InfinityColors.GlassRimHighlight,
                        statusAccent.copy(alpha = 0.62f),
                        InfinityColors.AuroraCyan.copy(alpha = 0.35f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(bannerShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassSurfaceTop,
                            InfinityColors.GlassSurfaceBottom
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (romm.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (romm.isConnected) InfinityColors.AuroraEmerald else InfinityColors.AuroraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (romm.isConnected) "RomM Connected" else "RomM Disconnected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = InfinityColors.TextPrimary
                    )
                    Text(
                        text = if (romm.isConnected) {
                            "${romm.user?.username ?: "User"} @ ${romm.serverUrl}"
                        } else {
                            "Sign in on top screen to browse remote ROMs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (romm.isConnected) {
                    CompanionBadge(text = "${romm.platforms.size} sys", color = InfinityColors.AuroraEmerald, filled = true)
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InfinityColors.AuroraCoral.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, InfinityColors.AuroraCoral.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = InfinityColors.AuroraCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.AuroraCoral
                            )
                        }
                    }
                }
            }
        }

        if (!romm.isConnected) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionStatCard(
                    label = "Local ROMs",
                    value = "${uiState.allGamesCount}",
                    color = InfinityColors.AuroraEmerald,
                    icon = Icons.Rounded.Folder,
                    trailingIcon = Icons.Rounded.Memory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                CompanionStatCard(
                    label = "Queued",
                    value = "${uiState.downloads.count { it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING }}",
                    color = InfinityColors.AuroraGold,
                    icon = Icons.Rounded.Downloading,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            return
        }

        val displayedRom = uiState.displayedRommRoms.firstOrNull { it.id == romm.selectedRomId }
            ?: uiState.displayedRommRoms.firstOrNull()
        if ((romm.openedPlatformId != null || romm.searchQuery.isNotBlank()) && displayedRom != null) {
            val rom = displayedRom
            val coverReq = remember(rom.coverUrl, romm.authHeader) {
                rommImageRequest(context, rom.coverUrl, romm.authHeader, 240, 320)
            }
            val activeDl = uiState.downloads.firstOrNull { it.entity.rommRomId == rom.id }
            val localInstalled = uiState.matchedLocalGameByRomId.containsKey(rom.id)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(0.75f)
                ) {
                    if (coverReq != null) {
                        AsyncImage(model = coverReq, contentDescription = rom.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(rom.platformName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                    Text(rom.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        CompanionBadge(text = formatBytes(rom.sizeBytes), color = InfinityColors.TextSecondary)
                        rom.releaseYear?.let { CompanionBadge(text = "$it", color = InfinityColors.TextSecondary) }
                        rom.regions.firstOrNull()?.takeIf { it.isNotBlank() }?.let { region ->
                            CompanionBadge(text = region.uppercase(), color = InfinityColors.TextSecondary)
                        }
                        if (rom.raGameId != null) {
                            CompanionBadge(text = "RA", color = InfinityColors.Warning)
                        }
                        if (localInstalled) {
                            CompanionBadge(text = "Installed", color = InfinityColors.Success)
                        }
                        if (activeDl != null && (activeDl.statusEnum == DownloadStatus.DOWNLOADING || activeDl.statusEnum == DownloadStatus.QUEUED)) {
                            CompanionBadge(text = "${(activeDl.fraction * 100).toInt()}%", color = accent)
                        }
                    }
                    val metaSubline = buildList {
                        rom.companies.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (rom.genres.isNotEmpty()) add(rom.genres.take(2).joinToString(" • "))
                    }.joinToString(" • ")
                    if (metaSubline.isNotBlank()) {
                        Text(
                            text = metaSubline,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            InfinityCard(
                accent = accent,
                secondaryAccent = InfinityColors.AuroraEmerald,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .focusProperties { canFocus = false }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rom.summary?.takeIf { it.isNotBlank() } ?: "No synopsis provided on server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextSecondary
                    )
                    Text(
                        text = "File: ${rom.fileName}${if (rom.isMultiFile) " (Multi-File)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            val totalServerRoms = remember(romm.platforms) { romm.platforms.sumOf { it.romCount } }
            val totalServerBytes = remember(romm.platforms) { romm.platforms.sumOf { it.sizeBytes } }
            val highlighted = romm.highlightedPlatform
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                CompanionStatCard(label = "Remote ROMs", value = "$totalServerRoms", color = accent, modifier = Modifier.weight(1f))
                CompanionStatCard(label = "Archive Size", value = formatBytes(totalServerBytes), color = InfinityColors.Success, modifier = Modifier.weight(1f))
            }
            if (highlighted != null) {
                InfinityCard(
                    accent = accent,
                    secondaryAccent = InfinityColors.AuroraEmerald,
                    isSelected = true,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(highlighted.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val isQuickView = com.infinityfe.app.romm.isRommQuickViewId(highlighted.id)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (isQuickView) {
                                CompanionBadge(text = "QUICK VIEW", color = accent)
                                if (highlighted.romCount > 0) {
                                    CompanionBadge(text = "${highlighted.romCount} ROMs", color = InfinityColors.TextSecondary)
                                }
                                if (highlighted.sizeBytes > 0L) {
                                    CompanionBadge(text = formatBytes(highlighted.sizeBytes), color = InfinityColors.TextSecondary)
                                }
                            } else {
                                CompanionBadge(text = "${highlighted.romCount} ROMs", color = accent)
                                CompanionBadge(text = formatBytes(highlighted.sizeBytes), color = InfinityColors.TextSecondary)
                                CompanionBadge(
                                    text = "Local: ${matchedLocalPlatform?.gameCount ?: 0}",
                                    color = if ((matchedLocalPlatform?.gameCount ?: 0) > 0) InfinityColors.Success else InfinityColors.TextMuted
                                )
                                CompanionBadge(
                                    text = matchedLocalPlatform?.platform?.primaryEsdeFolder() ?: highlighted.fsSlug,
                                    color = InfinityColors.TextSecondary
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (!ra.isLoggedIn) {
            val raShape = RoundedCornerShape(18.dp)
            Surface(
                shape = raShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            InfinityColors.AuroraGold.copy(alpha = 0.82f),
                            InfinityColors.AuroraEmerald.copy(alpha = 0.58f)
                        )
                    )
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(raShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.GlassSurfaceTop,
                                InfinityColors.GlassSurfaceBottom
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    // Geometric circuit lines, hexagonal laurel crest & golden stardust backdrop
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.40f
                        val r = size.minDimension * 0.24f

                        // Soft golden radial aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    InfinityColors.AuroraGold.copy(alpha = 0.28f),
                                    InfinityColors.AuroraEmerald.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = r * 2.4f
                            ),
                            radius = r * 2.4f,
                            center = Offset(cx, cy)
                        )

                        // Horizontal circuit traces radiating left and right from the crest
                        val traceColor = InfinityColors.AuroraGold.copy(alpha = 0.24f)
                        drawLine(
                            color = traceColor,
                            start = Offset(cx - r * 2.6f, cy),
                            end = Offset(cx - r * 1.15f, cy),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        drawLine(
                            color = traceColor,
                            start = Offset(cx + r * 1.15f, cy),
                            end = Offset(cx + r * 2.6f, cy),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.55f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(cx - r * 2.6f, cy)
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.55f),
                            radius = 2.5.dp.toPx(),
                            center = Offset(cx + r * 2.6f, cy)
                        )

                        // Outer hexagonal crest
                        val hexPath = Path().apply {
                            for (i in 0 until 6) {
                                val angle = Math.toRadians((60.0 * i) - 90.0)
                                val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                                val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(
                            path = hexPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    InfinityColors.AuroraGold.copy(alpha = 0.85f),
                                    InfinityColors.AuroraEmerald.copy(alpha = 0.55f)
                                )
                            ),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = InfinityColors.AuroraGold.copy(alpha = 0.32f),
                            radius = r * 1.25f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = InfinityColors.AuroraGold,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "RetroAchievements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = InfinityColors.AuroraGold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Sign in on the top screen to track mastery, points, and unlock badges.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
            return
        }

        // Combined Profile & Stats Card
        val context = LocalContext.current
        val profile = ra.profile
        InfinityCard(
            accent = accent,
            secondaryAccent = InfinityColors.AuroraGold,
            isSelected = true,
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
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
                                .size(36.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.username ?: ra.username, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val rankText = profile?.rank?.let { "#$it" } ?: "Unranked"
                        Text("${profile?.totalPoints ?: 0} pts • ${profile?.totalTruePoints ?: 0} True • Rank $rankText", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanionStatCard(label = "Mastered", value = "${ra.masteredCount}", color = Color(0xFFFBBF24), modifier = Modifier.weight(1f))
                    CompanionStatCard(label = "Beaten", value = "${ra.beatenCount}", color = InfinityColors.Success, modifier = Modifier.weight(1f))
                    CompanionStatCard(label = "Planned", value = "${ra.activePlannedCount}", color = accent, modifier = Modifier.weight(1f))
                }
            }
        }

        val detail = ra.selectedGameDetail
        val highlightedGame = ra.completionGames.firstOrNull { it.gameId == uiState.coordinator.highlightedRaGameId }
            ?: ra.completionGames.firstOrNull()
        val highlightedAch = detail?.achievements?.firstOrNull { it.id == uiState.coordinator.selectedRaAchievementId }

        if (detail != null) {
            InfinityCard(
                accent = accent,
                secondaryAccent = InfinityColors.AuroraGold,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        val artUrl = detail.imageBoxArtUrl ?: detail.imageIconUrl
                        val detailArtReq = remember(artUrl) {
                            artworkImageRequest(context, artUrl, 144, 144)
                        }
                        if (detailArtReq != null) {
                            AsyncImage(
                                model = detailArtReq,
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(detail.consoleName, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                            Text(detail.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${detail.earnedCount}/${detail.numAchievements} Earned • ${detail.earnedPoints}/${detail.totalPoints} pts", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                        }
                    }

                    if (highlightedAch != null) {
                        InfinityCard(
                            accent = accent,
                            secondaryAccent = InfinityColors.AuroraGold,
                            isSelected = true,
                            cornerRadius = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                val highlightedBadgeReq = remember(highlightedAch.badgeUrl) {
                                    artworkImageRequest(context, highlightedAch.badgeUrl, 96, 96)
                                }
                                AsyncImage(
                                    model = highlightedBadgeReq,
                                    contentDescription = highlightedAch.title,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${highlightedAch.title} (${highlightedAch.points} pts)", style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(highlightedAch.description, style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    val badges = remember(detail.achievements) { detail.achievements.take(12).distinctBy { it.id } }
                    if (badges.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusProperties { canFocus = false }
                        ) {
                            items(badges, key = { it.id }, contentType = { "companion_badge" }) { ach ->
                                val badgeUrl = raBadgeUrl(ach.badgeName, ach.isEarned)
                                val badgeReq = remember(badgeUrl) {
                                    artworkImageRequest(context, badgeUrl, 96, 96)
                                }
                                AsyncImage(
                                    model = badgeReq,
                                    contentDescription = ach.title,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(InfinityColors.SurfaceElevated)
                                )
                            }
                        }
                    }
                }
            }
        } else if (highlightedGame != null) {
            InfinityCard(
                accent = accent,
                secondaryAccent = InfinityColors.AuroraGold,
                isSelected = true,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    val highlightedIconReq = remember(highlightedGame.imageIconUrl) {
                        artworkImageRequest(context, highlightedGame.imageIconUrl, 144, 144)
                    }
                    if (highlightedIconReq != null) {
                        AsyncImage(
                            model = highlightedIconReq,
                            contentDescription = highlightedGame.title,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(highlightedGame.consoleName, style = MaterialTheme.typography.labelSmall, color = accent)
                        Text(highlightedGame.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${highlightedGame.bestEarnedCount}/${highlightedGame.maxPossible} (${highlightedGame.completionPercentInt}%)", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary)
                        LinearProgressIndicator(progress = { highlightedGame.completionFraction }, modifier = Modifier.fillMaxWidth())
                    }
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
    val activeList = downloads.filter { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }
    val completedCount = downloads.count { it.statusEnum == DownloadStatus.COMPLETED }
    val totalSpeed = downloads
        .filter { it.statusEnum == DownloadStatus.DOWNLOADING }
        .sumOf { it.liveProgress?.bytesPerSecond ?: 0L }

    val selectedDownload = downloads.firstOrNull { it.entity.id == uiState.coordinator.selectedDownloadId }
        ?: activeList.firstOrNull()
        ?: downloads.firstOrNull()

    val romRootPath = uiState.settings.romRootPath
    val romRootTreeUri = uiState.settings.romRootTreeUri
    val storageVolumes by produceState<List<StorageVolumeInfo>>(
        initialValue = emptyList(),
        key1 = romRootPath,
        key2 = romRootTreeUri,
        key3 = completedCount
    ) {
        value = withContext(Dispatchers.IO) {
            readAllStorageVolumes(
                context = context,
                romRootPath = romRootPath,
                romRootTreeUri = romRootTreeUri
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(10.dp)
            .focusProperties { canFocus = false },
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            CompanionStatCard(
                label = "Active / Queue",
                value = "${activeList.size}",
                color = InfinityColors.AuroraGold,
                icon = Icons.Rounded.Downloading,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "Completed",
                value = "$completedCount",
                color = InfinityColors.AuroraEmerald,
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f)
            )
            CompanionStatCard(
                label = "Speed",
                value = if (totalSpeed > 0L) "${formatBytes(totalSpeed)}/s" else "Idle",
                color = InfinityColors.AuroraCyan,
                icon = Icons.Rounded.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        LiveDownloadSpeedGraphCard(
            samples = uiState.downloadSpeedHistory,
            currentBytesPerSec = totalSpeed,
            isActive = activeList.isNotEmpty() || totalSpeed > 0L,
            accent = accent,
            compact = true
        )

        MultiStorageVolumesCard(
            volumes = storageVolumes,
            accent = accent,
            compact = true
        )

        if (selectedDownload != null) {
            val e = selectedDownload.entity
            val coverReq = remember(e.coverUrl, uiState.rommState.authHeader) {
                rommImageRequest(context, e.coverUrl, uiState.rommState.authHeader, 128, 128)
            }
            InfinityCard(
                accent = accent,
                secondaryAccent = InfinityColors.AuroraLime,
                isSelected = true,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (coverReq != null) {
                            AsyncImage(model = coverReq, contentDescription = e.title, contentScale = ContentScale.Crop, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)))
                        } else {
                            Icon(Icons.Rounded.Downloading, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InfinityColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${e.platformName} • ${formatBytes(selectedDownload.effectiveDownloaded)} / ${formatBytes(selectedDownload.effectiveTotal)} • ${selectedDownload.statusEnum.name}", style = MaterialTheme.typography.labelSmall, color = InfinityColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (selectedDownload.statusEnum == DownloadStatus.DOWNLOADING || selectedDownload.statusEnum == DownloadStatus.QUEUED) {
                        LinearProgressIndicator(progress = { selectedDownload.fraction }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (scrape.isScraping) {
            InfinityCard(
                accent = accent,
                secondaryAccent = InfinityColors.AuroraLime,
                isSelected = true,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Scraping ${scrape.completed}/${scrape.total} • ${scrape.currentTitle.ifBlank { "Working..." }}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val frac = if (scrape.total > 0) (scrape.completed.toFloat() / scrape.total.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
