package com.infinityfe.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.audio.UiSoundKind
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.rommPlatformTileId
import com.infinityfe.app.retroachievements.RaAchievement
import com.infinityfe.app.retroachievements.RaGameDetail
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.ui.components.ConnectionTestPhase
import com.infinityfe.app.ui.components.ServiceConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal fun InfinityViewModel.setCustomArtworkFromUriImpl(gameId: Long, kind: String, uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
        val game = libraryRepo.getGameById(gameId) ?: return@launch
        val bytes = runCatching {
            container.appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()?.takeIf { it.isNotEmpty() }

        if (bytes == null) {
            coordinator.postStatus("Unable to read selected image")
            return@launch
        }

        val mime = container.appContext.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = when {
            mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
            mime.contains("webp") -> "webp"
            else -> "png"
        }
        val bucket = when (kind) {
            "cover" -> "covers"
            "hero" -> "fanart"
            else -> "marquees"
        }
        val romStem = File(game.fileName).nameWithoutExtension.ifBlank { game.title }
        val esdeFolder = uiState.value.platforms
            .firstOrNull { it.platform.id == game.platformId }
            ?.platform
            ?.primaryEsdeFolder()
            ?: game.platformId
        val savedPath = container.metadataScraperManager.saveArtworkBytes(
            platformId = esdeFolder,
            mediaBucket = bucket,
            romStem = romStem,
            gameId = game.id,
            fallbackKind = "custom_$kind",
            ext = ext,
            bytes = bytes,
            settings = uiState.value.settings
        )

        if (savedPath != null) {
            when (kind) {
                "cover" -> libraryRepo.updateGameArtwork(gameId, coverPath = savedPath)
                "hero" -> libraryRepo.updateGameArtwork(gameId, heroPath = savedPath)
                "logo" -> libraryRepo.updateGameArtwork(gameId, logoPath = savedPath)
            }
            coordinator.postStatus("Updated $kind artwork")
        } else {
            coordinator.postStatus("Unable to save selected image")
        }
    }
}

internal fun InfinityViewModel.scrapeSingleGameImpl(gameId: Long, customQuery: String?) {
    viewModelScope.launch {
        val game = libraryRepo.getGameById(gameId) ?: return@launch
        val platform = uiState.value.platforms.firstOrNull { it.platform.id == game.platformId }?.platform ?: return@launch
        coordinator.postStatus("Scraping artwork for ${game.title}...")
        val ok = container.metadataScraperManager.scrapeSingleGame(
            game = game,
            platform = platform,
            settings = uiState.value.settings,
            customQuery = customQuery,
            trackInProgress = true
        )
        coordinator.postStatus(
            if (ok) "Artwork updated for ${game.title}" else "No new artwork found for ${game.title}"
        )
    }
}

internal fun InfinityViewModel.triggerBatchScrapeImpl(onlyMissingCover: Boolean) {
    if (uiState.value.scrapeProgress.isScraping) return
    container.metadataScraperManager.enqueueBatchScrape(onlyMissingCover)
    coordinator.postStatus("Scheduled background media scrape")
}

internal fun InfinityViewModel.saveScraperCredentialsImpl(
    steamGridKey: String,
    ssUser: String,
    ssPass: String
) {
    viewModelScope.launch {
        settingsRepo.setScraperCredentials(steamGridKey.trim(), ssUser.trim(), ssPass)
        coordinator.postStatus("Scraper credentials saved")
    }
}

