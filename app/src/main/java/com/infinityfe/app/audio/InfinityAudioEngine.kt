package com.infinityfe.app.audio

import android.content.Context
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.ui.input.GamepadAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Determines whether the Home Menu lounge song should gently duck its marimba melody into warm
 * ambient Rhodes pads (inside Settings, Game Detail / Option Modals, Pickers, or the App Drawer).
 */
fun DualScreenUiState.shouldSoftenHomeMusicToWarmPads(): Boolean {
    return activeSection == FrontendSection.SETTINGS ||
        detailModalGameId != null ||
        activeOverlayModalKey != null ||
        activePageOptionsMenu != null ||
        emulatorPickerTarget != null ||
        launchFallback != null ||
        gameSwitchPrompt != null ||
        preLaunchPrompt != null ||
        launchCommandInspection != null ||
        rouletteModalState != null ||
        pinModalRequest != null ||
        isSettingsSearchOpen ||
        isAppDrawerOpen
}

/**
 * Global lightweight audio feedback bridge registered by [AppContainer] at startup so both
 * hardware/virtual controller dispatchers ([com.infinityfe.app.ui.input.ControllerFeedback]) and
 * touchscreen UI interactions across Display 0 & Display 1 play the same deterministic mellow
 * F-major felt-marimba directional and button sound palette.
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
 * Coordinates the dual 87 BPM F-major procedural ambient synthesizer ([WiiAmbientMusicPlayer]),
 * optional user-selected custom music folder ([CustomFolderMusicPlayer]), and the deterministic
 * mellow mid-range felt-marimba UI sound bank ([PlayfulUiSoundPlayer]).
 */
class InfinityAudioEngine(
    appContext: Context,
    scope: CoroutineScope
) {
    private val ambientMusicPlayer = WiiAmbientMusicPlayer()
    private val customFolderMusicPlayer = CustomFolderMusicPlayer(appContext)
    private val uiSoundPlayer = PlayfulUiSoundPlayer(
        appContext = appContext,
        onSoundTriggered = { ambientMusicPlayer.notifyUiSoundTriggered() }
    )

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
        uiSoundPlayer.setKidBubblyMode(settings.activeChildProfile?.usesKidOsChrome == true)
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
        customFolderMusicPlayer.pauseImmediatelyForGameLaunch()
    }

    private fun syncMusicPlayer() {
        val settings = latestSettings
        val coord = latestCoordinator
        val isChildMode = settings.isChildModeActive
        val kidBubblySfx = settings.activeChildProfile?.usesKidOsChrome == true
        uiSoundPlayer.setKidBubblyMode(kidBubblySfx)
        val externalGameRunning = coord.activeSession != null && !anyActivityForeground
        val mutedByBlackout = coord.isAmoledBlackoutActive
        val soften = coord.shouldSoftenHomeMusicToWarmPads()
        val customFolder = settings.customMusicFolderPath.orEmpty()
        val useCustomFolder = !isChildMode &&
            isSettingsHydrated &&
            settings.onboardingComplete &&
            settings.homeMusicEnabled &&
            settings.homeMusicSource == com.infinityfe.app.data.prefs.HomeMusicSource.CUSTOM_FOLDER &&
            customFolderMusicPlayer.hasPlayableTracks(customFolder)

        if (useCustomFolder) {
            ambientMusicPlayer.updateState(
                isHydrated = isSettingsHydrated,
                appInForeground = false,
                onboardingComplete = settings.onboardingComplete,
                currentWizardStep = coord.setupWizard.currentStep,
                musicVolume = settings.musicVolume,
                homeMusicEnabled = false,
                softenHomeForOverlayOrSettings = soften,
                externalGameRunning = externalGameRunning,
                kidToyboxMode = false
            )
            customFolderMusicPlayer.updateState(
                folderPath = customFolder,
                shouldPlay = anyActivityForeground && !externalGameRunning && !mutedByBlackout,
                musicVolume = settings.musicVolume,
                softenForOverlayOrSettings = soften
            )
        } else {
            customFolderMusicPlayer.updateState(
                folderPath = customFolder,
                shouldPlay = false,
                musicVolume = 0f,
                softenForOverlayOrSettings = soften
            )
            val effectiveMusicEnabled = if (isChildMode) {
                settings.kidMusicEnabled && !mutedByBlackout
            } else {
                settings.homeMusicEnabled && !mutedByBlackout
            }
            val effectiveMusicVolume = if (isChildMode) {
                settings.kidMusicVolume
            } else {
                settings.musicVolume
            }
            ambientMusicPlayer.updateState(
                isHydrated = isSettingsHydrated,
                appInForeground = anyActivityForeground && !mutedByBlackout,
                onboardingComplete = settings.onboardingComplete,
                currentWizardStep = coord.setupWizard.currentStep,
                musicVolume = effectiveMusicVolume,
                homeMusicEnabled = effectiveMusicEnabled,
                softenHomeForOverlayOrSettings = soften,
                externalGameRunning = externalGameRunning,
                kidToyboxMode = isChildMode
            )
        }
    }

    fun trimMemory() {
        ambientMusicPlayer.trimMemory()
    }

    fun release() {
        uiSoundPlayer.release()
        ambientMusicPlayer.release()
        customFolderMusicPlayer.release()
    }
}
