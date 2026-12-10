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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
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
import com.infinityfe.app.ui.input.ButtonGlyphCapShape
import com.infinityfe.app.ui.input.ButtonGlyphRole
import com.infinityfe.app.ui.input.PlayStationSymbol
import com.infinityfe.app.ui.input.buttonGlyphVisualSpec
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.input.resolveButtonGlyphRole
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalButtonGlyphGeneration
import com.infinityfe.app.ui.theme.LocalButtonGlyphStyle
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
    headerTitle: String? = null,
    headerSubtitle: String? = null,
    headerAccentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val logoAccent = headerAccentColor ?: accent
    val metrics = LocalThorDisplayMetrics.current
    val density = LocalDensity.current
    val compact = metrics.compactHud
    val ultraCompact = metrics.isCompactDisplay || metrics.widthDp < 500
    val horizontalPadding = when {
        ultraCompact -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        compact -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> UiTokens.TopHeaderHorizontalPadding
    }
    val verticalPadding = if (compact) {
        UiTokens.TopHeaderVerticalPaddingCompact
    } else {
        UiTokens.TopHeaderVerticalPadding
    }
    val logoSize = if (ultraCompact) 26.dp else if (compact) 28.dp else 32.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.ObsidianBase.copy(alpha = 0.92f),
                        InfinityColors.ObsidianContainer.copy(alpha = 0.78f)
                    )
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
            val measuredCenterWidthDp = if (ultraCompact) 224.dp else if (compact) 258.dp else 308.dp
            val availableLeftWidth = ((maxWidth - measuredCenterWidthDp) / 2f - UiTokens.TopHeaderSlotSpacing)
                .coerceAtLeast(logoSize)
            val glyphStyle = LocalButtonGlyphStyle.current
            val glyphGeneration = LocalButtonGlyphGeneration.current
            val glyphs = remember(glyphGeneration) { buttonGlyphsFor(glyphGeneration) }

            // Center: Frosted glass stadium rail housing LT + 5-page tabs + RT
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassRimHighlight,
                            InfinityColors.HairlineBorder.copy(alpha = 0.85f)
                        )
                    )
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("bottom_deck_tab_rail")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.padding(
                        horizontal = if (ultraCompact) 6.dp else 8.dp,
                        vertical = if (ultraCompact) 4.dp else 5.dp
                    )
                ) {
                    HudTriggerBadge(
                        label = glyphs.leftTrigger,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        compact = ultraCompact
                    )

                    Row(
                        modifier = Modifier
                            .focusProperties { canFocus = false },
                        horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FrontendSection.entries.forEach { section ->
                            val isTabSelected = section == activeSection
                            val sectionSignatureColor = InfinityColors.sectionSignatureColor(section)
                            val activeTabAccent = sectionSignatureColor
                            val bgColor by animateColorAsState(
                                targetValue = if (isTabSelected) {
                                    activeTabAccent.copy(alpha = 0.24f)
                                } else {
                                    InfinityColors.ObsidianElevated.copy(alpha = 0.72f)
                                },
                                animationSpec = ConsoleMotion.MicroColorSpec,
                                label = "topTabBg"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (isTabSelected) activeTabAccent else sectionSignatureColor.copy(alpha = 0.34f),
                                animationSpec = ConsoleMotion.MicroColorSpec,
                                label = "topTabBorder"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (isTabSelected) activeTabAccent else sectionSignatureColor.copy(alpha = 0.88f),
                                animationSpec = ConsoleMotion.MicroColorSpec,
                                label = "topTabIconTint"
                            )
                            val iconPopState = animateFloatAsState(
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
                                    .drawBehind {
                                        if (isTabSelected) {
                                            drawRoundRect(
                                                color = activeTabAccent.copy(alpha = 0.24f),
                                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                                style = Stroke(width = 3.dp.toPx())
                                            )
                                        }
                                    }
                                    .clip(RoundedCornerShape(999.dp))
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
                                            isTabSelected && ultraCompact -> 9.dp
                                            isTabSelected && compact -> 11.dp
                                            isTabSelected -> 13.dp
                                            ultraCompact -> 6.dp
                                            compact -> 7.dp
                                            else -> 8.dp
                                        },
                                        vertical = if (ultraCompact) 4.dp else if (compact) 4.5.dp else 5.dp
                                    )
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = if (isTabSelected) null else section.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(if (ultraCompact) 14.dp else 15.dp)
                                            .graphicsLayer {
                                                val p = iconPopState.value
                                                scaleX = p
                                                scaleY = p
                                            }
                                    )

                                    AnimatedVisibility(
                                        visible = isTabSelected,
                                        enter = expandHorizontally(
                                            animationSpec = ConsoleMotion.IntSizeSpring,
                                            expandFrom = Alignment.Start
                                        ) + fadeIn(animationSpec = ConsoleMotion.FastFadeSpec),
                                        exit = shrinkHorizontally(
                                            animationSpec = ConsoleMotion.IntSizeSpring,
                                            shrinkTowards = Alignment.Start
                                        ) + fadeOut(animationSpec = tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (compact || ultraCompact) section.shortLabel else section.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = InfinityColors.TextPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                        Spacer(Modifier.width(4.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = activeTabAccent
                                        ) {
                                            Text(
                                                text = "$activeActivityCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = InfinityMonoFont,
                                                fontWeight = FontWeight.Bold,
                                                color = highContrastOnAccent(activeTabAccent),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HudTriggerBadge(
                        label = glyphs.rightTrigger,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        compact = ultraCompact
                    )
                }
            }

            // Left: Luminous Infinity emblem + INFINITY FE wordmark (or folder/platform title & count)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.TopHeaderSlotSpacing),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .widthIn(max = availableLeftWidth)
            ) {
                Surface(
                    shape = CircleShape,
                    color = InfinityColors.GlassSurfaceTop,
                    border = BorderStroke(
                        width = 1.25.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(InfinityColors.AuroraCyan, InfinityColors.AuroraViolet)
                        )
                    ),
                    modifier = Modifier.size(logoSize)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Infinity FE",
                            tint = logoAccent,
                            modifier = Modifier.size(if (ultraCompact) 15.dp else if (compact) 17.dp else 19.dp)
                        )
                    }
                }

                val isYHolding by remember(yHoldProgress) { derivedStateOf { yHoldProgress > 0.01f } }

                if (!isYHolding && !headerTitle.isNullOrBlank() && availableLeftWidth >= logoSize + 44.dp) {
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
                } else if (!isYHolding && headerTitle.isNullOrBlank() && availableLeftWidth >= logoSize + 76.dp) {
                    Text(
                        text = "INFINITY FE",
                        style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontFamily = InfinityDisplayFont,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    InfinityColors.AuroraCyan,
                                    logoAccent,
                                    InfinityColors.AuroraViolet
                                )
                            )
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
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

            // Right: Frosted Glass Telemetry Capsule (Apps, Wi-Fi, Battery, Clock)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InfinityColors.GlassSurfaceBottom,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            InfinityColors.GlassRimHighlight,
                            InfinityColors.HairlineBorder
                        )
                    )
                ),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 5.dp else if (compact) 7.dp else 9.dp),
                    modifier = Modifier.padding(
                        horizontal = if (ultraCompact) 8.dp else if (compact) 10.dp else 12.dp,
                        vertical = if (ultraCompact) 4.dp else 5.5.dp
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                            contentDescription = "Battery",
                            tint = when {
                                telemetry.batteryPercent <= 15 -> InfinityColors.Danger
                                else -> InfinityColors.Success
                            },
                            modifier = Modifier.size(if (ultraCompact) 13.dp else 15.dp)
                        )
                        if (metrics.widthDp >= 340) {
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary
                            )
                        }
                    }
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = if (telemetry.isWifiConnected) "Wi-Fi Connected" else "Wi-Fi Offline",
                        tint = if (telemetry.isWifiConnected) InfinityColors.AuroraCyan else InfinityColors.TextMuted,
                        modifier = Modifier.size(if (ultraCompact) 12.dp else 14.dp)
                    )
                    if (!ultraCompact) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Audio",
                            tint = InfinityColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (telemetry.clockText.isNotBlank()) {
                        Text(
                            text = telemetry.clockText,
                            style = if (ultraCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.ExtraBold,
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
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                InfinityColors.HairlineBorder,
                                accent.copy(alpha = 0.45f),
                                InfinityColors.HairlineBorder,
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
                drawRect(color = lerp(InfinityColors.ObsidianContainer, accent.copy(alpha = 0.22f), p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = pillShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(InfinityColors.HairlineBorder, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 1.5.dp.toPx(), p))
                )
            }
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
        primary -> highContrastOnAccent(accent)
        isFocused -> accent
        else -> InfinityColors.TextPrimary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                val s = btnScaleState.value
                scaleX = s
                scaleY = s
            }
            .heightIn(min = if (compact) 36.dp else 48.dp)
            .clip(shape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val bg = when {
                    !enabled -> InfinityColors.ObsidianContainer
                    primary -> accent
                    else -> lerp(InfinityColors.ObsidianElevated, accent.copy(alpha = 0.18f), p)
                }
                drawRect(color = bg)
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderC = when {
                    !enabled -> InfinityColors.HairlineBorder
                    primary -> Color.White.copy(alpha = 0.25f)
                    else -> lerp(InfinityColors.HairlineBorder, accent, p)
                }
                drawOutline(
                    outline = outline,
                    color = borderC,
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 2.dp.toPx(), p))
                )
            }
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

