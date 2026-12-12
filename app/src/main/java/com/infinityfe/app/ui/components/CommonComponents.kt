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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.DeviceTelemetry
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.PageOptionsMenuKind
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.ui.input.ButtonGlyphCapShape
import com.infinityfe.app.ui.input.ButtonGlyphRole
import com.infinityfe.app.ui.input.PlayStationSymbol
import com.infinityfe.app.ui.input.buttonGlyphVisualSpec
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.input.resolveButtonGlyphRole
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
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

fun artworkImageRequest(
    context: Context,
    pathOrUri: String?,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null,
    crossfadeMs: Int = 160
): Any? {
    if (pathOrUri.isNullOrBlank()) return null
    val model: Any = if (pathOrUri.startsWith("/")) File(pathOrUri) else pathOrUri
    val builder = ImageRequest.Builder(context)
        .data(model)
        .crossfade(crossfadeMs)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
    if (targetWidthPx != null && targetHeightPx != null && targetWidthPx > 0 && targetHeightPx > 0) {
        builder.size(targetWidthPx, targetHeightPx)
        builder.precision(coil.size.Precision.INEXACT)
    }
    return builder.build()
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
 * - Left: Compact Infinity emblem (+ inline Hold Select swap progress when held)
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
    headerTitle: String? = null,
    headerSubtitle: String? = null,
    headerAccentColor: Color? = null,
    refreshRateHz: Int = 120,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
    val logoAccent = headerAccentColor ?: accent
    val metrics = LocalThorDisplayMetrics.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.isCompactDisplay || metrics.widthDp < 500
    val horizontalPadding = when {
        ultraCompact -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        compact -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> 22.dp
    }
    val verticalPadding = if (compact) 7.dp else 10.dp
    val logoWidth = if (ultraCompact) 26.dp else if (compact) 30.dp else 36.dp
    val logoHeight = if (ultraCompact) 15.dp else if (compact) 17.dp else 20.dp
    val hudTopTint = InfinityColors.ObsidianBase.copy(alpha = 0.88f)
    val hudBottomTint = InfinityColors.ObsidianContainer.copy(alpha = 0.62f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(hudTopTint, hudBottomTint)
                )
            )
            .testTag("console_corner_hud")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.Center
        ) {
            val containerMaxWidth = maxWidth
            val estimatedCenterWidthDp = if (ultraCompact) 185.dp else 265.dp
            val availableLeftWidth = ((containerMaxWidth - estimatedCenterWidthDp) / 2f - UiTokens.TopHeaderSlotSpacing)
                .coerceAtLeast(logoWidth)
            val glyphStyle = LocalButtonGlyphStyle.current
            val glyphGeneration = LocalButtonGlyphGeneration.current
            val glyphs = remember(glyphGeneration) { buttonGlyphsFor(glyphGeneration) }

            // Center: condensed holographic navigation tabs (icon-only inactive, icon + title active)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 3.dp else 6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .align(Alignment.Center)
                    .focusProperties { canFocus = false }
                    .testTag("bottom_deck_tab_rail")
            ) {
                if (!ultraCompact && containerMaxWidth >= 600.dp) {
                    HudTriggerBadge(
                        label = glyphs.leftTrigger,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        compact = true
                    )
                }

                FrontendSection.entries.forEach { section ->
                    val isTabSelected = section == activeSection
                    val sectionTint = InfinityColors.sectionSignatureColor(section)
                    val tabBgColor by animateColorAsState(
                        targetValue = if (isTabSelected) accent else Color.Transparent,
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "topTabBg"
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (isTabSelected) {
                            InfinityColors.ObsidianBase
                        } else {
                            lerp(InfinityColors.TextSecondary, sectionTint, 0.38f)
                        },
                        animationSpec = ConsoleMotion.MicroColorSpec,
                        label = "topTabContentTint"
                    )
                    val iconPopState = animateFloatAsState(
                        targetValue = if (isTabSelected) 1.05f else 1.0f,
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
                    val tabShape = RoundedCornerShape(9.dp)

                    Box(
                        modifier = Modifier
                            .drawBehind {
                                if (isTabSelected) {
                                    val cr = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.28f),
                                        cornerRadius = cr,
                                        style = Stroke(width = 5.dp.toPx())
                                    )
                                }
                            }
                            .clip(tabShape)
                            .background(tabBgColor)
                            .testTag("hud_section_${section.name.lowercase()}")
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
                            horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 3.dp else 5.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.padding(
                                horizontal = if (isTabSelected) {
                                    if (ultraCompact) 7.dp else 10.dp
                                } else {
                                    if (ultraCompact) 6.dp else 7.dp
                                },
                                vertical = if (ultraCompact) 4.dp else 6.dp
                            )
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier
                                    .size(if (ultraCompact) 13.dp else 15.dp)
                                    .graphicsLayer {
                                        val p = iconPopState.value
                                        scaleX = p
                                        scaleY = p
                                    }
                            )

                            AnimatedVisibility(
                                visible = isTabSelected,
                                enter = expandHorizontally(animationSpec = ConsoleMotion.IntSizeSpring) + fadeIn(tween(110)),
                                exit = shrinkHorizontally(animationSpec = tween(90)) + fadeOut(tween(90))
                            ) {
                                Text(
                                    text = section.shortLabel,
                                    style = (if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                        letterSpacing = 0.15.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = contentTint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isTabSelected) InfinityColors.ObsidianBase.copy(alpha = 0.20f) else accent
                                ) {
                                    Text(
                                        text = "$activeActivityCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = InfinityMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        color = InfinityColors.ObsidianBase,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!ultraCompact && containerMaxWidth >= 600.dp) {
                    HudTriggerBadge(
                        label = glyphs.rightTrigger,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = secondaryAccent,
                        compact = true
                    )
                }
            }

            // Left: Smooth Cyan->Violet ∞ + geometric INFINITY wordmark (or active console/subpage title)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.TopHeaderSlotSpacing),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .widthIn(max = availableLeftWidth)
            ) {
                InfinityBrandMark(
                    width = logoWidth,
                    height = logoHeight,
                    accent = logoAccent,
                    showAmbientHalo = true,
                    contentDescriptionText = "Infinity"
                )

                val isYHolding by remember(yHoldProgress) { derivedStateOf { yHoldProgress > 0.01f } }

                if (!isYHolding && !headerTitle.isNullOrBlank() && availableLeftWidth >= logoWidth + 44.dp) {
                    val useSingleLineMeta = availableLeftWidth >= 140.dp
                    if (useSingleLineMeta) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = headerTitle,
                                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("library_header_title")
                            )
                            if (!headerSubtitle.isNullOrBlank()) {
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("library_header_subtitle")
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("library_header_title")
                            )
                            if (!headerSubtitle.isNullOrBlank()) {
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("library_header_subtitle")
                                )
                            }
                        }
                    }
                } else if (!isYHolding && headerTitle.isNullOrBlank() && availableLeftWidth >= logoWidth + 64.dp) {
                    InfinityStylizedWordmark(
                        letterHeight = if (compact) 11.dp else 13.dp,
                        glowColor = accent
                    )
                }

                AnimatedVisibility(
                    visible = isYHolding,
                    enter = expandHorizontally(animationSpec = ConsoleMotion.IntSizeSpring) +
                        fadeIn(tween(90)) +
                        scaleIn(initialScale = 0.90f, animationSpec = ConsoleMotion.FocusSpring),
                    exit = shrinkHorizontally(animationSpec = tween(90)) +
                        fadeOut(tween(90)) +
                        scaleOut(targetScale = 0.92f, animationSpec = tween(90))
                ) {
                    val percentText by remember(yHoldProgress) {
                        derivedStateOf { "${(yHoldProgress * 100f).toInt()}%" }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.80f))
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
                                text = percentText,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }

            // Right: Borderless telemetry readout (Apps touch button, Wi-Fi, framed Battery %, Refresh stack Hz, Clock)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 6.dp else if (compact) 8.dp else 10.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                if (onOpenAppDrawer != null && inputMode == InputMode.TOUCH && !ultraCompact) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "Open All Apps",
                        tint = accent,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .focusProperties { canFocus = false }
                            .clickable { onOpenAppDrawer() }
                    )
                }
                Icon(
                    imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = if (telemetry.isWifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline",
                    tint = if (telemetry.isWifiConnected) InfinityColors.TextPrimary.copy(alpha = 0.90f) else InfinityColors.TextMuted,
                    modifier = Modifier.size(if (ultraCompact) 13.dp else 15.dp)
                )
                val batteryTint = when {
                    telemetry.batteryPercent <= 15 -> InfinityColors.Danger
                    telemetry.isCharging -> InfinityColors.Success
                    else -> InfinityColors.TextPrimary
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = InfinityColors.ObsidianContainer.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = batteryTint.copy(alpha = if (telemetry.isCharging || telemetry.batteryPercent <= 15) 0.72f else 0.48f)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        if (telemetry.isCharging) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Charging",
                                tint = batteryTint,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        if (metrics.widthDp >= 320) {
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontSize = 10.sp
                                ),
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = batteryTint
                            )
                        }
                    }
                }
                if (!ultraCompact && containerMaxWidth >= 560.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Refresh rate",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${refreshRateHz}Hz",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 10.5.sp
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
                if (telemetry.clockText.isNotBlank()) {
                    Text(
                        text = telemetry.clockText,
                        style = (if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall).copy(
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.sp
                        ),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                }
            }
        }

        if (yHoldProgress > 0.01f) {
            LinearProgressIndicator(
                progress = { yHoldProgress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = InfinityColors.TrackGraphite,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        } else {
            // Signature glowing Cyan underline beneath the header bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.22f),
                                accent.copy(alpha = 0.92f),
                                lerp(accent, secondaryAccent, 0.35f).copy(alpha = 0.72f),
                                accent.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.14f),
                                secondaryAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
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
    val secondaryAccent = LocalSecondaryAccentColor.current
    val focusProgressState = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "pillProgress"
    )
    val pillScaleState = animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "pillScale"
    )
    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .graphicsLayer {
                val s = pillScaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(pillShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            lerp(InfinityColors.tintedGlassTop(accent, false), accent.copy(alpha = 0.28f), p),
                            lerp(InfinityColors.tintedGlassBottom(accent, secondaryAccent, false), secondaryAccent.copy(alpha = 0.20f), p)
                        )
                    )
                )
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = pillShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            lerp(accent.copy(alpha = 0.30f), accent, p),
                            lerp(InfinityColors.HairlineBorder, secondaryAccent, p)
                        )
                    ),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 1.65.dp.toPx(), p))
                )
            }
            .focusProperties { canFocus = false }
            .clickable(enabled = enabled) {
                onClick()
                InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
            }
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
    val secondaryAccent = LocalSecondaryAccentColor.current
    val shape = RoundedCornerShape(999.dp)
    val focusProgressState = animateFloatAsState(
        targetValue = if (isFocused && enabled) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "actionBtnProgress"
    )
    val btnScaleState = animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.035f else 1f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "actionBtnScale"
    )
    val contentColor = when {
        !enabled -> InfinityColors.TextMuted
        primary -> Color.White
        isFocused -> accent
        else -> InfinityColors.TextPrimary
    }
    val primaryGradStart = lerp(accent, Color(0xFF0284C7), 0.25f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                val s = btnScaleState.value
                scaleX = s
                scaleY = s
            }
            .heightIn(min = if (compact) 36.dp else 46.dp)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                if (enabled && (primary || p > 0.01f)) {
                    val cr = CornerRadius(size.height / 2f, size.height / 2f)
                    val glowAlpha = if (primary) lerpFloat(0.18f, 0.34f, p) else 0.22f * p
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = glowAlpha), secondaryAccent.copy(alpha = glowAlpha))
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                when {
                    !enabled -> drawRect(color = InfinityColors.ObsidianContainer)
                    primary -> drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(primaryGradStart, secondaryAccent)
                        )
                    )
                    else -> drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.tintedGlassTop(accent, false), accent.copy(alpha = 0.24f), p),
                                lerp(InfinityColors.tintedGlassBottom(accent, secondaryAccent, false), secondaryAccent.copy(alpha = 0.18f), p)
                            )
                        )
                    )
                }
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val strokeW = lerpFloat(1.dp.toPx(), 2.dp.toPx(), p)
                when {
                    !enabled -> drawOutline(outline = outline, color = InfinityColors.HairlineBorder, style = Stroke(width = strokeW))
                    primary -> drawOutline(outline = outline, color = Color.White.copy(alpha = if (isFocused) 0.56f else 0.30f), style = Stroke(width = strokeW))
                    else -> drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(accent.copy(alpha = 0.36f), accent, p),
                                lerp(InfinityColors.HairlineBorder, secondaryAccent, p)
                            )
                        ),
                        style = Stroke(width = strokeW)
                    )
                }
            }
            .clickable(enabled = enabled) {
                onClick()
                val lower = label.trim().lowercase()
                val isBackOrClose = leadingIcon == Icons.Rounded.Close ||
                    lower == "back" || lower == "close" || lower == "cancel"
                InfinityAudioBridge.playUiSound(
                    if (isBackOrClose) UiSoundKind.BACK else UiSoundKind.CONFIRM
                )
            }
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
                ButtonGlyphCap(
                    key = buttonGlyph,
                    style = LocalButtonGlyphStyle.current,
                    generation = LocalButtonGlyphGeneration.current,
                    accent = accent,
                    highlighted = isFocused,
                    capSize = if (compact) 18.dp else 20.dp,
                    compact = compact
                )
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
    style: ButtonGlyphStyle,
    generation: ButtonGlyphGeneration = if (style == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(style)
    },
    accent: Color,
    compact: Boolean = false
) {
    ButtonGlyphCap(
        key = label,
        style = style,
        generation = generation,
        accent = accent,
        highlighted = true,
        compact = compact
    )
}

