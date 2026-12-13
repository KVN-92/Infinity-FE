package com.infinityfe.app

import android.view.KeyEvent
import com.infinityfe.app.audio.AmbientMusicScene
import com.infinityfe.app.audio.WiiAmbientTrackDsp
import com.infinityfe.app.data.prefs.KidAgeRatingTier
import com.infinityfe.app.data.prefs.KidRatingAutoFillEngine
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.downloads.resolveCompletedRomDeleteTargets
import com.infinityfe.app.ui.components.summarizeDownloadSpeeds
import com.infinityfe.app.ui.components.summarizeScrapeRates
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.SharedTriggerDebounceGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ReleasePolishAndTriggerTelemetryTest {

    @Test
    fun sharedTriggerDebounceGate_triggersAt65PercentAndRequiresReleaseBelow15PercentAnd400msCooldown() {
        val gate = SharedTriggerDebounceGate()

        // Below 65% does not trigger
        assertNull(gate.onAnalogAxes(leftTrigger = 0.64f, rightTrigger = 0f, nowMs = 1_000L))

        // Crossing 65% fires exactly once
        assertEquals(
            GamepadAction.PREV_SECTION,
            gate.onAnalogAxes(leftTrigger = 0.65f, rightTrigger = 0f, nowMs = 1_020L)
        )

        // Duplicate digital L2 click immediately after analog pull is locked out
        assertFalse(
            gate.onDigitalTriggerDown(
                action = GamepadAction.PREV_SECTION,
                repeatCount = 0,
                nowMs = 1_040L
            )
        )

        // Holding at 0.30f (above 15% release threshold) keeps latch armed even after 500ms
        assertNull(gate.onAnalogAxes(leftTrigger = 0.30f, rightTrigger = 0f, nowMs = 1_500L))
        assertNull(gate.onAnalogAxes(leftTrigger = 0.90f, rightTrigger = 0f, nowMs = 1_600L))

        // Analog drops to 0.10f, but digital L2 key is still held down -> stays latched
        assertNull(gate.onAnalogAxes(leftTrigger = 0.10f, rightTrigger = 0f, nowMs = 1_650L))
        assertNull(gate.onAnalogAxes(leftTrigger = 0.90f, rightTrigger = 0f, nowMs = 1_700L))

        // Digital L2 key released AND analog below 15% -> re-armed once cooldown expires
        gate.onDigitalTriggerUp(KeyEvent.KEYCODE_BUTTON_L2)
        assertNull(gate.onAnalogAxes(leftTrigger = 0.05f, rightTrigger = 0f, nowMs = 1_710L))

        // Cooldown (400ms since 1020ms = 1420ms) already passed, so pulling >= 65% fires again!
        assertEquals(
            GamepadAction.PREV_SECTION,
            gate.onAnalogAxes(leftTrigger = 0.80f, rightTrigger = 0f, nowMs = 1_750L)
        )

        // Fast release and re-pull within 400ms cooldown is blocked
        assertNull(gate.onAnalogAxes(leftTrigger = 0.0f, rightTrigger = 0f, nowMs = 1_800L))
        assertNull(gate.onAnalogAxes(leftTrigger = 0.95f, rightTrigger = 0f, nowMs = 2_000L))
        assertNull(gate.onAnalogAxes(leftTrigger = 0.0f, rightTrigger = 0f, nowMs = 2_100L))
        assertEquals(
            GamepadAction.PREV_SECTION,
            gate.onAnalogAxes(leftTrigger = 0.95f, rightTrigger = 0f, nowMs = 2_200L)
        )
    }

    @Test
    fun kidRatingAutoFillEngine_enforcesTiersAndSafeUnratedGenreOptIn() {
        // Early Childhood tier only accepts EC / PEGI 3
        assertTrue(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = "EC",
                genre = null,
                maxTier = KidAgeRatingTier.EARLY_CHILDHOOD,
                allowUnratedKidGenres = false
            )
        )
        assertFalse(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = "E",
                genre = "Platformer",
                maxTier = KidAgeRatingTier.EARLY_CHILDHOOD,
                allowUnratedKidGenres = true
            )
        )

        // Everyone tier accepts E & PEGI 7, rejects E10+ and M
        assertTrue(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = "PEGI 7",
                genre = null,
                maxTier = KidAgeRatingTier.EVERYONE,
                allowUnratedKidGenres = false
            )
        )
        assertFalse(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = "E10+",
                genre = "Platformer",
                maxTier = KidAgeRatingTier.EVERYONE,
                allowUnratedKidGenres = false
            )
        )
        assertFalse(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = "M",
                genre = "Action",
                maxTier = KidAgeRatingTier.TEEN,
                allowUnratedKidGenres = true
            )
        )

        // Unrated games stay hidden by default, match kid-friendly genres when enabled, and always reject horror/shooter
        assertFalse(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = null,
                genre = "Puzzle, Family",
                maxTier = KidAgeRatingTier.EVERYONE,
                allowUnratedKidGenres = false
            )
        )
        assertTrue(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = null,
                genre = "Puzzle, Family",
                maxTier = KidAgeRatingTier.EVERYONE,
                allowUnratedKidGenres = true
            )
        )
        assertFalse(
            KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = null,
                genre = "Survival Horror, Puzzle",
                maxTier = KidAgeRatingTier.TEEN,
                allowUnratedKidGenres = true
            )
        )
    }

    @Test
    fun kidLullabyDsp_runsAt72BpmWithGentleHeadroom() {
        assertEquals(72, WiiAmbientTrackDsp.KID_BPM)
        assertEquals(9_188, WiiAmbientTrackDsp.KID_FRAMES_PER_SIXTEENTH)

        val dsp = WiiAmbientTrackDsp()
        dsp.setScene(AmbientMusicScene.KID_TOYBOX_BROWSING)
        val buffer = ShortArray(4096 * 2)
        var peak = 0
        repeat(8) {
            dsp.renderStereoFrames(buffer, 4096)
            for (s in buffer) {
                val amp = abs(s.toInt())
                if (amp > peak) peak = amp
            }
        }
        assertTrue("Expected audible calm lullaby peak > 400, got $peak", peak > 400)
        assertTrue("Expected soft lullaby headroom <= 28000, got $peak", peak <= 28_000)
    }

    @Test
    fun companionTelemetrySummaries_computeCurrentPeakAndNonZeroAverage() {
        val dl = summarizeDownloadSpeeds(listOf(0L, 2_000_000L, 4_000_000L, 3_000_000L))
        assertEquals(3_000_000L, dl.currentBytesPerSec)
        assertEquals(4_000_000L, dl.peakBytesPerSec)
        assertEquals(3_000_000L, dl.averageActiveBytesPerSec)

        val scrape = summarizeScrapeRates(listOf(0, 12, 24, 18))
        assertEquals(18, scrape.currentItemsPerMin)
        assertEquals(24, scrape.peakItemsPerMin)
        assertEquals(18, scrape.averageItemsPerMin)
    }

    @Test
    fun settingsGridFocus_asymmetricChildHubJumpsAcrossRows_whileSymmetricClamps() {
        val coordinator = DualScreenCoordinator()
        // Simulate Child Hub: Row 0 = 4 top pills (0..3), Left col 0 = rows 1..4 (indices 4..7), Right col 1 = row 1 (index 8)
        val childHubPositions = mapOf(
            0 to (0 to 0),
            1 to (0 to 1),
            2 to (0 to 2),
            3 to (0 to 3),
            4 to (1 to 0),
            5 to (2 to 0),
            6 to (3 to 0),
            7 to (4 to 0),
            8 to (1 to 1)
        )
        coordinator.setSettingsDetailItemCount(9)
        coordinator.setSettingsGridPositions(childHubPositions, allowCrossRowColumnJump = true)
        coordinator.focusSettingsDetailItem(7) // Bottom left control at (4, 0)

        // Pressing Right from (4, 0) jumps to Right pane's Reset Stats at (1, 1)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 2)
        assertEquals(8, coordinator.state.value.focusedSettingsItemIndex)

        // Pressing Left from (1, 1) returns cleanly to (1, 0) (index 4)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = -1, columns = 2)
        assertEquals(4, coordinator.state.value.focusedSettingsItemIndex)

        // Now switch to symmetric 2-column Settings where item 2 sits unpaired at (1, 0)
        val symmetricPositions = mapOf(
            0 to (0 to 0),
            1 to (0 to 1),
            2 to (1 to 0)
        )
        coordinator.setSettingsDetailItemCount(3)
        coordinator.setSettingsGridPositions(symmetricPositions, allowCrossRowColumnJump = false)
        coordinator.focusSettingsDetailItem(2)

        // Pressing Right on unpaired bottom-left item strictly clamps (stays on index 2)
        coordinator.moveSettingsGridFocus(deltaRow = 0, deltaCol = 1, columns = 2)
        assertEquals(2, coordinator.state.value.focusedSettingsItemIndex)
    }

    @Test
    fun completedRomDeleteTargets_partitionsPosixAndSafContentUris() {
        val safOnly = resolveCompletedRomDeleteTargets(
            destinationPath = "content://com.android.externalstorage.documents/document/primary%3AROMs%2Fgba%2Fgame.gba",
            linkedRomPath = null,
            linkedRomUri = "content://com.android.externalstorage.documents/document/primary%3AROMs%2Fgba%2Fgame.gba"
        )
        assertTrue(safOnly.posixPaths.isEmpty())
        assertEquals(1, safOnly.safUris.size)

        val mixed = resolveCompletedRomDeleteTargets(
            destinationPath = "/storage/emulated/0/ROMs/snes/chrono.sfc",
            linkedRomPath = "/storage/emulated/0/ROMs/snes/chrono.sfc",
            linkedRomUri = "content://com.android.externalstorage.documents/document/1234-5678%3AROMs%2Fsnes%2Fchrono.sfc"
        )
        assertEquals(setOf("/storage/emulated/0/ROMs/snes/chrono.sfc"), mixed.posixPaths)
        assertEquals(
            setOf("content://com.android.externalstorage.documents/document/1234-5678%3AROMs%2Fsnes%2Fchrono.sfc"),
            mixed.safUris
        )
    }
}

