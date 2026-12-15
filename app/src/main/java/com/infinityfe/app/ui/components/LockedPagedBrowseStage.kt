package com.infinityfe.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityDisplayFont
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

const val LOCKED_GRID_COLUMNS = 5
const val LOCKED_GRID_ROWS = 3
const val LOCKED_GRID_PAGE_SIZE = LOCKED_GRID_COLUMNS * LOCKED_GRID_ROWS
const val SINGLE_SCREEN_SPLIT_GRID_COLUMNS = 4
const val SINGLE_SCREEN_SPLIT_GRID_ROWS = 3
const val LOCKED_LIST_ROWS = 6

private const val MAX_DISCRETE_PAGE_DOTS = 7

fun lockedPageCount(itemCount: Int, pageSize: Int): Int {
    if (itemCount <= 0) return 0
    val safePageSize = pageSize.coerceAtLeast(1)
    return ((itemCount - 1) / safePageSize) + 1
}

fun lockedPageIndexForItem(itemIndex: Int, pageSize: Int): Int {
    val safePageSize = pageSize.coerceAtLeast(1)
    return itemIndex.coerceAtLeast(0) / safePageSize
}

fun lockedPageSliceRange(pageIndex: Int, pageSize: Int, itemCount: Int): IntRange {
    if (itemCount <= 0 || pageIndex < 0) return IntRange.EMPTY
    val safePageSize = pageSize.coerceAtLeast(1)
    val start = pageIndex * safePageSize
    if (start >= itemCount) return IntRange.EMPTY
    val end = minOf(start + safePageSize - 1, itemCount - 1)
    return start..end
}

fun stepLockedGridIndex(
    currentIndex: Int,
    itemCount: Int,
    deltaCol: Int,
    deltaRow: Int,
    columns: Int = LOCKED_GRID_COLUMNS
): Int {
    if (itemCount <= 0) return 0
    val safeCols = columns.coerceAtLeast(1)
    val safeIdx = currentIndex.coerceIn(0, itemCount - 1)

    if (deltaRow != 0) {
        val currentRow = safeIdx / safeCols
        val lastRow = (itemCount - 1) / safeCols
        return when {
            deltaRow < 0 -> {
                if (currentRow == 0) safeIdx
                else (safeIdx + deltaRow * safeCols).coerceAtLeast(0)
            }
            else -> {
                if (currentRow >= lastRow) safeIdx
                else (safeIdx + deltaRow * safeCols).coerceAtMost(itemCount - 1)
            }
        }
    }

    if (deltaCol != 0) {
        val currentRow = safeIdx / safeCols
        val rowStart = currentRow * safeCols
        val rowEnd = minOf(rowStart + safeCols - 1, itemCount - 1)
        return (safeIdx + deltaCol).coerceIn(rowStart, rowEnd)
    }

    return safeIdx
}

fun stepLockedListIndex(
    currentIndex: Int,
    itemCount: Int,
    delta: Int
): Int {
    if (itemCount <= 0) return 0
    return (currentIndex.coerceIn(0, itemCount - 1) + delta).coerceIn(0, itemCount - 1)
}

fun shouldSyncSelectionFromPagerSettle(
    userTouchDragPending: Boolean,
    settledPage: Int,
    targetPage: Int,
    selectedIndex: Int,
    sliceRange: IntRange
): Boolean {
    if (!userTouchDragPending) return false
    if (sliceRange.isEmpty()) return false
    if (settledPage == targetPage && selectedIndex in sliceRange) return false
    return selectedIndex !in sliceRange
}

fun resolveFastScrollInitial(title: String?): String {
    val first = title?.trim()?.firstOrNull { !it.isWhitespace() } ?: return "#"
    val upper = first.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
}

/**
 * Subtle floating SteamOS matte letter indicator (`A`–`Z` / `#`) shown only during fast-scrolling
 * bursts across libraries of 18+ items.
 */