@Composable
fun CompactLandscapeSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused || query.isNotEmpty()) accent.copy(alpha = 0.8f) else InfinityColors.BorderSubtle
        ),
        modifier = modifier
            .height(38.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
                showAndroidSoftKeyboard(view = view, forceExplicit = true)
            }
            .controllerTextFieldActivation(
                focusRequester = focusRequester,
                keyboardController = keyboardController,
                view = view,
                onDismiss = {
                    keyboardController?.hide()
                    hideAndroidSoftKeyboard(view)
                }
            )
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
                tint = if (query.isNotEmpty() || isFocused) accent else InfinityColors.TextMuted,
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            hideAndroidSoftKeyboard(view)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .controllerTextFieldActivation(
                            focusRequester = focusRequester,
                            keyboardController = keyboardController,
                            view = view,
                            onDismiss = {
                                keyboardController?.hide()
                                hideAndroidSoftKeyboard(view)
                            }
                        )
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
) {
    val canScrollBackward by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val canScrollForward by remember(listState) { derivedStateOf { listState.canScrollForward } }
    ConsoleScrollIndicatorsBox(
        canScrollBackward = canScrollBackward,
        canScrollForward = canScrollForward,
        modifier = modifier,
        accent = accent,
        content = content
    )
}

@Composable
fun ConsoleScrollIndicatorsBox(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) {
    val canScrollBackward by remember(gridState) { derivedStateOf { gridState.canScrollBackward } }
    val canScrollForward by remember(gridState) { derivedStateOf { gridState.canScrollForward } }
    ConsoleScrollIndicatorsBox(
        canScrollBackward = canScrollBackward,
        canScrollForward = canScrollForward,
        modifier = modifier,
        accent = accent,
        content = content
    )
}

