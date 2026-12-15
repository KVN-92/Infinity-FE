package com.infinityfe.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

/**
 * Unified Console OS motion tokens and smart centering helpers for Infinity Launcher.
 * Tuned for silky 60–120Hz handheld navigation with emphasized deceleration and
 * critically-damped velocity-preserving springs.
 */
object ConsoleMotion {
    val EmphasizedEase: Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val GentleEase: Easing = CubicBezierEasing(0.25f, 0.92f, 0.32f, 1.0f)

    val FocusSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 420f
    )

    val HandheldFocusPopSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 440f
    )

    val HandheldTiltSettleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = 320f
    )

    val DpFocusSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 420f
    )

    val ContainerSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 380f
    )

    val DpContainerSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 380f
    )

    val IntOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 380f
    )

    val DrawerSlideSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.96f,
        stiffness = 340f
    )

    val IntSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 400f
    )

    /**
     * Silky velocity-preserving spring for 3D carousel single taps and rapid directional glides.
     */
    val CarouselSnapSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 320f
    )

    /**
     * Slightly softer glide spring used when coasting smoothly across multiple 3D carousel slots
     * (fast holds, touch flings, or tapping a distant flanking card).
     */
    val CarouselGlideSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.98f,
        stiffness = 240f
    )

    val PagerSnapSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.94f,
        stiffness = 340f
    )

    val ScrollSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 480f
    )

    val MicroColorSpec: TweenSpec<Color> = tween(durationMillis = 210, easing = EmphasizedEase)
    val MicroFloatSpec: TweenSpec<Float> = tween(durationMillis = 210, easing = EmphasizedEase)
    val MicroDpSpec: TweenSpec<Dp> = tween(durationMillis = 210, easing = EmphasizedEase)
    val FastFadeSpec: TweenSpec<Float> = tween(durationMillis = 190, easing = GentleEase)
    val BackdropCrossfadeSpec: TweenSpec<Float> = tween(durationMillis = 280, easing = GentleEase)

    private fun horizontalGlideTransition(
        forward: Boolean,
        enterFraction: Float = 0.048f,
        exitFraction: Float = 0.036f,
        enterMs: Int = 240,
        exitMs: Int = 185
    ): ContentTransform {
        val enterShift: (Int) -> Int = { width ->
            val offset = (width * enterFraction).toInt().coerceAtLeast(12)
            if (forward) offset else -offset
        }
        val exitShift: (Int) -> Int = { width ->
            val offset = (width * exitFraction).toInt().coerceAtLeast(10)
            if (forward) -offset else offset
        }
        return ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = tween(enterMs, easing = EmphasizedEase),
                initialOffsetX = enterShift
            ) + fadeIn(animationSpec = tween(enterMs - 20, easing = GentleEase)),
            initialContentExit = slideOutHorizontally(
                animationSpec = tween(exitMs, easing = EmphasizedEase),
                targetOffsetX = exitShift
            ) + fadeOut(animationSpec = tween(exitMs - 25, easing = GentleEase)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun directionalPageTransition(forward: Boolean): ContentTransform =
        horizontalGlideTransition(forward = forward)

    fun drillTransition(forward: Boolean): ContentTransform =
        horizontalGlideTransition(forward = forward, enterFraction = 0.042f, exitFraction = 0.030f)

    fun crossfadeTransition(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(animationSpec = tween(210, easing = GentleEase)),
        initialContentExit = fadeOut(animationSpec = tween(165, easing = GentleEase)),
        sizeTransform = SizeTransform(clip = false)
    )

    fun screenSwapTransition(): ContentTransform {
        val animSpec = tween<Float>(durationMillis = 260, easing = EmphasizedEase)
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = animSpec) +
                scaleIn(initialScale = 0.95f, animationSpec = animSpec),
            initialContentExit = fadeOut(animationSpec = animSpec) +
                scaleOut(targetScale = 0.97f, animationSpec = animSpec),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun drawerEnterFromLeft(): EnterTransition =
        slideInHorizontally(animationSpec = DrawerSlideSpring) { -it } +
            fadeIn(animationSpec = tween(190, easing = GentleEase))

    fun drawerExitToLeft(): ExitTransition =
        slideOutHorizontally(animationSpec = tween(200, easing = EmphasizedEase)) { -it } +
            fadeOut(animationSpec = tween(165, easing = GentleEase))

    fun drawerEnterFromRight(): EnterTransition =
        slideInHorizontally(animationSpec = DrawerSlideSpring) { it } +
            fadeIn(animationSpec = tween(190, easing = GentleEase))

    fun drawerExitToRight(): ExitTransition =
        slideOutHorizontally(animationSpec = tween(200, easing = EmphasizedEase)) { it } +
            fadeOut(animationSpec = tween(165, easing = GentleEase))

    fun modalEnterTransition(): EnterTransition =
        fadeIn(animationSpec = tween(210, easing = GentleEase)) +
            scaleIn(initialScale = 0.965f, animationSpec = ContainerSpring)

    fun modalExitTransition(): ExitTransition =
        fadeOut(animationSpec = tween(175, easing = GentleEase)) +
            scaleOut(targetScale = 0.975f, animationSpec = tween(175, easing = EmphasizedEase))

    fun backdropEnterTransition(): EnterTransition =
        fadeIn(animationSpec = tween(210, easing = GentleEase))

    fun backdropExitTransition(): ExitTransition =
        fadeOut(animationSpec = tween(175, easing = GentleEase))

    fun sheetSlideEnterTransition(): EnterTransition =
        slideInVertically(animationSpec = IntOffsetSpring) { (it * 0.22f).toInt() } +
            fadeIn(animationSpec = tween(210, easing = GentleEase))

    fun sheetSlideExitTransition(): ExitTransition =
        slideOutVertically(animationSpec = tween(190, easing = EmphasizedEase)) { (it * 0.18f).toInt() } +
            fadeOut(animationSpec = tween(165, easing = GentleEase))
}

