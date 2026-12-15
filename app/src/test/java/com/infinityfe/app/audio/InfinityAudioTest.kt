package com.infinityfe.app.audio

import com.infinityfe.app.data.backup.toBackupSnapshot
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_UI_SOUND_VOLUME
import com.infinityfe.app.data.prefs.UiSoundProfile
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
        assertEquals(0.36f, DEFAULT_UI_SOUND_VOLUME, 0.0001f)
        assertEquals(UiSoundProfile.SUBTLE_TICK, AppSettings().uiSoundProfile)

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

        val preFrames = 3_000
        dspSilent.renderStereoFrames(ShortArray(preFrames * 2), preFrames)
        dspSilent.armBeatQuantizedOutro(nextSceneAfterBreath = AmbientMusicScene.SILENT)
        assertTrue(dspSilent.isOutroArmed)
        assertFalse(dspSilent.isOutroPlaying)

        val framesBeforeBoundary = WiiAmbientTrackDsp.OUTRO_QUANTIZE_FRAMES - preFrames - 1
        dspSilent.renderStereoFrames(ShortArray(framesBeforeBoundary * 2), framesBeforeBoundary)
        assertTrue("Outro should wait until the very next 16th-note pulse", dspSilent.isOutroArmed)

        dspSilent.renderStereoFrames(ShortArray(4), 2)
        assertFalse(dspSilent.isOutroArmed)
        assertTrue("Outro should start almost immediately on the exact 16th-note pulse", dspSilent.isOutroPlaying)

        val observedOutroTimbres = mutableSetOf<WiiAmbientTrackDsp.VoiceTimbre>()
        val outroFrames = WiiAmbientTrackDsp.OUTRO_SIXTEENTHS * WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH + 2_048
        val chunk = ShortArray(2048 * 2)
        var rem = outroFrames
        while (rem > 0) {
            val n = minOf(2048, rem)
            dspSilent.renderStereoFrames(chunk, n)
            observedOutroTimbres += dspSilent.activeVoiceTimbresSnapshot()
            rem -= n
        }
        assertTrue(
            "Celebration outro must include rising cheerful felt-marimba fanfare",
            WiiAmbientTrackDsp.VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA in observedOutroTimbres
        )
        assertTrue(
            "Celebration outro must include warm celebratory chime shimmer over Fmaj9",
            WiiAmbientTrackDsp.VoiceTimbre.CELEBRATION_CHIME_SHIMMER in observedOutroTimbres
        )
        assertTrue(dspSilent.isOutroCompleted)
        dspSilent.renderStereoFrames(ShortArray(20_000 * 2), 20_000)
        assertFalse(dspSilent.isActivelyRendering())

        // Case B: Home Music ON -> Wizard outro -> 0.75s breath -> smooth Bar-1 fade-in of 16-bar Home song
        val dspHome = WiiAmbientTrackDsp()
        dspHome.setMasterVolume(0.70f)
        dspHome.setScene(AmbientMusicScene.WIZARD_STEP_7)
        dspHome.renderStereoFrames(ShortArray(WiiAmbientTrackDsp.FRAMES_PER_BEAT * 2), WiiAmbientTrackDsp.FRAMES_PER_BEAT)
        dspHome.armBeatQuantizedOutro(nextSceneAfterBreath = AmbientMusicScene.HOME_BROWSING)

        // Cross 16th-note boundary (cursor is at exact beat/16th multiple -> starts immediately on next frame)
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

        // Verify SteamOS Matte profile WAV payloads are crisp, deterministic, and distinct from Warm Marimba
        val matteWavs = listOf(
            PlayfulUiSoundSynthesizer.buildSteamMatteDirectionalTickWav(MoveDirectionTone.DOWN),
            PlayfulUiSoundSynthesizer.buildSteamMatteDirectionalTickWav(MoveDirectionTone.LEFT),
            PlayfulUiSoundSynthesizer.buildSteamMatteDirectionalTickWav(MoveDirectionTone.RIGHT),
            PlayfulUiSoundSynthesizer.buildSteamMatteDirectionalTickWav(MoveDirectionTone.UP),
            PlayfulUiSoundSynthesizer.buildSteamMatteConfirmWav(),
            PlayfulUiSoundSynthesizer.buildSteamMatteBackWav(),
            PlayfulUiSoundSynthesizer.buildSteamMatteTabSwitchWav(brightForward = true)
        )
        for (wav in matteWavs) {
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
            assertTrue("Expected audible yet restrained SteamOS matte tick ($peak)", peak in 1_200..22_000)
        }
        assertNotEquals(
            PlayfulUiSoundSynthesizer.buildSteamMatteConfirmWav().toList(),
            PlayfulUiSoundSynthesizer.buildConfirmDyadWav().toList()
        )

        // Settings search & Backup round-trip (slider-only where 0% is Off)
        assertTrue(SettingsSubcategory.SOUND_AND_CONTROLS_TAB in SettingsSubcategory.search("music volume"))
        assertEquals(SettingsCategory.SOUND_AND_CONTROLS, SettingsCategory.parentOf(SettingsSubcategory.SOUND_AND_CONTROLS_TAB))

        val snap = AppSettings().toBackupSnapshot()
        assertEquals(0.36f, snap.uiSoundVolume, 0.0001f)
        assertEquals(0.45f, snap.musicVolume, 0.0001f)
        assertEquals(UiSoundProfile.SUBTLE_TICK.name, snap.uiSoundProfile)
        assertFalse(snap.use24HourClock)
    }

    @Test
    fun setupWizardSubtleMarimbaLeadHasBreathingRoomWhileHomeMenuStaysLeadFree() {
        // 1. Setup Wizard has a subtle soft-felt-marimba lead; Home Menu stays 100% lead-free
        assertTrue(WiiAmbientTrackDsp.HAS_SETUP_WIZARD_SUBTLE_LEAD)
        assertFalse(WiiAmbientTrackDsp.HAS_HOME_MENU_LEAD_MELODY)
        val allowedTimbres = setOf(
            WiiAmbientTrackDsp.VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA,
            WiiAmbientTrackDsp.VoiceTimbre.CELEBRATION_CHIME_SHIMMER,
            WiiAmbientTrackDsp.VoiceTimbre.FELT_ACCOMP_MARIMBA,
            WiiAmbientTrackDsp.VoiceTimbre.WARM_COUNTER_MARIMBA,
            WiiAmbientTrackDsp.VoiceTimbre.WATER_DROP_PLUCK,
            WiiAmbientTrackDsp.VoiceTimbre.BOUNCY_BASS,
            WiiAmbientTrackDsp.VoiceTimbre.SOFT_BRUSH,
            WiiAmbientTrackDsp.VoiceTimbre.LULLABY_MUSIC_BOX
        )
        assertEquals(allowedTimbres, WiiAmbientTrackDsp.VoiceTimbre.entries.toSet())

        // Verify sparse catchy Setup Wizard lead phrases with generous open breathing room (>= 75% rests)
        var leadNoteSteps = 0
        for (step in 0 until WiiAmbientTrackDsp.WIZARD_LOOP_SIXTEENTHS) {
            val midi = WiiAmbientTrackDsp.wizardLeadMidiAt(step)
            if (midi > 0) {
                assertTrue("Setup lead should stay in cozy felt-marimba register ($midi)", midi in 60..79)
                leadNoteSteps++
            }
        }
        assertTrue("Expected sparse catchy Setup Wizard lead (16..28 notes in 128 steps, got $leadNoteSteps)", leadNoteSteps in 16..28)

        // 2. Subtle background ripples sit strictly on clean even eighth-note grid steps across every bar
        for (bar in 0 until 8) {
            var ripplesInBar = 0
            for (s in 0 until 16) {
                if (WiiAmbientTrackDsp.wizardRippleIndexAt(bar, s) >= 0) {
                    assertEquals("Wizard background ripples must stay on even eighth-note steps ($s)", 0, s % 2)
                    ripplesInBar++
                }
            }
            assertEquals("Expected 3 subtle background felt ripples in Wizard bar ${bar + 1}", 3, ripplesInBar)
        }
        for (bar in 0 until 16) {
            var dropletsInBar = 0
            for (s in 0 until 16) {
                if (WiiAmbientTrackDsp.homeWaterRippleIndexAt(bar, s) >= 0) {
                    assertEquals("Home water-drop ripples must stay on even eighth-note steps ($s)", 0, s % 2)
                    dropletsInBar++
                }
            }
            assertEquals("Expected 3 subtle water-drop ripples in Home bar ${bar + 1}", 3, dropletsInBar)
        }

        // 3. Rendering full 16-bar Home Menu spawns WATER_DROP_PLUCK + bass/brush and NEVER spawns lead or chime
        val stepBuf = ShortArray(WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH * 2)
        for (homeScene in listOf(AmbientMusicScene.HOME_BROWSING, AmbientMusicScene.HOME_FOCUSED_PADS)) {
            val homeDsp = WiiAmbientTrackDsp()
            homeDsp.setMasterVolume(0.70f)
            homeDsp.setScene(homeScene)
            val observedHomeTimbres = mutableSetOf<WiiAmbientTrackDsp.VoiceTimbre>()
            repeat(WiiAmbientTrackDsp.HOME_LOOP_SIXTEENTHS) {
                homeDsp.renderStereoFrames(stepBuf, WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH)
                observedHomeTimbres += homeDsp.activeVoiceTimbresSnapshot()
            }
            assertTrue("Home Menu ($homeScene) must retain subtle water-drop ripples", WiiAmbientTrackDsp.VoiceTimbre.WATER_DROP_PLUCK in observedHomeTimbres)
            assertTrue("Home Menu ($homeScene) must retain round lounge bass", WiiAmbientTrackDsp.VoiceTimbre.BOUNCY_BASS in observedHomeTimbres)
            assertFalse(
                "Home Menu ($homeScene) must remain 100% lead-free",
                WiiAmbientTrackDsp.VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA in observedHomeTimbres
            )
            assertFalse(
                "Home Menu ($homeScene) must not trigger completion chime shimmer",
                WiiAmbientTrackDsp.VoiceTimbre.CELEBRATION_CHIME_SHIMMER in observedHomeTimbres
            )
        }

        // 4. Rendering Setup Wizard spawns subtle SUBTLE_FELT_LEAD_MARIMBA + FELT_ACCOMP_MARIMBA ripples + bass
        val wizDsp = WiiAmbientTrackDsp()
        wizDsp.setMasterVolume(0.70f)
        wizDsp.setScene(AmbientMusicScene.WIZARD_STEP_7)
        val observedWizTimbres = mutableSetOf<WiiAmbientTrackDsp.VoiceTimbre>()
        repeat(32) {
            wizDsp.renderStereoFrames(stepBuf, WiiAmbientTrackDsp.FRAMES_PER_SIXTEENTH)
            observedWizTimbres += wizDsp.activeVoiceTimbresSnapshot()
        }
        assertTrue("Setup Wizard song must spawn subtle felt-marimba lead", WiiAmbientTrackDsp.VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA in observedWizTimbres)
        assertTrue("Setup Wizard song must retain subtle felt ripples", WiiAmbientTrackDsp.VoiceTimbre.FELT_ACCOMP_MARIMBA in observedWizTimbres)
        assertTrue("Setup Wizard song must retain round lounge bass", WiiAmbientTrackDsp.VoiceTimbre.BOUNCY_BASS in observedWizTimbres)
    }

    @Test
    fun sineLutAndPreRenderedHomeLoopMixerStayAccurateAndClickFree() {
        // 1. Verify 4096-entry interpolated sine LUT matches kotlin.math.sin tightly across negative, wrap, and positive phases
        var maxErr = 0.0
        for (i in -500..2500) {
            val phase01 = i / 1000.0f
            val expected = kotlin.math.sin(phase01 * 2.0 * Math.PI)
            val actual = WiiAmbientTrackDsp.fastSin01(phase01).toDouble()
            maxErr = maxOf(maxErr, abs(expected - actual))
        }
        assertTrue("Expected LUT sine max error < 1e-4, got $maxErr", maxErr < 1e-4)

        // 2. Pre-render seamless 16-bar Home loop into RAM and verify non-silent, wrap-smooth output
        val browsingLoop = renderSeamlessHomeLoopPcm(AmbientMusicScene.HOME_BROWSING)
        assertTrue("Pre-rendered Home browsing loop must not be null", browsingLoop != null)
        val loop = browsingLoop!!
        assertEquals(WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES * 2, loop.size)
        var peak = 0
        for (sample in loop) {
            peak = maxOf(peak, abs(sample.toInt()))
        }
        assertTrue("Pre-rendered loop should be clearly audible and unclipped (peak=$peak)", peak in 2_000..32_700)

        val headL = loop[0].toInt()
        val tailL = loop[(WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES - 1) * 2].toInt()
        assertTrue(
            "Seam crossfade must keep wrap discontinuity small (head=$headL, tail=$tailL)",
            abs(headL - tailL) < 2_500
        )

        // 3. Verify HomeLoopStreamMixer live volume scaling, UI micro-duck, and wraparound cursor continuity
        val mixer = HomeLoopStreamMixer()
        mixer.syncCursor(WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES - 128)
        mixer.primeState(volume = 0.6f, soften = false)
        val out = ShortArray(2048 * 2)
        mixer.triggerUiMicroDuck()
        mixer.mixChunk(
            outStereoPcm = out,
            frameCount = 2048,
            browsingLoop = loop,
            focusedPadsLoop = null,
            targetVolume = 0.6f,
            softenToPads = false
        )
        assertEquals(2048 - 128, mixer.frameCursor)
        assertTrue(
            "RAM loop mixer should dip softly during UI micro-duck (${mixer.currentUiDuckMultiplier})",
            mixer.currentUiDuckMultiplier in 0.895f..0.92f
        )
        assertTrue("RAM loop mixer should emit audible stereo audio", out.any { abs(it.toInt()) > 150 })
    }
}

