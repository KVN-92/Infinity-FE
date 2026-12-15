package com.infinityfe.app.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.audio.InfinityAudioBridge
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.data.repository.resolveAppLaunchOnBottomScreen
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameSwitchPromptState
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.LaunchFallbackState
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SuspendedEmulatorSession
import com.infinityfe.app.display.SuspendedLaunchDecision
import com.infinityfe.app.display.resolveSuspendedLaunchDecision
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.emulator.EmulatorAutoDetector
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.emulator.EmulatorProfile
import com.infinityfe.app.emulator.LaunchResult
import com.infinityfe.app.emulator.LaunchUriMode
import com.infinityfe.app.emulator.ResolvedEmulator
import com.infinityfe.app.emulator.RomVerifier
import com.infinityfe.app.ui.components.DismissFallbackAction
import com.infinityfe.app.ui.components.FallbackDialogAction
import com.infinityfe.app.ui.components.LaunchWithProfileAction
import com.infinityfe.app.ui.components.OpenGameDetailsAction
import com.infinityfe.app.ui.components.OpenStorageSettingsAction
import com.infinityfe.app.ui.components.OpenStoreForPackageAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun InfinityViewModel.openDetailsImpl(gameId: Long) {
    coordinator.openDetailModal(gameId)
    verifyRomJob?.cancel()
    _detailRomVerification.value = null
    _isVerifyingDetailRom.value = false
    val game = uiState.value.allGames.firstOrNull { it.id == gameId } ?: return
    verifyRomJob = viewModelScope.launch {
        val report = withContext(Dispatchers.IO) {
            RomVerifier.checkQuickAccess(container.appContext, game)
        }
        if (uiState.value.coordinator.detailModalGameId == gameId) {
            _detailRomVerification.value = report
        }
    }
}

internal fun InfinityViewModel.closeDetailsImpl() {
    verifyRomJob?.cancel()
    verifyRomJob = null
    _detailRomVerification.value = null
    _isVerifyingDetailRom.value = false
    coordinator.closeEmulatorPicker()
    coordinator.closeDetailModal()
}

internal fun InfinityViewModel.verifyDetailGameRomImpl() {
    val game = uiState.value.detailGame ?: return
    if (_isVerifyingDetailRom.value) return
    verifyRomJob?.cancel()
    _isVerifyingDetailRom.value = true
    coordinator.postStatus("Verifying ROM integrity & RetroAchievements hash for ${game.title}...")
    verifyRomJob = viewModelScope.launch {
        try {
            val report = withContext(Dispatchers.IO) {
                val baseReport = RomVerifier.verifyWithChecksums(container.appContext, game)
                val md5 = baseReport.checksums?.md5
                if (baseReport.isAccessible && !md5.isNullOrBlank()) {
                    val raStatus = com.infinityfe.app.emulator.RaRomHashChecker
                        .verifyMd5AgainstRetroAchievements(container.sharedHttpClient, md5)
                    baseReport.copy(raHashStatus = raStatus)
                } else {
                    baseReport
                }
            }
            if (uiState.value.coordinator.detailModalGameId == game.id) {
                _detailRomVerification.value = report
            }
            container.diagnosticsLogStore.info(
                category = LogCategory.SCAN,
                tag = "RomVerify",
                message = "${game.title}: ${report.status.label} (${report.message})"
            )
            coordinator.postStatus(report.message)
        } finally {
            _isVerifyingDetailRom.value = false
        }
    }
}

internal fun InfinityViewModel.executeLaunchFallbackActionImpl(action: FallbackDialogAction) {
    val fallback = uiState.value.coordinator.launchFallback
    when (action) {
        is LaunchWithProfileAction -> {
            val game = uiState.value.allGames.firstOrNull { it.id == (fallback?.gameId ?: -1L) }
            coordinator.closeLaunchFallback()
            if (game != null) {
                launchGame(game, explicitProfileOverride = action.candidate.profile)
            }
        }
        is OpenStoreForPackageAction -> {
            val state = uiState.value
            val targetDisplayId = activeUiDisplayId(state)
            val (launchCtx, _) = container.resolveLaunchContext(preferredDisplayId = targetDisplayId)
            coordinator.setSecondaryExternalActivityOpen(true)
            val opened = container.emulatorLauncher.openStoreOrWebForPackage(
                context = launchCtx,
                packageName = action.packageName,
                targetDisplayId = if (state.isDualScreenActive) targetDisplayId else null
            )
            if (!opened) {
                coordinator.setSecondaryExternalActivityOpen(false)
                coordinator.postStatus("Unable to open store listing for ${action.packageName}")
            }
        }
        is OpenStorageSettingsAction -> {
            coordinator.closeLaunchFallback()
            coordinator.selectSection(FrontendSection.SETTINGS)
            coordinator.selectSettingsCategory(SettingsCategory.LIBRARY)
        }
        is OpenGameDetailsAction -> {
            coordinator.closeLaunchFallback()
            openDetails(action.gameId)
        }
        is DismissFallbackAction -> {
            coordinator.closeLaunchFallback()
        }
    }
}