internal fun InfinityViewModel.testAndSaveSteamGridDbImpl(
    steamGridKey: String,
    ssUser: String,
    ssPass: String
) {
    viewModelScope.launch {
        val cleanKey = steamGridKey.trim()
        settingsRepo.setScraperCredentials(cleanKey, ssUser.trim(), ssPass)
        _steamGridDbTestStatus.value = ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Saving key and checking SteamGridDB..."
        )
        val result = container.metadataScraperManager.verifySteamGridDbKey(cleanKey)
        result.fold(
            onSuccess = { msg ->
                _steamGridDbTestStatus.value = ServiceConnectionStatus(
                    phase = ConnectionTestPhase.SUCCESS,
                    message = msg
                )
                coordinator.postStatus(msg)
            },
            onFailure = { err ->
                val msg = err.message?.takeIf { it.isNotBlank() }
                    ?: "Saved, but could not verify SteamGridDB key."
                _steamGridDbTestStatus.value = ServiceConnectionStatus(
                    phase = ConnectionTestPhase.ERROR,
                    message = msg
                )
            }
        )
    }
}

internal fun InfinityViewModel.testAndSaveScreenScraperImpl(
    steamGridKey: String,
    ssUser: String,
    ssPass: String
) {
    viewModelScope.launch {
        val cleanUser = ssUser.trim()
        settingsRepo.setScraperCredentials(steamGridKey.trim(), cleanUser, ssPass)
        _screenScraperTestStatus.value = ServiceConnectionStatus(
            phase = ConnectionTestPhase.CONNECTING,
            message = "Saving login and connecting to ScreenScraper..."
        )
        val result = container.metadataScraperManager.verifyScreenScraperCredentials(cleanUser, ssPass)
        result.fold(
            onSuccess = { msg ->
                _screenScraperTestStatus.value = ServiceConnectionStatus(
                    phase = ConnectionTestPhase.SUCCESS,
                    message = msg
                )
                coordinator.postStatus(msg)
            },
            onFailure = { err ->
                val msg = err.message?.takeIf { it.isNotBlank() }
                    ?: "Saved, but could not verify ScreenScraper login."
                _screenScraperTestStatus.value = ServiceConnectionStatus(
                    phase = ConnectionTestPhase.ERROR,
                    message = msg
                )
            }
        )
    }
}

internal fun InfinityViewModel.connectRommImpl(
    serverUrl: String,
    authMode: RommAuthMode,
    username: String,
    password: String,
    apiToken: String
) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(6)
    }
    viewModelScope.launch {
        runCatching {
            val ok = rommRepo.login(serverUrl, authMode, username, password, apiToken)
            if (ok) {
                coordinator.postStatus("Connected to RomM server")
            }
        }.onFailure { err ->
            coordinator.postStatus("RomM connection failed: ${err.localizedMessage ?: "error"}")
        }
    }
}

internal fun InfinityViewModel.disconnectRommImpl() {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(6)
    }
    viewModelScope.launch {
        runCatching {
            rommRepo.disconnect()
            coordinator.postStatus("Disconnected from RomM server")
        }
    }
}

internal fun InfinityViewModel.highlightRommPlatformImpl(platformId: Int?) {
    val tierId = platformId?.let { pid ->
        val tileId = rommPlatformTileId(pid)
        uiState.value.rommConsoleTiers
            .firstOrNull { grp -> grp.tiles.any { it.id == tileId } }
            ?.tier?.id
    }
    rommRepo.highlightPlatform(platformId, tierId)
}

internal fun InfinityViewModel.openRommPlatformImpl(platformId: Int) {
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.CONFIRM)
    }
    val tierId = uiState.value.rommConsoleTiers
        .firstOrNull { grp -> grp.tiles.any { it.id == rommPlatformTileId(platformId) } }
        ?.tier?.id
    viewModelScope.launch {
        runCatching { rommRepo.openPlatform(platformId, tierId) }
    }
}

internal fun InfinityViewModel.closeOpenedRommPlatformImpl() {
    if (coordinator.state.value.inputMode == InputMode.TOUCH) {
        InfinityAudioBridge.playUiSound(UiSoundKind.BACK)
    }
    rommRepo.closeOpenedPlatform()
}

