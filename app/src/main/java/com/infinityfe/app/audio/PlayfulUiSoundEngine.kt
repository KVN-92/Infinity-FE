package com.infinityfe.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.ui.input.GamepadAction
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Deterministic sonic families for UI feedback across controller and touchscreen:
 * - Four distinct spatial directional tones ([MOVE_UP], [MOVE_RIGHT], [MOVE_LEFT], [MOVE_DOWN])
 * - Consistent fixed sounds for [CONFIRM], [BACK], [TAB_PREV], [TAB_NEXT], [BOUNDARY_BUMP], and [GAME_LAUNCH].
 */
enum class UiSoundKind {
    MOVE_UP,
    MOVE_RIGHT,
    MOVE_LEFT,
    MOVE_DOWN,
    /** Generic non-directional touch selection highlight (resolves deterministically to [MOVE_RIGHT] tone). */
    MOVE,
    CONFIRM,
    BACK,
    TAB_PREV,
    TAB_NEXT,
    BOUNDARY_BUMP,
    GAME_LAUNCH;

    val isDirectionalMove: Boolean
        get() = this == MOVE_UP ||
            this == MOVE_RIGHT ||
            this == MOVE_LEFT ||
            this == MOVE_DOWN ||
            this == MOVE
}

/**
 * Four distinct deterministic spatial directions:
 * - In [UiSoundProfile.STEAM_MATTE] (default): subtle low-resonance matte slate micro-ticks (`215..308 Hz`)
 * - In [UiSoundProfile.PLAYFUL_MARIMBA]: crisp `C / G` upper-fifth plucks (`392..659.25 Hz`)
 */
enum class MoveDirectionTone(
    val index: Int,
    val frequencyHz: Float,
    val matteTickHz: Float
) {
    DOWN(0, 392.00f, 215.0f),
    LEFT(1, 523.25f, 246.0f),
    RIGHT(2, 587.33f, 276.0f),
    UP(3, 659.25f, 308.0f);

    companion object {
        fun forSoundKind(kind: UiSoundKind): MoveDirectionTone = when (kind) {
            UiSoundKind.MOVE_DOWN -> DOWN
            UiSoundKind.MOVE_LEFT -> LEFT
            UiSoundKind.MOVE_RIGHT -> RIGHT
            UiSoundKind.MOVE_UP -> UP
            else -> RIGHT
        }
    }
}

/**
 * Anti-annoyance fast-scroll governor:
 * - Single deliberate taps (`elapsed >= 195ms`): crisp full-volume tick (`1.0f` gain, `46ms` min gate)
 * - Brisk taps (`135ms..195ms`): softened `0.72f` gain (`68ms` min gate)
 * - Held rapid scrolling (`< 135ms` streak): throttles trigger rate to `86ms` and ducks gain to
 *   `0.36f` at a steady `1.0f` pitch rate so flying through hundreds of games stays clean and consistent.
 */
data class MoveTriggerDecision(
    val shouldPlay: Boolean,
    val gainMultiplier: Float,
    val rateMultiplier: Float
)

class FastScrollAudioGovernor {
    private var lastAcceptedMoveMs: Long = -1_000L
    private var lastRawMoveAttemptMs: Long = -1_000L
    private var rapidStreak: Int = 0

    fun evaluateMove(nowMs: Long): MoveTriggerDecision {
        val rawGap = (nowMs - lastRawMoveAttemptMs).coerceAtLeast(0L)
        lastRawMoveAttemptMs = nowMs

        if (rawGap >= 195L) {
            rapidStreak = 0
        } else if (rawGap < 135L) {
            rapidStreak = (rapidStreak + 1).coerceAtMost(16)
        }

        val minIntervalMs = when {
            rapidStreak >= 5 -> 86L
            rapidStreak >= 2 -> 68L
            else -> 46L
        }

        val sinceAccepted = nowMs - lastAcceptedMoveMs
        if (sinceAccepted in 0L until minIntervalMs) {
            return MoveTriggerDecision(shouldPlay = false, gainMultiplier = 0f, rateMultiplier = 1f)
        }
        lastAcceptedMoveMs = nowMs

        val gain = when {
            rapidStreak >= 6 -> 0.36f
            rapidStreak >= 3 -> 0.50f
            rapidStreak >= 1 -> 0.72f
            else -> 1.0f
        }
        return MoveTriggerDecision(shouldPlay = true, gainMultiplier = gain, rateMultiplier = 1.0f)
    }

