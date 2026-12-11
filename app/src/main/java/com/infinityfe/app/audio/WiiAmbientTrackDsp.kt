package com.infinityfe.app.audio

import kotlin.math.PI
import kotlin.math.abs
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
        const val LOOP_SIXTEENTHS = WIZARD_LOOP_SIXTEENTHS

        const val WIZARD_LOOP_TOTAL_FRAMES = WIZARD_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val HOME_LOOP_TOTAL_FRAMES = HOME_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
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

        fun midiToHz(midi: Int): Float =
            (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()

        internal fun wizardLeadMidiAt(step: Int): Int =
            WIZARD_SUBTLE_LEAD_MELODY[step.mod(WIZARD_LOOP_SIXTEENTHS)]

        internal fun wizardRippleIndexAt(bar: Int, stepInBar: Int): Int =
            if (bar % 2 == 0) WIZARD_ODD_BAR_RIPPLE_PATTERN[stepInBar] else WIZARD_EVEN_BAR_RIPPLE_PATTERN[stepInBar]

        internal fun homeWaterRippleIndexAt(bar: Int, stepInBar: Int): Int =
            if (bar % 2 == 0) HOME_ODD_BAR_WATER_RIPPLE_PATTERN[stepInBar] else HOME_EVEN_BAR_WATER_RIPPLE_PATTERN[stepInBar]

        private fun gentleRippleAttack(age: Int, attackFrames: Float): Float {
            if (age >= attackFrames) return 1f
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
        SOFT_BRUSH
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
        }
    }

    /**
     * Renders [frameCount] stereo frames (`frameCount * 2` 16-bit PCM samples) into [outStereoPcm].
     */
    fun renderStereoFrames(outStereoPcm: ShortArray, frameCount: Int = outStereoPcm.size / 2) {
        val masterSmoothCoeff = 0.00040f
        val stemSmoothCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) 0.00018f else 0.00038f
        val outroFastStemCoeff = 0.0016f
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate.toDouble()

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
                targetChord = OUTRO_BRIGHT_FMAJ9_CHORD
                padEnvelope = 0f
            }

            // 3. Synthesize primary warm stereo Rhodes lounge pad blanket
            var padL = 0f
            var padR = 0f
            if (currentPadGain > 0.001f && padEnvelope > 0.001f) {
                padLfoPhase += 1.15 * invSampleRate
                if (padLfoPhase >= 1.0) padLfoPhase -= 1.0
                val chorusMod = (0.0016 * sin(twoPi * padLfoPhase)).toFloat()
                val padGlide = if (isOutroPlaying) 0.0032f else 0.0012f

                for (c in 0 until 5) {
                    val desiredHz = midiToHz(targetChord[c])
                    padCurrentFreqs[c] += (desiredHz - padCurrentFreqs[c]) * padGlide
                    val baseHz = padCurrentFreqs[c]

                    val incA = (baseHz * (1f - chorusMod)) * invSampleRate
                    val incB = (baseHz * (1f + chorusMod)) * invSampleRate
                    padPhasesA[c] += incA
                    if (padPhasesA[c] >= 1.0) padPhasesA[c] -= 1.0
                    padPhasesB[c] += incB
                    if (padPhasesB[c] >= 1.0) padPhasesB[c] -= 1.0

                    val harmonicBrightness = if (isOutroPlaying) 0.18f else 0.12f
                    val oscA = sin(twoPi * padPhasesA[c]).toFloat() +
                        harmonicBrightness * sin(2.0 * twoPi * padPhasesA[c]).toFloat()
                    val oscB = sin(twoPi * padPhasesB[c]).toFloat() +
                        harmonicBrightness * sin(2.0 * twoPi * padPhasesB[c]).toFloat()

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
                val t = age.toFloat() / sampleRate.toFloat()
                val remaining = v.maxFrames - age
                val tailFade = if (remaining < 520) remaining / 520f else 1f

                val leftPan = (0.5f * (1f - v.pan)).coerceIn(0.12f, 0.88f)
                val rightPan = (0.5f * (1f + v.pan)).coerceIn(0.12f, 0.88f)

                when (v.timbre) {
                    VoiceTimbre.SUBTLE_FELT_LEAD_MARIMBA -> {
                        // Soft felt marimba with a rounded ~4.4ms rubber/felt mallet tap, tucked subtly into Rhodes
                        val tapBloom = gentleRippleAttack(age, 195f)
                        val malletTipBloom = gentleRippleAttack(age, 130f)
                        val malletPitchEnv = 1.0f + 0.008f * exp(-t * 140.0f)
                        v.phaseA += (v.freqHz * malletPitchEnv) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val fundamental = sin(twoPi * v.phaseA).toFloat() * exp(-t * 4.7f) * tapBloom
                        val warmOctave = 0.17f * sin(2.0 * twoPi * v.phaseA).toFloat() * exp(-t * 13.5f) * tapBloom
                        // Acoustic arch-cut marimba 4th-harmonic wooden tap (2 octaves above fundamental)
                        val roundedMalletTap = 0.058f * sin(4.0 * twoPi * v.phaseA).toFloat() * exp(-t * 32.0f) * malletTipBloom
                        val sample = (fundamental + warmOctave + roundedMalletTap) *
                            v.velocity * tailFade * 0.168f * currentSetupLeadGain
                        val sL = sample * leftPan * 1.26f
                        val sR = sample * rightPan * 1.26f
                        feltLeadVoicesL += sL
                        feltLeadVoicesR += sR
                        echoSendL += sL * 0.68f
                        echoSendR += sR * 0.68f
                    }
                    VoiceTimbre.CELEBRATION_CHIME_SHIMMER -> {
                        // Warm stereo chorus-detuned celebratory celesta/Rhodes chime bloom for Setup-Complete outro
                        val bloom = gentleRippleAttack(age, 250f)
                        v.phaseA += (v.freqHz * 0.9983f) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0
                        v.phaseB += (v.freqHz * 1.0017f) * invSampleRate
                        if (v.phaseB >= 1.0) v.phaseB -= 1.0

                        val env = exp(-t * 2.15f) * bloom * tailFade
                        val bodyA = sin(twoPi * v.phaseA).toFloat() +
                            0.22f * sin(2.0 * twoPi * v.phaseA).toFloat() * exp(-t * 4.2f) +
                            0.07f * sin(3.0 * twoPi * v.phaseA).toFloat() * exp(-t * 9.5f)
                        val bodyB = sin(twoPi * v.phaseB).toFloat() +
                            0.22f * sin(2.0 * twoPi * v.phaseB).toFloat() * exp(-t * 4.2f) +
                            0.07f * sin(3.0 * twoPi * v.phaseB).toFloat() * exp(-t * 9.5f)

                        val gainScale = v.velocity * env * 0.145f * currentSetupLeadGain
                        val sL = (bodyA * leftPan * 0.92f + bodyB * 0.28f) * gainScale
                        val sR = (bodyB * rightPan * 0.92f + bodyA * 0.28f) * gainScale
                        waterRippleVoicesL += sL
                        waterRippleVoicesR += sR
                        echoSendL += sL * 1.05f
                        echoSendR += sR * 1.05f
                    }
                    VoiceTimbre.FELT_ACCOMP_MARIMBA -> {
                        val bloom = gentleRippleAttack(age, 380f)
                        val harmBloom = gentleRippleAttack(age, 450f)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val body = sin(w) * exp(-t * 6.0f) * bloom
                        val hollowOctave = 0.13f * sin(w * 2.0f) * exp(-t * 15.5f) * harmBloom
                        val gentleTip = 0.040f * sin(w * 3.0f) * exp(-t * 26.0f) * harmBloom
                        val sample = (body + hollowOctave + gentleTip) *
                            v.velocity * tailFade * 0.180f * currentRippleGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.85f
                        echoSendR += sR * 0.85f
                    }
                    VoiceTimbre.WARM_COUNTER_MARIMBA -> {
                        val bloom = gentleRippleAttack(age, 500f)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val fundamental = sin(w) * exp(-t * 4.5f)
                        val warmSecond = 0.10f * sin(w * 2.0f) * exp(-t * 12.0f)
                        val sample = (fundamental + warmSecond) *
                            v.velocity * bloom * tailFade * 0.170f * currentWarmLayerGain
                        val sL = sample * leftPan * 1.28f
                        val sR = sample * rightPan * 1.28f
                        warmVoicesL += sL
                        warmVoicesR += sR
                        echoSendL += sL * 0.78f
                        echoSendR += sR * 0.78f
                    }
                    VoiceTimbre.WATER_DROP_PLUCK -> {
                        // Subtle background glassy water-drop ripples over the warm Rhodes pads & bass
                        val attackFrames = 300f + (1f - v.velocity) * 90f
                        val bloom = gentleRippleAttack(age, attackFrames)
                        val harmBloom = gentleRippleAttack(age, attackFrames * 1.18f)
                        val dropletPitch = 1.0f - 0.024f * exp(-t * 110.0f)
                        v.phaseA += (v.freqHz * dropletPitch) * invSampleRate
                        if (v.phaseA >= 1.0) v.phaseA -= 1.0

                        val dropBody = sin(twoPi * v.phaseA).toFloat() * exp(-t * 6.8f) * bloom
                        val glassySecond = 0.16f * sin(2.0 * twoPi * v.phaseA).toFloat() * exp(-t * 18.0f) * harmBloom
                        val dropletSheen = 0.060f * sin(3.0 * twoPi * v.phaseA).toFloat() * exp(-t * 32.0f) * harmBloom
                        val sample = (dropBody + glassySecond + dropletSheen) *
                            v.velocity * tailFade * 0.175f * currentRippleGain
                        val sL = sample * leftPan * 1.30f
                        val sR = sample * rightPan * 1.30f
                        waterRippleVoicesL += sL
                        waterRippleVoicesR += sR
                        echoSendL += sL * 1.18f
                        echoSendR += sR * 1.18f
                    }
                    VoiceTimbre.BOUNCY_BASS -> {
                        val bloom = gentleRippleAttack(age, 260f)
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
                        val bloom = gentleRippleAttack(age, 180f)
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

            // Apply three-bus tone shaping:
            // - Warm Accompaniment Bus (~1.85 kHz LPF keeps accompaniment, bass & brush velvety)
            warmBusLpL += (warmVoicesL - warmBusLpL) * 0.24f
            warmBusLpR += (warmVoicesR - warmBusLpR) * 0.24f
            // - Subtle Felt-Marimba Lead Bus (~2.55 kHz rounded wooden clarity)
            feltLeadLpL += (feltLeadVoicesL - feltLeadLpL) * 0.34f
            feltLeadLpR += (feltLeadVoicesR - feltLeadLpR) * 0.34f
            // - Sheen Bus (~3.5 kHz gentle shimmer for Home water droplets & Outro celebratory chime bloom)
            waterRippleLpL += (waterRippleVoicesL - waterRippleLpL) * 0.48f
            waterRippleLpR += (waterRippleVoicesR - waterRippleLpR) * 0.48f

            // 5. Even quarter-note stereo room / aquatic water-reflection echo
            val echoLpCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE || isOutroPlaying) 0.30f else 0.25f
            val echoFeedback = if (activeTrack == AmbientTrackKind.HOME_LOUNGE || isOutroPlaying) 0.28f else 0.22f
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
        slot.freqHz = midiToHz(midi)
        slot.ageFrames = 0
        slot.maxFrames = durationFrames.coerceAtLeast(256)
        slot.velocity = velocity
        slot.pan = pan.coerceIn(-1f, 1f)
        slot.timbre = timbre
        slot.phaseA = 0.0
        slot.phaseB = 0.25 // gentle 90-degree stereo chorus quadrature offset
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
