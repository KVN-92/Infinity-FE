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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
    val ultraCompact = metrics.widthDp < 460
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
    val sectionListState = rememberLazyListState()
    var centerRailWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeSection) {
        val idx = FrontendSection.entries.indexOf(activeSection)
        if (idx >= 0) {
            sectionListState.smartCenterScrollToItem(idx)
        }
    }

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
            val measuredCenterWidthDp = if (centerRailWidthPx > 0) {
                with(density) { centerRailWidthPx.toDp() }
            } else {
                if (ultraCompact) 224.dp else if (compact) 258.dp else 308.dp
            }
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
                    .onSizeChanged { centerRailWidthPx = it.width }
                    .testTag("bottom_deck_tab_rail")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.padding(
                        horizontal = if (ultraCompact) 6.dp else 8.dp,
                        vertical = if (ultraCompact) 3.dp else 4.dp
                    )
                ) {
                    HudTriggerBadge(
                        label = glyphs.leftTrigger,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        compact = ultraCompact
                    )

                    LazyRow(
                        state = sectionListState,
                        modifier = Modifier
                            .focusProperties { canFocus = false },
                        horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 4.dp else 6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(FrontendSection.entries, key = { it.name }) { section ->
                            val isTabSelected = section == activeSection
                            val sectionSignatureColor = when (section) {
                                FrontendSection.LOCAL_LIBRARY -> InfinityColors.AuroraCyan
                                FrontendSection.ROMM_SERVER -> Color(0xFF38BDF8)
                                FrontendSection.RETRO_ACHIEVEMENTS -> InfinityColors.AuroraGold
                                FrontendSection.DOWNLOADS -> InfinityColors.AuroraLime
                                FrontendSection.SETTINGS -> InfinityColors.AuroraEmerald
                            }
                            val activeTabAccent = if (isTabSelected) accent else sectionSignatureColor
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
                                targetValue = if (isTabSelected) activeTabAccent else InfinityColors.HairlineBorder.copy(alpha = 0.75f),
                                animationSpec = ConsoleMotion.MicroColorSpec,
                                label = "topTabBorder"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (isTabSelected) activeTabAccent else sectionSignatureColor.copy(alpha = 0.82f),
                                animationSpec = ConsoleMotion.MicroColorSpec,
                                label = "topTabIconTint"
                            )
                            val tabScaleState = animateFloatAsState(
                                targetValue = if (isTabSelected) 1.04f else 1f,
                                animationSpec = ConsoleMotion.FocusSpring,
                                label = "topTabScale"
                            )
                            val iconPopState = animateFloatAsState(
                                targetValue = if (isTabSelected) 1.10f else 0.96f,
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
                                border = BorderStroke(if (isTabSelected) 1.6.dp else 1.dp, borderColor),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .testTag("hud_section_${section.name.lowercase()}")
                                    .graphicsLayer {
                                        val s = tabScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .drawBehind {
                                        if (isTabSelected) {
                                            drawRoundRect(
                                                color = activeTabAccent.copy(alpha = 0.22f),
                                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                                style = Stroke(width = 5.dp.toPx())
                                            )
                                        }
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
                                            isTabSelected && ultraCompact -> 9.dp
                                            isTabSelected && compact -> 11.dp
                                            isTabSelected -> 13.dp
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

                if (yHoldProgress <= 0.01f && !headerTitle.isNullOrBlank() && availableLeftWidth >= logoSize + 44.dp) {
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
                } else if (yHoldProgress <= 0.01f && headerTitle.isNullOrBlank() && availableLeftWidth >= logoSize + 76.dp) {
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
fun ButtonGlyphSymbolCanvas(
    symbol: PlayStationSymbol,
    color: Color,
    strokeWidthDp: Dp = 1.65.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = strokeWidthDp.toPx()
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        when (symbol) {
            PlayStationSymbol.CROSS -> {
                val inset = minDim * 0.25f
                drawLine(
                    color = color,
                    start = Offset(inset, inset),
                    end = Offset(w - inset, h - inset),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w - inset, inset),
                    end = Offset(inset, h - inset),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            PlayStationSymbol.CIRCLE -> {
                drawCircle(
                    color = color,
                    radius = minDim * 0.30f,
                    center = Offset(w / 2f, h / 2f),
                    style = stroke
                )
            }
            PlayStationSymbol.SQUARE -> {
                val inset = minDim * 0.24f
                drawRect(
                    color = color,
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    style = stroke
                )
            }
            PlayStationSymbol.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.73f)
                    lineTo(w * 0.22f, h * 0.73f)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
            }
        }
    }
}

@Composable
fun ButtonGlyphCap(
    key: String,
    style: ButtonGlyphStyle = LocalButtonGlyphStyle.current,
    generation: ButtonGlyphGeneration = if (style == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(style)
    },
    accent: Color = LocalAccentColor.current,
    highlighted: Boolean = false,
    capSize: Dp = 20.dp,
    compact: Boolean = false,
    contentTintOverride: Color? = null,
    containerColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val trimmed = key.trim()
    val spec = remember(trimmed, generation, accent, highlighted) {
        buttonGlyphVisualSpec(
            key = trimmed,
            generation = generation,
            fallbackAccent = accent,
            highlighted = highlighted
        )
    }
    val containerColor = containerColorOverride ?: spec.capContainerColor
    val borderColor = borderColorOverride ?: spec.capBorderColor
    val contentTint = contentTintOverride ?: spec.contentColor
    val strokeWidth = if (capSize >= 32.dp) 1.5.dp else 1.25.dp

    @Composable
    fun CapGlyphLabel(fontScale: Float = 0.54f) {
        val symbol = spec.psSymbol
        if (symbol != null) {
            val symbolStroke = (capSize.value * 0.088f).coerceIn(1.45f, 3.0f).dp
            ButtonGlyphSymbolCanvas(
                symbol = symbol,
                color = contentTint,
                strokeWidthDp = symbolStroke,
                modifier = Modifier
                    .fillMaxSize()
                    .padding((capSize.value * 0.10f).dp)
            )
        } else {
            val fontSp = (capSize.value * fontScale).coerceIn(9.0f, 22f).sp
            Text(
                text = trimmed,
                fontFamily = if (trimmed == "+" || trimmed == "-") InfinityMonoFont else InfinityDisplayFont,
                fontSize = fontSp,
                lineHeight = fontSp,
                fontWeight = FontWeight.Black,
                color = contentTint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    when {
        spec.capShape == ButtonGlyphCapShape.BEVEL_NES_FRAME && trimmed.length <= 2 -> {
            // Classic NES square pad frame with inset crimson round button
            val nesFrameSize = capSize * 1.04f
            Surface(
                shape = RoundedCornerShape((capSize.value * 0.18f).dp),
                color = containerColor,
                border = BorderStroke(1.1.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier.size(nesFrameSize)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(spec.secondarySurfaceColor ?: spec.accentColor)
                ) {
                    CapGlyphLabel(fontScale = 0.50f)
                }
            }
        }

        spec.capShape == ButtonGlyphCapShape.KIDNEY_HORIZONTAL && trimmed.length <= 2 -> {
            // GameCube horizontal curved kidney (Y button)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 999.dp,
                    topEnd = 999.dp,
                    bottomStart = (capSize.value * 0.34f).dp,
                    bottomEnd = (capSize.value * 0.34f).dp
                ),
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
                    .width(capSize * 1.32f)
                    .height(capSize * 0.86f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CapGlyphLabel(fontScale = 0.48f)
                }
            }
        }

        spec.capShape == ButtonGlyphCapShape.KIDNEY_VERTICAL && trimmed.length <= 2 -> {
            // GameCube vertical curved kidney (X button)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 999.dp,
                    bottomStart = 999.dp,
                    topEnd = (capSize.value * 0.34f).dp,
                    bottomEnd = (capSize.value * 0.34f).dp
                ),
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
                    .width(capSize * 0.88f)
                    .height(capSize * 1.18f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CapGlyphLabel(fontScale = 0.48f)
                }
            }
        }

        spec.isCircularCap && trimmed.length <= 2 -> {
            val isJewel = spec.capShape == ButtonGlyphCapShape.JEWEL_DOME
            val isFrosted = spec.capShape == ButtonGlyphCapShape.FROSTED_CIRCLE
            val hasConcaveRing = spec.capShape == ButtonGlyphCapShape.CIRCLE && spec.secondarySurfaceColor != null
            Surface(
                shape = CircleShape,
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier.size(capSize)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            if (isJewel) {
                                val radialTint = spec.secondarySurfaceColor ?: spec.accentColor.copy(alpha = 0.24f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(radialTint, Color.Transparent),
                                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                                        radius = size.minDimension * 0.5f
                                    )
                                )
                                spec.sheenHighlightColor?.let { sheen ->
                                    drawCircle(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(sheen, Color.Transparent),
                                            startY = 0f,
                                            endY = size.height * 0.48f
                                        ),
                                        radius = size.minDimension * 0.36f,
                                        center = Offset(size.width * 0.5f, size.height * 0.30f)
                                    )
                                }
                            } else if (isFrosted) {
                                drawCircle(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            spec.sheenHighlightColor ?: Color.White.copy(alpha = 0.20f),
                                            Color.Transparent,
                                            spec.secondarySurfaceColor ?: Color.White.copy(alpha = 0.08f)
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(size.width, size.height)
                                    )
                                )
                            } else if (hasConcaveRing) {
                                spec.secondarySurfaceColor?.let { dish ->
                                    drawCircle(
                                        color = dish,
                                        radius = size.minDimension * 0.34f,
                                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                                    )
                                }
                            }
                        }
                ) {
                    CapGlyphLabel()
                }
            }
        }

        else -> {
            Surface(
                shape = RoundedCornerShape(if (compact) 4.dp else 5.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 0.dp,
                modifier = modifier
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(
                        horizontal = if (compact) 5.dp else 6.dp,
                        vertical = if (compact) 1.5.dp else 2.dp
                    )
                ) {
                    val symbol = spec.psSymbol
                    if (symbol != null) {
                        ButtonGlyphSymbolCanvas(
                            symbol = symbol,
                            color = contentTint,
                            strokeWidthDp = if (compact) 1.45.dp else 1.65.dp,
                            modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                        )
                    } else {
                        Text(
                            text = trimmed,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = contentTint,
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

    val deduplicatedPlatforms = remember(visiblePlatforms) { visiblePlatforms.distinctBy { it.platform.id } }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(deduplicatedPlatforms, key = { "plat_${it.platform.id}" }) { item ->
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
    val platAccent = remember(platformAccentHex, accent) {
        DynamicPaletteExtractor.parseColorSafe(platformAccentHex, accent)
    }
    val focusProgressState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "cardFocusProgress"
    )

    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
    val model = remember(artPath) { artworkModel(artPath) }
    val cardShape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .drawBehind {
                val p = focusProgressState.value.coerceIn(0f, 1f)
                drawRect(color = lerp(InfinityColors.SurfaceObsidian, InfinityColors.SurfaceCard, p))
            }
            .drawWithContent {
                drawContent()
                val p = focusProgressState.value.coerceIn(0f, 1f)
                val outline = cardShape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    color = lerp(InfinityColors.BorderSubtle, accent, p),
                    style = Stroke(width = lerpFloat(1.dp.toPx(), 2.5.dp.toPx(), p))
                )
            }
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
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val coord = uiState.coordinator
    val l1r1Key = glyphs.bumpers
    val l2r2Key = glyphs.triggers
    val selectKey = glyphs.select
    val startKey = glyphs.start

    if (coord.activeTextEditId != null) {
        return listOf(
            ButtonPrompt("Enter", "Done", highlighted = true),
            ButtonPrompt(glyphs.back, "Close Keyboard")
        )
    }

    if (coord.launchFallback != null) {
        return listOf(
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Dismiss"),
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true)
        )
    }

    if (coord.activePageOptionsMenu != null) {
        return listOf(
            ButtonPrompt("D-Pad", "Choose"),
            ButtonPrompt(glyphs.back, "Close"),
            ButtonPrompt(glyphs.confirm, "Select", highlighted = true)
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
            ButtonPrompt(glyphs.leftBumper, "Hide"),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.back, "Close"),
            ButtonPrompt(glyphs.confirm, confirmLabel, highlighted = true)
        )
    }

    if (coord.isAppDrawerOpen && coord.appDrawerControllerFocused) {
        if (coord.appDrawerActionMenuPackage != null) {
            return listOf(
                ButtonPrompt(selectKey, "Close Drawer"),
                ButtonPrompt("D-Pad", "Choose"),
                ButtonPrompt(glyphs.back, "Back"),
                ButtonPrompt(glyphs.confirm, "Apply", highlighted = true)
            )
        }
        if (coord.pageSearchBarFocused) {
            return listOf(
                ButtonPrompt(selectKey, "Close"),
                ButtonPrompt("D-Pad ↓", "Apps"),
                ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
                ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true)
            )
        }
        return listOf(
            ButtonPrompt(selectKey, "Close"),
            ButtonPrompt(glyphs.search, "Search"),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.back, if (coord.appDrawerSearchQuery.isNotBlank()) "Clear" else "Close"),
            ButtonPrompt(
                glyphs.confirm,
                if (coord.appDrawerAssigningDockSlot != null) "Assign Slot" else "Launch",
                highlighted = true
            )
        )
    }

    val startPrompt = ButtonPrompt(
        startKey,
        if (coord.activeSection == FrontendSection.SETTINGS) "Library" else "Settings"
    )

    val basePrompts = when (coord.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val isAndroidOrCustomFolderOpen = coord.openedConsoleId == ANDROID_APPS_PLATFORM_ID ||
                parseCustomFolderId(coord.openedConsoleId) != null
            when {
                isAndroidOrCustomFolderOpen -> if (coord.pageSearchBarFocused) {
                    listOf(
                        ButtonPrompt(l2r2Key, "Pages"),
                        ButtonPrompt(selectKey, "Apps"),
                        ButtonPrompt("D-Pad ↓", "Back to Apps"),
                        startPrompt,
                        ButtonPrompt(glyphs.back, if (coord.androidAppSearchQuery.isNotBlank()) "Clear" else "Back"),
                        ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true)
                    )
                } else {
                    listOf(
                        ButtonPrompt(l1r1Key, "Folder"),
                        ButtonPrompt(l2r2Key, "Pages"),
                        ButtonPrompt(selectKey, "Apps"),
                        startPrompt,
                        ButtonPrompt(glyphs.search, "Search"),
                        ButtonPrompt(glyphs.favorite, "Favorite"),
                        ButtonPrompt(glyphs.back, "Back"),
                        ButtonPrompt(glyphs.confirm, "Open", highlighted = true)
                    )
                }
                coord.openedConsoleId == null -> buildList {
                    add(ButtonPrompt(l1r1Key, "Tier"))
                    add(ButtonPrompt(l2r2Key, "Pages"))
                    add(ButtonPrompt(selectKey, "Apps"))
                    add(startPrompt)
                    add(ButtonPrompt(glyphs.search, "Search"))
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    ButtonPrompt("D-Pad ↓", "Games"),
                    startPrompt,
                    ButtonPrompt(glyphs.back, if (coord.searchQuery.isNotBlank()) "Clear" else "Back"),
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true)
                )
                else -> listOf(
                    ButtonPrompt(l1r1Key, if (coord.openedConsoleId != null) "Folder" else "Group"),
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    startPrompt,
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.favorite, "Favorite"),
                    ButtonPrompt(glyphs.back, "Back"),
                    ButtonPrompt(glyphs.confirm, "Play", highlighted = true)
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
                        ButtonPrompt(l2r2Key, "Pages"),
                        ButtonPrompt(selectKey, "Apps"),
                        ButtonPrompt("D-Pad", if (isAuthStepper) "Step / Move" else "Navigate"),
                        startPrompt,
                        ButtonPrompt(
                            glyphs.confirm,
                            when {
                                isSignInRow -> "Connect"
                                isAuthStepper -> "Auth Mode"
                                else -> "Keyboard"
                            },
                            highlighted = true
                        )
                    )
                }
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    ButtonPrompt("D-Pad ↓", "Browse"),
                    startPrompt,
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear" else "Consoles"),
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true)
                )
                romm.openedPlatformId == null && romm.searchQuery.isBlank() -> listOf(
                    ButtonPrompt(l1r1Key, "Tier"),
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    startPrompt,
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.confirm, "Browse", highlighted = true)
                )
                else -> listOf(
                    ButtonPrompt(l1r1Key, "Console"),
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    startPrompt,
                    ButtonPrompt(glyphs.search, "Search"),
                    ButtonPrompt(glyphs.favorite, "Download"),
                    ButtonPrompt(glyphs.back, if (romm.searchQuery.isNotBlank()) "Clear Search" else "Consoles"),
                    ButtonPrompt(glyphs.confirm, "Play / Get", highlighted = true)
                )
            }
        }

        FrontendSection.RETRO_ACHIEVEMENTS -> {
            val ra = uiState.raState
            when {
                !ra.isLoggedIn -> listOf(
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    ButtonPrompt("D-Pad", "Navigate"),
                    startPrompt,
                    ButtonPrompt(
                        glyphs.confirm,
                        if (coord.raLoginFocusIndex >= 2) "Sign In" else "Keyboard",
                        highlighted = true
                    )
                )
                ra.selectedGameId != null -> listOf(
                    ButtonPrompt(l1r1Key, "Filter"),
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    startPrompt,
                    ButtonPrompt(glyphs.back, "Games"),
                    ButtonPrompt(glyphs.confirm, "Plan Next", highlighted = true)
                )
                coord.pageSearchBarFocused -> listOf(
                    ButtonPrompt(l2r2Key, "Pages"),
                    ButtonPrompt(selectKey, "Apps"),
                    ButtonPrompt("D-Pad ↓", "Games"),
                    startPrompt,
                    ButtonPrompt(glyphs.back, "Clear"),
                    ButtonPrompt(glyphs.confirm, "Keyboard", highlighted = true)
                )
                else -> buildList {
                    add(ButtonPrompt(l1r1Key, "Subtab"))
                    add(ButtonPrompt(l2r2Key, "Pages"))
                    add(ButtonPrompt(selectKey, "Apps"))
                    add(startPrompt)
                    add(ButtonPrompt(glyphs.search, "Search"))
                    if (ra.activeSubTab == RaSubTab.PLANNER) {
                        add(ButtonPrompt(glyphs.favorite, "Remove"))
                    } else if (ra.activeSubTab == RaSubTab.MY_GAMES) {
                        add(ButtonPrompt(glyphs.favorite, "Filter"))
                    }
                    if (ra.searchQuery.isNotBlank()) {
                        add(ButtonPrompt(glyphs.back, "Clear Search"))
                    }
                    add(ButtonPrompt(glyphs.confirm, "Open", highlighted = true))
                }
            }
        }

        FrontendSection.DOWNLOADS -> listOf(
            ButtonPrompt(l1r1Key, "Tab"),
            ButtonPrompt(l2r2Key, "Pages"),
            ButtonPrompt(selectKey, "Apps"),
            startPrompt,
            ButtonPrompt(glyphs.favorite, "Cancel / Clear"),
            ButtonPrompt(glyphs.confirm, "Launch / Retry", highlighted = true)
        )

        FrontendSection.SETTINGS -> buildList {
            val meta = coord.focusedSettingsItemMeta
            val isOptionsMenu = coord.selectedSettingsSubcategory != null
            val isCategoriesLevel = !coord.settingsDetailFocused && !isOptionsMenu
            val confirmText = when {
                isCategoriesLevel -> "Open Category"
                !isOptionsMenu -> "Open Menu"
                meta == null -> "Select"
                meta.kind == SettingsControlKind.TEXT_FIELD -> "Keyboard"
                meta.kind == SettingsControlKind.TOGGLE -> meta.confirmLabel ?: "Toggle"
                meta.kind == SettingsControlKind.STEPPER -> meta.confirmLabel ?: "Step"
                meta.opensSubpage -> meta.confirmLabel ?: "Open"
                else -> meta.confirmLabel ?: "Select"
            }
            if (isCategoriesLevel) {
                add(ButtonPrompt(l1r1Key, "Category"))
                add(ButtonPrompt("▶", "Subcategories"))
            } else if (!isOptionsMenu) {
                add(ButtonPrompt(l1r1Key, "Category"))
                add(ButtonPrompt("◀", "Categories"))
                add(ButtonPrompt("▶", "Open"))
            } else {
                if (coord.selectedSettingsSubcategory?.supportsScopeJump == true) {
                    add(ButtonPrompt(l1r1Key, "Filter"))
                }
                if (meta?.kind == SettingsControlKind.STEPPER) {
                    add(ButtonPrompt("◀/▶", "Adjust"))
                }
            }
            add(ButtonPrompt(l2r2Key, "Pages"))
            add(ButtonPrompt(selectKey, "Apps"))
            add(startPrompt)
            if (isOptionsMenu) {
                if (coord.selectedSettingsSubcategory == SettingsSubcategory.MANAGE_ALL_EMULATORS ||
                    coord.selectedSettingsSubcategory == SettingsSubcategory.PLATFORM_FOLDERS ||
                    coord.selectedSettingsSubcategory == SettingsSubcategory.DIAGNOSTICS_LOGS
                ) {
                    add(ButtonPrompt(glyphs.search, "Search"))
                }
                meta?.secondaryLabel?.let { add(ButtonPrompt(glyphs.favorite, it)) }
                add(ButtonPrompt(glyphs.back, "Subcategories"))
            } else if (!isCategoriesLevel) {
                add(ButtonPrompt(glyphs.back, "Categories"))
            }
            add(ButtonPrompt(glyphs.confirm, confirmText, highlighted = true))
        }
    }

    return if (uiState.isDualSimulatedOrActive) {
        basePrompts + ButtonPrompt("Hold ${glyphs.search}", "Swap Screens")
    } else {
        basePrompts
    }
}

