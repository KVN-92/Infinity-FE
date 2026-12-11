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
    HOME_FOCUSED_PADS;

    val isWizardScene: Boolean
        get() = this in WIZARD_STEP_1..WIZARD_STEP_7

    val isHomeScene: Boolean
        get() = this == HOME_BROWSING || this == HOME_FOCUSED_PADS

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
    }
}

enum class AmbientTrackKind {
    SETUP_WIZARD,
    HOME_LOUNGE
}

/**
 * Pure-Kotlin real-time stereo PCM synthesizer composing two catchy, Nintendo-inspired 87 BPM
 * F-major console lounge tracks with medium-soft rubber-mallet lead articulation, slightly-forward
 * lead presence above warm Rhodes pads (`~3.95 kHz` airy clarity bus), and a click-free 10%
 * (`0.90x`) transient UI sidechain micro-dip:
 *
 * 1. **Setup Wizard Theme ("Sunny Console Shop Bounce" — 8 bars / 128 sixteenths)**:
 *    - Playful eighth-note double-tap & 6th-leap hook (`C5-C5 -> A4 -> F5 ... E5 -> C5`, lifting to
 *      a sunny `G5` 9th peak on the Bar-5 reprise) with cheeky 2-note Beat-4 pickups and a clean
 *      `F4` tonic home resolution
 *    - **Rubber-Mallet Marimba Lead (`~7.5ms–9.5ms` raised-cosine tap)**: stands out slightly forward
 *      above the warm Rhodes pads with airy `2x / 3x / 4x` mallet-tip presence and zero harsh click
 *    - Sample-accurate beat-quantized resolving outro cadence home to `Fmaj9`, followed by an optional
 *      `0.75s` natural breath into a smooth Bar-1 fade-in of the Home Menu aquatic lounge song
 *
 * 2. **Home Menu Aquatic Lounge Theme ("Submerged Maj7 Wave Lounge" — 16 bars / 256 sixteenths)**:
 *    - Rolling syncopated Maj7 aquatic wave hook (`A4-C5 ... E5 ... D5-C5`, lifting to a luminous
 *      `G5` crest in Bar 5) answered in phrase gaps by gently crisp `~6.5ms` water-drop wave echoes
 *      and a contrasting cascading Section-B vibraphone bridge before resolving home to `F4`
 *    - **Rubber-Mallet Liquid Chorus Vibraphone (`~9.5ms–11.5ms` tap)**: stands out equally forward
 *      above the warm Rhodes pads with `5.0 Hz` stereo rotary chorus shimmer
 *    - Live stem softening (`HOME_FOCUSED_PADS`) smoothly tucks the forward vibraphone and water drops
 *      behind warm Rhodes pads inside Settings, modals, and the App Drawer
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
        const val HOME_LOOP_SIXTEENTHS = 256   // 16 bars * 16 sixteenth-notes (A/B aquatic lounge form)
        const val LOOP_SIXTEENTHS = WIZARD_LOOP_SIXTEENTHS

        const val WIZARD_LOOP_TOTAL_FRAMES = WIZARD_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val HOME_LOOP_TOTAL_FRAMES = HOME_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val LOOP_TOTAL_FRAMES = WIZARD_LOOP_TOTAL_FRAMES

        const val OUTRO_SIXTEENTHS = 32 // 2 full bars (~5.52s) warm Fmaj9 concluding motif + natural decay
        const val POST_OUTRO_BREATH_FRAMES = 33_075 // 0.75s calm breath before fading in Home Menu song

        // Calibrated ~-3.6 dB gentler master reference gain so leads stand out cleanly without loud mix fatigue
        const val REFERENCE_GAIN_SCALE = 0.66f

        // Subtle 10% split-second music dip on UI button presses so glassy C/G plucks pop cleanly
        const val UI_MICRO_DUCK_FLOOR = 0.90f
        const val UI_MICRO_DUCK_HOLD_FRAMES = 2_425 // ~55ms hold before smooth ~110ms release

        fun midiToHz(midi: Int): Float =
            (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()

        internal fun wizardLeadMidiAt(step: Int): Int = WIZARD_LEAD_MELODY_128[step]
        internal fun wizardLeadVelocityAt(step: Int): Float = WIZARD_LEAD_VELOCITY_128[step]
        internal fun homeLeadMidiAt(step: Int): Int = HOME_LEAD_MELODY_256[step]
        internal fun homeLeadVelocityAt(step: Int): Float = HOME_LEAD_VELOCITY_256[step]
        internal fun wizardEvenBarRippleIndexAt(stepInBar: Int): Int = WIZARD_EVEN_BAR_RIPPLE_PATTERN[stepInBar]
        internal fun homeEvenBarRippleIndexAt(stepInBar: Int): Int = HOME_EVEN_BAR_WATER_WAVE_PATTERN[stepInBar]

        /**
         * Renders a single isolated lead note in mono float (`-1..1`) for unit verification of the
         * medium-soft rubber-mallet onset (zero early microsecond click, crisp articulation by 12ms).
         */
        internal fun previewIsolatedLeadEnvelope(
            isHomeAquaticLead: Boolean,
            midi: Int = 72,
            velocity: Float = 0.80f,
            frameCount: Int = 4_410
        ): FloatArray {
            val out = FloatArray(frameCount)
            val freqHz = midiToHz(midi)
            val twoPi = 2.0 * PI
            val invSr = 1.0 / SAMPLE_RATE.toDouble()
            var phaseA = 0.0
            for (age in 0 until frameCount) {
                val t = age.toFloat() / SAMPLE_RATE.toFloat()
                if (isHomeAquaticLead) {
                    val attackFrames = 415f + (1f - velocity) * 150f
                    val bloom = rubberMalletAttack(age, attackFrames)
                    val harmBloom = rubberMalletAttack(age, attackFrames * 1.16f)
                    phaseA += freqHz * invSr
                    if (phaseA >= 1.0) phaseA -= 1.0
                    val fundamental = sin(twoPi * phaseA).toFloat() * exp(-t * 2.9f) * bloom
                    val warmOctave = 0.11f * sin(2.0 * twoPi * phaseA).toFloat() * exp(-t * 8.2f) * harmBloom
                    val bellShimmer = 0.115f * sin(4.0 * twoPi * phaseA).toFloat() * exp(-t * 14.5f) * harmBloom
                    out[age] = (fundamental + warmOctave + bellShimmer) * velocity
                } else {
                    val attackFrames = 330f + (1f - velocity) * 140f
                    val bloom = rubberMalletAttack(age, attackFrames)
                    val harmBloom = rubberMalletAttack(age, attackFrames * 1.18f)
                    val w = (twoPi * freqHz * t).toFloat()
                    val body = sin(w) * exp(-t * 5.2f) * bloom
                    val airyOctave = 0.19f * sin(w * 2.0f) * exp(-t * 11.5f) * harmBloom
                    val warmTwelfth = 0.10f * sin(w * 3.0f) * exp(-t * 19.0f) * harmBloom
                    val malletTipAir = 0.060f * sin(w * 3.98f) * exp(-t * 25.0f) * harmBloom
                    out[age] = (body + airyOctave + warmTwelfth + malletTipAir) * velocity
                }
            }
            return out
        }

        private fun rubberMalletAttack(age: Int, attackFrames: Float): Float {
            if (age >= attackFrames) return 1f
            // Single raised-cosine ramp (~7.5ms-10ms): zero click at t=0 with crisp on-beat mallet articulation
            return 0.5f * (1f - cos(PI.toFloat() * age.toFloat() / attackFrames))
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
        var active: Boolean = false
    )

    private enum class VoiceTimbre {
        /** Medium-soft rubber-mallet marimba lead (~7.5ms tap + airy upper presence) for Setup Wizard hook. */
        RUBBER_MALLET_WIZARD_LEAD,
        /** Gentle ~8.4ms marimba ripple answering in Setup Wizard phrase breath windows. */
        FELT_ACCOMP_MARIMBA,
        /** Mellow lower-register marimba harmony cushion for Setup Wizard Steps 4..7. */
        WARM_COUNTER_MARIMBA,
        /** Medium-soft rubber-mallet stereo-chorus vibraphone lead (~9.5ms tap) for Home Menu wave hook. */
        AQUATIC_VIBRAPHONE,
        /** Gently crisp ~6.5ms water-drop wave echoes answering in Home Menu phrase breath windows. */
        WATER_DROP_PLUCK,
        /** Steady on-beat round lounge bass shared across both tracks. */
        BOUNCY_BASS,
        /** Whisper-soft on-beat low-passed brush pulse. */
        SOFT_BRUSH
    }

    private val voices = Array(24) { ActiveNote() }
    private var nextVoiceCursor = 0

    // Even quarter-note (4 sixteenths = 1 beat = 30,412 frames at 87 BPM) stereo room / water-reflection echo
    // so reflections lock cleanly onto the steady eighth/quarter groove without off-kilter 16th bounces!
    private val delayFrames = FRAMES_PER_SIXTEENTH * 4
    private val delayLeft = FloatArray(delayFrames)
    private val delayRight = FloatArray(delayFrames)
    private var delayWriteIdx = 0
    private var echoLpLeft = 0f
    private var echoLpRight = 0f

    // Split Dual-Bus Voice Filters:
    // 1) Warm Accompaniment Bus (~1.85 kHz gentle LPF for accompaniment marimba, bass, brush)
    private var warmBusLpL = 0f
    private var warmBusLpR = 0f
    // 2) Airy Lead Presence Bus (~3.95 kHz crisp upper presence & air so both leads stand out over Rhodes pads)
    private var openLeadLpL = 0f
    private var openLeadLpR = 0f
    private var brushNoiseLp = 0f

    // Continuous phase accumulators for click-free warm stereo Rhodes lounge pad oscillators (5 chord tones)
    private val padPhasesA = DoubleArray(5)
    private val padPhasesB = DoubleArray(5)
    private val padCurrentFreqs = FloatArray(5) { idx -> midiToHz(WIZARD_PAD_CHORDS[0][idx]) }
    private var padLfoPhase = 0.0
    private var aquaticMotorPhase = 0.0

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

    private var targetLeadAndArpGain = 0f
    private var currentLeadAndArpGain = 0f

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
            else -> activeTrack
        }
        if (desiredTrack != activeTrack) {
            switchTrackTransport(desiredTrack)
        } else if (currentScene == AmbientMusicScene.SILENT && scene.isHomeScene && currentPadGain <= 0.002f) {
            loopFrameCursor = 0
            lastTriggeredStep = -1
        }

        currentScene = scene
        applySceneTargetGains(scene)
    }

    /**
     * Arms the Setup Wizard's resolving outro cadence to trigger cleanly on the very next 87 BPM
     * beat boundary, optionally transitioning into [nextSceneAfterBreath] after a `0.75s` breath.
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
        targetPadGain = 0.94f
        targetLeadAndArpGain = 0.98f
        targetBassGain = 0.88f
        targetWarmLayerGain = 0.86f
    }

    fun isActivelyRendering(): Boolean {
        if (isOutroPlaying || isOutroArmed || isPostOutroBreath) return !isOutroCompleted
        if (currentScene != AmbientMusicScene.SILENT && targetMasterVolume > 0.001f) return true
        val residual = currentMasterVolume *
            (currentPadGain + currentLeadAndArpGain + currentBassGain + currentWarmLayerGain)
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
        voices.forEach { it.active = false }
        delayLeft.fill(0f)
        delayRight.fill(0f)
        echoLpLeft = 0f
        echoLpRight = 0f
        warmBusLpL = 0f
        warmBusLpR = 0f
        openLeadLpL = 0f
        openLeadLpR = 0f
        brushNoiseLp = 0f
    }

    private fun switchTrackTransport(newTrack: AmbientTrackKind) {
        activeTrack = newTrack
        loopFrameCursor = 0
        lastTriggeredStep = -1
        voices.forEach { it.active = false }
        val initialChord = if (newTrack == AmbientTrackKind.HOME_LOUNGE) {
            HOME_PAD_CHORDS[0]
        } else {
            WIZARD_PAD_CHORDS[0]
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
                    targetLeadAndArpGain = 0f
                    targetBassGain = 0f
                    targetWarmLayerGain = 0f
                }
            }
            AmbientMusicScene.WIZARD_STEP_1 -> {
                targetPadGain = 0.90f
                targetLeadAndArpGain = 0.94f
                targetBassGain = 0.28f
                targetWarmLayerGain = 0.0f
            }
            AmbientMusicScene.WIZARD_STEP_2 -> {
                targetPadGain = 0.92f
                targetLeadAndArpGain = 0.96f
                targetBassGain = 0.72f
                targetWarmLayerGain = 0.18f
            }
            AmbientMusicScene.WIZARD_STEP_3 -> {
                targetPadGain = 0.94f
                targetLeadAndArpGain = 0.98f
                targetBassGain = 0.84f
                targetWarmLayerGain = 0.36f
            }
            AmbientMusicScene.WIZARD_STEP_4 -> {
                targetPadGain = 0.96f
                targetLeadAndArpGain = 0.99f
                targetBassGain = 0.90f
                targetWarmLayerGain = 0.56f
            }
            AmbientMusicScene.WIZARD_STEP_5 -> {
                targetPadGain = 0.98f
                targetLeadAndArpGain = 1.0f
                targetBassGain = 0.94f
                targetWarmLayerGain = 0.74f
            }
            AmbientMusicScene.WIZARD_STEP_6 -> {
                targetPadGain = 0.98f
                targetLeadAndArpGain = 1.0f
                targetBassGain = 0.98f
                targetWarmLayerGain = 0.88f
            }
            AmbientMusicScene.WIZARD_STEP_7 -> {
                targetPadGain = 0.98f
                targetLeadAndArpGain = 1.0f
                targetBassGain = 1.0f
                targetWarmLayerGain = 1.0f
            }
            AmbientMusicScene.HOME_BROWSING -> {
                // Equal forward lead presence across Setup Wizard and Home Menu over warm Rhodes pads
                targetPadGain = 0.92f
                targetLeadAndArpGain = 0.96f
                targetBassGain = 0.78f
                targetWarmLayerGain = 0.64f
            }
            AmbientMusicScene.HOME_FOCUSED_PADS -> {
                // Soften aquatic vibraphone & water drops back behind warm Rhodes pads inside Settings & modals
                targetPadGain = 0.80f
                targetLeadAndArpGain = 0.14f
                targetBassGain = 0.36f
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
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate.toDouble()

        for (frame in 0 until frameCount) {
            currentMasterVolume += (targetMasterVolume - currentMasterVolume) * masterSmoothCoeff
            currentPadGain += (targetPadGain - currentPadGain) * stemSmoothCoeff
            currentLeadAndArpGain += (targetLeadAndArpGain - currentLeadAndArpGain) * stemSmoothCoeff
            currentBassGain += (targetBassGain - currentBassGain) * stemSmoothCoeff
            currentWarmLayerGain += (targetWarmLayerGain - currentWarmLayerGain) * stemSmoothCoeff

            // Update click-free 10% transient UI sidechain micro-dip
            if (uiDuckHoldRemainingFrames > 0) {
                uiDuckHoldRemainingFrames--
                currentUiDuckMultiplier += (UI_MICRO_DUCK_FLOOR - currentUiDuckMultiplier) * 0.0085f
            } else {
                currentUiDuckMultiplier += (1.0f - currentUiDuckMultiplier) * 0.00085f
            }

            // Advance stereo rotary vibrato/tremolo motor (~5.0 Hz liquid shimmer) for Home vibraphone
            aquaticMotorPhase += 5.00 * invSampleRate
            if (aquaticMotorPhase >= 1.0) aquaticMotorPhase -= 1.0
            val vibeTremL = 0.85f + 0.15f * sin(twoPi * aquaticMotorPhase).toFloat()
            val vibeTremR = 0.85f + 0.15f * cos(twoPi * aquaticMotorPhase).toFloat()
            val vibeChorusDetune = (0.0019 * sin(twoPi * aquaticMotorPhase)).toFloat()

            // 1. Check beat-quantized outro handoff
            if (isOutroArmed && !isOutroPlaying) {
                val atBeatBoundary = (loopFrameCursor % FRAMES_PER_BEAT) == 0
                if (atBeatBoundary) {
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
                    targetLeadAndArpGain = 0f
                    targetBassGain = 0f
                    targetWarmLayerGain = 0f
                    targetChord = OUTRO_FINAL_CHORD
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
                    targetChord = if (outroStep < 4) OUTRO_PICKUP_CHORD else OUTRO_FINAL_CHORD
                    padEnvelope = computeOutroPadEnvelope(outroFrameCursor)
                    outroFrameCursor++
                }
            } else if (isPostOutroBreath) {
                targetChord = OUTRO_FINAL_CHORD
                padEnvelope = 0f
                breathFramesRemaining--
                if (breathFramesRemaining <= 0) {
                    isPostOutroBreath = false
                    val nextScene = postOutroTargetScene
                    if (nextScene.isHomeScene) {
                        switchTrackTransport(AmbientTrackKind.HOME_LOUNGE)
                        currentPadGain = 0f
                        currentLeadAndArpGain = 0f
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
            } else if (!isOutroCompleted && (currentScene != AmbientMusicScene.SILENT || currentPadGain > 0.01f || currentLeadAndArpGain > 0.01f)) {
                val totalLoopFrames = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) {
                    HOME_LOOP_TOTAL_FRAMES
                } else {
                    WIZARD_LOOP_TOTAL_FRAMES
                }
                val step = loopFrameCursor / FRAMES_PER_SIXTEENTH
                if (step != lastTriggeredStep) {
                    lastTriggeredStep = step
                    if (activeTrack == AmbientTrackKind.HOME_LOUNGE) {
                        triggerHomeLoopStep(step)
                    } else {
                        triggerWizardLoopStep(step)
                    }
                }
                targetChord = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) {
                    val bar = (step / 16).coerceIn(0, 15)
                    HOME_PAD_CHORDS[bar]
                } else {
                    val bar = (step / 16).coerceIn(0, 7)
                    WIZARD_PAD_CHORDS[bar]
                }
                val posInBar = (loopFrameCursor % (16 * FRAMES_PER_SIXTEENTH)).toFloat() /
                    (16f * FRAMES_PER_SIXTEENTH)
                padEnvelope = 0.88f + 0.12f * sin(posInBar * PI.toFloat())
                loopFrameCursor++
                if (loopFrameCursor >= totalLoopFrames) {
                    loopFrameCursor = 0
                    lastTriggeredStep = -1
                }
            } else {
                targetChord = OUTRO_FINAL_CHORD
                padEnvelope = 0f
            }

            // 3. Synthesize warm stereo Rhodes lounge pad bed (trimmed slightly to 0.162f so leads shine just above)
            var padL = 0f
            var padR = 0f
            if (currentPadGain > 0.001f && padEnvelope > 0.001f) {
                padLfoPhase += 1.15 * invSampleRate
                if (padLfoPhase >= 1.0) padLfoPhase -= 1.0
                val chorusMod = (0.0016 * sin(twoPi * padLfoPhase)).toFloat()

                for (c in 0 until 5) {
                    val desiredHz = midiToHz(targetChord[c])
                    padCurrentFreqs[c] += (desiredHz - padCurrentFreqs[c]) * 0.0012f
                    val baseHz = padCurrentFreqs[c]

                    val incA = (baseHz * (1f - chorusMod)) * invSampleRate
                    val incB = (baseHz * (1f + chorusMod)) * invSampleRate
                    padPhasesA[c] += incA
                    if (padPhasesA[c] >= 1.0) padPhasesA[c] -= 1.0
                    padPhasesB[c] += incB
                    if (padPhasesB[c] >= 1.0) padPhasesB[c] -= 1.0

                    val oscA = sin(twoPi * padPhasesA[c]).toFloat() +
                        0.12f * sin(2.0 * twoPi * padPhasesA[c]).toFloat()
                    val oscB = sin(twoPi * padPhasesB[c]).toFloat() +
                        0.12f * sin(2.0 * twoPi * padPhasesB[c]).toFloat()

                    val noteWeight = if (c == 0) 0.25f else 0.185f
                    val stereoSpread = (c - 2) * 0.14f
                    padL += (oscA * (0.55f - stereoSpread * 0.5f) + oscB * 0.25f) * noteWeight
                    padR += (oscB * (0.55f + stereoSpread * 0.5f) + oscA * 0.25f) * noteWeight
                }
                val padGain = currentPadGain * padEnvelope * 0.162f
                padL *= padGain
                padR *= padGain
            }

            // 4. Synthesize active polyphonic voices with medium-soft rubber-mallet attacks & forward lead presence
            var echoSendL = 0f
            var echoSendR = 0f
            var warmVoicesL = 0f
            var warmVoicesR = 0f
            var openLeadVoicesL = 0f
            var openLeadVoicesR = 0f

            for (vIdx in voices.indices) {
                val v = voices[vIdx]
                if (!v.active) continue
                val age = v.ageFrames
                if (age >= v.maxFrames) {
                    v.active = false
                    continue
                }
                val t = age.toFloat() / sampleRate.toFloat()
                val remaining = v.maxFrames - age
                val tailFade = if (remaining < 520) remaining / 520f else 1f

                val leftPan = (0.5f * (1f - v.pan)).coerceIn(0.12f, 0.88f)
                val rightPan = (0.5f * (1f + v.pan)).coerceIn(0.12f, 0.88f)

                when (v.timbre) {
                    VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD -> {
                        // Medium-soft rubber mallet tap (~7.5ms-9.5ms) + crisp airy upper presence standing just above pads
                        val attackFrames = 330f + (1f - v.velocity) * 140f
                        val bloom = rubberMalletAttack(age, attackFrames)
                        val harmBloom = rubberMalletAttack(age, attackFrames * 1.18f)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val body = sin(w) * exp(-t * 5.2f) * bloom
                        val airyOctave = 0.19f * sin(w * 2.0f) * exp(-t * 11.5f) * harmBloom
                        val warmTwelfth = 0.10f * sin(w * 3.0f) * exp(-t * 19.0f) * harmBloom
                        val malletTipAir = 0.060f * sin(w * 3.98f) * exp(-t * 25.0f) * harmBloom
                        val sample = (body + airyOctave + warmTwelfth + malletTipAir) *
                            v.velocity * tailFade * 0.232f * currentLeadAndArpGain
                        val sL = sample * leftPan * 1.32f
                        val sR = sample * rightPan * 1.32f
                        openLeadVoicesL += sL
                        openLeadVoicesR += sR
                        echoSendL += sL * 0.90f
                        echoSendR += sR * 0.90f
                    }
                    VoiceTimbre.FELT_ACCOMP_MARIMBA -> {
                        // Gently crisp ~8.4ms marimba ripple answering in Setup Wizard breath windows
                        val bloom = rubberMalletAttack(age, 370f)
                        val harmBloom = rubberMalletAttack(age, 440f)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val body = sin(w) * exp(-t * 6.0f) * bloom
                        val hollowOctave = 0.14f * sin(w * 2.0f) * exp(-t * 15.5f) * harmBloom
                        val gentleTip = 0.045f * sin(w * 3.0f) * exp(-t * 26.0f) * harmBloom
                        val sample = (body + hollowOctave + gentleTip) *
                            v.velocity * tailFade * 0.186f * currentLeadAndArpGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.85f
                        echoSendR += sR * 0.85f
                    }
                    VoiceTimbre.WARM_COUNTER_MARIMBA -> {
                        val bloom = rubberMalletAttack(age, 480f)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val fundamental = sin(w) * exp(-t * 4.5f)
                        val warmSecond = 0.10f * sin(w * 2.0f) * exp(-t * 12.0f)
                        val sample = (fundamental + warmSecond) *
                            v.velocity * bloom * tailFade * 0.165f * currentWarmLayerGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.78f
                        echoSendR += sR * 0.78f
                    }
                    VoiceTimbre.AQUATIC_VIBRAPHONE -> {
                        // Medium-soft rubber mallet tap (~9.5ms-11.5ms) + rotary chorus vibraphone standing equally forward
                        val attackFrames = 415f + (1f - v.velocity) * 150f
                        val bloom = rubberMalletAttack(age, attackFrames)
                        val harmBloom = rubberMalletAttack(age, attackFrames * 1.16f)

                        v.phaseA += (v.freqHz * (1f - vibeChorusDetune)) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        v.phaseB += (v.freqHz * (1f + vibeChorusDetune)) * invSampleRate
                        if (v.phaseB >= 1.0) v.phaseB -= 1.0

                        val sustainEnv = exp(-t * 2.9f) * bloom
                        val warmOctEnv = exp(-t * 8.2f) * harmBloom
                        val bellShimmerEnv = exp(-t * 14.5f) * harmBloom
                        val barA = sin(twoPi * v.phaseA).toFloat() * sustainEnv +
                            0.11f * sin(2.0 * twoPi * v.phaseA).toFloat() * warmOctEnv +
                            0.115f * sin(4.0 * twoPi * v.phaseA).toFloat() * bellShimmerEnv
                        val barB = sin(twoPi * v.phaseB).toFloat() * sustainEnv +
                            0.11f * sin(2.0 * twoPi * v.phaseB).toFloat() * warmOctEnv +
                            0.115f * sin(4.0 * twoPi * v.phaseB).toFloat() * bellShimmerEnv

                        val env = v.velocity * tailFade * 0.226f * currentLeadAndArpGain
                        val sL = barA * vibeTremL * env * leftPan * 1.34f
                        val sR = barB * vibeTremR * env * rightPan * 1.34f
                        openLeadVoicesL += sL
                        openLeadVoicesR += sR
                        echoSendL += sL * 1.08f
                        echoSendR += sR * 1.08f
                    }
                    VoiceTimbre.WATER_DROP_PLUCK -> {
                        // Gently crisp ~6.5ms-8ms water-drop ripple answering cleanly in Home breath windows
                        val attackFrames = 285f + (1f - v.velocity) * 90f
                        val bloom = rubberMalletAttack(age, attackFrames)
                        val harmBloom = rubberMalletAttack(age, attackFrames * 1.18f)
                        val dropletPitch = 1.0f - 0.025f * exp(-t * 112.0f)
                        v.phaseA += (v.freqHz * dropletPitch) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val dropBody = sin(twoPi * v.phaseA).toFloat() * exp(-t * 7.0f) * bloom
                        val glassySecond = 0.17f * sin(2.0 * twoPi * v.phaseA).toFloat() * exp(-t * 18.0f) * harmBloom
                        val dropletSheen = 0.070f * sin(3.0 * twoPi * v.phaseA).toFloat() * exp(-t * 32.0f) * harmBloom
                        val sample = (dropBody + glassySecond + dropletSheen) *
                            v.velocity * tailFade * 0.186f * currentLeadAndArpGain
                        val sL = sample * leftPan * 1.30f
                        val sR = sample * rightPan * 1.30f
                        openLeadVoicesL += sL
                        openLeadVoicesR += sR
                        echoSendL += sL * 1.16f
                        echoSendR += sR * 1.16f
                    }
                    VoiceTimbre.BOUNCY_BASS -> {
                        val bloom = rubberMalletAttack(age, 260f)
                        val pitchEnv = 1f + 0.09f * exp(-t * 54.0f)
                        val w = (twoPi * v.freqHz * pitchEnv * t).toFloat()
                        val sub = sin(w) * exp(-t * 4.2f)
                        val warm2nd = 0.24f * sin(w * 2.0f) * exp(-t * 7.6f)
                        val soft3rd = 0.06f * sin(w * 3.0f) * exp(-t * 14.0f)
                        val sample = (sub + warm2nd + soft3rd) *
                            v.velocity * bloom * tailFade * 0.29f * currentBassGain
                        warmVoicesL += sample * 0.66f
                        warmVoicesR += sample * 0.66f
                    }
                    VoiceTimbre.SOFT_BRUSH -> {
                        val bloom = rubberMalletAttack(age, 180f)
                        noiseState = (noiseState * 6364136223846793005L + 1442695040888963407L)
                        val white = ((noiseState ushr 33).toInt() / 1073741824f) - 1f
                        brushNoiseLp += (white - brushNoiseLp) * 0.15f
                        val env = exp(-t * 48.0f)
                        val sample = brushNoiseLp * env * v.velocity * bloom * tailFade * 0.038f * currentWarmLayerGain
                        warmVoicesL += sample * leftPan * 1.28f
                        warmVoicesR += sample * rightPan * 1.28f
                    }
                }

                v.ageFrames = age + 1
            }

            // Apply split dual-bus filters:
            // - Warm Accompaniment Bus (~1.85 kHz LPF keeps accompaniment & bass velvety)
            warmBusLpL += (warmVoicesL - warmBusLpL) * 0.24f
            warmBusLpR += (warmVoicesR - warmBusLpR) * 0.24f
            // - Airy Lead Presence Bus (~3.95 kHz crisp upper presence & air so both leads stand out clearly)
            openLeadLpL += (openLeadVoicesL - openLeadLpL) * 0.53f
            openLeadLpR += (openLeadVoicesR - openLeadLpR) * 0.53f

            // 5. Even on-beat stereo room / aquatic water-reflection echo
            val echoLpCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) 0.29f else 0.24f
            val echoFeedback = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) 0.27f else 0.22f
            val echoOutL = delayLeft[delayWriteIdx]
            val echoOutR = delayRight[delayWriteIdx]
            echoLpLeft += ((echoSendR * 0.32f + echoOutR * echoFeedback) - echoLpLeft) * echoLpCoeff
            echoLpRight += ((echoSendL * 0.32f + echoOutL * echoFeedback) - echoLpRight) * echoLpCoeff
            delayLeft[delayWriteIdx] = echoLpLeft
            delayRight[delayWriteIdx] = echoLpRight
            delayWriteIdx++
            if (delayWriteIdx >= delayFrames) delayWriteIdx = 0

            // 6. Calibrated master mix + subtle 10% transient UI micro-duck + soft saturator
            val gain = currentMasterVolume * REFERENCE_GAIN_SCALE * currentUiDuckMultiplier
            val mixL = (padL + warmBusLpL + openLeadLpL + echoOutL * 0.50f) * gain
            val mixR = (padR + warmBusLpR + openLeadLpR + echoOutR * 0.50f) * gain

            outStereoPcm[frame * 2] = softClipToPcm16(mixL)
            outStereoPcm[frame * 2 + 1] = softClipToPcm16(mixR)
        }
    }

    private fun triggerWizardLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 7)
        val stepInBar = step % 16
        val arpChord = WIZARD_ARP_VOICINGS[bar]

        // 1. Gently Crisp Marimba Ripples in Even-Bar Phrase Breath Windows (Beats 2 & 3 = steps 4, 8)
        //    before the cheeky Beat-4 (steps 12, 14) lead pickup launches the next hook!
        val isBreathBar = (bar % 2 == 1)
        if (isBreathBar) {
            val arpIdx = WIZARD_EVEN_BAR_RIPPLE_PATTERN[stepInBar]
            if (arpIdx >= 0) {
                val midi = arpChord[arpIdx % arpChord.size]
                val pan = if (stepInBar == 4) -0.22f else 0.22f
                val vel = if (stepInBar == 8) 0.46f else 0.40f
                spawnVoice(
                    midi = midi,
                    durationFrames = (sampleRate * 0.58f).toInt(),
                    velocity = vel,
                    pan = pan,
                    timbre = VoiceTimbre.FELT_ACCOMP_MARIMBA
                )
            }
        }

        // 2. Catchy Wii-Shop-Inspired Double-Tap & 6th-Leap Marimba Hook (Slightly Forward + Rubber-Mallet Tap)
        val leadMidi = WIZARD_LEAD_MELODY_128[step]
        if (leadMidi > 0) {
            val leadVel = WIZARD_LEAD_VELOCITY_128[step]
            val pan = if (bar % 4 < 2) 0.13f else -0.13f
            val noteSeconds = when (stepInBar) {
                0, 2, 14 -> 0.42f // snappy eighth-note double-taps & pickups
                else -> 0.78f     // singing leaps & phrase landings
            }
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * noteSeconds).toInt(),
                velocity = leadVel,
                pan = pan,
                timbre = VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD
            )
            // Warm lower harmony cushion on main hook downbeats & leaps (Steps 4..7 progressive fullness)
            if (!isBreathBar && (stepInBar == 0 || stepInBar == 6)) {
                val warmCounterMidi = arpChord[if (stepInBar == 0) 0 else 1]
                spawnVoice(
                    midi = warmCounterMidi,
                    durationFrames = (sampleRate * 0.84f).toInt(),
                    velocity = leadVel * 0.54f,
                    pan = -pan * 1.25f,
                    timbre = VoiceTimbre.WARM_COUNTER_MARIMBA
                )
            }
        }

        // 3. Bouncy On-Grid Eighth/Quarter F-Major Lounge Bassline
        val bassRoot = WIZARD_BASS_ROOTS[bar]
        val bassFifth = WIZARD_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.66f).toInt(), 0.80f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> if (!isBreathBar) {
                // Locks in with the catchy &-of-2 sixth leap!
                spawnVoice(bassFifth, (sampleRate * 0.48f).toInt(), 0.56f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            8 -> if (isBreathBar) {
                spawnVoice(bassFifth, (sampleRate * 0.56f).toInt(), 0.58f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            12 -> {
                val pickupMidi = if (bar == 7) 48 else bassRoot
                spawnVoice(pickupMidi, (sampleRate * 0.44f).toInt(), 0.50f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }

        // 4. Steady on-beat low-passed lounge brush pulse (Beats 2 & 4, light Beat 3; Steps 2..7)
        if (stepInBar == 4 || stepInBar == 8 || stepInBar == 12) {
            val brushVel = if (stepInBar == 4 || stepInBar == 12) 0.54f else 0.26f
            val pan = if (stepInBar == 4) -0.16f else 0.16f
            spawnVoice(60, (sampleRate * 0.09f).toInt(), brushVel, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    private fun triggerHomeLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 15)
        val stepInBar = step % 16
        val arpChord = HOME_ARP_VOICINGS[bar]

        // 1. Gently Crisp Water-Drop Wave Echoes in Even-Bar Breath Windows (steps 4, 6, 8)
        //    conversing across stereo before the Beat-4 (steps 12, 14) vibraphone pickup!
        val isBreathBar = (bar % 2 == 1)
        if (isBreathBar) {
            val arpIdx = HOME_EVEN_BAR_WATER_WAVE_PATTERN[stepInBar]
            if (arpIdx >= 0) {
                val midi = arpChord[arpIdx % arpChord.size]
                val pan = ((arpIdx % 3) - 1) * 0.28f
                val vel = when (stepInBar) {
                    4 -> 0.38f
                    6 -> 0.44f
                    else -> 0.36f
                }
                spawnVoice(
                    midi = midi,
                    durationFrames = (sampleRate * 0.72f).toInt(),
                    velocity = vel,
                    pan = pan,
                    timbre = VoiceTimbre.WATER_DROP_PLUCK
                )
            }
        }

        // 2. Catchy Syncopated Maj7 Aquatic Wave Vibraphone Hook + Section-B Cascading Bridge
        val leadMidi = HOME_LEAD_MELODY_256[step]
        if (leadMidi > 0) {
            val leadVel = HOME_LEAD_VELOCITY_256[step]
            val pan = if ((bar % 4) < 2) 0.13f else -0.13f
            val noteSeconds = if (stepInBar == 14) 0.48f else 1.06f
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * noteSeconds).toInt(),
                velocity = leadVel,
                pan = pan,
                timbre = VoiceTimbre.AQUATIC_VIBRAPHONE
            )
            // Lush lower-sixth/third vibraphone harmony bloom in Section B (Bars 9..16)
            if (bar >= 8 && !isBreathBar && (stepInBar == 0 || stepInBar == 6 || stepInBar == 10)) {
                val harmMidi = arpChord[if (stepInBar == 0) 0 else 1]
                spawnVoice(
                    midi = harmMidi,
                    durationFrames = (sampleRate * 1.10f).toInt(),
                    velocity = leadVel * 0.48f,
                    pan = -pan * 1.25f,
                    timbre = VoiceTimbre.AQUATIC_VIBRAPHONE
                )
            }
        }

        // 3. Smooth Syncopated Eighth-Pocket Aquatic Lounge Bass
        val bassRoot = HOME_BASS_ROOTS[bar]
        val bassFifth = HOME_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.76f).toInt(), 0.76f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> if (!isBreathBar) {
                // Cushions the dreamy &-of-2 Maj7 vibraphone wave crest!
                spawnVoice(bassFifth, (sampleRate * 0.54f).toInt(), 0.52f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            8 -> if (isBreathBar) {
                spawnVoice(bassFifth, (sampleRate * 0.58f).toInt(), 0.54f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            12 -> if (isBreathBar) {
                val pickupMidi = if (bar == 7 || bar == 15) 48 else bassFifth
                spawnVoice(pickupMidi, (sampleRate * 0.44f).toInt(), 0.44f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }

        // 4. Whisper-soft steady backbeat brush sway on Beats 2 & 4 (muted to 0 in Settings & Modals)
        if (stepInBar == 4 || stepInBar == 12) {
            val pan = if (stepInBar == 4) -0.15f else 0.15f
            spawnVoice(58, (sampleRate * 0.09f).toInt(), 0.44f, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    /**
     * Setup Wizard's catchy on-grid resolving F-Major cadence (`G4 -> A4 -> C5 -> F5/F4` home)
     * articulated with the medium-soft rubber-mallet marimba before the `0.75s` breath into Home.
     */
    private fun triggerOutroStep(outroStep: Int) {
        when (outroStep) {
            0 -> {
                spawnVoice(48, (sampleRate * 0.60f).toInt(), 0.72f, 0f, VoiceTimbre.BOUNCY_BASS) // C3
                spawnVoice(67, (sampleRate * 0.52f).toInt(), 0.76f, -0.14f, VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD) // G4
            }
            2 -> {
                spawnVoice(69, (sampleRate * 0.50f).toInt(), 0.72f, 0.12f, VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD) // A4
            }
            4 -> {
                spawnVoice(41, (sampleRate * 1.80f).toInt(), 0.84f, 0f, VoiceTimbre.BOUNCY_BASS) // F2 home root
                spawnVoice(57, (sampleRate * 1.50f).toInt(), 0.58f, 0f, VoiceTimbre.WARM_COUNTER_MARIMBA) // A3
                spawnVoice(65, (sampleRate * 1.35f).toInt(), 0.82f, -0.16f, VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD) // F4 home tonic
                spawnVoice(72, (sampleRate * 1.35f).toInt(), 0.68f, 0.16f, VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD) // C5
            }
            8 -> {
                spawnVoice(69, (sampleRate * 1.15f).toInt(), 0.56f, -0.16f, VoiceTimbre.FELT_ACCOMP_MARIMBA) // A4 gentle answer
            }
            12 -> {
                spawnVoice(60, (sampleRate * 1.65f).toInt(), 0.48f, -0.14f, VoiceTimbre.WARM_COUNTER_MARIMBA) // C4
                spawnVoice(77, (sampleRate * 1.70f).toInt(), 0.62f, 0.14f, VoiceTimbre.RUBBER_MALLET_WIZARD_LEAD) // High F5 sparkle!
            }
        }
    }

    private fun computeOutroPadEnvelope(outroFrame: Int): Float {
        val totalOutroFrames = (OUTRO_SIXTEENTHS * FRAMES_PER_SIXTEENTH).toFloat()
        val holdEndFrame = (12 * FRAMES_PER_SIXTEENTH).toFloat()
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
        slot.freqHz = midiToHz(midi)
        slot.ageFrames = 0
        slot.maxFrames = durationFrames.coerceAtLeast(256)
        slot.velocity = velocity
        slot.pan = pan.coerceIn(-1f, 1f)
        slot.timbre = timbre
        slot.phaseA = 0.0
        slot.phaseB = 0.0
        slot.active = true
    }

    private fun softClipToPcm16(x: Float): Short {
        val clamped = x.coerceIn(-1.4f, 1.4f)
        val saturated = clamped / (1f + 0.28f * clamped * clamped)
        return (saturated * 30_000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}

// ── Conversational Phrase-Gap Ripple Patterns (Zero Collision With Lead Hook or Beat-4 Pickups!) ──

// Wizard breath bars: gentle marimba ripples on Beat 2 (step 4) and Beat 3 (step 8)
private val WIZARD_EVEN_BAR_RIPPLE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1, -1, -1,
     1, -1, -1, -1, -1, -1, -1, -1
)

