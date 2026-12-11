package com.infinityfe.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.compose.ui.zIndex
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.PlatformGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Minimum distinct item count required to fill all 7 visible slots (`-3, -2, -1, 0, +1, +2, +3`)
 * simultaneously around the 3D cylindrical ring without duplicating any item on screen.
 */
const val MIN_CIRCULAR_CAROUSEL_ITEMS = 7

/**
 * Pure policy helper shared between the 3D Carousel UI and ViewModel gamepad handlers so touch
 * ring wrapping and D-pad Left/Right modular wrapping activate under identical conditions.
 */
fun shouldUseCircularCarouselWrap(
    itemCount: Int,
    hasPendingPagination: Boolean = false
): Boolean = itemCount >= MIN_CIRCULAR_CAROUSEL_ITEMS && !hasPendingPagination

/**
 * Computes the shortest signed slot delta (`-count/2 .. +count/2`) around a circular ring of size
 * [itemCount] from [fromIndex] to [toIndex], so crossing `0 <-> lastIndex` steps by `±1` rather
 * than rewinding across the entire list.
 */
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

/**
 * Virtual ring slot entry pairing an unbounded integer [virtualSlot] with its resolved [itemIndex]
 * and continuous [signedOffset] (`virtualSlot - ringPosition`, negative = left/previous, positive = right/next).
 */
data class CylindricalVisibleSlot(
    val virtualSlot: Int,
    val itemIndex: Int,
    val signedOffset: Float
)

/**
 * Resolves the visible window of up to 3 previous + center hero + 3 next (+ incoming transition)
 * slots around [ringPosition], deduplicating item indices so no item ever renders twice simultaneously.
 */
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

    // Prioritize slots closest to center so 7-item circular rings never duplicate an item at ±3.5
    val seen = HashSet<Int>(candidates.size)
    return candidates
        .sortedBy { abs(it.signedOffset) }
        .filter { seen.add(it.itemIndex) }
        .sortedBy { it.virtualSlot }
}

/**
 * Evaluated 3D cylindrical projection for a single slot at [signedOffset] from the hero spotlight:
 * - Hero center (`0`): `scale = 1.00f` (`~1.45x` larger than `±1` at `0.69f`), `0°` rotationY, `0f` spine.
 * - Side neighbors (`±1, ±2, ±3`): progressive scale taper (`0.69f -> 0.55f -> 0.43f`), perspective
 *   Y-rotation matching the reference 3D block ring (`left > 0°` showing outer-left spine,
 *   `right < 0°` showing outer-right spine), non-linear horizontal chord placement so all 7 boxes
 *   fit comfortably inside [stageWidthPx], and monotonic z-order / floor-shadow falloff.
 */
data class CylindricalSlotProjection(
    val signedOffset: Float,
    val scale: Float,
    val translationXPx: Float,
    val rotationYDeg: Float,
    val extrudedSpinePx: Float,
    val spineSideSign: Float, // -1f = outer-left spine, 0f = center, +1f = outer-right spine
    val alpha: Float,
    val shadowScale: Float,
    val shadowAlpha: Float,
    val zIndex: Float
)

data class CylindricalItemRenderState<T>(
    val item: T,
    val itemIndex: Int,
    val isCentered: Boolean,
    val projection: CylindricalSlotProjection,
    val floatBobDp: Float,
    val floatTiltXDeg: Float,
    val floatTiltYDeg: Float,
    val floatTiltZDeg: Float,
    val hoverDamp: Float,
    val requestCenterOrActivate: (onAlreadyCentered: () -> Unit) -> Unit
)

fun computeMaxHeroSlotWidthDp(
    stageMaxWidth: Dp,
    maxHeroHeight: Dp,
    dominantAspect: Float
): Dp {
    val safeAspect = dominantAspect.coerceIn(0.60f, 1.48f)
    val heightDrivenWidth = maxHeroHeight * safeAspect
    // Keep 3.65x foreshortened card widths + balanced inter-card gaps cleanly inside stageMaxWidth
    val stageDrivenCap = stageMaxWidth * 0.242f
    return minOf(heightDrivenWidth, stageDrivenCap).coerceAtLeast(68.dp)
}

