package com.infinityfe.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.viewModelScope
import com.infinityfe.app.MainActivity
import com.infinityfe.app.data.backup.KidsStatsExcelExporter
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.findMultiDiscSiblings
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.ChildProfileIcon
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.data.prefs.GameDisplayTarget
import com.infinityfe.app.data.prefs.HomeMusicSource
import com.infinityfe.app.data.prefs.KidOsWorld
import com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES
import com.infinityfe.app.data.prefs.ParentalPinHasher
import com.infinityfe.app.data.prefs.PinVerifyOutcome
import com.infinityfe.app.data.prefs.applyMidnightPlaytimeResetIfNeeded
import com.infinityfe.app.data.prefs.encodeCsvPaths
import com.infinityfe.app.data.prefs.parseCsvPaths
import com.infinityfe.app.data.prefs.toggleChildProfile
import com.infinityfe.app.display.ANDROID_APPS_PLATFORM_ID
import com.infinityfe.app.display.FrontendSection
import com.infinityfe.app.display.GameBrowseLayoutMode
import com.infinityfe.app.display.GameSortOrder
import com.infinityfe.app.display.KidShelfTab
import com.infinityfe.app.display.ParentalPinModalRequest
import com.infinityfe.app.display.ParentalPinPurpose
import com.infinityfe.app.display.PreLaunchPromptState
import com.infinityfe.app.display.RouletteModalState
import com.infinityfe.app.display.RouletteScope
import com.infinityfe.app.display.parseCustomFolderId
import com.infinityfe.app.display.resolveTargetSecondaryDisplay
import com.infinityfe.app.domain.AlphabetQuickJumpIndex
import com.infinityfe.app.domain.CrossServiceMatcher
import com.infinityfe.app.domain.ParentalChildSandboxEngine
import com.infinityfe.app.emulator.BiosReadinessChecker
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.retroachievements.RaSubTab
import com.infinityfe.app.scanner.EsdeGamelistXmlCodec
import com.infinityfe.app.storage.LibraryHealthDoctor
import com.infinityfe.app.storage.RomStorageAndArchiveManager
import com.infinityfe.app.storage.SaveVaultManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

