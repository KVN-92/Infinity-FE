package com.infinityfe.app.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Playback posture driving stem layering and lifecycle of the Wii-inspired 114 BPM ambient track.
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
    HOME_MENU;

    companion object {
        fun forWizardStep(step: Int): AmbientMusicScene = when (step.coerceIn(1, 7)) {
            1 -> WIZARD_STEP_1
            2 -> WIZARD_STEP_2
            3 -> WIZARD_STEP_3
            4 -> WIZARD_STEP_4
            5 -> WIZARD_STEP_5
            6 -> WIZARD_STEP_6
            else -> WIZARD_STEP_7
        }
    }
}

/**
 * Pure-Kotlin real-time stereo PCM synthesizer composing an upbeat, playful, relaxing 114 BPM
 * Wii-inspired electronic lounge track:
 * - Bright wooden rosewood marimba arpeggios & catchy syncopated call-and-response melody
 * - Soft warm electric-piano / synth major-9th lounge pads
 * - Gentle, bouncy syncopated bassline
 * - Delicate upper-octave bell counter-motif & whisper-soft brush shaker pulse (progressive wizard layering)
 * - Sample-accurate beat-quantized resolving outro motif that winds down naturally when finishing the wizard
 */
class WiiAmbientTrackDsp(
    val sampleRate: Int = SAMPLE_RATE
) {
    companion object {
        const val SAMPLE_RATE = 44_100
        // 5,802 frames per 16th-note = 23,208 frames/beat = 114.012 BPM (exact integer loop wraparound)
        const val FRAMES_PER_SIXTEENTH = 5_802
        const val SIXTEENTHS_PER_BEAT = 4
        const val FRAMES_PER_BEAT = FRAMES_PER_SIXTEENTH * SIXTEENTHS_PER_BEAT
        const val LOOP_SIXTEENTHS = 128 // 8 bars * 16 sixteenth-notes
        const val LOOP_TOTAL_FRAMES = LOOP_SIXTEENTHS * FRAMES_PER_SIXTEENTH
        const val OUTRO_SIXTEENTHS = 36 // 2.25 bars (~4.74s) concluding motif + natural warm tail

        fun midiToHz(midi: Int): Float =
            (440.0 * 2.0.pow((midi - 69) / 12.0)).toFloat()
    }

    private data class ActiveNote(
        var freqHz: Float = 0f,
        var ageFrames: Int = 0,
        var maxFrames: Int = 0,
        var velocity: Float = 0f,
        var pan: Float = 0f, // -1f (L) .. +1f (R)
        var timbre: VoiceTimbre = VoiceTimbre.MARIMBA,
        var active: Boolean = false
    )

    private enum class VoiceTimbre {
        MARIMBA,
        BELL_CHIME,
        BOUNCY_BASS,
        BRUSH_SHAKER
    }

    private val voices = Array(20) { ActiveNote() }
    private var nextVoiceCursor = 0

    // Dotted-eighth stereo room echo buffer (3 sixteenths = 17,406 stereo frames)
    private val delayFrames = FRAMES_PER_SIXTEENTH * 3
    private val delayLeft = FloatArray(delayFrames)
    private val delayRight = FloatArray(delayFrames)
    private var delayWriteIdx = 0
    private var echoLpLeft = 0f
    private var echoLpRight = 0f

    // Continuous phase accumulators for click-free warm stereo lounge pad oscillators (5 chord tones)
    private val padPhasesA = DoubleArray(5)
    private val padPhasesB = DoubleArray(5)
    private val padCurrentFreqs = FloatArray(5) { idx -> midiToHz(LOOP_PAD_CHORDS[0][idx]) }
    private var padLfoPhase = 0.0

    // Deterministic LCG PRNG for soft brush shaker texture
    private var noiseState = 0x5EED1234L

    // Sequencer transport
    var loopFrameCursor: Int = 0
        private set
    private var lastTriggeredStep: Int = -1

    var isOutroArmed: Boolean = false
        private set
    var isOutroPlaying: Boolean = false
        private set
    var isOutroCompleted: Boolean = false
        private set
    private var outroFrameCursor: Int = 0
    private var lastTriggeredOutroStep: Int = -1

    // Target & per-sample smoothed gains
    private var targetMasterVolume = 0.65f
    private var currentMasterVolume = 0f

    private var targetPadGain = 0f
    private var currentPadGain = 0f

    private var targetMarimbaGain = 0f
    private var currentMarimbaGain = 0f

    private var targetBassGain = 0f
    private var currentBassGain = 0f

    private var targetSparkleGain = 0f
    private var currentSparkleGain = 0f

    private var currentScene: AmbientMusicScene = AmbientMusicScene.SILENT

    fun setMasterVolume(volume: Float) {
        targetMasterVolume = volume.coerceIn(0f, 1f)
    }

    /**
     * Updates the musical scene (Setup Wizard steps 1..7, Home Menu, or Silent).
     * If transitioning from a Wizard scene to SILENT, call [armBeatQuantizedOutro] first for a
     * musical concluding cadence.
     */
    fun setScene(scene: AmbientMusicScene) {
        if (scene != AmbientMusicScene.SILENT && (isOutroArmed || isOutroPlaying || isOutroCompleted)) {
            // Re-entering active music cancels/resets any completed outro cleanly
            isOutroArmed = false
            isOutroPlaying = false
            isOutroCompleted = false
            outroFrameCursor = 0
            lastTriggeredOutroStep = -1
        }
        currentScene = scene
        when (scene) {
            AmbientMusicScene.SILENT -> {
                if (!isOutroArmed && !isOutroPlaying) {
                    targetPadGain = 0f
                    targetMarimbaGain = 0f
                    targetBassGain = 0f
                    targetSparkleGain = 0f
                }
            }
            AmbientMusicScene.WIZARD_STEP_1 -> {
                targetPadGain = 0.94f
                targetMarimbaGain = 0.92f
                targetBassGain = 0.28f
                targetSparkleGain = 0.0f
            }
            AmbientMusicScene.WIZARD_STEP_2 -> {
                targetPadGain = 0.96f
                targetMarimbaGain = 0.95f
                targetBassGain = 0.76f
                targetSparkleGain = 0.18f
            }
            AmbientMusicScene.WIZARD_STEP_3 -> {
                targetPadGain = 0.98f
                targetMarimbaGain = 0.98f
                targetBassGain = 0.88f
                targetSparkleGain = 0.38f
            }
            AmbientMusicScene.WIZARD_STEP_4 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 0.94f
                targetSparkleGain = 0.58f
            }
            AmbientMusicScene.WIZARD_STEP_5 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 0.98f
                targetSparkleGain = 0.76f
            }
            AmbientMusicScene.WIZARD_STEP_6 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 1.0f
                targetSparkleGain = 0.90f
            }
            AmbientMusicScene.WIZARD_STEP_7 -> {
                targetPadGain = 1.0f
                targetMarimbaGain = 1.0f
                targetBassGain = 1.0f
                targetSparkleGain = 1.0f
            }
            AmbientMusicScene.HOME_MENU -> {
                targetPadGain = 0.90f
                targetMarimbaGain = 0.86f
                targetBassGain = 0.84f
                targetSparkleGain = 0.62f
            }
        }
    }

    /**
     * Arms the resolving outro cadence to trigger cleanly on the very next beat boundary.
     */
    fun armBeatQuantizedOutro() {
        if (isOutroPlaying || isOutroCompleted) return
        if (currentMasterVolume <= 0.002f && targetMasterVolume <= 0.002f) {
            isOutroCompleted = true
            currentScene = AmbientMusicScene.SILENT
            return
        }
        isOutroArmed = true
        // Ensure full warm resolution stems are audible during the concluding motif
        targetPadGain = 1.0f
        targetMarimbaGain = 1.0f
        targetBassGain = 0.92f
        targetSparkleGain = 0.92f
    }

    fun isActivelyRendering(): Boolean {
        if (isOutroPlaying || isOutroArmed) return !isOutroCompleted
        if (currentScene != AmbientMusicScene.SILENT && targetMasterVolume > 0.001f) return true
        val residual = currentMasterVolume * (currentPadGain + currentMarimbaGain + currentBassGain + currentSparkleGain)
        return residual > 0.0015f
    }

    fun resetTransport() {
        loopFrameCursor = 0
        lastTriggeredStep = -1
        isOutroArmed = false
        isOutroPlaying = false
        isOutroCompleted = false
        outroFrameCursor = 0
        lastTriggeredOutroStep = -1
        voices.forEach { it.active = false }
        delayLeft.fill(0f)
        delayRight.fill(0f)
        echoLpLeft = 0f
        echoLpRight = 0f
    }

    /**
     * Renders [frameCount] stereo frames (`frameCount * 2` 16-bit PCM samples) into [outStereoPcm].
     */
    fun renderStereoFrames(outStereoPcm: ShortArray, frameCount: Int = outStereoPcm.size / 2) {
        val smoothCoeff = 0.00045f
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate.toDouble()

        for (frame in 0 until frameCount) {
            currentMasterVolume += (targetMasterVolume - currentMasterVolume) * smoothCoeff
            currentPadGain += (targetPadGain - currentPadGain) * smoothCoeff
            currentMarimbaGain += (targetMarimbaGain - currentMarimbaGain) * smoothCoeff
            currentBassGain += (targetBassGain - currentBassGain) * smoothCoeff
            currentSparkleGain += (targetSparkleGain - currentSparkleGain) * smoothCoeff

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

            // 2. Sequencer step triggers & harmonic pad target selection
            var padEnvelope = 1f
            val targetChord: IntArray
            if (isOutroPlaying) {
                val outroStep = outroFrameCursor / FRAMES_PER_SIXTEENTH
                if (outroStep >= OUTRO_SIXTEENTHS) {
                    isOutroPlaying = false
                    isOutroCompleted = true
                    currentScene = AmbientMusicScene.SILENT
                    targetPadGain = 0f
                    targetMarimbaGain = 0f
                    targetBassGain = 0f
                    targetSparkleGain = 0f
                    targetChord = OUTRO_FINAL_CHORD
                    padEnvelope = 0f
                } else {
                    if (outroStep != lastTriggeredOutroStep) {
                        lastTriggeredOutroStep = outroStep
                        triggerOutroStep(outroStep)
                    }
                    targetChord = if (outroStep < 4) OUTRO_PICKUP_CHORD else OUTRO_FINAL_CHORD
                    padEnvelope = computeOutroPadEnvelope(outroFrameCursor)
                    outroFrameCursor++
                }
            } else if (!isOutroCompleted && (currentScene != AmbientMusicScene.SILENT || currentMarimbaGain > 0.01f)) {
                val step = loopFrameCursor / FRAMES_PER_SIXTEENTH
                if (step != lastTriggeredStep) {
                    lastTriggeredStep = step
                    triggerLoopStep(step)
                }
                val bar = (step / 16).coerceIn(0, 7)
                targetChord = LOOP_PAD_CHORDS[bar]
                // Gentle bar-boundary breathing swell on the warm pads
                val posInBar = (loopFrameCursor % (16 * FRAMES_PER_SIXTEENTH)).toFloat() / (16f * FRAMES_PER_SIXTEENTH)
                padEnvelope = 0.88f + 0.12f * sin(posInBar * PI.toFloat())
                loopFrameCursor++
                if (loopFrameCursor >= LOOP_TOTAL_FRAMES) {
                    loopFrameCursor = 0
                    lastTriggeredStep = -1
                }
            } else {
                targetChord = OUTRO_FINAL_CHORD
                padEnvelope = 0f
            }

            // 3. Synthesize soft warm stereo lounge pad (5-note major-9th voicings with chorus detune)
            var padL = 0f
            var padR = 0f
            if (currentPadGain > 0.001f && padEnvelope > 0.001f) {
                padLfoPhase += 1.65 * invSampleRate
                if (padLfoPhase >= 1.0) padLfoPhase -= 1.0
                val chorusMod = (0.0018 * sin(twoPi * padLfoPhase)).toFloat()

                for (c in 0 until 5) {
                    val desiredHz = midiToHz(targetChord[c])
                    padCurrentFreqs[c] += (desiredHz - padCurrentFreqs[c]) * 0.0016f
                    val baseHz = padCurrentFreqs[c]

                    val incA = (baseHz * (1f - chorusMod)) * invSampleRate
                    val incB = (baseHz * (1f + chorusMod)) * invSampleRate
                    padPhasesA[c] += incA
                    if (padPhasesA[c] >= 1.0) padPhasesA[c] -= 1.0
                    padPhasesB[c] += incB
                    if (padPhasesB[c] >= 1.0) padPhasesB[c] -= 1.0

                    // Warm Rhodes-like fundamental + gentle 2nd harmonic warmth
                    val oscA = sin(twoPi * padPhasesA[c]).toFloat() +
                        0.16f * sin(2.0 * twoPi * padPhasesA[c]).toFloat()
                    val oscB = sin(twoPi * padPhasesB[c]).toFloat() +
                        0.16f * sin(2.0 * twoPi * padPhasesB[c]).toFloat()

                    val noteWeight = if (c == 0) 0.24f else 0.18f
                    val stereoSpread = (c - 2) * 0.14f
                    padL += (oscA * (0.55f - stereoSpread * 0.5f) + oscB * 0.25f) * noteWeight
                    padR += (oscB * (0.55f + stereoSpread * 0.5f) + oscA * 0.25f) * noteWeight
                }
                val padGain = currentPadGain * padEnvelope * 0.165f
                padL *= padGain
                padR *= padGain
            }

            // 4. Synthesize active polyphonic voices (Marimba, Bell Chime, Bouncy Bass, Soft Brush)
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
                // Smooth 2.4ms raised-cosine mallet attack prevents digital clicks
                val attack = if (age < 106) {
                    0.5f * (1f - cos(PI.toFloat() * age / 106f))
                } else {
                    1f
                }
                // Smooth release fade over final 220 frames
                val remaining = v.maxFrames - age
                val tailFade = if (remaining < 220) remaining / 220f else 1f

                val rawSample: Float
                val stemGain: Float
                val feedsEcho: Boolean

                when (v.timbre) {
                    VoiceTimbre.MARIMBA -> {
                        // Rosewood marimba bar: warm fundamental + tuned 3.98x arch harmonic + soft mallet thud
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val body = sin(w) * exp(-t * 8.4f)
                        val woodOvertone = 0.23f * sin(w * 3.98f) * exp(-t * 36.0f)
                        val malletThud = 0.09f * sin(w * 1.50f) * exp(-t * 88.0f)
                        rawSample = (body + woodOvertone + malletThud) * v.velocity * attack * tailFade * 0.30f
                        stemGain = currentMarimbaGain
                        feedsEcho = true
                    }
                    VoiceTimbre.BELL_CHIME -> {
                        // Soft celesta / glassy kalimba sparkle overtone
                        val w = (twoPi * v.freqHz * t).toFloat()
                        val fundamental = sin(w) * exp(-t * 5.6f)
                        val shimmer = 0.18f * sin(w * 2.0f) * exp(-t * 14.0f) +
                            0.08f * sin(w * 5.02f) * exp(-t * 28.0f)
                        rawSample = (fundamental + shimmer) * v.velocity * attack * tailFade * 0.20f
                        stemGain = currentSparkleGain
                        feedsEcho = true
                    }
                    VoiceTimbre.BOUNCY_BASS -> {
                        // Gentle, bouncy upright/synth lounge bass with subtle 18ms pitch envelope punch
                        val pitchEnv = 1f + 0.16f * exp(-t * 62.0f)
                        val w = (twoPi * v.freqHz * pitchEnv * t).toFloat()
                        val sub = sin(w) * exp(-t * 5.2f)
                        val warm2nd = 0.20f * sin(w * 2.0f) * exp(-t * 9.5f)
                        rawSample = (sub + warm2nd) * v.velocity * attack * tailFade * 0.34f
                        stemGain = currentBassGain
                        feedsEcho = false
                    }
                    VoiceTimbre.BRUSH_SHAKER -> {
                        // Whisper-soft filtered lounge brush tick
                        noiseState = (noiseState * 6364136223846793005L + 1442695040888963407L)
                        val white = ((noiseState ushr 33).toInt() / 1073741824f) - 1f
                        val env = exp(-t * 58.0f)
                        rawSample = white * env * v.velocity * attack * tailFade * 0.045f
                        stemGain = currentSparkleGain
                        feedsEcho = false
                    }
                }

                v.ageFrames = age + 1
                if (stemGain <= 0.001f) continue

                val scaled = rawSample * stemGain
                val leftGain = (0.5f * (1f - v.pan)).coerceIn(0.08f, 0.92f)
                val rightGain = (0.5f * (1f + v.pan)).coerceIn(0.08f, 0.92f)
                val sL = scaled * leftGain * 1.4f
                val sR = scaled * rightGain * 1.4f

                dryVoicesL += sL
                dryVoicesR += sR
                if (feedsEcho) {
                    marimbaSendL += sL
                    marimbaSendR += sR
                }
            }

            // 5. Warm dotted-eighth stereo room echo on marimba & bell voices
            val echoOutL = delayLeft[delayWriteIdx]
            val echoOutR = delayRight[delayWriteIdx]
            // Gentle one-pole low-pass filter inside echo feedback loop so repeats sound warm and distant
            echoLpLeft += ((marimbaSendR * 0.34f + echoOutR * 0.22f) - echoLpLeft) * 0.24f
            echoLpRight += ((marimbaSendL * 0.34f + echoOutL * 0.22f) - echoLpRight) * 0.24f
            delayLeft[delayWriteIdx] = echoLpLeft
            delayRight[delayWriteIdx] = echoLpRight
            delayWriteIdx++
            if (delayWriteIdx >= delayFrames) delayWriteIdx = 0

            // 6. Master mix + warm soft-knee saturation limiter
            val mixL = (padL + dryVoicesL + echoOutL * 0.55f) * currentMasterVolume
            val mixR = (padR + dryVoicesR + echoOutR * 0.55f) * currentMasterVolume

            outStereoPcm[frame * 2] = softClipToPcm16(mixL)
            outStereoPcm[frame * 2 + 1] = softClipToPcm16(mixR)
        }
    }

    private fun triggerLoopStep(step: Int) {
        val bar = (step / 16).coerceIn(0, 7)
        val stepInBar = step % 16

        // 1. Bright Marimba Arpeggio Bed (gentle bubbling 16th-note Wii-lounge accompaniment)
        val arpChord = LOOP_ARP_VOICINGS[bar]
        val arpPatternIdx = MARIMBA_ARP_PATTERN[stepInBar]
        if (arpPatternIdx >= 0) {
            val midi = arpChord[arpPatternIdx % arpChord.size]
            val pan = ((arpPatternIdx % 3) - 1) * 0.24f
            val vel = if (stepInBar % 4 == 0) 0.56f else 0.42f
            spawnVoice(
                midi = midi,
                durationFrames = (sampleRate * 0.36f).toInt(),
                velocity = vel,
                pan = pan,
                timbre = VoiceTimbre.MARIMBA
            )
        }

        // 2. Simple, Catchy, Syncopated Wii-Inspired Lead Marimba Melody
        val leadMidi = LEAD_MELODY_128[step]
        if (leadMidi > 0) {
            val pan = if ((step / 4) % 2 == 0) 0.16f else -0.16f
            spawnVoice(
                midi = leadMidi,
                durationFrames = (sampleRate * 0.52f).toInt(),
                velocity = 0.92f,
                pan = pan,
                timbre = VoiceTimbre.MARIMBA
            )
            // Upper sparkle bell-marimba double on accented phrase peaks (audible in Steps 4..7 & Home)
            if (stepInBar == 0 || stepInBar == 6 || stepInBar == 10) {
                spawnVoice(
                    midi = leadMidi + 12,
                    durationFrames = (sampleRate * 0.62f).toInt(),
                    velocity = 0.52f,
                    pan = -pan * 1.3f,
                    timbre = VoiceTimbre.BELL_CHIME
                )
            }
        }

        // 3. Gentle, Bouncy Syncopated Bassline (root / fifth bossa-lounge bounce)
        val bassRoot = LOOP_BASS_ROOTS[bar]
        val bassFifth = LOOP_BASS_FIFTHS[bar]
        when (stepInBar) {
            0 -> spawnVoice(bassRoot, (sampleRate * 0.46f).toInt(), 0.88f, 0f, VoiceTimbre.BOUNCY_BASS)
            3 -> spawnVoice(bassFifth, (sampleRate * 0.24f).toInt(), 0.48f, 0f, VoiceTimbre.BOUNCY_BASS)
            6 -> spawnVoice(bassRoot, (sampleRate * 0.38f).toInt(), 0.76f, 0f, VoiceTimbre.BOUNCY_BASS)
            10 -> spawnVoice(bassFifth, (sampleRate * 0.40f).toInt(), 0.72f, 0f, VoiceTimbre.BOUNCY_BASS)
            14 -> {
                val nextRoot = LOOP_BASS_ROOTS[(bar + 1) % 8]
                val approach = if (nextRoot > bassRoot) nextRoot - 2 else nextRoot + 2
                spawnVoice(approach, (sampleRate * 0.24f).toInt(), 0.54f, 0f, VoiceTimbre.BOUNCY_BASS)
            }
        }

        // 4. Whisper-soft lounge brush shaker on 8th/syncopated 16ths (blooms in Steps 2..7)
        if (stepInBar % 2 == 0 || stepInBar == 3 || stepInBar == 11) {
            val brushVel = when {
                stepInBar == 4 || stepInBar == 12 -> 0.78f
                stepInBar % 4 == 0 -> 0.52f
                else -> 0.34f
            }
            val pan = if (stepInBar % 4 < 2) -0.22f else 0.22f
            spawnVoice(72, (sampleRate * 0.08f).toInt(), brushVel, pan, VoiceTimbre.BRUSH_SHAKER)
        }
    }

    /**
     * Concluding resolving motif (triggered on the exact beat boundary when the Setup Wizard completes):
     * - Steps 0..3: Gentle sunny Dm9/G pickup flourish (`D5 -> E5 -> G5`)
     * - Step 4: Warm Cmaj9 tonic resolution (`C2` bass + `C5/G5` marimba)
     * - Steps 6..12: Playful ascending Wii-style closing bell-marimba arpeggio (`A5 -> B5 -> D6 -> E6 + C6`)
     * - Steps 13..35: Natural warm major-9th lounge pad & room echo tail fading smoothly to silence
     */
    private fun triggerOutroStep(outroStep: Int) {
        when (outroStep) {
            0 -> {
                spawnVoice(55, (sampleRate * 0.45f).toInt(), 0.72f, 0f, VoiceTimbre.BOUNCY_BASS) // G3
                spawnVoice(74, (sampleRate * 0.42f).toInt(), 0.84f, -0.18f, VoiceTimbre.MARIMBA) // D5
            }
            2 -> {
                spawnVoice(76, (sampleRate * 0.42f).toInt(), 0.86f, 0.14f, VoiceTimbre.MARIMBA) // E5
            }
            3 -> {
                spawnVoice(79, (sampleRate * 0.38f).toInt(), 0.78f, -0.10f, VoiceTimbre.MARIMBA) // G5
            }
            4 -> {
                // Tonic Cmaj9 Downbeat Resolution
                spawnVoice(48, (sampleRate * 1.35f).toInt(), 0.92f, 0f, VoiceTimbre.BOUNCY_BASS) // C3 warm root
                spawnVoice(72, (sampleRate * 0.85f).toInt(), 0.86f, -0.22f, VoiceTimbre.MARIMBA) // C5
                spawnVoice(79, (sampleRate * 0.85f).toInt(), 0.84f, 0.22f, VoiceTimbre.MARIMBA)  // G5
                spawnVoice(84, (sampleRate * 1.10f).toInt(), 0.56f, 0f, VoiceTimbre.BELL_CHIME)  // C6
            }
            6 -> {
                spawnVoice(81, (sampleRate * 0.65f).toInt(), 0.74f, -0.18f, VoiceTimbre.MARIMBA) // A5
            }
            8 -> {
                spawnVoice(83, (sampleRate * 0.70f).toInt(), 0.76f, 0.18f, VoiceTimbre.MARIMBA)  // B5
                spawnVoice(83, (sampleRate * 0.95f).toInt(), 0.46f, -0.15f, VoiceTimbre.BELL_CHIME)
            }
            10 -> {
                spawnVoice(86, (sampleRate * 0.85f).toInt(), 0.78f, -0.14f, VoiceTimbre.MARIMBA) // D6
                spawnVoice(86, (sampleRate * 1.10f).toInt(), 0.52f, 0.16f, VoiceTimbre.BELL_CHIME)
            }
            12 -> {
                // Final gentle major-9th tonic bell-marimba bloom
                spawnVoice(76, (sampleRate * 1.30f).toInt(), 0.66f, -0.24f, VoiceTimbre.MARIMBA) // E5
                spawnVoice(84, (sampleRate * 1.40f).toInt(), 0.82f, 0.12f, VoiceTimbre.MARIMBA)  // C6
                spawnVoice(88, (sampleRate * 1.65f).toInt(), 0.62f, -0.12f, VoiceTimbre.BELL_CHIME) // E6
                spawnVoice(91, (sampleRate * 1.75f).toInt(), 0.44f, 0.24f, VoiceTimbre.BELL_CHIME)  // G6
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
            // Smooth cosine-squared natural decay down to zero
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
        // Gentle analog-style soft saturator prevents harsh clipping while preserving headroom
        val clamped = x.coerceIn(-1.4f, 1.4f)
        val saturated = clamped / (1f + 0.28f * clamped * clamped)
        return (saturated * 30_500f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}

// ── 8-Bar Wii-Inspired Sunny Bossa-Lounge Harmony & Melody Tables ─────────────────────────────

// 5-voice lush major-9th / 11th / 13th lounge pad voicings:
// Bar 1: Cmaj9 | Bar 2: Am9 | Bar 3: Dm9 | Bar 4: G13sus4
// Bar 5: Em9   | Bar 6: Am11| Bar 7: Fmaj9| Bar 8: G13 -> Cmaj9
private val LOOP_PAD_CHORDS: Array<IntArray> = arrayOf(
    intArrayOf(60, 64, 67, 71, 74), // Cmaj9  (C4, E4, G4, B4, D5)
    intArrayOf(57, 60, 64, 67, 71), // Am9    (A3, C4, E4, G4, B4)
    intArrayOf(62, 65, 69, 72, 76), // Dm9    (D4, F4, A4, C5, E5)
    intArrayOf(55, 65, 69, 72, 76), // G13sus (G3, F4, A4, C5, E5)
    intArrayOf(64, 67, 71, 74, 78), // Em9    (E4, G4, B4, D5, F#5)
    intArrayOf(57, 64, 67, 72, 74), // Am11   (A3, E4, G4, C5, D5)
    intArrayOf(53, 65, 69, 72, 76), // Fmaj9  (F3, F4, A4, C5, E5)
    intArrayOf(55, 65, 69, 71, 74)  // G9/13  (G3, F4, A4, B4, D5)
)

private val OUTRO_PICKUP_CHORD = intArrayOf(55, 65, 69, 72, 76) // G13sus4 warm cadence pickup
private val OUTRO_FINAL_CHORD = intArrayOf(60, 64, 67, 71, 74)  // Cmaj9 home resolution

// Companion bubbling marimba arpeggio chord tones (mid-upper register)
private val LOOP_ARP_VOICINGS: Array<IntArray> = arrayOf(
    intArrayOf(64, 67, 71, 74), // Cmaj9 arp
    intArrayOf(64, 67, 71, 72), // Am9 arp
    intArrayOf(65, 69, 72, 76), // Dm9 arp
    intArrayOf(65, 69, 72, 74), // G13sus arp
    intArrayOf(67, 71, 74, 76), // Em9 arp
    intArrayOf(64, 67, 72, 74), // Am11 arp
    intArrayOf(65, 69, 72, 76), // Fmaj9 arp
    intArrayOf(65, 67, 71, 74)  // G9 arp
)

// Gentle off-beat marimba arpeggio pattern (-1 = rest so rhythm stays airy and never cluttered)
private val MARIMBA_ARP_PATTERN = intArrayOf(
    -1, 0, 1, -1, 2, -1, 1, 3,
    -1, 2, -1, 1, 0, -1, 2, -1
)

// Warm bouncy bass roots & fifths (MIDI 48 = C3, 45 = A2, 50 = D3, 43 = G2, 52 = E3, 41 = F2)
private val LOOP_BASS_ROOTS = intArrayOf(48, 45, 50, 43, 52, 45, 41, 43)
private val LOOP_BASS_FIFTHS = intArrayOf(55, 52, 57, 50, 59, 52, 48, 50)

// Simple, catchy, syncopated 8-bar (128-step) Wii-style playful marimba hook (0 = rest).
// Built on memorable bossa-pop dotted-8th syncopation (steps 0, 3, 6, 10) with cheerful breath spaces!
private val LEAD_MELODY_128 = intArrayOf(
    // Bar 1 (Cmaj9): Bright welcoming motif E5 -> G5 -> B5 .. A5 -> G5
    76, 0, 0, 79, 0, 0, 83, 0, 0, 0, 81, 0, 79, 0, 0, 0,
    // Bar 2 (Am9): Playful answer E5 -> G5 -> A5 .. C6 -> B5
    76, 0, 0, 79, 0, 0, 81, 0, 0, 0, 84, 0, 83, 0, 79, 0,
    // Bar 3 (Dm9): Sunny step-up F5 -> A5 -> C6 .. A5 -> F5
    77, 0, 0, 81, 0, 0, 84, 0, 0, 0, 81, 0, 77, 0, 0, 0,
    // Bar 4 (G13sus4): Bouncy turnaround G5 -> A5 -> E5 .. D5 (breathing space before Phrase B)
    79, 0, 0, 81, 0, 0, 76, 0, 74, 0, 0, 0, 0, 0, 79, 0,
    // Bar 5 (Em9): Dreamy lift B5 -> G5 -> D6 .. B5 -> G5
    83, 0, 0, 79, 0, 0, 86, 0, 0, 0, 83, 0, 79, 0, 0, 0,
    // Bar 6 (Am11): Cozy wink C6 -> B5 -> A5 .. G5 -> E5
    84, 0, 0, 83, 0, 0, 81, 0, 0, 0, 79, 0, 76, 0, 0, 0,
    // Bar 7 (Fmaj9): Warm smile A5 -> C6 -> E6 .. D6 -> C6
    81, 0, 0, 84, 0, 0, 88, 0, 0, 0, 86, 0, 84, 0, 81, 0,
    // Bar 8 (G9 -> Cmaj9): Resolving playful skip B5 -> G5 -> A5 -> D5 (loops seamlessly to E5!)
    83, 0, 0, 79, 0, 0, 81, 0, 74, 0, 0, 0, 0, 0, 0, 0
)
