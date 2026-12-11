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
 * Pure-Kotlin real-time stereo PCM synthesizer composing two distinct 87 BPM F-major ambient
 * lounge tracks with gentle calibrated listening headroom (~-3.6 dB softer reference level):
 *
 * 1. **Setup Wizard Theme (8 bars / 128 sixteenths)**:
 *    - Cozy half-octave-lower F-major register (`Fmaj9 -> Dm9 -> Gm9 -> C13sus4 -> Am9 -> Dm11 -> Bbmaj9 -> C9/13`)
 *    - Velvety felt-mallet marimba melody & airy arpeggios, warm Rhodes chorus pads, bouncy lounge bass
 *    - Warm lower-register felt-marimba counter-harmony & low-passed brush pulse across Steps 1..7 (zero high bells)
 *    - Sample-accurate beat-quantized resolving outro cadence (`Gm9/C -> Fmaj9`), followed by an optional
 *      `0.75s` natural breath into a smooth Bar-1 fade-in of the Home Menu lounge song
 *
 * 2. **Home Menu Lounge Theme (16 bars / 256 sixteenths)**:
 *    - Same 87 BPM clock and warm F-major harmonic palette so directional UI marimba tones harmonize effortlessly
 *    - Cozier, dreamier 16-bar A/B lyrical melody (`Cm9/F9sus -> Bbmaj9` modulation) with generous breathing rests
 *    - Live stem softening (`HOME_FOCUSED_PADS`) that gently ducks the marimba melody behind warm Rhodes pads
 *      inside Settings, modals, and the App Drawer without breaking transport continuity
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
        const val HOME_LOOP_SIXTEENTHS = 256   // 16 bars * 16 sixteenth-notes (A/B dreamy lounge form)
        const val LOOP_SIXTEENTHS = WIZARD_LOOP_SIXTEENTHS

        const val WIZARD_LOOP_TOTAL_FRAMES = WIZARD_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val HOME_LOOP_TOTAL_FRAMES = HOME_LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val LOOP_TOTAL_FRAMES = WIZARD_LOOP_TOTAL_FRAMES

        const val OUTRO_SIXTEENTHS = 32 // 2 full bars (~5.52s) warm Fmaj9 concluding motif + natural decay
        const val POST_OUTRO_BREATH_FRAMES = 33_075 // 0.75s calm breath before fading in Home Menu song

        // Calibrated ~-3.6 dB softer reference gain so both existing saved configs and fresh defaults feel gentle
        const val REFERENCE_GAIN_SCALE = 0.66f

        fun midiToHz(midi: Int): Float =
            (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
    }

    private data class ActiveNote(
        var freqHz: Float = 0f,
        var ageFrames: Int = 0,
        var maxFrames: Int = 0,
        var velocity: Float = 0f,
        var pan: Float = 0f, // -1f (L) .. +1f (R)
        var timbre: VoiceTimbre = VoiceTimbre.FELT_MARIMBA,
        var active: Boolean = false
    )

    private enum class VoiceTimbre {
        FELT_MARIMBA,
        WARM_COUNTER_MARIMBA,
        BOUNCY_BASS,
        SOFT_BRUSH
    }

    private val voices = Array(20) { ActiveNote() }
    private var nextVoiceCursor = 0

    // Dotted-eighth stereo room echo buffer (3 sixteenths = 22,809 stereo frames at 87 BPM)
    private val delayFrames = FRAMES_PER_SIXTEENTH * 3
    private val delayLeft = FloatArray(delayFrames)
    private val delayRight = FloatArray(delayFrames)
    private var delayWriteIdx = 0
    private var echoLpLeft = 0f
    private var echoLpRight = 0f

    // Dedicated warm analog low-pass states for dry polyphonic voices & soft brush noise
    private var voiceWarmLpL = 0f
    private var voiceWarmLpR = 0f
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

    private var targetMarimbaGain = 0f
    private var currentMarimbaGain = 0f

    private var targetBassGain = 0f
    private var currentBassGain = 0f

    private var targetWarmLayerGain = 0f
    private var currentWarmLayerGain = 0f

    private var currentScene: AmbientMusicScene = AmbientMusicScene.SILENT

    fun setMasterVolume(volume: Float) {
        targetMasterVolume = volume.coerceIn(0f, 1f)
    }

    /**
     * Updates the musical scene (Setup Wizard steps 1..7, Home Browsing, Home Focused Pads, or Silent).
     * While a Wizard beat-quantized outro or its `0.75s` post-outro breath is active, updates to a
     * Home or Silent scene are queued into [postOutroTargetScene] so the cadence finishes gracefully
     * before fading in the Home Menu song.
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
            // Starting Home music fresh from silence begins cleanly at Bar 1 Beat 1
            loopFrameCursor = 0
            lastTriggeredStep = -1
        }

        currentScene = scene
        applySceneTargetGains(scene)
    }

    /**
     * Arms the Setup Wizard's resolving outro cadence to trigger cleanly on the very next 87 BPM
     * beat boundary, optionally transitioning into [nextSceneAfterBreath] (`HOME_BROWSING` or
     * `HOME_FOCUSED_PADS`) after a calm `0.75s` breath once the outro completes.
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
        // Ensure full warm resolution stems are audible during the concluding motif
        targetPadGain = 0.96f
        targetMarimbaGain = 0.96f
        targetBassGain = 0.90f
        targetWarmLayerGain = 0.88f
    }

    fun isActivelyRendering(): Boolean {
        if (isOutroPlaying || isOutroArmed || isPostOutroBreath) return !isOutroCompleted
        if (currentScene != AmbientMusicScene.SILENT && targetMasterVolume > 0.001f) return true
        val residual = currentMasterVolume *
            (currentPadGain + currentMarimbaGain + currentBassGain + currentWarmLayerGain)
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
        voices.forEach { it.active = false }
        delayLeft.fill(0f)
        delayRight.fill(0f)
        echoLpLeft = 0f
        echoLpRight = 0f
        voiceWarmLpL = 0f
        voiceWarmLpR = 0f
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
                    targetMarimbaGain = 0f
                    targetBassGain = 0f
                    targetWarmLayerGain = 0f
                }
            }
            AmbientMusicScene.WIZARD_STEP_1 -> {
                targetPadGain = 0.92f
                targetMarimbaGain = 0.88f
                targetBassGain = 0.28f
                targetWarmLayerGain = 0.0f
            }
            AmbientMusicScene.WIZARD_STEP_2 -> {
                targetPadGain = 0.94f
                targetMarimbaGain = 0.92f
                targetBassGain = 0.74f
                targetWarmLayerGain = 0.18f
            }
            AmbientMusicScene.WIZARD_STEP_3 -> {
                targetPadGain = 0.96f
                targetMarimbaGain = 0.95f
                targetBassGain = 0.86f
                targetWarmLayerGain = 0.36f
            }
            AmbientMusicScene.WIZARD_STEP_4 -> {
                targetPadGain = 0.98f
                targetMarimbaGain = 0.98f
                targetBassGain = 0.92f
                targetWarmLayerGain = 0.56f
            }
            AmbientMusicScene.WIZARD_STEP_5 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 0.96f
                targetWarmLayerGain = 0.74f
            }
            AmbientMusicScene.WIZARD_STEP_6 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 1.0f
                targetWarmLayerGain = 0.88f
            }
            AmbientMusicScene.WIZARD_STEP_7 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 1.0f
                targetWarmLayerGain = 1.0f
            }
            AmbientMusicScene.HOME_BROWSING -> {
                targetPadGain = 0.92f
                targetMarimbaGain = 0.86f
                targetBassGain = 0.80f
                targetWarmLayerGain = 0.64f
            }
            AmbientMusicScene.HOME_FOCUSED_PADS -> {
                // Soften melody & rhythm into lush warm Rhodes pads inside Settings, modals & App Drawer
                targetPadGain = 0.80f
                targetMarimbaGain = 0.14f
                targetBassGain = 0.38f
                targetWarmLayerGain = 0.0f
            }
        }
    }

    /**
     * Renders [frameCount] stereo frames (`frameCount * 2` 16-bit PCM samples) into [outStereoPcm].
     */
    fun renderStereoFrames(outStereoPcm: ShortArray, frameCount: Int = outStereoPcm.size / 2) {
        val masterSmoothCoeff = 0.00040f
        // Gentle ~0.9s stem crossfade when entering Home song after breath or softening into Settings pads
        val stemSmoothCoeff = if (activeTrack == AmbientTrackKind.HOME_LOUNGE) 0.00018f else 0.00038f
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate.toDouble()

        for (frame in 0 until frameCount) {
            currentMasterVolume += (targetMasterVolume - currentMasterVolume) * masterSmoothCoeff
            currentPadGain += (targetPadGain - currentPadGain) * stemSmoothCoeff
            currentMarimbaGain += (targetMarimbaGain - currentMarimbaGain) * stemSmoothCoeff
            currentBassGain += (targetBassGain - currentBassGain) * stemSmoothCoeff
            currentWarmLayerGain += (targetWarmLayerGain - currentWarmLayerGain) * stemSmoothCoeff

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
                    targetMarimbaGain = 0f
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
                        // Start stem gains cleanly from zero so Bar 1 fades in gently after the breath
                        currentPadGain = 0f
                        currentMarimbaGain = 0f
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
            } else if (!isOutroCompleted && (currentScene != AmbientMusicScene.SILENT || currentPadGain > 0.01f || currentMarimbaGain > 0.01f)) {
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
                // Unhurried bar-boundary breathing swell on the warm Rhodes pads
                val posInBar = (loopFrameCursor % (16 * FRAMES_PER_SIXTEENTH)).toFloat() /
                    (16f * FRAMES_PER_SIXTEENTH)
                padEnvelope = 0.87f + 0.13f * sin(posInBar * PI.toFloat())
                loopFrameCursor++
                if (loopFrameCursor >= totalLoopFrames) {
                    loopFrameCursor = 0
                    lastTriggeredStep = -1
                }
            } else {
                targetChord = OUTRO_FINAL_CHORD
                padEnvelope = 0f
            }

            // 3. Synthesize soft warm stereo Rhodes lounge pad (5-note F-major-9th voicings in F3..A4)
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

                    // Warm tine-less Rhodes fundamental + soft 2nd harmonic warmth (zero upper bite)
                    val oscA = sin(twoPi * padPhasesA[c]).toFloat() +
                        0.12f * sin(2.0 * twoPi * padPhasesA[c]).toFloat()
                    val oscB = sin(twoPi * padPhasesB[c]).toFloat() +
                        0.12f * sin(2.0 * twoPi * padPhasesB[c]).toFloat()

                    val noteWeight = if (c == 0) 0.25f else 0.185f
                    val stereoSpread = (c - 2) * 0.14f
                    padL += (oscA * (0.55f - stereoSpread * 0.5f) + oscB * 0.25f) * noteWeight
                    padR += (oscB * (0.55f + stereoSpread * 0.5f) + oscA * 0.25f) * noteWeight
                }
                val padGain = currentPadGain * padEnvelope * 0.165f
                padL *= padGain
                padR *= padGain
            }

            // 4. Synthesize active polyphonic voices (Felt Marimba, Warm Counter-Marimba, Bouncy Bass, Soft Brush)
            var marimbaSendL = 0f
            var marimbaSendR = 0f
            var dryVoicesL = 0f
            var dryVoicesR = 0f

            for (vIdx in voices.indices) {
                val v = voices[vIdx]
                if (!v.active) continue
                val age = v.ageFrames
                if (age >= v.maxFrames) {
                    v.active = false
                    continue
                }
                val t = age.toFloat() / sampleRate.toFloat()
                // Velvety 3.8ms raised-cosine felt-mallet attack eliminates sharp transient clicks
                val attack = if (age < 168) {
                    0.5f * (1f - cos(PI.toFloat() * age / 168f))
                } else {
                    1f
                }
                val remaining = v.maxFrames - age
                val tailFade = if (remaining < 300) remaining / 300f else 1f

                val rawSample: Float
                val stemGain: Float
                val feedsEcho: Boolean

                when (v.timbre) {
                    VoiceTimbre.FELT_MARIMBA -> {
                        // Warm rosewood bar struck with soft yarn/felt mallet: deep fundamental + hollow 2x body
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val body = sin(w) * exp(-t * 6.4f)
                        val hollowOctave = 0.14f * sin(w * 2.0f) * exp(-t * 17.5f)
                        val subtleWoodArch = 0.065f * sin(w * 3.96f) * exp(-t * 54.0f)
                        val feltThud = 0.08f * sin(w * 1.49f) * exp(-t * 92.0f)
                        rawSample = (body + hollowOctave + subtleWoodArch + feltThud) *
                            v.velocity * attack * tailFade * 0.28f
                        stemGain = currentMarimbaGain
                        feedsEcho = true
                    }
                    VoiceTimbre.WARM_COUNTER_MARIMBA -> {
                        // Mellow lower-register marimba/Rhodes harmony cushion (replaces all high bells)
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val fundamental = sin(w) * exp(-t * 5.0f)
                        val warmSecond = 0.11f * sin(w * 2.0f) * exp(-t * 13.0f)
                        rawSample = (fundamental + warmSecond) * v.velocity * attack * tailFade * 0.21f
                        stemGain = currentWarmLayerGain
                        feedsEcho = true
                    }
                    VoiceTimbre.BOUNCY_BASS -> {
                        // Round lounge upright/synth bass in F2..D3 with warm 2nd/3rd harmonics for small speakers
                        val pitchEnv = 1f + 0.12f * exp(-t * 58.0f)
                        val w = (twoPi * v.freqHz * pitchEnv * t).toFloat()
                        val sub = sin(w) * exp(-t * 4.4f)
                        val warm2nd = 0.26f * sin(w * 2.0f) * exp(-t * 7.8f)
                        val soft3rd = 0.07f * sin(w * 3.0f) * exp(-t * 14.0f)
                        rawSample = (sub + warm2nd + soft3rd) * v.velocity * attack * tailFade * 0.31f
                        stemGain = currentBassGain
                        feedsEcho = false
                    }
                    VoiceTimbre.SOFT_BRUSH -> {
                        // Low-passed analog brush whisper (no bright sizzle)
                        noiseState = (noiseState * 6364136223846793005L + 1442695040888963407L)
                        val white = ((noiseState ushr 33).toInt() / 1073741824f) - 1f
                        brushNoiseLp += (white - brushNoiseLp) * 0.16f
                        val env = exp(-t * 52.0f)
                        rawSample = brushNoiseLp * env * v.velocity * attack * tailFade * 0.042f
                        stemGain = currentWarmLayerGain
                        feedsEcho = false
                    }
                }

                v.ageFrames = age + 1
                if (stemGain <= 0.001f) continue

                val scaled = rawSample * stemGain
                val leftGain = (0.5f * (1f - v.pan)).coerceIn(0.10f, 0.90f)
                val rightGain = (0.5f * (1f + v.pan)).coerceIn(0.10f, 0.90f)
                val sL = scaled * leftGain * 1.32f
                val sR = scaled * rightGain * 1.32f

                dryVoicesL += sL
                dryVoicesR += sR
                if (feedsEcho) {
                    marimbaSendL += sL
                    marimbaSendR += sR
                }
            }

            // Warm analog low-pass cushion (~1.85 kHz gentle roll-off) across dry voices
            voiceWarmLpL += (dryVoicesL - voiceWarmLpL) * 0.24f
            voiceWarmLpR += (dryVoicesR - voiceWarmLpR) * 0.24f

            // 5. Warm dotted-eighth stereo room echo on felt marimba & counter-harmony voices
            val echoOutL = delayLeft[delayWriteIdx]
            val echoOutR = delayRight[delayWriteIdx]
            echoLpLeft += ((marimbaSendR * 0.32f + echoOutR * 0.22f) - echoLpLeft) * 0.17f
            echoLpRight += ((marimbaSendL * 0.32f + echoOutL * 0.22f) - echoLpRight) * 0.17f
            delayLeft[delayWriteIdx] = echoLpLeft
            delayRight[delayWriteIdx] = echoLpRight
            delayWriteIdx++
            if (delayWriteIdx >= delayFrames) delayWriteIdx = 0

            // 6. Calibrated softer master mix (~-3.6 dB via REFERENCE_GAIN_SCALE) + warm soft saturator
            val gain = currentMasterVolume * REFERENCE_GAIN_SCALE
            val mixL = (padL + voiceWarmLpL + echoOutL * 0.50f) * gain
            val mixR = (padR + voiceWarmLpR + echoOutR * 0.50f) * gain

            outStereoPcm[frame * 2] = softClipToPcm16(mixL)
            outStereoPcm[frame * 2 + 1] = softClipToPcm16(mixR)
        }
    }

    private fun triggerWizardLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 7)
        val stepInBar = step % 16

        // 1. Airy Felt-Mallet Marimba Arpeggio Bed (A3..A4, relaxed 5-note spacing at 87 BPM)
        val arpChord = WIZARD_ARP_VOICINGS[bar]
        val arpPatternIdx = WIZARD_AIRY_ARP_PATTERN[stepInBar]
        if (arpPatternIdx >= 0) {
            val midi = arpChord[arpPatternIdx % arpChord.size]
            val pan = ((arpPatternIdx % 3) - 1) * 0.22f
            val vel = if (stepInBar == 2 || stepInBar == 10) 0.50f else 0.38f
            spawnVoice(
                midi = midi,
                durationFrames = (sampleRate * 0.52f).toInt(),
                velocity = vel,
                pan = pan,
                timbre = VoiceTimbre.FELT_MARIMBA
            )
        }

        // 2. Warm Mid-Register Felt-Mallet Marimba Lead Melody (G4..F5, -7 semitones into F Major)
        val leadMidi = WIZARD_LEAD_MELODY_128[step]
        if (leadMidi > 0) {
            val pan = if ((step / 4) % 2 == 0) 0.14f else -0.14f
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * 0.72f).toInt(),
                velocity = 0.88f,
                pan = pan,
                timbre = VoiceTimbre.FELT_MARIMBA
            )
            // Warm lower-sixth / lower-octave counter-marimba cushion on phrase anchors (Steps 4..7, NO high bells)
            if (stepInBar == 0 || stepInBar == 6) {
                val warmCounterMidi = arpChord[1] // Warm inner chord tone in C4..F4
                spawnVoice(
                    midi = warmCounterMidi,
                    durationFrames = (sampleRate * 0.80f).toInt(),
                    velocity = 0.54f,
                    pan = -pan * 1.25f,
                    timbre = VoiceTimbre.WARM_COUNTER_MARIMBA
                )
            }
        }

        // 3. Relaxed Bouncy F-Major Lounge Bassline (F2..D3)
        val bassRoot = WIZARD_BASS_ROOTS[bar]
        val bassFifth = WIZARD_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.62f).toInt(), 0.86f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> spawnVoice(bassRoot, (sampleRate * 0.48f).toInt(), 0.68f, 0f, VoiceTimbre.BOUNCY_BASS)
            10 -> spawnVoice(bassFifth, (sampleRate * 0.52f).toInt(), 0.66f, 0f, VoiceTimbre.BOUNCY_BASS)
            14 -> {
                if (bar % 2 == 1) {
                    val nextRoot = WIZARD_BASS_ROOTS[(bar + 1) % 8]
                    val approach = if (nextRoot > bassRoot) nextRoot - 2 else nextRoot + 2
                    spawnVoice(approach, (sampleRate * 0.32f).toInt(), 0.48f, 0f, VoiceTimbre.BOUNCY_BASS)
                }
            }
        }

        // 4. Unhurried low-passed lounge brush pulse on gentle quarter/off-beat accents (Steps 2..7)
        if (stepInBar == 0 || stepInBar == 4 || stepInBar == 8 || stepInBar == 11 || stepInBar == 12) {
            val brushVel = if (stepInBar == 4 || stepInBar == 12) 0.68f else 0.36f
            val pan = if (stepInBar < 8) -0.18f else 0.18f
            spawnVoice(60, (sampleRate * 0.09f).toInt(), brushVel, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    private fun triggerHomeLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 15)
        val stepInBar = step % 16

        // 1. Dreamy, Sparse 4-Pluck Felt-Marimba Ripple (cozier & calmer for long library browsing)
        val arpChord = HOME_ARP_VOICINGS[bar]
        val arpIdx = HOME_DREAMY_ARP_PATTERN[stepInBar]
        if (arpIdx >= 0) {
            val midi = arpChord[arpIdx % arpChord.size]
            val pan = ((arpIdx % 3) - 1) * 0.24f
            spawnVoice(
                midi = midi,
                durationFrames = (sampleRate * 0.64f).toInt(),
                velocity = 0.38f,
                pan = pan,
                timbre = VoiceTimbre.FELT_MARIMBA
            )
        }

        // 2. Distinct 16-Bar A/B Lyrical Home Menu Lounge Melody (C4..D5 warm conversational register)
        val leadMidi = HOME_LEAD_MELODY_256[step]
        if (leadMidi > 0) {
            val pan = if ((bar % 2) == 0) 0.12f else -0.12f
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * 0.84f).toInt(),
                velocity = 0.82f,
                pan = pan,
                timbre = VoiceTimbre.FELT_MARIMBA
            )
            // Tender lower-register harmony answer in Section B (Bars 9..16) and phrase landings
            if (bar >= 8 && (stepInBar == 0 || stepInBar == 8)) {
                spawnVoice(
                    midi = arpChord[0],
                    durationFrames = (sampleRate * 0.90f).toInt(),
                    velocity = 0.48f,
                    pan = -pan * 1.3f,
                    timbre = VoiceTimbre.WARM_COUNTER_MARIMBA
                )
            }
        }

        // 3. Laid-Back Dreamy Home Lounge Bass (spacious dotted-quarter / half-note sway)
        val bassRoot = HOME_BASS_ROOTS[bar]
        val bassFifth = HOME_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.76f).toInt(), 0.80f, 0f, VoiceTimbre.BOUNCY_BASS)
            7 -> if (bar % 2 == 0) {
                spawnVoice(bassFifth, (sampleRate * 0.46f).toInt(), 0.52f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
            10 -> spawnVoice(bassFifth, (sampleRate * 0.58f).toInt(), 0.60f, 0f, VoiceTimbre.BOUNCY_BASS)
        }

        // 4. Whisper-soft backbeat brush sway (automatically muted to 0 in Settings & Modals)
        if (stepInBar == 4 || stepInBar == 10 || stepInBar == 12) {
            val vel = if (stepInBar == 4 || stepInBar == 12) 0.54f else 0.30f
            val pan = if (stepInBar == 4) -0.16f else 0.16f
            spawnVoice(58, (sampleRate * 0.09f).toInt(), vel, pan, VoiceTimbre.SOFT_BRUSH)
        }
    }

    /**
     * Warm F-Major concluding resolving motif (triggered on the exact 87 BPM beat boundary when
     * finishing the Setup Wizard — zero high bells, pure felt-mallet marimba & Rhodes warmth):
     * - Steps 0..3: Gentle `Gm9/C` (`C13sus4`) pickup (`C3` bass + `G4 -> A4 -> C5` marimba)
     * - Step 4: Warm `Fmaj9` tonic resolution (`F2` bass + `F4/C5` marimba + `A3` warm counter-marimba)
     * - Steps 7..13: Relaxed mellow Fmaj9 cascade (`D4 -> G4 -> A4 -> C5 + F4`)
     * - Steps 14..31: Natural warm Rhodes pad & low-passed room echo tail fading to calm silence
     */
    private fun triggerOutroStep(outroStep: Int) {
        when (outroStep) {
            0 -> {
                spawnVoice(48, (sampleRate * 0.58f).toInt(), 0.72f, 0f, VoiceTimbre.BOUNCY_BASS) // C3
                spawnVoice(67, (sampleRate * 0.54f).toInt(), 0.80f, -0.16f, VoiceTimbre.FELT_MARIMBA) // G4
            }
            2 -> {
                spawnVoice(69, (sampleRate * 0.52f).toInt(), 0.82f, 0.14f, VoiceTimbre.FELT_MARIMBA) // A4
            }
            3 -> {
                spawnVoice(72, (sampleRate * 0.48f).toInt(), 0.76f, -0.10f, VoiceTimbre.FELT_MARIMBA) // C5
            }
            4 -> {
                // Warm Fmaj9 Tonic Downbeat Resolution
                spawnVoice(41, (sampleRate * 1.65f).toInt(), 0.88f, 0f, VoiceTimbre.BOUNCY_BASS) // F2 warm root
                spawnVoice(57, (sampleRate * 1.35f).toInt(), 0.64f, 0f, VoiceTimbre.WARM_COUNTER_MARIMBA) // A3
                spawnVoice(65, (sampleRate * 1.05f).toInt(), 0.84f, -0.20f, VoiceTimbre.FELT_MARIMBA) // F4
                spawnVoice(72, (sampleRate * 1.05f).toInt(), 0.78f, 0.20f, VoiceTimbre.FELT_MARIMBA)  // C5
            }
            7 -> {
                spawnVoice(62, (sampleRate * 0.85f).toInt(), 0.68f, -0.18f, VoiceTimbre.FELT_MARIMBA) // D4
            }
            10 -> {
                spawnVoice(67, (sampleRate * 0.95f).toInt(), 0.72f, 0.18f, VoiceTimbre.FELT_MARIMBA)  // G4
                spawnVoice(60, (sampleRate * 1.15f).toInt(), 0.52f, -0.14f, VoiceTimbre.WARM_COUNTER_MARIMBA) // C4
            }
            13 -> {
                // Final cozy Fmaj9 felt-marimba rest chord (A3 + F4 + A4 + C5 — nothing above C5!)
                spawnVoice(57, (sampleRate * 1.60f).toInt(), 0.56f, -0.16f, VoiceTimbre.WARM_COUNTER_MARIMBA) // A3
                spawnVoice(65, (sampleRate * 1.55f).toInt(), 0.68f, -0.22f, VoiceTimbre.FELT_MARIMBA) // F4
                spawnVoice(69, (sampleRate * 1.65f).toInt(), 0.76f, 0.12f, VoiceTimbre.FELT_MARIMBA)  // A4
                spawnVoice(72, (sampleRate * 1.75f).toInt(), 0.70f, 0.22f, VoiceTimbre.FELT_MARIMBA)  // C5
            }
        }
    }

    private fun computeOutroPadEnvelope(outroFrame: Int): Float {
        val totalOutroFrames = (OUTRO_SIXTEENTHS * FRAMES_PER_SIXTEENTH).toFloat()
        val holdEndFrame = (13 * FRAMES_PER_SIXTEENTH).toFloat()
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
        slot.active = true
    }

    private fun softClipToPcm16(x: Float): Short {
        val clamped = x.coerceIn(-1.4f, 1.4f)
        val saturated = clamped / (1f + 0.28f * clamped * clamped)
        return (saturated * 30_000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}

// ── Track 1: 8-Bar Setup Wizard Theme in Cozy F Major (-7 Semitones, 87 BPM) ───────────────────

// 5-voice lush chest-warm Rhodes lounge pad voicings (F3..A4):
// Bar 1: Fmaj9 | Bar 2: Dm9  | Bar 3: Gm9   | Bar 4: C13sus4
// Bar 5: Am9   | Bar 6: Dm11 | Bar 7: Bbmaj9| Bar 8: C9/13
private val WIZARD_PAD_CHORDS: Array<IntArray> = arrayOf(
    intArrayOf(53, 57, 60, 64, 67), // Fmaj9   (F3, A3, C4, E4, G4)
    intArrayOf(50, 53, 57, 60, 64), // Dm9     (D3, F3, A3, C4, E4)
    intArrayOf(55, 58, 62, 65, 69), // Gm9     (G3, Bb3, D4, F4, A4)
    intArrayOf(48, 58, 62, 65, 69), // C13sus4 (C3, Bb3, D4, F4, A4)
    intArrayOf(52, 57, 60, 64, 67), // Am7/9   (E3, A3, C4, E4, G4)
    intArrayOf(50, 57, 60, 65, 67), // Dm11    (D3, A3, C4, F4, G4)
    intArrayOf(46, 58, 62, 65, 69), // Bbmaj9  (Bb2, Bb3, D4, F4, A4)
    intArrayOf(48, 58, 62, 64, 67)  // C9/13   (C3, Bb3, D4, E4, G4)
)

private val OUTRO_PICKUP_CHORD = intArrayOf(48, 58, 62, 65, 69) // C13sus4 warm cadence pickup
private val OUTRO_FINAL_CHORD = intArrayOf(53, 57, 60, 64, 67)  // Fmaj9 home resolution

// Warm mid-low marimba arpeggio chord tones (A3..A4, MIDI 57..69)
private val WIZARD_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(57, 60, 64, 67), // Fmaj9 arp
    intArrayOf(57, 60, 64, 65), // Dm9 arp
    intArrayOf(58, 62, 65, 69), // Gm9 arp
    intArrayOf(58, 62, 65, 67), // C13sus arp
    intArrayOf(57, 60, 64, 67), // Am7 arp
    intArrayOf(57, 60, 65, 67), // Dm11 arp
    intArrayOf(58, 62, 65, 69), // Bbmaj9 arp
    intArrayOf(58, 60, 64, 67)  // C9 arp
)

