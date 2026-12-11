package com.infinityfe.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Low-overhead background stereo PCM streamer driving [WiiAmbientTrackDsp] via [AudioTrack].
 * Coordinates the 87 BPM F-major Setup Wizard song, its beat-quantized resolving outro + `0.75s`
 * breath handoff into the 16-bar Home Menu lounge song, live stem softening inside Settings &
 * modals, and zero-CPU idle sleep whenever muted, disabled, or running an external game.
 */
class WiiAmbientMusicPlayer {

    private val lock = Object()
    private val dsp = WiiAmbientTrackDsp()

    private var appForeground: Boolean = false
    private var inSetupWizard: Boolean = false
    private var wizardStep: Int = 1
    private var homeMusicEnabled: Boolean = true
    private var softenHomeForOverlayOrSettings: Boolean = false
    private var musicVolume: Float = 0.45f
    private var hasEverPlayedWizardInSession: Boolean = false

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
        externalGameRunning: Boolean
    ) {
        if (!isHydrated || released) return
        synchronized(lock) {
            val clampedVol = musicVolume.coerceIn(0f, 1f)
            this.musicVolume = clampedVol
            this.homeMusicEnabled = homeMusicEnabled
            this.softenHomeForOverlayOrSettings = softenHomeForOverlayOrSettings
            this.wizardStep = currentWizardStep.coerceIn(1, 7)
            this.appForeground = appInForeground && !externalGameRunning

            dsp.setMasterVolume(clampedVol)

            val nowInWizard = !onboardingComplete
            val wasInWizard = this.inSetupWizard
            this.inSetupWizard = nowInWizard

            val desiredHomeScene = if (homeMusicEnabled) {
                AmbientMusicScene.forHome(softenHomeForOverlayOrSettings)
            } else {
                AmbientMusicScene.SILENT
            }

            if (!this.appForeground) {
                // App backgrounded or game launched -> gently fade to silence
                dsp.setScene(AmbientMusicScene.SILENT)
            } else if (nowInWizard) {
                if (clampedVol > 0.005f) {
                    hasEverPlayedWizardInSession = true
                }
                dsp.setScene(AmbientMusicScene.forWizardStep(this.wizardStep))
            } else {
                // Transitioned out of Setup Wizard -> Home Screen!
                if (wasInWizard && hasEverPlayedWizardInSession && clampedVol > 0.005f) {
                    hasEverPlayedWizardInSession = false
                    // Play Wizard beat-quantized outro, then 0.75s breath, then fade in Home song (if enabled)
                    dsp.armBeatQuantizedOutro(nextSceneAfterBreath = desiredHomeScene)
                } else {
                    hasEverPlayedWizardInSession = false
                    dsp.setScene(desiredHomeScene)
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
        }
    }

    fun pauseImmediatelyForGameLaunch() {
        synchronized(lock) {
            appForeground = false
            dsp.setScene(AmbientMusicScene.SILENT)
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            dsp.setScene(AmbientMusicScene.SILENT)
            lock.notifyAll()
        }
    }

    private fun shouldStreamLocked(): Boolean {
        if (released) return false
        return appForeground && dsp.isActivelyRendering()
    }

    private fun ensureWorkerStartedLocked() {
        if (workerThread?.isAlive == true) return
        val thread = Thread({ runAudioLoop() }, "InfinityWiiAmbientSynth").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY + 1
        }
        workerThread = thread
        thread.start()
    }

    private fun runAudioLoop() {
        val chunkFrames = 1_024 // ~23.2 ms per stereo chunk for responsive step & beat-outro reactions
        val pcmBuffer = ShortArray(chunkFrames * 2)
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
                        runCatching { lock.wait() }
                    }
                    !released && shouldStreamLocked()
                }
                if (!active) break

                if (track == null) {
                    track = createStereoAudioTrack(chunkFrames)
                    runCatching { track?.play() }
                }

                synchronized(lock) {
                    dsp.renderStereoFrames(pcmBuffer, chunkFrames)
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

    private fun createStereoAudioTrack(chunkFrames: Int): AudioTrack? = runCatching {
        val sampleRate = WiiAmbientTrackDsp.SAMPLE_RATE
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 4 * 2)

        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .build()
    }.getOrNull()
}