@Composable
fun FastScrollLetterPillOverlay(
    activeIndex: Int,
    itemCount: Int,
    activeLabel: String?,
    modifier: Modifier = Modifier
) {
    var visibleLetter by remember { mutableStateOf<String?>(null) }
    var burstCount by remember { mutableIntStateOf(0) }
    var lastStepAtMs by remember { mutableLongStateOf(0L) }
    var lastObservedIndex by remember { mutableIntStateOf(activeIndex) }

    LaunchedEffect(activeIndex, itemCount) {
        if (itemCount < 18) {
            visibleLetter = null
            burstCount = 0
            lastObservedIndex = activeIndex
            return@LaunchedEffect
        }
        if (activeIndex == lastObservedIndex) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val deltaSteps = abs(activeIndex - lastObservedIndex)
        lastObservedIndex = activeIndex

        if (now - lastStepAtMs <= 460L || deltaSteps >= 5) {
            burstCount += 1
        } else {
            burstCount = 1
        }
        lastStepAtMs = now

        if (burstCount >= 3 || deltaSteps >= 5) {
            visibleLetter = resolveFastScrollInitial(activeLabel)
            delay(680L)
            visibleLetter = null
            burstCount = 0
        }
    }

    var displayedLetter by remember { mutableStateOf("#") }
    if (visibleLetter != null) {
        displayedLetter = visibleLetter!!
    }

    AnimatedVisibility(
        visible = visibleLetter != null,
        enter = fadeIn(tween(150, easing = ConsoleMotion.GentleEase)) +
            scaleIn(initialScale = 0.92f, animationSpec = ConsoleMotion.FocusSpring),
        exit = fadeOut(tween(180, easing = ConsoleMotion.GentleEase)) +
            scaleOut(targetScale = 0.94f, animationSpec = tween(180, easing = ConsoleMotion.EmphasizedEase)),
        modifier = modifier
    ) {
        val pillAccent = LocalAccentColor.current
        val pillSecondary = LocalSecondaryAccentColor.current
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InfinityColors.GlassSurfaceFocusedTop,
            border = BorderStroke(
                width = 1.4.dp,
                brush = Brush.linearGradient(listOf(pillAccent, pillSecondary))
            ),
            modifier = Modifier.testTag("fast_scroll_letter_pill")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = displayedLetter,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = InfinityDisplayFont,
                        fontSize = 22.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = pillAccent
                )
            }
        }
    }
}