internal fun InfinityViewModel.selectRommRomImpl(romId: Int?) {
    if (romId != null && romId != rommRepo.state.value.selectedRomId &&
        coordinator.state.value.inputMode == InputMode.TOUCH
    ) {
        InfinityAudioBridge.playUiSound(UiSoundKind.MOVE)
    }
    rommRepo.selectRom(romId)
}

internal fun InfinityViewModel.downloadRommRomImpl(rom: RommRom) {
    val state = uiState.value
    val baseUrl = state.rommState.serverUrl
    if (baseUrl.isBlank()) {
        coordinator.postStatus("Connect to a RomM server first")
        return
    }
    viewModelScope.launch {
        downloadManager.enqueueDownload(
            rom = rom,
            baseUrl = baseUrl,
            authHeader = state.rommState.authHeader,
            settings = state.settings,
            platforms = state.platforms.map { it.platform }
        )
        coordinator.postStatus("Queued download: ${rom.name}")
    }
}

internal fun InfinityViewModel.retryDownloadImpl(downloadId: Long) {
    val state = uiState.value
    downloadManager.retryDownload(
        downloadId = downloadId,
        authHeader = state.rommState.authHeader,
        settings = state.settings,
        platforms = state.platforms.map { it.platform }
    )
}

internal fun InfinityViewModel.resumeDownloadImpl(downloadId: Long) {
    val state = uiState.value
    downloadManager.resumeDownload(
        downloadId = downloadId,
        authHeader = state.rommState.authHeader,
        settings = state.settings,
        platforms = state.platforms.map { it.platform }
    )
    coordinator.postStatus("Resuming download...")
}

internal fun InfinityViewModel.loginRetroAchievementsImpl(username: String, webApiKey: String) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(6)
    }
    viewModelScope.launch {
        val ok = raRepo.login(username, webApiKey)
        if (ok) {
            coordinator.postStatus("Signed in to RetroAchievements as $username")
        }
    }
}

internal fun InfinityViewModel.logoutRetroAchievementsImpl() {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(6)
    }
    viewModelScope.launch {
        raRepo.logout()
        coordinator.postStatus("Signed out of RetroAchievements")
    }
}

internal fun InfinityViewModel.togglePlanAchievementImpl(
    gameDetail: RaGameDetail,
    achievement: RaAchievement
) {
    viewModelScope.launch {
        val added = raRepo.togglePlanAchievement(gameDetail, achievement)
        coordinator.postStatus(
            if (added) "Added '${achievement.title}' to Next Up Plan"
            else "Removed '${achievement.title}' from plan"
        )
    }
}

internal fun InfinityViewModel.setRomRootAndScanImpl(path: String?, treeUri: String?) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(4)
    }
    viewModelScope.launch {
        val resolvedPosix = path?.takeIf { it.isNotBlank() }
            ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
        settingsRepo.setRomRoot(resolvedPosix, treeUri)
        val s = uiState.value.settings
        if (!s.onboardingComplete) {
            coordinator.postStatus("ROMs folder updated")
            return@launch
        }
        container.romScanner.scanLibrary(
            romRootPath = resolvedPosix,
            romRootTreeUri = treeUri,
            autoImportLocalMedia = true,
            mediaRootPath = s.mediaRootPath,
            mediaRootTreeUri = s.mediaRootTreeUri,
            secondaryRomRootPath = s.secondaryRomRootPath,
            secondaryRomRootTreeUri = s.secondaryRomRootTreeUri
        )
    }
}

internal fun InfinityViewModel.setSecondaryRomRootAndScanImpl(path: String?, treeUri: String?) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(4)
    }
    viewModelScope.launch {
        val resolvedPosix = path?.takeIf { it.isNotBlank() }
            ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
        settingsRepo.setSecondaryRomRoot(resolvedPosix, treeUri)
        val s = uiState.value.settings
        if (!s.onboardingComplete) {
            coordinator.postStatus("Optional 2nd ROM folder updated")
            return@launch
        }
        coordinator.postStatus("2nd ROM folder linked — scanning unified library")
        container.romScanner.scanLibrary(
            romRootPath = s.romRootPath,
            romRootTreeUri = s.romRootTreeUri,
            autoImportLocalMedia = true,
            mediaRootPath = s.mediaRootPath,
            mediaRootTreeUri = s.mediaRootTreeUri,
            secondaryRomRootPath = resolvedPosix,
            secondaryRomRootTreeUri = treeUri
        )
    }
}