internal fun InfinityViewModel.resolveEmulatorImpl(
    game: GameEntity,
    platform: PlatformEntity
): ResolvedEmulator? {
    return container.emulatorLauncher.resolveEmulatorForGame(
        game = game,
        platform = platform,
        customEmulators = uiState.value.customEmulators,
        installedPackages = uiState.value.installedPackages,
        detectedCoreProfileIds = uiState.value.emulatorScanResult.detectedCoreProfileIds
    )
}

private fun InfinityViewModel.resolveTargetEmulator(
    state: InfinityUiState,
    game: GameEntity,
    platform: PlatformEntity,
    explicitProfileOverride: EmulatorProfile?
): ResolvedEmulator? {
    return explicitProfileOverride?.let { overrideProfile ->
        val matchedPkg = overrideProfile.allCandidatePackages().firstOrNull { it in state.installedPackages }
        ResolvedEmulator(
            profile = overrideProfile,
            installedPackageName = matchedPkg,
            isInstalled = matchedPkg != null
        )
    } ?: container.emulatorLauncher.resolveEmulatorForGame(
        game = game,
        platform = platform,
        customEmulators = state.customEmulators,
        installedPackages = state.installedPackages,
        detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds
    )
}

internal fun InfinityViewModel.executeGameSwitchPromptActionImpl(index: Int) {
    val prompt = uiState.value.coordinator.gameSwitchPrompt ?: return
    when (index) {
        0 -> {
            coordinator.closeGameSwitchPrompt()
            val overrideProfile = prompt.explicitProfileOverrideId?.let { id ->
                EmulatorCatalog.findById(id, uiState.value.customEmulators)
            }
            val nextGame = uiState.value.allGames.firstOrNull { it.id == prompt.nextGameId }
            if (nextGame != null) {
                switchAndLaunchNewGame(
                    previous = prompt.suspendedSession,
                    nextGame = nextGame,
                    explicitProfileOverride = overrideProfile,
                    openAppInfoIfBlocked = true
                )
            } else {
                viewModelScope.launch {
                    val loaded = libraryRepo.getGameById(prompt.nextGameId) ?: return@launch
                    switchAndLaunchNewGame(
                        previous = prompt.suspendedSession,
                        nextGame = loaded,
                        explicitProfileOverride = overrideProfile,
                        openAppInfoIfBlocked = true
                    )
                }
            }
        }
        1 -> {
            coordinator.closeGameSwitchPrompt()
            resumeSuspendedGameSession(prompt.suspendedSession)
        }
        else -> {
            coordinator.closeGameSwitchPrompt()
        }
    }
}

internal fun InfinityViewModel.launchGameImpl(
    game: GameEntity,
    explicitProfileOverride: EmulatorProfile?,
    bypassBatteryWarning: Boolean = false,
    bypassZipExtractPrompt: Boolean = false,
    bypassMultiDiscPicker: Boolean = false
) {
    val state = uiState.value
    // 0. Child Mode screen-time lockout guard
    if (state.settings.isChildModeActive && state.childPlaytimeStatus?.isLockedOut == true) {
        coordinator.postStatus("Screen Time Is Up — Ask a Parent to unlock")
        return
    }

    val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: return
    val resolved = resolveTargetEmulator(state, game, platform, explicitProfileOverride)
    val targetPackage = resolved?.installedPackageName

    // 1. Low-battery launch alert (< 15% unplugged)
    val battPct = state.telemetry.batteryPercent
    if (!bypassBatteryWarning &&
        battPct in 1..14 &&
        !state.telemetry.isCharging
    ) {
        coordinator.setPreLaunchPrompt(
            com.infinityfe.app.display.PreLaunchPromptState.LowBatteryWarning(
                gameId = game.id,
                gameTitle = game.title,
                batteryPercent = battPct,
                explicitProfileOverrideId = explicitProfileOverride?.id
            )
        )
        return
    }

    // 2. Multi-disc picker for standalone emulators; RetroArch silently auto-generates an .M3U playlist
    val isRetroArchLaunch = resolved?.profile?.uriMode == LaunchUriMode.RETROARCH_CORE
    if (!bypassMultiDiscPicker && !isRetroArchLaunch && !game.fileName.endsWith(".m3u", ignoreCase = true)) {
        val discs = com.infinityfe.app.data.db.findMultiDiscSiblings(
            primary = game,
            rawPlatformGames = state.rawUnfilteredGames.filter { it.platformId == game.platformId }
                .ifEmpty { state.allGames.filter { it.platformId == game.platformId } }
        )
        if (discs.size > 1) {
            coordinator.setPreLaunchPrompt(
                com.infinityfe.app.display.PreLaunchPromptState.MultiDiscPicker(
                    primaryGameId = game.id,
                    gameTitle = game.title,
                    discs = discs,
                    explicitProfileOverrideId = explicitProfileOverride?.id
                )
            )
            return
        }
    }

    // 3. Standalone emulator .ZIP pre-launch extractor prompt
    if (!bypassZipExtractPrompt &&
        resolved != null &&
        resolved.isInstalled &&
        !game.romPath.isNullOrBlank() &&
        com.infinityfe.app.storage.RomStorageAndArchiveManager.requiresStandaloneZipExtraction(
            game = game,
            platform = platform,
            profile = resolved.profile
        )
    ) {
        coordinator.setPreLaunchPrompt(
            com.infinityfe.app.display.PreLaunchPromptState.StandaloneZipExtract(
                gameId = game.id,
                gameTitle = game.title,
                fileName = game.fileName,
                emulatorName = resolved.profile.name,
                explicitProfileOverrideId = explicitProfileOverride?.id
            )
        )
        return
    }

    if (resolved == null || !resolved.isInstalled || targetPackage == null ||
        (game.romPath.isNullOrBlank() && game.romUri.isNullOrBlank())
    ) {
        performDirectGameLaunch(
            game = game,
            explicitProfileOverride = explicitProfileOverride,
            resumeExistingSession = false
        )
        return
    }

    val suspended = coordinator.state.value.suspendedSession
    val exited = suspended != null && (
        suspended.packageName !in state.installedPackages ||
            container.emulatorLauncher.hasPackageExitedSince(
                context = container.appContext,
                packageName = suspended.packageName,
                sinceWallMs = suspended.launchedAtWallMs,
                hasUsageStatsPermission = state.systemPermissions.usageStatsAccess
            )
        )
    if (exited) {
        coordinator.setSuspendedSession(null)
    }

    when (
        resolveSuspendedLaunchDecision(
            suspended = suspended,
            hasSuspendedPackageExited = exited,
            targetGameId = game.id,
            targetProfileId = resolved.profile.id,
            confirmGameSwitchEnabled = state.settings.confirmGameSwitch
        )
    ) {
        SuspendedLaunchDecision.COLD_LAUNCH -> {
            performDirectGameLaunch(
                game = game,
                explicitProfileOverride = explicitProfileOverride,
                resumeExistingSession = false
            )
        }
        SuspendedLaunchDecision.RESUME_SAME_GAME -> {
            resumeSuspendedGameSession(
                suspended = suspended!!,
                fallbackGame = game,
                explicitProfileOverride = explicitProfileOverride
            )
        }
        SuspendedLaunchDecision.PROMPT_BEFORE_SWITCH -> {
            coordinator.openGameSwitchPrompt(
                GameSwitchPromptState(
                    suspendedSession = suspended!!,
                    nextGameId = game.id,
                    nextGameTitle = game.title,
                    nextPlatformId = platform.id,
                    nextPlatformName = platform.displayName,
                    nextEmulatorName = resolved.profile.name,
                    explicitProfileOverrideId = explicitProfileOverride?.id
                )
            )
        }
        SuspendedLaunchDecision.IMMEDIATE_SWITCH -> {
            switchAndLaunchNewGame(
                previous = suspended!!,
                nextGame = game,
                explicitProfileOverride = explicitProfileOverride
            )
        }
    }
}

