package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.WizardTransitionPhase
import com.infinityfe.app.ui.input.GamepadAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal suspend fun InfinityViewModel.ensureInfinityDirectoryTreeInternal() {
    withContext(Dispatchers.IO) {
        runCatching {
            val base = File(Environment.getExternalStorageDirectory(), "Infinity FE")
            if (!base.exists()) base.mkdirs()
            InfinityViewModel.INFINITY_SUBFOLDERS.forEach { folder ->
                val sub = File(base, folder)
                if (!sub.exists()) sub.mkdirs()
            }
        }
        val current = settingsRepo.settingsFlow.first()
        if (current.romRootPath.isNullOrBlank() && current.romRootTreeUri.isNullOrBlank()) {
            settingsRepo.setRomRoot(InfinityViewModel.DEFAULT_ROM_ROOT_PATH, null)
        }
        if (current.mediaRootPath.isNullOrBlank() && current.mediaRootTreeUri.isNullOrBlank()) {
            settingsRepo.setMediaRoot(InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH, null)
        }
    }
}

internal fun InfinityViewModel.resetWizardStoragePathImpl(isRom: Boolean) {
    coordinator.markWizardStepEdited(4)
    viewModelScope.launch {
        if (uiState.value.systemPermissions.allFilesAccess) {
            ensureInfinityDirectoryTreeInternal()
        }
        if (isRom) {
            settingsRepo.setRomRoot(InfinityViewModel.DEFAULT_ROM_ROOT_PATH, null)
            coordinator.postStatus("ROMs folder reset to Infinity FE/ROMs")
        } else {
            settingsRepo.setMediaRoot(InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH, null)
            coordinator.postStatus("Scraped Media folder reset to Infinity FE/Media")
        }
    }
}

private suspend fun InfinityViewModel.createConsoleSubfoldersInActiveRomRoot() {
    withContext(Dispatchers.IO) {
        val s = uiState.value.settings
        val folderNames = DefaultPlatforms.all.mapNotNull { it.folderAliases().firstOrNull() }.distinct()
        val posix = s.romRootPath?.takeIf { it.isNotBlank() }
            ?: s.romRootTreeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
        if (posix != null) {
            runCatching {
                val root = File(posix)
                if (!root.exists()) root.mkdirs()
                folderNames.forEach { folder ->
                    val dir = File(root, folder)
                    if (!dir.exists()) dir.mkdirs()
                }
            }
        } else {
            val treeUri = s.romRootTreeUri?.let { Uri.parse(it) } ?: return@withContext
            runCatching {
                val docRoot = DocumentFile.fromTreeUri(container.appContext, treeUri) ?: return@runCatching
                folderNames.forEach { folder ->
                    if (docRoot.findFile(folder) == null) {
                        docRoot.createDirectory(folder)
                    }
                }
            }
        }
    }
}

internal fun InfinityViewModel.advanceWizardStepImpl(skipOptional: Boolean) {
    val state = uiState.value
    val wiz = state.coordinator.setupWizard
    val step = wiz.currentStep
    if (step == 3 && !state.systemPermissions.allFilesAccess) {
        if (state.coordinator.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        }
        coordinator.postStatus("Grant All Files Access before continuing")
        return
    }
    if (state.coordinator.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
    }
    if (step == 4) {
        viewModelScope.launch {
            if (!skipOptional && wiz.createConsoleSubfolders) {
                createConsoleSubfoldersInActiveRomRoot()
            }
            val latestSettings = settingsRepo.settingsFlow.first()
            container.romScanner.scanLibrary(
                romRootPath = latestSettings.romRootPath,
                romRootTreeUri = latestSettings.romRootTreeUri,
                autoImportLocalMedia = latestSettings.autoImportLocalMedia,
                mediaRootPath = latestSettings.mediaRootPath,
                mediaRootTreeUri = latestSettings.mediaRootTreeUri,
                secondaryRomRootPath = latestSettings.secondaryRomRootPath,
                secondaryRomRootTreeUri = latestSettings.secondaryRomRootTreeUri
            )
            container.scanAndAutoAssignEmulators(overwriteExisting = false)
        }
        coordinator.setWizardStep(5)
        return
    }
    if (step in 1..6) {
        coordinator.setWizardStep(step + 1)
    }
}

