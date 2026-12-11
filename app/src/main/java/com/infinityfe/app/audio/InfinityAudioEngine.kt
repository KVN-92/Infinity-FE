package com.infinityfe.app.audio

import android.content.Context
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.ui.input.GamepadAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Global lightweight audio feedback bridge registered by [AppContainer] at startup so both
 * hardware/virtual controller dispatchers ([com.infinityfe.app.ui.input.ControllerFeedback]) and
 * touchscreen UI interactions across Display 0 & Display 1 play the same cohesive pentatonic
 * marimba & warm synth-pluck sound palette.
 */
object InfinityAudioBridge {
    @Volatile
    private var engineRef: InfinityAudioEngine? = null

    fun attach(engine: InfinityAudioEngine) {
        engineRef = engine
    }

    fun playGamepadAction(action: GamepadAction) {
        engineRef?.playUiSound(action.toUiSoundKind())
    }

    fun playUiSound(kind: UiSoundKind, previewVolumeOverride: Float? = null) {
        engineRef?.playUiSound(kind, previewVolumeOverride)
    }

    fun onGameLaunching() {
        engineRef?.onGameLaunching()
    }
}

/**
 * Coordinates the 114 BPM Wii-inspired procedural ambient synthesizer ([WiiAmbientMusicPlayer])
 * and the low-latency pentatonic marimba UI sound bank ([PlayfulUiSoundPlayer]).
 */
class InfinityAudioEngine(
    appContext: Context,
    scope: CoroutineScope
) {
    private val uiSoundPlayer = PlayfulUiSoundPlayer(appContext)
    private val ambientMusicPlayer = WiiAmbientMusicPlayer()

    @Volatile
    private var isSettingsHydrated: Boolean = false
    @Volatile
    private var latestSettings: AppSettings = AppSettings()
    @Volatile
    private var latestCoordinator: DualScreenUiState = DualScreenUiState()
    @Volatile
    private var anyActivityForeground: Boolean = false

    init {
        InfinityAudioBridge.attach(this)
        scope.launch(Dispatchers.IO) {
            uiSoundPlayer.initializeBank()
        }
    }

    fun onSettingsUpdated(settings: AppSettings) {
        isSettingsHydrated = true
        latestSettings = settings
        uiSoundPlayer.setVolume(settings.uiSoundVolume)
        syncMusicPlayer()
    }

    fun onCoordinatorUpdated(coordinator: DualScreenUiState) {
        latestCoordinator = coordinator
        syncMusicPlayer()
    }

    fun onForegroundChanged(isAnyHostActivityResumed: Boolean) {
        anyActivityForeground = isAnyHostActivityResumed
        syncMusicPlayer()
    }

    fun playUiSound(kind: UiSoundKind, previewVolumeOverride: Float? = null) {
        uiSoundPlayer.play(kind, previewVolumeOverride)
    }

    fun onGameLaunching() {
        uiSoundPlayer.play(UiSoundKind.GAME_LAUNCH)
        ambientMusicPlayer.pauseImmediatelyForGameLaunch()
    }

    private fun syncMusicPlayer() {
        val settings = latestSettings
        val coord = latestCoordinator
        ambientMusicPlayer.updateState(
            isHydrated = isSettingsHydrated,
            appInForeground = anyActivityForeground,
            onboardingComplete = settings.onboardingComplete,
            currentWizardStep = coord.setupWizard.currentStep,
            musicVolume = settings.musicVolume,
            homeMusicEnabled = settings.homeMusicEnabled,
            externalGameRunning = coord.activeSession != null && !anyActivityForeground
        )
    }

    fun release() {
        uiSoundPlayer.release()
        ambientMusicPlayer.release()
    }
}
