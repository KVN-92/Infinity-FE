package com.infinityfe.app.domain

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.repository.LibraryRepository
import com.infinityfe.app.retroachievements.RaGameProgressSummary
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommCollection
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RommSyncImportSummary(
    val favoritesMatchedCount: Int,
    val collectionsImportedCount: Int,
    val collectionGamesLinkedCount: Int
)

class LocalRomCrossIndex(
    localGames: List<GameEntity>
) {
    private val byPlatformAndTitle = HashMap<String, GameEntity>(localGames.size * 2)
    private val byPlatformAndFileStem = HashMap<String, GameEntity>(localGames.size * 2)
    private val byTitleGlobal = HashMap<String, GameEntity>(localGames.size)

    init {
        for (game in localGames) {
            if (game.isDemo) continue
            val pid = game.platformId.lowercase()
            val titleKey = CrossServiceMatcher.canonicalTitleKey(game.title)
            val stemKey = CrossServiceMatcher.canonicalTitleKey(game.fileName.substringBeforeLast('.'))
            if (titleKey.isNotEmpty()) {
                byPlatformAndTitle.putIfAbsent("$pid::$titleKey", game)
                byTitleGlobal.putIfAbsent(titleKey, game)
            }
            if (stemKey.isNotEmpty()) {
                byPlatformAndFileStem.putIfAbsent("$pid::$stemKey", game)
            }
        }
    }

    fun findMatchForRomm(
        rom: RommRom,
        localPlatforms: List<PlatformEntity>
    ): GameEntity? {
        val mappedPlatform = RommPlatformMapper.resolveLocalPlatform(
            rommSlug = rom.platformSlug,
            rommFsSlug = rom.platformSlug,
            rommName = rom.platformName,
            localPlatforms = localPlatforms
        )
        val pid = mappedPlatform?.id?.lowercase()
        val romTitleKey = CrossServiceMatcher.canonicalTitleKey(rom.name)
        val romStemKey = CrossServiceMatcher.canonicalTitleKey(rom.fileName.substringBeforeLast('.'))

        if (pid != null) {
            if (romStemKey.isNotEmpty()) {
                byPlatformAndFileStem["$pid::$romStemKey"]?.let { return it }
            }
            if (romTitleKey.isNotEmpty()) {
                byPlatformAndTitle["$pid::$romTitleKey"]?.let { return it }
            }
        }
        return if (romTitleKey.length >= 6) byTitleGlobal[romTitleKey] else null
    }
}

object CrossServiceMatcher {

    private val BRACKET_TAG_REGEX = Regex("""[\(\[][^\)\]]*[\)\]]""")
    private val ARTICLE_SUFFIX_REGEX = Regex(
        """^([^:–—-]+?),\s*(the|a|an)(?=\s*(?:$|:|\s+-|–|—))""",
        RegexOption.IGNORE_CASE
    )
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")

    fun canonicalTitleKey(raw: String): String {
        if (raw.isBlank()) return ""
        var cleaned = raw.trim()
            .replace(BRACKET_TAG_REGEX, " ")
            .trim()
        val articleMatch = ARTICLE_SUFFIX_REGEX.find(cleaned)
        if (articleMatch != null) {
            val mainHead = articleMatch.groupValues[1].trim()
            val article = articleMatch.groupValues[2].trim()
            val remainder = cleaned.substring(articleMatch.range.last + 1).trim()
            cleaned = "$article $mainHead $remainder".trim()
        }
        return cleaned
            .lowercase()
            .replace("&", "and")
            .replace(NON_ALNUM_REGEX, "")
    }

    fun matchLocalGameToRaProgress(
        game: GameEntity,
        platform: PlatformEntity?,
        raGames: List<RaGameProgressSummary>
    ): RaGameProgressSummary? {
        if (raGames.isEmpty()) return null
        val targetKey = canonicalTitleKey(game.title)
        val stemKey = canonicalTitleKey(game.fileName.substringBeforeLast('.'))
        if (targetKey.isEmpty() && stemKey.isEmpty()) return null

        val expectedPlatformTokens = buildPlatformTokens(game.platformId, platform)

        var globalFallback: RaGameProgressSummary? = null
        for (ra in raGames) {
            val raKey = canonicalTitleKey(ra.title)
            if (raKey.isEmpty()) continue
            if (raKey == targetKey || (stemKey.isNotEmpty() && raKey == stemKey)) {
                val consoleLower = ra.consoleName.lowercase()
                if (expectedPlatformTokens.isEmpty() || expectedPlatformTokens.any { consoleLower.contains(it) }) {
                    return ra
                }
                if (globalFallback == null) {
                    globalFallback = ra
                }
            }
        }
        return globalFallback
    }

