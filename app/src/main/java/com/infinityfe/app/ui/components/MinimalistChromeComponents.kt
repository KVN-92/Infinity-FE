package com.infinityfe.app.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.display.CompanionHardwareTelemetry
import com.infinityfe.app.display.CompanionTelemetryMask
import com.infinityfe.app.display.DeviceTelemetryMonitor
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalDeviceTelemetryMonitor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop

/**
 * Total items in the left slide-out page drawer:
 * indices 0..4 = FrontendSection.entries, index 5 = All Apps, index 6 = Controller Map.
 */
const val LEFT_DRAWER_ALL_APPS_INDEX: Int = 5
const val LEFT_DRAWER_SHORTCUT_MAP_INDEX: Int = 6
const val LEFT_DRAWER_TOTAL_ITEMS: Int = 7

fun pageDrawerSectionForIndex(index: Int): FrontendSection? =
    FrontendSection.entries.getOrNull(index)

fun pageDrawerIconFor(section: FrontendSection): ImageVector = when (section) {
    FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
    FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
    FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
    FrontendSection.DOWNLOADS -> Icons.Rounded.Downloading
    FrontendSection.SETTINGS -> Icons.Rounded.Settings
}

fun pageDrawerSubtitleFor(section: FrontendSection): String = when (section) {
    FrontendSection.LOCAL_LIBRARY -> "Consoles, ROMs & collections"
    FrontendSection.ROMM_SERVER -> "Browse & download from server"
    FrontendSection.RETRO_ACHIEVEMENTS -> "Achievements & mastery"
    FrontendSection.DOWNLOADS -> "Active transfers & artwork queue"
    FrontendSection.SETTINGS -> "Display, emulators & controls"
}

/**
 * Full-bleed dreamy blurred & darkened artwork backdrop for games, falling back smoothly to a
 * soft glowing ambient color wash when browsing consoles or empty lists.
 * Uses pre-blurred low-resolution cached Coil bitmaps so idle frames stay 0 FPS & thermal-safe.
 */
@Composable
fun LivingFullBleedArtworkBackdrop(
    artworkPath: String?,
    accent: Color = LocalAccentColor.current,
    modifier: Modifier = Modifier,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    darkenAlpha: Float = 0.66f,
    customArtworkModel: Any? = null
) {
    val context = LocalContext.current
    val blurredRequest = remember(context, artworkPath, customArtworkModel) {
        when {
            customArtworkModel is coil.request.ImageRequest -> customArtworkModel
            customArtworkModel != null -> coil.request.ImageRequest.Builder(context)
                .data(customArtworkModel)
                .size(64, 64)
                .allowHardware(false)
                .transformations(FastBoxBlurTransformation(radius = 4, passes = 2))
                .crossfade(220)
                .build()
            !artworkPath.isNullOrBlank() -> blurredAmbientBackdropRequest(
                context = context,
                pathOrUri = artworkPath,
                crossfadeMs = 220
            )
            else -> null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent = accent, secondaryAccent = secondaryAccent)
    ) {
        AnimatedContent(
            targetState = blurredRequest,
            transitionSpec = {
                fadeIn(animationSpec = tween(320)) togetherWith fadeOut(animationSpec = tween(260))
            },
            modifier = Modifier.fillMaxSize(),
            label = "livingGameArtBackdrop"
        ) { req ->
            if (req != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = req,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Subtle zoom eliminates edge bleed after box blur
                                scaleX = 1.08f
                                scaleY = 1.08f
                            }
                    )
                    // Silky darkened cinema veil blended with dual radial color pools
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            InfinityColors.ObsidianBase.copy(alpha = (darkenAlpha - 0.10f).coerceIn(0.42f, 0.84f)),
                                            InfinityColors.ObsidianBase.copy(alpha = darkenAlpha.coerceIn(0.52f, 0.86f)),
                                            InfinityColors.OledBlack.copy(alpha = (darkenAlpha + 0.14f).coerceIn(0.66f, 0.94f))
                                        )
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.21f),
                                            accent.copy(alpha = 0.07f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.36f, size.height * 0.28f),
                                        radius = maxDim * 0.78f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            secondaryAccent.copy(alpha = 0.16f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.82f, size.height * 0.78f),
                                        radius = maxDim * 0.68f
                                    )
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            InfinityColors.OledBlack.copy(alpha = 0.42f)
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                                        radius = maxDim * 0.82f
                                    )
                                )
                            }
                    )
                }
            } else {
                Spacer(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/**
 * Tiny frosted smoked-glass circle button with crisp white icon and whisper-thin top-lit rim.
 * Used for top-left floating Search, View, and Sort controls on Local Library & RomM.
 */
@Composable
fun FloatingCornerCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accent: Color = LocalAccentColor.current,
    size: Dp = 32.dp,
    iconSize: Dp = 16.dp,
    testTag: String? = null
) {
    val bgTop = if (active) lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.22f) else InfinityColors.GlassSurfaceTop
    val bgBot = if (active) lerp(InfinityColors.GlassSurfaceFocusedBottom, accent, 0.12f) else InfinityColors.GlassSurfaceBottom
    val borderBrush = if (active) {
        Brush.verticalGradient(listOf(accent.copy(alpha = 0.90f), accent.copy(alpha = 0.45f)))
    } else {
        Brush.verticalGradient(listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim))
    }
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(width = if (active) 1.25.dp else 0.8.dp, brush = borderBrush),
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(size)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBot)))
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) accent else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Sleek smoked-glass pill holding console/folder name + subtle game count badge (e.g. `PS2 · 42`).
 */
