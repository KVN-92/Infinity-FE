package com.infinityfe.app.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Playback posture driving track selection, stem layering, and lifecycle of the dual 87 BPM
 * F-major ambient lounge compositions.
 */
enum class AmbientMusicScene {
    SILENT,
    WIZARD_STEP_1,
    WIZARD_STEP_2,
    WIZARD_STEP_3,
    WIZARD_STEP_4,
    WIZARD_STEP_5,
    WIZARD_STEP_6,
    WIZARD_STEP_7,
    HOME_BROWSING,
    HOME_FOCUSED_PADS,
    KID_TOYBOX_BROWSING,
    KID_TOYBOX_SOFT;

    val isWizardScene: Boolean
        get() = this in WIZARD_STEP_1..WIZARD_STEP_7

    val isHomeScene: Boolean
        get() = this == HOME_BROWSING || this == HOME_FOCUSED_PADS

    val isKidToyboxScene: Boolean
        get() = this == KID_TOYBOX_BROWSING || this == KID_TOYBOX_SOFT

    companion object {
        val HOME_MENU: AmbientMusicScene = HOME_BROWSING

        fun forWizardStep(step: Int): AmbientMusicScene = when (step.coerceIn(1, 7)) {
            1 -> WIZARD_STEP_1
            2 -> WIZARD_STEP_2
            3 -> WIZARD_STEP_3
            4 -> WIZARD_STEP_4
            5 -> WIZARD_STEP_5
            6 -> WIZARD_STEP_6
            else -> WIZARD_STEP_7
        }

        fun forHome(softenedForOverlayOrSettings: Boolean): AmbientMusicScene =
            if (softenedForOverlayOrSettings) HOME_FOCUSED_PADS else HOME_BROWSING

        fun forKidToybox(softenedForOverlay: Boolean): AmbientMusicScene =
            if (softenedForOverlay) KID_TOYBOX_SOFT else KID_TOYBOX_BROWSING
    }
}

enum class AmbientTrackKind {
    SETUP_WIZARD,
    HOME_LOUNGE,
    KID_TOYBOX
}

/**
 * Pure-Kotlin real-time stereo PCM synthesizer composing two distinct 87 BPM F-major ambient
 * console lounge grooves with gentle calibrated listening headroom (`REFERENCE_GAIN_SCALE`),
 * a click-free 10% (`0.90x`) transient UI sidechain micro-dip, and a joyful instant completion fanfare:
 *
 * 1. **Setup Wizard Ambient Groove (8 bars / 128 sixteenths — Subtle Felt-Marimba Lead)**:
 *    - Warm 5-voice F-major stereo Rhodes chorus pads, subtle background felt-marimba chord ripples,
 *      progressive Step 1–7 layering of round lounge bass, low chord warmth, and whisper-soft brush,
 *      plus a **subtle soft-felt-marimba lead melody** (rounded mallet tap, sparse catchy call-and-response
 *      phrases with ~83% open breathing room tucked smoothly into the pads).
 *    - **Instant Joyful Setup-Complete Celebration Outro**: Triggers on the very next 16th-note pulse
 *      (`< 0.17s`), playing a rising cheerful felt-marimba fanfare + upbeat bass walkup into a bright
 *      open `Fmaj9` chord crowned by a warm celebratory stereo chime shimmer, followed by a `0.75s`
 *      calm breath into Bar 1 of the Home Menu song.
 *
 * 2. **Home Menu Aquatic Ambient Groove (16 bars / 256 sixteenths — 100% Lead-Free)**:
 *    - Warm 16-bar F-major stereo Rhodes chorus pads, laid-back lounge bass, and soft backbeat brush
 *      accompanied only by **subtle background stereo water-drop ripples** and quarter-note reflections.
 *    - Live stem softening (`HOME_FOCUSED_PADS`) gently tucks the water-drop ripples, bass, and brush
 *      behind pure warm Rhodes pads inside Settings, modals, and the App Drawer.
 */
