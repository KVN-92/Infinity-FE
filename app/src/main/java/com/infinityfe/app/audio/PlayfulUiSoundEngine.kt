package com.infinityfe.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.infinityfe.app.ui.input.GamepadAction
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Five distinct playful sonic families for UI feedback across controller and touchscreen.
 */
enum class UiSoundKind {
    MOVE,
    CONFIRM,
    BACK,
    TAB_PREV,
    TAB_NEXT,
    GAME_LAUNCH
}

/**
 * Selects notes randomly from a harmonious 6-note C Major-9th / Pentatonic chord
 * (`C5, D5, E5, G5, A5, B5`) while strictly preventing back-to-back identical repeats so
 * rapid navigation always feels musical, organic, and never monotonous or jarring.
 */
class PentatonicMoveSelector(
    private val noteCount: Int = PlayfulUiSoundSynthesizer.PENTATONIC_MOVE_FREQS_HZ.size,
    private val random: Random = Random.Default
) {
    private var lastIndex: Int = -1

    fun nextNoteIndex(): Int {
        if (noteCount <= 1) return 0
        var candidate = random.nextInt(noteCount - 1)
        if (lastIndex >= 0 && candidate >= lastIndex) {
            candidate += 1
        }
        lastIndex = candidate
        return candidate
    }

    fun nextMicroPitchRate(): Float {
        // Gentle ±1.1% organic mallet humanization
        return 0.989f + random.nextFloat() * 0.022f
    }
}

/**
 * Anti-annoyance fast-scroll governor:
 * - Single taps (`elapsed >= 170ms`): crisp full-volume marimba pluck (`1.0f` gain, `46ms` min gate)
 * - Brisk taps (`115ms..170ms`): softened `0.72f` gain (`56ms` min gate)
 * - Held rapid scrolling (`< 115ms` streak): throttles trigger rate to `84ms` and ducks gain to
 *   `0.38f` so flying through hundreds of games produces a soft, relaxing wooden purr.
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
        val rate = if (rapidStreak >= 4) 0.965f else 1.0f
        return MoveTriggerDecision(shouldPlay = true, gainMultiplier = gain, rateMultiplier = rate)
    }

    fun reset() {
        lastAcceptedMoveMs = -1_000L
        lastRawMoveAttemptMs = -1_000L
        rapidStreak = 0
    }
}

/**
 * Pure-Kotlin studio waveform generator producing warm wooden marimba & rounded synth-pluck
 * 16-bit mono WAV files (44.1 kHz) tuned to the C Major-9th key of the ambient soundtrack.
 */
object PlayfulUiSoundSynthesizer {
    const val SAMPLE_RATE = 44_100

    // Cozy Cmaj9 / Major Pentatonic chord tones (C5, D5, E5, G5, A5, B5)
    val PENTATONIC_MOVE_FREQS_HZ = floatArrayOf(
        523.25f, // C5
        587.33f, // D5
        659.25f, // E5
        783.99f, // G5
        880.00f, // A5
        987.77f  // B5
    )