@Composable
fun FloatingConsoleTitlePill(
    title: String,
    subtitle: String? = null,
    accent: Color = LocalAccentColor.current,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 0.8.dp,
            brush = Brush.verticalGradient(listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim))
        ),
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(InfinityColors.GlassSurfaceTop, InfinityColors.GlassSurfaceBottom)
                )
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .focusProperties { canFocus = false }
                        .clickable {
                            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
                            onClick()
                        }
                } else Modifier
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = 11.sp
                    ),
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.Medium,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Invisible 24dp left-edge horizontal drag zone that glides open the Left Slide-Out Page Drawer
 * on touch with zero permanent chrome cluttering the viewport.
 */
@Composable
fun LeftEdgeDrawerSwipeZone(
    enabled: Boolean,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(24.dp)
            .systemGestureExclusion()
            .testTag("left_edge_drawer_swipe_zone")
            .pointerInput(enabled) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onDragEnd = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onDragCancel = {
                        accumulatedDrag = 0f
                        triggered = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragAmount > 0f && !triggered) {
                            accumulatedDrag += dragAmount
                            if (accumulatedDrag >= 36f) {
                                triggered = true
                                change.consume()
                                InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
                                onOpenDrawer()
                            }
                        }
                    }
                )
            }
    )
}

/**
 * Applies subtle blur behind the left slide-out drawer on API 31+ (Android 12+) with graceful
 * zero-cost pass-through on Android 10–11 where the dimmed obsidian veil carries the separation.
 */
