package com.infinityfe.app.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.RectangleShape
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
import coil.compose.AsyncImage
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityBrandWordmarkFont
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.neonAmbientBackdrop

/**
 * Pure 1D vertical items in the minimalist full-height Left Slide-Out Page Drawer:
 * indices 0..4 = FrontendSection.entries, index 5 = All Apps.
 */
const val LEFT_DRAWER_ALL_APPS_INDEX: Int = 5
const val LEFT_DRAWER_TOTAL_ITEMS: Int = 6

fun pageDrawerSectionForIndex(index: Int): FrontendSection? =
    FrontendSection.entries.getOrNull(index)

fun pageDrawerIconFor(section: FrontendSection): ImageVector = when (section) {
    FrontendSection.LOCAL_LIBRARY -> Icons.Rounded.SportsEsports
    FrontendSection.ROMM_SERVER -> Icons.Rounded.CloudDownload
    FrontendSection.RETRO_ACHIEVEMENTS -> Icons.Rounded.EmojiEvents
    FrontendSection.DOWNLOADS -> Icons.Rounded.Downloading
    FrontendSection.SETTINGS -> Icons.Rounded.Settings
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
                                // Cross-hinge downward glow pool at bottom edge pouring into Display 1
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.22f),
                                            secondaryAccent.copy(alpha = 0.10f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.50f, size.height * 1.03f),
                                        radius = (size.width * 0.64f).coerceAtLeast(1f)
                                    )
                                )
                            }
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.18f),
                                        secondaryAccent.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.50f, size.height * 1.03f),
                                    radius = (size.width * 0.62f).coerceAtLeast(1f)
                                )
                            )
                        }
                )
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
 * Minimalist full-height flush Left Slide-Out Page Drawer (~27% width, 220dp–284dp):
 * - Spans 100% top-to-bottom flush against the left display edge with zero top/left/bottom borders
 *   and only a subtle 1dp vertical hairline along the right edge
 * - Top header: glowing ∞ mark + `INFINITY LAUNCHER` title (no Options pill clutter)
 * - Middle: 5 core pages with bare signature-colored icons, larger single-line titles,
 *   plain unboxed monospace count numbers, and a soft borderless fill + slim left accent bar
 * - Bottom: subtle hairline divider + full-width vertical `All Apps` row for pure 1D Up/Down navigation
 */
