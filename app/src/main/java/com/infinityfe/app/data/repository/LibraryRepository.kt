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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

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

    suspend fun getGamesByPlatform(platformId: String): List<GameEntity> = withContext(Dispatchers.IO) {
        deduplicateGameList(gameDao.getGamesByPlatform(platformId))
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
        rating: Float?
    ) {
        gameDao.updateMetadata(gameId, synopsis, developer, publisher, releaseDate, genre, players, rating)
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
}