@Composable
fun <T> LockedVerticalPagedStage(
    items: List<T>,
    selectedIndex: Int,
    pageSize: Int,
    stageTestTag: String,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    isControllerMode: Boolean = true,
    itemLabel: ((T) -> String)? = null,
    onSelectIndex: (Int) -> Unit,
    onNearEndPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    pageContent: @Composable (pageIndex: Int, sliceRange: IntRange) -> Unit
) {
    if (items.isEmpty()) return

    val safePageSize = pageSize.coerceAtLeast(1)
    val pageCount = lockedPageCount(items.size, safePageSize).coerceAtLeast(1)
    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val targetPage = lockedPageIndexForItem(safeSelectedIndex, safePageSize).coerceIn(0, pageCount - 1)

    val pagerState = rememberPagerState(
        initialPage = targetPage,
        pageCount = { pageCount }
    )
    val coroutineScope = rememberCoroutineScope()
    val latestSelectedIndex by rememberUpdatedState(safeSelectedIndex)
    val latestItemCount by rememberUpdatedState(items.size)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val latestOnNearEndPage by rememberUpdatedState(onNearEndPage)

    val latestTargetPage by rememberUpdatedState(targetPage)
    var userTouchDragPending by remember { mutableStateOf(false) }
    var previousControllerMode by remember { mutableStateOf(isControllerMode) }

    val isScrollActive = pagerState.isScrollInProgress
    DisposableEffect(isScrollActive) {
        if (isScrollActive) {
            UserInteractionThrottle.onScrollStart()
        }
        onDispose {
            if (isScrollActive) {
                UserInteractionThrottle.onScrollEnd()
            }
        }
    }

    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                userTouchDragPending = true
            }
        }
    }

    // Touch-scroll -> D-pad snap: when switching from TOUCH back to CONTROLLER, snap focus to the
    // nearest visible card on the currently visible page instead of scrolling back off-screen.
    LaunchedEffect(isControllerMode) {
        if (!previousControllerMode && isControllerMode) {
            val visibleRange = lockedPageSliceRange(pagerState.currentPage, safePageSize, latestItemCount)
            if (!visibleRange.isEmpty() && latestSelectedIndex !in visibleRange) {
                userTouchDragPending = false
                latestOnSelectIndex(visibleRange.first)
            }
        }
        previousControllerMode = isControllerMode
    }

    LaunchedEffect(targetPage, pageCount) {
        userTouchDragPending = false
        if (targetPage in 0 until pageCount && pagerState.currentPage != targetPage) {
            runCatching {
                val pageGap = abs(pagerState.currentPage - targetPage)
                if (pageGap > 1) {
                    val stepBack = if (targetPage > pagerState.currentPage) targetPage - 1 else targetPage + 1
                    pagerState.scrollToPage(stepBack.coerceIn(0, pageCount - 1))
                }
                pagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = ConsoleMotion.PagerSnapSpring
                )
            }
        }
        if (targetPage >= pageCount - 1) {
            latestOnNearEndPage?.invoke()
        }
    }

    LaunchedEffect(pagerState, safePageSize) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val count = latestItemCount
                if (count <= 0) return@collect
                val range = lockedPageSliceRange(settled, safePageSize, count)
                if (shouldSyncSelectionFromPagerSettle(
                        userTouchDragPending = userTouchDragPending,
                        settledPage = settled,
                        targetPage = latestTargetPage,
                        selectedIndex = latestSelectedIndex,
                        sliceRange = range
                    )
                ) {
                    userTouchDragPending = false
                    latestOnSelectIndex(range.first)
                } else if (settled == latestTargetPage) {
                    userTouchDragPending = false
                }
                if (settled >= latestPageCount - 1) {
                    latestOnNearEndPage?.invoke()
                }
            }
    }

    val showRightRail = pageCount > 1

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(stageTestTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    pagerSnapDistance = PagerSnapDistance.atMost(1)
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("${stageTestTag}_pager")
            ) { pageIdx ->
                val range = lockedPageSliceRange(pageIdx, safePageSize, items.size)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                ) {
                    if (!range.isEmpty()) {
                        pageContent(pageIdx, range)
                    }
                }
            }

            if (showRightRail) {
                VerticalPageIndicatorRail(
                    currentPage = pagerState.currentPage.coerceIn(0, pageCount - 1),
                    pageCount = pageCount,
                    accent = accent,
                    secondaryAccent = secondaryAccent,
                    onSelectPage = { requestedPage ->
                        val clamped = requestedPage.coerceIn(0, pageCount - 1)
                        val range = lockedPageSliceRange(clamped, safePageSize, items.size)
                        if (!range.isEmpty()) {
                            onSelectIndex(range.first)
                        }
                        coroutineScope.launch {
                            runCatching {
                                pagerState.animateScrollToPage(
                                    page = clamped,
                                    animationSpec = spring(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("${stageTestTag}_page_rail")
                )
            }
        }

        if (itemLabel != null) {
            val activeLabel = items.getOrNull(safeSelectedIndex)?.let(itemLabel)
            FastScrollLetterPillOverlay(
                activeIndex = safeSelectedIndex,
                itemCount = items.size,
                activeLabel = activeLabel,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = if (showRightRail) 36.dp else 18.dp)
            )
        }
    }
}

@Composable
fun <T> LockedPagedGridStage(
    items: List<T>,
    selectedIndex: Int,
    stageTestTag: String,
    columns: Int = LOCKED_GRID_COLUMNS,
    rows: Int = LOCKED_GRID_ROWS,
    contentPadding: PaddingValues = PaddingValues(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 8.dp),
    columnSpacing: Dp = 10.dp,
    rowSpacing: Dp = 9.dp,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    isControllerMode: Boolean = true,
    itemLabel: ((T) -> String)? = null,
    onSelectIndex: (Int) -> Unit,
    onNearEndPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, itemIndex: Int) -> Unit
) {
    val pageSize = columns * rows
    LockedVerticalPagedStage(
        items = items,
        selectedIndex = selectedIndex,
        pageSize = pageSize,
        stageTestTag = stageTestTag,
        contentPadding = contentPadding,
        accent = accent,
        secondaryAccent = secondaryAccent,
        isControllerMode = isControllerMode,
        itemLabel = itemLabel,
        onSelectIndex = onSelectIndex,
        onNearEndPage = onNearEndPage,
        modifier = modifier
    ) { _, sliceRange ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until columns) {
                        val itemIndex = sliceRange.first + (row * columns) + col
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (itemIndex <= sliceRange.last && itemIndex < items.size) {
                                itemContent(items[itemIndex], itemIndex)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> LockedPagedListStage(
    items: List<T>,
    selectedIndex: Int,
    stageTestTag: String,
    rowsPerPage: Int = LOCKED_LIST_ROWS,
    contentPadding: PaddingValues = PaddingValues(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 8.dp),
    rowSpacing: Dp = 6.dp,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
    isControllerMode: Boolean = true,
    itemLabel: ((T) -> String)? = null,
    onSelectIndex: (Int) -> Unit,
    onNearEndPage: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, itemIndex: Int) -> Unit
) {
    LockedVerticalPagedStage(
        items = items,
        selectedIndex = selectedIndex,
        pageSize = rowsPerPage,
        stageTestTag = stageTestTag,
        contentPadding = contentPadding,
        accent = accent,
        secondaryAccent = secondaryAccent,
        isControllerMode = isControllerMode,
        itemLabel = itemLabel,
        onSelectIndex = onSelectIndex,
        onNearEndPage = onNearEndPage,
        modifier = modifier
    ) { _, sliceRange ->
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            for (slot in 0 until rowsPerPage) {
                val itemIndex = sliceRange.first + slot
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (itemIndex <= sliceRange.last && itemIndex < items.size) {
                        itemContent(items[itemIndex], itemIndex)
                    }
                }
            }
        }
    }
}