// Relaxed 5-pluck airy arpeggio pattern per bar so 87 BPM groove has generous breathing room
private val WIZARD_AIRY_ARP_PATTERN = intArrayOf(
    -1, -1, 0, -1, 1, -1, -1, 2,
    -1, -1, 1, -1, 3, -1, -1, -1
)

// Warm bouncy F-major bass roots & fifths (F2=41, D3=50, G2=43, C3=48, A2=45, Bb2=46)
private val WIZARD_BASS_ROOTS = intArrayOf(41, 50, 43, 48, 45, 50, 46, 48)
private val WIZARD_BASS_FIFTHS = intArrayOf(48, 57, 50, 55, 52, 57, 53, 55)

// Relaxed, welcoming 8-bar (128-step) F-major Setup Wizard felt-marimba melody (G4..F5, MIDI 67..77)
private val WIZARD_LEAD_MELODY_128 = intArrayOf(
    // Bar 1 (Fmaj9): Warm welcoming motif A4 -> C5 -> E5 .. D5 -> C5
    69, 0, 0, 72, 0, 0, 76, 0, 0, 0, 74, 0, 72, 0, 0, 0,
    // Bar 2 (Dm9): Gentle answer A4 -> C5 -> D5 .. F5 -> E5
    69, 0, 0, 72, 0, 0, 74, 0, 0, 0, 77, 0, 76, 0, 0, 0,
    // Bar 3 (Gm9): Cozy step Bb4 -> D5 -> F5 .. D5 -> Bb4
    70, 0, 0, 74, 0, 0, 77, 0, 0, 0, 74, 0, 70, 0, 0, 0,
    // Bar 4 (C13sus4): Relaxed turnaround C5 -> D5 -> A4 -> G4 + long breath
    72, 0, 0, 74, 0, 0, 69, 0, 67, 0, 0, 0, 0, 0, 0, 0,
    // Bar 5 (Am9): Warm glide E5 -> C5 -> G4 -> A4 -> C5
    76, 0, 0, 72, 0, 0, 67, 0, 0, 0, 69, 0, 72, 0, 0, 0,
    // Bar 6 (Dm11): Soft descent F5 -> E5 -> D5 .. C5 -> A4
    77, 0, 0, 76, 0, 0, 74, 0, 0, 0, 72, 0, 69, 0, 0, 0,
    // Bar 7 (Bbmaj9): Sunny smile D5 -> F5 -> E5 .. D5 -> C5
    74, 0, 0, 77, 0, 0, 76, 0, 0, 0, 74, 0, 72, 0, 0, 0,
    // Bar 8 (C9 -> Fmaj9): Resolving skip E5 -> C5 -> D5 -> G4 + calm rest into A4
    76, 0, 0, 72, 0, 0, 74, 0, 67, 0, 0, 0, 0, 0, 0, 0
)