internal fun InfinityViewModel.initializePowerFeatureWatchers() {
    // 1. Sync Child Mode lock into DualScreenCoordinator immediately
    viewModelScope.launch {
        settingsRepo.settingsFlow
            .map { it.isChildModeActive }
            .distinctUntilChanged()
            .collect { locked ->
                coordinator.setChildModeLocked(locked)
            }
    }

    // 1b. Evaluate automatic daily midnight screen-time reset on startup
    viewModelScope.launch {
        val snap = runCatching { settingsRepo.settingsFlow.first() }.getOrNull() ?: return@launch
        val today = java.time.LocalDate.now().toEpochDay()
        val (resetProfiles, changed) = applyMidnightPlaytimeResetIfNeeded(
            profiles = snap.childProfiles,
            autoMidnightResetEnabled = snap.childAutoMidnightResetEnabled,
            currentEpochDay = today
        )
        if (changed) {
            settingsRepo.setChildProfiles(resetProfiles)
        }
    }

    // 2. Child Mode 1s Playtime Timer + Safe Volume Cap Enforcer
    viewModelScope.launch {
        settingsRepo.settingsFlow
            .map { it.activeChildProfileIndex }
            .distinctUntilChanged()
            .collectLatest { activeIdx ->
                if (activeIdx !in 0 until MAX_CHILD_PROFILES) {
                    _childPlaytimeStatus.value = null
                    return@collectLatest
                }
                var persistTick = 0
                var sixtySecToastShown = false
                while (true) {
                    val latestSettings = uiState.value.settings
                    val todayEpochDay = java.time.LocalDate.now().toEpochDay()
                    val (midnightProfiles, midnightChanged) = applyMidnightPlaytimeResetIfNeeded(
                        profiles = latestSettings.childProfiles,
                        autoMidnightResetEnabled = latestSettings.childAutoMidnightResetEnabled,
                        currentEpochDay = todayEpochDay
                    )
                    if (midnightChanged) {
                        settingsRepo.setChildProfiles(midnightProfiles)
                    }
                    val profile = (if (midnightChanged) midnightProfiles.getOrNull(activeIdx) else latestSettings.activeChildProfile)
                        ?: break
                    val hasExternalSession = coordinator.state.value.activeSession != null
                    val isDeviceInUse = container.isMainActivityResumed() ||
                        container.isSecondaryActivityResumed() ||
                        hasExternalSession

                    // Enforce Safe Volume Cap on STREAM_MUSIC
                    if (profile.hasVolumeCap) {
                        runCatching {
                            val am = container.appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            if (am != null) {
                                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val clamped = ParentalChildSandboxEngine.clampVolumeIndexForChildProfile(
                                    requestedIndex = curVol,
                                    maxStreamVolume = maxVol,
                                    profile = profile
                                )
                                if (curVol > clamped) {
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
                                }
                            }
                        }
                    }

                    if (!profile.hasPlaytimeLimit) {
                        _childPlaytimeStatus.value = ParentalChildSandboxEngine.evaluatePlaytimeStatus(
                            profile = profile,
                            isExternalSessionRunning = hasExternalSession
                        )
                        sixtySecToastShown = false
                        delay(1000L)
                        continue
                    }

                    val currentRem = profile.remainingSeconds.coerceAtLeast(0L)
                    val nextRem = if (isDeviceInUse && currentRem > 0L) currentRem - 1L else currentRem
                    val effectiveProfile = profile.copy(remainingSeconds = nextRem)
                    val status = ParentalChildSandboxEngine.evaluatePlaytimeStatus(
                        profile = effectiveProfile,
                        isExternalSessionRunning = hasExternalSession
                    )
                    _childPlaytimeStatus.value = status

                    val crossedThreshold = (currentRem > 300L && nextRem <= 300L) ||
                        (currentRem > 60L && nextRem <= 60L) ||
                        (currentRem > 0L && nextRem <= 0L)

                    if (nextRem != currentRem) {
                        persistTick++
                        if (crossedThreshold || persistTick >= 5) {
                            persistTick = 0
                            settingsRepo.updateChildProfile(activeIdx) { it.copy(remainingSeconds = nextRem) }
                        }
                    }

                    if (hasExternalSession && nextRem in 1L..60L && !sixtySecToastShown) {
                        sixtySecToastShown = true
                        withContext(Dispatchers.Main) {
                            runCatching {
                                Toast.makeText(
                                    container.appContext,
                                    "Screen Time: 60 seconds left — Save Your Game!",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    } else if (nextRem > 60L) {
                        sixtySecToastShown = false
                    }

                    if (nextRem <= 0L && hasExternalSession) {
                        endActiveSession()
                        runCatching {
                            val lockIntent = Intent(container.appContext, MainActivity::class.java).apply {
                                addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                                )
                            }
                            container.appContext.startActivity(lockIntent)
                        }
                    }
                    delay(1000L)
                }
            }
    }

    // 3. Active In-Game Companion RetroAchievements Checklist Loader
    viewModelScope.launch {
        combine(
            coordinator.state.map { it.activeSession?.gameId }.distinctUntilChanged(),
            raRepo.state.map { it.isLoggedIn }.distinctUntilChanged()
        ) { sessionGameId, loggedIn ->
            sessionGameId to loggedIn
        }
            .distinctUntilChanged()
            .collectLatest { (sessionGameId, loggedIn) ->
                if (sessionGameId == null || !loggedIn) {
                    _activeSessionRaDetail.value = null
                    return@collectLatest
                }
                var summary = uiState.value.matchedRaByGameId[sessionGameId]
                if (summary == null) {
                    delay(450L)
                    summary = uiState.value.matchedRaByGameId[sessionGameId]
                }
                _activeSessionRaDetail.value = if (summary != null) {
                    raRepo.fetchGameDetailOrNull(summary.gameId)
                } else {
                    null
                }
            }
    }

    // 4. Optional Session Break Timer Watcher
    viewModelScope.launch {
        combine(
            coordinator.state.map { it.activeSession?.startedAtMs }.distinctUntilChanged(),
            settingsRepo.settingsFlow.map { it.sessionBreakTimerMinutes }.distinctUntilChanged()
        ) { startedAtMs, breakMinutes ->
            startedAtMs to breakMinutes
        }.collectLatest { (startedAtMs, breakMinutes) ->
            coordinator.setSessionBreakReminderVisible(false)
            if (startedAtMs == null || breakMinutes <= 0) return@collectLatest
            val targetSeconds = breakMinutes * 60L
            while (true) {
                val active = coordinator.state.value.activeSession ?: break
                val nowWall = System.currentTimeMillis()
                val nowElapsed = runCatching { android.os.SystemClock.elapsedRealtime() }.getOrDefault(nowWall)
                val activeSecs = active.currentActiveSeconds(nowElapsedMs = nowElapsed, nowWallMs = nowWall)
                if (activeSecs >= targetSeconds) {
                    coordinator.setSessionBreakReminderVisible(true)
                    break
                }
                delay(5000L)
            }
        }
    }

    // 5. BIOS & Firmware Readiness Scanner
    viewModelScope.launch(Dispatchers.IO) {
        combine(
            settingsRepo.settingsFlow
                .map { Triple(it.romRootPath, it.secondaryRomRootPath, it.mediaRootPath) }
                .distinctUntilChanged(),
            libraryRepo.platformsWithCount
                .map { list -> list.map { it.platform.id } }
                .distinctUntilChanged()
        ) { _, platformIds ->
            platformIds
        }.collectLatest { platformIds ->
            val currentSettings = settingsRepo.settingsFlow.first()
            val biosDirs = BiosReadinessChecker.defaultBiosDirectories(currentSettings)
            _biosReadinessByPlatform.value = BiosReadinessChecker.scanAllPlatforms(platformIds, biosDirs)
        }
    }

    // 6. Lightweight Startup Folder-Delta Auto-Scan
    viewModelScope.launch(Dispatchers.IO) {
        val initialSettings = settingsRepo.settingsFlow.first { it.onboardingComplete }
        delay(1200L)
        if (container.romScanner.progress.value.isScanning) return@launch
        val platforms = libraryRepo.getAllPlatforms()
        val fp = EsdeGamelistXmlCodec.computeRomRootsDeltaFingerprint(initialSettings, platforms)
        if (fp.isNotBlank() && fp != initialSettings.lastFolderDeltaFingerprint) {
            val hadPreviousBaseline = initialSettings.lastFolderDeltaFingerprint.isNotBlank()
            settingsRepo.setLastFolderDeltaFingerprint(fp)
            if (hadPreviousBaseline && !container.romScanner.progress.value.isScanning) {
                triggerLibraryScan(forceFullRescan = false)
            }
        }
    }

    // 7. Game Details Modal Extras (Multi-Disc Siblings & Matched Gameplay Screenshots)
    viewModelScope.launch {
        coordinator.state
            .map { it.detailModalGameId }
            .distinctUntilChanged()
            .collectLatest { detailId ->
                if (detailId == null) {
                    _detailMultiDiscSiblings.value = emptyList()
                    _detailGameplayScreenshots.value = emptyList()
                    return@collectLatest
                }
                val (siblings, screenshots) = withContext(Dispatchers.IO) {
                    val stateSnap = uiState.value
                    val game = stateSnap.rawUnfilteredGames.firstOrNull { it.id == detailId }
                        ?: libraryRepo.getGameById(detailId)
                        ?: return@withContext emptyList<com.infinityfe.app.data.db.MultiDiscEntry>() to emptyList<String>()
                    val rawPlatformGames = libraryRepo.getRawGamesByPlatform(game.platformId)
                    val discs = findMultiDiscSiblings(game, rawPlatformGames)
                    val shots = RomStorageAndArchiveManager.findMatchedGameplayScreenshots(
                        game = game,
                        settings = stateSnap.settings
                    )
                    discs to shots
                }
                _detailMultiDiscSiblings.value = siblings
                _detailGameplayScreenshots.value = screenshots
            }
    }
}

// --- Per-Console View Layout & Sort Memory ---

internal fun InfinityViewModel.rememberCurrentConsoleBrowsePrefs() {
    val coord = coordinator.state.value
    val consoleId = coord.openedConsoleId ?: return
    if (consoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(consoleId) != null) return
    val layoutName = coord.gameBrowseLayoutMode.name
    val sortName = coord.sortOrder.name
    viewModelScope.launch {
        settingsRepo.updateConsoleBrowseMemory(
            consoleId = consoleId,
            layoutModeName = layoutName,
            sortOrderName = sortName
        )
    }
}

internal fun InfinityViewModel.restoreConsoleBrowsePrefsFor(consoleId: String) {
    if (consoleId == ANDROID_APPS_PLATFORM_ID || parseCustomFolderId(consoleId) != null) return
    val mem = uiState.value.settings.consoleBrowseMemory[consoleId] ?: return
    mem.layoutModeName?.let { rawLayout ->
        runCatching { GameBrowseLayoutMode.valueOf(rawLayout) }.getOrNull()?.let { mode ->
            coordinator.setGameBrowseLayoutMode(mode)
        }
    }
    mem.sortOrderName?.let { rawSort ->
        runCatching { GameSortOrder.valueOf(rawSort) }.getOrNull()?.let { order ->
            coordinator.setSortOrder(order)
        }
    }
}

// --- A–Z Quick-Jump & Fast Shoulder Page Skip ---

fun InfinityViewModel.jumpToAlphabetBucket(firstIndex: Int) {
    val state = uiState.value
    coordinator.setActiveOverlayModal(null)
    if (firstIndex < 0) return
    when (state.coordinator.activeSection) {
        FrontendSection.ROMM_SERVER -> {
            val target = state.displayedRommRoms.getOrNull(firstIndex) ?: return
            selectRommRom(target.id)
        }
        else -> {
            val target = state.displayedGames.getOrNull(firstIndex) ?: return
            selectGame(target.id)
        }
    }
}

internal fun InfinityViewModel.fastSkipGameListPage(forward: Boolean): com.infinityfe.app.ui.input.ClampedStepOutcome {
    val state = uiState.value
    val pageSize = if (state.coordinator.gameBrowseLayoutMode == GameBrowseLayoutMode.COMPACT_LIST) 6 else 10
    return when (state.coordinator.activeSection) {
        FrontendSection.LOCAL_LIBRARY -> {
            val games = state.displayedGames
            if (games.isEmpty()) return com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
            val curIdx = games.indexOfFirst { it.id == state.selectedGame?.id }.coerceAtLeast(0)
            val nextIdx = if (games.size <= pageSize) {
                if (forward) games.lastIndex else 0
            } else {
                com.infinityfe.app.domain.AlphabetQuickJumpIndex.resolveFastPageSkipIndex(
                    currentIndex = curIdx,
                    totalSize = games.size,
                    pageSize = pageSize,
                    forward = forward
                )
            }
            if (nextIdx == curIdx) {
                com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
            } else {
                coordinator.selectGame(games[nextIdx].id)
                com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
            }
        }
        FrontendSection.ROMM_SERVER -> {
            val roms = state.displayedRommRoms
            if (roms.isEmpty()) return com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
            val curIdx = roms.indexOfFirst { it.id == state.rommState.selectedRom?.id }.coerceAtLeast(0)
            val nextIdx = if (roms.size <= pageSize) {
                if (forward) roms.lastIndex else 0
            } else {
                com.infinityfe.app.domain.AlphabetQuickJumpIndex.resolveFastPageSkipIndex(
                    currentIndex = curIdx,
                    totalSize = roms.size,
                    pageSize = pageSize,
                    forward = forward
                )
            }
            if (nextIdx == curIdx) {
                if (forward && state.rommState.canLoadMore) {
                    loadMoreRommRoms()
                    com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
                } else {
                    com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY
                }
            } else {
                selectRommRom(roms[nextIdx].id)
                if (nextIdx >= roms.lastIndex - 4 && state.rommState.canLoadMore) {
                    loadMoreRommRoms()
                }
                com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
            }
        }
        else -> com.infinityfe.app.ui.input.ClampedStepOutcome.EMPTY
    }
}

// --- "Surprise Me" Random Game Roulette & Quick Resume ---

fun InfinityViewModel.openSurpriseMeRoulette(initialScope: RouletteScope = RouletteScope.CURRENT_VIEW) {
    val candidates = resolveRouletteCandidates(initialScope)
    val effectiveScope = if (candidates.isNotEmpty()) initialScope else RouletteScope.ALL_GAMES
    val finalCandidates = if (candidates.isNotEmpty()) candidates else resolveRouletteCandidates(RouletteScope.ALL_GAMES)
    if (finalCandidates.isEmpty()) {
        coordinator.postStatus("No games available to spin yet")
        return
    }
    val picked = finalCandidates[Random.nextInt(finalCandidates.size)]
    coordinator.setRouletteModalState(
        RouletteModalState(
            scope = effectiveScope,
            candidateIds = finalCandidates.map { it.id },
            pickedGameId = picked.id,
            spinNonce = 1
        )
    )
}

fun InfinityViewModel.spinSurpriseMeRoulette(explicitScope: RouletteScope? = null) {
    val current = uiState.value.coordinator.rouletteModalState
    val scope = explicitScope ?: current?.scope ?: RouletteScope.CURRENT_VIEW
    val candidates = resolveRouletteCandidates(scope)
    if (candidates.isEmpty()) {
        coordinator.setRouletteModalState(
            RouletteModalState(
                scope = scope,
                candidateIds = emptyList(),
                pickedGameId = null,
                spinNonce = (current?.spinNonce ?: 0) + 1
            )
        )
        return
    }
    val prevPicked = current?.pickedGameId
    val pool = if (candidates.size > 1 && prevPicked != null) {
        candidates.filter { it.id != prevPicked }.ifEmpty { candidates }
    } else {
        candidates
    }
    val picked = pool[Random.nextInt(pool.size)]
    coordinator.setRouletteModalState(
        RouletteModalState(
            scope = scope,
            candidateIds = candidates.map { it.id },
            pickedGameId = picked.id,
            spinNonce = (current?.spinNonce ?: 0) + 1
        )
    )
}

fun InfinityViewModel.closeSurpriseMeRoulette() {
    coordinator.setRouletteModalState(null)
}

private fun InfinityViewModel.resolveRouletteCandidates(scope: RouletteScope): List<GameEntity> {
    val state = uiState.value
    return when (scope) {
        RouletteScope.CURRENT_VIEW -> state.displayedGames.ifEmpty { state.allGames }
        RouletteScope.UNPLAYED -> state.allGames.filter {
            it.launchCount == 0 &&
                it.playtimeSeconds == 0L &&
                GameCompletionStatus.fromRaw(it.completionStatus) == GameCompletionStatus.UNPLAYED
        }
        RouletteScope.FAVORITES -> state.allGames.filter { it.isFavorite }
        RouletteScope.ALL_GAMES -> state.allGames
    }
}

fun InfinityViewModel.resumeLastPlayedGame() {
    val state = uiState.value
    val recent = state.allGames
        .filter { it.lastPlayedAt > 0L }
        .maxByOrNull { it.lastPlayedAt }
    if (recent == null) {
        coordinator.postStatus("No recently played game yet")
        return
    }
    coordinator.setActiveOverlayModal(null)
    launchGame(recent)
}

// --- Pre-Launch Prompt & Launch Command Inspector ---

fun InfinityViewModel.dismissPreLaunchPrompt() {
    coordinator.setPreLaunchPrompt(null)
}

fun InfinityViewModel.confirmPreLaunchPrompt(optionIndex: Int) {
    val state = uiState.value
    val prompt = state.coordinator.preLaunchPrompt ?: return
    coordinator.setPreLaunchPrompt(null)

    when (prompt) {
        is PreLaunchPromptState.LowBatteryWarning -> {
            if (optionIndex == 0) {
                val game = state.rawUnfilteredGames.firstOrNull { it.id == prompt.gameId }
                    ?: state.allGames.firstOrNull { it.id == prompt.gameId }
                    ?: return
                val override = prompt.explicitProfileOverrideId?.let {
                    EmulatorCatalog.findById(it, state.customEmulators)
                }
                launchGameImpl(
                    game = game,
                    explicitProfileOverride = override,
                    bypassBatteryWarning = true
                )
            }
        }
        is PreLaunchPromptState.MultiDiscPicker -> {
            val override = prompt.explicitProfileOverrideId?.let {
                EmulatorCatalog.findById(it, state.customEmulators)
            }
            if (optionIndex in prompt.discs.indices) {
                val disc = prompt.discs[optionIndex]
                viewModelScope.launch {
                    val discGame = libraryRepo.getGameById(disc.gameId) ?: return@launch
                    launchGameImpl(
                        game = discGame,
                        explicitProfileOverride = override,
                        bypassBatteryWarning = true,
                        bypassMultiDiscPicker = true
                    )
                }
            } else if (optionIndex == prompt.discs.size) {
                // Option after Disc 1..N: Generate & Launch .M3U Playlist
                generateMultiDiscM3u(prompt.primaryGameId, launchAfterCreate = true, overrideProfileId = prompt.explicitProfileOverrideId)
            }
        }
        is PreLaunchPromptState.StandaloneZipExtract -> {
            val game = state.rawUnfilteredGames.firstOrNull { it.id == prompt.gameId }
                ?: state.allGames.firstOrNull { it.id == prompt.gameId }
                ?: return
            val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == game.platformId }?.platform
                ?: state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
                ?: return
            val override = prompt.explicitProfileOverrideId?.let {
                EmulatorCatalog.findById(it, state.customEmulators)
            }
            when (optionIndex) {
                0 -> {
                    if (_isBusyStorageOperation.value) return
                    _isBusyStorageOperation.value = true
                    coordinator.postStatus("Extracting ${prompt.fileName} into folder...")
                    viewModelScope.launch {
                        try {
                            val result = RomStorageAndArchiveManager.extractZipArchiveInFolder(
                                game = game,
                                platform = platform,
                                libraryRepository = libraryRepo
                            )
                            result.fold(
                                onSuccess = { extractedGame ->
                                    coordinator.postStatus("Extracted ${extractedGame.fileName} — launching...")
                                    launchGameImpl(
                                        game = extractedGame,
                                        explicitProfileOverride = override,
                                        bypassBatteryWarning = true,
                                        bypassZipExtractPrompt = true,
                                        bypassMultiDiscPicker = true
                                    )
                                },
                                onFailure = { err ->
                                    coordinator.postStatus("ZIP extract failed: ${err.localizedMessage ?: "error"}")
                                }
                            )
                        } finally {
                            _isBusyStorageOperation.value = false
                        }
                    }
                }
                1 -> {
                    launchGameImpl(
                        game = game,
                        explicitProfileOverride = override,
                        bypassBatteryWarning = true,
                        bypassZipExtractPrompt = true,
                        bypassMultiDiscPicker = true
                    )
                }
            }
        }
    }
}

fun InfinityViewModel.openLaunchCommandInspector(gameId: Long) {
    val state = uiState.value
    val game = state.rawUnfilteredGames.firstOrNull { it.id == gameId }
        ?: state.allGames.firstOrNull { it.id == gameId }
        ?: return
    val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: return
    val primaryDisplayId = state.topology.primaryDisplay?.id
    val hostId = primaryDisplayId ?: 0
    val secondaryDisplayId = resolveTargetSecondaryDisplay(state.topology, hostId)?.id
        ?: state.topology.secondaryDisplay?.id
    val displayTarget = GameDisplayTarget.fromRaw(game.preferredDisplayTarget)
    val launchOnBottom = state.isDualScreenActive &&
        displayTarget == GameDisplayTarget.BOTTOM &&
        secondaryDisplayId != null
    val targetDisplayId = when {
        !state.isDualScreenActive -> null
        launchOnBottom -> secondaryDisplayId
        else -> primaryDisplayId
    }

    viewModelScope.launch {
        val inspection = withContext(Dispatchers.IO) {
            container.emulatorLauncher.inspectLaunchCommand(
                context = container.appContext,
                game = game,
                platform = platform,
                customEmulators = state.customEmulators,
                targetDisplayId = targetDisplayId,
                hostDisplayId = hostId,
                detectedCoreProfileIds = state.emulatorScanResult.detectedCoreProfileIds
            )
        }
        if (inspection != null) {
            coordinator.setLaunchCommandInspection(inspection)
        } else {
            coordinator.postStatus("No emulator profile assigned for ${platform.displayName}")
        }
    }
}

fun InfinityViewModel.closeLaunchCommandInspector() {
    coordinator.setLaunchCommandInspection(null)
}

// --- Backlog Completion Status, Inline Metadata, Display Target, RetroArch Config, Reference Maps & File Ops ---

fun InfinityViewModel.cycleFilterCompletionStatus() {
    coordinator.cycleFilterCompletionStatus()
}

fun InfinityViewModel.setFilterCompletionStatus(status: GameCompletionStatus?) {
    coordinator.setFilterCompletionStatus(status)
}

fun InfinityViewModel.setGameCompletionStatus(gameId: Long, status: GameCompletionStatus) {
    viewModelScope.launch {
        libraryRepo.setGameCompletionStatus(gameId, status.name)
        coordinator.postStatus("Marked as ${status.displayLabel}")
    }
}

fun InfinityViewModel.saveGameCustomMetadata(
    gameId: Long,
    title: String,
    sortTitle: String,
    genre: String?,
    releaseDate: String?,
    developer: String?,
    region: String?
) {
    if (uiState.value.settings.isDestructiveActionsLocked) {
        coordinator.postStatus("Unlock Guest / Child Mode before editing metadata")
        return
    }
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        coordinator.postStatus("Game title cannot be blank")
        return
    }
    viewModelScope.launch {
        libraryRepo.updateGameCustomMetadata(
            gameId = gameId,
            title = cleanTitle,
            sortTitle = sortTitle.trim().ifBlank { cleanTitle.lowercase() },
            genre = genre,
            releaseDate = releaseDate,
            developer = developer,
            region = region,
            isCustomized = true
        )
        coordinator.postStatus("Saved custom metadata for \"$cleanTitle\"")
    }
}

