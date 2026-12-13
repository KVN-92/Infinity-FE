package com.infinityfe.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.infinityfe.app.display.UserInteractionThrottle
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
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Locked page-grid and page-list geometry constants shared across UI rendering and ViewModel
 * gamepad navigation so D-pad Up/Down and vertical page-snap slides stay aligned 1-to-1.
 */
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

/**
 * Steps a flat item index across a locked [columns]-wide 2D grid with:
 * - Strict row-locked Left/Right edges: horizontal movement stops cleanly at Column 1 (`rowStart`)
 *   and Column N / the final card on a partial row (`rowEnd`), never dropping down or climbing up a row.
 * - Strict first/last-page stops on Up/Down (no wraparound) and smart partial-last-row landing when
 *   pressing Down from a column above an empty slot on a shorter final row.
 */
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

/**
 * Steps a flat item index across a locked vertical list with strict first/last item stops.
 */
fun stepLockedListIndex(
    currentIndex: Int,
    itemCount: Int,
    delta: Int
): Int {
    if (itemCount <= 0) return 0
    return (currentIndex.coerceIn(0, itemCount - 1) + delta).coerceIn(0, itemCount - 1)
}

/**
 * Shared full-viewport vertical page-snap container with a slim right-edge vertical page indicator
 * rail, bidirectional controller/touch selection sync, and optional RomM end-of-list auto-fetch.
 */
@Composable
fun <T> LockedVerticalPagedStage(
    items: List<T>,
    selectedIndex: Int,
    pageSize: Int,
    stageTestTag: String,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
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

    // Controller / external selection -> smooth vertical page-snap slide
    LaunchedEffect(targetPage, pageCount) {
        if (targetPage in 0 until pageCount && pagerState.currentPage != targetPage) {
            runCatching {
                pagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        if (targetPage >= pageCount - 1) {
            latestOnNearEndPage?.invoke()
        }
    }

    // Touch vertical swipe -> sync active selection to first item of settled page
    LaunchedEffect(pagerState, safePageSize) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val count = latestItemCount
                if (count <= 0) return@collect
                val range = lockedPageSliceRange(settled, safePageSize, count)
                if (!range.isEmpty() && latestSelectedIndex !in range) {
                    latestOnSelectIndex(range.first)
                }
                if (settled >= latestPageCount - 1) {
                    latestOnNearEndPage?.invoke()
                }
            }
    }

    val showRightRail = pageCount > 1

    Row(
        modifier = modifier
            .fillMaxSize()
            .testTag(stageTestTag),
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
}

/**
 * Locked 4-column × 2-row (8 cards/page) vertical-snap Grid stage.
 * Every slot receives exact equal column/row proportions so cards fit completely on screen with
 * zero half-cut bottom rows, and partial final pages preserve identical card sizing.
 */
@Composable
fun <T> LockedPagedGridStage(
    items: List<T>,
    selectedIndex: Int,
    stageTestTag: String,
    columns: Int = LOCKED_GRID_COLUMNS,
    rows: Int = LOCKED_GRID_ROWS,
    contentPadding: PaddingValues = PaddingValues(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
    columnSpacing: Dp = 12.dp,
    rowSpacing: Dp = 10.dp,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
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

/**
 * Locked 6-row vertical-snap List stage.
 * Every row slot occupies an equal 1/6 slice of the viewport so 6 compact rows fit cleanly on each
 * page with zero clipped bottom rows, smoothly snapping to the next set of 6 rows.
 */
@Composable
fun <T> LockedPagedListStage(
    items: List<T>,
    selectedIndex: Int,
    stageTestTag: String,
    rowsPerPage: Int = LOCKED_LIST_ROWS,
    contentPadding: PaddingValues = PaddingValues(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
    rowSpacing: Dp = 6.dp,
    accent: Color = LocalAccentColor.current,
    secondaryAccent: Color = LocalSecondaryAccentColor.current,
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

/**
 * Slim right-edge vertical page indicator:
 * - 2..7 pages: discrete translucent vertical dots where the active page morphs into a glowing
 *   Cyan-to-Violet vertical pill (tappable to jump smoothly).
 * - 8+ pages: compact proportional vertical scrubber track + glowing pill thumb + crisp tabular
 *   mono page counter (`current/total`) so large libraries stay clean and never overflow.
 */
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
                    targetValue = if (active) accent else InfinityColors.TextMuted.copy(alpha = 0.42f),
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
                            .then(
                                if (active) {
                                    Modifier.background(
                                        Brush.verticalGradient(listOf(accent, secondaryAccent))
                                    )
                                } else {
                                    Modifier.background(inactiveColor)
                                }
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
