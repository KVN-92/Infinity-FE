package com.infinityfe.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
import coil.compose.AsyncImage
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.downloads.DownloadUiEntry
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.screens.rommImageRequest
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.platformGlassPalette
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HolographicGameCoverflowStage(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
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

    val pagerKey = remember(games) { games.joinToString(",") { it.id.toString() } }
    val dominantAspect = remember(games) {
        val sample = games.take(24).map { resolveBoxArtAspectRatio(it.platformId) }
        sample.maxOrNull()?.coerceIn(0.62f, 1.42f) ?: 0.71f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("game_coverflow_stage")
    ) {
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val titleReserve = if (compactHeight) 26.dp else 32.dp
        val shadowReserve = if (compactHeight) 10.dp else 14.dp
        val shadowGap = if (compactHeight) 3.dp else 5.dp
        val stageHeight = (maxHeight - titleReserve).coerceAtLeast(148.dp)
        // Large hero cover filling ~75% of screen height
        val maxBoxHeight = (maxHeight * 0.75f).coerceAtMost(stageHeight - shadowReserve - shadowGap)
            .coerceIn(132.dp, 420.dp)
        val heroSlotWidth = computeMaxHeroSlotWidthDp(
            stageMaxWidth = stageMaxWidth,
            maxHeroHeight = maxBoxHeight,
            dominantAspect = dominantAspect
        )
        val selectedPlatform = platformsById[selectedGame.platformId]
        val selectedGlass = remember(selectedGame.platformId, selectedPlatform?.accentHex) {
            platformGlassPalette(selectedGame.platformId, selectedPlatform?.accentHex)
        }
        val spotlightPrimary = remember(selectedGlass.rimGlow, accent) {
            lerp(selectedGlass.rimGlow, accent, 0.35f)
        }

        val density = LocalDensity.current
        val latestSelectedId by rememberUpdatedState(selectedGameId)

        key(pagerKey) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Cylindrical3DBoxCarouselStage(
                    items = games,
                    activeIndex = activeIndex,
                    itemKey = { it.id },
                    stageMaxWidth = stageMaxWidth,
                    maxCardHeight = maxBoxHeight,
                    heroSlotWidth = heroSlotWidth,
                    shadowHeight = shadowReserve,
                    shadowGap = shadowGap,
                    hasPendingPagination = false,
                    spotlightPrimaryColor = spotlightPrimary,
                    spotlightSecondaryColor = secondaryAccent,
                    pagerTestTag = "game_coverflow_pager",
                    onSelectIndex = { idx ->
                        val g = games.getOrNull(idx)
                        if (g != null && g.id != latestSelectedId) {
                            onSelectGame(g.id)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { render ->
                    val game = render.item
                    val isCentered = render.isCentered
                    val projection = render.projection
                    val hoverStates = render.hoverStates
                    val applyHover = abs(projection.signedOffset) < 0.95f
                    val requestCenterOrActivate = render.requestCenterOrActivate
                    val platform = platformsById[game.platformId]
                    val glass = remember(game.platformId, platform?.accentHex) {
                        platformGlassPalette(game.platformId, platform?.accentHex)
                    }
                    val artPath = game.coverArtPath ?: game.screenshotPath ?: game.heroArtPath
                    val coverModel = remember(artPath, context) {
                        artworkImageRequest(context, artPath, 384, 384)
                    }
                    var imageNaturalAspect by remember(artPath) { mutableStateOf<Float?>(null) }
                    val boxAspect = remember(game.platformId, imageNaturalAspect) {
                        resolveBoxArtAspectRatio(game.platformId, imageNaturalAspect)
                    }
                    val boxWidth = minOf(heroSlotWidth, maxBoxHeight * boxAspect)
                    val boxHeight = (boxWidth / boxAspect).coerceAtMost(maxBoxHeight)
                    val cardShape = RoundedCornerShape(if (compactHeight) 11.dp else 13.dp)

                    Box(
                        modifier = Modifier
                            .width(boxWidth)
                            .height(boxHeight)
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
                                cornerInsetDp = if (compactHeight) 6.dp else 8.dp
                            )
                            .drawBehind {
                                if (isCentered) {
                                    val outline = cardShape.createOutline(size, layoutDirection, this)
                                    drawOutline(
                                        outline = outline,
                                        brush = Brush.linearGradient(
                                            listOf(accent.copy(alpha = 0.38f), secondaryAccent.copy(alpha = 0.30f))
                                        ),
                                        style = Stroke(width = 6.dp.toPx())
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
                                if (projection.dimAlpha > 0.005f) {
                                    drawRect(InfinityColors.OledBlack.copy(alpha = projection.dimAlpha))
                                }
                                val outline = cardShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    brush = if (isCentered) {
                                        Brush.linearGradient(listOf(accent, secondaryAccent))
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                InfinityColors.HairlineTopRim,
                                                InfinityColors.HairlineBottomRim
                                            )
                                        )
                                    },
                                    style = Stroke(width = if (isCentered) 2.2.dp.toPx() else 0.85.dp.toPx())
                                )
                            }
                            .combinedClickable(
                                onClick = {
                                    requestCenterOrActivate {
                                        onLaunchGame(game)
                                    }
                                },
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
                        // Subtle heart & completion badge on highlighted center game only
                        if (isCentered) {
                            val compStatus = remember(game.completionStatus) {
                                com.infinityfe.app.data.prefs.GameCompletionStatus.fromRaw(game.completionStatus)
                            }
                            if (compStatus != com.infinityfe.app.data.prefs.GameCompletionStatus.UNPLAYED) {
                                val statusTint = when (compStatus) {
                                    com.infinityfe.app.data.prefs.GameCompletionStatus.PLAYING -> accent
                                    com.infinityfe.app.data.prefs.GameCompletionStatus.BEATEN -> InfinityColors.EnabledGreen
                                    com.infinityfe.app.data.prefs.GameCompletionStatus.COMPLETED_100 -> InfinityColors.TrophyGold
                                    com.infinityfe.app.data.prefs.GameCompletionStatus.DROPPED -> InfinityColors.TextMuted
                                    com.infinityfe.app.data.prefs.GameCompletionStatus.UNPLAYED -> accent
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(InfinityColors.OledBlack.copy(alpha = 0.78f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = compStatus.shortBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        fontFamily = InfinityMonoFont,
                                        fontWeight = FontWeight.Bold,
                                        color = statusTint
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
                }

                // Clean game title only underneath the highlighted center hero box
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

    LaunchedEffect(activeIndex, roms.size, canLoadMore, isLoadingMore) {
        if (canLoadMore && !isLoadingMore && activeIndex >= roms.lastIndex - 3) {
            onLoadMoreRoms()
        }
    }

    val pagerKey = remember(roms) { roms.joinToString(",") { it.id.toString() } }
    val dominantAspect = remember(roms) {
        val sample = roms.take(24).map { resolveBoxArtAspectRatio(it.platformSlug) }
        sample.maxOrNull()?.coerceIn(0.62f, 1.42f) ?: 0.71f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("romm_coverflow_stage")
    ) {
        val stageMaxWidth = maxWidth
        val compactHeight = maxHeight < 280.dp
        val titleReserve = if (compactHeight) 26.dp else 32.dp
        val shadowReserve = if (compactHeight) 10.dp else 14.dp
        val shadowGap = if (compactHeight) 3.dp else 5.dp
        val stageHeight = (maxHeight - titleReserve).coerceAtLeast(148.dp)
        val maxBoxHeight = (maxHeight * 0.75f).coerceAtMost(stageHeight - shadowReserve - shadowGap)
            .coerceIn(132.dp, 420.dp)
        val heroSlotWidth = computeMaxHeroSlotWidthDp(
            stageMaxWidth = stageMaxWidth,
            maxHeroHeight = maxBoxHeight,
            dominantAspect = dominantAspect
        )
        val selectedGlass = remember(selectedRom.platformSlug) {
            platformGlassPalette(selectedRom.platformSlug, null)
        }
        val spotlightPrimary = remember(selectedGlass.rimGlow, accent) {
            lerp(selectedGlass.rimGlow, accent, 0.35f)
        }

        val density = LocalDensity.current
        val latestSelectedId by rememberUpdatedState(selectedRomId)

        key(pagerKey) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Cylindrical3DBoxCarouselStage(
                    items = roms,
                    activeIndex = activeIndex,
                    itemKey = { it.id },
                    stageMaxWidth = stageMaxWidth,
                    maxCardHeight = maxBoxHeight,
                    heroSlotWidth = heroSlotWidth,
                    shadowHeight = shadowReserve,
                    shadowGap = shadowGap,
                    hasPendingPagination = canLoadMore,
                    spotlightPrimaryColor = spotlightPrimary,
                    spotlightSecondaryColor = secondaryAccent,
                    pagerTestTag = "romm_coverflow_pager",
                    onSelectIndex = { idx ->
                        val rom = roms.getOrNull(idx)
                        if (rom != null && rom.id != latestSelectedId) {
                            onSelectRom(rom.id)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { render ->
                    val rom = render.item
                    val isCentered = render.isCentered
                    val projection = render.projection
                    val hoverStates = render.hoverStates
                    val applyHover = abs(projection.signedOffset) < 0.95f
                    val requestCenterOrActivate = render.requestCenterOrActivate
                    val localMatch = matchedLocalGameByRomId[rom.id]
                    val glass = remember(rom.platformSlug) {
                        platformGlassPalette(rom.platformSlug, null)
                    }
                    val coverModel = remember(rom.coverUrl, authHeader, context) {
                        rommImageRequest(context, rom.coverUrl, authHeader, 384, 384)
                    }
                    var imageNaturalAspect by remember(rom.coverUrl) { mutableStateOf<Float?>(null) }
                    val boxAspect = remember(rom.platformSlug, imageNaturalAspect) {
                        resolveBoxArtAspectRatio(rom.platformSlug, imageNaturalAspect)
                    }
                    val boxWidth = minOf(heroSlotWidth, maxBoxHeight * boxAspect)
                    val boxHeight = (boxWidth / boxAspect).coerceAtMost(maxBoxHeight)
                    val cardShape = RoundedCornerShape(if (compactHeight) 11.dp else 13.dp)

                    Box(
                        modifier = Modifier
                            .width(boxWidth)
                            .height(boxHeight)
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
                                cornerInsetDp = if (compactHeight) 6.dp else 8.dp
                            )
                            .drawBehind {
                                if (isCentered) {
                                    val outline = cardShape.createOutline(size, layoutDirection, this)
                                    drawOutline(
                                        outline = outline,
                                        brush = Brush.linearGradient(
                                            listOf(accent.copy(alpha = 0.38f), secondaryAccent.copy(alpha = 0.30f))
                                        ),
                                        style = Stroke(width = 6.dp.toPx())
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
                                if (projection.dimAlpha > 0.005f) {
                                    drawRect(InfinityColors.OledBlack.copy(alpha = projection.dimAlpha))
                                }
                                val outline = cardShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    brush = if (isCentered) {
                                        Brush.linearGradient(listOf(accent, secondaryAccent))
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(glass.rimGlow.copy(alpha = 0.42f), glass.rimGlow.copy(alpha = 0.14f))
                                        )
                                    },
                                    style = Stroke(width = if (isCentered) 2.2.dp.toPx() else 1.1.dp.toPx())
                                )
                            }
                            .clickable {
                                requestCenterOrActivate {
                                    if (localMatch != null) onLaunchLocalGame(localMatch.id) else onDownloadRom(rom)
                                }
                            }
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(InfinityColors.OledBlack.copy(alpha = 0.82f))
                                    .drawBehind {
                                        drawRoundRect(
                                            color = InfinityColors.EnabledGreen.copy(alpha = 0.55f),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Installed on Device",
                                    tint = InfinityColors.EnabledGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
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
fun HolographicGamePosterGrid(
    games: List<GameEntity>,
    platformsById: Map<String, PlatformEntity>,
    selectedGameId: Long?,
    columns: Int = LOCKED_GRID_COLUMNS,
    rows: Int = LOCKED_GRID_ROWS,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectGame: (Long) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenDetails: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (games.isEmpty()) return
    val selectedIdx = remember(games, selectedGameId) {
        games.indexOfFirst { it.id == selectedGameId }.coerceAtLeast(0)
    }
    val isMixedPlatforms = remember(games) {
        val distinctCount = games.asSequence().map { it.platformId }.distinct().take(2).count()
        distinctCount > 1
    }

    LockedPagedGridStage(
        items = games,
        selectedIndex = selectedIdx,
        stageTestTag = "game_poster_grid",
        columns = columns,
        rows = rows,
        contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
        columnSpacing = 8.dp,
        rowSpacing = 6.dp,
        accent = accent,
        secondaryAccent = secondaryAccent,
        onSelectIndex = { idx ->
            games.getOrNull(idx)?.let { onSelectGame(it.id) }
        },
        modifier = modifier.fillMaxSize()
    ) { game, _ ->
        val plat = platformsById[game.platformId]
        val selected = game.id == selectedGameId
        GameCoverCard(
            game = game,
            platformShortName = plat?.shortName ?: game.platformId.uppercase(),
            isSelected = selected,
            centerInUniformCell = isMixedPlatforms,
            fillCellBounds = true,
            onClick = {
                if (selected) onLaunchGame(game) else onSelectGame(game.id)
            },
            onLongClick = { onOpenDetails(game.id) }
        )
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
    columns: Int = LOCKED_GRID_COLUMNS,
    rows: Int = LOCKED_GRID_ROWS,
    canLoadMore: Boolean = false,
    isLoadingMore: Boolean = false,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    onSelectRom: (Int) -> Unit,
    onDownloadRom: (RommRom) -> Unit,
    onLaunchLocalGame: (Long) -> Unit,
    onLoadMoreRoms: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (roms.isEmpty()) return
    val context = LocalContext.current
    val selectedIdx = remember(roms, selectedRomId) {
        roms.indexOfFirst { it.id == selectedRomId }.coerceAtLeast(0)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LockedPagedGridStage(
            items = roms,
            selectedIndex = selectedIdx,
            stageTestTag = "romm_poster_grid",
            columns = columns,
            rows = rows,
            contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 6.dp),
            columnSpacing = 8.dp,
            rowSpacing = 6.dp,
            accent = accent,
            secondaryAccent = secondaryAccent,
            onSelectIndex = { idx ->
                roms.getOrNull(idx)?.let { onSelectRom(it.id) }
            },
            onNearEndPage = {
                if (canLoadMore && !isLoadingMore) {
                    onLoadMoreRoms?.invoke()
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { rom, _ ->
            val selected = rom.id == selectedRomId
            val localMatch = matchedLocalGameByRomId[rom.id]
            val dl = downloadsByRomId[rom.id]?.takeIf {
                it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
            }
            val coverModel = remember(rom.coverUrl, authHeader, context) {
                rommImageRequest(context, rom.coverUrl, authHeader, 220, 220)
            }
            var imageNaturalAspect by remember(rom.coverUrl) { mutableStateOf<Float?>(null) }
            val boxAspect = remember(rom.platformSlug, imageNaturalAspect) {
                resolveBoxArtAspectRatio(rom.platformSlug, imageNaturalAspect)
            }
            val cardShape = RoundedCornerShape(12.dp)

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val safeAspect = boxAspect.coerceIn(0.58f, 1.48f)
                    val trimmedMaxHeight = maxHeight * 0.92f
                    val targetW = minOf(maxWidth, trimmedMaxHeight * safeAspect)
                    val targetH = (targetW / safeAspect).coerceAtMost(trimmedMaxHeight)
                    Box(
                        modifier = Modifier
                            .width(targetW)
                            .height(targetH)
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
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(InfinityColors.OledBlack.copy(alpha = 0.82f))
                                    .drawBehind {
                                        drawRoundRect(
                                            color = InfinityColors.EnabledGreen.copy(alpha = 0.55f),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                                            style = Stroke(width = 0.9.dp.toPx())
                                        )
                                    }
                                    .padding(horizontal = 4.5.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Installed on Device",
                                    tint = InfinityColors.EnabledGreen,
                                    modifier = Modifier.size(11.dp)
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
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 12.5.sp
                    ),
                    color = InfinityColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    minLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .graphicsLayer { alpha = if (selected) 1f else 0f }
                )
            }
        }

        if (isLoadingMore) {
            CircularProgressIndicator(
                color = accent,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 30.dp, bottom = 10.dp)
                    .size(16.dp)
            )
        }
    }
}
