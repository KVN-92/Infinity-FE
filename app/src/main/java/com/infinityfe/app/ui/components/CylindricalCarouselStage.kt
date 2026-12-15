package com.infinityfe.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Minimum distinct item count required to fill all 7 visible slots (`-3, -2, -1, [0], +1, +2, +3`)
 * simultaneously across the edge-to-edge 3D carousel without duplicating any item on screen.
 */
const val MIN_CIRCULAR_CAROUSEL_ITEMS = 7

fun shouldUseCircularCarouselWrap(
    itemCount: Int,
    hasPendingPagination: Boolean = false
): Boolean = itemCount >= MIN_CIRCULAR_CAROUSEL_ITEMS && !hasPendingPagination

fun shortestCircularRingDelta(
    fromIndex: Int,
    toIndex: Int,
    itemCount: Int
): Int {
    if (itemCount <= 1) return 0
    val safeFrom = fromIndex.mod(itemCount)
    val safeTo = toIndex.mod(itemCount)
    var delta = (safeTo - safeFrom).mod(itemCount)
    if (delta > itemCount / 2) {
        delta -= itemCount
    }
    return delta
}

data class CylindricalVisibleSlot(
    val virtualSlot: Int,
    val itemIndex: Int,
    val signedOffset: Float
)

fun visibleCylindricalRingSlots(
    itemCount: Int,
    ringPosition: Float,
    circularWrap: Boolean
): List<CylindricalVisibleSlot> {
    if (itemCount <= 0) return emptyList()
    val centerSlot = ringPosition.roundToInt()
    val candidates = ((centerSlot - 4)..(centerSlot + 4)).mapNotNull { slot ->
        val signedOffset = slot - ringPosition
        if (abs(signedOffset) > 3.55f) return@mapNotNull null
        val itemIndex = if (circularWrap) {
            slot.mod(itemCount)
        } else {
            if (slot !in 0 until itemCount) return@mapNotNull null
            slot
        }
        CylindricalVisibleSlot(
            virtualSlot = slot,
            itemIndex = itemIndex,
            signedOffset = signedOffset
        )
    }

    val seen = HashSet<Int>(candidates.size)
    return candidates
        .sortedBy { abs(it.signedOffset) }
        .filter { seen.add(it.itemIndex) }
        .sortedBy { it.virtualSlot }
}

/**
 * Clean flat-plate 3D perspective stage projection (zero faux 3D extruded spines):
 * - Center (`0`): crisp flat cover (`scale = 1.00f`, `0°` rotationY, `0f` dim veil, `0f` blur).
 * - Flanking plates (`±1, ±2, ±3`): clean flat perspective angles (`±16° -> ±24° -> ±30°`),
 *   smooth dimming veil, and progressive depth-of-field blur.
 */
data class CylindricalSlotProjection(
    val signedOffset: Float,
    val scale: Float,
    val translationXPx: Float,
    val rotationYDeg: Float,
    val extrudedSpinePx: Float = 0f,
    val spineSideSign: Float = 0f,
    val alpha: Float,
    val dimAlpha: Float,
    val blurRadiusDp: Float = 0f,
    val shadowScale: Float,
    val shadowAlpha: Float,
    val zIndex: Float
)

data class CylindricalItemRenderState<T : Any>(
    val item: T,
    val itemIndex: Int,
    val isCentered: Boolean,
    val projection: CylindricalSlotProjection,
    val requestCenterOrActivate: (onAlreadyCentered: () -> Unit) -> Unit,
    val projectionProvider: () -> CylindricalSlotProjection = { projection }
)

fun computeMaxHeroSlotWidthDp(
    stageMaxWidth: Dp,
    maxHeroHeight: Dp,
    dominantAspect: Float
): Dp {
    val safeAspect = dominantAspect.coerceIn(0.60f, 1.48f)
    val heightDrivenWidth = maxHeroHeight * safeAspect
    val stageDrivenCap = stageMaxWidth * 0.352f
    return minOf(heightDrivenWidth, stageDrivenCap).coerceAtLeast(88.dp)
}