internal fun partitionAndOrderBottomPrompts(
    prompts: List<ButtonPrompt>,
    glyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    glyphGeneration: ButtonGlyphGeneration = ButtonGlyphGeneration.defaultFor(glyphStyle)
): Pair<List<ButtonPrompt>, List<ButtonPrompt>> {
    fun leftRank(key: String): Int? {
        return when (resolveButtonGlyphRole(key, glyphGeneration)) {
            ButtonGlyphRole.BUMPER -> 0
            ButtonGlyphRole.TRIGGER -> 2
            ButtonGlyphRole.SELECT -> 4
            else -> null
        }
    }

    fun rightRank(key: String): Int? {
        val normalized = key.trim()
        val directRank = when (resolveButtonGlyphRole(normalized, glyphGeneration)) {
            ButtonGlyphRole.START -> 0
            ButtonGlyphRole.SEARCH -> 2
            ButtonGlyphRole.FAVORITE -> 4
            ButtonGlyphRole.BACK -> 6
            ButtonGlyphRole.CONFIRM -> 8
            else -> null
        }
        if (directRank != null) return directRank
        if (normalized.startsWith("Hold ", ignoreCase = true)) {
            val base = normalized.removePrefix("Hold ").removePrefix("hold ").trim()
            val baseRank = when (resolveButtonGlyphRole(base, glyphGeneration)) {
                ButtonGlyphRole.START -> 1
                ButtonGlyphRole.SEARCH -> 3
                ButtonGlyphRole.FAVORITE -> 5
                ButtonGlyphRole.BACK -> 7
                ButtonGlyphRole.CONFIRM -> 9
                else -> null
            }
            if (baseRank != null) return baseRank
        }
        return if (normalized.equals("Enter", ignoreCase = true)) 10 else null
    }

    val leftIndexed = mutableListOf<Triple<Int, Int, ButtonPrompt>>()
    val rightIndexed = mutableListOf<Triple<Int, Int, ButtonPrompt>>()

    prompts.forEachIndexed { originalIndex, prompt ->
        val rRank = rightRank(prompt.key)
        if (rRank != null) {
            rightIndexed.add(Triple(rRank, originalIndex, prompt))
        } else {
            val lRank = leftRank(prompt.key) ?: 7
            leftIndexed.add(Triple(lRank, originalIndex, prompt))
        }
    }

    val leftOrdered = leftIndexed
        .sortedWith(compareBy<Triple<Int, Int, ButtonPrompt>> { it.first }.thenBy { it.second })
        .map { it.third }
    val rightOrdered = rightIndexed
        .sortedWith(compareBy<Triple<Int, Int, ButtonPrompt>> { it.first }.thenBy { it.second })
        .map { it.third }
    return leftOrdered to rightOrdered
}

