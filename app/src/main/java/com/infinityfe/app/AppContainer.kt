package com.infinityfe.app

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.Display
import coil.Coil
import com.infinityfe.app.ui.components.AppIconCache
import com.infinityfe.app.ui.theme.BackdropBitmapCache
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicLong
import com.infinityfe.app.audio.InfinityAudioEngine
import com.infinityfe.app.data.backup.BackupManager
import com.infinityfe.app.data.db.InfinityDatabase
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.data.repository.AndroidAppsRepository
import com.infinityfe.app.data.repository.LibraryRepository
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.DeviceTelemetryMonitor
import com.infinityfe.app.display.DisplayTopologyManager
import com.infinityfe.app.display.DualScreenCoordinator
import com.infinityfe.app.display.HomeLauncherManager
import com.infinityfe.app.display.SystemPermissionsManager
import com.infinityfe.app.downloads.RomDownloadManager
import com.infinityfe.app.emulator.EmulatorLauncher
import com.infinityfe.app.retroachievements.RetroAchievementsClient
import com.infinityfe.app.retroachievements.RetroAchievementsRepository
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommRepository
import com.infinityfe.app.scanner.RomScanner
import com.infinityfe.app.scraper.MetadataScraperManager
import com.infinityfe.app.session.ChildActivityStatsStore
import com.infinityfe.app.session.PlaytimeSessionTracker
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(val appContext: Context) {

    val sharedHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val diagnosticsLogStore = DiagnosticsLogStore(appContext)
    private val appExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        runCatching {
            diagnosticsLogStore.error(
                category = LogCategory.CRASH,
                tag = "AppScope",
                message = "Background coroutine failure: ${throwable.message ?: throwable::class.java.simpleName}",
                details = throwable.stackTraceToString()
            )
        }
    }
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + appExceptionHandler)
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
    val playtimeSessionTracker = PlaytimeSessionTracker(appContext)
    val childActivityStatsStore = ChildActivityStatsStore(appContext)
    val deviceTelemetryMonitor = DeviceTelemetryMonitor(appContext)
    val homeLauncherManager = HomeLauncherManager(appContext)
    val systemPermissionsManager = SystemPermissionsManager(appContext, homeLauncherManager)
    val emulatorLauncher = EmulatorLauncher(diagnostics = diagnosticsLogStore)
    val romScanner = RomScanner(
        context = appContext,
        platformDao = database.platformDao(),
        gameDao = database.gameDao(),
        diagnostics = diagnosticsLogStore
    )
    val backgroundWorkScheduler: com.infinityfe.app.workers.BackgroundWorkScheduler =
        com.infinityfe.app.workers.WorkManagerBackgroundScheduler(appContext)
    val rommClient = RommClient(client = sharedHttpClient)
    val rommRepository = RommRepository(
        client = rommClient,
        settingsRepository = settingsRepository,
        diagnostics = diagnosticsLogStore
    )
    val metadataScraperManager = MetadataScraperManager(
        context = appContext,
        gameDao = database.gameDao(),
        diagnostics = diagnosticsLogStore,
        workScheduler = backgroundWorkScheduler,
        baseHttpClient = sharedHttpClient,
        rommClient = rommClient,
        rommRepository = rommRepository,
        platformDao = database.platformDao(),
        settingsRepository = settingsRepository,
        appScope = appScope
    )
    val romDownloadManager = RomDownloadManager(
        context = appContext,
        downloadDao = database.downloadDao(),
        gameDao = database.gameDao(),
        platformDao = database.platformDao(),
        rommClient = rommClient,
        metadataScraperManager = metadataScraperManager,
        diagnostics = diagnosticsLogStore,
        workScheduler = backgroundWorkScheduler,
        settingsFlow = settingsRepository.settingsFlow,
        baseHttpClient = sharedHttpClient
    )
    val raClient = RetroAchievementsClient(client = sharedHttpClient)
    val raRepository = RetroAchievementsRepository(
        client = raClient,
        plannedAchievementDao = database.plannedAchievementDao(),
        settingsRepository = settingsRepository,
        diagnostics = diagnosticsLogStore
    )
    val backupManager = BackupManager(
        settingsRepository = settingsRepository,
        platformDao = database.platformDao(),
        gameDao = database.gameDao(),
        collectionDao = database.collectionDao(),
        customEmulatorDao = database.customEmulatorDao(),
        appPreferenceDao = database.appPreferenceDao(),
        appFolderDao = database.appFolderDao(),
        plannedAchievementDao = database.plannedAchievementDao(),
        diagnostics = diagnosticsLogStore,
        appVersionName = BuildConfig.VERSION_NAME
    )
    val audioEngine = InfinityAudioEngine(
        appContext = appContext,
        scope = appScope
    )

    private val _installedPackages = MutableStateFlow<Set<String>>(emptySet())
    val installedPackages: StateFlow<Set<String>> = _installedPackages.asStateFlow()

    private val _emulatorScanResult = MutableStateFlow(com.infinityfe.app.emulator.SystemEmulatorScanResult())
    val emulatorScanResult: StateFlow<com.infinityfe.app.emulator.SystemEmulatorScanResult> = _emulatorScanResult.asStateFlow()

    private val _isScanningEmulators = MutableStateFlow(false)
    val isScanningEmulators: StateFlow<Boolean> = _isScanningEmulators.asStateFlow()

    private val activityLock = Any()
    private var resumedMainActivityRef: WeakReference<Activity>? = null
    private var resumedSecondaryActivityRef: WeakReference<Activity>? = null
    @Volatile
    private var mainActivityTaskId: Int? = null

    private val lastInstalledRefreshElapsedMs = AtomicLong(0L)
    private val installedRefreshMinIntervalMs = 15_000L

    fun registerActivityCreated(activity: Activity) {
        if (activity is MainActivity && activity.taskId > 0) {
            mainActivityTaskId = activity.taskId
        }
    }

    fun updateResumedActivity(activity: Activity) {
        synchronized(activityLock) {
            when (activity) {
                is MainActivity -> {
                    resumedMainActivityRef = WeakReference(activity)
                    if (activity.taskId > 0) {
                        mainActivityTaskId = activity.taskId
                    }
                }
                is SecondaryDisplayActivity -> resumedSecondaryActivityRef = WeakReference(activity)
            }
        }
        audioEngine.onHostForegroundStateChanged(
            primaryResumed = isMainActivityResumed(),
            secondaryResumed = isSecondaryActivityResumed()
        )
    }

    fun registerActivityDestroyed(activity: Activity) {
        if (activity is MainActivity && !activity.isChangingConfigurations) {
            if (mainActivityTaskId == activity.taskId) {
                mainActivityTaskId = null
            }
        }
        clearResumedActivity(activity)
    }

    fun clearResumedActivity(activity: Activity) {
        synchronized(activityLock) {
            when (activity) {
                is MainActivity -> if (resumedMainActivityRef?.get() === activity) resumedMainActivityRef = null
                is SecondaryDisplayActivity -> if (resumedSecondaryActivityRef?.get() === activity) resumedSecondaryActivityRef = null
            }
        }
        val mainResumed = isMainActivityResumed()
        val secondaryResumed = isSecondaryActivityResumed()
        audioEngine.onHostForegroundStateChanged(
            primaryResumed = mainResumed,
            secondaryResumed = secondaryResumed
        )
        if (!mainResumed && !secondaryResumed) {
            appScope.launch(Dispatchers.IO) {
                runCatching { sharedHttpClient.connectionPool.evictAll() }
            }
        }
    }

    fun trimMemoryCaches(aggressive: Boolean) {
        AppIconCache.evictAll()
        BackdropBitmapCache.clear()
        runCatching { Coil.imageLoader(appContext).memoryCache?.clear() }
        if (aggressive) {
            audioEngine.trimMemory()
        }
        appScope.launch(Dispatchers.IO) {
            runCatching { sharedHttpClient.connectionPool.evictAll() }
        }
    }

    fun onExternalGameLaunched() {
        trimMemoryCaches(aggressive = true)
    }

    fun isMainActivityResumed(): Boolean = synchronized(activityLock) {
        val main = resumedMainActivityRef?.get()
        main != null && !main.isFinishing && !main.isDestroyed
    }

    fun isSecondaryActivityResumed(): Boolean = synchronized(activityLock) {
        val secondary = resumedSecondaryActivityRef?.get()
        secondary != null && !secondary.isFinishing && !secondary.isDestroyed
    }

    fun getMainActivityTaskId(): Int? = mainActivityTaskId?.takeIf { it > 0 }

    fun resolveForegroundActivityOrAppContext(): Context {
        val (secondary, main) = synchronized(activityLock) {
            resumedSecondaryActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed } to
                resumedMainActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
        }
        return secondary ?: main ?: appContext
    }

    fun resolveLaunchContext(preferredDisplayId: Int? = null): Pair<Context, Int> {
        val (main, secondary) = synchronized(activityLock) {
            resumedMainActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed } to
                resumedSecondaryActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
        }
        val mainDisplayId = main?.let(::activityDisplayId)
        val secondaryDisplayId = secondary?.let(::activityDisplayId)
        if (preferredDisplayId != null) {
            if (main != null && mainDisplayId == preferredDisplayId) {
                return main to mainDisplayId
            }
            if (secondary != null && secondaryDisplayId == preferredDisplayId) {
                return secondary to secondaryDisplayId
            }
        }
        if (main != null && mainDisplayId != null) {
            return main to mainDisplayId
        }
        if (secondary != null && secondaryDisplayId != null) {
            return secondary to secondaryDisplayId
        }
        return appContext to Display.DEFAULT_DISPLAY
    }

    private fun activityDisplayId(activity: Activity): Int {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display?.displayId
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay?.displayId
            }
        }.getOrNull() ?: Display.DEFAULT_DISPLAY
    }

    init {
        appScope.launch(Dispatchers.IO) {
            runCatching { libraryRepository.ensureSeeded() }.onFailure { err ->
                diagnosticsLogStore.error(
                    category = LogCategory.SYSTEM,
                    tag = "DbSeed",
                    message = "Startup platform seed failed: ${err.message ?: err::class.java.simpleName}",
                    details = err.stackTraceToString()
                )
            }
            val recovered = runCatching { playtimeSessionTracker.recoverOrphanedSession() }.getOrNull()
            if (recovered != null) {
                if (recovered.childProfileIndex in 0 until com.infinityfe.app.data.prefs.MAX_CHILD_PROFILES) {
                    runCatching {
                        val pkg = recovered.androidPackageName
                        if (!pkg.isNullOrBlank()) {
                            childActivityStatsStore.recordChildAndroidAppSession(
                                profileIndex = recovered.childProfileIndex,
                                packageName = pkg,
                                appLabel = recovered.title,
                                elapsedSeconds = recovered.elapsedSeconds,
                                startedAtEpochMs = recovered.startedWallMs.takeIf { it > 0L }
                                    ?: (System.currentTimeMillis() - recovered.elapsedSeconds * 1000L)
                            )
                        } else if (recovered.gameId > 0L) {
                            childActivityStatsStore.recordChildGameSession(
                                profileIndex = recovered.childProfileIndex,
                                gameId = recovered.gameId,
                                title = recovered.title,
                                platformId = recovered.platformId,
                                platformName = recovered.platformName,
                                elapsedSeconds = recovered.elapsedSeconds,
                                startedAtEpochMs = recovered.startedWallMs.takeIf { it > 0L }
                                    ?: (System.currentTimeMillis() - recovered.elapsedSeconds * 1000L)
                            )
                        }
                    }
                } else if (recovered.gameId > 0L) {
                    runCatching { libraryRepository.addPlaytime(recovered.gameId, recovered.elapsedSeconds) }
                }
                diagnosticsLogStore.info(
                    category = LogCategory.SYSTEM,
                    tag = "PlaytimeRecovery",
                    message = "Recovered ${recovered.elapsedSeconds}s playtime for '${recovered.title}'" +
                        if (recovered.wasClamped) " (clamped at 4h max)" else ""
                )
            }

            // Stagger heavy startup scans and remote session restores so CPU/thermals stay cool at launch.
            delay(350L)
            runCatching { refreshInstalledPackagesAndApps(force = true) }

            delay(450L)
            val migrated = runCatching {
                settingsRepository.migrateLegacyPlaintextSecretsIfNeeded()
            }.getOrDefault(0)
            if (migrated > 0) {
                diagnosticsLogStore.info(
                    category = LogCategory.SECURITY,
                    tag = "VaultMigration",
                    message = "Migrated $migrated legacy secret field(s) to Keystore-encrypted vault"
                )
            }

            val initialSettings = runCatching { settingsRepository.settingsFlow.first() }.getOrNull()
            if (initialSettings != null) {
                delay(350L)
                runCatching { rommRepository.restoreSessionIfConfigured(initialSettings) }
                delay(350L)
                runCatching { raRepository.restoreSessionIfConfigured(initialSettings) }
            }
        }
        appScope.launch {
            runCatching {
                settingsRepository.settingsFlow
                    .map { it.preferredSecondaryDisplayId }
                    .distinctUntilChanged()
                    .collect { preferredId ->
                        displayTopologyManager.setPreferredSecondaryDisplayId(preferredId)
                    }
            }
        }
        appScope.launch {
            runCatching {
                settingsRepository.settingsFlow
                    .map { it.screenMode }
                    .distinctUntilChanged()
                    .collect { mode ->
                        homeLauncherManager.syncSecondaryHomeComponentEnabled(
                            enableSecondaryHome = mode == com.infinityfe.app.data.prefs.ScreenMode.AUTO_DUAL
                        )
                    }
            }
        }
        appScope.launch {
            runCatching {
                settingsRepository.settingsFlow.collect { settings ->
                    audioEngine.onSettingsUpdated(settings)
                }
            }
        }
        appScope.launch {
            runCatching {
                dualScreenCoordinator.state.collect { coordState ->
                    audioEngine.onCoordinatorUpdated(coordState)
                }
            }
        }
    }

    suspend fun refreshInstalledPackagesAndApps(force: Boolean = false) {
        val now = runCatching { SystemClock.elapsedRealtime() }.getOrDefault(System.currentTimeMillis())
        val previous = lastInstalledRefreshElapsedMs.get()
        val previousPackages = _installedPackages.value
        if (!force &&
            previousPackages.isNotEmpty() &&
            previous > 0L &&
            (now - previous) in 0L until installedRefreshMinIntervalMs
        ) {
            return
        }
        lastInstalledRefreshElapsedMs.set(now)

        val installed = kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                emulatorLauncher.queryInstalledPackages(appContext)
            }.getOrDefault(emptySet())
        }
        val hasCompletedInitialScan = _emulatorScanResult.value.scannedAtMs > 0L
        if (!shouldRunEmulatorAutoDetectOnPackageRefresh(
                force = force,
                previousPackages = previousPackages,
                currentPackages = installed,
                hasCompletedInitialScan = hasCompletedInitialScan
            )
        ) {
            return
        }

        _installedPackages.value = installed
        androidAppsRepository.refreshInstalledApps()
        scanAndAutoAssignEmulators(
            overwriteExisting = false,
            preloadedInstalledPackages = installed
        )
    }

    /**
     * Scans installed RetroArch `.so` cores first, then falls back to installed standalone
     * emulator apps (e.g. Azahar, Eden Duo, Dolphin, melonDS, DuckStation, PPSSPP), and
     * automatically assigns detected emulators to consoles.
     *
     * @param overwriteExisting when false (startup), only assigns consoles that currently have
     * no default emulator selected so user manual picks are respected; when true (explicit
     * Auto-Detect button), updates all consoles to freshly detected defaults.
     */
    suspend fun scanAndAutoAssignEmulators(
        overwriteExisting: Boolean,
        preloadedInstalledPackages: Set<String>? = null
    ): Pair<com.infinityfe.app.emulator.SystemEmulatorScanResult, Int> {
        _isScanningEmulators.value = true
        return try {
            val installed = preloadedInstalledPackages ?: kotlinx.coroutines.withContext(Dispatchers.IO) {
                runCatching {
                    emulatorLauncher.queryInstalledPackages(appContext)
                }.getOrDefault(_installedPackages.value)
            }
            _installedPackages.value = installed

            val apps = androidAppsRepository.appsFlow.first()
            val platforms = libraryRepository.platformsWithCount.first().map { it.platform }
            val customEmulators = libraryRepository.customEmulators.first()

            val scanResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
                com.infinityfe.app.emulator.EmulatorAutoDetector.scanSystem(
                    context = appContext,
                    platformIds = platforms.map { it.id },
                    installedPackages = installed,
                    customEmulators = customEmulators,
                    installedAndroidApps = apps
                )
            }
            _emulatorScanResult.value = scanResult

            val pendingUpdates = LinkedHashMap<String, String?>()
            var appliedCount = 0
            for (platform in platforms) {
                val detected = scanResult.recommendedByPlatform[platform.id]
                val currentId = platform.defaultEmulatorId
                val currentIsInstalled = if (currentId != null) {
                    val opts = com.infinityfe.app.emulator.buildGroupedEmulatorOptions(
                        platformId = platform.id,
                        customEmulators = customEmulators,
                        installedPackages = installed,
                        platformDefaultId = null,
                        scanResult = scanResult
                    )
                    opts.findItem(currentId)?.isInstalled == true
                } else {
                    false
                }
                val shouldWrite = when {
                    overwriteExisting -> currentId != detected?.emulatorId
                    !currentIsInstalled -> currentId != detected?.emulatorId
                    else -> false
                }
                if (shouldWrite) {
                    pendingUpdates[platform.id] = detected?.emulatorId
                    if (detected != null) appliedCount++
                }
            }
            if (pendingUpdates.isNotEmpty()) {
                libraryRepository.setPlatformDefaultEmulators(pendingUpdates)
            }

            diagnosticsLogStore.info(
                category = LogCategory.LAUNCH,
                tag = "EmulatorAutoDetect",
                message = "Detected ${scanResult.detectedCoreCount} RetroArch core(s) and ${scanResult.detectedStandaloneCount} standalone app(s); assigned $appliedCount console(s)"
            )
            scanResult to appliedCount
        } finally {
            _isScanningEmulators.value = false
        }
    }
}

internal fun shouldRunEmulatorAutoDetectOnPackageRefresh(
    force: Boolean,
    previousPackages: Set<String>,
    currentPackages: Set<String>,
    hasCompletedInitialScan: Boolean
): Boolean {
    if (force) return true
    if (!hasCompletedInitialScan) return true
    if (previousPackages.isEmpty() && currentPackages.isNotEmpty()) return true
    return previousPackages != currentPackages
}

