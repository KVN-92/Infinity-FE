package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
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
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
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

/**
 * Unified single-row Console OS top bar combining:
 * - Left: Compact Infinity emblem (+ inline Hold Y swap progress when held)
 * - Center: LT + 5-page tabs (icon-only inactive, spring-expanding icon+title active) + RT
 * - Right: Live Wi-Fi, battery %, and JetBrains Mono clock (+ touch Apps button)
 */
@Composable
fun ConsoleCornerHud(
    activeSection: FrontendSection,
    onSelectSection: (FrontendSection) -> Unit,
    telemetry: DeviceTelemetry,
    activeActivityCount: Int = 0,
    yHoldProgress: Float = 0f,
    statusMessage: String? = null,
    onDismissStatus: (() -> Unit)? = null,
    inputMode: InputMode = InputMode.TOUCH,
    onOpenAppDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.widthDp < 460
    val sectionListState = rememberLazyListState()

    LaunchedEffect(activeSection) {
        val idx = FrontendSection.entries.indexOf(activeSection)
        if (idx >= 0) {
            sectionListState.smartCenterScrollToItem(idx)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.88f))
            .testTag("console_corner_hud")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (ultraCompact) 6.dp else if (compact) 10.dp else 14.dp,
                    vertical = if (compact) 5.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 5.dp else 8.dp)
        ) {
            // Left: Compact Infinity emblem (+ inline Hold Y swap badge while holding)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
                    modifier = Modifier.size(if (ultraCompact) 26.dp else if (compact) 28.dp else 32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Infinity FE",
                            tint = accent,
                            modifier = Modifier.size(if (ultraCompact) 14.dp else if (compact) 16.dp else 18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = yHoldProgress > 0.01f,
                    enter = expandHorizontally(animationSpec = ConsoleMotion.IntSizeSpring) +
                        fadeIn(tween(90)) +
                        scaleIn(initialScale = 0.90f, animationSpec = ConsoleMotion.FocusSpring),
                    exit = shrinkHorizontally(animationSpec = tween(90)) +
                        fadeOut(tween(90)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(90))
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.5.dp, accent)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Swapping screens",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${(yHoldProgress * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            // Center: LT + animated icon-only / active icon+title tabs + RT
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(1f)
                    .testTag("bottom_deck_tab_rail")
            ) {
                HudTriggerBadge(label = "LT", accent = accent, compact = ultraCompact)

                LazyRow(
                    state = sectionListState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .focusProperties { canFocus = false },
                    horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(FrontendSection.entries, key = { it.name }) { section ->
                        val isTabSelected = section == activeSection
                        val bgColor by animateColorAsState(
                            targetValue = if (isTabSelected) accent else InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "topTabBg"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isTabSelected) accent else InfinityColors.HairlineBorder,
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "topTabBorder"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isTabSelected) highContrastOnAccent(accent) else InfinityColors.TextSecondary,
                            animationSpec = ConsoleMotion.MicroColorSpec,
                            label = "topTabContent"
                        )
                        val tabScale by animateFloatAsState(
                            targetValue = if (isTabSelected) 1.03f else 1f,
                            animationSpec = ConsoleMotion.FocusSpring,
                            label = "topTabScale"
                        )
                        val iconPop by animateFloatAsState(
                            targetValue = if (isTabSelected) 1.08f else 0.96f,
                            animationSpec = ConsoleMotion.FocusSpring,
                            label = "topTabIconPop"
                        )
                        val icon = when (section) {
                            FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
                            FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
                            FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
                            FrontendSection.DOWNLOADS -> Icons.Rounded.Downloading
                            FrontendSection.SETTINGS -> Icons.Rounded.Settings
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = bgColor,
                            border = BorderStroke(if (isTabSelected) 1.5.dp else 1.dp, borderColor),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .testTag("hud_section_${section.name.lowercase()}")
                                .graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .animateContentSize(animationSpec = ConsoleMotion.IntSizeSpring)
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
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(
                                    horizontal = when {
                                        isTabSelected && ultraCompact -> 8.dp
                                        isTabSelected && compact -> 10.dp
                                        isTabSelected -> 12.dp
                                        ultraCompact -> 6.dp
                                        compact -> 7.dp
                                        else -> 8.dp
                                    },
                                    vertical = if (ultraCompact) 4.dp else if (compact) 5.dp else 6.dp
                                )
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = if (isTabSelected) null else section.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(if (ultraCompact) 14.dp else 15.dp)
                                        .graphicsLayer {
                                            scaleX = iconPop
                                            scaleY = iconPop
                                        }
                                )

                                AnimatedVisibility(
                                    visible = isTabSelected,
                                    enter = expandHorizontally(
                                        animationSpec = ConsoleMotion.IntSizeSpring,
                                        expandFrom = Alignment.Start
                                    ) + fadeIn(animationSpec = tween(130)),
                                    exit = shrinkHorizontally(
                                        animationSpec = tween(105),
                                        shrinkTowards = Alignment.Start
                                    ) + fadeOut(animationSpec = tween(80))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (compact || ultraCompact) section.shortLabel else section.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = contentColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                    Spacer(Modifier.width(4.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isTabSelected) InfinityColors.ObsidianBase else accent
                                    ) {
                                        Text(
                                            text = "$activeActivityCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = InfinityMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isTabSelected) accent else highContrastOnAccent(accent),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HudTriggerBadge(label = "RT", accent = accent, compact = ultraCompact)
            }

            // Right: Translucent Telemetry Capsule (Apps, Wi-Fi, Battery, Clock)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.ObsidianContainer.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 5.dp else if (compact) 7.dp else 9.dp),
                    modifier = Modifier.padding(
                        horizontal = if (ultraCompact) 7.dp else if (compact) 9.dp else 11.dp,
                        vertical = if (ultraCompact) 4.dp else 5.dp
                    )
                ) {
                    if (onOpenAppDrawer != null && inputMode == InputMode.TOUCH && !ultraCompact) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Open App Drawer",
                            tint = accent,
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .focusProperties { canFocus = false }
                                .clickable { onOpenAppDrawer() }
                        )
                    }
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = if (telemetry.isWifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline",
                        tint = if (telemetry.isWifiConnected) accent else InfinityColors.TextMuted,
                        modifier = Modifier.size(if (ultraCompact) 12.dp else 14.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                            contentDescription = "Battery",
                            tint = when {
                                telemetry.batteryPercent <= 15 -> InfinityColors.Danger
                                telemetry.isCharging -> InfinityColors.Success
                                else -> InfinityColors.TextSecondary
                            },
                            modifier = Modifier.size(if (ultraCompact) 12.dp else 14.dp)
                        )
                        if (metrics.widthDp >= 340) {
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.SemiBold,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                    if (telemetry.clockText.isNotBlank()) {
                        Text(
                            text = telemetry.clockText,
                            style = if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary
                        )
                    }
                }
            }
        }

        if (yHoldProgress > 0.01f) {
            LinearProgressIndicator(
                progress = { yHoldProgress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = InfinityColors.HairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(InfinityColors.HairlineBorder)
            )
        }

        var lastStatusText by remember { mutableStateOf("") }
        if (!statusMessage.isNullOrBlank()) {
            lastStatusText = statusMessage
        }
        AnimatedVisibility(
            visible = !statusMessage.isNullOrBlank(),
            enter = expandVertically(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(110)),
            exit = shrinkVertically(animationSpec = tween(100)) + fadeOut(tween(90))
        ) {
            Surface(
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = statusMessage ?: lastStatusText,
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
                                .size(22.dp)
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

/**
 * Console OS tactile filter pill replacing stock Material FilterChip across all screens.
 */
@Composable
fun ConsoleOsPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = LocalAccentColor.current,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianContainer,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else InfinityColors.HairlineBorder,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "pillBorder"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "pillScale"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .clip(RoundedCornerShape(999.dp))
            .focusProperties { canFocus = false }
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accent else InfinityColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    !enabled -> InfinityColors.TextMuted
                    selected -> InfinityColors.TextPrimary
                    else -> InfinityColors.TextSecondary
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Console OS tactile action button replacing stock Material Button / OutlinedButton chrome.
 * Supports Hardware Focus Engine border/scale and enforces accessible touch targets.
 */
@Composable
fun ConsoleOsActionButton(
    label: String,
    onClick: () -> Unit,
    accent: Color = LocalAccentColor.current,
    primary: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    buttonGlyph: String? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    isFocused: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val targetBgColor = when {
        !enabled -> InfinityColors.ObsidianContainer
        primary -> accent
        isFocused -> accent.copy(alpha = 0.18f)
        else -> InfinityColors.ObsidianElevated
    }
    val targetBorderColor = when {
        !enabled -> InfinityColors.HairlineBorder
        primary -> Color.White.copy(alpha = 0.25f)
        isFocused -> accent
        else -> InfinityColors.HairlineBorder
    }
    val bgColor by animateColorAsState(targetBgColor, ConsoleMotion.MicroColorSpec, label = "actionBtnBg")
    val borderColor by animateColorAsState(targetBorderColor, ConsoleMotion.MicroColorSpec, label = "actionBtnBorder")
    val btnScale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.035f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "actionBtnScale"
    )
    val contentColor = when {
        !enabled -> InfinityColors.TextMuted
        primary -> highContrastOnAccent(accent)
        isFocused -> accent
        else -> InfinityColors.TextPrimary
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = btnScale
                scaleY = btnScale
            }
            .heightIn(min = if (compact) 36.dp else 48.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 16.dp,
                vertical = if (compact) 7.dp else 10.dp
            )
        ) {
            if (!buttonGlyph.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = if (primary) InfinityColors.ObsidianBase.copy(alpha = 0.26f) else accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = buttonGlyph,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                )
            }
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                )
            }
        }
    }
}