fun InfinityViewModel.setGamePreferredDisplayTarget(gameId: Long, target: GameDisplayTarget) {
    viewModelScope.launch {
        libraryRepo.setGamePreferredDisplayTarget(gameId, target.name)
        coordinator.postStatus("Launch screen: ${target.displayLabel}")
    }
}

fun InfinityViewModel.setGameRetroArchConfigPath(gameId: Long, configPath: String?) {
    viewModelScope.launch {
        libraryRepo.setGameRetroArchConfigPath(gameId, configPath)
        val label = configPath?.trim()?.takeIf { it.isNotEmpty() } ?: "RetroArch default"
        coordinator.postStatus("RetroArch config: $label")
    }
}

fun InfinityViewModel.attachGameReferenceImageFromUri(gameId: Long, uri: Uri) {
    viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val game = libraryRepo.getGameById(gameId)
                    ?: throw IllegalStateException("Game not found")
                val mapsDir = File(container.appContext.filesDir, "reference_maps")
                if (!mapsDir.exists()) mapsDir.mkdirs()
                val mime = container.appContext.contentResolver.getType(uri).orEmpty().lowercase()
                val ext = when {
                    mime.contains("webp") -> "webp"
                    mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                    else -> "png"
                }
                val outFile = File(mapsDir, "ref_${gameId}_${System.currentTimeMillis()}.$ext")
                container.appContext.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Could not read selected image")
                val existing = parseCsvPaths(game.referenceImagePathsCsv)
                val updatedCsv = encodeCsvPaths(existing + outFile.absolutePath)
                libraryRepo.setGameReferenceImagePathsCsv(gameId, updatedCsv)
                outFile.name
            }
        }
        result.fold(
            onSuccess = { coordinator.postStatus("Attached map / guide image") },
            onFailure = { err -> coordinator.postStatus("Failed to attach image: ${err.localizedMessage ?: "error"}") }
        )
    }
}

