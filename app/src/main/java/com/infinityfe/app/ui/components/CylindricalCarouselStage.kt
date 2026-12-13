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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.PlatformGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Minimum distinct item count required to fill all 7 visible slots (`-3, -2, -1, [0], +1, +2, +3`)
 * simultaneously across the edge-to-edge 3D carousel without duplicating any item on screen.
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
 * Resolves the visible window of 3 previous + commanding center hero + 3 next (+ incoming
 * transition) slots around [ringPosition], deduplicating item indices so no item ever renders twice.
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
 * Evaluated 3D spotlight stage projection for a single slot at [signedOffset] from the hero centerpiece:
 * - Hero center (`0`): large centered hero (`scale = 1.00f`, `alpha = 1.00f`, `0°` rotationY,
 *   `0f` spine, `0f` dim veil, `0f` blur).
 * - Flanking outer stage slots (`±1, ±2, ±3`): distinct stage contrast (`0.48f -> 0.36f -> 0.26f`),
 *   subtle 3D stage angle facing center (`±16° -> ±24° -> ±30°`), rich OLED dimming veil
 *   (`0.38f -> 0.54f -> 0.68f`), and gentle progressive depth-of-field blur (`2.2dp -> 4.2dp -> 6.0dp`).
 */
data class CylindricalSlotProjection(
    val signedOffset: Float,
    val scale: Float,
    val translationXPx: Float,
    val rotationYDeg: Float,
    val extrudedSpinePx: Float,
    val spineSideSign: Float, // -1f = outer-left spine, 0f = center, +1f = outer-right spine
    val alpha: Float,
    val dimAlpha: Float, // Rich dark OLED scrim over side cards so the bright center hero locks focus
    val blurRadiusDp: Float = 0f,
    val shadowScale: Float,
    val shadowAlpha: Float,
    val zIndex: Float
)

data class CylindricalItemRenderState<T>(
    val item: T,
    val itemIndex: Int,
    val isCentered: Boolean,
    val projection: CylindricalSlotProjection,
    val requestCenterOrActivate: (onAlreadyCentered: () -> Unit) -> Unit
)

fun computeMaxHeroSlotWidthDp(
    stageMaxWidth: Dp,
    maxHeroHeight: Dp,
    dominantAspect: Float
): Dp {
    val safeAspect = dominantAspect.coerceIn(0.60f, 1.48f)
    val heightDrivenWidth = maxHeroHeight * safeAspect
    // Large commanding centered hero while letting 3 left + 3 right stage cards recede cleanly
    val stageDrivenCap = stageMaxWidth * 0.352f
    return minOf(heightDrivenWidth, stageDrivenCap).coerceAtLeast(88.dp)
}

fun evaluateCylindricalSlotProjection(
    signedOffset: Float,
    stageWidthPx: Float,
    heroSlotWidthPx: Float,
    maxSpinePx: Float
): CylindricalSlotProjection {
    val absOff = abs(signedOffset)
    val dir = sign(signedOffset)

    // 1. Large commanding center hero (1.00f) with distinct stage contrast on outer cards:
    //    0 -> 1.00f, ±1 -> 0.48f, ±2 -> 0.36f, ±3 -> 0.26f
    val scale = when {
        absOff <= 1f -> {
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(1.00f, 0.48f, t)
        }
        absOff <= 2f -> lerpFloat(0.48f, 0.36f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.36f, 0.26f, absOff - 2f)
        else -> lerpFloat(0.26f, 0.20f, (absOff - 3f).coerceIn(0f, 1f))
    }

    // 2. Edge-to-edge horizontal chord placement for 7 visible cards (-3, -2, -1, [0], +1, +2, +3)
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

    // 3. Subtle 3D stage angle facing center:
    //    0 -> 0°, ±1 -> 16°, ±2 -> 24°, ±3 -> 30°
    val absAngle = when {
        absOff <= 1f -> lerpFloat(0f, 16f, absOff)
        absOff <= 2f -> lerpFloat(16f, 24f, absOff - 1f)
        absOff <= 3f -> lerpFloat(24f, 30f, absOff - 2f)
        else -> lerpFloat(30f, 34f, (absOff - 3f).coerceIn(0f, 1f))
    }
    val rotationYDeg = -dir * absAngle

    // 4. Physical 3D Extruded Outer Box Spine thickness (0px at center 0°, opening smoothly on ±1..±3)
    val spineFactor = when {
        absOff <= 0.04f -> 0f
        absOff <= 1f -> lerpFloat(0f, 0.78f, ((absOff - 0.04f) / 0.96f).coerceIn(0f, 1f))
        absOff <= 2f -> lerpFloat(0.78f, 0.94f, absOff - 1f)
        else -> lerpFloat(0.94f, 1.00f, (absOff - 2f).coerceIn(0f, 1f))
    }
    val extrudedSpinePx = maxSpinePx * spineFactor
    val spineSideSign = if (absOff <= 0.04f) 0f else dir

    // 5. Distinct stage contrast: bright hero (1.00f / 0.00f dim) vs richly dimmed outer wings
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
            lerpFloat(0.00f, 0.38f, t)
        }
        absOff <= 2f -> lerpFloat(0.38f, 0.54f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.54f, 0.68f, absOff - 2f)
        else -> lerpFloat(0.68f, 0.76f, (absOff - 3f).coerceIn(0f, 1f))
    }

    // 6. Gentle progressive depth-of-field blur (0dp on centered hero, softer near, blurrier far)
    val blurRadiusDp = when {
        absOff <= 0.12f -> 0f
        absOff <= 1f -> lerpFloat(0f, 2.2f, ((absOff - 0.12f) / 0.88f).coerceIn(0f, 1f))
        absOff <= 2f -> lerpFloat(2.2f, 4.2f, absOff - 1f)
        absOff <= 3f -> lerpFloat(4.2f, 6.0f, absOff - 2f)
        else -> lerpFloat(6.0f, 7.2f, (absOff - 3f).coerceIn(0f, 1f))
    }

    val shadowScale = when {
        absOff <= 1f -> lerpFloat(1.06f, 0.48f, absOff)
        absOff <= 2f -> lerpFloat(0.48f, 0.35f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.35f, 0.25f, absOff - 2f)
        else -> lerpFloat(0.25f, 0.18f, (absOff - 3f).coerceIn(0f, 1f))
    }
    val shadowAlpha = when {
        absOff <= 1f -> lerpFloat(0.84f, 0.32f, absOff)
        absOff <= 2f -> lerpFloat(0.32f, 0.18f, absOff - 1f)
        absOff <= 3f -> lerpFloat(0.18f, 0.09f, absOff - 2f)
        else -> lerpFloat(0.09f, 0.0f, ((absOff - 3f) / 0.52f).coerceIn(0f, 1f))
    }

    val zIndex = (100f - absOff * 20f).coerceAtLeast(1f)

    return CylindricalSlotProjection(
        signedOffset = signedOffset,
        scale = scale,
        translationXPx = dir * absTranslationX,
        rotationYDeg = rotationYDeg,
        extrudedSpinePx = extrudedSpinePx,
        spineSideSign = spineSideSign,
        alpha = alpha,
        dimAlpha = dimAlpha,
        blurRadiusDp = blurRadiusDp,
        shadowScale = shadowScale,
        shadowAlpha = shadowAlpha,
        zIndex = zIndex
    )
}