fun evaluateCylindricalSlotProjection(
    signedOffset: Float,
    stageWidthPx: Float,
    heroSlotWidthPx: Float,
    maxSpinePx: Float
): CylindricalSlotProjection {
    val absOff = abs(signedOffset)
    val dir = sign(signedOffset)

    // 1. Scale taper: Hero 1.00f (~1.45x over ±1 at 0.69f) -> ±2 at 0.55f -> ±3 at 0.43f
    val scale = when {
        absOff <= 1f -> {
            // Smooth ease curve so center spotlight blossoms prominently
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(1.00f, 0.69f, t)
        }
        absOff <= 2f -> lerpFloat(0.69f, 0.55f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.55f, 0.43f, absOff - 2f)
        else -> lerpFloat(0.43f, 0.34f, (absOff - 3f).coerceIn(0f, 1f))
    }

    // 2. Non-linear horizontal chord positions so -3, -2, -1, [0], +1, +2, +3 all fit cleanly inside stageWidthPx
    val w0 = heroSlotWidthPx
    val w1 = heroSlotWidthPx * 0.69f * 0.89f
    val w2 = heroSlotWidthPx * 0.55f * 0.79f
    val w3 = heroSlotWidthPx * 0.43f * 0.70f
    val bodyHalfSpan = 0.5f * w0 + w1 + w2 + w3
    val usableHalfStage = (stageWidthPx * 0.478f).coerceAtLeast(bodyHalfSpan + 6f)
    val freeSpace = (usableHalfStage - bodyHalfSpan).coerceAtLeast(4f)

    // Cap gaps on tall narrow cases (Switch/DVD) so the 7 boxes form a cohesive 3D ring rather than drifting apart
    val gap01 = minOf(freeSpace * 0.42f, heroSlotWidthPx * 0.23f)
    val gap12 = minOf(freeSpace * 0.32f, heroSlotWidthPx * 0.17f)
    val gap23 = minOf(freeSpace * 0.24f, heroSlotWidthPx * 0.13f)

    val x1 = 0.5f * w0 + gap01 + 0.5f * w1
    val x2 = x1 + 0.5f * w1 + gap12 + 0.5f * w2
    val x3 = x2 + 0.5f * w2 + gap23 + 0.5f * w3
    val x4 = x3 + w3 * 0.90f

    val absTranslationX = when {
        absOff <= 1f -> lerpFloat(0f, x1, absOff)
        absOff <= 2f -> lerpFloat(x1, x2, absOff - 1f)
        absOff <= 3f -> lerpFloat(x2, x3, absOff - 2f)
        else -> lerpFloat(x3, x4, (absOff - 3f).coerceIn(0f, 1f))
    }

    // 3. 3D Ring Y-Rotation matching reference GIF:
    // Left cards (signedOffset < 0) -> positive rotationY (outer-left edge closer/taller, inner-right recedes, left spine visible)
    // Center card (signedOffset == 0) -> 0° straight-on
    // Right cards (signedOffset > 0) -> negative rotationY (outer-right edge closer/taller, inner-left recedes, right spine visible)
    val absAngle = when {
        absOff <= 1f -> lerpFloat(0f, 25f, absOff)
        absOff <= 2f -> lerpFloat(25f, 36f, absOff - 1f)
        absOff <= 3f -> lerpFloat(36f, 45f, absOff - 2f)
        else -> lerpFloat(45f, 52f, (absOff - 3f).coerceIn(0f, 1f))
    }
    val rotationYDeg = -dir * absAngle

    // 4. Physical 3D Extruded Outer Box Spine thickness (0px at center 0°, opening smoothly on angled side cards)
    val spineFactor = when {
        absOff <= 0.04f -> 0f
        absOff <= 1f -> lerpFloat(0f, 0.84f, ((absOff - 0.04f) / 0.96f).coerceIn(0f, 1f))
        absOff <= 2f -> lerpFloat(0.84f, 1.00f, absOff - 1f)
        else -> 1.00f
    }
    val extrudedSpinePx = maxSpinePx * spineFactor
    val spineSideSign = if (absOff <= 0.04f) 0f else dir

    // 5. Atmospheric depth opacity & smooth outer ring horizon fade past ±3
    val alpha = when {
        absOff <= 1f -> lerpFloat(1.00f, 0.92f, absOff)
        absOff <= 2f -> lerpFloat(0.92f, 0.78f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.78f, 0.60f, absOff - 2f)
        absOff <= 3.48f -> lerpFloat(0.60f, 0.0f, (absOff - 3f) / 0.48f)
        else -> 0.0f
    }

    val shadowScale = when {
        absOff <= 1f -> lerpFloat(1.00f, 0.68f, absOff)
        absOff <= 2f -> lerpFloat(0.68f, 0.53f, absOff - 1f)
        else -> lerpFloat(0.53f, 0.40f, (absOff - 2f).coerceIn(0f, 1.5f))
    }
    val shadowAlpha = when {
        absOff <= 1f -> lerpFloat(0.68f, 0.40f, absOff)
        absOff <= 2f -> lerpFloat(0.40f, 0.28f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.28f, 0.18f, absOff - 2f)
        else -> lerpFloat(0.18f, 0.0f, ((absOff - 3f) / 0.48f).coerceIn(0f, 1f))
    }

    val zIndex = (100f - absOff * 18f).coerceAtLeast(1f)

    return CylindricalSlotProjection(
        signedOffset = signedOffset,
        scale = scale,
        translationXPx = dir * absTranslationX,
        rotationYDeg = rotationYDeg,
        extrudedSpinePx = extrudedSpinePx,
        spineSideSign = spineSideSign,
        alpha = alpha,
        shadowScale = shadowScale,
        shadowAlpha = shadowAlpha,
        zIndex = zIndex
    )
}

