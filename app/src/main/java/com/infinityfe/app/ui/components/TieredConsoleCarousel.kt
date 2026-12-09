package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign

/**
 * Reusable vertical brand/category tiered 5-card square console carousel used across
 * both Local Library and RomM Server.
 *
 * - D-pad / Analog Left & Right scrubs smoothly within the active tier's 5-card HorizontalPager.
 * - D-pad / Analog Up & Down moves smoothly between vertical brand tiers, centering that tier
 *   in the viewport and highlighting its remembered active card.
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
    modifier: Modifier = Modifier
) {
    if (tiers.isEmpty()) return

    val activeTierIndex = remember(tiers, highlightedTileId) {
        tiers.indexOfFirst { grp -> grp.tiles.any { it.id == highlightedTileId } }
            .coerceAtLeast(0)
    }

    val tierListState = rememberLazyListState(initialFirstVisibleItemIndex = activeTierIndex)

    LaunchedEffect(activeTierIndex, tiers.size) {
        if (tiers.isNotEmpty()) {
            tierListState.smartCenterScrollToItem(
                targetIndex = activeTierIndex,
                centerDeadzoneFraction = 0.08f
            )
        }
    }

    // Shared infinite floating hover bob for the single active centered card
    val floatTransition = rememberInfiniteTransition(label = "${testTagPrefix}CarouselFloat")
    val floatBobDp by floatTransition.animateFloat(
        initialValue = -UiTokens.CarouselFloatAmplitudeDp,
        targetValue = UiTokens.CarouselFloatAmplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = UiTokens.CarouselFloatDurationMs,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CarouselFloatY"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("${testTagPrefix}_tiered_carousel")
    ) {
        val compactHeight = maxHeight < 250.dp

        // Keep 5 square (1:1) cards clearly visible across width:
        // 2 previous (left) + 1 centered highlighted (1.08f) + 2 next (right)
        // While reserving vertical space so the active tier sits cleanly with adjacent tier peeking.
        val cardSizeByWidth = (maxWidth - 12.dp) / 4.68f
        val verticalReserve = if (compactHeight) 68.dp else 94.dp
        val cardSizeByHeight = ((maxHeight - verticalReserve) / UiTokens.CarouselFocusedScale)
            .coerceAtLeast(86.dp)
        val cardSize = minOf(cardSizeByWidth, cardSizeByHeight).coerceIn(86.dp, 204.dp)
        val pageSpacing = (cardSize * 0.064f).coerceIn(6.dp, 12.dp)
        val sidePadding = ((maxWidth - cardSize) / 2f).coerceAtLeast(8.dp)
        val pagerVerticalPad = if (compactHeight) 8.dp else 12.dp
        val pagerHeight = cardSize * UiTokens.CarouselFocusedScale + pagerVerticalPad * 2

        LazyColumn(
            state = tierListState,
            contentPadding = PaddingValues(
                top = if (compactHeight) 4.dp else 6.dp,
                bottom = if (compactHeight) 14.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("${testTagPrefix}_tier_list")
        ) {
            itemsIndexed(
                items = tiers,
                key = { _, grp -> "${testTagPrefix}_tier_${grp.tier.id}" }
            ) { tierIdx, group ->
                val isTierActive = tierIdx == activeTierIndex
                val rememberedId = rememberedTileIdByTier[group.tier.id]
                val preferredId = if (isTierActive) highlightedTileId else rememberedId
                val activeIndexInTier = group.tiles.indexOfFirst { it.id == preferredId }
                    .coerceAtLeast(0)

                TierCarouselSection(
                    group = group,
                    isTierActive = isTierActive,
                    tierCount = tiers.size,
                    activeIndexInTier = activeIndexInTier,
                    highlightedTileId = highlightedTileId,
                    cardSize = cardSize,
                    pageSpacing = pageSpacing,
                    sidePadding = sidePadding,
                    pagerHeight = pagerHeight,
                    pagerVerticalPad = pagerVerticalPad,
                    compactHeight = compactHeight,
                    floatBobDp = floatBobDp,
                    isControllerMode = isControllerMode,
                    buttonGlyphStyle = buttonGlyphStyle,
                    onHighlightTile = onHighlightTile,
                    onOpenTile = onOpenTile,
                    testTagPrefix = testTagPrefix
                )
            }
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
    pagerHeight: Dp,
    pagerVerticalPad: Dp,
    compactHeight: Boolean,
    floatBobDp: Float,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    testTagPrefix: String
) {
    val accent = LocalAccentColor.current
    val tierAccent = remember(group.tier.accentHex, accent) {
        DynamicPaletteExtractor.parseColorSafe(group.tier.accentHex, accent)
    }
    val tierFocusFactor by animateFloatAsState(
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
            .fillMaxWidth()
            .testTag("${testTagPrefix}_tier_section_${group.tier.id}"),
        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 2.dp else 4.dp)
    ) {
        TierSectionHeader(
            tier = group.tier,
            tierAccent = tierAccent,
            isActive = isTierActive,
            activePosition = activeIndexInTier + 1,
            itemCount = tiles.size,
            showVerticalNavHint = isTierActive && tierCount > 1,
            compact = compactHeight,
            onClick = {
                val target = tiles.getOrNull(activeIndexInTier) ?: tiles.firstOrNull()
                if (target != null) onHighlightTile(target.id)
            },
            modifier = Modifier.testTag("${testTagPrefix}_tier_header_${group.tier.id}")
        )

        key(pagerKey) {
            val pagerState = rememberPagerState(
                initialPage = activeIndexInTier.coerceIn(0, (tiles.size - 1).coerceAtLeast(0)),
                pageCount = { tiles.size }
            )
            val coroutineScope = rememberCoroutineScope()
            val latestTiles by rememberUpdatedState(tiles)
            val latestHighlightedId by rememberUpdatedState(highlightedTileId)
            var userDragged by remember { mutableStateOf(false) }

            LaunchedEffect(pagerState.interactionSource) {
                pagerState.interactionSource.interactions.collect { interaction ->
                    if (interaction is DragInteraction.Start) {
                        userDragged = true
                    }
                }
            }

            LaunchedEffect(activeIndexInTier, isTierActive, tiles) {
                val clamped = activeIndexInTier.coerceIn(0, (tiles.size - 1).coerceAtLeast(0))
                if (clamped != pagerState.currentPage) {
                    pagerState.animateScrollToPage(
                        page = clamped,
                        animationSpec = ConsoleMotion.CarouselSnapSpring
                    )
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

            val density = LocalDensity.current
            val cardSizePx = with(density) { cardSize.toPx() }
            val floatBobPx = with(density) { floatBobDp.dp.toPx() }
            val activeLiftPx = with(density) { (if (compactHeight) -3.dp else -5.dp).toPx() }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fixed(cardSize),
                    pageSpacing = pageSpacing,
                    contentPadding = PaddingValues(
                        horizontal = sidePadding,
                        vertical = pagerVerticalPad
                    ),
                    beyondViewportPageCount = 3,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pagerHeight)
                        .testTag("${testTagPrefix}_tier_pager_${group.tier.id}")
                ) { page ->
                    val console = tiles[page]
                    val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                    val absOffset = signedOffset.absoluteValue
                    val focusFraction = (1f - absOffset.coerceIn(0f, 1f))

                    val activeScale = when {
                        absOffset <= 1f -> lerp(UiTokens.CarouselFocusedScale, 0.88f, absOffset)
                        absOffset <= 2f -> lerp(0.88f, 0.76f, absOffset - 1f)
                        else -> lerp(0.76f, 0.68f, (absOffset - 2f).coerceAtMost(1f))
                    }
                    val inactiveScale = when {
                        absOffset <= 1f -> lerp(0.91f, 0.81f, absOffset)
                        absOffset <= 2f -> lerp(0.81f, 0.72f, absOffset - 1f)
                        else -> lerp(0.72f, 0.64f, (absOffset - 2f).coerceAtMost(1f))
                    }
                    val scale = lerp(inactiveScale, activeScale, tierFocusFactor)

                    val activeAlpha = when {
                        absOffset <= 1f -> lerp(1f, 0.84f, absOffset)
                        absOffset <= 2f -> lerp(0.84f, 0.64f, absOffset - 1f)
                        else -> lerp(0.64f, 0.35f, (absOffset - 2f).coerceAtMost(1f))
                    }
                    val inactiveAlpha = when {
                        absOffset <= 1f -> lerp(0.74f, 0.56f, absOffset)
                        absOffset <= 2f -> lerp(0.56f, 0.42f, absOffset - 1f)
                        else -> lerp(0.42f, 0.24f, (absOffset - 2f).coerceAtMost(1f))
                    }
                    val cardAlpha = lerp(inactiveAlpha, activeAlpha, tierFocusFactor)

                    // Gentle inward perspective pull on ±2 outer cards keeps visual gaps uniform across all 5 cards
                    val inwardPullPx = when {
                        absOffset <= 1f -> 0f
                        absOffset <= 2f -> -signedOffset.sign * cardSizePx * 0.165f * (absOffset - 1f)
                        else -> -signedOffset.sign * cardSizePx * (0.165f + (absOffset - 2f).coerceAtMost(1f) * 0.22f)
                    }

                    val floatWeight = focusFraction * focusFraction * tierFocusFactor
                    val hoverTranslationY = (activeLiftPx + floatBobPx) * floatWeight

                    val isCentered = page == pagerState.currentPage &&
                        pagerState.currentPageOffsetFraction.absoluteValue < 0.25f
                    val isFocusedCard = isTierActive && isCentered
                    val cardFocusRequester = remember(console.id) { FocusRequester() }

                    LaunchedEffect(isFocusedCard, isControllerMode, pagerState.isScrollInProgress) {
                        if (isControllerMode && isFocusedCard && !pagerState.isScrollInProgress) {
                            runCatching { cardFocusRequester.requestFocus() }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(cardSize)
                            .zIndex((3f - absOffset.coerceAtMost(3f)) * 10f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = inwardPullPx
                                translationY = hoverTranslationY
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
                            onClick = {
                                if (isFocusedCard) {
                                    onOpenTile(console.id)
                                } else {
                                    onHighlightTile(console.id)
                                    if (!isCentered) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(
                                                page = page,
                                                animationSpec = ConsoleMotion.CarouselSnapSpring
                                            )
                                        }
                                    }
                                }
                            },
                            onDoubleClickOrOpen = { onOpenTile(console.id) },
                            compact = compactHeight || cardSize < 126.dp,
                            isControllerMode = isControllerMode,
                            buttonGlyphStyle = buttonGlyphStyle,
                            modifier = Modifier
                                .fillMaxSize()
                                .aspectRatio(1f)
                                .testTag("carousel_card_${console.id}")
                        )
                    }
                }

                // Compact position indicator dots for the active tier
                if (isTierActive && tiles.size > 1) {
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp, bottom = if (compactHeight) 2.dp else 4.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeTile = tiles.getOrNull(pagerState.currentPage)
                        val dotAccent = activeTile?.let {
                            DynamicPaletteExtractor.parseColorSafe(it.accentHex, tierAccent)
                        } ?: tierAccent

                        if (tiles.size <= 14) {
                            tiles.forEachIndexed { idx, _ ->
                                val active = idx == pagerState.currentPage
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 16.dp else 5.dp,
                                    animationSpec = ConsoleMotion.DpContainerSpring,
                                    label = "tierDotW"
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (active) dotAccent else InfinityColors.BorderSubtle,
                                    animationSpec = ConsoleMotion.MicroColorSpec,
                                    label = "tierDotC"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(5.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        } else {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${tiles.size}",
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeBg by animateColorAsState(
        targetValue = if (isActive) tierAccent.copy(alpha = 0.24f) else InfinityColors.ObsidianContainer.copy(alpha = 0.72f),
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "tierBadgeBg"
    )
    val badgeBorder by animateColorAsState(
        targetValue = if (isActive) tierAccent.copy(alpha = 0.78f) else InfinityColors.HairlineBorder,
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "tierBadgeBorder"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isActive) InfinityColors.TextPrimary else InfinityColors.TextSecondary.copy(alpha = 0.75f),
        animationSpec = ConsoleMotion.MicroColorSpec,
        label = "tierTitleColor"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Brand / Category badge pill
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeBorder)
        ) {
            Text(
                text = tier.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                color = if (isActive) InfinityColors.TextPrimary else tierAccent.copy(alpha = 0.75f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        // Tier display title
        Text(
            text = tier.title,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
                                tierAccent.copy(alpha = 0.55f),
                                tierAccent.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                InfinityColors.HairlineBorder.copy(alpha = 0.7f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        // Compact position / count indicator pill
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = if (isActive) tierAccent.copy(alpha = 0.15f) else InfinityColors.ObsidianBase.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, if (isActive) tierAccent.copy(alpha = 0.45f) else InfinityColors.HairlineBorder)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                if (showVerticalNavHint) {
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = "Switch brand tier",
                        tint = tierAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = if (isActive) "$activePosition / $itemCount" else "$itemCount",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive) tierAccent else InfinityColors.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