class WiiAmbientTrackDsp(
    val sampleRate: Int = SAMPLE_RATE
) {
    companion object {
        const val SAMPLE_RATE = 44_100
        // 7,603 frames per 16th-note = 30,412 frames/beat = 87.005 BPM (exact integer loop wraparound)
        const val FRAMES_PER_SIXTEENTH = 7_603
        const val SIXTEENTHS_PER_BEAT = 4
        const val FRAMES_PER_BEAT = FRAMES_PER_SIXTEENTH * SIXTEENTHS_PER_BEAT

        const val WIZARD_LOOP_SIXTEENTHS = 128 // 8 bars * 16 sixteenth-notes
        const val HOME_LOOP_SIXTEENTHS = 256   // 16 bars * 16 sixteenth-notes (A/B aquatic chord progression)
        const val KID_LOOP_SIXTEENTHS = 128    // 8 bars * 16 sixteenth-notes calm 72 BPM lullaby music-box
        const val LOOP_SIXTEENTHS = WIZARD_LOOP_SIXTEENTHS

        // 9,188 frames per 16th-note = 36,752 frames/beat ≈ 72.00 BPM calm lullaby tempo
        const val KID_FRAMES_PER_SIXTEENTH = 9_188
        const val KID_BPM = 72

        const val WIZARD_LOOP_TOTAL_FRAMES = WIZARD_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val HOME_LOOP_TOTAL_FRAMES = HOME_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val KID_LOOP_TOTAL_FRAMES = KID_LOOP_SIXTEENTHS * KID_FRAMES_PER_SIXTEENTH
        const val LOOP_TOTAL_FRAMES = WIZARD_LOOP_TOTAL_FRAMES

        // Near-instant 16th-note grid quantization (~0..172ms) so finishing setup celebrates immediately
        const val OUTRO_QUANTIZE_FRAMES = FRAMES_PER_SIXTEENTH
        const val OUTRO_SIXTEENTHS = 32 // 2 full bars (~5.52s) rising marimba fanfare + Fmaj9 chime shimmer
        const val POST_OUTRO_BREATH_FRAMES = 33_075 // 0.75s calm breath before fading in Home Menu song

        // Calibrated ~-3.6 dB softer reference gain so both existing saved configs and fresh defaults feel gentle
        const val REFERENCE_GAIN_SCALE = 0.66f

        // Subtle 10% split-second music dip on UI button presses so glassy C/G plucks pop cleanly
        const val UI_MICRO_DUCK_FLOOR = 0.90f
        const val UI_MICRO_DUCK_HOLD_FRAMES = 2_425 // ~55ms hold before smooth ~110ms release

        // Exposed for unit test verification: Setup Wizard has a subtle felt-marimba lead; Home Menu is lead-free
        internal const val HAS_SETUP_WIZARD_SUBTLE_LEAD = true
        internal const val HAS_HOME_MENU_LEAD_MELODY = false

        // Precomputed lookup tables eliminating ~2M transcendental calls/sec in the inner render loop
        private const val SINE_LUT_SIZE = 4_096
        private const val SINE_LUT_MASK = SINE_LUT_SIZE - 1
        private val SINE_LUT = FloatArray(SINE_LUT_SIZE + 1) { i ->
            sin(2.0 * PI * i.toDouble() / SINE_LUT_SIZE.toDouble()).toFloat()
        }
        private val MIDI_HZ_LUT = FloatArray(128) { midi ->
            (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
        }

        internal fun fastSin01(phase01: Float): Float {
            val scaled = phase01 * SINE_LUT_SIZE
            val idx0 = scaled.toInt()
            val frac = scaled - idx0
            val i0 = idx0 and SINE_LUT_MASK
            val s0 = SINE_LUT[i0]
            return s0 + (SINE_LUT[i0 + 1] - s0) * frac
        }

        fun midiToHz(midi: Int): Float =
            if (midi in 0..127) MIDI_HZ_LUT[midi] else (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()

        internal fun wizardLeadMidiAt(step: Int): Int =
            WIZARD_SUBTLE_LEAD_MELODY[step.mod(WIZARD_LOOP_SIXTEENTHS)]

        internal fun wizardRippleIndexAt(bar: Int, stepInBar: Int): Int =
            if (bar % 2 == 0) WIZARD_ODD_BAR_RIPPLE_PATTERN[stepInBar] else WIZARD_EVEN_BAR_RIPPLE_PATTERN[stepInBar]

        internal fun homeWaterRippleIndexAt(bar: Int, stepInBar: Int): Int =
            if (bar % 2 == 0) HOME_ODD_BAR_WATER_RIPPLE_PATTERN[stepInBar] else HOME_EVEN_BAR_WATER_RIPPLE_PATTERN[stepInBar]

        private fun gentleRippleAttack(age: Int, attackFrames: Float): Float {
            if (age >= attackFrames) return 1f
            // 0.5 * (1 - cos(pi * u)) == 0.5 * (1 - sin(2*pi*(0.25 + 0.5*u)))
            return 0.5f * (1f - fastSin01(0.25f + 0.5f * (age.toFloat() / attackFrames)))
        }
    }

    private data class ActiveNote(
        var freqHz: Float = 0f,
        var ageFrames: Int = 0,
        var maxFrames: Int = 0,
        var velocity: Float = 0f,
        var pan: Float = 0f, // -1f (L) .. +1f (R)
        var timbre: VoiceTimbre = VoiceTimbre.FELT_ACCOMP_MARIMBA,
        var phaseA: Double = 0.0,
        var phaseB: Double = 0.0,
        var env1: Float = 1f,
        var decay1: Float = 1f,
        var env2: Float = 1f,
        var decay2: Float = 1f,
        var env3: Float = 1f,
        var decay3: Float = 1f,
        var pitchEnv: Float = 1f,
        var pitchDecay: Float = 1f,
        var active: Boolean = false
    )

    internal enum class VoiceTimbre {
        /** Subtle soft-felt-marimba lead with rounded mallet tap (Setup Wizard & completion fanfare only). */
        SUBTLE_FELT_LEAD_MARIMBA,
        /** Warm celebratory stereo chime-bell shimmer crowning the Setup-Complete bright Fmaj9 chord. */
        CELEBRATION_CHIME_SHIMMER,
        /** Subtle felt-mallet background chord ripples for Setup Wizard. */
        FELT_ACCOMP_MARIMBA,
        /** Mellow lower-register marimba chord cushion for Setup Wizard Steps 4..7. */
        WARM_COUNTER_MARIMBA,
        /** Subtle background glassy water-drop ripples for Home Menu song. */
        WATER_DROP_PLUCK,
        /** Steady on-beat round lounge bass shared across both tracks. */
        BOUNCY_BASS,
        /** Whisper-soft on-beat low-passed brush pulse. */
        SOFT_BRUSH,
        /** Gentle, airy 72 BPM lullaby music-box celesta tone for Kid OS. */
        LULLABY_MUSIC_BOX
    }

    private val voices = Array(24) { ActiveNote() }
    private var nextVoiceCursor = 0

    internal var totalSpawnedVoiceCount: Int = 0
        private set

    internal fun activeVoiceTimbresSnapshot(): List<VoiceTimbre> =
        voices.filter { it.active }.map { it.timbre }

    // Even quarter-note (4 sixteenths = 1 beat = 30,412 frames at 87 BPM) stereo room / water-reflection echo
    private val delayFrames = FRAMES_PER_SIXTEENTH * 4
    private val delayLeft = FloatArray(delayFrames)
    private val delayRight = FloatArray(delayFrames)
    private var delayWriteIdx = 0
    private var echoLpLeft = 0f
    private var echoLpRight = 0f

    // Split Voice Filters:
    // 1) Warm Accompaniment Bus (~1.85 kHz gentle LPF for Wizard ripples, bass, brush)
    private var warmBusLpL = 0f
    private var warmBusLpR = 0f
    // 2) Subtle Felt-Marimba Lead Bus (~2.55 kHz rounded wooden warmth for Setup Wizard lead)
    private var feltLeadLpL = 0f
    private var feltLeadLpR = 0f
    // 3) Sheen Bus (~3.6 kHz gentle shimmer for Home water-drop ripples & Outro celebratory chime shimmer)
    private var waterRippleLpL = 0f
    private var waterRippleLpR = 0f
    private var brushNoiseLp = 0f

    // Continuous phase accumulators for click-free warm stereo Rhodes lounge pad oscillators (5 chord tones)
    private val padPhasesA = DoubleArray(5)
    private val padPhasesB = DoubleArray(5)
    private val padCurrentFreqs = FloatArray(5) { idx -> midiToHz(WIZARD_PAD_CHORDS[0][idx]) }
    private var padLfoPhase = 0.0

    // Deterministic LCG PRNG for soft low-passed brush texture
    private var noiseState = 0x5EED1234L

    // Sequencer transport
    var activeTrack: AmbientTrackKind = AmbientTrackKind.SETUP_WIZARD
        private set
    var loopFrameCursor: Int = 0
        private set
    private var lastTriggeredStep: Int = -1

    var isOutroArmed: Boolean = false
        private set
    var isOutroPlaying: Boolean = false
        private set
    var isPostOutroBreath: Boolean = false
        private set
    var isOutroCompleted: Boolean = false
        private set
    private var outroFrameCursor: Int = 0
    private var lastTriggeredOutroStep: Int = -1
    private var breathFramesRemaining: Int = 0
    private var postOutroTargetScene: AmbientMusicScene = AmbientMusicScene.SILENT

    // Target & per-sample smoothed gains
    private var targetMasterVolume = 0.45f
    private var currentMasterVolume = 0f

    private var targetPadGain = 0f
    private var currentPadGain = 0f

    private var targetSetupLeadGain = 0f
    private var currentSetupLeadGain = 0f

    private var targetRippleGain = 0f
    private var currentRippleGain = 0f

    private var targetBassGain = 0f
    private var currentBassGain = 0f

    private var targetWarmLayerGain = 0f
    private var currentWarmLayerGain = 0f

    // Transient 10% (0.90x) UI sidechain micro-dip state
    private var uiDuckHoldRemainingFrames: Int = 0
    var currentUiDuckMultiplier: Float = 1.0f
        private set

    private var currentScene: AmbientMusicScene = AmbientMusicScene.SILENT

    fun setMasterVolume(volume: Float) {
        targetMasterVolume = volume.coerceIn(0f, 1f)
    }

    /**
     * Triggers a subtle, click-free 10% (`0.90x`) transient music dip whenever a foreground UI
     * button or directional tone plays so clicks pop cleanly above the music.
     */
    fun triggerUiMicroDuck() {
        uiDuckHoldRemainingFrames = UI_MICRO_DUCK_HOLD_FRAMES
    }

    /**
     * Updates the musical scene (Setup Wizard steps 1..7, Home Browsing, Home Focused Pads, or Silent).
     */
    fun setScene(scene: AmbientMusicScene) {
        if ((isOutroArmed || isOutroPlaying || isPostOutroBreath) && !scene.isWizardScene) {
            postOutroTargetScene = scene
            return
        }

        if (scene != AmbientMusicScene.SILENT && (isOutroArmed || isOutroPlaying || isPostOutroBreath || isOutroCompleted)) {
            isOutroArmed = false
            isOutroPlaying = false
            isPostOutroBreath = false
            isOutroCompleted = false
            outroFrameCursor = 0
            lastTriggeredOutroStep = -1
            breathFramesRemaining = 0
        }

        val desiredTrack = when {
            scene.isWizardScene -> AmbientTrackKind.SETUP_WIZARD
            scene.isHomeScene -> AmbientTrackKind.HOME_LOUNGE
            scene.isKidToyboxScene -> AmbientTrackKind.KID_TOYBOX
            else -> activeTrack
        }
        if (desiredTrack != activeTrack) {
            switchTrackTransport(desiredTrack)
        } else if (currentScene == AmbientMusicScene.SILENT && (scene.isHomeScene || scene.isKidToyboxScene) && currentPadGain <= 0.002f) {
            loopFrameCursor = 0
            lastTriggeredStep = -1
        }

        currentScene = scene
        applySceneTargetGains(scene)
    }

    /**
     * Arms the Setup Wizard's joyful rising marimba + celebratory chime shimmer completion fanfare
     * to trigger almost immediately (on the very next 16th-note pulse, `< 0.17s`), optionally
     * transitioning into [nextSceneAfterBreath] after a `0.75s` calm breath.
     */
    fun armBeatQuantizedOutro(nextSceneAfterBreath: AmbientMusicScene = AmbientMusicScene.SILENT) {
        if (isOutroPlaying || isPostOutroBreath || isOutroCompleted) {
            postOutroTargetScene = nextSceneAfterBreath
            return
        }
        postOutroTargetScene = nextSceneAfterBreath
        if (currentMasterVolume <= 0.002f && targetMasterVolume <= 0.002f) {
            if (nextSceneAfterBreath.isHomeScene) {
                switchTrackTransport(AmbientTrackKind.HOME_LOUNGE)
                currentScene = nextSceneAfterBreath
                applySceneTargetGains(nextSceneAfterBreath)
            } else {
                isOutroCompleted = true
                currentScene = AmbientMusicScene.SILENT
            }
            return
        }
        activeTrack = AmbientTrackKind.SETUP_WIZARD
        isOutroArmed = true
        targetPadGain = 1.0f
        targetSetupLeadGain = 1.0f
        targetRippleGain = 0.92f
        targetBassGain = 0.96f
        targetWarmLayerGain = 0.92f
    }

    fun isActivelyRendering(): Boolean {
        if (isOutroPlaying || isOutroArmed || isPostOutroBreath) return !isOutroCompleted
        if (currentScene != AmbientMusicScene.SILENT && targetMasterVolume > 0.001f) return true
        val residual = currentMasterVolume *
            (currentPadGain + currentSetupLeadGain + currentRippleGain + currentBassGain + currentWarmLayerGain)
        return residual > 0.0015f
    }

    fun resetTransport() {
        loopFrameCursor = 0
        lastTriggeredStep = -1
        isOutroArmed = false
        isOutroPlaying = false
        isPostOutroBreath = false
        isOutroCompleted = false
        outroFrameCursor = 0
        lastTriggeredOutroStep = -1
        breathFramesRemaining = 0
        postOutroTargetScene = AmbientMusicScene.SILENT
        uiDuckHoldRemainingFrames = 0
        currentUiDuckMultiplier = 1.0f
        totalSpawnedVoiceCount = 0
        voices.forEach { it.active = false }
        delayLeft.fill(0f)
        delayRight.fill(0f)
        echoLpLeft = 0f
        echoLpRight = 0f
        warmBusLpL = 0f
        warmBusLpR = 0f
        feltLeadLpL = 0f
        feltLeadLpR = 0f
        waterRippleLpL = 0f
        waterRippleLpR = 0f
        brushNoiseLp = 0f
    }

    /**
     * Immediately snaps master & stem gains to steady-state targets at the start of Bar 16 so
     * pre-rendering 1 warmup bar fills the stereo echo tail and wraps cleanly to exact frame 0 (Bar 1).
     */
    internal fun snapSteadyStateForLoopPreRender(scene: AmbientMusicScene) {
        resetTransport()
        setMasterVolume(1.0f)
        setScene(scene)
        currentMasterVolume = targetMasterVolume
        currentPadGain = targetPadGain
        currentSetupLeadGain = targetSetupLeadGain
        currentRippleGain = targetRippleGain
        currentBassGain = targetBassGain
        currentWarmLayerGain = targetWarmLayerGain
        if (scene.isHomeScene) {
            loopFrameCursor = HOME_LOOP_TOTAL_FRAMES - (FRAMES_PER_BEAT * 4)
            lastTriggeredStep = (loopFrameCursor / FRAMES_PER_SIXTEENTH) - 1
            val bar16Chord = HOME_PAD_CHORDS[15]
            for (c in 0 until 5) {
                padCurrentFreqs[c] = midiToHz(bar16Chord[c])
            }
        }
    }

    private fun switchTrackTransport(newTrack: AmbientTrackKind) {
        activeTrack = newTrack
        loopFrameCursor = 0
        lastTriggeredStep = -1
        voices.forEach { it.active = false }
        val initialChord = when (newTrack) {
            AmbientTrackKind.HOME_LOUNGE -> HOME_PAD_CHORDS[0]
            AmbientTrackKind.KID_TOYBOX -> KID_TOYBOX_PAD_CHORDS[0]
            AmbientTrackKind.SETUP_WIZARD -> WIZARD_PAD_CHORDS[0]
        }
        for (c in 0 until 5) {
            padCurrentFreqs[c] = midiToHz(initialChord[c])
        }
    }

    private fun applySceneTargetGains(scene: AmbientMusicScene) {
        when (scene) {
            AmbientMusicScene.SILENT -> {
                if (!isOutroArmed && !isOutroPlaying) {
                    targetPadGain = 0f
                    targetSetupLeadGain = 0f
                    targetRippleGain = 0f
                    targetBassGain = 0f
                    targetWarmLayerGain = 0f
                }
            }
            AmbientMusicScene.WIZARD_STEP_1 -> {
                targetPadGain = 0.92f
                targetSetupLeadGain = 0.72f
                targetRippleGain = 0.78f
                targetBassGain = 0.28f
                targetWarmLayerGain = 0.0f
            }
            AmbientMusicScene.WIZARD_STEP_2 -> {
                targetPadGain = 0.94f
                targetSetupLeadGain = 0.80f
                targetRippleGain = 0.82f
                targetBassGain = 0.72f
                targetWarmLayerGain = 0.18f
            }
            AmbientMusicScene.WIZARD_STEP_3 -> {
                targetPadGain = 0.96f
                targetSetupLeadGain = 0.85f
                targetRippleGain = 0.85f
                targetBassGain = 0.84f
                targetWarmLayerGain = 0.36f
            }
            AmbientMusicScene.WIZARD_STEP_4 -> {
                targetPadGain = 0.98f
                targetSetupLeadGain = 0.88f
                targetRippleGain = 0.87f
                targetBassGain = 0.90f
                targetWarmLayerGain = 0.56f
            }
            AmbientMusicScene.WIZARD_STEP_5 -> {
                targetPadGain = 1.0f
                targetSetupLeadGain = 0.91f
                targetRippleGain = 0.89f
                targetBassGain = 0.94f
                targetWarmLayerGain = 0.74f
            }
            AmbientMusicScene.WIZARD_STEP_6 -> {
                targetPadGain = 1.0f
                targetSetupLeadGain = 0.93f
                targetRippleGain = 0.91f
                targetBassGain = 0.98f
                targetWarmLayerGain = 0.88f
            }
            AmbientMusicScene.WIZARD_STEP_7 -> {
                targetPadGain = 1.0f
                targetSetupLeadGain = 0.95f
                targetRippleGain = 0.92f
                targetBassGain = 1.0f
                targetWarmLayerGain = 1.0f
            }
            AmbientMusicScene.HOME_BROWSING -> {
                targetPadGain = 0.95f
                targetSetupLeadGain = 0.0f // Home Menu remains 100% lead-free
                targetRippleGain = 0.88f
                targetBassGain = 0.80f
                targetWarmLayerGain = 0.64f
            }
            AmbientMusicScene.HOME_FOCUSED_PADS -> {
                // Soften water-drop ripples, bass, and brush into calm Rhodes pads inside Settings & modals
                targetPadGain = 0.80f
                targetSetupLeadGain = 0.0f
                targetRippleGain = 0.12f
                targetBassGain = 0.36f
                targetWarmLayerGain = 0.0f
            }
            AmbientMusicScene.KID_TOYBOX_BROWSING -> {
                // Calm 72 BPM lullaby music-box celesta + warm low-passed Rhodes pads + whisper sub bass (no percussion)
                targetPadGain = 0.72f
                targetSetupLeadGain = 0.62f
                targetRippleGain = 0.34f
                targetBassGain = 0.36f
                targetWarmLayerGain = 0.0f
            }
            AmbientMusicScene.KID_TOYBOX_SOFT -> {
                targetPadGain = 0.56f
                targetSetupLeadGain = 0.28f
                targetRippleGain = 0.16f
                targetBassGain = 0.22f
                targetWarmLayerGain = 0.0f
            }
        }
    }

    /**
     * Renders [frameCount] stereo frames (`frameCount * 2` 16-bit PCM samples) into [outStereoPcm].
     */
    fun renderStereoFrames(outStereoPcm: ShortArray, frameCount: Int = outStereoPcm.size / 2) {
        val masterSmoothCoeff = 0.00040f
        val stemSmoothCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) 0.00018f else 0.00038f
        val outroFastStemCoeff = 0.0016f
        val invSampleRate = 1.0 / sampleRate.toDouble()
        val invBarFrames = 1f / (16f * FRAMES_PER_SIXTEENTH)
        val barFrames = 16 * FRAMES_PER_SIXTEENTH

        for (frame in 0 until frameCount) {
            val activeStemCoeff = if (isOutroArmed || isOutroPlaying) outroFastStemCoeff else stemSmoothCoeff
            currentMasterVolume += (targetMasterVolume - currentMasterVolume) * masterSmoothCoeff
            currentPadGain += (targetPadGain - currentPadGain) * activeStemCoeff
            currentSetupLeadGain += (targetSetupLeadGain - currentSetupLeadGain) * activeStemCoeff
            currentRippleGain += (targetRippleGain - currentRippleGain) * activeStemCoeff
            currentBassGain += (targetBassGain - currentBassGain) * activeStemCoeff
            currentWarmLayerGain += (targetWarmLayerGain - currentWarmLayerGain) * activeStemCoeff

            // Update click-free 10% transient UI sidechain micro-dip
            if (uiDuckHoldRemainingFrames > 0) {
                uiDuckHoldRemainingFrames--
                currentUiDuckMultiplier += (UI_MICRO_DUCK_FLOOR - currentUiDuckMultiplier) * 0.0085f
            } else {
                currentUiDuckMultiplier += (1.0f - currentUiDuckMultiplier) * 0.00085f
            }

            // 1. Check near-instant 16th-note quantized joyful outro handoff
            if (isOutroArmed && !isOutroPlaying) {
                val atInstantGridBoundary = (loopFrameCursor % OUTRO_QUANTIZE_FRAMES) == 0
                if (atInstantGridBoundary) {
                    isOutroArmed = false
                    isOutroPlaying = true
                    outroFrameCursor = 0
                    lastTriggeredOutroStep = -1
                }
            }

            // 2. Sequencer step triggers, post-outro breath gate & harmonic pad target selection
            var padEnvelope = 1f
            val targetChord: IntArray
            if (isOutroPlaying) {
                val outroStep = outroFrameCursor / FRAMES_PER_SIXTEENTH
                if (outroStep >= OUTRO_SIXTEENTHS) {
                    isOutroPlaying = false
                    targetPadGain = 0f
                    targetSetupLeadGain = 0f
                    targetRippleGain = 0f
                    targetBassGain = 0f
                    targetWarmLayerGain = 0f
                    targetChord = OUTRO_BRIGHT_FMAJ9_CHORD
                    padEnvelope = 0f

                    if (postOutroTargetScene.isHomeScene) {
                        isPostOutroBreath = true
                        breathFramesRemaining = POST_OUTRO_BREATH_FRAMES
                        currentScene = AmbientMusicScene.SILENT
                    } else {
                        isOutroCompleted = true
                        currentScene = AmbientMusicScene.SILENT
                    }
                } else {
                    if (outroStep != lastTriggeredOutroStep) {
                        lastTriggeredOutroStep = outroStep
                        triggerOutroStep(outroStep)
                    }
                    targetChord = when {
                        outroStep < 3 -> OUTRO_LIFT_CHORD_1
                        outroStep < 6 -> OUTRO_LIFT_CHORD_2
                        else -> OUTRO_BRIGHT_FMAJ9_CHORD
                    }
                    padEnvelope = computeOutroPadEnvelope(outroFrameCursor)
                    outroFrameCursor++
                }
            } else if (isPostOutroBreath) {
                targetChord = OUTRO_BRIGHT_FMAJ9_CHORD
                padEnvelope = 0f
                breathFramesRemaining--
                if (breathFramesRemaining <= 0) {
                    isPostOutroBreath = false
                    val nextScene = postOutroTargetScene
                    if (nextScene.isHomeScene) {
                        switchTrackTransport(AmbientTrackKind.HOME_LOUNGE)
                        currentPadGain = 0f
                        currentSetupLeadGain = 0f
                        currentRippleGain = 0f
                        currentBassGain = 0f
                        currentWarmLayerGain = 0f
                        currentScene = nextScene
                        applySceneTargetGains(nextScene)
                    } else {
                        isOutroCompleted = true
                        currentScene = AmbientMusicScene.SILENT
                        applySceneTargetGains(AmbientMusicScene.SILENT)
                    }
                }
            } else if (!isOutroCompleted && (currentScene != AmbientMusicScene.SILENT || currentPadGain > 0.01f || currentRippleGain > 0.01f)) {
                val activeFramesPerSixteenth = if (activeTrack == AmbientTrackKind.KID_TOYBOX) {
                    KID_FRAMES_PER_SIXTEENTH
                } else {
                    FRAMES_PER_SIXTEENTH
                }
                val activeBarFrames = 16 * activeFramesPerSixteenth
                val activeInvBarFrames = 1f / activeBarFrames.toFloat()
                val totalLoopFrames = when (activeTrack) {
                    AmbientTrackKind.HOME_LOUNGE -> HOME_LOOP_TOTAL_FRAMES
                    AmbientTrackKind.KID_TOYBOX -> KID_LOOP_TOTAL_FRAMES
                    AmbientTrackKind.SETUP_WIZARD -> WIZARD_LOOP_TOTAL_FRAMES
                }
                val step = loopFrameCursor / activeFramesPerSixteenth
                if (step != lastTriggeredStep) {
                    lastTriggeredStep = step
                    when (activeTrack) {
                        AmbientTrackKind.HOME_LOUNGE -> triggerHomeLoopStep(step)
                        AmbientTrackKind.KID_TOYBOX -> triggerKidToyboxLoopStep(step)
                        AmbientTrackKind.SETUP_WIZARD -> triggerWizardLoopStep(step)
                    }
                }
                targetChord = when (activeTrack) {
                    AmbientTrackKind.HOME_LOUNGE -> {
                        val bar = (step / 16).coerceIn(0, 15)
                        HOME_PAD_CHORDS[bar]
                    }
                    AmbientTrackKind.KID_TOYBOX -> {
                        val bar = (step / 16).coerceIn(0, 7)
                        KID_TOYBOX_PAD_CHORDS[bar]
                    }
                    AmbientTrackKind.SETUP_WIZARD -> {
                        val bar = (step / 16).coerceIn(0, 7)
                        WIZARD_PAD_CHORDS[bar]
                    }
                }
                val posInBar = (loopFrameCursor % activeBarFrames).toFloat() * activeInvBarFrames
                padEnvelope = 0.88f + 0.12f * fastSin01(posInBar * 0.5f)
                loopFrameCursor++
                if (loopFrameCursor >= totalLoopFrames) {
                    loopFrameCursor = 0
                    lastTriggeredStep = -1
                }
            } else {
                targetChord = OUTRO_BRIGHT_FMAJ9_CHORD
                padEnvelope = 0f
            }

            // 3. Synthesize primary warm stereo Rhodes lounge pad blanket (100% LUT-driven)
            var padL = 0f
            var padR = 0f
            if (currentPadGain > 0.001f && padEnvelope > 0.001f) {
                padLfoPhase += 1.15 * invSampleRate
                if (padLfoPhase >= 1.0) padLfoPhase -= 1.0
                val chorusMod = 0.0016f * fastSin01(padLfoPhase.toFloat())
                val padGlide = if (isOutroPlaying) 0.0032f else if (activeTrack == AmbientTrackKind.KID_TOYBOX) 0.0008f else 0.0012f
                val harmonicBrightness = if (isOutroPlaying) 0.18f else if (activeTrack == AmbientTrackKind.KID_TOYBOX) 0.06f else 0.12f
                val oneMinusChorus = 1f - chorusMod
                val onePlusChorus = 1f + chorusMod

                for (c in 0 until 5) {
                    val desiredHz = midiToHz(targetChord[c])
                    padCurrentFreqs[c] += (desiredHz - padCurrentFreqs[c]) * padGlide
                    val baseHz = padCurrentFreqs[c]

                    var pA = padPhasesA[c] + (baseHz * oneMinusChorus) * invSampleRate
                    if (pA >= 1.0) pA -= 1.0
                    padPhasesA[c] = pA

                    var pB = padPhasesB[c] + (baseHz * onePlusChorus) * invSampleRate
                    if (pB >= 1.0) pB -= 1.0
                    padPhasesB[c] = pB

                    val pAf = pA.toFloat()
                    val pBf = pB.toFloat()
                    val oscA = fastSin01(pAf) + harmonicBrightness * fastSin01(2f * pAf)
                    val oscB = fastSin01(pBf) + harmonicBrightness * fastSin01(2f * pBf)

                    val noteWeight = if (c == 0) 0.25f else 0.185f
                    val stereoSpread = (c - 2) * 0.14f
                    padL += (oscA * (0.55f - stereoSpread * 0.5f) + oscB * 0.25f) * noteWeight
                    padR += (oscB * (0.55f + stereoSpread * 0.5f) + oscA * 0.25f) * noteWeight
                }
                val outroPadBoost = if (isOutroPlaying) 1.12f else 1.0f
                val padGain = currentPadGain * padEnvelope * 0.172f * outroPadBoost
                padL *= padGain
                padR *= padGain
            }

            // 4. Synthesize subtle Setup felt-marimba lead, celebratory chime shimmer & accompaniment voices
            var echoSendL = 0f
            var echoSendR = 0f
            var warmVoicesL = 0f
            var warmVoicesR = 0f
            var feltLeadVoicesL = 0f
            var feltLeadVoicesR = 0f
            var waterRippleVoicesL = 0f
            var waterRippleVoicesR = 0f

            for (vIdx in voices.indices) {
                val v = voices[vIdx]
                if (!v.active) continue
                val age = v.ageFrames
                if (age >= v.maxFrames) {
                    v.active = false
                    continue
                }
                val remaining = v.maxFrames - age
                val tailFade = if (remaining < 520) remaining / 520f else 1f

                val leftPan = (0.5f * (1f - v.pan)).coerceIn(0.12f, 0.88f)
                val rightPan = (0.5f * (1f + v.pan)).coerceIn(0.12f, 0.88f)

                when (v.timbre) {
                    VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA -> {
                        val tapBloom = gentleRippleAttack(age, 195f)
                        val malletTipBloom = gentleRippleAttack(age, 130f)
                        val malletPitchEnv = 1.0f + 0.008f * v.pitchEnv
                        v.phaseA += (v.freqHz * malletPitchEnv) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        val pA = v.phaseA.toFloat()

                        val fundamental = fastSin01(pA) * v.env1 * tapBloom
                        val warmOctave = 0.17f * fastSin01(2f * pA) * v.env2 * tapBloom
                        val roundedMalletTap = 0.058f * fastSin01(4f * pA) * v.env3 * malletTipBloom
                        val sample = (fundamental + warmOctave + roundedMalletTap) *
                            v.velocity * tailFade * 0.168f * currentSetupLeadGain
                        val sL = sample * leftPan * 1.26f
                        val sR = sample * rightPan * 1.26f
                        feltLeadVoicesL += sL
                        feltLeadVoicesR += sR
                        echoSendL += sL * 0.68f
                        echoSendR += sR * 0.68f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                        v.pitchEnv *= v.pitchDecay
                    }
                    VoiceTimbre.CELEBRATION_CHIME_SHIMMER -> {
                        val bloom = gentleRippleAttack(age, 250f)
                        v.phaseA += (v.freqHz * 0.9983f) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        v.phaseB += (v.freqHz * 1.0017f) * invSampleRate
                        if (v.phaseB >= 1.0) v.phaseB -= 1.0
                        val pA = v.phaseA.toFloat()
                        val pB = v.phaseB.toFloat()

                        val env = v.env1 * bloom * tailFade
                        val h2 = 0.22f * v.env2
                        val h3 = 0.07f * v.env3
                        val bodyA = fastSin01(pA) + h2 * fastSin01(2f * pA) + h3 * fastSin01(3f * pA)
                        val bodyB = fastSin01(pB) + h2 * fastSin01(2f * pB) + h3 * fastSin01(3f * pB)

                        val gainScale = v.velocity * env * 0.145f * currentSetupLeadGain
                        val sL = (bodyA * leftPan * 0.92f + bodyB * 0.28f) * gainScale
                        val sR = (bodyB * rightPan * 0.92f + bodyA * 0.28f) * gainScale
                        waterRippleVoicesL += sL
                        waterRippleVoicesR += sR
                        echoSendL += sL * 1.05f
                        echoSendR += sR * 1.05f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                    }
                    VoiceTimbre.FELT_ACCOMP_MARIMBA -> {
                        val bloom = gentleRippleAttack(age, 380f)
                        val harmBloom = gentleRippleAttack(age, 450f)
                        val pA = v.phaseA.toFloat()
                        v.phaseA += v.freqHz * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val body = fastSin01(pA) * v.env1 * bloom
                        val hollowOctave = 0.13f * fastSin01(2f * pA) * v.env2 * harmBloom
                        val gentleTip = 0.040f * fastSin01(3f * pA) * v.env3 * harmBloom
                        val sample = (body + hollowOctave + gentleTip) *
                            v.velocity * tailFade * 0.180f * currentRippleGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.85f
                        echoSendR += sR * 0.85f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                    }
                    VoiceTimbre.WARM_COUNTER_MARIMBA -> {
                        val bloom = gentleRippleAttack(age, 500f)
                        val pA = v.phaseA.toFloat()
                        v.phaseA += v.freqHz * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val fundamental = fastSin01(pA) * v.env1
                        val warmSecond = 0.10f * fastSin01(2f * pA) * v.env2
                        val sample = (fundamental + warmSecond) *
                            v.velocity * bloom * tailFade * 0.170f * currentWarmLayerGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.78f
                        echoSendR += sR * 0.78f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                    }
                    VoiceTimbre.WATER_DROP_PLUCK -> {
                        val attackFrames = 300f + (1f - v.velocity) * 90f
                        val bloom = gentleRippleAttack(age, attackFrames)
                        val harmBloom = gentleRippleAttack(age, attackFrames * 1.18f)
                        val dropletPitch = 1.0f - 0.024f * v.pitchEnv
                        v.phaseA += (v.freqHz * dropletPitch) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        val pA = v.phaseA.toFloat()

                        val dropBody = fastSin01(pA) * v.env1 * bloom
                        val glassySecond = 0.16f * fastSin01(2f * pA) * v.env2 * harmBloom
                        val dropletSheen = 0.060f * fastSin01(3f * pA) * v.env3 * harmBloom
                        val sample = (dropBody + glassySecond + dropletSheen) *
                            v.velocity * tailFade * 0.175f * currentRippleGain
                        val sL = sample * leftPan * 1.30f
                        val sR = sample * rightPan * 1.30f
                        waterRippleVoicesL += sL
                        waterRippleVoicesR += sR
                        echoSendL += sL * 1.18f
                        echoSendR += sR * 1.18f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                        v.pitchEnv *= v.pitchDecay
                    }
                    VoiceTimbre.BOUNCY_BASS -> {
                        val bloom = gentleRippleAttack(age, 260f)
                        val pitchEnv = 1f + 0.09f * v.pitchEnv
                        val pA = v.phaseA.toFloat()
                        v.phaseA += (v.freqHz * pitchEnv) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val sub = fastSin01(pA) * v.env1
                        val warm2nd = 0.24f * fastSin01(2f * pA) * v.env2
                        val soft3rd = 0.06f * fastSin01(3f * pA) * v.env3
                        val sample = (sub + warm2nd + soft3rd) *
                            v.velocity * bloom * tailFade * 0.29f * currentBassGain
                        warmVoicesL += sample * 0.66f
                        warmVoicesR += sample * 0.66f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                        v.pitchEnv *= v.pitchDecay
                    }
                    VoiceTimbre.SOFT_BRUSH -> {
                        val bloom = gentleRippleAttack(age, 180f)
                        noiseState = (noiseState * 6364136223846793005L + 1442695040888963407L)
                        val white = ((noiseState ushr 33).toInt() / 1073741824f) - 1f
                        brushNoiseLp += (white - brushNoiseLp) * 0.15f
                        val sample = brushNoiseLp * v.env1 * v.velocity * bloom * tailFade * 0.038f * currentWarmLayerGain
                        warmVoicesL += sample * leftPan * 1.28f
                        warmVoicesR += sample * rightPan * 1.28f

                        v.env1 *= v.decay1
                    }
                    VoiceTimbre.LULLABY_MUSIC_BOX -> {
                        val bloom = gentleRippleAttack(age, 280f)
                        v.phaseA += (v.freqHz * 0.9992f) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        v.phaseB += (v.freqHz * 1.0008f) * invSampleRate
                        if (v.phaseB >= 1.0) v.phaseB -= 1.0
                        val pA = v.phaseA.toFloat()
                        val pB = v.phaseB.toFloat()

                        val env = v.env1 * bloom * tailFade
                        val h2 = 0.13f * v.env2
                        val h3 = 0.025f * v.env3
                        val bodyA = fastSin01(pA) + h2 * fastSin01(2f * pA) + h3 * fastSin01(3f * pA)
                        val bodyB = fastSin01(pB) + h2 * fastSin01(2f * pB) + h3 * fastSin01(3f * pB)
                        val gainScale = v.velocity * env * 0.135f * currentSetupLeadGain
                        val sL = (bodyA * leftPan * 0.90f + bodyB * 0.22f) * gainScale
                        val sR = (bodyB * rightPan * 0.90f + bodyA * 0.22f) * gainScale
                        feltLeadVoicesL += sL
                        feltLeadVoicesR += sR
                        echoSendL += sL * 0.92f
                        echoSendR += sR * 0.92f

                        v.env1 *= v.decay1
                        v.env2 *= v.decay2
                        v.env3 *= v.decay3
                    }
                }

                v.ageFrames = age + 1
            }

            // Apply three-bus tone shaping:
            // - Warm Accompaniment Bus (~1.85 kHz LPF keeps accompaniment, bass & brush velvety)
            warmBusLpL += (warmVoicesL - warmBusLpL) * 0.24f
            warmBusLpR += (warmVoicesR - warmBusLpR) * 0.24f
            // - Subtle Felt-Marimba / Lullaby Music-Box Lead Bus
            val leadLpCoeff = if (activeTrack == AmbientTrackKind.KID_TOYBOX) 0.26f else 0.34f
            feltLeadLpL += (feltLeadVoicesL - feltLeadLpL) * leadLpCoeff
            feltLeadLpR += (feltLeadVoicesR - feltLeadLpR) * leadLpCoeff
            // - Sheen Bus (~3.5 kHz gentle shimmer for Home water droplets & Outro celebratory chime bloom)
            waterRippleLpL += (waterRippleVoicesL - waterRippleLpL) * 0.48f
            waterRippleLpR += (waterRippleVoicesR - waterRippleLpR) * 0.48f

            // 5. Even quarter-note stereo room / aquatic water-reflection echo
            val echoLpCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE || isOutroPlaying) 0.30f else 0.22f
            val echoFeedback = if (activeTrack == AmbientTrackKind.HOME_LOUNGE || isOutroPlaying) 0.28f else 0.24f
            val echoOutL = delayLeft[delayWriteIdx]
            val echoOutR = delayRight[delayWriteIdx]
            echoLpLeft += ((echoSendR * 0.32f + echoOutR * echoFeedback) - echoLpLeft) * echoLpCoeff
            echoLpRight += ((echoSendL * 0.32f + echoOutL * echoFeedback) - echoLpRight) * echoLpCoeff
            delayLeft[delayWriteIdx] = echoLpLeft
            delayRight[delayWriteIdx] = echoLpRight
            delayWriteIdx++
            if (delayWriteIdx >= delayFrames) delayWriteIdx = 0

            // 6. Calibrated master mix + subtle 10% transient UI micro-duck + soft saturator
            val kidCalmScale = if (activeTrack == AmbientTrackKind.KID_TOYBOX) 0.78f else 1.0f
            val gain = currentMasterVolume * REFERENCE_GAIN_SCALE * kidCalmScale * currentUiDuckMultiplier
            val mixL = (padL + warmBusLpL + feltLeadLpL + waterRippleLpL + echoOutL * 0.50f) * gain
            val mixR = (padR + warmBusLpR + feltLeadLpR + waterRippleLpR + echoOutR * 0.50f) * gain

            outStereoPcm[frame * 2] = softClipToPcm16(mixL)
            outStereoPcm[frame * 2 + 1] = softClipToPcm16(mixR)
        }
    }

    private fun triggerWizardLoopStep(step: Int) {
        val clampedStep = step.coerceIn(0, WIZARD_LOOP_SIXTEENTHS - 1)
        val bar = (clampedStep / 16).coerceIn(0, 7)
        val stepInBar = clampedStep % 16
        val arpChord = WIZARD_ARP_VOICINGS[bar]

        // 1. Subtle, Sparse, Catchy Soft-Felt-Marimba Lead Melody (Setup Wizard Only)
        val leadMidi = WIZARD_SUBTLE_LEAD_MELODY[clampedStep]
        val prevHasLead = clampedStep > 0 && WIZARD_SUBTLE_LEAD_MELODY[clampedStep - 1] > 0
        val nextHasLead = clampedStep + 1 < WIZARD_LOOP_SIXTEENTHS && WIZARD_SUBTLE_LEAD_MELODY[clampedStep + 1] > 0
        if (leadMidi > 0) {
            val phraseAccent = when (stepInBar) {
                0, 10 -> 0.52f
                3, 6 -> 0.48f
                else -> 0.44f
            }
            val leadPan = when (stepInBar % 6) {
                0, 1 -> -0.11f
                2, 3 -> 0.08f
                else -> 0.13f
            }
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * 0.78f).toInt(),
                velocity = phraseAccent,
                pan = leadPan,
                timbre = VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA
            )
        }

        // 2. Subtle Background Felt-Mallet Chord Ripples (tucked out of the way when lead plays nearby)
        val arpIdx = wizardRippleIndexAt(bar, stepInBar)
        if (arpIdx >= 0 && leadMidi <= 0 && !prevHasLead && !nextHasLead) {
            val midi = arpChord[arpIdx % arpChord.size]
            val pan = ((arpIdx % 3) - 1) * 0.24f
            val vel = if (stepInBar == 4 || stepInBar == 8) 0.38f else 0.32f
            spawnVoice(
                midi = midi,
                durationFrames = (sampleRate * 0.60f).toInt(),
                velocity = vel,
                pan = pan,
                timbre = VoiceTimbre.FELT_ACCOMP_MARIMBA
            )
        }

        // 3. Warm lower-register chord cushion on downbeats & Beat 3 (Steps 4..7 progressive fullness)
        if (stepInBar == 0 || stepInBar == 8) {
            val warmCounterMidi = arpChord[if (stepInBar == 0) 0 else 1]
            val pan = if (stepInBar == 0) -0.14f else 0.14f
            spawnVoice(
                midi = warmCounterMidi,
                durationFrames = (sampleRate * 0.88f).toInt(),
                velocity = 0.42f,
                pan = pan,
                timbre = VoiceTimbre.WARM_COUNTER_MARIMBA
            )
        }

        // 4. Steady On-Grid F-Major Lounge Bassline
        val bassRoot = WIZARD_BASS_ROOTS[bar]
        val bassFifth = WIZARD_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.68f).toInt(), 0.80f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> if (bar % 2 == 0) {
                spawnVoice(bassFifth, (sampleRate * 0.48f).toInt(), 0.56f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            8 -> if (bar % 2 == 1) {
                spawnVoice(bassFifth, (sampleRate * 0.56f).toInt(), 0.58f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            12 -> {
                val pickupMidi = if (bar == 7) 48 else bassRoot
                spawnVoice(pickupMidi, (sampleRate * 0.44f).toInt(), 0.48f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }

        // 5. Steady on-beat low-passed lounge brush pulse (Beats 2 & 4, light Beat 3; Steps 2..7)
        if (stepInBar == 4 || stepInBar == 8 || stepInBar == 12) {
            val brushVel = if (stepInBar == 4 || stepInBar == 12) 0.52f else 0.26f
            val pan = if (stepInBar == 4) -0.16f else 0.16f
            spawnVoice(60, (sampleRate * 0.09f).toInt(), brushVel, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    private fun triggerHomeLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 15)
        val stepInBar = step % 16
        val arpChord = HOME_ARP_VOICINGS[bar]

        // 1. Subtle Background Stereo Water-Drop Ripples Over Warm Rhodes Pads & Bass (100% Lead-Free!)
        val arpIdx = homeWaterRippleIndexAt(bar, stepInBar)
        if (arpIdx >= 0) {
            val midi = arpChord[arpIdx % arpChord.size]
            val pan = ((arpIdx % 3) - 1) * 0.28f
            val vel = when (stepInBar) {
                4 -> 0.36f
                6, 8 -> 0.40f
                else -> 0.32f
            }
            spawnVoice(
                midi = midi,
                durationFrames = (sampleRate * 0.74f).toInt(),
                velocity = vel,
                pan = pan,
                timbre = VoiceTimbre.WATER_DROP_PLUCK
            )
        }

        // 2. Smooth On-Grid Aquatic Lounge Bass
        val bassRoot = HOME_BASS_ROOTS[bar]
        val bassFifth = HOME_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.78f).toInt(), 0.76f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> if (bar % 2 == 0) {
                spawnVoice(bassFifth, (sampleRate * 0.54f).toInt(), 0.52f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            8 -> if (bar % 2 == 1) {
                spawnVoice(bassFifth, (sampleRate * 0.58f).toInt(), 0.54f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            12 -> if (bar % 2 == 1) {
                val pickupMidi = if (bar == 7 || bar == 15) 48 else bassFifth
                spawnVoice(pickupMidi, (sampleRate * 0.44f).toInt(), 0.44f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }

        // 3. Whisper-soft steady backbeat brush sway on Beats 2 & 4 (muted to 0 in Settings & Modals)
        if (stepInBar == 4 || stepInBar == 12) {
            val pan = if (stepInBar == 4) -0.15f else 0.15f
            spawnVoice(58, (sampleRate * 0.09f).toInt(), 0.44f, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    /**
     * Calming 72 BPM Lullaby Music-Box & Warm Rhodes theme for Kid OS (8 bars in cozy C major):
     * Sparse, unhurried music-box celesta melody with generous breathing space, soft felt chord
     * swells on Beats 2 & 4, and a whisper-soft whole-note sub-bass cradle (zero percussion).
     */
    private fun triggerKidToyboxLoopStep(step: Int) {
        val clampedStep = step.coerceIn(0, KID_LOOP_SIXTEENTHS - 1)
        val bar = (clampedStep / 16).coerceIn(0, 7)
        val stepInBar = clampedStep % 16
        val arpChord = KID_TOYBOX_ARP_VOICINGS[bar]

        // 1. Soft Lullaby Music-Box Celesta Melody (airy & spacious)
        val leadMidi = KID_TOYBOX_MELODY[clampedStep]
        if (leadMidi > 0) {
            val leadPan = if ((stepInBar / 4) % 2 == 0) -0.10f else 0.10f
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * 1.45f).toInt(),
                velocity = if (stepInBar == 0) 0.48f else 0.40f,
                pan = leadPan,
                timbre = VoiceTimbre.LULLABY_MUSIC_BOX
            )
        }

        // 2. Gentle Warm Felt-Chord Cradle Notes on Beat 2 & Beat 4 (only when lead rests)
        if ((stepInBar == 4 || stepInBar == 12) && leadMidi <= 0) {
            val toneIdx = if (stepInBar == 4) 0 else 1
            val pan = if (stepInBar == 4) -0.18f else 0.18f
            spawnVoice(
                midi = arpChord[toneIdx % arpChord.size],
                durationFrames = (sampleRate * 1.15f).toInt(),
                velocity = 0.24f,
                pan = pan,
                timbre = VoiceTimbre.FELT_ACCOMP_MARIMBA
            )
        }

        // 3. Whisper-Soft Lullaby Whole-Note / Half-Note Bass Cradle (zero bounce/percussion)
        val bassRoot = KID_TOYBOX_BASS_ROOTS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 1.65f).toInt(), 0.46f, 0f, VoiceTimbre.BOUNCY_BASS)
            8 -> if (bar % 2 == 1) {
                spawnVoice(KID_TOYBOX_BASS_FIFTHS[bar], (sampleRate * 1.25f).toInt(), 0.30f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }
    }

    /**
     * Joyful, triumphant Setup-Complete celebration fanfare:
     * Rising cheerful felt-marimba arpeggio (`C4 -> D4 -> F4 -> G4 -> A4 -> C5/F5`) + happy bass
     * walkup (`Bb2 -> C3 -> F2`) blossoming into a bright open `Fmaj9` chord crowned by a cascading
     * warm stereo celebratory chime shimmer before the `0.75s` calm breath into the Home Menu groove.
     */
    private fun triggerOutroStep(outroStep: Int) {
        when (outroStep) {
            0 -> {
                // Upbeat Bbmaj9 launch + first rising marimba fanfare note (C4)
                spawnVoice(46, (sampleRate * 0.52f).toInt(), 0.76f, 0f, VoiceTimbre.BOUNCY_BASS) // Bb2 walkup
                spawnVoice(60, (sampleRate * 0.58f).toInt(), 0.64f, -0.22f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // C4
            }
            1 -> {
                spawnVoice(62, (sampleRate * 0.58f).toInt(), 0.68f, -0.12f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // D4
            }
            2 -> {
                spawnVoice(65, (sampleRate * 0.62f).toInt(), 0.72f, -0.02f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // F4
            }
            3 -> {
                // Dominant C13 lift + rising G4 marimba
                spawnVoice(48, (sampleRate * 0.54f).toInt(), 0.80f, 0f, VoiceTimbre.BOUNCY_BASS) // C3 lift
                spawnVoice(67, (sampleRate * 0.66f).toInt(), 0.76f, 0.08f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // G4
            }
            4 -> {
                spawnVoice(69, (sampleRate * 0.74f).toInt(), 0.80f, 0.16f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // A4
                spawnVoice(65, (sampleRate * 1.25f).toInt(), 0.42f, -0.24f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER) // F4 pre-bloom
            }
            6 -> {
                // Triumphant Bright Fmaj9 Milestone Arrival!
                spawnVoice(41, (sampleRate * 2.30f).toInt(), 0.90f, 0f, VoiceTimbre.BOUNCY_BASS) // F2 home root
                spawnVoice(57, (sampleRate * 1.90f).toInt(), 0.58f, -0.14f, VoiceTimbre.WARM_COUNTER_MARIMBA) // A3 warm body
                spawnVoice(72, (sampleRate * 1.35f).toInt(), 0.82f, -0.10f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // C5 joyful peak
                spawnVoice(77, (sampleRate * 1.45f).toInt(), 0.68f, 0.14f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // F5 tonic crown
                // Cascading warm celebratory chime shimmer chord (F4 -> A4 -> C5 -> E5 -> G5)
                spawnVoice(69, (sampleRate * 2.20f).toInt(), 0.56f, -0.30f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER) // A4
                spawnVoice(72, (sampleRate * 2.25f).toInt(), 0.60f, 0.24f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER)  // C5
            }
            7 -> {
                spawnVoice(76, (sampleRate * 2.25f).toInt(), 0.58f, -0.18f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER) // E5 maj7 glow
            }
            8 -> {
                spawnVoice(79, (sampleRate * 2.35f).toInt(), 0.56f, 0.30f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER)  // G5 bright 9th shimmer
            }
            10 -> {
                // Joyful smiling marimba cadence sparkle (E5 -> G5 -> F5/C5)
                spawnVoice(76, (sampleRate * 0.95f).toInt(), 0.56f, -0.14f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA) // E5
            }
            12 -> {
                spawnVoice(79, (sampleRate * 1.65f).toInt(), 0.58f, 0.16f, VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA)  // G5 joyful 9th smile
                spawnVoice(72, (sampleRate * 1.85f).toInt(), 0.50f, -0.12f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER) // C5 warm ring
                spawnVoice(77, (sampleRate * 1.95f).toInt(), 0.54f, 0.06f, VoiceTimbre.CELEBRATION_CHIME_SHIMMER)  // F5 warm tonic shimmer
            }
        }
    }

    private fun computeOutroPadEnvelope(outroFrame: Int): Float {
        val totalOutroFrames = (OUTRO_SIXTEENTHS * FRAMES_PER_SIXTEENTH).toFloat()
        val holdEndFrame = (15 * FRAMES_PER_SIXTEENTH).toFloat()
        return if (outroFrame <= holdEndFrame) {
            1.0f
        } else {
            val progress = ((outroFrame - holdEndFrame) / (totalOutroFrames - holdEndFrame)).coerceIn(0f, 1f)
            val c = cos(progress * (PI.toFloat() * 0.5f))
            c * c
        }
    }

    private fun spawnVoice(
        midi: Int,
        durationFrames: Int,
        velocity: Float,
        pan: Float,
        timbre: VoiceTimbre
    ) {
        val slot = voices[nextVoiceCursor]
        nextVoiceCursor = (nextVoiceCursor + 1) % voices.size
        val invSr = 1.0 / sampleRate.toDouble()
        slot.freqHz = midiToHz(midi)
        slot.ageFrames = 0
        slot.maxFrames = durationFrames.coerceAtLeast(256)
        slot.velocity = velocity
        slot.pan = pan.coerceIn(-1f, 1f)
        slot.timbre = timbre
        slot.phaseA = 0.0
        slot.phaseB = 0.25 // gentle 90-degree stereo chorus quadrature offset
        slot.env1 = 1f
        slot.env2 = 1f
        slot.env3 = 1f
        slot.pitchEnv = 1f
        when (timbre) {
            VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA -> {
                slot.decay1 = exp(-4.7 * invSr).toFloat()
                slot.decay2 = exp(-13.5 * invSr).toFloat()
                slot.decay3 = exp(-32.0 * invSr).toFloat()
                slot.pitchDecay = exp(-140.0 * invSr).toFloat()
            }
            VoiceTimbre.CELEBRATION_CHIME_SHIMMER -> {
                slot.decay1 = exp(-2.15 * invSr).toFloat()
                slot.decay2 = exp(-4.2 * invSr).toFloat()
                slot.decay3 = exp(-9.5 * invSr).toFloat()
                slot.pitchDecay = 1f
            }
            VoiceTimbre.FELT_ACCOMP_MARIMBA -> {
                slot.decay1 = exp(-6.0 * invSr).toFloat()
                slot.decay2 = exp(-15.5 * invSr).toFloat()
                slot.decay3 = exp(-26.0 * invSr).toFloat()
                slot.pitchDecay = 1f
            }
            VoiceTimbre.WARM_COUNTER_MARIMBA -> {
                slot.decay1 = exp(-4.5 * invSr).toFloat()
                slot.decay2 = exp(-12.0 * invSr).toFloat()
                slot.decay3 = 1f
                slot.pitchDecay = 1f
            }
            VoiceTimbre.WATER_DROP_PLUCK -> {
                slot.decay1 = exp(-6.8 * invSr).toFloat()
                slot.decay2 = exp(-18.0 * invSr).toFloat()
                slot.decay3 = exp(-32.0 * invSr).toFloat()
                slot.pitchDecay = exp(-110.0 * invSr).toFloat()
            }
            VoiceTimbre.BOUNCY_BASS -> {
                slot.decay1 = exp(-4.2 * invSr).toFloat()
                slot.decay2 = exp(-7.6 * invSr).toFloat()
                slot.decay3 = exp(-14.0 * invSr).toFloat()
                slot.pitchDecay = exp(-54.0 * invSr).toFloat()
            }
            VoiceTimbre.SOFT_BRUSH -> {
                slot.decay1 = exp(-48.0 * invSr).toFloat()
                slot.decay2 = 1f
                slot.decay3 = 1f
                slot.pitchDecay = 1f
            }
            VoiceTimbre.LULLABY_MUSIC_BOX -> {
                slot.decay1 = exp(-2.25 * invSr).toFloat()
                slot.decay2 = exp(-6.2 * invSr).toFloat()
                slot.decay3 = exp(-14.0 * invSr).toFloat()
                slot.pitchDecay = 1f
            }
        }
        slot.active = true
        totalSpawnedVoiceCount++
    }

    private fun softClipToPcm16(x: Float): Short {
        val clamped = x.coerceIn(-1.4f, 1.4f)
        val saturated = clamped / (1f + 0.28f * clamped * clamped)
        return (saturated * 30_000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}

// ── Setup Wizard Subtle, Sparse, Catchy Soft-Felt-Marimba Lead (8 Bars = 128 Steps) ────────────────
// Bouncy syncopated 4-note call motifs (steps 0, 3, 6, 10) answered by gentle 2-note sighs (steps 2, 6)
// with ~83% open rest steps (22 notes / 128 steps) so the warm Rhodes pads and bass breathe freely.
private val WIZARD_SUBTLE_LEAD_MELODY = intArrayOf(
    // Bar 1 (Fmaj9): Catchy syncopated rising hook C4 -> D4 -> F4 -> A4
    60, -1, -1, 62,  -1, -1, 65, -1,  -1, -1, 69, -1,  -1, -1, -1, -1,
    // Bar 2 (Dm9): Warm 2-note sigh G4 -> E4 + 2.5 beats of open breathing space
    -1, -1, 67, -1,  -1, -1, 64, -1,  -1, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 3 (Gm9): Answering sequence motif D4 -> F4 -> G4 -> A4
    62, -1, -1, 65,  -1, -1, 67, -1,  -1, -1, 69, -1,  -1, -1, -1, -1,
    // Bar 4 (C13sus4): Spacious 2-note turnaround C5 -> G4 + half-bar breath
    -1, -1, 72, -1,  -1, -1, 67, -1,  -1, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 5 (Fmaj9): Hook returns with warm C5 octave smile C4 -> D4 -> F4 -> C5
    60, -1, -1, 62,  -1, -1, 65, -1,  -1, -1, 72, -1,  -1, -1, -1, -1,
    // Bar 6 (Bbmaj9): Floating answer A4 -> F4 + long open breath
    -1, -1, 69, -1,  -1, -1, 65, -1,  -1, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 7 (Gm9/C9): Gentle 3-note cadence step G4 -> F4 -> E4
    -1, -1, 67, -1,  -1, -1, 65, -1,  -1, -1, 64, -1,  -1, -1, -1, -1,
    // Bar 8 (Fmaj9): Soft tonic F4 settle on Beat 1 + 3.5 full beats of pure breathing room
    65, -1, -1, -1,  -1, -1, -1, -1,  -1, -1, -1, -1,  -1, -1, -1, -1
)

// ── Subtle Even-Grid Background Chord Ripple Patterns ──────────────────────────────────────────────

// Setup Wizard subtle felt-marimba chord ripples (strictly even steps: Beats 2, 3, 4 / 2, 2-&, 3-&)
private val WIZARD_ODD_BAR_RIPPLE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1, -1, -1,
     1, -1, -1, -1,  2, -1, -1, -1
)

private val WIZARD_EVEN_BAR_RIPPLE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1,  1, -1,
    -1, -1,  2, -1, -1, -1, -1, -1
)

// Home Menu subtle stereo water-drop ripples (strictly even steps over warm Rhodes pads & bass; No Lead!)
private val HOME_ODD_BAR_WATER_RIPPLE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1, -1, -1,
     1, -1, -1, -1,  2, -1, -1, -1
)

private val HOME_EVEN_BAR_WATER_RIPPLE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1,  1, -1,
     2, -1, -1, -1, -1, -1, -1, -1
)

// ── Track 1: 8-Bar Setup Wizard Ambient Groove in Cozy F Major ─────────────────────────────────────

private val WIZARD_PAD_CHORDS: Array<IntArray> = arrayOf(
    intArrayOf(53, 57, 60, 64, 67), // Bar 1: Fmaj9
    intArrayOf(50, 53, 57, 60, 64), // Bar 2: Dm9
    intArrayOf(55, 58, 62, 65, 69), // Bar 3: Gm9
    intArrayOf(48, 58, 62, 65, 69), // Bar 4: C13sus4
    intArrayOf(53, 57, 60, 64, 67), // Bar 5: Fmaj9
    intArrayOf(46, 58, 62, 65, 69), // Bar 6: Bbmaj9
    intArrayOf(55, 58, 62, 65, 67), // Bar 7: Gm9/C9
    intArrayOf(53, 57, 60, 64, 67)  // Bar 8: Fmaj9
)

// Joyful IV -> V -> Bright Open Fmaj9 completion fanfare progression
private val OUTRO_LIFT_CHORD_1 = intArrayOf(46, 58, 62, 65, 69)       // Bbmaj9 uplifting launch
private val OUTRO_LIFT_CHORD_2 = intArrayOf(48, 60, 64, 67, 69)       // C13 bright dominant lift
private val OUTRO_BRIGHT_FMAJ9_CHORD = intArrayOf(53, 60, 64, 69, 72) // Bright open Fmaj9 milestone chord

private val WIZARD_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(60, 64, 67), // Bar 1: Fmaj9 ripples (C4, E4, G4)
    intArrayOf(60, 64, 65), // Bar 2: Dm9 ripples (C4, E4, F4)
    intArrayOf(58, 62, 65), // Bar 3: Gm9 ripples (Bb3, D4, F4)
    intArrayOf(62, 65, 69), // Bar 4: C13sus4 ripples (D4, F4, A4)
    intArrayOf(60, 64, 67), // Bar 5: Fmaj9 ripples (C4, E4, G4)
    intArrayOf(62, 65, 69), // Bar 6: Bbmaj9 ripples (D4, F4, A4)
    intArrayOf(58, 62, 64), // Bar 7: Gm9/C9 ripples (Bb3, D4, E4)
    intArrayOf(60, 64, 67)  // Bar 8: Fmaj9 ripples (C4, E4, G4)
)

private val WIZARD_BASS_ROOTS = intArrayOf(41, 50, 43, 48, 41, 46, 43, 41)
private val WIZARD_BASS_FIFTHS = intArrayOf(48, 57, 50, 55, 48, 53, 48, 48)

// ── Track 2: 16-Bar Aquatic Home Menu Ambient Groove (Warm Rhodes, Water-Drop Ripples & Bass) ─────

private val HOME_PAD_CHORDS: Array<IntArray> = arrayOf(
    // Section A (Bars 1..8)
    intArrayOf(53, 57, 60, 64, 67), // Bar 1:  Fmaj9
    intArrayOf(52, 55, 60, 64, 67), // Bar 2:  Am7
    intArrayOf(46, 57, 58, 62, 65), // Bar 3:  Bbmaj9
    intArrayOf(48, 58, 60, 65, 67), // Bar 4:  C13sus4
    intArrayOf(53, 57, 60, 64, 67), // Bar 5:  Fmaj9
    intArrayOf(50, 53, 57, 60, 64), // Bar 6:  Dm9
    intArrayOf(55, 58, 62, 65, 69), // Bar 7:  Gm9/C9
    intArrayOf(53, 57, 60, 64, 67), // Bar 8:  Fmaj9
    // Section B (Bars 9..16)
    intArrayOf(50, 57, 60, 64, 65), // Bar 9:  Dm9
    intArrayOf(52, 57, 60, 64, 67), // Bar 10: Am9
    intArrayOf(46, 58, 62, 65, 69), // Bar 11: Bbmaj9
    intArrayOf(48, 58, 62, 65, 67), // Bar 12: C13sus4
    intArrayOf(57, 60, 64, 65, 69), // Bar 13: Fmaj9/A
    intArrayOf(50, 57, 60, 65, 67), // Bar 14: Dm11
    intArrayOf(55, 58, 62, 65, 69), // Bar 15: Gm9/C9
    intArrayOf(53, 57, 60, 64, 67)  // Bar 16: Fmaj9
)

private val HOME_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(60, 64, 67), // Bar 1:  Fmaj9 water droplets (C4, E4, G4)
    intArrayOf(64, 67, 72), // Bar 2:  Am7 water droplets (E4, G4, C5)
    intArrayOf(62, 65, 69), // Bar 3:  Bbmaj9 water droplets (D4, F4, A4)
    intArrayOf(62, 65, 69), // Bar 4:  C13sus4 water droplets (D4, F4, A4)
    intArrayOf(60, 64, 67), // Bar 5:  Fmaj9 water droplets (C4, E4, G4)
    intArrayOf(64, 67, 69), // Bar 6:  Dm9 water droplets (E4, G4, A4)
    intArrayOf(62, 65, 69), // Bar 7:  Gm9 water droplets (D4, F4, A4)
    intArrayOf(60, 64, 69), // Bar 8:  Fmaj9 water droplets (C4, E4, A4)
    intArrayOf(60, 65, 69), // Bar 9:  Dm9 water droplets (C4, F4, A4)
    intArrayOf(64, 67, 72), // Bar 10: Am9 water droplets (E4, G4, C5)
    intArrayOf(62, 65, 69), // Bar 11: Bbmaj9 water droplets (D4, F4, A4)
    intArrayOf(62, 65, 69), // Bar 12: C13sus4 water droplets (D4, F4, A4)
    intArrayOf(60, 65, 69), // Bar 13: Fmaj9/A water droplets (C4, F4, A4)
    intArrayOf(64, 65, 69), // Bar 14: Dm11 water droplets (E4, F4, A4)
    intArrayOf(62, 65, 67), // Bar 15: Gm9/C9 water droplets (D4, F4, G4)
    intArrayOf(60, 64, 69)  // Bar 16: Fmaj9 water droplets (C4, E4, A4)
)

private val HOME_BASS_ROOTS = intArrayOf(
    41, 45, 46, 48, 41, 50, 43, 41,
    50, 45, 46, 48, 45, 50, 43, 41
)

private val HOME_BASS_FIFTHS = intArrayOf(
    48, 52, 53, 55, 48, 57, 48, 48,
    57, 52, 53, 55, 53, 57, 48, 48
)

// ── Track 3: 8-Bar Calm 72 BPM Lullaby Music-Box & Warm Rhodes for Kid OS (Cozy C Major) ──────────

private val KID_TOYBOX_MELODY = intArrayOf(
    // Bar 1 (Cmaj9): Soft lullaby cradle E5 -> G5 -> C6
    76, -1, -1, -1,  79, -1, -1, -1,  84, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 2 (Am9): Gentle downward sigh B5 -> G5
    -1, -1, 83, -1,  -1, -1, -1, -1,  79, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 3 (Fmaj9): Floating lullaby F5 -> A5 -> G5
    77, -1, -1, -1,  81, -1, -1, -1,  79, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 4 (G13sus4): Soft starlight pause E5 -> D5
    -1, -1, 76, -1,  -1, -1, -1, -1,  74, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 5 (Cmaj9): Warm music-box echo E5 -> G5 -> A5
    76, -1, -1, -1,  79, -1, -1, -1,  81, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 6 (Fmaj6/9): Dreamy lift C6 -> A5
    -1, -1, 84, -1,  -1, -1, -1, -1,  81, -1, -1, -1,  -1, -1, -1, -1,
    // Bar 7 (Dm9/G13): Gentle bedtime cadence G5 -> F5 -> E5
    79, -1, -1, -1,  -1, -1, 77, -1,  -1, -1, 76, -1,  -1, -1, -1, -1,
    // Bar 8 (Cmaj9): Peaceful tonic C5 rest + open quiet tail
    72, -1, -1, -1,  -1, -1, -1, -1,  -1, -1, -1, -1,  -1, -1, -1, -1
)

private val KID_TOYBOX_PAD_CHORDS: Array<IntArray> = arrayOf(
    intArrayOf(48, 55, 60, 64, 67), // Bar 1: Cmaj9
    intArrayOf(57, 60, 64, 67, 71), // Bar 2: Am9
    intArrayOf(53, 57, 60, 64, 67), // Bar 3: Fmaj9
    intArrayOf(55, 60, 62, 65, 69), // Bar 4: G13sus4
    intArrayOf(48, 55, 60, 64, 67), // Bar 5: Cmaj9
    intArrayOf(53, 57, 60, 64, 69), // Bar 6: Fmaj6/9
    intArrayOf(50, 57, 60, 65, 69), // Bar 7: Dm9/G13
    intArrayOf(48, 55, 60, 64, 67)  // Bar 8: Cmaj9
)

private val KID_TOYBOX_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(64, 67, 72), // Bar 1: Cmaj
    intArrayOf(64, 69, 72), // Bar 2: Am7
    intArrayOf(65, 69, 72), // Bar 3: Fmaj
    intArrayOf(65, 67, 71), // Bar 4: G7
    intArrayOf(64, 67, 74), // Bar 5: Cadd9
    intArrayOf(65, 69, 74), // Bar 6: F6/9
    intArrayOf(65, 69, 71), // Bar 7: Dm7/G
    intArrayOf(64, 67, 72)  // Bar 8: Cmaj
)

private val KID_TOYBOX_BASS_ROOTS = intArrayOf(48, 45, 53, 55, 48, 53, 50, 48)
private val KID_TOYBOX_BASS_FIFTHS = intArrayOf(55, 52, 60, 62, 55, 60, 55, 55)
