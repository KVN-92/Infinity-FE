package com.infinityfe.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.viewmodel.ConsoleTileInfo
import com.infinityfe.app.ui.viewmodel.ConsoleTileKind
import kotlin.math.abs

private fun smartFolderOrderRank(tile: ConsoleTileInfo): Int = when (tile.kind) {
    ConsoleTileKind.ALL_GAMES_FOLDER -> 0
    ConsoleTileKind.FAVORITES_FOLDER -> 1
    ConsoleTileKind.COLLECTIONS_FOLDER -> 2
    ConsoleTileKind.ANDROID_GAMES -> 3
    ConsoleTileKind.RECENT_FOLDER -> 4
    else -> 5
}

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
    val folders = all
        .filter { it.kind != ConsoleTileKind.ROM_PLATFORM }
        .sortedWith(
            compareBy<ConsoleTileInfo> { smartFolderOrderRank(it) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayName }
        )
    val platforms = all.filter { it.kind == ConsoleTileKind.ROM_PLATFORM }
    return folders + platforms
}

internal fun shortBrandFilterLabel(tier: ConsoleBrandTier): String = when (tier) {
    ConsoleBrandTier.QUICK_VIEWS -> "Folders"
    ConsoleBrandTier.PLAYSTATION -> "PlayStation"
    ConsoleBrandTier.NINTENDO -> "Nintendo"
    ConsoleBrandTier.SEGA -> "Sega"
    ConsoleBrandTier.XBOX_MICROSOFT -> "Xbox"
    ConsoleBrandTier.ATARI_ARCADE_OTHER -> "Arcade"
}