// Home aquatic breath bars: 3-droplet ascending water wave on steps 4, 6, 8 (Beats 2, 2-&, 3)
private val HOME_EVEN_BAR_WATER_WAVE_PATTERN = intArrayOf(
    -1, -1, -1, -1,  0, -1,  1, -1,
     2, -1, -1, -1, -1, -1, -1, -1
)

// ── Track 1: 8-Bar Setup Wizard Theme ("Sunny Console Shop Bounce" in Cozy F Major, 87 BPM) ──────

private val WIZARD_PAD_CHORDS: Array<IntArray> = arrayOf(
    intArrayOf(53, 57, 60, 64, 67), // Bar 1: Fmaj9    (Signature Double-Tap & 6th-Leap Hook)
    intArrayOf(50, 53, 57, 60, 64), // Bar 2: Dm9      (Ripple Answer + Cheeky 2-Note Pickup)
    intArrayOf(55, 58, 62, 65, 69), // Bar 3: Gm9      (Answering Double-Tap Bounce)
    intArrayOf(48, 58, 62, 65, 69), // Bar 4: C13sus4  (Ripple Answer + Turnaround Pickup)
    intArrayOf(53, 57, 60, 64, 67), // Bar 5: Fmaj9    (Hook Reprise w/ Sunny High-G5 Lift!)
    intArrayOf(46, 58, 62, 65, 69), // Bar 6: Bbmaj9   (Warm Subdominant Ripple + Pickup)
    intArrayOf(55, 58, 62, 65, 67), // Bar 7: Gm9/C9   (Bouncy Roll Home)
    intArrayOf(53, 57, 60, 64, 67)  // Bar 8: Fmaj9    (Clean F4 Tonic Resolution + Loop Pickup)
)