internal fun InfinityViewModel.clearSecondaryRomRootImpl() {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(4)
    }
    viewModelScope.launch {
        settingsRepo.setSecondaryRomRoot(null, null)
        coordinator.postStatus("2nd ROM folder cleared (RomM downloads set to Primary Folder 1)")
        val s = uiState.value.settings
        if (s.onboardingComplete && (s.romRootPath != null || s.romRootTreeUri != null)) {
            container.romScanner.scanLibrary(
                romRootPath = s.romRootPath,
                romRootTreeUri = s.romRootTreeUri,
                autoImportLocalMedia = true,
                mediaRootPath = s.mediaRootPath,
                mediaRootTreeUri = s.mediaRootTreeUri,
                secondaryRomRootPath = null,
                secondaryRomRootTreeUri = null
            )
        }
    }
}

internal fun InfinityViewModel.setRommDownloadTargetSlotImpl(slot: Int) {
    viewModelScope.launch {
        settingsRepo.setRommDownloadTargetSlot(slot)
        val label = if (slot == 2 && uiState.value.settings.hasSecondaryRomRoot) {
            "Secondary Folder 2"
        } else {
            "Primary Folder 1"
        }
        coordinator.postStatus("RomM downloads target: $label")
    }
}

internal fun InfinityViewModel.setMediaRootImpl(path: String?, treeUri: String?) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(4)
    }
    viewModelScope.launch {
        val resolvedPosix = path?.takeIf { it.isNotBlank() }
            ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
        settingsRepo.setMediaRoot(resolvedPosix, treeUri)
        val s = uiState.value.settings
        coordinator.postStatus("Scraped Media folder updated")
        if (s.onboardingComplete && (s.romRootPath != null || s.romRootTreeUri != null || s.hasSecondaryRomRoot)) {
            container.romScanner.scanLibrary(
                romRootPath = s.romRootPath,
                romRootTreeUri = s.romRootTreeUri,
                autoImportLocalMedia = true,
                mediaRootPath = resolvedPosix,
                mediaRootTreeUri = treeUri,
                secondaryRomRootPath = s.secondaryRomRootPath,
                secondaryRomRootTreeUri = s.secondaryRomRootTreeUri
            )
        }
    }
}

internal fun InfinityViewModel.clearMediaRootImpl() {
    viewModelScope.launch {
        settingsRepo.setMediaRoot(null, null)
        coordinator.postStatus("Scraped Media folder cleared (using app storage)")
    }
}

internal fun InfinityViewModel.setPlatformCustomFolderImpl(
    platformId: String,
    path: String?,
    treeUri: String?
) {
    viewModelScope.launch {
        val resolvedPosix = path?.takeIf { it.isNotBlank() }
            ?: treeUri?.let { container.romScanner.resolveTreeUriToPosixPath(Uri.parse(it)) }
        libraryRepo.setPlatformCustomFolder(platformId, resolvedPosix, treeUri)
        triggerLibraryScan()
    }
}

internal fun InfinityViewModel.clearPlatformCustomFolderImpl(platformId: String) {
    viewModelScope.launch {
        libraryRepo.clearPlatformCustomFolder(platformId)
        coordinator.postStatus("Reset console folder to ES-DE default")
        triggerLibraryScan()
    }
}

private fun isWifiOrUnmeteredConnected(context: android.content.Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return@runCatching false
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)
}

