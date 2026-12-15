package com.infinityfe.app.data.backup

import com.infinityfe.app.data.db.AppFolderCrossRef
import com.infinityfe.app.data.db.AppFolderDao
import com.infinityfe.app.data.db.AppFolderEntity
import com.infinityfe.app.data.db.AppPreferenceDao
import com.infinityfe.app.data.db.AppPreferenceEntity
import com.infinityfe.app.data.db.CollectionDao
import com.infinityfe.app.data.db.CollectionEntity
import com.infinityfe.app.data.db.CustomEmulatorDao
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameCollectionCrossRef
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.InfinityDatabase
import com.infinityfe.app.data.db.PlannedAchievementDao
import com.infinityfe.app.data.db.PlannedAchievementEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ChildProfileConfig
import com.infinityfe.app.data.prefs.DEFAULT_ANALOG_DEADZONE
import com.infinityfe.app.data.prefs.DEFAULT_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.DEFAULT_HAPTIC_VIBRATION_STRENGTH
import com.infinityfe.app.data.prefs.DEFAULT_KID_MUSIC_ENABLED
import com.infinityfe.app.data.prefs.DEFAULT_KID_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_PREFERRED_REGION_ORDER
import com.infinityfe.app.data.prefs.DEFAULT_STEAM_ACCENT_HEX
import com.infinityfe.app.data.prefs.DEFAULT_UI_SOUND_VOLUME
import com.infinityfe.app.data.prefs.HomeMusicSource
import com.infinityfe.app.data.prefs.PrimaryArtworkScraper
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.data.prefs.encodeConsoleBrowseMemoryMap
import com.infinityfe.app.data.prefs.encodeWalkthroughGuideMap
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

const val CURRENT_BACKUP_SCHEMA_VERSION = 1

@Serializable
data class BackupSettingsSnapshot(
    val romRootPath: String? = null,
    val secondaryRomRootPath: String? = null,
    val rommDownloadTargetSlot: Int = 1,
    val mediaRootPath: String? = null,
    val screenMode: String = ScreenMode.AUTO_DUAL.name,
    val preferredSecondaryDisplayId: Int? = null,
    val companionEnabled: Boolean = true,
    val autoYieldDualScreenEmulators: Boolean = true,
    val confirmGameSwitch: Boolean = true,
    val buttonGlyphStyle: String = ButtonGlyphStyle.GENERIC.name,
    val buttonGlyphGeneration: String = "",
    val swapConfirmBackButtons: Boolean = false,
    val hapticVibrationStrength: Float = DEFAULT_HAPTIC_VIBRATION_STRENGTH,
    val uiSoundProfile: String = UiSoundProfile.SUBTLE_TICK.name,
    val uiSoundVolume: Float = DEFAULT_UI_SOUND_VOLUME,
    val musicVolume: Float = DEFAULT_MUSIC_VOLUME,
    val kidMusicEnabled: Boolean = DEFAULT_KID_MUSIC_ENABLED,
    val kidMusicVolume: Float = DEFAULT_KID_MUSIC_VOLUME,
    val analogDeadzone: Float = DEFAULT_ANALOG_DEADZONE,
    val dynamicAccentEnabled: Boolean = true,
    val fixedAccentHex: String = DEFAULT_STEAM_ACCENT_HEX,
    val autoImportLocalMedia: Boolean = true,
    val autoScrapeAfterScan: Boolean = true,
    val hideRegionClones: Boolean = false,
    val preferredRegionOrder: String = DEFAULT_PREFERRED_REGION_ORDER,
    val pauseDownloadsDuringGameplay: Boolean = false,
    val globalSearchIncludeRomm: Boolean = true,
    val primaryArtworkScraper: String = PrimaryArtworkScraper.LIBRETRO.name,
    val homeLauncherEnabled: Boolean = false,
    val showHiddenGames: Boolean = false,
    val companionTelemetryBarEnabled: Boolean = true,
    val rommServerUrl: String = "",
    val rommAuthMode: String = RommAuthMode.CREDENTIALS.name,
    val rommUsername: String = "",
    val rommAutoScrapeAfterDownload: Boolean = true,
    val raUsername: String = "",
    val bottomDockEnabled: Boolean = true,
    val autoHideBottomDock: Boolean = true,
    val bottomDockSlotCount: Int = DEFAULT_BOTTOM_DOCK_SLOT_COUNT,
    val bottomDockPackages: List<String> = emptyList(),
    val childProfiles: List<ChildProfileConfig> = emptyList(),
    val childAutoMidnightResetEnabled: Boolean = true,
    val consoleBrowseMemoryEncoded: String = "",
    val walkthroughGuidesEncoded: String = "",
    val launchZoomAnimationEnabled: Boolean = true,
    val homeMusicSource: String = HomeMusicSource.BUILT_IN_SYNTH.name,
    val customMusicFolderPath: String? = null,
    val amoledSaverTimeoutMinutes: Int = 2,
    val saveVaultFoldersCsv: String = "",
    val use24HourClock: Boolean = false
)

