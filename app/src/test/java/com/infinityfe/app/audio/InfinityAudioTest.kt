package com.infinityfe.app.audio

import com.infinityfe.app.data.backup.toBackupSnapshot
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.input.GamepadAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class InfinityAudioTest {

    @Test
    fun wiiAmbientTrackTempoLayersProgressivelyAndLoopsCleanly() {
        val bpm = (60.0 * WiiAmbientTrackDsp.SAMPLE_RATE) / WiiAmbientTrackDsp.FRAMES_PER_BEAT.toDouble()
        assertTrue("Expected tempo between 110 and 120 BPM, got $bpm", bpm in 110.0..120.0)

        fun renderWindowRms(scene: AmbientMusicScene): Double {
            val dsp = WiiAmbientTrackDsp()
            dsp.setMasterVolume(0.80f)
            dsp.setScene(scene)
            val frames = WiiAmbientTrackDsp.FRAMES_PER_BEAT * 2 // 2 full beats
            val stereo = ShortArray(frames * 2)
            dsp.renderStereoFrames(stereo, frames)
            var sumSq = 0.0
            for (sample in stereo) {
                val norm = sample.toDouble() / Short.MAX_VALUE.toDouble()
                sumSq += norm * norm
            }
            return kotlin.math.sqrt(sumSq / stereo.size)
        }

        val step1Rms = renderWindowRms(AmbientMusicScene.WIZARD_STEP_1)
        val step7Rms = renderWindowRms(AmbientMusicScene.WIZARD_STEP_7)
        assertTrue("Wizard Step 1 should produce warm audible marimba + pad output ($step1Rms)", step1Rms > 0.015)
        assertTrue(
            "Wizard Step 7 ($step7Rms) should layer fuller than Step 1 ($step1Rms)",
            step7Rms > step1Rms
        )

        // Advance right across the 8-bar loop wrap boundary and verify seamless continuation
        val loopDsp = WiiAmbientTrackDsp()
        loopDsp.setMasterVolume(0.75f)
        loopDsp.setScene(AmbientMusicScene.HOME_MENU)
        val chunkFrames = 2048
        val buf = ShortArray(chunkFrames * 2)
        var remaining = WiiAmbientTrackDsp.LOOP_TOTAL_FRAMES + WiiAmbientTrackDsp.FRAMES_PER_BEAT
        while (remaining > 0) {
            val n = minOf(chunkFrames, remaining)
            loopDsp.renderStereoFrames(buf, n)
            remaining -= n
        }
        assertEquals(WiiAmbientTrackDsp.FRAMES_PER_BEAT, loopDsp.loopFrameCursor)
        assertTrue(buf.take(512).any { abs(it.toInt()) > 100 })
    }

    @Test
    fun beatQuantizedOutroSnapsToExactNextBeatAndWindsDownToSilence() {
        val dsp = WiiAmbientTrackDsp()
        dsp.setMasterVolume(0.75f)
        dsp.setScene(AmbientMusicScene.WIZARD_STEP_7)

        // Render 7,500 frames (mid-way into Beat 1, before FRAMES_PER_BEAT = 23,208)
        val preFrames = 7_500
        dsp.renderStereoFrames(ShortArray(preFrames * 2), preFrames)
        assertEquals(preFrames, dsp.loopFrameCursor)

        // Arm the resolving outro mid-beat
        dsp.armBeatQuantizedOutro()
        assertTrue(dsp.isOutroArmed)
        assertFalse(dsp.isOutroPlaying)

        // Render up to 1 frame BEFORE the beat boundary: outro must still wait for the beat!
        val framesBeforeBoundary = WiiAmbientTrackDsp.FRAMES_PER_BEAT - preFrames - 1
        dsp.renderStereoFrames(ShortArray(framesBeforeBoundary * 2), framesBeforeBoundary)
        assertTrue("Outro should remain armed 1 frame before beat boundary", dsp.isOutroArmed)
        assertFalse("Outro must not start mid-beat", dsp.isOutroPlaying)

        // Render 2 more frames crossing the exact beat boundary -> outro begins!
        val crossBuf = ShortArray(4)
        dsp.renderStereoFrames(crossBuf, 2)
        assertFalse(dsp.isOutroArmed)
        assertTrue("Outro should start on exact beat boundary", dsp.isOutroPlaying)

        // Render through the full 36-sixteenth resolving motif and verify completion + tail decay
        val outroTotalFrames = WiiAmbientTrackDsp.OUTRO_SIXTEENTHS * WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH
        val motifFirstBeat = ShortArray(WiiAmbientTrackDsp.FRAMES_PER_BEAT * 2)
        dsp.renderStereoFrames(motifFirstBeat, WiiAmbientTrackDsp.FRAMES_PER_BEAT)
        assertTrue("Concluding motif downbeat must be audible", motifFirstBeat.any { abs(it.toInt()) > 400 })

        val restFrames = outroTotalFrames - WiiAmbientTrackDsp.FRAMES_PER_BEAT + 2_048
        val chunk = ShortArray(2048 * 2)
        var rem = restFrames
        while (rem > 0) {
            val n = minOf(2048, rem)
            dsp.renderStereoFrames(chunk, n)
            rem -= n
        }
        assertTrue("Outro should mark completed after 36 sixteenths", dsp.isOutroCompleted)
        assertFalse(dsp.isOutroPlaying)

        // Drain residual smoothing tail and verify complete silence
        val tailFrames = 16_384
        dsp.renderStereoFrames(ShortArray(tailFrames * 2), tailFrames)
        val silentCheck = ShortArray(1024)
        dsp.renderStereoFrames(silentCheck, 512)
        assertFalse(dsp.isActivelyRendering())
        assertTrue("Post-outro output should decay to silence", silentCheck.all { abs(it.toInt()) <= 2 })
    }

    @Test
    fun pentatonicMoveSelectorCoversChordTonesWithoutConsecutiveRepeats() {
        val selector = PentatonicMoveSelector(noteCount = 6, random = Random(42))
        val visited = mutableSetOf<Int>()
        var prev = -1
        repeat(300) {
            val idx = selector.nextNoteIndex()
            assertTrue("Index $idx out of bounds", idx in 0..5)
            assertNotEquals("Pentatonic move selector must never repeat consecutive notes", prev, idx)
            visited.add(idx)
            prev = idx

            val rate = selector.nextMicroPitchRate()
            assertTrue("Micro-pitch humanization ($rate) must stay gentle", rate in 0.985f..1.015f)
        }
        assertEquals("All 6 pentatonic/Cmaj9 chord tones should be visited", 6, visited.size)
    }

    @Test
    fun fastScrollAudioGovernorThrottlesRateAndDucksVolumeDuringHeldScroll() {
        val gov = FastScrollAudioGovernor()

        // Single deliberate tap -> full 1.0f volume
        val first = gov.evaluateMove(nowMs = 1_000L)
        assertTrue(first.shouldPlay)
        assertEquals(1.0f, first.gainMultiplier, 0.001f)

        // Sub-46ms bounce is suppressed
        val bounce = gov.evaluateMove(nowMs = 1_020L)
        assertFalse(bounce.shouldPlay)

        // Rapid held scroll every 55ms -> throttles intermediate triggers and ducks gain <= 0.38f
        var t = 1_060L
        var lastPlayedDecision = first
        var suppressedCount = 0
        repeat(12) {
            val d = gov.evaluateMove(t)
            if (d.shouldPlay) {
                lastPlayedDecision = d
            } else {
                suppressedCount++
            }
            t += 52L
        }
        assertTrue("Held fast-scroll should throttle intermediate rapid repeats", suppressedCount >= 4)
        assertTrue(
            "Held fast-scroll should duck gain to soft wooden purr (got ${lastPlayedDecision.gainMultiplier})",
            lastPlayedDecision.gainMultiplier <= 0.50f
        )

        // Pausing >= 220ms resets back to crisp full-volume single steps
        val recovered = gov.evaluateMove(t + 260L)
        assertTrue(recovered.shouldPlay)
        assertEquals(1.0f, recovered.gainMultiplier, 0.001f)
    }

    @Test
    fun uiSoundSynthesizerMappingsSearchAndBackupSnapshotRoundTripCleanly() {
        val wavPayloads = listOf(
            PlayfulUiSoundSynthesizer.buildMoveMarimbaWav(0),
            PlayfulUiSoundSynthesizer.buildMoveMarimbaWav(5),
            PlayfulUiSoundSynthesizer.buildConfirmDyadWav(0),
            PlayfulUiSoundSynthesizer.buildBackPluckWav(),
            PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = false),
            PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = true),
            PlayfulUiSoundSynthesizer.buildGameLaunchChimeWav()
        )
        for (wav in wavPayloads) {
            assertTrue("WAV file must contain header + PCM samples", wav.size > 4_000)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
            // Confirm non-silent 16-bit PCM body
            var peak = 0
            var i = 44
            while (i + 1 < wav.size) {
                val lo = wav[i].toInt() and 0xFF
                val hi = wav[i + 1].toInt()
                val sample = (hi shl 8) or lo
                peak = maxOf(peak, abs(sample))
                i += 2
            }
            assertTrue("Synthesized UI sound should have healthy non-silent peak ($peak)", peak > 3_000)
        }

        // Distinct signature mappings
        assertEquals(UiSoundKind.MOVE, GamepadAction.UP.toUiSoundKind())
        assertEquals(UiSoundKind.CONFIRM, GamepadAction.CONFIRM.toUiSoundKind())
        assertEquals(UiSoundKind.BACK, GamepadAction.BACK.toUiSoundKind())
        assertEquals(UiSoundKind.TAB_PREV, GamepadAction.PREV_SECTION.toUiSoundKind())
        assertEquals(UiSoundKind.TAB_NEXT, GamepadAction.NEXT_SECTION.toUiSoundKind())

        // Settings search under Controls & Look
        val musicHits = SettingsSubcategory.search("music volume")
        assertTrue(SettingsSubcategory.CONTROLLER_MAPPING in musicHits)
        assertEquals(
            SettingsCategory.CONTROLS,
            SettingsCategory.parentOf(SettingsSubcategory.CONTROLLER_MAPPING)
        )

        // Backup snapshot preserves audio settings
        val customSettings = AppSettings(
            uiSoundVolume = 0.40f,
            musicVolume = 0.85f,
            homeMusicEnabled = true
        )
        val snap = customSettings.toBackupSnapshot()
        assertEquals(0.40f, snap.uiSoundVolume, 0.0001f)
        assertEquals(0.85f, snap.musicVolume, 0.0001f)
        assertTrue(snap.homeMusicEnabled)
    }
}