    fun reset() {
        lastAcceptedMoveMs = -1_000L
        lastRawMoveAttemptMs = -1_000L
        rapidStreak = 0
    }
}

/**
 * Pure-Kotlin studio waveform generator producing both:
 * 1. **SteamOS Matte** (`UiSoundProfile.STEAM_MATTE`, default): crisp, short, damped low-resonance
 *    matte mechanical micro-ticks (`32ms–62ms`) inspired by Steam Deck / modern handheld console UIs.
 * 2. **Warm Marimba** (`UiSoundProfile.PLAYFUL_MARIMBA`): melodic `C / G` glassy console plucks.
 * 3. **Kid Bubbly**: playful upward bubble pops when a Kid OS profile is active.
 */
object PlayfulUiSoundSynthesizer {
    const val SAMPLE_RATE = 44_100
    const val REFERENCE_SFX_SCALE = 0.66f

    val DIRECTIONAL_MOVE_FREQS_HZ = floatArrayOf(
        MoveDirectionTone.DOWN.frequencyHz,
        MoveDirectionTone.LEFT.frequencyHz,
        MoveDirectionTone.RIGHT.frequencyHz,
        MoveDirectionTone.UP.frequencyHz
    )

    // -------------------------------------------------------------------------
    // 1. SteamOS Matte Profile (Default)
    // -------------------------------------------------------------------------

