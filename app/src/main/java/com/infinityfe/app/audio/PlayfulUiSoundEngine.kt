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
    GAME_LAUNCH,
    BOOT_WAKE,
    CONSOLE_ENTER_RETRO,
    CONSOLE_ENTER_HANDHELD,
    CONSOLE_ENTER_MODERN,
    CONSOLE_ALERT;

    val isDirectionalMove: Boolean
        get() = this == MOVE_UP ||
            this == MOVE_RIGHT ||
            this == MOVE_LEFT ||
            this == MOVE_DOWN ||
            this == MOVE
}

/**
 * Classifies a platform ID into one of three subtle era-tuned entry chimes so opening GBA, SNES,
 * or PS2 each has an unmistakable, understated handheld console feel.
 */
fun resolveConsoleEntrySoundKind(platformId: String): UiSoundKind {
    val id = platformId.lowercase()
    return when {
        id in setOf(
            "gb", "gbc", "gba", "nds", "n3ds", "3ds", "psp", "psvita", "vita",
            "gamegear", "gg", "ngp", "ngpc", "wonderswan", "wsc", "lynx", "pokemini", "virtualboy"
        ) -> UiSoundKind.CONSOLE_ENTER_HANDHELD

        id in setOf(
            "nes", "fds", "snes", "sfc", "genesis", "megadrive", "mastersystem", "sms",
            "segacd", "sega32x", "pcengine", "tg16", "pcenginecd", "neogeo", "arcade",
            "fba", "fbneo", "mame", "atari2600", "atari5200", "atari7800", "colecovision",
            "intellivision", "msx", "msx2", "c64", "amiga", "pico8"
        ) -> UiSoundKind.CONSOLE_ENTER_RETRO

        else -> UiSoundKind.CONSOLE_ENTER_MODERN
    }
}

/**
 * Four distinct deterministic spatial directions:
 * - In [UiSoundProfile.SWITCH_CRISP] (default): snappy Nintendo Switch-inspired acrylic/wood clicks (`460..640 Hz`)
 * - In [UiSoundProfile.STEAM_MATTE]: subtle low-resonance matte slate micro-ticks (`215..308 Hz`)
 * - In [UiSoundProfile.PLAYFUL_MARIMBA]: crisp `C / G` upper-fifth plucks (`392..659.25 Hz`)
 */