fun AppSettings.toBackupSnapshot(): BackupSettingsSnapshot = BackupSettingsSnapshot(
    romRootPath = romRootPath,
    secondaryRomRootPath = secondaryRomRootPath,
    rommDownloadTargetSlot = effectiveRommDownloadSlot,
    mediaRootPath = mediaRootPath,
    screenMode = screenMode.name,
    preferredSecondaryDisplayId = preferredSecondaryDisplayId,
    companionEnabled = companionEnabled,
    autoYieldDualScreenEmulators = autoYieldDualScreenEmulators,
    confirmGameSwitch = confirmGameSwitch,
    buttonGlyphStyle = buttonGlyphStyle.name,
    buttonGlyphGeneration = resolvedGlyphGeneration.name,
    swapConfirmBackButtons = swapConfirmBackButtons,
    hapticVibrationStrength = hapticVibrationStrength,
    uiSoundProfile = uiSoundProfile.name,
    uiSoundVolume = uiSoundVolume,
    musicVolume = musicVolume,
    kidMusicEnabled = kidMusicEnabled,
    kidMusicVolume = kidMusicVolume,
    analogDeadzone = analogDeadzone,
    dynamicAccentEnabled = dynamicAccentEnabled,
    fixedAccentHex = fixedAccentHex,
    autoImportLocalMedia = autoImportLocalMedia,
    autoScrapeAfterScan = autoScrapeAfterScan,
    hideRegionClones = hideRegionClones,
    preferredRegionOrder = preferredRegionOrder,
    pauseDownloadsDuringGameplay = pauseDownloadsDuringGameplay,
    globalSearchIncludeRomm = globalSearchIncludeRomm,
    primaryArtworkScraper = primaryArtworkScraper.name,
    homeLauncherEnabled = homeLauncherEnabled,
    showHiddenGames = showHiddenGames,
    companionTelemetryBarEnabled = companionTelemetryBarEnabled,
    rommServerUrl = rommServerUrl,
    rommAuthMode = rommAuthMode.name,
    rommUsername = rommUsername,
    rommAutoScrapeAfterDownload = rommAutoScrapeAfterDownload,
    raUsername = raUsername,
    bottomDockEnabled = bottomDockEnabled,
    autoHideBottomDock = autoHideBottomDock,
    bottomDockSlotCount = bottomDockSlotCount,
    bottomDockPackages = bottomDockPackages,
    childProfiles = childProfiles,
    childAutoMidnightResetEnabled = childAutoMidnightResetEnabled,
    consoleBrowseMemoryEncoded = encodeConsoleBrowseMemoryMap(consoleBrowseMemory),
    walkthroughGuidesEncoded = encodeWalkthroughGuideMap(walkthroughGuides),
    launchZoomAnimationEnabled = launchZoomAnimationEnabled,
    homeMusicSource = homeMusicSource.name,
    customMusicFolderPath = customMusicFolderPath,
    amoledSaverTimeoutMinutes = amoledSaverTimeoutMinutes,
    saveVaultFoldersCsv = saveVaultFoldersCsv,
    use24HourClock = use24HourClock
)

@Serializable
data class BackupPlatformOverride(
    val id: String,
    val customFolderPath: String? = null,
    val defaultEmulatorId: String? = null,
    val childAllowedMask: Int = 0
)

