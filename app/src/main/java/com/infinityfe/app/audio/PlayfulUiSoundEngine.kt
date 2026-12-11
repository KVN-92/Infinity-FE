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

/**
 * Deterministic sonic families for UI feedback across controller and touchscreen:
 * - Four distinct spatial felt-marimba directional tones ([MOVE_UP], [MOVE_RIGHT], [MOVE_LEFT], [MOVE_DOWN])
 * - Consistent fixed mellow F-major signatures for [CONFIRM], [BACK], [TAB_PREV], [TAB_NEXT], and [GAME_LAUNCH].
 */
enum class UiSoundKind {
    MOVE_UP,
    MOVE_RIGHT,
    MOVE_LEFT,
    MOVE_DOWN,
    /** Generic non-directional touch selection highlight (resolves deterministically to settled [MOVE_RIGHT] tone). */
    MOVE,
    CONFIRM,
    BACK,
    TAB_PREV,
    TAB_NEXT,
    GAME_LAUNCH;

    val isDirectionalMove: Boolean
        get() = this == MOVE_UP ||
            this == MOVE_RIGHT ||
            this == MOVE_LEFT ||
            this == MOVE_DOWN ||
            this == MOVE
}

/**
 * Four distinct deterministic spatial directions mapped to mellow mid-range F-major felt-marimba tones:
 * - [DOWN]  -> `C4` (`261.63 Hz`, grounded lower fifth)
 * - [LEFT]  -> `F4` (`349.23 Hz`, settled warm tonic root)
 * - [RIGHT] -> `G4` (`392.00 Hz`, gently advancing warm ninth)
 * - [UP]    -> `A4` (`440.00 Hz`, mellow uplifting major third)
 */
enum class MoveDirectionTone(val index: Int, val frequencyHz: Float) {
    DOWN(0, 261.63f),
    LEFT(1, 349.23f),
    RIGHT(2, 392.00f),
    UP(3, 440.00f);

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
 * - Single deliberate taps (`elapsed >= 195ms`): crisp full-volume marimba pluck (`1.0f` gain, `46ms` min gate)
 * - Brisk taps (`135ms..195ms`): softened `0.72f` gain (`68ms` min gate)
 * - Held rapid scrolling (`< 135ms` streak): throttles trigger rate to `86ms` and ducks gain to
 *   `0.36f` at a steady `1.0f` pitch rate so flying through hundreds of games produces a calm,
 *   consistent wooden purr without pitch drift.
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
 * Pure-Kotlin studio waveform generator producing mellow mid-range felt-mallet marimba & warm
 * Rhodes-pluck 16-bit mono WAV files (44.1 kHz) tuned to the cozy F Major-9th key of the 87 BPM
 * Setup Wizard and Home Menu soundtracks, calibrated ~-3.6 dB gentler for relaxed listening.
 */
object PlayfulUiSoundSynthesizer {
    const val SAMPLE_RATE = 44_100
    const val REFERENCE_SFX_SCALE = 0.66f

    val DIRECTIONAL_MOVE_FREQS_HZ = floatArrayOf(
        MoveDirectionTone.DOWN.frequencyHz,  // C4 (261.63 Hz)
        MoveDirectionTone.LEFT.frequencyHz,  // F4 (349.23 Hz)
        MoveDirectionTone.RIGHT.frequencyHz, // G4 (392.00 Hz)
        MoveDirectionTone.UP.frequencyHz     // A4 (440.00 Hz)
    )