private fun InfinityViewModel.switchAndLaunchNewGame(
    previous: SuspendedEmulatorSession,
    nextGame: GameEntity,
    explicitProfileOverride: EmulatorProfile?,
    openAppInfoIfBlocked: Boolean = false
) {
    val state = uiState.value
    val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == nextGame.platformId }?.platform
        ?: state.platforms.firstOrNull { it.platform.id == nextGame.platformId }?.platform
        ?: return
    val nextResolved = resolveTargetEmulator(state, nextGame, platform, explicitProfileOverride)
    val nextIsRetroArch = nextResolved?.profile?.uriMode == LaunchUriMode.RETROARCH_CORE
    val packagesToKill = buildSet {
        if (previous.packageName.isNotBlank()) add(previous.packageName)
        if (previous.isRetroArch || nextIsRetroArch) {
            addAll(EmulatorLauncher.RETROARCH_PACKAGES)
        }
    }
    val primaryDisplayId = state.topology.primaryDisplay?.id ?: android.view.Display.DEFAULT_DISPLAY
    endActiveSession(closeRunningGame = false)
    coordinator.setSuspendedSession(null)
    viewModelScope.launch {
        if (!container.isMainActivityResumed()) {
            container.emulatorLauncher.bringLauncherToFrontOnDisplay(
                context = container.appContext,
                launcherActivityClass = com.infinityfe.app.MainActivity::class.java,
                primaryDisplayId = primaryDisplayId
            )
            delay(160L)
        }
        val confirmedExited = if (packagesToKill.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                container.emulatorLauncher.killBackgroundEmulatorPackages(
                    context = container.appContext,
                    packageNames = packagesToKill
                )
                delay(180L)
                container.emulatorLauncher.hasPackageExitedSince(
                    context = container.appContext,
                    packageName = previous.packageName,
                    sinceWallMs = previous.launchedAtWallMs,
                    hasUsageStatsPermission = state.systemPermissions.usageStatsAccess
                )
            }
        } else {
            true
        }
        if (com.infinityfe.app.display.shouldOpenAppInfoForForceStop(
                packageName = previous.packageName,
                hasConfirmedExit = confirmedExited,
                userRequestedClose = openAppInfoIfBlocked
            )
        ) {
            pendingRetroArchSwitchRetry = null
            pendingLaunchAfterForceStop = InfinityViewModel.PendingLaunchAfterForceStop(
                gameId = nextGame.id,
                explicitProfileOverrideId = explicitProfileOverride?.id,
                closingPackageName = previous.packageName,
                armedAtElapsedMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
            )
            coordinator.postStatus("Tap Force Stop to close ${previous.emulatorName}, then press Back to launch ${nextGame.title}")
            val openedInfo = container.emulatorLauncher.openAppInfoForForceStop(
                context = container.appContext,
                packageName = previous.packageName,
                targetDisplayId = primaryDisplayId
            )
            if (openedInfo) {
                return@launch
            }
            pendingLaunchAfterForceStop = null
        }

        if (previous.isRetroArch && nextIsRetroArch) {
            pendingRetroArchSwitchRetry = InfinityViewModel.PendingRetroArchSwitchRetry(
                gameId = nextGame.id,
                explicitProfileOverrideId = explicitProfileOverride?.id,
                launchedAtElapsedMs = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
            )
        } else {
            pendingRetroArchSwitchRetry = null
        }
        performDirectGameLaunch(
            game = nextGame,
            explicitProfileOverride = explicitProfileOverride,
            resumeExistingSession = false
        )
    }
}

