package com.infinityfe.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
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
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.classifyBrandTier
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.platformGlassPalette
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

fun orderFlatCoverflowTiles(
    tiers: List<ConsoleTierGroup>,
    activeBrandFilterId: String?
): List<ConsoleTileInfo> {
    val nonEmpty = tiers.filter { it.tiles.isNotEmpty() }
    if (activeBrandFilterId != null) {
        val matched = nonEmpty.firstOrNull { it.tier.id == activeBrandFilterId }?.tiles
        if (!matched.isNullOrEmpty()) return matched
    }
    val all = nonEmpty.flatMap { it.tiles }
    val platforms = all.filter { it.kind == ConsoleTileKind.ROM_PLATFORM }
    val folders = all.filter { it.kind != ConsoleTileKind.ROM_PLATFORM }
    return platforms + folders
}

private fun shortBrandFilterLabel(tier: ConsoleBrandTier): String = when (tier) {
    ConsoleBrandTier.QUICK_VIEWS -> "Folders"
    ConsoleBrandTier.PLAYSTATION -> "PlayStation"
    ConsoleBrandTier.NINTENDO -> "Nintendo"
    ConsoleBrandTier.SEGA -> "Sega"
    ConsoleBrandTier.XBOX_MICROSOFT -> "Xbox"
    ConsoleBrandTier.ATARI_ARCADE_OTHER -> "Arcade"
}

/**
 * Single continuous 3D Perspective Coverflow stage for Local Library and RomM platforms:
 * - Centered hero console card flanked by inward-tilted perspective neighbor cards
 * - Downward floor mirror reflections and 3 concentric Cyan/Violet pedestal rings
 * - Discreet brand/folder filter strip above stage (controller Up/Down or L1/R1 cycles)
 * - Crisp `< • ○ ○ ○ >` stage pagination strip below rings
 */
