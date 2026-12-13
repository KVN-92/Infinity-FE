package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.display.ConsoleBrandTier
import com.infinityfe.app.display.ConsoleTierGroup
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.classifyBrandTier
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.platformGlassPalette
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.abs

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
 * 3D Cylindrical Extruded-Box Carousel Stage (+ Poster Grid & Compact List modes) for Local Library
 * and RomM platforms:
 * - Centered ~1.45x hero console card flanked by up to 3 previous and 3 next progressively smaller
 *   3D extruded console boxes (`-3, -2, -1, [0], +1, +2, +3`)
 * - Seamless circular ring loop when 7+ systems are visible (linear non-duplicating arc for 1–6)
 * - Clean minimal stage floor with soft elliptical ground shadows only (no `< >` arrows or dots)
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
    headerEndInset: Dp = 88.dp,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("${testTagPrefix}_tiered_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasBrandFilterRow) {
            val brandFilterOptions = remember(availableTiers) {
                listOf<Pair<String?, String>>(null to "All Systems") +
                    availableTiers.map { group -> group.tier.id to shortBrandFilterLabel(group.tier) }
            }
            val selectedBrandIndex = remember(brandFilterOptions, activeBrandFilterId) {
                brandFilterOptions.indexOfFirst { it.first == activeBrandFilterId }.coerceAtLeast(0)
            }
            val brandPillListState = rememberLazyListState()
            LaunchedEffect(selectedBrandIndex, brandFilterOptions.size) {
                if (brandFilterOptions.isNotEmpty()) {
                    brandPillListState.smartCenterScrollToItem(selectedBrandIndex)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = headerEndInset.coerceAtLeast(20.dp), vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShoulderBumperStepCap(
                    isLeft = true,
                    canStep = selectedBrandIndex > 0,
                    accent = unifiedAccent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = {
                        if (selectedBrandIndex > 0) {
                            onSelectBrandFilter?.invoke(brandFilterOptions[selectedBrandIndex - 1].first)
                        }
                    },
                    testTag = "${testTagPrefix}_brand_filter_lb"
                )
                LazyRow(
                    state = brandPillListState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .focusProperties { canFocus = false },
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(
                        items = brandFilterOptions,
                        key = { _, (id, _) -> LazyLayoutKeys.brandFilterPill(testTagPrefix, id) },
                        contentType = { _, _ -> "brand_filter_pill" }
                    ) { _, (filterId, label) ->
                        val tagSuffix = filterId?.lowercase() ?: "all"
                        BrandFilterChipPill(
                            label = label,
                            selected = activeBrandFilterId == filterId,
                            accent = unifiedAccent,
                            secondaryAccent = secondaryAccent,
                            onClick = { onSelectBrandFilter?.invoke(filterId) },
                            modifier = Modifier.testTag("${testTagPrefix}_brand_filter_$tagSuffix")
                        )
                    }
                }
                ShoulderBumperStepCap(
                    isLeft = false,
                    canStep = selectedBrandIndex < brandFilterOptions.lastIndex,
                    accent = unifiedAccent,
                    glyphStyle = buttonGlyphStyle,
                    onStep = {
                        if (selectedBrandIndex < brandFilterOptions.lastIndex) {
                            onSelectBrandFilter?.invoke(brandFilterOptions[selectedBrandIndex + 1].first)
                        }
                    },
                    testTag = "${testTagPrefix}_brand_filter_rb"
                )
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
                    val stageMaxWidth = maxWidth
                    val compactHeight = maxHeight < 250.dp
                    val shadowReserve = if (compactHeight) 14.dp else 20.dp
                    val shadowGap = if (compactHeight) 5.dp else 8.dp
                    val targetHeroHeight = ((maxHeight - shadowReserve - shadowGap) * 0.87f)
                        .coerceIn(112.dp, 360.dp)
                    val heroCardSize = computeMaxHeroSlotWidthDp(
                        stageMaxWidth = stageMaxWidth,
                        maxHeroHeight = targetHeroHeight,
                        dominantAspect = 1.0f
                    ).coerceIn(104.dp, 356.dp)

                    val activeConsole = tiles.getOrNull(activeIndex) ?: tiles.first()
                    val activeConsoleGlass = remember(activeConsole.silhouetteId, activeConsole.accentHex) {
                        platformGlassPalette(activeConsole.silhouetteId, activeConsole.accentHex)
                    }
                    val spotlightPrimary = remember(activeConsoleGlass.rimGlow, unifiedAccent) {
                        lerp(activeConsoleGlass.rimGlow, unifiedAccent, 0.35f)
                    }

                    val density = LocalDensity.current
                    val latestHighlightedId by rememberUpdatedState(highlightedTileId)

                    key(pagerKey) {
                        Cylindrical3DBoxCarouselStage(
                            items = tiles,
                            activeIndex = activeIndex,
                            itemKey = { it.id },
                            stageMaxWidth = stageMaxWidth,
                            maxCardHeight = heroCardSize,
                            heroSlotWidth = heroCardSize,
                            shadowHeight = shadowReserve,
                            shadowGap = shadowGap,
                            hasPendingPagination = false,
                            spotlightPrimaryColor = spotlightPrimary,
                            spotlightSecondaryColor = secondaryAccent,
                            pagerTestTag = "${testTagPrefix}_tier_pager_all",
                            onSelectIndex = { idx ->
                                val target = tiles.getOrNull(idx)
                                if (target != null && target.id != latestHighlightedId) {
                                    onHighlightTile(target.id)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) { render ->
                            val console = render.item
                            val isCentered = render.isCentered
                            val projection = render.projection
                            val hoverStates = render.hoverStates
                            val applyHover = abs(projection.signedOffset) < 0.95f
                            val requestCenterOrActivate = render.requestCenterOrActivate
                            val cardFocusRequester = remember(console.id) { FocusRequester() }
                            val glass = remember(console.silhouetteId, console.accentHex) {
                                platformGlassPalette(console.silhouetteId, console.accentHex)
                            }
                            val cardClipShape = RoundedCornerShape(18.dp)

                            LaunchedEffect(isCentered, isControllerMode) {
                                if (isControllerMode && isCentered) {
                                    runCatching { cardFocusRequester.requestFocus() }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(heroCardSize)
                                    .height(heroCardSize)
                                    .graphicsLayer {
                                        cameraDistance = 14f * density.density
                                        scaleX = projection.scale
                                        scaleY = projection.scale
                                        alpha = projection.alpha
                                        if (applyHover) {
                                            val absOff = abs(projection.signedOffset)
                                            val focusFraction = (1f - absOff.coerceIn(0f, 1f))
                                            val floatWeight = focusFraction * focusFraction * hoverStates.damp.value
                                            rotationY = projection.rotationYDeg + (hoverStates.tiltYDeg.value * floatWeight)
                                            rotationZ = hoverStates.tiltZDeg.value * floatWeight
                                            rotationX = hoverStates.tiltXDeg.value * floatWeight
                                            translationY = hoverStates.bobDp.value * density.density * floatWeight
                                            compositingStrategy = CompositingStrategy.Offscreen
                                        } else {
                                            rotationY = projection.rotationYDeg
                                            rotationZ = 0f
                                            rotationX = 0f
                                            translationY = 0f
                                        }
                                    }
                                    .drawExtruded3DBoxSpine(
                                        extrudedSpinePxProvider = { projection.extrudedSpinePx },
                                        spineSideSignProvider = { projection.spineSideSign },
                                        glass = glass,
                                        cornerInsetDp = if (compactHeight) 8.dp else 10.dp
                                    )
                                    .focusRequester(cardFocusRequester)
                                    .onFocusChanged { state ->
                                        if (state.isFocused && isControllerMode && isCentered && console.id != latestHighlightedId) {
                                            onHighlightTile(console.id)
                                        }
                                    }
                            ) {
                                ConsoleCard(
                                    console = console,
                                    isSelected = isCentered,
                                    onClick = {
                                        requestCenterOrActivate {
                                            onOpenTile(console.id)
                                        }
                                    },
                                    onDoubleClickOrOpen = { onOpenTile(console.id) },
                                    compact = compactHeight || heroCardSize < 132.dp,
                                    isControllerMode = isControllerMode,
                                    buttonGlyphStyle = buttonGlyphStyle,
                                    accentOverride = unifiedAccent,
                                    cornerSecondaryColor = secondaryAccent,
                                    modifier = Modifier
                                        .width(heroCardSize)
                                        .height(heroCardSize)
                                        .testTag("carousel_card_${console.id}")
                                )
                                if (projection.dimAlpha > 0.005f) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(cardClipShape)
                                            .background(InfinityColors.OledBlack.copy(alpha = projection.dimAlpha))
                                    )
                                }
                            }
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
    LockedPagedGridStage(
        items = tiles,
        selectedIndex = activeIndex,
        stageTestTag = "${testTagPrefix}_console_poster_grid",
        columns = LOCKED_GRID_COLUMNS,
        rows = LOCKED_GRID_ROWS,
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = topInset, bottom = 8.dp),
        columnSpacing = 10.dp,
        rowSpacing = 8.dp,
        accent = accent,
        secondaryAccent = secondaryAccent,
        onSelectIndex = { idx ->
            tiles.getOrNull(idx)?.let { onHighlightTile(it.id) }
        },
        modifier = modifier.fillMaxSize()
    ) { console, _ ->
        val isSelected = console.id == highlightedTileId ||
            (highlightedTileId == null && tiles.firstOrNull()?.id == console.id)
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val squareSize = minOf(maxWidth, maxHeight)
            ConsoleCard(
                console = console,
                isSelected = isSelected,
                compact = squareSize < 138.dp,
                isControllerMode = isControllerMode,
                buttonGlyphStyle = buttonGlyphStyle,
                accentOverride = accent,
                cornerSecondaryColor = secondaryAccent,
                onClick = {
                    if (isSelected) onOpenTile(console.id) else onHighlightTile(console.id)
                },
                onDoubleClickOrOpen = { onOpenTile(console.id) },
                modifier = Modifier
                    .width(squareSize)
                    .height(squareSize)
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
    LockedPagedListStage(
        items = tiles,
        selectedIndex = activeIndex,
        stageTestTag = "${testTagPrefix}_console_compact_list",
        rowsPerPage = LOCKED_LIST_ROWS,
        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = topInset, bottom = 10.dp),
        rowSpacing = 6.dp,
        accent = accent,
        secondaryAccent = secondaryAccent,
        onSelectIndex = { idx ->
            tiles.getOrNull(idx)?.let { onHighlightTile(it.id) }
        },
        modifier = modifier.fillMaxSize()
    ) { console, _ ->
        val isSelected = console.id == highlightedTileId ||
            (highlightedTileId == null && tiles.firstOrNull()?.id == console.id)
        val glass = remember(console.silhouetteId, console.accentHex) {
            platformGlassPalette(console.silhouetteId, console.accentHex)
        }
        val rowShape = RoundedCornerShape(12.dp)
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
                .fillMaxSize()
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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF07090F),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) glass.rimGlow.copy(alpha = 0.55f) else Color(0xFF242B3B)
                    ),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1.36f)
                        .widthIn(max = 58.dp)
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
                    verticalArrangement = Arrangement.Center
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
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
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
