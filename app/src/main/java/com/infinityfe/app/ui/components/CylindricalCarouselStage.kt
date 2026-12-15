package com.infinityfe.app.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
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
 * Clean flat-plate 3D perspective stage projection:
 * - Center (`0`): crisp flat cover (`scale = 1.00f`, `0°` rotationY, `0f` dim veil).
 * - Flanking plates (`±1, ±2, ±3`): clean perspective angles (`±16° -> ±24° -> ±30°`) and
 *   smooth OLED depth dimming.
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

private fun piecewiseStep(
    absOff: Float,
    v0: Float,
    v1: Float,
    v2: Float,
    v3: Float,
    v4: Float,
    smoothFirstSegment: Boolean = false
): Float = when {
    absOff <= 1f -> {
        val t = if (smoothFirstSegment) absOff * absOff * (3f - 2f * absOff) else absOff
        lerpFloat(v0, v1, t)
    }
    absOff <= 2f -> lerpFloat(v1, v2, absOff - 1f)
    absOff <= 3f -> lerpFloat(v2, v3, absOff - 2f)
    else -> lerpFloat(v3, v4, (absOff - 3f).coerceIn(0f, 1f))
}

fun evaluateCylindricalSlotProjection(
    signedOffset: Float,
    stageWidthPx: Float,
    heroSlotWidthPx: Float
): CylindricalSlotProjection {
    val absOff = abs(signedOffset)
    val dir = sign(signedOffset)

    val scale = piecewiseStep(absOff, 1.00f, 0.48f, 0.36f, 0.26f, 0.20f, smoothFirstSegment = true)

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

    val absTranslationX = piecewiseStep(absOff, 0f, x1, x2, x3, x4)
    val rotationYDeg = -dir * piecewiseStep(absOff, 0f, 16f, 24f, 30f, 34f)
    val alpha = if (absOff > 3.52f) 0f else when {
        absOff <= 3f -> piecewiseStep(absOff, 1.00f, 0.78f, 0.54f, 0.30f, 0.0f)
        else -> lerpFloat(0.30f, 0.0f, (absOff - 3f) / 0.52f)
    }
    val dimAlpha = piecewiseStep(absOff, 0.00f, 0.42f, 0.58f, 0.70f, 0.78f, smoothFirstSegment = true)
    val blurRadiusDp = when {
        absOff <= 0.12f -> 0f
        absOff <= 1f -> lerpFloat(0f, 2.0f, ((absOff - 0.12f) / 0.88f).coerceIn(0f, 1f))
        else -> piecewiseStep(absOff, 0f, 2.0f, 3.8f, 5.4f, 6.6f)
    }
    val shadowScale = piecewiseStep(absOff, 1.04f, 0.48f, 0.35f, 0.25f, 0.18f)
    val shadowAlpha = when {
        absOff <= 3f -> piecewiseStep(absOff, 0.78f, 0.30f, 0.16f, 0.08f, 0.0f)
        else -> lerpFloat(0.08f, 0.0f, ((absOff - 3f) / 0.52f).coerceIn(0f, 1f))
    }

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
        zIndex = (100f - absOff * 20f).coerceAtLeast(1f)
    )
}

