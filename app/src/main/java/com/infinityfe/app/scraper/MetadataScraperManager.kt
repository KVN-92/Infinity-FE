package com.infinityfe.app.scraper

import android.content.Context
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.scanner.RomNameParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class MetadataScraperManager(
    private val context: Context,
    private val gameDao: GameDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val libretroScraper = LibretroThumbnailScraper(client)
    private val steamGridDbScraper = SteamGridDbScraper(client)
    private val screenScraperClient = ScreenScraperClient(client)

    private val _progress = MutableStateFlow(ScrapeProgress())
    val progress: StateFlow<ScrapeProgress> = _progress.asStateFlow()

    @Volatile
    private var activeBatchJob: Job? = null

    fun setActiveBatchJob(job: Job?) {
        activeBatchJob = job
    }

    fun cancelBatch() {
        activeBatchJob?.cancel()
        activeBatchJob = null
        val updatedItems = _progress.value.items.map { item ->
            if (item.status == ScrapeItemStatus.QUEUED || item.status == ScrapeItemStatus.SCRAPING) {
                item.copy(status = ScrapeItemStatus.CANCELLED, detail = "Cancelled")
            } else {
                item
            }
        }
        _progress.value = _progress.value.copy(
            isScraping = false,
            lastMessage = "Scraping cancelled",
            items = updatedItems
        )
    }

    fun clearHistory() {
        if (_progress.value.isScraping) return
        _progress.value = ScrapeProgress()
    }

    suspend fun scrapeSingleGame(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        customQuery: String? = null,
        trackInProgress: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        if (trackInProgress) {
            upsertTrackItem(
                ScrapeJobItem(
                    gameId = game.id,
                    title = game.title,
                    platformName = platform.shortName,
                    status = ScrapeItemStatus.SCRAPING,
                    detail = "Querying artwork providers..."
                )
            )
            if (!_progress.value.isScraping) {
                _progress.value = _progress.value.copy(
                    currentTitle = game.title,
                    currentPlatform = platform.displayName
                )
            }
        }

        val resultOutcome = runCatching {
            val queryTitle = customQuery?.trim()?.takeIf { it.isNotEmpty() } ?: game.title
            val parsed = RomNameParser.parseFilename(game.fileName)

            var coverUrl: String? = null
            var heroUrl: String? = null
            var logoUrl: String? = null
            var snapUrl: String? = null
            var synopsis: String? = null
            var developer: String? = null
            var publisher: String? = null
            var releaseDate: String? = null
            var genre: String? = null
            var players: String? = null
            var rating: Float? = null
            val matchedSources = LinkedHashSet<String>()

            // 1. Optional SteamGridDB for crisp vertical covers, 16:9 heroes, and logos
            if (settings.steamGridDbApiKey.isNotBlank()) {
                val sgdb = steamGridDbScraper.scrape(queryTitle, settings.steamGridDbApiKey)
                if (sgdb != null) {
                    coverUrl = sgdb.coverUrl ?: coverUrl
                    heroUrl = sgdb.heroUrl ?: heroUrl
                    logoUrl = sgdb.logoUrl ?: logoUrl
                    if (sgdb.coverUrl != null || sgdb.heroUrl != null || sgdb.logoUrl != null) {
                        matchedSources += "SteamGridDB"
                    }
                }
            }

            // 2. Optional ScreenScraper for rich metadata & fallback art
            if (settings.screenScraperUser.isNotBlank() && settings.screenScraperPassword.isNotBlank()) {
                val ss = screenScraperClient.scrape(
                    systemId = platform.screenScraperSystemId,
                    romFileName = game.fileName,
                    username = settings.screenScraperUser,
                    password = settings.screenScraperPassword
                )
                if (ss != null) {
                    coverUrl = coverUrl ?: ss.coverUrl
                    heroUrl = heroUrl ?: ss.heroUrl
                    logoUrl = logoUrl ?: ss.logoUrl
                    snapUrl = snapUrl ?: ss.screenshotUrl
                    synopsis = ss.synopsis
                    developer = ss.developer
                    publisher = ss.publisher
                    releaseDate = ss.releaseDate
                    genre = ss.genre
                    players = ss.players
                    rating = ss.rating
                    matchedSources += "ScreenScraper"
                }
            }

            // 3. Always-available zero-auth Libretro Thumbnails fallback
            if (coverUrl == null || snapUrl == null) {
                val lr = libretroScraper.scrape(
                    libretroSystemName = platform.libretroSystemName,
                    rawStem = if (customQuery.isNullOrBlank()) parsed.rawStem else queryTitle,
                    cleanTitle = queryTitle
                )
                if (lr != null) {
                    coverUrl = coverUrl ?: lr.coverUrl
                    snapUrl = snapUrl ?: lr.screenshotUrl
                    if (lr.coverUrl != null || lr.screenshotUrl != null) {
                        matchedSources += "Libretro"
                    }
                }
            }

            val artDir = File(context.filesDir, "artwork/${platform.id}").apply { mkdirs() }
            val localCover = coverUrl?.let { downloadImage(it, File(artDir, "${game.id}_cover")) }
            val localHero = heroUrl?.let { downloadImage(it, File(artDir, "${game.id}_hero")) }
            val localLogo = logoUrl?.let { downloadImage(it, File(artDir, "${game.id}_logo")) }
            val localSnap = snapUrl?.let { downloadImage(it, File(artDir, "${game.id}_snap")) }

            if (localCover != null || localHero != null || localLogo != null || localSnap != null) {
                gameDao.updateArtworkPaths(
                    gameId = game.id,
                    coverPath = localCover,
                    heroPath = localHero,
                    logoPath = localLogo,
                    screenshotPath = localSnap
                )
            }

            if (synopsis != null || developer != null || publisher != null || releaseDate != null || genre != null) {
                gameDao.updateMetadata(
                    gameId = game.id,
                    synopsis = synopsis,
                    developer = developer,
                    publisher = publisher,
                    releaseDate = releaseDate,
                    genre = genre,
                    players = players,
                    rating = rating
                )
            }

            val ok = localCover != null || localHero != null || localSnap != null || synopsis != null
            ok to matchedSources.joinToString(" + ")
        }

        val ok = resultOutcome.getOrNull()?.first == true
        val sourceLabel = resultOutcome.getOrNull()?.second.orEmpty()
        val failedErr = resultOutcome.exceptionOrNull()

        if (trackInProgress) {
            val status = when {
                failedErr != null -> ScrapeItemStatus.FAILED
                ok -> ScrapeItemStatus.SUCCEEDED
                else -> ScrapeItemStatus.NO_MATCH
            }
            val detail = when {
                failedErr != null -> failedErr.localizedMessage ?: "Scraping error"
                ok -> if (sourceLabel.isNotBlank()) "Updated from $sourceLabel" else "Artwork updated"
                else -> "No matching artwork found"
            }
            upsertTrackItem(
                ScrapeJobItem(
                    gameId = game.id,
                    title = game.title,
                    platformName = platform.shortName,
                    status = status,
                    sourceLabel = sourceLabel,
                    detail = detail
                )
            )
            if (!_progress.value.isScraping) {
                _progress.value = _progress.value.copy(
                    currentTitle = "",
                    currentPlatform = "",
                    lastMessage = if (ok) "Artwork updated for ${game.title}" else detail
                )
            }
        }

        ok
    }

    suspend fun scrapeBatch(
        games: List<GameEntity>,
        platformsById: Map<String, PlatformEntity>,
        settings: AppSettings,
        onlyMissingCover: Boolean = true
    ): ScrapeProgress = withContext(Dispatchers.IO) {
        val targets = if (onlyMissingCover) {
            games.filter { it.coverArtPath.isNullOrBlank() }
        } else {
            games
        }

        if (targets.isEmpty()) {
            val done = _progress.value.copy(
                isScraping = false,
                lastMessage = "All selected games already have artwork"
            )
            _progress.value = done
            return@withContext done
        }

        val initialItems = targets.mapNotNull { g ->
            val plat = platformsById[g.platformId] ?: return@mapNotNull null
            ScrapeJobItem(
                gameId = g.id,
                title = g.title,
                platformName = plat.shortName,
                status = ScrapeItemStatus.QUEUED,
                detail = "Queued"
            )
        }

        _progress.value = ScrapeProgress(
            isScraping = true,
            total = initialItems.size,
            completed = 0,
            succeeded = 0,
            items = initialItems
        )

        var completed = 0
        var succeeded = 0
        for (game in targets) {
            currentCoroutineContext().ensureActive()
            val platform = platformsById[game.platformId] ?: continue

            updateBatchItemStatus(game.id, ScrapeItemStatus.SCRAPING, detail = "Searching providers...")
            _progress.value = _progress.value.copy(
                currentTitle = game.title,
                currentPlatform = platform.displayName,
                completed = completed,
                succeeded = succeeded
            )

            val ok = scrapeSingleGame(
                game = game,
                platform = platform,
                settings = settings,
                trackInProgress = false
            )
            completed++
            if (ok) succeeded++
            updateBatchItemStatus(
                gameId = game.id,
                status = if (ok) ScrapeItemStatus.SUCCEEDED else ScrapeItemStatus.NO_MATCH,
                detail = if (ok) "Artwork & metadata saved" else "No matching artwork found"
            )
            _progress.value = _progress.value.copy(
                completed = completed,
                succeeded = succeeded
            )
        }

        val finalState = _progress.value.copy(
            isScraping = false,
            currentTitle = "",
            currentPlatform = "",
            completed = completed,
            total = initialItems.size,
            succeeded = succeeded,
            lastMessage = "Scraped artwork for $succeeded / ${initialItems.size} games"
        )
        _progress.value = finalState
        finalState
    }

    private fun upsertTrackItem(item: ScrapeJobItem) {
        val currentList = _progress.value.items.toMutableList()
        val existingIdx = currentList.indexOfFirst { it.gameId == item.gameId }
        if (existingIdx >= 0) {
            currentList.removeAt(existingIdx)
        }
        currentList.add(0, item)
        _progress.value = _progress.value.copy(items = currentList.take(80))
    }

    private fun updateBatchItemStatus(
        gameId: Long,
        status: ScrapeItemStatus,
        sourceLabel: String = "",
        detail: String = ""
    ) {
        val updated = _progress.value.items.map { item ->
            if (item.gameId == gameId) {
                item.copy(
                    status = status,
                    sourceLabel = sourceLabel.ifBlank { item.sourceLabel },
                    detail = detail.ifBlank { item.detail }
                )
            } else {
                item
            }
        }
        _progress.value = _progress.value.copy(items = updated)
    }

    private fun downloadImage(url: String, baseTargetFile: File): String? {
        val request = Request.Builder().url(url).get().build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val ext = when {
                    contentType.contains("jpeg") || url.endsWith(".jpg", ignoreCase = true) -> "jpg"
                    contentType.contains("webp") || url.endsWith(".webp", ignoreCase = true) -> "webp"
                    else -> "png"
                }
                val targetFile = File("${baseTargetFile.absolutePath}.$ext")
                val bytes = response.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                targetFile.writeBytes(bytes)
                targetFile.absolutePath
            }
        }.getOrNull()
    }
}
