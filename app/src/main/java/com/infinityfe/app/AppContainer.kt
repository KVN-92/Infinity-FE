package com.infinityfe.app

import android.content.Context
import com.infinityfe.app.data.db.InfinityDatabase
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.data.repository.AndroidAppsRepository
import com.infinityfe.app.data.repository.LibraryRepository
import com.infinityfe.app.display.DeviceTelemetryMonitor
import com.infinityfe.app.display.DisplayTopologyManager
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.HomeLauncherManager
import com.infinityfe.app.downloads.RomDownloadManager
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.retroachievements.RetroAchievementsClient
import com.infinityfe.app.retroachievements.RetroAchievementsRepository
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommRepository
import com.infinityfe.app.scanner.RomScanner
import com.infinityfe.app.scraper.MetadataScraperManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AppContainer(val appContext: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database = InfinityDatabase.build(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val libraryRepository = LibraryRepository(
        platformDao = database.platformDao(),
        gameDao = database.gameDao(),
        collectionDao = database.collectionDao(),
        customEmulatorDao = database.customEmulatorDao()
    )
    val androidAppsRepository = AndroidAppsRepository(
        context = appContext,
        appPreferenceDao = database.appPreferenceDao(),
        appFolderDao = database.appFolderDao()
    )
    val displayTopologyManager = DisplayTopologyManager(appContext)
    val dualScreenCoordinator = DualScreenCoordinator()
    val deviceTelemetryMonitor = DeviceTelemetryMonitor(appContext)
    val homeLauncherManager = HomeLauncherManager(appContext)
    val emulatorLauncher = EmulatorLauncher()
    val romScanner = RomScanner(
        context = appContext,
        platformDao = database.platformDao(),
        gameDao = database.gameDao()
    )
    val metadataScraperManager = MetadataScraperManager(
        context = appContext,
        gameDao = database.gameDao()
    )
    val rommClient = RommClient()
    val rommRepository = RommRepository(
        client = rommClient,
        settingsRepository = settingsRepository
    )
    val romDownloadManager = RomDownloadManager(
        context = appContext,
        downloadDao = database.downloadDao(),
        gameDao = database.gameDao(),
        platformDao = database.platformDao(),
        rommClient = rommClient,
        metadataScraperManager = metadataScraperManager
    )
    val raClient = RetroAchievementsClient()
    val raRepository = RetroAchievementsRepository(
        client = raClient,
        plannedAchievementDao = database.plannedAchievementDao(),
        settingsRepository = settingsRepository
    )

    private val _installedPackages = MutableStateFlow<Set<String>>(emptySet())
    val installedPackages: StateFlow<Set<String>> = _installedPackages.asStateFlow()

    init {
        appScope.launch {
            libraryRepository.ensureSeeded()
            refreshInstalledPackagesAndApps()
        }
        appScope.launch {
            val initialSettings = settingsRepository.settingsFlow.first()
            launch { rommRepository.restoreSessionIfConfigured(initialSettings) }
            launch { raRepository.restoreSessionIfConfigured(initialSettings) }
        }
        appScope.launch {
            settingsRepository.settingsFlow
                .map { it.preferredSecondaryDisplayId }
                .distinctUntilChanged()
                .collect { preferredId ->
                    displayTopologyManager.setPreferredSecondaryDisplayId(preferredId)
                }
        }
    }

    suspend fun refreshInstalledPackagesAndApps() {
        _installedPackages.value = runCatching {
            emulatorLauncher.queryInstalledPackages(appContext)
        }.getOrDefault(emptySet())
        androidAppsRepository.refreshInstalledApps()
    }
}