@Serializable
data class BackupCustomEmulator(
    val id: String,
    val name: String,
    val packageName: String,
    val activityName: String = "",
    val action: String = "android.intent.action.VIEW",
    val uriMode: String = "CONTENT_URI_DATA",
    val pathExtraKey: String? = null,
    val corePath: String? = null,
    val supportedPlatformIdsCsv: String = "",
    val usesDualScreen: Boolean = false
)

@Serializable
data class BackupGameUserState(
    val uniqueKey: String,
    val platformId: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val playtimeSeconds: Long = 0L,
    val launchCount: Int = 0,
    val emulatorOverrideId: String? = null,
    val notes: String = "",
    val completionStatus: String = "UNPLAYED",
    val isMetadataCustomized: Boolean = false,
    val customTitle: String? = null,
    val customSortTitle: String? = null,
    val customGenre: String? = null,
    val customReleaseDate: String? = null,
    val customDeveloper: String? = null,
    val customRegion: String? = null,
    val preferredDisplayTarget: String = "AUTO",
    val retroArchConfigPath: String? = null,
    val referenceImagePathsCsv: String = "",
    val childAllowedMask: Int = 0,
    val childManualAllowMask: Int = 0,
    val childManualBlockMask: Int = 0,
    val childFavoriteMask: Int = 0,
    val ageRating: String? = null
)

@Serializable
data class PortableCollectionGameRef(
    val uniqueKey: String,
    val platformId: String = "",
    val fileName: String = ""
)

@Serializable
data class BackupCollection(
    val name: String,
    val description: String = "",
    val createdAt: Long = 0L,
    val gameUniqueKeys: List<String> = emptyList(),
    val portableGameRefs: List<PortableCollectionGameRef> = emptyList(),
    val childAllowedMask: Int = 0
)

@Serializable
data class BackupAppPreference(
    val packageName: String,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isPinnedGame: Boolean = false,
    val preferredDisplayMode: String = "AUTO",
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val childAllowedMask: Int = 0,
    val childFavoriteMask: Int = 0
)

@Serializable
data class BackupAppFolder(
    val name: String,
    val accentHex: String = "#38BDF8",
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val packageNames: List<String> = emptyList()
)

@Serializable
data class BackupPlannedAchievement(
    val achievementId: Int,
    val gameId: Int,
    val gameTitle: String,
    val consoleName: String,
    val title: String,
    val description: String,
    val points: Int,
    val trueRatio: Int,
    val achievementType: String? = null,
    val badgeName: String,
    val unlockRatePercent: Float = 0f,
    val priority: Int = 1,
    val note: String = "",
    val addedAt: Long = 0L,
    val isCompleted: Boolean = false
)

@Serializable
data class InfinityBackupBundle(
    val schemaVersion: Int = CURRENT_BACKUP_SCHEMA_VERSION,
    val roomSchemaVersion: Int = InfinityDatabase.CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val appVersionName: String = "",
    val includesSecrets: Boolean = false,
    val settings: BackupSettingsSnapshot = BackupSettingsSnapshot(),
    val platformOverrides: List<BackupPlatformOverride> = emptyList(),
    val customEmulators: List<BackupCustomEmulator> = emptyList(),
    val gameUserStates: List<BackupGameUserState> = emptyList(),
    val collections: List<BackupCollection> = emptyList(),
    val appPreferences: List<BackupAppPreference> = emptyList(),
    val appFolders: List<BackupAppFolder> = emptyList(),
    val plannedAchievements: List<BackupPlannedAchievement> = emptyList()
)

data class BackupImportSummary(
    val exportedAtEpochMs: Long,
    val platformsRestored: Int,
    val customEmulatorsRestored: Int,
    val gameStatesRestored: Int,
    val missingGamesSkipped: Int,
    val collectionsRestored: Int,
    val appPreferencesRestored: Int,
    val appFoldersRestored: Int,
    val plannedAchievementsRestored: Int
)

private val backupJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

fun encodeBackupBundle(bundle: InfinityBackupBundle): String {
    return backupJson.encodeToString(bundle.copy(includesSecrets = false))
}

