package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.display.EsdeFolderTarget
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SetupWizardUiState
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
            val base = File(Environment.getExternalStorageDirectory(), "Infinity Launcher")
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
            coordinator.postStatus("ROMs folder reset to Infinity Launcher/ROMs")
        } else {
            settingsRepo.setMediaRoot(InfinityViewModel.DEFAULT_MEDIA_ROOT_PATH, null)
            coordinator.postStatus("Scraped Media folder reset to Infinity Launcher/Media")
        }
    }
}

/**
 * Returns the canonical ES-DE standard folder names for every supported console in [DefaultPlatforms.all].
 */
internal fun canonicalEsdeConsoleFolderNames(): List<String> =
    DefaultPlatforms.all
        .mapNotNull { it.folderAliases().firstOrNull()?.trim()?.takeIf { name -> name.isNotBlank() } }
        .distinct()

/**
 * Resolves which `(posixPath, treeUri)` ROM root slots should receive ES-DE console folders
 * according to the user's selected [EsdeFolderTarget].
 */
internal fun resolveEsdeFolderTargets(
    primaryPath: String?,
    primaryTreeUri: String?,
    secondaryPath: String?,
    secondaryTreeUri: String?,
    target: EsdeFolderTarget,
    fallbackPrimaryPath: String = InfinityViewModel.DEFAULT_ROM_ROOT_PATH
): List<Pair<String?, String?>> {
    val resolvedPrimary = Pair(
        primaryPath?.takeIf { it.isNotBlank() } ?: if (primaryTreeUri.isNullOrBlank()) fallbackPrimaryPath else null,
        primaryTreeUri?.takeIf { it.isNotBlank() }
    )
    val hasSecondary = !secondaryPath.isNullOrBlank() || !secondaryTreeUri.isNullOrBlank()
    val resolvedSecondary = if (hasSecondary) {
        Pair(
            secondaryPath?.takeIf { it.isNotBlank() },
            secondaryTreeUri?.takeIf { it.isNotBlank() }
        )
    } else {
        null
    }
    return when (target) {
        EsdeFolderTarget.PRIMARY -> listOf(resolvedPrimary)
        EsdeFolderTarget.SECONDARY -> listOfNotNull(resolvedSecondary ?: resolvedPrimary)
        EsdeFolderTarget.BOTH -> listOfNotNull(resolvedPrimary, resolvedSecondary)
    }
}

private suspend fun InfinityViewModel.createEsdeSubfoldersInRoot(
    rawPosixPath: String?,
    rawTreeUri: String?,
    folderNames: List<String>
): Int = withContext(Dispatchers.IO) {
    var createdCount = 0
    val resolvedPosix = rawPosixPath?.takeIf { it.isNotBlank() }
        ?: rawTreeUri?.let { uriStr ->
            runCatching { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(uriStr)) }.getOrNull()
        }

    var posixSucceeded = false
    if (!resolvedPosix.isNullOrBlank()) {
        posixSucceeded = runCatching {
            val root = File(resolvedPosix)
            if (!root.exists()) {
                root.mkdirs()
            }
            if (!root.exists() || !root.isDirectory || !root.canWrite()) {
                return@runCatching false
            }
            folderNames.forEach { folder ->
                val dir = File(root, folder)
                if (!dir.exists()) {
                    if (dir.mkdirs()) createdCount++
                }
            }
            true
        }.getOrDefault(false)
    }

    if (!posixSucceeded && !rawTreeUri.isNullOrBlank()) {
        runCatching {
            val docRoot = DocumentFile.fromTreeUri(container.appContext, Uri.parse(rawTreeUri))
                ?: return@runCatching
            val existingNames = docRoot.listFiles()
                .mapNotNull { it.name?.lowercase() }
                .toHashSet()
            folderNames.forEach { folder ->
                if (folder.lowercase() !in existingNames) {
                    if (docRoot.createDirectory(folder) != null) {
                        createdCount++
                        existingNames += folder.lowercase()
                    }
                }
            }
        }
    }
    createdCount
}

private suspend fun InfinityViewModel.createConsoleSubfoldersInConfiguredRomRoots(
    target: EsdeFolderTarget
) {
    val latest = settingsRepo.settingsFlow.first()
    val folderNames = canonicalEsdeConsoleFolderNames()
    val targets = resolveEsdeFolderTargets(
        primaryPath = latest.romRootPath,
        primaryTreeUri = latest.romRootTreeUri,
        secondaryPath = latest.secondaryRomRootPath,
        secondaryTreeUri = latest.secondaryRomRootTreeUri,
        target = target
    )
    var totalCreated = 0
    targets.forEach { (posixPath, treeUri) ->
        totalCreated += createEsdeSubfoldersInRoot(
            rawPosixPath = posixPath,
            rawTreeUri = treeUri,
            folderNames = folderNames
        )
    }
    if (totalCreated > 0) {
        coordinator.postStatus("Created $totalCreated ES-DE console folders")
    }
}