@Composable
fun LeftSlideOutPageDrawerOverlay(
    visible: Boolean,
    activeSection: FrontendSection,
    focusedIndex: Int,
    activeActivityCount: Int,
    isControllerMode: Boolean,
    onSelectSection: (FrontendSection) -> Unit,
    onOpenAllApps: () -> Unit,
    onFocusIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    pageBadgeCounts: Map<FrontendSection, String> = emptyMap()
) {
    val accent = LocalAccentColor.current
    val secondaryAccent = LocalSecondaryAccentColor.current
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
            val drawerWidth = (maxWidth * 0.27f).coerceIn(220.dp, 284.dp)
            val tightHeight = maxHeight < 460.dp || metrics.isCompactHeight

            var scrimSwipeDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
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
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(drawerWidth)
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
                            initialOffsetX = { -it }
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = tween(150),
                            targetOffsetX = { -it }
                        )
                    )
                    .testTag("left_page_drawer_sheet")
                    .clip(RectangleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(InfinityColors.DrawerSheetTop, accent, 0.04f),
                                InfinityColors.DrawerSheetBottom
                            )
                        )
                    )
                    .drawBehind {
                        val strokePx = 1.dp.toPx()
                        val edgeX = (size.width - strokePx * 0.5f).coerceAtLeast(0f)
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.11f),
                                    Color.White.copy(alpha = 0.07f)
                                )
                            ),
                            start = Offset(edgeX, 0f),
                            end = Offset(edgeX, size.height),
                            strokeWidth = strokePx
                        )
                    }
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
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.Start
                            )
                        )
                        .padding(
                            horizontal = if (metrics.isCompactDisplay) 9.dp else 13.dp,
                            vertical = if (tightHeight) 10.dp else 16.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (tightHeight) 14.dp else 20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("left_drawer_brand_header")
                        ) {
                            InfinityBrandMark(
                                width = 28.dp,
                                height = 15.dp,
                                accent = accent,
                                showAmbientHalo = true,
                                contentDescriptionText = "Infinity Launcher"
                            )
                            Text(
                                text = "INFINITY",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = InfinityBrandWordmarkFont,
                                    fontSize = 12.5.sp,
                                    letterSpacing = 1.6.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = InfinityColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (tightHeight) 10.dp else 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            FrontendSection.entries.forEachIndexed { idx, section ->
                                val isCurrentPage = section == activeSection
                                val isRowFocused = isControllerMode && focusedIndex == idx
                                val dynamicBadge = pageBadgeCounts[section]
                                    ?: if (section == FrontendSection.DOWNLOADS && activeActivityCount > 0) {
                                        "$activeActivityCount"
                                    } else null
                                val sectionPrimary = InfinityColors.sectionSignatureColor(section)
                                val sectionSecondary = InfinityColors.sectionSecondaryColor(section)
                                LeftDrawerMinimalNavRow(
                                    icon = pageDrawerIconFor(section),
                                    label = section.label,
                                    countText = dynamicBadge,
                                    rowAccent = sectionPrimary,
                                    rowSecondary = sectionSecondary,
                                    isActivePage = isCurrentPage,
                                    isFocused = isRowFocused,
                                    compact = tightHeight,
                                    onClick = {
                                        onFocusIndex(idx)
                                        onSelectSection(section)
                                    },
                                    testTag = "left_drawer_item_${section.name.lowercase()}"
                                )
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (tightHeight) 6.dp else 8.dp)
                    ) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.08f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        LeftDrawerMinimalNavRow(
                            icon = Icons.Rounded.Apps,
                            label = "All Apps",
                            countText = null,
                            rowAccent = InfinityColors.SteamCoolBlue,
                            rowSecondary = secondaryAccent,
                            isActivePage = false,
                            isFocused = isControllerMode && focusedIndex == LEFT_DRAWER_ALL_APPS_INDEX,
                            compact = tightHeight,
                            onClick = {
                                onFocusIndex(LEFT_DRAWER_ALL_APPS_INDEX)
                                onOpenAllApps()
                            },
                            testTag = "left_drawer_item_all_apps"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeftDrawerMinimalNavRow(
    icon: ImageVector,
    label: String,
    countText: String?,
    rowAccent: Color,
    rowSecondary: Color,
    isActivePage: Boolean,
    isFocused: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val highlighted = isFocused || isActivePage
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> lerp(InfinityColors.GlassSurfaceFocusedTop, rowAccent, 0.18f).copy(alpha = 0.74f)
            isActivePage -> rowAccent.copy(alpha = 0.09f)
            else -> Color.Transparent
        },
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "drawerRowBg"
    )
    val barHeight by animateDpAsState(
        targetValue = when {
            isFocused -> if (compact) 17.dp else 19.dp
            isActivePage -> if (compact) 11.dp else 13.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "drawerRowBarHeight"
    )
    val rowShape = RoundedCornerShape(8.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 34.dp else 38.dp)
            .clip(rowShape)
            .background(bgColor)
            .testTag(testTag)
            .semantics {
                role = Role.Tab
                selected = isActivePage
                contentDescription = label
            }
            .focusProperties { canFocus = false }
            .clickable {
                InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
                onClick()
            }
            .padding(
                start = 5.dp,
                end = 10.dp,
                top = if (compact) 4.dp else 5.dp,
                bottom = if (compact) 4.dp else 5.dp
            )
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (highlighted) {
                        Brush.verticalGradient(listOf(rowAccent, rowSecondary))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
        )

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) rowAccent else rowAccent.copy(alpha = 0.84f),
            modifier = Modifier.size(if (compact) 16.5.dp else 18.dp)
        )

        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = InfinityDisplayFont,
                fontSize = if (compact) 12.sp else 13.sp,
                letterSpacing = (-0.05).sp
            ),
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlighted) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (!countText.isNullOrBlank()) {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compact) 10.5.sp else 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontFamily = InfinityMonoFont,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isFocused) rowAccent else InfinityColors.TextMuted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