    fun buildSteamMatteDirectionalTickWav(tone: MoveDirectionTone): ByteArray {
        val baseHz = tone.matteTickHz
        val frames = (SAMPLE_RATE * 0.034f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            // Rapid pitch settle gives a tactile damped keycap micro-tick with zero musical ring
            val instFreq = baseHz + (baseHz * 0.55f) * exp(-t * 190.0f)
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 24) // ~0.54ms crisp click-free onset
            val body = sin(phase).toFloat() * exp(-t * 118.0f)
            val clickTransient = 0.32f * sin(phase * 2.35).toFloat() * exp(-t * 280.0f)
            val raw = (body + clickTransient) * attack * tailFade(i, frames, 120) * 0.64f * REFERENCE_SFX_SCALE
            // Warm ~2.4 kHz 2-stage matte low-pass eliminates harsh treble clickiness
            lp1 += (raw - lp1) * 0.36f
            lp2 += (lp1 - lp2) * 0.44f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSteamMatteConfirmWav(): ByteArray {
        val f1 = 250.0f
        val f2 = 375.0f
        val frames = (SAMPLE_RATE * 0.064f).toInt()
        val step2Start = (SAMPLE_RATE * 0.018f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 26)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 92.0f) +
                    0.22f * sin(w1 * 2.1f) * exp(-t1 * 185.0f)
                ) * a1 * 0.46f
            if (i >= step2Start) {
                val j = i - step2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 26)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 76.0f) +
                        0.20f * sin(w2 * 2.05f) * exp(-t2 * 165.0f)
                    ) * a2 * 0.52f
            }
            sample *= tailFade(i, frames, 150) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.42f
            lp2 += (lp1 - lp2) * 0.48f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSteamMatteBackWav(): ByteArray {
        val f1 = 320.0f
        val f2 = 205.0f
        val frames = (SAMPLE_RATE * 0.060f).toInt()
        val step2Start = (SAMPLE_RATE * 0.016f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 28)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 96.0f) +
                    0.18f * sin(w1 * 2.0f) * exp(-t1 * 190.0f)
                ) * a1 * 0.42f
            if (i >= step2Start) {
                val j = i - step2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 28)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 82.0f) +
                        0.16f * sin(w2 * 2.0f) * exp(-t2 * 175.0f)
                    ) * a2 * 0.48f
            }
            sample *= tailFade(i, frames, 150) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.38f
            lp2 += (lp1 - lp2) * 0.44f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSteamMatteTabSwitchWav(brightForward: Boolean): ByteArray {
        val f1 = if (brightForward) 275.0f else 330.0f
        val f2 = if (brightForward) 348.0f else 262.0f
        val frames = (SAMPLE_RATE * 0.048f).toInt()
        val stagger = (SAMPLE_RATE * 0.011f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 24)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = sin(w1) * exp(-t1 * 105.0f) * a1 * 0.42f
            if (i >= stagger) {
                val j = i - stagger
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 24)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 94.0f) +
                        0.18f * sin(w2 * 2.0f) * exp(-t2 * 180.0f)
                    ) * a2 * 0.44f
            }
            sample *= tailFade(i, frames, 130) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.40f
            lp2 += (lp1 - lp2) * 0.46f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSteamMatteGameLaunchWav(): ByteArray {
        // Sleek low-resonance SteamOS console ignition pulse: warm fifth swell without toy chimes
        val notes = floatArrayOf(196.00f, 293.66f, 392.00f)
        val startsSec = floatArrayOf(0f, 0.028f, 0.062f)
        val frames = (SAMPLE_RATE * 0.25f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (startsSec[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 48)
                    val w = (2.0 * PI * notes[n] * t).toFloat()
                    val decay = if (n == notes.lastIndex) 16.5f else 24.0f
                    sample += (
                        sin(w) * exp(-t * decay) +
                            0.18f * sin(w * 2.0f) * exp(-t * (decay * 2.1f))
                        ) * att * 0.30f
                }
            }
            sample *= tailFade(i, frames, 320) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.48f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    // -------------------------------------------------------------------------
    // 2. Warm Glassy Marimba Profile (Optional)
    // -------------------------------------------------------------------------

    fun buildDirectionalMoveMarimbaWav(tone: MoveDirectionTone): ByteArray {
        val freq = tone.frequencyHz
        val frames = (SAMPLE_RATE * 0.074f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 40)
            val tail = tailFade(i, frames, 160)
            val w = (2.0 * PI * freq * t).toFloat()
            val clearBody = sin(w) * exp(-t * 42.0f)
            val glassySecond = 0.28f * sin(w * 2.0f) * exp(-t * 68.0f)
            val crystalChime = 0.19f * sin(w * 3.01f) * exp(-t * 115.0f)
            val snappyTransient = 0.13f * sin(w * 5.38f) * exp(-t * 185.0f)
            val raw = (clearBody + glassySecond + crystalChime + snappyTransient) *
                attack * tail * 0.54f * REFERENCE_SFX_SCALE
            lp += (raw - lp) * 0.72f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildConfirmDyadWav(): ByteArray {
        val f1 = 523.25f
        val f2 = 783.99f
        val frames = (SAMPLE_RATE * 0.145f).toInt()
        val note2Start = (SAMPLE_RATE * 0.034f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 38)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 32.0f) +
                    0.24f * sin(w1 * 2.0f) * exp(-t1 * 62.0f) +
                    0.15f * sin(w1 * 3.01f) * exp(-t1 * 110.0f)
                ) * a1 * 0.42f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 38)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 25.0f) +
                        0.25f * sin(w2 * 2.0f) * exp(-t2 * 54.0f) +
                        0.14f * sin(w2 * 3.01f) * exp(-t2 * 98.0f)
                    ) * a2 * 0.46f
            }
            sample *= tailFade(i, frames, 200) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.72f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildBackPluckWav(): ByteArray {
        val f1 = 659.25f
        val f2 = 523.25f
        val frames = (SAMPLE_RATE * 0.135f).toInt()
        val note2Start = (SAMPLE_RATE * 0.032f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 40)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 34.0f) +
                    0.22f * sin(w1 * 2.0f) * exp(-t1 * 66.0f) +
                    0.12f * sin(w1 * 3.01f) * exp(-t1 * 118.0f)
                ) * a1 * 0.39f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 40)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 28.0f) +
                        0.22f * sin(w2 * 2.0f) * exp(-t2 * 58.0f) +
                        0.12f * sin(w2 * 3.01f) * exp(-t2 * 108.0f)
                    ) * a2 * 0.44f
            }
            sample *= tailFade(i, frames, 190) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.68f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildTabSwitchWav(brightForward: Boolean): ByteArray {
        val root = if (brightForward) 523.25f else 440.00f
        val fifth = if (brightForward) 783.99f else 659.25f
        val frames = (SAMPLE_RATE * 0.115f).toInt()
        val stagger = (SAMPLE_RATE * 0.015f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 38)
            val w1 = (2.0 * PI * root * t).toFloat()
            var sample = (
                sin(w1) * exp(-t * 32.0f) +
                    0.20f * sin(w1 * 2.0f) * exp(-t * 60.0f) +
                    0.12f * sin(w1 * 3.01f) * exp(-t * 105.0f)
                ) * a1 * 0.36f
            if (i >= stagger) {
                val j = i - stagger
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 38)
                val w2 = (2.0 * PI * fifth * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 29.0f) +
                        0.20f * sin(w2 * 2.0f) * exp(-t2 * 58.0f) +
                        0.12f * sin(w2 * 3.01f) * exp(-t2 * 102.0f)
                    ) * a2 * 0.34f
            }
            sample *= tailFade(i, frames, 180) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.70f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildBoundaryBumpWav(): ByteArray {
        // Deep, warm, muted console dead-end thump (98 Hz -> 46 Hz over 78ms)
        val frames = (SAMPLE_RATE * 0.078f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        var phase = 0.0
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val freq = 46.0f + 52.0f * exp(-t * 48.0f)
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val att = raisedCosineAttack(i, 36)
            val env = exp(-t * 34.0f)
            val body = sin(phase).toFloat() * env
            val warmth = 0.24f * sin(phase * 1.5).toFloat() * exp(-t * 68.0f)
            val knock = 0.14f * sin(phase * 2.02).toFloat() * exp(-t * 115.0f)
            var sample = (body + warmth + knock) * att * 0.72f
            sample *= tailFade(i, frames, 240) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.22f
            lp2 += (lp1 - lp2) * 0.28f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildGameLaunchChimeWav(): ByteArray {
        val notes = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f)
        val startsSec = floatArrayOf(0f, 0.048f, 0.096f, 0.148f)
        val frames = (SAMPLE_RATE * 0.48f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (startsSec[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 44)
                    val w = (2.0 * PI * notes[n] * t).toFloat()
                    val decay = if (n == notes.lastIndex) 8.4f else 17.0f
                    sample += (
                        sin(w) * exp(-t * decay) +
                            0.22f * sin(w * 2.0f) * exp(-t * (decay * 1.9f)) +
                            0.12f * sin(w * 3.01f) * exp(-t * (decay * 3.2f))
                        ) * att * 0.25f
                    if (n == notes.lastIndex) {
                        val wHarm = (2.0 * PI * 987.77f * t).toFloat()
                        sample += sin(wHarm) * exp(-t * 9.5f) * att * 0.15f
                    }
                }
            }
            sample *= tailFade(i, frames, 440) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.72f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    // -------------------------------------------------------------------------
    // 3. Playful Kid OS Bubble Bank
    // -------------------------------------------------------------------------

    fun buildKidDirectionalBubblePopWav(tone: MoveDirectionTone): ByteArray {
        val baseFreq = tone.frequencyHz * 1.12f
        val frames = (SAMPLE_RATE * 0.082f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val bubbleSweep = 0.78f + 0.34f * (1f - exp(-t * 54.0f))
            val instFreq = baseFreq * bubbleSweep
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val att = raisedCosineAttack(i, 36)
            val env = exp(-t * 34.0f)
            val body = sin(phase).toFloat() * env
            val sparkle = 0.24f * sin(phase * 2.0).toFloat() * exp(-t * 62.0f)
            val raw = (body + sparkle) * att * tailFade(i, frames, 180) * 0.56f * REFERENCE_SFX_SCALE
            lp += (raw - lp) * 0.68f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildKidConfirmBubbleChimeWav(): ByteArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f)
        val starts = floatArrayOf(0f, 0.032f, 0.064f)
        val frames = (SAMPLE_RATE * 0.195f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (starts[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 36)
                    val sweep = 0.90f + 0.13f * (1f - exp(-t * 70.0f))
                    val w = (2.0 * PI * notes[n] * sweep * t).toFloat()
                    sample += (
                        sin(w) * exp(-t * 22.0f) +
                            0.26f * sin(w * 2.0f) * exp(-t * 48.0f)
                        ) * att * 0.34f
                }
            }
            sample *= tailFade(i, frames, 240) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.72f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildKidBackBubbleBoingWav(): ByteArray {
        val frames = (SAMPLE_RATE * 0.135f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val freq = 523.25f + 220.0f * exp(-t * 26.0f)
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val att = raisedCosineAttack(i, 42)
            val sample = (
                sin(phase).toFloat() * exp(-t * 24.0f) +
                    0.20f * sin(phase * 2.0).toFloat() * exp(-t * 52.0f)
                ) * att * tailFade(i, frames, 190) * 0.48f * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.64f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildKidTabSparkleWav(brightForward: Boolean): ByteArray {
        val f1 = if (brightForward) 587.33f else 659.25f
        val f2 = if (brightForward) 880.00f else 523.25f
        val frames = (SAMPLE_RATE * 0.13f).toInt()
        val stagger = (SAMPLE_RATE * 0.022f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 36)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (sin(w1) * exp(-t1 * 28.0f) + 0.24f * sin(w1 * 2.0f) * exp(-t1 * 56.0f)) * a1 * 0.38f
            if (i >= stagger) {
                val j = i - stagger
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 36)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 24.0f) + 0.26f * sin(w2 * 2.0f) * exp(-t2 * 50.0f)) * a2 * 0.40f
            }
            sample *= tailFade(i, frames, 180) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.72f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    private fun raisedCosineAttack(sampleIdx: Int, attackSamples: Int): Float {
        if (sampleIdx >= attackSamples) return 1f
        return 0.5f * (1f - cos(PI.toFloat() * sampleIdx / attackSamples.toFloat()))
    }

    private fun tailFade(sampleIdx: Int, totalSamples: Int, fadeSamples: Int): Float {
        val rem = totalSamples - sampleIdx
        if (rem >= fadeSamples) return 1f
        return (rem.toFloat() / fadeSamples.toFloat()).coerceIn(0f, 1f)
    }

    private fun toPcm16(x: Float): Short {
        val c = x.coerceIn(-1.2f, 1.2f)
        val s = c / (1f + 0.22f * c * c)
        return (s * 30_000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    fun encodeMono16BitWav(pcm: ShortArray, sampleRate: Int): ByteArray {
        val dataBytes = pcm.size * 2
        val totalSizeMinus8 = 36 + dataBytes
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataBytes)

        fun writeAscii(s: String) {
            s.forEach { out.write(it.code) }
        }
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
            out.write((v ushr 16) and 0xFF)
            out.write((v ushr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(totalSizeMinus8)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2)
        writeShortLE(16)
        writeAscii("data")
        writeIntLE(dataBytes)

        for (sample in pcm) {
            val v = sample.toInt()
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }
        return out.toByteArray()
    }
}

fun GamepadAction.toUiSoundKind(): UiSoundKind = when (this) {
    GamepadAction.UP -> UiSoundKind.MOVE_UP
    GamepadAction.RIGHT -> UiSoundKind.MOVE_RIGHT
    GamepadAction.LEFT -> UiSoundKind.MOVE_LEFT
    GamepadAction.DOWN -> UiSoundKind.MOVE_DOWN

    GamepadAction.CONFIRM -> UiSoundKind.CONFIRM
    GamepadAction.BACK -> UiSoundKind.BACK

    GamepadAction.PREV_PLATFORM,
    GamepadAction.PREV_SECTION -> UiSoundKind.TAB_PREV

    GamepadAction.NEXT_PLATFORM,
    GamepadAction.NEXT_SECTION,
    GamepadAction.FAVORITE,
    GamepadAction.SEARCH,
    GamepadAction.CYCLE_SORT,
    GamepadAction.SETTINGS,
    GamepadAction.TOGGLE_APP_DRAWER,
    GamepadAction.QUICK_JUMP_AZ -> UiSoundKind.TAB_NEXT
}

/**
 * Low-latency Android [SoundPool] player supporting instant switching between
 * [UiSoundProfile.STEAM_MATTE] (default) and [UiSoundProfile.PLAYFUL_MARIMBA], plus Kid OS bubbly SFX.
 */
class PlayfulUiSoundPlayer(
    private val appContext: Context,
    private val onSoundTriggered: () -> Unit = {}
) {

    private val lock = Any()
    private val fastScrollGovernor = FastScrollAudioGovernor()

    @Volatile
    private var uiVolume: Float = 0.55f

    @Volatile
    private var soundProfile: UiSoundProfile = UiSoundProfile.STEAM_MATTE

    @Volatile
    private var kidBubblyMode: Boolean = false

    private var soundPool: SoundPool? = null

    // SteamOS Matte sound IDs
    private val matteDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var matteConfirmSoundId: Int = 0
    private var matteBackSoundId: Int = 0
    private var matteTabPrevSoundId: Int = 0
    private var matteTabNextSoundId: Int = 0
    private var matteGameLaunchSoundId: Int = 0

    // Warm Marimba sound IDs
    private val marimbaDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var marimbaConfirmSoundId: Int = 0
    private var marimbaBackSoundId: Int = 0
    private var marimbaTabPrevSoundId: Int = 0
    private var marimbaTabNextSoundId: Int = 0
    private var marimbaGameLaunchSoundId: Int = 0

    private var boundaryBumpSoundId: Int = 0

    // Bubbly Kid OS sound IDs
    private val kidDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var kidConfirmSoundId: Int = 0
    private var kidBackSoundId: Int = 0
    private var kidTabPrevSoundId: Int = 0
    private var kidTabNextSoundId: Int = 0

    @Volatile
    private var soundsReady: Boolean = false
    private var lastTriggerAtMs: Long = -1_000L
    private var lastTriggerKind: UiSoundKind? = null

    fun initializeBank() {
        runCatching {
            val cacheDir = File(appContext.cacheDir, "infinity_ui_sfx_v6").apply {
                if (!exists()) mkdirs()
            }
            val pool = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()

            for (tone in MoveDirectionTone.entries) {
                val mf = File(cacheDir, "move_steam_matte_${tone.name.lowercase()}.wav")
                mf.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteDirectionalTickWav(tone))
                matteDirectionalMoveSoundIds[tone.index] = pool.load(mf.absolutePath, 1)

                val gf = File(cacheDir, "move_glass_${tone.name.lowercase()}.wav")
                gf.writeBytes(PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(tone))
                marimbaDirectionalMoveSoundIds[tone.index] = pool.load(gf.absolutePath, 1)

                val kf = File(cacheDir, "move_kid_bubble_${tone.name.lowercase()}.wav")
                kf.writeBytes(PlayfulUiSoundSynthesizer.buildKidDirectionalBubblePopWav(tone))
                kidDirectionalMoveSoundIds[tone.index] = pool.load(kf.absolutePath, 1)
            }

            matteConfirmSoundId = File(cacheDir, "confirm_steam_matte.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteConfirmWav())
            }.let { pool.load(it.absolutePath, 1) }

            matteBackSoundId = File(cacheDir, "back_steam_matte.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteBackWav())
            }.let { pool.load(it.absolutePath, 1) }

            matteTabPrevSoundId = File(cacheDir, "tab_prev_steam_matte.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            matteTabNextSoundId = File(cacheDir, "tab_next_steam_matte.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            matteGameLaunchSoundId = File(cacheDir, "launch_steam_matte.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSteamMatteGameLaunchWav())
            }.let { pool.load(it.absolutePath, 1) }

            marimbaConfirmSoundId = File(cacheDir, "confirm_glass.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConfirmDyadWav())
            }.let { pool.load(it.absolutePath, 1) }

            marimbaBackSoundId = File(cacheDir, "back_glass.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildBackPluckWav())
            }.let { pool.load(it.absolutePath, 1) }

            marimbaTabPrevSoundId = File(cacheDir, "tab_prev_glass.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            marimbaTabNextSoundId = File(cacheDir, "tab_next_glass.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            marimbaGameLaunchSoundId = File(cacheDir, "game_launch_glass.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildGameLaunchChimeWav())
            }.let { pool.load(it.absolutePath, 1) }

            boundaryBumpSoundId = File(cacheDir, "boundary_bump_thud_v2.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildBoundaryBumpWav())
            }.let { pool.load(it.absolutePath, 1) }

            kidConfirmSoundId = File(cacheDir, "confirm_kid_bubble.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildKidConfirmBubbleChimeWav())
            }.let { pool.load(it.absolutePath, 1) }

            kidBackSoundId = File(cacheDir, "back_kid_bubble.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildKidBackBubbleBoingWav())
            }.let { pool.load(it.absolutePath, 1) }

            kidTabPrevSoundId = File(cacheDir, "tab_prev_kid_sparkle.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildKidTabSparkleWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            kidTabNextSoundId = File(cacheDir, "tab_next_kid_sparkle.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildKidTabSparkleWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            synchronized(lock) {
                soundPool = pool
                soundsReady = true
            }
        }
    }

    fun setVolume(volume: Float) {
        uiVolume = volume.coerceIn(0f, 1f)
    }

    fun getVolume(): Float = uiVolume

    fun setSoundProfile(profile: UiSoundProfile) {
        soundProfile = profile
    }

    fun getSoundProfile(): UiSoundProfile = soundProfile

    fun setKidBubblyMode(enabled: Boolean) {
        kidBubblyMode = enabled
    }

    fun isKidBubblyMode(): Boolean = kidBubblyMode

    fun play(kind: UiSoundKind, previewVolumeOverride: Float? = null) {
        val baseVol = (previewVolumeOverride ?: uiVolume).coerceIn(0f, 1f)
        if (baseVol <= 0.005f || !soundsReady) return

        val nowMs = System.nanoTime() / 1_000_000L
        var soundId = 0
        var finalGain = baseVol
        var didPlay = false

        synchronized(lock) {
            val pool = soundPool ?: return
            val useBubbly = kidBubblyMode
            val useMatte = !useBubbly && soundProfile == UiSoundProfile.STEAM_MATTE
            val sinceLastAny = nowMs - lastTriggerAtMs
            if (previewVolumeOverride == null && sinceLastAny in 0L until 34L) {
                if (kind != UiSoundKind.GAME_LAUNCH || lastTriggerKind == UiSoundKind.GAME_LAUNCH) {
                    return
                }
            }

            if (kind.isDirectionalMove) {
                val decision = if (previewVolumeOverride != null) {
                    MoveTriggerDecision(shouldPlay = true, gainMultiplier = 1f, rateMultiplier = 1f)
                } else {
                    fastScrollGovernor.evaluateMove(nowMs)
                }
                if (!decision.shouldPlay) return
                val tone = MoveDirectionTone.forSoundKind(kind)
                soundId = when {
                    useBubbly -> kidDirectionalMoveSoundIds[tone.index]
                    useMatte -> matteDirectionalMoveSoundIds[tone.index]
                    else -> marimbaDirectionalMoveSoundIds[tone.index]
                }
                finalGain = (baseVol * decision.gainMultiplier).coerceIn(0f, 1f)
            } else {
                fastScrollGovernor.reset()
                soundId = when (kind) {
                    UiSoundKind.CONFIRM -> when {
                        useBubbly -> kidConfirmSoundId
                        useMatte -> matteConfirmSoundId
                        else -> marimbaConfirmSoundId
                    }
                    UiSoundKind.BACK -> when {
                        useBubbly -> kidBackSoundId
                        useMatte -> matteBackSoundId
                        else -> marimbaBackSoundId
                    }
                    UiSoundKind.TAB_PREV -> when {
                        useBubbly -> kidTabPrevSoundId
                        useMatte -> matteTabPrevSoundId
                        else -> marimbaTabPrevSoundId
                    }
                    UiSoundKind.TAB_NEXT -> when {
                        useBubbly -> kidTabNextSoundId
                        useMatte -> matteTabNextSoundId
                        else -> marimbaTabNextSoundId
                    }
                    UiSoundKind.BOUNDARY_BUMP -> boundaryBumpSoundId
                    UiSoundKind.GAME_LAUNCH -> if (useMatte) matteGameLaunchSoundId else marimbaGameLaunchSoundId
                    else -> if (useMatte) matteConfirmSoundId else marimbaConfirmSoundId
                }
            }

            lastTriggerAtMs = nowMs
            lastTriggerKind = kind
            if (soundId != 0) {
                runCatching {
                    pool.play(soundId, finalGain, finalGain, 1, 0, 1.0f)
                    didPlay = true
                }
            }
        }

        if (didPlay) {
            onSoundTriggered()
        }
    }

    fun release() {
        synchronized(lock) {
            soundsReady = false
            runCatching { soundPool?.release() }
            soundPool = null
        }
    }
}
