package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ConsoleBrandTier
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign

/**
 * Reusable single-row-locked vertical brand-tiered console carousel used across
 * both Local Library and RomM Server.
 *
 * - Displays strictly ONE brand tier row at a time via a full-viewport [VerticalPager] with
 *   clean snap-lock behavior for both vertical touch flicks and controller Up/Down/L1/R1.
 * - Neighboring tiers above/below stay hidden when settled.
 * - D-pad / Analog Left & Right scrubs smoothly within the active tier's 5-card [HorizontalPager].
 * - Highlighted center console card scales up prominently (~1.18f) with a slow, organic 2D
 *   hovering wiggle combining gentle left-right rotational tilt and vertical levitation float.
 */
@Composable
fun TieredConsolesCarouselView(
    tiers: List<ConsoleTierGroup>,
    highlightedTileId: String?,
    rememberedTileIdByTier: Map<String, String>,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    testTagPrefix: String = "consoles",
    headerEndInset: Dp = 68.dp,
    accentOverride: Color? = null,
    secondaryAccentOverride: Color = InfinityColors.AuroraMagenta,
    modifier: Modifier = Modifier
) {
    if (tiers.isEmpty()) return

    val activeTierIndex = remember(tiers, highlightedTileId) {
        tiers.indexOfFirst { grp -> grp.tiles.any { it.id == highlightedTileId } }
            .coerceAtLeast(0)
    }

    val verticalScope = rememberCoroutineScope()
    val latestTiers by rememberUpdatedState(tiers)
    val latestRememberedByTier by rememberUpdatedState(rememberedTileIdByTier)
    val latestHighlightedTileId by rememberUpdatedState(highlightedTileId)
    val verticalPagerState = rememberPagerState(
        initialPage = activeTierIndex.coerceIn(0, (tiers.size - 1).coerceAtLeast(0)),
        pageCount = { latestTiers.size }
    )
    var verticalUserDragged by remember { mutableStateOf(false) }

    LaunchedEffect(isControllerMode) {
        if (isControllerMode) {
            verticalUserDragged = false
        }
    }

    LaunchedEffect(verticalPagerState.interactionSource) {
        verticalPagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> verticalUserDragged = true
                is DragInteraction.Cancel -> if (!verticalPagerState.isScrollInProgress) {
                    verticalUserDragged = false
                }
            }
        }
    }

    // Sync VerticalPager when controller Up/Down/L1/R1 or external state switches tiers
    LaunchedEffect(activeTierIndex, tiers.size) {
        val pageCount = verticalPagerState.pageCount
        if (tiers.isEmpty() || pageCount <= 0) return@LaunchedEffect
        val clamped = activeTierIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        val isActiveTouchDrag = verticalUserDragged && verticalPagerState.isScrollInProgress
        if (clamped != verticalPagerState.targetPage && !isActiveTouchDrag) {
            verticalUserDragged = false
            runCatching {
                verticalPagerState.animateScrollToPage(
                    page = clamped,
                    animationSpec = ConsoleMotion.CarouselSnapSpring
                )
            }
        }
    }

    // Commit newly settled tier when user flicks/swipes vertically with touch
    LaunchedEffect(verticalPagerState) {
        snapshotFlow { verticalPagerState.settledPage to verticalPagerState.isScrollInProgress }
            .collect { (settledPage, scrolling) ->
                if (!scrolling && verticalUserDragged) {
                    verticalUserDragged = false
                    val settledTier = latestTiers.getOrNull(settledPage) ?: return@collect
                    val currentTierHasHighlight = settledTier.tiles.any { it.id == latestHighlightedTileId }
                    if (!currentTierHasHighlight) {
                        val rememberedId = latestRememberedByTier[settledTier.tier.id]
                        val targetTile = settledTier.tiles.firstOrNull { it.id == rememberedId }
                            ?: settledTier.tiles.firstOrNull()
                        if (targetTile != null && targetTile.id != latestHighlightedTileId) {
                            onHighlightTile(targetTile.id)
                        }
                    }
                }
            }
    }

    // Shared slow, organic 2D wiggle for the single highlighted center console card:
    // keep State<Float> handles without delegating so hover reads strictly inside graphicsLayer.
    val hoverTransition = rememberInfiniteTransition(label = "${testTagPrefix}CarouselHover")
    val floatBobDpState = hoverTransition.animateFloat(
        initialValue = -UiTokens.CarouselFloatAmplitudeDp,
        targetValue = UiTokens.CarouselFloatAmplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = UiTokens.CarouselFloatDurationMs,
                easing = EaseInOutSine
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CarouselFloatY"
    )
    val floatTiltDegState = hoverTransition.animateFloat(
        initialValue = -UiTokens.CarouselTiltAmplitudeDeg,
        targetValue = UiTokens.CarouselTiltAmplitudeDeg,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = UiTokens.CarouselTiltDurationMs,
                easing = EaseInOutSine
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CarouselTiltZ"
    )

    val arrowNudgeDpState = hoverTransition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1200,
                easing = EaseInOutSine
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}TierArrowNudge"
    )

    val verticalFlingBehavior = PagerDefaults.flingBehavior(
        state = verticalPagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.22f
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("${testTagPrefix}_tiered_carousel")
    ) {
        val compactHeight = maxHeight < 250.dp
        val visualEnvelopeFactor = UiTokens.CarouselFocusedScale * 1.04f

        // Size 5 square (1:1) cards with prominent highlighted hero center (1.20f) and crisp uniform spacing,
        // reserving clean clearance beneath every card for its stationary large stylized nameplate & directional tier cues.
        val hasMultipleTiers = tiers.size > 1
        val cardSizeByWidth = (maxWidth - 24.dp) / 4.78f
        val floatAndGlowPad = if (compactHeight) 10.dp else 14.dp
        val headerAndDotsReserve = when {
            compactHeight && hasMultipleTiers -> 52.dp
            compactHeight -> 36.dp
            hasMultipleTiers -> 62.dp
            else -> 44.dp
        }
        val captionReserve = if (compactHeight) 52.dp else 66.dp
        val availablePagerHeight = (maxHeight - headerAndDotsReserve).coerceAtLeast(140.dp)
        val cardSizeByHeight = ((availablePagerHeight - captionReserve - floatAndGlowPad) / visualEnvelopeFactor)
            .coerceAtLeast(76.dp)
        val cardSize = minOf(cardSizeByWidth, cardSizeByHeight).coerceIn(76.dp, 190.dp)
        val pageSpacing = (cardSize * 0.148f).coerceIn(11.dp, 26.dp)
        val sidePadding = ((maxWidth - cardSize) / 2f).coerceAtLeast(8.dp)

        VerticalPager(
            state = verticalPagerState,
            pageSize = PageSize.Fill,
            pageSpacing = 0.dp,
            contentPadding = PaddingValues(0.dp),
            beyondViewportPageCount = 1,
            userScrollEnabled = latestTiers.size > 1,
            flingBehavior = verticalFlingBehavior,
            key = { idx ->
                val tierId = latestTiers.getOrNull(idx)?.tier?.id ?: "missing_$idx"
                "${testTagPrefix}_tier_$tierId"
            },
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("${testTagPrefix}_tier_list")
        ) { tierIdx ->
            val currentTiers = latestTiers
            val group = currentTiers.getOrNull(tierIdx) ?: return@VerticalPager
            val isTierActive = tierIdx == activeTierIndex
            val isDisplayedTier by remember(tierIdx, verticalPagerState) {
                derivedStateOf {
                    val verticalOffset = ((verticalPagerState.currentPage - tierIdx) +
                        verticalPagerState.currentPageOffsetFraction).absoluteValue
                    tierIdx == verticalPagerState.currentPage && verticalOffset < 0.35f
                }
            }

            val rememberedId = latestRememberedByTier[group.tier.id]
            val currentHighlight = latestHighlightedTileId
            val preferredId = if (isTierActive) currentHighlight else rememberedId
            val activeIndexInTier = remember(group.tiles, preferredId) {
                group.tiles.indexOfFirst { it.id == preferredId }.coerceAtLeast(0)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        val verticalOffset = ((verticalPagerState.currentPage - tierIdx) +
                            verticalPagerState.currentPageOffsetFraction).absoluteValue
                        val pageVisibilityAlpha = lerp(1f, 0f, (verticalOffset * 1.45f).coerceIn(0f, 1f))
                        val pageVerticalScale = lerp(1f, 0.95f, verticalOffset.coerceIn(0f, 1f))
                        alpha = pageVisibilityAlpha
                        scaleX = pageVerticalScale
                        scaleY = pageVerticalScale
                    }
            ) {
                TierCarouselSection(
                    group = group,
                    isTierActive = isDisplayedTier,
                    tierCount = currentTiers.size,
                    activeIndexInTier = activeIndexInTier,
                    highlightedTileId = currentHighlight,
                    cardSize = cardSize,
                    pageSpacing = pageSpacing,
                    sidePadding = sidePadding,
                    compactHeight = compactHeight,
                    floatBobDpState = floatBobDpState,
                    floatTiltDegState = floatTiltDegState,
                    headerEndInset = headerEndInset,
                    isControllerMode = isControllerMode,
                    buttonGlyphStyle = buttonGlyphStyle,
                    onHighlightTile = onHighlightTile,
                    onOpenTile = onOpenTile,
                    testTagPrefix = testTagPrefix,
                    accentOverride = accentOverride,
                    secondaryAccentOverride = secondaryAccentOverride
                )
            }
        }

        // Subtle vertical tier progress rail & contextual Up/Down directional arrows when multiple tiers exist
        if (tiers.size > 1) {
            val currentVerticalPage by remember(verticalPagerState, tiers.size) {
                derivedStateOf { verticalPagerState.currentPage.coerceIn(0, tiers.lastIndex) }
            }
            val prevTier = tiers.getOrNull(currentVerticalPage - 1)
            val nextTier = tiers.getOrNull(currentVerticalPage + 1)
            val selectVerticalTier: (Int) -> Unit = { targetTierIdx ->
                val targetTier = tiers.getOrNull(targetTierIdx)
                if (targetTier != null) {
                    val rememberedId = rememberedTileIdByTier[targetTier.tier.id]
                    val targetTile = targetTier.tiles.firstOrNull { it.id == rememberedId }
                        ?: targetTier.tiles.firstOrNull()
                    if (targetTile != null) {
                        onHighlightTile(targetTile.id)
                    }
                    verticalScope.launch {
                        if (targetTierIdx in 0 until verticalPagerState.pageCount) {
                            runCatching {
                                verticalPagerState.animateScrollToPage(
                                    page = targetTierIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    }
                }
            }

            // Small identifying Up arrow when another console tier exists above
            val upTopPad = when {
                maxWidth < 500.dp && compactHeight -> 24.dp
                maxWidth < 500.dp -> 28.dp
                compactHeight -> 2.dp
                else -> 4.dp
            }
            AnimatedVisibility(
                visible = prevTier != null,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = upTopPad)
                    .zIndex(3f)
            ) {
                if (prevTier != null) {
                    val prevAccent = remember(prevTier.tier.accentHex, accentOverride) {
                        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(prevTier.tier.accentHex, InfinityColors.NeonCyan)
                    }
                    TierDirectionalArrowPill(
                        isUp = true,
                        targetTierTitle = prevTier.tier.title,
                        accent = prevAccent,
                        nudgeDpState = arrowNudgeDpState,
                        compact = compactHeight,
                        onClick = { selectVerticalTier(currentVerticalPage - 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_tier_up_arrow")
                    )
                }
            }

            // Small identifying Down arrow showing user can push/scroll down to more consoles
            AnimatedVisibility(
                visible = nextTier != null,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (compactHeight) 3.dp else 5.dp)
                    .zIndex(3f)
            ) {
                if (nextTier != null) {
                    val nextAccent = remember(nextTier.tier.accentHex, accentOverride) {
                        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(nextTier.tier.accentHex, InfinityColors.NeonCyan)
                    }
                    TierDirectionalArrowPill(
                        isUp = false,
                        targetTierTitle = nextTier.tier.title,
                        accent = nextAccent,
                        nudgeDpState = arrowNudgeDpState,
                        compact = compactHeight,
                        onClick = { selectVerticalTier(currentVerticalPage + 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_tier_down_arrow")
                    )
                }
            }

            VerticalTierRailIndicator(
                tiers = tiers,
                activeTierIndex = currentVerticalPage,
                accentOverride = accentOverride,
                onSelectTier = selectVerticalTier,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 5.dp)
                    .zIndex(3f)
            )
        }
    }
}

@Composable
private fun TierDirectionalArrowPill(
    isUp: Boolean,
    targetTierTitle: String,
    accent: Color,
    nudgeDpState: State<Float>,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = InfinityColors.GlassSurfaceTop,
        border = BorderStroke(
            width = 1.15.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    InfinityColors.GlassRimHighlight,
                    accent.copy(alpha = 0.58f),
                    InfinityColors.AuroraViolet.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = modifier
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 13.dp,
                vertical = if (compact) 2.5.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = if (isUp) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (isUp) "More consoles above: $targetTierTitle" else "More consoles below: $targetTierTitle",
                tint = accent,
                modifier = Modifier
                    .size(if (compact) 14.dp else 16.dp)
                    .graphicsLayer {
                        val nudgePx = nudgeDpState.value * density.density
                        translationY = if (isUp) -nudgePx else nudgePx
                    }
            )
            Text(
                text = targetTierTitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VerticalTierRailIndicator(
    tiers: List<ConsoleTierGroup>,
    activeTierIndex: Int,
    accentOverride: Color? = null,
    onSelectTier: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(InfinityColors.ObsidianBase.copy(alpha = 0.55f))
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .testTag("tier_vertical_rail_indicator"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tiers.forEachIndexed { idx, group ->
            val isActive = idx == activeTierIndex
            val tierAccent = remember(group.tier.accentHex, accent, accentOverride) {
                accentOverride ?: DynamicPaletteExtractor.parseColorSafe(group.tier.accentHex, accent)
            }
            val progressState = animateFloatAsState(
                targetValue = if (isActive) 1f else 0f,
                animationSpec = ConsoleMotion.ContainerSpring,
                label = "tierRailProgress"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (isActive) 14.dp else 5.dp)
                    .graphicsLayer {
                        val s = lerp(0.92f, 1.08f, progressState.value)
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .drawBehind {
                        val p = progressState.value.coerceIn(0f, 1f)
                        drawRect(color = lerpColor(InfinityColors.BorderSubtle.copy(alpha = 0.85f), tierAccent, p))
                    }
                    .semantics { contentDescription = group.tier.title }
                    .clickable { onSelectTier(idx) }
            )
        }
    }
}

@Composable
private fun TierCarouselSection(
    group: ConsoleTierGroup,
    isTierActive: Boolean,
    tierCount: Int,
    activeIndexInTier: Int,
    highlightedTileId: String?,
    cardSize: Dp,
    pageSpacing: Dp,
    sidePadding: Dp,
    compactHeight: Boolean,
    floatBobDpState: State<Float>,
    floatTiltDegState: State<Float>,
    headerEndInset: Dp,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    testTagPrefix: String,
    accentOverride: Color? = null,
    secondaryAccentOverride: Color = InfinityColors.NeonViolet
) {
    val accent = LocalAccentColor.current
    val tierAccent = remember(group.tier.accentHex, accent, accentOverride) {
        accentOverride ?: DynamicPaletteExtractor.parseColorSafe(group.tier.accentHex, accent)
    }
    val tierFocusFactorState = animateFloatAsState(
        targetValue = if (isTierActive) 1f else 0f,
        animationSpec = ConsoleMotion.FocusSpring,
        label = "tierFocus_${group.tier.id}"
    )

    val tiles = group.tiles
    val pagerKey = remember(group.tier.id, tiles) {
        "${group.tier.id}_${tiles.joinToString(",") { it.id }}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("${testTagPrefix}_tier_section_${group.tier.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TierSectionHeader(
            tier = group.tier,
            tierAccent = tierAccent,
            isActive = isTierActive,
            activePosition = activeIndexInTier + 1,
            itemCount = tiles.size,
            showVerticalNavHint = tierCount > 1,
            compact = compactHeight,
            endInset = headerEndInset,
            onClick = {
                val target = tiles.getOrNull(activeIndexInTier) ?: tiles.firstOrNull()
                if (target != null) onHighlightTile(target.id)
            },
            modifier = Modifier.testTag("${testTagPrefix}_tier_header_${group.tier.id}")
        )

        key(pagerKey) {
            val latestTiles by rememberUpdatedState(tiles)
            val latestHighlightedId by rememberUpdatedState(highlightedTileId)
            val pagerState = rememberPagerState(
                initialPage = activeIndexInTier.coerceIn(0, (tiles.size - 1).coerceAtLeast(0)),
                pageCount = { latestTiles.size }
            )
            val coroutineScope = rememberCoroutineScope()
            var userDragged by remember { mutableStateOf(false) }

            LaunchedEffect(pagerState.interactionSource) {
                pagerState.interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is DragInteraction.Start -> userDragged = true
                        is DragInteraction.Cancel -> if (!pagerState.isScrollInProgress) {
                            userDragged = false
                        }
                    }
                }
            }

            LaunchedEffect(activeIndexInTier, isTierActive, tiles) {
                val count = pagerState.pageCount
                if (tiles.isEmpty() || count <= 0) return@LaunchedEffect
                val clamped = activeIndexInTier.coerceIn(0, (count - 1).coerceAtLeast(0))
                val isActiveTouchDrag = userDragged && pagerState.isScrollInProgress
                if (clamped != pagerState.targetPage && !isActiveTouchDrag) {
                    userDragged = false
                    runCatching {
                        pagerState.animateScrollToPage(
                            page = clamped,
                            animationSpec = ConsoleMotion.CarouselSnapSpring
                        )
                    }
                }
            }

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
                    .collect { (settledPage, scrolling) ->
                        if (!scrolling && userDragged) {
                            userDragged = false
                            val settledTile = latestTiles.getOrNull(settledPage)
                            if (settledTile != null && settledTile.id != latestHighlightedId) {
                                onHighlightTile(settledTile.id)
                            }
                        }
                    }
            }

            val horizontalFlingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(2),
                snapPositionalThreshold = 0.25f
            )

            val density = LocalDensity.current
            val cardSizePx = with(density) { cardSize.toPx() }
            val activeLiftPx = with(density) { (if (compactHeight) -2.dp else -3.dp).toPx() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fixed(cardSize),
                    pageSpacing = pageSpacing,
                    contentPadding = PaddingValues(horizontal = sidePadding),
                    beyondViewportPageCount = 3,
                    flingBehavior = horizontalFlingBehavior,
                    verticalAlignment = Alignment.CenterVertically,
                    key = { pageIdx ->
                        val tileId = latestTiles.getOrNull(pageIdx)?.id ?: "missing_$pageIdx"
                        "${group.tier.id}_$tileId"
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("${testTagPrefix}_tier_pager_${group.tier.id}")
                ) { page ->
                    val console = latestTiles.getOrNull(page) ?: return@HorizontalPager
                    val isCentered by remember(page, pagerState) {
                        derivedStateOf {
                            page == pagerState.currentPage &&
                                pagerState.currentPageOffsetFraction.absoluteValue < 0.25f
                        }
                    }
                    val zOrderIndex by remember(page, pagerState) {
                        derivedStateOf {
                            val absOffset = ((page - pagerState.currentPage) - pagerState.currentPageOffsetFraction).absoluteValue
                            (3f - absOffset.coerceAtMost(3f)) * 10f
                        }
                    }
                    val isFocusedCard = isTierActive && isCentered
                    val cardFocusRequester = remember(console.id) { FocusRequester() }

                    LaunchedEffect(isFocusedCard, isControllerMode, pagerState.isScrollInProgress) {
                        if (isControllerMode && isFocusedCard && !pagerState.isScrollInProgress) {
                            runCatching { cardFocusRequester.requestFocus() }
                        }
                    }

                    val captionGap = (cardSize * ((UiTokens.CarouselFocusedScale - 1f) / 2f) +
                        (if (compactHeight) 6.dp else 10.dp)).coerceAtLeast(10.dp)
                    val captionWidth = cardSize + pageSpacing * 0.72f
                    val handleCardActivate = {
                        if (isFocusedCard) {
                            onOpenTile(console.id)
                        } else {
                            onHighlightTile(console.id)
                            if (!isCentered && page in 0 until pagerState.pageCount) {
                                coroutineScope.launch {
                                    runCatching {
                                        pagerState.animateScrollToPage(
                                            page = page,
                                            animationSpec = ConsoleMotion.CarouselSnapSpring
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(zOrderIndex),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(cardSize)
                                .graphicsLayer {
                                    val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                    val absOffset = signedOffset.absoluteValue
                                    val focusFraction = (1f - absOffset.coerceIn(0f, 1f))
                                    val tierFocusFactor = tierFocusFactorState.value

                                    val activeScale = when {
                                        absOffset <= 1f -> lerp(UiTokens.CarouselFocusedScale, 0.82f, absOffset)
                                        absOffset <= 2f -> lerp(0.82f, 0.70f, absOffset - 1f)
                                        else -> lerp(0.70f, 0.62f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    val inactiveScale = when {
                                        absOffset <= 1f -> lerp(0.94f, 0.80f, absOffset)
                                        absOffset <= 2f -> lerp(0.80f, 0.68f, absOffset - 1f)
                                        else -> lerp(0.68f, 0.60f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    val scale = lerp(inactiveScale, activeScale, tierFocusFactor)

                                    val activeAlpha = when {
                                        absOffset <= 1f -> lerp(1f, 0.80f, absOffset)
                                        absOffset <= 2f -> lerp(0.80f, 0.56f, absOffset - 1f)
                                        else -> lerp(0.56f, 0.28f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    val inactiveAlpha = when {
                                        absOffset <= 1f -> lerp(0.76f, 0.54f, absOffset)
                                        absOffset <= 2f -> lerp(0.54f, 0.38f, absOffset - 1f)
                                        else -> lerp(0.38f, 0.20f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    val cardAlpha = lerp(inactiveAlpha, activeAlpha, tierFocusFactor)

                                    val inwardPullPx = when {
                                        absOffset <= 1f -> 0f
                                        absOffset <= 2f -> -signedOffset.sign * cardSizePx * 0.24f * (absOffset - 1f)
                                        else -> -signedOffset.sign * cardSizePx * (0.24f + (absOffset - 2f).coerceAtMost(1f) * 0.24f)
                                    }

                                    val floatWeight = focusFraction * focusFraction * tierFocusFactor
                                    val floatBobPx = floatBobDpState.value * density.density
                                    val hoverTranslationY = (activeLiftPx + floatBobPx) * floatWeight
                                    val hoverRotationZ = floatTiltDegState.value * floatWeight

                                    scaleX = scale
                                    scaleY = scale
                                    translationX = inwardPullPx
                                    translationY = hoverTranslationY
                                    rotationZ = hoverRotationZ
                                    alpha = cardAlpha
                                }
                                .focusRequester(cardFocusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused && console.id != latestHighlightedId) {
                                        onHighlightTile(console.id)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ConsoleCard(
                                console = console,
                                isSelected = isFocusedCard,
                                onClick = handleCardActivate,
                                onDoubleClickOrOpen = { onOpenTile(console.id) },
                                compact = compactHeight || cardSize < 120.dp,
                                isControllerMode = isControllerMode,
                                buttonGlyphStyle = buttonGlyphStyle,
                                accentOverride = accentOverride,
                                cornerSecondaryColor = secondaryAccentOverride,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .aspectRatio(1f)
                                    .testTag("carousel_card_${console.id}")
                            )
                        }

                        Spacer(modifier = Modifier.height(captionGap))

                        // Stationary large stylized console nameplate & manufacturer/year caption
                        Box(
                            modifier = Modifier
                                .requiredWidth(captionWidth)
                                .graphicsLayer {
                                    val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                    val absOffset = signedOffset.absoluteValue
                                    val tierFocusFactor = tierFocusFactorState.value

                                    val inwardPullPx = when {
                                        absOffset <= 1f -> 0f
                                        absOffset <= 2f -> -signedOffset.sign * cardSizePx * 0.24f * (absOffset - 1f)
                                        else -> -signedOffset.sign * cardSizePx * (0.24f + (absOffset - 2f).coerceAtMost(1f) * 0.24f)
                                    }

                                    val activeCaptionAlpha = when {
                                        absOffset <= 1f -> lerp(1f, 0.78f, absOffset)
                                        absOffset <= 2f -> lerp(0.78f, 0.44f, absOffset - 1f)
                                        else -> lerp(0.44f, 0.18f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    val inactiveCaptionAlpha = when {
                                        absOffset <= 1f -> lerp(0.76f, 0.50f, absOffset)
                                        absOffset <= 2f -> lerp(0.50f, 0.30f, absOffset - 1f)
                                        else -> lerp(0.30f, 0.14f, (absOffset - 2f).coerceAtMost(1f))
                                    }
                                    translationX = inwardPullPx
                                    alpha = lerp(inactiveCaptionAlpha, activeCaptionAlpha, tierFocusFactor)
                                }
                                .focusProperties { canFocus = false }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = handleCardActivate
                                ),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            ConsoleCardCaption(
                                console = console,
                                isFocused = isFocusedCard,
                                compact = compactHeight,
                                accentOverride = accentOverride,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("carousel_caption_${console.id}")
                            )
                        }
                    }
                }
            }

            // Compact position indicator dots for the active tier
            if (tiles.size > 1) {
                val settledOrCurrentPage by remember(pagerState, tiles.size) {
                    derivedStateOf { pagerState.currentPage.coerceIn(0, (tiles.size - 1).coerceAtLeast(0)) }
                }
                val dotsBottomPad = when {
                    compactHeight && tierCount > 1 -> 22.dp
                    compactHeight -> 3.dp
                    tierCount > 1 -> 26.dp
                    else -> 6.dp
                }
                Row(
                    modifier = Modifier
                        .padding(top = 0.dp, bottom = dotsBottomPad)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeTile = tiles.getOrNull(settledOrCurrentPage)
                    val dotAccent = remember(activeTile?.accentHex, tierAccent, accentOverride) {
                        accentOverride ?: activeTile?.let {
                            DynamicPaletteExtractor.parseColorSafe(it.accentHex, tierAccent)
                        } ?: tierAccent
                    }

                    if (tiles.size <= 14) {
                        tiles.forEachIndexed { idx, _ ->
                            val active = idx == settledOrCurrentPage
                            val dotProgressState = animateFloatAsState(
                                targetValue = if (active) 1f else 0f,
                                animationSpec = ConsoleMotion.ContainerSpring,
                                label = "tierDotP"
                            )
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (active) 18.dp else 5.dp)
                                    .graphicsLayer {
                                        val s = lerp(0.95f, 1.05f, dotProgressState.value)
                                        scaleX = s
                                    }
                                    .clip(CircleShape)
                                    .drawBehind {
                                        val p = dotProgressState.value.coerceIn(0f, 1f)
                                        drawRect(color = lerpColor(InfinityColors.BorderSubtle, dotAccent, p))
                                    }
                            )
                        }
                    } else {
                        Text(
                            text = "${settledOrCurrentPage + 1} / ${tiles.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.Bold,
                            color = dotAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TierSectionHeader(
    tier: ConsoleBrandTier,
    tierAccent: Color,
    isActive: Boolean,
    activePosition: Int,
    itemCount: Int,
    showVerticalNavHint: Boolean,
    compact: Boolean,
    endInset: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalThorDisplayMetrics.current
    val horizontalStartPad = when {
        metrics.widthDp < 460 -> UiTokens.TopHeaderHorizontalPaddingUltraCompact
        metrics.compactHud -> UiTokens.TopHeaderHorizontalPaddingCompact
        else -> UiTokens.TopHeaderHorizontalPadding
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = horizontalStartPad,
                end = horizontalStartPad + endInset,
                top = if (compact) 2.dp else 4.dp,
                bottom = 0.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Single clean stylized brand wordmark/emblem header (no duplicate labels)
        StylizedBrandWordmark(
            tier = tier,
            tierAccent = tierAccent,
            isActive = isActive,
            compact = compact
        )

        // Luminous divider line fading rightwards
        Box(
            modifier = Modifier
                .weight(1f)
                .height(if (isActive) 1.5.dp else 1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = if (isActive) {
                            listOf(
                                tierAccent.copy(alpha = 0.62f),
                                tierAccent.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                InfinityColors.HairlineBorder.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        // Zero-padded position / count pill (e.g. "01 / 03") matching reference photo
        val formattedCounter = remember(activePosition, itemCount) {
            java.lang.String.format(java.util.Locale.US, "%02d / %02d", activePosition, itemCount)
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isActive) InfinityColors.GlassSurfaceTop else InfinityColors.ObsidianBase.copy(alpha = 0.65f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = if (isActive) {
                        listOf(
                            InfinityColors.GlassRimHighlight,
                            tierAccent.copy(alpha = 0.55f)
                        )
                    } else {
                        listOf(
                            InfinityColors.HairlineBorder,
                            InfinityColors.HairlineBorder
                        )
                    }
                )
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formattedCounter,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Renders ONE distinctive, stylized brand wordmark/emblem header per console tier
 * without duplicating the brand name across separate badge and title elements.
 */
@Composable
private fun StylizedBrandWordmark(
    tier: ConsoleBrandTier,
    tierAccent: Color,
    isActive: Boolean,
    compact: Boolean
) {
    val contentAlpha = if (isActive) 1f else 0.72f
    val accentTint = tierAccent.copy(alpha = contentAlpha)
    val wordmarkColor = InfinityColors.TextPrimary.copy(alpha = contentAlpha)

    when (tier) {
        ConsoleBrandTier.NINTENDO -> {
            // Iconic Nintendo stadium/racetrack outline wordmark
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tierAccent.copy(alpha = if (isActive) 0.18f else 0.09f),
                border = BorderStroke(if (compact) 1.5.dp else 2.dp, accentTint)
            ) {
                Text(
                    text = "Nintendo",
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 13.dp,
                        vertical = if (compact) 2.dp else 3.dp
                    )
                )
            }
        }

        ConsoleBrandTier.PLAYSTATION -> {
            // Geometric action-symbol micro-emblem + sleek PlayStation wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(width = if (compact) 22.dp else 26.dp, height = if (compact) 16.dp else 18.dp)) {
                    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val w = size.width
                    val h = size.height
                    // Top-left triangle
                    val tri = Path().apply {
                        moveTo(w * 0.24f, h * 0.10f)
                        lineTo(w * 0.42f, h * 0.46f)
                        lineTo(w * 0.06f, h * 0.46f)
                        close()
                    }
                    drawPath(tri, color = accentTint, style = stroke)
                    // Top-right circle
                    drawCircle(
                        color = accentTint,
                        radius = h * 0.17f,
                        center = Offset(w * 0.76f, h * 0.28f),
                        style = stroke
                    )
                    // Bottom-left cross
                    drawLine(accentTint, Offset(w * 0.10f, h * 0.58f), Offset(w * 0.38f, h * 0.88f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawLine(accentTint, Offset(w * 0.38f, h * 0.58f), Offset(w * 0.10f, h * 0.88f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    // Bottom-right square
                    drawRoundRect(
                        color = accentTint,
                        topLeft = Offset(w * 0.60f, h * 0.58f),
                        size = Size(w * 0.30f, h * 0.30f),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                        style = stroke
                    )
                }
                Text(
                    text = "PlayStation",
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        ConsoleBrandTier.SEGA -> {
            // Streamlined twin-stripe racing emblem + bold italic SEGA wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Canvas(modifier = Modifier.size(width = if (compact) 14.dp else 16.dp, height = if (compact) 14.dp else 16.dp)) {
                    val strokeW = 2.2.dp.toPx()
                    drawLine(
                        color = accentTint,
                        start = Offset(size.width * 0.18f, size.height * 0.24f),
                        end = Offset(size.width * 0.96f, size.height * 0.24f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentTint.copy(alpha = contentAlpha * 0.85f),
                        start = Offset(size.width * 0.04f, size.height * 0.52f),
                        end = Offset(size.width * 0.84f, size.height * 0.52f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentTint.copy(alpha = contentAlpha * 0.60f),
                        start = Offset(size.width * 0.18f, size.height * 0.80f),
                        end = Offset(size.width * 0.96f, size.height * 0.80f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = "SEGA",
                    fontSize = if (compact) 15.sp else 17.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 2.6.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        ConsoleBrandTier.XBOX_MICROSOFT -> {
            // Glowing sphere-slash Xbox emblem + clean bold wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(if (compact) 17.dp else 19.dp)) {
                    val r = size.minDimension * 0.46f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = tierAccent.copy(alpha = if (isActive) 0.22f else 0.10f),
                        radius = r,
                        center = c
                    )
                    drawCircle(
                        color = accentTint,
                        radius = r,
                        center = c,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val slashStroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                    val arc1 = Path().apply {
                        moveTo(c.x - r * 0.58f, c.y - r * 0.48f)
                        quadraticTo(c.x, c.y - r * 0.05f, c.x + r * 0.56f, c.y + r * 0.58f)
                    }
                    val arc2 = Path().apply {
                        moveTo(c.x + r * 0.58f, c.y - r * 0.48f)
                        quadraticTo(c.x, c.y - r * 0.05f, c.x - r * 0.56f, c.y + r * 0.58f)
                    }
                    drawPath(arc1, color = accentTint, style = slashStroke)
                    drawPath(arc2, color = accentTint, style = slashStroke)
                }
                Text(
                    text = "XBOX & MICROSOFT",
                    fontSize = if (compact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.1.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        ConsoleBrandTier.QUICK_VIEWS -> {
            // Glowing cyan-to-magenta double diamond emblem + sleek QUICK VIEWS wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(if (compact) 18.dp else 20.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.46f
                    val outerDiamond = Path().apply {
                        moveTo(c.x, c.y - r)
                        lineTo(c.x + r, c.y)
                        lineTo(c.x, c.y + r)
                        lineTo(c.x - r, c.y)
                        close()
                    }
                    val innerR = r * 0.52f
                    val innerDiamond = Path().apply {
                        moveTo(c.x, c.y - innerR)
                        lineTo(c.x + innerR, c.y)
                        lineTo(c.x, c.y + innerR)
                        lineTo(c.x - innerR, c.y)
                        close()
                    }
                    val diamondBrush = Brush.linearGradient(
                        colors = listOf(
                            InfinityColors.AuroraCyan.copy(alpha = contentAlpha),
                            InfinityColors.AuroraMagenta.copy(alpha = contentAlpha)
                        )
                    )
                    drawPath(outerDiamond, color = tierAccent.copy(alpha = if (isActive) 0.22f else 0.10f))
                    drawPath(outerDiamond, brush = diamondBrush, style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round))
                    drawPath(innerDiamond, brush = diamondBrush)
                }
                Text(
                    text = "QUICK VIEWS",
                    fontSize = if (compact) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        ConsoleBrandTier.ATARI_ARCADE_OTHER -> {
            // Iconic retro 3-bar Fuji-inspired arcade emblem + clean bold wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(if (compact) 17.dp else 19.dp)) {
                    val w = size.width
                    val h = size.height
                    val strokeW = 2.0.dp.toPx()
                    // Center pillar
                    drawLine(
                        color = accentTint,
                        start = Offset(w * 0.50f, h * 0.14f),
                        end = Offset(w * 0.50f, h * 0.88f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    // Left flared wing
                    val leftWing = Path().apply {
                        moveTo(w * 0.34f, h * 0.18f)
                        quadraticTo(w * 0.32f, h * 0.64f, w * 0.10f, h * 0.86f)
                    }
                    // Right flared wing
                    val rightWing = Path().apply {
                        moveTo(w * 0.66f, h * 0.18f)
                        quadraticTo(w * 0.68f, h * 0.64f, w * 0.90f, h * 0.86f)
                    }
                    val wingStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                    drawPath(leftWing, color = accentTint, style = wingStroke)
                    drawPath(rightWing, color = accentTint, style = wingStroke)
                }
                Text(
                    text = "ATARI · ARCADE · OTHER",
                    fontSize = if (compact) 12.5.sp else 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    color = wordmarkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
