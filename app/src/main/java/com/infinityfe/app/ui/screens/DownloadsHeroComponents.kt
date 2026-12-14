package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.scraper.ScrapeProgress
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityIconBadge
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor

enum class DownloadsQuickAction(
    val label: String,
    val testTag: String
) {
    FIND_MISSING_ART("Find Missing Art", "downloads_action_find_missing_art"),
    REFRESH_ALL_ART("Refresh All Art", "downloads_action_refresh_all_art"),
    STOP_ART_SEARCH("Stop Art Search", "downloads_action_stop_art_search"),
    CLEAR_FINISHED("Clear Finished", "downloads_action_clear_finished")
}

/**
 * Pure deterministic ordering shared between the Always-Visible Quick Action Bar UI
 * and controller D-pad navigation in [InfinityViewModelGamepad].
 */
fun visibleDownloadsQuickActions(
    isScraping: Boolean,
    hasFinished: Boolean
): List<DownloadsQuickAction> = buildList {
    add(DownloadsQuickAction.FIND_MISSING_ART)
    add(DownloadsQuickAction.REFRESH_ALL_ART)
    if (isScraping) {
        add(DownloadsQuickAction.STOP_ART_SEARCH)
    } else if (hasFinished) {
        add(DownloadsQuickAction.CLEAR_FINISHED)
    }
}

@Composable
internal fun DownloadsQuickActionBar(
    actions: List<DownloadsQuickAction>,
    focusedActionIndex: Int?,
    isScraping: Boolean,
    canScrape: Boolean,
    destinationLabel: String,
    accent: Color,
    onInvokeAction: (DownloadsQuickAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("downloads_quick_action_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEachIndexed { idx, action ->
                val isFocused = focusedActionIndex == idx
                val isEnabled = when (action) {
                    DownloadsQuickAction.FIND_MISSING_ART,
                    DownloadsQuickAction.REFRESH_ALL_ART -> !isScraping && canScrape
                    DownloadsQuickAction.STOP_ART_SEARCH,
                    DownloadsQuickAction.CLEAR_FINISHED -> true
                }
                val actionAccent = when (action) {
                    DownloadsQuickAction.STOP_ART_SEARCH -> InfinityColors.Danger
                    DownloadsQuickAction.CLEAR_FINISHED -> InfinityColors.DownloadsSecondary
                    else -> accent
                }
                val icon: ImageVector = when (action) {
                    DownloadsQuickAction.FIND_MISSING_ART -> Icons.Rounded.AutoAwesome
                    DownloadsQuickAction.REFRESH_ALL_ART -> Icons.Rounded.Refresh
                    DownloadsQuickAction.STOP_ART_SEARCH -> Icons.Rounded.StopCircle
                    DownloadsQuickAction.CLEAR_FINISHED -> Icons.Rounded.ClearAll
                }
                DownloadsQuickActionChip(
                    label = action.label,
                    icon = icon,
                    accent = actionAccent,
                    isPrimary = action == DownloadsQuickAction.FIND_MISSING_ART,
                    isFocused = isFocused,
                    enabled = isEnabled,
                    testTag = action.testTag,
                    onClick = { if (isEnabled) onInvokeAction(action) }
                )
            }
        }

        // Compact save-folder indicator pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = InfinityColors.ObsidianBase.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = destinationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DownloadsQuickActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    isPrimary: Boolean,
    isFocused: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "dlActionScale"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> accent
            isPrimary && enabled -> accent.copy(alpha = 0.65f)
            enabled -> accent.copy(alpha = 0.35f)
            else -> InfinityColors.HairlineBorder
        },
        label = "dlActionBorder"
    )
    val fillBrush = when {
        isFocused -> Brush.horizontalGradient(
            listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.16f))
        )
        isPrimary && enabled -> Brush.horizontalGradient(
            listOf(accent.copy(alpha = 0.22f), InfinityColors.ObsidianElevated.copy(alpha = 0.90f))
        )
        else -> Brush.horizontalGradient(
            listOf(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceBottom)
        )
    }
    val contentAlpha = if (enabled) 1f else 0.42f

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(fillBrush)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = (if (isFocused || isPrimary) accent else InfinityColors.TextSecondary).copy(alpha = contentAlpha),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isFocused || isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                color = (if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextPrimary.copy(alpha = 0.92f))
                    .copy(alpha = contentAlpha),
                maxLines = 1
            )
        }
    }
}

/**
 * Split Active Transfer Hero card pinned to the top of the Downloads hub.
 * Displays side-by-side ROM Transfer + Artwork Scrape cards when both are active,
 * or a commanding full-width hero card when only one is active.
 */