private fun computeSmartCenterScrollDelta(
    itemStart: Int,
    itemSize: Int,
    effectiveStart: Int,
    effectiveEnd: Int,
    beforeContentPadding: Int,
    afterContentPadding: Int,
    isFirst: Boolean,
    isLast: Boolean,
    centerDeadzoneFraction: Float
): Float {
    val viewportLength = (effectiveEnd - effectiveStart).coerceAtLeast(1)
    val viewportCenter = effectiveStart + viewportLength / 2
    val focusMargin = (itemSize * 0.12f).toInt().coerceAtLeast(24)
    val itemEnd = itemStart + itemSize
    val centerDelta = (itemStart + itemSize / 2 - viewportCenter).toFloat()

    return when {
        isLast && itemEnd + focusMargin > effectiveEnd ->
            maxOf(centerDelta, (itemEnd + focusMargin - effectiveEnd + afterContentPadding).toFloat())
        isFirst && itemStart - focusMargin < effectiveStart ->
            minOf(centerDelta, (itemStart - focusMargin - effectiveStart - beforeContentPadding).toFloat())
        itemEnd + focusMargin > effectiveEnd ->
            maxOf(centerDelta, (itemEnd + focusMargin - effectiveEnd).toFloat())
        itemStart - focusMargin < effectiveStart ->
            minOf(centerDelta, (itemStart - focusMargin - effectiveStart).toFloat())
        abs(centerDelta) > viewportLength * centerDeadzoneFraction -> centerDelta
        else -> 0f
    }
}

private fun computeSettledOverflowDelta(
    itemEnd: Int,
    itemSize: Int,
    viewportStart: Int,
    viewportEnd: Int,
    afterContentPadding: Int,
    includeEndPadding: Boolean
): Float {
    val settledEffectiveEnd = (viewportEnd - afterContentPadding).coerceAtLeast(viewportStart + 1)
    val focusMargin = (itemSize * 0.12f).toInt().coerceAtLeast(24)
    val overflow = (itemEnd + focusMargin - settledEffectiveEnd) +
        if (includeEndPadding) afterContentPadding else 0
    return if (overflow > 1) overflow.toFloat() else 0f
}