// ── Track 2: 16-Bar Dreamy Home Menu Lounge Song in Cozy F Major (256 Steps, 87 BPM) ───────────

// Distinct 16-bar A/B dreamy chord progression:
// Section A: Fmaj9 -> Am7 -> Dm9 -> Cm9(F9sus) -> Bbmaj9 -> Am7 -> Gm9 -> C13sus4
// Section B: Dm9 -> Am9 -> Bbmaj9 -> C9sus4 -> Fmaj9/A -> Dm11 -> Gm9 -> C13
private val HOME_PAD_CHORDS: Array<IntArray> = arrayOf(
    // Section A (Bars 1..8)
    intArrayOf(53, 57, 60, 64, 67), // Bar 1:  Fmaj9    (F3, A3, C4, E4, G4)
    intArrayOf(52, 55, 60, 64, 67), // Bar 2:  Am7      (E3, G3, C4, E4, G4)
    intArrayOf(50, 53, 57, 60, 64), // Bar 3:  Dm9      (D3, F3, A3, C4, E4)
    intArrayOf(48, 55, 58, 63, 65), // Bar 4:  Cm9/F9   (C3, G3, Bb3, Eb4, F4 - dreamy lounge modulation!)
    intArrayOf(46, 57, 58, 62, 65), // Bar 5:  Bbmaj9   (Bb2, A3, Bb3, D4, F4)
    intArrayOf(52, 57, 60, 64, 67), // Bar 6:  Am7      (E3, A3, C4, E4, G4)
    intArrayOf(55, 58, 62, 65, 69), // Bar 7:  Gm9      (G3, Bb3, D4, F4, A4)
    intArrayOf(48, 58, 60, 65, 69), // Bar 8:  C13sus4  (C3, Bb3, C4, F4, A4)
    // Section B (Bars 9..16)
    intArrayOf(50, 57, 60, 64, 65), // Bar 9:  Dm9      (D3, A3, C4, E4, F4)
    intArrayOf(52, 57, 60, 64, 67), // Bar 10: Am9      (E3, A3, C4, E4, G4)
    intArrayOf(46, 58, 62, 65, 69), // Bar 11: Bbmaj9   (Bb2, Bb3, D4, F4, A4)
    intArrayOf(48, 58, 62, 65, 67), // Bar 12: C9sus4   (C3, Bb3, D4, F4, G4)
    intArrayOf(57, 60, 64, 65, 69), // Bar 13: Fmaj9/A  (A3, C4, E4, F4, A4)
    intArrayOf(50, 57, 60, 65, 67), // Bar 14: Dm11     (D3, A3, C4, F4, G4)
    intArrayOf(55, 58, 62, 65, 69), // Bar 15: Gm9      (G3, Bb3, D4, F4, A4)
    intArrayOf(48, 58, 62, 64, 69)  // Bar 16: C13      (C3, Bb3, D4, E4, A4)
)