private fun InfinityViewModel.resumeSuspendedGameSession(
    suspended: SuspendedEmulatorSession,
    fallbackGame: GameEntity? = null,
    explicitProfileOverride: EmulatorProfile? = null
) {
    val state = uiState.value
    val resolvedOverride = explicitProfileOverride
        ?: suspended.profileId.takeIf { it.isNotBlank() }?.let { id ->
            EmulatorCatalog.findById(id, state.customEmulators)
        }
    val game = fallbackGame ?: state.allGames.firstOrNull { it.id == suspended.gameId }
    if (game == null) {
        viewModelScope.launch {
            val loaded = libraryRepo.getGameById(suspended.gameId) ?: return@launch
            resumeSuspendedGameSession(
                suspended = suspended,
                fallbackGame = loaded,
                explicitProfileOverride = resolvedOverride
            )
        }
        return
    }
    val platform = state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
    if (!suspended.isRetroArch && suspended.packageName.isNotBlank() && platform != null) {
        val primaryDisplayId = state.topology.primaryDisplay?.id
        val (launchCtx, hostDisplayId) = container.resolveLaunchContext(preferredDisplayId = primaryDisplayId)
        val broughtToFront = container.emulatorLauncher.bringRunningPackageToFront(
            context = launchCtx,
            packageName = suspended.packageName,
            targetDisplayId = if (state.isDualScreenActive) primaryDisplayId else null,
            hostDisplayId = hostDisplayId
        )
        if (broughtToFront) {
            InfinityAudioBridge.onGameLaunching()
            container.onExternalGameLaunched()
            coordinator.closeLaunchFallback()
            val nowWall = System.currentTimeMillis()
            val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(nowWall)
            coordinator.setSuspendedSession(
                suspended.copy(
                    launchedAtWallMs = nowWall,
                    launchedAtElapsedMs = nowElapsed
                )
            )
            viewModelScope.launch(Dispatchers.IO) {
                container.playtimeSessionTracker.startSession(
                    gameId = game.id,
                    title = game.title,
                    platformId = platform.id,
                    emulatorName = suspended.emulatorName
                )
            }
            coordinator.startGameSession(
                gameId = game.id,
                title = game.title,
                platformId = platform.id,
                platformName = platform.displayName,
                coverArtPath = game.coverArtPath,
                heroArtPath = game.heroArtPath,
                notes = game.notes,
                emulatorName = suspended.emulatorName,
                emulatorUsesDualScreen = suspended.emulatorUsesDualScreen,
                companionEnabled = state.settings.companionEnabled,
                autoYieldDualScreenEmulators = true
            )
            return
        }
    }
    performDirectGameLaunch(
        game = game,
        explicitProfileOverride = resolvedOverride,
        resumeExistingSession = true
    )
}

internal fun InfinityViewModel.onHostResumedCheckRetroArchSwitchBounceImpl() {
    val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(0L)
    val pendingAfterStop = pendingLaunchAfterForceStop
    if (pendingAfterStop != null) {
        pendingLaunchAfterForceStop = null
        val elapsed = nowElapsed - pendingAfterStop.armedAtElapsedMs
        if (elapsed in 100L..60_000L) {
            viewModelScope.launch {
                delay(180L)
                val latestState = uiState.value
                if (coordinator.state.value.activeSession != null) return@launch
                val game = latestState.rawUnfilteredGames.firstOrNull { it.id == pendingAfterStop.gameId }
                    ?: latestState.allGames.firstOrNull { it.id == pendingAfterStop.gameId }
                    ?: libraryRepo.getGameById(pendingAfterStop.gameId)
                    ?: return@launch
                val overrideProfile = pendingAfterStop.explicitProfileOverrideId?.let { id ->
                    EmulatorCatalog.findById(id, latestState.customEmulators)
                }
                performDirectGameLaunch(
                    game = game,
                    explicitProfileOverride = overrideProfile,
                    resumeExistingSession = false
                )
            }
            return
        }
    }

    val pending = pendingRetroArchSwitchRetry ?: return
    pendingRetroArchSwitchRetry = null
    val elapsed = nowElapsed - pending.launchedAtElapsedMs
    if (elapsed !in 40L..1600L) return
    viewModelScope.launch {
        delay(160L)
        val latestState = uiState.value
        if (coordinator.state.value.activeSession != null) return@launch
        val game = latestState.allGames.firstOrNull { it.id == pending.gameId }
            ?: libraryRepo.getGameById(pending.gameId)
            ?: return@launch
        val overrideProfile = pending.explicitProfileOverrideId?.let { id ->
            EmulatorCatalog.findById(id, latestState.customEmulators)
        }
        performDirectGameLaunch(
            game = game,
            explicitProfileOverride = overrideProfile,
            resumeExistingSession = false
        )
    }
}

