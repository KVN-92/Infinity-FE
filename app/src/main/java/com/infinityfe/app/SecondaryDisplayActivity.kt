package com.infinityfe.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalDeviceTelemetryMonitor
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.display.applyImmersiveLandscapeSystemBars
import com.infinityfe.app.display.isHomeOrSecondaryHomeIntent
import com.infinityfe.app.display.apply60HzDisplayMode
import com.infinityfe.app.display.launchDisplayActivityOptionsCompat
import com.infinityfe.app.display.shouldSecondaryActivityFinish
import com.infinityfe.app.display.shouldSecondaryConsumeControllerKey
import com.infinityfe.app.display.shouldSecondaryMoveToBackground
import com.infinityfe.app.display.shouldSecondaryOwnTextEdit
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.BottomRoleContent
import com.infinityfe.app.ui.components.PasswordVisibilityRegistry
import com.infinityfe.app.ui.components.hideAndroidSoftKeyboard
import com.infinityfe.app.ui.FavoriteHoldHeartHostOverlay
import com.infinityfe.app.ui.GameDetailHostModal
import com.infinityfe.app.ui.InfinityPowerOverlaysHost
import com.infinityfe.app.ui.LaunchFallbackHostModal
import com.infinityfe.app.ui.PageOptionsHostOverlay
import com.infinityfe.app.ui.TopRoleContent
import com.infinityfe.app.ui.input.AnalogStickRepeater
import com.infinityfe.app.ui.input.ControllerFavoriteHoldTracker
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.FavoriteHoldReleaseOutcome
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.GamepadKeyMapper
import com.infinityfe.app.ui.input.KeyHoldRepeatTracker
import com.infinityfe.app.ui.input.SharedTriggerDebounceGate
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityTheme
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import com.infinityfe.app.ui.input.LiveControllerInputBus
import com.infinityfe.app.ui.viewmodel.addSaveVaultFolderFromTreeUri
import com.infinityfe.app.ui.viewmodel.exportKidsStatsExcelToUri
import com.infinityfe.app.ui.viewmodel.exportSaveVaultZipToUri
import com.infinityfe.app.ui.viewmodel.restoreSaveVaultZipFromUri
import com.infinityfe.app.ui.viewmodel.setCustomMusicFolderFromTreeUri
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * Computes the non-intercepting OLED black dim-veil alpha for Display 1 / bottom screen brightness
 * so bottom brightness responds reliably even on Android dual-screen builds where per-window
 * `screenBrightness` is ignored on secondary displays.
 */
fun computeBottomScreenDimVeilAlpha(brightnessFraction: Float?): Float {
    if (brightnessFraction == null) return 0f
    val clamped = brightnessFraction.coerceIn(0.0f, 1.0f)
    return ((1.0f - clamped) * 0.88f).coerceIn(0f, 0.88f)
}

class SecondaryDisplayActivity : ComponentActivity() {

    private val instanceToken: Long = nextInstanceToken.incrementAndGet()

    private val appContainer: AppContainer
        get() = (application as InfinityApplication).container

    private val viewModel: InfinityViewModel by viewModels {
        InfinityViewModel.Factory(appContainer)
    }

    private fun markInstanceAlive() {
        activeInstanceToken = instanceToken
        activeSecondaryTaskId = taskId
        appContainer.dualScreenCoordinator.setSecondaryAlive(true)
    }

    private fun markInstanceNotAliveIfCurrent() {
        if (activeInstanceToken == instanceToken) {
            activeInstanceToken = 0L
            activeSecondaryTaskId = -1
            appContainer.dualScreenCoordinator.setSecondaryAlive(false)
        }
    }

    private fun markInstanceResumed(resumed: Boolean) {
        if (activeInstanceToken == instanceToken) {
            appContainer.dualScreenCoordinator.setSecondaryResumed(resumed)
        }
    }

    private val analogRepeater = AnalogStickRepeater(triggerGate = SharedTriggerDebounceGate.Global)
    private val keyHoldTracker = KeyHoldRepeatTracker()
    private var keyHoldJob: Job? = null
    private var analogHoldJob: Job? = null
    private val favoriteHoldTracker = ControllerFavoriteHoldTracker(graceDelayMs = 300L, countdownDurationMs = 3000L)
    private var favoriteHoldJob: Job? = null
    private var confirmHoldJob: Job? = null
    private var confirmHoldKeyCode: Int? = null
    private var confirmHoldTriggeredPicker: Boolean = false
    private val consumedKeyCodes = mutableSetOf<Int>()
    private val heldKeyCodes = mutableSetOf<Int>()
    private var clearFocusAndKeyboard: (() -> Unit)? = null
    private var pendingPlatformFolderTarget: String? = null
    private var pendingArtworkTarget: Pair<Long, String>? = null