/**
 * Applies gentle hardware-accelerated RenderEffect depth-of-field blur to outer non-selected
 * stage cards on Android 12+ while keeping the centered hero razor-sharp (`0dp`).
 */
fun Modifier.carouselStageBlur(blurRadiusDp: Float): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || blurRadiusDp <= 0.15f) return this
    return this.blur(radius = blurRadiusDp.dp)
}

/**
 * Draws a physical 3D extruded outer box spine (shaded side-wall slab + center case seam + crisp
 * architectural top/bottom corner bevel lines) along the visible outer edge of angled cards
 * (`left` edge when `spineSideSign < 0`, `right` edge when `> 0`, and `0px` when centered at `0°`).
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

    val rimColor = lerp(glass.rimGlow, Color.White, 0.38f).copy(alpha = 0.64f)
    val rimWidth = 1.25.dp.toPx()

    drawPath(
        path = slabPath,
        color = rimColor,
        style = Stroke(width = rimWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Shared 3D Lit Stage Carousel used across Local Library Consoles, Local Library Games, RomM
 * Platforms, and RomM ROMs when `GameBrowseLayoutMode.COVERFLOW_3D` ("3D Stage") is active.
 *
 * Features:
 * - Completely still, grounded stage (zero floating/bobbing/sway animation).
 * - Large, bright, centered hero spotlighted on stage while outer non-selected cards recede
 *   smaller, richly dimmed, angled subtly toward center, and progressively blurred.
 * - Soft radial hero spotlight backdrop + grounded shadow with soft accent spotlight pool beneath center.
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
    val maxSpinePx = with(density) { 9.5.dp.toPx() }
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
                                requestCenterOrActivate = requestCenterOrActivate
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(shadowGap))

                    CylindricalFloorShadow(
                        projection = projection,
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
                val outerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 1.24f)
                    .coerceAtLeast(120f)
                val innerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 0.76f)
                    .coerceAtLeast(72f)
                val center = Offset(cx, cy)

                val outerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondaryColor.copy(alpha = 0.25f),
                        0.46f to primaryColor.copy(alpha = 0.13f),
                        0.78f to secondaryColor.copy(alpha = 0.04f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius
                )
                val innerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryColor.copy(alpha = 0.34f),
                        0.52f to primaryColor.copy(alpha = 0.13f),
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = projection.shadowScale
                scaleY = 0.72f + 0.28f * projection.shadowScale
                alpha = projection.shadowAlpha.coerceIn(0f, 1f)
            }
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.50f
                val rx = (size.width * 0.48f).coerceAtLeast(1f)
                val ry = (size.height * 0.42f).coerceAtLeast(1f)
                val center = Offset(cx, cy)

                val darkBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.88f),
                        Color.Black.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = rx
                )
                val rimBrush = if (isCentered && rimTint != null) {
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to rimTint.copy(alpha = 0.28f),
                            0.55f to rimTint.copy(alpha = 0.11f),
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