private fun InfinityViewModel.performDirectGameLaunch(
    game: GameEntity,
    explicitProfileOverride: EmulatorProfile?,
    resumeExistingSession: Boolean
) {
    val state = uiState.value
    val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: return

    viewModelScope.launch {
        val resolved = resolveTargetEmulator(state, game, platform, explicitProfileOverride)
        val launchTargetGame = if (
            resolved?.profile?.uriMode == LaunchUriMode.RETROARCH_CORE &&
            !game.fileName.endsWith(".m3u", ignoreCase = true)
        ) {
            withContext(Dispatchers.IO) {
                val rawPlatformGames = state.rawUnfilteredGames.filter { it.platformId == game.platformId }
                    .ifEmpty { libraryRepo.getRawGamesByPlatform(game.platformId) }
                com.infinityfe.app.storage.RomStorageAndArchiveManager.ensureSilentRetroArchM3uGame(
                    context = container.appContext,
                    game = game,
                    rawPlatformGames = rawPlatformGames
                )
            }
        } else {
            game
        }
        if (state.settings.launchZoomAnimationEnabled && !resumeExistingSession) {
            coordinator.setLaunchIgnitionOverlay(
                com.infinityfe.app.display.LaunchIgnitionOverlayState(
                    gameId = game.id,
                    title = game.title,
                    platformName = platform.displayName,
                    coverArtPath = game.coverArtPath ?: game.heroArtPath,
                    accentHex = platform.accentHex
                )
            )
            delay(350L)
            coordinator.setLaunchIgnitionOverlay(null)
        }
        executeImmediateGameLaunchNow(
            game = launchTargetGame,
            trackedGameId = game.id,
            platform = platform,
            explicitProfileOverride = explicitProfileOverride,
            resumeExistingSession = resumeExistingSession
        )
    }
}