@Composable
fun TieredConsolesCarouselView(
    tiers: List<ConsoleTierGroup>,
    highlightedTileId: String?,
    isControllerMode: Boolean,
    buttonGlyphStyle: ButtonGlyphStyle = ButtonGlyphStyle.GENERIC,
    onHighlightTile: (String) -> Unit,
    onOpenTile: (String) -> Unit,
    testTagPrefix: String = "consoles",
    headerEndInset: Dp = 88.dp,
    accentOverride: Color? = null,
    secondaryAccentOverride: Color = LocalSecondaryAccentColor.current,
    activeBrandFilterId: String? = null,
    onSelectBrandFilter: ((String?) -> Unit)? = null,
    showInlineBrandFilterBar: Boolean = false,
    layoutMode: GameBrowseLayoutMode = GameBrowseLayoutMode.COVERFLOW_3D,
    topInsetOverride: Dp? = null,
    modifier: Modifier = Modifier
) {
    if (tiers.isEmpty()) return
    val unifiedAccent = accentOverride ?: LocalAccentColor.current
    val secondaryAccent = secondaryAccentOverride
    val availableTiers = remember(tiers) { tiers.filter { it.tiles.isNotEmpty() } }
    val tiles = remember(availableTiers, activeBrandFilterId) {
        orderFlatCoverflowTiles(availableTiers, activeBrandFilterId)
    }
    if (tiles.isEmpty()) return

    val activeIndex = remember(tiles, highlightedTileId) {
        tiles.indexOfFirst { it.id == highlightedTileId }.coerceAtLeast(0)
    }
    val hasBrandFilterRow = showInlineBrandFilterBar && availableTiers.size > 1 && onSelectBrandFilter != null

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

        val resolvedTopInset = topInsetOverride ?: if (hasBrandFilterRow) 4.dp else 18.dp
        when (layoutMode) {
            GameBrowseLayoutMode.POSTER_GRID -> {
                HolographicConsolePosterGrid(
                    tiles = tiles,
                    activeIndex = activeIndex,
                    highlightedTileId = highlightedTileId,
                    isControllerMode = isControllerMode,
                    accent = unifiedAccent,
                    secondaryAccent = secondaryAccent,
                    topInset = resolvedTopInset,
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
                    isControllerMode = isControllerMode,
                    accent = unifiedAccent,
                    secondaryAccent = secondaryAccent,
                    topInset = resolvedTopInset,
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
                    val shadowReserve = if (compactHeight) 24.dp else 44.dp
                    val shadowGap = if (compactHeight) 3.dp else 5.dp
                    val targetHeroHeight = ((maxHeight - shadowReserve - shadowGap) * 0.90f)
                        .coerceIn(108.dp, 376.dp)
                    val heroCardSize = computeMaxHeroSlotWidthDp(
                        stageMaxWidth = stageMaxWidth,
                        maxHeroHeight = targetHeroHeight,
                        dominantAspect = 1.0f
                    ).coerceIn(104.dp, 368.dp)

                    val activeConsole = tiles.getOrNull(activeIndex)
                    val activeBrandPrimary = remember(activeConsole?.accentHex, unifiedAccent) {
                        InfinityColors.parseHexColorOrNull(activeConsole?.accentHex) ?: unifiedAccent
                    }
                    val activeBrandSecondary = remember(activeConsole?.accentHex, activeBrandPrimary, secondaryAccent) {
                        if (InfinityColors.parseHexColorOrNull(activeConsole?.accentHex) != null) {
                            InfinityColors.complementarySecondaryForColor(activeBrandPrimary)
                        } else {
                            secondaryAccent
                        }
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
                            spotlightPrimaryColor = activeBrandPrimary,
                            spotlightSecondaryColor = activeBrandSecondary,
                            pagerTestTag = "${testTagPrefix}_tier_pager_all",
                            onSelectIndex = { idx ->
                                val target = tiles.getOrNull(idx)
                                if (target != null && target.id != latestHighlightedId) {
                                    onHighlightTile(target.id)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                            heroReflectionContent = { render ->
                                val console = render.item
                                val centerCalm = (1f - abs(render.projection.signedOffset) * 1.9f).coerceIn(0f, 1f)
                                val cardClipShape = RoundedCornerShape(if (compactHeight) 14.dp else 16.dp)
                                OledHeroFloorReflection(
                                    cardWidth = heroCardSize,
                                    fullCardHeight = heroCardSize,
                                    reflectionHeight = minOf(shadowReserve, heroCardSize * 0.28f),
                                    cardShape = cardClipShape,
                                    reflectionFadeProgress = centerCalm
                                ) {
                                    ConsoleCard(
                                        console = console,
                                        isSelected = true,
                                        onClick = {},
                                        compact = compactHeight || heroCardSize < 132.dp,
                                        accentOverride = unifiedAccent,
                                        cornerSecondaryColor = secondaryAccent,
                                        modifier = Modifier
                                            .width(heroCardSize)
                                            .height(heroCardSize)
                                    )
                                }
                            }
                        ) { render ->
                            val console = render.item
                            val isCentered = render.isCentered
                            val projectionProvider = render.projectionProvider
                            val requestCenterOrActivate = render.requestCenterOrActivate
                            val cardFocusRequester = remember(console.id) { FocusRequester() }
                            val cardClipShape = remember { RoundedCornerShape(16.dp) }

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
                                        val p = projectionProvider()
                                        cameraDistance = 14f * density.density
                                        scaleX = p.scale
                                        scaleY = p.scale
                                        alpha = p.alpha
                                        rotationY = p.rotationYDeg
                                    }
                                    .clip(cardClipShape)
                                    .drawWithContent {
                                        drawContent()
                                        val d = projectionProvider().dimAlpha
                                        if (d > 0.005f) {
                                            drawRect(Color(0xFF080A0E).copy(alpha = d))
                                        }
                                    }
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
                                    accentOverride = unifiedAccent,
                                    cornerSecondaryColor = secondaryAccent,
                                    modifier = Modifier
                                        .width(heroCardSize)
                                        .height(heroCardSize)
                                        .testTag("carousel_card_${console.id}")
                                )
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
        contentPadding = PaddingValues(start = 10.dp, end = 6.dp, top = topInset, bottom = 6.dp),
        columnSpacing = 8.dp,
        rowSpacing = 6.dp,
        accent = accent,
        secondaryAccent = secondaryAccent,
        isControllerMode = isControllerMode,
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
    isControllerMode: Boolean,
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
        contentPadding = PaddingValues(start = 10.dp, end = 6.dp, top = topInset, bottom = 8.dp),
        rowSpacing = 5.dp,
        accent = accent,
        secondaryAccent = secondaryAccent,
        isControllerMode = isControllerMode,
        onSelectIndex = { idx ->
            tiles.getOrNull(idx)?.let { onHighlightTile(it.id) }
        },
        modifier = modifier.fillMaxSize()
    ) { console, _ ->
        val isSelected = console.id == highlightedTileId ||
            (highlightedTileId == null && tiles.firstOrNull()?.id == console.id)
        val isSmartOrAndroid = console.kind != ConsoleTileKind.ROM_PLATFORM ||
            ConsoleStudioArtCatalog.isSmartOrAndroidFolder(console.id)
        val rowShape = RoundedCornerShape(12.dp)
        val brandPrimary = remember(console.accentHex, accent) {
            InfinityColors.parseHexColorOrNull(console.accentHex) ?: accent
        }
        val brandSecondary = remember(console.accentHex, brandPrimary, secondaryAccent) {
            if (InfinityColors.parseHexColorOrNull(console.accentHex) != null) {
                InfinityColors.complementarySecondaryForColor(brandPrimary)
            } else {
                secondaryAccent
            }
        }

        Surface(
            shape = rowShape,
            color = if (isSelected) {
                lerp(InfinityColors.GlassSurfaceFocused, brandPrimary, 0.10f)
            } else {
                InfinityColors.GlassSurfaceBottom.copy(alpha = 0.88f)
            },
            border = BorderStroke(
                width = if (isSelected) 2.dp else 0.9.dp,
                brush = if (isSelected) {
                    Brush.horizontalGradient(listOf(brandPrimary, brandSecondary))
                } else {
                    Brush.verticalGradient(
                        listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim)
                    )
                }
            ),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (isSelected) {
                        val outline = rowShape.createOutline(size, layoutDirection, this)
                        drawOutline(
                            outline = outline,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    brandPrimary.copy(alpha = 0.24f),
                                    brandSecondary.copy(alpha = 0.16f)
                                )
                            ),
                            style = Stroke(width = 4.2.dp.toPx())
                        )
                    }
                }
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
                    color = Color(0xFF0C0F15),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) brandPrimary.copy(alpha = 0.52f) else InfinityColors.HairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1.36f)
                        .widthIn(max = 58.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isSmartOrAndroid) {
                            SmartFolderVectorEmblem(
                                folderId = console.id,
                                kind = console.kind,
                                accent = brandPrimary,
                                secondaryAccent = brandSecondary,
                                focusProgress = if (isSelected) 1f else 0f,
                                isFocused = isSelected,
                                compact = true,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            val resId = ConsoleStudioArtCatalog.studioBackdropResForPlatform(
                                console.id,
                                console.silhouetteId
                            ) ?: com.infinityfe.app.R.drawable.img_studio_cartridge_console
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = if (isSelected) 0.76f else 0.46f }
                            )
                        }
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
                            letterSpacing = 0.2.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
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
                    color = if (isSelected) brandPrimary.copy(alpha = 0.16f) else InfinityColors.ObsidianBase.copy(alpha = 0.70f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) brandPrimary.copy(alpha = 0.56f) else InfinityColors.HairlineBorder
                    )
                ) {
                    Text(
                        text = formatShowcaseGameCount(console),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontFamily = InfinityMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) lerp(Color.White, brandPrimary, 0.62f) else InfinityColors.TextSecondary,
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
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (selected) {
            lerp(InfinityColors.GlassSurfaceTop, accent, 0.20f)
        } else {
            InfinityColors.ObsidianContainer.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = if (selected) 1.35.dp else 0.85.dp,
            brush = if (selected) {
                Brush.horizontalGradient(listOf(accent, secondaryAccent))
            } else {
                Brush.verticalGradient(listOf(InfinityColors.HairlineTopRim, InfinityColors.HairlineBottomRim))
            }
        ),
        modifier = modifier
            .drawBehind {
                if (selected) {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = accent.copy(alpha = 0.22f),
                        style = Stroke(width = 3.4.dp.toPx())
                    )
                }
            }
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
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
        )
    }
}
