package com.infinityfe.app.scraper

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommPlatform
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRepository
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.scanner.RomNameParser

data class RommArtworkMatch(
    val rom: RommRom,
    val authHeader: String,
    val scrapeResult: ScrapeResult
)

/**
 * Resolves cover artwork and rich game metadata from the user's connected LAN/self-hosted RomM server.
 *
 * During batch scrapes, caches platform catalogs once per platform (up to [MAX_PREFETCH_PLATFORM_ROMS])
 * so scraping a 200+ game console folder performs 1 paginated LAN fetch instead of 200 individual queries.
 */
class RommArtworkScraper(
    private val rommClient: RommClient,
    private val rommRepository: RommRepository
) {

    class BatchSession internal constructor(
        val baseUrl: String,
        var authHeader: String,
        val rommPlatformsByLocalId: Map<String, List<RommPlatform>>
    ) {
        internal val catalogCacheByRommPlatformId = HashMap<Int, PlatformCatalogIndex>()
    }

    internal class PlatformCatalogIndex(
        val allRoms: List<RommRom>,
        val byExactFileLower: Map<String, List<RommRom>>,
        val byExactStemLower: Map<String, List<RommRom>>,
        val byNormalizedKey: Map<String, List<RommRom>>
    )

    suspend fun openBatchSession(
        settings: AppSettings,
        localPlatforms: Collection<PlatformEntity>
    ): BatchSession? {
        if (settings.rommServerUrl.isBlank()) return null
        val baseUrl = rommClient.normalizeBaseUrl(settings.rommServerUrl)
        if (baseUrl.isBlank()) return null
        var authHeader = rommRepository.ensureAuthHeader(settings)?.takeIf { it.isNotBlank() } ?: return null

        val existingPlatforms = rommRepository.state.value.platforms.takeIf {
            it.isNotEmpty() && rommClient.normalizeBaseUrl(rommRepository.state.value.serverUrl) == baseUrl
        }
        val rommPlatforms = existingPlatforms ?: run {
            val firstTry = rommClient.fetchPlatforms(baseUrl, authHeader)
            if (firstTry.isSuccess) {
                firstTry.getOrDefault(emptyList())
            } else {
                val refreshed = rommRepository.refreshAuthHeader()
                if (!refreshed.isNullOrBlank()) {
                    authHeader = refreshed
                    rommClient.fetchPlatforms(baseUrl, authHeader).getOrDefault(emptyList())
                } else {
                    emptyList()
                }
            }
        }
        if (rommPlatforms.isEmpty()) return null

        val localList = localPlatforms.toList()
        val byLocalId = HashMap<String, MutableList<RommPlatform>>()
        for (rp in rommPlatforms) {
            val matchedLocal = RommPlatformMapper.resolveLocalPlatform(
                rommSlug = rp.slug,
                rommFsSlug = rp.fsSlug,
                rommName = rp.name,
                localPlatforms = localList
            )
            if (matchedLocal != null) {
                byLocalId.getOrPut(matchedLocal.id) { mutableListOf() }.add(rp)
            }
        }
        return BatchSession(
            baseUrl = baseUrl,
            authHeader = authHeader,
            rommPlatformsByLocalId = byLocalId
        )
    }

    suspend fun scrapeGame(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        allLocalPlatforms: Collection<PlatformEntity>,
        customQuery: String? = null,
        batchSession: BatchSession? = null
    ): RommArtworkMatch? {
        val session = batchSession ?: openBatchSession(
            settings = settings,
            localPlatforms = allLocalPlatforms.ifEmpty { listOf(platform) }
        ) ?: return null

        val candidatePlatforms = session.rommPlatformsByLocalId[platform.id].orEmpty()
        val queryTitle = customQuery?.trim()?.takeIf { it.isNotEmpty() } ?: game.title
        val hasCustomQuery = !customQuery.isNullOrBlank()

        var matchedRom: RommRom? = null

        if (!hasCustomQuery && batchSession != null && candidatePlatforms.isNotEmpty()) {
            for (rommPlat in candidatePlatforms) {
                if (rommPlat.romCount in 1..MAX_PREFETCH_PLATFORM_ROMS) {
                    val index = session.catalogCacheByRommPlatformId.getOrPut(rommPlat.id) {
                        fetchFullPlatformIndex(session, rommPlat.id)
                    }
                    matchedRom = findBestRomMatch(
                        gameFileName = game.fileName,
                        queryTitle = queryTitle,
                        gameRegion = game.region,
                        candidates = index.lookupCandidates(game.fileName, queryTitle)
                    )
                } else if (rommPlat.romCount > MAX_PREFETCH_PLATFORM_ROMS) {
                    val searched = searchPlatformRoms(session, rommPlat.id, queryTitle)
                    matchedRom = findBestRomMatch(
                        gameFileName = game.fileName,
                        queryTitle = queryTitle,
                        gameRegion = game.region,
                        candidates = searched
                    )
                }
                if (matchedRom != null) break
            }
        }

        if (matchedRom == null) {
            val targetPlatformIds: List<Int?> = if (candidatePlatforms.isNotEmpty()) {
                candidatePlatforms.map { it.id }
            } else {
                listOf(null)
            }
            for (platId in targetPlatformIds) {
                val searched = searchPlatformRoms(session, platId, queryTitle)
                matchedRom = findBestRomMatch(
                    gameFileName = game.fileName,
                    queryTitle = queryTitle,
                    gameRegion = game.region,
                    candidates = searched
                )
                if (matchedRom != null) break
            }
        }

        val rom = matchedRom ?: return null
        val developer = rom.companies.firstOrNull()
        val publisher = rom.companies.getOrNull(1) ?: developer
        val scrapeResult = ScrapeResult(
            coverUrl = rom.coverUrl?.takeIf { it.isNotBlank() },
            synopsis = rom.summary?.takeIf { it.isNotBlank() },
            developer = developer,
            publisher = publisher,
            releaseDate = rom.releaseYear?.toString(),
            genre = rom.genres.takeIf { it.isNotEmpty() }?.joinToString(", "),
            ageRating = rom.ageRating,
            sourceLabel = "RomM"
        )
        if (scrapeResult.coverUrl == null &&
            scrapeResult.synopsis == null &&
            scrapeResult.developer == null &&
            scrapeResult.genre == null &&
            scrapeResult.ageRating == null
        ) {
            return null
        }
        return RommArtworkMatch(
            rom = rom,
            authHeader = session.authHeader,
            scrapeResult = scrapeResult
        )
    }

    private suspend fun fetchFullPlatformIndex(session: BatchSession, rommPlatformId: Int): PlatformCatalogIndex {
        val collected = ArrayList<RommRom>()
        var offset = 0
        while (offset < MAX_PREFETCH_PLATFORM_ROMS) {
            val pageRes = fetchRomsWithAuthRetry(
                session = session,
                platformId = rommPlatformId,
                searchTerm = null,
                limit = BATCH_PAGE_SIZE,
                offset = offset
            )
            val page = pageRes ?: break
            if (page.items.isEmpty()) break
            collected.addAll(page.items)
            offset += page.items.size
            if (collected.size >= page.total || page.items.size < BATCH_PAGE_SIZE) break
        }
        return buildCatalogIndex(collected)
    }

    private suspend fun searchPlatformRoms(
        session: BatchSession,
        rommPlatformId: Int?,
        queryTitle: String
    ): List<RommRom> {
        val cleanSearch = sanitizeSearchTerm(queryTitle)
        if (cleanSearch.isBlank()) return emptyList()
        return fetchRomsWithAuthRetry(
            session = session,
            platformId = rommPlatformId,
            searchTerm = cleanSearch,
            limit = 30,
            offset = 0
        )?.items.orEmpty()
    }

    private suspend fun fetchRomsWithAuthRetry(
        session: BatchSession,
        platformId: Int?,
        searchTerm: String?,
        limit: Int,
        offset: Int
    ) = rommClient.fetchRoms(
        baseUrl = session.baseUrl,
        authHeader = session.authHeader,
        platformId = platformId,
        searchTerm = searchTerm,
        limit = limit,
        offset = offset
    ).getOrElse {
        val refreshed = rommRepository.refreshAuthHeader()
        if (!refreshed.isNullOrBlank()) {
            session.authHeader = refreshed
            rommClient.fetchRoms(
                baseUrl = session.baseUrl,
                authHeader = refreshed,
                platformId = platformId,
                searchTerm = searchTerm,
                limit = limit,
                offset = offset
            ).getOrNull()
        } else {
            null
        }
    }

    companion object {
        private const val MAX_PREFETCH_PLATFORM_ROMS = 1_500
        private const val BATCH_PAGE_SIZE = 250

        private val tagStripRegex = Regex("""\([^)]*\)|\[[^\]]*]""")
        private val nonAlnumRegex = Regex("""[^a-z0-9]+""")
        private val searchPunctRegex = Regex("""[:\-–—_]+""")
        private val multiSpaceRegex = Regex("""\s+""")

        internal fun buildCatalogIndex(roms: List<RommRom>): PlatformCatalogIndex {
            val byFile = HashMap<String, MutableList<RommRom>>()
            val byStem = HashMap<String, MutableList<RommRom>>()
            val byNorm = HashMap<String, MutableList<RommRom>>()
            for (rom in roms) {
                val fileKey = rom.fileName.trim().lowercase()
                if (fileKey.isNotEmpty()) {
                    byFile.getOrPut(fileKey) { mutableListOf() }.add(rom)
                }
                val stemKey = extractStem(rom.fileName).lowercase()
                if (stemKey.isNotEmpty()) {
                    byStem.getOrPut(stemKey) { mutableListOf() }.add(rom)
                }
                val normName = normalizeLookupKey(rom.name)
                if (normName.isNotEmpty()) {
                    byNorm.getOrPut(normName) { mutableListOf() }.add(rom)
                }
                val normStem = normalizeLookupKey(extractStem(rom.fileName))
                if (normStem.isNotEmpty() && normStem != normName) {
                    byNorm.getOrPut(normStem) { mutableListOf() }.add(rom)
                }
            }
            return PlatformCatalogIndex(
                allRoms = roms,
                byExactFileLower = byFile,
                byExactStemLower = byStem,
                byNormalizedKey = byNorm
            )
        }

        private fun PlatformCatalogIndex.lookupCandidates(fileName: String, queryTitle: String): List<RommRom> {
            val hits = LinkedHashSet<RommRom>()
            byExactFileLower[fileName.trim().lowercase()]?.let(hits::addAll)
            val stem = extractStem(fileName)
            byExactStemLower[stem.lowercase()]?.let(hits::addAll)
            byNormalizedKey[normalizeLookupKey(stem)]?.let(hits::addAll)
            byNormalizedKey[normalizeLookupKey(queryTitle)]?.let(hits::addAll)
            return if (hits.isNotEmpty()) hits.toList() else allRoms
        }

        fun extractStem(fileName: String): String {
            val trimmed = fileName.trim()
            val dot = trimmed.lastIndexOf('.')
            return if (dot > 0) trimmed.substring(0, dot).trim() else trimmed
        }

        /**
         * Normalizes ROM filenames and display titles into an article-agnostic alphanumeric key.
         * `"Legend of Zelda, The - A Link to the Past (USA) (Rev 1)"` and
         * `"The Legend of Zelda: A Link to the Past"` both normalize to `"legendofzeldaalinktothepast"`.
         */
        fun normalizeLookupKey(raw: String): String {
            val untagged = tagStripRegex.replace(raw, " ")
            val parsedTitle = RomNameParser.parseFilename(untagged).title
            val withoutLeadingArticle = parsedTitle.lowercase().let { lower ->
                when {
                    lower.startsWith("the ") -> lower.drop(4)
                    lower.startsWith("an ") -> lower.drop(3)
                    lower.startsWith("a ") -> lower.drop(2)
                    else -> lower
                }
            }
            return nonAlnumRegex.replace(withoutLeadingArticle, "")
        }

        fun sanitizeSearchTerm(queryTitle: String): String {
            return tagStripRegex.replace(queryTitle, " ")
                .replace(searchPunctRegex, " ")
                .replace(multiSpaceRegex, " ")
                .trim()
        }

        fun findBestRomMatch(
            gameFileName: String,
            queryTitle: String,
            gameRegion: String? = null,
            candidates: List<RommRom>
        ): RommRom? {
            if (candidates.isEmpty()) return null
            val targetFileLower = gameFileName.trim().lowercase()
            val targetStemLower = extractStem(gameFileName).lowercase()
            val targetStemStrippedLower = LibretroThumbnailScraper.stripDumpAndRevisionTags(extractStem(gameFileName)).lowercase()
            val targetNormStem = normalizeLookupKey(extractStem(gameFileName))
            val targetNormQuery = normalizeLookupKey(queryTitle)
            val preferredRegionLower = gameRegion?.split(',')?.firstOrNull()?.trim()?.lowercase().orEmpty()

            var bestRom: RommRom? = null
            var bestScore = 0

            for (rom in candidates) {
                val romFileLower = rom.fileName.trim().lowercase()
                val romStem = extractStem(rom.fileName)
                val romStemLower = romStem.lowercase()
                val romStemStrippedLower = LibretroThumbnailScraper.stripDumpAndRevisionTags(romStem).lowercase()
                val romNormName = normalizeLookupKey(rom.name)
                val romNormStem = normalizeLookupKey(romStem)

                val matchScore = when {
                    targetFileLower.isNotEmpty() && romFileLower == targetFileLower -> 100
                    targetStemLower.isNotEmpty() && romStemLower == targetStemLower -> 95
                    targetStemStrippedLower.isNotEmpty() && romStemStrippedLower == targetStemStrippedLower -> 90
                    targetNormQuery.isNotEmpty() && (romNormName == targetNormQuery || romNormStem == targetNormQuery) -> 82
                    targetNormStem.isNotEmpty() && (romNormName == targetNormStem || romNormStem == targetNormStem) -> 80
                    targetNormQuery.length >= 6 && (
                        romNormName.startsWith(targetNormQuery) || targetNormQuery.startsWith(romNormName)
                    ) && romNormName.length >= 5 -> 62
                    else -> 0
                }
                if (matchScore == 0) continue

                var bonus = 0
                if (!rom.coverUrl.isNullOrBlank()) bonus += 6
                if (!rom.summary.isNullOrBlank()) bonus += 2
                if (preferredRegionLower.isNotEmpty() &&
                    rom.regions.any { it.equals(preferredRegionLower, ignoreCase = true) }
                ) {
                    bonus += 3
                }

                val totalScore = matchScore + bonus
                if (totalScore > bestScore) {
                    bestScore = totalScore
                    bestRom = rom
                }
            }
            return bestRom
        }
    }
}