internal fun InfinityViewModel.triggerLibraryScanImpl(forceFullRescan: Boolean) {
    viewModelScope.launch {
        val s = uiState.value.settings
        container.romScanner.scanLibrary(
            romRootPath = s.romRootPath,
            romRootTreeUri = s.romRootTreeUri,
            autoImportLocalMedia = true,
            mediaRootPath = s.mediaRootPath,
            mediaRootTreeUri = s.mediaRootTreeUri,
            forceFullRescan = forceFullRescan,
            secondaryRomRootPath = s.secondaryRomRootPath,
            secondaryRomRootTreeUri = s.secondaryRomRootTreeUri,
            previousDirectoryFingerprint = if (forceFullRescan) "" else s.lastFolderDeltaFingerprint
        )
        val fp = container.romScanner.progress.value.directoryFingerprint.orEmpty()
        if (fp.isNotBlank() && fp != s.lastFolderDeltaFingerprint) {
            settingsRepo.setLastFolderDeltaFingerprint(fp)
        }
        val latest = uiState.value
        val hasMissingCovers = withContext(Dispatchers.IO) {
            container.database.gameDao().getAllGames().any { it.coverArtPath.isNullOrBlank() }
        }
        if (latest.settings.autoScrapeAfterScan &&
            !latest.settings.isChildModeActive &&
            !latest.scrapeProgress.isScraping &&
            isWifiOrUnmeteredConnected(container.appContext) &&
            hasMissingCovers
        ) {
            container.metadataScraperManager.enqueueBatchScrape(onlyMissingCover = true)
        }
    }
}

internal fun InfinityViewModel.exportBackupToUriImpl(uri: Uri) {
    viewModelScope.launch {
        runCatching {
            val jsonText = container.backupManager.exportBackupJson().getOrThrow()
            withContext(Dispatchers.IO) {
                val out = container.appContext.contentResolver.openOutputStream(uri, "wt")
                    ?: container.appContext.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open backup destination")
                out.use { stream ->
                    stream.write(jsonText.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
            }
        }.onSuccess {
            coordinator.postStatus("Backup exported (no passwords or API keys included)")
        }.onFailure { err ->
            coordinator.postStatus("Backup export failed: ${err.localizedMessage ?: err::class.java.simpleName}")
        }
    }
}

internal fun InfinityViewModel.importBackupFromUriImpl(uri: Uri) {
    viewModelScope.launch {
        runCatching {
            val rawJson = withContext(Dispatchers.IO) {
                val input = container.appContext.contentResolver.openInputStream(uri)
                    ?: error("Unable to open backup file")
                input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            container.backupManager.importBackupJson(rawJson).getOrThrow()
        }.onSuccess { summary ->
            val skippedSuffix = if (summary.missingGamesSkipped > 0) {
                " (${summary.missingGamesSkipped} un-scanned skipped)"
            } else ""
            coordinator.postStatus(
                "Backup restored: ${summary.gameStatesRestored} game states, ${summary.collectionsRestored} collections, ${summary.customEmulatorsRestored} emulators$skippedSuffix"
            )
        }.onFailure { err ->
            coordinator.postStatus("Backup import failed: ${err.localizedMessage ?: err::class.java.simpleName}")
        }
    }
}

internal fun InfinityViewModel.exportDiagnosticsLogToUriImpl(uri: Uri) {
    viewModelScope.launch {
        runCatching {
            val plainText = container.diagnosticsLogStore.exportPlainText()
            withContext(Dispatchers.IO) {
                val out = container.appContext.contentResolver.openOutputStream(uri, "wt")
                    ?: container.appContext.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open log destination")
                out.use { stream ->
                    stream.write(plainText.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
            }
        }.onSuccess {
            coordinator.postStatus("Diagnostics log exported")
        }.onFailure { err ->
            coordinator.postStatus("Log export failed: ${err.localizedMessage ?: err::class.java.simpleName}")
        }
    }
}

internal fun InfinityViewModel.clearDiagnosticLogsImpl() {
    container.diagnosticsLogStore.clear()
    coordinator.postStatus("Diagnostics log cleared")
}
