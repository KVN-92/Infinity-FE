package com.infinityfe.app.downloads

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.DownloadDao
import com.infinityfe.app.data.db.DownloadItemEntity
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.scanner.RomNameParser
import com.infinityfe.app.scraper.MetadataScraperManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class TransferProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val bytesPerSecond: Long,
    val etaSeconds: Long?
)

data class DownloadUiEntry(
    val entity: DownloadItemEntity,
    val liveProgress: TransferProgress?
) {
    val statusEnum: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(entity.status) }.getOrDefault(DownloadStatus.QUEUED)

    val effectiveDownloaded: Long
        get() = liveProgress?.downloadedBytes ?: entity.downloadedBytes

    val effectiveTotal: Long
        get() = (liveProgress?.totalBytes ?: entity.totalBytes).coerceAtLeast(effectiveDownloaded)

    val fraction: Float
        get() = if (effectiveTotal > 0L) (effectiveDownloaded.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f) else 0f
}

private sealed interface DownloadTarget {
    data class PosixFile(val file: File) : DownloadTarget
    data class SafDocument(val uri: Uri, val fileName: String, val posixPathHint: String?) : DownloadTarget
}

class RomDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val gameDao: GameDao,
    private val platformDao: PlatformDao,
    private val rommClient: RommClient,
    private val metadataScraperManager: MetadataScraperManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencySemaphore = Semaphore(2)
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    private val liveMetrics = MutableStateFlow<Map<Long, TransferProgress>>(emptyMap())

    val downloads: Flow<List<DownloadUiEntry>> = combine(
        downloadDao.observeAll(),
        liveMetrics
    ) { items, metrics ->
        items.map { item ->
            DownloadUiEntry(
                entity = item,
                liveProgress = metrics[item.id]
            )
        }
    }

    init {
        scope.launch {
            downloadDao.resetInterruptedDownloads("Download interrupted")
        }
    }

    suspend fun enqueueDownload(
        rom: RommRom,
        baseUrl: String,
        authHeader: String?,
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ): Long {
        val existingActive = downloadDao.getActiveByRomId(rom.id)
        if (existingActive != null) {
            return existingActive.id
        }

        val matchedPlatform = RommPlatformMapper.resolveLocalPlatform(
            rommSlug = rom.platformSlug,
            rommFsSlug = rom.platformSlug,
            rommName = rom.platformName,
            localPlatforms = platforms
        )
        val folderName = RommPlatformMapper.preferredFolderName(
            rommSlug = rom.platformSlug,
            rommFsSlug = rom.platformSlug,
            matchedPlatform = matchedPlatform
        )
        val platformId = matchedPlatform?.id ?: rom.platformSlug.ifBlank { "other" }
        val platformName = matchedPlatform?.displayName ?: rom.platformName.ifBlank { platformId.uppercase() }
        val downloadUrl = rommClient.buildDownloadUrl(baseUrl, rom)
        val safeFileName = sanitizeFileName(rom.fileName.ifBlank { "${rom.name}.rom" })

        val previewDest = resolvePreviewDestinationPath(
            matchedPlatform = matchedPlatform,
            folderName = folderName,
            fileName = safeFileName,
            settings = settings
        )

        val item = DownloadItemEntity(
            rommRomId = rom.id,
            title = rom.name,
            fileName = safeFileName,
            platformId = platformId,
            platformName = platformName,
            rommPlatformSlug = rom.platformSlug,
            downloadUrl = downloadUrl,
            coverUrl = rom.coverUrl,
            destinationPath = previewDest,
            totalBytes = rom.sizeBytes,
            downloadedBytes = 0L,
            status = DownloadStatus.QUEUED.name
        )
        val downloadId = downloadDao.insert(item)
        startDownloadJob(
            downloadId = downloadId,
            rom = rom,
            matchedPlatform = matchedPlatform,
            folderName = folderName,
            authHeader = authHeader,
            settings = settings
        )
        return downloadId
    }

    fun cancelDownload(downloadId: Long) {
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            clearMetrics(downloadId)
            val current = downloadDao.getById(downloadId)
            if (current != null && current.status in listOf(DownloadStatus.QUEUED.name, DownloadStatus.DOWNLOADING.name)) {
                downloadDao.updateStatus(downloadId, DownloadStatus.CANCELLED.name, "Cancelled by user")
            }
        }
    }

    fun retryDownload(
        downloadId: Long,
        authHeader: String?,
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ) {
        scope.launch {
            val item = downloadDao.getById(downloadId) ?: return@launch
            if (item.status == DownloadStatus.DOWNLOADING.name || item.status == DownloadStatus.QUEUED.name) {
                return@launch
            }
            val matchedPlatform = platforms.firstOrNull { it.id == item.platformId }
                ?: RommPlatformMapper.resolveLocalPlatform(
                    rommSlug = item.rommPlatformSlug,
                    rommFsSlug = item.rommPlatformSlug,
                    rommName = item.platformName,
                    localPlatforms = platforms
                )
            val folderName = RommPlatformMapper.preferredFolderName(
                rommSlug = item.rommPlatformSlug,
                rommFsSlug = item.rommPlatformSlug,
                matchedPlatform = matchedPlatform
            )
            downloadDao.updateProgress(downloadId, 0L, item.totalBytes, DownloadStatus.QUEUED.name)
            downloadDao.updateStatus(downloadId, DownloadStatus.QUEUED.name, null)

            val syntheticRom = RommRom(
                id = item.rommRomId,
                platformId = 0,
                platformSlug = item.rommPlatformSlug,
                platformName = item.platformName,
                name = item.title,
                fileName = item.fileName,
                sizeBytes = item.totalBytes,
                coverUrl = item.coverUrl
            )
            startDownloadJob(
                downloadId = downloadId,
                rom = syntheticRom,
                matchedPlatform = matchedPlatform,
                folderName = folderName,
                authHeader = authHeader,
                settings = settings
            )
        }
    }

    fun clearFinishedDownloads() {
        scope.launch {
            downloadDao.deleteByStatuses(
                listOf(
                    DownloadStatus.COMPLETED.name,
                    DownloadStatus.FAILED.name,
                    DownloadStatus.CANCELLED.name
                )
            )
        }
    }

    fun deleteDownloadRecord(downloadId: Long) {
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            clearMetrics(downloadId)
            downloadDao.deleteById(downloadId)
        }
    }

    private fun startDownloadJob(
        downloadId: Long,
        rom: RommRom,
        matchedPlatform: PlatformEntity?,
        folderName: String,
        authHeader: String?,
        settings: AppSettings
    ) {
        val job = scope.launch {
            concurrencySemaphore.withPermit {
                try {
                    val entity = downloadDao.getById(downloadId) ?: return@withPermit
                    if (entity.status == DownloadStatus.CANCELLED.name) return@withPermit

                    downloadDao.updateStatus(downloadId, DownloadStatus.DOWNLOADING.name, null)

                    val reqBuilder = Request.Builder().url(entity.downloadUrl).get()
                    if (!authHeader.isNullOrBlank()) {
                        reqBuilder.header("Authorization", authHeader)
                    }

                    client.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            error("HTTP ${resp.code}: ${resp.message}")
                        }
                        val body = resp.body ?: error("Empty download response")
                        val contentDispositionName = parseFileNameFromHeader(resp.header("Content-Disposition"))
                        val finalFileName = sanitizeFileName(contentDispositionName ?: entity.fileName)
                        val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: body.contentLength()
                        val totalBytes = if (contentLength > 0L) contentLength else entity.totalBytes

                        val target = resolveWritableTarget(
                            matchedPlatform = matchedPlatform,
                            folderName = folderName,
                            fileName = finalFileName,
                            settings = settings
                        )

                        var downloaded = 0L
                        val startTimeMs = System.currentTimeMillis()
                        var lastUiUpdateMs = startTimeMs
                        var lastDbUpdateMs = startTimeMs
                        val buffer = ByteArray(64 * 1024)

                        when (target) {
                            is DownloadTarget.PosixFile -> {
                                val finalFile = target.file
                                finalFile.parentFile?.mkdirs()
                                val partFile = File(finalFile.parentFile, "${finalFile.name}.part")
                                if (partFile.exists()) partFile.delete()

                                body.byteStream().use { input ->
                                    partFile.outputStream().use { output ->
                                        while (true) {
                                            ensureActive()
                                            val read = input.read(buffer)
                                            if (read < 0) break
                                            output.write(buffer, 0, read)
                                            downloaded += read

                                            val now = System.currentTimeMillis()
                                            if (now - lastUiUpdateMs >= 250L) {
                                                updateLiveMetric(downloadId, downloaded, totalBytes, startTimeMs, now)
                                                lastUiUpdateMs = now
                                            }
                                            if (now - lastDbUpdateMs >= 1500L) {
                                                downloadDao.updateProgress(
                                                    downloadId,
                                                    downloaded,
                                                    totalBytes.coerceAtLeast(downloaded),
                                                    DownloadStatus.DOWNLOADING.name
                                                )
                                                lastDbUpdateMs = now
                                            }
                                        }
                                        output.flush()
                                    }
                                }
                                if (finalFile.exists()) finalFile.delete()
                                if (!partFile.renameTo(finalFile)) {
                                    partFile.copyTo(finalFile, overwrite = true)
                                    partFile.delete()
                                }
                            }

                            is DownloadTarget.SafDocument -> {
                                body.byteStream().use { input ->
                                    val out = context.contentResolver.openOutputStream(target.uri, "w")
                                        ?: error("Cannot open destination SAF output stream")
                                    out.use { output ->
                                        while (true) {
                                            ensureActive()
                                            val read = input.read(buffer)
                                            if (read < 0) break
                                            output.write(buffer, 0, read)
                                            downloaded += read

                                            val now = System.currentTimeMillis()
                                            if (now - lastUiUpdateMs >= 250L) {
                                                updateLiveMetric(downloadId, downloaded, totalBytes, startTimeMs, now)
                                                lastUiUpdateMs = now
                                            }
                                            if (now - lastDbUpdateMs >= 1500L) {
                                                downloadDao.updateProgress(
                                                    downloadId,
                                                    downloaded,
                                                    totalBytes.coerceAtLeast(downloaded),
                                                    DownloadStatus.DOWNLOADING.name
                                                )
                                                lastDbUpdateMs = now
                                            }
                                        }
                                        output.flush()
                                    }
                                }
                            }
                        }

                        val finalSize = totalBytes.coerceAtLeast(downloaded)
                        val destString = when (target) {
                            is DownloadTarget.PosixFile -> target.file.absolutePath
                            is DownloadTarget.SafDocument -> target.posixPathHint ?: target.uri.toString()
                        }

                        val localGameId = indexDownloadedGame(
                            rom = rom,
                            matchedPlatform = matchedPlatform,
                            platformId = entity.platformId,
                            fileName = finalFileName,
                            target = target,
                            authHeader = authHeader,
                            settings = settings
                        )

                        clearMetrics(downloadId)
                        downloadDao.markCompleted(
                            id = downloadId,
                            destinationPath = destString,
                            totalBytes = finalSize,
                            completedAt = System.currentTimeMillis(),
                            localGameId = localGameId
                        )
                    }
                } catch (ce: CancellationException) {
                    clearMetrics(downloadId)
                    downloadDao.updateStatus(downloadId, DownloadStatus.CANCELLED.name, "Cancelled")
                    throw ce
                } catch (t: Throwable) {
                    clearMetrics(downloadId)
                    downloadDao.updateStatus(
                        downloadId,
                        DownloadStatus.FAILED.name,
                        t.localizedMessage ?: t.javaClass.simpleName
                    )
                } finally {
                    activeJobs.remove(downloadId)
                }
            }
        }
        activeJobs[downloadId] = job
    }

    private suspend fun indexDownloadedGame(
        rom: RommRom,
        matchedPlatform: PlatformEntity?,
        platformId: String,
        fileName: String,
        target: DownloadTarget,
        authHeader: String?,
        settings: AppSettings
    ): Long? {
        val platform = matchedPlatform ?: platformDao.getPlatformById(platformId)
        val effectivePlatformId = platform?.id ?: platformId
        val parsed = RomNameParser.parseFilename(fileName)

        val romPath = when (target) {
            is DownloadTarget.PosixFile -> target.file.absolutePath
            is DownloadTarget.SafDocument -> target.posixPathHint
        }
        val romUri = when (target) {
            is DownloadTarget.PosixFile -> null
            is DownloadTarget.SafDocument -> target.uri.toString()
        }
        val uniqueKey = "$effectivePlatformId:${romPath ?: romUri ?: fileName}"
        val cleanTitle = rom.name.ifBlank { parsed.title }

        val candidate = GameEntity(
            platformId = effectivePlatformId,
            uniqueKey = uniqueKey,
            title = cleanTitle,
            sortTitle = parsed.sortTitle.ifBlank { cleanTitle },
            romPath = romPath,
            romUri = romUri,
            fileName = fileName,
            region = rom.regions.firstOrNull() ?: parsed.region,
            revision = rom.revision ?: parsed.revision,
            synopsis = rom.summary,
            developer = rom.companies.firstOrNull(),
            releaseDate = rom.releaseYear?.toString(),
            genre = rom.genres.takeIf { it.isNotEmpty() }?.joinToString(" / ")
        )
        val gameId = gameDao.upsertScannedGame(candidate)

        // Download RomM cover art if available
        if (!rom.coverUrl.isNullOrBlank()) {
            val artDir = File(context.filesDir, "artwork/$effectivePlatformId").apply { mkdirs() }
            val localCover = downloadCoverWithAuth(
                url = rom.coverUrl,
                authHeader = authHeader,
                baseFile = File(artDir, "${gameId}_romm_cover")
            )
            if (localCover != null) {
                gameDao.updateArtworkPaths(gameId = gameId, coverPath = localCover)
            }
        }

        // Auto-scrape missing media if enabled so it appears live in Downloads -> Media Scraping
        if (settings.rommAutoScrapeAfterDownload && platform != null) {
            val latest = gameDao.getGameById(gameId)
            if (latest != null && (latest.coverArtPath.isNullOrBlank() || latest.heroArtPath.isNullOrBlank())) {
                runCatching {
                    metadataScraperManager.scrapeSingleGame(
                        game = latest,
                        platform = platform,
                        settings = settings,
                        customQuery = cleanTitle,
                        trackInProgress = true
                    )
                }
            }
        }

        return gameId
    }

    private fun downloadCoverWithAuth(
        url: String,
        authHeader: String?,
        baseFile: File
    ): String? {
        val reqBuilder = Request.Builder().url(url).get()
        if (!authHeader.isNullOrBlank()) {
            reqBuilder.header("Authorization", authHeader)
        }
        return runCatching {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val ext = when {
                    contentType.contains("jpeg") || url.endsWith(".jpg", ignoreCase = true) -> "jpg"
                    contentType.contains("webp") || url.endsWith(".webp", ignoreCase = true) -> "webp"
                    else -> "png"
                }
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                val outFile = File("${baseFile.absolutePath}.$ext")
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }
        }.getOrNull()
    }

    private fun resolvePreviewDestinationPath(
        matchedPlatform: PlatformEntity?,
        folderName: String,
        fileName: String,
        settings: AppSettings
    ): String {
        matchedPlatform?.customFolderPath?.takeIf { it.isNotBlank() }?.let { custom ->
            return File(custom, fileName).absolutePath
        }
        settings.romRootPath?.takeIf { it.isNotBlank() }?.let { root ->
            return File(File(root, folderName), fileName).absolutePath
        }
        val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "ROMs/$folderName")
        return File(fallbackDir, fileName).absolutePath
    }

    private fun resolveWritableTarget(
        matchedPlatform: PlatformEntity?,
        folderName: String,
        fileName: String,
        settings: AppSettings
    ): DownloadTarget {
        // 1. Per-platform custom POSIX folder
        matchedPlatform?.customFolderPath?.takeIf { it.isNotBlank() }?.let { customPath ->
            val dir = File(customPath)
            if (ensurePosixDirWritable(dir)) {
                return DownloadTarget.PosixFile(File(dir, fileName))
            }
        }

        // 2. Global ROM root POSIX path + platform subfolder
        settings.romRootPath?.takeIf { it.isNotBlank() }?.let { rootPath ->
            val dir = File(rootPath, folderName)
            if (ensurePosixDirWritable(dir)) {
                return DownloadTarget.PosixFile(File(dir, fileName))
            }
        }

        // 3. Per-platform custom SAF tree URI
        matchedPlatform?.customTreeUri?.takeIf { it.isNotBlank() }?.let { treeUriStr ->
            createSafFile(Uri.parse(treeUriStr), null, fileName)?.let { return it }
        }

        // 4. Global ROM root SAF tree URI + platform subfolder
        settings.romRootTreeUri?.takeIf { it.isNotBlank() }?.let { treeUriStr ->
            createSafFile(Uri.parse(treeUriStr), folderName, fileName)?.let { return it }
        }

        // 5. Guaranteed app-private external ROMs directory fallback
        val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "ROMs/$folderName")
        fallbackDir.mkdirs()
        return DownloadTarget.PosixFile(File(fallbackDir, fileName))
    }

    private fun ensurePosixDirWritable(dir: File): Boolean {
        return runCatching {
            if (!dir.exists()) dir.mkdirs()
            dir.isDirectory && dir.canWrite()
        }.getOrDefault(false)
    }

    private fun createSafFile(
        treeUri: Uri,
        subFolderName: String?,
        fileName: String
    ): DownloadTarget.SafDocument? {
        return runCatching {
            val root = DocumentFile.fromTreeUri(context, treeUri) ?: return null
            if (!root.canWrite()) return null
            val targetDir = if (!subFolderName.isNullOrBlank()) {
                root.findFile(subFolderName)?.takeIf { it.isDirectory }
                    ?: root.createDirectory(subFolderName)
                    ?: root
            } else {
                root
            }
            targetDir.findFile(fileName)?.delete()
            val created = targetDir.createFile("application/octet-stream", fileName) ?: return null
            DownloadTarget.SafDocument(
                uri = created.uri,
                fileName = fileName,
                posixPathHint = null
            )
        }.getOrNull()
    }

    private fun updateLiveMetric(
        downloadId: Long,
        downloaded: Long,
        totalBytes: Long,
        startTimeMs: Long,
        nowMs: Long
    ) {
        val elapsedSec = ((nowMs - startTimeMs).coerceAtLeast(1L)) / 1000.0
        val bps = (downloaded / elapsedSec).toLong().coerceAtLeast(0L)
        val remaining = (totalBytes - downloaded).coerceAtLeast(0L)
        val eta = if (totalBytes > 0L && bps > 0L) remaining / bps else null
        liveMetrics.value = liveMetrics.value + (
            downloadId to TransferProgress(
                downloadedBytes = downloaded,
                totalBytes = totalBytes.coerceAtLeast(downloaded),
                bytesPerSecond = bps,
                etaSeconds = eta
            )
        )
    }

    private fun clearMetrics(downloadId: Long) {
        liveMetrics.value = liveMetrics.value - downloadId
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "")
            .trim()
        return cleaned.ifBlank { "download.rom" }
    }

    private fun parseFileNameFromHeader(contentDisposition: String?): String? {
        if (contentDisposition.isNullOrBlank()) return null
        val match = Regex("""filename\*?=(?:UTF-8'')?\"?([^\";]+)\"?""", RegexOption.IGNORE_CASE)
            .find(contentDisposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