/**
 * Zero-allocation pass-through: perspective scale, alpha fade, and depth dimming deliver clean
 * OLED depth-of-field at full frame rate without dynamic GPU blur overhead.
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
    var dragRingPosition by remember(count, circularWrap) {
        mutableFloatStateOf(safeActiveIndex.toFloat())
    }
    val currentRingPosition: () -> Float = remember(ringPosition) {
        { if (isTouchDragging) dragRingPosition else ringPosition.value }
    }

    val isCarouselMotionActive by remember(count, circularWrap) {
        derivedStateOf {
            isTouchDragging || abs(ringPosition.value - ringPosition.targetValue) > 0.015f
        }
    }

    DisposableEffect(isCarouselMotionActive) {
        if (isCarouselMotionActive) {
            UserInteractionThrottle.onScrollStart()
        }
        onDispose {
            if (isCarouselMotionActive) {
                UserInteractionThrottle.onScrollEnd()
            }
        }
    }

    val spotlightPrimaryState = animateColorAsState(
        targetValue = spotlightPrimaryColor,
        animationSpec = tween(durationMillis = 320, easing = ConsoleMotion.GentleEase),
        label = "${pagerTestTag}_spotPrimary"
    )
    val spotlightSecondaryState = animateColorAsState(
        targetValue = spotlightSecondaryColor,
        animationSpec = tween(durationMillis = 320, easing = ConsoleMotion.GentleEase),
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
        val remaining = abs(targetSlot.toFloat() - ringPosition.value)
        if (targetSlot != currentSlot || remaining > 0.005f) {
            // Preserve live velocity and switch to the silkier glide spring during held flow
            val spec = if (ringPosition.isRunning || remaining > 1.25f) {
                ConsoleMotion.CarouselGlideSpring
            } else {
                ConsoleMotion.CarouselSnapSpring
            }
            runCatching {
                ringPosition.animateTo(
                    targetValue = targetSlot.toFloat(),
                    animationSpec = spec,
                    initialVelocity = ringPosition.velocity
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
        val rawNext = dragRingPosition - (deltaPx / dragPixelsPerSlot)
        dragRingPosition = if (latestCircularWrap) {
            rawNext
        } else {
            rawNext.coerceIn(-0.28f, (currentCount - 1).toFloat() + 0.28f)
        }
    }

    // Discrete slot window: recomposes ONLY when crossing a whole slot boundary instead of per frame.
    val nearestCenterVirtualSlot by remember(count, circularWrap) {
        derivedStateOf { currentRingPosition().roundToInt() }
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
                    dragRingPosition = ringPosition.value
                    isTouchDragging = true
                    coroutineScope.launch { ringPosition.stop() }
                },
                onDragStopped = { velocityPxPerSec ->
                    val releasedPosition = dragRingPosition
                    isTouchDragging = false
                    val currentCount = latestItems.size
                    if (currentCount <= 0) return@draggable
                    val velocitySlots = (-velocityPxPerSec / dragPixelsPerSlot).coerceIn(-8f, 8f)
                    val baseSlot = releasedPosition.roundToInt()
                    val flingStep = (velocitySlots * 0.24f).roundToInt().coerceIn(-3, 3)
                    val rawTargetSlot = (releasedPosition + velocitySlots * 0.18f).roundToInt()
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
                            ringPosition.snapTo(releasedPosition)
                            ringPosition.animateTo(
                                targetValue = targetSlot.toFloat(),
                                animationSpec = ConsoleMotion.CarouselGlideSpring,
                                initialVelocity = velocitySlots
                            )
                        }
                    }
                }
            )
            .testTag(pagerTestTag)
    ) {
        CylindricalHeroSpotlightBackdrop(
            primaryColorState = spotlightPrimaryState,
            secondaryColorState = spotlightSecondaryState,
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
                val liveProjectionProvider = remember(slot.virtualSlot, stageWidthPx, heroSlotWidthPx, currentRingPosition) {
                    {
                        evaluateCylindricalSlotProjection(
                            signedOffset = slot.virtualSlot - currentRingPosition(),
                            stageWidthPx = stageWidthPx,
                            heroSlotWidthPx = heroSlotWidthPx
                        )
                    }
                }
                val isCentered = slot.virtualSlot == nearestCenterVirtualSlot &&
                    slot.itemIndex == safeActiveIndex

                val requestCenterOrActivate: (() -> Unit) -> Unit = remember(
                    slot.itemIndex,
                    slot.virtualSlot,
                    safeActiveIndex,
                    ringPosition
                ) {
                    { onAlreadyCentered ->
                        val liveSignedOffset = slot.virtualSlot - currentRingPosition()
                        if (slot.itemIndex == safeActiveIndex && abs(liveSignedOffset) < 0.35f) {
                            onAlreadyCentered()
                        } else {
                            latestOnSelectIndex(slot.itemIndex)
                            coroutineScope.launch {
                                runCatching {
                                    ringPosition.animateTo(
                                        targetValue = slot.virtualSlot.toFloat(),
                                        animationSpec = ConsoleMotion.CarouselGlideSpring,
                                        initialVelocity = ringPosition.velocity
                                    )
                                }
                            }
                        }
                    }
                }

                val renderState = remember(
                    item,
                    slot.itemIndex,
                    isCentered,
                    settledProjection,
                    requestCenterOrActivate,
                    liveProjectionProvider
                ) {
                    CylindricalItemRenderState(
                        item = item,
                        itemIndex = slot.itemIndex,
                        isCentered = isCentered,
                        projection = settledProjection,
                        requestCenterOrActivate = requestCenterOrActivate,
                        projectionProvider = liveProjectionProvider
                    )
                }

                // Pure GPU transform translationX: zero per-frame layout/placement invalidation
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .zIndex(settledProjection.zIndex)
                        .graphicsLayer {
                            translationX = liveProjectionProvider().translationXPx
                        }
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

                    CylindricalFloorShadow(
                        projection = settledProjection,
                        projectionProvider = liveProjectionProvider,
                        isCentered = isCentered,
                        rimTintState = if (isCentered) spotlightPrimaryState else null,
                        modifier = Modifier
                            .width((heroSlotWidth * 0.96f).coerceAtLeast(52.dp))
                            .height(shadowHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun CylindricalHeroSpotlightBackdrop(
    primaryColorState: State<Color>,
    secondaryColorState: State<Color>,
    heroSlotWidthPx: Float,
    heroHeightPx: Float,
    modifier: Modifier = Modifier
) {
    // Draw-phase only (no full-screen CompositingStrategy.Offscreen FBO allocation)
    Box(
        modifier = modifier.drawBehind {
            val primaryColor = primaryColorState.value
            val secondaryColor = secondaryColorState.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.47f
            val baseSpan = maxOf(heroSlotWidthPx, heroHeightPx)
            val outerRadius = (baseSpan * 1.15f).coerceAtLeast(110f)
            val innerRadius = (baseSpan * 0.70f).coerceAtLeast(68f)
            val center = Offset(cx, cy)

            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondaryColor.copy(alpha = 0.14f),
                        0.50f to primaryColor.copy(alpha = 0.08f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius
                ),
                radius = outerRadius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryColor.copy(alpha = 0.16f),
                        0.56f to primaryColor.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = innerRadius
                ),
                radius = innerRadius,
                center = center
            )
        }
    )
}

@Composable
fun CylindricalFloorShadow(
    projection: CylindricalSlotProjection,
    isCentered: Boolean,
    rimTint: Color? = null,
    modifier: Modifier = Modifier,
    rimTintState: State<Color>? = null,
    projectionProvider: () -> CylindricalSlotProjection = { projection }
) {
    val resolvedTint = rimTintState?.value ?: rimTint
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
                val cy = size.height * 0.44f
                val rx = (size.width * 0.48f).coerceAtLeast(1f)
                val ry = (size.height * 0.38f).coerceAtLeast(1f)
                val center = Offset(cx, cy)

                val darkBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.86f),
                        Color.Black.copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = rx
                )
                val glowBrush = if (isCentered && resolvedTint != null) {
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to resolvedTint.copy(alpha = 0.28f),
                            0.48f to resolvedTint.copy(alpha = 0.11f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(cx, cy + ry * 0.12f),
                        radius = rx * 0.96f
                    )
                } else {
                    null
                }
                val darkTopLeft = Offset(cx - rx, cy - ry)
                val darkSize = Size(rx * 2f, ry * 2f)
                val glowTopLeft = Offset(cx - rx * 0.96f, cy - ry * 0.88f)
                val glowSize = Size(rx * 1.92f, ry * 1.96f)

                onDrawBehind {
                    if (glowBrush != null) {
                        drawOval(brush = glowBrush, topLeft = glowTopLeft, size = glowSize)
                    }
                    drawOval(brush = darkBrush, topLeft = darkTopLeft, size = darkSize)
                }
            }
    )
}
