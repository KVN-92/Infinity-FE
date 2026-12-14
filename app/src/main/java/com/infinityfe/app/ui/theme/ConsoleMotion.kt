package com.infinityfe.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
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
 * Shared Console OS motion tokens and smart centering helpers for Infinity FE.
 * Tuned for AYN Thor 120Hz controller responsiveness with zero mid-flight lag or jitter.
 */
object ConsoleMotion {
    val FocusSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    val HandheldFocusPopSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.74f,
        stiffness = 560f
    )

    val HandheldTiltSettleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.62f,
        stiffness = 380f
    )

    val DpFocusSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    val ContainerSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 480f
    )

    val DpContainerSpring: SpringSpec<Dp> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 480f
    )

    val IntOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 500f
    )

    val IntSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    val CarouselSnapSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 480f
    )

    val ScrollSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 680f
    )

    val MicroColorSpec: TweenSpec<Color> = tween(durationMillis = 165, easing = FastOutSlowInEasing)
    val MicroFloatSpec: TweenSpec<Float> = tween(durationMillis = 175, easing = FastOutSlowInEasing)
    val MicroDpSpec: TweenSpec<Dp> = tween(durationMillis = 165, easing = FastOutSlowInEasing)
    val FastFadeSpec: TweenSpec<Float> = tween(durationMillis = 170, easing = FastOutSlowInEasing)

    fun directionalPageTransition(forward: Boolean): ContentTransform {
        val enterShift: (Int) -> Int = { width ->
            val offset = (width * 0.055f).toInt().coerceAtLeast(14)
            if (forward) offset else -offset
        }
        val exitShift: (Int) -> Int = { width ->
            val offset = (width * 0.045f).toInt().coerceAtLeast(12)
            if (forward) -offset else offset
        }
        return ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                initialOffsetX = enterShift
            ) + fadeIn(animationSpec = tween(175, easing = FastOutSlowInEasing)),
            initialContentExit = slideOutHorizontally(
                animationSpec = tween(165, easing = FastOutSlowInEasing),
                targetOffsetX = exitShift
            ) + fadeOut(animationSpec = tween(145, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun drillTransition(forward: Boolean): ContentTransform {
        val enterShift: (Int) -> Int = { width ->
            val offset = (width * 0.055f).toInt().coerceAtLeast(14)
            if (forward) offset else -offset
        }
        val exitShift: (Int) -> Int = { width ->
            val offset = (width * 0.045f).toInt().coerceAtLeast(12)
            if (forward) -offset else offset
        }
        return ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                initialOffsetX = enterShift
            ) + fadeIn(animationSpec = tween(175, easing = FastOutSlowInEasing)),
            initialContentExit = slideOutHorizontally(
                animationSpec = tween(165, easing = FastOutSlowInEasing),
                targetOffsetX = exitShift
            ) + fadeOut(animationSpec = tween(145, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun crossfadeTransition(): ContentTransform {
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = tween(170, easing = FastOutSlowInEasing)),
            initialContentExit = fadeOut(animationSpec = tween(140, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun screenSwapTransition(): ContentTransform {
        val duration = 240
        val animSpec = tween<Float>(durationMillis = duration, easing = FastOutSlowInEasing)
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = animSpec) +
                scaleIn(initialScale = 0.94f, animationSpec = animSpec),
            initialContentExit = fadeOut(animationSpec = animSpec) +
                scaleOut(targetScale = 0.96f, animationSpec = animSpec),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun modalEnterTransition(): EnterTransition {
        return fadeIn(animationSpec = tween(175, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = ContainerSpring
            )
    }

    fun modalExitTransition(): ExitTransition {
        return fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.97f, animationSpec = tween(150, easing = FastOutSlowInEasing))
    }

    fun backdropEnterTransition(): EnterTransition =
        fadeIn(animationSpec = tween(175, easing = FastOutSlowInEasing))

    fun backdropExitTransition(): ExitTransition =
        fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))

    fun sheetSlideEnterTransition(): EnterTransition {
        return slideInVertically(animationSpec = IntOffsetSpring) { (it * 0.24f).toInt() } +
            fadeIn(animationSpec = tween(175, easing = FastOutSlowInEasing))
    }

    fun sheetSlideExitTransition(): ExitTransition {
        return slideOutVertically(animationSpec = tween(160, easing = FastOutSlowInEasing)) { (it * 0.20f).toInt() } +
            fadeOut(animationSpec = tween(145, easing = FastOutSlowInEasing))
    }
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
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val effectiveStart = viewportStart + layoutInfo.beforeContentPadding
    val effectiveEnd = (viewportEnd - layoutInfo.afterContentPadding).coerceAtLeast(effectiveStart + 1)
    val viewportLength = (effectiveEnd - effectiveStart).coerceAtLeast(1)
    val viewportCenter = effectiveStart + viewportLength / 2

    val visibleItem = visible.firstOrNull { it.index == clamped }
    if (visibleItem != null) {
        val focusMargin = (visibleItem.size * 0.12f).toInt().coerceAtLeast(24)
        val itemStart = visibleItem.offset
        val itemEnd = visibleItem.offset + visibleItem.size
        val itemCenter = itemStart + visibleItem.size / 2
        val centerDelta = (itemCenter - viewportCenter).toFloat()
        val isLastItem = clamped >= totalCount - 1
        val isFirstItem = clamped == 0

        val scrollDelta = when {
            isLastItem && (itemEnd + focusMargin > effectiveEnd || itemEnd > effectiveEnd) -> {
                // Ensure the full bottom of the last item + afterContentPadding + focus halo clears the viewport edge.
                maxOf(centerDelta, (itemEnd + focusMargin - effectiveEnd + layoutInfo.afterContentPadding).toFloat())
            }
            isFirstItem && (itemStart - focusMargin < effectiveStart || itemStart < effectiveStart) -> {
                minOf(centerDelta, (itemStart - focusMargin - effectiveStart - layoutInfo.beforeContentPadding).toFloat())
            }
            itemEnd + focusMargin > effectiveEnd -> {
                maxOf(centerDelta, (itemEnd + focusMargin - effectiveEnd).toFloat())
            }
            itemStart - focusMargin < effectiveStart -> {
                minOf(centerDelta, (itemStart - focusMargin - effectiveStart).toFloat())
            }
            abs(centerDelta) > viewportLength * centerDeadzoneFraction -> centerDelta
            else -> 0f
        }

        if (abs(scrollDelta) > 1f) {
            runCatching {
                animateScrollBy(scrollDelta, animationSpec = ConsoleMotion.ScrollSpring)
            }
        }
        return
    }

    val firstVisible = visible.firstOrNull()?.index ?: firstVisibleItemIndex
    val lastVisible = visible.lastOrNull()?.index ?: firstVisibleItemIndex
    val distance = when {
        clamped < firstVisible -> firstVisible - clamped
        clamped > lastVisible -> clamped - lastVisible
        else -> 0
    }
    val avgSize = visible.takeIf { it.isNotEmpty() }
        ?.map { it.size }
        ?.average()
        ?.toFloat()
        ?.coerceAtLeast(1f)
        ?: 120f
    val itemsBeforeCenter = ((viewportLength * 0.42f) / avgSize).toInt().coerceAtLeast(0)
    val scrollTarget = if (clamped >= totalCount - 1) {
        clamped
    } else {
        (clamped - itemsBeforeCenter).coerceIn(0, totalCount - 1)
    }
    if (distance > snapDistanceThreshold || isScrollInProgress) {
        scrollToItem(scrollTarget)
    } else {
        animateScrollToItem(scrollTarget)
    }

    // Follow-up clearance pass after jump so the final item is never clipped at the bottom edge.
    val settledItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == clamped }
    if (settledItem != null) {
        val settledEnd = settledItem.offset + settledItem.size
        val settledEffectiveEnd = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding)
            .coerceAtLeast(layoutInfo.viewportStartOffset + 1)
        val focusMargin = (settledItem.size * 0.12f).toInt().coerceAtLeast(24)
        val overflow = (settledEnd + focusMargin - settledEffectiveEnd) +
            if (clamped >= totalCount - 1) layoutInfo.afterContentPadding else 0
        if (overflow > 1) {
            runCatching {
                animateScrollBy(overflow.toFloat(), animationSpec = ConsoleMotion.ScrollSpring)
            }
        }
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
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val effectiveStart = viewportStart + layoutInfo.beforeContentPadding
    val effectiveEnd = (viewportEnd - layoutInfo.afterContentPadding).coerceAtLeast(effectiveStart + 1)
    val viewportLength = (effectiveEnd - effectiveStart).coerceAtLeast(1)
    val viewportCenter = effectiveStart + viewportLength / 2

    val visibleItem = visible.firstOrNull { it.index == clamped }
    if (visibleItem != null) {
        val itemTop = visibleItem.offset.y
        val itemHeight = visibleItem.size.height
        val itemBottom = itemTop + itemHeight
        val focusMargin = (itemHeight * 0.12f).toInt().coerceAtLeast(24)
        val itemCenter = itemTop + itemHeight / 2
        val centerDelta = (itemCenter - viewportCenter).toFloat()
        val maxRow = visible.maxOfOrNull { it.row } ?: visibleItem.row
        val isNearEnd = clamped >= totalCount - 1 || (visible.lastOrNull()?.index == totalCount - 1 && visibleItem.row == maxRow)
        val isFirstRow = visibleItem.row == 0

        val scrollDelta = when {
            isNearEnd && (itemBottom + focusMargin > effectiveEnd || itemBottom > effectiveEnd) -> {
                maxOf(centerDelta, (itemBottom + focusMargin - effectiveEnd + layoutInfo.afterContentPadding).toFloat())
            }
            isFirstRow && (itemTop - focusMargin < effectiveStart || itemTop < effectiveStart) -> {
                minOf(centerDelta, (itemTop - focusMargin - effectiveStart - layoutInfo.beforeContentPadding).toFloat())
            }
            itemBottom + focusMargin > effectiveEnd -> {
                maxOf(centerDelta, (itemBottom + focusMargin - effectiveEnd).toFloat())
            }
            itemTop - focusMargin < effectiveStart -> {
                minOf(centerDelta, (itemTop - focusMargin - effectiveStart).toFloat())
            }
            abs(centerDelta) > viewportLength * centerDeadzoneFraction -> centerDelta
            else -> 0f
        }

        if (abs(scrollDelta) > 1f) {
            runCatching {
                animateScrollBy(scrollDelta, animationSpec = ConsoleMotion.ScrollSpring)
            }
        }
        return
    }

    val firstVisible = visible.firstOrNull()?.index ?: firstVisibleItemIndex
    val lastVisible = visible.lastOrNull()?.index ?: firstVisibleItemIndex
    val distance = when {
        clamped < firstVisible -> firstVisible - clamped
        clamped > lastVisible -> clamped - lastVisible
        else -> 0
    }
    if (distance > snapDistanceThreshold || isScrollInProgress) {
        scrollToItem(clamped)
    } else {
        animateScrollToItem(clamped)
    }

    // Follow-up clearance pass so final-row grid tiles never clip at the bottom edge.
    val settledItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == clamped }
    if (settledItem != null) {
        val settledBottom = settledItem.offset.y + settledItem.size.height
        val settledEffectiveEnd = (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding)
            .coerceAtLeast(layoutInfo.viewportStartOffset + 1)
        val focusMargin = (settledItem.size.height * 0.12f).toInt().coerceAtLeast(24)
        val overflow = (settledBottom + focusMargin - settledEffectiveEnd) +
            if (clamped >= totalCount - 4) layoutInfo.afterContentPadding else 0
        if (overflow > 1) {
            runCatching {
                animateScrollBy(overflow.toFloat(), animationSpec = ConsoleMotion.ScrollSpring)
            }
        }
    }
}