@Composable
fun ConsoleScrollIndicatorsBox(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    accent: Color = LocalAccentColor.current,
    content: @Composable BoxScope.() -> Unit
) {
    val canScrollBackward by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val canScrollForward by remember(scrollState) { derivedStateOf { scrollState.canScrollForward } }
    ConsoleScrollIndicatorsBox(
        canScrollBackward = canScrollBackward,
        canScrollForward = canScrollForward,
        modifier = modifier,
        accent = accent,
        content = content
    )
}

fun browseLayoutModeIcon(mode: GameBrowseLayoutMode): ImageVector = when (mode) {
    GameBrowseLayoutMode.COMPACT_LIST -> Icons.AutoMirrored.Rounded.ViewList
    GameBrowseLayoutMode.COVERFLOW_3D -> Icons.Rounded.ViewCarousel
    GameBrowseLayoutMode.POSTER_GRID -> Icons.Rounded.GridView
}

@Composable
fun HeaderShortcutIconButton(
    icon: ImageVector,
    contentDescription: String,
    shortcutGlyph: String,
    glyphGeneration: ButtonGlyphGeneration,
    onClick: () -> Unit,
    accentColor: Color = LocalAccentColor.current,
    isActive: Boolean = false,
    buttonTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val trimmedGlyph = shortcutGlyph.trim()
    val visualSpec = remember(trimmedGlyph, glyphGeneration, accentColor) {
        buttonGlyphVisualSpec(
            key = trimmedGlyph,
            generation = glyphGeneration,
            fallbackAccent = accentColor,
            highlighted = false
        )
    }
    val usePillBadge = visualSpec.psSymbol == null && trimmedGlyph.length > 1

    Box(
        modifier = modifier
            .size(width = if (usePillBadge) 45.dp else 42.dp, height = 42.dp)
            .focusProperties { canFocus = false }
    ) {
        Surface(
            shape = CircleShape,
            color = if (isActive) {
                accentColor.copy(alpha = 0.22f)
            } else {
                InfinityColors.ObsidianContainer.copy(alpha = 0.80f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) {
                    accentColor
                } else {
                    InfinityColors.HairlineBorderFocus.copy(alpha = 0.78f)
                }
            ),
            modifier = Modifier
                .size(38.dp)
                .align(Alignment.BottomStart)
                .let { if (buttonTestTag != null) it.testTag(buttonTestTag) else it }
                .clip(CircleShape)
                .clickable {
                    onClick()
                    InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isActive) accentColor else InfinityColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (trimmedGlyph.isNotEmpty()) {
            val badgeBg = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
                InfinityColors.ObsidianBase.copy(alpha = 0.94f)
            } else {
                visualSpec.capContainerColor
            }
            val badgeBorder = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
                visualSpec.accentColor.copy(alpha = 0.85f)
            } else {
                visualSpec.capBorderColor
            }
            val badgeTint = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
                InfinityColors.TextPrimary
            } else {
                visualSpec.contentColor
            }
            val badgeShape = if (usePillBadge) RoundedCornerShape(999.dp) else CircleShape
            Surface(
                shape = badgeShape,
                color = badgeBg,
                border = BorderStroke(1.dp, badgeBorder),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(InfinityColors.ObsidianBase, badgeShape)
                    .padding(0.8.dp)
                    .let { if (usePillBadge) it.height(16.dp) else it.size(16.dp) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (usePillBadge) {
                        Modifier.padding(horizontal = 4.5.dp)
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    val psSymbol = visualSpec.psSymbol
                    if (psSymbol != null) {
                        ButtonGlyphSymbolCanvas(
                            symbol = psSymbol,
                            color = badgeTint,
                            strokeWidthDp = 1.4.dp,
                            modifier = Modifier.size(10.dp)
                        )
                    } else {
                        Text(
                            text = trimmedGlyph,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (trimmedGlyph.length > 1) 7.5.sp else 9.sp,
                                lineHeight = 9.5.sp
                            ),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderSortShortcutButton(
    sortOrder: GameSortOrder,
    glyphGeneration: ButtonGlyphGeneration,
    onClick: () -> Unit,
    accentColor: Color = LocalAccentColor.current,
    isActive: Boolean = sortOrder == GameSortOrder.TITLE_DESC,
    contentDescription: String = "Sort (${sortOrder.label})",
    buttonTestTag: String? = "header_sort_order_trigger",
    modifier: Modifier = Modifier
) {
    val shortcutLabel = "L3"
    val visualSpec = remember(glyphGeneration, accentColor) {
        buttonGlyphVisualSpec(
            key = shortcutLabel,
            generation = glyphGeneration,
            fallbackAccent = accentColor,
            highlighted = false
        )
    }

    Box(
        modifier = modifier
            .size(width = 45.dp, height = 42.dp)
            .focusProperties { canFocus = false }
    ) {
        Surface(
            shape = CircleShape,
            color = if (isActive) {
                accentColor.copy(alpha = 0.22f)
            } else {
                InfinityColors.ObsidianContainer.copy(alpha = 0.80f)
            },
            border = BorderStroke(
                width = if (isActive) 1.25.dp else 1.dp,
                color = if (isActive) {
                    accentColor
                } else {
                    InfinityColors.HairlineBorderFocus.copy(alpha = 0.78f)
                }
            ),
            modifier = Modifier
                .size(38.dp)
                .align(Alignment.BottomStart)
                .drawBehind {
                    if (isActive) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.26f),
                                    Color.Transparent
                                ),
                                radius = size.minDimension * 0.68f
                            ),
                            radius = size.minDimension * 0.68f
                        )
                    }
                }
                .let { if (buttonTestTag != null) it.testTag(buttonTestTag) else it }
                .semantics { this.contentDescription = contentDescription }
                .clip(CircleShape)
                .clickable {
                    onClick()
                    InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                SortModeMicroIcon(
                    sortOrder = sortOrder,
                    tint = if (isActive) accentColor else InfinityColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        val badgeBg = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
            InfinityColors.ObsidianBase.copy(alpha = 0.94f)
        } else {
            visualSpec.capContainerColor
        }
        val badgeBorder = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
            visualSpec.accentColor.copy(alpha = 0.85f)
        } else {
            visualSpec.capBorderColor
        }
        val badgeTint = if (glyphGeneration == ButtonGlyphGeneration.GENERIC_NEUTRAL) {
            InfinityColors.TextPrimary
        } else {
            visualSpec.contentColor
        }
        val badgeShape = RoundedCornerShape(999.dp)
        Surface(
            shape = badgeShape,
            color = badgeBg,
            border = BorderStroke(1.dp, badgeBorder),
            shadowElevation = 0.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .background(InfinityColors.ObsidianBase, badgeShape)
                .padding(0.8.dp)
                .height(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 4.5.dp)
            ) {
                Text(
                    text = shortcutLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.5.sp,
                        lineHeight = 9.5.sp
                    ),
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SortModeMicroIcon(
    sortOrder: GameSortOrder,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = (w * 0.105f).coerceAtLeast(1.35.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun drawMiniA(topY: Float, bottomY: Float) {
            val aPath = Path().apply {
                moveTo(w * 0.10f, bottomY)
                lineTo(w * 0.26f, topY)
                lineTo(w * 0.42f, bottomY)
            }
            drawPath(path = aPath, color = tint, style = stroke)
            val barY = topY + (bottomY - topY) * 0.68f
            drawLine(
                color = tint,
                start = Offset(w * 0.15f, barY),
                end = Offset(w * 0.37f, barY),
                strokeWidth = strokePx * 0.92f,
                cap = StrokeCap.Round
            )
        }

        fun drawMiniZ(topY: Float, bottomY: Float) {
            val zPath = Path().apply {
                moveTo(w * 0.11f, topY)
                lineTo(w * 0.41f, topY)
                lineTo(w * 0.11f, bottomY)
                lineTo(w * 0.41f, bottomY)
            }
            drawPath(path = zPath, color = tint, style = stroke)
        }

        when (sortOrder) {
            GameSortOrder.TITLE_ASC -> {
                drawMiniA(topY = h * 0.11f, bottomY = h * 0.44f)
                drawMiniZ(topY = h * 0.56f, bottomY = h * 0.89f)
                // Down arrow on right
                val ax = w * 0.74f
                drawLine(
                    color = tint,
                    start = Offset(ax, h * 0.13f),
                    end = Offset(ax, h * 0.85f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                val head = Path().apply {
                    moveTo(w * 0.58f, h * 0.69f)
                    lineTo(ax, h * 0.87f)
                    lineTo(w * 0.90f, h * 0.69f)
                }
                drawPath(path = head, color = tint, style = stroke)
            }

            GameSortOrder.TITLE_DESC -> {
                drawMiniZ(topY = h * 0.11f, bottomY = h * 0.44f)
                drawMiniA(topY = h * 0.56f, bottomY = h * 0.89f)
                // Up arrow on right
                val ax = w * 0.74f
                drawLine(
                    color = tint,
                    start = Offset(ax, h * 0.87f),
                    end = Offset(ax, h * 0.15f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                val head = Path().apply {
                    moveTo(w * 0.58f, h * 0.31f)
                    lineTo(ax, h * 0.13f)
                    lineTo(w * 0.90f, h * 0.31f)
                }
                drawPath(path = head, color = tint, style = stroke)
            }

            GameSortOrder.RECENTLY_PLAYED,
            GameSortOrder.MOST_PLAYED -> {
                drawArc(
                    color = tint,
                    startAngle = -55f,
                    sweepAngle = 295f,
                    useCenter = false,
                    topLeft = Offset(w * 0.13f, h * 0.13f),
                    size = Size(w * 0.74f, h * 0.74f),
                    style = stroke
                )
                val arrow = Path().apply {
                    moveTo(w * 0.13f, h * 0.15f)
                    lineTo(w * 0.14f, h * 0.36f)
                    lineTo(w * 0.35f, h * 0.34f)
                }
                drawPath(path = arrow, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.50f, h * 0.30f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.66f, h * 0.60f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            GameSortOrder.RELEASE_DATE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.13f, h * 0.21f),
                    size = Size(w * 0.74f, h * 0.67f),
                    cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.33f, h * 0.11f),
                    end = Offset(w * 0.33f, h * 0.27f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.67f, h * 0.11f),
                    end = Offset(w * 0.67f, h * 0.27f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.15f, h * 0.42f),
                    end = Offset(w * 0.85f, h * 0.42f),
                    strokeWidth = strokePx * 0.9f,
                    cap = StrokeCap.Round
                )
                val dotR = strokePx * 0.58f
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.36f, h * 0.58f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.64f, h * 0.58f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.36f, h * 0.73f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.64f, h * 0.73f))
            }
        }
    }
}