    fun buildDirectionalMoveMarimbaWav(tone: MoveDirectionTone): ByteArray {
        val freq = tone.frequencyHz
        val frames = (SAMPLE_RATE * 0.105f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val attack = raisedCosineAttack(i, 128) // Velvety ~2.9ms felt-mallet attack
            val tail = tailFade(i, frames, 220)
            val w = (2.0 * PI * freq * t).toFloat()
            val woodBody = sin(w) * exp(-t * 28.0f)
            val warmOctave = 0.18f * sin(w * 2.0f) * exp(-t * 48.0f)
            val subtleRosewood = 0.08f * sin(w * 3.96f) * exp(-t * 96.0f)
            val raw = (woodBody + warmOctave + subtleRosewood) * attack * tail * 0.52f * REFERENCE_SFX_SCALE
            // Warm ~2.4 kHz analog low-pass cushion keeps every directional tap mellow
            lp += (raw - lp) * 0.28f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildConfirmDyadWav(): ByteArray {
        // 100% consistent warm F-major confirmation dyad: F4 (349.23 Hz) -> A4 (440.00 Hz)
        val f1 = 349.23f // F4
        val f2 = 440.00f // A4
        val frames = (SAMPLE_RATE * 0.185f).toInt()
        val note2Start = (SAMPLE_RATE * 0.044f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 120)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (sin(w1) * exp(-t1 * 21.0f) + 0.16f * sin(w1 * 2.0f) * exp(-t1 * 42.0f)) * a1 * 0.42f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 120)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 17.0f) + 0.18f * sin(w2 * 2.0f) * exp(-t2 * 36.0f)) * a2 * 0.46f
            }
            sample *= tailFade(i, frames, 260) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.30f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildBackPluckWav(): ByteArray {
        // 100% consistent warm descending dyad: A4 (440.00 Hz) -> F4 (349.23 Hz)
        val f1 = 440.00f // A4
        val f2 = 349.23f // F4
        val frames = (SAMPLE_RATE * 0.165f).toInt()
        val note2Start = (SAMPLE_RATE * 0.040f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t1 = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 124)
            val w1 = (2.0 * PI * f1 * t1).toFloat()
            var sample = (sin(w1) * exp(-t1 * 24.0f) + 0.14f * sin(w1 * 2.0f) * exp(-t1 * 46.0f)) * a1 * 0.38f

            if (i >= note2Start) {
                val j = i - note2Start
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 124)
                val w2 = (2.0 * PI * f2 * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 19.0f) + 0.16f * sin(w2 * 2.0f) * exp(-t2 * 40.0f)) * a2 * 0.44f
            }
            sample *= tailFade(i, frames, 240) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.26f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildTabSwitchWav(brightForward: Boolean): ByteArray {
        // 100% consistent mellow F-major open fifths:
        // Forward (TAB_NEXT): F4 (349.23 Hz) + C5 (523.25 Hz)
        // Backward (TAB_PREV): D4 (293.66 Hz) + A4 (440.00 Hz)
        val root = if (brightForward) 349.23f else 293.66f
        val fifth = if (brightForward) 523.25f else 440.00f
        val frames = (SAMPLE_RATE * 0.145f).toInt()
        val stagger = (SAMPLE_RATE * 0.020f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            val t = i.toFloat() / SAMPLE_RATE
            val a1 = raisedCosineAttack(i, 118)
            val w1 = (2.0 * PI * root * t).toFloat()
            var sample = (sin(w1) * exp(-t * 23.0f) + 0.14f * sin(w1 * 2.0f) * exp(-t * 42.0f)) * a1 * 0.35f
            if (i >= stagger) {
                val j = i - stagger
                val t2 = j.toFloat() / SAMPLE_RATE
                val a2 = raisedCosineAttack(j, 118)
                val w2 = (2.0 * PI * fifth * t2).toFloat()
                sample += (sin(w2) * exp(-t2 * 21.0f) + 0.14f * sin(w2 * 2.0f) * exp(-t2 * 44.0f)) * a2 * 0.33f
            }
            sample *= tailFade(i, frames, 220) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.30f
            pcm[i] = toPcm16(lp)
        }
        return encodeMono16BitWav(pcm, SAMPLE_RATE)
    }

    fun buildGameLaunchChimeWav(): ByteArray {
        // Warm 4-note Fmaj9 celebratory felt-marimba bloom: F4 -> A4 -> C5 -> G5 (+ E5 inner warmth)
        val notes = floatArrayOf(349.23f, 440.00f, 523.25f, 783.99f)
        val startsSec = floatArrayOf(0f, 0.062f, 0.124f, 0.188f)
        val frames = (SAMPLE_RATE * 0.56f).toInt()
        val pcm = ShortArray(frames)
        var lp = 0f
        for (i in 0 until frames) {
            var sample = 0f
            for (n in notes.indices) {
                val startFrame = (startsSec[n] * SAMPLE_RATE).toInt()
                if (i >= startFrame) {
                    val j = i - startFrame
                    val t = j.toFloat() / SAMPLE_RATE
                    val att = raisedCosineAttack(j, 132)
                    val w = (2.0 * PI * notes[n] * t).toFloat()
                    val decay = if (n == notes.lastIndex) 7.6f else 13.5f
                    sample += (sin(w) * exp(-t * decay) + 0.16f * sin(w * 2.0f) * exp(-t * (decay * 1.8f))) * att * 0.25f
                    if (n == notes.lastIndex) {
                        // Warm E5 major-7th cushion under G5 ninth peak
                        val wHarm = (2.0 * PI * 659.25f * t).toFloat()
                        sample += sin(wHarm) * exp(-t * 8.2f) * att * 0.17f
                    }
                }
            }
            sample *= tailFade(i, frames, 520) * REFERENCE_SFX_SCALE
            lp += (sample - lp) * 0.32f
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
 * Deterministically maps every [GamepadAction] to its exact spatial direction or fixed button
 * signature in [UiSoundKind].
 */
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
    GamepadAction.SWAP_SCREENS -> UiSoundKind.TAB_NEXT
}

/**
 * Low-latency Android [SoundPool] player backed by pre-synthesized mellow mid-range F-major
 * felt-marimba directional tones (`UP`, `RIGHT`, `LEFT`, `DOWN`), 100% consistent fixed button
 * sounds (`rate = 1.0x`), fast-scroll volume ducking, and controller/touch cross-source deduplication.
 */
class PlayfulUiSoundPlayer(private val appContext: Context) {

    private val lock = Any()
    private val fastScrollGovernor = FastScrollAudioGovernor()

    @Volatile
    private var uiVolume: Float = 0.55f

    private var soundPool: SoundPool? = null
    private val directionalMoveSoundIds = IntArray(MoveDirectionTone.entries.size)
    private var confirmSoundId: Int = 0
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
            // Versioned v2 cache ensures mellow F-major directional WAVs replace any older v1 files
            val cacheDir = File(appContext.cacheDir, "infinity_ui_sfx_v2").apply {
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

            for (tone in MoveDirectionTone.entries) {
                val f = File(cacheDir, "move_${tone.name.lowercase()}.wav")
                f.writeBytes(PlayfulUiSoundSynthesizer.buildDirectionalMoveMarimbaWav(tone))
                directionalMoveSoundIds[tone.index] = pool.load(f.absolutePath, 1)
            }
            confirmSoundId = File(cacheDir, "confirm_fixed.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildConfirmDyadWav())
            }.let { pool.load(it.absolutePath, 1) }

            backSoundId = File(cacheDir, "back_fixed.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildBackPluckWav())
            }.let { pool.load(it.absolutePath, 1) }

            tabPrevSoundId = File(cacheDir, "tab_prev_fixed.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = false))
            }.let { pool.load(it.absolutePath, 1) }

            tabNextSoundId = File(cacheDir, "tab_next_fixed.wav").also {
                it.writeBytes(PlayfulUiSoundSynthesizer.buildTabSwitchWav(brightForward = true))
            }.let { pool.load(it.absolutePath, 1) }

            gameLaunchSoundId = File(cacheDir, "game_launch_fixed.wav").also {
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
     * Plays the requested [kind] UI sound deterministically at fixed `1.0x` pitch (or a live preview
     * at [previewVolumeOverride] when adjusting the Menu Sound Volume slider in Settings).
     */
    fun play(kind: UiSoundKind, previewVolumeOverride: Float? = null) {
        val baseVol = (previewVolumeOverride ?: uiVolume).coerceIn(0f, 1f)
        if (baseVol <= 0.005f || !soundsReady) return

        val nowMs = System.nanoTime() / 1_000_000L
        var soundId = 0
        var finalGain = baseVol

        synchronized(lock) {
            val pool = soundPool ?: return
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
                soundId = directionalMoveSoundIds[tone.index]
                finalGain = (baseVol * decision.gainMultiplier).coerceIn(0f, 1f)
            } else {
                fastScrollGovernor.reset()
                soundId = when (kind) {
                    UiSoundKind.CONFIRM -> confirmSoundId
                    UiSoundKind.BACK -> backSoundId
                    UiSoundKind.TAB_PREV -> tabPrevSoundId
                    UiSoundKind.TAB_NEXT -> tabNextSoundId
                    UiSoundKind.GAME_LAUNCH -> gameLaunchSoundId
                    else -> confirmSoundId
                }
            }

            lastTriggerAtMs = nowMs
            lastTriggerKind = kind
            if (soundId != 0) {
                runCatching {
                    pool.play(soundId, finalGain, finalGain, 1, 0, 1.0f)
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
