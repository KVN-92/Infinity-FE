package com.infinityfe.app.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CylindricalCarouselStageTest {

    @Test
    fun heroSpotlightScaleRatioDimming3DSpineAndPerspectiveRotationMatch5CardStage() {
        val stageWidthPx = 1920f
        val heroSlotWidthPx = stageWidthPx * 0.352f
        val maxSpinePx = 18f

        fun proj(offset: Float) = evaluateCylindricalSlotProjection(
            signedOffset = offset,
            stageWidthPx = stageWidthPx,
            heroSlotWidthPx = heroSlotWidthPx,
            maxSpinePx = maxSpinePx
        )

        val pNeg2 = proj(-2f)
        val pNeg1 = proj(-1f)
        val pCenter = proj(0f)
        val pPos1 = proj(1f)
        val pPos2 = proj(2f)

        // Hero center is ~2.0x larger than ±1 and tapers steeply across 2 flanking cards per side
        val heroToFirstNeighborRatio = pCenter.scale / pPos1.scale
        assertTrue(
            "Expected center hero ~2.0x larger than ±1 neighbor, got $heroToFirstNeighborRatio",
            heroToFirstNeighborRatio in 1.98f..2.02f
        )
        assertTrue(pCenter.scale > pPos1.scale)
        assertTrue(pPos1.scale > pPos2.scale)
        assertEquals(pNeg1.scale, pPos1.scale, 0.0001f)
        assertEquals(pNeg2.scale, pPos2.scale, 0.0001f)

        // Soft OLED side dimming is 0 on hero and increases monotonically on ±1 and ±2
        assertEquals(0f, pCenter.dimAlpha, 0.0001f)
        assertTrue(pPos1.dimAlpha in 0.20f..0.32f)
        assertTrue(pPos2.dimAlpha > pPos1.dimAlpha)
        assertEquals(pNeg1.dimAlpha, pPos1.dimAlpha, 0.0001f)
        assertEquals(pNeg2.dimAlpha, pPos2.dimAlpha, 0.0001f)

        // Center faces straight-on with 0° Y-tilt and 0px side spine
        assertEquals(0f, pCenter.rotationYDeg, 0.001f)
        assertEquals(0f, pCenter.extrudedSpinePx, 0.001f)
        assertEquals(0f, pCenter.spineSideSign, 0.001f)

        // Left neighbors (-1, -2) rotate positively (+Y) exposing outer-left 3D box spine (-1f)
        for (left in listOf(pNeg1, pNeg2)) {
            assertTrue("Left card (${left.signedOffset}) must use positive rotationY", left.rotationYDeg > 0f)
            assertEquals(-1f, left.spineSideSign, 0.001f)
            assertTrue("Left card (${left.signedOffset}) must expose 3D spine", left.extrudedSpinePx > 0f)
        }

        // Right neighbors (+1, +2) rotate negatively (-Y) exposing outer-right 3D box spine (+1f)
        for (right in listOf(pPos1, pPos2)) {
            assertTrue("Right card (${right.signedOffset}) must use negative rotationY", right.rotationYDeg < 0f)
            assertEquals(1f, right.spineSideSign, 0.001f)
            assertTrue("Right card (${right.signedOffset}) must expose 3D spine", right.extrudedSpinePx > 0f)
        }

        // Monotonic horizontal placement across all 5 visible slots inside stage bounds
        assertTrue(pNeg2.translationXPx < pNeg1.translationXPx)
        assertTrue(pNeg1.translationXPx < pCenter.translationXPx)
        assertTrue(pCenter.translationXPx < pPos1.translationXPx)
        assertTrue(pPos1.translationXPx < pPos2.translationXPx)

        val outerRightEdge = pPos2.translationXPx + (heroSlotWidthPx * pPos2.scale * 0.5f) + pPos2.extrudedSpinePx
        val outerLeftEdge = pNeg2.translationXPx - (heroSlotWidthPx * pNeg2.scale * 0.5f) - pNeg2.extrudedSpinePx
        assertTrue("Outer +2 card + 3D spine ($outerRightEdge) must fit inside right half-stage", outerRightEdge <= stageWidthPx * 0.5f)
        assertTrue("Outer -2 card + 3D spine ($outerLeftEdge) must fit inside left half-stage", outerLeftEdge >= -stageWidthPx * 0.5f)

        // Hero z-index strictly dominates neighbors
        assertTrue(pCenter.zIndex > pPos1.zIndex && pPos1.zIndex > pPos2.zIndex)
    }

    @Test
    fun circularRingWrapDeduplicates5ItemsAndSmallCollectionsStayBounded() {
        assertEquals(5, MIN_CIRCULAR_CAROUSEL_ITEMS)
        assertFalse(shouldUseCircularCarouselWrap(itemCount = 4))
        assertTrue(shouldUseCircularCarouselWrap(itemCount = 5))
        assertFalse(shouldUseCircularCarouselWrap(itemCount = 12, hasPendingPagination = true))

        // Shortest path across circular seam 0 <-> 4 and 0 <-> 19
        assertEquals(-1, shortestCircularRingDelta(fromIndex = 0, toIndex = 4, itemCount = 5))
        assertEquals(1, shortestCircularRingDelta(fromIndex = 4, toIndex = 0, itemCount = 5))
        assertEquals(-1, shortestCircularRingDelta(fromIndex = 0, toIndex = 19, itemCount = 20))
        assertEquals(1, shortestCircularRingDelta(fromIndex = 19, toIndex = 0, itemCount = 20))

        // 5-item circular ring around index 0 shows 2 previous (3, 4) + hero (0) + 2 next (1, 2) with zero duplicates
        val ring5Slots = visibleCylindricalRingSlots(
            itemCount = 5,
            ringPosition = 0f,
            circularWrap = true
        )
        assertEquals(listOf(-2, -1, 0, 1, 2), ring5Slots.map { it.virtualSlot })
        assertEquals(listOf(3, 4, 0, 1, 2), ring5Slots.map { it.itemIndex })
        assertEquals(5, ring5Slots.map { it.itemIndex }.toSet().size)

        // Large 40-item circular ring at seam index 0 frames 38, 39, [0], 1, 2
        val ring40Slots = visibleCylindricalRingSlots(
            itemCount = 40,
            ringPosition = 0f,
            circularWrap = true
        )
        assertEquals(listOf(38, 39, 0, 1, 2), ring40Slots.map { it.itemIndex })

        // Small 4-item collection (circularWrap = false) renders exact items 0..3 without duplicates
        val small4Slots = visibleCylindricalRingSlots(
            itemCount = 4,
            ringPosition = 1f,
            circularWrap = false
        )
        assertEquals(listOf(0, 1, 2, 3), small4Slots.map { it.itemIndex })

        // Enlarged hero slot width utilizes up to 35.2% of stage width
        val slotWidth = computeMaxHeroSlotWidthDp(
            stageMaxWidth = 960.dp,
            maxHeroHeight = 340.dp,
            dominantAspect = 1.0f
        )
        assertTrue("Expected commanding hero width > 300.dp, got $slotWidth", slotWidth > 300.dp && slotWidth <= 340.dp)
    }
}