fun evaluateCylindricalSlotProjection(
    signedOffset: Float,
    stageWidthPx: Float,
    heroSlotWidthPx: Float
): CylindricalSlotProjection {
    val absOff = abs(signedOffset)
    val dir = sign(signedOffset)

    val scale = when {
        absOff <= 1f -> {
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(1.00f, 0.48f, t)
        }
        absOff <= 2f -> lerpFloat(0.48f, 0.36f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.36f, 0.26f, absOff - 2f)
        else -> lerpFloat(0.26f, 0.20f, (absOff - 3f).coerceIn(0f, 1f))
    }

    val w0 = heroSlotWidthPx
    val w1 = heroSlotWidthPx * 0.48f * 0.92f
    val w2 = heroSlotWidthPx * 0.36f * 0.84f
    val w3 = heroSlotWidthPx * 0.26f * 0.74f

    val usableHalfStage = (stageWidthPx * 0.495f).coerceAtLeast(0.5f * w0 + w1 + w2 * 0.8f)
    val x3Target = (usableHalfStage - 0.34f * w3).coerceAtLeast(0.5f * w0 + w1 + w2 * 0.7f)
    val minX1 = 0.5f * w0 + 0.5f * w1 + (heroSlotWidthPx * 0.085f)
    val spanAfterHero = (x3Target - minX1).coerceAtLeast(w1 + w2)

    val x1 = (minX1 + spanAfterHero * 0.07f).coerceAtMost(x3Target * 0.52f)
    val x2 = lerpFloat(x1, x3Target, 0.54f)
    val x3 = x3Target
    val x4 = x3 + (x3 - x2) * 0.86f

    val absTranslationX = when {
        absOff <= 1f -> lerpFloat(0f, x1, absOff)
        absOff <= 2f -> lerpFloat(x1, x2, absOff - 1f)
        absOff <= 3f -> lerpFloat(x2, x3, absOff - 2f)
        else -> lerpFloat(x3, x4, (absOff - 3f).coerceIn(0f, 1f))
    }

    val absAngle = when {
        absOff <= 1f -> lerpFloat(0f, 16f, absOff)
        absOff <= 2f -> lerpFloat(16f, 24f, absOff - 1f)
        absOff <= 3f -> lerpFloat(24f, 30f, absOff - 2f)
        else -> lerpFloat(30f, 34f, (absOff - 3f).coerceIn(0f, 1f))
    }
    val rotationYDeg = -dir * absAngle

    val alpha = when {
        absOff <= 1f -> lerpFloat(1.00f, 0.78f, absOff)
        absOff <= 2f -> lerpFloat(0.78f, 0.54f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.54f, 0.30f, absOff - 2f)
        absOff <= 3.52f -> lerpFloat(0.30f, 0.0f, (absOff - 3f) / 0.52f)
        else -> 0.0f
    }

    val dimAlpha = when {
        absOff <= 1f -> {
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(0.00f, 0.42f, t)
        }
        absOff <= 2f -> lerpFloat(0.42f, 0.58f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.58f, 0.70f, absOff - 2f)
        else -> lerpFloat(0.70f, 0.78f, (absOff - 3f).coerceIn(0f, 1f))
    }

    val blurRadiusDp = when {
        absOff <= 0.12f -> 0f
        absOff <= 1f -> lerpFloat(0f, 2.0f, ((absOff - 0.12f) / 0.88f).coerceIn(0f, 1f))
        absOff <= 2f -> lerpFloat(2.0f, 3.8f, absOff - 1f)
        absOff <= 3f -> lerpFloat(3.8f, 5.4f, absOff - 2f)
        else -> lerpFloat(5.4f, 6.6f, (absOff - 3f).coerceIn(0f, 1f))
    }

    val shadowScale = when {
        absOff <= 1f -> lerpFloat(1.04f, 0.48f, absOff)
        absOff <= 2f -> lerpFloat(0.48f, 0.35f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.35f, 0.25f, absOff - 2f)
        else -> lerpFloat(0.25f, 0.18f, (absOff - 3f).coerceIn(0f, 1f))
    }
    val shadowAlpha = when {
        absOff <= 1f -> lerpFloat(0.78f, 0.30f, absOff)
        absOff <= 2f -> lerpFloat(0.30f, 0.16f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.16f, 0.08f, absOff - 2f)
        else -> lerpFloat(0.08f, 0.0f, ((absOff - 3f) / 0.52f).coerceIn(0f, 1f))
    }

    val zIndex = (100f - absOff * 20f).coerceAtLeast(1f)

    return CylindricalSlotProjection(
        signedOffset = signedOffset,
        scale = scale,
        translationXPx = dir * absTranslationX,
        rotationYDeg = rotationYDeg,
        alpha = alpha,
        dimAlpha = dimAlpha,
        blurRadiusDp = blurRadiusDp,
        shadowScale = shadowScale,
        shadowAlpha = shadowAlpha,
        zIndex = zIndex
    )
}