private val OUTRO_PICKUP_CHORD = intArrayOf(48, 58, 62, 65, 69) // C13sus4 warm cadence pickup
private val OUTRO_FINAL_CHORD = intArrayOf(53, 57, 60, 64, 67)  // Fmaj9 home resolution

private val WIZARD_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(60, 64, 67), // Bar 1: Fmaj9 harmony cushion (C4, E4, G4)
    intArrayOf(60, 64, 65), // Bar 2: Dm9 breath ripples (C4, E4)
    intArrayOf(58, 62, 65), // Bar 3: Gm9 harmony cushion (Bb3, D4, F4)
    intArrayOf(62, 65, 69), // Bar 4: C13sus4 breath ripples (D4, F4)
    intArrayOf(60, 64, 67), // Bar 5: Fmaj9 harmony cushion
    intArrayOf(62, 65, 69), // Bar 6: Bbmaj9 breath ripples (D4, F4)
    intArrayOf(58, 62, 64), // Bar 7: Gm9/C9 harmony cushion
    intArrayOf(60, 64, 67)  // Bar 8: Fmaj9 home ripples (C4, E4)
)

private val WIZARD_BASS_ROOTS = intArrayOf(41, 50, 43, 48, 41, 46, 43, 41)
private val WIZARD_BASS_FIFTHS = intArrayOf(48, 57, 50, 55, 48, 53, 48, 48)