enum class MoveDirectionTone(
    val index: Int,
    val frequencyHz: Float,
    val matteTickHz: Float,
    val switchClickHz: Float,
    val subtleTickHz: Float
) {
    DOWN(0, 392.00f, 215.0f, 465.0f, 310.0f),
    LEFT(1, 523.25f, 246.0f, 525.0f, 395.0f),
    RIGHT(2, 587.33f, 276.0f, 585.0f, 455.0f),
    UP(3, 659.25f, 308.0f, 645.0f, 540.0f);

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
            rapidStreak >= 5 -> 98L
            rapidStreak >= 2 -> 78L
            else -> 56L
        }

        val sinceAccepted = nowMs - lastAcceptedMoveMs
        if (sinceAccepted in 0L until minIntervalMs) {
            return MoveTriggerDecision(shouldPlay = false, gainMultiplier = 0f, rateMultiplier = 1f)
        }
        lastAcceptedMoveMs = nowMs

        val gain = when {
            rapidStreak >= 6 -> 0.28f
            rapidStreak >= 3 -> 0.44f
            rapidStreak >= 1 -> 0.68f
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

const val UI_SOUND_DEDUP_WINDOW_MS = 75L

/**
 * Prevents stacked double-audio when both a controller/touch handler and a downstream ViewModel or
 * preview callback fire within [UI_SOUND_DEDUP_WINDOW_MS]. Distinct priority cues (such as game
 * launch or console entry chimes) may still supersede a non-priority tick, but duplicate cues and
 * overlapping preview ticks are suppressed cleanly.
 */
fun shouldDeduplicateUiSound(
    nowMs: Long,
    lastTriggerAtMs: Long,
    kind: UiSoundKind,
    lastTriggerKind: UiSoundKind?,
    hasPreviewOverride: Boolean = false
): Boolean {
    val sinceLastAny = nowMs - lastTriggerAtMs
    if (sinceLastAny !in 0L until UI_SOUND_DEDUP_WINDOW_MS) return false
    val isPriorityCue = kind == UiSoundKind.GAME_LAUNCH ||
        kind == UiSoundKind.BOOT_WAKE ||
        kind == UiSoundKind.CONSOLE_ALERT ||
        kind == UiSoundKind.CONSOLE_ENTER_RETRO ||
        kind == UiSoundKind.CONSOLE_ENTER_HANDHELD ||
        kind == UiSoundKind.CONSOLE_ENTER_MODERN
    if (isPriorityCue && lastTriggerKind != kind) return false
    return true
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
    // 0. Subtle Watch Tick Profile (Default — Muted Precision Watch Escapement Taps)
    // -------------------------------------------------------------------------

    fun buildSubtleTickDirectionalWav(tone: MoveDirectionTone): ByteArray {
        val baseHz = tone.subtleTickHz
        val durSec = 0.022f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            // Short damped watch-gear tap: muted low-passed resonance with zero metallic harshness
            val instFreq = baseHz + (baseHz * 0.42f) * exp(-t * 360.0f)
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 18)
            val body = sin(phase).toFloat() * exp(-t * 205.0f)
            val woodCap = 0.24f * sin(phase * 1.92).toFloat() * exp(-t * 390.0f)
            val raw = (body + woodCap) * attack * tailFade(i, frames, 84) * 0.50f * REFERENCE_SFX_SCALE
            lp1 += (raw - lp1) * 0.34f
            lp2 += (lp1 - lp2) * 0.42f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSubtleTickConfirmWav(): ByteArray {
        // Crisp double-tick confirmation (warm base tick + brighter second escapement tick)
        val f1 = 440.0f
        val f2 = 620.0f
        val frames = (SAMPLE_RATE * 0.058f).toInt()
        val tick2Start = (SAMPLE_RATE * 0.021f).toInt()
        val pcm = ShortArray(frames)
        var p1 = 0.0
        var p2 = 0.0
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val freq1 = f1 + (f1 * 0.36f) * exp(-t1 * 340.0f)
            p1 += (2.0 * PI * freq1) / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 16)
            var sample = (
                sin(p1).toFloat() * exp(-t1 * 185.0f) +
                    0.22f * sin(p1 * 1.95).toFloat() * exp(-t1 * 340.0f)
                ) * a1 * 0.44f

            if (i >= tick2Start) {
                val j = i - tick2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val freq2 = f2 + (f2 * 0.38f) * exp(-t2 * 350.0f)
                p2 += (2.0 * PI * freq2) / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 16)
                sample += (
                    sin(p2).toFloat() * exp(-t2 * 155.0f) +
                        0.24f * sin(p2 * 1.92).toFloat() * exp(-t2 * 310.0f)
                    ) * a2 * 0.52f
            }
            sample *= tailFade(i, frames, 120) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.38f
            lp2 += (lp1 - lp2) * 0.46f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSubtleTickBackWav(): ByteArray {
        // Soft low downward pitch drop for Back / Cancel
        val frames = (SAMPLE_RATE * 0.046f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val instFreq = 225.0f + 145.0f * exp(-t * 115.0f)
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 22)
            val sample = (
                sin(phase).toFloat() * exp(-t * 115.0f) +
                    0.15f * sin(phase * 1.85).toFloat() * exp(-t * 240.0f)
                ) * attack * tailFade(i, frames, 120) * 0.48f * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.30f
            lp2 += (lp1 - lp2) * 0.38f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSubtleTickTabSwitchWav(brightForward: Boolean): ByteArray {
        val f1 = if (brightForward) 380.0f else 480.0f
        val f2 = if (brightForward) 520.0f else 340.0f
        val frames = (SAMPLE_RATE * 0.044f).toInt()
        val step2Start = (SAMPLE_RATE * 0.014f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = sin(w1) * exp(-t1 * 175.0f) * raisedCosineAttack(i, 16) * 0.38f
            if (i >= step2Start) {
                val j = i - step2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 145.0f) +
                        0.18f * sin(w2 * 1.9f) * exp(-t2 * 290.0f)
                    ) * raisedCosineAttack(j, 16) * 0.44f
            }
            sample *= tailFade(i, frames, 110) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.36f
            lp2 += (lp1 - lp2) * 0.44f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSubtleTickGameLaunchWav(): ByteArray {
        val notes = floatArrayOf(392.00f, 523.25f, 659.25f)
        val starts = floatArrayOf(0f, 0.036f, 0.074f)
        val frames = (SAMPLE_RATE * 0.24f).toInt()
        val pcm = ShortArray(frames)
        var lp1 = 0f
        var lp2 = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (starts[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 24)
                    val w = (2.0 * PI * notes[n] * t).toFloat()
                    val decay = if (n == notes.lastIndex) 16.0f else 48.0f
                    sample += (
                        sin(w) * exp(-t * decay) +
                            0.18f * sin(w * 2.0f) * exp(-t * (decay * 2.0f))
                        ) * att * 0.32f
                }
            }
            sample *= tailFade(i, frames, 360) * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.42f
            lp2 += (lp1 - lp2) * 0.50f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    // -------------------------------------------------------------------------
    // 0A. Airy Breeze Sweep Profile (Calm PlayStation 5-Inspired Swooshes)
    // -------------------------------------------------------------------------

    private class VelvetAirNoise(seed: Int) {
        private var state: Int = if (seed == 0) 0x5A17D3 else seed
        private var b0 = 0f
        private var b1 = 0f
        private var b2 = 0f

        fun nextSample(): Float {
            var x = state
            x = x xor (x shl 13)
            x = x xor (x ushr 17)
            x = x xor (x shl 5)
            state = x
            val white = ((x and 0xFFFF) / 32768f) - 1f
            // Soft 3-pole pinking filter removes harsh metallic treble hiss
            b0 = 0.996f * b0 + white * 0.055f
            b1 = 0.985f * b1 + white * 0.085f
            b2 = 0.940f * b2 + white * 0.140f
            return (b0 + b1 + b2 + white * 0.06f).coerceIn(-1.2f, 1.2f)
        }
    }

    private class SmoothBandpassFilter {
        private var low = 0f
        private var band = 0f

        fun process(input: Float, cutoffHz: Float, q: Float): Float {
            val f = (2f * sin(PI * cutoffHz.coerceIn(80f, 7_500f) / SAMPLE_RATE)).toFloat()
            val damp = (1f / q.coerceIn(0.6f, 6f))
            low += f * band
            val high = input - low - damp * band
            band += f * high
            return band
        }
    }

    fun buildAirySweepDirectionalWav(tone: MoveDirectionTone): ByteArray {
        val (airStartHz, airEndHz, bodyStartHz, bodyEndHz, seed) = when (tone) {
            MoveDirectionTone.UP -> AirSweepSpec(440f, 820f, 220f, 295f, 0x11A4F)
            MoveDirectionTone.RIGHT -> AirSweepSpec(410f, 670f, 200f, 250f, 0x22B5E)
            MoveDirectionTone.LEFT -> AirSweepSpec(590f, 385f, 245f, 195f, 0x33C6D)
            MoveDirectionTone.DOWN -> AirSweepSpec(510f, 310f, 235f, 172f, 0x44D7C)
        }
        val durSec = 0.092f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        val noise = VelvetAirNoise(seed)
        val bp = SmoothBandpassFilter()
        var bodyPhase = 0.0
        var lp1 = 0f
        var lp2 = 0f

        for (i in 0 until frames) {
            val u = i.toFloat() / frames.toFloat()
            // Silk-smooth ease-out glide with zero percussive click transient
            val eased = 1f - (1f - u) * (1f - u)
            val airCutoff = airStartHz + (airEndHz - airStartHz) * eased
            val bodyFreq = bodyStartHz + (bodyEndHz - bodyStartHz) * eased
            bodyPhase += (2.0 * PI * bodyFreq) / SAMPLE_RATE

            // Soft raised-cosine bloom (~20ms rise) + smooth feather tail
            val bell = sin(PI * u.toDouble()).toFloat()
            val env = bell * bell * exp(-u * 1.15f)
            val airSample = bp.process(noise.nextSample(), airCutoff, q = 1.55f) * 1.18f
            val velvetBody = sin(bodyPhase).toFloat() * 0.20f
            val raw = (airSample + velvetBody) * env * tailFade(i, frames, 420) * 0.56f * REFERENCE_SFX_SCALE
            lp1 += (raw - lp1) * 0.30f
            lp2 += (lp1 - lp2) * 0.36f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildAirySweepConfirmWav(): ByteArray {
        val durSec = 0.124f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        val noise = VelvetAirNoise(0x77E1A)
        val bp = SmoothBandpassFilter()
        var p1 = 0.0
        var p2 = 0.0
        var lp1 = 0f
        var lp2 = 0f

        for (i in 0 until frames) {
            val u = i.toFloat() / frames.toFloat()
            val eased = 1f - (1f - u) * (1f - u)
            val airCutoff = 390f + 620f * eased
            val f1 = 360f + 163.25f * eased
            val f2 = 540f + 244.0f * eased
            p1 += (2.0 * PI * f1) / SAMPLE_RATE
            p2 += (2.0 * PI * f2) / SAMPLE_RATE

            val rise = sin(PI * u.toDouble()).toFloat()
            val env = rise * exp(-u * 1.35f)
            val air = bp.process(noise.nextSample(), airCutoff, q = 1.65f) * 0.92f
            val warmGlow = (sin(p1).toFloat() * 0.24f + sin(p2).toFloat() * 0.14f) * exp(-u * 0.95f)
            val raw = (air + warmGlow) * env * tailFade(i, frames, 520) * 0.62f * REFERENCE_SFX_SCALE
            lp1 += (raw - lp1) * 0.34f
            lp2 += (lp1 - lp2) * 0.40f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildAirySweepBackWav(): ByteArray {
        val durSec = 0.112f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        val noise = VelvetAirNoise(0x88F2B)
        val bp = SmoothBandpassFilter()
        var phase = 0.0
        var lp1 = 0f
        var lp2 = 0f

        for (i in 0 until frames) {
            val u = i.toFloat() / frames.toFloat()
            val eased = 1f - (1f - u) * (1f - u)
            val airCutoff = 760f - 460f * eased
            val bodyFreq = 320f - 110f * eased
            phase += (2.0 * PI * bodyFreq) / SAMPLE_RATE

            val rise = sin(PI * u.toDouble()).toFloat()
            val env = rise * exp(-u * 1.45f)
            val air = bp.process(noise.nextSample(), airCutoff, q = 1.50f) * 1.02f
            val breath = sin(phase).toFloat() * 0.20f
            val raw = (air + breath) * env * tailFade(i, frames, 480) * 0.56f * REFERENCE_SFX_SCALE
            lp1 += (raw - lp1) * 0.28f
            lp2 += (lp1 - lp2) * 0.34f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildAirySweepTabSwitchWav(brightForward: Boolean): ByteArray {
        val durSec = 0.132f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        val noise = VelvetAirNoise(if (brightForward) 0x99A3C else 0xAAB4D)
        val bp = SmoothBandpassFilter()
        var phase = 0.0
        var lp1 = 0f
        var lp2 = 0f

        for (i in 0 until frames) {
            val u = i.toFloat() / frames.toFloat()
            val eased = 1f - (1f - u) * (1f - u)
            val airCutoff = if (brightForward) 350f + 640f * eased else 860f - 520f * eased
            val bodyFreq = if (brightForward) 240f + 135f * eased else 360f - 130f * eased
            phase += (2.0 * PI * bodyFreq) / SAMPLE_RATE

            val rise = sin(PI * u.toDouble()).toFloat()
            val env = rise * exp(-u * 1.25f)
            val air = bp.process(noise.nextSample(), airCutoff, q = 1.60f) * 1.10f
            val shimmer = sin(phase).toFloat() * 0.18f
            val raw = (air + shimmer) * env * tailFade(i, frames, 560) * 0.58f * REFERENCE_SFX_SCALE
            lp1 += (raw - lp1) * 0.32f
            lp2 += (lp1 - lp2) * 0.38f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildAirySweepGameLaunchWav(): ByteArray {
        val durSec = 0.32f
        val frames = (SAMPLE_RATE * durSec).toInt()
        val pcm = ShortArray(frames)
        val noise = VelvetAirNoise(0xBBC5E)
        val bp = SmoothBandpassFilter()
        val chordNotes = floatArrayOf(261.63f, 392.00f, 523.25f, 659.25f)
        val chordStarts = floatArrayOf(0.02f, 0.055f, 0.095f, 0.135f)
        var lp1 = 0f
        var lp2 = 0f

        for (i in 0 until frames) {
            val u = i.toFloat() / frames.toFloat()
            val eased = 1f - (1f - u) * (1f - u)
            val airCutoff = 320f + 1080f * eased
            val airEnv = sin(PI * u.toDouble()).toFloat() * exp(-u * 1.55f)
            var sample = bp.process(noise.nextSample(), airCutoff, q = 1.65f) * airEnv * 0.78f

            for (n in chordNotes.indices) {
                val startFrame = (chordStarts[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val tn = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 480)
                    val w = (2.0 * PI * chordNotes[n] * tn).toFloat()
                    sample += sin(w) * exp(-tn * 8.5f) * att * 0.18f
                }
            }
            sample *= tailFade(i, frames, 1200) * 0.66f * REFERENCE_SFX_SCALE
            lp1 += (sample - lp1) * 0.36f
            lp2 += (lp1 - lp2) * 0.42f
            pcm[i] = toPcm16(lp2)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    private data class AirSweepSpec(
        val airStartHz: Float,
        val airEndHz: Float,
        val bodyStartHz: Float,
        val bodyEndHz: Float,
        val seed: Int
    )

    // -------------------------------------------------------------------------
    // 0B. Switch Crisp Profile (Optional Handheld Clicks)
    // -------------------------------------------------------------------------

    fun buildSwitchCrispDirectionalClickWav(tone: MoveDirectionTone): ByteArray {
        val baseHz = tone.switchClickHz
        val frames = (SAMPLE_RATE * 0.024f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            // Ultra-snappy percussive acrylic/wood snap with zero lingering ring
            val instFreq = baseHz + (baseHz * 0.85f) * exp(-t * 320.0f)
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 16)
            val body = sin(phase).toFloat() * exp(-t * 175.0f)
            val snap = 0.42f * sin(phase * 2.55).toFloat() * exp(-t * 420.0f)
            val raw = (body + snap) * attack * tailFade(i, frames, 96) * 0.68f * REFERENCE_SFX_SCALE
            lp += (raw - lp) * 0.56f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSwitchCrispConfirmWav(): ByteArray {
        val f1 = 560.0f
        val f2 = 840.0f
        val frames = (SAMPLE_RATE * 0.056f).toInt()
        val step2Start = (SAMPLE_RATE * 0.014f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 16)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 120.0f) +
                    0.30f * sin(w1 * 2.0f) * exp(-t1 * 230.0f)
                ) * a1 * 0.44f
            if (i >= step2Start) {
                val j = i - step2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 16)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 96.0f) +
                        0.28f * sin(w2 * 2.0f) * exp(-t2 * 210.0f)
                    ) * a2 * 0.54f
            }
            sample *= tailFade(i, frames, 120) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.64f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSwitchCrispBackWav(): ByteArray {
        val frames = (SAMPLE_RATE * 0.044f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val instFreq = 240.0f + 135.0f * exp(-t * 145.0f)
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 20)
            val sample = (
                sin(phase).toFloat() * exp(-t * 98.0f) +
                    0.18f * sin(phase * 1.9).toFloat() * exp(-t * 210.0f)
                ) * attack * tailFade(i, frames, 120) * 0.56f * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.46f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSwitchCrispTabSwitchWav(brightForward: Boolean): ByteArray {
        val baseHz = if (brightForward) 620.0f else 430.0f
        val targetHz = if (brightForward) 760.0f else 360.0f
        val frames = (SAMPLE_RATE * 0.036f).toInt()
        val pcm = ShortArray(frames)
        var phase = 0.0
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val p = (t / 0.036f).coerceIn(0f, 1f)
            val instFreq = baseHz + (targetHz - baseHz) * p
            phase += (2.0 * PI * instFreq) / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 18)
            val sample = (
                sin(phase).toFloat() * exp(-t * 115.0f) +
                    0.26f * sin(phase * 2.2).toFloat() * exp(-t * 240.0f)
                ) * attack * tailFade(i, frames, 110) * 0.52f * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.58f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildSwitchCrispGameLaunchWav(): ByteArray {
        // Crisp cartridge-snap pop into a clean rising major-9th harmonic chime
        val frames = (SAMPLE_RATE * 0.28f).toInt()
        val note2Start = (SAMPLE_RATE * 0.048f).toInt()
        val note3Start = (SAMPLE_RATE * 0.098f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val snap = sin((2.0 * PI * (310.0 + 480.0 * exp(-t1 * 210.0)) * t1)).toFloat() *
                exp(-t1 * 88.0f) * raisedCosineAttack(i, 16) * 0.44f
            var sample = snap + sin((2.0 * PI * 523.25 * t1)).toFloat() *
                exp(-t1 * 18.0f) * raisedCosineAttack(i, 24) * 0.28f
            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val w2 = (2.0 * PI * 659.25 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 16.0f) + 0.22f * sin(w2 * 2f) * exp(-t2 * 40.0f)) *
                    raisedCosineAttack(j, 24) * 0.30f
            }
            if (i >= note3Start) {
                val k = i - note3Start
                val t3 = k.toFloat() / SAMPLE_RATE
                val w3 = (2.0 * PI * 783.99 * t3).toFloat()
                val w4 = (2.0 * PI * 1174.66 * t3).toFloat()
                sample += (
                    sin(w3) * exp(-t3 * 12.0f) * 0.34f +
                        sin(w4) * exp(-t3 * 15.0f) * 0.16f
                    ) * raisedCosineAttack(k, 28)
            }
            sample *= tailFade(i, frames, 480) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.62f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildBootWakeChimeWav(): ByteArray {
        // Clean 420ms crystal handheld wake chime (C5 -> G5 -> D6 silky harmonic glow)
        val frames = (SAMPLE_RATE * 0.42f).toInt()
        val s2 = (SAMPLE_RATE * 0.085f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 40)
            val w1 = (2.0 * PI * 523.25 * t1).toFloat()
            val w1b = (2.0 * PI * 783.99 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 8.5f) * 0.32f +
                    sin(w1b) * exp(-t1 * 10.5f) * 0.20f
                ) * a1
            if (i >= s2) {
                val j = i - s2
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 48)
                val w2 = (2.0 * PI * 1046.50 * t2).toFloat()
                val w2b = (2.0 * PI * 1174.66 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 7.2f) * 0.26f +
                        sin(w2b) * exp(-t2 * 9.0f) * 0.14f
                    ) * a2
            }
            sample *= tailFade(i, frames, 880) * REFERENCE_SFX_SCALE * 0.85f
            lp += (sample - lp) * 0.54f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildConsoleEntryChimeWav(kind: UiSoundKind): ByteArray {
        // Subtle era-tuned system entry chime (150ms–190ms)
        val (f1, f2, harmonicWeight, durSec) = when (kind) {
            UiSoundKind.CONSOLE_ENTER_RETRO -> QuadSpec(392.00f, 587.33f, 0.24f, 0.16f)
            UiSoundKind.CONSOLE_ENTER_HANDHELD -> QuadSpec(659.25f, 987.77f, 0.18f, 0.15f)
            else -> QuadSpec(329.63f, 493.88f, 0.14f, 0.19f)
        }
        val frames = (SAMPLE_RATE * durSec).toInt()
        val s2 = (SAMPLE_RATE * 0.036f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 28)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (
                sin(w1) * exp(-t1 * 22.0f) +
                    harmonicWeight * sin(w1 * 3f) * exp(-t1 * 48.0f)
                ) * a1 * 0.30f
            if (i >= s2) {
                val j = i - s2
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 30)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (
                    sin(w2) * exp(-t2 * 18.0f) +
                        harmonicWeight * 0.8f * sin(w2 * 2f) * exp(-t2 * 38.0f)
                    ) * a2 * 0.34f
            }
            sample *= tailFade(i, frames, 320) * REFERENCE_SFX_SCALE * 0.80f
            lp += (sample - lp) * 0.50f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildConsoleAlertPingWav(): ByteArray {
        val frames = (SAMPLE_RATE * 0.14f).toInt()
        val s2 = (SAMPLE_RATE * 0.042f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 26)
            val w1 = (2.0 * PI * 659.25 * t1).toFloat()
            var sample = sin(w1) * exp(-t1 * 26.0f) * a1 * 0.28f
            if (i >= s2) {
                val j = i - s2
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 26)
                val w2 = (2.0 * PI * 880.00 * t2).toFloat()
                sample += sin(w2) * exp(-t2 * 22.0f) * a2 * 0.34f
            }
            sample *= tailFade(i, frames, 240) * REFERENCE_SFX_SCALE * 0.82f
            lp += (sample - lp) * 0.56f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    private data class QuadSpec(
        val f1: Float,
        val f2: Float,
        val harmonicWeight: Float,
        val durSec: Float
    )

    // -------------------------------------------------------------------------
    // 1. SteamOS Matte Profile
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
    private var uiVolume: Float = 0.36f

    @Volatile
    private var soundProfile: UiSoundProfile = UiSoundProfile.SUBTLE_TICK

    @Volatile
    private var kidBubblyMode: Boolean = false

    private var soundPool: SoundPool? = null

    // Subtle Watch Tick sound IDs (default)
    private val subtleTickDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var subtleTickConfirmSoundId: Int = 0
    private var subtleTickBackSoundId: Int = 0
    private var subtleTickTabPrevSoundId: Int = 0
    private var subtleTickTabNextSoundId: Int = 0
    private var subtleTickGameLaunchSoundId: Int = 0

    // Airy Breeze Sweep sound IDs
    private val airyDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var airyConfirmSoundId: Int = 0
    private var airyBackSoundId: Int = 0
    private var airyTabPrevSoundId: Int = 0
    private var airyTabNextSoundId: Int = 0
    private var airyGameLaunchSoundId: Int = 0

    // Switch Crisp sound IDs
    private val switchDirectionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var switchConfirmSoundId: Int = 0
    private var switchBackSoundId: Int = 0
    private var switchTabPrevSoundId: Int = 0
    private var switchTabNextSoundId: Int = 0
    private var switchGameLaunchSoundId: Int = 0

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

    // Shared handheld OS event cues
    private var boundaryBumpSoundId: Int = 0
    private var bootWakeSoundId: Int = 0
    private var consoleEnterRetroSoundId: Int = 0
    private var consoleEnterHandheldSoundId: Int = 0
    private var consoleEnterModernSoundId: Int = 0
    private var consoleAlertSoundId: Int = 0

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
            val cacheDir = File(appContext.cacheDir, "infinity_ui_sfx_v9").apply {
                if (!exists()) mkdirs()
            }
            val pool = SoundPool.Builder()
                .setMaxStreams(12)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()

            for (tone in MoveDirectionTone.entries) {
                val tf = File(cacheDir, "move_subtle_tick_${tone.name.lowercase()}.wav")
                tf.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickDirectionalWav(tone))
                subtleTickDirectionalMoveSoundIds[tone.index] = pool.load(tf.absolutePath, 1)

                val af = File(cacheDir, "move_airy_sweep_${tone.name.lowercase()}.wav")
                af.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepDirectionalWav(tone))
                airyDirectionalMoveSoundIds[tone.index] = pool.load(af.absolutePath, 1)

                val sf = File(cacheDir, "move_switch_crisp_${tone.name.lowercase()}.wav")
                sf.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispDirectionalClickWav(tone))
                switchDirectionalMoveSoundIds[tone.index] = pool.load(sf.absolutePath, 1)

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

            subtleTickConfirmSoundId = File(cacheDir, "confirm_subtle_tick.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickConfirmWav())
            }.let { pool.load(it.absolutePath, 1) }

            subtleTickBackSoundId = File(cacheDir, "back_subtle_tick.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickBackWav())
            }.let { pool.load(it.absolutePath, 1) }

            subtleTickTabPrevSoundId = File(cacheDir, "tab_prev_subtle_tick.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            subtleTickTabNextSoundId = File(cacheDir, "tab_next_subtle_tick.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            subtleTickGameLaunchSoundId = File(cacheDir, "launch_subtle_tick.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSubtleTickGameLaunchWav())
            }.let { pool.load(it.absolutePath, 1) }

            airyConfirmSoundId = File(cacheDir, "confirm_airy_sweep.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepConfirmWav())
            }.let { pool.load(it.absolutePath, 1) }

            airyBackSoundId = File(cacheDir, "back_airy_sweep.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepBackWav())
            }.let { pool.load(it.absolutePath, 1) }

            airyTabPrevSoundId = File(cacheDir, "tab_prev_airy_sweep.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            airyTabNextSoundId = File(cacheDir, "tab_next_airy_sweep.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            airyGameLaunchSoundId = File(cacheDir, "launch_airy_sweep.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildAirySweepGameLaunchWav())
            }.let { pool.load(it.absolutePath, 1) }

            switchConfirmSoundId = File(cacheDir, "confirm_switch_crisp.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispConfirmWav())
            }.let { pool.load(it.absolutePath, 1) }

            switchBackSoundId = File(cacheDir, "back_switch_crisp.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispBackWav())
            }.let { pool.load(it.absolutePath, 1) }

            switchTabPrevSoundId = File(cacheDir, "tab_prev_switch_crisp.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            switchTabNextSoundId = File(cacheDir, "tab_next_switch_crisp.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            switchGameLaunchSoundId = File(cacheDir, "launch_switch_crisp.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildSwitchCrispGameLaunchWav())
            }.let { pool.load(it.absolutePath, 1) }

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

            bootWakeSoundId = File(cacheDir, "boot_wake_chime.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildBootWakeChimeWav())
            }.let { pool.load(it.absolutePath, 1) }

            consoleEnterRetroSoundId = File(cacheDir, "console_enter_retro.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_RETRO))
            }.let { pool.load(it.absolutePath, 1) }

            consoleEnterHandheldSoundId = File(cacheDir, "console_enter_handheld.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_HANDHELD))
            }.let { pool.load(it.absolutePath, 1) }

            consoleEnterModernSoundId = File(cacheDir, "console_enter_modern.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConsoleEntryChimeWav(UiSoundKind.CONSOLE_ENTER_MODERN))
            }.let { pool.load(it.absolutePath, 1) }

            consoleAlertSoundId = File(cacheDir, "console_alert_ping.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConsoleAlertPingWav())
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

    fun play(
        kind: UiSoundKind,
        previewVolumeOverride: Float? = null,
        channelGainMultiplier: Float = 1.0f
    ) {
        val baseVol = ((previewVolumeOverride ?: uiVolume) * channelGainMultiplier.coerceIn(0f, 1.2f)).coerceIn(0f, 1f)
        if (baseVol <= 0.005f || !soundsReady) return

        val nowMs = System.nanoTime() / 1_000_000L
        var soundId = 0
        var finalGain = baseVol
        var didPlay = false

        synchronized(lock) {
            val pool = soundPool ?: return
            val useBubbly = kidBubblyMode
            val profile = soundProfile
            if (shouldDeduplicateUiSound(
                    nowMs = nowMs,
                    lastTriggerAtMs = lastTriggerAtMs,
                    kind = kind,
                    lastTriggerKind = lastTriggerKind,
                    hasPreviewOverride = previewVolumeOverride != null
                )
            ) {
                return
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
                    profile == UiSoundProfile.SUBTLE_TICK -> subtleTickDirectionalMoveSoundIds[tone.index]
                    profile == UiSoundProfile.AIRY_SWEEP -> airyDirectionalMoveSoundIds[tone.index]
                    profile == UiSoundProfile.SWITCH_CRISP -> switchDirectionalMoveSoundIds[tone.index]
                    profile == UiSoundProfile.STEAM_MATTE -> matteDirectionalMoveSoundIds[tone.index]
                    else -> marimbaDirectionalMoveSoundIds[tone.index]
                }
                finalGain = (baseVol * decision.gainMultiplier).coerceIn(0f, 1f)
            } else {
                fastScrollGovernor.reset()
                soundId = when (kind) {
                    UiSoundKind.CONFIRM -> when {
                        useBubbly -> kidConfirmSoundId
                        profile == UiSoundProfile.SUBTLE_TICK -> subtleTickConfirmSoundId
                        profile == UiSoundProfile.AIRY_SWEEP -> airyConfirmSoundId
                        profile == UiSoundProfile.SWITCH_CRISP -> switchConfirmSoundId
                        profile == UiSoundProfile.STEAM_MATTE -> matteConfirmSoundId
                        else -> marimbaConfirmSoundId
                    }
                    UiSoundKind.BACK -> when {
                        useBubbly -> kidBackSoundId
                        profile == UiSoundProfile.SUBTLE_TICK -> subtleTickBackSoundId
                        profile == UiSoundProfile.AIRY_SWEEP -> airyBackSoundId
                        profile == UiSoundProfile.SWITCH_CRISP -> switchBackSoundId
                        profile == UiSoundProfile.STEAM_MATTE -> matteBackSoundId
                        else -> marimbaBackSoundId
                    }
                    UiSoundKind.TAB_PREV -> when {
                        useBubbly -> kidTabPrevSoundId
                        profile == UiSoundProfile.SUBTLE_TICK -> subtleTickTabPrevSoundId
                        profile == UiSoundProfile.AIRY_SWEEP -> airyTabPrevSoundId
                        profile == UiSoundProfile.SWITCH_CRISP -> switchTabPrevSoundId
                        profile == UiSoundProfile.STEAM_MATTE -> matteTabPrevSoundId
                        else -> marimbaTabPrevSoundId
                    }
                    UiSoundKind.TAB_NEXT -> when {
                        useBubbly -> kidTabNextSoundId
                        profile == UiSoundProfile.SUBTLE_TICK -> subtleTickTabNextSoundId
                        profile == UiSoundProfile.AIRY_SWEEP -> airyTabNextSoundId
                        profile == UiSoundProfile.SWITCH_CRISP -> switchTabNextSoundId
                        profile == UiSoundProfile.STEAM_MATTE -> matteTabNextSoundId
                        else -> marimbaTabNextSoundId
                    }
                    UiSoundKind.BOUNDARY_BUMP -> boundaryBumpSoundId
                    UiSoundKind.GAME_LAUNCH -> when (profile) {
                        UiSoundProfile.SUBTLE_TICK -> subtleTickGameLaunchSoundId
                        UiSoundProfile.AIRY_SWEEP -> airyGameLaunchSoundId
                        UiSoundProfile.SWITCH_CRISP -> switchGameLaunchSoundId
                        UiSoundProfile.STEAM_MATTE -> matteGameLaunchSoundId
                        UiSoundProfile.PLAYFUL_MARIMBA -> marimbaGameLaunchSoundId
                    }
                    UiSoundKind.BOOT_WAKE -> bootWakeSoundId
                    UiSoundKind.CONSOLE_ENTER_RETRO -> consoleEnterRetroSoundId
                    UiSoundKind.CONSOLE_ENTER_HANDHELD -> consoleEnterHandheldSoundId
                    UiSoundKind.CONSOLE_ENTER_MODERN -> consoleEnterModernSoundId
                    UiSoundKind.CONSOLE_ALERT -> consoleAlertSoundId
                    else -> when (profile) {
                        UiSoundProfile.SUBTLE_TICK -> subtleTickConfirmSoundId
                        UiSoundProfile.AIRY_SWEEP -> airyConfirmSoundId
                        UiSoundProfile.SWITCH_CRISP -> switchConfirmSoundId
                        UiSoundProfile.STEAM_MATTE -> matteConfirmSoundId
                        UiSoundProfile.PLAYFUL_MARIMBA -> marimbaConfirmSoundId
                    }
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