    suspend fun importRommFavoritesAndCollections(
        client: RommClient,
        baseUrl: String,
        authHeader: String,
        remoteCollections: List<RommCollection>,
        localGames: List<GameEntity>,
        localPlatforms: List<PlatformEntity>,
        libraryRepository: LibraryRepository
    ): Result<RommSyncImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(baseUrl.isNotBlank() && authHeader.isNotBlank()) {
                "Connect to your RomM server first."
            }
            val index = LocalRomCrossIndex(localGames)
            var favoritesMatched = 0
            var collectionsImported = 0
            var collectionMembersLinked = 0

            // 1. Import RomM Favorites onto matching local games
            val favPage = client.fetchRoms(
                baseUrl = baseUrl,
                authHeader = authHeader,
                platformId = null,
                isFavoriteOnly = true,
                limit = 250,
                offset = 0
            ).getOrNull()

            favPage?.items.orEmpty().forEach { rom ->
                val local = index.findMatchForRomm(rom, localPlatforms)
                if (local != null && !local.isFavorite) {
                    libraryRepository.setGameFavorite(local.id, true)
                    favoritesMatched++
                } else if (local != null) {
                    favoritesMatched++
                }
            }

            // 2. Import RomM Collections & link matching local games
            val existingCollectionsByLower = libraryRepository.getAllCollections()
                .associateBy { it.name.trim().lowercase() }
                .toMutableMap()

            for (remoteCol in remoteCollections) {
                val colName = remoteCol.name.trim()
                if (colName.isEmpty()) continue
                val colRoms = client.fetchRoms(
                    baseUrl = baseUrl,
                    authHeader = authHeader,
                    platformId = null,
                    collectionId = remoteCol.id,
                    limit = 250,
                    offset = 0
                ).getOrNull()?.items.orEmpty()

                val matchedLocalGames = colRoms.mapNotNull { index.findMatchForRomm(it, localPlatforms) }
                    .distinctBy { it.id }
                if (matchedLocalGames.isEmpty()) continue

                val key = colName.lowercase()
                val localColId = existingCollectionsByLower[key]?.id
                    ?: libraryRepository.createCollection(
                        name = colName,
                        description = "Synced from RomM Server"
                    )
                collectionsImported++
                for (matchedGame in matchedLocalGames) {
                    libraryRepository.setGameInCollection(localColId, matchedGame.id, true)
                    collectionMembersLinked++
                }
            }

            RommSyncImportSummary(
                favoritesMatchedCount = favoritesMatched,
                collectionsImportedCount = collectionsImported,
                collectionGamesLinkedCount = collectionMembersLinked
            )
        }
    }

    private fun buildPlatformTokens(platformId: String, platform: PlatformEntity?): List<String> {
        val pid = platformId.lowercase()
        val aliasTokens = when (pid) {
            "nes" -> listOf("nes", "nintendo entertainment")
            "snes" -> listOf("snes", "super nintendo")
            "n64" -> listOf("nintendo 64", "n64")
            "gc", "gamecube" -> listOf("gamecube")
            "gb" -> listOf("game boy")
            "gbc" -> listOf("game boy color")
            "gba" -> listOf("game boy advance")
            "nds" -> listOf("nintendo ds", "ds")
            "psx", "ps1" -> listOf("playstation")
            "ps2" -> listOf("playstation 2")
            "psp" -> listOf("psp", "playstation portable")
            "megadrive", "genesis" -> listOf("genesis", "mega drive")
            "segacd" -> listOf("sega cd", "mega cd")
            "saturn" -> listOf("saturn")
            "dreamcast" -> listOf("dreamcast")
            "mastersystem" -> listOf("master system")
            "gamegear" -> listOf("game gear")
            "pcengine" -> listOf("pc engine", "turbografx")
            "neogeo" -> listOf("neo geo")
            else -> emptyList()
        }
        return buildList {
            addAll(aliasTokens)
            platform?.shortName?.lowercase()?.takeIf { it.length >= 2 }?.let(::add)
            platform?.displayName?.lowercase()?.takeIf { it.length >= 3 }?.let(::add)
        }.distinct()
    }
}
