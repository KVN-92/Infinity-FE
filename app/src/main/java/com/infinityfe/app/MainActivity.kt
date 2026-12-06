package com.infinityfe.app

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
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.LocalLibraryViewMode
import com.infinityfe.app.display.applyImmersiveLandscapeSystemBars
import com.infinityfe.app.ui.ActivityCallbacks
import com.infinityfe.app.ui.BottomRoleContent
import com.infinityfe.app.ui.GameDetailHostModal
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
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as InfinityApplication).container

    private val viewModel: InfinityViewModel by viewModels {
        InfinityViewModel.Factory(appContainer)
    }

    private val analogRepeater = AnalogStickRepeater()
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

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK)
        )
        super.onCreate(savedInstanceState)
        applyImmersiveLandscapeSystemBars(window)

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
            onRequestAllFilesAccess = { requestAllFilesPermission() }
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val coord = uiState.coordinator

            // Manage SecondaryDisplayActivity launch safely without stealing focus when user dismissed it
            LaunchedEffect(
                uiState.isDualScreenActive,
                uiState.topology.secondaryDisplay?.id,
                coord.secondarySuppressedForSession,
                coord.userDismissedSecondary,
                coord.reopenSecondaryNonce,
                coord.activeSession?.gameId
            ) {
                val secDisplay = uiState.topology.secondaryDisplay
                if (uiState.isDualScreenActive &&
                    secDisplay != null &&
                    !coord.secondarySuppressedForSession &&
                    !coord.userDismissedSecondary &&
                    !coord.secondaryActivityAlive
                ) {
                    SecondaryDisplayActivity.launchOnDisplay(this@MainActivity, secDisplay.id)
                }
            }

            InfinityTheme(accentColorArgb = coord.dynamicAccentColorArgb) {
                ProvideThorDisplayMetrics {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(InfinityColors.OledBlack)
                            .systemBarsPadding()
                            .onPreviewKeyEvent { handleKeyEvent(it.nativeKeyEvent) }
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

    override fun onResume() {
        super.onResume()
        appContainer.displayTopologyManager.refresh()
        viewModel.endActiveSession()
        lifecycleScope.launch {
            appContainer.refreshInstalledPackagesAndApps()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            viewModel.onTouchInput()
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (handleKeyEvent(event)) return true
        return super.onKeyDown(keyCode, event)
    }

    private fun handleKeyEvent(event: KeyEvent): Boolean {
        if (GamepadKeyMapper.isControllerSwitchKey(event)) {
            viewModel.onControllerInput()
        }
        val action = GamepadKeyMapper.mapKeyEvent(event)
        if (action != null && shouldConsumeGamepadAction(event, action)) {
            if (viewModel.handleGamepadAction(action, currentGridColumns())) {
                return true
            }
        }
        return false
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val action = analogRepeater.onMotionEvent(event)
        if (action != null) {
            viewModel.onControllerInput()
            if (shouldConsumeAnalogDirection()) {
                if (viewModel.handleGamepadAction(action, currentGridColumns())) {
                    return true
                }
            }
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun shouldConsumeGamepadAction(event: KeyEvent, action: GamepadAction): Boolean {
        if (KeyEvent.isGamepadButton(event.keyCode)) return true
        if (GamepadKeyMapper.isControllerSwitchKey(event)) return true
        val state = viewModel.uiState.value
        return state.detailGame != null && action == GamepadAction.CONFIRM
    }

    private fun shouldConsumeAnalogDirection(): Boolean = true

    private fun currentGridColumns(): Int {
        val state = viewModel.uiState.value
        val onConsoleLevel1 = state.coordinator.activeSection == FrontendSection.LOCAL_LIBRARY &&
            state.coordinator.localLibraryViewMode == LocalLibraryViewMode.CONSOLES &&
            state.coordinator.openedConsoleId == null
        val onRommLevel1 = state.coordinator.activeSection == FrontendSection.ROMM_SERVER &&
            state.rommState.openedPlatformId == null &&
            state.rommState.searchQuery.isBlank()
        return when {
            onRommLevel1 -> if (state.settings.screenMode == ScreenMode.SPLIT_PREVIEW) 2 else 3
            state.settings.screenMode == ScreenMode.SPLIT_PREVIEW -> if (onConsoleLevel1) 2 else 3
            state.isDualScreenActive && state.settings.dualScreenPreset.name == "LIBRARY_TOP_DETAILS_BOTTOM" -> if (onConsoleLevel1) 4 else 5
            state.isDualScreenActive -> if (onConsoleLevel1) 2 else if (state.settings.deckCompactListMode) 1 else 3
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