private fun InfinityViewModel.executeImmediateGameLaunchNow(
    game: GameEntity,
    trackedGameId: Long = game.id,
    platform: PlatformEntity,
    explicitProfileOverride: EmulatorProfile?,
    resumeExistingSession: Boolean
) {
    val state = uiState.value
    val primaryDisplayId = state.topology.primaryDisplay?.id
    val hostId = primaryDisplayId ?: 0
    val secondaryDisplayId = resolveTargetSecondaryDisplay(state.topology, hostId)?.id
        ?: state.topology.secondaryDisplay?.id
    val displayTarget = com.infinityfe.app.data.prefs.GameDisplayTarget.fromRaw(game.preferredDisplayTarget)

    val launchOnBottom = state.isDualScreenActive &&
        displayTarget == com.infinityfe.app.data.prefs.GameDisplayTarget.BOTTOM &&
        secondaryDisplayId != null
    val targetDisplayId = when {
        !state.isDualScreenActive -> null
        launchOnBottom -> secondaryDisplayId
        else -> primaryDisplayId
    }
    val (launchCtx, hostDisplayId) = container.resolveLaunchContext(
        preferredDisplayId = if (launchOnBottom) null else primaryDisplayId
    )
    if (launchOnBottom) {
        coordinator.markUserDismissedSecondary(true)
    }

    val result = container.emulatorLauncher.launchGame(
        context = launchCtx,
        game = game,
        platform = platform,
        customEmulators = state.customEmulators,
        targetDisplayId = targetDisplayId,
        hostDisplayId = hostDisplayId,
        explicitProfileOverride = explicitProfileOverride,
        detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds,
        resumeExistingSession = resumeExistingSession
    )

    when (result) {
        is LaunchResult.Success -> {
            InfinityAudioBridge.onGameLaunching()
            container.onExternalGameLaunched()
            container.romScanner.cancelScan()
            container.metadataScraperManager.cancelBatch()
            runCatching { coil.Coil.imageLoader(container.appContext).memoryCache?.clear() }
            if (state.settings.pauseDownloadsDuringGameplay) {
                viewModelScope.launch { downloadManager.pauseActiveDownloadsForGameplay() }
            }
            coordinator.closeLaunchFallback()
            val effectiveDualYield = when (displayTarget) {
                com.infinityfe.app.data.prefs.GameDisplayTarget.TOP -> false
                com.infinityfe.app.data.prefs.GameDisplayTarget.DUAL_YIELD -> true
                com.infinityfe.app.data.prefs.GameDisplayTarget.BOTTOM -> true
                com.infinityfe.app.data.prefs.GameDisplayTarget.AUTO -> result.emulatorUsesDualScreen
            }
            val effectiveAutoYield = when (displayTarget) {
                com.infinityfe.app.data.prefs.GameDisplayTarget.DUAL_YIELD,
                com.infinityfe.app.data.prefs.GameDisplayTarget.BOTTOM -> true
                com.infinityfe.app.data.prefs.GameDisplayTarget.TOP -> false
                com.infinityfe.app.data.prefs.GameDisplayTarget.AUTO -> true
            }

            val pkg = result.packageName.orEmpty()
            if (pkg.isNotBlank()) {
                val nowWall = System.currentTimeMillis()
                val nowElapsed = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(nowWall)
                coordinator.setSuspendedSession(
                    SuspendedEmulatorSession(
                        gameId = trackedGameId,
                        gameTitle = game.title,
                        platformId = platform.id,
                        platformName = platform.displayName,
                        profileId = result.profileId,
                        emulatorName = result.emulatorName,
                        packageName = pkg,
                        isRetroArch = result.isRetroArch,
                        corePath = result.corePath,
                        emulatorUsesDualScreen = effectiveDualYield,
                        launchedAtWallMs = nowWall,
                        launchedAtElapsedMs = nowElapsed
                    )
                )
            }
            val activeChildIdx = if (state.settings.isChildModeActive) {
                state.settings.activeChildProfileIndex
            } else {
                -1
            }
            if (activeChildIdx < 0) {
                viewModelScope.launch {
                    libraryRepo.recordGameLaunch(trackedGameId)
                    if (com.infinityfe.app.data.prefs.GameCompletionStatus.fromRaw(game.completionStatus) ==
                        com.infinityfe.app.data.prefs.GameCompletionStatus.UNPLAYED
                    ) {
                        libraryRepo.setGameCompletionStatus(
                            gameId = trackedGameId,
                            status = com.infinityfe.app.data.prefs.GameCompletionStatus.PLAYING.name
                        )
                    }
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                container.playtimeSessionTracker.startSession(
                    gameId = trackedGameId,
                    title = game.title,
                    platformId = platform.id,
                    emulatorName = result.emulatorName,
                    platformName = platform.displayName,
                    childProfileIndex = activeChildIdx
                )
            }
            coordinator.startGameSession(
                gameId = trackedGameId,
                title = game.title,
                platformId = platform.id,
                platformName = platform.displayName,
                coverArtPath = game.coverArtPath,
                heroArtPath = game.heroArtPath,
                notes = game.notes,
                emulatorName = result.emulatorName,
                emulatorUsesDualScreen = effectiveDualYield,
                companionEnabled = state.settings.companionEnabled,
                autoYieldDualScreenEmulators = effectiveAutoYield,
                childProfileIndex = activeChildIdx
            )
        }
        is LaunchResult.Failure -> {
            pendingRetroArchSwitchRetry = null
            val fallbackCandidates = container.emulatorLauncher.buildFallbackCandidates(
                platform = platform,
                customEmulators = state.customEmulators,
                installedPackages = state.installedPackages,
                excludeProfileId = explicitProfileOverride?.id
            )
            val compatible = EmulatorCatalog.profilesForPlatform(platform.id, state.customEmulators)
            val missingName = result.missingPackage?.let { pkg ->
                compatible.firstOrNull { pkg in it.allCandidatePackages() }?.name
            }
            coordinator.openLaunchFallback(
                LaunchFallbackState(
                    gameId = game.id,
                    gameTitle = game.title,
                    platformId = platform.id,
                    platformName = platform.displayName,
                    failureKind = result.kind,
                    failureReason = result.reason,
                    missingPackage = result.missingPackage,
                    missingEmulatorName = missingName,
                    fallbackCandidates = fallbackCandidates,
                    romVerification = state.detailRomVerification?.takeIf { state.detailGame?.id == game.id }
                )
            )
        }
    }
}

internal fun InfinityViewModel.launchLocalGameByIdImpl(gameId: Long) {
    viewModelScope.launch {
        val game = libraryRepo.getGameById(gameId)
        if (game != null) {
            launchGame(game)
        } else {
            coordinator.postStatus("Local game entry not found; try rescanning library")
        }
    }
}

internal fun InfinityViewModel.launchAndroidAppSmartImpl(
    packageName: String,
    explicitOnBottom: Boolean?
) {
    val app = uiState.value.androidApps.firstOrNull { it.packageName == packageName }
    val onBottom = if (app != null) {
        resolveAppLaunchOnBottomScreen(app, explicitOnBottom)
    } else {
        explicitOnBottom ?: false
    }
    coordinator.closeAppDrawer()
    launchAndroidApp(packageName = packageName, onBottomScreen = onBottom)
}

internal fun InfinityViewModel.launchAndroidAppImpl(packageName: String, onBottomScreen: Boolean) {
    val state = uiState.value
    val hostId = state.topology.primaryDisplay?.id ?: 0
    val secondaryTargetId = resolveTargetSecondaryDisplay(state.topology, hostId)?.id
        ?: state.topology.secondaryDisplay?.id
    val targetDisplayId = when {
        !state.isDualScreenActive -> null
        onBottomScreen -> secondaryTargetId
        else -> hostId
    }
    val (launchCtx, activeHostDisplayId) = container.resolveLaunchContext(
        preferredDisplayId = if (onBottomScreen) null else hostId
    )
    if (onBottomScreen && state.isDualScreenActive && secondaryTargetId != null) {
        coordinator.markUserDismissedSecondary(true)
    }
    val launched = container.emulatorLauncher.launchAndroidApp(
        context = launchCtx,
        packageName = packageName,
        targetDisplayId = targetDisplayId,
        hostDisplayId = activeHostDisplayId
    )
    if (launched) {
        InfinityAudioBridge.onGameLaunching()
        val activeChildIdx = if (state.settings.isChildModeActive) {
            state.settings.activeChildProfileIndex
        } else {
            -1
        }
        val appLabel = state.androidApps.firstOrNull { it.packageName == packageName }?.label
            ?: state.rawUnfilteredAndroidApps.firstOrNull { it.packageName == packageName }?.label
            ?: packageName
        if (!onBottomScreen) {
            container.onExternalGameLaunched()
            if (activeChildIdx >= 0) {
                viewModelScope.launch(Dispatchers.IO) {
                    container.playtimeSessionTracker.startSession(
                        gameId = -1L,
                        title = appLabel,
                        platformId = "android",
                        emulatorName = appLabel,
                        platformName = "Android App",
                        childProfileIndex = activeChildIdx,
                        androidPackageName = packageName
                    )
                }
                coordinator.startGameSession(
                    gameId = -1L,
                    title = appLabel,
                    platformId = "android",
                    platformName = "Android App",
                    coverArtPath = null,
                    heroArtPath = null,
                    notes = "",
                    emulatorName = appLabel,
                    emulatorUsesDualScreen = false,
                    companionEnabled = state.settings.companionEnabled,
                    autoYieldDualScreenEmulators = false,
                    childProfileIndex = activeChildIdx,
                    androidPackageName = packageName
                )
            } else {
                coordinator.markExternalLaunchHandoff()
            }
        }
        if (activeChildIdx < 0) {
            viewModelScope.launch { appsRepo.recordLaunch(packageName) }
        }
    } else {
        coordinator.postStatus("Unable to launch $packageName")
    }
}

internal fun InfinityViewModel.executeAppQuickActionImpl(
    app: AndroidAppInfo,
    action: AppQuickActionItem
) {
    when (action.id) {
        "launch_top" -> {
            coordinator.closeAppDrawerActionMenu()
            launchAndroidAppSmart(app.packageName, explicitOnBottom = false)
        }
        "launch_bottom" -> {
            coordinator.closeAppDrawerActionMenu()
            launchAndroidAppSmart(app.packageName, explicitOnBottom = true)
        }
        "cycle_default" -> {
            val nextMode = when (app.preferredDisplayMode.uppercase()) {
                "AUTO" -> "TOP"
                "TOP" -> "BOTTOM"
                else -> "AUTO"
            }
            setAppPreferredDisplayMode(app.packageName, nextMode)
            coordinator.postStatus("${app.label} default: $nextMode")
        }
        "toggle_favorite" -> {
            toggleAppFavorite(app.packageName)
        }
        "replace_dock_slot" -> {
            val slot = action.slotIndex ?: 0
            coordinator.openAppDrawer(
                controllerFocused = coordinator.state.value.inputMode == InputMode.CONTROLLER,
                assignDockSlot = slot,
                showOnPrimaryTop = coordinator.state.value.appDrawerOnPrimaryTop
            )
        }
        "clear_dock_slot" -> {
            val slot = action.slotIndex ?: return
            setBottomDockSlot(slot, null)
            coordinator.closeAppDrawerActionMenu()
        }
        "pin_next_dock_slot" -> {
            val slot = action.slotIndex ?: 0
            setBottomDockSlot(slot, app.packageName)
            coordinator.closeAppDrawerActionMenu()
        }
        "close" -> {
            coordinator.closeAppDrawerActionMenu()
        }
    }
}

internal fun InfinityViewModel.resetAllPlatformEmulatorOverridesImpl() {
    viewModelScope.launch {
        val updates = uiState.value.platforms
            .filter { it.platform.defaultEmulatorId != null }
            .associate { it.platform.id to null }
        if (updates.isNotEmpty()) {
            libraryRepo.setPlatformDefaultEmulators(updates)
            coordinator.postStatus("Reset ${updates.size} console emulator override(s)")
        } else {
            coordinator.postStatus("All consoles already use auto-detected defaults")
        }
    }
}

internal fun InfinityViewModel.autoDetectAndAssignEmulatorsImpl() {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(5)
    }
    viewModelScope.launch {
        coordinator.postStatus("Scanning RetroArch cores and standalone emulators...")
        val (scan, applied) = container.scanAndAutoAssignEmulators(overwriteExisting = true)
        val summary = when {
            scan.detectedCoreCount > 0 && scan.detectedStandaloneCount > 0 ->
                "Auto-detected ${scan.detectedCoreCount} RetroArch core(s) & ${scan.detectedStandaloneCount} standalone app(s) — assigned ${scan.assignedPlatformCount} console(s)"
            scan.detectedCoreCount > 0 ->
                "Auto-detected ${scan.detectedCoreCount} RetroArch core(s) — assigned ${scan.assignedPlatformCount} console(s)"
            scan.detectedStandaloneCount > 0 ->
                "No RetroArch cores found; detected ${scan.detectedStandaloneCount} standalone app(s) — assigned ${scan.assignedPlatformCount} console(s)"
            scan.hasRetroArchInstalled ->
                "RetroArch detected (cores sandboxed) — pick cores manually or install standalone apps like Azahar or Eden Duo"
            else ->
                "No RetroArch cores or standalone emulators detected ($applied updated)"
        }
        coordinator.postStatus(summary)
    }
}

