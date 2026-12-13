package com.infinityfe.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockedPagedBrowseStageTest {

    @Test
    fun locked5x3GridAnd6RowListPageMathHandlesExactPartialAndEmptyCollections() {
        assertEquals(5, LOCKED_GRID_COLUMNS)
        assertEquals(3, LOCKED_GRID_ROWS)
        assertEquals(15, LOCKED_GRID_PAGE_SIZE)
        assertEquals(4, SINGLE_SCREEN_SPLIT_GRID_COLUMNS)
        assertEquals(3, SINGLE_SCREEN_SPLIT_GRID_ROWS)
        assertEquals(6, LOCKED_LIST_ROWS)

        assertEquals(0, lockedPageCount(0, LOCKED_GRID_PAGE_SIZE))
        assertEquals(1, lockedPageCount(1, LOCKED_GRID_PAGE_SIZE))
        assertEquals(1, lockedPageCount(15, LOCKED_GRID_PAGE_SIZE))
        assertEquals(2, lockedPageCount(16, LOCKED_GRID_PAGE_SIZE))
        assertEquals(3, lockedPageCount(34, LOCKED_GRID_PAGE_SIZE))

        // Single-screen 4x3 split grid math (12/page)
        val splitPageSize = SINGLE_SCREEN_SPLIT_GRID_COLUMNS * SINGLE_SCREEN_SPLIT_GRID_ROWS
        assertEquals(12, splitPageSize)
        assertEquals(1, lockedPageCount(12, splitPageSize))
        assertEquals(2, lockedPageCount(13, splitPageSize))
        assertEquals(0..11, lockedPageSliceRange(0, splitPageSize, 20))
        assertEquals(12..19, lockedPageSliceRange(1, splitPageSize, 20))

        assertEquals(0, lockedPageCount(0, LOCKED_LIST_ROWS))
        assertEquals(1, lockedPageCount(6, LOCKED_LIST_ROWS))
        assertEquals(2, lockedPageCount(7, LOCKED_LIST_ROWS))
        assertEquals(4, lockedPageCount(20, LOCKED_LIST_ROWS))

        // Grid page slices for 34 items (15 + 15 + 4)
        assertEquals(0..14, lockedPageSliceRange(0, LOCKED_GRID_PAGE_SIZE, 34))
        assertEquals(15..29, lockedPageSliceRange(1, LOCKED_GRID_PAGE_SIZE, 34))
        assertEquals(30..33, lockedPageSliceRange(2, LOCKED_GRID_PAGE_SIZE, 34))
        assertTrue(lockedPageSliceRange(3, LOCKED_GRID_PAGE_SIZE, 34).isEmpty())

        // List page slices for 14 items (6 + 6 + 2)
        assertEquals(0..5, lockedPageSliceRange(0, LOCKED_LIST_ROWS, 14))
        assertEquals(6..11, lockedPageSliceRange(1, LOCKED_LIST_ROWS, 14))
        assertEquals(12..13, lockedPageSliceRange(2, LOCKED_LIST_ROWS, 14))
        assertTrue(lockedPageSliceRange(3, LOCKED_LIST_ROWS, 14).isEmpty())
    }

    @Test
    fun locked5x3GridHorizontalNavigationStaysRowLockedAndVerticalHandlesPartialRows() {
        val count = 17 // Page 0: Row 0 [0..4], Row 1 [5..9], Row 2 [10..14]; Page 1: Row 3 [15..16]

        // Free horizontal travel across Row 0 stops strictly at Col 1 (0) and Col 5 (4) — never drops to Row 1!
        assertEquals(0, stepLockedGridIndex(0, count, deltaCol = -1, deltaRow = 0))
        assertEquals(1, stepLockedGridIndex(0, count, deltaCol = 1, deltaRow = 0))
        assertEquals(4, stepLockedGridIndex(3, count, deltaCol = 1, deltaRow = 0))
        assertEquals(4, stepLockedGridIndex(4, count, deltaCol = 1, deltaRow = 0))

        // Row 2 [10..14]: Left at index 10 never climbs to Row 1; Right at index 14 never drops to Page 1!
        assertEquals(10, stepLockedGridIndex(10, count, deltaCol = -1, deltaRow = 0))
        assertEquals(11, stepLockedGridIndex(10, count, deltaCol = 1, deltaRow = 0))
        assertEquals(14, stepLockedGridIndex(14, count, deltaCol = 1, deltaRow = 0))

        // Partial final Row 3 [15..16]: Left at 15 stays at 15; Right at 16 stays at 16
        assertEquals(15, stepLockedGridIndex(15, count, deltaCol = -1, deltaRow = 0))
        assertEquals(16, stepLockedGridIndex(15, count, deltaCol = 1, deltaRow = 0))
        assertEquals(16, stepLockedGridIndex(16, count, deltaCol = 1, deltaRow = 0))

        // Top row of Page 0 stops cleanly on UP (no wrap)
        for (col in 0..4) {
            assertEquals(col, stepLockedGridIndex(col, count, deltaCol = 0, deltaRow = -1))
        }

        // Row 0 -> Row 1 -> Row 2 stays on Page 0
        val row1Idx = stepLockedGridIndex(3, count, deltaCol = 0, deltaRow = 1)
        assertEquals(8, row1Idx)
        assertEquals(0, lockedPageIndexForItem(row1Idx, LOCKED_GRID_PAGE_SIZE))
        val row2Idx = stepLockedGridIndex(row1Idx, count, deltaCol = 0, deltaRow = 1)
        assertEquals(13, row2Idx)
        assertEquals(0, lockedPageIndexForItem(row2Idx, LOCKED_GRID_PAGE_SIZE))

        // Pressing DOWN from Col 4 on Row 2 (index 13) above empty slot on partial Page 1 snaps cleanly to index 16
        val partialLanding = stepLockedGridIndex(13, count, deltaCol = 0, deltaRow = 1)
        assertEquals(16, partialLanding)
        assertEquals(1, lockedPageIndexForItem(partialLanding, LOCKED_GRID_PAGE_SIZE))

        // Pressing DOWN on the final row of the last page stops cleanly (no wrap)
        assertEquals(15, stepLockedGridIndex(15, count, deltaCol = 0, deltaRow = 1))
        assertEquals(16, stepLockedGridIndex(16, count, deltaCol = 0, deltaRow = 1))

        // Pressing UP from Row 3 Col 1 (index 15) returns to Row 2 Col 1 (index 10) on Page 0
        val backToPage0 = stepLockedGridIndex(15, count, deltaCol = 0, deltaRow = -1)
        assertEquals(10, backToPage0)
        assertEquals(0, lockedPageIndexForItem(backToPage0, LOCKED_GRID_PAGE_SIZE))
    }

    @Test
    fun lockedListSteppingCrosses6RowPageBoundariesAndStopsAtEnds() {
        val count = 14 // 6 + 6 + 2

        // Row 6 of Page 0 (index 5) -> DOWN lands on Row 1 of Page 1 (index 6)
        assertEquals(0, lockedPageIndexForItem(5, LOCKED_LIST_ROWS))
        val nextPageFirst = stepLockedListIndex(5, count, delta = 1)
        assertEquals(6, nextPageFirst)
        assertEquals(1, lockedPageIndexForItem(nextPageFirst, LOCKED_LIST_ROWS))

        // Row 1 of Page 1 (index 6) -> UP returns to Row 6 of Page 0 (index 5)
        val prevPageLast = stepLockedListIndex(6, count, delta = -1)
        assertEquals(5, prevPageLast)
        assertEquals(0, lockedPageIndexForItem(prevPageLast, LOCKED_LIST_ROWS))

        // First & last item stop cleanly without wrapping
        assertEquals(0, stepLockedListIndex(0, count, delta = -1))
        assertEquals(13, stepLockedListIndex(13, count, delta = 1))
    }
}