suspend fun LazyListState.smartCenterScrollToItem(
    targetIndex: Int,
    centerDeadzoneFraction: Float = 0.24f,
    snapDistanceThreshold: Int = 4
) {
    val totalCount = layoutInfo.totalItemsCount
    if (totalCount <= 0) return
    val clamped = targetIndex.coerceIn(0, totalCount - 1)
    val visible = layoutInfo.visibleItemsInfo
    val effectiveStart = layoutInfo.viewportStartOffset + layoutInfo.beforeContentPadding
    val effectiveEnd = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding)
        .coerceAtLeast(effectiveStart + 1)

    visible.firstOrNull { it.index == clamped }?.let { item ->
        val delta = computeSmartCenterScrollDelta(
            itemStart = item.offset,
            itemSize = item.size,
            effectiveStart = effectiveStart,
            effectiveEnd = effectiveEnd,
            beforeContentPadding = layoutInfo.beforeContentPadding,
            afterContentPadding = layoutInfo.afterContentPadding,
            isFirst = clamped == 0,
            isLast = clamped >= totalCount - 1,
            centerDeadzoneFraction = centerDeadzoneFraction
        )
        if (abs(delta) > 1f) runCatching { animateScrollBy(delta, ConsoleMotion.ScrollSpring) }
        return
    }

    val firstVisible = visible.firstOrNull()?.index ?: firstVisibleItemIndex
    val lastVisible = visible.lastOrNull()?.index ?: firstVisibleItemIndex
    val distance = when {
        clamped < firstVisible -> firstVisible - clamped
        clamped > lastVisible -> clamped - lastVisible
        else -> 0
    }
    val viewportLength = (effectiveEnd - effectiveStart).coerceAtLeast(1)
    val avgSize = visible.takeIf { it.isNotEmpty() }?.map { it.size }?.average()?.toFloat()?.coerceAtLeast(1f) ?: 120f
    val itemsBeforeCenter = ((viewportLength * 0.42f) / avgSize).toInt().coerceAtLeast(0)
    val scrollTarget = if (clamped >= totalCount - 1) clamped else (clamped - itemsBeforeCenter).coerceIn(0, totalCount - 1)

    if (distance > snapDistanceThreshold || isScrollInProgress) scrollToItem(scrollTarget) else animateScrollToItem(scrollTarget)

    layoutInfo.visibleItemsInfo.firstOrNull { it.index == clamped }?.let { settled ->
        val overflow = computeSettledOverflowDelta(
            itemEnd = settled.offset + settled.size,
            itemSize = settled.size,
            viewportStart = layoutInfo.viewportStartOffset,
            viewportEnd = layoutInfo.viewportEndOffset,
            afterContentPadding = layoutInfo.afterContentPadding,
            includeEndPadding = clamped >= totalCount - 1
        )
        if (overflow > 0f) runCatching { animateScrollBy(overflow, ConsoleMotion.ScrollSpring) }
    }
}

suspend fun LazyGridState.smartCenterScrollToItem(
    targetIndex: Int,
    centerDeadzoneFraction: Float = 0.24f,
    snapDistanceThreshold: Int = 4
) {
    val totalCount = layoutInfo.totalItemsCount
    if (totalCount <= 0) return
    val clamped = targetIndex.coerceIn(0, totalCount - 1)
    val visible = layoutInfo.visibleItemsInfo
    val effectiveStart = layoutInfo.viewportStartOffset + layoutInfo.beforeContentPadding
    val effectiveEnd = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding)
        .coerceAtLeast(effectiveStart + 1)

    visible.firstOrNull { it.index == clamped }?.let { item ->
        val maxRow = visible.maxOfOrNull { it.row } ?: item.row
        val isNearEnd = clamped >= totalCount - 1 ||
            (visible.lastOrNull()?.index == totalCount - 1 && item.row == maxRow)
        val delta = computeSmartCenterScrollDelta(
            itemStart = item.offset.y,
            itemSize = item.size.height,
            effectiveStart = effectiveStart,
            effectiveEnd = effectiveEnd,
            beforeContentPadding = layoutInfo.beforeContentPadding,
            afterContentPadding = layoutInfo.afterContentPadding,
            isFirst = item.row == 0,
            isLast = isNearEnd,
            centerDeadzoneFraction = centerDeadzoneFraction
        )
        if (abs(delta) > 1f) runCatching { animateScrollBy(delta, ConsoleMotion.ScrollSpring) }
        return
    }

    val firstVisible = visible.firstOrNull()?.index ?: firstVisibleItemIndex
    val lastVisible = visible.lastOrNull()?.index ?: firstVisibleItemIndex
    val distance = when {
        clamped < firstVisible -> firstVisible - clamped
        clamped > lastVisible -> clamped - lastVisible
        else -> 0
    }
    if (distance > snapDistanceThreshold || isScrollInProgress) scrollToItem(clamped) else animateScrollToItem(clamped)

    layoutInfo.visibleItemsInfo.firstOrNull { it.index == clamped }?.let { settled ->
        val overflow = computeSettledOverflowDelta(
            itemEnd = settled.offset.y + settled.size.height,
            itemSize = settled.size.height,
            viewportStart = layoutInfo.viewportStartOffset,
            viewportEnd = layoutInfo.viewportEndOffset,
            afterContentPadding = layoutInfo.afterContentPadding,
            includeEndPadding = clamped >= totalCount - 4
        )
        if (overflow > 0f) runCatching { animateScrollBy(overflow, ConsoleMotion.ScrollSpring) }
    }
}
