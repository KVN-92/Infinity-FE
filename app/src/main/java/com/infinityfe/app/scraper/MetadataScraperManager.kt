package com.infinityfe.app.scraper

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.PrimaryArtworkScraper
import com.infinityfe.app.data.prefs.SettingsRepository
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.UserInteractionThrottle
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommRepository
import com.infinityfe.app.romm.shouldAttachRommAuthHeader
import com.infinityfe.app.scanner.RomNameParser
import com.infinityfe.app.scraper.ScrapeBackoffPolicy
import com.infinityfe.app.workers.BackgroundWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Validates that downloaded bytes begin with a genuine raster image signature
 * (PNG, JPEG, WebP, GIF, or BMP) so HTML 404/login pages or empty bodies are never written to disk.
 */
fun isValidImageBytes(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    // PNG: 89 50 4E 47 0D 0A 1A 0A
    if (bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    ) return true
    // JPEG: FF D8 FF
    if (bytes[0] == 0xFF.toByte() &&
        bytes[1] == 0xD8.toByte() &&
        bytes[2] == 0xFF.toByte()
    ) return true
    // WebP: RIFF....WEBP
    if (bytes[0] == 'R'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() &&
        bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() &&
        bytes[11] == 'P'.code.toByte()
    ) return true
    // GIF: GIF87a / GIF89a
    if (bytes[0] == 'G'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == '8'.code.toByte()
    ) return true
    // BMP: BM
    if (bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()) return true
    return false
}

fun detectImageExtension(bytes: ByteArray, contentType: String, url: String): String {
    if (bytes.size >= 12) {
        if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
            return "png"
        }
        if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
            return "jpg"
        }
        if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()) {
            return "webp"
        }
        if (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) {
            return "gif"
        }
    }
    return when {
        contentType.contains("jpeg") || url.endsWith(".jpg", ignoreCase = true) || url.endsWith(".jpeg", ignoreCase = true) -> "jpg"
        contentType.contains("webp") || url.endsWith(".webp", ignoreCase = true) -> "webp"
        else -> "png"
    }
}