    fun buildMoveMarimbaWav(noteIndex: Int): ByteArray {
        val freq = PENTATONIC_MOVE_FREQS_HZ[noteIndex.coerceIn(0, PENTATONIC_MOVE_FREQS_HZ.lastIndex)]
        val frames = (SAMPLE_RATE * 0.095f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 96)
            val tail = tailFade(i, frames, 180)
            val w = (2.0 * PI * freq * t).toFloat()
            // Soft wooden marimba bar + warm synth triangle-like 2nd harmonic
            val woodBody = sin(w) * exp(-t * 34.0f)
            val warmPluck = 0.22f * sin(w * 2.0f) * exp(-t * 54.0f)
            val rosewoodArch = 0.16f * sin(w * 3.97f) * exp(-t * 105.0f)
            val raw = (woodBody + warmPluck + rosewoodArch) * attack * tail * 0.56f
            // Gentle 3.4 kHz warmth low-pass prevents piercing high frequencies
            lp += (raw - lp) * 0.38f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildConfirmDyadWav(variant: Int = 0): ByteArray {
        val f1 = if (variant % 2 == 0) 659.25f else 783.99f // E5 or G5
        val f2 = if (variant % 2 == 0) 880.00f else 1046.50f // A5 or C6
        val frames = (SAMPLE_RATE * 0.175f).toInt()
        val note2Start = (SAMPLE_RATE * 0.042f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 88)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (sin(w1) * exp(-t1 * 24.0f) + 0.20f * sin(w1 * 3.98f) * exp(-t1 * 75.0f)) * a1 * 0.44f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 88)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 19.0f) + 0.22f * sin(w2 * 2.0f) * exp(-t2 * 38.0f)) * a2 * 0.50f
            }
            sample *= tailFade(i, frames, 240)
            lp += (sample - lp) * 0.44f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildBackPluckWav(): ByteArray {
        val f1 = 659.25f // E5
        val f2 = 523.25f // C5
        val frames = (SAMPLE_RATE * 0.155f).toInt()
        val note2Start = (SAMPLE_RATE * 0.038f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 92)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (sin(w1) * exp(-t1 * 28.0f) + 0.16f * sin(w1 * 2.0f) * exp(-t1 * 48.0f)) * a1 * 0.40f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 92)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 22.0f) + 0.18f * sin(w2 * 2.0f) * exp(-t2 * 42.0f)) * a2 * 0.46f
            }
            sample *= tailFade(i, frames, 220)
            lp += (sample - lp) * 0.34f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildTabSwitchWav(brightForward: Boolean): ByteArray {
        val root = if (brightForward) 659.25f else 587.33f   // E5 vs D5
        val fifth = if (brightForward) 987.77f else 880.00f  // B5 vs A5
        val frames = (SAMPLE_RATE * 0.135f).toInt()
        val stagger = (SAMPLE_RATE * 0.018f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 90)
            val w1 = (2.0 * PI * root * t).toFloat()
            var sample = (sin(w1) * exp(-t * 26.0f) + 0.15f * sin(w1 * 2.0f) * exp(-t * 44.0f)) * a1 * 0.36f
            if (i >= stagger) {
                val j = i - stagger
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 90)
                val w2 = (2.0 * PI * fifth * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 24.0f) + 0.16f * sin(w2 * 2.0f) * exp(-t2 * 46.0f)) * a2 * 0.34f
            }
            sample *= tailFade(i, frames, 200)
            lp += (sample - lp) * 0.42f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildGameLaunchChimeWav(): ByteArray {
        // Playful 4-note Wii-style celebratory Cmaj9 ascending marimba-bell bloom (C5 -> E5 -> G5 -> B5+D6)
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1174.66f)
        val startsSec = floatArrayOf(0f, 0.055f, 0.110f, 0.168f)
        val frames = (SAMPLE_RATE * 0.52f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (startsSec[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 96)
                    val w = (2.0 * PI * notes[n] * t).toFloat()
                    val decay = if (n == notes.lastIndex) 8.5f else 15.0f
                    sample += (sin(w) * exp(-t * decay) + 0.20f * sin(w * 2.0f) * exp(-t * (decay * 1.8f))) * att * 0.26f
                    if (n == notes.lastIndex) {
                        // Add warm B5 harmony under D6 peak
                        val wHarm = (2.0 * PI * 987.77f * t).toFloat()
                        sample += sin(wHarm) * exp(-t * 9.0f) * att * 0.18f
                    }
                }
            }
            sample *= tailFade(i, frames, 480)
            lp += (sample - lp) * 0.48f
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
        writeIntLE(16) // PCM fmt chunk size
        writeShortLE(1) // AudioFormat = 1 (PCM)
        writeShortLE(1) // NumChannels = 1 (Mono)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // BlockAlign
        writeShortLE(16) // BitsPerSample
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

/**
 * Maps any [GamepadAction] to its corresponding [UiSoundKind] signature family.
 */
fun GamepadAction.toUiSoundKind(): UiSoundKind = when (this) {
    GamepadAction.UP,
    GamepadAction.DOWN,
    GamepadAction.LEFT,
    GamepadAction.RIGHT -> UiSoundKind.MOVE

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
    GamepadAction.SWAP_SCREENS -> UiSoundKind.TAB_NEXT
}

/**
 * Low-latency Android [SoundPool] player backed by pre-synthesized wooden marimba & warm synth-pluck
 * pentatonic chord tones, fast-scroll volume ducking, and controller/touch cross-source deduplication.
 */
class PlayfulUiSoundPlayer(private val appContext: Context) {

    private val lock = Any()
    private val moveSelector = PentatonicMoveSelector()
    private val fastScrollGovernor = FastScrollAudioGovernor()
    private var confirmVariantToggle = 0

    @Volatile
    private var uiVolume: Float = 0.75f