/**
 * Preserved as a zero-allocation pass-through: dynamic per-frame GPU `RenderEffect` blur
 * across 6 flanking 3D cards caused visible carousel frame drops, while perspective scale,
 * alpha fade, and depth dim veil already deliver clean OLED depth-of-field at full frame rate.
 */
fun Modifier.carouselStageBlur(blurRadiusDp: Float): Modifier = this

@Composable
fun <T : Any> Cylindrical3DBoxCarouselStage(
    items: List<T>,
    activeIndex: Int,
    itemKey: (T) -> Any,
    stageMaxWidth: Dp,
    maxCardHeight: Dp,
    heroSlotWidth: Dp,
    shadowHeight: Dp,
    shadowGap: Dp,
    hasPendingPagination: Boolean = false,
    spotlightPrimaryColor: Color = LocalAccentColor.current,
    spotlightSecondaryColor: Color = LocalSecondaryAccentColor.current,
    pagerTestTag: String,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    heroReflectionContent: (@Composable (CylindricalItemRenderState<T>) -> Unit)? = null,
    itemContent: @Composable (CylindricalItemRenderState<T>) -> Unit
) {
    if (items.isEmpty()) return

    val count = items.size
    val safeActiveIndex = activeIndex.coerceIn(0, count - 1)
    val circularWrap = shouldUseCircularCarouselWrap(
        itemCount = count,
        hasPendingPagination = hasPendingPagination
    )

    val latestItems by rememberUpdatedState(items)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val latestCircularWrap by rememberUpdatedState(circularWrap)

    val coroutineScope = rememberCoroutineScope()
    val ringPosition = remember(count, circularWrap) {
        Animatable(safeActiveIndex.toFloat())
    }
    var isTouchDragging by remember { mutableStateOf(false) }

    DisposableEffect(isTouchDragging) {
        if (isTouchDragging) {
            UserInteractionThrottle.onScrollStart()
        }
        onDispose {
            if (isTouchDragging) {
                UserInteractionThrottle.onScrollEnd()
            }
        }
    }

    val animatedSpotlightPrimary by animateColorAsState(
        targetValue = spotlightPrimaryColor,
        animationSpec = tween(durationMillis = 360),
        label = "${pagerTestTag}_spotPrimary"
    )
    val animatedSpotlightSecondary by animateColorAsState(
        targetValue = spotlightSecondaryColor,
        animationSpec = tween(durationMillis = 360),
        label = "${pagerTestTag}_spotSecondary"
    )

    LaunchedEffect(safeActiveIndex, count, circularWrap) {
        if (isTouchDragging || count <= 0) return@LaunchedEffect
        val currentSlot = ringPosition.targetValue.roundToInt()
        val targetSlot = if (circularWrap) {
            val currentMod = currentSlot.mod(count)
            val delta = shortestCircularRingDelta(
                fromIndex = currentMod,
                toIndex = safeActiveIndex,
                itemCount = count
            )
            currentSlot + delta
        } else {
            safeActiveIndex
        }
        if (targetSlot != currentSlot || abs(ringPosition.value - targetSlot.toFloat()) > 0.005f) {
            runCatching {
                ringPosition.animateTo(
                    targetValue = targetSlot.toFloat(),
                    animationSpec = ConsoleMotion.CarouselSnapSpring
                )
            }
        }
    }

    val density = LocalDensity.current
    val stageWidthPx = with(density) { stageMaxWidth.toPx() }.coerceAtLeast(1f)
    val heroSlotWidthPx = with(density) { heroSlotWidth.toPx() }.coerceAtLeast(1f)
    val dragPixelsPerSlot = (heroSlotWidthPx * 0.82f).coerceAtLeast(with(density) { 64.dp.toPx() })

    val draggableState = rememberDraggableState { deltaPx ->
        val currentCount = latestItems.size
        if (currentCount <= 1) return@rememberDraggableState
        val rawNext = ringPosition.value - (deltaPx / dragPixelsPerSlot)
        val boundedNext = if (latestCircularWrap) {
            rawNext
        } else {
            rawNext.coerceIn(-0.28f, (currentCount - 1).toFloat() + 0.28f)
        }
        coroutineScope.launch {
            ringPosition.snapTo(boundedNext)
        }
    }

    // Discrete slot tracking: ONLY recomposes when crossing a whole slot boundary instead of 60-120x/sec.
    val nearestCenterVirtualSlot by remember(count, circularWrap) {
        derivedStateOf { ringPosition.value.roundToInt() }
    }
    val isCarouselSettled by remember(count, circularWrap) {
        derivedStateOf {
            !isTouchDragging && abs(ringPosition.value - ringPosition.value.roundToInt()) < 0.045f
        }
    }
    val visibleSlots = remember(count, nearestCenterVirtualSlot, circularWrap) {
        if (count <= 0) {
            emptyList()
        } else {
            val candidates = ((nearestCenterVirtualSlot - 4)..(nearestCenterVirtualSlot + 4)).mapNotNull { slot ->
                val itemIndex = if (circularWrap) {
                    slot.mod(count)
                } else {
                    if (slot !in 0 until count) return@mapNotNull null
                    slot
                }
                CylindricalVisibleSlot(
                    virtualSlot = slot,
                    itemIndex = itemIndex,
                    signedOffset = (slot - nearestCenterVirtualSlot).toFloat()
                )
            }
            val seen = HashSet<Int>(candidates.size)
            candidates
                .sortedBy { abs(it.signedOffset) }
                .filter { seen.add(it.itemIndex) }
                .sortedBy { it.virtualSlot }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = count > 1,
                onDragStarted = {
                    isTouchDragging = true
                },
                onDragStopped = { velocityPxPerSec ->
                    isTouchDragging = false
                    val currentCount = latestItems.size
                    if (currentCount <= 0) return@draggable
                    val velocitySlots = (-velocityPxPerSec / dragPixelsPerSlot).coerceIn(-8f, 8f)
                    val baseSlot = ringPosition.value.roundToInt()
                    val flingStep = (velocitySlots * 0.22f).roundToInt().coerceIn(-3, 3)
                    val rawTargetSlot = (ringPosition.value + velocitySlots * 0.16f).roundToInt()
                        .coerceIn(baseSlot - 3, baseSlot + 3)
                        .let { candidate ->
                            if (candidate == baseSlot && flingStep != 0) baseSlot + flingStep else candidate
                        }
                    val targetSlot = if (latestCircularWrap) {
                        rawTargetSlot
                    } else {
                        rawTargetSlot.coerceIn(0, currentCount - 1)
                    }
                    val settledIndex = if (latestCircularWrap) {
                        targetSlot.mod(currentCount)
                    } else {
                        targetSlot
                    }
                    latestOnSelectIndex(settledIndex)
                    coroutineScope.launch {
                        runCatching {
                            ringPosition.animateTo(
                                targetValue = targetSlot.toFloat(),
                                animationSpec = ConsoleMotion.CarouselSnapSpring
                            )
                        }
                    }
                }
            )
            .testTag(pagerTestTag)
    ) {
        CylindricalHeroSpotlightBackdrop(
            primaryColor = animatedSpotlightPrimary,
            secondaryColor = animatedSpotlightSecondary,
            heroSlotWidthPx = heroSlotWidthPx,
            heroHeightPx = with(density) { maxCardHeight.toPx() }.coerceAtLeast(1f),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
        )

        for (slot in visibleSlots) {
            val item = items.getOrNull(slot.itemIndex) ?: continue
            key(slot.virtualSlot, itemKey(item)) {
                val settledProjection = remember(slot.virtualSlot, nearestCenterVirtualSlot, stageWidthPx, heroSlotWidthPx) {
                    evaluateCylindricalSlotProjection(
                        signedOffset = (slot.virtualSlot - nearestCenterVirtualSlot).toFloat(),
                        stageWidthPx = stageWidthPx,
                        heroSlotWidthPx = heroSlotWidthPx
                    )
                }
                val liveProjectionProvider = remember(slot.virtualSlot, stageWidthPx, heroSlotWidthPx, ringPosition) {
                    {
                        evaluateCylindricalSlotProjection(
                            signedOffset = slot.virtualSlot - ringPosition.value,
                            stageWidthPx = stageWidthPx,
                            heroSlotWidthPx = heroSlotWidthPx
                        )
                    }
                }
                val isCentered = if (circularWrap) {
                    slot.virtualSlot == nearestCenterVirtualSlot && slot.itemIndex == safeActiveIndex
                } else {
                    slot.itemIndex == safeActiveIndex && slot.virtualSlot == nearestCenterVirtualSlot
                }

                val requestCenterOrActivate: (() -> Unit) -> Unit = remember(
                    slot.itemIndex,
                    slot.virtualSlot,
                    safeActiveIndex,
                    ringPosition
                ) {
                    { onAlreadyCentered ->
                        val liveSignedOffset = slot.virtualSlot - ringPosition.value
                        if (slot.itemIndex == safeActiveIndex && abs(liveSignedOffset) < 0.35f) {
                            onAlreadyCentered()
                        } else {
                            latestOnSelectIndex(slot.itemIndex)
                            coroutineScope.launch {
                                runCatching {
                                    ringPosition.animateTo(
                                        targetValue = slot.virtualSlot.toFloat(),
                                        animationSpec = ConsoleMotion.CarouselSnapSpring
                                    )
                                }
                            }
                        }
                    }
                }

                val renderState = remember(item, slot.itemIndex, isCentered, settledProjection, requestCenterOrActivate, liveProjectionProvider) {
                    CylindricalItemRenderState(
                        item = item,
                        itemIndex = slot.itemIndex,
                        isCentered = isCentered,
                        projection = settledProjection,
                        requestCenterOrActivate = requestCenterOrActivate,
                        projectionProvider = liveProjectionProvider
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset {
                            IntOffset(liveProjectionProvider().translationXPx.roundToInt(), 0)
                        }
                        .zIndex(settledProjection.zIndex)
                ) {
                    Box(
                        modifier = Modifier
                            .width(heroSlotWidth)
                            .height(maxCardHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        itemContent(renderState)
                    }

                    Spacer(modifier = Modifier.height(shadowGap))

                    if (isCentered && isCarouselSettled && heroReflectionContent != null) {
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .width(heroSlotWidth)
                                .height(shadowHeight)
                        ) {
                            CylindricalFloorShadow(
                                projection = settledProjection,
                                projectionProvider = liveProjectionProvider,
                                isCentered = true,
                                rimTint = animatedSpotlightPrimary,
                                modifier = Modifier
                                    .width((heroSlotWidth * 0.96f).coerceAtLeast(52.dp))
                                    .height((shadowHeight * 0.42f).coerceAtLeast(10.dp))
                            )
                            heroReflectionContent(renderState)
                        }
                    } else {
                        CylindricalFloorShadow(
                            projection = settledProjection,
                            projectionProvider = liveProjectionProvider,
                            isCentered = isCentered,
                            rimTint = if (isCentered) animatedSpotlightPrimary else null,
                            modifier = Modifier
                                .width((heroSlotWidth * 0.94f).coerceAtLeast(52.dp))
                                .height(shadowHeight)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Glossy OLED stage floor mirror reflection directly beneath the centered 3D carousel hero cover.
 * Vertically flips the full-height hero artwork and masks the top reflection band with an offscreen
 * `DstIn` alpha fade (`0.32f -> 0f`) at 0 FPS when resting.
 */
@Composable
fun OledHeroFloorReflection(
    cardWidth: Dp,
    fullCardHeight: Dp,
    reflectionHeight: Dp,
    cardShape: Shape,
    reflectionFadeProgress: Float = 1f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val clampedFade = reflectionFadeProgress.coerceIn(0f, 1f)
    if (clampedFade <= 0.02f || reflectionHeight <= 2.dp) return

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .width(cardWidth)
            .height(reflectionHeight)
            .clipToBounds()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = clampedFade
            }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.30f),
                            0.46f to Color.White.copy(alpha = 0.11f),
                            1.0f to Color.Transparent
                        )
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        Box(
            modifier = Modifier
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .width(cardWidth)
                .height(fullCardHeight)
                .graphicsLayer {
                    scaleY = -1f
                }
                .clip(cardShape)
        ) {
            content()
        }
    }
}

@Composable
private fun CylindricalHeroSpotlightBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    heroSlotWidthPx: Float,
    heroHeightPx: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.47f
                val outerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 1.15f)
                    .coerceAtLeast(110f)
                val innerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 0.70f)
                    .coerceAtLeast(68f)
                val center = Offset(cx, cy)

                val outerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondaryColor.copy(alpha = 0.14f),
                        0.50f to primaryColor.copy(alpha = 0.08f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius
                )
                val innerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryColor.copy(alpha = 0.16f),
                        0.56f to primaryColor.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = innerRadius
                )

                onDrawBehind {
                    drawCircle(
                        brush = outerBrush,
                        radius = outerRadius,
                        center = center
                    )
                    drawCircle(
                        brush = innerBrush,
                        radius = innerRadius,
                        center = center
                    )
                }
            }
    )
}