fun decodeBackupBundle(rawJson: String): Result<InfinityBackupBundle> = runCatching {
    require(rawJson.isNotBlank()) { "Backup file is empty" }
    val decoded = backupJson.decodeFromString<InfinityBackupBundle>(rawJson)
    require(decoded.schemaVersion in 1..CURRENT_BACKUP_SCHEMA_VERSION) {
        "Unsupported backup version v${decoded.schemaVersion} (app supports up to v$CURRENT_BACKUP_SCHEMA_VERSION)"
    }
    decoded
}

/**
 * Extracts fallback `(platformId, fileName)` from a legacy `uniqueKey` (e.g., `"snes:/storage/.../Chrono Trigger.sfc"`
 * or `"psx:content://.../Final%20Fantasy%20VII.chd"`) so backups remain portable across SD card / device moves.
 */
internal fun extractPortableFallbackFromUniqueKey(uniqueKey: String): Pair<String, String>? {
    val colonIdx = uniqueKey.indexOf(':')
    if (colonIdx <= 0) return null
    val platformId = uniqueKey.substring(0, colonIdx).trim().lowercase()
    val rawLocation = uniqueKey.substring(colonIdx + 1)
    val decodedTail = runCatching {
        java.net.URLDecoder.decode(rawLocation, "UTF-8")
    }.getOrDefault(rawLocation)
    val fileName = decodedTail
        .substringAfterLast('/')
        .substringAfterLast(':')
        .trim()
        .lowercase()
    return if (platformId.isNotEmpty() && fileName.isNotEmpty()) platformId to fileName else null
}

internal class PortableGameLookupIndex(allGames: List<GameEntity>) {
    private val byUniqueKey: Map<String, GameEntity> = allGames.associateBy { it.uniqueKey }
    private val byPlatformAndFile: Map<Pair<String, String>, List<GameEntity>> = allGames
        .filter { !it.isDemo && it.fileName.isNotBlank() }
        .groupBy { it.platformId.lowercase() to it.fileName.lowercase() }

    fun resolve(
        uniqueKey: String,
        platformId: String = "",
        fileName: String = "",
        fileSizeBytes: Long = 0L
    ): GameEntity? {
        byUniqueKey[uniqueKey]?.let { return it }

        val targetPlatform = platformId.trim().lowercase()
        val targetFile = fileName.trim().lowercase()
        val keyPair = if (targetPlatform.isNotEmpty() && targetFile.isNotEmpty()) {
            targetPlatform to targetFile
        } else {
            extractPortableFallbackFromUniqueKey(uniqueKey)
        } ?: return null

        val candidates = byPlatformAndFile[keyPair] ?: return null
        if (candidates.size == 1 || fileSizeBytes <= 0L) {
            return candidates.first()
        }
        return candidates.firstOrNull { it.fileSizeBytes == fileSizeBytes } ?: candidates.first()
    }
}

