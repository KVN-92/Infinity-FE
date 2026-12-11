package com.infinityfe.app.audio

import com.infinityfe.app.data.backup.toBackupSnapshot
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.DEFAULT_HOME_MUSIC_ENABLED
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_UI_SOUND_VOLUME
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.input.GamepadAction
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class InfinityAudioTest {

    @Test
    fun dual87BpmFMajorTracksLayerProgressivelyDifferMelodicallyAndSoftenInSettings() {
        val bpm = (60.0 * WiiAmbientTrackDsp.SAMPLE_RATE) / WiiAmbientTrackDsp.FRAMES_PER_BEAT.toDouble()
        assertTrue("Expected relaxed 87 BPM tempo, got $bpm", bpm in 86.8..87.2)
        assertEquals(0.45f, DEFAULT_MUSIC_VOLUME, 0.0001f)
        assertEquals(0.55f, DEFAULT_UI_SOUND_VOLUME, 0.0001f)
        assertTrue(DEFAULT_HOME_MUSIC_ENABLED)

        fun renderWindow(scene: AmbientMusicScene, beats: Int = 2): Pair<ShortArray, Double> {
            val dsp = WiiAmbientTrackDsp()
            dsp.setMasterVolume(0.75f)
            dsp.setScene(scene)
            val frames = WiiAmbientTrackDsp.FRAMES_PER_BEAT * beats
            val stereo = ShortArray(frames * 2)
            dsp.renderStereoFrames(stereo, frames)
            var sumSq = 0.0
            for (sample in stereo) {
                val norm = sample.toDouble() / Short.MAX_VALUE.toDouble()
                sumSq += norm * norm
            }
            return stereo to kotlin.math.sqrt(sumSq / stereo.size)
        }

        val (wizStep1Pcm, step1Rms) = renderWindow(AmbientMusicScene.WIZARD_STEP_1)
        val (_, step7Rms) = renderWindow(AmbientMusicScene.WIZARD_STEP_7)
        assertTrue("Wizard Step 1 should produce warm audible marimba + Rhodes output ($step1Rms)", step1Rms > 0.008)
        assertTrue("Calibrated gentler mix should stay soft and unclipped ($step7Rms)", step7Rms < 0.35)
        assertTrue(
            "Wizard Step 7 ($step7Rms) should layer fuller than Step 1 ($step1Rms)",
            step7Rms > step1Rms
        )

        // Verify Home Menu Lounge song is a distinct 16-bar composition from the 8-bar Setup Wizard song
        val (homeBrowsingPcm, homeBrowsingRms) = renderWindow(AmbientMusicScene.HOME_BROWSING)
        assertTrue("Home Menu lounge song should be warm and audible ($homeBrowsingRms)", homeBrowsingRms > 0.008)
        var maxSampleDiff = 0
        for (idx in wizStep1Pcm.indices) {
            maxSampleDiff = maxOf(maxSampleDiff, abs(wizStep1Pcm[idx] - homeBrowsingPcm[idx]))
        }
        assertTrue(
            "Home Menu 16-bar song must render a different melody/arrangement than Setup Wizard (maxDiff=$maxSampleDiff)",
            maxSampleDiff > 800
        )

        // Verify live softening into warm Rhodes pads inside Settings/modals preserves 16-bar transport continuity
        val homeDsp = WiiAmbientTrackDsp()
        homeDsp.setMasterVolume(0.75f)
        homeDsp.setScene(AmbientMusicScene.HOME_BROWSING)
        assertEquals(AmbientTrackKind.HOME_LOUNGE, homeDsp.activeTrack)
        val settleFrames = WiiAmbientTrackDsp.FRAMES_PER_BEAT * 2
        homeDsp.renderStereoFrames(ShortArray(settleFrames * 2), settleFrames)
        val cursorBeforeSettings = homeDsp.loopFrameCursor

        homeDsp.setScene(AmbientMusicScene.HOME_FOCUSED_PADS)
        assertEquals("Softening into Settings pads must not reset Home loop transport", cursorBeforeSettings, homeDsp.loopFrameCursor)

        val (_, focusedPadsRms) = renderWindow(AmbientMusicScene.HOME_FOCUSED_PADS, beats = 3)
        val (_, fullBrowsingRms) = renderWindow(AmbientMusicScene.HOME_BROWSING, beats = 3)
        assertTrue(
            "HOME_FOCUSED_PADS ($focusedPadsRms) should play softer than full HOME_BROWSING ($fullBrowsingRms)",
            focusedPadsRms < fullBrowsingRms
        )

        // Advance across the full 16-bar (256-sixteenth) Home loop wraparound boundary
        val wrapDsp = WiiAmbientTrackDsp()
        wrapDsp.setMasterVolume(0.65f)
        wrapDsp.setScene(AmbientMusicScene.HOME_BROWSING)
        val chunkFrames = 2048
        val buf = ShortArray(chunkFrames * 2)
        var remaining = WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES + WiiAmbientTrackDsp.FRAMES_PER_BEAT
        while (remaining > 0) {
            val n = minOf(chunkFrames, remaining)
            wrapDsp.renderStereoFrames(buf, n)
            remaining -= n
        }
        assertEquals(WiiAmbientTrackDsp.FRAMES_PER_BEAT, wrapDsp.loopFrameCursor)
    }

    @Test
    fun beatQuantizedOutroSnapsToNextBeatAndTransitionsViaBreathToHomeOrSilence() {
        // Case A: Home Music OFF -> Wizard outro decays cleanly to zero-CPU silence
        val dspSilent = WiiAmbientTrackDsp()
        dspSilent.setMasterVolume(0.70f)
        dspSilent.setScene(AmbientMusicScene.WIZARD_STEP_7)

        val preFrames = 9_000
        dspSilent.renderStereoFrames(ShortArray(preFrames * 2), preFrames)
        dspSilent.armBeatQuantizedOutro(nextSceneAfterBreath = AmbientMusicScene.SILENT)
        assertTrue(dspSilent.isOutroArmed)
        assertFalse(dspSilent.isOutroPlaying)

        val framesBeforeBoundary = WiiAmbientTrackDsp.FRAMES_PER_BEAT - preFrames - 1
        dspSilent.renderStereoFrames(ShortArray(framesBeforeBoundary * 2), framesBeforeBoundary)
        assertTrue("Outro should wait until exact 87 BPM beat boundary", dspSilent.isOutroArmed)

        dspSilent.renderStereoFrames(ShortArray(4), 2)
        assertFalse(dspSilent.isOutroArmed)
        assertTrue("Outro should start on exact beat boundary", dspSilent.isOutroPlaying)

        val outroFrames = WiiAmbientTrackDsp.OUTRO_SIXTEENTHS * WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH + 2_048
        val chunk = ShortArray(2048 * 2)
        var rem = outroFrames
        while (rem > 0) {
            val n = minOf(2048, rem)
            dspSilent.renderStereoFrames(chunk, n)
            rem -= n
        }
        assertTrue(dspSilent.isOutroCompleted)
        dspSilent.renderStereoFrames(ShortArray(20_000 * 2), 20_000)
        assertFalse(dspSilent.isActivelyRendering())

        // Case B: Home Music ON -> Wizard outro -> 0.75s breath -> smooth Bar-1 fade-in of 16-bar Home song
        val dspHome = WiiAmbientTrackDsp()
        dspHome.setMasterVolume(0.70f)
        dspHome.setScene(AmbientMusicScene.WIZARD_STEP_7)
        dspHome.renderStereoFrames(ShortArray(WiiAmbientTrackDsp.FRAMES_PER_BEAT * 2), WiiAmbientTrackDsp.FRAMES_PER_BEAT)
        dspHome.armBeatQuantizedOutro(nextSceneAfterBreath = AmbientMusicScene.HOME_BROWSING)

        // Cross beat boundary (cursor is already at exact beat multiple -> starts immediately on next frame)
        dspHome.renderStereoFrames(ShortArray(4), 2)
        assertTrue(dspHome.isOutroPlaying)

        // Advance right to the end of the 32-sixteenth outro -> enters 0.75s breath gate!
        var toOutroEnd = WiiAmbientTrackDsp.OUTRO_SIXTEENTHS * WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH
        while (toOutroEnd > 0) {
            val n = minOf(2048, toOutroEnd)
            dspHome.renderStereoFrames(chunk, n)
            toOutroEnd -= n
        }
        assertFalse(dspHome.isOutroPlaying)
        assertTrue("Expected 0.75s post-outro breath before Home song fade-in", dspHome.isPostOutroBreath)

        // Advance across the 0.75s breath window + 1 beat into the Home Menu song
        var breathAndFade = WiiAmbientTrackDsp.POST_OUTRO_BREATH_FRAMES + WiiAmbientTrackDsp.FRAMES_PER_BEAT
        while (breathAndFade > 0) {
            val n = minOf(2048, breathAndFade)
            dspHome.renderStereoFrames(chunk, n)
            breathAndFade -= n
        }
        assertFalse(dspHome.isPostOutroBreath)
        assertEquals(AmbientTrackKind.HOME_LOUNGE, dspHome.activeTrack)
        assertTrue("Home Menu song should be fading in audibly after breath", chunk.any { abs(it.toInt()) > 200 })
    }

    @Test
    fun directionalMoveTonesAreDistinctSpatiallyOrderedAndDeterministic() {
        // Each cardinal direction maps to its own signature UiSoundKind
        assertEquals(UiSoundKind.MOVE_UP, GamepadAction.UP.toUiSoundKind())
        assertEquals(UiSoundKind.MOVE_RIGHT, GamepadAction.RIGHT.toUiSoundKind())
        assertEquals(UiSoundKind.MOVE_LEFT, GamepadAction.LEFT.toUiSoundKind())
        assertEquals(UiSoundKind.MOVE_DOWN, GamepadAction.DOWN.toUiSoundKind())

        val downTone = MoveDirectionTone.forSoundKind(UiSoundKind.MOVE_DOWN)
        val leftTone = MoveDirectionTone.forSoundKind(UiSoundKind.MOVE_LEFT)
        val rightTone = MoveDirectionTone.forSoundKind(UiSoundKind.MOVE_RIGHT)
        val upTone = MoveDirectionTone.forSoundKind(UiSoundKind.MOVE_UP)

        // Spatial mellow mid-range pitch contour: DOWN (C4) < LEFT (F4) < RIGHT (G4) < UP (A4 <= 440 Hz)
        assertTrue(downTone.frequencyHz < leftTone.frequencyHz)
        assertTrue(leftTone.frequencyHz < rightTone.frequencyHz)
        assertTrue(rightTone.frequencyHz < upTone.frequencyHz)
        assertTrue("All directional tones must stay in mellow mid-range (<= 440 Hz)", upTone.frequencyHz <= 440.5f)

        // 100% deterministic waveform generation (building twice produces byte-for-byte identical WAVs)
        assertArrayEquals(
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.UP),
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.UP)
        )
        assertArrayEquals(
            PlayfulUiSoundSynthesizer.buildConfirmDyadWav(),
            PlayfulUiSoundSynthesizer.buildConfirmDyadWav()
        )
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.UP).toList(),
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.DOWN).toList()
        )
    }

    @Test
    fun fastScrollGovernorDucksVolumeWithoutShiftingPitchAndUiStateDetectsOverlaySoftening() {
        val gov = FastScrollAudioGovernor()
        val first = gov.evaluateMove(nowMs = 1_000L)
        assertTrue(first.shouldPlay)
        assertEquals(1.0f, first.gainMultiplier, 0.001f)
        assertEquals(1.0f, first.rateMultiplier, 0.0001f)

        var t = 1_060L
        var lastPlayed = first
        var suppressed = 0
        repeat(12) {
            val d = gov.evaluateMove(t)
            if (d.shouldPlay) {
                lastPlayed = d
                assertEquals("Held fast-scroll must never shift pitch rate", 1.0f, d.rateMultiplier, 0.0001f)
            } else {
                suppressed++
            }
            t += 52L
        }
        assertTrue(suppressed >= 4)
        assertTrue(lastPlayed.gainMultiplier <= 0.50f)

        // Verify Settings and modal states trigger warm pad softening
        assertFalse(DualScreenUiState(activeSection = FrontendSection.LOCAL_LIBRARY).shouldSoftenHomeMusicToWarmPads())
        assertTrue(DualScreenUiState(activeSection = FrontendSection.SETTINGS).shouldSoftenHomeMusicToWarmPads())
        assertTrue(DualScreenUiState(detailModalGameId = 7L).shouldSoftenHomeMusicToWarmPads())
        assertTrue(DualScreenUiState(isAppDrawerOpen = true).shouldSoftenHomeMusicToWarmPads())

        // Verify all WAV payloads are well-formed and calibrated to gentler non-silent peak levels
        val wavs = listOf(
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.DOWN),
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.LEFT),
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.RIGHT),
            PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(MoveDirectionTone.UP),
            PlayfulUiSoundSynthesizer.buildConfirmDyadWav(),
            PlayfulUiSoundSynthesizer.buildBackPluckWav(),
            PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = false),
            PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = true),
            PlayfulUiSoundSynthesizer.buildGameLaunchChimeWav()
        )
        for (wav in wavs) {
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            var peak = 0
            var i = 44
            while (i + 1 < wav.size) {
                val lo = wav[i].toInt() and 0xFF
                val hi = wav[i + 1].toInt()
                val sample = (hi shl 8) or lo
                peak = maxOf(peak, abs(sample))
                i += 2
            }
            assertTrue("Expected audible yet gentler peak ($peak)", peak in 1_800..22_000)
        }

        // Settings search & Backup round-trip
        assertTrue(SettingsSubcategory.CONTROLLER_MAPPING in SettingsSubcategory.search("music volume"))
        assertEquals(SettingsCategory.CONTROLS, SettingsCategory.parentOf(SettingsSubcategory.CONTROLLER_MAPPING))

        val snap = AppSettings().toBackupSnapshot()
        assertEquals(0.55f, snap.uiSoundVolume, 0.0001f)
        assertEquals(0.45f, snap.musicVolume, 0.0001f)
        assertTrue(snap.homeMusicEnabled)
    }
}