    private val pickRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setRomRootAndScan(null, uri.toString())
        }
    }

    private val pickSecondaryRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setSecondaryRomRootAndScan(null, uri.toString())
        }
    }

    private val pickMediaRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setMediaRoot(null, uri.toString())
        }
    }

    private val pickPlatformFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        val platformId = pendingPlatformFolderTarget
        pendingPlatformFolderTarget = null
        if (uri != null && platformId != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setPlatformCustomFolder(platformId, null, uri.toString())
        }
    }

    private val pickCustomArtworkLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        val target = pendingArtworkTarget
        pendingArtworkTarget = null
        if (uri != null && target != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.setCustomArtworkFromUri(target.first, target.second, uri)
        }
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    private val exportDiagnosticsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportDiagnosticsLogToUri(uri)
        }
    }

    private val pickCustomMusicFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setCustomMusicFolderFromTreeUri(uri)
        }
    }

    private val exportSaveVaultLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportSaveVaultZipToUri(uri)
        }
    }

    private val restoreSaveVaultLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.restoreSaveVaultZipFromUri(uri)
        }
    }

    private val pickSaveVaultFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.addSaveVaultFolderFromTreeUri(uri)
        }
    }

    private val exportKidsStatsExcelLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportKidsStatsExcelToUri(uri)
        }
    }

    private var openNotificationSettingsOnDenied = false

    private val requestNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        val shouldFallback = openNotificationSettingsOnDenied
        openNotificationSettingsOnDenied = false
        viewModel.refreshSystemPermissions()
        if (!granted && shouldFallback && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                launchExternalSystemScreen { ctx, displayId ->
                    appContainer.systemPermissionsManager.openNotificationSettings(ctx, displayId)
                }
            }
        }
    }

    private val requestHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        viewModel.refreshSystemPermissions()
    }

    private fun currentDisplayId(): Int? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.displayId
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.displayId
        }
    }.getOrNull()

    private fun launchExternalSystemScreen(launch: (Context, Int) -> Boolean) {
        val displayId = currentDisplayId() ?: Display.DEFAULT_DISPLAY
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(true)
        val launched = runCatching {
            launch(this, displayId)
        }.getOrDefault(false)
        if (!launched) {
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        }
    }

    private fun <I> launchExternalActivityResult(
        launcher: ActivityResultLauncher<I>,
        input: I,
        onFailureFallback: (() -> Unit)? = null
    ) {
        val displayId = currentDisplayId() ?: Display.DEFAULT_DISPLAY
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(true)
        val launched = runCatching {
            launcher.launch(input, launchDisplayActivityOptionsCompat(displayId))
            true
        }.getOrDefault(false)
        if (!launched) {
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
            onFailureFallback?.invoke()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        if ((application as InfinityApplication).redirectToCrashRecoveryIfNeeded(this)) {
            return
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveLandscapeSystemBars(window)
        apply60HzDisplayMode(this)

        appContainer.displayTopologyManager.refresh()
        val topology = appContainer.displayTopologyManager.topology.value
        val primaryDisplayId = topology.primaryDisplay?.id ?: Display.DEFAULT_DISPLAY
        val requestedHostId = intent?.getIntExtra(EXTRA_HOST_DISPLAY_ID, Display.INVALID_DISPLAY) ?: Display.INVALID_DISPLAY
        val effectiveHostId = if (requestedHostId != Display.INVALID_DISPLAY) requestedHostId else primaryDisplayId
        val actualDisplayId = currentDisplayId()
        val requestedTargetId = intent?.getIntExtra(EXTRA_TARGET_DISPLAY_ID, Display.INVALID_DISPLAY) ?: Display.INVALID_DISPLAY
        appContainer.diagnosticsLogStore.info(
            category = LogCategory.SYSTEM,
            tag = "DualScreen",
            message = "SecondaryDisplayActivity.onCreate actual=$actualDisplayId target=$requestedTargetId host=$effectiveHostId"
        )
        if (topology.hasDualDisplays && actualDisplayId != null && actualDisplayId == effectiveHostId) {
            appContainer.diagnosticsLogStore.warn(
                category = LogCategory.SYSTEM,
                tag = "DualScreen",
                message = "SecondaryDisplayActivity landed on host display $actualDisplayId instead of $requestedTargetId; closing to avoid covering primary UI"
            )
            if (!isHomeOrSecondaryHomeIntent(intent?.action, intent?.categories)) {
                appContainer.dualScreenCoordinator.markUserDismissedSecondary(true)
            }
            appContainer.dualScreenCoordinator.postStatus("Secondary display opened on primary screen; check Display Diagnostics")
            finish()
            return
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        markInstanceAlive()
        handleIncomingSecondaryHomeIntent(intent)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val state = viewModel.uiState.value
                val coord = state.coordinator
                if (coord.activeTextEditId != null) {
                    val insets = ViewCompat.getRootWindowInsets(window.decorView)
                    val isImeVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
                    clearFocusAndKeyboard?.invoke()
                    if (!isImeVisible) {
                        viewModel.endTextEdit()
                    }
                    return
                }
                viewModel.handleGamepadAction(GamepadAction.BACK, currentGridColumns())
            }
        })

        val callbacks = ActivityCallbacks(
            onPickRomRootTree = {
                launchExternalActivityResult(pickRomRootLauncher, null)
            },
            onPickRomRootForVolume = { initialUri ->
                launchExternalActivityResult(pickRomRootLauncher, initialUri)
            },
            onPickSecondaryRomRootTree = {
                launchExternalActivityResult(pickSecondaryRomRootLauncher, null)
            },
            onPickSecondaryRomRootForVolume = { initialUri ->
                launchExternalActivityResult(pickSecondaryRomRootLauncher, initialUri)
            },
            onPickMediaRootTree = {
                launchExternalActivityResult(pickMediaRootLauncher, null)
            },
            onPickMediaRootForVolume = { initialUri ->
                launchExternalActivityResult(pickMediaRootLauncher, initialUri)
            },
            onPickPlatformFolder = { platformId ->
                pendingPlatformFolderTarget = platformId
                launchExternalActivityResult(pickPlatformFolderLauncher, null)
            },
            onPickCustomArtwork = { gameId, kind ->
                pendingArtworkTarget = gameId to kind
                launchExternalActivityResult(pickCustomArtworkLauncher, arrayOf("image/*"))
            },
            onRequestDefaultHomeRole = {
                requestDefaultHomeRoleOrSettings()
            },
            onRequestAllFilesAccess = {
                launchExternalSystemScreen { ctx, displayId ->
                    appContainer.systemPermissionsManager.openAllFilesAccessSettings(ctx, displayId)
                }
            },
            onRequestUsageStatsPermission = {
                launchExternalSystemScreen { ctx, displayId ->
                    appContainer.systemPermissionsManager.openUsageStatsSettings(ctx, displayId)
                }
            },
            onRequestNotificationPermission = {
                requestNotificationsFromPermissionsScreen()
            },
            onRequestUnrestrictedBattery = {
                launchExternalSystemScreen { ctx, displayId ->
                    appContainer.systemPermissionsManager.openUnrestrictedBatterySettings(ctx, displayId)
                }
            },
            onExportBackup = {
                launchExternalActivityResult(exportBackupLauncher, "infinity-launcher-backup.json")
            },
            onImportBackup = {
                launchExternalActivityResult(importBackupLauncher, arrayOf("application/json", "text/plain", "*/*"))
            },
            onExportDiagnosticsLog = {
                launchExternalActivityResult(exportDiagnosticsLauncher, "infinity-launcher-diagnostics.txt")
            },
            onPickCustomMusicFolder = {
                launchExternalActivityResult(pickCustomMusicFolderLauncher, null)
            },
            onExportSaveVaultZip = {
                launchExternalActivityResult(exportSaveVaultLauncher, "infinity-launcher-saves-vault.zip")
            },
            onRestoreSaveVaultZip = {
                launchExternalActivityResult(restoreSaveVaultLauncher, arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            onPickSaveVaultFolder = {
                launchExternalActivityResult(pickSaveVaultFolderLauncher, null)
            },
            onExportKidsStatsExcel = {
                val dateStamp = java.time.LocalDate.now().toString()
                launchExternalActivityResult(exportKidsStatsExcelLauncher, "infinity-kids-stats-$dateStamp.xlsx")
            }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val coord = uiState.coordinator
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            DisposableEffect(focusManager, keyboardController) {
                clearFocusAndKeyboard = {
                    keyboardController?.hide()
                    hideAndroidSoftKeyboard(window.decorView)
                }
                onDispose {
                    clearFocusAndKeyboard = null
                }
            }

            // Close cleanly if secondary display disconnects or user disables dual-screen mode after hydration
            LaunchedEffect(
                uiState.isHydrated,
                uiState.isDualScreenActive,
                uiState.topology.hasDualDisplays,
                coord.screenModeTransitionTarget
            ) {
                if (shouldSecondaryActivityFinish(
                        isHydrated = uiState.isHydrated,
                        isDualScreenActive = uiState.isDualScreenActive,
                        hasDualDisplays = uiState.topology.hasDualDisplays,
                        screenModeTransitionTarget = coord.screenModeTransitionTarget
                    )
                ) {
                    if (!uiState.isDualScreenActive) {
                        appContainer.homeLauncherManager.syncSecondaryHomeComponentEnabled(false)
                    }
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    markInstanceResumed(false)
                    markInstanceNotAliveIfCurrent()
                    if (coord.activeSession == null) {
                        MainActivity.transferFocusToPrimaryDisplay(
                            context = this@SecondaryDisplayActivity,
                            hostDisplayId = if (requestedHostId != Display.INVALID_DISPLAY) requestedHostId else Display.DEFAULT_DISPLAY
                        )
                    }
                    finish()
                }
            }

            // Hide secondary display when yielding to dual-screen emulators OR when user leaves MainActivity (unless default Home)
            val isDefaultHome = uiState.systemPermissions.defaultHomeLauncher
            val shouldMoveToBack = shouldSecondaryMoveToBackground(coord, isDefaultHomeLauncher = isDefaultHome)
            LaunchedEffect(shouldMoveToBack, coord.secondarySuppressedForSession) {
                if (shouldMoveToBack &&
                    (coord.secondarySuppressedForSession || !appContainer.homeLauncherManager.isDefaultHomeLauncher())
                ) {
                    moveTaskToBack(true)
                }
            }

            if (uiState.isDualScreenActive) {
                CompositionLocalProvider(
                    LocalDeviceTelemetryMonitor provides appContainer.deviceTelemetryMonitor
                ) {
                    InfinityTheme(
                        accentColorArgb = coord.unifiedAccentColorArgb,
                        secondaryAccentColorArgb = coord.secondaryAccentColorArgb,
                        backdropGlowColorArgb = coord.dynamicAccentColorArgb,
                        buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                        buttonGlyphGeneration = uiState.settings.resolvedGlyphGeneration,
                        swapConfirmBackButtons = uiState.settings.swapConfirmBackButtons,
                        isDualScreenActive = uiState.isDualSimulatedOrActive,
                        use24HourClock = uiState.settings.use24HourClock
                    ) {
                        ProvideThorDisplayMetrics {
                        val secondaryRootFocusRequester = remember { FocusRequester() }
                        var secondaryHasFocus by remember { mutableStateOf(false) }
                        LaunchedEffect(uiState.isHydrated) {
                            if (!uiState.isHydrated) return@LaunchedEffect
                            // Never set FLAG_NOT_FOCUSABLE on a live foreground Activity window:
                            // when Display 1 is Android's top-focused display, FLAG_NOT_FOCUSABLE
                            // leaves InputDispatcher with no focused window and triggers a 5s ANR.
                            // Controller events received here forward directly through DualScreenCoordinator.
                            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                        }

                        val bottomWindowBrightness = uiState.coordinator.quickBottomBrightnessOverride
                            ?: uiState.coordinator.quickBrightnessOverride
                        LaunchedEffect(Unit) {
                            // Keep Display 1 window screenBrightness unset so Bottom Screen brightness
                            // never bleeds over into Display 0's shared hardware backlight.
                            val lp = window.attributes
                            if (lp.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                window.attributes = lp
                            }
                        }
                        val bottomDimVeilAlpha by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = computeBottomScreenDimVeilAlpha(bottomWindowBrightness),
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 120),
                            label = "bottomScreenDimVeilAlpha"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(InfinityColors.OledBlack)
                                .systemBarsPadding()
                                .focusRequester(secondaryRootFocusRequester)
                                .onFocusChanged { secondaryHasFocus = it.hasFocus }
                                .focusable()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { clip = false }
                            ) {
                                BottomRoleContent(uiState, viewModel, callbacks)
                                InfinityPowerOverlaysHost(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    callbacks = callbacks,
                                    isSecondaryCompanionOnly = true
                                )
                                if (bottomDimVeilAlpha > 0.002f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = bottomDimVeilAlpha))
                                            .testTag("bottom_screen_brightness_dim_veil")
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    private fun handleIncomingSecondaryHomeIntent(intent: Intent?) {
        if (intent == null || intent.getBooleanExtra(EXTRA_FROM_PRIMARY_RESTORE, false)) {
            return
        }
        if (isHomeOrSecondaryHomeIntent(intent.action, intent.categories)) {
            clearFocusAndKeyboard?.invoke()
            appContainer.displayTopologyManager.refresh()
            viewModel.onHomeButtonPressed()
            viewModel.onControllerInput()
            val primaryId = appContainer.displayTopologyManager.topology.value.primaryDisplay?.id
                ?: Display.DEFAULT_DISPLAY
            if (!appContainer.isMainActivityResumed()) {
                MainActivity.bringHomeToPrimaryDisplay(
                    context = this,
                    primaryDisplayId = primaryId,
                    fromSecondaryHome = true
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        applyImmersiveLandscapeSystemBars(window)
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        markInstanceAlive()
        handleIncomingSecondaryHomeIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveLandscapeSystemBars(window)
        } else {
            cancelAllInputHolds()
        }
    }

    override fun onStart() {
        super.onStart()
        markInstanceAlive()
    }

    override fun onResume() {
        super.onResume()
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        markInstanceAlive()
        markInstanceResumed(true)
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        viewModel.refreshSystemPermissions()
        applyImmersiveLandscapeSystemBars(window)
        apply60HzDisplayMode(this)
    }

    override fun onPause() {
        super.onPause()
        markInstanceResumed(false)
        cancelAllInputHolds()
    }

    override fun onStop() {
        super.onStop()
        cancelAllInputHolds()
        if (!isChangingConfigurations) {
            // Keep secondaryActivityAlive = true while stopped underneath a foreground app on
            // Display 1 so its task can be brought smoothly back to the front on Home press;
            // alive state clears strictly on finish() or onDestroy().
            markInstanceResumed(false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelAllInputHolds()
        if (!isChangingConfigurations) {
            markInstanceResumed(false)
            markInstanceNotAliveIfCurrent()
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Bottom companion is strictly touch-driven; do not switch Primary Top screen out of controller mode.
        if (ev.actionMasked == MotionEvent.ACTION_DOWN ||
            ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
            ev.actionMasked == MotionEvent.ACTION_UP
        ) {
            UserInteractionThrottle.markUserActivity()
        }
        return super.dispatchTouchEvent(ev)
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        LiveControllerInputBus.onKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) {
            heldKeyCodes.remove(event.keyCode)
        } else if (event.action == KeyEvent.ACTION_DOWN) {
            heldKeyCodes.add(event.keyCode)
            UserInteractionThrottle.markNavigationBurst()
        }
        if (confirmHoldKeyCode == event.keyCode && event.action == KeyEvent.ACTION_UP) {
            val wasTriggered = confirmHoldTriggeredPicker
            cancelConfirmHold()
            consumedKeyCodes.remove(event.keyCode)
            if (!wasTriggered) {
                clearFocusAndKeyboard?.invoke()
                val handled = dispatchSecondaryAction(GamepadAction.CONFIRM)
                if (handled) {
                    performControllerFeedback(GamepadAction.CONFIRM)
                }
            }
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_X && event.action == KeyEvent.ACTION_UP) {
            consumedKeyCodes.remove(event.keyCode)
            if (favoriteHoldTracker.isHolding()) {
                favoriteHoldJob?.cancel()
                favoriteHoldJob = null
                when (favoriteHoldTracker.onUp(SystemClock.uptimeMillis())) {
                    FavoriteHoldReleaseOutcome.SHORT_PRESS_VIEW_SWITCH -> {
                        viewModel.cancelFavoriteHoldOverlay()
                        clearFocusAndKeyboard?.invoke()
                        val handled = dispatchSecondaryAction(GamepadAction.FAVORITE)
                        if (handled) {
                            performControllerFeedback(GamepadAction.FAVORITE)
                        }
                    }
                    FavoriteHoldReleaseOutcome.CANCELLED_DURING_COUNTDOWN -> {
                        viewModel.cancelFavoriteHoldOverlay()
                    }
                    FavoriteHoldReleaseOutcome.COMPLETED_ALREADY,
                    FavoriteHoldReleaseOutcome.NONE -> Unit
                }
                return true
            }
        }
        if (event.action == KeyEvent.ACTION_UP) {
            analogRepeater.onDigitalTriggerUp(event.keyCode)
            if (keyHoldTracker.release(event.keyCode)) {
                keyHoldJob?.cancel()
                keyHoldJob = null
            }
            if (consumedKeyCodes.remove(event.keyCode)) {
                return true
            }
        }
        if (event.action == KeyEvent.ACTION_DOWN && handleKeyEvent(event)) {
            consumedKeyCodes.add(event.keyCode)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleKeyEvent(event: KeyEvent): Boolean {
        val state = viewModel.uiState.value
        val settings = state.settings
        if (!state.isHydrated) {
            return isAlwaysConsumedHostControllerKey(event)
        }
        if (state.coordinator.activeTextEditId != null) {
            val action = GamepadKeyMapper.mapKeyEvent(
                event = event,
                swapConfirmBack = settings.swapConfirmBackButtons
            )
            if (event.keyCode == KeyEvent.KEYCODE_BUTTON_X &&
                event.repeatCount == 0 &&
                PasswordVisibilityRegistry.toggleFocusedIfPresent()
            ) {
                performControllerFeedback(GamepadAction.FAVORITE)
                return true
            }
            if (action == GamepadAction.BACK ||
                event.keyCode == KeyEvent.KEYCODE_BACK ||
                event.keyCode == KeyEvent.KEYCODE_ESCAPE
            ) {
                clearFocusAndKeyboard?.invoke()
                viewModel.endTextEdit()
                performControllerFeedback(GamepadAction.BACK)
                return true
            }
            if (action == GamepadAction.SEARCH && event.repeatCount == 0 &&
                state.coordinator.activeTextEditId == "emulator_picker_search"
            ) {
                clearFocusAndKeyboard?.invoke()
                viewModel.endTextEdit()
                return true
            }
            val secondaryOwnsTextEdit = shouldSecondaryOwnTextEdit(
                activeTextEditId = state.coordinator.activeTextEditId,
                appDrawerOnPrimaryTop = state.coordinator.appDrawerOnPrimaryTop
            )
            if (secondaryOwnsTextEdit &&
                event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
                (action == GamepadAction.CONFIRM ||
                 event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER)
            ) {
                return false
            }
            if (isAlwaysConsumedHostControllerKey(event)) {
                return true
            }
            return false
        }
        val isImeVisible = ViewCompat.getRootWindowInsets(window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
        if (isImeVisible && (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE)) {
            clearFocusAndKeyboard?.invoke()
            return true
        }
        if (GamepadKeyMapper.isControllerSwitchKey(event)) {
            viewModel.onControllerInput()
        }
        if (favoriteHoldTracker.isHolding() && event.keyCode != KeyEvent.KEYCODE_BUTTON_X) {
            cancelFavoriteHold()
        }
        if (confirmHoldKeyCode != null && event.keyCode != confirmHoldKeyCode) {
            cancelConfirmHold()
        }
        if (isWelcomeWizardDevSkipChord(state, event, heldKeyCodes)) {
            cancelAllInputHolds()
            clearFocusAndKeyboard?.invoke()
            viewModel.devSkipSetupWizardToHome()
            performControllerFeedback(GamepadAction.CONFIRM)
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_X) {
            if (event.repeatCount == 0 && PasswordVisibilityRegistry.toggleFocusedIfPresent()) {
                performControllerFeedback(GamepadAction.FAVORITE)
                return true
            }
            val targetGame = viewModel.canHoldXToToggleFavorite(state)
            if (targetGame != null) {
                if (event.repeatCount == 0 && favoriteHoldTracker.onDown(
                        nowMs = SystemClock.uptimeMillis(),
                        gameId = targetGame.id,
                        gameTitle = targetGame.title,
                        isFavoriting = !targetGame.isFavorite
                    )
                ) {
                    favoriteHoldJob?.cancel()
                    favoriteHoldJob = lifecycleScope.launch {
                        while (favoriteHoldTracker.isHolding()) {
                            val now = SystemClock.uptimeMillis()
                            val currentTarget = viewModel.canHoldXToToggleFavorite()
                            if (currentTarget == null || currentTarget.id != targetGame.id) {
                                cancelFavoriteHold()
                                break
                            }
                            if (favoriteHoldTracker.pollCompleted(now)) {
                                viewModel.completeFavoriteHold(
                                    gameId = targetGame.id,
                                    gameTitle = targetGame.title,
                                    targetIsFavorite = favoriteHoldTracker.isFavoriting()
                                )
                                performControllerFeedback(GamepadAction.CONFIRM)
                                break
                            } else if (favoriteHoldTracker.isInCountdown(now)) {
                                viewModel.updateFavoriteHoldProgress(
                                    gameId = targetGame.id,
                                    gameTitle = targetGame.title,
                                    isFavoriting = favoriteHoldTracker.isFavoriting(),
                                    progress = favoriteHoldTracker.countdownProgress(now)
                                )
                            }
                            delay(24L)
                        }
                    }
                }
                return true
            }
        }
        analogRepeater.setDeadzone(settings.analogDeadzone)
        if (analogRepeater.shouldSuppressSyntheticJoystickKey(event, nowMs = SystemClock.uptimeMillis())) {
            return true
        }
        val action = GamepadKeyMapper.mapKeyEvent(
            event = event,
            swapConfirmBack = settings.swapConfirmBackButtons
        ) ?: return false
        if (!shouldHostConsumeGamepadAction(event, action, state)) return false
        if (event.repeatCount > 0) {
            // Suppress slow Android OS key repeat; progressive keyHoldJob owns repeatable holds.
            return true
        }
        if ((action == GamepadAction.PREV_SECTION || action == GamepadAction.NEXT_SECTION) &&
            !analogRepeater.shouldAcceptDigitalTrigger(
                action = action,
                keyCode = event.keyCode,
                repeatCount = event.repeatCount,
                nowMs = SystemClock.uptimeMillis()
            )
        ) {
            return true
        }
        if (action == GamepadAction.CONFIRM) {
            val holdGame = canHoldConfirmToPickEmulator(state)
            if (holdGame != null) {
                confirmHoldKeyCode = event.keyCode
                confirmHoldTriggeredPicker = false
                confirmHoldJob?.cancel()
                confirmHoldJob = lifecycleScope.launch {
                    delay(CONFIRM_HOLD_EMULATOR_PICKER_MS)
                    val latestGame = canHoldConfirmToPickEmulator(viewModel.uiState.value)
                    if (isActive && confirmHoldKeyCode == event.keyCode && latestGame?.id == holdGame.id) {
                        confirmHoldTriggeredPicker = true
                        clearFocusAndKeyboard?.invoke()
                        viewModel.openEmulatorPickerForGame(holdGame.id)
                        performControllerFeedback(GamepadAction.CONFIRM)
                    }
                }
                return true
            }
        }
        if (action != GamepadAction.CONFIRM) {
            clearFocusAndKeyboard?.invoke()
        }
        val handled = dispatchSecondaryAction(action)
        if (handled) {
            performControllerFeedback(action)
        }
        if (action.allowsKeyRepeat) {
            startKeyHoldRepeat(event.keyCode, action)
        }
        return shouldSecondaryConsumeControllerKey(
            isAlwaysConsumedControllerKey = isAlwaysConsumedHostControllerKey(event),
            handled = handled
        )
    }

    private fun dispatchSecondaryAction(action: GamepadAction): Boolean {
        // Controller navigation is strictly locked to the Primary Top screen.
        return viewModel.handleGamepadAction(action, currentGridColumns())
    }

    private fun startKeyHoldRepeat(keyCode: Int, action: GamepadAction) {
        if (!keyHoldTracker.startHold(keyCode, action)) return
        keyHoldJob?.cancel()
        keyHoldJob = lifecycleScope.launch {
            while (isActive && keyHoldTracker.currentKeyCode() == keyCode) {
                val nextDelay = keyHoldTracker.nextRepeatDelayMs(keyCode) ?: break
                delay(nextDelay)
                if (!isActive || viewModel.uiState.value.coordinator.activeTextEditId != null) {
                    keyHoldTracker.cancel()
                    break
                }
                val repeatAction = keyHoldTracker.advanceRepeat(keyCode) ?: break
                UserInteractionThrottle.markNavigationBurst()
                clearFocusAndKeyboard?.invoke()
                if (dispatchSecondaryAction(repeatAction)) {
                    performControllerFeedback(repeatAction)
                }
            }
        }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        LiveControllerInputBus.onMotionEvent(event)
        val state = viewModel.uiState.value
        if (!state.isHydrated) {
            cancelAnalogHold()
            return false
        }
        if (state.coordinator.activeTextEditId != null) {
            cancelAnalogHold()
            return false
        }
        val settings = state.settings
        analogRepeater.setDeadzone(settings.analogDeadzone)
        val isJoystickMove = analogRepeater.isJoystickMoveEvent(event)
        val action = analogRepeater.onMotionEvent(event, nowMs = SystemClock.uptimeMillis())
        if (analogRepeater.isStickDeflected()) {
            cancelKeyHold()
            cancelConfirmHold()
        }
        if (analogRepeater.activeDirectionAction() != null) {
            startAnalogHoldPolling()
        } else {
            analogHoldJob?.cancel()
            analogHoldJob = null
        }
        if (action != null) {
            UserInteractionThrottle.markNavigationBurst()
            viewModel.onControllerInput()
            if (shouldConsumeAnalogDirection()) {
                clearFocusAndKeyboard?.invoke()
                if (dispatchSecondaryAction(action)) {
                    performControllerFeedback(action)
                    return true
                }
            }
        }
        if (isJoystickMove && shouldConsumeAnalogDirection()) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun startAnalogHoldPolling() {
        if (analogHoldJob?.isActive == true) return
        analogHoldJob = lifecycleScope.launch {
            while (isActive && analogRepeater.activeDirectionAction() != null) {
                delay(16L)
                if (!isActive || viewModel.uiState.value.coordinator.activeTextEditId != null) break
                val heldAction = analogRepeater.pollHeldAction(nowMs = SystemClock.uptimeMillis())
                if (heldAction != null && shouldConsumeAnalogDirection()) {
                    UserInteractionThrottle.markNavigationBurst()
                    viewModel.onControllerInput()
                    clearFocusAndKeyboard?.invoke()
                    if (dispatchSecondaryAction(heldAction)) {
                        performControllerFeedback(heldAction)
                    }
                }
            }
        }
    }

    private fun cancelKeyHold() {
        keyHoldJob?.cancel()
        keyHoldJob = null
        keyHoldTracker.cancel()
    }

    private fun cancelAnalogHold() {
        analogHoldJob?.cancel()
        analogHoldJob = null
        analogRepeater.resetDirectionHold()
    }

    private fun cancelAllInputHolds() {
        heldKeyCodes.clear()
        cancelKeyHold()
        cancelAnalogHold()
        cancelFavoriteHold()
        cancelConfirmHold()
    }

    private fun cancelConfirmHold() {
        confirmHoldJob?.cancel()
        confirmHoldJob = null
        confirmHoldKeyCode = null
        confirmHoldTriggeredPicker = false
    }

    private fun cancelFavoriteHold() {
        favoriteHoldJob?.cancel()
        favoriteHoldJob = null
        if (favoriteHoldTracker.isHolding()) {
            favoriteHoldTracker.cancel()
            viewModel.cancelFavoriteHoldOverlay()
        }
    }

    private fun performControllerFeedback(action: GamepadAction) {
        val settings = viewModel.uiState.value.settings
        ControllerFeedback.dispatch(
            view = window?.decorView,
            action = action,
            hapticsEnabled = settings.hapticFeedbackEnabled,
            audioTickEnabled = settings.uiSoundVolume > 0.005f,
            hapticStrength = settings.hapticVibrationStrength
        )
    }

    private fun shouldConsumeAnalogDirection(): Boolean {
        val state = viewModel.uiState.value
        return (state.coordinator.isAppDrawerOpen && state.coordinator.appDrawerControllerFocused) ||
            state.coordinator.activeSession == null ||
            state.coordinator.secondarySuppressedForSession
    }

    private fun currentGridColumns(): Int {
        val state = viewModel.uiState.value
        val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
            state.coordinator.openedConsoleId == null
        val onRommLevel1 = state.coordinator.activeSection == FrontendSection.ROMM_SERVER &&
            state.rommState.openedPlatformId == null &&
            state.rommState.searchQuery.isBlank()
        return when {
            onRommLevel1 -> 3
            onConsoleLevel1 -> 4
            else -> 1
        }
    }

    private fun requestDefaultHomeRoleOrSettings() {
        val roleIntent = appContainer.systemPermissionsManager.createHomeRoleRequestIntent()
        if (roleIntent != null) {
            launchExternalActivityResult(
                launcher = requestHomeRoleLauncher,
                input = roleIntent,
                onFailureFallback = {
                    launchExternalSystemScreen { ctx, displayId ->
                        appContainer.systemPermissionsManager.openSystemHomeSettings(ctx, displayId)
                    }
                }
            )
        } else {
            launchExternalSystemScreen { ctx, displayId ->
                appContainer.systemPermissionsManager.openSystemHomeSettings(ctx, displayId)
            }
        }
    }

    private fun requestNotificationsFromPermissionsScreen() {
        val alreadyGranted = appContainer.systemPermissionsManager.isNotificationsGranted()
        if (!alreadyGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val runtimeGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!runtimeGranted) {
                openNotificationSettingsOnDenied = true
                launchExternalActivityResult(
                    launcher = requestNotificationsLauncher,
                    input = Manifest.permission.POST_NOTIFICATIONS,
                    onFailureFallback = {
                        openNotificationSettingsOnDenied = false
                        launchExternalSystemScreen { ctx, displayId ->
                            appContainer.systemPermissionsManager.openNotificationSettings(ctx, displayId)
                        }
                    }
                )
                return
            }
        }
        launchExternalSystemScreen { ctx, displayId ->
            appContainer.systemPermissionsManager.openNotificationSettings(ctx, displayId)
        }
    }

    companion object {
        private val nextInstanceToken = AtomicLong(0L)

        @Volatile
        private var activeInstanceToken: Long = 0L

        @Volatile
        private var activeSecondaryTaskId: Int = -1

        const val EXTRA_TARGET_DISPLAY_ID = "com.infinityfe.app.extra.TARGET_DISPLAY_ID"
        const val EXTRA_HOST_DISPLAY_ID = "com.infinityfe.app.extra.HOST_DISPLAY_ID"
        const val EXTRA_FROM_PRIMARY_RESTORE = "com.infinityfe.app.extra.FROM_PRIMARY_RESTORE"

        fun launchOnDisplay(
            context: Context,
            displayId: Int,
            hostDisplayId: Int = Display.DEFAULT_DISPLAY,
            @Suppress("UNUSED_PARAMETER") preferSecondaryHomeAlias: Boolean = false,
            diagnostics: DiagnosticsLogStore? = null
        ): Boolean {
            return try {
                val explicitIntent = Intent(context, SecondaryDisplayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    putExtra(EXTRA_TARGET_DISPLAY_ID, displayId)
                    putExtra(EXTRA_HOST_DISPLAY_ID, hostDisplayId)
                    putExtra(EXTRA_FROM_PRIMARY_RESTORE, true)
                }
                val am = context.getSystemService(ActivityManager::class.java)
                val allowed = runCatching {
                    am?.isActivityStartAllowedOnDisplay(context, displayId, explicitIntent) ?: true
                }.getOrDefault(true)
                if (!allowed) {
                    diagnostics?.warn(
                        category = LogCategory.SYSTEM,
                        tag = "DualScreen",
                        message = "ActivityManager reported display $displayId may restrict activity launches (attempting anyway)"
                    )
                }
                val options = ActivityOptions.makeBasic()
                    .setLaunchDisplayId(displayId)
                    .toBundle()
                val existingTaskId = activeSecondaryTaskId
                if (existingTaskId > 0) {
                    runCatching {
                        am?.moveTaskToFront(existingTaskId, ActivityManager.MOVE_TASK_NO_USER_ACTION, options)
                    }
                }
                context.startActivity(explicitIntent, options)
                diagnostics?.info(
                    category = LogCategory.SYSTEM,
                    tag = "DualScreen",
                    message = "Launched SecondaryDisplayActivity on display $displayId (host=$hostDisplayId, taskId=$existingTaskId)"
                )
                true
            } catch (t: Throwable) {
                diagnostics?.error(
                    category = LogCategory.SYSTEM,
                    tag = "DualScreen",
                    message = "Failed to launch SecondaryDisplayActivity on display $displayId: ${t.message ?: t.javaClass.simpleName}"
                )
                false
            }
        }
    }
}

/**
 * Zero-UI `SECONDARY_HOME` relay activity registered under the exact `.SecondaryHomeLauncherAlias`
 * component name so Android's secondary-display Home dispatcher always resolves and brings
 * [SecondaryDisplayActivity] to the front of Display 1 while leaving Display 0 (Top screen) right
 * where it was.
 */
class SecondaryHomeLauncherAlias : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        relaySecondaryHomeAndFinish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        relaySecondaryHomeAndFinish()
    }

    private fun relaySecondaryHomeAndFinish() {
        val container = (application as? InfinityApplication)?.container
        if (container != null) {
            container.displayTopologyManager.refresh()
            val topology = container.displayTopologyManager.topology.value
            val currentDisp = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display?.displayId else null
            }.getOrNull()
            val targetDisplayId = topology.secondaryDisplay?.id
                ?: currentDisp?.takeIf { it != Display.DEFAULT_DISPLAY && it != Display.INVALID_DISPLAY }
            val primaryDisplayId = topology.primaryDisplay?.id ?: Display.DEFAULT_DISPLAY
            container.dualScreenCoordinator.onHomeRestoreCompanionOnly()
            if (targetDisplayId != null && targetDisplayId != Display.INVALID_DISPLAY) {
                SecondaryDisplayActivity.launchOnDisplay(
                    context = this,
                    displayId = targetDisplayId,
                    hostDisplayId = primaryDisplayId,
                    diagnostics = container.diagnosticsLogStore
                )
            }
            if (!container.isMainActivityResumed()) {
                MainActivity.bringHomeToPrimaryDisplay(
                    context = this,
                    primaryDisplayId = primaryDisplayId,
                    fromSecondaryHome = true,
                    useHomeCategory = container.homeLauncherManager.isDefaultHomeLauncher()
                )
            }
        }
        finish()
    }
}