internal fun InfinityViewModel.assignManualAppToPlatformImpl(platformId: String, app: AndroidAppInfo) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(5)
    }
    viewModelScope.launch {
        val profileId = ensureProfileIdForManualApp(platformId, app)
        libraryRepo.setPlatformDefaultEmulator(platformId, profileId)
        coordinator.postStatus("Assigned ${app.label} to ${platformId.uppercase()}")
    }
}

internal fun InfinityViewModel.assignManualAppToGameImpl(
    gameId: Long,
    platformId: String,
    app: AndroidAppInfo
) {
    viewModelScope.launch {
        val profileId = ensureProfileIdForManualApp(platformId, app)
        libraryRepo.setGameEmulatorOverride(gameId, profileId)
        coordinator.postStatus("Set game override to ${app.label}")
    }
}

internal fun InfinityViewModel.assignManualCoreToPlatformImpl(
    platformId: String,
    corePath: String,
    coreLabel: String?
) {
    if (!uiState.value.settings.onboardingComplete) {
        coordinator.markWizardStepEdited(5)
    }
    viewModelScope.launch {
        val profileId = ensureProfileIdForManualCore(platformId, corePath, coreLabel)
        libraryRepo.setPlatformDefaultEmulator(platformId, profileId)
        val display = coreLabel?.takeIf { it.isNotBlank() } ?: corePath.substringAfterLast('/')
        coordinator.postStatus("Assigned $display to ${platformId.uppercase()}")
    }
}