@Composable
fun CylindricalFloorShadow(
    projection: CylindricalSlotProjection,
    isCentered: Boolean,
    rimTint: Color? = null,
    modifier: Modifier = Modifier,
    projectionProvider: () -> CylindricalSlotProjection = { projection }
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                val p = projectionProvider()
                scaleX = p.shadowScale
                scaleY = 0.72f + 0.28f * p.shadowScale
                alpha = p.shadowAlpha.coerceIn(0f, 1f)
            }
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.50f
                val rx = (size.width * 0.48f).coerceAtLeast(1f)
                val ry = (size.height * 0.42f).coerceAtLeast(1f)
                val center = Offset(cx, cy)

                val darkBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.84f),
                        Color.Black.copy(alpha = 0.38f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = rx
                )
                val rimBrush = if (isCentered && rimTint != null) {
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to rimTint.copy(alpha = 0.14f),
                            0.55f to rimTint.copy(alpha = 0.05f),
                            1.0f to Color.Transparent
                        ),
                        center = center,
                        radius = rx * 0.88f
                    )
                } else {
                    null
                }
                val darkTopLeft = Offset(cx - rx, cy - ry)
                val darkSize = Size(rx * 2f, ry * 2f)
                val rimTopLeft = Offset(cx - rx * 0.88f, cy - ry * 0.82f)
                val rimSize = Size(rx * 1.76f, ry * 1.64f)

                onDrawBehind {
                    drawOval(
                        brush = darkBrush,
                        topLeft = darkTopLeft,
                        size = darkSize
                    )
                    if (rimBrush != null) {
                        drawOval(
                            brush = rimBrush,
                            topLeft = rimTopLeft,
                            size = rimSize
                        )
                    }
                }
            }
    )
}