@Composable
internal fun DownloadsActiveHeroSection(
    activeDownload: DownloadUiEntry?,
    queuedCount: Int,
    scrape: ScrapeProgress,
    authHeader: String?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val secondary = LocalSecondaryAccentColor.current
    val hasActiveDl = activeDownload != null
    val hasActiveScrape = scrape.isScraping
    if (!hasActiveDl && !hasActiveScrape) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("downloads_active_hero_section"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (activeDownload != null) {
            ActiveRomTransferHeroCard(
                entry = activeDownload,
                queuedCount = queuedCount,
                authHeader = authHeader,
                accent = accent,
                secondary = secondary,
                compact = hasActiveScrape,
                modifier = Modifier.weight(if (hasActiveScrape) 1.35f else 1f)
            )
        }
        if (hasActiveScrape) {
            ActiveArtworkScrapeHeroCard(
                scrape = scrape,
                accent = accent,
                secondary = secondary,
                compact = hasActiveDl,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActiveRomTransferHeroCard(
    entry: DownloadUiEntry,
    queuedCount: Int,
    authHeader: String?,
    accent: Color,
    secondary: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val e = entry.entity
    val isDownloading = entry.statusEnum == DownloadStatus.DOWNLOADING
    val speedBps = entry.liveProgress?.bytesPerSecond ?: 0L
    val etaSec = entry.liveProgress?.etaSeconds
    val pctInt = (entry.fraction * 100f).toInt().coerceIn(0, 100)
    val coverReq = remember(e.coverUrl, authHeader) {
        rommImageRequest(context, e.coverUrl, authHeader, 220, 280)
    }

    InfinityCard(
        isHighlighted = true,
        isSelected = true,
        accent = accent,
        cornerRadius = 16.dp,
        modifier = modifier.testTag("downloads_active_rom_hero")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 11.dp else 13.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Console cover art box
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = InfinityColors.ObsidianBase,
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .width(if (compact) 58.dp else 68.dp)
                    .height(if (compact) 76.dp else 88.dp)
            ) {
                if (coverReq != null) {
                    AsyncImage(
                        model = coverReq,
                        contentDescription = e.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(accent.copy(alpha = 0.24f), InfinityColors.ObsidianBase)
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfinityPillBadge(
                        text = if (isDownloading) "ACTIVE TRANSFER" else "QUEUED NEXT",
                        accent = accent,
                        filled = isDownloading
                    )
                    InfinityPillBadge(
                        text = e.platformName,
                        accent = secondary,
                        filled = false
                    )
                    if (queuedCount > 1) {
                        InfinityPillBadge(
                            text = "+${queuedCount - 1} in queue",
                            accent = InfinityColors.TextSecondary,
                            filled = false
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "$pctInt%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }

                Text(
                    text = e.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (compact) 15.sp else 17.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Dual-tone cyan-to-mint gradient progress bar with glowing tip
                ThinGlowingProgressBar(
                    fraction = entry.fraction.coerceIn(0.02f, 1f),
                    startColor = InfinityColors.DownloadsPrimary,
                    endColor = InfinityColors.DownloadsSecondary,
                    modifier = Modifier.fillMaxWidth()
                )

                // Live telemetry strip: Speed • ETA • File size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val speedText = if (speedBps > 0L) "${formatBytes(speedBps)}/s" else if (isDownloading) "Starting…" else "Waiting"
                    HeroTelemetryChip(
                        label = "SPEED",
                        value = speedText,
                        color = accent
                    )
                    HeroTelemetryChip(
                        label = "ETA",
                        value = if (etaSec != null && etaSec > 0L) formatDurationTimer(etaSec) else "--:--",
                        color = secondary
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveArtworkScrapeHeroCard(
    scrape: ScrapeProgress,
    accent: Color,
    secondary: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val total = scrape.total.coerceAtLeast(1)
    val fraction = (scrape.completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val pctInt = (fraction * 100f).toInt().coerceIn(0, 100)

    InfinityCard(
        isHighlighted = true,
        isSelected = true,
        accent = secondary,
        cornerRadius = 16.dp,
        modifier = modifier.testTag("downloads_active_scrape_hero")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 11.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfinityIconBadge(
                    icon = Icons.Rounded.AutoAwesome,
                    accent = secondary,
                    size = 30.dp,
                    iconSize = 16.dp,
                    shape = RoundedCornerShape(9.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BOX ART SCRAPER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        color = secondary
                    )
                    Text(
                        text = scrape.currentTitle.ifBlank { "Scanning library artwork…" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$pctInt%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = secondary
                )
            }

            ThinGlowingProgressBar(
                fraction = fraction.coerceIn(0.02f, 1f),
                startColor = InfinityColors.DownloadsPrimary,
                endColor = InfinityColors.DownloadsSecondary,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${scrape.completed} / ${scrape.total} games checked",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    color = InfinityColors.TextSecondary
                )
                InfinityPillBadge(
                    text = "${scrape.succeeded} covers found",
                    accent = accent,
                    filled = false
                )
            }
        }
    }
}

@Composable
private fun HeroTelemetryChip(
    label: String,
    value: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = InfinityMonoFont,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1
        )
    }
}

/**
 * Dual-tone cyan-to-mint glowing progress bar with a luminous leading tip, used across
 * active ROM transfers, artwork scraping, and RetroAchievements mastery meters.
 */
@Composable
internal fun ThinGlowingProgressBar(
    fraction: Float,
    startColor: Color = InfinityColors.DownloadsPrimary,
    endColor: Color = InfinityColors.DownloadsSecondary,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier.height(11.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Subtle outer glow bloom beneath the active progress bar
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                startColor.copy(alpha = 0.22f),
                                endColor.copy(alpha = 0.38f)
                            )
                        )
                    )
            )
        }
        // Thin smoked-glass track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.11f))
        ) {
            if (clamped > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(startColor, endColor)))
                )
            }
        }
        // Luminous glowing leading tip positioned at the active fill edge
        if (clamped > 0.015f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(11.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(endColor.copy(alpha = 0.46f))
                    )
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.96f))
                    )
                }
            }
        }
    }
}