@Composable
fun TieredConsolesCarouselView(
    tiers: List<ConsoleTierGroup>,
    highlightedTileId: String?,
    @Suppress("UNUSED_PARAMETER") rememberedTileIdByTier: Map<String, String>,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.XBOX,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    testTagPrefix: String = "consoles",
    headerEndInset: Dp = 104.dp,
    accentOverride: Color? = null,
    secondaryAccentOverride: Color = LocalSecondaryAccentColor.current,
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    layoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    modifier: Modifier = Modifier
) {
    if (tiers.isEmpty()) return
    val unifiedAccent = accentOverride ?: LocalAccentColor.current
    val secondaryAccent = if (accentOverride != null && secondaryAccentOverride == InfinityColors.DefaultAccent) {
        InfinityColors.HolographicViolet
    } else {
        secondaryAccentOverride
    }
    val availableTiers = remember(tiers) { tiers.filter { it.tiles.isNotEmpty() } }
    val tiles = remember(availableTiers, activeBrandFilterId) {
        orderFlatCoverflowTiles(availableTiers, activeBrandFilterId)
    }
    if (tiles.isEmpty()) return

    val activeIndex = remember(tiles, highlightedTileId) {
        tiles.indexOfFirst { it.id == highlightedTileId }.coerceAtLeast(0)
    }
    val hasBrandFilterRow = availableTiers.size > 1 && onSelectBrandFilter != null

    val hoverTransition = rememberInfiniteTransition(label = "${testTagPrefix}CoverflowHover")
    val floatBobDpState = hoverTransition.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CoverflowFloatY"
    )
    val floatTiltYDegState = hoverTransition.animateFloat(
        initialValue = -5.2f,
        targetValue = 5.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CoverflowTiltY"
    )
    val floatTiltZDegState = hoverTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CoverflowTiltZ"
    )
    val floatTiltXDegState = hoverTransition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${testTagPrefix}CoverflowTiltX"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("${testTagPrefix}_tiered_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasBrandFilterRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = headerEndInset, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandFilterChipPill(
                    label = "All Systems",
                    selected = activeBrandFilterId == null,
                    accent = unifiedAccent,
                    secondaryAccent = secondaryAccent,
                    onClick = { onSelectBrandFilter?.invoke(null) },
                    modifier = Modifier.testTag("${testTagPrefix}_brand_filter_all")
                )
                availableTiers.forEach { group ->
                    BrandFilterChipPill(
                        label = shortBrandFilterLabel(group.tier),
                        selected = activeBrandFilterId == group.tier.id,
                        accent = unifiedAccent,
                        secondaryAccent = secondaryAccent,
                        onClick = { onSelectBrandFilter?.invoke(group.tier.id) },
                        modifier = Modifier.testTag("${testTagPrefix}_brand_filter_${group.tier.id.lowercase()}")
                    )
                }
            }
        }

        when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID -> {
                HolographicConsolePosterGrid(
                    tiles = tiles,
                    activeIndex = activeIndex,
                    highlightedTileId = highlightedTileId,
                    isControllerMode = isControllerMode,
                    buttonGlyphStyle = buttonGlyphStyle,
                    accent = unifiedAccent,
                    secondaryAccent = secondaryAccent,
                    topInset = if (hasBrandFilterRow) 4.dp else 46.dp,
                    testTagPrefix = testTagPrefix,
                    onHighlightTile = onHighlightTile,
                    onOpenTile = onOpenTile,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            GameBrowseLayoutMode.COMPACT_LIST -> {
                HolographicConsoleCompactList(
                    tiles = tiles,
                    activeIndex = activeIndex,
                    highlightedTileId = highlightedTileId,
                    accent = unifiedAccent,
                    secondaryAccent = secondaryAccent,
                    topInset = if (hasBrandFilterRow) 4.dp else 46.dp,
                    testTagPrefix = testTagPrefix,
                    onHighlightTile = onHighlightTile,
                    onOpenTile = onOpenTile,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            GameBrowseLayoutMode.COVERFLOW_3D -> {
                val pagerKey = remember(activeBrandFilterId, tiles) {
                    "${activeBrandFilterId ?: "all"}_${tiles.joinToString(",") { it.id }}"
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
            val metrics = LocalThorDisplayMetrics.current
            val stageMaxWidth = maxWidth
            val compactHeight = maxHeight < 250.dp
            val dotsReserve = if (compactHeight) 24.dp else 32.dp
            val shadowReserve = if (compactHeight) 16.dp else 24.dp
            val stageHeight = (maxHeight - dotsReserve - 8.dp).coerceAtLeast(136.dp)
            val maxCardSize = ((stageHeight - shadowReserve) / 1.13f).coerceIn(112.dp, 232.dp)
            val widthBoundCardSize = (stageMaxWidth / 3.35f).coerceIn(104.dp, 224.dp)
            val cardWidth = minOf(maxCardSize, widthBoundCardSize).coerceIn(104.dp, 224.dp)
            val cardHeight = cardWidth
            val cardSpacing = (cardWidth * 0.09f).coerceIn(8.dp, 18.dp)
            val sidePadding = ((stageMaxWidth - cardWidth) / 2f).coerceAtLeast(0.dp)

            key(pagerKey) {
                val latestTiles by rememberUpdatedState(tiles)
                val latestHighlightedId by rememberUpdatedState(highlightedTileId)
                val pagerState = rememberPagerState(
                    initialPage = activeIndex.coerceIn(0, (tiles.size - 1).coerceAtLeast(0)),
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

                LaunchedEffect(activeIndex, tiles) {
                    val count = pagerState.pageCount
                    if (tiles.isEmpty() || count <= 0) return@LaunchedEffect
                    val clamped = activeIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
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
                val cardWidthPx = with(density) { cardWidth.toPx() }
                val hoverDampingState = animateFloatAsState(
                    targetValue = if (pagerState.isScrollInProgress) 0.15f else 1f,
                    animationSpec = ConsoleMotion.MicroFloatSpec,
                    label = "coverflowHoverDamp"
                )

                val stepCarousel: (Int) -> Unit = { delta ->
                    if (tiles.isNotEmpty()) {
                        val nextIdx = (activeIndex + delta).mod(tiles.size)
                        val target = tiles[nextIdx]
                        onHighlightTile(target.id)
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = nextIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(cardWidth),
                            pageSpacing = cardSpacing,
                            contentPadding = PaddingValues(horizontal = sidePadding),
                            beyondViewportPageCount = 3,
                            flingBehavior = horizontalFlingBehavior,
                            verticalAlignment = Alignment.CenterVertically,
                            key = { pageIdx ->
                                val tileId = latestTiles.getOrNull(pageIdx)?.id ?: "missing_$pageIdx"
                                "coverflow_$tileId"
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(1f)
                                .testTag("${testTagPrefix}_tier_pager_all")
                        ) { page ->
                            val console = latestTiles.getOrNull(page) ?: return@HorizontalPager
                            val isCentered = page == activeIndex
                            val zOrderIndex = (4 - (page - activeIndex).absoluteValue.coerceAtMost(4)) * 10f
                            val cardFocusRequester = remember(console.id) { FocusRequester() }
                            val glass = remember(console.silhouetteId, console.accentHex) {
                                platformGlassPalette(console.silhouetteId, console.accentHex)
                            }

                            LaunchedEffect(isCentered, isControllerMode, pagerState.isScrollInProgress) {
                                if (isControllerMode && isCentered && !pagerState.isScrollInProgress) {
                                    runCatching { cardFocusRequester.requestFocus() }
                                }
                            }

                            val handleCardActivate = {
                                if (isCentered) {
                                    onOpenTile(console.id)
                                } else {
                                    onHighlightTile(console.id)
                                    if (page in 0 until pagerState.pageCount) {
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
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .graphicsLayer {
                                            val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                            val pageOffset = -signedOffset
                                            val absOffset = signedOffset.absoluteValue
                                            val focusFraction = (1f - absOffset.coerceIn(0f, 1f))

                                            cameraDistance = 14f * density.density
                                            val floatWeight = focusFraction * focusFraction * hoverDampingState.value
                                            rotationY = (pageOffset.coerceIn(-2.2f, 2.2f) * 22f) + (floatTiltYDegState.value * floatWeight)
                                            rotationZ = floatTiltZDegState.value * floatWeight
                                            rotationX = floatTiltXDegState.value * floatWeight

                                            val scale = when {
                                                absOffset <= 1f -> lerp(1.08f, 0.88f, absOffset)
                                                absOffset <= 2f -> lerp(0.88f, 0.76f, absOffset - 1f)
                                                else -> lerp(0.76f, 0.66f, (absOffset - 2f).coerceAtMost(1f))
                                            }
                                            val cardAlpha = when {
                                                absOffset <= 1f -> lerp(1.0f, 0.90f, absOffset)
                                                absOffset <= 2f -> lerp(0.90f, 0.72f, absOffset - 1f)
                                                else -> lerp(0.72f, 0.34f, (absOffset - 2f).coerceAtMost(1f))
                                            }
                                            val arcPullPx = -signedOffset * cardWidthPx * 0.08f
                                            val bobPx = floatBobDpState.value * density.density * floatWeight

                                            scaleX = scale
                                            scaleY = scale
                                            translationX = arcPullPx
                                            translationY = bobPx
                                            alpha = cardAlpha
                                        }
                                        .focusRequester(cardFocusRequester)
                                        .onFocusChanged { state ->
                                            if (state.isFocused && isControllerMode && !pagerState.isScrollInProgress && console.id != latestHighlightedId) {
                                                onHighlightTile(console.id)
                                            }
                                        }
                                ) {
                                    ConsoleCard(
                                        console = console,
                                        isSelected = isCentered,
                                        onClick = handleCardActivate,
                                        onDoubleClickOrOpen = { onOpenTile(console.id) },
                                        compact = compactHeight || cardWidth < 132.dp,
                                        isControllerMode = isControllerMode,
                                        buttonGlyphStyle = buttonGlyphStyle,
                                        accentOverride = unifiedAccent,
                                        cornerSecondaryColor = secondaryAccent,
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .height(cardHeight)
                                            .testTag("carousel_card_${console.id}")
                                    )
                                }

                                Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 10.dp))

                                // Soft ambient floor shadow beneath each console card (reacts gently to center float height)
                                Canvas(
                                    modifier = Modifier
                                        .width(cardWidth * 0.88f)
                                        .height(shadowReserve)
                                        .graphicsLayer {
                                            val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                            val absOffset = signedOffset.absoluteValue
                                            val focusFraction = (1f - absOffset.coerceIn(0f, 1f))
                                            val floatWeight = focusFraction * focusFraction * hoverDampingState.value
                                            val normalizedBob = (floatBobDpState.value / 5.5f) * floatWeight
                                            val arcPullPx = -signedOffset * cardWidthPx * 0.08f
                                            translationX = arcPullPx
                                            scaleX = (1f + normalizedBob * 0.09f) * lerp(1.06f, 0.80f, absOffset.coerceIn(0f, 1f))
                                            scaleY = 1f + normalizedBob * 0.06f
                                            alpha = lerp(1f, 0.35f, (absOffset / 2f).coerceIn(0f, 1f)) * (1f + normalizedBob * 0.14f).coerceIn(0.7f, 1.15f)
                                        }
                                ) {
                                    val cx = size.width * 0.5f
                                    val cy = size.height * 0.52f
                                    val rx = size.width * 0.48f
                                    val ry = size.height * 0.44f
                                    drawOval(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = if (isCentered) 0.72f else 0.50f),
                                                Color.Black.copy(alpha = if (isCentered) 0.36f else 0.22f),
                                                Color.Transparent
                                            ),
                                            center = Offset(cx, cy),
                                            radius = rx
                                        ),
                                        topLeft = Offset(cx - rx, cy - ry),
                                        size = Size(rx * 2f, ry * 2f)
                                    )
                                    if (isCentered) {
                                        drawOval(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    glass.rimGlow.copy(alpha = 0.11f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(cx, cy),
                                                radius = rx * 0.72f
                                            ),
                                            topLeft = Offset(cx - rx * 0.72f, cy - ry * 0.65f),
                                            size = Size(rx * 1.44f, ry * 1.30f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom `< • ○ ○ ○ >` stage pagination dots
                    CoverflowPaginationStrip(
                        totalItems = tiles.size,
                        activeIndex = activeIndex,
                        accent = unifiedAccent,
                        secondaryAccent = secondaryAccent,
                        compact = compactHeight || metrics.isCompactDisplay,
                        onStep = stepCarousel,
                        onJumpToIndex = { targetIdx ->
                            val targetTile = tiles.getOrNull(targetIdx)
                            if (targetTile != null) {
                                onHighlightTile(targetTile.id)
                                coroutineScope.launch {
                                    runCatching {
                                        pagerState.animateScrollToPage(
                                            page = targetIdx,
                                            animationSpec = ConsoleMotion.CarouselSnapSpring
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.padding(bottom = if (compactHeight) 2.dp else 6.dp)
                    )
                }
            }
        }
            }
        }
    }
}

@Composable
private fun HolographicConsolePosterGrid(
    tiles: List<ConsoleTileInfo>,
    activeIndex: Int,
    highlightedTileId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle,
    accent: Color,
    secondaryAccent: Color,
    topInset: Dp,
    testTagPrefix: String,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    LaunchedEffect(activeIndex, tiles.size) {
        if (tiles.isNotEmpty() && activeIndex in tiles.indices) {
            gridState.smartCenterScrollToItem(activeIndex)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        state = gridState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topInset, bottom = 26.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("${testTagPrefix}_console_poster_grid")
    ) {
        items(items = tiles, key = { it.id }) { console ->
            val isSelected = console.id == highlightedTileId ||
                (highlightedTileId == null && tiles.firstOrNull()?.id == console.id)
            ConsoleCard(
                console = console,
                isSelected = isSelected,
                compact = true,
                isControllerMode = isControllerMode,
                buttonGlyphStyle = buttonGlyphStyle,
                accentOverride = accent,
                cornerSecondaryColor = secondaryAccent,
                onClick = {
                    if (isSelected) onOpenTile(console.id) else onHighlightTile(console.id)
                },
                onDoubleClickOrOpen = { onOpenTile(console.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("console_grid_card_${console.id}")
            )
        }
    }
}

@Composable
private fun HolographicConsoleCompactList(
    tiles: List<ConsoleTileInfo>,
    activeIndex: Int,
    highlightedTileId: String?,
    accent: Color,
    secondaryAccent: Color,
    topInset: Dp,
    testTagPrefix: String,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex, tiles.size) {
        if (tiles.isNotEmpty() && activeIndex in tiles.indices) {
            listState.smartCenterScrollToItem(activeIndex)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topInset, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("${testTagPrefix}_console_compact_list")
    ) {
        itemsIndexed(items = tiles, key = { _, item -> item.id }) { _, console ->
            val isSelected = console.id == highlightedTileId ||
                (highlightedTileId == null && tiles.firstOrNull()?.id == console.id)
            val glass = remember(console.silhouetteId, console.accentHex) {
                platformGlassPalette(console.silhouetteId, console.accentHex)
            }
            val rowShape = RoundedCornerShape(14.dp)
            Surface(
                shape = rowShape,
                color = if (isSelected) Color(0xFF0E131E).copy(alpha = 0.95f) else Color(0xFF090C13).copy(alpha = 0.84f),
                border = BorderStroke(
                    width = if (isSelected) 1.85.dp else 1.dp,
                    brush = if (isSelected) {
                        Brush.horizontalGradient(listOf(accent, secondaryAccent))
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF283042), InfinityColors.HairlineBorder)
                        )
                    }
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .focusProperties { canFocus = false }
                    .clickable {
                        if (isSelected) onOpenTile(console.id) else onHighlightTile(console.id)
                    }
                    .testTag("console_list_row_${console.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF07090F),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) glass.rimGlow.copy(alpha = 0.55f) else Color(0xFF242B3B)
                        ),
                        modifier = Modifier
                            .width(60.dp)
                            .height(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                        ) {
                            ConsoleSilhouette(
                                consoleId = console.silhouetteId,
                                accentColor = glass.rimGlow,
                                isFocused = isSelected,
                                kind = console.kind,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = formatShowcaseConsoleTitle(console),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = InfinityDisplayFont,
                                letterSpacing = 0.4.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = InfinityColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val tierSubtitle = console.subtitle?.takeIf { it.isNotBlank() }
                            ?: shortBrandFilterLabel(classifyBrandTier(console))
                        Text(
                            text = tierSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) accent.copy(alpha = 0.22f) else InfinityColors.ObsidianBase.copy(alpha = 0.65f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) accent.copy(alpha = 0.72f) else InfinityColors.HairlineBorder
                        )
                    ) {
                        Text(
                            text = formatShowcaseGameCount(console),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontFamily = InfinityMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) accent else InfinityColors.TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandFilterChipPill(
    label: String,
    selected: Boolean,
    accent: Color,
    secondaryAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.18f) else InfinityColors.ObsidianContainer.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.25.dp else 0.85.dp,
            brush = if (selected) {
                Brush.horizontalGradient(listOf(accent, secondaryAccent))
            } else {
                Brush.horizontalGradient(listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder))
            }
        ),
        modifier = modifier
            .clip(shape)
            .focusProperties { canFocus = false }
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HolographicStagePedestalRings(
    accent: Color,
    secondaryAccent: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.62f

        // Soft floor radial mist beneath center pedestal
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.24f),
                    secondaryAccent.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.45f
            ),
            topLeft = Offset(w * 0.04f, cy - h * 0.44f),
            size = Size(w * 0.92f, h * 0.88f)
        )

        // Outer wide Cyan/Violet elliptical ring
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accent.copy(alpha = 0.22f),
                    accent.copy(alpha = 0.72f),
                    secondaryAccent.copy(alpha = 0.56f),
                    accent.copy(alpha = 0.22f)
                )
            ),
            topLeft = Offset(w * 0.04f, cy - h * 0.36f),
            size = Size(w * 0.92f, h * 0.72f),
            style = Stroke(width = if (compact) 1.3.dp.toPx() else 1.7.dp.toPx())
        )

        // Middle concentric holographic ring
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.30f),
                    accent.copy(alpha = 0.88f),
                    secondaryAccent.copy(alpha = 0.30f)
                )
            ),
            topLeft = Offset(w * 0.17f, cy - h * 0.24f),
            size = Size(w * 0.66f, h * 0.48f),
            style = Stroke(width = if (compact) 1.1.dp.toPx() else 1.4.dp.toPx())
        )

        // Inner bright pedestal ring
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(accent, Color.White.copy(alpha = 0.75f), secondaryAccent)
            ),
            topLeft = Offset(w * 0.31f, cy - h * 0.13f),
            size = Size(w * 0.38f, h * 0.26f),
            style = Stroke(width = if (compact) 1.0.dp.toPx() else 1.3.dp.toPx())
        )
    }
}

@Composable
fun CoverflowPaginationStrip(
    totalItems: Int,
    activeIndex: Int,
    accent: Color,
    secondaryAccent: Color,
    compact: Boolean = false,
    onStep: (Int) -> Unit,
    onJumpToIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (totalItems <= 1) return
    val maxDots = 9
    val windowStart = when {
        totalItems <= maxDots -> 0
        else -> (activeIndex - maxDots / 2).coerceIn(0, totalItems - maxDots)
    }
    val windowEnd = (windowStart + minOf(totalItems, maxDots))

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = "Previous",
            tint = accent.copy(alpha = 0.85f),
            modifier = Modifier
                .size(if (compact) 16.dp else 18.dp)
                .clip(CircleShape)
                .focusProperties { canFocus = false }
                .clickable { onStep(-1) }
        )

        for (idx in windowStart until windowEnd) {
            val isActive = idx == activeIndex
            val dotSize = if (compact) 6.dp else 7.dp
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .then(
                        if (isActive) {
                            Modifier.background(
                                Brush.linearGradient(listOf(accent, secondaryAccent)),
                                CircleShape
                            )
                        } else {
                            Modifier.border(
                                width = 1.1.dp,
                                color = InfinityColors.TextMuted.copy(alpha = 0.65f),
                                shape = CircleShape
                            )
                        }
                    )
                    .focusProperties { canFocus = false }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onJumpToIndex(idx) }
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Next",
            tint = accent.copy(alpha = 0.85f),
            modifier = Modifier
                .size(if (compact) 16.dp else 18.dp)
                .clip(CircleShape)
                .focusProperties { canFocus = false }
                .clickable { onStep(1) }
        )
    }
}