// Catchy Wii-Shop-style eighth-note double-tap & 6th-leap hook:
// Strictly locked to even eighth-note steps (0, 2, 4, 6, 10, 12 on Hook Bars; 12, 14 pickups on Breath Bars)
private val WIZARD_LEAD_MELODY_128 = intArrayOf(
    // Bar 1 (Fmaj9)  — Hook: C5-C5 (double-tap) -> A4 -> F5 (&-of-2 leap!) ... E5 (Maj7 sparkle) -> C5
    72, 0, 72, 0,  69, 0, 77, 0,   0, 0, 76, 0,  72, 0,  0, 0,
    // Bar 2 (Dm9)    — Breath & Ripples (Beats 2-3), then playful 2-note pickup A4 -> C5 (Beat 4)
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  69, 0, 72, 0,
    // Bar 3 (Gm9)    — Answer Bounce (exact same rhythm!): D5-D5 -> Bb4 -> F5 ... D5 -> C5
    74, 0, 74, 0,  70, 0, 77, 0,   0, 0, 74, 0,  72, 0,  0, 0,
    // Bar 4 (C13sus) — Breath & Ripples (Beats 2-3), then turnaround pickup G4 -> A4 (Beat 4)
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  67, 0, 69, 0,
    // Bar 5 (Fmaj9)  — Hook Reprise w/ Joyful High-G5 Lift: C5-C5 -> A4 -> F5 ... G5 (9th peak!) -> E5
    72, 0, 72, 0,  69, 0, 77, 0,   0, 0, 79, 0,  76, 0,  0, 0,
    // Bar 6 (Bbmaj9) — Breath & Ripples (Beats 2-3), then smooth pickup D5 -> C5 (Beat 4)
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  74, 0, 72, 0,
    // Bar 7 (Gm9/C9) — Bouncy Roll Home: Bb4 -> A4 -> G4 -> C5 (dominant wink!) ... A4 -> G4
    70, 0, 69, 0,  67, 0, 72, 0,   0, 0, 69, 0,  67, 0,  0, 0,
    // Bar 8 (Fmaj9)  — Clean F4 Tonic Home Landing (Beat 1) + Ripples (Beats 2-3) + G4->A4 Loop Pickup
    65, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  67, 0, 69, 0
)

