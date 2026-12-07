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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import com.infinityfe.app.ui.viewmodel.InfinityUiState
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
    inputMode: InputMode = InputMode.TOUCH,
    onOpenAppDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val isCompactBar = compact || metrics.compactHud
    val isNarrowBottom = metrics.widthDp < 480
    val sectionListState = rememberLazyListState()

    LaunchedEffect(activeSection) {
        val idx = FrontendSection.entries.indexOf(activeSection)
        if (idx >= 0) {
            sectionListState.animateScrollToItem(idx)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompactBar) 8.dp else 12.dp,
                    vertical = if (isCompactBar) 4.dp else 5.dp
                ),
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
                        if (!isCompactBar) {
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

                Spacer(Modifier.width(if (isNarrowBottom) 6.dp else 8.dp))

                if (inputMode == InputMode.CONTROLLER) {
                    HudTriggerBadge(label = "LT", accent = accent)
                    Spacer(Modifier.width(4.dp))
                }

                LazyRow(
                    state = sectionListState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .focusProperties { canFocus = false },
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrowBottom) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(FrontendSection.entries, key = { it.name }) { section ->
                        val isTabSelected = section == activeSection
                        val bgColor by animateColorAsState(
                            targetValue = if (isTabSelected) accent else InfinityColors.SurfaceElevated,
                            animationSpec = tween(180),
                            label = "secBg"
                        )
                        val txtColor = if (isTabSelected) InfinityColors.OledBlack else InfinityColors.TextSecondary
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
                                .testTag("hud_section_${section.name.lowercase()}")
                                .clip(RoundedCornerShape(8.dp))
                                .semantics {
                                    role = Role.Tab
                                    selected = isTabSelected
                                    contentDescription = section.label
                                }
                                .focusProperties { canFocus = false }
                                .clickable { onSelectSection(section) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(
                                    horizontal = if (isCompactBar) 7.dp else 10.dp,
                                    vertical = if (isCompactBar) 4.dp else 5.dp
                                )
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = txtColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isCompactBar) section.shortLabel else section.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = txtColor
                                )
                                if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isTabSelected) InfinityColors.OledBlack else accent
                                    ) {
                                        Text(
                                            text = "$activeActivityCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isTabSelected) accent else InfinityColors.OledBlack,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (inputMode == InputMode.CONTROLLER) {
                    Spacer(Modifier.width(4.dp))
                    HudTriggerBadge(label = "RT", accent = accent)
                }
            }

            Spacer(Modifier.width(if (isNarrowBottom) 6.dp else 8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isNarrowBottom) 5.dp else 8.dp)
            ) {
                if (onOpenAppDrawer != null && inputMode == InputMode.TOUCH) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .focusProperties { canFocus = false }
                            .clickable { onOpenAppDrawer() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Open App Drawer",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            if (!isNarrowBottom) {
                                Text(
                                    text = "Apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                        }
                    }
                }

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
                        if (!isNarrowBottom) {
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
                            modifier = Modifier
                                .size(20.dp)
                                .focusProperties { canFocus = false }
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
private fun HudTriggerBadge(
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = InfinityColors.SurfaceCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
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

data class ButtonPrompt(
    val key: String,
    val label: String,
    val highlighted: Boolean = false
)

fun contextButtonPromptsFor(
    uiState: InfinityUiState,
    inDetailModal: Boolean = false
): List<ButtonPrompt> {
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val coord = uiState.coordinator

    if (coord.activeTextEditId != null) {
        return listOf(
            ButtonPrompt("Enter", "Done", highlighted = true),
            ButtonPrompt(glyphs.back, "Close Keyboard")
        )
    }

    if (coord.launchFallback != null) {
        return listOf(
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Dismiss")
        )
    }

    if (coord.activePageOptionsMenu != null) {
        return listOf(
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true),
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Close")
        )
    }

    if (inDetailModal) {
        val compatCount = uiState.detailGame?.let { game ->
            com.infinityfe.app.emulator.EmulatorCatalog
                .profilesForPlatform(game.platformId, uiState.customEmulators)
                .size
        } ?: 0
        val verifySlotIndex = 2 + compatCount
        val notesSlotIndex = verifySlotIndex + 1
        val scrapeSlotIndex = verifySlotIndex + 2
        val confirmLabel = when (coord.detailModalFocusIndex) {
            0 -> "Launch"
            verifySlotIndex -> "Verify ROM"
            notesSlotIndex, scrapeSlotIndex -> "Keyboard"
            else -> "Set Emu"
        }
        return listOf(
            ButtonPrompt(glyphs.confirm, confirmLabel, highlighted = true),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.details, "Scrape"),
            ButtonPrompt("L1", "Hide"),
            ButtonPrompt(glyphs.back, "Close")
        )
    }

    if (coord.isAppDrawerOpen && coord.appDrawerControllerFocused) {
        if (coord.appDrawerActionMenuPackage != null) {
            return listOf(
                ButtonPrompt(glyphs.confirm, "Apply", highlighted = true),
                ButtonPrompt("D-Pad", "Choose"),
                ButtonPrompt(glyphs.back, "Back"),
                ButtonPrompt("SEL", "Close Drawer")
            )
        }
        if (coord.pageSearchBarFocused) {
            return listOf(
                ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true),
                ButtonPrompt("D-Pad ↓", "Apps"),
                ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
                ButtonPrompt("SEL", "Close")
            )
        }
        return listOf(
            ButtonPrompt(
                glyphs.confirm,
                if (coord.appDrawerAssigningDockSlot != null) "Assign Slot" else "Launch",
                highlighted = true
            ),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.details, "Options"),
            ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
            ButtonPrompt("SEL", "Close")
        )
    }

    return when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                parseCustomFolderId(coord.openedConsoleId) != null
            when {
                isAndroidOrCustomFolderOpen -> if (coord.pageSearchBarFocused) {
                    listOf(
                        ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true),
                        ButtonPrompt("D-Pad ↓", "Back to Apps"),
                        ButtonPrompt(glyphs.details, "Options"),
                        ButtonPrompt(glyphs.back, if (coord.androidAppSearchQuery.isNotBlank()) "Clear" else "Back"),
                        ButtonPrompt("LT/RT", "Pages"),
                        ButtonPrompt("SEL", "Apps")
                    )
                } else {
                    listOf(
                        ButtonPrompt(glyphs.confirm, "Open", highlighted = true),
                        ButtonPrompt(glyphs.favorite, "Favorite"),
                        ButtonPrompt(glyphs.details, "Options"),
                        ButtonPrompt(glyphs.back, "Back"),
                        ButtonPrompt("L1/R1", "Tab"),
                        ButtonPrompt("LT/RT", "Pages"),
                        ButtonPrompt("SEL", "Apps")
                    )
                }
                coord.localLibraryViewMode == LocalLibraryViewMode.CONSOLES && coord.openedConsoleId == null -> buildList {
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                    add(ButtonPrompt(glyphs.details, "Options"))
                    when {
                        coord.openedConsoleCategory != null -> add(ButtonPrompt(glyphs.back, "Consoles"))
                        coord.inConsolesFolder -> add(ButtonPrompt(glyphs.back, "Library"))
                    }
                    add(ButtonPrompt("L1/R1", "View Mode"))
                    add(ButtonPrompt("LT/RT", "Pages"))
                    add(ButtonPrompt("SEL", "Apps"))
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true),
                    ButtonPrompt("D-Pad ↓", "Games"),
                    ButtonPrompt(glyphs.details, "Options"),
                    ButtonPrompt(glyphs.back, if (coord.searchQuery.isNotBlank()) "Clear" else "Back"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                else -> listOf(
                    ButtonPrompt(glyphs.confirm, "Play", highlighted = true),
                    ButtonPrompt(glyphs.favorite, "Favorite"),
                    ButtonPrompt(glyphs.details, "Details"),
                    ButtonPrompt(glyphs.back, "Back"),
                    ButtonPrompt("L1/R1", if (coord.openedConsoleId != null) "System" else "Mode"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
            }
        }

        FrontendSection.ROMM_SERVER -> {
            val romm = uiState.rommState
            when {
                !romm.isConnected -> {
                    val focusedLogin = coord.rommLoginFocusIndex
                    val lastLoginIndex = (coord.rommLoginItemCount - 1).coerceAtLeast(0)
                    val isSignInRow = focusedLogin >= lastLoginIndex && coord.rommLoginItemCount > 0
                    val isAuthStepper = focusedLogin == 1
                    listOf(
                        ButtonPrompt(
                            glyphs.confirm,
                            when {
                                isSignInRow -> "Connect"
                                isAuthStepper -> "Auth Mode"
                                else -> "Keyboard"
                            },
                            highlighted = true
                        ),
                        ButtonPrompt("D-Pad", if (isAuthStepper) "Step / Move" else "Navigate"),
                        ButtonPrompt("LT/RT", "Pages"),
                        ButtonPrompt("SEL", "Apps")
                    )
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true),
                    ButtonPrompt("D-Pad ↓", "Browse"),
                    ButtonPrompt(glyphs.details, "Options"),
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear" else "Consoles"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                romm.openedPlatformId == null && romm.searchQuery.isBlank() -> listOf(
                    ButtonPrompt(glyphs.confirm, "Browse", highlighted = true),
                    ButtonPrompt(glyphs.details, "Options"),
                    ButtonPrompt("L1/R1", "Console"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                else -> listOf(
                    ButtonPrompt(glyphs.confirm, "Play / Get", highlighted = true),
                    ButtonPrompt(glyphs.favorite, "Download"),
                    ButtonPrompt(glyphs.details, "Options"),
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear Search" else "Consoles"),
                    ButtonPrompt("L1/R1", "Console"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
            }
        }

        FrontendSection.RETRO_ACHIEVEMENTS -> {
            val ra = uiState.raState
            when {
                !ra.isLoggedIn -> listOf(
                    ButtonPrompt(
                        glyphs.confirm,
                        if (coord.raLoginFocusIndex >= 2) "Sign In" else "Keyboard",
                        highlighted = true
                    ),
                    ButtonPrompt("D-Pad", "Navigate"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                ra.selectedGameId != null -> listOf(
                    ButtonPrompt(glyphs.confirm, "Plan Next", highlighted = true),
                    ButtonPrompt(glyphs.details, "Sort"),
                    ButtonPrompt(glyphs.back, "Games"),
                    ButtonPrompt("L1/R1", "Filter"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true),
                    ButtonPrompt("D-Pad ↓", "Games"),
                    ButtonPrompt(glyphs.details, "Options"),
                    ButtonPrompt(glyphs.back, "Clear"),
                    ButtonPrompt("LT/RT", "Pages"),
                    ButtonPrompt("SEL", "Apps")
                )
                else -> buildList {
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                    if (ra.activeSubTab == RaSubTab.PLANNER) {
                        add(ButtonPrompt(glyphs.favorite, "Remove"))
                    } else if (ra.activeSubTab == RaSubTab.MY_GAMES) {
                        add(ButtonPrompt(glyphs.favorite, "Filter"))
                    }
                    add(ButtonPrompt(glyphs.details, "Options"))
                    if (ra.searchQuery.isNotBlank()) {
                        add(ButtonPrompt(glyphs.back, "Clear Search"))
                    }
                    add(ButtonPrompt("L1/R1", "Subtab"))
                    add(ButtonPrompt("LT/RT", "Pages"))
                    add(ButtonPrompt("SEL", "Apps"))
                }
            }
        }

        FrontendSection.DOWNLOADS -> listOf(
            ButtonPrompt(glyphs.confirm, "Launch / Retry", highlighted = true),
            ButtonPrompt(glyphs.favorite, "Cancel / Clear"),
            ButtonPrompt(glyphs.details, "Options"),
            ButtonPrompt("L1/R1", "Tab"),
            ButtonPrompt("LT/RT", "Pages"),
            ButtonPrompt("SEL", "Apps")
        )

        FrontendSection.SETTINGS -> buildList {
            val meta = coord.focusedSettingsItemMeta
            val confirmText = when {
                coord.selectedSettingsCategory == null -> "Open Category"
                !coord.settingsDetailFocused -> "Open Menu"
                meta == null -> "Select"
                meta.kind == SettingsControlKind.TEXT_FIELD -> "Keyboard"
                meta.kind == SettingsControlKind.TOGGLE -> meta.confirmLabel ?: "Toggle"
                meta.kind == SettingsControlKind.STEPPER -> meta.confirmLabel ?: "Step"
                else -> meta.confirmLabel ?: "Select"
            }
            add(ButtonPrompt(glyphs.confirm, confirmText, highlighted = true))
            if (coord.settingsDetailFocused && meta != null) {
                if (meta.kind == SettingsControlKind.STEPPER) {
                    add(ButtonPrompt("◀/▶", "Adjust"))
                }
                meta.secondaryLabel?.let { add(ButtonPrompt(glyphs.favorite, it)) }
                meta.optionsLabel?.let { add(ButtonPrompt(glyphs.details, it)) }
            }
            if (coord.selectedSettingsCategory != null && !coord.settingsDetailFocused) {
                add(ButtonPrompt("◀", "Categories"))
            }
            if (coord.settingsDetailFocused || coord.selectedSettingsCategory != null) {
                add(
                    ButtonPrompt(
                        glyphs.back,
                        if (coord.settingsDetailFocused || coord.selectedSettingsSubcategory != null) "Subcategories" else "Categories"
                    )
                )
            }
            add(ButtonPrompt("LT/RT", "Pages"))
            add(ButtonPrompt("SEL", "Apps"))
        }
    }
}

@Composable
fun ButtonPromptBar(
    prompts: List<ButtonPrompt>,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current

    Row(
        modifier = modifier
            .testTag("button_prompt_bar")
            .clearAndSetSemantics {
                contentDescription = prompts.joinToString(", ") { "${it.key}: ${it.label}" }
            }
            .fillMaxWidth()
            .background(InfinityColors.SurfaceObsidian)
            .padding(horizontal = 12.dp, vertical = if (metrics.isCompactHeight) 4.dp else 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        prompts.forEach { prompt ->
            GlyphHint(
                key = prompt.key,
                label = prompt.label,
                keyColor = if (prompt.highlighted) accent else InfinityColors.TextSecondary
            )
        }
    }
}

@Composable
fun ButtonPromptBar(
    glyphStyle: ButtonGlyphStyle,
    isDualScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val glyphs = buttonGlyphsFor(glyphStyle)
    ButtonPromptBar(
        prompts = listOf(
            ButtonPrompt(glyphs.confirm, "Play", highlighted = true),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.details, "Details"),
            ButtonPrompt(glyphs.back, "Back"),
            ButtonPrompt("L1/R1", "System"),
            ButtonPrompt("LT/RT", "Pages"),
            ButtonPrompt("SEL", if (isDualScreen) "Swap" else "Layout")
        ),
        modifier = modifier
    )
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
    compact: Boolean = false,
    maxPreviewCoverHeight: Dp = 96.dp,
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
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) InfinityColors.SurfaceCard else InfinityColors.SurfaceObsidian,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isSelected) 12.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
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
                            platColor.copy(alpha = if (isSelected) 0.28f else 0.12f),
                            InfinityColors.SurfaceObsidian
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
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
                            val badgeIcon = when (console.kind) {
                                ConsoleTileKind.ANDROID_GAMES -> Icons.Rounded.Android
                                ConsoleTileKind.CONSOLES_FOLDER -> Icons.Rounded.SportsEsports
                                ConsoleTileKind.CONSOLE_CATEGORY -> Icons.Rounded.Folder
                                ConsoleTileKind.CUSTOM_FOLDER -> Icons.Rounded.FolderSpecial
                                ConsoleTileKind.ROM_PLATFORM -> null
                            }
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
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
                        val countLabel = when (console.kind) {
                            ConsoleTileKind.CONSOLES_FOLDER,
                            ConsoleTileKind.CONSOLE_CATEGORY,
                            ConsoleTileKind.CUSTOM_FOLDER -> console.subtitle ?: "${console.gameCount}"
                            ConsoleTileKind.ANDROID_GAMES,
                            ConsoleTileKind.ROM_PLATFORM -> "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
                        }
                        Text(
                            text = countLabel,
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
                    val meta = when (console.kind) {
                        ConsoleTileKind.CONSOLES_FOLDER -> "${console.gameCount} games • ${console.manufacturer}"
                        ConsoleTileKind.CONSOLE_CATEGORY -> "${console.gameCount} games • ${console.manufacturer}"
                        ConsoleTileKind.ANDROID_GAMES -> "Detected Android Games & Selected Apps"
                        ConsoleTileKind.CUSTOM_FOLDER -> "Custom App Folder"
                        ConsoleTileKind.ROM_PLATFORM -> "${console.manufacturer} • ${console.releaseYear}" +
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxPreviewCoverHeight),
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
                                        .heightIn(max = maxPreviewCoverHeight)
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

@Composable
fun CompactLandscapeSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(
            width = 1.dp,
            color = if (query.isNotEmpty()) accent.copy(alpha = 0.6f) else InfinityColors.BorderSubtle
        ),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (query.isNotEmpty()) accent else InfinityColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = InfinityColors.TextPrimary),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
