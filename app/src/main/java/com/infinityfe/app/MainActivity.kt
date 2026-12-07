package com.infinityfe.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Display
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.applyImmersiveLandscapeSystemBars
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.display.shouldAutoLaunchSecondaryDisplay
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.BottomRoleContent
import com.infinityfe.app.ui.GameDetailHostModal
import com.infinityfe.app.ui.LaunchFallbackHostModal
import com.infinityfe.app.ui.PageOptionsHostOverlay
import com.infinityfe.app.ui.SplitPreviewHost
import com.infinityfe.app.ui.SingleScreenRootHost
import com.infinityfe.app.ui.TopRoleContent
import com.infinityfe.app.ui.input.AnalogStickRepeater
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.GamepadKeyMapper
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityTheme
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as InfinityApplication).container

    private val viewModel: InfinityViewModel by viewModels {
        InfinityViewModel.Factory(appContainer)
    }

    private val analogRepeater = AnalogStickRepeater()
    private val consumedKeyCodes = mutableSetOf<Int>()
    private var clearFocusAndKeyboard: (() -> Unit)? = null
    private var pendingPlatformFolderTarget: String? = null
    private var pendingArtworkTarget: Pair<Long, String>? = null
    private var isMainResumed by mutableStateOf(false)
    private var resumeNonce by mutableIntStateOf(0)
    private var homeIntentNonce by mutableIntStateOf(0)
    private var userLeftMain = false
    private var isLaunchingInternalExternalIntent = false

    private fun currentDisplayId(): Int = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.displayId
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay?.displayId
        }
    }.getOrNull() ?: Display.DEFAULT_DISPLAY

    private val pickRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        if (uri != null) {
            persistUriPermission(uri)
            viewModel.setRomRootAndScan(null, uri.toString())
        }
    }

    private val pickMediaRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        if (uri != null) {
            persistUriPermission(uri)
            viewModel.setMediaRoot(null, uri.toString())
        }
    }

    private val pickPlatformFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        val platformId = pendingPlatformFolderTarget
        pendingPlatformFolderTarget = null
        if (uri != null && platformId != null) {
            persistUriPermission(uri)
            viewModel.setPlatformCustomFolder(platformId, null, uri.toString())
        }
    }

    private val pickCustomArtworkLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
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
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    private val exportDiagnosticsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        isLaunchingInternalExternalIntent = false
        if (uri != null) {
            viewModel.exportDiagnosticsLogToUri(uri)
        }
    }

    private var hasRequestedNotificationPermission = false

    private val requestNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isLaunchingInternalExternalIntent = false }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        applyImmersiveLandscapeSystemBars(window)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.uiState.value.coordinator.activeTextEditId != null) {
                    clearFocusAndKeyboard?.invoke()
                    viewModel.endTextEdit()
                } else {
                    viewModel.handleGamepadAction(GamepadAction.BACK, currentGridColumns())
                }
            }
        })

        val callbacks = ActivityCallbacks(
            onPickRomRootTree = {
                isLaunchingInternalExternalIntent = true
                pickRomRootLauncher.launch(null)
            },
            onPickMediaRootTree = {
                isLaunchingInternalExternalIntent = true
                pickMediaRootLauncher.launch(null)
            },
            onPickPlatformFolder = { platformId ->
                pendingPlatformFolderTarget = platformId
                isLaunchingInternalExternalIntent = true
                pickPlatformFolderLauncher.launch(null)
            },
            onPickCustomArtwork = { gameId, kind ->
                pendingArtworkTarget = gameId to kind
                isLaunchingInternalExternalIntent = true
                pickCustomArtworkLauncher.launch(arrayOf("image/*"))
            },
            onRequestAllFilesAccess = {
                isLaunchingInternalExternalIntent = true
                requestAllFilesPermission()
            },
            onExportBackup = {
                isLaunchingInternalExternalIntent = true
                exportBackupLauncher.launch("infinity-fe-backup.json")
            },
            onImportBackup = {
                isLaunchingInternalExternalIntent = true
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onExportDiagnosticsLog = {
                isLaunchingInternalExternalIntent = true
                exportDiagnosticsLauncher.launch("infinity-fe-diagnostics.txt")
            }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val coord = uiState.coordinator
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(uiState.activeActivityCount) {
                if (uiState.activeActivityCount > 0 &&
                    !hasRequestedNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        hasRequestedNotificationPermission = true
                        isLaunchingInternalExternalIntent = true
                        requestNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            DisposableEffect(focusManager, keyboardController) {
                clearFocusAndKeyboard = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
                onDispose {
                    clearFocusAndKeyboard = null
                }
            }

            LaunchedEffect(isMainResumed, uiState.isDualScreenActive) {
                if (isMainResumed && uiState.isDualScreenActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            var consecutiveLaunchAttempts by remember { mutableIntStateOf(0) }
            LaunchedEffect(resumeNonce, coord.reopenSecondaryNonce, coord.secondaryActivityAlive) {
                if (coord.secondaryActivityAlive || resumeNonce > 0 || coord.reopenSecondaryNonce > 0) {
                    consecutiveLaunchAttempts = 0
                }
            }

            val hostDisplayId = currentDisplayId()
            val targetSecondary = resolveTargetSecondaryDisplay(uiState.topology, hostDisplayId)

            // Re-assert SecondaryDisplayActivity after Home button intent when acting as Default Launcher
            LaunchedEffect(homeIntentNonce) {
                if (homeIntentNonce > 0 &&
                    isMainResumed &&
                    uiState.isHydrated &&
                    uiState.isDualScreenActive &&
                    targetSecondary != null &&
                    targetSecondary.isOn &&
                    !coord.secondarySuppressedForSession
                ) {
                    SecondaryDisplayActivity.launchOnDisplay(
                        context = this@MainActivity,
                        displayId = targetSecondary.id,
                        hostDisplayId = hostDisplayId,
                        diagnostics = appContainer.diagnosticsLogStore
                    )
                    delay(200L)
                    if (isMainResumed && !appContainer.dualScreenCoordinator.state.value.secondaryActivityAlive) {
                        SecondaryDisplayActivity.launchOnDisplay(
                            context = this@MainActivity,
                            displayId = targetSecondary.id,
                            hostDisplayId = hostDisplayId,
                            diagnostics = appContainer.diagnosticsLogStore
                        )
                    }
                    delay(250L)
                    if (isMainResumed && !appContainer.dualScreenCoordinator.state.value.secondaryActivityAlive) {
                        SecondaryDisplayActivity.launchOnDisplay(
                            context = this@MainActivity,
                            displayId = targetSecondary.id,
                            hostDisplayId = hostDisplayId,
                            diagnostics = appContainer.diagnosticsLogStore
                        )
                    }
                }
            }

            // Manage SecondaryDisplayActivity launch safely without stealing focus when user dismissed it or external picker is active
            LaunchedEffect(
                isMainResumed,
                resumeNonce,
                uiState.isHydrated,
                uiState.isDualScreenActive,
                targetSecondary?.id,
                targetSecondary?.isOn,
                coord.secondarySuppressedForSession,
                coord.userDismissedSecondary,
                coord.secondaryExternalActivityOpen,
                coord.secondaryHiddenForBackground,
                coord.secondaryActivityAlive,
                coord.reopenSecondaryNonce,
                coord.activeSession?.gameId
            ) {
                if (shouldAutoLaunchSecondaryDisplay(
                        isHostResumed = isMainResumed,
                        isHydrated = uiState.isHydrated,
                        isDualScreenActive = uiState.isDualScreenActive,
                        targetDisplay = targetSecondary,
                        coord = coord
                    ) && targetSecondary != null && consecutiveLaunchAttempts < 3
                ) {
                    if (consecutiveLaunchAttempts > 0) {
                        delay(350L)
                    }
                    if (isMainResumed && !appContainer.dualScreenCoordinator.state.value.secondaryActivityAlive) {
                        consecutiveLaunchAttempts++
                        SecondaryDisplayActivity.launchOnDisplay(
                            context = this@MainActivity,
                            displayId = targetSecondary.id,
                            hostDisplayId = hostDisplayId,
                            diagnostics = appContainer.diagnosticsLogStore
                        )
                    }
                }
            }

            InfinityTheme(accentColorArgb = coord.dynamicAccentColorArgb) {
                ProvideThorDisplayMetrics {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(InfinityColors.OledBlack)
                            .systemBarsPadding()
                    ) {
                        when {
                            uiState.settings.screenMode == ScreenMode.SPLIT_PREVIEW -> {
                                SplitPreviewHost(uiState, viewModel, callbacks)
                            }
                            uiState.isDualScreenActive -> {
                                if (uiState.settings.isScreenSwapped) {
                                    BottomRoleContent(uiState, viewModel, callbacks)
                                } else {
                                    TopRoleContent(uiState, viewModel, callbacks)
                                }
                            }
                            else -> {
                                SingleScreenRootHost(uiState, viewModel, callbacks)
                            }
                        }

                        GameDetailHostModal(uiState, viewModel, callbacks)
                        LaunchFallbackHostModal(uiState, viewModel)
                        PageOptionsHostOverlay(uiState, viewModel)
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveLandscapeSystemBars(window)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val isHomeIntent = intent.action == Intent.ACTION_MAIN &&
            (intent.hasCategory(Intent.CATEGORY_HOME) ||
                intent.categories?.contains(Intent.CATEGORY_HOME) == true)
        if (isHomeIntent) {
            userLeftMain = false
            isLaunchingInternalExternalIntent = false
            viewModel.onHomeButtonPressed()
            resumeNonce++
            homeIntentNonce++
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        userLeftMain = true
    }

    override fun onResume() {
        super.onResume()
        userLeftMain = false
        isLaunchingInternalExternalIntent = false
        appContainer.dualScreenCoordinator.setSecondaryHiddenForBackground(false)
        isMainResumed = true
        resumeNonce++
        appContainer.displayTopologyManager.refresh()
        viewModel.endActiveSession()
        lifecycleScope.launch {
            appContainer.refreshInstalledPackagesAndApps()
        }
    }

    override fun onPause() {
        super.onPause()
        isMainResumed = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && userLeftMain && !isLaunchingInternalExternalIntent) {
            val coord = appContainer.dualScreenCoordinator.state.value
            if (coord.activeSession == null && !coord.secondaryExternalActivityOpen) {
                appContainer.dualScreenCoordinator.setSecondaryHiddenForBackground(true)
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            viewModel.onTouchInput()
        }
        return super.dispatchTouchEvent(ev)
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP && consumedKeyCodes.remove(event.keyCode)) {
            return true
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
            if (action == GamepadAction.BACK) {
                clearFocusAndKeyboard?.invoke()
                viewModel.endTextEdit()
                return true
            }
            if (KeyEvent.isGamepadButton(event.keyCode)) {
                return true
            }
            return false
        }
        if (GamepadKeyMapper.isControllerSwitchKey(event)) {
            viewModel.onControllerInput()
        }
        analogRepeater.setDeadzone(settings.analogDeadzone)
        val action = GamepadKeyMapper.mapKeyEvent(
            event = event,
            swapConfirmBack = settings.swapConfirmBackButtons
        ) ?: return false
        if (!shouldConsumeGamepadAction(event, action)) return false
        if (event.repeatCount > 0 && !action.allowsKeyRepeat) return true
        if ((action == GamepadAction.PREV_SECTION || action == GamepadAction.NEXT_SECTION) &&
            !analogRepeater.shouldAcceptDigitalTrigger(action)
        ) {
            return true
        }
        if (action != GamepadAction.CONFIRM) {
            clearFocusAndKeyboard?.invoke()
        }
        val handled = viewModel.handleGamepadAction(action, currentGridColumns())
        if (handled && settings.hapticFeedbackEnabled) {
            performControllerHaptic(action)
        }
        return handled || isAlwaysConsumedControllerKey(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val state = viewModel.uiState.value
        if (state.coordinator.activeTextEditId != null) {
            return false
        }
        val settings = state.settings
        analogRepeater.setDeadzone(settings.analogDeadzone)
        val action = analogRepeater.onMotionEvent(event)
        if (action != null) {
            viewModel.onControllerInput()
            if (shouldConsumeAnalogDirection()) {
                clearFocusAndKeyboard?.invoke()
                if (viewModel.handleGamepadAction(action, currentGridColumns())) {
                    if (settings.hapticFeedbackEnabled) {
                        performControllerHaptic(action)
                    }
                    return true
                }
            }
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun performControllerHaptic(action: GamepadAction) {
        val constant = when (action) {
            GamepadAction.CONFIRM,
            GamepadAction.BACK,
            GamepadAction.FAVORITE,
            GamepadAction.DETAILS -> android.view.HapticFeedbackConstants.CONTEXT_CLICK
            else -> android.view.HapticFeedbackConstants.CLOCK_TICK
        }
        window?.decorView?.performHapticFeedback(constant)
    }

    private fun shouldConsumeGamepadAction(event: KeyEvent, action: GamepadAction): Boolean {
        if (KeyEvent.isGamepadButton(event.keyCode)) return true
        if (GamepadKeyMapper.isControllerSwitchKey(event)) return true
        val state = viewModel.uiState.value
        val inFocusModal = state.detailGame != null ||
            state.coordinator.launchFallback != null ||
            state.coordinator.activeOverlayModalKey != null ||
            state.coordinator.activePageOptionsMenu != null ||
            (state.coordinator.isAppDrawerOpen && state.coordinator.appDrawerControllerFocused)
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER && action == GamepadAction.CONFIRM) {
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_ENTER &&
            action == GamepadAction.CONFIRM &&
            (inFocusModal || state.coordinator.inputMode == com.infinityfe.app.display.InputMode.CONTROLLER)
        ) {
            return true
        }
        return inFocusModal && action == GamepadAction.CONFIRM
    }

    private fun isAlwaysConsumedControllerKey(event: KeyEvent): Boolean {
        if (KeyEvent.isGamepadButton(event.keyCode)) return true
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER -> true
            else -> false
        }
    }

    private fun shouldConsumeAnalogDirection(): Boolean = true

    private fun currentGridColumns(): Int {
        val state = viewModel.uiState.value
        val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
            state.coordinator.openedConsoleId == null
        val onRommLevel1 = state.coordinator.activeSection == FrontendSection.ROMM_SERVER &&
            state.rommState.openedPlatformId == null &&
            state.rommState.searchQuery.isBlank()
        return when {
            onRommLevel1 -> if (state.settings.screenMode == ScreenMode.SPLIT_PREVIEW) 2 else 3
            state.settings.screenMode == ScreenMode.SPLIT_PREVIEW -> if (onConsoleLevel1) 2 else 3
            state.isDualScreenActive -> if (onConsoleLevel1) 4 else 1
            else -> if (onConsoleLevel1) 3 else 4
        }
    }

    private fun persistUriPermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { startActivity(intent) }.onFailure {
                val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { startActivity(fallback) }
            }
        }
    }
}
