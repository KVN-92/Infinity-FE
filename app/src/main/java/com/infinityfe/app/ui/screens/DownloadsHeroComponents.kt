package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import com.infinityfe.app.ui.components.FramelessHairlineDivider
import com.infinityfe.app.ui.components.FramelessHairlineStatStrip
import com.infinityfe.app.ui.components.FramelessVerticalHairline
import com.infinityfe.app.ui.components.formatBytes
import com.infinityfe.app.ui.components.formatDurationTimer
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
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
 * Pure deterministic ordering shared between the Quick Action Bar UI
 * and controller D-pad navigation in [com.infinityfe.app.ui.viewmodel.InfinityViewModel].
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("downloads_quick_action_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    FramelessQuickActionItem(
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = destinationLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FramelessHairlineDivider(alpha = 0.08f)
    }
}

@Composable
private fun FramelessQuickActionItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    isPrimary: Boolean,
    isFocused: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.20f).copy(alpha = 0.78f)
            isPrimary && enabled -> accent.copy(alpha = 0.09f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "dlQuickActionBg"
    )
    val barProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "dlQuickActionBar"
    )
    val contentAlpha = if (enabled) 1f else 0.40f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 12.5.sp
                ),
                fontWeight = if (isFocused || isPrimary) FontWeight.Bold else FontWeight.Medium,
                color = (if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary).copy(alpha = contentAlpha),
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .drawBehind {
                    val p = barProgress.coerceIn(0f, 1f)
                    if (p > 0.01f) {
                        val w = size.width * p
                        val startX = (size.width - w) * 0.5f
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(startX, 0f),
                            size = Size(w, size.height),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
        )
    }
}

/**
 * Slim frameless hairline active-transfer summary pinned above the queue when a ROM download
 * or batch artwork scrape is actively running (live speed waveform stays exclusively on Display 1 Companion).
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("downloads_active_hero_section")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeDownload != null) {
                ActiveRomTransferHairlineZone(
                    entry = activeDownload,
                    queuedCount = queuedCount,
                    authHeader = authHeader,
                    accent = accent,
                    secondary = secondary,
                    compact = hasActiveScrape,
                    modifier = Modifier.weight(if (hasActiveScrape) 1.25f else 1f)
                )
            }
            if (hasActiveDl && hasActiveScrape) {
                FramelessVerticalHairline(alpha = 0.10f)
            }
            if (hasActiveScrape) {
                ActiveArtworkScrapeHairlineZone(
                    scrape = scrape,
                    accent = accent,
                    secondary = secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        FramelessHairlineDivider(accent = accent, alpha = 0.09f)
    }
}

@Composable
private fun ActiveRomTransferHairlineZone(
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
        rommImageRequest(context, e.coverUrl, authHeader, 160, 200)
    }

    val speedText = when {
        speedBps > 0L -> "${formatBytes(speedBps)}/s"
        isDownloading -> "Starting…"
        else -> "Queued"
    }
    val etaText = if (etaSec != null && etaSec > 0L) formatDurationTimer(etaSec) else "--:--"

    Row(
        modifier = modifier.testTag("downloads_active_rom_hero"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(if (compact) 42.dp else 48.dp)
                .height(if (compact) 54.dp else 62.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(InfinityColors.ObsidianElevated),
            contentAlignment = Alignment.Center
        ) {
            if (coverReq != null) {
                AsyncImage(
                    model = coverReq,
                    contentDescription = e.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isDownloading) "ACTIVE TRANSFER" else "QUEUED NEXT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = e.platformName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = InfinityMonoFont,
                        fontSize = 9.5.sp
                    ),
                    color = secondary
                )
                if (queuedCount > 1) {
                    Text(
                        text = "+${queuedCount - 1} QUEUED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = InfinityMonoFont,
                            fontSize = 9.5.sp
                        ),
                        color = InfinityColors.TextMuted
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "$pctInt%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = InfinityMonoFont,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Text(
                text = e.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = InfinityDisplayFont,
                    fontSize = 15.sp
                ),
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            ThinGlowingProgressBar(
                fraction = entry.fraction.coerceIn(0.02f, 1f),
                startColor = InfinityColors.DownloadsPrimary,
                endColor = InfinityColors.DownloadsSecondary,
                modifier = Modifier.fillMaxWidth()
            )

            FramelessHairlineStatStrip(
                compact = true,
                stats = listOf(
                    Triple("SPEED", speedText, accent),
                    Triple("ETA", etaText, secondary),
                    Triple(
                        "SIZE",
                        "${formatBytes(entry.effectiveDownloaded)} / ${formatBytes(entry.effectiveTotal)}",
                        null
                    )
                )
            )
        }
    }
}

@Composable
private fun ActiveArtworkScrapeHairlineZone(
    scrape: ScrapeProgress,
    accent: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    val total = scrape.total.coerceAtLeast(1)
    val fraction = (scrape.completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val pctInt = (fraction * 100f).toInt().coerceIn(0, 100)

    Column(
        modifier = modifier.testTag("downloads_active_scrape_hero"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "BOX ART SCRAPER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = InfinityMonoFont,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.7.sp
                ),
                fontWeight = FontWeight.Bold,
                color = secondary
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "$pctInt%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = InfinityMonoFont,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = secondary
            )
        }

        Text(
            text = scrape.currentTitle.ifBlank { "Scanning library artwork…" },
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = 14.5.sp
            ),
            fontWeight = FontWeight.Bold,
            color = InfinityColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        ThinGlowingProgressBar(
            fraction = fraction.coerceIn(0.02f, 1f),
            startColor = InfinityColors.DownloadsPrimary,
            endColor = InfinityColors.DownloadsSecondary,
            modifier = Modifier.fillMaxWidth()
        )

        FramelessHairlineStatStrip(
            compact = true,
            stats = listOf(
                Triple("CHECKED", "${scrape.completed} / ${scrape.total}", null),
                Triple("MATCHED", "${scrape.succeeded} covers", accent)
            )
        )
    }
}

/**
 * Dual-tone cyan-to-mint glowing progress bar with a luminous leading tip, used across
 * active ROM transfers, artwork scraping, Game Detail mastery, and RetroAchievements meters.
 */
@Composable
fun ThinGlowingProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    startColor: Color = InfinityColors.DownloadsPrimary,
    endColor: Color = InfinityColors.DownloadsSecondary
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier.height(11.dp),
        contentAlignment = Alignment.CenterStart
    ) {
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
