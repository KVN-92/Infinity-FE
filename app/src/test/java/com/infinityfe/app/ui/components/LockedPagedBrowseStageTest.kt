package com.infinityfe.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockedPagedBrowseStageTest {

    @Test
    fun lockedGridAndListPageMathHandlesExactPartialAndEmptyCollections() {
        assertEquals(4, LOCKED_GRID_COLUMNS)
        assertEquals(2, LOCKED_GRID_ROWS)
        assertEquals(8, LOCKED_GRID_PAGE_SIZE)
        assertEquals(6, LOCKED_LIST_ROWS)

        assertEquals(0, lockedPageCount(0, LOCKED_GRID_PAGE_SIZE))
        assertEquals(1, lockedPageCount(1, LOCKED_GRID_PAGE_SIZE))
        assertEquals(1, lockedPageCount(8, LOCKED_GRID_PAGE_SIZE))
        assertEquals(2, lockedPageCount(9, LOCKED_GRID_PAGE_SIZE))
        assertEquals(3, lockedPageCount(20, LOCKED_GRID_PAGE_SIZE))

        assertEquals(0, lockedPageCount(0, LOCKED_LIST_ROWS))
        assertEquals(1, lockedPageCount(6, LOCKED_LIST_ROWS))
        assertEquals(2, lockedPageCount(7, LOCKED_LIST_ROWS))
        assertEquals(4, lockedPageCount(20, LOCKED_LIST_ROWS))

        // Grid page slices for 20 items (8 + 8 + 4)
        assertEquals(0..7, lockedPageSliceRange(0, LOCKED_GRID_PAGE_SIZE, 20))
        assertEquals(8..15, lockedPageSliceRange(1, LOCKED_GRID_PAGE_SIZE, 20))
        assertEquals(16..19, lockedPageSliceRange(2, LOCKED_GRID_PAGE_SIZE, 20))
        assertTrue(lockedPageSliceRange(3, LOCKED_GRID_PAGE_SIZE, 20).isEmpty())

        // List page slices for 14 items (6 + 6 + 2)
        assertEquals(0..5, lockedPageSliceRange(0, LOCKED_LIST_ROWS, 14))
        assertEquals(6..11, lockedPageSliceRange(1, LOCKED_LIST_ROWS, 14))
        assertEquals(12..13, lockedPageSliceRange(2, LOCKED_LIST_ROWS, 14))
        assertTrue(lockedPageSliceRange(3, LOCKED_LIST_ROWS, 14).isEmpty())
    }

    @Test
    fun lockedGridSteppingAdvancesPagesHandlesPartialLastRowAndStopsAtEnds() {
        val count = 10 // Page 0: [0..3, 4..7], Page 1: [8..9]

        // Top row of Page 0 stops cleanly on UP (no wrap)
        for (col in 0..3) {
            assertEquals(col, stepLockedGridIndex(col, count, deltaCol = 0, deltaRow = -1))
        }

        // Row 1 -> Row 2 on Page 0 stays on Page 0
        val row2Idx = stepLockedGridIndex(2, count, deltaCol = 0, deltaRow = 1)
        assertEquals(6, row2Idx)
        assertEquals(0, lockedPageIndexForItem(row2Idx, LOCKED_GRID_PAGE_SIZE))

        // Pressing DOWN from col 2 on Row 2 (index 6) crosses into Page 1 partial row and clamps cleanly to index 9
        val partialLanding = stepLockedGridIndex(6, count, deltaCol = 0, deltaRow = 1)
        assertEquals(9, partialLanding)
        assertEquals(1, lockedPageIndexForItem(partialLanding, LOCKED_GRID_PAGE_SIZE))

        // Pressing DOWN on the final row of the last page stops cleanly (no wrap)
        assertEquals(8, stepLockedGridIndex(8, count, deltaCol = 0, deltaRow = 1))
        assertEquals(9, stepLockedGridIndex(9, count, deltaCol = 0, deltaRow = 1))

        // Pressing UP from Row 1 of Page 1 (index 8) returns to Row 2 of Page 0 (index 4)
        val backToPage0 = stepLockedGridIndex(8, count, deltaCol = 0, deltaRow = -1)
        assertEquals(4, backToPage0)
        assertEquals(0, lockedPageIndexForItem(backToPage0, LOCKED_GRID_PAGE_SIZE))

        // Left / Right stop cleanly at 0 and lastIndex
        assertEquals(0, stepLockedGridIndex(0, count, deltaCol = -1, deltaRow = 0))
        assertEquals(9, stepLockedGridIndex(9, count, deltaCol = 1, deltaRow = 0))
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