fun InfinityViewModel.removeGameReferenceImage(gameId: Long, pathToRemove: String) {
    viewModelScope.launch(Dispatchers.IO) {
        val game = libraryRepo.getGameById(gameId) ?: return@launch
        val updated = parseCsvPaths(game.referenceImagePathsCsv).filterNot { it == pathToRemove }
        libraryRepo.setGameReferenceImagePathsCsv(gameId, encodeCsvPaths(updated))
        runCatching {
            val file = File(pathToRemove)
            val mapsRoot = File(container.appContext.filesDir, "reference_maps").canonicalPath
            if (file.isFile && file.canonicalPath.startsWith(mapsRoot)) {
                file.delete()
            }
        }
    }
}

fun InfinityViewModel.moveDetailGameBetweenRoots(gameId: Long) {
    val state = uiState.value
    if (state.settings.isDestructiveActionsLocked) {
        coordinator.postStatus("Unlock Guest / Child Mode before moving ROM files")
        return
    }
    if (_isBusyStorageOperation.value) return
    val game = state.rawUnfilteredGames.firstOrNull { it.id == gameId }
        ?: state.allGames.firstOrNull { it.id == gameId }
        ?: return
    val platform = state.rawUnfilteredPlatforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: state.platforms.firstOrNull { it.platform.id == game.platformId }?.platform
        ?: return

    _isBusyStorageOperation.value = true
    coordinator.postStatus("Moving ${game.fileName}...")
    viewModelScope.launch {
        try {
            val outcome = RomStorageAndArchiveManager.moveGameBetweenRoots(
                game = game,
                platform = platform,
                settings = state.settings,
                libraryRepository = libraryRepo
            )
            outcome.fold(
                onSuccess = { res ->
                    coordinator.postStatus("Moved to ${res.destinationTier.badgeLabel} (${res.newPath})")
                },
                onFailure = { err ->
                    coordinator.postStatus("Move failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

fun InfinityViewModel.deleteGameRomAndRecord(gameId: Long) {
    val state = uiState.value
    if (state.settings.isDestructiveActionsLocked) {
        coordinator.postStatus("Unlock Guest / Child Mode before deleting ROMs")
        return
    }
    if (_isBusyStorageOperation.value) return
    _isBusyStorageOperation.value = true
    viewModelScope.launch {
        try {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            val outcome = RomStorageAndArchiveManager.deleteRomFileAndRecord(
                context = container.appContext,
                game = game,
                libraryRepository = libraryRepo
            )
            outcome.fold(
                onSuccess = { deletedName ->
                    if (coordinator.state.value.detailModalGameId == gameId) {
                        closeDetails()
                    }
                    coordinator.postStatus("Deleted $deletedName")
                },
                onFailure = { err ->
                    coordinator.postStatus("Delete failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

fun InfinityViewModel.generateMultiDiscM3u(
    gameId: Long,
    launchAfterCreate: Boolean = false,
    overrideProfileId: String? = null
) {
    if (_isBusyStorageOperation.value) return
    _isBusyStorageOperation.value = true
    viewModelScope.launch {
        try {
            val game = libraryRepo.getGameById(gameId) ?: return@launch
            val rawGames = libraryRepo.getRawGamesByPlatform(game.platformId)
            val siblings = findMultiDiscSiblings(game, rawGames)
            val result = RomStorageAndArchiveManager.generateM3uPlaylist(
                primaryGame = game,
                siblings = siblings,
                libraryRepository = libraryRepo
            )
            result.fold(
                onSuccess = { m3uGame ->
                    val rawAll = libraryRepo.getRawGamesByPlatform(game.platformId)
                    _detailMultiDiscSiblings.value = findMultiDiscSiblings(game, rawAll)
                    coordinator.postStatus("Created playlist ${m3uGame.fileName}")
                    if (launchAfterCreate) {
                        val override = overrideProfileId?.let {
                            EmulatorCatalog.findById(it, uiState.value.customEmulators)
                        }
                        launchGameImpl(
                            game = m3uGame,
                            explicitProfileOverride = override,
                            bypassBatteryWarning = true,
                            bypassMultiDiscPicker = true
                        )
                    }
                },
                onFailure = { err ->
                    coordinator.postStatus("M3U failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

// --- RomM Multi-Game Batch Queue, RomM Favorites/Collections Import & RA Deep-Jump ---

fun InfinityViewModel.toggleRommBatchSelection(romId: Int) {
    coordinator.toggleRommBatchSelection(romId)
}

fun InfinityViewModel.clearRommBatchSelection() {
    coordinator.clearRommBatchSelection()
}

fun InfinityViewModel.enqueueSelectedRommBatchDownloads() {
    val state = uiState.value
    val selectedIds = state.coordinator.selectedRommBatchIds
    if (selectedIds.isEmpty()) return
    val baseUrl = state.rommState.serverUrl
    if (baseUrl.isBlank()) {
        coordinator.postStatus("Connect to a RomM server first")
        return
    }
    val romsById = (state.rommState.roms + state.displayedRommRoms).distinctBy { it.id }.associateBy { it.id }
    val romsToQueue = selectedIds.mapNotNull { romsById[it] }
    if (romsToQueue.isEmpty()) {
        coordinator.clearRommBatchSelection()
        return
    }
    coordinator.clearRommBatchSelection()
    viewModelScope.launch {
        val localPlatforms = state.rawUnfilteredPlatforms.map { it.platform }
            .ifEmpty { state.platforms.map { it.platform } }
        romsToQueue.forEach { rom ->
            downloadManager.enqueueDownload(
                rom = rom,
                baseUrl = baseUrl,
                authHeader = state.rommState.authHeader,
                settings = state.settings,
                platforms = localPlatforms
            )
        }
        coordinator.postStatus("Queued ${romsToQueue.size} RomM download(s)")
    }
}

fun InfinityViewModel.importRommFavoritesAndCollections() {
    val state = uiState.value
    val baseUrl = state.rommState.serverUrl
    val authHeader = state.rommState.authHeader.orEmpty()
    if (!state.rommState.isConnected || baseUrl.isBlank() || authHeader.isBlank()) {
        coordinator.postStatus("Connect to your RomM server first")
        return
    }
    coordinator.postStatus("Syncing RomM Favorites & Collections...")
    viewModelScope.launch {
        val localPlatforms = state.rawUnfilteredPlatforms.map { it.platform }
            .ifEmpty { libraryRepo.getAllPlatforms() }
        val localGames = state.rawUnfilteredGames.ifEmpty { libraryRepo.getAllGames() }
        val result = CrossServiceMatcher.importRommFavoritesAndCollections(
            client = container.rommClient,
            baseUrl = baseUrl,
            authHeader = authHeader,
            remoteCollections = state.rommState.collections,
            localGames = localGames,
            localPlatforms = localPlatforms,
            libraryRepository = libraryRepo
        )
        result.fold(
            onSuccess = { summary ->
                coordinator.postStatus(
                    "Imported ${summary.favoritesMatchedCount} favorite(s) & ${summary.collectionsImportedCount} collection(s)"
                )
            },
            onFailure = { err ->
                coordinator.postStatus("RomM sync failed: ${err.localizedMessage ?: "error"}")
            }
        )
    }
}

fun InfinityViewModel.openMatchedRaGameInAchievementsTab(raGameId: Int) {
    if (uiState.value.settings.isChildModeActive) return
    closeDetails()
    coordinator.selectSection(FrontendSection.RETRO_ACHIEVEMENTS)
    raRepo.selectSubTab(RaSubTab.MY_GAMES)
    coordinator.highlightRaGame(raGameId)
    selectRaGame(raGameId)
}

// --- Save Vault, Library Health Doctor, ES-DE Export & Display/Audio Settings ---

fun InfinityViewModel.exportSaveVaultZipToUri(uri: Uri) {
    if (_isBusyStorageOperation.value) return
    _isBusyStorageOperation.value = true
    coordinator.postStatus("Packing Save File Vault ZIP...")
    viewModelScope.launch {
        try {
            val dirs = SaveVaultManager.resolveActiveSaveDirectories(uiState.value.settings)
            val result = withContext(Dispatchers.IO) {
                val out = container.appContext.contentResolver.openOutputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open output file"))
                out.use { stream ->
                    SaveVaultManager.exportSaveFoldersToZip(stream, dirs)
                }
            }
            result.fold(
                onSuccess = { summary ->
                    val mb = "%.1f".format(java.util.Locale.US, summary.totalBytes / (1024f * 1024f))
                    coordinator.postStatus("Exported ${summary.exportedFileCount} save file(s) ($mb MB)")
                },
                onFailure = { err ->
                    coordinator.postStatus("Save Vault export failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

fun InfinityViewModel.restoreSaveVaultZipFromUri(uri: Uri) {
    if (uiState.value.settings.isDestructiveActionsLocked) {
        coordinator.postStatus("Unlock Guest / Child Mode before restoring save archives")
        return
    }
    if (_isBusyStorageOperation.value) return
    _isBusyStorageOperation.value = true
    coordinator.postStatus("Restoring Save Vault ZIP...")
    viewModelScope.launch {
        try {
            val baseDest = uiState.value.settings.mediaRootPath?.takeIf { it.isNotBlank() }?.let { File(it, "RestoredSaves") }
                ?: uiState.value.settings.romRootPath?.takeIf { it.isNotBlank() }?.let { File(it, "RestoredSaves") }
                ?: File(container.appContext.getExternalFilesDir(null) ?: container.appContext.filesDir, "RestoredSaves")
            val result = withContext(Dispatchers.IO) {
                val input = container.appContext.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open ZIP archive"))
                input.use { stream ->
                    SaveVaultManager.restoreSaveFoldersFromZip(stream, baseDest)
                }
            }
            result.fold(
                onSuccess = { summary ->
                    coordinator.postStatus("Restored ${summary.restoredFileCount} file(s) to ${summary.destinationPath}")
                },
                onFailure = { err ->
                    coordinator.postStatus("Save Vault restore failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

fun InfinityViewModel.setSaveVaultFoldersCsv(pathsCsv: String) {
    viewModelScope.launch {
        settingsRepo.setSaveVaultFoldersCsv(pathsCsv)
        coordinator.postStatus("Updated Save Vault folder list")
    }
}

fun InfinityViewModel.runLibraryHealthAudit() {
    if (_isAuditingLibraryHealth.value) return
    _isAuditingLibraryHealth.value = true
    viewModelScope.launch {
        try {
            val rawGames = libraryRepo.getAllRawGames()
            val platformsById = libraryRepo.getAllPlatforms().associateBy { it.id }
            val report = LibraryHealthDoctor.auditLibraryHealth(
                context = container.appContext,
                allRawGames = rawGames,
                platformsById = platformsById
            )
            _libraryHealthReport.value = report
            coordinator.postStatus(
                if (report.isHealthy) "Library Health: 100% clean (${report.totalGamesAudited} ROMs)"
                else "Health Check: ${report.missingRomGames.size} missing, ${report.duplicateGroups.size} duplicate group(s), ${report.orphanedArtworkFiles.size} orphan art file(s)"
            )
        } finally {
            _isAuditingLibraryHealth.value = false
        }
    }
}

fun InfinityViewModel.cleanMissingRomsFromAudit() {
    if (uiState.value.settings.isDestructiveActionsLocked) return
    val report = _libraryHealthReport.value ?: return
    if (report.missingRomGames.isEmpty()) return
    viewModelScope.launch {
        val removed = LibraryHealthDoctor.cleanMissingRomEntries(
            missingGames = report.missingRomGames,
            libraryRepository = libraryRepo
        )
        coordinator.postStatus("Removed $removed missing ROM entry(s)")
        runLibraryHealthAudit()
    }
}

fun InfinityViewModel.purgeOrphanedArtworkFromAudit() {
    if (uiState.value.settings.isDestructiveActionsLocked) return
    val report = _libraryHealthReport.value ?: return
    if (report.orphanedArtworkFiles.isEmpty()) return
    viewModelScope.launch {
        val (deleted, freedBytes) = LibraryHealthDoctor.purgeOrphanedArtwork(report.orphanedArtworkFiles)
        val mb = "%.1f".format(java.util.Locale.US, freedBytes / (1024f * 1024f))
        coordinator.postStatus("Purged $deleted orphaned art file(s) ($mb MB freed)")
        runLibraryHealthAudit()
    }
}

fun InfinityViewModel.exportEsdeGamelistsNow() {
    if (_isBusyStorageOperation.value) return
    _isBusyStorageOperation.value = true
    viewModelScope.launch {
        try {
            val state = uiState.value
            val platforms = libraryRepo.getAllPlatforms()
            val games = libraryRepo.getAllGames()
            val result = EsdeGamelistXmlCodec.exportAllPlatformGamelists(
                settings = state.settings,
                platforms = platforms,
                allGames = games
            )
            result.fold(
                onSuccess = { summary ->
                    coordinator.postStatus(
                        "Exported ${summary.exportedGameCount} games across ${summary.exportedPlatformCount} console gamelist.xml files"
                    )
                },
                onFailure = { err ->
                    coordinator.postStatus("ES-DE export failed: ${err.localizedMessage ?: "error"}")
                }
            )
        } finally {
            _isBusyStorageOperation.value = false
        }
    }
}

fun InfinityViewModel.setLaunchZoomAnimationEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setLaunchZoomAnimationEnabled(enabled) }
}

fun InfinityViewModel.setHomeMusicSource(source: HomeMusicSource) {
    viewModelScope.launch { settingsRepo.setHomeMusicSource(source) }
}

fun InfinityViewModel.setCustomMusicFolderFromTreeUri(uri: Uri) {
    runCatching {
        container.appContext.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }
    viewModelScope.launch {
        settingsRepo.setCustomMusicFolderPath(uri.toString())
        settingsRepo.setHomeMusicSource(HomeMusicSource.CUSTOM_FOLDER)
        settingsRepo.setHomeMusicEnabled(true)
        coordinator.postStatus("Selected custom background music folder")
    }
}

fun InfinityViewModel.setCustomMusicFolderPathDirect(path: String?) {
    viewModelScope.launch {
        settingsRepo.setCustomMusicFolderPath(path)
        if (!path.isNullOrBlank()) {
            settingsRepo.setHomeMusicSource(HomeMusicSource.CUSTOM_FOLDER)
        } else {
            settingsRepo.setHomeMusicSource(HomeMusicSource.BUILT_IN_SYNTH)
        }
    }
}

fun InfinityViewModel.clearCustomMusicFolder() {
    viewModelScope.launch {
        settingsRepo.setCustomMusicFolderPath(null)
        settingsRepo.setHomeMusicSource(HomeMusicSource.BUILT_IN_SYNTH)
        coordinator.postStatus("Switched back to built-in Lounge Synth")
    }
}

fun InfinityViewModel.setAmoledSaverTimeoutMinutes(minutes: Int) {
    viewModelScope.launch { settingsRepo.setAmoledSaverTimeoutMinutes(minutes) }
}

fun InfinityViewModel.setNightModeDimEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setNightModeDimEnabled(enabled) }
}

fun InfinityViewModel.setSessionBreakTimerMinutes(minutes: Int) {
    viewModelScope.launch { settingsRepo.setSessionBreakTimerMinutes(minutes) }
}

fun InfinityViewModel.dismissSessionBreakReminder() {
    coordinator.setSessionBreakReminderVisible(false)
}

fun InfinityViewModel.setCompanionOverviewShowStats(showStats: Boolean) {
    coordinator.setCompanionOverviewShowStats(showStats)
}

fun InfinityViewModel.setInGameCompanionTabIndex(index: Int) {
    coordinator.setInGameCompanionTabIndex(index)
}

fun InfinityViewModel.setAmoledBlackoutActive(active: Boolean) {
    coordinator.setAmoledBlackoutActive(active)
}

// --- Guest Mode Lock & Multi-Profile Parental Child Mode ---

fun InfinityViewModel.setGuestModeLocked(locked: Boolean) {
    viewModelScope.launch {
        settingsRepo.setGuestModeLocked(locked)
        coordinator.postStatus(
            if (locked) "Guest Mode Lock ON — destructive edits hidden (unlock with L1+R1+Select+Start)"
            else "Guest Mode Lock OFF"
        )
    }
}

fun InfinityViewModel.toggleGuestModeViaChord() {
    if (uiState.value.settings.isChildModeActive) return
    val next = !uiState.value.settings.guestModeLocked
    setGuestModeLocked(next)
}

fun InfinityViewModel.requestParentalPinModal(
    purpose: ParentalPinPurpose,
    targetProfileIndex: Int = 0
) {
    val state = uiState.value
    val effectivePurpose = if (!state.settings.hasParentPin &&
        (purpose == ParentalPinPurpose.ENTER_CHILD_HANDOFF || purpose == ParentalPinPurpose.CHANGE_PIN)
    ) {
        ParentalPinPurpose.SETUP_PIN
    } else {
        purpose
    }
    coordinator.setPinModalRequest(
        ParentalPinModalRequest(
            purpose = effectivePurpose,
            targetProfileIndex = targetProfileIndex.coerceIn(0, MAX_CHILD_PROFILES - 1),
            errorMessage = null
        )
    )
}

fun InfinityViewModel.dismissParentalPinModal() {
    coordinator.setPinModalRequest(null)
}

fun InfinityViewModel.submitParentalPin(pin: String) {
    val req = uiState.value.coordinator.pinModalRequest ?: return
    if (!ParentalPinHasher.isValidPinFormat(pin)) {
        coordinator.setPinModalRequest(req.copy(errorMessage = "Enter a 4-digit PIN"))
        return
    }
    viewModelScope.launch {
        when (req.purpose) {
            ParentalPinPurpose.SETUP_PIN -> {
                settingsRepo.setParentPin(pin)
                coordinator.setPinModalRequest(null)
                coordinator.postStatus("Parent PIN saved securely")
                coordinator.setActiveOverlayModal("child_handoff_modal")
            }
            ParentalPinPurpose.CHANGE_PIN -> {
                if (uiState.value.settings.hasParentPin) {
                    when (val verify = settingsRepo.verifyParentPin(pin)) {
                        is PinVerifyOutcome.Success -> {
                            coordinator.setPinModalRequest(
                                ParentalPinModalRequest(
                                    purpose = ParentalPinPurpose.SETUP_PIN,
                                    targetProfileIndex = req.targetProfileIndex,
                                    errorMessage = "Verified — now enter your new 4-digit PIN"
                                )
                            )
                        }
                        is PinVerifyOutcome.InvalidPin -> {
                            coordinator.setPinModalRequest(
                                req.copy(errorMessage = "Wrong PIN (${verify.remainingAttempts} attempt(s) left)")
                            )
                        }
                        is PinVerifyOutcome.CooldownLocked -> {
                            coordinator.setPinModalRequest(
                                req.copy(errorMessage = "Locked for ${verify.remainingSeconds}s after 5 wrong tries")
                            )
                        }
                        PinVerifyOutcome.NoPinConfigured -> {
                            settingsRepo.setParentPin(pin)
                            coordinator.setPinModalRequest(null)
                            coordinator.postStatus("Parent PIN saved")
                        }
                    }
                } else {
                    settingsRepo.setParentPin(pin)
                    coordinator.setPinModalRequest(null)
                    coordinator.postStatus("Parent PIN saved")
                }
            }
            ParentalPinPurpose.ENTER_CHILD_HANDOFF,
            ParentalPinPurpose.EXIT_CHILD_MODE,
            ParentalPinPurpose.EXTEND_TIME_LOCK,
            ParentalPinPurpose.UNLOCK_SETTINGS,
            ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX -> {
                when (val outcome = settingsRepo.verifyParentPin(pin)) {
                    is PinVerifyOutcome.Success -> {
                        coordinator.setPinModalRequest(null)
                        when (req.purpose) {
                            ParentalPinPurpose.ENTER_CHILD_HANDOFF -> {
                                activateChildModeProfile(req.targetProfileIndex)
                            }
                            ParentalPinPurpose.EXIT_CHILD_MODE -> {
                                val exitingProfile = uiState.value.settings.activeChildProfile
                                settingsRepo.setActiveChildProfileIndex(-1)
                                coordinator.setChildModeLocked(false)
                                launchChildPortalOverlay(
                                    enteringChildMode = false,
                                    profile = exitingProfile
                                )
                                coordinator.postStatus("Exited Child Mode — Parent controls restored")
                            }
                            ParentalPinPurpose.EXTEND_TIME_LOCK -> {
                                extendChildScreenTimeMinutes(req.targetProfileIndex.takeIf { it >= 15 } ?: 15)
                            }
                            ParentalPinPurpose.UNLOCK_SETTINGS -> {
                                coordinator.setActiveOverlayModal("child_handoff_modal")
                            }
                            ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX -> {
                                coordinator.setKidErrorParentFixAuthorized(true)
                                coordinator.postStatus("Parent troubleshooting unlocked")
                            }
                            else -> Unit
                        }
                    }
                    is PinVerifyOutcome.InvalidPin -> {
                        coordinator.setPinModalRequest(
                            req.copy(errorMessage = "Incorrect PIN (${outcome.remainingAttempts} tries left)")
                        )
                    }
                    is PinVerifyOutcome.CooldownLocked -> {
                        coordinator.setPinModalRequest(
                            req.copy(errorMessage = "Too many attempts — wait ${outcome.remainingSeconds}s")
                        )
                    }
                    PinVerifyOutcome.NoPinConfigured -> {
                        coordinator.setPinModalRequest(null)
                        when (req.purpose) {
                            ParentalPinPurpose.EXIT_CHILD_MODE -> {
                                val exitingProfile = uiState.value.settings.activeChildProfile
                                settingsRepo.setActiveChildProfileIndex(-1)
                                coordinator.setChildModeLocked(false)
                                launchChildPortalOverlay(
                                    enteringChildMode = false,
                                    profile = exitingProfile
                                )
                            }
                            ParentalPinPurpose.UNLOCK_KID_LAUNCH_ERROR_FIX -> {
                                coordinator.setKidErrorParentFixAuthorized(true)
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

internal fun InfinityViewModel.launchChildPortalOverlay(
    enteringChildMode: Boolean,
    profile: ChildProfileConfig?
) {
    val nonce = coordinator.triggerChildPortalTransition(
        enteringChildMode = enteringChildMode,
        profileName = profile?.name ?: if (enteringChildMode) "Kid Mode" else "Parent Mode",
        iconKey = profile?.iconKey ?: ChildProfileIcon.STAR.name,
        accentHex = profile?.accentHex ?: "#22D3EE",
        kidWorldKey = profile?.kidWorldKey ?: KidOsWorld.STARRY_SPACE.name
    )
    viewModelScope.launch {
        delay(680L)
        coordinator.clearChildPortalTransition(expectedNonce = nonce)
    }
}

fun InfinityViewModel.openChildModeHandoffSheet() {
    coordinator.setActiveOverlayModal(null)
    if (!uiState.value.settings.hasParentPin) {
        requestParentalPinModal(ParentalPinPurpose.SETUP_PIN, 0)
    } else {
        coordinator.setActiveOverlayModal("child_handoff_modal")
    }
}

fun InfinityViewModel.activateChildModeProfile(profileIndex: Int) {
    val safeIdx = profileIndex.coerceIn(0, MAX_CHILD_PROFILES - 1)
    viewModelScope.launch {
        if (!uiState.value.settings.hasParentPin) {
            requestParentalPinModal(ParentalPinPurpose.SETUP_PIN, safeIdx)
            return@launch
        }
        val profile = uiState.value.settings.childProfiles.getOrNull(safeIdx)
        settingsRepo.setActiveChildProfileIndex(safeIdx)
        coordinator.setChildModeLocked(true)
        coordinator.setActiveOverlayModal(null)
        coordinator.resetConsoleNavigation()
        launchChildPortalOverlay(
            enteringChildMode = true,
            profile = profile
        )
        coordinator.postStatus("Child Mode Active: ${profile?.name ?: "Child ${safeIdx + 1}"}")
    }
}

fun InfinityViewModel.requestExtendChildScreenTimeWithPin(extraMinutes: Int) {
    coordinator.setPinModalRequest(
        ParentalPinModalRequest(
            purpose = ParentalPinPurpose.EXTEND_TIME_LOCK,
            targetProfileIndex = extraMinutes.coerceIn(5, 180),
            errorMessage = null
        )
    )
}

fun InfinityViewModel.extendChildScreenTimeMinutes(extraMinutes: Int) {
    val idx = uiState.value.settings.activeChildProfileIndex
    if (idx !in 0 until MAX_CHILD_PROFILES) return
    val addSecs = extraMinutes.coerceIn(5, 180) * 60L
    viewModelScope.launch {
        settingsRepo.updateChildProfile(idx) { cur ->
            val nextLimit = if (cur.playtimeLimitMinutes <= 0) extraMinutes else cur.playtimeLimitMinutes
            cur.copy(
                playtimeLimitMinutes = nextLimit,
                remainingSeconds = cur.remainingSeconds.coerceAtLeast(0L) + addSecs
            )
        }
        coordinator.postStatus("Added +${extraMinutes}m screen time")
    }
}

fun InfinityViewModel.updateChildProfileConfig(
    profileIndex: Int,
    transform: (ChildProfileConfig) -> ChildProfileConfig
) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    viewModelScope.launch {
        settingsRepo.updateChildProfile(profileIndex, transform)
    }
}

fun InfinityViewModel.toggleGameChildAllowed(gameId: Long, profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    viewModelScope.launch {
        val game = libraryRepo.getGameById(gameId) ?: return@launch
        val bit = 1 shl profileIndex
        val currentlyExplicitlyBlocked = (game.childManualBlockMask and bit) != 0
        val currentlyAllowed = !currentlyExplicitlyBlocked &&
            ((game.childManualAllowMask and bit) != 0 || (game.childAllowedMask and bit) != 0)
        libraryRepo.setGameChildManualDecision(
            game = game,
            profileIndex = profileIndex,
            allowed = !currentlyAllowed
        )
    }
}

fun InfinityViewModel.togglePlatformChildAllowed(platformId: String, profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    viewModelScope.launch {
        val platform = uiState.value.rawUnfilteredPlatforms
            .firstOrNull { it.platform.id == platformId }
            ?.platform
            ?: libraryRepo.getAllPlatforms().firstOrNull { it.id == platformId }
            ?: return@launch
        val nextMask = platform.childAllowedMask.toggleChildProfile(profileIndex)
        libraryRepo.setPlatformChildAllowedMask(platformId, nextMask)
    }
}

fun InfinityViewModel.toggleCollectionChildAllowed(collectionId: Long, profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES || collectionId <= 0L) return
    viewModelScope.launch {
        val col = uiState.value.rawUnfilteredCollections
            .firstOrNull { it.collection.id == collectionId }
            ?.collection
            ?: libraryRepo.getAllCollections().firstOrNull { it.id == collectionId }
            ?: return@launch
        val nextMask = col.childAllowedMask.toggleChildProfile(profileIndex)
        libraryRepo.setCollectionChildAllowedMask(collectionId, nextMask)
    }
}

fun InfinityViewModel.toggleAndroidAppChildAllowed(packageName: String, profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    viewModelScope.launch {
        val app = uiState.value.rawUnfilteredAndroidApps.firstOrNull { it.packageName == packageName }
            ?: uiState.value.androidApps.firstOrNull { it.packageName == packageName }
        val curMask = app?.childAllowedMask ?: 0
        appsRepo.setChildAllowedMask(packageName, curMask.toggleChildProfile(profileIndex))
    }
}

fun InfinityViewModel.refreshBiosReadinessNow() {
    viewModelScope.launch(Dispatchers.IO) {
        val currentSettings = settingsRepo.settingsFlow.first()
        val platformIds = libraryRepo.getAllPlatforms().map { it.id }
            .ifEmpty { BiosReadinessChecker.PLATFORM_BIOS_SPECS.keys.toList() }
        val biosDirs = BiosReadinessChecker.defaultBiosDirectories(currentSettings)
        val map = BiosReadinessChecker.scanAllPlatforms(platformIds, biosDirs)
        _biosReadinessByPlatform.value = map
        val readyCount = map.values.count { it.state == com.infinityfe.app.emulator.BiosReadinessState.READY }
        val missingCount = map.values.count { it.state == com.infinityfe.app.emulator.BiosReadinessState.MISSING }
        coordinator.postStatus("BIOS Check: $readyCount ready • $missingCount missing")
    }
}

fun InfinityViewModel.openAzQuickJump() {
    coordinator.setActiveOverlayModal("az_jump_modal")
}

fun InfinityViewModel.openThorShortcutMap() {
    coordinator.setActiveOverlayModal("thor_shortcut_map_modal")
}

fun InfinityViewModel.openLibraryStatsModal() {
    coordinator.setActiveOverlayModal("library_stats_modal")
}

fun InfinityViewModel.selectChildSettingsTab(index: Int) {
    coordinator.setSelectedChildSettingsTabIndex(index)
}

fun InfinityViewModel.stepChildSettingsTabClamped(delta: Int): Boolean {
    return coordinator.stepSelectedChildSettingsTabClamped(delta) ==
        com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
}

fun InfinityViewModel.openKidsStatsPage(initialTab: Int = 0) {
    coordinator.openKidsStatsPage(initialTab)
}

fun InfinityViewModel.closeKidsStatsPage() {
    coordinator.closeKidsStatsPage()
}

fun InfinityViewModel.selectKidsStatsTab(tabIndex: Int) {
    coordinator.selectKidsStatsTab(tabIndex)
}

fun InfinityViewModel.stepKidsStatsTabClamped(delta: Int): Boolean {
    return coordinator.stepKidsStatsTabClamped(delta) ==
        com.infinityfe.app.ui.input.ClampedStepOutcome.MOVED
}

fun InfinityViewModel.exportKidsStatsExcelToUri(uri: Uri) {
    val snapshot = uiState.value
    coordinator.postStatus("Exporting Kids Stats to Excel (.xlsx)...")
    viewModelScope.launch {
        val result = withContext(Dispatchers.IO) {
            val out = container.appContext.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open output spreadsheet"))
            out.use { stream ->
                KidsStatsExcelExporter.exportToXlsx(
                    outputStream = stream,
                    profiles = snapshot.settings.childProfiles,
                    ledger = snapshot.childActivityLedger,
                    allowlistSummaries = snapshot.childAllowlistSummaries
                )
            }
        }
        result.fold(
            onSuccess = { summary ->
                coordinator.postStatus(
                    "Exported Kids Stats Excel (${summary.sheetCount} tabs, ${summary.totalRowCount} rows)"
                )
            },
            onFailure = { err ->
                coordinator.postStatus(
                    "Excel export failed: ${err.localizedMessage ?: "unknown error"}"
                )
            }
        )
    }
}

fun InfinityViewModel.openChildBatchAllowlistModal(
    initialProfileIndex: Int = coordinator.state.value.selectedChildSettingsTabIndex
) {
    if (uiState.value.settings.isChildModeActive) return
    coordinator.setChildAllowlistInitialProfileIndex(initialProfileIndex)
    coordinator.setActiveOverlayModal("child_batch_allowlist_modal")
}

fun InfinityViewModel.setChildAutoMidnightResetEnabled(enabled: Boolean) {
    viewModelScope.launch {
        settingsRepo.setChildAutoMidnightResetEnabled(enabled)
        coordinator.postStatus(
            if (enabled) "Auto Midnight Screen-Time Reset ON"
            else "Auto Midnight Screen-Time Reset OFF"
        )
    }
}

fun InfinityViewModel.resetChildProfileRemainingTimeNow(profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    val today = java.time.LocalDate.now().toEpochDay()
    viewModelScope.launch {
        settingsRepo.updateChildProfile(profileIndex) { cur ->
            val replenished = if (cur.playtimeLimitMinutes > 0) cur.playtimeLimitMinutes * 60L else 0L
            cur.copy(
                remainingSeconds = replenished,
                lastResetEpochDay = today
            )
        }
        val profileName = uiState.value.settings.childProfiles.getOrNull(profileIndex)?.name ?: "Child ${profileIndex + 1}"
        coordinator.postStatus("Reset today's screen time for $profileName")
    }
}

fun InfinityViewModel.addChildProfileBonusMinutesNow(profileIndex: Int, extraMinutes: Int = 15) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    val addSecs = extraMinutes.coerceIn(5, 180) * 60L
    viewModelScope.launch {
        settingsRepo.updateChildProfile(profileIndex) { cur ->
            val nextLimit = if (cur.playtimeLimitMinutes <= 0) extraMinutes else cur.playtimeLimitMinutes
            cur.copy(
                playtimeLimitMinutes = nextLimit,
                remainingSeconds = cur.remainingSeconds.coerceAtLeast(0L) + addSecs
            )
        }
        val profileName = uiState.value.settings.childProfiles.getOrNull(profileIndex)?.name ?: "Child ${profileIndex + 1}"
        coordinator.postStatus("Added +${extraMinutes}m bonus time for $profileName")
    }
}

fun InfinityViewModel.resetChildProfileActivityStats(profileIndex: Int) {
    if (profileIndex !in 0 until MAX_CHILD_PROFILES) return
    viewModelScope.launch(Dispatchers.IO) {
        container.childActivityStatsStore.resetProfileStats(profileIndex)
        val profileName = uiState.value.settings.childProfiles.getOrNull(profileIndex)?.name ?: "Child ${profileIndex + 1}"
        coordinator.postStatus("Cleared play stats for $profileName")
    }
}

fun InfinityViewModel.availableKidShelfTabs(): List<KidShelfTab> {
    val state = uiState.value
    val hasApps = state.androidApps.any { !it.isHidden }
    return if (hasApps) {
        listOf(KidShelfTab.ALL_GAMES, KidShelfTab.FAVORITES, KidShelfTab.APPS)
    } else {
        listOf(KidShelfTab.ALL_GAMES, KidShelfTab.FAVORITES)
    }
}

fun InfinityViewModel.setKidShelfTab(tab: KidShelfTab) {
    coordinator.setKidShelfTab(tab)
}

fun InfinityViewModel.stepKidShelfTabClamped(delta: Int): com.infinityfe.app.ui.input.ClampedStepOutcome {
    val tabs = availableKidShelfTabs()
    val (_, outcome) = coordinator.stepKidShelfTabClamped(tabs, delta)
    if (outcome == com.infinityfe.app.ui.input.ClampedStepOutcome.AT_BOUNDARY) {
        recordBoundaryBump()
    }
    return outcome
}

fun InfinityViewModel.toggleKidBrowseMode() {
    coordinator.toggleKidBrowseMode()
}

fun InfinityViewModel.selectKidAppIndex(index: Int, totalCount: Int) {
    coordinator.setKidSelectedAppIndex(index, totalCount)
}

fun InfinityViewModel.spinKidMysteryGame() {
    val state = uiState.value
    val pool = state.allGames
    if (pool.isEmpty()) {
        coordinator.postStatus("Ask a parent to add games first!")
        return
    }
    val currentId = state.selectedGame?.id
    val candidates = if (pool.size > 1 && currentId != null) {
        pool.filter { it.id != currentId }
    } else {
        pool
    }
    val picked = candidates[Random.nextInt(candidates.size)]
    coordinator.setKidShelfTab(KidShelfTab.ALL_GAMES)
    coordinator.selectGame(picked.id)
    coordinator.triggerKidMysterySpin()
}

fun InfinityViewModel.requestParentPinToExitChildMode() {
    requestParentalPinModal(ParentalPinPurpose.EXIT_CHILD_MODE, uiState.value.settings.activeChildProfileIndex.coerceAtLeast(0))
}

fun InfinityViewModel.requestChangeParentPinModal() {
    requestParentalPinModal(ParentalPinPurpose.CHANGE_PIN, 0)
}

