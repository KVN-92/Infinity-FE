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
import androidx.compose.animation.togetherWith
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
 * Tuned for AYN Thor snappy controller responsiveness with crisp spring overshoot.
 */
object ConsoleMotion {
    val FocusSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.70f,
        stiffness = 680f
    )

    val DpFocusSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.70f,
        stiffness = 680f
    )

    val ContainerSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.76f,
        stiffness = 520f
    )

    val DpContainerSpring: SpringSpec<Dp> = spring(
        dampingRatio = 0.76f,
        stiffness = 520f
    )

    val IntOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.78f,
        stiffness = 540f
    )

    val IntSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = 0.80f,
        stiffness = 520f
    )

    val CarouselSnapSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.74f,
        stiffness = 560f
    )

    val ScrollSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.88f,
        stiffness = 720f
    )

    val MicroColorSpec: TweenSpec<Color> = tween(durationMillis = 95, easing = FastOutSlowInEasing)
    val MicroFloatSpec: TweenSpec<Float> = tween(durationMillis = 100, easing = FastOutSlowInEasing)
    val MicroDpSpec: TweenSpec<Dp> = tween(durationMillis = 95, easing = FastOutSlowInEasing)
    val FastFadeSpec: TweenSpec<Float> = tween(durationMillis = 110, easing = FastOutSlowInEasing)

    fun directionalPageTransition(forward: Boolean): ContentTransform {
        val enterShift: (Int) -> Int = { width ->
            val offset = (width * 0.14f).toInt().coerceAtLeast(24)
            if (forward) offset else -offset
        }
        val exitShift: (Int) -> Int = { width ->
            val offset = (width * 0.10f).toInt().coerceAtLeast(18)
            if (forward) -offset else offset
        }
        return ContentTransform(
            targetContentEnter = slideInHorizontally(animationSpec = IntOffsetSpring, initialOffsetX = enterShift) +
                fadeIn(animationSpec = tween(145, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = ContainerSpring),
            initialContentExit = slideOutHorizontally(animationSpec = tween(110, easing = FastOutSlowInEasing), targetOffsetX = exitShift) +
                fadeOut(animationSpec = tween(100, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun drillTransition(forward: Boolean): ContentTransform {
        return if (forward) {
            ContentTransform(
                targetContentEnter = slideInHorizontally(animationSpec = IntOffsetSpring) { (it * 0.10f).toInt().coerceAtLeast(18) } +
                    scaleIn(initialScale = 0.96f, animationSpec = ContainerSpring) +
                    fadeIn(animationSpec = tween(140, easing = FastOutSlowInEasing)),
                initialContentExit = scaleOut(targetScale = 1.03f, animationSpec = tween(110)) +
                    fadeOut(animationSpec = tween(100, easing = FastOutSlowInEasing)),
                sizeTransform = SizeTransform(clip = false)
            )
        } else {
            ContentTransform(
                targetContentEnter = slideInHorizontally(animationSpec = IntOffsetSpring) { -(it * 0.08f).toInt().coerceAtLeast(14) } +
                    scaleIn(initialScale = 1.03f, animationSpec = ContainerSpring) +
                    fadeIn(animationSpec = tween(140, easing = FastOutSlowInEasing)),
                initialContentExit = slideOutHorizontally(animationSpec = tween(110)) { (it * 0.10f).toInt().coerceAtLeast(18) } +
                    fadeOut(animationSpec = tween(100, easing = FastOutSlowInEasing)),
                sizeTransform = SizeTransform(clip = false)
            )
        }
    }

    fun crossfadeTransition(): ContentTransform {
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = tween(135, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = ContainerSpring),
            initialContentExit = fadeOut(animationSpec = tween(95, easing = FastOutSlowInEasing)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun modalEnterTransition(): EnterTransition {
        return fadeIn(animationSpec = tween(130, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = 560f)
            )
    }

    fun modalExitTransition(): ExitTransition {
        return fadeOut(animationSpec = tween(95, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(95, easing = FastOutSlowInEasing))
    }

    fun backdropEnterTransition(): EnterTransition =
        fadeIn(animationSpec = tween(120, easing = FastOutSlowInEasing))

    fun backdropExitTransition(): ExitTransition =
        fadeOut(animationSpec = tween(95, easing = FastOutSlowInEasing))

    fun sheetSlideEnterTransition(): EnterTransition {
        return slideInVertically(animationSpec = IntOffsetSpring) { (it * 0.35f).toInt() } +
            fadeIn(animationSpec = tween(130, easing = FastOutSlowInEasing))
    }

    fun sheetSlideExitTransition(): ExitTransition {
        return slideOutVertically(animationSpec = tween(105, easing = FastOutSlowInEasing)) { (it * 0.28f).toInt() } +
            fadeOut(animationSpec = tween(95, easing = FastOutSlowInEasing))
    }
}

suspend fun LazyListState.smartCenterScrollToItem(
    targetIndex: Int,
    centerDeadzoneFraction: Float = 0.20f,
    snapDistanceThreshold: Int = 5
) {
    val totalCount = layoutInfo.totalItemsCount
    if (totalCount <= 0) return
    val clamped = targetIndex.coerceIn(0, totalCount - 1)
    val visible = layoutInfo.visibleItemsInfo
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val viewportLength = (viewportEnd - viewportStart).coerceAtLeast(1)
    val viewportCenter = viewportStart + viewportLength / 2

    val visibleItem = visible.firstOrNull { it.index == clamped }
    if (visibleItem != null) {
        val itemCenter = visibleItem.offset + visibleItem.size / 2
        val delta = (itemCenter - viewportCenter).toFloat()
        if (abs(delta) > viewportLength * centerDeadzoneFraction ||
            visibleItem.offset < viewportStart ||
            visibleItem.offset + visibleItem.size > viewportEnd
        ) {
            runCatching {
                animateScrollBy(delta, animationSpec = ConsoleMotion.ScrollSpring)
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
    val scrollTarget = (clamped - itemsBeforeCenter).coerceIn(0, totalCount - 1)
    if (distance > snapDistanceThreshold) {
        scrollToItem(scrollTarget)
    } else {
        animateScrollToItem(scrollTarget)
    }
}

suspend fun LazyGridState.smartCenterScrollToItem(
    targetIndex: Int,
    centerDeadzoneFraction: Float = 0.22f,
    snapDistanceThreshold: Int = 6
) {
    val totalCount = layoutInfo.totalItemsCount
    if (totalCount <= 0) return
    val clamped = targetIndex.coerceIn(0, totalCount - 1)
    val visible = layoutInfo.visibleItemsInfo
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val viewportLength = (viewportEnd - viewportStart).coerceAtLeast(1)
    val viewportCenter = viewportStart + viewportLength / 2

    val visibleItem = visible.firstOrNull { it.index == clamped }
    if (visibleItem != null) {
        val itemTop = visibleItem.offset.y
        val itemHeight = visibleItem.size.height
        val itemCenter = itemTop + itemHeight / 2
        val delta = (itemCenter - viewportCenter).toFloat()
        if (abs(delta) > viewportLength * centerDeadzoneFraction ||
            itemTop < viewportStart ||
            itemTop + itemHeight > viewportEnd
        ) {
            runCatching {
                animateScrollBy(delta, animationSpec = ConsoleMotion.ScrollSpring)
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
    if (distance > snapDistanceThreshold) {
        scrollToItem(clamped)
    } else {
        animateScrollToItem(clamped)
    }
}