class BackupManager(
    private val settingsRepository: SettingsRepository,
    private val platformDao: PlatformDao,
    private val gameDao: GameDao,
    private val collectionDao: CollectionDao,
    private val customEmulatorDao: CustomEmulatorDao,
    private val appPreferenceDao: AppPreferenceDao,
    private val appFolderDao: AppFolderDao,
    private val plannedAchievementDao: PlannedAchievementDao,
    private val diagnostics: DiagnosticsLogStore? = null,
    private val appVersionName: String = ""
) {

    suspend fun exportBackupJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsRepository.settingsFlow.first()
            val platforms = platformDao.getAllPlatforms()
            val customEmulators = customEmulatorDao.getAll()
            val allGames = gameDao.getAllGames()
            val gamesById = allGames.associateBy { it.id }
            val collections = collectionDao.getAllCollections()
            val collectionCrossRefs = collectionDao.getAllCrossRefs()
            val appPrefs = appPreferenceDao.getAll()
            val appFolders = appFolderDao.getAllFolders()
            val appFolderCrossRefs = appFolderDao.getAllCrossRefs()
            val plannedAchievements = plannedAchievementDao.getAll()

            val platformOverrides = platforms.mapNotNull { platform ->
                if (platform.customFolderPath != null || platform.defaultEmulatorId != null || platform.childAllowedMask != 0) {
                    BackupPlatformOverride(
                        id = platform.id,
                        customFolderPath = platform.customFolderPath,
                        defaultEmulatorId = platform.defaultEmulatorId,
                        childAllowedMask = platform.childAllowedMask
                    )
                } else {
                    null
                }
            }

            val gameUserStates = allGames.mapNotNull { game ->
                val hasState = game.isFavorite ||
                    game.isHidden ||
                    game.lastPlayedAt > 0L ||
                    game.playtimeSeconds > 0L ||
                    game.launchCount > 0 ||
                    !game.emulatorOverrideId.isNullOrBlank() ||
                    game.notes.isNotBlank() ||
                    game.completionStatus != "UNPLAYED" ||
                    game.isMetadataCustomized ||
                    game.preferredDisplayTarget != "AUTO" ||
                    !game.retroArchConfigPath.isNullOrBlank() ||
                    game.referenceImagePathsCsv.isNotBlank() ||
                    game.childAllowedMask != 0 ||
                    game.childManualAllowMask != 0 ||
                    game.childManualBlockMask != 0 ||
                    game.childFavoriteMask != 0 ||
                    !game.ageRating.isNullOrBlank()
                if (!game.isDemo && hasState) {
                    BackupGameUserState(
                        uniqueKey = game.uniqueKey,
                        platformId = game.platformId,
                        fileName = game.fileName,
                        fileSizeBytes = game.fileSizeBytes,
                        isFavorite = game.isFavorite,
                        isHidden = game.isHidden,
                        lastPlayedAt = game.lastPlayedAt,
                        playtimeSeconds = game.playtimeSeconds,
                        launchCount = game.launchCount,
                        emulatorOverrideId = game.emulatorOverrideId,
                        notes = game.notes,
                        completionStatus = game.completionStatus,
                        isMetadataCustomized = game.isMetadataCustomized,
                        customTitle = if (game.isMetadataCustomized) game.title else null,
                        customSortTitle = if (game.isMetadataCustomized) game.sortTitle else null,
                        customGenre = if (game.isMetadataCustomized) game.genre else null,
                        customReleaseDate = if (game.isMetadataCustomized) game.releaseDate else null,
                        customDeveloper = if (game.isMetadataCustomized) game.developer else null,
                        customRegion = if (game.isMetadataCustomized) game.region else null,
                        preferredDisplayTarget = game.preferredDisplayTarget,
                        retroArchConfigPath = game.retroArchConfigPath,
                        referenceImagePathsCsv = game.referenceImagePathsCsv,
                        childAllowedMask = game.childAllowedMask,
                        childManualAllowMask = game.childManualAllowMask,
                        childManualBlockMask = game.childManualBlockMask,
                        childFavoriteMask = game.childFavoriteMask,
                        ageRating = game.ageRating
                    )
                } else {
                    null
                }
            }

            val gamesByCollectionId = collectionCrossRefs.groupBy({ it.collectionId }) { ref ->
                gamesById[ref.gameId]
            }
            val backupCollections = collections.map { collection ->
                val memberGames = gamesByCollectionId[collection.id].orEmpty().filterNotNull().distinctBy { it.uniqueKey }
                BackupCollection(
                    name = collection.name,
                    description = collection.description,
                    createdAt = collection.createdAt,
                    gameUniqueKeys = memberGames.map { it.uniqueKey },
                    portableGameRefs = memberGames.map {
                        PortableCollectionGameRef(
                            uniqueKey = it.uniqueKey,
                            platformId = it.platformId,
                            fileName = it.fileName
                        )
                    },
                    childAllowedMask = collection.childAllowedMask
                )
            }

            val pkgsByFolderId = appFolderCrossRefs.groupBy({ it.folderId }) { it.packageName }
            val backupAppFolders = appFolders.map { folder ->
                BackupAppFolder(
                    name = folder.name,
                    accentHex = folder.accentHex,
                    sortOrder = folder.sortOrder,
                    createdAt = folder.createdAt,
                    packageNames = pkgsByFolderId[folder.id].orEmpty().distinct()
                )
            }

            val bundle = InfinityBackupBundle(
                schemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
                roomSchemaVersion = InfinityDatabase.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = System.currentTimeMillis(),
                appVersionName = appVersionName,
                includesSecrets = false,
                settings = settings.toBackupSnapshot(),
                platformOverrides = platformOverrides,
                customEmulators = customEmulators.map {
                    BackupCustomEmulator(
                        id = it.id,
                        name = it.name,
                        packageName = it.packageName,
                        activityName = it.activityName,
                        action = it.action,
                        uriMode = it.uriMode,
                        pathExtraKey = it.pathExtraKey,
                        corePath = it.corePath,
                        supportedPlatformIdsCsv = it.supportedPlatformIdsCsv,
                        usesDualScreen = it.usesDualScreen
                    )
                },
                gameUserStates = gameUserStates,
                collections = backupCollections,
                appPreferences = appPrefs.map {
                    BackupAppPreference(
                        packageName = it.packageName,
                        isFavorite = it.isFavorite,
                        isHidden = it.isHidden,
                        isPinnedGame = it.isPinnedGame,
                        preferredDisplayMode = it.preferredDisplayMode,
                        launchCount = it.launchCount,
                        lastLaunchedAt = it.lastLaunchedAt,
                        childAllowedMask = it.childAllowedMask,
                        childFavoriteMask = it.childFavoriteMask
                    )
                },
                appFolders = backupAppFolders,
                plannedAchievements = plannedAchievements.map {
                    BackupPlannedAchievement(
                        achievementId = it.achievementId,
                        gameId = it.gameId,
                        gameTitle = it.gameTitle,
                        consoleName = it.consoleName,
                        title = it.title,
                        description = it.description,
                        points = it.points,
                        trueRatio = it.trueRatio,
                        achievementType = it.achievementType,
                        badgeName = it.badgeName,
                        unlockRatePercent = it.unlockRatePercent,
                        priority = it.priority,
                        note = it.note,
                        addedAt = it.addedAt,
                        isCompleted = it.isCompleted
                    )
                }
            )

            val encoded = encodeBackupBundle(bundle)
            diagnostics?.info(
                category = LogCategory.BACKUP,
                tag = "BackupExport",
                message = "Exported portable non-secret backup (${bundle.gameUserStates.size} game states, ${bundle.collections.size} collections, ${bundle.customEmulators.size} emulators)"
            )
            encoded
        }.onFailure { err ->
            diagnostics?.error(
                category = LogCategory.BACKUP,
                tag = "BackupExport",
                message = "Failed to export backup: ${err.message ?: err::class.java.simpleName}"
            )
        }
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = decodeBackupBundle(rawJson).getOrThrow()

            settingsRepository.applyNonSecretBackup(bundle.settings)

            var platformsRestored = 0
            bundle.platformOverrides.forEach { override ->
                val existing = platformDao.getPlatformById(override.id)
                if (existing != null) {
                    platformDao.updateDefaultEmulator(override.id, override.defaultEmulatorId)
                    platformDao.updateCustomFolder(
                        platformId = override.id,
                        folderPath = override.customFolderPath,
                        treeUri = existing.customTreeUri
                    )
                    platformDao.updateChildAllowedMask(override.id, override.childAllowedMask)
                    platformsRestored++
                }
            }

            bundle.customEmulators.forEach { emu ->
                customEmulatorDao.upsert(
                    CustomEmulatorEntity(
                        id = emu.id,
                        name = emu.name,
                        packageName = emu.packageName,
                        activityName = emu.activityName,
                        action = emu.action,
                        uriMode = emu.uriMode,
                        pathExtraKey = emu.pathExtraKey,
                        corePath = emu.corePath,
                        supportedPlatformIdsCsv = emu.supportedPlatformIdsCsv,
                        usesDualScreen = emu.usesDualScreen
                    )
                )
            }

            val gameLookup = PortableGameLookupIndex(gameDao.getAllGames())
            var gameStatesRestored = 0
            var missingGamesSkipped = 0
            bundle.gameUserStates.forEach { state ->
                val existing = gameLookup.resolve(
                    uniqueKey = state.uniqueKey,
                    platformId = state.platformId,
                    fileName = state.fileName,
                    fileSizeBytes = state.fileSizeBytes
                )
                if (existing != null) {
                    val customLocked = state.isMetadataCustomized || existing.isMetadataCustomized
                    gameDao.updateGame(
                        existing.copy(
                            title = if (state.isMetadataCustomized && !state.customTitle.isNullOrBlank()) state.customTitle else existing.title,
                            sortTitle = if (state.isMetadataCustomized && !state.customSortTitle.isNullOrBlank()) state.customSortTitle else existing.sortTitle,
                            genre = if (state.isMetadataCustomized && state.customGenre != null) state.customGenre else existing.genre,
                            releaseDate = if (state.isMetadataCustomized && state.customReleaseDate != null) state.customReleaseDate else existing.releaseDate,
                            developer = if (state.isMetadataCustomized && state.customDeveloper != null) state.customDeveloper else existing.developer,
                            region = if (state.isMetadataCustomized && state.customRegion != null) state.customRegion else existing.region,
                            isMetadataCustomized = customLocked,
                            isFavorite = state.isFavorite,
                            isHidden = state.isHidden,
                            lastPlayedAt = maxOf(existing.lastPlayedAt, state.lastPlayedAt),
                            playtimeSeconds = maxOf(existing.playtimeSeconds, state.playtimeSeconds),
                            launchCount = maxOf(existing.launchCount, state.launchCount),
                            emulatorOverrideId = state.emulatorOverrideId ?: existing.emulatorOverrideId,
                            notes = state.notes.ifBlank { existing.notes },
                            completionStatus = if (state.completionStatus != "UNPLAYED") state.completionStatus else existing.completionStatus,
                            preferredDisplayTarget = if (state.preferredDisplayTarget != "AUTO") state.preferredDisplayTarget else existing.preferredDisplayTarget,
                            retroArchConfigPath = state.retroArchConfigPath ?: existing.retroArchConfigPath,
                            referenceImagePathsCsv = state.referenceImagePathsCsv.ifBlank { existing.referenceImagePathsCsv },
                            childAllowedMask = existing.childAllowedMask or state.childAllowedMask,
                            childManualAllowMask = existing.childManualAllowMask or state.childManualAllowMask,
                            childManualBlockMask = existing.childManualBlockMask or state.childManualBlockMask,
                            childFavoriteMask = existing.childFavoriteMask or state.childFavoriteMask,
                            ageRating = existing.ageRating ?: state.ageRating
                        )
                    )
                    gameStatesRestored++
                } else {
                    missingGamesSkipped++
                }
            }

            val existingCollections = collectionDao.getAllCollections()
                .associateBy { it.name.trim().lowercase() }
                .toMutableMap()
            var collectionsRestored = 0
            bundle.collections.forEach { col ->
                val key = col.name.trim().lowercase()
                if (key.isEmpty()) return@forEach
                val existing = existingCollections[key]
                val collectionId = if (existing != null) {
                    collectionDao.updateCollection(existing.id, col.name.trim(), col.description)
                    collectionDao.updateChildAllowedMask(existing.id, existing.childAllowedMask or col.childAllowedMask)
                    existing.id
                } else {
                    val createdAt = if (col.createdAt > 0L) col.createdAt else System.currentTimeMillis()
                    val newId = collectionDao.insertCollection(
                        CollectionEntity(
                            name = col.name.trim(),
                            description = col.description,
                            createdAt = createdAt,
                            childAllowedMask = col.childAllowedMask
                        )
                    )
                    existingCollections[key] = CollectionEntity(
                        id = newId,
                        name = col.name.trim(),
                        description = col.description,
                        createdAt = createdAt,
                        childAllowedMask = col.childAllowedMask
                    )
                    newId
                }

                val refsToRestore: List<PortableCollectionGameRef> = if (col.portableGameRefs.isNotEmpty()) {
                    col.portableGameRefs
                } else {
                    col.gameUniqueKeys.map { PortableCollectionGameRef(uniqueKey = it) }
                }
                refsToRestore.forEach { ref ->
                    val game = gameLookup.resolve(
                        uniqueKey = ref.uniqueKey,
                        platformId = ref.platformId,
                        fileName = ref.fileName
                    )
                    if (game != null) {
                        collectionDao.addGameToCollection(
                            GameCollectionCrossRef(collectionId = collectionId, gameId = game.id)
                        )
                    }
                }
                collectionsRestored++
            }

            bundle.appPreferences.forEach { pref ->
                appPreferenceDao.upsert(
                    AppPreferenceEntity(
                        packageName = pref.packageName,
                        isFavorite = pref.isFavorite,
                        isHidden = pref.isHidden,
                        isPinnedGame = pref.isPinnedGame,
                        preferredDisplayMode = pref.preferredDisplayMode,
                        launchCount = pref.launchCount,
                        lastLaunchedAt = pref.lastLaunchedAt,
                        childAllowedMask = pref.childAllowedMask,
                        childFavoriteMask = pref.childFavoriteMask
                    )
                )
            }

            val existingFolders = appFolderDao.getAllFolders()
                .associateBy { it.name.trim().lowercase() }
                .toMutableMap()
            var appFoldersRestored = 0
            bundle.appFolders.forEach { folder ->
                val key = folder.name.trim().lowercase()
                if (key.isEmpty()) return@forEach
                val existing = existingFolders[key]
                val folderId = if (existing != null) {
                    appFolderDao.updateFolder(existing.id, folder.name.trim(), folder.accentHex)
                    existing.id
                } else {
                    val createdAt = if (folder.createdAt > 0L) folder.createdAt else System.currentTimeMillis()
                    val newId = appFolderDao.insertFolder(
                        AppFolderEntity(
                            name = folder.name,
                            accentHex = folder.accentHex,
                            sortOrder = folder.sortOrder,
                            createdAt = createdAt
                        )
                    )
                    existingFolders[key] = AppFolderEntity(
                        id = newId,
                        name = folder.name.trim(),
                        accentHex = folder.accentHex,
                        sortOrder = folder.sortOrder,
                        createdAt = createdAt
                    )
                    newId
                }
                folder.packageNames.forEach { pkg ->
                    if (pkg.isNotBlank()) {
                        appFolderDao.addAppToFolder(AppFolderCrossRef(folderId = folderId, packageName = pkg))
                    }
                }
                appFoldersRestored++
            }

            bundle.plannedAchievements.forEach { item ->
                plannedAchievementDao.upsert(
                    PlannedAchievementEntity(
                        achievementId = item.achievementId,
                        gameId = item.gameId,
                        gameTitle = item.gameTitle,
                        consoleName = item.consoleName,
                        title = item.title,
                        description = item.description,
                        points = item.points,
                        trueRatio = item.trueRatio,
                        achievementType = item.achievementType,
                        badgeName = item.badgeName,
                        unlockRatePercent = item.unlockRatePercent,
                        priority = item.priority,
                        note = item.note,
                        addedAt = item.addedAt,
                        isCompleted = item.isCompleted
                    )
                )
            }

            val summary = BackupImportSummary(
                exportedAtEpochMs = bundle.exportedAtEpochMs,
                platformsRestored = platformsRestored,
                customEmulatorsRestored = bundle.customEmulators.size,
                gameStatesRestored = gameStatesRestored,
                missingGamesSkipped = missingGamesSkipped,
                collectionsRestored = collectionsRestored,
                appPreferencesRestored = bundle.appPreferences.size,
                appFoldersRestored = appFoldersRestored,
                plannedAchievementsRestored = bundle.plannedAchievements.size
            )
            diagnostics?.info(
                category = LogCategory.BACKUP,
                tag = "BackupImport",
                message = "Imported portable backup: ${summary.gameStatesRestored} game states, ${summary.collectionsRestored} collections, ${summary.platformsRestored} platforms, ${summary.customEmulatorsRestored} emulators (${summary.missingGamesSkipped} un-scanned skipped)"
            )
            summary
        }.onFailure { err ->
            diagnostics?.error(
                category = LogCategory.BACKUP,
                tag = "BackupImport",
                message = "Failed to import backup: ${err.message ?: err::class.java.simpleName}"
            )
        }
    }
}
