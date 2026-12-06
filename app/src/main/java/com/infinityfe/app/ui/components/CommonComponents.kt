package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import java.io.File
import java.util.Locale

fun artworkModel(pathOrUri: String?): Any? {
    if (pathOrUri.isNullOrBlank()) return null
    return if (pathOrUri.startsWith("/")) File(pathOrUri) else pathOrUri
}

fun formatPlaytime(seconds: Long): String {
    if (seconds <= 0L) return "Unplayed"
    val mins = seconds / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return when {
        hours > 0L -> "${hours}h ${remMins}m"
        mins > 0L -> "${mins}m"
        else -> "${seconds}s"
    }
}

fun formatDurationTimer(seconds: Long): String {
    val h = seconds / 3600L
    val m = (seconds % 3600L) / 60L
    val s = seconds % 60L
    return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

@Composable
fun StatusHudBar(
    activeSection: FrontendSection,
    onSelectSection: (FrontendSection) -> Unit,
    telemetry: DeviceTelemetry,
    isDualScreen: Boolean,
    isSplitPreview: Boolean,
    compact: Boolean = false,
    activeActivityCount: Int = 0,
    statusMessage: String? = null,
    onDismissStatus: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Infinity-FE",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        if (!compact) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "INFINITY",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrontendSection.entries.forEach { section ->
                        val selected = section == activeSection
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) accent else InfinityColors.SurfaceElevated,
                            animationSpec = tween(180),
                            label = "secBg"
                        )
                        val txtColor = if (selected) InfinityColors.OledBlack else InfinityColors.TextSecondary
                        val icon = when (section) {
                            FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
                            FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
                            FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
                            FrontendSection.DOWNLOADS -> Icons.Rounded.Downloading
                            FrontendSection.SETTINGS -> Icons.Rounded.Settings
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bgColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectSection(section) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(
                                    horizontal = if (compact) 8.dp else 10.dp,
                                    vertical = 5.dp
                                )
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = txtColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (compact) section.shortLabel else section.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = txtColor
                                )
                                if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) InfinityColors.OledBlack else accent
                                    ) {
                                        Text(
                                            text = "$activeActivityCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) accent else InfinityColors.OledBlack,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = InfinityColors.SurfaceElevated,
                    border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDualScreen || isSplitPreview) Icons.Rounded.Devices else Icons.Rounded.Smartphone,
                            contentDescription = null,
                            tint = if (isDualScreen) accent else InfinityColors.TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                isDualScreen -> "DUAL"
                                isSplitPreview -> "SPLIT"
                                else -> "SINGLE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                        contentDescription = "Battery",
                        tint = if (telemetry.batteryPercent <= 15) InfinityColors.Danger else InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.TextSecondary
                    )
                }

                if (telemetry.clockText.isNotBlank()) {
                    Text(
                        text = telemetry.clockText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onDismissStatus != null) {
                        IconButton(
                            onClick = onDismissStatus,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = InfinityColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlatformRail(
    platforms: List<PlatformWithCount>,
    selectedPlatformId: String?,
    onSelectPlatform: (String) -> Unit,
    showEmptyPlatforms: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visiblePlatforms = if (showEmptyPlatforms) {
        platforms
    } else {
        platforms.filter { it.gameCount > 0 }.ifEmpty { platforms.take(8) }
    }
    val listState = rememberLazyListState()
    val accent = LocalAccentColor.current

    LaunchedEffect(selectedPlatformId, visiblePlatforms.size) {
        val idx = visiblePlatforms.indexOfFirst { it.platform.id == selectedPlatformId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(visiblePlatforms, key = { it.platform.id }) { item ->
            val selected = item.platform.id == selectedPlatformId
            val platColor = DynamicPaletteExtractor.parseColorSafe(item.platform.accentHex, accent)
            val borderColor by animateColorAsState(
                targetValue = if (selected) platColor else InfinityColors.BorderSubtle,
                animationSpec = tween(180),
                label = "platBorder"
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) platColor.copy(alpha = 0.22f) else InfinityColors.SurfaceObsidian,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPlatform(item.platform.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(platColor)
                    )
                    Text(
                        text = item.platform.shortName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (item.gameCount > 0) {
                        Text(
                            text = "${item.gameCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) platColor else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCoverCard(
    game: GameEntity,
    platformShortName: String,
    platformAccentHex: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platAccent = DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 1.dp,
        animationSpec = tween(140),
        label = "cardBorderW"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else InfinityColors.BorderSubtle,
        animationSpec = tween(160),
        label = "cardBorderC"
    )

    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = artworkModel(artPath)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) InfinityColors.SurfaceCard else InfinityColors.SurfaceObsidian)
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(9.dp))
                .background(InfinityColors.SurfaceElevated)
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Styled fallback monogram cover using platform color
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    platAccent.copy(alpha = 0.28f),
                                    InfinityColors.SurfaceObsidian
                                )
                            )
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = platformShortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = platAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InfinityColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (game.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Favorite",
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (game.playtimeSeconds > 0L) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatPlaytime(game.playtimeSeconds),
                            fontSize = 9.sp,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(5.dp))
        Text(
            text = game.title,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ButtonPromptBar(
    glyphStyle: ButtonGlyphStyle,
    isDualScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val glyphs = buttonGlyphsFor(glyphStyle)
    val accent = LocalAccentColor.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(InfinityColors.SurfaceObsidian)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlyphHint(glyphs.confirm, "Play", accent)
        GlyphHint(glyphs.favorite, "Favorite", InfinityColors.TextSecondary)
        GlyphHint(glyphs.details, "Details", InfinityColors.TextSecondary)
        GlyphHint(glyphs.back, "Back", InfinityColors.TextSecondary)
        GlyphHint("L1/R1", "System", InfinityColors.TextMuted)
        GlyphHint("L2/R2", "Section", InfinityColors.TextMuted)
        GlyphHint("SEL", if (isDualScreen) "Swap" else "Layout", InfinityColors.TextMuted)
    }
}

@Composable
private fun GlyphHint(key: String, label: String, keyColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = InfinityColors.SurfaceCard,
            border = BorderStroke(1.dp, keyColor.copy(alpha = 0.55f))
        ) {
            Text(
                text = key,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = keyColor,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleCard(
    console: ConsoleTileInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDoubleClickOrOpen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = tween(150),
        label = "consoleBorderW"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) platColor else InfinityColors.BorderSubtle,
        animationSpec = tween(160),
        label = "consoleBorderC"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) InfinityColors.SurfaceCard else InfinityColors.SurfaceObsidian,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = onDoubleClickOrOpen
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            platColor.copy(alpha = if (isSelected) 0.22f else 0.12f),
                            InfinityColors.SurfaceObsidian
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = platColor.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, platColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (console.isAndroidApps) {
                                Icon(
                                    imageVector = Icons.Rounded.Android,
                                    contentDescription = null,
                                    tint = platColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = console.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = platColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = InfinityColors.SurfaceElevated,
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
                    ) {
                        Text(
                            text = if (console.isAndroidApps) "${console.gameCount} apps" else "${console.gameCount} games",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (console.gameCount > 0) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = console.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = if (console.isAndroidApps) {
                        "Native Apps & Android Games"
                    } else {
                        "${console.manufacturer} • ${console.releaseYear}" +
                            if (console.usesDualScreen) " • Dual-Screen" else ""
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (console.previewCovers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        console.previewCovers.take(3).forEach { artPath ->
                            val model = artworkModel(artPath)
                            if (model != null) {
                                AsyncImage(
                                    model = model,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.75f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(InfinityColors.SurfaceElevated)
                                )
                            }
                        }
                        repeat((3 - console.previewCovers.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
