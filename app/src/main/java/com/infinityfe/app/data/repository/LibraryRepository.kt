package com.infinityfe.app.data.repository

import com.infinityfe.app.data.catalog.DefaultPlatforms
import com.infinityfe.app.data.db.CollectionDao
import com.infinityfe.app.data.db.CollectionEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.CustomEmulatorDao
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.db.GameCollectionCrossRef
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.PlatformWithCount
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.prefs.KidAgeRatingTier
import com.infinityfe.app.data.prefs.KidRatingAutoFillEngine
import com.infinityfe.app.data.prefs.childProfileBit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class ChildRatingAutoFillSummary(
    val addedCount: Int,
    val removedCount: Int,
    val matchedTotalCount: Int,
    val keptManualAllowCount: Int,
    val keptManualBlockCount: Int
)

class LibraryRepository(
    private val platformDao: PlatformDao,
    private val gameDao: GameDao,
    private val collectionDao: CollectionDao,
    private val customEmulatorDao: CustomEmulatorDao
) {
    val platformsWithCount: Flow<List<PlatformWithCount>> = platformDao.observePlatformsWithCount()
        .distinctUntilChanged()
    val allVisibleGames: Flow<List<GameEntity>> = gameDao.observeAllVisibleGames()
        .map { deduplicateGameList(it) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val allGamesIncludingHidden: Flow<List<GameEntity>> = gameDao.observeAllGamesIncludingHidden()
        .map { deduplicateGameList(it) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val favoriteGames: Flow<List<GameEntity>> = gameDao.observeFavoriteGames()
        .map { deduplicateGameList(it) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val recentGames: Flow<List<GameEntity>> = gameDao.observeRecentGames()
        .map { deduplicateGameList(it) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val mostPlayedGames: Flow<List<GameEntity>> = gameDao.observeMostPlayedGames()
        .map { deduplicateGameList(it) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
    val collectionsWithCount: Flow<List<CollectionWithCount>> = collectionDao.observeCollectionsWithCount()
    val collectionCrossRefs: Flow<List<GameCollectionCrossRef>> = collectionDao.observeAllCrossRefs()
        .distinctUntilChanged()
    val customEmulators: Flow<List<CustomEmulatorEntity>> = customEmulatorDao.observeAll()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        platformDao.syncCatalogPlatforms(DefaultPlatforms.all)
        gameDao.deleteDemoGames()
    }

    fun observeGamesForPlatform(platformId: String): Flow<List<GameEntity>> =
        gameDao.observeGamesByPlatform(platformId)
            .map { deduplicateGameList(it) }
            .flowOn(Dispatchers.Default)

    fun observeGamesInCollection(collectionId: Long): Flow<List<GameEntity>> =
        gameDao.observeGamesInCollection(collectionId)
            .map { deduplicateGameList(it) }
            .flowOn(Dispatchers.Default)

    fun observeGame(gameId: Long): Flow<GameEntity?> =
        gameDao.observeGameById(gameId)

    fun observeCollectionIdsForGame(gameId: Long): Flow<List<Long>> =
        collectionDao.observeCollectionIdsForGame(gameId)

    suspend fun getAllPlatforms(): List<PlatformEntity> = withContext(Dispatchers.IO) {
        platformDao.getAllPlatforms()
    }

    suspend fun getAllCustomEmulators(): List<CustomEmulatorEntity> = withContext(Dispatchers.IO) {
        customEmulatorDao.getAll()
    }

    suspend fun getGameById(gameId: Long): GameEntity? = withContext(Dispatchers.IO) {
        gameDao.getGameById(gameId)
    }

    suspend fun getAllGames(): List<GameEntity> = withContext(Dispatchers.IO) {
        deduplicateGameList(gameDao.getAllGames())
    }

    suspend fun getAllRawGames(): List<GameEntity> = withContext(Dispatchers.IO) {
        gameDao.getAllGames()
    }

    suspend fun getGamesByPlatform(platformId: String): List<GameEntity> = withContext(Dispatchers.IO) {
        deduplicateGameList(gameDao.getGamesByPlatform(platformId))
    }

    suspend fun getRawGamesByPlatform(platformId: String): List<GameEntity> = withContext(Dispatchers.IO) {
        gameDao.getGamesByPlatform(platformId)
    }

    suspend fun getAllCollections(): List<CollectionEntity> = withContext(Dispatchers.IO) {
        collectionDao.getAllCollections()
    }

    suspend fun setPlatformDefaultEmulator(platformId: String, emulatorId: String?) {
        platformDao.updateDefaultEmulator(platformId, emulatorId)
    }

    suspend fun setPlatformDefaultEmulators(updates: Map<String, String?>) {
        if (updates.isNotEmpty()) {
            platformDao.updateDefaultEmulators(updates)
        }
    }

    suspend fun setPlatformCustomFolder(platformId: String, folderPath: String?, treeUri: String?) {
        platformDao.updateCustomFolder(platformId, folderPath, treeUri)
    }

    suspend fun clearPlatformCustomFolder(platformId: String) {
        platformDao.updateCustomFolder(platformId, null, null)
    }

    suspend fun setGameFavorite(gameId: Long, favorite: Boolean) {
        gameDao.setFavorite(gameId, favorite)
    }

    suspend fun setGameHidden(gameId: Long, hidden: Boolean) {
        gameDao.setHidden(gameId, hidden)
    }

    suspend fun updateGameNotes(gameId: Long, notes: String) {
        gameDao.updateNotes(gameId, notes)
    }

    suspend fun setGameEmulatorOverride(gameId: Long, emulatorId: String?) {
        gameDao.setEmulatorOverride(gameId, emulatorId)
    }

    suspend fun updateGameArtwork(
        gameId: Long,
        coverPath: String? = null,
        heroPath: String? = null,
        logoPath: String? = null,
        screenshotPath: String? = null
    ) {
        gameDao.updateArtworkPaths(gameId, coverPath, heroPath, logoPath, screenshotPath)
    }

    suspend fun updateGameMetadata(
        gameId: Long,
        synopsis: String?,
        developer: String?,
        publisher: String?,
        releaseDate: String?,
        genre: String?,
        players: String?,
        rating: Float?,
        ageRating: String? = null
    ) {
        gameDao.updateMetadata(gameId, synopsis, developer, publisher, releaseDate, genre, players, rating, ageRating)
    }

    suspend fun recordGameLaunch(gameId: Long, launchedAt: Long = System.currentTimeMillis()) {
        gameDao.recordLaunch(gameId, launchedAt)
    }

    suspend fun addPlaytime(gameId: Long, deltaSeconds: Long) {
        if (deltaSeconds > 0L) {
            gameDao.addPlaytime(gameId, deltaSeconds)
        }
    }

    suspend fun createCollection(name: String, description: String = ""): Long {
        return collectionDao.insertCollection(
            CollectionEntity(
                name = name.trim(),
                description = description.trim()
            )
        )
    }

    suspend fun renameCollection(collectionId: Long, name: String, description: String) {
        collectionDao.updateCollection(collectionId, name.trim(), description.trim())
    }

    suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteCollection(collectionId)
    }

    suspend fun setGameInCollection(collectionId: Long, gameId: Long, member: Boolean) {
        if (member) {
            collectionDao.addGameToCollection(GameCollectionCrossRef(collectionId, gameId))
        } else {
            collectionDao.removeGameFromCollection(collectionId, gameId)
        }
    }

    suspend fun saveCustomEmulator(emulator: CustomEmulatorEntity) {
        customEmulatorDao.upsert(emulator)
    }

    suspend fun deleteCustomEmulator(id: String) {
        customEmulatorDao.deleteById(id)
    }

    suspend fun setPlatformChildAllowedMask(platformId: String, mask: Int) {
        platformDao.updateChildAllowedMask(platformId, mask)
    }

    suspend fun setCollectionChildAllowedMask(collectionId: Long, mask: Int) {
        collectionDao.updateChildAllowedMask(collectionId, mask)
    }

    suspend fun setGameCompletionStatus(gameId: Long, status: String) {
        gameDao.setCompletionStatus(gameId, status)
    }

    suspend fun setGamePreferredDisplayTarget(gameId: Long, target: String) {
        gameDao.setPreferredDisplayTarget(gameId, target)
    }

    suspend fun setGameRetroArchConfigPath(gameId: Long, configPath: String?) {
        gameDao.setRetroArchConfigPath(gameId, configPath?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun setGameReferenceImagePathsCsv(gameId: Long, pathsCsv: String) {
        gameDao.setReferenceImagePathsCsv(gameId, pathsCsv)
    }

    suspend fun setGameChildAllowedMask(gameId: Long, mask: Int) {
        gameDao.setChildAllowedMask(gameId, mask)
    }

    suspend fun setGameChildMasks(
        gameId: Long,
        allowedMask: Int,
        manualAllowMask: Int,
        manualBlockMask: Int
    ) {
        gameDao.setChildGameMasks(gameId, allowedMask, manualAllowMask, manualBlockMask)
    }

    suspend fun setGameChildManualDecision(
        game: GameEntity,
        profileIndex: Int,
        allowed: Boolean
    ) {
        val bit = childProfileBit(profileIndex)
        if (bit == 0) return
        val nextAllowed = if (allowed) game.childAllowedMask or bit else game.childAllowedMask and bit.inv()
        val nextManualAllow = if (allowed) game.childManualAllowMask or bit else game.childManualAllowMask and bit.inv()
        val nextManualBlock = if (allowed) game.childManualBlockMask and bit.inv() else game.childManualBlockMask or bit
        gameDao.setChildGameMasks(game.id, nextAllowed, nextManualAllow, nextManualBlock)
    }

    suspend fun applyAutoFillByRatingForChild(
        profileIndex: Int,
        maxTier: KidAgeRatingTier,
        allowUnratedKidGenres: Boolean
    ): ChildRatingAutoFillSummary = withContext(Dispatchers.IO) {
        val bit = childProfileBit(profileIndex)
        if (bit == 0) {
            return@withContext ChildRatingAutoFillSummary(0, 0, 0, 0, 0)
        }
        val allGames = gameDao.getAllGames()
        var added = 0
        var removed = 0
        var matchedTotal = 0
        var keptManualAllow = 0
        var keptManualBlock = 0
        val toUpdate = ArrayList<GameEntity>()

        for (game in allGames) {
            if (game.isDemo || game.isHidden) continue
            val isManualBlock = (game.childManualBlockMask and bit) != 0
            val isManualAllow = (game.childManualAllowMask and bit) != 0
            val currentlyAllowed = (game.childAllowedMask and bit) != 0

            if (isManualBlock) {
                keptManualBlock++
                if (currentlyAllowed) {
                    toUpdate += game.copy(childAllowedMask = game.childAllowedMask and bit.inv())
                    removed++
                }
                continue
            }
            if (isManualAllow) {
                keptManualAllow++
                matchedTotal++
                if (!currentlyAllowed) {
                    toUpdate += game.copy(childAllowedMask = game.childAllowedMask or bit)
                    added++
                }
                continue
            }

            val matches = KidRatingAutoFillEngine.matchesAutoFillRule(
                ageRating = game.ageRating,
                genre = game.genre,
                maxTier = maxTier,
                allowUnratedKidGenres = allowUnratedKidGenres
            )
            if (matches) {
                matchedTotal++
                if (!currentlyAllowed) {
                    toUpdate += game.copy(childAllowedMask = game.childAllowedMask or bit)
                    added++
                }
            } else if (currentlyAllowed) {
                toUpdate += game.copy(childAllowedMask = game.childAllowedMask and bit.inv())
                removed++
            }
        }

        if (toUpdate.isNotEmpty()) {
            gameDao.updateGames(toUpdate)
        }
        ChildRatingAutoFillSummary(
            addedCount = added,
            removedCount = removed,
            matchedTotalCount = matchedTotal,
            keptManualAllowCount = keptManualAllow,
            keptManualBlockCount = keptManualBlock
        )
    }

    suspend fun setGameChildFavoriteMask(gameId: Long, mask: Int) {
        gameDao.setChildFavoriteMask(gameId, mask)
    }

    suspend fun updateGameCustomMetadata(
        gameId: Long,
        title: String,
        sortTitle: String,
        genre: String?,
        releaseDate: String?,
        developer: String?,
        region: String?,
        isCustomized: Boolean = true
    ) {
        gameDao.updateCustomMetadata(
            gameId = gameId,
            title = title.trim(),
            sortTitle = sortTitle.trim().ifBlank { title.trim().lowercase() },
            genre = genre?.trim()?.ifBlank { null },
            releaseDate = releaseDate?.trim()?.ifBlank { null },
            developer = developer?.trim()?.ifBlank { null },
            region = region?.trim()?.ifBlank { null },
            isCustomized = isCustomized
        )
    }

    suspend fun updateMovedRomLocation(
        gameId: Long,
        uniqueKey: String,
        romPath: String?,
        romUri: String?,
        fileName: String,
        fileSizeBytes: Long,
        fileLastModifiedMs: Long
    ) {
        gameDao.updateMovedRomLocation(
            gameId = gameId,
            uniqueKey = uniqueKey,
            romPath = romPath,
            romUri = romUri,
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            fileLastModifiedMs = fileLastModifiedMs
        )
    }

    suspend fun upsertScannedGame(game: GameEntity): Long = withContext(Dispatchers.IO) {
        gameDao.upsertScannedGame(game)
    }

    suspend fun deleteGamesByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) {
            gameDao.deleteByIds(ids)
        }
    }
}
