package com.infinityfe.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.HomeMusicSource
import com.infinityfe.app.display.DualScreenUiState
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.ui.input.GamepadAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

const val MUSIC_IDLE_FADE_TIMEOUT_MS: Long = 120_000L // 2 minutes untouched

/**
 * Pure policy deciding whether Infinity's Home Menu background music must be silenced.
 * Silences immediately whenever:
 * - A game session is active (even while Display 1 Companion stays visible),
 * - Launch silence is armed during game/app startup handoff,
 * - Primary Display 0 (`MainActivity`) is not in the foreground (e.g. an emulator or Android app is open on Top),
 * - Another app owns Android audio focus (music player, game, video), or
 * - AMOLED blackout is active.
 */
internal fun shouldSilenceMenuMusic(
    primaryActivityForeground: Boolean,
    hasActiveSession: Boolean,
    launchSilenceArmed: Boolean,
    audioFocusLost: Boolean,
    amoledBlackoutActive: Boolean
): Boolean {
    if (amoledBlackoutActive) return true
    if (audioFocusLost) return true
    if (launchSilenceArmed) return true
    if (hasActiveSession) return true
    if (!primaryActivityForeground) return true
    return false
}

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
        pinModalRequest != null ||
        isSettingsSearchOpen ||
        isAppDrawerOpen
}

/**
 * Global lightweight audio feedback bridge registered by [AppContainer] at startup so both
 * hardware/virtual controller dispatchers and touchscreen UI interactions across Display 0 &
 * Display 1 share the deterministic SteamOS Matte / Warm Marimba UI sound engine.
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

    fun playUiSound(
        kind: UiSoundKind,
        previewVolumeOverride: Float? = null,
        fromBottomScreen: Boolean = false
    ) {
        engineRef?.playUiSound(kind, previewVolumeOverride, fromBottomScreen)
    }

    fun setPerScreenVolumeMultipliers(topPercent: Int, bottomPercent: Int) {
        engineRef?.setPerScreenVolumeMultipliers(topPercent, bottomPercent)
    }

    fun onGameLaunching() {
        engineRef?.onGameLaunching()
    }
}

/**
 * Coordinates the procedural ambient synthesizer ([WiiAmbientMusicPlayer]), optional user-selected
 * custom music folder ([CustomFolderMusicPlayer]), and UI sound bank ([PlayfulUiSoundPlayer]).
 *
 * Includes a 2-minute ([MUSIC_IDLE_FADE_TIMEOUT_MS]) idle observer that smoothly fades background
 * music to `0%`—putting the DSP worker into `lock.wait()` (`0%` CPU, `AudioTrack` released) and
 * pausing custom tracks—then gently fades music back in on the next button or touch input.
 */