internal fun InfinityViewModel.advanceWizardStepImpl(skipOptional: Boolean) {
    val state = uiState.value
    val wiz = state.coordinator.setupWizard
    val step = wiz.currentStep
    if (step == 3 && !state.systemPermissions.allFilesAccess) {
        if (state.coordinator.inputMode == InputMode.TOUCH) {
            InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
        } else {
            recordBoundaryBump()
        }
        coordinator.postStatus("Allow Full Folder Access first to continue")
        return
    }
    if (state.coordinator.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
    }
    if (step == 4) {
        viewModelScope.launch {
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
    if (step in 1 until SetupWizardUiState.TOTAL_STEPS) {
        coordinator.setWizardStep(step + 1)
    }
}

internal fun InfinityViewModel.stepBackWizardImpl() {
    val wiz = uiState.value.coordinator.setupWizard
    val returnToFinal = wiz.returnToFinalStepAfterBack && wiz.currentStep < SetupWizardUiState.TOTAL_STEPS
    val willStepBack = wiz.editingPlatformId != null || wiz.editingOnlineService != null || returnToFinal || wiz.currentStep > 1
    if (willStepBack && coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    when {
        wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
        wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
        returnToFinal -> coordinator.setWizardStep(SetupWizardUiState.TOTAL_STEPS)
        wiz.currentStep > 1 -> coordinator.setWizardStep(wiz.currentStep - 1)
        else -> recordBoundaryBump()
    }
}

internal fun InfinityViewModel.jumpToWizardStepImpl(targetStep: Int) {
    val state = uiState.value
    val wiz = state.coordinator.setupWizard
    if (wiz.transitionPhase != WizardTransitionPhase.NONE) return
    val clamped = targetStep.coerceIn(1, SetupWizardUiState.TOTAL_STEPS)
    val jumped = coordinator.jumpToWizardStep(
        step = clamped,
        hasAllFilesAccess = state.systemPermissions.allFilesAccess
    )
    if (jumped) {
        InfinityAudioBridge.playUiSound(UiSoundKind.TAB_NEXT)
    } else {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
}

private suspend fun InfinityViewModel.writeWizardConfigBackupToDefaultFolder(): Boolean = withContext(Dispatchers.IO) {
    val jsonText = container.backupManager.exportBackupJson().getOrNull() ?: return@withContext false
    runCatching {
        val base = File(Environment.getExternalStorageDirectory(), "Infinity Launcher")
        val configDir = File(base, "Config")
        if (!configDir.exists()) configDir.mkdirs()
        File(configDir, "infinity-launcher-backup.json").writeText(jsonText, Charsets.UTF_8)
        true
    }.getOrDefault(false)
}

internal fun InfinityViewModel.saveConfigBackupToDefaultFolderNowImpl() {
    viewModelScope.launch {
        if (!uiState.value.systemPermissions.allFilesAccess) {
            coordinator.postStatus("All Files Access required to write Infinity Launcher/Config")
            return@launch
        }
        val ok = writeWizardConfigBackupToDefaultFolder()
        val msg = if (ok) {
            "Saved backup to Infinity Launcher/Config/infinity-launcher-backup.json"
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
            if (wiz.createConsoleSubfolders) {
                createConsoleSubfoldersInConfiguredRomRoots(wiz.esdeFolderTarget)
            }
        }
        // Flip onboardingComplete smoothly into the glow bloom so Home reveals behind the slow ~2.0s fade
        delay(450L)
        settingsRepo.setOnboardingComplete(true)
        // Automatically scan games on launch; keep artwork scraping manual
        triggerLibraryScan(forceFullRescan = false)
        delay(1_550L)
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
    if (wiz.isAdjustingSlider) {
        return when (action) {
            GamepadAction.LEFT,
            GamepadAction.PREV_PLATFORM -> {
                coordinator.stepWizardFocusedItem(-1)
                true
            }
            GamepadAction.RIGHT,
            GamepadAction.NEXT_PLATFORM -> {
                coordinator.stepWizardFocusedItem(1)
                true
            }
            GamepadAction.CONFIRM,
            GamepadAction.BACK -> {
                coordinator.setWizardAdjustingSlider(false)
                true
            }
            GamepadAction.UP -> {
                coordinator.setWizardAdjustingSlider(false)
                coordinator.moveWizardGridFocus(deltaRow = -1, deltaCol = 0)
                true
            }
            GamepadAction.DOWN -> {
                coordinator.setWizardAdjustingSlider(false)
                coordinator.moveWizardGridFocus(deltaRow = 1, deltaCol = 0)
                true
            }
            else -> true
        }
    }
    return when (action) {
        GamepadAction.BACK -> {
            when {
                wiz.editingPlatformId != null -> coordinator.openWizardPlatformEditor(null)
                wiz.editingOnlineService != null -> coordinator.openWizardOnlineEditor(null)
                wiz.returnToFinalStepAfterBack && step < SetupWizardUiState.TOTAL_STEPS ->
                    coordinator.setWizardStep(SetupWizardUiState.TOTAL_STEPS)
                step > 1 -> coordinator.setWizardStep(step - 1)
                else -> recordBoundaryBump()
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
        GamepadAction.PREV_PLATFORM -> {
            if (step == 7) {
                coordinator.stepWizardFocusedItem(-1)
            } else {
                recordBoundaryBump()
            }
            true
        }
        GamepadAction.NEXT_PLATFORM -> {
            if (step == 7) {
                coordinator.stepWizardFocusedItem(1)
            } else {
                recordBoundaryBump()
            }
            true
        }
        GamepadAction.CONFIRM -> {
            coordinator.activateWizardFocusedItem()
            true
        }
        GamepadAction.SETTINGS -> {
            if (wiz.editingPlatformId == null && wiz.editingOnlineService == null) {
                when {
                    step == 3 && !state.systemPermissions.allFilesAccess -> {
                        // Unskippable: ignores Start
                    }
                    step in 2..7 -> {
                        advanceWizardStepImpl(skipOptional = true)
                    }
                    else -> Unit
                }
            }
            true
        }
        else -> true
    }
}
