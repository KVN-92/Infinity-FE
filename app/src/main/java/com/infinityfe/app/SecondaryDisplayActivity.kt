package com.infinityfe.app

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.applyImmersiveLandscapeSystemBars
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.BottomRoleContent
import com.infinityfe.app.ui.GameDetailHostModal
import com.infinityfe.app.ui.LaunchFallbackHostModal
import com.infinityfe.app.ui.TopRoleContent
import com.infinityfe.app.ui.input.AnalogStickRepeater
import com.infinityfe.app.ui.input.GamepadAction
import com.infinityfe.app.ui.input.GamepadKeyMapper
import com.infinityfe.app.ui.screens.InGameCompanionScreen
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityTheme
import com.infinityfe.app.ui.theme.ProvideThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.InfinityViewModel

class SecondaryDisplayActivity : ComponentActivity() {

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

    private val pickRomRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            persistUriPermission(uri)
            viewModel.setRomRootAndScan(null, uri.toString())
        }
    }

    private val pickMediaRootLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            persistUriPermission(uri)
            viewModel.setMediaRoot(null, uri.toString())
        }
    }

    private val pickPlatformFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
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
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    private val exportDiagnosticsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDiagnosticsLogToUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        applyImmersiveLandscapeSystemBars(window)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val state = viewModel.uiState.value
                val inCompanion = state.coordinator.activeSession != null && !state.coordinator.secondarySuppressedForSession
                if (inCompanion) {
                    viewModel.handleCompanionGamepadAction(GamepadAction.BACK)
                } else {
                    viewModel.handleGamepadAction(GamepadAction.BACK, currentGridColumns())
                }
            }
        })

        val callbacks = ActivityCallbacks(
            onPickRomRootTree = { pickRomRootLauncher.launch(null) },
            onPickMediaRootTree = { pickMediaRootLauncher.launch(null) },
            onPickPlatformFolder = { platformId ->
                pendingPlatformFolderTarget = platformId
                pickPlatformFolderLauncher.launch(null)
            },
            onPickCustomArtwork = { gameId, kind ->
                pendingArtworkTarget = gameId to kind
                pickCustomArtworkLauncher.launch(arrayOf("image/*"))
            },
            onRequestAllFilesAccess = { requestAllFilesPermission() },
            onExportBackup = { exportBackupLauncher.launch("infinity-fe-backup.json") },
            onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            onExportDiagnosticsLog = { exportDiagnosticsLauncher.launch("infinity-fe-diagnostics.txt") }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val coord = uiState.coordinator
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            DisposableEffect(focusManager, keyboardController) {
                clearFocusAndKeyboard = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
                onDispose {
                    clearFocusAndKeyboard = null
                }
            }

            // Close cleanly if secondary display disconnects or user disables dual-screen mode
            LaunchedEffect(uiState.isDualScreenActive, uiState.topology.secondaryDisplay?.id) {
                if (!uiState.isDualScreenActive || uiState.topology.secondaryDisplay == null) {
                    finish()
                }
            }

            // Yield bottom display automatically when a dual-screen emulator (NDS/3DS/Wii U) is active
            LaunchedEffect(coord.secondarySuppressedForSession) {
                if (coord.secondarySuppressedForSession) {
                    moveTaskToBack(true)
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
                        val activeSession = coord.activeSession
                        if (activeSession != null && !coord.secondarySuppressedForSession) {
                            InGameCompanionScreen(
                                session = activeSession,
                                telemetry = uiState.telemetry,
                                isBlackout = coord.isCompanionBlackout,
                                inputMode = coord.inputMode,
                                buttonGlyphStyle = uiState.settings.buttonGlyphStyle,
                                onToggleBlackout = viewModel::toggleCompanionBlackout,
                                onSaveNotes = viewModel::updateNotes,
                                onEndSession = viewModel::endActiveSession,
                                onTogglePause = viewModel::toggleActiveSessionPaused,
                                onHeartbeat = viewModel::recordActiveSessionHeartbeat
                            )
                        } else {
                            if (uiState.settings.isScreenSwapped) {
                                TopRoleContent(uiState, viewModel, callbacks)
                            } else {
                                BottomRoleContent(uiState, viewModel, callbacks)
                            }
                        }

                        GameDetailHostModal(uiState, viewModel, callbacks)
                        LaunchFallbackHostModal(uiState, viewModel)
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

    override fun onStart() {
        super.onStart()
        appContainer.dualScreenCoordinator.setSecondaryAlive(true)
    }

    override fun onStop() {
        super.onStop()
        appContainer.dualScreenCoordinator.setSecondaryAlive(false)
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
        if (GamepadKeyMapper.isControllerSwitchKey(event)) {
            viewModel.onControllerInput()
        }
        val settings = viewModel.uiState.value.settings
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
        val state = viewModel.uiState.value
        val inCompanion = state.coordinator.activeSession != null && !state.coordinator.secondarySuppressedForSession
        val handled = if (inCompanion) {
            viewModel.handleCompanionGamepadAction(action)
        } else {
            viewModel.handleGamepadAction(action, currentGridColumns())
        }
        if (handled && settings.hapticFeedbackEnabled) {
            performControllerHaptic(action)
        }
        return handled || isAlwaysConsumedControllerKey(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val settings = viewModel.uiState.value.settings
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
        val inFocusModal = state.detailGame != null || state.coordinator.launchFallback != null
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

    private fun shouldConsumeAnalogDirection(): Boolean {
        val state = viewModel.uiState.value
        return state.coordinator.activeSession == null || state.coordinator.secondarySuppressedForSession
    }

    private fun currentGridColumns(): Int {
        val state = viewModel.uiState.value
        val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
            state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
            state.coordinator.openedConsoleId == null
        val onRommLevel1 = state.coordinator.activeSection == FrontendSection.ROMM_SERVER &&
            state.rommState.openedPlatformId == null &&
            state.rommState.searchQuery.isBlank()
        return when {
            onRommLevel1 -> 2
            onConsoleLevel1 -> 2
            state.settings.deckCompactListMode -> 1
            else -> 3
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

    companion object {
        fun launchOnDisplay(context: Context, displayId: Int): Boolean {
            return try {
                val intent = Intent(context, SecondaryDisplayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                }
                val options = ActivityOptions.makeBasic()
                    .setLaunchDisplayId(displayId)
                    .toBundle()
                context.startActivity(intent, options)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
