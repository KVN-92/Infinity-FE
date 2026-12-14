package com.infinityfe.app

import com.infinityfe.app.audio.PlayfulUiSoundSynthesizer
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.ConsoleBrandTier
import com.infinityfe.app.display.DownloadsFilterTab
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.retroachievements.RaAchievementFilter
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.ui.components.LazyLayoutKeys
import com.infinityfe.app.ui.input.ClampedStepOutcome
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.stepClampedIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ShoulderNavigationAndBoundaryTest {

    @Test
    fun stepClampedIndex_stopsAtFirstAndLastEdgesWithoutWrapping() {
        val empty = stepClampedIndex(currentIndex = 0, itemCount = 0, delta = 1)
        assertEquals(ClampedStepOutcome.EMPTY, empty.outcome)
        assertFalse(empty.didMove)

        val leftAtZero = stepClampedIndex(currentIndex = 0, itemCount = 4, delta = -1)
        assertEquals(0, leftAtZero.nextIndex)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, leftAtZero.outcome)
        assertFalse(leftAtZero.didMove)

        val stepRight = stepClampedIndex(currentIndex = 0, itemCount = 4, delta = 1)
        assertEquals(1, stepRight.nextIndex)
        assertEquals(ClampedStepOutcome.MOVED, stepRight.outcome)
        assertTrue(stepRight.didMove)

        val rightAtEnd = stepClampedIndex(currentIndex = 3, itemCount = 4, delta = 1)
        assertEquals(3, rightAtEnd.nextIndex)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, rightAtEnd.outcome)
        assertFalse(rightAtEnd.didMove)

        val stepLeftFromEnd = stepClampedIndex(currentIndex = 3, itemCount = 4, delta = -1)
        assertEquals(2, stepLeftFromEnd.nextIndex)
        assertEquals(ClampedStepOutcome.MOVED, stepLeftFromEnd.outcome)
    }

    @Test
    fun bumpersAndTriggers_stepOncePerPressWithoutAutoRepeat() {
        assertFalse(GamepadAction.PREV_SECTION.allowsKeyRepeat)
        assertFalse(GamepadAction.NEXT_SECTION.allowsKeyRepeat)
        assertFalse(GamepadAction.PREV_PLATFORM.allowsKeyRepeat)
        assertFalse(GamepadAction.NEXT_PLATFORM.allowsKeyRepeat)

        // Directional D-pad movement retains auto-repeat
        assertTrue(GamepadAction.LEFT.allowsKeyRepeat)
        assertTrue(GamepadAction.RIGHT.allowsKeyRepeat)
        assertTrue(GamepadAction.UP.allowsKeyRepeat)
        assertTrue(GamepadAction.DOWN.allowsKeyRepeat)
    }

    @Test
    fun ltRtSectionStepping_clampsAtLocalLibraryAndSettings() {
        val coordinator = DualScreenCoordinator()
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, coordinator.cycleSection(-1))
        assertEquals(FrontendSection.LOCAL_LIBRARY, coordinator.state.value.activeSection)

        assertEquals(ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.ROMM_SERVER, coordinator.state.value.activeSection)
        assertEquals(ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.RETRO_ACHIEVEMENTS, coordinator.state.value.activeSection)
        assertEquals(ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.DOWNLOADS, coordinator.state.value.activeSection)
        assertEquals(ClampedStepOutcome.MOVED, coordinator.cycleSection(1))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)

        assertEquals(ClampedStepOutcome.AT_BOUNDARY, coordinator.cycleSection(1))
        assertEquals(FrontendSection.SETTINGS, coordinator.state.value.activeSection)

        assertEquals(ClampedStepOutcome.MOVED, coordinator.cycleSection(-1))
        assertEquals(FrontendSection.DOWNLOADS, coordinator.state.value.activeSection)
    }

    @Test
    fun consoleAndRommBrandFilters_clampAtAllSystemsAndLastBrand() {
        val coordinator = DualScreenCoordinator()
        val filters = listOf(
            ConsoleBrandTier.QUICK_VIEWS.id,
            ConsoleBrandTier.NINTENDO.id,
            ConsoleBrandTier.SEGA.id
        )

        val atStart = coordinator.stepConsoleBrandFilterClamped(filters, -1)
        assertNull(atStart.first)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, atStart.second)

        val step1 = coordinator.stepConsoleBrandFilterClamped(filters, 1)
        assertEquals(ConsoleBrandTier.QUICK_VIEWS.id, step1.first)
        assertEquals(ClampedStepOutcome.MOVED, step1.second)

        val step2 = coordinator.stepConsoleBrandFilterClamped(filters, 1)
        assertEquals(ConsoleBrandTier.NINTENDO.id, step2.first)
        assertEquals(ClampedStepOutcome.MOVED, step2.second)

        val step3 = coordinator.stepConsoleBrandFilterClamped(filters, 1)
        assertEquals(ConsoleBrandTier.SEGA.id, step3.first)
        assertEquals(ClampedStepOutcome.MOVED, step3.second)

        val atEnd = coordinator.stepConsoleBrandFilterClamped(filters, 1)
        assertEquals(ConsoleBrandTier.SEGA.id, atEnd.first)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, atEnd.second)

        val rommAtStart = coordinator.stepRommBrandFilterClamped(filters, -1)
        assertNull(rommAtStart.first)
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, rommAtStart.second)
    }

    @Test
    fun rommLoginAuthMode_clampsBetweenCredentialsAndApiTokenAndAdjustsFormRowCount() {
        val coordinator = DualScreenCoordinator()
        coordinator.setRommLoginItemCount(5)
        coordinator.moveRommLoginFocus(delta = 4, itemCount = 5) // Connect row on Credentials (5 items: 0..4)

        val leftAtCredentials = coordinator.stepRommLoginAuthModeClamped(
            fallbackInitial = RommAuthMode.CREDENTIALS,
            delta = -1
        )
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, leftAtCredentials)

        val toToken = coordinator.stepRommLoginAuthModeClamped(
            fallbackInitial = RommAuthMode.CREDENTIALS,
            delta = 1
        )
        assertEquals(ClampedStepOutcome.MOVED, toToken)
        assertEquals(RommAuthMode.API_TOKEN, coordinator.state.value.rommLoginAuthModeOverride)
        assertEquals(4, coordinator.state.value.rommLoginItemCount)
        assertEquals(3, coordinator.state.value.rommLoginFocusIndex)

        val rightAtToken = coordinator.stepRommLoginAuthModeClamped(
            fallbackInitial = RommAuthMode.CREDENTIALS,
            delta = 1
        )
        assertEquals(ClampedStepOutcome.AT_BOUNDARY, rightAtToken)
        assertEquals(RommAuthMode.API_TOKEN, coordinator.state.value.rommLoginAuthModeOverride)

        val backToCredentials = coordinator.stepRommLoginAuthModeClamped(
            fallbackInitial = RommAuthMode.CREDENTIALS,
            delta = -1
        )
        assertEquals(ClampedStepOutcome.MOVED, backToCredentials)
        assertEquals(RommAuthMode.CREDENTIALS, coordinator.state.value.rommLoginAuthModeOverride)
        assertEquals(5, coordinator.state.value.rommLoginItemCount)
    }

    @Test
    fun pillEnumsAndLazyKeys_produceDistinctClampedSubpageOrders() {
        assertEquals(2, RaSubTab.entries.size)
        assertEquals(6, RaAchievementFilter.entries.size)
        assertEquals(3, DownloadsFilterTab.entries.size)

        val keys = listOf(
            LazyLayoutKeys.brandFilterPill("consoles", null),
            LazyLayoutKeys.brandFilterPill("consoles", "NINTENDO"),
            LazyLayoutKeys.brandFilterPill("romm", null),
            LazyLayoutKeys.rommCollectionPill(1),
            LazyLayoutKeys.collectionPill(1L),
            LazyLayoutKeys.raAchievementFilterPill(RaAchievementFilter.ALL.name)
        )
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun boundaryBumpSoundAndFeedbackLatch_synthesizeNonSilentRiffPcmAndResetOnConsume() {
        ControllerFeedback.consumeBoundaryBump()
        assertFalse(ControllerFeedback.consumeBoundaryBump())

        ControllerFeedback.markBoundaryBump()
        assertTrue(ControllerFeedback.consumeBoundaryBump())
        assertFalse(ControllerFeedback.consumeBoundaryBump())

        val wav = PlayfulUiSoundSynthesizer.buildBoundaryBumpWav()
        assertNotNull(wav)
        assertTrue("Expected RIFF header + PCM body", wav.size > 44)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))

        var peakAbsSample = 0
        val pcmBuffer = ByteBuffer.wrap(wav, 44, wav.size - 44).order(ByteOrder.LITTLE_ENDIAN)
        while (pcmBuffer.remaining() >= 2) {
            val sample = kotlin.math.abs(pcmBuffer.short.toInt())
            if (sample > peakAbsSample) peakAbsSample = sample
        }
        assertTrue("Expected audible dull boundary bump waveform", peakAbsSample > 1500)
    }
}
