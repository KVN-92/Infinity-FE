package com.infinityfe.app.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CylindricalCarouselStageTest {

    @Test
    fun heroScaleRatio3DSpineAndPerspectiveRotationMatchReferenceCarousel() {
        val stageWidthPx = 1920f
        val heroSlotWidthPx = 380f
        val maxSpinePx = 18f

        fun proj(offset: Float) = evaluateCylindricalSlotProjection(
            signedOffset = offset,
            stageWidthPx = stageWidthPx,
            heroSlotWidthPx = heroSlotWidthPx,
            maxSpinePx = maxSpinePx
        )

        val pNeg3 = proj(-3f)
        val pNeg2 = proj(-2f)
        val pNeg1 = proj(-1f)
        val pCenter = proj(0f)
        val pPos1 = proj(1f)
        val pPos2 = proj(2f)
        val pPos3 = proj(3f)

        // Hero center is ~1.45x larger than ±1 and tapers progressively across 3 neighbors
        val heroToFirstNeighborRatio = pCenter.scale / pPos1.scale
        assertTrue(
            "Expected center hero ~1.45x larger than ±1 neighbor, got $heroToFirstNeighborRatio",
            heroToFirstNeighborRatio in 1.44f..1.46f
        )
        assertTrue(pCenter.scale > pPos1.scale)
        assertTrue(pPos1.scale > pPos2.scale)
        assertTrue(pPos2.scale > pPos3.scale)
        assertEquals(pNeg1.scale, pPos1.scale, 0.0001f)
        assertEquals(pNeg2.scale, pPos2.scale, 0.0001f)
        assertEquals(pNeg3.scale, pPos3.scale, 0.0001f)

        // Center faces straight-on with 0° Y-tilt and 0px side spine
        assertEquals(0f, pCenter.rotationYDeg, 0.001f)
        assertEquals(0f, pCenter.extrudedSpinePx, 0.001f)
        assertEquals(0f, pCenter.spineSideSign, 0.001f)

        // Left neighbors (-1, -2, -3) rotate positively (+Y) exposing outer-left 3D box spine (-1f)
        for (left in listOf(pNeg1, pNeg2, pNeg3)) {
            assertTrue("Left card (${left.signedOffset}) must use positive rotationY", left.rotationYDeg > 0f)
            assertEquals(-1f, left.spineSideSign, 0.001f)
            assertTrue("Left card (${left.signedOffset}) must expose 3D spine", left.extrudedSpinePx > 0f)
        }

        // Right neighbors (+1, +2, +3) rotate negatively (-Y) exposing outer-right 3D box spine (+1f)
        for (right in listOf(pPos1, pPos2, pPos3)) {
            assertTrue("Right card (${right.signedOffset}) must use negative rotationY", right.rotationYDeg < 0f)
            assertEquals(1f, right.spineSideSign, 0.001f)
            assertTrue("Right card (${right.signedOffset}) must expose 3D spine", right.extrudedSpinePx > 0f)
        }

        // Monotonic horizontal placement across all 7 visible slots inside stage bounds
        assertTrue(pNeg3.translationXPx < pNeg2.translationXPx)
        assertTrue(pNeg2.translationXPx < pNeg1.translationXPx)
        assertTrue(pNeg1.translationXPx < pCenter.translationXPx)
        assertTrue(pCenter.translationXPx < pPos1.translationXPx)
        assertTrue(pPos1.translationXPx < pPos2.translationXPx)
        assertTrue(pPos2.translationXPx < pPos3.translationXPx)

        val outerRightEdge = pPos3.translationXPx + (heroSlotWidthPx * pPos3.scale * 0.5f) + pPos3.extrudedSpinePx
        val outerLeftEdge = pNeg3.translationXPx - (heroSlotWidthPx * pNeg3.scale * 0.5f) - pNeg3.extrudedSpinePx
        assertTrue("Outer +3 card + 3D spine ($outerRightEdge) must fit inside right half-stage", outerRightEdge <= stageWidthPx * 0.5f)
        assertTrue("Outer -3 card + 3D spine ($outerLeftEdge) must fit inside left half-stage", outerLeftEdge >= -stageWidthPx * 0.5f)

        // Hero z-index strictly dominates neighbors
        assertTrue(pCenter.zIndex > pPos1.zIndex && pPos1.zIndex > pPos2.zIndex && pPos2.zIndex > pPos3.zIndex)
    }

    @Test
    fun circularRingWrapDeduplicates7ItemsAndSmallCollectionsStayBounded() {
        assertFalse(shouldUseCircularCarouselWrap(itemCount = 6))
        assertTrue(shouldUseCircularCarouselWrap(itemCount = 7))
        assertFalse(shouldUseCircularCarouselWrap(itemCount = 12, hasPendingPagination = true))

        // Shortest path across circular seam 0 <-> 6
        assertEquals(-1, shortestCircularRingDelta(fromIndex = 0, toIndex = 6, itemCount = 7))
        assertEquals(1, shortestCircularRingDelta(fromIndex = 6, toIndex = 0, itemCount = 7))
        assertEquals(-1, shortestCircularRingDelta(fromIndex = 0, toIndex = 19, itemCount = 20))
        assertEquals(1, shortestCircularRingDelta(fromIndex = 19, toIndex = 0, itemCount = 20))

        // 7-item circular ring around index 0 shows 3 previous (4, 5, 6) + hero (0) + 3 next (1, 2, 3) with zero duplicates
        val ring7Slots = visibleCylindricalRingSlots(
            itemCount = 7,
            ringPosition = 0f,
            circularWrap = true
        )
        assertEquals(listOf(-3, -2, -1, 0, 1, 2, 3), ring7Slots.map { it.virtualSlot })
        assertEquals(listOf(4, 5, 6, 0, 1, 2, 3), ring7Slots.map { it.itemIndex })
        assertEquals(7, ring7Slots.map { it.itemIndex }.toSet().size)

        // Large 40-item circular ring at seam index 0 frames 37, 38, 39, [0], 1, 2, 3
        val ring40Slots = visibleCylindricalRingSlots(
            itemCount = 40,
            ringPosition = 0f,
            circularWrap = true
        )
        assertEquals(listOf(37, 38, 39, 0, 1, 2, 3), ring40Slots.map { it.itemIndex })

        // Small 4-item collection (circularWrap = false) renders exact items 0..3 without duplicates
        val small4Slots = visibleCylindricalRingSlots(
            itemCount = 4,
            ringPosition = 1f,
            circularWrap = false
        )
        assertEquals(listOf(0, 1, 2, 3), small4Slots.map { it.itemIndex })

        val slotWidth = computeMaxHeroSlotWidthDp(
            stageMaxWidth = 960.dp,
            maxHeroHeight = 240.dp,
            dominantAspect = 1.0f
        )
        assertTrue(slotWidth >= 68.dp && slotWidth <= 240.dp)
    }
}
