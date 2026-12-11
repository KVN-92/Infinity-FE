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

        // Crisp C / G upper-fifth pitch contour floating cleanly above F3–G4 Rhodes pads:
        // DOWN (G4 = 392.00 Hz) < LEFT (C5 = 523.25 Hz) < RIGHT (D5 = 587.33 Hz) < UP (E5 = 659.25 Hz)
        assertEquals(392.00f, downTone.frequencyHz, 0.05f)
        assertEquals(523.25f, leftTone.frequencyHz, 0.05f)
        assertEquals(587.33f, rightTone.frequencyHz, 0.05f)
        assertEquals(659.25f, upTone.frequencyHz, 0.05f)
        assertTrue(downTone.frequencyHz < leftTone.frequencyHz)
        assertTrue(leftTone.frequencyHz < rightTone.frequencyHz)
        assertTrue(rightTone.frequencyHz < upTone.frequencyHz)

        // Verify subtle 10% (0.90x) split-second music micro-dip on UI sound trigger + smooth recovery
        val duckDsp = WiiAmbientTrackDsp()
        duckDsp.setMasterVolume(0.70f)
        duckDsp.setScene(AmbientMusicScene.HOME_BROWSING)
        assertEquals(1.0f, duckDsp.currentUiDuckMultiplier, 0.001f)
        duckDsp.triggerUiMicroDuck()
        duckDsp.renderStereoFrames(ShortArray(1_500 * 2), 1_500)
        assertTrue(
            "UI micro-duck should dip music softly to ~90% (${duckDsp.currentUiDuckMultiplier})",
            duckDsp.currentUiDuckMultiplier in 0.895f..0.915f
        )
        duckDsp.renderStereoFrames(ShortArray(12_000 * 2), 12_000)
        assertTrue(
            "UI micro-duck should recover smoothly back to 100% (${duckDsp.currentUiDuckMultiplier})",
            duckDsp.currentUiDuckMultiplier > 0.995f
        )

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

    @Test
    fun catchyEighthNoteHooksRepeatRhythmicMotifAvoidRippleCollisionAndHitRubberMalletSweetSpot() {
        // 1. Setup Wizard 8-bar hook: strict even eighth-note grid, repeating double-tap + leap rhythm
        //    across Bars 1, 3, 5, wide catchy range (F4..G5 = 14 semitones), and clean F4 Bar-8 home landing
        val wizNotes = (0 until WiiAmbientTrackDsp.WIZARD_LOOP_SIXTEENTHS).map { WiiAmbientTrackDsp.wizardLeadMidiAt(it) }
        for (step in wizNotes.indices) {
            if (wizNotes[step] > 0) {
                assertEquals("Wizard hook must stay locked to even eighth-note grid ($step)", 0, step % 2)
            }
        }
        fun barRhythm(notes: List<Int>, bar: Int): List<Int> =
            (0 until 16).filter { notes[bar * 16 + it] > 0 }

        // Bars 1, 3, and 5 share the exact signature [0, 2, 4, 6, 10, 12] double-tap & leap rhythm!
        val wizHookRhythm = listOf(0, 2, 4, 6, 10, 12)
        assertEquals(wizHookRhythm, barRhythm(wizNotes, 0))
        assertEquals(wizHookRhythm, barRhythm(wizNotes, 2))
        assertEquals(wizHookRhythm, barRhythm(wizNotes, 4))
        val wizActivePitches = wizNotes.filter { it > 0 }
        assertTrue("Wizard hook should span at least an octave of catchy sparkle", (wizActivePitches.max() - wizActivePitches.min()) >= 12)
        assertEquals("Bar 8 Beat 1 must resolve home to F4 (MIDI 65)", 65, wizNotes[7 * 16])

        // Even breath bars (Bars 2, 4, 6, 8) place ripples on Beats 2-3 (steps 4, 8) and pickups on Beat 4 (12, 14) with zero collision
        for (evenBar in listOf(1, 3, 5, 7)) {
            for (s in 0 until 16) {
                if (WiiAmbientTrackDsp.wizardEvenBarRippleIndexAt(s) >= 0) {
                    assertEquals(0, s % 2)
                    assertEquals("Wizard breath ripple must never collide with lead pickup at bar ${evenBar + 1} step $s", 0, wizNotes[evenBar * 16 + s])
                }
            }
        }

        // 2. Home Menu 16-bar aquatic wave hook: strict even eighth-note grid, distinct [0, 2, 6, 10, 12]
        //    Maj7 wave syncopation across Bars 1, 3, 5, 13, contrasting Bar 9/11 bridge, and F4 resolutions
        val homeNotes = (0 until WiiAmbientTrackDsp.HOME_LOOP_SIXTEENTHS).map { WiiAmbientTrackDsp.homeLeadMidiAt(it) }
        for (step in homeNotes.indices) {
            if (homeNotes[step] > 0) {
                assertEquals("Home hook must stay locked to even eighth-note grid ($step)", 0, step % 2)
            }
        }
        val homeWaveRhythm = listOf(0, 2, 6, 10, 12)
        assertEquals(homeWaveRhythm, barRhythm(homeNotes, 0))
        assertEquals(homeWaveRhythm, barRhythm(homeNotes, 2))
        assertEquals(homeWaveRhythm, barRhythm(homeNotes, 4))
        assertEquals(homeWaveRhythm, barRhythm(homeNotes, 12))
        assertNotEquals("Home wave rhythm must be distinct from Wizard double-tap rhythm", wizHookRhythm, homeWaveRhythm)
        assertNotEquals("Section-B bridge (Bar 9) should introduce a contrasting rhythmic contour", homeWaveRhythm, barRhythm(homeNotes, 8))
        val homeActivePitches = homeNotes.filter { it > 0 }
        assertTrue("Home aquatic hook should span >= 12 semitones up to G5 crest", (homeActivePitches.max() - homeActivePitches.min()) >= 12)
        assertEquals(65, homeNotes[7 * 16])
        assertEquals(65, homeNotes[15 * 16])

        for (evenBar in listOf(1, 3, 5, 7, 9, 11, 13, 15)) {
            for (s in 0 until 16) {
                if (WiiAmbientTrackDsp.homeEvenBarRippleIndexAt(s) >= 0) {
                    assertEquals(0, s % 2)
                    assertEquals("Home water-drop wave must never collide with vibraphone note at bar ${evenBar + 1} step $s", 0, homeNotes[evenBar * 16 + s])
                }
            }
        }

        // 3. Expressive forward dynamics: syncopated &-of-2 leap/crest accented above pickups
        assertTrue(WiiAmbientTrackDsp.wizardLeadVelocityAt(6) > WiiAmbientTrackDsp.wizardLeadVelocityAt(16 + 12) + 0.20f)
        assertTrue(WiiAmbientTrackDsp.homeLeadVelocityAt(6) > WiiAmbientTrackDsp.homeLeadVelocityAt(16 + 12) + 0.20f)

        // 4. Medium-soft rubber-mallet onset sweet spot:
        //    - Smooth zero-click start in first 1.5ms (frames 0..66 < 25% of full body peak)
        //    - Crisp, immediate articulation within 12ms (frames 0..529 reaches > 70% of full body peak!)
        for (isHomeLead in listOf(false, true)) {
            val env = WiiAmbientTrackDsp.previewIsolatedLeadEnvelope(isHomeAquaticLead = isHomeLead)
            val fullPeak = env.maxOf { abs(it) }
            val first1p5MsPeak = (0 until 66).maxOf { abs(env[it]) }
            val within12MsPeak = (0 until 530).maxOf { abs(env[it]) }
            assertTrue("Lead body should stand out clearly ($fullPeak)", fullPeak > 0.55f)
            assertTrue(
                "First 1.5ms ($first1p5MsPeak) must avoid harsh click (< 25% of $fullPeak)",
                first1p5MsPeak < fullPeak * 0.25f
            )
            assertTrue(
                "Rubber-mallet tap must articulate crisply (> 70% of $fullPeak) within 12ms (got $within12MsPeak)",
                within12MsPeak > fullPeak * 0.70f
            )
        }
    }
}