@Composable
fun VerticalPageIndicatorRail(
    currentPage: Int,
    pageCount: Int,
    accent: Color,
    secondaryAccent: Color,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pageCount <= 1) return
    val pillColor = accent

    if (pageCount <= MAX_DISCRETE_PAGE_DOTS) {
        Column(
            modifier = modifier.width(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            for (page in 0 until pageCount) {
                val active = page == currentPage
                val dotHeight by animateDpAsState(
                    targetValue = if (active) 20.dp else 6.dp,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                    label = "pageDotHeight_$page"
                )
                val dotWidth = 5.dp
                val inactiveColor by animateColorAsState(
                    targetValue = if (active) pillColor else InfinityColors.TextMuted.copy(alpha = 0.36f),
                    animationSpec = ConsoleMotion.MicroColorSpec,
                    label = "pageDotColor_$page"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(20.dp)
                        .height(if (active) 24.dp else 14.dp)
                        .clip(CircleShape)
                        .focusProperties { canFocus = false }
                        .clickable { onSelectPage(page) }
                ) {
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(dotHeight)
                            .clip(CircleShape)
                            .background(
                                if (active) Brush.verticalGradient(listOf(accent, secondaryAccent))
                                else Brush.verticalGradient(listOf(inactiveColor, inactiveColor))
                            )
                    )
                }
            }
        }
    } else {
        val progress by animateFloatAsState(
            targetValue = (currentPage.toFloat() / (pageCount - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
            animationSpec = ConsoleMotion.MicroFloatSpec,
            label = "pageRailProgress"
        )
        Column(
            modifier = modifier.width(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .width(5.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(InfinityColors.TextMuted.copy(alpha = 0.22f))
            ) {
                val trackHeightPx = constraints.maxHeight.toFloat()
                val thumbFraction = (1f / pageCount.toFloat()).coerceIn(0.18f, 0.42f)
                val thumbHeightDp = maxHeight * thumbFraction
                val maxTravelPx = (trackHeightPx * (1f - thumbFraction)).coerceAtLeast(0f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(thumbHeightDp)
                        .offset { IntOffset(0, (maxTravelPx * progress).roundToInt()) }
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(accent, secondaryAccent)))
                )
            }
            Text(
                text = "${currentPage + 1}/$pageCount",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.SemiBold,
                color = InfinityColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
