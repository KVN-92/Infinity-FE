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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.screens.rommImageRequest
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.platformGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicGameCoverflowStage(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    isControllerMode: Boolean,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (games.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No matching games",
                style = MaterialTheme.typography.titleMedium,
                color = InfinityColors.TextSecondary
            )
        }
        return
    }

    val activeIndex = remember(games, selectedGameId) {
        games.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    val selectedGame = games[activeIndex]
    val context = LocalContext.current

    val hoverTransition = rememberInfiniteTransition(label = "gameCoverflowHover")
    val floatBobDpState = hoverTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = UiTokens.CarouselFloatDurationMs, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameCoverflowFloatY"
    )

    val pagerKey = remember(games) { games.joinToString(",") { it.id.toString() } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("game_coverflow_stage")
    ) {
        val metrics = LocalThorDisplayMetrics.current
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val footerReserve = if (compactHeight) 66.dp else 88.dp
        val dotsReserve = if (compactHeight) 24.dp else 30.dp
        val reflectionReserve = if (compactHeight) 14.dp else 24.dp
        val stageHeight = (maxHeight - footerReserve - dotsReserve).coerceAtLeast(120.dp)
        val maxCardHeight = ((stageHeight - reflectionReserve) / 1.10f).coerceIn(96.dp, 232.dp)
        val widthBoundW = (stageMaxWidth / 4.2f).coerceIn(76.dp, 174.dp)
        val cardWidth = minOf(maxCardHeight * 0.72f, widthBoundW).coerceIn(72.dp, 170.dp)
        val cardHeight = cardWidth / 0.72f
        val cardSpacing = (cardWidth * 0.10f).coerceIn(6.dp, 16.dp)
        val sidePadding = ((stageMaxWidth - cardWidth) / 2f).coerceAtLeast(0.dp)

        key(pagerKey) {
            val latestGames by rememberUpdatedState(games)
            val latestSelectedId by rememberUpdatedState(selectedGameId)
            val pagerState = rememberPagerState(
                initialPage = activeIndex.coerceIn(0, (games.size - 1).coerceAtLeast(0)),
                pageCount = { latestGames.size }
            )
            val coroutineScope = rememberCoroutineScope()
            var userDragged by remember { mutableStateOf(false) }

            LaunchedEffect(pagerState.interactionSource) {
                pagerState.interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is DragInteraction.Start -> userDragged = true
                        is DragInteraction.Cancel -> if (!pagerState.isScrollInProgress) userDragged = false
                    }
                }
            }

            LaunchedEffect(activeIndex, games) {
                val count = pagerState.pageCount
                if (games.isEmpty() || count <= 0) return@LaunchedEffect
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
                            val g = latestGames.getOrNull(settledPage)
                            if (g != null && g.id != latestSelectedId) {
                                onSelectGame(g.id)
                            }
                        }
                    }
            }

            val density = LocalDensity.current
            val cardWidthPx = with(density) { cardWidth.toPx() }
            val hoverDampState = animateFloatAsState(
                targetValue = if (pagerState.isScrollInProgress) 0.15f else 1f,
                animationSpec = ConsoleMotion.MicroFloatSpec,
                label = "gameCoverflowDamp"
            )
            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(2),
                snapPositionalThreshold = 0.25f
            )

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
                    HolographicStagePedestalRings(
                        accent = accent,
                        secondaryAccent = secondaryAccent,
                        compact = compactHeight,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .width((cardWidth * 2.5f).coerceAtMost(stageMaxWidth * 0.90f))
                            .height(if (compactHeight) 24.dp else 36.dp)
                            .zIndex(0f)
                    )

                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(cardWidth),
                        pageSpacing = cardSpacing,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        beyondViewportPageCount = 3,
                        flingBehavior = flingBehavior,
                        verticalAlignment = Alignment.CenterVertically,
                        key = { idx -> latestGames.getOrNull(idx)?.id ?: "missing_$idx" },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .testTag("game_coverflow_pager")
                    ) { page ->
                        val game = latestGames.getOrNull(page) ?: return@HorizontalPager
                        val isCentered = page == activeIndex
                        val zOrderIndex = (4 - (page - activeIndex).absoluteValue.coerceAtMost(4)) * 10f
                        val platform = platformsById[game.platformId]
                        val glass = remember(game.platformId, platform?.accentHex) {
                            platformGlassPalette(game.platformId, platform?.accentHex)
                        }
                        val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
                        val coverModel = remember(artPath, context) {
                            artworkImageRequest(context, artPath, 420, 580)
                        }
                        val handleActivate: () -> Unit = {
                            if (isCentered) {
                                onLaunchGame(game)
                            } else {
                                onSelectGame(game.id)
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

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(zOrderIndex),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .graphicsLayer {
                                        val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                        val pageOffset = -signedOffset
                                        val absOffset = signedOffset.absoluteValue
                                        val focusFraction = (1f - absOffset.coerceIn(0f, 1f))

                                        cameraDistance = 14f * density.density
                                        rotationY = pageOffset.coerceIn(-2.2f, 2.2f) * 23f

                                        val scale = when {
                                            absOffset <= 1f -> lerpFloat(1.08f, 0.86f, absOffset)
                                            absOffset <= 2f -> lerpFloat(0.86f, 0.74f, absOffset - 1f)
                                            else -> lerpFloat(0.74f, 0.64f, (absOffset - 2f).coerceAtMost(1f))
                                        }
                                        val cardAlpha = when {
                                            absOffset <= 1f -> lerpFloat(1f, 0.90f, absOffset)
                                            absOffset <= 2f -> lerpFloat(0.90f, 0.72f, absOffset - 1f)
                                            else -> lerpFloat(0.72f, 0.30f, (absOffset - 2f).coerceAtMost(1f))
                                        }
                                        val floatWeight = focusFraction * focusFraction * hoverDampState.value
                                        val bobPx = floatBobDpState.value * density.density * floatWeight

                                        scaleX = scale
                                        scaleY = scale
                                        translationX = -signedOffset * cardWidthPx * 0.08f
                                        translationY = bobPx
                                        alpha = cardAlpha
                                    }
                            ) {
                                val cardShape = RoundedCornerShape(if (compactHeight) 12.dp else 14.dp)
                                Box(
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .height(cardHeight)
                                        .drawBehind {
                                            if (isCentered) {
                                                val outline = cardShape.createOutline(size, layoutDirection, this)
                                                drawOutline(
                                                    outline = outline,
                                                    brush = Brush.linearGradient(
                                                        listOf(accent.copy(alpha = 0.34f), secondaryAccent.copy(alpha = 0.28f))
                                                    ),
                                                    style = Stroke(width = 5.dp.toPx())
                                                )
                                            }
                                        }
                                        .clip(cardShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(glass.topColor.copy(alpha = 0.85f), glass.bottomColor)
                                            )
                                        )
                                        .drawWithContent {
                                            drawContent()
                                            val outline = cardShape.createOutline(size, layoutDirection, this)
                                            drawOutline(
                                                outline = outline,
                                                brush = if (isCentered) {
                                                    Brush.linearGradient(listOf(accent, secondaryAccent))
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            glass.rimGlow.copy(alpha = 0.45f),
                                                            glass.rimGlow.copy(alpha = 0.14f)
                                                        )
                                                    )
                                                },
                                                style = Stroke(width = if (isCentered) 2.dp.toPx() else 1.1.dp.toPx())
                                            )
                                        }
                                        .combinedClickable(
                                            onClick = handleActivate,
                                            onLongClick = { onOpenDetails(game.id) }
                                        )
                                        .testTag("game_coverflow_card_${game.id}")
                                ) {
                                    if (coverModel != null) {
                                        AsyncImage(
                                            model = coverModel,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = game.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = InfinityDisplayFont),
                                                fontWeight = FontWeight.Bold,
                                                color = InfinityColors.TextPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (game.isFavorite) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .clip(CircleShape)
                                                .background(InfinityColors.OledBlack.copy(alpha = 0.72f))
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = "Favorite",
                                                tint = InfinityColors.Danger,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Canvas(
                                    modifier = Modifier
                                        .width(cardWidth * 0.92f)
                                        .height(reflectionReserve)
                                ) {
                                    val topAlpha = if (isCentered) 0.26f else 0.14f
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                glass.rimGlow.copy(alpha = topAlpha),
                                                glass.bottomColor.copy(alpha = topAlpha * 0.3f),
                                                Color.Transparent
                                            )
                                        ),
                                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }

                // Active game title + subtitle + PLAY pill CTA
                val selPlatformName = platformsById[selectedGame.platformId]?.shortName ?: selectedGame.platformId.uppercase()
                val selMeta = listOfNotNull(
                    selPlatformName,
                    selectedGame.region?.takeIf { it.isNotBlank() },
                    formatPlaytime(selectedGame.playtimeSeconds).takeIf { selectedGame.playtimeSeconds > 0L }
                ).joinToString(" • ")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 3.dp else 5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = selectedGame.title,
                        style = (if (compactHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        if (selMeta.isNotBlank()) {
                            Text(
                                text = selMeta,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                        NeonGradientActionPill(
                            label = "PLAY",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            accent = accent,
                            onClick = { onLaunchGame(selectedGame) },
                            modifier = Modifier.testTag("coverflow_play_button")
                        )
                        if (!isControllerMode) {
                            Surface(
                                shape = CircleShape,
                                color = InfinityColors.ObsidianContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorderFocus),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .focusProperties { canFocus = false }
                                    .clickable { onToggleFavorite(selectedGame.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (selectedGame.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (selectedGame.isFavorite) InfinityColors.Danger else InfinityColors.TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = InfinityColors.ObsidianContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, InfinityColors.HairlineBorderFocus),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .focusProperties { canFocus = false }
                                    .clickable { onOpenDetails(selectedGame.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = "Details",
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                CoverflowPaginationStrip(
                    totalItems = games.size,
                    activeIndex = activeIndex,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    compact = compactHeight || metrics.isCompactDisplay,
                    onStep = { delta ->
                        val nextIdx = (activeIndex + delta).mod(games.size)
                        onSelectGame(games[nextIdx].id)
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = nextIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    },
                    onJumpToIndex = { targetIdx ->
                        val g = games.getOrNull(targetIdx) ?: return@CoverflowPaginationStrip
                        onSelectGame(g.id)
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = targetIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = if (compactHeight) 2.dp else 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicRommCoverflowStage(
    roms: List<RommRom>,
    authHeader: String?,
    selectedRomId: Int?,
    matchedLocalGameByRomId: Map<Int, GameEntity>,
    downloadsByRomId: Map<Int, DownloadUiEntry>,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectRom: (Int) -> Unit,
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onLoadMoreRoms: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (roms.isEmpty()) return

    val activeIndex = remember(roms, selectedRomId) {
        roms.indexOfFirst { it.id == selectedRomId }.coerceAtLeast(0)
    }
    val selectedRom = roms[activeIndex]
    val context = LocalContext.current

    LaunchedEffect(activeIndex, roms.size, canLoadMore, isLoadingMore) {
        if (canLoadMore && !isLoadingMore && activeIndex >= roms.lastIndex - 2) {
            onLoadMoreRoms()
        }
    }

    val pagerKey = remember(roms) { roms.joinToString(",") { it.id.toString() } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("romm_coverflow_stage")
    ) {
        val metrics = LocalThorDisplayMetrics.current
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val footerReserve = if (compactHeight) 66.dp else 88.dp
        val dotsReserve = if (compactHeight) 24.dp else 30.dp
        val reflectionReserve = if (compactHeight) 14.dp else 24.dp
        val stageHeight = (maxHeight - footerReserve - dotsReserve).coerceAtLeast(120.dp)
        val maxCardHeight = ((stageHeight - reflectionReserve) / 1.10f).coerceIn(96.dp, 232.dp)
        val widthBoundW = (stageMaxWidth / 4.2f).coerceIn(76.dp, 174.dp)
        val cardWidth = minOf(maxCardHeight * 0.72f, widthBoundW).coerceIn(72.dp, 170.dp)
        val cardHeight = cardWidth / 0.72f
        val cardSpacing = (cardWidth * 0.10f).coerceIn(6.dp, 16.dp)
        val sidePadding = ((stageMaxWidth - cardWidth) / 2f).coerceAtLeast(0.dp)

        key(pagerKey) {
            val latestRoms by rememberUpdatedState(roms)
            val latestSelectedId by rememberUpdatedState(selectedRomId)
            val pagerState = rememberPagerState(
                initialPage = activeIndex.coerceIn(0, (roms.size - 1).coerceAtLeast(0)),
                pageCount = { latestRoms.size }
            )
            val coroutineScope = rememberCoroutineScope()
            var userDragged by remember { mutableStateOf(false) }

            LaunchedEffect(pagerState.interactionSource) {
                pagerState.interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is DragInteraction.Start -> userDragged = true
                        is DragInteraction.Cancel -> if (!pagerState.isScrollInProgress) userDragged = false
                    }
                }
            }

            LaunchedEffect(activeIndex, roms) {
                val count = pagerState.pageCount
                if (roms.isEmpty() || count <= 0) return@LaunchedEffect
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
                            val rom = latestRoms.getOrNull(settledPage)
                            if (rom != null && rom.id != latestSelectedId) {
                                onSelectRom(rom.id)
                            }
                        }
                    }
            }

            val density = LocalDensity.current
            val cardWidthPx = with(density) { cardWidth.toPx() }
            val flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(2),
                snapPositionalThreshold = 0.25f
            )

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
                    HolographicStagePedestalRings(
                        accent = accent,
                        secondaryAccent = secondaryAccent,
                        compact = compactHeight,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .width((cardWidth * 2.5f).coerceAtMost(stageMaxWidth * 0.90f))
                            .height(if (compactHeight) 24.dp else 36.dp)
                            .zIndex(0f)
                    )

                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(cardWidth),
                        pageSpacing = cardSpacing,
                        contentPadding = PaddingValues(horizontal = sidePadding),
                        beyondViewportPageCount = 3,
                        flingBehavior = flingBehavior,
                        verticalAlignment = Alignment.CenterVertically,
                        key = { idx -> latestRoms.getOrNull(idx)?.id ?: "missing_$idx" },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .testTag("romm_coverflow_pager")
                    ) { page ->
                        val rom = latestRoms.getOrNull(page) ?: return@HorizontalPager
                        val isCentered = page == activeIndex
                        val zOrderIndex = (4 - (page - activeIndex).absoluteValue.coerceAtMost(4)) * 10f
                        val localMatch = matchedLocalGameByRomId[rom.id]
                        val glass = remember(rom.platformSlug) {
                            platformGlassPalette(rom.platformSlug, null)
                        }
                        val coverModel = remember(rom.coverUrl, authHeader, context) {
                            rommImageRequest(context, rom.coverUrl, authHeader, 420, 580)
                        }
                        val handleActivate: () -> Unit = {
                            if (isCentered) {
                                if (localMatch != null) onLaunchLocalGame(localMatch.id) else onDownloadRom(rom)
                            } else {
                                onSelectRom(rom.id)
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

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(zOrderIndex),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .graphicsLayer {
                                        val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                        val pageOffset = -signedOffset
                                        val absOffset = signedOffset.absoluteValue

                                        cameraDistance = 14f * density.density
                                        rotationY = pageOffset.coerceIn(-2.2f, 2.2f) * 23f

                                        val scale = when {
                                            absOffset <= 1f -> lerpFloat(1.08f, 0.86f, absOffset)
                                            absOffset <= 2f -> lerpFloat(0.86f, 0.74f, absOffset - 1f)
                                            else -> lerpFloat(0.74f, 0.64f, (absOffset - 2f).coerceAtMost(1f))
                                        }
                                        val cardAlpha = when {
                                            absOffset <= 1f -> lerpFloat(1f, 0.90f, absOffset)
                                            absOffset <= 2f -> lerpFloat(0.90f, 0.72f, absOffset - 1f)
                                            else -> lerpFloat(0.72f, 0.30f, (absOffset - 2f).coerceAtMost(1f))
                                        }
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = -signedOffset * cardWidthPx * 0.08f
                                        alpha = cardAlpha
                                    }
                            ) {
                                val cardShape = RoundedCornerShape(if (compactHeight) 12.dp else 14.dp)
                                Box(
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .height(cardHeight)
                                        .drawBehind {
                                            if (isCentered) {
                                                val outline = cardShape.createOutline(size, layoutDirection, this)
                                                drawOutline(
                                                    outline = outline,
                                                    brush = Brush.linearGradient(
                                                        listOf(accent.copy(alpha = 0.34f), secondaryAccent.copy(alpha = 0.28f))
                                                    ),
                                                    style = Stroke(width = 5.dp.toPx())
                                                )
                                            }
                                        }
                                        .clip(cardShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(glass.topColor.copy(alpha = 0.85f), glass.bottomColor)
                                            )
                                        )
                                        .drawWithContent {
                                            drawContent()
                                            val outline = cardShape.createOutline(size, layoutDirection, this)
                                            drawOutline(
                                                outline = outline,
                                                brush = if (isCentered) {
                                                    Brush.linearGradient(listOf(accent, secondaryAccent))
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(glass.rimGlow.copy(alpha = 0.45f), glass.rimGlow.copy(alpha = 0.14f))
                                                    )
                                                },
                                                style = Stroke(width = if (isCentered) 2.dp.toPx() else 1.1.dp.toPx())
                                            )
                                        }
                                        .clickable(onClick = handleActivate)
                                        .testTag("romm_coverflow_card_${rom.id}")
                                ) {
                                    if (coverModel != null) {
                                        AsyncImage(
                                            model = coverModel,
                                            contentDescription = rom.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = rom.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = InfinityDisplayFont),
                                                fontWeight = FontWeight.Bold,
                                                color = InfinityColors.TextPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 4,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (localMatch != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .clip(CircleShape)
                                                .background(InfinityColors.OledBlack.copy(alpha = 0.78f))
                                                .padding(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "On Device",
                                                tint = InfinityColors.Success,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                Canvas(
                                    modifier = Modifier
                                        .width(cardWidth * 0.92f)
                                        .height(reflectionReserve)
                                ) {
                                    val topAlpha = if (isCentered) 0.26f else 0.14f
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                glass.rimGlow.copy(alpha = topAlpha),
                                                glass.bottomColor.copy(alpha = topAlpha * 0.3f),
                                                Color.Transparent
                                            )
                                        ),
                                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }

                val localMatch = matchedLocalGameByRomId[selectedRom.id]
                val activeDl = downloadsByRomId[selectedRom.id]?.takeIf {
                    it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
                }
                val selMeta = listOfNotNull(
                    selectedRom.platformName.takeIf { it.isNotBlank() },
                    selectedRom.regions.firstOrNull(),
                    selectedRom.sizeBytes.takeIf { it > 0L }?.let(::formatBytes)
                ).joinToString(" • ")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 3.dp else 5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = selectedRom.name,
                        style = (if (compactHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        if (selMeta.isNotBlank()) {
                            Text(
                                text = selMeta,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = InfinityColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                        when {
                            localMatch != null -> NeonGradientActionPill(
                                label = "PLAY",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                accent = accent,
                                onClick = { onLaunchLocalGame(localMatch.id) }
                            )
                            activeDl != null -> NeonGradientActionPill(
                                label = "DOWNLOADING ${(activeDl.fraction * 100f).toInt()}%",
                                leadingIcon = Icons.Rounded.Downloading,
                                accent = accent,
                                enabled = false,
                                onClick = {}
                            )
                            else -> NeonGradientActionPill(
                                label = "DOWNLOAD",
                                leadingIcon = Icons.Rounded.Download,
                                accent = accent,
                                onClick = { onDownloadRom(selectedRom) }
                            )
                        }
                        if (isLoadingMore) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                CoverflowPaginationStrip(
                    totalItems = roms.size,
                    activeIndex = activeIndex,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    compact = compactHeight || metrics.isCompactDisplay,
                    onStep = { delta ->
                        val nextIdx = (activeIndex + delta).mod(roms.size)
                        onSelectRom(roms[nextIdx].id)
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = nextIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    },
                    onJumpToIndex = { targetIdx ->
                        val rom = roms.getOrNull(targetIdx) ?: return@CoverflowPaginationStrip
                        onSelectRom(rom.id)
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = targetIdx,
                                    animationSpec = ConsoleMotion.CarouselSnapSpring
                                )
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = if (compactHeight) 2.dp else 4.dp)
                )
            }
        }
    }
}

@Composable
fun HolographicGamePosterGrid(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    accent: Color = LocalAccentColor.current,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val selectedIdx = remember(games, selectedGameId) {
        games.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    LaunchedEffect(selectedIdx, games.size) {
        if (games.isNotEmpty() && selectedIdx in games.indices) {
            gridState.smartCenterScrollToItem(selectedIdx)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 118.dp),
        state = gridState,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("game_poster_grid")
    ) {
        items(items = games, key = { it.id }) { game ->
            val plat = platformsById[game.platformId]
            val selected = game.id == selectedGameId
            GameCoverCard(
                game = game,
                platformShortName = plat?.shortName ?: game.platformId.uppercase(),
                platformAccentHex = plat?.accentHex ?: "#22D3EE",
                isSelected = selected,
                onClick = {
                    if (selected) onLaunchGame(game) else onSelectGame(game.id)
                },
                onLongClick = { onOpenDetails(game.id) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicRommPosterGrid(
    roms: List<RommRom>,
    authHeader: String?,
    selectedRomId: Int?,
    matchedLocalGameByRomId: Map<Int, GameEntity>,
    downloadsByRomId: Map<Int, DownloadUiEntry>,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectRom: (Int) -> Unit,
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val context = LocalContext.current
    val selectedIdx = remember(roms, selectedRomId) {
        roms.indexOfFirst { it.id == selectedRomId }.coerceAtLeast(0)
    }
    LaunchedEffect(selectedIdx, roms.size) {
        if (roms.isNotEmpty() && selectedIdx in roms.indices) {
            gridState.smartCenterScrollToItem(selectedIdx)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 118.dp),
        state = gridState,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("romm_poster_grid")
    ) {
        items(items = roms, key = { it.id }) { rom ->
            val selected = rom.id == selectedRomId
            val localMatch = matchedLocalGameByRomId[rom.id]
            val dl = downloadsByRomId[rom.id]?.takeIf {
                it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
            }
            val coverModel = remember(rom.coverUrl, authHeader, context) {
                rommImageRequest(context, rom.coverUrl, authHeader, 280, 390)
            }
            val cardShape = RoundedCornerShape(12.dp)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.70f)
                        .clip(cardShape)
                        .background(InfinityColors.ObsidianElevated)
                        .drawWithContent {
                            drawContent()
                            val outline = cardShape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                brush = if (selected) {
                                    Brush.linearGradient(listOf(accent, secondaryAccent))
                                } else {
                                    Brush.linearGradient(listOf(InfinityColors.HairlineBorder, InfinityColors.HairlineBorder))
                                },
                                style = Stroke(width = if (selected) 2.dp.toPx() else 1.dp.toPx())
                            )
                        }
                        .combinedClickable(
                            onClick = {
                                if (selected) {
                                    if (localMatch != null) onLaunchLocalGame(localMatch.id) else onDownloadRom(rom)
                                } else {
                                    onSelectRom(rom.id)
                                }
                            },
                            onLongClick = { onDownloadRom(rom) }
                        )
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = rom.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rom.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = InfinityColors.TextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (localMatch != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(InfinityColors.OledBlack.copy(alpha = 0.8f))
                                .padding(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "On Device",
                                tint = InfinityColors.Success,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    } else if (dl != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(InfinityColors.OledBlack.copy(alpha = 0.85f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${(dl.fraction * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = InfinityMonoFont,
                                color = accent
                            )
                        }
                    }
                }
                Text(
                    text = rom.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}