@Composable
fun ButtonPromptBar(
    prompts: List<ButtonPrompt>,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val glyphStyle = LocalButtonGlyphStyle.current
    val glyphGeneration = LocalButtonGlyphGeneration.current
    val metrics = LocalThorDisplayMetrics.current
    val (leftPrompts, rightPrompts) = remember(prompts, glyphStyle, glyphGeneration) {
        partitionAndOrderBottomPrompts(prompts, glyphStyle, glyphGeneration)
    }
    val orderedPrompts = remember(leftPrompts, rightPrompts) {
        leftPrompts + rightPrompts
    }

    Column(
        modifier = modifier
            .testTag("button_prompt_bar")
            .clearAndSetSemantics {
                contentDescription = orderedPrompts.joinToString(", ") { "${it.key}: ${it.label}" }
            }
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        InfinityColors.ObsidianContainer.copy(alpha = 0.90f),
                        InfinityColors.ObsidianBase.copy(alpha = 0.96f)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            InfinityColors.HairlineBorder.copy(alpha = 0.45f),
                            accent.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.72f),
                            accent.copy(alpha = 0.65f),
                            InfinityColors.HairlineBorder.copy(alpha = 0.45f)
                        )
                    )
                )
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (metrics.isCompactHeight) 4.dp else 6.dp)
        ) {
            val minRowWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = minRowWidth),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftPrompts.forEach { prompt ->
                        GlyphHint(
                            key = prompt.key,
                            label = prompt.label,
                            highlighted = prompt.highlighted,
                            accent = accent,
                            glyphStyle = glyphStyle,
                            glyphGeneration = glyphGeneration
                        )
                    }
                }
                if (leftPrompts.isNotEmpty() && rightPrompts.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightPrompts.forEach { prompt ->
                        GlyphHint(
                            key = prompt.key,
                            label = prompt.label,
                            highlighted = prompt.highlighted,
                            accent = accent,
                            glyphStyle = glyphStyle,
                            glyphGeneration = glyphGeneration
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ButtonPromptBar(
    glyphStyle: ButtonGlyphStyle,
    isDualScreen: Boolean,
    modifier: Modifier = Modifier,
    glyphGeneration: ButtonGlyphGeneration = if (glyphStyle == LocalButtonGlyphStyle.current) {
        LocalButtonGlyphGeneration.current
    } else {
        ButtonGlyphGeneration.defaultFor(glyphStyle)
    }
) {
    val glyphs = buttonGlyphsFor(glyphGeneration)
    ButtonPromptBar(
        prompts = listOf(
            ButtonPrompt(glyphs.bumpers, "System"),
            ButtonPrompt(glyphs.triggers, "Pages"),
            ButtonPrompt(glyphs.select, if (isDualScreen) "Swap" else "Apps"),
            ButtonPrompt(glyphs.start, "Settings"),
            ButtonPrompt(glyphs.search, "Search"),
            ButtonPrompt(glyphs.favorite, "Favorite"),
            ButtonPrompt(glyphs.back, "Back"),
            ButtonPrompt(glyphs.confirm, "Play", highlighted = true)
        ),
        modifier = modifier
    )
}

@Composable
private fun GlyphHint(
    key: String,
    label: String,
    highlighted: Boolean,
    accent: Color,
    glyphStyle: ButtonGlyphStyle,
    glyphGeneration: ButtonGlyphGeneration
) {
    val trimmedKey = key.trim()
    val isHoldPrompt = trimmedKey.startsWith("Hold ", ignoreCase = true)
    val baseKey = if (isHoldPrompt) trimmedKey.drop(5).trim() else trimmedKey
    val role = resolveButtonGlyphRole(baseKey, glyphGeneration)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isHoldPrompt && role != ButtonGlyphRole.OTHER) {
            val holdBorderColor = (if (highlighted) accent else InfinityColors.TextSecondary).copy(alpha = 0.45f)
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = InfinityColors.SurfaceCard,
                border = BorderStroke(1.dp, holdBorderColor)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 5.dp, end = 3.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "Hold",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (highlighted) accent else InfinityColors.TextSecondary
                    )
                    ButtonGlyphCap(
                        key = baseKey,
                        style = glyphStyle,
                        generation = glyphGeneration,
                        accent = accent,
                        highlighted = highlighted,
                        capSize = 16.dp,
                        compact = true
                    )
                }
            }
        } else if (role != ButtonGlyphRole.OTHER) {
            ButtonGlyphCap(
                key = trimmedKey,
                style = glyphStyle,
                generation = glyphGeneration,
                accent = accent,
                highlighted = highlighted,
                capSize = 18.dp,
                compact = true
            )
        } else {
            val navKeyColor = if (highlighted) accent else InfinityColors.TextSecondary
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = InfinityColors.SurfaceCard,
                border = BorderStroke(1.dp, navKeyColor.copy(alpha = 0.55f))
            ) {
                Text(
                    text = trimmedKey,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = navKeyColor,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InfinityColors.TextSecondary,
            maxLines = 1,
            softWrap = false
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
    accentOverride: Color? = null,
    cornerSecondaryColor: Color = InfinityColors.AuroraMagenta,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = remember(console.accentHex, accent, accentOverride) {
        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    }
    val glowAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "consoleGlowAlpha"
    )

    val cardRadius = 20.dp
    val cardShape = RoundedCornerShape(cardRadius)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                val glowAlpha = glowAlphaState.value.coerceIn(0f, 1f)
                if (glowAlpha > 0.01f) {
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    // Cyan-to-magenta outer neon aurora bloom + crisp dual-tone halo
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                platColor.copy(alpha = 0.28f * glowAlpha),
                                InfinityColors.AuroraViolet.copy(alpha = 0.24f * glowAlpha),
                                cornerSecondaryColor.copy(alpha = 0.28f * glowAlpha)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 12.dp.toPx())
                    )
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                platColor.copy(alpha = 0.52f * glowAlpha),
                                cornerSecondaryColor.copy(alpha = 0.48f * glowAlpha)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = 5.dp.toPx())
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
                .drawBehind {
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceFocusedTop, p),
                                lerp(InfinityColors.GlassSurfaceBottom, InfinityColors.GlassSurfaceFocusedBottom, p)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
                .drawWithContent {
                    drawContent()
                    val p = glowAlphaState.value.coerceIn(0f, 1f)
                    val cr = CornerRadius(cardRadius.toPx(), cardRadius.toPx())
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                lerp(InfinityColors.GlassRimHighlight, platColor, p),
                                lerp(InfinityColors.HairlineBorder, InfinityColors.AuroraViolet, p * 0.85f),
                                lerp(InfinityColors.HairlineBorder, cornerSecondaryColor, p)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = lerpFloat(1.3.dp.toPx(), 2.4.dp.toPx(), p))
                    )
                    if (p > 0.05f) {
                        // Top & bottom specular glass highlight flares
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.65f * p),
                                    platColor.copy(alpha = 0.85f * p),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.14f, 1.5.dp.toPx()),
                            end = Offset(size.width * 0.86f, 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cornerSecondaryColor.copy(alpha = 0.85f * p),
                                    Color.White.copy(alpha = 0.55f * p),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.18f, size.height - 1.5.dp.toPx()),
                            end = Offset(size.width * 0.82f, size.height - 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                .then(
                    if (isSelected) {
                        Modifier.neonCornerBrackets(
                            color = platColor,
                            secondaryColor = cornerSecondaryColor,
                            strokeDp = 2.3.dp,
                            bracketLengthDp = 15.dp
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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                platColor.copy(alpha = if (isSelected) 0.24f else 0.10f),
                                InfinityColors.GlassSurfaceTop.copy(alpha = 0.86f),
                                InfinityColors.GlassSurfaceBottom.copy(alpha = 0.94f)
                            )
                        )
                    )
            ) {
                val tightCard = compact || maxWidth < 126.dp
                val pad = if (tightCard) 7.dp else 10.dp
                val innerChamberShape = RoundedCornerShape(if (tightCard) 11.dp else 14.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Recessed Inner Rounded Glass Chamber around the 3D-lit Hardware Silhouette
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(innerChamberShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        InfinityColors.GlassInnerChamberTop,
                                        InfinityColors.GlassInnerChamberBottom
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        platColor.copy(alpha = if (isSelected) 0.45f else 0.22f),
                                        cornerSecondaryColor.copy(alpha = if (isSelected) 0.35f else 0.14f)
                                    )
                                ),
                                shape = innerChamberShape
                            )
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            platColor.copy(alpha = if (isSelected) 0.42f else 0.20f),
                                            cornerSecondaryColor.copy(alpha = if (isSelected) 0.20f else 0.08f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        radius = size.minDimension * 0.58f
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                    radius = size.minDimension * 0.58f
                                )
                            }
                            .padding(
                                horizontal = if (tightCard) 5.dp else 9.dp,
                                vertical = if (tightCard) 4.dp else 6.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ConsoleSilhouette(
                            consoleId = console.silhouetteId,
                            accentColor = platColor,
                            isFocused = isSelected,
                            kind = console.kind,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom Footer: Glowing stadium shortName pill paired with game count underneath the inner chamber
                    val compactCount = when (console.kind) {
                        ConsoleTileKind.ALL_GAMES_FOLDER,
                        ConsoleTileKind.FAVORITES_FOLDER,
                        ConsoleTileKind.RECENT_FOLDER,
                        ConsoleTileKind.COLLECTIONS_FOLDER,
                        ConsoleTileKind.CONSOLES_FOLDER,
                        ConsoleTileKind.CONSOLE_CATEGORY,
                        ConsoleTileKind.CUSTOM_FOLDER -> if (tightCard) "${console.gameCount}" else (console.subtitle ?: "${console.gameCount}")
                        ConsoleTileKind.ANDROID_GAMES,
                        ConsoleTileKind.ROM_PLATFORM -> if (tightCard) {
                            "${console.gameCount}"
                        } else {
                            console.subtitle ?: "${console.gameCount} ${if (console.gameCount == 1) "game" else "games"}"
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (tightCard) 4.dp else 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (tightCard) 4.dp else 6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = platColor.copy(alpha = if (isSelected) 0.34f else 0.22f),
                            border = BorderStroke(
                                width = 1.15.dp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isSelected) 0.65f else 0.32f),
                                        platColor.copy(alpha = if (isSelected) 0.90f else 0.55f)
                                    )
                                )
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = console.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                fontWeight = FontWeight.ExtraBold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = if (tightCard) 6.dp else 9.dp,
                                    vertical = 2.dp
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InfinityColors.ObsidianBase.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
                        ) {
                            Text(
                                text = compactCount,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = if (console.gameCount > 0) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = if (tightCard) 5.dp else 7.dp,
                                    vertical = 2.dp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatConsoleCaptionSubtitle(console: ConsoleTileInfo): String = when (console.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> console.manufacturer.ifBlank { "Complete Library" }
    ConsoleTileKind.FAVORITES_FOLDER -> "Favorites"
    ConsoleTileKind.RECENT_FOLDER -> "Recently Played"
    ConsoleTileKind.COLLECTIONS_FOLDER -> "Collections"
    ConsoleTileKind.CONSOLES_FOLDER -> "All Systems"
    ConsoleTileKind.CONSOLE_CATEGORY -> console.manufacturer.ifBlank { "System Group" }
    ConsoleTileKind.ANDROID_GAMES -> "Android"
    ConsoleTileKind.CUSTOM_FOLDER -> "Custom Folder"
    ConsoleTileKind.ROM_PLATFORM -> if (console.releaseYear > 0 && console.manufacturer.isNotBlank()) {
        "${console.manufacturer} • ${console.releaseYear}"
    } else if (console.releaseYear > 0) {
        console.releaseYear.toString()
    } else {
        console.manufacturer.ifBlank { "Retro System" }
    }
}

@Composable
fun ConsoleCardCaption(
    console: ConsoleTileInfo,
    isFocused: Boolean,
    compact: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val platColor = remember(console.accentHex, accent, accentOverride) {
        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(console.accentHex, accent)
    }
    val titleSize = if (compact) 14.5.sp else 17.5.sp
    val sublineSize = if (compact) 11.sp else 12.sp
    val sublineText = remember(console.kind, console.manufacturer, console.releaseYear) {
        formatConsoleCaptionSubtitle(console)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        Text(
            text = console.displayName,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = titleSize,
                lineHeight = titleSize * 1.12f,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.25).sp,
                shadow = Shadow(
                    color = InfinityColors.OledBlack.copy(alpha = 0.94f),
                    offset = Offset(0f, 2f),
                    blurRadius = 8f
                )
            ),
            color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary.copy(alpha = 0.90f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .width(if (isFocused) 28.dp else 18.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(
                    if (isFocused) platColor.copy(alpha = 0.92f)
                    else InfinityColors.HairlineBorder.copy(alpha = 0.85f)
                )
        )

        Text(
            text = sublineText,
            fontFamily = InfinityMonoFont,
            fontSize = sublineSize,
            lineHeight = sublineSize * 1.18f,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
            letterSpacing = 0.45.sp,
            color = if (isFocused) platColor.copy(alpha = 0.95f) else InfinityColors.TextSecondary.copy(alpha = 0.80f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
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

