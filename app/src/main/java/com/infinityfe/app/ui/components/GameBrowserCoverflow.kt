package com.infinityfe.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.smartCenterScrollToItem
import com.infinityfe.app.ui.theme.platformGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicGameCoverflowStage(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    @Suppress("UNUSED_PARAMETER") isControllerMode: Boolean,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleFavorite: (Long) -> Unit,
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

    // Gentle zero-gravity floating + subtle 3D sway matching the console showcase
    val hoverTransition = rememberInfiniteTransition(label = "gameCoverflowZeroG")
    val floatBobDpState = hoverTransition.animateFloat(
        initialValue = -5.0f,
        targetValue = 5.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameCoverflowFloatY"
    )
    val floatTiltYDegState = hoverTransition.animateFloat(
        initialValue = -4.6f,
        targetValue = 4.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameCoverflowTiltY"
    )
    val floatTiltZDegState = hoverTransition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameCoverflowTiltZ"
    )
    val floatTiltXDegState = hoverTransition.animateFloat(
        initialValue = -2.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gameCoverflowTiltX"
    )

    val pagerKey = remember(games) { games.joinToString(",") { it.id.toString() } }
    val dominantAspect = remember(games) {
        val sample = games.take(24).map { resolveBoxArtAspectRatio(it.platformId) }
        sample.maxOrNull()?.coerceIn(0.71f, 1.42f) ?: 0.71f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("game_coverflow_stage")
    ) {
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val titleReserve = if (compactHeight) 30.dp else 40.dp
        val shadowReserve = if (compactHeight) 14.dp else 20.dp
        val stageHeight = (maxHeight - titleReserve).coerceAtLeast(136.dp)
        val maxBoxHeight = ((stageHeight - shadowReserve) / 1.12f).coerceIn(106.dp, 268.dp)
        val idealSlotWidth = when {
            dominantAspect >= 1.25f -> minOf(maxBoxHeight * 1.28f, stageMaxWidth / 2.9f).coerceIn(132.dp, 236.dp)
            dominantAspect >= 0.92f -> minOf(maxBoxHeight * 1.00f, stageMaxWidth / 3.3f).coerceIn(112.dp, 212.dp)
            else -> minOf(maxBoxHeight * 0.78f, stageMaxWidth / 3.8f).coerceIn(94.dp, 188.dp)
        }
        val slotWidth = idealSlotWidth
        val cardSpacing = (slotWidth * 0.11f).coerceIn(8.dp, 18.dp)
        val sidePadding = ((stageMaxWidth - slotWidth) / 2f).coerceAtLeast(0.dp)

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
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val hoverDampState = animateFloatAsState(
                targetValue = if (pagerState.isScrollInProgress) 0.10f else 1f,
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
                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(slotWidth),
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
                            artworkImageRequest(context, artPath, 520, 520)
                        }
                        var imageNaturalAspect by remember(artPath) { mutableStateOf<Float?>(null) }
                        val boxAspect = remember(game.platformId, imageNaturalAspect) {
                            resolveBoxArtAspectRatio(game.platformId, imageNaturalAspect)
                        }
                        val boxWidth = minOf(slotWidth, maxBoxHeight * boxAspect)
                        val boxHeight = (boxWidth / boxAspect).coerceAtMost(maxBoxHeight)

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
                            // Consistent height stage cell so mixed case shapes share a clean shadow line
                            Box(
                                modifier = Modifier
                                    .width(slotWidth)
                                    .height(maxBoxHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                val cardShape = RoundedCornerShape(if (compactHeight) 11.dp else 13.dp)
                                Box(
                                    modifier = Modifier
                                        .width(boxWidth)
                                        .height(boxHeight)
                                        .graphicsLayer {
                                            val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                            val pageOffset = -signedOffset
                                            val absOffset = signedOffset.absoluteValue
                                            val focusFraction = (1f - absOffset.coerceIn(0f, 1f))
                                            val floatWeight = focusFraction * focusFraction * hoverDampState.value

                                            cameraDistance = 15f * density.density
                                            rotationY = (pageOffset.coerceIn(-2.2f, 2.2f) * 23f) +
                                                (floatTiltYDegState.value * floatWeight)
                                            rotationZ = floatTiltZDegState.value * floatWeight
                                            rotationX = floatTiltXDegState.value * floatWeight

                                            val scale = when {
                                                absOffset <= 1f -> lerpFloat(1.07f, 0.86f, absOffset)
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
                                            translationX = -signedOffset * slotWidthPx * 0.08f
                                            translationY = floatBobDpState.value * density.density * floatWeight
                                            alpha = cardAlpha
                                        }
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
                                            onSuccess = { state ->
                                                val d = state.result.drawable
                                                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                                                    imageNaturalAspect = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                                                }
                                            },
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
                            }

                            Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 7.dp))

                            // Soft elliptical ground shadow replacing pedestal halo rings & reflection strip
                            GameCardSoftShadow(
                                isCentered = isCentered,
                                floatBobDp = if (isCentered) floatBobDpState.value else 0f,
                                modifier = Modifier
                                    .width((boxWidth * 0.90f).coerceAtLeast(56.dp))
                                    .height(shadowReserve)
                            )
                        }
                    }
                }

                // Clean game title only underneath the highlighted card
                Text(
                    text = selectedGame.title,
                    style = (if (compactHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                        fontFamily = InfinityDisplayFont
                    ),
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = if (compactHeight) 4.dp else 8.dp)
                        .testTag("game_coverflow_active_title")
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

    val hoverTransition = rememberInfiniteTransition(label = "rommCoverflowZeroG")
    val floatBobDpState = hoverTransition.animateFloat(
        initialValue = -5.0f,
        targetValue = 5.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rommCoverflowFloatY"
    )
    val floatTiltYDegState = hoverTransition.animateFloat(
        initialValue = -4.6f,
        targetValue = 4.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rommCoverflowTiltY"
    )
    val floatTiltZDegState = hoverTransition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rommCoverflowTiltZ"
    )
    val floatTiltXDegState = hoverTransition.animateFloat(
        initialValue = -2.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rommCoverflowTiltX"
    )

    LaunchedEffect(activeIndex, roms.size, canLoadMore, isLoadingMore) {
        if (canLoadMore && !isLoadingMore && activeIndex >= roms.lastIndex - 2) {
            onLoadMoreRoms()
        }
    }

    val pagerKey = remember(roms) { roms.joinToString(",") { it.id.toString() } }
    val dominantAspect = remember(roms) {
        val sample = roms.take(24).map { resolveBoxArtAspectRatio(it.platformSlug) }
        sample.maxOrNull()?.coerceIn(0.71f, 1.42f) ?: 0.71f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("romm_coverflow_stage")
    ) {
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val titleReserve = if (compactHeight) 30.dp else 40.dp
        val shadowReserve = if (compactHeight) 14.dp else 20.dp
        val stageHeight = (maxHeight - titleReserve).coerceAtLeast(136.dp)
        val maxBoxHeight = ((stageHeight - shadowReserve) / 1.12f).coerceIn(106.dp, 268.dp)
        val slotWidth = when {
            dominantAspect >= 1.25f -> minOf(maxBoxHeight * 1.28f, stageMaxWidth / 2.9f).coerceIn(132.dp, 236.dp)
            dominantAspect >= 0.92f -> minOf(maxBoxHeight * 1.00f, stageMaxWidth / 3.3f).coerceIn(112.dp, 212.dp)
            else -> minOf(maxBoxHeight * 0.78f, stageMaxWidth / 3.8f).coerceIn(94.dp, 188.dp)
        }
        val cardSpacing = (slotWidth * 0.11f).coerceIn(8.dp, 18.dp)
        val sidePadding = ((stageMaxWidth - slotWidth) / 2f).coerceAtLeast(0.dp)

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
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val hoverDampState = animateFloatAsState(
                targetValue = if (pagerState.isScrollInProgress) 0.10f else 1f,
                animationSpec = ConsoleMotion.MicroFloatSpec,
                label = "rommCoverflowDamp"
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
                    HorizontalPager(
                        state = pagerState,
                        pageSize = PageSize.Fixed(slotWidth),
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
                            rommImageRequest(context, rom.coverUrl, authHeader, 520, 520)
                        }
                        var imageNaturalAspect by remember(rom.coverUrl) { mutableStateOf<Float?>(null) }
                        val boxAspect = remember(rom.platformSlug, imageNaturalAspect) {
                            resolveBoxArtAspectRatio(rom.platformSlug, imageNaturalAspect)
                        }
                        val boxWidth = minOf(slotWidth, maxBoxHeight * boxAspect)
                        val boxHeight = (boxWidth / boxAspect).coerceAtMost(maxBoxHeight)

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
                            Box(
                                modifier = Modifier
                                    .width(slotWidth)
                                    .height(maxBoxHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                val cardShape = RoundedCornerShape(if (compactHeight) 11.dp else 13.dp)
                                Box(
                                    modifier = Modifier
                                        .width(boxWidth)
                                        .height(boxHeight)
                                        .graphicsLayer {
                                            val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                            val pageOffset = -signedOffset
                                            val absOffset = signedOffset.absoluteValue
                                            val focusFraction = (1f - absOffset.coerceIn(0f, 1f))
                                            val floatWeight = focusFraction * focusFraction * hoverDampState.value

                                            cameraDistance = 15f * density.density
                                            rotationY = (pageOffset.coerceIn(-2.2f, 2.2f) * 23f) +
                                                (floatTiltYDegState.value * floatWeight)
                                            rotationZ = floatTiltZDegState.value * floatWeight
                                            rotationX = floatTiltXDegState.value * floatWeight

                                            val scale = when {
                                                absOffset <= 1f -> lerpFloat(1.07f, 0.86f, absOffset)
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
                                            translationX = -signedOffset * slotWidthPx * 0.08f
                                            translationY = floatBobDpState.value * density.density * floatWeight
                                            alpha = cardAlpha
                                        }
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
                                            onSuccess = { state ->
                                                val d = state.result.drawable
                                                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                                                    imageNaturalAspect = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                                                }
                                            },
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
                            }

                            Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 7.dp))

                            GameCardSoftShadow(
                                isCentered = isCentered,
                                floatBobDp = if (isCentered) floatBobDpState.value else 0f,
                                modifier = Modifier
                                    .width((boxWidth * 0.90f).coerceAtLeast(56.dp))
                                    .height(shadowReserve)
                            )
                        }
                    }
                }

                val activeDl = downloadsByRomId[selectedRom.id]?.takeIf {
                    it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
                }

                // Clean game title only underneath the highlighted RomM card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = if (compactHeight) 4.dp else 8.dp)
                ) {
                    Text(
                        text = selectedRom.name,
                        style = (if (compactHeight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontFamily = InfinityDisplayFont
                        ),
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("romm_coverflow_active_title")
                    )
                    if (activeDl != null) {
                        Text(
                            text = "${(activeDl.fraction * 100f).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            color = accent
                        )
                    } else if (isLoadingMore) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCardSoftShadow(
    isCentered: Boolean,
    floatBobDp: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val bobNorm = ((floatBobDp + 5.0f) / 10.0f).coerceIn(0f, 1f)
        val shadowScale = if (isCentered) lerpFloat(0.84f, 0.98f, bobNorm) else 0.78f
        val shadowAlpha = if (isCentered) lerpFloat(0.46f, 0.64f, bobNorm) else 0.32f
        val ovalW = size.width * shadowScale
        val ovalH = size.height * (if (isCentered) 0.72f else 0.58f)
        val left = (size.width - ovalW) / 2f
        val top = (size.height - ovalH) / 2f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = shadowAlpha),
                    Color.Black.copy(alpha = shadowAlpha * 0.48f),
                    Color.Transparent
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = (ovalW / 2f).coerceAtLeast(1f)
            ),
            topLeft = Offset(left, top),
            size = Size(ovalW, ovalH)
        )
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
    val isMixedPlatforms = remember(games) {
        val distinctCount = games.asSequence().map { it.platformId }.distinct().take(2).count()
        distinctCount > 1
    }
    val dominantAspect = remember(games, isMixedPlatforms) {
        if (isMixedPlatforms) 1.0f
        else games.firstOrNull()?.let { resolveBoxArtAspectRatio(it.platformId) } ?: 0.71f
    }
    val minCellSize = when {
        dominantAspect >= 1.25f -> 152.dp
        dominantAspect >= 0.92f -> 130.dp
        else -> 118.dp
    }

    LaunchedEffect(selectedIdx, games.size) {
        if (games.isNotEmpty() && selectedIdx in games.indices) {
            gridState.smartCenterScrollToItem(selectedIdx)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCellSize),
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
                centerInUniformCell = isMixedPlatforms,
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
    val isMixedPlatforms = remember(roms) {
        val distinctCount = roms.asSequence().map { it.platformSlug }.distinct().take(2).count()
        distinctCount > 1
    }
    val dominantAspect = remember(roms, isMixedPlatforms) {
        if (isMixedPlatforms) 1.0f
        else roms.firstOrNull()?.let { resolveBoxArtAspectRatio(it.platformSlug) } ?: 0.71f
    }
    val minCellSize = when {
        dominantAspect >= 1.25f -> 152.dp
        dominantAspect >= 0.92f -> 130.dp
        else -> 118.dp
    }

    LaunchedEffect(selectedIdx, roms.size) {
        if (roms.isNotEmpty() && selectedIdx in roms.indices) {
            gridState.smartCenterScrollToItem(selectedIdx)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCellSize),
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
                rommImageRequest(context, rom.coverUrl, authHeader, 360, 360)
            }
            var imageNaturalAspect by remember(rom.coverUrl) { mutableStateOf<Float?>(null) }
            val boxAspect = remember(rom.platformSlug, imageNaturalAspect) {
                resolveBoxArtAspectRatio(rom.platformSlug, imageNaturalAspect)
            }
            val cardShape = RoundedCornerShape(12.dp)
            val artModifier = if (isMixedPlatforms) {
                if (boxAspect >= 1f) Modifier.fillMaxWidth().aspectRatio(boxAspect)
                else Modifier.fillMaxHeight().aspectRatio(boxAspect)
            } else {
                Modifier.fillMaxWidth().aspectRatio(boxAspect)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = if (isMixedPlatforms) {
                        Modifier.fillMaxWidth().aspectRatio(1f)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = artModifier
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
                                onSuccess = { state ->
                                    val d = state.result.drawable
                                    if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                                        imageNaturalAspect = d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()
                                    }
                                },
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
                                    .background(InfinityColors.OledBlack.copy(alpha = 0.80f))
                                    .padding(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "On Device",
                                    tint = InfinityColors.Success,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        if (dl != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(InfinityColors.OledBlack.copy(alpha = 0.78f))
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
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
                }
                Text(
                    text = rom.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = if (isMixedPlatforms) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                )
            }
        }
    }
}