@Composable
private fun HudTriggerBadge(
    label: String,
    accent: Color,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = InfinityColors.ObsidianContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.52f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = InfinityMonoFont,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(
                horizontal = if (compact) 4.dp else 6.dp,
                vertical = if (compact) 1.dp else 2.dp
            )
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
            listState.smartCenterScrollToItem(idx)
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
                animationSpec = ConsoleMotion.MicroColorSpec,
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
        val confirmLabel = when (coord.detailModalFocusIndex) {
            0 -> "Launch"
            1 -> "Choose Emu"
            2 -> "Verify ROM"
            3, 4 -> "Keyboard"
            else -> "Select"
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

    val basePrompts = when (coord.activeSection) {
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
                        ButtonPrompt("L1/R1", "Folder"),
                        ButtonPrompt("LT/RT", "Pages"),
                        ButtonPrompt("SEL", "Apps")
                    )
                }
                coord.openedConsoleId == null -> buildList {
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                    add(ButtonPrompt(glyphs.details, "Options"))
                    add(ButtonPrompt("L1/R1", "Group"))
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
                    ButtonPrompt("L1/R1", if (coord.openedConsoleId != null) "Folder" else "Group"),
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
            val isSubpage = coord.selectedSettingsSubcategory != null
            val isSidebar = !coord.settingsDetailFocused && !isSubpage
            val confirmText = when {
                isSidebar -> "Open Section"
                meta == null -> "Select"
                meta.kind == SettingsControlKind.TEXT_FIELD -> "Keyboard"
                meta.kind == SettingsControlKind.TOGGLE -> meta.confirmLabel ?: "Toggle"
                meta.kind == SettingsControlKind.STEPPER -> meta.confirmLabel ?: "Step"
                meta.opensSubpage -> meta.confirmLabel ?: "Open"
                else -> meta.confirmLabel ?: "Select"
            }
            add(ButtonPrompt(glyphs.confirm, confirmText, highlighted = true))
            if (isSidebar) {
                add(ButtonPrompt("▶", "Settings"))
                add(ButtonPrompt("L1/R1", "Section"))
            } else if (!isSubpage) {
                if (meta?.kind == SettingsControlKind.STEPPER) {
                    add(ButtonPrompt("◀/▶", "Adjust"))
                } else {
                    if (meta?.opensSubpage == true) {
                        add(ButtonPrompt("▶", "Open"))
                    }
                    add(ButtonPrompt("◀", "Sidebar"))
                }
                meta?.secondaryLabel?.let { add(ButtonPrompt(glyphs.favorite, it)) }
                meta?.optionsLabel?.let { add(ButtonPrompt(glyphs.details, it)) }
                add(ButtonPrompt("L1/R1", "Section"))
                add(ButtonPrompt(glyphs.back, "Sidebar"))
            } else {
                if (meta?.kind == SettingsControlKind.STEPPER) {
                    add(ButtonPrompt("◀/▶", "Adjust"))
                }
                meta?.secondaryLabel?.let { add(ButtonPrompt(glyphs.favorite, it)) }
                meta?.optionsLabel?.let { add(ButtonPrompt(glyphs.details, it)) }
                if (coord.selectedSettingsSubcategory?.supportsScopeJump == true) {
                    add(ButtonPrompt("L1/R1", "Filter"))
                }
                add(ButtonPrompt(glyphs.back, "Back"))
            }
            add(ButtonPrompt("LT/RT", "Pages"))
            add(ButtonPrompt("SEL", "Apps"))
        }
    }

    return if (uiState.isDualSimulatedOrActive) {
        basePrompts + ButtonPrompt("Hold ${glyphs.details}", "Swap Screens")
    } else {
        basePrompts
    }
}