class MetadataScraperManager(
    private val context: Context,
    private val gameDao: GameDao,
    private val diagnostics: DiagnosticsLogStore? = null,
    private val workScheduler: BackgroundWorkScheduler? = null,
    baseHttpClient: OkHttpClient? = null,
    rommClient: RommClient? = null,
    rommRepository: RommRepository? = null,
    private val platformDao: PlatformDao? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val appScope: CoroutineScope? = null
) {
    private val client = (baseHttpClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val libretroScraper = LibretroThumbnailScraper(client)
    private val steamGridDbScraper = SteamGridDbScraper(client)
    private val rommArtworkScraper = if (rommClient != null && rommRepository != null) {
        RommArtworkScraper(rommClient, rommRepository)
    } else {
        null
    }

    private data class SingleScrapeOutcome(
        val updated: Boolean,
        val sourceLabel: String
    )

    private val _progress = MutableStateFlow(ScrapeProgress())
    val progress: StateFlow<ScrapeProgress> = _progress.asStateFlow()

    @Volatile
    private var activeBatchJob: Job? = null

    fun setActiveBatchJob(job: Job?) {
        activeBatchJob = job
    }

    fun enqueueBatchScrape(onlyMissingCover: Boolean) {
        if (activeBatchJob?.isActive == true) return
        if (appScope != null && platformDao != null && settingsRepository != null) {
            workScheduler?.cancelBatchScrape()
            _progress.value = _progress.value.copy(
                isScraping = true,
                lastMessage = "Starting artwork download..."
            )
            activeBatchJob = appScope.launch(Dispatchers.IO) {
                try {
                    val games = gameDao.getAllGames()
                    val platforms = platformDao.getAllPlatforms().associateBy { it.id }
                    val settings = settingsRepository.settingsFlow.first()
                    scrapeBatch(
                        games = games,
                        platformsById = platforms,
                        settings = settings,
                        onlyMissingCover = onlyMissingCover
                    )
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    diagnostics?.error(
                        category = LogCategory.SCRAPER,
                        tag = "ScrapeBatch",
                        message = "Batch artwork scrape failed: ${e.localizedMessage ?: e::class.java.simpleName}"
                    )
                    _progress.value = _progress.value.copy(
                        isScraping = false,
                        currentTitle = "",
                        currentPlatform = "",
                        lastMessage = "Artwork scrape failed: ${e.localizedMessage ?: "Network error"}"
                    )
                } finally {
                    activeBatchJob = null
                    if (_progress.value.isScraping) {
                        _progress.value = _progress.value.copy(
                            isScraping = false,
                            currentTitle = "",
                            currentPlatform = ""
                        )
                    }
                }
            }
            return
        }
        if (_progress.value.isScraping) return
        _progress.value = _progress.value.copy(
            isScraping = true,
            lastMessage = "Scheduled background media scrape..."
        )
        workScheduler?.scheduleBatchScrape(onlyMissingCover)
    }

    fun cancelBatch() {
        workScheduler?.cancelBatchScrape()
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

    fun removeScrapeItem(gameId: Long) {
        val current = _progress.value
        val target = current.items.firstOrNull { it.gameId == gameId } ?: return
        if (target.status == ScrapeItemStatus.SCRAPING || target.status == ScrapeItemStatus.QUEUED) {
            cancelBatch()
            return
        }
        val remaining = current.items.filterNot { it.gameId == gameId }
        _progress.value = current.copy(items = remaining)
    }

    suspend fun verifySteamGridDbKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        steamGridDbScraper.verifyApiKey(apiKey)
    }

    suspend fun scrapeSingleGame(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        customQuery: String? = null,
        trackInProgress: Boolean = true
    ): Boolean = scrapeSingleGameInternal(
        game = game,
        platform = platform,
        settings = settings,
        allPlatforms = listOf(platform),
        customQuery = customQuery,
        trackInProgress = trackInProgress,
        rommBatchSession = null
    ).updated

    private suspend fun scrapeSingleGameInternal(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        allPlatforms: Collection<PlatformEntity>,
        customQuery: String? = null,
        trackInProgress: Boolean = true,
        rommBatchSession: RommArtworkScraper.BatchSession? = null
    ): SingleScrapeOutcome = withContext(Dispatchers.IO) {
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
            var coverAuthHeader: String? = null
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
            var ageRating: String? = null
            val matchedSources = LinkedHashSet<String>()

            suspend fun tryLibretro() {
                if (coverUrl == null || snapUrl == null) {
                    val lr = libretroScraper.scrape(
                        libretroSystemName = platform.libretroSystemName,
                        rawStem = if (customQuery.isNullOrBlank()) parsed.rawStem else queryTitle,
                        cleanTitle = queryTitle
                    )
                    if (lr != null) {
                        var usedLibretro = false
                        if (coverUrl == null && lr.coverUrl != null) {
                            coverUrl = lr.coverUrl
                            coverAuthHeader = null
                            usedLibretro = true
                        }
                        if (snapUrl == null && lr.screenshotUrl != null) {
                            snapUrl = lr.screenshotUrl
                            usedLibretro = true
                        }
                        if (usedLibretro) {
                            matchedSources += "Libretro"
                        }
                    }
                }
            }

            suspend fun tryRomm() {
                if (rommArtworkScraper != null && settings.rommServerUrl.isNotBlank()) {
                    val rommMatch = runCatching {
                        rommArtworkScraper.scrapeGame(
                            game = game,
                            platform = platform,
                            settings = settings,
                            allLocalPlatforms = allPlatforms,
                            customQuery = customQuery,
                            batchSession = rommBatchSession
                        )
                    }.getOrNull()
                    if (rommMatch != null) {
                        val rs = rommMatch.scrapeResult
                        var usedRomm = false
                        if (coverUrl == null && rs.coverUrl != null) {
                            coverUrl = rs.coverUrl
                            coverAuthHeader = rommMatch.authHeader
                            usedRomm = true
                        }
                        if (synopsis == null && rs.synopsis != null) {
                            synopsis = rs.synopsis
                            usedRomm = true
                        }
                        if (developer == null && rs.developer != null) {
                            developer = rs.developer
                            usedRomm = true
                        }
                        if (publisher == null && rs.publisher != null) {
                            publisher = rs.publisher
                            usedRomm = true
                        }
                        if (releaseDate == null && rs.releaseDate != null) {
                            releaseDate = rs.releaseDate
                            usedRomm = true
                        }
                        if (genre == null && rs.genre != null) {
                            genre = rs.genre
                            usedRomm = true
                        }
                        if (ageRating == null && rs.ageRating != null) {
                            ageRating = rs.ageRating
                            usedRomm = true
                        }
                        if (usedRomm) {
                            matchedSources += "RomM"
                        }
                    }
                }
            }

            suspend fun trySteamGridDb() {
                if (settings.steamGridDbApiKey.isNotBlank() &&
                    (coverUrl == null || heroUrl == null || logoUrl == null)
                ) {
                    val sgdb = steamGridDbScraper.scrape(queryTitle, settings.steamGridDbApiKey)
                    if (sgdb != null) {
                        var usedSgdb = false
                        if (coverUrl == null && sgdb.coverUrl != null) {
                            coverUrl = sgdb.coverUrl
                            coverAuthHeader = null
                            usedSgdb = true
                        }
                        if (heroUrl == null && sgdb.heroUrl != null) {
                            heroUrl = sgdb.heroUrl
                            usedSgdb = true
                        }
                        if (logoUrl == null && sgdb.logoUrl != null) {
                            logoUrl = sgdb.logoUrl
                            usedSgdb = true
                        }
                        if (usedSgdb) {
                            matchedSources += "SteamGridDB"
                        }
                    }
                }
            }

            when (settings.primaryArtworkScraper) {
                PrimaryArtworkScraper.LIBRETRO -> {
                    tryLibretro()
                    tryRomm()
                    trySteamGridDb()
                }
                PrimaryArtworkScraper.ROMM -> {
                    tryRomm()
                    tryLibretro()
                    trySteamGridDb()
                }
                PrimaryArtworkScraper.STEAMGRIDDB -> {
                    trySteamGridDb()
                    tryLibretro()
                    tryRomm()
                }
            }

            val romStem = RomNameParser.parseFilename(game.fileName).rawStem
                .ifBlank { "${game.id}" }
            val esdeFolder = platform.primaryEsdeFolder()
            val localCover = coverUrl?.let {
                downloadAndSaveArtwork(
                    url = it,
                    platformId = esdeFolder,
                    mediaBucket = "covers",
                    romStem = romStem,
                    gameId = game.id,
                    fallbackKind = "cover",
                    settings = settings,
                    authHeader = coverAuthHeader
                )
            }
            val localHero = heroUrl?.let {
                downloadAndSaveArtwork(it, esdeFolder, "fanart", romStem, game.id, "hero", settings)
            }
            val localLogo = logoUrl?.let {
                downloadAndSaveArtwork(it, esdeFolder, "marquees", romStem, game.id, "logo", settings)
            }
            val localSnap = snapUrl?.let {
                downloadAndSaveArtwork(it, esdeFolder, "screenshots", romStem, game.id, "snap", settings)
            }

            if (localCover != null || localHero != null || localLogo != null || localSnap != null) {
                gameDao.updateArtworkPaths(
                    gameId = game.id,
                    coverPath = localCover,
                    heroPath = localHero,
                    logoPath = localLogo,
                    screenshotPath = localSnap
                )
            }

            if (synopsis != null || developer != null || publisher != null || releaseDate != null || genre != null || ageRating != null) {
                gameDao.updateMetadata(
                    gameId = game.id,
                    synopsis = synopsis,
                    developer = developer,
                    publisher = publisher,
                    releaseDate = releaseDate,
                    genre = genre,
                    players = players,
                    rating = rating,
                    ageRating = ageRating
                )
            }

            val ok = localCover != null || localHero != null || localSnap != null || synopsis != null || ageRating != null
            SingleScrapeOutcome(
                updated = ok,
                sourceLabel = matchedSources.joinToString(" + ")
            )
        }

        val failedErr = resultOutcome.exceptionOrNull()
        if (failedErr is kotlinx.coroutines.CancellationException) {
            throw failedErr
        }
        val outcome = resultOutcome.getOrNull() ?: SingleScrapeOutcome(updated = false, sourceLabel = "")
        val ok = outcome.updated
        val sourceLabel = outcome.sourceLabel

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

        outcome
    }

    suspend fun scrapeBatch(
        games: List<GameEntity>,
        platformsById: Map<String, PlatformEntity>,
        settings: AppSettings,
        onlyMissingCover: Boolean = true,
        onProgress: (suspend (ScrapeProgress) -> Unit)? = null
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
            onProgress?.invoke(done)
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

        val startState = ScrapeProgress(
            isScraping = true,
            total = initialItems.size,
            completed = 0,
            succeeded = 0,
            items = initialItems
        )
        _progress.value = startState
        onProgress?.invoke(startState)

        val usesCredentialedApi = settings.steamGridDbApiKey.isNotBlank()
        val rommSession = if (rommArtworkScraper != null && settings.rommServerUrl.isNotBlank()) {
            runCatching {
                rommArtworkScraper.openBatchSession(settings, platformsById.values)
            }.getOrNull()
        } else {
            null
        }
        var completed = 0
        var succeeded = 0
        try {
            for ((index, game) in targets.withIndex()) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling()
                val platform = platformsById[game.platformId] ?: continue

                updateBatchItemStatus(game.id, ScrapeItemStatus.SCRAPING, detail = "Searching providers...")
                val activeState = _progress.value.copy(
                    currentTitle = game.title,
                    currentPlatform = platform.displayName,
                    completed = completed,
                    succeeded = succeeded
                )
                _progress.value = activeState
                onProgress?.invoke(activeState)

                val itemOutcome = runCatching {
                    scrapeSingleGameInternal(
                        game = game,
                        platform = platform,
                        settings = settings,
                        allPlatforms = platformsById.values,
                        trackInProgress = false,
                        rommBatchSession = rommSession
                    )
                }
                completed++
                val scrapeRes = itemOutcome.getOrNull()
                val ok = scrapeRes?.updated == true
                val sourceLabel = scrapeRes?.sourceLabel.orEmpty()
                val itemError = itemOutcome.exceptionOrNull()
                if (itemError is kotlinx.coroutines.CancellationException) {
                    throw itemError
                }
                if (itemError != null) {
                    diagnostics?.error(
                        category = LogCategory.SCRAPER,
                        tag = "ScrapeGame",
                        message = "Error scraping '${game.title}': ${itemError.localizedMessage ?: itemError::class.java.simpleName}"
                    )
                }
                if (ok) succeeded++
                updateBatchItemStatus(
                    gameId = game.id,
                    status = when {
                        itemError != null -> ScrapeItemStatus.FAILED
                        ok -> ScrapeItemStatus.SUCCEEDED
                        else -> ScrapeItemStatus.NO_MATCH
                    },
                    sourceLabel = sourceLabel,
                    detail = when {
                        itemError != null -> itemError.localizedMessage ?: "Provider error"
                        ok -> if (sourceLabel.isNotBlank()) "Updated from $sourceLabel" else "Artwork & metadata saved"
                        else -> "No matching artwork found"
                    }
                )
                val steppedState = _progress.value.copy(
                    completed = completed,
                    succeeded = succeeded
                )
                _progress.value = steppedState
                onProgress?.invoke(steppedState)

                if (usesCredentialedApi && index < targets.lastIndex) {
                    delay(ScrapeBackoffPolicy.INTER_GAME_PACING_MS)
                }
            }

            val summaryMsg = "Scraped artwork for $succeeded / ${initialItems.size} games"
            diagnostics?.info(LogCategory.SCRAPER, "ScrapeBatch", summaryMsg)
            val finalState = _progress.value.copy(
                isScraping = false,
                currentTitle = "",
                currentPlatform = "",
                completed = completed,
                total = initialItems.size,
                succeeded = succeeded,
                lastMessage = summaryMsg
            )
            _progress.value = finalState
            onProgress?.invoke(finalState)
            finalState
        } catch (ce: kotlinx.coroutines.CancellationException) {
            val cancelledState = _progress.value.copy(
                isScraping = false,
                currentTitle = "",
                currentPlatform = "",
                lastMessage = "Scraping cancelled"
            )
            _progress.value = cancelledState
            throw ce
        }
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

    fun downloadAndSaveArtwork(
        url: String,
        platformId: String,
        mediaBucket: String,
        romStem: String,
        gameId: Long,
        fallbackKind: String,
        settings: AppSettings,
        authHeader: String? = null
    ): String? {
        val rawUrl = url.trim()
        if (rawUrl.isEmpty()) return null
        val normalizedUrl = if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
        val reqBuilder = Request.Builder()
            .url(normalizedUrl)
            .header("User-Agent", "InfinityFE/1.0 (Android)")
            .get()
        if (!authHeader.isNullOrBlank() &&
            shouldAttachRommAuthHeader(normalizedUrl, settings.rommServerUrl)
        ) {
            reqBuilder.header("Authorization", authHeader)
        }
        return runCatching {
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    diagnostics?.warn(
                        category = LogCategory.SCRAPER,
                        tag = "ArtworkDownload",
                        message = "HTTP ${response.code} downloading artwork for $romStem"
                    )
                    return null
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val bytes = response.body?.bytes() ?: return null
                if (!isValidImageBytes(bytes)) {
                    diagnostics?.warn(
                        category = LogCategory.SCRAPER,
                        tag = "ArtworkDownload",
                        message = "Rejected non-image payload (${bytes.size} B, $contentType) for $romStem"
                    )
                    return null
                }
                val ext = detectImageExtension(bytes, contentType, normalizedUrl)
                saveArtworkBytes(
                    platformId = platformId,
                    mediaBucket = mediaBucket,
                    romStem = romStem,
                    gameId = gameId,
                    fallbackKind = fallbackKind,
                    ext = ext,
                    bytes = bytes,
                    settings = settings
                )
            }
        }.getOrNull()
    }

    fun saveArtworkBytes(
        platformId: String,
        mediaBucket: String,
        romStem: String,
        gameId: Long,
        fallbackKind: String,
        ext: String,
        bytes: ByteArray,
        settings: AppSettings
    ): String? {
        if (!isValidImageBytes(bytes)) return null
        val safeStem = sanitizeMediaStem(romStem).ifBlank { "$gameId" }
        val normalizedExt = ext.lowercase().ifBlank { "png" }
        val fileName = "$safeStem.$normalizedExt"
        val siblingExts = listOf("png", "jpg", "jpeg", "webp", "gif").filter { it != normalizedExt }

        // 1. Try POSIX Scraped Media folder (<mediaRoot>/<platformId>/<bucket>/<stem>.<ext>)
        val mediaPosixRoot = settings.mediaRootPath?.takeIf { it.isNotBlank() }
            ?: settings.mediaRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
        if (!mediaPosixRoot.isNullOrBlank()) {
            val targetDir = File(mediaPosixRoot, "$platformId/$mediaBucket")
            val written = runCatching {
                if (!targetDir.exists()) targetDir.mkdirs()
                if (targetDir.isDirectory && targetDir.canWrite()) {
                    val outFile = File(targetDir, fileName)
                    val tmpFile = File(targetDir, "$fileName.tmp")
                    tmpFile.writeBytes(bytes)
                    val committed = if (tmpFile.renameTo(outFile)) {
                        true
                    } else {
                        outFile.writeBytes(bytes)
                        tmpFile.delete()
                        true
                    }
                    if (committed && outFile.length() > 0L) {
                        siblingExts.forEach { oldExt ->
                            runCatching { File(targetDir, "$safeStem.$oldExt").takeIf { it.exists() }?.delete() }
                        }
                        outFile.absolutePath
                    } else {
                        tmpFile.delete()
                        null
                    }
                } else null
            }.getOrNull()
            if (written != null) return written
        }

        // 2. Try SAF Scraped Media document tree (<treeRoot>/<platformId>/<bucket>/<stem>.<ext>)
        val treeUriStr = settings.mediaRootTreeUri?.takeIf { it.isNotBlank() }
        if (treeUriStr != null) {
            val safPath = runCatching {
                val root = DocumentFile.fromTreeUri(context, Uri.parse(treeUriStr)) ?: return@runCatching null
                if (!root.canWrite()) return@runCatching null
                val platDir = root.findFile(platformId)?.takeIf { it.isDirectory }
                    ?: root.createDirectory(platformId)
                    ?: return@runCatching null
                val bucketDir = platDir.findFile(mediaBucket)?.takeIf { it.isDirectory }
                    ?: platDir.createDirectory(mediaBucket)
                    ?: return@runCatching null
                bucketDir.findFile(fileName)?.delete()
                bucketDir.findFile("$fileName.$normalizedExt")?.delete()
                val mime = when (normalizedExt) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/png"
                }
                // Pass display name without extension so Android SAF doesn't create name.png.png
                val created = bucketDir.createFile(mime, safeStem) ?: return@runCatching null
                context.contentResolver.openOutputStream(created.uri, "w")?.use { output ->
                    output.write(bytes)
                    output.flush()
                } ?: return@runCatching null
                siblingExts.forEach { oldExt ->
                    runCatching { bucketDir.findFile("$safeStem.$oldExt")?.delete() }
                }
                created.uri.toString()
            }.getOrNull()
            if (safPath != null) return safPath
        }

        // 3. Fallback to app-private artwork directory
        return runCatching {
            val artDir = File(context.filesDir, "artwork/$platformId").apply { mkdirs() }
            val fallbackStem = "${gameId}_$fallbackKind"
            val fallbackFile = File(artDir, "$fallbackStem.$normalizedExt")
            val tmpFile = File(artDir, "$fallbackStem.$normalizedExt.tmp")
            tmpFile.writeBytes(bytes)
            if (!tmpFile.renameTo(fallbackFile)) {
                fallbackFile.writeBytes(bytes)
                tmpFile.delete()
            }
            if (fallbackFile.length() > 0L) {
                siblingExts.forEach { oldExt ->
                    runCatching { File(artDir, "$fallbackStem.$oldExt").takeIf { it.exists() }?.delete() }
                }
                fallbackFile.absolutePath
            } else {
                null
            }
        }.getOrNull()
    }

    private fun sanitizeMediaStem(raw: String): String {
        return raw.replace(Regex("""[\\/:*?"<>|]"""), "_").trim()
    }

    private fun resolveTreeUriToPosixPath(treeUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parts = docId.split(":", limit = 2)
            if (parts.size != 2) return null
            val volume = parts[0]
            val rel = parts[1].trimStart('/')
            when {
                volume.equals("primary", ignoreCase = true) -> {
                    if (rel.isEmpty()) "/storage/emulated/0" else "/storage/emulated/0/$rel"
                }
                volume.matches(Regex("""[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}""")) -> {
                    if (rel.isEmpty()) "/storage/$volume" else "/storage/$volume/$rel"
                }
                else -> null
            }
        }.getOrNull()
    }
}