internal fun InfinityViewModel.stepBackWizardImpl() {
    val wiz = uiState.value.coordinator.setupWizard
    val willStepBack = wiz.editingPlatformId != null || wiz.editingOnlineService != null || wiz.currentStep > 1
    if (willStepBack && coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    when {
        wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
        wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
        wiz.currentStep > 1 -> coordinator.setWizardStep(wiz.currentStep - 1)
    }
}

private suspend fun InfinityViewModel.writeWizardConfigBackupToDefaultFolder(): Boolean = withContext(Dispatchers.IO) {
    val jsonText = container.backupManager.exportBackupJson().getOrNull() ?: return@withContext false
    runCatching {
        val base = File(Environment.getExternalStorageDirectory(), "Infinity FE")
        val configDir = File(base, "Config")
        if (!configDir.exists()) configDir.mkdirs()
        File(configDir, "infinity-fe-backup.json").writeText(jsonText, Charsets.UTF_8)
        true
    }.getOrDefault(false)
}

internal fun InfinityViewModel.saveConfigBackupToDefaultFolderNowImpl() {
    viewModelScope.launch {
        if (!uiState.value.systemPermissions.allFilesAccess) {
            coordinator.postStatus("All Files Access required to write Infinity FE/Config")
            return@launch
        }
        val ok = writeWizardConfigBackupToDefaultFolder()
        val msg = if (ok) {
            "Saved backup to Infinity FE/Config/infinity-fe-backup.json"
        } else {
            "Unable to write config backup file"
        }
        coordinator.setWizardBackupSavedMessage(msg)
        coordinator.postStatus(msg)
    }
}

internal fun InfinityViewModel.startWizardIntroTransitionImpl() {
    coordinator.setWizardTransitionPhase(WizardTransitionPhase.INTRO)
}

internal fun InfinityViewModel.completeWizardIntroTransitionImpl() {
    if (uiState.value.coordinator.setupWizard.transitionPhase == WizardTransitionPhase.INTRO) {
        coordinator.setWizardTransitionPhase(WizardTransitionPhase.NONE)
    }
}

internal fun InfinityViewModel.finishSetupWizardImpl() {
    viewModelScope.launch {
        val state = uiState.value
        val wiz = state.coordinator.setupWizard
        if (wiz.transitionPhase == WizardTransitionPhase.OUTRO) return@launch
        // Trigger synced dual-screen radial glow burst + scale zoom into Home matching the Fmaj9 outro chime
        coordinator.setWizardTransitionPhase(WizardTransitionPhase.OUTRO)
        if (state.systemPermissions.allFilesAccess) {
            ensureInfinityDirectoryTreeInternal()
            if (wiz.saveConfigBackupOnLaunch) {
                writeWizardConfigBackupToDefaultFolder()
            }
        }
        // Flip onboardingComplete slightly into the glow bloom so the Fmaj9 outro chime plays in sync
        // while Home reveals smoothly behind the expanding radial burst across both displays
        delay(220L)
        settingsRepo.setOnboardingComplete(true)
        if (wiz.scanAndScrapeOnLaunch) {
            triggerLibraryScan(forceFullRescan = false)
            container.metadataScraperManager.enqueueBatchScrape(onlyMissingCover = true)
        }
        delay(780L)
        coordinator.resetWizardState()
    }
}

internal fun InfinityViewModel.devSkipSetupWizardToHomeImpl() {
    viewModelScope.launch {
        settingsRepo.setOnboardingComplete(true)
        coordinator.resetWizardState()
        selectSection(com.infinityfe.app.display.FrontendSection.LOCAL_LIBRARY)
        closeOpenedConsole()
    }
}

internal fun InfinityViewModel.resetAndRerunSetupWizardImpl() {
    viewModelScope.launch {
        settingsRepo.resetWizardFactoryDefaults()
        if (uiState.value.systemPermissions.allFilesAccess) {
            ensureInfinityDirectoryTreeInternal()
        }
        coordinator.resetWizardState()
        coordinator.setWizardTransitionPhase(WizardTransitionPhase.INTRO)
        coordinator.postStatus("Setup Wizard reset to factory defaults")
    }
}

internal fun InfinityViewModel.handleWizardGamepadAction(
    state: InfinityUiState,
    action: GamepadAction
): Boolean {
    val wiz = state.coordinator.setupWizard
    val step = wiz.currentStep
    return when (action) {
        GamepadAction.SWAP_SCREENS -> {
            toggleScreenSwap()
            true
        }
        GamepadAction.BACK -> {
            when {
                wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
                wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
                step > 1 -> coordinator.setWizardStep(step - 1)
            }
            true
        }
        GamepadAction.UP -> {
            coordinator.moveWizardGridFocus(deltaRow = -1, deltaCol = 0)
            true
        }
        GamepadAction.DOWN -> {
            coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
            true
        }
        GamepadAction.LEFT -> {
            coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = -1)
            true
        }
        GamepadAction.RIGHT -> {
            coordinator.moveWizardGridFocus(deltaRow = 0, deltaCol = 1)
            true
        }
        GamepadAction.CONFIRM -> {
            coordinator.activateWizardFocusedItem()
            true
        }
        else -> true
    }
}