fun Modifier.drawerBackdropBlur(active: Boolean): Modifier {
    if (!active || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return this.blur(radius = 12.dp)
}

/**
 * Full-height edge-anchored deep smoked-glass Left Slide-Out Page Drawer (~1/3 screen width).
 * - Top crest: minimal ∞ symbol + `INFINITY FE`
 * - Middle: 5 core pages (`Local Library`, `RomM Server`, `RetroAchievements`, `Downloads`, `Settings`)
 *   with soft glowing glass pill + thin left accent bar on the highlighted/active page
 * - Single-Screen live telemetry strip above divider (polled strictly while drawer is open)
 * - Bottom: hairline divider + `All Apps` entry
 */
@Composable
fun LeftSlideOutPageDrawerOverlay(
    visible: Boolean,
    activeSection: FrontendSection,
    focusedIndex: Int,
    activeActivityCount: Int,
    isDualScreenActive: Boolean,
    isControllerMode: Boolean,
    onSelectSection: (FrontendSection) -> Unit,
    onOpenAllApps: () -> Unit,
    onFocusIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    pageBadgeCounts: Map<FrontendSection, String> = emptyMap(),
    onOpenShortcutMap: () -> Unit = {},
    onOpenPageActions: (() -> Unit)? = null,
    continuePlayingGame: com.infinityfe.app.data.db.GameEntity? = null,
    onActivateContinuePlaying: (() -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val metrics = LocalThorDisplayMetrics.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(170)),
        exit = fadeOut(animationSpec = tween(140)),
        modifier = modifier.fillMaxSize()
    ) {
        BackHandler(enabled = visible) {
            onDismiss()
        }
        val openedAtMs = remember(visible) { System.nanoTime() / 1_000_000L }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("left_page_drawer_overlay")
        ) {
            val drawerWidth = (maxWidth * 0.34f).coerceIn(248.dp, 328.dp)

            var scrimSwipeDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.64f))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { scrimSwipeDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount < 0f) {
                                    scrimSwipeDrag += -dragAmount
                                    if (scrimSwipeDrag >= 36f) {
                                        scrimSwipeDrag = 0f
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val elapsedMs = (System.nanoTime() / 1_000_000L) - openedAtMs
                        if (elapsedMs >= 260L) {
                            onDismiss()
                        }
                    }
            )

            var sheetSwipeDrag by remember { mutableFloatStateOf(0f) }
            val bladeInset = if (metrics.isCompactHeight) 8.dp else 10.dp
            val bladeShape = RoundedCornerShape(18.dp)
            Surface(
                shape = bladeShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            lerp(InfinityColors.HairlineTopRim, accent, 0.35f),
                            InfinityColors.HairlineBottomRim
                        )
                    )
                ),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = bladeInset, top = bladeInset, bottom = bladeInset)
                    .fillMaxHeight()
                    .width(drawerWidth)
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
                            initialOffsetX = { -it - 24 }
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = tween(150),
                            targetOffsetX = { -it - 24 }
                        )
                    )
                    .testTag("left_page_drawer_sheet")
                    .clip(bladeShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(InfinityColors.DrawerSheetTop, accent, 0.06f),
                                InfinityColors.DrawerSheetBottom
                            )
                        )
                    )
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { sheetSwipeDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount < 0f) {
                                    sheetSwipeDrag += -dragAmount
                                    if (sheetSwipeDrag >= 36f) {
                                        sheetSwipeDrag = 0f
                                        onDismiss()
                                    }
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (metrics.isCompactDisplay) 10.dp else 12.dp,
                            vertical = if (metrics.isCompactHeight) 10.dp else 13.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 5.dp else 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("left_drawer_brand_header")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InfinityBrandMark(
                                    width = 30.dp,
                                    height = 15.dp,
                                    accent = accent,
                                    showAmbientHalo = true,
                                    contentDescriptionText = "Infinity"
                                )
                                Text(
                                    text = "INFINITY FE",
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.1.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = InfinityColors.TextPrimary
                                )
                            }
                            if (onOpenPageActions != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = lerp(InfinityColors.GlassSurfaceTop, accent, 0.14f),
                                    border = BorderStroke(0.85.dp, accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .focusProperties { canFocus = false }
                                        .clickable {
                                            InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                                            onDismiss()
                                            onOpenPageActions()
                                        }
                                        .testTag("left_drawer_page_actions_pill")
                                ) {
                                    Text(
                                        text = "Options",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = InfinityColors.HairlineBorder,
                            thickness = 0.75.dp
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 4.dp else 5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (continuePlayingGame != null && onActivateContinuePlaying != null) {
                                LeftDrawerContinuePlayingCard(
                                    game = continuePlayingGame,
                                    isFocused = isControllerMode && focusedIndex == -1,
                                    accent = accent,
                                    compact = metrics.isCompactHeight,
                                    onClick = {
                                        onFocusIndex(-1)
                                        onActivateContinuePlaying()
                                    }
                                )
                            }

                            FrontendSection.entries.forEachIndexed { idx, section ->
                                val isCurrentPage = section == activeSection
                                val isRowFocused = isControllerMode && focusedIndex == idx
                                val dynamicBadge = pageBadgeCounts[section]
                                    ?: if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                        "$activeActivityCount"
                                    } else null
                                LeftDrawerSteamPageCard(
                                    section = section,
                                    subtitle = pageDrawerSubtitleFor(section),
                                    badgeText = dynamicBadge,
                                    isActivePage = isCurrentPage,
                                    isFocused = isRowFocused,
                                    accent = accent,
                                    compact = metrics.isCompactHeight,
                                    onClick = {
                                        onFocusIndex(idx)
                                        onSelectSection(section)
                                    },
                                    testTag = "left_drawer_item_${section.name.lowercase()}"
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isDualScreenActive) {
                            DrawerSingleScreenTelemetryStrip(
                                accent = accent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider(
                            color = InfinityColors.HairlineBorder,
                            thickness = 0.75.dp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LeftDrawerQuickToolTile(
                                icon = Icons.Rounded.Apps,
                                label = "All Apps",
                                badgeText = null,
                                isFocused = isControllerMode && focusedIndex == LEFT_DRAWER_ALL_APPS_INDEX,
                                accent = accent,
                                onClick = {
                                    onFocusIndex(LEFT_DRAWER_ALL_APPS_INDEX)
                                    onOpenAllApps()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "left_drawer_item_all_apps"
                            )
                            LeftDrawerQuickToolTile(
                                icon = Icons.Rounded.Gamepad,
                                label = "Controls Map",
                                badgeText = null,
                                isFocused = isControllerMode && focusedIndex == LEFT_DRAWER_SHORTCUT_MAP_INDEX,
                                accent = accent,
                                onClick = {
                                    onFocusIndex(LEFT_DRAWER_SHORTCUT_MAP_INDEX)
                                    onDismiss()
                                    onOpenShortcutMap()
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "left_drawer_item_shortcut_map"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeftDrawerContinuePlayingCard(
    game: com.infinityfe.app.data.db.GameEntity,
    isFocused: Boolean,
    accent: Color,
    compact: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(10.dp)
    val art = game.coverArtPath ?: game.screenshotPath
    val req = remember(context, art) { artworkImageRequest(context, art, 120, 120) }
    Surface(
        shape = shape,
        color = if (isFocused) {
            InfinityColors.GlassSurfaceFocusedTop
        } else {
            InfinityColors.GlassSurfaceTop.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (isFocused) 1.75.dp else 0.8.dp,
            color = if (isFocused) accent else InfinityColors.HairlineTopRim
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .testTag("left_drawer_continue_playing")
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 6.dp else 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compact) 32.dp else 36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(InfinityColors.ObsidianElevated)
            ) {
                if (req != null) {
                    AsyncImage(
                        model = req,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = InfinityColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Continue playing",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = InfinityColors.TextSecondary,
                    maxLines = 1
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LeftDrawerSteamPageCard(
    section: FrontendSection,
    subtitle: String,
    badgeText: String?,
    isActivePage: Boolean,
    isFocused: Boolean,
    @Suppress("UNUSED_PARAMETER") accent: Color,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val sectionAccent = InfinityColors.sectionSignatureColor(section)
    val sectionSecondary = InfinityColors.sectionSecondaryColor(section)
    val highlighted = isFocused || isActivePage
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.018f else 1.0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "drawerCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, sectionAccent, 0.20f)
            isActivePage -> lerp(InfinityColors.GlassSurfaceTop, sectionAccent, 0.14f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "drawerCardBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            isFocused -> 22.dp
            isActivePage -> 16.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "drawerActiveBarHeight"
    )
    val shape = RoundedCornerShape(12.dp)

    Surface(
        shape = shape,
        color = bgColor,
        border = when {
            isFocused -> BorderStroke(
                width = 1.75.dp,
                brush = Brush.linearGradient(listOf(sectionAccent, sectionSecondary))
            )
            isActivePage -> BorderStroke(
                width = 1.05.dp,
                brush = Brush.linearGradient(
                    listOf(sectionAccent.copy(alpha = 0.70f), sectionSecondary.copy(alpha = 0.45f))
                )
            )
            else -> null
        },
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .testTag(testTag)
            .semantics {
                role = Role.Tab
                selected = isActivePage
                contentDescription = section.label
            }
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 7.dp else 9.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (highlighted) {
                            Brush.verticalGradient(listOf(sectionAccent, sectionSecondary))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (compact) 28.dp else 30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (highlighted) sectionAccent.copy(alpha = 0.22f)
                        else sectionAccent.copy(alpha = 0.11f)
                    )
            ) {
                Icon(
                    imageVector = pageDrawerIconFor(section),
                    contentDescription = null,
                    tint = if (isFocused) InfinityColors.TextPrimary else sectionAccent,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = InfinityColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = sectionAccent.copy(alpha = if (highlighted) 0.24f else 0.14f),
                    border = BorderStroke(
                        width = 0.85.dp,
                        color = sectionAccent.copy(alpha = if (highlighted) 0.78f else 0.42f)
                    )
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.Bold,
                        color = if (highlighted) InfinityColors.TextPrimary else sectionAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LeftDrawerQuickToolTile(
    icon: ImageVector,
    label: String,
    badgeText: String?,
    isFocused: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = if (isFocused) {
            lerp(InfinityColors.GlassSurfaceFocusedTop, accent, 0.22f)
        } else {
            InfinityColors.GlassSurfaceTop.copy(alpha = 0.56f)
        },
        border = BorderStroke(
            width = if (isFocused) 1.4.dp else 0.8.dp,
            color = if (isFocused) accent.copy(alpha = 0.92f) else InfinityColors.HairlineBorder
        ),
        modifier = modifier
            .clip(shape)
            .testTag(testTag)
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isFocused) accent else InfinityColors.TextSecondary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!badgeText.isNullOrBlank()) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    fontFamily = InfinityMonoFont,
                    color = accent
                )
            }
        }
    }
}

/**
 * Compact live hardware telemetry strip shown inside the Left Slide-Out Drawer in Single-Screen
 * mode only. Starts polling when the drawer opens and stops immediately when closed.
 */
@Composable
private fun DrawerSingleScreenTelemetryStrip(
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sharedMonitor = LocalDeviceTelemetryMonitor.current
    val monitor = remember(sharedMonitor, context) {
        sharedMonitor ?: DeviceTelemetryMonitor(context.applicationContext)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var sample by remember { mutableStateOf(CompanionHardwareTelemetry()) }

    LaunchedEffect(monitor, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            monitor.observeCompanionHardwareStrip(
                activeIntervalMs = 1500L,
                idleIntervalMs = 3000L,
                mask = CompanionTelemetryMask()
            ).collect { sample = it }
        }
    }

    val chips = remember(sample) {
        buildList<Pair<String, String>> {
            sample.tempCelsius?.let { add("TEMP" to "${it.toInt()}°") }
            sample.cpuClockGhz?.let { add("CPU" to String.format(java.util.Locale.US, "%.1fG", it)) }
            sample.gpuClockMhz?.let { add("GPU" to "${it}M") }
            val ramUsed = sample.ramUsedGb
            val ramTotal = sample.ramTotalGb
            if (ramUsed != null && ramTotal != null && ramTotal > 0.1f) {
                add("RAM" to "${((ramUsed / ramTotal) * 100f).toInt()}%")
            }
        }
    }
    if (chips.isEmpty()) return
    val isHot = (sample.tempCelsius ?: 0f) >= 70f

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.GlassInnerChamberTop.copy(alpha = 0.72f),
        border = BorderStroke(0.75.dp, InfinityColors.HairlineBorder),
        modifier = modifier.testTag("single_screen_drawer_telemetry")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            chips.forEach { (k, v) ->
                val chipColor = when {
                    k == "TEMP" && isHot -> InfinityColors.Danger
                    k == "TEMP" -> Color(0xFF22D3EE)
                    k == "CPU" -> Color(0xFF60A5FA)
                    k == "GPU" -> Color(0xFF2DD4BF)
                    k == "RAM" -> Color(0xFF818CF8)
                    else -> accent
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = k,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        fontFamily = InfinityMonoFont,
                        color = chipColor.copy(alpha = 0.85f)
                    )
                    Text(
                        text = v,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = if (k == "TEMP" && isHot) InfinityColors.Danger else chipColor
                    )
                }
            }
        }
    }
}
