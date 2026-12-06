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
        _progress.value = _progress.value.copy(
            isScraping = false,
            lastMessage = "Scraping cancelled"
        )
    }

    suspend fun scrapeSingleGame(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        customQuery: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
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

        // 1. Optional SteamGridDB for crisp vertical covers, 16:9 heroes, and logos
        if (settings.steamGridDbApiKey.isNotBlank()) {
            val sgdb = steamGridDbScraper.scrape(queryTitle, settings.steamGridDbApiKey)
            if (sgdb != null) {
                coverUrl = sgdb.coverUrl ?: coverUrl
                heroUrl = sgdb.heroUrl ?: heroUrl
                logoUrl = sgdb.logoUrl ?: logoUrl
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

        localCover != null || localHero != null || localSnap != null || synopsis != null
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
            val done = ScrapeProgress(
                isScraping = false,
                lastMessage = "All selected games already have artwork"
            )
            _progress.value = done
            return@withContext done
        }

        _progress.value = ScrapeProgress(
            isScraping = true,
            total = targets.size,
            completed = 0,
            succeeded = 0
        )

        var completed = 0
        var succeeded = 0
        for (game in targets) {
            currentCoroutineContext().ensureActive()
            val platform = platformsById[game.platformId] ?: continue
            _progress.value = _progress.value.copy(
                currentTitle = game.title,
                completed = completed,
                succeeded = succeeded
            )
            val ok = scrapeSingleGame(game, platform, settings)
            completed++
            if (ok) succeeded++
            _progress.value = _progress.value.copy(
                completed = completed,
                succeeded = succeeded
            )
        }

        val finalState = ScrapeProgress(
            isScraping = false,
            currentTitle = "",
            completed = completed,
            total = targets.size,
            succeeded = succeeded,
            lastMessage = "Scraped artwork for $succeeded / ${targets.size} games"
        )
        _progress.value = finalState
        finalState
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
