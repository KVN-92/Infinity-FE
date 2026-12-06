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
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.scanner.RomScanner
import com.infinityfe.app.scraper.MetadataScraperManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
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
        appPreferenceDao = database.appPreferenceDao()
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

    private val _installedPackages = MutableStateFlow<Set<String>>(emptySet())
    val installedPackages: StateFlow<Set<String>> = _installedPackages.asStateFlow()

    init {
        appScope.launch {
            libraryRepository.ensureSeeded()
            refreshInstalledPackagesAndApps()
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
