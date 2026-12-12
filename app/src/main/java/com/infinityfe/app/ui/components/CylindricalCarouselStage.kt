package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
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
 * Minimum distinct item count required to fill all 5 visible slots (`-2, -1, [0], +1, +2`)
 * simultaneously around the 3D spotlight ring without duplicating any item on screen.
 */
const val MIN_CIRCULAR_CAROUSEL_ITEMS = 5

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
 * Resolves the visible window of up to 2 previous + commanding center hero + 2 next (+ incoming
 * transition) slots around [ringPosition], deduplicating item indices so no item ever renders twice.
 */
fun visibleCylindricalRingSlots(
    itemCount: Int,
    ringPosition: Float,
    circularWrap: Boolean
): List<CylindricalVisibleSlot> {
    if (itemCount <= 0) return emptyList()
    val centerSlot = ringPosition.roundToInt()
    val candidates = ((centerSlot - 3)..(centerSlot + 3)).mapNotNull { slot ->
        val signedOffset = slot - ringPosition
        if (abs(signedOffset) > 2.55f) return@mapNotNull null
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

    // Prioritize slots closest to center so 5-item circular rings never duplicate an item at ±2.5
    val seen = HashSet<Int>(candidates.size)
    return candidates
        .sortedBy { abs(it.signedOffset) }
        .filter { seen.add(it.itemIndex) }
        .sortedBy { it.virtualSlot }
}

/**
 * Evaluated 3D spotlight projection for a single slot at [signedOffset] from the hero centerpiece:
 * - Hero center (`0`): `scale = 1.00f` (`2.0x` larger than `±1` at `0.50f`), `0°` rotationY,
 *   `0f` spine, `0f` dim veil.
 * - Flanking neighbors (`±1, ±2`): steep scale taper (`0.50f -> 0.36f`), angled perspective
 *   Y-rotation (`±28° -> ±42°`) revealing shaded outer 3D box spines, soft OLED dimming veil
 *   (`0.26f -> 0.44f`), generous breathing gaps around the hero, and monotonic z-order / shadows.
 */
data class CylindricalSlotProjection(
    val signedOffset: Float,
    val scale: Float,
    val translationXPx: Float,
    val rotationYDeg: Float,
    val extrudedSpinePx: Float,
    val spineSideSign: Float, // -1f = outer-left spine, 0f = center, +1f = outer-right spine
    val alpha: Float,
    val dimAlpha: Float, // Soft dark OLED scrim over side cards so the bright center hero locks focus
    val shadowScale: Float,
    val shadowAlpha: Float,
    val zIndex: Float
)

/**
 * Deferred [State] holders for the nonstop zero-G hero hover animation.
 * Passing [State] handles instead of raw [Float] values keeps composition 100% static (0 recompositions
 * per vsync) because `.value` is read exclusively inside the centered hero's `graphicsLayer` block.
 */
@Stable
class CylindricalHoverStates(
    val bobDp: State<Float>,
    val tiltXDeg: State<Float>,
    val tiltYDeg: State<Float>,
    val tiltZDeg: State<Float>,
    val damp: State<Float>
)

data class CylindricalItemRenderState<T>(
    val item: T,
    val itemIndex: Int,
    val isCentered: Boolean,
    val projection: CylindricalSlotProjection,
    val hoverStates: CylindricalHoverStates,
    val requestCenterOrActivate: (onAlreadyCentered: () -> Unit) -> Unit
)

fun computeMaxHeroSlotWidthDp(
    stageMaxWidth: Dp,
    maxHeroHeight: Dp,
    dominantAspect: Float
): Dp {
    val safeAspect = dominantAspect.coerceIn(0.60f, 1.48f)
    val heightDrivenWidth = maxHeroHeight * safeAspect
    // With 5 visible slots (-2..+2) and a 2.0x hero-to-neighbor ratio, the hero safely claims up to
    // ~35.2% of stage width while leaving generous breathing room around both angled side pairs.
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

    // 1. Commanding hero scale taper: Hero 1.00f (2.0x over ±1 at 0.50f) -> ±2 at 0.36f
    val scale = when {
        absOff <= 1f -> {
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(1.00f, 0.50f, t)
        }
        absOff <= 2f -> lerpFloat(0.50f, 0.36f, absOff - 1f)
        else -> lerpFloat(0.36f, 0.28f, (absOff - 2f).coerceIn(0f, 1f))
    }

    // 2. Non-linear horizontal chord placement for 5 visible cards (-2, -1, [0], +1, +2) with wide
    // breathing room around the oversized hero centerpiece.
    val w0 = heroSlotWidthPx
    val w1 = heroSlotWidthPx * 0.50f * 0.88f
    val w2 = heroSlotWidthPx * 0.36f * 0.76f
    val bodyHalfSpan = 0.5f * w0 + w1 + w2
    val usableHalfStage = (stageWidthPx * 0.466f).coerceAtLeast(bodyHalfSpan + 6f)
    val freeSpace = (usableHalfStage - bodyHalfSpan).coerceAtLeast(6f)

    // Cap gaps on narrow tall cases (Switch/DVD) so the 5 cards remain a cohesive spotlight arc
    val gap01 = minOf(freeSpace * 0.56f, heroSlotWidthPx * 0.26f)
    val gap12 = minOf(freeSpace * 0.38f, heroSlotWidthPx * 0.18f)

    val x1 = 0.5f * w0 + gap01 + 0.5f * w1
    val x2 = x1 + 0.5f * w1 + gap12 + 0.5f * w2
    val x3 = x2 + w2 * 0.92f

    val absTranslationX = when {
        absOff <= 1f -> lerpFloat(0f, x1, absOff)
        absOff <= 2f -> lerpFloat(x1, x2, absOff - 1f)
        else -> lerpFloat(x2, x3, (absOff - 2f).coerceIn(0f, 1f))
    }

    // 3. 3D Spotlight Y-Rotation:
    // Left cards (signedOffset < 0) -> positive rotationY (outer-left spine visible)
    // Center card (signedOffset == 0) -> 0° straight-on
    // Right cards (signedOffset > 0) -> negative rotationY (outer-right spine visible)
    val absAngle = when {
        absOff <= 1f -> lerpFloat(0f, 28f, absOff)
        absOff <= 2f -> lerpFloat(28f, 42f, absOff - 1f)
        else -> lerpFloat(42f, 50f, (absOff - 2f).coerceIn(0f, 1f))
    }
    val rotationYDeg = -dir * absAngle

    // 4. Physical 3D Extruded Outer Box Spine thickness (0px at center 0°, opening smoothly on ±1/±2)
    val spineFactor = when {
        absOff <= 0.04f -> 0f
        absOff <= 1f -> lerpFloat(0f, 0.86f, ((absOff - 0.04f) / 0.96f).coerceIn(0f, 1f))
        else -> lerpFloat(0.86f, 1.00f, (absOff - 1f).coerceIn(0f, 1f))
    }
    val extrudedSpinePx = maxSpinePx * spineFactor
    val spineSideSign = if (absOff <= 0.04f) 0f else dir

    // 5. Atmospheric depth opacity & soft OLED side dimming veil (horizon fade past ±2)
    val alpha = when {
        absOff <= 1f -> lerpFloat(1.00f, 0.76f, absOff)
        absOff <= 2f -> lerpFloat(0.76f, 0.48f, absOff - 1f)
        absOff <= 2.48f -> lerpFloat(0.48f, 0.0f, (absOff - 2f) / 0.48f)
        else -> 0.0f
    }

    val dimAlpha = when {
        absOff <= 1f -> {
            val t = absOff * absOff * (3f - 2f * absOff)
            lerpFloat(0.00f, 0.26f, t)
        }
        absOff <= 2f -> lerpFloat(0.26f, 0.44f, absOff - 1f)
        else -> lerpFloat(0.44f, 0.56f, (absOff - 2f).coerceIn(0f, 1f))
    }

    val shadowScale = when {
        absOff <= 1f -> lerpFloat(1.04f, 0.50f, absOff)
        absOff <= 2f -> lerpFloat(0.50f, 0.35f, absOff - 1f)
        else -> lerpFloat(0.35f, 0.24f, (absOff - 2f).coerceIn(0f, 1f))
    }
    val shadowAlpha = when {
        absOff <= 1f -> lerpFloat(0.78f, 0.32f, absOff)
        absOff <= 2f -> lerpFloat(0.32f, 0.18f, absOff - 1f)
        else -> lerpFloat(0.18f, 0.0f, ((absOff - 2f) / 0.48f).coerceIn(0f, 1f))
    }

    val zIndex = (100f - absOff * 24f).coerceAtLeast(1f)

    return CylindricalSlotProjection(
        signedOffset = signedOffset,
        scale = scale,
        translationXPx = dir * absTranslationX,
        rotationYDeg = rotationYDeg,
        extrudedSpinePx = extrudedSpinePx,
        spineSideSign = spineSideSign,
        alpha = alpha,
        dimAlpha = dimAlpha,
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
 * Shared 3D Spotlight Box-Ring Carousel Stage used across Local Library Consoles, Local Library
 * Games, RomM Platforms, and RomM ROMs when `GameBrowseLayoutMode.COVERFLOW_3D` ("3D Stage") is active.
 *
 * Features:
 * - Supports collections of ANY item count (`1 .. N`), framing up to 2 previous + commanding ~2.0x
 *   Hero + 2 next items simultaneously (`-2, -1, [0], +1, +2`).
 * - Seamless circular ring loop when `items.size >= 5` (and `!hasPendingPagination`), with clean
 *   non-duplicating bounds for `1..4` items.
 * - Stage-level radial hero spotlight glow behind the centerpiece + soft side-card dimming + grounded
 *   floor shadows beneath every visible 3D box (no `< >` arrows and no pagination dots).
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

    // Zero-gravity floating + subtle 3D sway focused strictly on the centered hero box.
    // Stored as State<Float> (never delegated via `by`) so composition runs 0 times per frame at idle.
    val hoverTransition = rememberInfiniteTransition(label = "${pagerTestTag}_zeroG")
    val floatBobState = hoverTransition.animateFloat(
        initialValue = -5.0f,
        targetValue = 5.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_floatY"
    )
    val floatTiltYState = hoverTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltY"
    )
    val floatTiltZState = hoverTransition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltZ"
    )
    val floatTiltXState = hoverTransition.animateFloat(
        initialValue = -2.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${pagerTestTag}_tiltX"
    )

    val isMoving = isTouchDragging || ringPosition.isRunning
    val hoverDampState = animateFloatAsState(
        targetValue = if (isMoving) 0.12f else 1f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "${pagerTestTag}_damp"
    )
    val hoverStates = remember(
        floatBobState,
        floatTiltXState,
        floatTiltYState,
        floatTiltZState,
        hoverDampState
    ) {
        CylindricalHoverStates(
            bobDp = floatBobState,
            tiltXDeg = floatTiltXState,
            tiltYDeg = floatTiltYState,
            tiltZDeg = floatTiltZState,
            damp = hoverDampState
        )
    }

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
        CylindricalHeroSpotlightBackdrop(
            primaryColor = animatedSpotlightPrimary,
            secondaryColor = animatedSpotlightSecondary,
            heroSlotWidthPx = heroSlotWidthPx,
            heroHeightPx = with(density) { maxCardHeight.toPx() }.coerceAtLeast(1f),
            hoverStates = hoverStates,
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
                                hoverStates = hoverStates,
                                requestCenterOrActivate = requestCenterOrActivate
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(shadowGap))

                    CylindricalFloorShadow(
                        projection = projection,
                        isCentered = isCentered,
                        hoverStates = hoverStates,
                        rimTint = if (isCentered) animatedSpotlightPrimary else null,
                        modifier = Modifier
                            .width((heroSlotWidth * 0.90f).coerceAtLeast(52.dp))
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
    hoverStates: CylindricalHoverStates,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                val breathe = 1f + (hoverStates.bobDp.value / 5.0f) * 0.03f * hoverStates.damp.value
                scaleX = breathe
                scaleY = breathe
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.47f
                val outerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 1.18f)
                    .coerceAtLeast(120f)
                val innerRadius = (maxOf(heroSlotWidthPx, heroHeightPx) * 0.72f)
                    .coerceAtLeast(72f)
                val center = Offset(cx, cy)

                val outerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to secondaryColor.copy(alpha = 0.22f),
                        0.46f to primaryColor.copy(alpha = 0.11f),
                        0.78f to secondaryColor.copy(alpha = 0.03f),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius
                )
                val innerBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to primaryColor.copy(alpha = 0.28f),
                        0.52f to primaryColor.copy(alpha = 0.10f),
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
    hoverStates: CylindricalHoverStates,
    rimTint: Color? = null,
    modifier: Modifier = Modifier
) {
    val applyHover = abs(projection.signedOffset) < 0.95f
    Box(
        modifier = modifier
            .graphicsLayer {
                if (applyHover) {
                    val focusFraction = (1f - abs(projection.signedOffset).coerceIn(0f, 1f))
                    val floatWeight = focusFraction * focusFraction * hoverStates.damp.value
                    val normalizedBob = (hoverStates.bobDp.value / 5.0f) * floatWeight
                    scaleX = projection.shadowScale * (1f + normalizedBob * 0.08f)
                    scaleY = (0.72f + 0.28f * projection.shadowScale) * (1f + normalizedBob * 0.05f)
                    alpha = (projection.shadowAlpha * (1f + normalizedBob * 0.12f)).coerceIn(0f, 1f)
                } else {
                    scaleX = projection.shadowScale
                    scaleY = 0.72f + 0.28f * projection.shadowScale
                    alpha = projection.shadowAlpha.coerceIn(0f, 1f)
                }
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
                        colors = listOf(
                            rimTint.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = rx * 0.72f
                    )
                } else {
                    null
                }
                val darkTopLeft = Offset(cx - rx, cy - ry)
                val darkSize = Size(rx * 2f, ry * 2f)
                val rimTopLeft = Offset(cx - rx * 0.72f, cy - ry * 0.65f)
                val rimSize = Size(rx * 1.44f, ry * 1.30f)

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
