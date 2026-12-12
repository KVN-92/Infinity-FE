package com.infinityfe.app.domain

import com.infinityfe.app.data.db.CollectionEntity
import com.infinityfe.app.data.db.CollectionWithCount
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.GameCompletionStatus

const val SMART_COLLECTION_CURRENTLY_PLAYING_ID = -101L
const val SMART_COLLECTION_UNPLAYED_GEMS_ID = -102L
const val SMART_COLLECTION_MULTIPLAYER_ID = -103L
private const val SMART_COLLECTION_GENRE_BASE_ID = -200L
private const val SMART_COLLECTION_DECADE_BASE_ID = -300L

fun isSmartCollectionId(collectionId: Long?): Boolean =
    collectionId != null && collectionId < 0L

data class SynthesizedSmartCollections(
    val smartCollections: List<CollectionWithCount>,
    val gamesBySmartId: Map<Long, List<GameEntity>>
)

object SmartCollectionsEngine {

    private val MULTIPLAYER_GENRE_KEYWORDS = listOf(
        "fighting", "racing", "sports", "party", "beat 'em up", "beat em up",
        "arcade", "co-op", "multiplayer", "brawler", "kart"
    )

    fun synthesize(
        visibleGames: List<GameEntity>,
        platformsById: Map<String, PlatformEntity>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SynthesizedSmartCollections {
        if (visibleGames.isEmpty()) {
            return SynthesizedSmartCollections(emptyList(), emptyMap())
        }

        val smartList = ArrayList<CollectionWithCount>()
        val byId = LinkedHashMap<Long, List<GameEntity>>()

        fun register(id: Long, name: String, description: String, games: List<GameEntity>) {
            if (games.isEmpty()) return
            smartList += CollectionWithCount(
                collection = CollectionEntity(
                    id = id,
                    name = name,
                    description = description,
                    createdAt = 0L
                ),
                gameCount = games.size
            )
            byId[id] = games
        }

        // 1. Currently Playing (explicit PLAYING status, or played within last 14 days & not finished/dropped)
        val fourteenDaysAgo = nowEpochMs - 14L * 24L * 3600L * 1000L
        val currentlyPlaying = visibleGames.filter { g ->
            val st = GameCompletionStatus.fromRaw(g.completionStatus)
            st == GameCompletionStatus.PLAYING ||
                (st == GameCompletionStatus.UNPLAYED && g.lastPlayedAt >= fourteenDaysAgo && g.lastPlayedAt > 0L)
        }.sortedByDescending { it.lastPlayedAt }
        register(
            id = SMART_COLLECTION_CURRENTLY_PLAYING_ID,
            name = "★ Currently Playing",
            description = "Active rotation & recently played sessions",
            games = currentlyPlaying
        )

        // 2. Unplayed Gems (0 launches & UNPLAYED status)
        val unplayedGems = visibleGames.filter { g ->
            g.launchCount == 0 &&
                g.playtimeSeconds == 0L &&
                GameCompletionStatus.fromRaw(g.completionStatus) == GameCompletionStatus.UNPLAYED
        }.sortedWith(
            compareByDescending<GameEntity> { it.rating ?: 0f }
                .thenByDescending { !it.coverArtPath.isNullOrBlank() }
                .thenBy { it.sortTitle }
        )
        register(
            id = SMART_COLLECTION_UNPLAYED_GEMS_ID,
            name = "✦ Unplayed Gems",
            description = "Backlog titles waiting for their first launch",
            games = unplayedGems
        )

        // 3. Multiplayer & Co-Op
        val multiplayer = visibleGames.filter { g -> isMultiplayerCandidate(g) }
            .sortedBy { it.sortTitle }
        if (multiplayer.size >= 2) {
            register(
                id = SMART_COLLECTION_MULTIPLAYER_ID,
                name = "⚡ Multiplayer & Co-Op",
                description = "2+ player & couch competitive titles",
                games = multiplayer
            )
        }

        // 4. Top Genres (up to 5 genres with >= 2 games)
        val genreBuckets = LinkedHashMap<String, MutableList<GameEntity>>()
        for (game in visibleGames) {
            val primaryGenre = extractPrimaryGenre(game.genre) ?: continue
            genreBuckets.getOrPut(primaryGenre) { ArrayList() }.add(game)
        }
        genreBuckets.entries
            .filter { it.value.size >= 2 }
            .sortedByDescending { it.value.size }
            .take(5)
            .forEachIndexed { idx, (genreName, list) ->
                val id = SMART_COLLECTION_GENRE_BASE_ID - (idx + 1)
                register(
                    id = id,
                    name = "Genre · $genreName",
                    description = "Auto-grouped $genreName games",
                    games = list.sortedBy { it.sortTitle }
                )
            }

        // 5. Decades (1980s, 1990s, 2000s, 2010s+)
        val decadeBuckets = LinkedHashMap<Int, MutableList<GameEntity>>()
        for (game in visibleGames) {
            val year = extractReleaseYear(game.releaseDate)
                ?: platformsById[game.platformId]?.releaseYear?.takeIf { it in 1970..2030 }
                ?: continue
            val decade = (year / 10) * 10
            if (decade in 1970..2020) {
                decadeBuckets.getOrPut(decade) { ArrayList() }.add(game)
            }
        }
        decadeBuckets.entries
            .filter { it.value.size >= 2 }
            .sortedBy { it.key }
            .forEachIndexed { idx, (decade, list) ->
                val id = SMART_COLLECTION_DECADE_BASE_ID - (idx + 1)
                register(
                    id = id,
                    name = "${decade}s Era",
                    description = "Games from $decade–${decade + 9}",
                    games = list.sortedBy { it.sortTitle }
                )
            }

        return SynthesizedSmartCollections(
            smartCollections = smartList,
            gamesBySmartId = byId
        )
    }

    private fun isMultiplayerCandidate(game: GameEntity): Boolean {
        val playersRaw = game.players?.trim().orEmpty()
        if (playersRaw.isNotEmpty()) {
            val maxPlayers = Regex("""\d+""").findAll(playersRaw)
                .mapNotNull { it.value.toIntOrNull() }
                .maxOrNull() ?: 1
            if (maxPlayers >= 2) return true
        }
        val genreLower = game.genre?.lowercase().orEmpty()
        return MULTIPLAYER_GENRE_KEYWORDS.any { genreLower.contains(it) }
    }

    internal fun extractPrimaryGenre(rawGenre: String?): String? {
        if (rawGenre.isNullOrBlank()) return null
        val first = rawGenre.split(',', '/', ';', '|')
            .firstOrNull()
            ?.trim()
            ?.takeIf { it.length in 2..28 }
            ?: return null
        return first.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    internal fun extractReleaseYear(rawDate: String?): Int? {
        if (rawDate.isNullOrBlank()) return null
        val match = Regex("""(19[7-9]\d|20[0-3]\d)""").find(rawDate) ?: return null
        return match.value.toIntOrNull()
    }
}

data class ConsolePlaytimeStat(
    val platformId: String,
    val platformName: String,
    val accentHex: String,
    val gameCount: Int,
    val playedCount: Int,
    val totalPlaytimeSeconds: Long
)

data class LibraryStatsSummary(
    val totalGames: Int = 0,
    val totalConsolesWithGames: Int = 0,
    val playedGamesCount: Int = 0,
    val unplayedGamesCount: Int = 0,
    val playedPercentInt: Int = 0,
    val totalPlaytimeSeconds: Long = 0L,
    val totalLaunches: Int = 0,
    val statusCounts: Map<GameCompletionStatus, Int> = emptyMap(),
    val topGames: List<GameEntity> = emptyList(),
    val topConsoles: List<ConsolePlaytimeStat> = emptyList()
)

object LibraryStatsAggregator {

    fun compute(
        games: List<GameEntity>,
        platformsById: Map<String, PlatformEntity>
    ): LibraryStatsSummary {
        if (games.isEmpty()) return LibraryStatsSummary()

        var playedCount = 0
        var totalSeconds = 0L
        var totalLaunches = 0
        val statusMap = EnumMapOrLinkedMap()

        for (game in games) {
            val status = GameCompletionStatus.fromRaw(game.completionStatus)
            statusMap[status] = (statusMap[status] ?: 0) + 1
            val hasPlayed = game.launchCount > 0 || game.playtimeSeconds > 0L || status != GameCompletionStatus.UNPLAYED
            if (hasPlayed) playedCount++
            totalSeconds += game.playtimeSeconds.coerceAtLeast(0L)
            totalLaunches += game.launchCount.coerceAtLeast(0)
        }

        val total = games.size
        val unplayed = (total - playedCount).coerceAtLeast(0)
        val pct = ((playedCount.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)

        val topGames = games
            .filter { it.playtimeSeconds > 0L || it.launchCount > 0 }
            .sortedWith(
                compareByDescending<GameEntity> { it.playtimeSeconds }
                    .thenByDescending { it.launchCount }
                    .thenByDescending { it.lastPlayedAt }
            )
            .take(5)

        val topConsoles = games
            .groupBy { it.platformId }
            .map { (pid, list) ->
                val p = platformsById[pid]
                val pPlayed = list.count {
                    it.launchCount > 0 || it.playtimeSeconds > 0L ||
                        GameCompletionStatus.fromRaw(it.completionStatus) != GameCompletionStatus.UNPLAYED
                }
                ConsolePlaytimeStat(
                    platformId = pid,
                    platformName = p?.displayName ?: pid.uppercase(),
                    accentHex = p?.accentHex ?: "#22D3EE",
                    gameCount = list.size,
                    playedCount = pPlayed,
                    totalPlaytimeSeconds = list.sumOf { it.playtimeSeconds.coerceAtLeast(0L) }
                )
            }
            .sortedWith(
                compareByDescending<ConsolePlaytimeStat> { it.totalPlaytimeSeconds }
                    .thenByDescending { it.gameCount }
            )
            .take(5)

        return LibraryStatsSummary(
            totalGames = total,
            totalConsolesWithGames = games.map { it.platformId }.distinct().size,
            playedGamesCount = playedCount,
            unplayedGamesCount = unplayed,
            playedPercentInt = pct,
            totalPlaytimeSeconds = totalSeconds,
            totalLaunches = totalLaunches,
            statusCounts = statusMap,
            topGames = topGames,
            topConsoles = topConsoles
        )
    }

    private fun EnumMapOrLinkedMap(): LinkedHashMap<GameCompletionStatus, Int> {
        val map = LinkedHashMap<GameCompletionStatus, Int>()
        GameCompletionStatus.entries.forEach { map[it] = 0 }
        return map
    }
}

data class AlphabetJumpBucket(
    val letter: Char,
    val firstIndex: Int,
    val count: Int
) {
    val isEnabled: Boolean
        get() = firstIndex >= 0 && count > 0
}

object AlphabetQuickJumpIndex {

    val ALL_LETTERS: List<Char> = listOf('#') + ('A'..'Z').toList()

    fun <T> buildBuckets(items: List<T>, titleSelector: (T) -> String): List<AlphabetJumpBucket> {
        val firstIdxByChar = HashMap<Char, Int>(28)
        val countByChar = HashMap<Char, Int>(28)

        items.forEachIndexed { idx, item ->
            val raw = titleSelector(item).trim()
            val ch = raw.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()
            val bucketChar = if (ch != null && ch in 'A'..'Z') ch else '#'
            firstIdxByChar.putIfAbsent(bucketChar, idx)
            countByChar[bucketChar] = (countByChar[bucketChar] ?: 0) + 1
        }

        return ALL_LETTERS.map { letter ->
            AlphabetJumpBucket(
                letter = letter,
                firstIndex = firstIdxByChar[letter] ?: -1,
                count = countByChar[letter] ?: 0
            )
        }
    }

    fun resolveFastPageSkipIndex(
        currentIndex: Int,
        totalSize: Int,
        pageSize: Int,
        forward: Boolean
    ): Int {
        if (totalSize <= 0) return 0
        val step = pageSize.coerceAtLeast(5)
        val raw = if (forward) currentIndex + step else currentIndex - step
        return raw.coerceIn(0, totalSize - 1)
    }
}
