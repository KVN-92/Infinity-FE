package com.infinityfe.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.provider.Settings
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalDeviceTelemetryMonitor
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.display.applyImmersiveLandscapeSystemBars
import com.infinityfe.app.display.applySystemBars
import com.infinityfe.app.display.isHomeOrSecondaryHomeIntent
import com.infinityfe.app.display.isWithinExternalLaunchGrace
import com.infinityfe.app.display.apply60HzDisplayMode
import com.infinityfe.app.display.launchDisplayActivityOptionsCompat
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.display.shouldAutoLaunchSecondaryDisplay
import com.infinityfe.app.display.shouldClearSecondaryExternalOpenOnMainResume
import com.infinityfe.app.display.shouldRelocateMainToPrimaryDisplay
import com.infinityfe.app.display.shouldRestoreSecondaryOnPrimaryForeground
import com.infinityfe.app.display.shouldSkipSecondaryRestoreOnMainResume
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.BottomRoleContent
import com.infinityfe.app.ui.components.PasswordVisibilityRegistry
import com.infinityfe.app.ui.components.hideAndroidSoftKeyboard
import com.infinityfe.app.ui.FavoriteHoldHeartHostOverlay
import com.infinityfe.app.ui.GameDetailHostModal
import com.infinityfe.app.ui.InfinityPowerOverlaysHost
import com.infinityfe.app.ui.LaunchFallbackHostModal
import com.infinityfe.app.ui.PageOptionsHostOverlay
import com.infinityfe.app.ui.SingleScreenRootHost
import com.infinityfe.app.ui.TopRoleContent
import com.infinityfe.app.ui.VerticalTestHost
import com.infinityfe.app.ui.input.AnalogStickRepeater
import com.infinityfe.app.ui.input.ControllerFavoriteHoldTracker
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.FavoriteHoldReleaseOutcome
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.GamepadKeyMapper
import com.infinityfe.app.ui.input.KeyHoldRepeatTracker
import com.infinityfe.app.ui.input.SharedTriggerDebounceGate
import com.infinityfe.app.ui.screens.SetupWizardScreen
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as InfinityApplication).container

    private val viewModel: InfinityViewModel by viewModels {
        InfinityViewModel.Factory(appContainer)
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
    private var hostDisplayIdState by mutableIntStateOf(Display.DEFAULT_DISPLAY)
    private var isMainResumed by mutableStateOf(false)
    private var resumeNonce by mutableIntStateOf(0)
    private var homeIntentNonce by mutableIntStateOf(0)
    private var primaryFocusRequestNonce by mutableIntStateOf(0)
    private var suppressResumeSecondaryRestoreUntilElapsedMs: Long = 0L
    private var userLeftMain = false
    private var isLaunchingInternalExternalIntent = false
    private var pendingExternalReturnToSkipBounce = false
    private var verticalTestTopBounds: RectF? = null
    private var verticalTestBottomBounds: RectF? = null
    private var verticalTestControllerBounds: RectF? = null
    private var swallowingDeadSpaceTouch = false

    private fun currentDisplayId(): Int = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.displayId
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.displayId
        }
    }.getOrNull() ?: Display.DEFAULT_DISPLAY

    private fun launchExternalSystemScreen(launch: (Context, Int) -> Boolean) {
        isLaunchingInternalExternalIntent = true
        pendingExternalReturnToSkipBounce = true
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(true)
        val launched = runCatching {
            launch(this, currentDisplayId())
        }.getOrDefault(false)
        if (!launched) {
            isLaunchingInternalExternalIntent = false
            pendingExternalReturnToSkipBounce = false
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        }
    }

    private fun <I> launchExternalActivityResult(
        launcher: ActivityResultLauncher<I>,
        input: I,
        onFailureFallback: (() -> Unit)? = null
    ) {
        isLaunchingInternalExternalIntent = true
        pendingExternalReturnToSkipBounce = true
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(true)
        val launched = runCatching {
            launcher.launch(input, launchDisplayActivityOptionsCompat(currentDisplayId()))
            true
        }.getOrDefault(false)
        if (!launched) {
            isLaunchingInternalExternalIntent = false
            pendingExternalReturnToSkipBounce = false
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
            onFailureFallback?.invoke()
        }
    }

    private val pickRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setRomRootAndScan(null, uri.toString())
        }
    }

    private val pickSecondaryRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setSecondaryRomRootAndScan(null, uri.toString())
        }
    }

    private val pickMediaRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setMediaRoot(null, uri.toString())
        }
    }

    private val pickPlatformFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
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
        isLaunchingInternalExternalIntent = false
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
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    private val exportDiagnosticsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportDiagnosticsLogToUri(uri)
        }
    }

    private val pickCustomMusicFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.setCustomMusicFolderFromTreeUri(uri)
        }
    }

    private val exportSaveVaultLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportSaveVaultZipToUri(uri)
        }
    }

    private val restoreSaveVaultLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.restoreSaveVaultZipFromUri(uri)
        }
    }

    private val pickSaveVaultFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            persistSafUriPermission(contentResolver, uri)
            viewModel.addSaveVaultFolderFromTreeUri(uri)
        }
    }

    private val exportKidsStatsExcelLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        if (uri != null) {
            viewModel.exportKidsStatsExcelToUri(uri)
        }
    }

    private var hasRequestedNotificationPermission = false
    private var openNotificationSettingsOnDenied = false

    private val requestNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        isLaunchingInternalExternalIntent = false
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
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        viewModel.refreshSystemPermissions()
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
        applyImmersiveLandscapeSystemBars(window)
        apply60HzDisplayMode(this)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hostDisplayIdState = currentDisplayId()
        if (isHomeIntent(intent)) {
            if (!relocateToPrimaryDisplayIfMisplaced()) {
                appContainer.displayTopologyManager.refresh()
                viewModel.onHomeButtonPressed()
                homeIntentNonce++
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.uiState.value.coordinator.activeTextEditId != null) {
                    val insets = ViewCompat.getRootWindowInsets(window.decorView)
                    val isImeVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
                    clearFocusAndKeyboard?.invoke()
                    if (!isImeVisible) {
                        viewModel.endTextEdit()
                    }
                } else {
                    viewModel.handleGamepadAction(GamepadAction.BACK, currentGridColumns())
                }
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

            LaunchedEffect(uiState.activeActivityCount, uiState.settings.onboardingComplete) {
                if (uiState.settings.onboardingComplete &&
                    uiState.activeActivityCount > 0 &&
                    !hasRequestedNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        hasRequestedNotificationPermission = true
                        launchExternalActivityResult(
                            requestNotificationsLauncher,
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    }
                }
            }

            DisposableEffect(focusManager, keyboardController) {
                clearFocusAndKeyboard = {
                    keyboardController?.hide()
                    hideAndroidSoftKeyboard(window.decorView)
                }
                onDispose {
                    clearFocusAndKeyboard = null
                }
            }

            LaunchedEffect(uiState.isHydrated) {
                if (!uiState.isHydrated) return@LaunchedEffect
                if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                }
            }

            var consecutiveLaunchAttempts by remember { mutableIntStateOf(0) }
            var lastRestoredSignal by remember { mutableStateOf<String?>(null) }
            var lastHandledReopenNonce by remember { mutableIntStateOf(coord.reopenSecondaryNonce) }
            var lastSecondaryLaunchElapsedMs by remember { mutableLongStateOf(0L) }
            LaunchedEffect(
                resumeNonce,
                homeIntentNonce,
                coord.reopenSecondaryNonce,
                uiState.isDualScreenActive,
                coord.secondaryActivityResumed
            ) {
                if (coord.secondaryActivityResumed ||
                    resumeNonce > 0 ||
                    homeIntentNonce > 0 ||
                    coord.reopenSecondaryNonce > 0 ||
                    uiState.isDualScreenActive
                ) {
                    consecutiveLaunchAttempts = 0
                }
            }

            val hostDisplayId = hostDisplayIdState
            val targetSecondary = resolveTargetSecondaryDisplay(uiState.topology, hostDisplayId)

            // Unified race-free secondary display restoration on Resume, Home intent, Display wake, or Reopen request.
            // Intentionally excludes screenModeTransitionTarget from keys so clearing the transition target after
            // toggling Dual-Screen never cancels an in-flight Display 1 launch or verification retry loop.
            LaunchedEffect(
                isMainResumed,
                resumeNonce,
                homeIntentNonce,
                uiState.isHydrated,
                uiState.isDualScreenActive,
                uiState.settings.screenMode,
                targetSecondary?.id,
                targetSecondary?.isOn,
                coord.secondarySuppressedForSession,
                coord.userDismissedSecondary,
                coord.secondaryExternalActivityOpen,
                coord.secondaryHiddenForBackground,
                coord.secondaryActivityAlive,
                coord.secondaryActivityResumed,
                coord.reopenSecondaryNonce
            ) {
                if (coord.screenModeTransitionTarget == ScreenMode.FORCE_SINGLE) return@LaunchedEffect
                val isExplicitReopen = coord.reopenSecondaryNonce != lastHandledReopenNonce
                if (isExplicitReopen) {
                    appContainer.displayTopologyManager.refresh()
                }
                val target = resolveTargetSecondaryDisplay(
                    appContainer.displayTopologyManager.topology.value,
                    hostDisplayId
                ) ?: targetSecondary ?: return@LaunchedEffect
                val nowElapsedMs = SystemClock.elapsedRealtime()
                val preferHomeAlias = uiState.systemPermissions.defaultHomeLauncher ||
                    appContainer.homeLauncherManager.isDefaultHomeLauncher()
                val restoreSignal = "$resumeNonce:$homeIntentNonce:${coord.reopenSecondaryNonce}:${uiState.isDualScreenActive}:${target.id}:${target.isOn}"
                val isNewForegroundSignal = restoreSignal != lastRestoredSignal
                val explicitDualReopenReady = isExplicitReopen &&
                    isMainResumed &&
                    uiState.isHydrated &&
                    (uiState.isDualScreenActive || uiState.settings.screenMode == ScreenMode.AUTO_DUAL) &&
                    target.isOn &&
                    !coord.secondaryActivityResumed
                val canRestoreToFront = explicitDualReopenReady || (
                    isNewForegroundSignal && shouldRestoreSecondaryOnPrimaryForeground(
                        isHostResumed = isMainResumed,
                        isHydrated = uiState.isHydrated,
                        isDualScreenActive = uiState.isDualScreenActive,
                        targetDisplay = target,
                        coord = coord,
                        nowElapsedMs = nowElapsedMs
                    )
                )
                val shouldAutoLaunchMissing = shouldAutoLaunchSecondaryDisplay(
                    isHostResumed = isMainResumed,
                    isHydrated = uiState.isHydrated,
                    isDualScreenActive = uiState.isDualScreenActive,
                    targetDisplay = target,
                    coord = coord,
                    nowElapsedMs = nowElapsedMs
                ) && consecutiveLaunchAttempts < 4

                if (canRestoreToFront) {
                    if (!explicitDualReopenReady &&
                        com.infinityfe.app.display.shouldThrottleSecondaryAutoLaunch(nowElapsedMs, lastSecondaryLaunchElapsedMs, 600L)
                    ) {
                        delay(600L)
                    }
                    val readyState = viewModel.uiState.value
                    if (!readyState.isDualScreenActive && readyState.settings.screenMode != ScreenMode.AUTO_DUAL) {
                        return@LaunchedEffect
                    }
                    if (readyState.coordinator.screenModeTransitionTarget == ScreenMode.FORCE_SINGLE) {
                        return@LaunchedEffect
                    }
                    lastRestoredSignal = restoreSignal
                    lastHandledReopenNonce = coord.reopenSecondaryNonce
                    lastSecondaryLaunchElapsedMs = SystemClock.elapsedRealtime()
                    SecondaryDisplayActivity.launchOnDisplay(
                        context = this@MainActivity,
                        displayId = target.id,
                        hostDisplayId = hostDisplayId,
                        preferSecondaryHomeAlias = preferHomeAlias,
                        diagnostics = appContainer.diagnosticsLogStore
                    )
                    // Calm verification retries if WindowManager had not yet promoted Display 1
                    val verifyDelaysMs = listOf(550L, 1300L, 2600L)
                    for (waitMs in verifyDelaysMs) {
                        delay(waitMs)
                        val latestState = viewModel.uiState.value
                        val latestCoord = latestState.coordinator
                        val latestElapsed = SystemClock.elapsedRealtime()
                        if ((!latestState.isDualScreenActive && latestState.settings.screenMode != ScreenMode.AUTO_DUAL) ||
                            latestCoord.secondaryActivityResumed ||
                            latestCoord.screenModeTransitionTarget == ScreenMode.FORCE_SINGLE
                        ) {
                            break
                        }
                        if (isMainResumed &&
                            latestCoord.activeSession == null &&
                            !isWithinExternalLaunchGrace(latestCoord, latestElapsed)
                        ) {
                            lastSecondaryLaunchElapsedMs = latestElapsed
                            SecondaryDisplayActivity.launchOnDisplay(
                                context = this@MainActivity,
                                displayId = target.id,
                                hostDisplayId = hostDisplayId,
                                preferSecondaryHomeAlias = preferHomeAlias,
                                diagnostics = appContainer.diagnosticsLogStore
                            )
                        } else {
                            break
                        }
                    }
                } else if (shouldAutoLaunchMissing) {
                    val cooldownWaitMs = if (com.infinityfe.app.display.shouldThrottleSecondaryAutoLaunch(nowElapsedMs, lastSecondaryLaunchElapsedMs, 1_200L)) {
                        (1_200L - (nowElapsedMs - lastSecondaryLaunchElapsedMs)).coerceAtLeast(350L)
                    } else 0L
                    val retryWaitMs = maxOf(
                        cooldownWaitMs,
                        when (consecutiveLaunchAttempts) {
                            0 -> 250L
                            1 -> 1_200L
                            2 -> 2_400L
                            else -> 4_000L
                        }
                    )
                    delay(retryWaitMs)
                    val latestState = viewModel.uiState.value
                    val latestCoord = latestState.coordinator
                    val latestElapsed = SystemClock.elapsedRealtime()
                    if (isMainResumed &&
                        latestState.isDualScreenActive &&
                        latestCoord.screenModeTransitionTarget != ScreenMode.FORCE_SINGLE &&
                        latestCoord.activeSession == null &&
                        !isWithinExternalLaunchGrace(latestCoord, latestElapsed) &&
                        !latestCoord.secondaryActivityAlive
                    ) {
                        lastRestoredSignal = restoreSignal
                        consecutiveLaunchAttempts++
                        lastSecondaryLaunchElapsedMs = latestElapsed
                        SecondaryDisplayActivity.launchOnDisplay(
                            context = this@MainActivity,
                            displayId = target.id,
                            hostDisplayId = hostDisplayId,
                            preferSecondaryHomeAlias = preferHomeAlias,
                            diagnostics = appContainer.diagnosticsLogStore
                        )
                    }
                }
            }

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
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(InfinityColors.OledBlack)
                    ) {
                        val isPortrait = maxHeight > maxWidth
                        LaunchedEffect(isPortrait) {
                            viewModel.setPortraitTestMode(isPortrait)
                            applySystemBars(window = window, immersiveHide = true)
                        }

                        val primaryRootFocusRequester = remember { FocusRequester() }
                        var primaryHasFocus by remember { mutableStateOf(false) }
                        LaunchedEffect(
                            uiState.isDualScreenActive,
                            uiState.settings.screenMode,
                            primaryFocusRequestNonce
                        ) {
                            delay(245L)
                            window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                            window?.decorView?.requestFocus()
                            if (!primaryHasFocus) {
                                runCatching { primaryRootFocusRequester.requestFocus() }
                            }
                            delay(32L)
                            window?.decorView?.requestFocus()
                            if (!primaryHasFocus) {
                                runCatching { primaryRootFocusRequester.requestFocus() }
                            }
                        }

                        val topWindowBrightness = uiState.coordinator.quickTopBrightnessOverride
                            ?: uiState.coordinator.quickBrightnessOverride
                        LaunchedEffect(topWindowBrightness) {
                            val lp = window.attributes
                            val target = topWindowBrightness?.coerceIn(0.01f, 1.0f)
                                ?: android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            if (lp.screenBrightness != target) {
                                lp.screenBrightness = target
                                window.attributes = lp
                            }
                        }

                        Box(
                            modifier = (if (isPortrait) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .fillMaxSize()
                                    .systemBarsPadding()
                            })
                                .focusRequester(primaryRootFocusRequester)
                                .onFocusChanged { primaryHasFocus = it.hasFocus }
                                .focusable()
                        ) {
                            when {
                                isPortrait -> {
                                    VerticalTestHost(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        callbacks = callbacks,
                                        onDispatchVirtualKeyEvent = { keyEvent -> dispatchKeyEvent(keyEvent) },
                                        onDispatchVirtualMotionEvent = { motionEvent -> dispatchGenericMotionEvent(motionEvent) },
                                        onViewportBoundsChanged = { top, bottom, controller ->
                                            verticalTestTopBounds = top
                                            verticalTestBottomBounds = bottom
                                            verticalTestControllerBounds = controller
                                            if (top == null && bottom == null && controller == null) {
                                                swallowingDeadSpaceTouch = false
                                            }
                                        }
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { clip = false }
                                    ) {
                                        when {
                                            uiState.isHydrated &&
                                                !uiState.settings.onboardingComplete &&
                                                uiState.coordinator.emulatorPickerTarget == null -> {
                                                SetupWizardScreen(
                                                    uiState = uiState,
                                                    viewModel = viewModel,
                                                    callbacks = callbacks,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            uiState.isDualScreenActive -> TopRoleContent(uiState, viewModel, callbacks)
                                            else -> SingleScreenRootHost(uiState, viewModel, callbacks)
                                        }
                                    }
                                }
                            }

                            if (!isPortrait) {
                                GameDetailHostModal(uiState, viewModel, callbacks)
                                com.infinityfe.app.ui.GameSwitchConfirmHostModal(uiState, viewModel)
                                LaunchFallbackHostModal(uiState, viewModel)
                                PageOptionsHostOverlay(uiState, viewModel)
                                FavoriteHoldHeartHostOverlay(uiState)
                                InfinityPowerOverlaysHost(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    callbacks = callbacks,
                                    isSecondaryCompanionOnly = false
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBars(window = window, immersiveHide = true)
        } else {
            cancelAllInputHolds()
        }
    }

    private fun isHomeIntent(intent: Intent?): Boolean {
        return isHomeOrSecondaryHomeIntent(intent?.action, intent?.categories)
    }

    private fun relocateToPrimaryDisplayIfMisplaced(): Boolean {
        appContainer.displayTopologyManager.refresh()
        val topology = appContainer.displayTopologyManager.topology.value
        val primaryId = topology.primaryDisplay?.id ?: Display.DEFAULT_DISPLAY
        val secondaryId = topology.secondaryDisplay?.id
        val actualId = currentDisplayId()
        if (shouldRelocateMainToPrimaryDisplay(topology.hasDualDisplays, actualId, primaryId, secondaryId) &&
            viewModel.uiState.value.settings.screenMode == ScreenMode.AUTO_DUAL
        ) {
            val isDefaultHome = appContainer.homeLauncherManager.isDefaultHomeLauncher()
            bringHomeToPrimaryDisplay(
                context = this,
                primaryDisplayId = primaryId,
                fromSecondaryHome = false,
                useHomeCategory = isDefaultHome
            )
            SecondaryDisplayActivity.launchOnDisplay(
                context = this,
                displayId = secondaryId!!,
                hostDisplayId = primaryId,
                preferSecondaryHomeAlias = isDefaultHome,
                diagnostics = appContainer.diagnosticsLogStore
            )
            return true
        }
        return false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        hostDisplayIdState = currentDisplayId()
        if (intent.getBooleanExtra(EXTRA_FROM_SECONDARY_HOME, false)) {
            userLeftMain = false
            isLaunchingInternalExternalIntent = false
            pendingExternalReturnToSkipBounce = false
            if (appContainer.isSecondaryActivityResumed()) {
                suppressResumeSecondaryRestoreUntilElapsedMs = SystemClock.elapsedRealtime() + 1000L
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            window?.decorView?.requestFocus()
            viewModel.onControllerInput()
            primaryFocusRequestNonce++
            return
        }
        if (intent.getBooleanExtra(EXTRA_FOCUS_PRIMARY_DISPLAY, false)) {
            suppressResumeSecondaryRestoreUntilElapsedMs = SystemClock.elapsedRealtime() + 1000L
            userLeftMain = false
            isLaunchingInternalExternalIntent = false
            pendingExternalReturnToSkipBounce = false
            window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            window?.decorView?.requestFocus()
            viewModel.onControllerInput()
            primaryFocusRequestNonce++
            return
        }
        if (isHomeIntent(intent)) {
            if (relocateToPrimaryDisplayIfMisplaced()) return
            clearFocusAndKeyboard?.invoke()
            suppressResumeSecondaryRestoreUntilElapsedMs = 0L
            userLeftMain = false
            isLaunchingInternalExternalIntent = false
            pendingExternalReturnToSkipBounce = false
            appContainer.displayTopologyManager.refresh()
            viewModel.onHomeButtonPressed()
            viewModel.onControllerInput()
            val latestState = viewModel.uiState.value
            val secondaryTarget = appContainer.displayTopologyManager.topology.value.secondaryDisplay
            if (latestState.isDualScreenActive &&
                latestState.coordinator.activeSession == null &&
                secondaryTarget != null
            ) {
                SecondaryDisplayActivity.launchOnDisplay(
                    context = this,
                    displayId = secondaryTarget.id,
                    hostDisplayId = currentDisplayId(),
                    preferSecondaryHomeAlias = false,
                    diagnostics = appContainer.diagnosticsLogStore
                )
            }
            resumeNonce++
            homeIntentNonce++
            primaryFocusRequestNonce++
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        userLeftMain = true
    }

    override fun onResume() {
        super.onResume()
        apply60HzDisplayMode(this)
        hostDisplayIdState = currentDisplayId()
        userLeftMain = false
        val returningFromInternalExternalIntent =
            isLaunchingInternalExternalIntent || pendingExternalReturnToSkipBounce
        isLaunchingInternalExternalIntent = false
        pendingExternalReturnToSkipBounce = false
        val coordBeforeResume = appContainer.dualScreenCoordinator.state.value
        appContainer.displayTopologyManager.refresh()
        val currentSession = coordBeforeResume.activeSession
        if (currentSession != null) {
            val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
                .let { if (it > 0L) it else System.currentTimeMillis() }
            val elapsedSinceLaunch = (nowElapsed - currentSession.startedElapsedMs).coerceAtLeast(0L)
            if (elapsedSinceLaunch < 2000L) {
                appContainer.diagnosticsLogStore.warn(
                    category = LogCategory.LAUNCH,
                    tag = "RapidReturn",
                    message = "Returned from ${currentSession.emulatorName} (${currentSession.title}) after ${elapsedSinceLaunch}ms",
                    details = "gameId=${currentSession.gameId}, platform=${currentSession.platformId}"
                )
            }
        }
        appContainer.dualScreenCoordinator.clearExternalLaunchGrace()
        appContainer.dualScreenCoordinator.setSecondaryHiddenForBackground(false)
        appContainer.dualScreenCoordinator.markUserDismissedSecondary(false)
        if (shouldClearSecondaryExternalOpenOnMainResume(
                wasMainLaunchingExternalIntent = returningFromInternalExternalIntent,
                secondaryActivityAlive = coordBeforeResume.secondaryActivityAlive
            )
        ) {
            appContainer.dualScreenCoordinator.setSecondaryExternalActivityOpen(false)
        }
        isMainResumed = true
        val nowElapsedForRestore = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
        val suppressRestore = suppressResumeSecondaryRestoreUntilElapsedMs > 0L &&
            nowElapsedForRestore in 1L..suppressResumeSecondaryRestoreUntilElapsedMs
        suppressResumeSecondaryRestoreUntilElapsedMs = 0L
        if (!shouldSkipSecondaryRestoreOnMainResume(
                returningFromInternalExternalIntent = returningFromInternalExternalIntent,
                secondaryExternalActivityOpen = coordBeforeResume.secondaryExternalActivityOpen,
                secondaryActivityAlive = coordBeforeResume.secondaryActivityAlive,
                suppressRestore = suppressRestore
            )
        ) {
            resumeNonce++
        }
        primaryFocusRequestNonce++
        viewModel.refreshSystemPermissions()
        viewModel.endActiveSession()
        viewModel.onHostResumedCheckRetroArchSwitchBounce()
        lifecycleScope.launch {
            appContainer.refreshInstalledPackagesAndApps()
        }
    }

    override fun onPause() {
        super.onPause()
        isMainResumed = false
        cancelAllInputHolds()
    }

    override fun onStop() {
        super.onStop()
        cancelAllInputHolds()
        if (!isChangingConfigurations &&
            userLeftMain &&
            !isLaunchingInternalExternalIntent &&
            !appContainer.homeLauncherManager.isDefaultHomeLauncher()
        ) {
            val coord = appContainer.dualScreenCoordinator.state.value
            if (coord.activeSession == null && !coord.secondaryExternalActivityOpen) {
                appContainer.dualScreenCoordinator.setSecondaryHiddenForBackground(true)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelAllInputHolds()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val state = viewModel.uiState.value
        if (state.isVerticalTestActive) {
            val hasUpperModal = state.detailGame != null ||
                state.coordinator.gameSwitchPrompt != null ||
                state.coordinator.launchFallback != null ||
                state.coordinator.preLaunchPrompt != null ||
                state.coordinator.pinModalRequest != null ||
                state.coordinator.isAmoledBlackoutActive ||
                state.childPlaytimeStatus?.isLockedOut == true ||
                state.coordinator.activeOverlayModalKey != null ||
                state.coordinator.activePageOptionsMenu != null
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    swallowingDeadSpaceTouch = false
                    if (!hasUpperModal) {
                        val top = verticalTestTopBounds
                        val bottom = verticalTestBottomBounds
                        val controller = verticalTestControllerBounds
                        if (top != null && bottom != null && controller != null) {
                            val x = ev.x
                            val y = ev.y
                            val insideAllowedZone = top.contains(x, y) ||
                                bottom.contains(x, y) ||
                                controller.contains(x, y)
                            if (!insideAllowedZone) {
                                swallowingDeadSpaceTouch = true
                                return true
                            }
                        }
                    }
                }
                MotionEvent.ACTION_MOVE,
                MotionEvent.ACTION_POINTER_DOWN,
                MotionEvent.ACTION_POINTER_UP -> {
                    if (swallowingDeadSpaceTouch) return true
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    if (swallowingDeadSpaceTouch) {
                        swallowingDeadSpaceTouch = false
                        return true
                    }
                }
            }
            // In Vertical Screen Testing Mode, touch-mode transitions are sensed strictly inside
            // the primary simulated display container (never dead space or the virtual controller).
            if (ev.actionMasked == MotionEvent.ACTION_DOWN ||
                ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
                ev.actionMasked == MotionEvent.ACTION_UP
            ) {
                UserInteractionThrottle.markUserActivity()
            }
            return super.dispatchTouchEvent(ev)
        }
        if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            UserInteractionThrottle.markUserActivity()
            viewModel.onTouchInput()
        } else if (ev.actionMasked == MotionEvent.ACTION_UP) {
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
                val handled = viewModel.handleGamepadAction(GamepadAction.CONFIRM, currentGridColumns())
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
                        val handled = viewModel.handleGamepadAction(GamepadAction.FAVORITE, currentGridColumns())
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
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
                (action == GamepadAction.CONFIRM ||
                 event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER)
            ) {
                return false
            }
            if (KeyEvent.isGamepadButton(event.keyCode)) {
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
        val handled = viewModel.handleGamepadAction(action, currentGridColumns())
        if (handled) {
            performControllerFeedback(action)
        }
        if (action.allowsKeyRepeat) {
            startKeyHoldRepeat(event.keyCode, action)
        }
        return handled || (isAlwaysConsumedHostControllerKey(event) && action != GamepadAction.CONFIRM)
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
                if (viewModel.handleGamepadAction(repeatAction, currentGridColumns())) {
                    performControllerFeedback(repeatAction)
                }
            }
        }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        LiveControllerInputBus.onMotionEvent(event)
        val state = viewModel.uiState.value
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
                if (viewModel.handleGamepadAction(action, currentGridColumns())) {
                    performControllerFeedback(action)
                    return true
                }
            }
        }
        if (isJoystickMove && shouldConsumeAnalogDirection()) {
            // Always consume joystick/gamepad ACTION_MOVE so Android ViewRootImpl.SyntheticJoystickHandler
            // never injects synthetic KEYCODE_DPAD_* keys that race with AnalogStickRepeater.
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
                    if (viewModel.handleGamepadAction(heldAction, currentGridColumns())) {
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

    private fun shouldConsumeAnalogDirection(): Boolean = true

    private fun currentGridColumns(): Int {
        val state = viewModel.uiState.value
        val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
            state.coordinator.openedConsoleId == null
        val onRommLevel1 = state.coordinator.activeSection == FrontendSection.ROMM_SERVER &&
            state.rommState.openedPlatformId == null &&
            state.rommState.searchQuery.isBlank()
        val isSimulatedDual = state.isVerticalTestActive
        return when {
            onRommLevel1 -> if (isSimulatedDual) 2 else 3
            isSimulatedDual -> if (onConsoleLevel1) 2 else 3
            state.isDualScreenActive -> if (onConsoleLevel1) 4 else 1
            else -> if (onConsoleLevel1) 3 else 4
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
        const val EXTRA_FOCUS_PRIMARY_DISPLAY = "com.infinityfe.app.extra.FOCUS_PRIMARY_DISPLAY"
        const val EXTRA_FROM_SECONDARY_HOME = "com.infinityfe.app.extra.FROM_SECONDARY_HOME"

        fun bringHomeToPrimaryDisplay(
            context: Context,
            primaryDisplayId: Int = Display.DEFAULT_DISPLAY,
            fromSecondaryHome: Boolean = false,
            useHomeCategory: Boolean = true
        ) {
            val targetDisplay = if (primaryDisplayId != Display.INVALID_DISPLAY) {
                primaryDisplayId
            } else {
                Display.DEFAULT_DISPLAY
            }
            val options = ActivityOptions.makeBasic()
                .setLaunchDisplayId(targetDisplay)
                .toBundle()
            fun buildIntent(homeCategory: Boolean): Intent {
                return Intent(context, MainActivity::class.java).apply {
                    if (homeCategory) {
                        action = Intent.ACTION_MAIN
                        addCategory(Intent.CATEGORY_HOME)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    putExtra(EXTRA_FOCUS_PRIMARY_DISPLAY, !fromSecondaryHome)
                    putExtra(EXTRA_FROM_SECONDARY_HOME, fromSecondaryHome)
                }
            }
            val started = if (useHomeCategory) {
                runCatching {
                    context.startActivity(buildIntent(homeCategory = true), options)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (!started) {
                runCatching {
                    context.startActivity(buildIntent(homeCategory = false), options)
                }
            }
        }

        fun transferFocusToPrimaryDisplay(
            context: Context,
            hostDisplayId: Int = Display.DEFAULT_DISPLAY
        ) {
            runCatching {
                val intent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    putExtra(EXTRA_FOCUS_PRIMARY_DISPLAY, true)
                }
                val options = ActivityOptions.makeBasic()
                    .setLaunchDisplayId(
                        if (hostDisplayId != Display.INVALID_DISPLAY) hostDisplayId else Display.DEFAULT_DISPLAY
                    )
                    .toBundle()
                context.startActivity(intent, options)
            }
        }
    }
}
