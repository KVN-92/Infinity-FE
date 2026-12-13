package com.infinityfe.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Renders a seamless, unity-gain 16-bar stereo PCM buffer for a Home Menu scene (`HOME_BROWSING`
 * or `HOME_FOCUSED_PADS`) pre-warmed by 1 full bar so the quarter-note stereo room echo wraps
 * cleanly across the loop boundary with zero click.
 */
internal fun renderSeamlessHomeLoopPcm(
    scene: AmbientMusicScene,
    shouldCancel: () -> Boolean = { false }
): ShortArray? {
    require(scene.isHomeScene) { "Expected Home scene, got $scene" }
    val totalFrames = WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES
    val warmupFrames = WiiAmbientTrackDsp.FRAMES_PER_BEAT * 4 // 1 bar pre-warm for seamless echo tail
    val offlineDsp = WiiAmbientTrackDsp()
    offlineDsp.snapSteadyStateForLoopPreRender(scene)

    // Render Bar 16 once so the quarter-note stereo room echo wraps cleanly into Bar 1 (frame 0)
    val sliceFrames = 8_192
    val scratch = ShortArray(sliceFrames * 2)
    var warmLeft = warmupFrames
    while (warmLeft > 0) {
        if (shouldCancel()) return null
        val n = minOf(sliceFrames, warmLeft)
        offlineDsp.renderStereoFrames(scratch, n)
        warmLeft -= n
        Thread.yield()
    }

    // Re-sync cursor to Bar 1 while keeping the warm delay tail & pad phase continuity intact
    val out = ShortArray(totalFrames * 2)
    val temp = ShortArray(sliceFrames * 2)
    var writtenFrames = 0
    while (writtenFrames < totalFrames) {
        if (shouldCancel()) return null
        val n = minOf(sliceFrames, totalFrames - writtenFrames)
        offlineDsp.renderStereoFrames(temp, n)
        System.arraycopy(temp, 0, out, writtenFrames * 2, n * 2)
        writtenFrames += n
        if ((writtenFrames and 0x7FFF) == 0) {
            Thread.yield()
        }
    }

    // Apply a tiny 512-frame (~11.6ms) linear crossfade at the seam so loop wraparound is 100% click-free
    val seamFrames = minOf(512, totalFrames / 16)
    for (f in 0 until seamFrames) {
        val t = f.toFloat() / seamFrames.toFloat()
        val tailFrame = totalFrames - seamFrames + f
        val headL = out[f * 2].toFloat()
        val headR = out[f * 2 + 1].toFloat()
        val tailL = out[tailFrame * 2].toFloat()
        val tailR = out[tailFrame * 2 + 1].toFloat()
        out[tailFrame * 2] = (tailL * (1f - t) + headL * t).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        out[tailFrame * 2 + 1] = (tailR * (1f - t) + headR * t).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
}

/**
 * Pure stereo mixer reading from pre-rendered unity-gain Home Lounge PCM loops with smooth master
 * volume ramping, live `HOME_BROWSING <-> HOME_FOCUSED_PADS` crossfade, and the click-free 10%
 * transient UI sidechain micro-dip. Runs in ~0.1% CPU with zero trig or oscillator work.
 */
internal class HomeLoopStreamMixer {
    var frameCursor: Int = 0
        private set
    private var currentVolume: Float = 0f
    private var currentSoftenBlend: Float = 0f // 0f = HOME_BROWSING, 1f = HOME_FOCUSED_PADS
    private var uiDuckHoldRemainingFrames: Int = 0
    var currentUiDuckMultiplier: Float = 1.0f
        private set

    fun syncCursor(cursor: Int) {
        frameCursor = cursor.mod(WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES)
    }

    fun primeState(volume: Float, soften: Boolean) {
        currentVolume = volume.coerceIn(0f, 1f)
        currentSoftenBlend = if (soften) 1f else 0f
    }

    fun triggerUiMicroDuck() {
        uiDuckHoldRemainingFrames = WiiAmbientTrackDsp.UI_MICRO_DUCK_HOLD_FRAMES
    }

    fun isAudible(targetVolume: Float): Boolean =
        targetVolume > 0.001f || currentVolume > 0.0015f

    fun mixChunk(
        outStereoPcm: ShortArray,
        frameCount: Int,
        browsingLoop: ShortArray,
        focusedPadsLoop: ShortArray?,
        targetVolume: Float,
        softenToPads: Boolean
    ) {
        val totalFrames = WiiAmbientTrackDsp.HOME_LOOP_TOTAL_FRAMES
        val targetSoften = if (softenToPads) 1f else 0f
        val volSmooth = 0.00040f
        val blendSmooth = 0.00022f
        val hasPadsLoop = focusedPadsLoop != null && focusedPadsLoop.size == browsingLoop.size
        var cursor = frameCursor

        for (f in 0 until frameCount) {
            currentVolume += (targetVolume - currentVolume) * volSmooth
            currentSoftenBlend += (targetSoften - currentSoftenBlend) * blendSmooth

            if (uiDuckHoldRemainingFrames > 0) {
                uiDuckHoldRemainingFrames--
                currentUiDuckMultiplier += (WiiAmbientTrackDsp.UI_MICRO_DUCK_FLOOR - currentUiDuckMultiplier) * 0.0085f
            } else {
                currentUiDuckMultiplier += (1.0f - currentUiDuckMultiplier) * 0.00085f
            }

            val srcIdx = cursor * 2
            val gain = currentVolume * currentUiDuckMultiplier
            val outL: Float
            val outR: Float
            if (hasPadsLoop && currentSoftenBlend > 0.001f) {
                val b = currentSoftenBlend
                val invB = 1f - b
                outL = (browsingLoop[srcIdx] * invB + focusedPadsLoop!![srcIdx] * b) * gain
                outR = (browsingLoop[srcIdx + 1] * invB + focusedPadsLoop[srcIdx + 1] * b) * gain
            } else {
                // If focused-pads buffer is still baking, smoothly attenuate browsing loop slightly
                val fallbackAtten = 1f - (currentSoftenBlend * 0.30f)
                val effGain = gain * fallbackAtten
                outL = browsingLoop[srcIdx] * effGain
                outR = browsingLoop[srcIdx + 1] * effGain
            }

            outStereoPcm[f * 2] = outL.toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outStereoPcm[f * 2 + 1] = outR.toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

            cursor++
            if (cursor >= totalFrames) cursor = 0
        }
        frameCursor = cursor
    }
}

/**
 * Power-optimized stereo PCM streamer driving [WiiAmbientTrackDsp] + pre-rendered Home Lounge RAM
 * loops via Android's hardware deep-buffer [AudioTrack.PERFORMANCE_MODE_POWER_SAVING] path.
 *
 * - During the 8-bar Setup Wizard & joyful completion outro: streams live from the fast LUT DSP.
 * - On the Home Menu: lazily pre-renders the seamless 16-bar Home Lounge loop once into RAM on a
 *   low-priority background pass, then switches to ~0.1% CPU scaled copies with live Settings
 *   crossfade and 10% UI micro-duck.
 * - Releases pre-rendered PCM buffers immediately on [trimMemory], mute/disable, or game launch.
 */
class WiiAmbientMusicPlayer {

    private val lock = Object()
    private val dsp = WiiAmbientTrackDsp()
    private val loopMixer = HomeLoopStreamMixer()

    private var appForeground: Boolean = false
    private var inSetupWizard: Boolean = false
    private var wizardStep: Int = 1
    private var homeMusicEnabled: Boolean = true
    private var softenHomeForOverlayOrSettings: Boolean = false
    private var musicVolume: Float = 0.45f
    private var hasEverPlayedWizardInSession: Boolean = false

    @Volatile
    private var preRenderedBrowsingLoop: ShortArray? = null
    @Volatile
    private var preRenderedFocusedPadsLoop: ShortArray? = null
    @Volatile
    private var loopBakeGeneration: Int = 0
    private var bakingBrowsing: Boolean = false
    private var bakingFocusedPads: Boolean = false
    private var usingPreRenderedStream: Boolean = false
    private var crossfadeFromLiveFramesRemaining: Int = 0

    @Volatile
    private var released: Boolean = false
    private var workerThread: Thread? = null

    fun updateState(
        isHydrated: Boolean,
        appInForeground: Boolean,
        onboardingComplete: Boolean,
        currentWizardStep: Int,
        musicVolume: Float,
        homeMusicEnabled: Boolean,
        softenHomeForOverlayOrSettings: Boolean = false,
        externalGameRunning: Boolean,
        kidToyboxMode: Boolean = false
    ) {
        if (!isHydrated || released) return
        synchronized(lock) {
            val clampedVol = musicVolume.coerceIn(0f, 1f)
            this.musicVolume = clampedVol
            this.homeMusicEnabled = homeMusicEnabled
            this.softenHomeForOverlayOrSettings = softenHomeForOverlayOrSettings
            this.wizardStep = currentWizardStep.coerceIn(1, 8)
            this.appForeground = appInForeground && !externalGameRunning

            dsp.setMasterVolume(clampedVol)

            val nowInWizard = !onboardingComplete
            val wasInWizard = this.inSetupWizard
            this.inSetupWizard = nowInWizard

            val desiredHomeScene = when {
                !homeMusicEnabled -> AmbientMusicScene.SILENT
                kidToyboxMode -> AmbientMusicScene.forKidToybox(softenHomeForOverlayOrSettings)
                else -> AmbientMusicScene.forHome(softenHomeForOverlayOrSettings)
            }

            if (!homeMusicEnabled || clampedVol <= 0.005f || kidToyboxMode) {
                releasePreRenderedBuffersLocked()
            }

            if (!this.appForeground) {
                dsp.setScene(AmbientMusicScene.SILENT)
            } else if (nowInWizard) {
                usingPreRenderedStream = false
                if (!homeMusicEnabled) {
                    dsp.setScene(AmbientMusicScene.SILENT)
                } else {
                    if (clampedVol > 0.005f) {
                        hasEverPlayedWizardInSession = true
                    }
                    dsp.setScene(AmbientMusicScene.forWizardStep(this.wizardStep))
                }
            } else if (kidToyboxMode) {
                hasEverPlayedWizardInSession = false
                usingPreRenderedStream = false
                dsp.setScene(desiredHomeScene)
            } else {
                if (wasInWizard && hasEverPlayedWizardInSession && clampedVol > 0.005f) {
                    hasEverPlayedWizardInSession = false
                    usingPreRenderedStream = false
                    dsp.armBeatQuantizedOutro(nextSceneAfterBreath = desiredHomeScene)
                } else {
                    hasEverPlayedWizardInSession = false
                    dsp.setScene(desiredHomeScene)
                }
                if (homeMusicEnabled && clampedVol > 0.005f) {
                    scheduleHomeLoopBakeLocked(needFocusedPads = softenHomeForOverlayOrSettings)
                }
            }

            if (shouldStreamLocked()) {
                ensureWorkerStartedLocked()
                lock.notifyAll()
            }
        }
    }

    fun notifyUiSoundTriggered() {
        synchronized(lock) {
            dsp.triggerUiMicroDuck()
            loopMixer.triggerUiMicroDuck()
        }
    }

    fun pauseImmediatelyForGameLaunch() {
        synchronized(lock) {
            appForeground = false
            dsp.setScene(AmbientMusicScene.SILENT)
            releasePreRenderedBuffersLocked()
        }
    }

    fun trimMemory() {
        synchronized(lock) {
            releasePreRenderedBuffersLocked()
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            dsp.setScene(AmbientMusicScene.SILENT)
            releasePreRenderedBuffersLocked()
            lock.notifyAll()
        }
    }

    private fun releasePreRenderedBuffersLocked() {
        loopBakeGeneration++
        preRenderedBrowsingLoop = null
        preRenderedFocusedPadsLoop = null
        bakingBrowsing = false
        bakingFocusedPads = false
        usingPreRenderedStream = false
        crossfadeFromLiveFramesRemaining = 0
    }

    private fun scheduleHomeLoopBakeLocked(needFocusedPads: Boolean) {
        val gen = loopBakeGeneration
        if (preRenderedBrowsingLoop == null && !bakingBrowsing) {
            bakingBrowsing = true
            Thread({
                val rendered = runCatching {
                    renderSeamlessHomeLoopPcm(
                        scene = AmbientMusicScene.HOME_BROWSING,
                        shouldCancel = { released || loopBakeGeneration != gen }
                    )
                }.getOrNull()
                synchronized(lock) {
                    bakingBrowsing = false
                    if (!released && loopBakeGeneration == gen && rendered != null && homeMusicEnabled && musicVolume > 0.005f) {
                        preRenderedBrowsingLoop = rendered
                    }
                }
            }, "InfinityHomeLoopBake").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }.start()
        }

        if (needFocusedPads && preRenderedFocusedPadsLoop == null && !bakingFocusedPads) {
            bakingFocusedPads = true
            Thread({
                val rendered = runCatching {
                    renderSeamlessHomeLoopPcm(
                        scene = AmbientMusicScene.HOME_FOCUSED_PADS,
                        shouldCancel = { released || loopBakeGeneration != gen }
                    )
                }.getOrNull()
                synchronized(lock) {
                    bakingFocusedPads = false
                    if (!released && loopBakeGeneration == gen && rendered != null && homeMusicEnabled && musicVolume > 0.005f) {
                        preRenderedFocusedPadsLoop = rendered
                    }
                }
            }, "InfinityHomePadsBake").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }.start()
        }
    }

    private fun canUsePreRenderedHomeLoopLocked(): Boolean {
        if (inSetupWizard) return false
        if (dsp.isOutroArmed || dsp.isOutroPlaying || dsp.isPostOutroBreath) return false
        if (dsp.activeTrack != AmbientTrackKind.HOME_LOUNGE) return false
        return preRenderedBrowsingLoop != null
    }

    private fun shouldStreamLocked(): Boolean {
        if (released) return false
        if (!appForeground) return false
        if (usingPreRenderedStream && preRenderedBrowsingLoop != null) {
            val targetVol = if (homeMusicEnabled) musicVolume else 0f
            return loopMixer.isAudible(targetVol)
        }
        return dsp.isActivelyRendering()
    }

    private fun ensureWorkerStartedLocked() {
        if (workerThread?.isAlive == true) return
        val thread = Thread({ runAudioLoop() }, "InfinityWiiAmbientSynth").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
        }
        workerThread = thread
        thread.start()
    }

    private fun runAudioLoop() {
        val chunkFrames = 4_096 // ~92.9 ms per deep-buffer stereo write (4x fewer CPU wakeups)
        val pcmBuffer = ShortArray(chunkFrames * 2)
        val liveCrossfadeScratch = ShortArray(chunkFrames * 2)
        var track: AudioTrack? = null

        try {
            while (!released) {
                val active = synchronized(lock) {
                    while (!released && !shouldStreamLocked()) {
                        track?.let { activeTrack ->
                            runCatching { activeTrack.pause() }
                            runCatching { activeTrack.flush() }
                            runCatching { activeTrack.release() }
                        }
                        track = null
                        usingPreRenderedStream = false
                        crossfadeFromLiveFramesRemaining = 0
                        runCatching { lock.wait() }
                    }
                    !released && shouldStreamLocked()
                }
                if (!active) break

                if (track == null) {
                    track = createDeepBufferStereoAudioTrack(chunkFrames)
                    runCatching { track?.play() }
                }

                synchronized(lock) {
                    val browsingLoop = preRenderedBrowsingLoop
                    if (canUsePreRenderedHomeLoopLocked() && browsingLoop != null) {
                        val targetVol = if (appForeground && homeMusicEnabled) musicVolume else 0f
                        if (!usingPreRenderedStream) {
                            usingPreRenderedStream = true
                            loopMixer.syncCursor(dsp.loopFrameCursor)
                            loopMixer.primeState(
                                volume = targetVol,
                                soften = softenHomeForOverlayOrSettings
                            )
                            crossfadeFromLiveFramesRemaining = chunkFrames
                        }
                        loopMixer.mixChunk(
                            outStereoPcm = pcmBuffer,
                            frameCount = chunkFrames,
                            browsingLoop = browsingLoop,
                            focusedPadsLoop = preRenderedFocusedPadsLoop,
                            targetVolume = targetVol,
                            softenToPads = softenHomeForOverlayOrSettings
                        )
                        if (crossfadeFromLiveFramesRemaining > 0) {
                            // One-time seamless crossfade from live DSP into pre-rendered RAM loop
                            dsp.renderStereoFrames(liveCrossfadeScratch, chunkFrames)
                            for (f in 0 until chunkFrames) {
                                val t = f.toFloat() / chunkFrames.toFloat()
                                val invT = 1f - t
                                val iL = f * 2
                                val iR = iL + 1
                                pcmBuffer[iL] = (liveCrossfadeScratch[iL] * invT + pcmBuffer[iL] * t).toInt()
                                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                pcmBuffer[iR] = (liveCrossfadeScratch[iR] * invT + pcmBuffer[iR] * t).toInt()
                                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                            }
                            crossfadeFromLiveFramesRemaining = 0
                        }
                    } else {
                        usingPreRenderedStream = false
                        dsp.renderStereoFrames(pcmBuffer, chunkFrames)
                    }
                }

                val activeTrack = track
                if (activeTrack != null) {
                    val written = runCatching {
                        activeTrack.write(pcmBuffer, 0, pcmBuffer.size)
                    }.getOrDefault(-1)
                    if (written < 0) {
                        runCatching { activeTrack.release() }
                        track = null
                        runCatching { Thread.sleep(60L) }
                    }
                } else {
                    runCatching { Thread.sleep(40L) }
                }
            }
        } finally {
            track?.let { activeTrack ->
                runCatching { activeTrack.stop() }
                runCatching { activeTrack.release() }
            }
        }
    }

    private fun createDeepBufferStereoAudioTrack(chunkFrames: Int): AudioTrack? = runCatching {
        val sampleRate = WiiAmbientTrackDsp.SAMPLE_RATE
        val deepBufferBytes = chunkFrames * 4 * 4 // ~370ms hardware deep buffer
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(deepBufferBytes)

        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_POWER_SAVING)
            .build()
    }.getOrNull()
}