private val HOME_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(57, 60, 64, 67), // Bar 1
    intArrayOf(55, 60, 64, 67), // Bar 2
    intArrayOf(57, 60, 64, 65), // Bar 3
    intArrayOf(58, 62, 63, 67), // Bar 4 (Cm9 dreamy color)
    intArrayOf(58, 62, 65, 69), // Bar 5
    intArrayOf(57, 60, 64, 67), // Bar 6
    intArrayOf(58, 62, 65, 69), // Bar 7
    intArrayOf(58, 60, 65, 67), // Bar 8
    intArrayOf(57, 60, 64, 65), // Bar 9
    intArrayOf(57, 60, 64, 67), // Bar 10
    intArrayOf(58, 62, 65, 69), // Bar 11
    intArrayOf(58, 62, 65, 67), // Bar 12
    intArrayOf(57, 60, 65, 69), // Bar 13
    intArrayOf(57, 60, 65, 67), // Bar 14
    intArrayOf(58, 62, 65, 69), // Bar 15
    intArrayOf(58, 60, 64, 67)  // Bar 16
)

// Floating 4-note harp-like ripple per bar for relaxed long-session browsing
private val HOME_DREAMY_ARP_PATTERN = intArrayOf(
    -1, -1, -1, 0, -1, -1, 1, -1,
    -1, -1, 2, -1, -1, 1, -1, -1
)