@Composable
fun ButtonPromptBar(
    prompts: List<ButtonPrompt>,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current

    Column(
        modifier = modifier
            .testTag("button_prompt_bar")
            .clearAndSetSemantics {
                contentDescription = prompts.joinToString(", ") { "${it.key}: ${it.label}" }
            }
            .fillMaxWidth()
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.94f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(InfinityColors.HairlineBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
    isControllerMode: Boolean = false,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphs = buttonGlyphsFor(buttonGlyphStyle)
    val platColor = DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = ConsoleMotion.MicroDpSpec,
        label = "consoleBorderW"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) platColor else InfinityColors.BorderSubtle,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "consoleBorderC"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) InfinityColors.ObsidianElevated else InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isSelected) {
                    Modifier.neonCornerBrackets(
                        color = platColor,
                        secondaryColor = InfinityColors.NeonViolet,
                        strokeDp = 2.25.dp,
                        bracketLengthDp = 13.dp
                    )
                } else {
                    Modifier
                }
            )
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
                            platColor.copy(alpha = if (isSelected) 0.30f else 0.12f),
                            InfinityColors.SurfaceObsidian.copy(alpha = 0.94f)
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
                                ConsoleTileKind.FAVORITES_FOLDER -> Icons.Rounded.Favorite
                                ConsoleTileKind.RECENT_FOLDER -> Icons.Rounded.Schedule
                                ConsoleTileKind.COLLECTIONS_FOLDER -> Icons.Rounded.FolderSpecial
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
                        color = InfinityColors.SurfaceElevated.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
                    ) {
                        val countLabel = when (console.kind) {
                            ConsoleTileKind.FAVORITES_FOLDER,
                            ConsoleTileKind.RECENT_FOLDER,
                            ConsoleTileKind.COLLECTIONS_FOLDER,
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
                        ConsoleTileKind.FAVORITES_FOLDER -> "Pinned favorite games"
                        ConsoleTileKind.RECENT_FOLDER -> "Recently launched titles"
                        ConsoleTileKind.COLLECTIONS_FOLDER -> "Curated game collections"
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

                if (isSelected && isControllerMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = platColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, platColor.copy(alpha = 0.60f)),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "PRESS ${glyphs.confirm} TO OPEN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = platColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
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

/**
 * Universal scroll indicator overlay that shows subtle floating arrows at the top and bottom
 * whenever more content can be scrolled through. When the user reaches the top or bottom,
 * the corresponding arrow automatically disappears.
 */
@Composable
fun ConsoleScrollIndicatorsBox(
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()

        // Top Scroll Indicator Arrow
        AnimatedVisibility(
            visible = canScrollBackward,
            enter = fadeIn(animationSpec = tween(140)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(animationSpec = tween(120)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(24.dp)
                    .focusProperties { canFocus = false }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Scroll up available",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Bottom Scroll Indicator Arrow
        AnimatedVisibility(
            visible = canScrollForward,
            enter = fadeIn(animationSpec = tween(140)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(animationSpec = tween(120)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = InfinityColors.ObsidianElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(24.dp)
                    .focusProperties { canFocus = false }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Scroll down available",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConsoleScrollIndicatorsBox(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) = ConsoleScrollIndicatorsBox(
    canScrollBackward = listState.canScrollBackward,
    canScrollForward = listState.canScrollForward,
    modifier = modifier,
    accent = accent,
    content = content
)

@Composable
fun ConsoleScrollIndicatorsBox(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) = ConsoleScrollIndicatorsBox(
    canScrollBackward = gridState.canScrollBackward,
    canScrollForward = gridState.canScrollForward,
    modifier = modifier,
    accent = accent,
    content = content
)

@Composable
fun ConsoleScrollIndicatorsBox(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) = ConsoleScrollIndicatorsBox(
    canScrollBackward = scrollState.canScrollBackward,
    canScrollForward = scrollState.canScrollForward,
    modifier = modifier,
    accent = accent,
    content = content
)

