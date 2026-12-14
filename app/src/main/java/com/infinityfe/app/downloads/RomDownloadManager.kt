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
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.romm.RommClient
import com.infinityfe.app.romm.RommPlatformMapper
import com.infinityfe.app.romm.RommRom
import com.infinityfe.app.scanner.RomNameParser
import com.infinityfe.app.scraper.MetadataScraperManager
import com.infinityfe.app.storage.RomStorageAndArchiveManager
import com.infinityfe.app.workers.BackgroundWorkScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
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
    private val metadataScraperManager: MetadataScraperManager,
    private val diagnostics: DiagnosticsLogStore? = null,
    private val workScheduler: BackgroundWorkScheduler? = null,
    private val settingsFlow: Flow<AppSettings>? = null,
    baseHttpClient: OkHttpClient? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val concurrencySemaphore = Semaphore(2)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val activeCalls = ConcurrentHashMap<Long, Call>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<Long>()
    private val gameplayPausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val isQueueDraining = AtomicBoolean(false)
    private val queueWakeup = Channel<Unit>(Channel.CONFLATED)

    private val client = (baseHttpClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    private val liveMetrics = MutableStateFlow<Map<Long, TransferProgress>>(emptyMap())

    private val _completedToastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val completedToastEvents: SharedFlow<String> = _completedToastEvents.asSharedFlow()

    private val _isBackgroundWorkerActive = MutableStateFlow(false)
    val isBackgroundWorkerActive: StateFlow<Boolean> = _isBackgroundWorkerActive.asStateFlow()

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
            downloadDao.requeueInterruptedDownloads()
            settingsFlow?.let { flow ->
                runCatching { cleanStaleTempPartFiles(flow.first()) }
            }
            if (downloadDao.getQueuedDownloads().isNotEmpty()) {
                workScheduler?.scheduleDownloadQueue(appendIfActive = false)
            }
        }
    }

    suspend fun pauseActiveDownloadsForGameplay() {
        val active = downloadDao.getPendingDownloads()
        for (item in active) {
            gameplayPausedIds += item.id
            pauseDownload(item.id)
        }
        if (active.isNotEmpty()) {
            diagnostics?.info(
                category = LogCategory.DOWNLOAD,
                tag = "GameplayThrottle",
                message = "Paused ${active.size} active download(s) during gameplay"
            )
        }
    }

    fun resumeGameplayPausedDownloads(
        authHeader: String?,
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ) {
        val toResume = gameplayPausedIds.toList()
        gameplayPausedIds.clear()
        toResume.forEach { id ->
            resumeDownload(id, authHeader, settings, platforms)
        }
    }

    suspend fun cleanStaleTempPartFiles(
        settings: AppSettings,
        maxAgeMs: Long = 24L * 60L * 60L * 1000L
    ): Int = withContext(Dispatchers.IO) {
        val activeItems = runCatching { downloadDao.observeAll().first() }.getOrDefault(emptyList())
        val protectedPartPaths = activeItems
            .filter { it.status in listOf(DownloadStatus.QUEUED.name, DownloadStatus.DOWNLOADING.name, DownloadStatus.PAUSED.name) }
            .mapNotNull { item ->
                item.destinationPath.takeIf { it.isNotBlank() && !it.startsWith("content://") }?.let { path ->
                    val part = File("$path.part")
                    runCatching { part.canonicalPath }.getOrDefault(part.absolutePath)
                }
            }
            .toSet()

        val roots = listOfNotNull(
            settings.romRootPath?.takeIf { it.isNotBlank() }?.let(::File),
            settings.secondaryRomRootPath?.takeIf { it.isNotBlank() }?.let(::File),
            File(context.getExternalFilesDir(null) ?: context.filesDir, "ROMs")
        ).distinctBy { it.absolutePath }

        val now = System.currentTimeMillis()
        var deleted = 0

        fun walkAndClean(dir: File, depth: Int) {
            if (depth > 3 || !dir.isDirectory || !dir.canRead()) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isDirectory) {
                    walkAndClean(child, depth + 1)
                } else if (child.isFile && child.name.endsWith(".part", ignoreCase = true)) {
                    val canonical = runCatching { child.canonicalPath }.getOrDefault(child.absolutePath)
                    if (canonical !in protectedPartPaths && (now - child.lastModified()) >= maxAgeMs) {
                        if (child.delete()) deleted++
                    }
                }
            }
        }

        roots.forEach { walkAndClean(it, 0) }
        if (deleted > 0) {
            diagnostics?.info(
                category = LogCategory.DOWNLOAD,
                tag = "StalePartClean",
                message = "Auto-cleaned $deleted stale incomplete .part file(s)"
            )
        }
        deleted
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
            if (existingActive.status == DownloadStatus.PAUSED.name) {
                resumeDownload(existingActive.id, authHeader, settings, platforms)
            }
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
        if (workScheduler != null) {
            queueWakeup.trySend(Unit)
            workScheduler.scheduleDownloadQueue(appendIfActive = !isQueueDraining.get())
        } else {
            startDirectDownloadJob(
                downloadId = downloadId,
                rom = rom,
                matchedPlatform = matchedPlatform,
                folderName = folderName,
                authHeader = authHeader,
                settings = settings
            )
        }
        return downloadId
    }

    fun pauseDownload(downloadId: Long) {
        pausedIds.add(downloadId)
        cancelledIds.remove(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            val live = liveMetrics.value[downloadId]
            clearMetrics(downloadId)
            val current = downloadDao.getById(downloadId) ?: return@launch
            if (current.status in listOf(DownloadStatus.QUEUED.name, DownloadStatus.DOWNLOADING.name)) {
                val partLen = current.destinationPath
                    .takeIf { it.isNotBlank() && !it.startsWith("content://") }
                    ?.let { runCatching { File("$it.part").takeIf { f -> f.isFile }?.length() }.getOrNull() }
                    ?: 0L
                val savedBytes = maxOf(partLen, live?.downloadedBytes ?: 0L, current.downloadedBytes)
                val totalBytes = maxOf(live?.totalBytes ?: 0L, current.totalBytes, savedBytes)
                downloadDao.updateProgress(downloadId, savedBytes, totalBytes, DownloadStatus.PAUSED.name)
                downloadDao.updateStatus(downloadId, DownloadStatus.PAUSED.name, null)
            }
            queueWakeup.trySend(Unit)
        }
    }

    fun resumeDownload(
        downloadId: Long,
        authHeader: String?,
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ) {
        pausedIds.remove(downloadId)
        cancelledIds.remove(downloadId)
        retryDownload(downloadId, authHeader, settings, platforms)
    }

    fun cancelDownload(downloadId: Long) {
        pausedIds.remove(downloadId)
        cancelledIds.add(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            clearMetrics(downloadId)
            val current = downloadDao.getById(downloadId)
            if (current != null && current.destinationPath.isNotBlank() && !current.destinationPath.startsWith("content://")) {
                runCatching { File("${current.destinationPath}.part").delete() }
            }
            if (current != null && current.status in listOf(
                    DownloadStatus.QUEUED.name,
                    DownloadStatus.DOWNLOADING.name,
                    DownloadStatus.PAUSED.name
                )
            ) {
                downloadDao.updateProgress(downloadId, 0L, current.totalBytes, DownloadStatus.CANCELLED.name)
                downloadDao.updateStatus(downloadId, DownloadStatus.CANCELLED.name, "Stopped by user")
            }
            queueWakeup.trySend(Unit)
        }
    }

    fun retryDownload(
        downloadId: Long,
        authHeader: String?,
        settings: AppSettings,
        platforms: List<PlatformEntity>
    ) {
        pausedIds.remove(downloadId)
        cancelledIds.remove(downloadId)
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

            val partLength = item.destinationPath
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { File("$it.part").takeIf { f -> f.isFile }?.length() }.getOrNull() }
                ?: 0L
            downloadDao.updateProgress(downloadId, partLength, item.totalBytes, DownloadStatus.QUEUED.name)
            downloadDao.updateStatus(downloadId, DownloadStatus.QUEUED.name, null)

            if (workScheduler != null) {
                queueWakeup.trySend(Unit)
                workScheduler.scheduleDownloadQueue(appendIfActive = !isQueueDraining.get())
            } else {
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
                startDirectDownloadJob(
                    downloadId = downloadId,
                    rom = syntheticRom,
                    matchedPlatform = matchedPlatform,
                    folderName = folderName,
                    authHeader = authHeader,
                    settings = settings
                )
            }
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

    fun deleteDownloadRecord(downloadId: Long, deleteLocalFile: Boolean = false) {
        pausedIds.remove(downloadId)
        cancelledIds.add(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            clearMetrics(downloadId)
            val existing = downloadDao.getById(downloadId)
            if (existing != null) {
                if (existing.destinationPath.isNotBlank() && !existing.destinationPath.startsWith("content://")) {
                    runCatching { File("${existing.destinationPath}.part").delete() }
                }
                if (deleteLocalFile && existing.status == DownloadStatus.COMPLETED.name) {
                    val linkedGame = existing.localGameId?.let { gameId ->
                        runCatching { gameDao.getGameById(gameId) }.getOrNull()
                    }
                    val targets = resolveCompletedRomDeleteTargets(
                        destinationPath = existing.destinationPath,
                        linkedRomPath = linkedGame?.romPath,
                        linkedRomUri = linkedGame?.romUri
                    )
                    targets.posixPaths.forEach { path ->
                        runCatching {
                            val completedFile = File(path)
                            if (completedFile.exists() && completedFile.isFile) {
                                completedFile.delete()
                            }
                        }
                    }
                    targets.safUris.forEach { uriStr ->
                        runCatching {
                            DocumentFile.fromSingleUri(context, Uri.parse(uriStr))?.delete()
                        }
                    }
                    existing.localGameId?.let { gameId ->
                        runCatching { gameDao.deleteByIds(listOf(gameId)) }
                    }
                }
            }
            downloadDao.deleteById(downloadId)
            queueWakeup.trySend(Unit)
        }
    }

    suspend fun drainPendingQueue(
        authHeaderProvider: suspend (AppSettings) -> String?,
        authRefreshProvider: suspend () -> String?,
        onForegroundUpdate: suspend (activeCount: Int, summary: String, percent: Int) -> Unit
    ) {
        if (!isQueueDraining.compareAndSet(false, true)) return
        _isBackgroundWorkerActive.value = true

        try {
            downloadDao.requeueInterruptedDownloads()
            var lastNotifyMs = 0L

            coroutineScope {
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val queued = downloadDao.getQueuedDownloads()

                    if (queued.isNotEmpty()) {
                        val settings = settingsFlow?.first() ?: AppSettings()
                        val platforms = platformDao.getAllPlatforms()
                        val authHeader = authHeaderProvider(settings)

                        for (item in queued) {
                            if (activeJobs.containsKey(item.id)) continue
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
                            val job = launch(Dispatchers.IO) {
                                executeSingleDownload(
                                    downloadId = item.id,
                                    rom = syntheticRom,
                                    matchedPlatform = matchedPlatform,
                                    folderName = folderName,
                                    initialAuthHeader = authHeader,
                                    authRefreshProvider = authRefreshProvider,
                                    settings = settings
                                )
                            }
                            activeJobs[item.id] = job
                        }
                    }

                    val pending = downloadDao.getPendingDownloads()
                    if (activeJobs.isEmpty() && pending.none { it.status == DownloadStatus.QUEUED.name }) {
                        break
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastNotifyMs >= 900L && pending.isNotEmpty()) {
                        lastNotifyMs = now
                        val metrics = liveMetrics.value
                        var totalBytes = 0L
                        var downloadedBytes = 0L
                        pending.forEach { entry ->
                            val live = metrics[entry.id]
                            val dl = live?.downloadedBytes ?: entry.downloadedBytes
                            val tot = (live?.totalBytes ?: entry.totalBytes).coerceAtLeast(dl)
                            downloadedBytes += dl
                            totalBytes += tot
                        }
                        val pct = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else -1
                        val firstTitle = pending.firstOrNull { it.status == DownloadStatus.DOWNLOADING.name }?.title
                            ?: pending.first().title
                        val summary = if (pending.size > 1) {
                            "$firstTitle (+${pending.size - 1} queued)"
                        } else {
                            firstTitle
                        }
                        onForegroundUpdate(pending.size, summary, pct)
                    }

                    withTimeoutOrNull(750L) {
                        queueWakeup.receive()
                    }
                }
            }
        } finally {
            isQueueDraining.set(false)
            _isBackgroundWorkerActive.value = false
        }
    }

    private fun startDirectDownloadJob(
        downloadId: Long,
        rom: RommRom,
        matchedPlatform: PlatformEntity?,
        folderName: String,
        authHeader: String?,
        settings: AppSettings
    ) {
        val job = scope.launch {
            executeSingleDownload(
                downloadId = downloadId,
                rom = rom,
                matchedPlatform = matchedPlatform,
                folderName = folderName,
                initialAuthHeader = authHeader,
                authRefreshProvider = null,
                settings = settings
            )
        }
        activeJobs[downloadId] = job
    }

    private suspend fun executeSingleDownload(
        downloadId: Long,
        rom: RommRom,
        matchedPlatform: PlatformEntity?,
        folderName: String,
        initialAuthHeader: String?,
        authRefreshProvider: (suspend () -> String?)?,
        settings: AppSettings
    ) {
        concurrencySemaphore.withPermit {
            var lastTrackedDownloaded = 0L
            var lastTrackedTotal = 0L

            try {
                val entity = downloadDao.getById(downloadId) ?: return@withPermit
                if (entity.status == DownloadStatus.CANCELLED.name ||
                    entity.status == DownloadStatus.PAUSED.name ||
                    downloadId in pausedIds ||
                    downloadId in cancelledIds
                ) return@withPermit

                downloadDao.updateStatus(downloadId, DownloadStatus.DOWNLOADING.name, null)

                var prelimTarget = resolveWritableTarget(
                    matchedPlatform = matchedPlatform,
                    folderName = folderName,
                    fileName = entity.fileName,
                    settings = settings
                )
                var existingPartBytes = if (prelimTarget is DownloadTarget.PosixFile) {
                    val parent = prelimTarget.file.parentFile
                    parent?.mkdirs()
                    val existingPart = File(parent, "${prelimTarget.file.name}.part")
                    if (existingPart.isFile) existingPart.length() else 0L
                } else {
                    0L
                }

                if (prelimTarget is DownloadTarget.PosixFile && entity.totalBytes > 0L) {
                    val remainingNeeded = (entity.totalBytes - existingPartBytes).coerceAtLeast(0L)
                    val usableBytes = prelimTarget.file.parentFile?.usableSpace ?: 0L
                    if (usableBytes > 0L && !DownloadResumePolicy.hasSufficientDiskSpace(usableBytes, remainingNeeded)) {
                        val fallbackTarget = resolveAlternateRomRootTargetIfSufficient(
                            folderName = folderName,
                            fileName = entity.fileName,
                            requiredBytes = entity.totalBytes,
                            settings = settings
                        )
                        if (fallbackTarget != null) {
                            prelimTarget = fallbackTarget
                            val fbParent = fallbackTarget.file.parentFile
                            fbParent?.mkdirs()
                            val fbPart = File(fbParent, "${fallbackTarget.file.name}.part")
                            existingPartBytes = if (fbPart.isFile) fbPart.length() else 0L
                            diagnostics?.info(
                                category = LogCategory.DOWNLOAD,
                                tag = "RomDownloadFallback",
                                message = "Primary ROM folder low on space; routed '${entity.title}' to alternate ROM folder"
                            )
                        } else {
                            val neededMib = (remainingNeeded / (1024L * 1024L)).coerceAtLeast(1L)
                            val availMib = usableBytes / (1024L * 1024L)
                            error("Insufficient storage space (need ~${neededMib} MiB + 64 MiB buffer, ${availMib} MiB available)")
                        }
                    }
                }

                var activeAuthHeader = initialAuthHeader
                var requestedOffset = existingPartBytes

                fun openResponse(offset: Long, auth: String?): Response {
                    if (downloadId in pausedIds || downloadId in cancelledIds) {
                        throw CancellationException("Download paused or cancelled before request")
                    }
                    val reqBuilder = Request.Builder().url(entity.downloadUrl).get()
                    if (!auth.isNullOrBlank()) {
                        reqBuilder.header("Authorization", auth)
                    }
                    if (offset > 0L) {
                        reqBuilder.header("Range", "bytes=$offset-")
                    }
                    val call = client.newCall(reqBuilder.build())
                    activeCalls[downloadId] = call
                    if (downloadId in pausedIds || downloadId in cancelledIds) {
                        activeCalls.remove(downloadId, call)
                        call.cancel()
                        throw CancellationException("Download paused or cancelled")
                    }
                    return call.execute()
                }

                var response = openResponse(requestedOffset, activeAuthHeader)
                if (response.code == 401 && authRefreshProvider != null) {
                    response.close()
                    val refreshed = authRefreshProvider()
                    if (!refreshed.isNullOrBlank()) {
                        activeAuthHeader = refreshed
                        response = openResponse(requestedOffset, activeAuthHeader)
                    } else {
                        error("HTTP 401: Unauthorized (RomM session expired)")
                    }
                }

                if (response.code == 416 && prelimTarget is DownloadTarget.PosixFile && requestedOffset > 0L) {
                    response.close()
                    File(prelimTarget.file.parentFile, "${prelimTarget.file.name}.part").delete()
                    requestedOffset = 0L
                    response = openResponse(0L, activeAuthHeader)
                }

                response.use { resp ->
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}: ${resp.message}")
                    }
                    val body = resp.body ?: error("Empty download response")
                    val contentDispositionName = parseFileNameFromHeader(resp.header("Content-Disposition"))
                    val finalFileName = sanitizeFileName(contentDispositionName ?: entity.fileName)
                    val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: body.contentLength()
                    val decision = DownloadResumePolicy.decideResponseHandling(
                        httpCode = resp.code,
                        requestedOffset = requestedOffset,
                        contentRangeHeader = resp.header("Content-Range"),
                        contentLength = contentLength,
                        fallbackTotalBytes = entity.totalBytes
                    )
                    val totalBytes = decision.resolvedTotalBytes

                    val target = if (finalFileName == entity.fileName) {
                        prelimTarget
                    } else {
                        resolveWritableTarget(
                            matchedPlatform = matchedPlatform,
                            folderName = folderName,
                            fileName = finalFileName,
                            settings = settings
                        )
                    }

                    val appendMode = target is DownloadTarget.PosixFile &&
                        decision.mode == ResumeResponseMode.RESUME_APPEND &&
                        finalFileName == entity.fileName
                    val initialOffset = if (appendMode) decision.initialOffsetBytes else 0L
                    if (appendMode && initialOffset > 0L) {
                        diagnostics?.info(
                            category = LogCategory.DOWNLOAD,
                            tag = "RomDownloadResume",
                            message = "Resuming '${entity.title}' from $initialOffset bytes"
                        )
                    }

                    var downloaded = initialOffset
                    lastTrackedDownloaded = downloaded
                    lastTrackedTotal = totalBytes
                    val startTimeMs = System.currentTimeMillis()
                    var lastUiUpdateMs = startTimeMs
                    var lastUiDownloaded = initialOffset
                    var lastDbUpdateMs = startTimeMs
                    var emittedFirstMetric = false
                    val buffer = ByteArray(64 * 1024)

                    when (target) {
                        is DownloadTarget.PosixFile -> {
                            val finalFile = target.file
                            finalFile.parentFile?.mkdirs()
                            val partFile = File(finalFile.parentFile, "${finalFile.name}.part")
                            if (!appendMode && partFile.exists()) {
                                partFile.delete()
                            }

                            body.byteStream().use { input ->
                                FileOutputStream(partFile, appendMode).use { output ->
                                    while (true) {
                                        currentCoroutineContext().ensureActive()
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        output.write(buffer, 0, read)
                                        downloaded += read
                                        lastTrackedDownloaded = downloaded

                                        val now = System.currentTimeMillis()
                                        if (!emittedFirstMetric || now - lastUiUpdateMs >= 250L) {
                                            updateLiveMetric(
                                                downloadId = downloadId,
                                                initialOffsetBytes = initialOffset,
                                                downloaded = downloaded,
                                                totalBytes = totalBytes,
                                                startTimeMs = startTimeMs,
                                                nowMs = now,
                                                windowDeltaBytes = downloaded - lastUiDownloaded,
                                                windowDeltaMs = now - lastUiUpdateMs
                                            )
                                            lastUiUpdateMs = now
                                            lastUiDownloaded = downloaded
                                            emittedFirstMetric = true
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
                                        currentCoroutineContext().ensureActive()
                                        val read = input.read(buffer)
                                        if (read < 0) break
                                        output.write(buffer, 0, read)
                                        downloaded += read
                                        lastTrackedDownloaded = downloaded

                                        val now = System.currentTimeMillis()
                                        if (!emittedFirstMetric || now - lastUiUpdateMs >= 250L) {
                                            updateLiveMetric(
                                                downloadId = downloadId,
                                                initialOffsetBytes = 0L,
                                                downloaded = downloaded,
                                                totalBytes = totalBytes,
                                                startTimeMs = startTimeMs,
                                                nowMs = now,
                                                windowDeltaBytes = downloaded - lastUiDownloaded,
                                                windowDeltaMs = now - lastUiUpdateMs
                                            )
                                            lastUiUpdateMs = now
                                            lastUiDownloaded = downloaded
                                            emittedFirstMetric = true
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

                    var effectiveTarget: DownloadTarget = if (finalFileName == entity.fileName) {
                        target
                    } else {
                        target
                    }
                    var indexedFileName = finalFileName
                    val effectivePlatformId = matchedPlatform?.id ?: entity.platformId

                    // Post-download auto-unpack for zipped disc-console ROMs (PS1, PS2, GameCube, Saturn, Dreamcast, etc.)
                    if (target is DownloadTarget.PosixFile &&
                        finalFileName.endsWith(".zip", ignoreCase = true) &&
                        RomStorageAndArchiveManager.isDiscZipAutoUnpackPlatform(effectivePlatformId)
                    ) {
                        val destDir = target.file.parentFile
                        if (destDir != null) {
                            val unpackedPrimary = runCatching {
                                RomStorageAndArchiveManager.unpackPlayableZipToDirectory(
                                    zipFile = target.file,
                                    destDir = destDir,
                                    platform = matchedPlatform,
                                    deleteZipAfterUnpack = true
                                )
                            }.getOrNull()
                            if (unpackedPrimary != null && unpackedPrimary.isFile) {
                                effectiveTarget = DownloadTarget.PosixFile(unpackedPrimary)
                                indexedFileName = unpackedPrimary.name
                                diagnostics?.info(
                                    category = LogCategory.DOWNLOAD,
                                    tag = "RomDownloadUnpack",
                                    message = "Auto-unpacked disc archive '$finalFileName' -> '${unpackedPrimary.name}'"
                                )
                            }
                        }
                    }

                    val finalSize = when (effectiveTarget) {
                        is DownloadTarget.PosixFile -> effectiveTarget.file.length().takeIf { it > 0L } ?: totalBytes.coerceAtLeast(downloaded)
                        is DownloadTarget.SafDocument -> totalBytes.coerceAtLeast(downloaded)
                    }
                    val destString = when (effectiveTarget) {
                        is DownloadTarget.PosixFile -> effectiveTarget.file.absolutePath
                        is DownloadTarget.SafDocument -> effectiveTarget.posixPathHint ?: effectiveTarget.uri.toString()
                    }

                    val localGameId = indexDownloadedGame(
                        rom = rom,
                        matchedPlatform = matchedPlatform,
                        platformId = entity.platformId,
                        fileName = indexedFileName,
                        target = effectiveTarget,
                        authHeader = activeAuthHeader,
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
                    _completedToastEvents.tryEmit("Downloaded ${entity.title}")
                    diagnostics?.info(
                        category = LogCategory.DOWNLOAD,
                        tag = "RomDownload",
                        message = "Completed download '${entity.title}' ($indexedFileName)",
                        details = "bytes=$finalSize, dest=$destString"
                    )
                }
            } catch (ce: CancellationException) {
                withContext(NonCancellable) {
                    commitCancelledOrPausedState(
                        downloadId = downloadId,
                        lastTrackedDownloaded = lastTrackedDownloaded,
                        lastTrackedTotal = lastTrackedTotal
                    )
                }
                throw ce
            } catch (t: Throwable) {
                if (downloadId in pausedIds || downloadId in cancelledIds) {
                    withContext(NonCancellable) {
                        commitCancelledOrPausedState(
                            downloadId = downloadId,
                            lastTrackedDownloaded = lastTrackedDownloaded,
                            lastTrackedTotal = lastTrackedTotal
                        )
                    }
                    return@withPermit
                }
                val errMsg = t.localizedMessage ?: t.javaClass.simpleName
                diagnostics?.error(
                    category = LogCategory.DOWNLOAD,
                    tag = "RomDownload",
                    message = "Download failed (#$downloadId): $errMsg"
                )
                clearMetrics(downloadId)
                val current = downloadDao.getById(downloadId)
                val savedBytes = current?.destinationPath
                    ?.takeIf { it.isNotBlank() && !it.startsWith("content://") }
                    ?.let { runCatching { File("$it.part").takeIf { f -> f.isFile }?.length() }.getOrNull() }
                    ?: lastTrackedDownloaded
                downloadDao.updateProgress(
                    downloadId,
                    savedBytes,
                    lastTrackedTotal.coerceAtLeast(savedBytes),
                    DownloadStatus.FAILED.name
                )
                downloadDao.updateStatus(
                    downloadId,
                    DownloadStatus.FAILED.name,
                    errMsg
                )
            } finally {
                activeCalls.remove(downloadId)
                activeJobs.remove(downloadId)
                queueWakeup.trySend(Unit)
            }
        }
    }

    private suspend fun commitCancelledOrPausedState(
        downloadId: Long,
        lastTrackedDownloaded: Long,
        lastTrackedTotal: Long
    ) {
        clearMetrics(downloadId)
        val wasPaused = pausedIds.remove(downloadId)
        val wasCancelled = cancelledIds.remove(downloadId)
        val current = downloadDao.getById(downloadId) ?: return
        val partBytes = current.destinationPath
            .takeIf { it.isNotBlank() && !it.startsWith("content://") }
            ?.let { runCatching { File("$it.part").takeIf { f -> f.isFile }?.length() }.getOrNull() }
            ?: 0L
        val savedBytes = maxOf(partBytes, lastTrackedDownloaded, current.downloadedBytes)
        val savedTotal = maxOf(lastTrackedTotal, current.totalBytes, savedBytes)
        when {
            wasPaused || current.status == DownloadStatus.PAUSED.name -> {
                downloadDao.updateProgress(downloadId, savedBytes, savedTotal, DownloadStatus.PAUSED.name)
            }
            wasCancelled || current.status == DownloadStatus.CANCELLED.name -> Unit
            current.status == DownloadStatus.DOWNLOADING.name -> {
                downloadDao.updateProgress(downloadId, savedBytes, savedTotal, DownloadStatus.QUEUED.name)
            }
        }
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
        val posixFile = (target as? DownloadTarget.PosixFile)?.file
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
            genre = rom.genres.takeIf { it.isNotEmpty() }?.joinToString(" / "),
            fileSizeBytes = posixFile?.length() ?: 0L,
            fileLastModifiedMs = posixFile?.lastModified() ?: 0L
        )
        val gameId = gameDao.upsertScannedGame(candidate)

        if (!rom.coverUrl.isNullOrBlank()) {
            val esdeFolder = platform?.primaryEsdeFolder() ?: effectivePlatformId
            val localCover = metadataScraperManager.downloadAndSaveArtwork(
                url = rom.coverUrl,
                platformId = esdeFolder,
                mediaBucket = "covers",
                romStem = parsed.rawStem.ifBlank { cleanTitle },
                gameId = gameId,
                fallbackKind = "romm_cover",
                settings = settings,
                authHeader = authHeader
            )
            if (localCover != null) {
                gameDao.updateArtworkPaths(gameId = gameId, coverPath = localCover)
            }
        }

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

    private fun resolvePreviewDestinationPath(
        matchedPlatform: PlatformEntity?,
        folderName: String,
        fileName: String,
        settings: AppSettings
    ): String {
        matchedPlatform?.customFolderPath?.takeIf { it.isNotBlank() }?.let { custom ->
            return File(custom, fileName).absolutePath
        }
        val (targetRootPath, _) = resolveRommDownloadRoot(settings)
        targetRootPath?.takeIf { it.isNotBlank() }?.let { root ->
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
        matchedPlatform?.customFolderPath?.takeIf { it.isNotBlank() }?.let { customPath ->
            val dir = File(customPath)
            if (ensurePosixDirWritable(dir)) {
                return DownloadTarget.PosixFile(File(dir, fileName))
            }
        }

        val (targetRootPath, targetRootTreeUri) = resolveRommDownloadRoot(settings)
        targetRootPath?.takeIf { it.isNotBlank() }?.let { rootPath ->
            val dir = File(rootPath, folderName)
            if (ensurePosixDirWritable(dir)) {
                return DownloadTarget.PosixFile(File(dir, fileName))
            }
        }

        matchedPlatform?.customTreeUri?.takeIf { it.isNotBlank() }?.let { treeUriStr ->
            createSafFile(Uri.parse(treeUriStr), null, fileName)?.let { return it }
        }

        targetRootTreeUri?.takeIf { it.isNotBlank() }?.let { treeUriStr ->
            createSafFile(Uri.parse(treeUriStr), folderName, fileName)?.let { return it }
        }

        val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "ROMs/$folderName")
        fallbackDir.mkdirs()
        return DownloadTarget.PosixFile(File(fallbackDir, fileName))
    }

    private fun resolveAlternateRomRootTargetIfSufficient(
        folderName: String,
        fileName: String,
        requiredBytes: Long,
        settings: AppSettings
    ): DownloadTarget.PosixFile? {
        val altRootPath = if (settings.effectiveRommDownloadSlot == 2) {
            settings.romRootPath
        } else {
            settings.secondaryRomRootPath
        }?.takeIf { it.isNotBlank() } ?: return null
        val dir = File(altRootPath, folderName)
        if (!ensurePosixDirWritable(dir)) return null
        val partFile = File(dir, "$fileName.part")
        val existingPart = if (partFile.isFile) partFile.length() else 0L
        val needed = (requiredBytes - existingPart).coerceAtLeast(0L)
        if (!DownloadResumePolicy.hasSufficientDiskSpace(dir.usableSpace, needed)) return null
        return DownloadTarget.PosixFile(File(dir, fileName))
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
        initialOffsetBytes: Long,
        downloaded: Long,
        totalBytes: Long,
        startTimeMs: Long,
        nowMs: Long,
        windowDeltaBytes: Long = 0L,
        windowDeltaMs: Long = 0L
    ) {
        val effectiveTotal = totalBytes.coerceAtLeast(downloaded)
        val (sessionBps, sessionEta) = DownloadResumePolicy.computeSessionRateAndEta(
            transferredThisSession = downloaded - initialOffsetBytes,
            currentTotalDownloaded = downloaded,
            totalBytes = effectiveTotal,
            elapsedMs = nowMs - startTimeMs
        )
        val prevBps = liveMetrics.value[downloadId]?.bytesPerSecond ?: 0L
        val instantBps = if (windowDeltaBytes > 0L && windowDeltaMs >= 100L) {
            ((windowDeltaBytes.toDouble() / (windowDeltaMs.toDouble() / 1000.0))).toLong().coerceAtLeast(1L)
        } else {
            sessionBps
        }
        val blendedBps = when {
            prevBps > 0L && instantBps > 0L -> ((prevBps * 0.45) + (instantBps * 0.55)).toLong().coerceAtLeast(1L)
            instantBps > 0L -> instantBps
            else -> sessionBps
        }
        val remaining = (effectiveTotal - downloaded).coerceAtLeast(0L)
        val effectiveEta = if (effectiveTotal > 0L && blendedBps > 0L) remaining / blendedBps else sessionEta
        liveMetrics.value = liveMetrics.value + (
            downloadId to TransferProgress(
                downloadedBytes = downloaded,
                totalBytes = effectiveTotal,
                bytesPerSecond = blendedBps,
                etaSeconds = effectiveEta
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

fun resolveRommDownloadRoot(settings: AppSettings): Pair<String?, String?> {
    return if (settings.effectiveRommDownloadSlot == 2) {
        settings.secondaryRomRootPath to settings.secondaryRomRootTreeUri
    } else {
        settings.romRootPath to settings.romRootTreeUri
    }
}

internal data class CompletedRomDeleteTargets(
    val posixPaths: Set<String>,
    val safUris: Set<String>
)

internal fun resolveCompletedRomDeleteTargets(
    destinationPath: String,
    linkedRomPath: String?,
    linkedRomUri: String?
): CompletedRomDeleteTargets {
    val posix = LinkedHashSet<String>()
    val saf = LinkedHashSet<String>()
    listOfNotNull(
        destinationPath.trim().takeIf { it.isNotEmpty() },
        linkedRomPath?.trim()?.takeIf { it.isNotEmpty() },
        linkedRomUri?.trim()?.takeIf { it.isNotEmpty() }
    ).forEach { candidate ->
        if (candidate.startsWith("content://", ignoreCase = true)) {
            saf.add(candidate)
        } else {
            posix.add(candidate)
        }
    }
    return CompletedRomDeleteTargets(posixPaths = posix, safUris = saf)
}