private val HOME_BASS_ROOTS = intArrayOf(
    41, 45, 50, 48, 46, 45, 43, 48,
    50, 45, 46, 48, 45, 50, 43, 48
)

private val HOME_BASS_FIFTHS = intArrayOf(
    48, 52, 57, 55, 53, 52, 50, 55,
    57, 52, 53, 55, 53, 57, 50, 55
)

// Cozier, dreamier 16-bar (256-step) Home Menu lyrical marimba melody (C4..D5, MIDI 60..74)
// Features unhurried legato phrases and restful pad-breathing bars so long browsing stays fresh.
private val HOME_LEAD_MELODY_256 = intArrayOf(
    // ── Section A (Bars 1..8): Dreamy Browsing Drift ──
    // Bar 1 (Fmaj9): Floating warm sigh C5 -> A4 -> G4 + spacious rest
    72, 0, 0, 0, 69, 0, 0, 0, 67, 0, 0, 0, 0, 0, 0, 0,
    // Bar 2 (Am7): Gentle upward curl E4 -> G4 -> A4
    0, 0, 64, 0, 0, 0, 67, 0, 0, 0, 69, 0, 0, 0, 0, 0,
    // Bar 3 (Dm9): Warm settle F4 -> A4 -> C5 -> A4
    65, 0, 0, 0, 69, 0, 72, 0, 0, 0, 69, 0, 0, 0, 0, 0,
    // Bar 4 (Cm9/F9): Dreamy lounge bloom D5 -> C5 -> Bb4 + rest
    0, 0, 74, 0, 0, 0, 72, 0, 0, 0, 70, 0, 0, 0, 0, 0,
    // Bar 5 (Bbmaj9): Cozy landing A4 -> F4 -> D4 ... F4
    69, 0, 0, 65, 0, 0, 62, 0, 0, 0, 0, 0, 65, 0, 0, 0,
    // Bar 6 (Am7): Peaceful echo G4 -> E4 -> C4 (warm low-mid wood register)
    67, 0, 0, 0, 64, 0, 0, 0, 60, 0, 0, 0, 0, 0, 0, 0,
    // Bar 7 (Gm9): Gentle lift D4 -> F4 -> A4 -> G4
    62, 0, 0, 65, 0, 0, 69, 0, 0, 0, 67, 0, 0, 0, 0, 0,
    // Bar 8 (C13sus4): Calm pad-breathing bar with single warm F4 -> G4 pickup
    0, 0, 0, 0, 0, 0, 0, 0, 65, 0, 0, 0, 67, 0, 0, 0,

    // ── Section B (Bars 9..16): Cozy Lounge Answer & Turnaround ──
    // Bar 9 (Dm9): Conversational low-mid motif A4 -> F4 -> D4 -> A4
    69, 0, 0, 65, 0, 0, 62, 0, 0, 0, 69, 0, 0, 0, 0, 0,
    // Bar 10 (Am9): Dreamy answer C5 -> B4(->G4) -> E4
    0, 0, 72, 0, 0, 0, 67, 0, 0, 0, 64, 0, 0, 0, 0, 0,
    // Bar 11 (Bbmaj9): Warm embrace F4 -> Bb4 -> D5 -> C5
    65, 0, 0, 70, 0, 0, 74, 0, 0, 0, 72, 0, 0, 0, 0, 0,
    // Bar 12 (C9sus4): Soft repose A4 -> G4 + 2-beat warm Rhodes breath
    69, 0, 0, 0, 67, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
    // Bar 13 (Fmaj9/A): Nostalgic Wii-lounge wink C5 -> A4 -> F4 -> G4
    72, 0, 0, 69, 0, 0, 65, 0, 0, 0, 67, 0, 0, 0, 0, 0,
    // Bar 14 (Dm11): Mellow response A4 -> C5 -> D5 -> A4
    0, 0, 69, 0, 0, 0, 72, 0, 74, 0, 69, 0, 0, 0, 0, 0,
    // Bar 15 (Gm9): Tender step-down Bb4 -> A4 -> G4 -> F4
    70, 0, 0, 0, 69, 0, 0, 0, 67, 0, 0, 0, 65, 0, 0, 0,
    // Bar 16 (C13 -> Fmaj9): Unhurried turnaround G4 -> A4 + full half-bar breath into Bar 1
    67, 0, 0, 0, 69, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
)
