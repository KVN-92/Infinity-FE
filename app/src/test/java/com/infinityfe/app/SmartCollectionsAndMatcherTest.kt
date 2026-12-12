package com.infinityfe.app

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.GameCompletionStatus
import com.infinityfe.app.domain.AlphabetQuickJumpIndex
import com.infinityfe.app.domain.CrossServiceMatcher
import com.infinityfe.app.domain.LibraryStatsAggregator
import com.infinityfe.app.domain.LocalRomCrossIndex
import com.infinityfe.app.domain.SMART_COLLECTION_CURRENTLY_PLAYING_ID
import com.infinityfe.app.domain.SMART_COLLECTION_MULTIPLAYER_ID
import com.infinityfe.app.domain.SMART_COLLECTION_UNPLAYED_GEMS_ID
import com.infinityfe.app.domain.SmartCollectionsEngine
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.romm.RommRom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCollectionsAndMatcherTest {

    private val snesPlatform = PlatformEntity(
        id = "snes",
        displayName = "Super Nintendo",
        shortName = "SNES",
        manufacturer = "Nintendo",
        releaseYear = 1990,
        folderNamesCsv = "snes,sfc",
        extensionsCsv = "sfc,smc,zip"
    )

    private val gbaPlatform = PlatformEntity(
        id = "gba",
        displayName = "Game Boy Advance",
        shortName = "GBA",
        manufacturer = "Nintendo",
        releaseYear = 2001,
        folderNamesCsv = "gba",
        extensionsCsv = "gba,zip"
    )

    @Test
    fun `SmartCollectionsEngine synthesizes Currently Playing, Unplayed Gems, Multiplayer, Genres, and Decades`() {
        val now = 1_765_000_000_000L
        val games = listOf(
            testGame(
                id = 1L,
                platformId = "snes",
                title = "Chrono Trigger",
                genre = "RPG",
                releaseDate = "1995",
                players = "1",
                status = GameCompletionStatus.PLAYING,
                launchCount = 8,
                playtimeSeconds = 18_000L,
                lastPlayedAt = now - 60_000L
            ),
            testGame(
                id = 2L,
                platformId = "snes",
                title = "Final Fantasy VI",
                genre = "RPG",
                releaseDate = "1994",
                players = "1-2",
                status = GameCompletionStatus.UNPLAYED,
                launchCount = 0,
                playtimeSeconds = 0L
            ),
            testGame(
                id = 3L,
                platformId = "snes",
                title = "Super Mario Kart",
                genre = "Racing",
                releaseDate = "1992",
                players = "1-2",
                status = GameCompletionStatus.COMPLETED_100,
                launchCount = 20,
                playtimeSeconds = 9_000L,
                lastPlayedAt = now - 3_600_000L
            ),
            testGame(
                id = 4L,
                platformId = "gba",
                title = "Advance Wars",
                genre = "Strategy",
                releaseDate = "2001",
                players = "1-4",
                status = GameCompletionStatus.UNPLAYED,
                launchCount = 0,
                playtimeSeconds = 0L
            )
        )

        val platformsById = mapOf("snes" to snesPlatform, "gba" to gbaPlatform)
        val synthesized = SmartCollectionsEngine.synthesize(games, platformsById, nowEpochMs = now)

        assertEquals(listOf(1L), synthesized.gamesBySmartId[SMART_COLLECTION_CURRENTLY_PLAYING_ID]?.map { it.id })
        assertEquals(setOf(2L, 4L), synthesized.gamesBySmartId[SMART_COLLECTION_UNPLAYED_GEMS_ID]?.map { it.id }?.toSet())
        assertEquals(setOf(2L, 3L, 4L), synthesized.gamesBySmartId[SMART_COLLECTION_MULTIPLAYER_ID]?.map { it.id }?.toSet())
        assertTrue(synthesized.smartCollections.any { it.collection.name == "Genre · RPG" && it.gameCount == 2 })
        assertTrue(synthesized.smartCollections.any { it.collection.name == "1990s Era" && it.gameCount == 3 })

        val stats = LibraryStatsAggregator.compute(games, platformsById)
        assertEquals(4, stats.totalGames)
        assertEquals(2, stats.totalConsolesWithGames)
        assertEquals(2, stats.playedGamesCount)
        assertEquals(2, stats.unplayedGamesCount)
        assertEquals(50, stats.playedPercentInt)
        assertEquals(27_000L, stats.totalPlaytimeSeconds)
        assertEquals(1L, stats.topGames.first().id)
        assertEquals("snes", stats.topConsoles.first().platformId)
    }

    @Test
    fun `AlphabetQuickJumpIndex builds # through Z buckets and clamps fast page skipping`() {
        val titles = listOf("1942", "ActRaiser", "Axelay", "Chrono Trigger", "Zelda: A Link to the Past")
        val buckets = AlphabetQuickJumpIndex.buildBuckets(titles) { it }

        assertEquals(27, buckets.size)
        val hashBucket = buckets.first { it.letter == '#' }
        assertTrue(hashBucket.isEnabled)
        assertEquals(0, hashBucket.firstIndex)

        val aBucket = buckets.first { it.letter == 'A' }
        assertEquals(1, aBucket.firstIndex)
        assertEquals(2, aBucket.count)

        val zBucket = buckets.first { it.letter == 'Z' }
        assertEquals(4, zBucket.firstIndex)

        assertEquals(17, AlphabetQuickJumpIndex.resolveFastPageSkipIndex(currentIndex = 5, totalSize = 50, pageSize = 12, forward = true))
        assertEquals(0, AlphabetQuickJumpIndex.resolveFastPageSkipIndex(currentIndex = 5, totalSize = 50, pageSize = 12, forward = false))
        assertEquals(49, AlphabetQuickJumpIndex.resolveFastPageSkipIndex(currentIndex = 44, totalSize = 50, pageSize = 12, forward = true))
    }

    @Test
    fun `CrossServiceMatcher normalizes articles and tags to match local games with RomM and RetroAchievements`() {
        assertEquals(
            "thelegendofzeldaalinktothepast",
            CrossServiceMatcher.canonicalTitleKey("Legend of Zelda, The - A Link to the Past (USA) [!]")
        )

        val localZelda = testGame(
            id = 99L,
            platformId = "snes",
            title = "The Legend of Zelda: A Link to the Past",
            fileName = "Legend of Zelda, The - A Link to the Past (USA).sfc"
        )
        val raList = listOf(
            RaGameProgressSummary(
                gameId = 355,
                title = "Legend of Zelda, The: A Link to the Past",
                consoleId = 3,
                consoleName = "SNES/Super Famicom",
                maxPossible = 74,
                numAwarded = 40,
                numAwardedHardcore = 40
            )
        )

        val matchedRa = CrossServiceMatcher.matchLocalGameToRaProgress(localZelda, snesPlatform, raList)
        assertNotNull(matchedRa)
        assertEquals(355, matchedRa!!.gameId)

        val crossIndex = LocalRomCrossIndex(listOf(localZelda))
        val rommEntry = RommRom(
            id = 501,
            platformId = 4,
            platformSlug = "snes",
            platformName = "Super Nintendo",
            name = "The Legend of Zelda: A Link to the Past",
            fileName = "zelda3.sfc",
            sizeBytes = 1_048_576L
        )
        val matchedLocal = crossIndex.findMatchForRomm(rommEntry, listOf(snesPlatform, gbaPlatform))
        assertNotNull(matchedLocal)
        assertEquals(99L, matchedLocal!!.id)
    }

    private fun testGame(
        id: Long,
        platformId: String,
        title: String,
        fileName: String = "$title.sfc",
        genre: String? = null,
        releaseDate: String? = null,
        players: String? = null,
        status: GameCompletionStatus = GameCompletionStatus.UNPLAYED,
        launchCount: Int = 0,
        playtimeSeconds: Long = 0L,
        lastPlayedAt: Long = 0L
    ): GameEntity = GameEntity(
        id = id,
        platformId = platformId,
        uniqueKey = "$platformId:/roms/$platformId/$fileName",
        title = title,
        sortTitle = title.lowercase(),
        romPath = "/roms/$platformId/$fileName",
        fileName = fileName,
        genre = genre,
        releaseDate = releaseDate,
        players = players,
        completionStatus = status.name,
        launchCount = launchCount,
        playtimeSeconds = playtimeSeconds,
        lastPlayedAt = lastPlayedAt
    )
}