class InfinityAudioEngine(
    appContext: Context,
    scope: CoroutineScope
) {
    private val audioManager: AudioManager? = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()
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
    private var primaryActivityForeground: Boolean = false
    @Volatile
    private var secondaryActivityForeground: Boolean = false
    @Volatile
    private var launchSilenceArmed: Boolean = false
    @Volatile
    private var audioFocusLost: Boolean = false
    @Volatile
    private var hasAudioFocus: Boolean = false
    @Volatile
    private var idleFadeMultiplier: Float = 1.0f
    @Volatile
    private var topScreenGainMultiplier: Float = 1.0f
    @Volatile
    private var bottomScreenGainMultiplier: Float = 1.0f

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioFocusLost = true
                hasAudioFocus = false
                ambientMusicPlayer.pauseImmediatelyForGameLaunch()
                customFolderMusicPlayer.pauseImmediatelyForGameLaunch()
                syncMusicPlayer()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusLost = false
                hasAudioFocus = true
                syncMusicPlayer()
            }
        }
    }

    private val audioFocusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener(audioFocusChangeListener)
            .build()
    } else {
        null
    }

    init {
        InfinityAudioBridge.attach(this)
        scope.launch(Dispatchers.IO) {
            uiSoundPlayer.initializeBank()
        }
        scope.launch(Dispatchers.Default) {
            UserInteractionThrottle.observeUserActive(idleTimeoutMs = MUSIC_IDLE_FADE_TIMEOUT_MS)
                .collectLatest { isActive ->
                    if (isActive) {
                        while (idleFadeMultiplier < 0.999f) {
                            idleFadeMultiplier = (idleFadeMultiplier + 0.125f).coerceAtMost(1.0f)
                            syncMusicPlayer()
                            if (idleFadeMultiplier >= 0.999f) break
                            delay(65L)
                        }
                        if (idleFadeMultiplier != 1.0f) {
                            idleFadeMultiplier = 1.0f
                            syncMusicPlayer()
                        }
                    } else {
                        while (idleFadeMultiplier > 0.001f) {
                            idleFadeMultiplier = (idleFadeMultiplier - 0.045f).coerceAtLeast(0.0f)
                            syncMusicPlayer()
                            if (idleFadeMultiplier <= 0.001f) break
                            delay(85L)
                        }
                        if (idleFadeMultiplier != 0.0f) {
                            idleFadeMultiplier = 0.0f
                            syncMusicPlayer()
                        }
                    }
                }
        }
    }

    fun onSettingsUpdated(settings: AppSettings) {
        isSettingsHydrated = true
        latestSettings = settings
        uiSoundPlayer.setVolume(settings.uiSoundVolume)
        uiSoundPlayer.setSoundProfile(settings.uiSoundProfile)
        uiSoundPlayer.setKidBubblyMode(settings.activeChildProfile?.usesKidOsChrome == true)
        syncMusicPlayer()
    }

    fun onCoordinatorUpdated(coordinator: DualScreenUiState) {
        latestCoordinator = coordinator
        if (coordinator.activeSession == null && primaryActivityForeground) {
            launchSilenceArmed = false
        }
        syncMusicPlayer()
    }

    fun onForegroundChanged(isAnyHostActivityResumed: Boolean) {
        onHostForegroundStateChanged(
            primaryResumed = isAnyHostActivityResumed,
            secondaryResumed = false
        )
    }

    fun onHostForegroundStateChanged(primaryResumed: Boolean, secondaryResumed: Boolean) {
        val primaryJustResumed = primaryResumed && !primaryActivityForeground
        primaryActivityForeground = primaryResumed
        secondaryActivityForeground = secondaryResumed
        if (primaryJustResumed && latestCoordinator.activeSession == null) {
            launchSilenceArmed = false
            // If another app previously took focus and we returned to Infinity Home, allow re-checking focus
            // only if nothing else is actively outputting media audio.
            val otherAppPlaying = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
            if (!otherAppPlaying) {
                audioFocusLost = false
            }
        }
        if (!primaryResumed) {
            ambientMusicPlayer.pauseImmediatelyForGameLaunch()
            customFolderMusicPlayer.pauseImmediatelyForGameLaunch()
            abandonMusicAudioFocus()
        }
        syncMusicPlayer()
    }

    fun setPerScreenVolumeMultipliers(topPercent: Int, bottomPercent: Int) {
        val maxChannel = maxOf(topPercent, bottomPercent).coerceAtLeast(1)
        topScreenGainMultiplier = if (topPercent <= 0) 0f else (topPercent.toFloat() / maxChannel.toFloat()).coerceIn(0f, 1f)
        bottomScreenGainMultiplier = if (bottomPercent <= 0) 0f else (bottomPercent.toFloat() / maxChannel.toFloat()).coerceIn(0f, 1f)
        syncMusicPlayer()
    }

    fun playUiSound(
        kind: UiSoundKind,
        previewVolumeOverride: Float? = null,
        fromBottomScreen: Boolean = false
    ) {
        val channelGain = if (fromBottomScreen) bottomScreenGainMultiplier else topScreenGainMultiplier
        uiSoundPlayer.play(kind, previewVolumeOverride, channelGainMultiplier = channelGain)
    }

    fun onGameLaunching() {
        launchSilenceArmed = true
        uiSoundPlayer.play(UiSoundKind.GAME_LAUNCH, channelGainMultiplier = topScreenGainMultiplier)
        ambientMusicPlayer.pauseImmediatelyForGameLaunch()
        customFolderMusicPlayer.pauseImmediatelyForGameLaunch()
        abandonMusicAudioFocus()
        syncMusicPlayer()
    }

    private fun ensureMusicAudioFocus(): Boolean {
        val am = audioManager ?: return true
        if (hasAudioFocus) return true
        // Never steal audio focus from another app that is already actively playing music/audio
        val otherAppPlaying = runCatching { am.isMusicActive }.getOrDefault(false)
        if (otherAppPlaying) {
            audioFocusLost = true
            return false
        }
        val granted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
                am.requestAudioFocus(audioFocusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(true)
        hasAudioFocus = granted
        if (!granted) {
            audioFocusLost = true
        }
        return granted
    }

    private fun abandonMusicAudioFocus() {
        if (!hasAudioFocus) return
        hasAudioFocus = false
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
                am.abandonAudioFocusRequest(audioFocusRequest)
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        }
    }

    private fun syncMusicPlayer() {
        val settings = latestSettings
        val coord = latestCoordinator
        val isChildMode = settings.isChildModeActive
        val kidBubblySfx = settings.activeChildProfile?.usesKidOsChrome == true
        uiSoundPlayer.setSoundProfile(settings.uiSoundProfile)
        uiSoundPlayer.setKidBubblyMode(kidBubblySfx)

        val mutedByBlackout = coord.isAmoledBlackoutActive
        val silenced = shouldSilenceMenuMusic(
            primaryActivityForeground = primaryActivityForeground,
            hasActiveSession = coord.activeSession != null,
            launchSilenceArmed = launchSilenceArmed,
            audioFocusLost = audioFocusLost,
            amoledBlackoutActive = mutedByBlackout
        )
        val externalGameRunning = coord.activeSession != null || launchSilenceArmed || !primaryActivityForeground
        val fadeMult = idleFadeMultiplier.coerceIn(0f, 1f)
        val fadedOutByIdle = fadeMult <= 0.005f
        val soften = coord.shouldSoftenHomeMusicToWarmPads()
        val customFolder = settings.customMusicFolderPath.orEmpty()
        val topGain = topScreenGainMultiplier.coerceIn(0f, 1f)
        val bottomGain = bottomScreenGainMultiplier.coerceIn(0f, 1f)
        val blendedScreenGain = when {
            topGain <= 0.001f && bottomGain <= 0.001f -> 0f
            topGain <= 0.001f -> bottomGain * 0.55f
            else -> (topGain * 0.68f + bottomGain * 0.32f).coerceIn(0f, 1f)
        }
        val baseHomeVol = (settings.musicVolume * fadeMult * blendedScreenGain).coerceIn(0f, 1f)
        val wantsAnyMusic = !silenced && isSettingsHydrated && !fadedOutByIdle && (
            if (isChildMode) {
                settings.kidMusicEnabled && (settings.kidMusicVolume * fadeMult) > 0.005f
            } else {
                settings.homeMusicEnabled && baseHomeVol > 0.005f
            }
        )

        val canPlayWithFocus = if (wantsAnyMusic) {
            ensureMusicAudioFocus()
        } else {
            abandonMusicAudioFocus()
            false
        }

        val useCustomFolder = canPlayWithFocus &&
            !isChildMode &&
            settings.onboardingComplete &&
            settings.homeMusicSource == HomeMusicSource.CUSTOM_FOLDER &&
            customFolderMusicPlayer.hasPlayableTracks(customFolder)

        if (useCustomFolder) {
            ambientMusicPlayer.updateState(
                isHydrated = isSettingsHydrated,
                appInForeground = false,
                onboardingComplete = settings.onboardingComplete,
                currentWizardStep = coord.setupWizard.currentStep,
                musicVolume = 0f,
                homeMusicEnabled = false,
                softenHomeForOverlayOrSettings = soften,
                externalGameRunning = externalGameRunning,
                kidToyboxMode = false
            )
            customFolderMusicPlayer.updateState(
                folderPath = customFolder,
                shouldPlay = true,
                musicVolume = baseHomeVol,
                softenForOverlayOrSettings = soften
            )
        } else {
            customFolderMusicPlayer.updateState(
                folderPath = customFolder,
                shouldPlay = false,
                musicVolume = 0f,
                softenForOverlayOrSettings = soften
            )
            val effectiveMusicVolume = if (isChildMode) {
                (settings.kidMusicVolume * fadeMult).coerceIn(0f, 1f)
            } else {
                baseHomeVol
            }
            val effectiveMusicEnabled = canPlayWithFocus && (
                if (isChildMode) {
                    settings.kidMusicEnabled && effectiveMusicVolume > 0.005f
                } else {
                    settings.homeMusicEnabled && effectiveMusicVolume > 0.005f
                }
            )
            ambientMusicPlayer.updateState(
                isHydrated = isSettingsHydrated,
                appInForeground = canPlayWithFocus,
                onboardingComplete = settings.onboardingComplete,
                currentWizardStep = coord.setupWizard.currentStep,
                musicVolume = if (canPlayWithFocus) effectiveMusicVolume else 0f,
                homeMusicEnabled = effectiveMusicEnabled,
                softenHomeForOverlayOrSettings = soften,
                externalGameRunning = externalGameRunning || !canPlayWithFocus,
                kidToyboxMode = isChildMode
            )
        }
    }

    fun trimMemory() {
        ambientMusicPlayer.trimMemory()
    }

    fun release() {
        abandonMusicAudioFocus()
        uiSoundPlayer.release()
        ambientMusicPlayer.release()
        customFolderMusicPlayer.release()
    }
}
