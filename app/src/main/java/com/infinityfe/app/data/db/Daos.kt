package com.infinityfe.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlatformDao {
    @Query(
        """
        SELECT p.*, COUNT(DISTINCT CASE WHEN g.isHidden = 0 THEN g.id ELSE NULL END) AS gameCount
        FROM platforms p
        LEFT JOIN games g ON p.id = g.platformId
        GROUP BY p.id
        ORDER BY p.sortOrder ASC
        """
    )
    fun observePlatformsWithCount(): Flow<List<PlatformWithCount>>

    @Query("SELECT * FROM platforms ORDER BY sortOrder ASC")
    suspend fun getAllPlatforms(): List<PlatformEntity>

    @Query("SELECT * FROM platforms WHERE id = :platformId LIMIT 1")
    suspend fun getPlatformById(platformId: String): PlatformEntity?

    @Query("SELECT COUNT(*) FROM platforms")
    suspend fun countPlatforms(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlatformsIfMissing(platforms: List<PlatformEntity>)

    @Query(
        """
        UPDATE platforms SET
            displayName = :displayName,
            shortName = :shortName,
            manufacturer = :manufacturer,
            releaseYear = :releaseYear,
            folderNamesCsv = :folderNamesCsv,
            extensionsCsv = :extensionsCsv,
            accentHex = :accentHex,
            usesDualScreenByDefault = :usesDualScreenByDefault,
            libretroSystemName = :libretroSystemName,
            screenScraperSystemId = :screenScraperSystemId,
            sortOrder = :sortOrder
        WHERE id = :id
        """
    )
    suspend fun updateCatalogMetadata(
        id: String,
        displayName: String,
        shortName: String,
        manufacturer: String,
        releaseYear: Int,
        folderNamesCsv: String,
        extensionsCsv: String,
        accentHex: String,
        usesDualScreenByDefault: Boolean,
        libretroSystemName: String,
        screenScraperSystemId: Int,
        sortOrder: Int
    )

    @Transaction
    suspend fun syncCatalogPlatforms(platforms: List<PlatformEntity>) {
        insertPlatformsIfMissing(platforms)
        platforms.forEach { p ->
            updateCatalogMetadata(
                id = p.id,
                displayName = p.displayName,
                shortName = p.shortName,
                manufacturer = p.manufacturer,
                releaseYear = p.releaseYear,
                folderNamesCsv = p.folderNamesCsv,
                extensionsCsv = p.extensionsCsv,
                accentHex = p.accentHex,
                usesDualScreenByDefault = p.usesDualScreenByDefault,
                libretroSystemName = p.libretroSystemName,
                screenScraperSystemId = p.screenScraperSystemId,
                sortOrder = p.sortOrder
            )
        }
    }

    @Query("UPDATE platforms SET defaultEmulatorId = :emulatorId WHERE id = :platformId")
    suspend fun updateDefaultEmulator(platformId: String, emulatorId: String?)

    @Transaction
    suspend fun updateDefaultEmulators(updates: Map<String, String?>) {
        updates.forEach { (platformId, emulatorId) ->
            updateDefaultEmulator(platformId, emulatorId)
        }
    }

    @Query("UPDATE platforms SET customFolderPath = :folderPath, customTreeUri = :treeUri WHERE id = :platformId")
    suspend fun updateCustomFolder(platformId: String, folderPath: String?, treeUri: String?)

    @Query("UPDATE platforms SET childAllowedMask = :mask WHERE id = :platformId")
    suspend fun updateChildAllowedMask(platformId: String, mask: Int)
}

@Dao
interface GameDao {
    @Query("SELECT * FROM games WHERE isHidden = 0 ORDER BY sortTitle ASC")
    fun observeAllVisibleGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games ORDER BY sortTitle ASC")
    fun observeAllGamesIncludingHidden(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE platformId = :platformId AND isHidden = 0 ORDER BY sortTitle ASC")
    fun observeGamesByPlatform(platformId: String): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE isFavorite = 1 AND isHidden = 0 ORDER BY sortTitle ASC")
    fun observeFavoriteGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE lastPlayedAt > 0 AND isHidden = 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeRecentGames(limit: Int = 50): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE playtimeSeconds > 0 AND isHidden = 0 ORDER BY playtimeSeconds DESC LIMIT :limit")
    fun observeMostPlayedGames(limit: Int = 50): Flow<List<GameEntity>>

    @Query(
        """
        SELECT DISTINCT g.* FROM games g
        INNER JOIN game_collection_cross_ref ref ON g.id = ref.gameId
        WHERE ref.collectionId = :collectionId AND g.isHidden = 0
        ORDER BY g.sortTitle ASC
        """
    )
    fun observeGamesInCollection(collectionId: Long): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :gameId LIMIT 1")
    fun observeGameById(gameId: Long): Flow<GameEntity?>

    @Query("SELECT * FROM games WHERE id = :gameId LIMIT 1")
    suspend fun getGameById(gameId: Long): GameEntity?

    @Query("SELECT * FROM games WHERE uniqueKey = :uniqueKey LIMIT 1")
    suspend fun getGameByUniqueKey(uniqueKey: String): GameEntity?

    @Query("SELECT * FROM games WHERE uniqueKey IN (:uniqueKeys)")
    suspend fun getGamesByUniqueKeys(uniqueKeys: List<String>): List<GameEntity>

    @Query("SELECT * FROM games WHERE romPath = :romPath LIMIT 1")
    suspend fun getGameByRomPath(romPath: String): GameEntity?

    @Query("SELECT * FROM games WHERE romPath IN (:romPaths)")
    suspend fun getGamesByRomPaths(romPaths: List<String>): List<GameEntity>

    @Query("SELECT * FROM games WHERE platformId = :platformId")
    suspend fun getGamesByPlatform(platformId: String): List<GameEntity>

    @Query("SELECT * FROM games")
    suspend fun getAllGames(): List<GameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: GameEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<GameEntity>): List<Long>

    @Update
    suspend fun updateGame(game: GameEntity)

    @Update
    suspend fun updateGames(games: List<GameEntity>)

    @Query("UPDATE games SET isFavorite = :favorite WHERE id = :gameId")
    suspend fun setFavorite(gameId: Long, favorite: Boolean)

    @Query("UPDATE games SET isHidden = :hidden WHERE id = :gameId")
    suspend fun setHidden(gameId: Long, hidden: Boolean)

    @Query("UPDATE games SET notes = :notes WHERE id = :gameId")
    suspend fun updateNotes(gameId: Long, notes: String)

    @Query("UPDATE games SET emulatorOverrideId = :emulatorId WHERE id = :gameId")
    suspend fun setEmulatorOverride(gameId: Long, emulatorId: String?)

    @Query("UPDATE games SET completionStatus = :status WHERE id = :gameId")
    suspend fun setCompletionStatus(gameId: Long, status: String)

    @Query("UPDATE games SET preferredDisplayTarget = :target WHERE id = :gameId")
    suspend fun setPreferredDisplayTarget(gameId: Long, target: String)

    @Query("UPDATE games SET retroArchConfigPath = :configPath WHERE id = :gameId")
    suspend fun setRetroArchConfigPath(gameId: Long, configPath: String?)

    @Query("UPDATE games SET referenceImagePathsCsv = :pathsCsv WHERE id = :gameId")
    suspend fun setReferenceImagePathsCsv(gameId: Long, pathsCsv: String)

    @Query("UPDATE games SET childAllowedMask = :mask WHERE id = :gameId")
    suspend fun setChildAllowedMask(gameId: Long, mask: Int)

    @Query(
        """
        UPDATE games
        SET childAllowedMask = :allowedMask,
            childManualAllowMask = :manualAllowMask,
            childManualBlockMask = :manualBlockMask
        WHERE id = :gameId
        """
    )
    suspend fun setChildGameMasks(
        gameId: Long,
        allowedMask: Int,
        manualAllowMask: Int,
        manualBlockMask: Int
    )

    @Query("UPDATE games SET childFavoriteMask = :mask WHERE id = :gameId")
    suspend fun setChildFavoriteMask(gameId: Long, mask: Int)

    @Query(
        """
        UPDATE games
        SET title = :title,
            sortTitle = :sortTitle,
            genre = :genre,
            releaseDate = :releaseDate,
            developer = :developer,
            region = :region,
            isMetadataCustomized = :isCustomized
        WHERE id = :gameId
        """
    )
    suspend fun updateCustomMetadata(
        gameId: Long,
        title: String,
        sortTitle: String,
        genre: String?,
        releaseDate: String?,
        developer: String?,
        region: String?,
        isCustomized: Boolean = true
    )

    @Query(
        """
        UPDATE games
        SET uniqueKey = :uniqueKey,
            romPath = :romPath,
            romUri = :romUri,
            fileName = :fileName,
            fileSizeBytes = :fileSizeBytes,
            fileLastModifiedMs = :fileLastModifiedMs
        WHERE id = :gameId
        """
    )
    suspend fun updateMovedRomLocation(
        gameId: Long,
        uniqueKey: String,
        romPath: String?,
        romUri: String?,
        fileName: String,
        fileSizeBytes: Long,
        fileLastModifiedMs: Long
    )

    @Query(
        """
        UPDATE games
        SET coverArtPath = COALESCE(:coverPath, coverArtPath),
            heroArtPath = COALESCE(:heroPath, heroArtPath),
            logoPath = COALESCE(:logoPath, logoPath),
            screenshotPath = COALESCE(:screenshotPath, screenshotPath)
        WHERE id = :gameId
        """
    )
    suspend fun updateArtworkPaths(
        gameId: Long,
        coverPath: String? = null,
        heroPath: String? = null,
        logoPath: String? = null,
        screenshotPath: String? = null
    )

    @Query(
        """
        UPDATE games
        SET synopsis = COALESCE(:synopsis, synopsis),
            developer = CASE WHEN isMetadataCustomized = 1 AND developer IS NOT NULL AND developer != '' THEN developer ELSE COALESCE(:developer, developer) END,
            publisher = COALESCE(:publisher, publisher),
            releaseDate = CASE WHEN isMetadataCustomized = 1 AND releaseDate IS NOT NULL AND releaseDate != '' THEN releaseDate ELSE COALESCE(:releaseDate, releaseDate) END,
            genre = CASE WHEN isMetadataCustomized = 1 AND genre IS NOT NULL AND genre != '' THEN genre ELSE COALESCE(:genre, genre) END,
            players = COALESCE(:players, players),
            rating = COALESCE(:rating, rating),
            ageRating = COALESCE(:ageRating, ageRating)
        WHERE id = :gameId
        """
    )
    suspend fun updateMetadata(
        gameId: Long,
        synopsis: String?,
        developer: String?,
        publisher: String?,
        releaseDate: String?,
        genre: String?,
        players: String?,
        rating: Float?,
        ageRating: String? = null
    )

    @Query(
        """
        UPDATE games
        SET launchCount = launchCount + 1,
            lastPlayedAt = :launchedAt
        WHERE id = :gameId
        """
    )
    suspend fun recordLaunch(gameId: Long, launchedAt: Long)

    @Query("UPDATE games SET playtimeSeconds = playtimeSeconds + :deltaSeconds WHERE id = :gameId")
    suspend fun addPlaytime(gameId: Long, deltaSeconds: Long)

    @Query("DELETE FROM games WHERE isDemo = 1")
    suspend fun deleteDemoGames()

    @Query("DELETE FROM games WHERE platformId = :platformId AND uniqueKey NOT IN (:activeUniqueKeys)")
    suspend fun deleteMissingForPlatform(platformId: String, activeUniqueKeys: List<String>)

    @Query("DELETE FROM games WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM games WHERE platformId = :platformId")
    suspend fun deleteAllForPlatform(platformId: String)

    @Transaction
    suspend fun upsertScannedGame(scanned: GameEntity): Long {
        val existing = getGameByUniqueKey(scanned.uniqueKey)
            ?: scanned.romPath?.takeIf { it.isNotBlank() }?.let { getGameByRomPath(it) }
        return if (existing == null) {
            insertGame(scanned)
        } else {
            updateGame(mergeScannedGame(existing, scanned))
            existing.id
        }
    }

    @Transaction
    suspend fun upsertScannedGamesBatch(games: List<GameEntity>) {
        if (games.isEmpty()) return
        if (games.size == 1) {
            upsertScannedGame(games[0])
            return
        }

        val byKey = HashMap<String, GameEntity>(games.size)
        val byPath = HashMap<String, GameEntity>(games.size)

        val uniqueKeys = games.map { it.uniqueKey }.distinct()
        uniqueKeys.chunked(500).forEach { chunk ->
            getGamesByUniqueKeys(chunk).forEach { existing ->
                byKey[existing.uniqueKey] = existing
                existing.romPath?.takeIf { it.isNotBlank() }?.let { byPath[it] = existing }
            }
        }

        val unresolvedPaths = games.mapNotNull { g ->
            if (byKey.containsKey(g.uniqueKey)) null
            else g.romPath?.takeIf { it.isNotBlank() }
        }.distinct()
        unresolvedPaths.chunked(500).forEach { chunk ->
            getGamesByRomPaths(chunk).forEach { existing ->
                byKey[existing.uniqueKey] = existing
                existing.romPath?.takeIf { it.isNotBlank() }?.let { byPath[it] = existing }
            }
        }

        val toInsert = ArrayList<GameEntity>(games.size)
        val toUpdateById = LinkedHashMap<Long, GameEntity>(games.size)
        val insertedByKey = HashMap<String, Int>(games.size)
        val insertedByPath = HashMap<String, Int>(games.size)

        for (scanned in games) {
            val path = scanned.romPath?.takeIf { it.isNotBlank() }
            val existing = byKey[scanned.uniqueKey] ?: path?.let { byPath[it] }
            if (existing != null) {
                val base = toUpdateById[existing.id] ?: existing
                val merged = mergeScannedGame(base, scanned)
                toUpdateById[existing.id] = merged
                byKey[merged.uniqueKey] = merged
                merged.romPath?.takeIf { it.isNotBlank() }?.let { byPath[it] = merged }
            } else {
                val dupInsertIdx = insertedByKey[scanned.uniqueKey] ?: path?.let { insertedByPath[it] }
                if (dupInsertIdx != null) {
                    val merged = mergeScannedGame(toInsert[dupInsertIdx], scanned)
                    toInsert[dupInsertIdx] = merged
                    insertedByKey[merged.uniqueKey] = dupInsertIdx
                    merged.romPath?.takeIf { it.isNotBlank() }?.let { insertedByPath[it] = dupInsertIdx }
                } else {
                    val idx = toInsert.size
                    toInsert.add(scanned)
                    insertedByKey[scanned.uniqueKey] = idx
                    if (path != null) insertedByPath[path] = idx
                }
            }
        }

        if (toInsert.isNotEmpty()) {
            insertGames(toInsert)
        }
        if (toUpdateById.isNotEmpty()) {
            updateGames(toUpdateById.values.toList())
        }
    }
}

internal fun mergeScannedGame(existing: GameEntity, scanned: GameEntity): GameEntity {
    val locked = existing.isMetadataCustomized
    return existing.copy(
        platformId = scanned.platformId,
        title = if (locked && existing.title.isNotBlank()) existing.title else existing.title.ifBlank { scanned.title },
        sortTitle = if (locked && existing.sortTitle.isNotBlank()) existing.sortTitle else existing.sortTitle.ifBlank { scanned.sortTitle },
        romPath = scanned.romPath ?: existing.romPath,
        romUri = scanned.romUri ?: existing.romUri,
        fileName = scanned.fileName,
        isFavorite = existing.isFavorite || scanned.isFavorite,
        region = if (locked && !existing.region.isNullOrBlank()) existing.region else (existing.region ?: scanned.region),
        revision = existing.revision ?: scanned.revision,
        coverArtPath = existing.coverArtPath ?: scanned.coverArtPath,
        heroArtPath = existing.heroArtPath ?: scanned.heroArtPath,
        logoPath = existing.logoPath ?: scanned.logoPath,
        screenshotPath = existing.screenshotPath ?: scanned.screenshotPath,
        synopsis = existing.synopsis ?: scanned.synopsis,
        developer = if (locked && !existing.developer.isNullOrBlank()) existing.developer else (existing.developer ?: scanned.developer),
        publisher = existing.publisher ?: scanned.publisher,
        releaseDate = if (locked && !existing.releaseDate.isNullOrBlank()) existing.releaseDate else (existing.releaseDate ?: scanned.releaseDate),
        genre = if (locked && !existing.genre.isNullOrBlank()) existing.genre else (existing.genre ?: scanned.genre),
        players = existing.players ?: scanned.players,
        rating = existing.rating ?: scanned.rating,
        ageRating = existing.ageRating ?: scanned.ageRating,
        fileSizeBytes = scanned.fileSizeBytes,
        fileLastModifiedMs = scanned.fileLastModifiedMs
    )
}

@Dao
interface CollectionDao {
    @Query(
        """
        SELECT c.*, COUNT(DISTINCT ref.gameId) AS gameCount
        FROM collections c
        LEFT JOIN game_collection_cross_ref ref ON c.id = ref.collectionId
        GROUP BY c.id
        ORDER BY c.name ASC
        """
    )
    fun observeCollectionsWithCount(): Flow<List<CollectionWithCount>>

    @Query("SELECT * FROM collections ORDER BY name ASC")
    suspend fun getAllCollections(): List<CollectionEntity>

    @Query("SELECT * FROM game_collection_cross_ref")
    fun observeAllCrossRefs(): Flow<List<GameCollectionCrossRef>>

    @Query("SELECT * FROM game_collection_cross_ref")
    suspend fun getAllCrossRefs(): List<GameCollectionCrossRef>

    @Query("SELECT collectionId FROM game_collection_cross_ref WHERE gameId = :gameId")
    fun observeCollectionIdsForGame(gameId: Long): Flow<List<Long>>

    @Insert
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Query("UPDATE collections SET name = :name, description = :description WHERE id = :collectionId")
    suspend fun updateCollection(collectionId: Long, name: String, description: String)

    @Query("UPDATE collections SET childAllowedMask = :mask WHERE id = :collectionId")
    suspend fun updateChildAllowedMask(collectionId: Long, mask: Int)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addGameToCollection(crossRef: GameCollectionCrossRef)

    @Query("DELETE FROM game_collection_cross_ref WHERE collectionId = :collectionId AND gameId = :gameId")
    suspend fun removeGameFromCollection(collectionId: Long, gameId: Long)
}

@Dao
interface CustomEmulatorDao {
    @Query("SELECT * FROM custom_emulators ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomEmulatorEntity>>

    @Query("SELECT * FROM custom_emulators ORDER BY name ASC")
    suspend fun getAll(): List<CustomEmulatorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(emulator: CustomEmulatorEntity)

    @Query("DELETE FROM custom_emulators WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AppPreferenceDao {
    @Query("SELECT * FROM app_preferences")
    fun observeAll(): Flow<List<AppPreferenceEntity>>

    @Query("SELECT * FROM app_preferences")
    suspend fun getAll(): List<AppPreferenceEntity>

    @Query("SELECT * FROM app_preferences WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pref: AppPreferenceEntity)
}

@Dao
interface AppFolderDao {
    @Query("SELECT * FROM app_folders ORDER BY sortOrder ASC, name ASC")
    fun observeAllFolders(): Flow<List<AppFolderEntity>>

    @Query("SELECT * FROM app_folders ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllFolders(): List<AppFolderEntity>

    @Query("SELECT * FROM app_folder_cross_ref")
    fun observeAllCrossRefs(): Flow<List<AppFolderCrossRef>>

    @Query("SELECT * FROM app_folder_cross_ref")
    suspend fun getAllCrossRefs(): List<AppFolderCrossRef>

    @Insert
    suspend fun insertFolder(folder: AppFolderEntity): Long

    @Query("UPDATE app_folders SET name = :name, accentHex = :accentHex WHERE id = :folderId")
    suspend fun updateFolder(folderId: Long, name: String, accentHex: String)

    @Query("DELETE FROM app_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAppToFolder(crossRef: AppFolderCrossRef)

    @Query("DELETE FROM app_folder_cross_ref WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun removeAppFromFolder(folderId: Long, packageName: String)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM download_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadItemEntity?

    @Query("SELECT * FROM download_items WHERE status = 'QUEUED' ORDER BY createdAt ASC")
    suspend fun getQueuedDownloads(): List<DownloadItemEntity>

    @Query("SELECT * FROM download_items WHERE status IN ('QUEUED', 'DOWNLOADING') ORDER BY createdAt ASC")
    suspend fun getPendingDownloads(): List<DownloadItemEntity>

    @Query("SELECT * FROM download_items WHERE rommRomId = :rommRomId AND status IN ('QUEUED', 'DOWNLOADING', 'PAUSED') LIMIT 1")
    suspend fun getActiveByRomId(rommRomId: Int): DownloadItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadItemEntity): Long

    @Query("UPDATE download_items SET downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, status = :status WHERE id = :id")
    suspend fun updateProgress(id: Long, downloadedBytes: Long, totalBytes: Long, status: String)

    @Query("UPDATE download_items SET status = :status, errorMessage = :errorMessage WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, errorMessage: String?)

    @Query("UPDATE download_items SET status = 'COMPLETED', destinationPath = :destinationPath, totalBytes = :totalBytes, downloadedBytes = :totalBytes, completedAt = :completedAt, localGameId = :localGameId, errorMessage = NULL WHERE id = :id")
    suspend fun markCompleted(id: Long, destinationPath: String, totalBytes: Long, completedAt: Long, localGameId: Long?)

    @Query("DELETE FROM download_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM download_items WHERE status IN (:statuses)")
    suspend fun deleteByStatuses(statuses: List<String>)

    @Query("UPDATE download_items SET status = 'FAILED', errorMessage = :errorMessage WHERE status IN ('QUEUED', 'DOWNLOADING')")
    suspend fun resetInterruptedDownloads(errorMessage: String)

    @Query("UPDATE download_items SET status = 'QUEUED', errorMessage = NULL WHERE status = 'DOWNLOADING'")
    suspend fun requeueInterruptedDownloads()
}

@Dao
interface PlannedAchievementDao {
    @Query("SELECT * FROM planned_achievements ORDER BY isCompleted ASC, priority DESC, addedAt ASC")
    fun observeAll(): Flow<List<PlannedAchievementEntity>>

    @Query("SELECT * FROM planned_achievements ORDER BY isCompleted ASC, priority DESC, addedAt ASC")
    suspend fun getAll(): List<PlannedAchievementEntity>

    @Query("SELECT * FROM planned_achievements WHERE gameId = :gameId ORDER BY isCompleted ASC, priority DESC, addedAt ASC")
    fun observeByGame(gameId: Int): Flow<List<PlannedAchievementEntity>>

    @Query("SELECT * FROM planned_achievements WHERE achievementId = :achievementId LIMIT 1")
    suspend fun getById(achievementId: Int): PlannedAchievementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PlannedAchievementEntity)

    @Query("UPDATE planned_achievements SET priority = :priority WHERE achievementId = :achievementId")
    suspend fun updatePriority(achievementId: Int, priority: Int)

    @Query("UPDATE planned_achievements SET note = :note WHERE achievementId = :achievementId")
    suspend fun updateNote(achievementId: Int, note: String)

    @Query("UPDATE planned_achievements SET isCompleted = :completed WHERE achievementId = :achievementId")
    suspend fun markCompleted(achievementId: Int, completed: Boolean)

    @Query("DELETE FROM planned_achievements WHERE achievementId = :achievementId")
    suspend fun deleteById(achievementId: Int)
}