internal fun InfinityViewModel.assignManualCoreToGameImpl(
    gameId: Long,
    platformId: String,
    corePath: String,
    coreLabel: String?
) {
    viewModelScope.launch {
        val profileId = ensureProfileIdForManualCore(platformId, corePath, coreLabel)
        libraryRepo.setGameEmulatorOverride(gameId, profileId)
        val display = coreLabel?.takeIf { it.isNotBlank() } ?: corePath.substringAfterLast('/')
        coordinator.postStatus("Set game core override to $display")
    }
}

private suspend fun InfinityViewModel.ensureProfileIdForManualApp(
    platformId: String,
    app: AndroidAppInfo
): String {
    val builtInMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
        profile.uriMode != LaunchUriMode.RETROARCH_CORE &&
            app.packageName in profile.allCandidatePackages() &&
            (profile.supportedPlatformIds.isEmpty() || platformId in profile.supportedPlatformIds)
    }
    if (builtInMatch != null) return builtInMatch.id

    val anyCatalogMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
        profile.uriMode != LaunchUriMode.RETROARCH_CORE &&
            app.packageName in profile.allCandidatePackages()
    }
    val cleanPkg = app.packageName.lowercase().replace(Regex("[^a-z0-9]+"), "_")
    val customId = "manual_app_${platformId}_$cleanPkg"
    val entity = CustomEmulatorEntity(
        id = customId,
        name = app.label.ifBlank { app.packageName },
        packageName = app.packageName,
        activityName = anyCatalogMatch?.activityName.orEmpty(),
        action = anyCatalogMatch?.action ?: "android.intent.action.VIEW",
        uriMode = (anyCatalogMatch?.uriMode ?: LaunchUriMode.CONTENT_URI_DATA).name,
        pathExtraKey = anyCatalogMatch?.pathExtraKey,
        corePath = null,
        supportedPlatformIdsCsv = platformId,
        usesDualScreen = anyCatalogMatch?.usesDualScreen ?: (platformId in setOf("nds", "n3ds", "wiiu"))
    )
    libraryRepo.saveCustomEmulator(entity)
    return customId
}

private suspend fun InfinityViewModel.ensureProfileIdForManualCore(
    platformId: String,
    corePath: String,
    coreLabel: String?
): String {
    val base = EmulatorAutoDetector.extractCoreBaseName(corePath)
    val builtInMatch = EmulatorCatalog.builtInProfiles.firstOrNull { profile ->
        profile.uriMode == LaunchUriMode.RETROARCH_CORE &&
            profile.corePath?.let { EmulatorAutoDetector.extractCoreBaseName(it) == base } == true &&
            platformId in profile.supportedPlatformIds
    }
    if (builtInMatch != null) return builtInMatch.id

    val preferredRaPkg = uiState.value.emulatorScanResult.preferredRetroArchPackage
        ?: EmulatorAutoDetector.RETROARCH_PACKAGES.firstOrNull { it in uiState.value.installedPackages }
        ?: "com.retroarch.aarch64"
    val cleanBase = base.ifBlank { "core" }.replace(Regex("[^a-z0-9]+"), "_")
    val customId = "manual_core_${platformId}_$cleanBase"
    val prettyName = coreLabel?.takeIf { it.isNotBlank() }
        ?: "RetroArch (${base.replace('_', ' ').replaceFirstChar { it.uppercase() }})"
    val entity = CustomEmulatorEntity(
        id = customId,
        name = if (prettyName.startsWith("RetroArch", ignoreCase = true)) prettyName else "RetroArch ($prettyName)",
        packageName = preferredRaPkg,
        activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
        action = "android.intent.action.MAIN",
        uriMode = LaunchUriMode.RETROARCH_CORE.name,
        pathExtraKey = null,
        corePath = corePath,
        supportedPlatformIdsCsv = platformId,
        usesDualScreen = false
    )
    libraryRepo.saveCustomEmulator(entity)
    return customId
}