// Expressive yet articulate forward phrase dynamics (0.58..0.88) emphasizing syncopated &-of-2 leaps!
private val WIZARD_LEAD_VELOCITY_128 = floatArrayOf(
    // Bar 1
    0.78f, 0f, 0.66f, 0f,  0.74f, 0f, 0.88f, 0f,   0f, 0f, 0.76f, 0f,  0.68f, 0f,    0f, 0f,
    // Bar 2
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.60f, 0f, 0.68f, 0f,
    // Bar 3
    0.78f, 0f, 0.66f, 0f,  0.74f, 0f, 0.86f, 0f,   0f, 0f, 0.74f, 0f,  0.66f, 0f,    0f, 0f,
    // Bar 4
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.58f, 0f, 0.68f, 0f,
    // Bar 5
    0.80f, 0f, 0.68f, 0f,  0.76f, 0f, 0.88f, 0f,   0f, 0f, 0.86f, 0f,  0.72f, 0f,    0f, 0f,
    // Bar 6
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.62f, 0f, 0.68f, 0f,
    // Bar 7
    0.76f, 0f, 0.64f, 0f,  0.72f, 0f, 0.82f, 0f,   0f, 0f, 0.68f, 0f,  0.62f, 0f,    0f, 0f,
    // Bar 8
    0.74f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.58f, 0f, 0.66f, 0f
)