/**
 * Draws a physical 3D extruded outer box spine (shaded side-wall slab + center case seam + crisp
 * architectural top/bottom corner bevel lines matching the reference 3D carousel GIF) along the
 * visible outer edge of angled cards (`left` edge when `spineSideSign < 0`, `right` edge when `> 0`,
 * and `0px` when centered at `0°`).
 */
fun Modifier.drawExtruded3DBoxSpine(
    extrudedSpinePxProvider: () -> Float,
    spineSideSignProvider: () -> Float,
    glass: PlatformGlassPalette,
    cornerInsetDp: Dp = 6.dp
): Modifier = this.drawBehind {
    val spineW = extrudedSpinePxProvider()
    val side = spineSideSignProvider()
    if (spineW <= 0.6f || side == 0f) return@drawBehind

    val w = size.width
    val h = size.height
    val cornerY = cornerInsetDp.toPx().coerceAtMost(h * 0.14f)
    val perspectiveBevelY = (spineW * 0.42f).coerceAtMost(h * 0.12f)

    val frontEdgeX = if (side < 0f) 1.0f else w - 1.0f
    val backEdgeX = if (side < 0f) -spineW else w + spineW

    val frontTopY = cornerY * 0.45f
    val frontBotY = h - cornerY * 0.45f
    val backTopY = frontTopY + perspectiveBevelY
    val backBotY = (frontBotY - perspectiveBevelY).coerceAtLeast(backTopY + 4f)

    val slabPath = Path().apply {
        moveTo(frontEdgeX, frontTopY)
        lineTo(backEdgeX, backTopY)
        lineTo(backEdgeX, backBotY)
        lineTo(frontEdgeX, frontBotY)
        close()
    }

    val wallTop = lerp(glass.topColor, InfinityColors.OledBlack, 0.34f)
    val wallMid = lerp(glass.bottomColor, InfinityColors.OledBlack, 0.54f)
    val wallBot = lerp(glass.bottomColor, InfinityColors.OledBlack, 0.72f)

    drawPath(
        path = slabPath,
        brush = Brush.verticalGradient(
            colors = listOf(wallTop, wallMid, wallBot),
            startY = frontTopY,
            endY = frontBotY
        )
    )

    // Subtle mid-spine case groove line
    val seamX = (frontEdgeX + backEdgeX) * 0.5f
    val seamTopY = (frontTopY + backTopY) * 0.5f
    val seamBotY = (frontBotY + backBotY) * 0.5f
    drawLine(
        color = glass.rimGlow.copy(alpha = 0.24f),
        start = Offset(seamX, seamTopY + 2f),
        end = Offset(seamX, seamBotY - 2f),
        strokeWidth = 1.dp.toPx().coerceAtLeast(0.8f)
    )

    // Architectural crisp rim & corner bevel wireframe highlights matching reference GIF
    val rimColor = lerp(glass.rimGlow, Color.White, 0.38f).copy(alpha = 0.64f)
    val rimWidth = 1.25.dp.toPx()

    drawPath(
        path = slabPath,
        color = rimColor,
        style = Stroke(width = rimWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Shared 3D Cylindrical Box-Ring Carousel Stage used across Local Library Consoles, Local Library
 * Games, RomM Platforms, and RomM ROMs when `GameBrowseLayoutMode.COVERFLOW_3D` ("3D Stage") is active.
 *
 * Features:
 * - Supports collections of ANY item count (`1 .. N`), framing up to 3 previous + ~1.45x Hero + 3 next
 *   items simultaneously (`-3, -2, -1, [0], +1, +2, +3`).
 * - Seamless circular ring loop when `items.size >= 7` (and `!hasPendingPagination`), with clean
 *   non-duplicating bounds for `1..6` items.
 * - Clean minimal floor with soft elliptical ground shadows beneath every visible 3D box (no `< >`
 *   arrows and no pagination dots).
 */
@Composable
fun <T> Cylindrical3DBoxCarouselStage(
    items: List<T>,
    activeIndex: Int,
    itemKey: (T) -> Any,
    stageMaxWidth: Dp,
    maxCardHeight: Dp,
    heroSlotWidth: Dp,
    shadowHeight: Dp,
    shadowGap: Dp,
    hasPendingPagination: Boolean = false,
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

    // Zero-gravity floating + subtle 3D sway focused on the centered hero box
    val hoverTransition = rememberInfiniteTransition(label = "${pagerTestTag}_zeroG")
    val floatBobDp by hoverTransition.animateFloat(
        initialValue = -5.0f,
        targetValue = 5.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_floatY"
    )
    val floatTiltYDeg by hoverTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltY"
    )
    val floatTiltZDeg by hoverTransition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltZ"
    )
    val floatTiltXDeg by hoverTransition.animateFloat(
        initialValue = -2.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltX"
    )

    val isMoving = isTouchDragging || ringPosition.isRunning
    val hoverDamp by animateFloatAsState(
        targetValue = if (isMoving) 0.12f else 1f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "${pagerTestTag}_damp"
    )

    // Sync external controller / companion activeIndex updates via shortest circular path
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
    val maxSpinePx = with(density) { 12.5.dp.toPx() }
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

    val currentPos = ringPosition.value
    val visibleSlots = remember(count, currentPos, circularWrap) {
        visibleCylindricalRingSlots(
            itemCount = count,
            ringPosition = currentPos,
            circularWrap = circularWrap
        )
    }

    val nearestCenterVirtualSlot = currentPos.roundToInt()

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
        for (slot in visibleSlots) {
            val item = items.getOrNull(slot.itemIndex) ?: continue
            key(slot.virtualSlot, itemKey(item)) {
                val projection = evaluateCylindricalSlotProjection(
                    signedOffset = slot.signedOffset,
                    stageWidthPx = stageWidthPx,
                    heroSlotWidthPx = heroSlotWidthPx,
                    maxSpinePx = maxSpinePx
                )
                val isCentered = if (circularWrap) {
                    slot.virtualSlot == nearestCenterVirtualSlot && slot.itemIndex == safeActiveIndex
                } else {
                    slot.itemIndex == safeActiveIndex && abs(slot.signedOffset) < 0.55f
                }

                val requestCenterOrActivate: (() -> Unit) -> Unit = { onAlreadyCentered ->
                    if (slot.itemIndex == safeActiveIndex && abs(slot.signedOffset) < 0.35f) {
                        onAlreadyCentered()
                    } else {
                        onSelectIndex(slot.itemIndex)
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset { IntOffset(projection.translationXPx.roundToInt(), 0) }
                        .zIndex(projection.zIndex)
                ) {
                    Box(
                        modifier = Modifier
                            .width(heroSlotWidth)
                            .height(maxCardHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        itemContent(
                            CylindricalItemRenderState(
                                item = item,
                                itemIndex = slot.itemIndex,
                                isCentered = isCentered,
                                projection = projection,
                                floatBobDp = floatBobDp,
                                floatTiltXDeg = floatTiltXDeg,
                                floatTiltYDeg = floatTiltYDeg,
                                floatTiltZDeg = floatTiltZDeg,
                                hoverDamp = hoverDamp,
                                requestCenterOrActivate = requestCenterOrActivate
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(shadowGap))

                    CylindricalFloorShadow(
                        projection = projection,
                        isCentered = isCentered,
                        floatBobDp = floatBobDp,
                        hoverDamp = hoverDamp,
                        modifier = Modifier
                            .width((heroSlotWidth * 0.88f).coerceAtLeast(48.dp))
                            .height(shadowHeight)
                    )
                }
            }
        }
    }
}

@Composable
fun CylindricalFloorShadow(
    projection: CylindricalSlotProjection,
    isCentered: Boolean,
    floatBobDp: Float,
    hoverDamp: Float,
    rimTint: Color? = null,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.graphicsLayer {
            val focusFraction = (1f - abs(projection.signedOffset).coerceIn(0f, 1f))
            val floatWeight = focusFraction * focusFraction * hoverDamp
            val normalizedBob = (floatBobDp / 5.0f) * floatWeight
            scaleX = projection.shadowScale * (1f + normalizedBob * 0.08f)
            scaleY = (0.72f + 0.28f * projection.shadowScale) * (1f + normalizedBob * 0.05f)
            alpha = (projection.shadowAlpha * (1f + normalizedBob * 0.12f)).coerceIn(0f, 1f)
        }
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.50f
        val rx = (size.width * 0.48f).coerceAtLeast(1f)
        val ry = (size.height * 0.42f).coerceAtLeast(1f)

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.88f),
                    Color.Black.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = rx
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )

        if (isCentered && rimTint != null) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        rimTint.copy(alpha = 0.12f),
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
