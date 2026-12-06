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
import kotlinx.coroutines.flow.Flow

class LibraryRepository(
    private val platformDao: PlatformDao,
    private val gameDao: GameDao,
    private val collectionDao: CollectionDao,
    private val customEmulatorDao: CustomEmulatorDao
) {
    val platformsWithCount: Flow<List<PlatformWithCount>> = platformDao.observePlatformsWithCount()
    val allVisibleGames: Flow<List<GameEntity>> = gameDao.observeAllVisibleGames()
    val allGamesIncludingHidden: Flow<List<GameEntity>> = gameDao.observeAllGamesIncludingHidden()
    val favoriteGames: Flow<List<GameEntity>> = gameDao.observeFavoriteGames()
    val recentGames: Flow<List<GameEntity>> = gameDao.observeRecentGames()
    val mostPlayedGames: Flow<List<GameEntity>> = gameDao.observeMostPlayedGames()
    val collectionsWithCount: Flow<List<CollectionWithCount>> = collectionDao.observeCollectionsWithCount()
    val customEmulators: Flow<List<CustomEmulatorEntity>> = customEmulatorDao.observeAll()

    suspend fun ensureSeeded() {
        platformDao.insertPlatformsIfMissing(DefaultPlatforms.all)
    }

    fun observeGamesForPlatform(platformId: String): Flow<List<GameEntity>> =
        gameDao.observeGamesByPlatform(platformId)

    fun observeGamesInCollection(collectionId: Long): Flow<List<GameEntity>> =
        gameDao.observeGamesInCollection(collectionId)

    fun observeGame(gameId: Long): Flow<GameEntity?> =
        gameDao.observeGameById(gameId)

    fun observeCollectionIdsForGame(gameId: Long): Flow<List<Long>> =
        collectionDao.observeCollectionIdsForGame(gameId)

    suspend fun getAllPlatforms(): List<PlatformEntity> = platformDao.getAllPlatforms()

    suspend fun getAllCustomEmulators(): List<CustomEmulatorEntity> = customEmulatorDao.getAll()

    suspend fun getGameById(gameId: Long): GameEntity? = gameDao.getGameById(gameId)

    suspend fun getAllGames(): List<GameEntity> = gameDao.getAllGames()

    suspend fun setPlatformDefaultEmulator(platformId: String, emulatorId: String?) {
        platformDao.updateDefaultEmulator(platformId, emulatorId)
    }

    suspend fun setPlatformCustomFolder(platformId: String, folderPath: String?, treeUri: String?) {
        platformDao.updateCustomFolder(platformId, folderPath, treeUri)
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

    suspend fun loadSampleDemoLibrary() {
        ensureSeeded()
        val now = System.currentTimeMillis()
        val demoGames = listOf(
            GameEntity(
                platformId = "snes",
                uniqueKey = "demo:snes:chrono_trigger",
                title = "Chrono Trigger",
                sortTitle = "Chrono Trigger",
                fileName = "Chrono Trigger (USA).sfc",
                region = "USA",
                isFavorite = true,
                isDemo = true,
                lastPlayedAt = now - 3_600_000L,
                playtimeSeconds = 18_420L,
                launchCount = 14,
                notes = "End of Time: talk to Gaspar for Epoch upgrade hints. Rainbow Shell quest in 600 AD.",
                synopsis = "A young adventurer and his companions travel across millennia to stop an alien parasite from consuming the planet.",
                developer = "Square",
                publisher = "Square",
                releaseDate = "1995-03-11",
                genre = "JRPG",
                players = "1",
                rating = 0.98f
            ),
            GameEntity(
                platformId = "snes",
                uniqueKey = "demo:snes:super_metroid",
                title = "Super Metroid",
                sortTitle = "Super Metroid",
                fileName = "Super Metroid (Japan, USA).sfc",
                region = "USA",
                isFavorite = true,
                isDemo = true,
                lastPlayedAt = now - 86_400_000L,
                playtimeSeconds = 9_120L,
                launchCount = 7,
                notes = "Remember wall-jump shortcut up the Red Tower in Brinstar.",
                synopsis = "Samus Aran descends into Zebes to rescue the last Metroid larva from Mother Brain and the Space Pirates.",
                developer = "Nintendo R&D1",
                publisher = "Nintendo",
                releaseDate = "1994-03-19",
                genre = "Action / Metroidvania",
                players = "1",
                rating = 0.97f
            ),
            GameEntity(
                platformId = "gba",
                uniqueKey = "demo:gba:metroid_zero_mission",
                title = "Metroid: Zero Mission",
                sortTitle = "Metroid: Zero Mission",
                fileName = "Metroid - Zero Mission (USA).gba",
                region = "USA",
                isFavorite = true,
                isDemo = true,
                lastPlayedAt = now - 7_200_000L,
                playtimeSeconds = 6_450L,
                launchCount = 5,
                synopsis = "A ground-up reimagining of Samus Aran's original mission on Planet Zebes with expanded stealth epilogue.",
                developer = "Nintendo R&D1",
                publisher = "Nintendo",
                releaseDate = "2004-02-09",
                genre = "Action / Metroidvania",
                players = "1",
                rating = 0.93f
            ),
            GameEntity(
                platformId = "nds",
                uniqueKey = "demo:nds:castlevania_ooe",
                title = "Castlevania: Order of Ecclesia",
                sortTitle = "Castlevania: Order of Ecclesia",
                fileName = "Castlevania - Order of Ecclesia (USA).nds",
                region = "USA",
                isFavorite = true,
                isDemo = true,
                playtimeSeconds = 11_300L,
                launchCount = 9,
                notes = "Dual-screen layout: Top = Action, Bottom = Map + Status.",
                synopsis = "Shanoa harnesses magical Glyphs to hunt Dracula after the disappearance of the Belmont clan.",
                developer = "Konami",
                publisher = "Konami",
                releaseDate = "2008-10-21",
                genre = "Action RPG",
                players = "1",
                rating = 0.91f
            ),
            GameEntity(
                platformId = "n3ds",
                uniqueKey = "demo:n3ds:zelda_albw",
                title = "The Legend of Zelda: A Link Between Worlds",
                sortTitle = "Legend of Zelda: A Link Between Worlds, The",
                fileName = "Legend of Zelda, The - A Link Between Worlds (USA).cci",
                region = "USA",
                isFavorite = false,
                isDemo = true,
                playtimeSeconds = 14_800L,
                launchCount = 11,
                synopsis = "Link merges into walls as a living painting to traverse between Hyrule and Lorule at 60fps.",
                developer = "Nintendo EAD",
                publisher = "Nintendo",
                releaseDate = "2013-11-22",
                genre = "Action-Adventure",
                players = "1",
                rating = 0.94f
            ),
            GameEntity(
                platformId = "gc",
                uniqueKey = "demo:gc:wind_waker",
                title = "The Legend of Zelda: The Wind Waker",
                sortTitle = "Legend of Zelda: The Wind Waker, The",
                fileName = "Legend of Zelda, The - The Wind Waker (USA).rvz",
                region = "USA",
                isFavorite = true,
                isDemo = true,
                lastPlayedAt = now - 14_400_000L,
                playtimeSeconds = 22_900L,
                launchCount = 16,
                notes = "Triforce chart locations pinned in Tingle Tuner notes.",
                synopsis = "Set sail across the Great Sea to rescue your sister and uncover the sunken kingdom of Hyrule.",
                developer = "Nintendo EAD",
                publisher = "Nintendo",
                releaseDate = "2002-12-13",
                genre = "Action-Adventure",
                players = "1",
                rating = 0.95f
            ),
            GameEntity(
                platformId = "ps2",
                uniqueKey = "demo:ps2:shadow_of_the_colossus",
                title = "Shadow of the Colossus",
                sortTitle = "Shadow of the Colossus",
                fileName = "Shadow of the Colossus (USA).chd",
                region = "USA",
                isFavorite = false,
                isDemo = true,
                playtimeSeconds = 7_800L,
                launchCount = 4,
                synopsis = "Ride Agro across the Forbidden Lands to fell sixteen towering colossi and revive a lost soul.",
                developer = "Team Ico",
                publisher = "Sony Computer Entertainment",
                releaseDate = "2005-10-18",
                genre = "Action-Adventure",
                players = "1",
                rating = 0.95f
            ),
            GameEntity(
                platformId = "psp",
                uniqueKey = "demo:psp:ridge_racer",
                title = "Ridge Racer",
                sortTitle = "Ridge Racer",
                fileName = "Ridge Racer (USA).cso",
                region = "USA",
                isFavorite = false,
                isDemo = true,
                lastPlayedAt = now - 43_200_000L,
                playtimeSeconds = 4_200L,
                launchCount = 8,
                synopsis = "Silky 60fps arcade drift racing across classic coastal circuits and high-speed nitro tours.",
                developer = "Namco",
                publisher = "Namco",
                releaseDate = "2004-12-12",
                genre = "Racing",
                players = "1-8",
                rating = 0.89f
            )
        )
        demoGames.forEach { gameDao.upsertScannedGame(it) }
    }

    suspend fun clearDemoLibrary() {
        gameDao.deleteDemoGames()
    }
}