// ── Track 2: 16-Bar Aquatic Home Menu Song ("Submerged Maj7 Wave Lounge", 87 BPM) ────────────────

private val HOME_PAD_CHORDS: Array<IntArray> = arrayOf(
    // Section A (Bars 1..8 — Syncopated Maj7 Aquatic Rolling-Wave Hook)
    intArrayOf(53, 57, 60, 64, 67), // Bar 1:  Fmaj9    (Main Aquatic Wave Hook)
    intArrayOf(52, 55, 60, 64, 67), // Bar 2:  Am7      (Water-Drop Wave Echo + Pickup)
    intArrayOf(46, 57, 58, 62, 65), // Bar 3:  Bbmaj9   (Answering Wave Hook)
    intArrayOf(48, 58, 60, 65, 67), // Bar 4:  C13sus4  (Water-Drop Wave Echo + Pickup)
    intArrayOf(53, 57, 60, 64, 67), // Bar 5:  Fmaj9    (Wave Reprise w/ Luminous High-G5 Crest!)
    intArrayOf(50, 53, 57, 60, 64), // Bar 6:  Dm9      (Water-Drop Wave Echo + Pickup)
    intArrayOf(55, 58, 62, 65, 69), // Bar 7:  Gm9/C9   (Cascading Wave Home)
    intArrayOf(53, 57, 60, 64, 67), // Bar 8:  Fmaj9    (Clean F4 Home Resolution + Bridge Pickup)
    // Section B (Bars 9..16 — Catchy Cascading Bell Bridge & Main-Hook Payoff)
    intArrayOf(50, 57, 60, 64, 65), // Bar 9:  Dm9      (Cascading Bell Bridge Motif)
    intArrayOf(52, 57, 60, 64, 67), // Bar 10: Am9      (Water-Drop Wave Echo + Pickup)
    intArrayOf(46, 58, 62, 65, 69), // Bar 11: Bbmaj9   (Cascading Bridge Answer)
    intArrayOf(48, 58, 62, 65, 67), // Bar 12: C13sus4  (Water-Drop Wave Echo + Reprise Pickup)
    intArrayOf(57, 60, 64, 65, 69), // Bar 13: Fmaj9/A  (Beloved Main Wave Hook Return!)
    intArrayOf(50, 57, 60, 65, 67), // Bar 14: Dm11     (Water-Drop Wave Echo + Final Pickup)
    intArrayOf(55, 58, 62, 65, 69), // Bar 15: Gm9/C9   (Final Cascading Wave Home)
    intArrayOf(53, 57, 60, 64, 67)  // Bar 16: Fmaj9    (Final F4 Tonic Resolution + Loop Pickup)
)