    private var soundPool: SoundPool? = null
    private val moveSoundIds = IntArray(PlayfulUiSoundSynthesizer.PENTATONIC_MOVE_FREQS_HZ.size)
    private val confirmSoundIds = IntArray(2)
    private var backSoundId: Int = 0
    private var tabPrevSoundId: Int = 0
    private var tabNextSoundId: Int = 0
    private var gameLaunchSoundId: Int = 0

    @Volatile
    private var soundsReady: Boolean = false
    private var lastTriggerAtMs: Long = -1_000L
    private var lastTriggerKind: UiSoundKind? = null

    fun initializeBank() {
        runCatching {
            val cacheDir = File(appContext.cacheDir, "infinity_ui_sfx_v1").apply {
                if (!exists()) mkdirs()
            }
            val pool = SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()

            for (idx in moveSoundIds.indices) {
                val f = File(cacheDir, "move_pent_$idx.wav")
                f.writeBytes(PlayfulUiSoundSynthesizer.buildMoveMarimbaWav(idx))
                moveSoundIds[idx] = pool.load(f.absolutePath, 1)
            }
            for (v in 0..1) {
                val f = File(cacheDir, "confirm_$v.wav")
                f.writeBytes(PlayfulUiSoundSynthesizer.buildConfirmDyadWav(v))
                confirmSoundIds[v] = pool.load(f.absolutePath, 1)
            }
            backSoundId = File(cacheDir, "back.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildBackPluckWav())
            }.let { pool.load(it.absolutePath, 1) }

            tabPrevSoundId = File(cacheDir, "tab_prev.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            tabNextSoundId = File(cacheDir, "tab_next.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            gameLaunchSoundId = File(cacheDir, "game_launch.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildGameLaunchChimeWav())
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

    /**
     * Plays the requested [kind] UI sound (or a live preview at [previewVolumeOverride] when adjusting
     * the UI Sound Volume slider in Settings).
     */
    fun play(kind: UiSoundKind, previewVolumeOverride: Float? = null) {
        val baseVol = (previewVolumeOverride ?: uiVolume).coerceIn(0f, 1f)
        if (baseVol <= 0.005f || !soundsReady) return

        val nowMs = System.nanoTime() / 1_000_000L
        var soundId = 0
        var finalGain = baseVol
        var rate = 1.0f

        synchronized(lock) {
            val pool = soundPool ?: return
            // Cross-source deduplication (e.g. touch tap that simultaneously shifts focus or fires click)
            val sinceLastAny = nowMs - lastTriggerAtMs
            if (previewVolumeOverride == null && sinceLastAny in 0L until 34L) {
                // Allow GAME_LAUNCH to override a simultaneous CONFIRM tap so the launch chime always blooms
                if (kind != UiSoundKind.GAME_LAUNCH || lastTriggerKind == UiSoundKind.GAME_LAUNCH) {
                    return
                }
            }

            when (kind) {
                UiSoundKind.MOVE -> {
                    val decision = if (previewVolumeOverride != null) {
                        MoveTriggerDecision(shouldPlay = true, gainMultiplier = 1f, rateMultiplier = 1f)
                    } else {
                        fastScrollGovernor.evaluateMove(nowMs)
                    }
                    if (!decision.shouldPlay) return
                    val idx = moveSelector.nextNoteIndex()
                    soundId = moveSoundIds[idx]
                    finalGain = (baseVol * decision.gainMultiplier).coerceIn(0f, 1f)
                    rate = moveSelector.nextMicroPitchRate() * decision.rateMultiplier
                }
                UiSoundKind.CONFIRM -> {
                    fastScrollGovernor.reset()
                    val v = confirmVariantToggle
                    confirmVariantToggle = (confirmVariantToggle + 1) and 1
                    soundId = confirmSoundIds[v]
                    rate = 0.994f + (v * 0.012f)
                }
                UiSoundKind.BACK -> {
                    fastScrollGovernor.reset()
                    soundId = backSoundId
                }
                UiSoundKind.TAB_PREV -> {
                    fastScrollGovernor.reset()
                    soundId = tabPrevSoundId
                }
                UiSoundKind.TAB_NEXT -> {
                    fastScrollGovernor.reset()
                    soundId = tabNextSoundId
                }
                UiSoundKind.GAME_LAUNCH -> {
                    fastScrollGovernor.reset()
                    soundId = gameLaunchSoundId
                }
            }

            lastTriggerAtMs = nowMs
            lastTriggerKind = kind
            if (soundId != 0) {
                runCatching {
                    pool.play(soundId, finalGain, finalGain, 1, 0, rate.coerceIn(0.5f, 2.0f))
                }
            }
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