// Gently crisp water-drop wave voicings (ascending 3-droplet stereo waves in even-bar breath gaps)
private val HOME_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(60, 64, 67), // Bar 1
    intArrayOf(64, 67, 72), // Bar 2:  Am7 ascending water wave (E4 -> G4 -> C5)
    intArrayOf(62, 65, 69), // Bar 3
    intArrayOf(62, 65, 69), // Bar 4:  C13sus4 ascending water wave (D4 -> F4 -> A4)
    intArrayOf(60, 64, 67), // Bar 5
    intArrayOf(64, 67, 69), // Bar 6:  Dm9 ascending water wave (E4 -> G4 -> A4)
    intArrayOf(62, 65, 69), // Bar 7
    intArrayOf(60, 64, 69), // Bar 8:  Fmaj9 home water wave (C4 -> E4 -> A4)
    intArrayOf(60, 65, 69), // Bar 9:  Dm9 lower vibraphone harmony (C4, F4)
    intArrayOf(64, 67, 72), // Bar 10: Am9 ascending water wave (E4 -> G4 -> C5)
    intArrayOf(62, 65, 69), // Bar 11: Bbmaj9 lower vibraphone harmony (D4, F4)
    intArrayOf(62, 65, 69), // Bar 12: C13sus4 ascending water wave (D4 -> F4 -> A4)
    intArrayOf(60, 65, 69), // Bar 13: Fmaj9/A lower vibraphone harmony
    intArrayOf(64, 65, 69), // Bar 14: Dm11 ascending water wave (E4 -> F4 -> A4)
    intArrayOf(62, 65, 67), // Bar 15: Gm9/C9 lower vibraphone harmony
    intArrayOf(60, 64, 69)  // Bar 16: Fmaj9 home water wave (C4 -> E4 -> A4)
)

private val HOME_BASS_ROOTS = intArrayOf(
    41, 45, 46, 48, 41, 50, 43, 41,
    50, 45, 46, 48, 45, 50, 43, 41
)

private val HOME_BASS_FIFTHS = intArrayOf(
    48, 52, 53, 55, 48, 57, 48, 48,
    57, 52, 53, 55, 53, 57, 48, 48
)

// Catchy syncopated Maj7 aquatic rolling-wave hook + contrasting Section-B bridge:
// Strictly locked to even eighth-note steps (0, 2, 6, 10, 12 on Wave Bars; 0, 4, 6, 10, 12 on Bridge Bars; 12, 14 pickups)
private val HOME_LEAD_MELODY_256 = intArrayOf(
    // ── Section A (Bars 1..8): Rolling Maj7 Aquatic Wave Hook ──
    // Bar 1 (Fmaj9)   — Wave Hook: A4 -> C5 ... E5 (&-of-2 Maj7 crest!) ... D5 (&-of-3 curl) -> C5
    69, 0, 72, 0,   0, 0, 76, 0,   0, 0, 74, 0,  72, 0,  0, 0,
    // Bar 2 (Am7)     — Water-Drop Wave Echo (steps 4, 6, 8) + Vibraphone Pickup G4 -> A4
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  67, 0, 69, 0,
    // Bar 3 (Bbmaj9)  — Answering Wave (same infectious rhythm!): F4 -> Bb4 ... D5 ... C5 -> A4
    65, 0, 70, 0,   0, 0, 74, 0,   0, 0, 72, 0,  69, 0,  0, 0,
    // Bar 4 (C13sus4) — Water-Drop Wave Echo (steps 4, 6, 8) + Pickup F4 -> G4
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  65, 0, 67, 0,
    // Bar 5 (Fmaj9)   — Wave Reprise w/ Luminous High-G5 Crest: A4 -> C5 ... G5 (9th crest!) ... F5 -> E5
    69, 0, 72, 0,   0, 0, 79, 0,   0, 0, 77, 0,  76, 0,  0, 0,
    // Bar 6 (Dm9)     — Water-Drop Wave Echo (steps 4, 6, 8) + Pickup D5 -> C5
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  74, 0, 72, 0,
    // Bar 7 (Gm9/C9)  — Cascading Wave Home: Bb4 -> D5 ... C5 ... A4 -> G4
    70, 0, 74, 0,   0, 0, 72, 0,   0, 0, 69, 0,  67, 0,  0, 0,
    // Bar 8 (Fmaj9)   — Clean F4 Home Tonic (Beat 1) + Water-Drop Sparkle + Bridge Pickup A4 -> C5
    65, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  69, 0, 72, 0,

    // ── Section B (Bars 9..16): Cascading Vibraphone Bell Bridge & Main-Hook Payoff ──
    // Bar 9 (Dm9)     — Contrasting Cascading Bridge: F5 -> E5 -> C5 ... D5 -> A4
    77, 0,  0, 0,  76, 0, 72, 0,   0, 0, 74, 0,  69, 0,  0, 0,
    // Bar 10 (Am9)    — Water-Drop Wave Echo (steps 4, 6, 8) + Pickup C5 -> D5
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  72, 0, 74, 0,
    // Bar 11 (Bbmaj9) — Cascading Bridge Answer: F5 -> D5 -> Bb4 ... C5 -> D5
    77, 0,  0, 0,  74, 0, 70, 0,   0, 0, 72, 0,  74, 0,  0, 0,
    // Bar 12 (C13sus4)— Water-Drop Wave Echo (steps 4, 6, 8) + Reprise Pickup G4 -> C5
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  67, 0, 72, 0,
    // Bar 13 (Fmaj9/A)— Beloved Main Wave Hook Return: A4 -> C5 ... E5 ... D5 -> C5
    69, 0, 72, 0,   0, 0, 76, 0,   0, 0, 74, 0,  72, 0,  0, 0,
    // Bar 14 (Dm11)   — Water-Drop Wave Echo (steps 4, 6, 8) + Pickup A4 -> C5
     0, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  69, 0, 72, 0,
    // Bar 15 (Gm9/C9) — Final Cascading Wave Home: Bb4 -> D5 ... C5 ... A4 -> G4
    70, 0, 74, 0,   0, 0, 72, 0,   0, 0, 69, 0,  67, 0,  0, 0,
    // Bar 16 (Fmaj9)  — Final Clean F4 Tonic Home (Beat 1) + Water-Drop Sparkle + F4 -> G4 Loop Pickup
    65, 0,  0, 0,   0, 0,  0, 0,   0, 0,  0, 0,  65, 0, 67, 0
)

// Expressive forward wave dynamics (0.56..0.88) highlighting syncopated Maj7/Maj9 wave crests!
private val HOME_LEAD_VELOCITY_256 = floatArrayOf(
    // Section A (Bars 1..8)
    0.76f, 0f, 0.70f, 0f,     0f, 0f, 0.86f, 0f,   0f, 0f, 0.74f, 0f,  0.68f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.60f, 0f, 0.66f, 0f,
    0.74f, 0f, 0.70f, 0f,     0f, 0f, 0.84f, 0f,   0f, 0f, 0.72f, 0f,  0.66f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.58f, 0f, 0.66f, 0f,
    0.78f, 0f, 0.72f, 0f,     0f, 0f, 0.88f, 0f,   0f, 0f, 0.76f, 0f,  0.70f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.62f, 0f, 0.68f, 0f,
    0.76f, 0f, 0.72f, 0f,     0f, 0f, 0.82f, 0f,   0f, 0f, 0.70f, 0f,  0.64f, 0f,    0f, 0f,
    0.72f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.60f, 0f, 0.68f, 0f,
    // Section B (Bars 9..16)
    0.82f, 0f,    0f, 0f,  0.76f, 0f, 0.68f, 0f,   0f, 0f, 0.78f, 0f,  0.66f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.62f, 0f, 0.68f, 0f,
    0.82f, 0f,    0f, 0f,  0.76f, 0f, 0.68f, 0f,   0f, 0f, 0.78f, 0f,  0.70f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.60f, 0f, 0.68f, 0f,
    0.78f, 0f, 0.72f, 0f,     0f, 0f, 0.86f, 0f,   0f, 0f, 0.74f, 0f,  0.68f, 0f,    0f, 0f,
       0f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.60f, 0f, 0.66f, 0f,
    0.76f, 0f, 0.72f, 0f,     0f, 0f, 0.80f, 0f,   0f, 0f, 0.68f, 0f,  0.62f, 0f,    0f, 0f,
    0.72f, 0f,    0f, 0f,     0f, 0f,    0f, 0f,   0f, 0f,    0f, 0f,  0.56f, 0f, 0.64f, 0f
)
