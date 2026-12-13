package com.infinityfe.app.scanner

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.diagnostics.DiagnosticsLogStore
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.display.UserInteractionThrottle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class ScanProgress(
    val isScanning: Boolean = false,
    val currentPlatform: String = "",
    val scannedFiles: Int = 0,
    val addedOrUpdatedGames: Int = 0,
    val scannedPlatforms: Int = 0,
    val totalPlatforms: Int = 0,
    val skippedUnchangedGames: Int = 0,
    val prunedGames: Int = 0,
    val isIncremental: Boolean = true,
    val lastMessage: String? = null
)

class RomScanner(
    private val context: Context,
    private val platformDao: PlatformDao,
    private val gameDao: GameDao,
    private val diagnostics: DiagnosticsLogStore? = null
) {
    private val _progress = MutableStateFlow(ScanProgress())
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    @Volatile
    private var activeScanJob: Job? = null

    fun cancelScan() {
        val job = activeScanJob
        activeScanJob = null
        job?.cancel()
        if (_progress.value.isScanning) {
            _progress.value = _progress.value.copy(
                isScanning = false,
                currentPlatform = "",
                lastMessage = "Scan cancelled"
            )
            diagnostics?.info(LogCategory.SCAN, "RomScan", "ROM library scan cancelled by user")
        }
    }

    suspend fun scanLibrary(
        romRootPath: String?,
        romRootTreeUri: String?,
        autoImportLocalMedia: Boolean,
        mediaRootPath: String? = null,
        mediaRootTreeUri: String? = null,
        forceFullRescan: Boolean = false,
        targetPlatformId: String? = null,
        secondaryRomRootPath: String? = null,
        secondaryRomRootTreeUri: String? = null
    ): ScanProgress = withContext(Dispatchers.IO) {
        if (_progress.value.isScanning) {
            return@withContext _progress.value
        }

        val currentJob = currentCoroutineContext()[Job]
        activeScanJob = currentJob

        val allPlatforms = platformDao.getAllPlatforms()
        val targetPlatforms = if (targetPlatformId != null) {
            allPlatforms.filter { it.id == targetPlatformId }
        } else {
            allPlatforms
        }
        val aliasToPlatform = HashMap<String, PlatformEntity>()
        targetPlatforms.forEach { platform ->
            platform.folderAliases().forEach { alias ->
                aliasToPlatform[alias] = platform
            }
            aliasToPlatform[platform.id.lowercase()] = platform
        }

        _progress.value = ScanProgress(
            isScanning = true,
            currentPlatform = "Preparing...",
            isIncremental = !forceFullRescan
        )

        var totalFiles = 0
        var totalUpserted = 0
        var skippedUnchanged = 0
        var scannedPlatformCount = 0
        val scannedPlatformIds = HashSet<String>()
        val activeKeysByPlatform = HashMap<String, MutableList<String>>()
        val primaryFileNamesByPlatform = HashMap<String, HashSet<String>>()
        val existingCache = HashMap<String, Pair<List<GameEntity>, Map<String, GameEntity>>>()

        suspend fun existingFor(platformId: String): Pair<List<GameEntity>, Map<String, GameEntity>> {
            return existingCache.getOrPut(platformId) {
                val list = gameDao.getGamesByPlatform(platformId)
                list to list.associateBy { it.uniqueKey }
            }
        }

        fun recordKey(platformId: String, key: String) {
            activeKeysByPlatform.getOrPut(platformId) { mutableListOf() }.add(key)
        }

        try {
            val resolvedRootPath = romRootPath?.takeIf { it.isNotBlank() }
                ?: romRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
            val rootFile = resolvedRootPath?.let { File(it) }
                ?.takeIf { it.isDirectory && it.canRead() && it.listFiles() != null }

            val rootDoc = if (rootFile == null && !romRootTreeUri.isNullOrBlank()) {
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(romRootTreeUri)) }
                    .getOrNull()
                    ?.takeIf { it.isDirectory && it.canRead() }
            } else null

            val resolvedSecondaryRootPath = secondaryRomRootPath?.takeIf { it.isNotBlank() }
                ?: secondaryRomRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
            val secondaryRootFile = resolvedSecondaryRootPath?.let { File(it) }
                ?.takeIf { it.isDirectory && it.canRead() && it.listFiles() != null }
            val secondaryRootDoc = if (secondaryRootFile == null && !secondaryRomRootTreeUri.isNullOrBlank()) {
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(secondaryRomRootTreeUri)) }
                    .getOrNull()
                    ?.takeIf { it.isDirectory && it.canRead() }
            } else null

            val resolvedMediaPath = mediaRootPath?.takeIf { it.isNotBlank() }
                ?: mediaRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
            val mediaRootFile = resolvedMediaPath?.let { File(it) }?.takeIf { it.isDirectory && it.canRead() }
            val mediaRootDoc = if (mediaRootFile == null && !mediaRootTreeUri.isNullOrBlank()) {
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(mediaRootTreeUri)) }.getOrNull()
                    ?.takeIf { it.isDirectory }
            } else null

            val customPosixDirs = LinkedHashMap<String, File>()
            val customSafDocs = LinkedHashMap<String, DocumentFile>()
            for (platform in targetPlatforms) {
                val customPath = platform.customFolderPath?.takeIf { it.isNotBlank() }
                    ?: platform.customTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
                val customDir = customPath?.let { File(it) }
                    ?.takeIf { it.isDirectory && it.canRead() && it.listFiles() != null }
                if (customDir != null) {
                    customPosixDirs[platform.id] = customDir
                } else if (!platform.customTreeUri.isNullOrBlank()) {
                    val customDoc = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(platform.customTreeUri)) }
                        .getOrNull()
                        ?.takeIf { it.isDirectory && it.canRead() }
                    if (customDoc != null) {
                        customSafDocs[platform.id] = customDoc
                    }
                }
            }

            val rootConfigured = !romRootPath.isNullOrBlank() || !romRootTreeUri.isNullOrBlank()
            val secondaryConfigured = !secondaryRomRootPath.isNullOrBlank() || !secondaryRomRootTreeUri.isNullOrBlank()
            val primaryUnavailable = rootConfigured && rootFile == null && rootDoc == null
            val secondaryUnavailable = secondaryConfigured && secondaryRootFile == null && secondaryRootDoc == null

            if ((rootConfigured || secondaryConfigured) &&
                targetPlatformId == null &&
                rootFile == null &&
                rootDoc == null &&
                secondaryRootFile == null &&
                secondaryRootDoc == null &&
                customPosixDirs.isEmpty() &&
                customSafDocs.isEmpty()
            ) {
                val warnMsg = "ROM folder unavailable — check SD card mount or re-grant access in Settings"
                diagnostics?.warn(LogCategory.SCAN, "RomScan", warnMsg)
                val aborted = ScanProgress(
                    isScanning = false,
                    currentPlatform = "",
                    isIncremental = !forceFullRescan,
                    lastMessage = warnMsg
                )
                _progress.value = aborted
                return@withContext aborted
            }

            val rootPosixMatched = rootFile?.listFiles()
                ?.filter { it.isDirectory && !RomFileParser.isIgnoredDirectory(it.name) && it.canRead() }
                ?.mapNotNull { subDir ->
                    val platform = aliasToPlatform[subDir.name.lowercase()] ?: return@mapNotNull null
                    platform to subDir
                }
                .orEmpty()

            val rootSafMatched = rootDoc?.listFiles()
                ?.filter { it.isDirectory }
                ?.mapNotNull { subDoc ->
                    val dirName = subDoc.name ?: return@mapNotNull null
                    if (RomFileParser.isIgnoredDirectory(dirName)) return@mapNotNull null
                    val platform = aliasToPlatform[dirName.lowercase()] ?: return@mapNotNull null
                    platform to subDoc
                }
                .orEmpty()

            val secondaryPosixMatched = secondaryRootFile?.listFiles()
                ?.filter { it.isDirectory && !RomFileParser.isIgnoredDirectory(it.name) && it.canRead() }
                ?.mapNotNull { subDir ->
                    val platform = aliasToPlatform[subDir.name.lowercase()] ?: return@mapNotNull null
                    platform to subDir
                }
                .orEmpty()

            val secondarySafMatched = secondaryRootDoc?.listFiles()
                ?.filter { it.isDirectory }
                ?.mapNotNull { subDoc ->
                    val dirName = subDoc.name ?: return@mapNotNull null
                    if (RomFileParser.isIgnoredDirectory(dirName)) return@mapNotNull null
                    val platform = aliasToPlatform[dirName.lowercase()] ?: return@mapNotNull null
                    platform to subDoc
                }
                .orEmpty()

            val estimatedTotalPlatforms = (
                rootPosixMatched.size +
                    rootSafMatched.size +
                    secondaryPosixMatched.size +
                    secondarySafMatched.size +
                    customPosixDirs.size +
                    customSafDocs.size
                ).coerceAtLeast(1)

            suspend fun processPlatformEntries(
                platform: PlatformEntity,
                playable: List<ScannedFileEntry>,
                romDir: File?,
                romRootDir: File?,
                posixMediaIndex: LocalMediaImporter.PosixMediaIndex?,
                safMediaIndex: SafMediaIndex?,
                gamelist: Map<String, GamelistEntry>
            ) {
                val (_, existingByKey) = existingFor(platform.id)
                val pendingUpserts = ArrayList<GameEntity>(100)
                val seenKeysInBatch = HashSet<String>()

                for (entry in playable) {
                    currentCoroutineContext().ensureActive()
                    val canonicalPath = entry.fullPath?.let { path ->
                        runCatching { File(path).canonicalPath }.getOrNull() ?: path
                    } ?: entry.uriString ?: entry.name
                    val uniqueKey = "${platform.id}:$canonicalPath"
                    if (!seenKeysInBatch.add(uniqueKey)) {
                        continue
                    }
                    totalFiles++
                    recordKey(platform.id, uniqueKey)

                    val existing = existingByKey[uniqueKey]
                    val existingCoverPresent = existing?.coverArtPath?.let { path ->
                        path.startsWith("content://") || File(path).isFile
                    } ?: false

                    if (existing != null && IncrementalScanPlanner.isGameUnchanged(
                            existing = existing,
                            entry = entry,
                            forceFullRescan = forceFullRescan,
                            autoImportLocalMedia = autoImportLocalMedia,
                            existingCoverStillPresent = existingCoverPresent
                        )
                    ) {
                        skippedUnchanged++
                    } else {
                        pendingUpserts += buildGameEntity(
                            platform = platform,
                            entry = entry,
                            uniqueKey = uniqueKey,
                            posixMediaIndex = posixMediaIndex,
                            safMediaIndex = safMediaIndex,
                            gamelist = gamelist
                        )
                        totalUpserted++
                        if (pendingUpserts.size >= 100) {
                            currentCoroutineContext().ensureActive()
                            gameDao.upsertScannedGamesBatch(pendingUpserts)
                            pendingUpserts.clear()
                        }
                    }

                    if (totalFiles % 25 == 0) {
                        _progress.value = _progress.value.copy(
                            scannedFiles = totalFiles,
                            addedOrUpdatedGames = totalUpserted,
                            skippedUnchangedGames = skippedUnchanged
                        )
                    }
                    if (totalFiles % 50 == 0) {
                        UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                    }
                }

                if (pendingUpserts.isNotEmpty()) {
                    currentCoroutineContext().ensureActive()
                    gameDao.upsertScannedGamesBatch(pendingUpserts)
                    pendingUpserts.clear()
                }
            }

            // 1. Scan POSIX ROM root platform subfolders
            for ((platform, subDir) in rootPosixMatched) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                val entries = collectFilesRecursivelyIfReadable(subDir) ?: continue
                scannedPlatformIds += platform.id
                scannedPlatformCount++
                _progress.value = _progress.value.copy(
                    currentPlatform = platform.displayName,
                    scannedPlatforms = scannedPlatformCount,
                    totalPlatforms = estimatedTotalPlatforms,
                    scannedFiles = totalFiles,
                    addedOrUpdatedGames = totalUpserted,
                    skippedUnchangedGames = skippedUnchanged
                )
                val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                val primaryNames = primaryFileNamesByPlatform.getOrPut(platform.id) { HashSet() }
                playable.forEach { primaryNames += it.name.lowercase() }
                val gamelist = if (autoImportLocalMedia) {
                    loadGamelistForDirectory(subDir, rootFile, mediaRootFile, platform)
                } else {
                    emptyMap()
                }
                val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                val posixMediaIndex = if (autoImportLocalMedia) {
                    LocalMediaImporter.buildPosixMediaIndex(subDir, rootFile, aliases, mediaRootFile)
                } else null
                val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                    buildSafMediaIndex(mediaRootDoc, platform)
                } else null

                processPlatformEntries(
                    platform = platform,
                    playable = playable,
                    romDir = subDir,
                    romRootDir = rootFile,
                    posixMediaIndex = posixMediaIndex,
                    safMediaIndex = safMediaIndex,
                    gamelist = gamelist
                )
            }

            // 2. Scan SAF ROM root platform subfolders (when POSIX root wasn't readable)
            for ((platform, subDoc) in rootSafMatched) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                if (!subDoc.canRead()) continue
                scannedPlatformIds += platform.id
                scannedPlatformCount++
                _progress.value = _progress.value.copy(
                    currentPlatform = platform.displayName,
                    scannedPlatforms = scannedPlatformCount,
                    totalPlatforms = estimatedTotalPlatforms,
                    scannedFiles = totalFiles,
                    addedOrUpdatedGames = totalUpserted,
                    skippedUnchangedGames = skippedUnchanged
                )
                val entries = collectDocumentFilesRecursively(subDoc)
                val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                val primaryNames = primaryFileNamesByPlatform.getOrPut(platform.id) { HashSet() }
                playable.forEach { primaryNames += it.name.lowercase() }
                val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                    buildSafMediaIndex(mediaRootDoc, platform)
                } else null
                val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                val posixMediaIndex = if (autoImportLocalMedia && mediaRootFile != null) {
                    LocalMediaImporter.buildPosixMediaIndex(null, null, aliases, mediaRootFile)
                } else null

                val gamelist = if (autoImportLocalMedia) {
                    loadGamelistForSafDirectory(subDoc)
                } else {
                    emptyMap()
                }
                processPlatformEntries(
                    platform = platform,
                    playable = playable,
                    romDir = null,
                    romRootDir = null,
                    posixMediaIndex = posixMediaIndex,
                    safMediaIndex = safMediaIndex,
                    gamelist = gamelist
                )
            }

            // 2b. Scan optional Secondary POSIX ROM root (Primary Folder 1 copy wins on duplicate filenames)
            for ((platform, subDir) in secondaryPosixMatched) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                val entries = collectFilesRecursivelyIfReadable(subDir) ?: continue
                scannedPlatformIds += platform.id
                scannedPlatformCount++
                _progress.value = _progress.value.copy(
                    currentPlatform = platform.displayName,
                    scannedPlatforms = scannedPlatformCount,
                    totalPlatforms = estimatedTotalPlatforms,
                    scannedFiles = totalFiles,
                    addedOrUpdatedGames = totalUpserted,
                    skippedUnchangedGames = skippedUnchanged
                )
                val rawPlayable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                val playable = filterSecondaryRootDuplicates(
                    entries = rawPlayable,
                    primaryFileNamesLower = primaryFileNamesByPlatform[platform.id].orEmpty()
                )
                val gamelist = if (autoImportLocalMedia) {
                    loadGamelistForDirectory(subDir, secondaryRootFile, mediaRootFile, platform)
                } else {
                    emptyMap()
                }
                val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                val posixMediaIndex = if (autoImportLocalMedia) {
                    LocalMediaImporter.buildPosixMediaIndex(subDir, secondaryRootFile, aliases, mediaRootFile)
                } else null
                val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                    buildSafMediaIndex(mediaRootDoc, platform)
                } else null

                processPlatformEntries(
                    platform = platform,
                    playable = playable,
                    romDir = subDir,
                    romRootDir = secondaryRootFile,
                    posixMediaIndex = posixMediaIndex,
                    safMediaIndex = safMediaIndex,
                    gamelist = gamelist
                )
            }

            // 2c. Scan optional Secondary SAF ROM root (when Secondary POSIX wasn't readable)
            for ((platform, subDoc) in secondarySafMatched) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                if (!subDoc.canRead()) continue
                scannedPlatformIds += platform.id
                scannedPlatformCount++
                _progress.value = _progress.value.copy(
                    currentPlatform = platform.displayName,
                    scannedPlatforms = scannedPlatformCount,
                    totalPlatforms = estimatedTotalPlatforms,
                    scannedFiles = totalFiles,
                    addedOrUpdatedGames = totalUpserted,
                    skippedUnchangedGames = skippedUnchanged
                )
                val entries = collectDocumentFilesRecursively(subDoc)
                val rawPlayable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                val playable = filterSecondaryRootDuplicates(
                    entries = rawPlayable,
                    primaryFileNamesLower = primaryFileNamesByPlatform[platform.id].orEmpty()
                )
                val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                    buildSafMediaIndex(mediaRootDoc, platform)
                } else null
                val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                val posixMediaIndex = if (autoImportLocalMedia && mediaRootFile != null) {
                    LocalMediaImporter.buildPosixMediaIndex(null, null, aliases, mediaRootFile)
                } else null

                val gamelist = if (autoImportLocalMedia) {
                    loadGamelistForSafDirectory(subDoc)
                } else {
                    emptyMap()
                }
                processPlatformEntries(
                    platform = platform,
                    playable = playable,
                    romDir = null,
                    romRootDir = null,
                    posixMediaIndex = posixMediaIndex,
                    safMediaIndex = safMediaIndex,
                    gamelist = gamelist
                )
            }

            // 3. Scan per-platform custom POSIX folders
            for (platform in targetPlatforms) {
                currentCoroutineContext().ensureActive()
                UserInteractionThrottle.awaitIdleIfScrolling(maxWaitMs = 1_500L)
                val customDir = customPosixDirs[platform.id]
                val customDoc = customSafDocs[platform.id]
                if (customDir != null) {
                    val entries = collectFilesRecursivelyIfReadable(customDir) ?: continue
                    scannedPlatformIds += platform.id
                    scannedPlatformCount++
                    _progress.value = _progress.value.copy(
                        currentPlatform = platform.displayName,
                        scannedPlatforms = scannedPlatformCount,
                        totalPlatforms = estimatedTotalPlatforms
                    )
                    val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                    val gamelist = if (autoImportLocalMedia) {
                        loadGamelistForDirectory(customDir, rootFile, mediaRootFile, platform)
                    } else {
                        emptyMap()
                    }
                    val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                    val posixMediaIndex = if (autoImportLocalMedia) {
                        LocalMediaImporter.buildPosixMediaIndex(customDir, rootFile, aliases, mediaRootFile)
                    } else null
                    val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                        buildSafMediaIndex(mediaRootDoc, platform)
                    } else null

                    processPlatformEntries(
                        platform = platform,
                        playable = playable,
                        romDir = customDir,
                        romRootDir = rootFile,
                        posixMediaIndex = posixMediaIndex,
                        safMediaIndex = safMediaIndex,
                        gamelist = gamelist
                    )
                } else if (customDoc != null) {
                    scannedPlatformIds += platform.id
                    scannedPlatformCount++
                    _progress.value = _progress.value.copy(
                        currentPlatform = platform.displayName,
                        scannedPlatforms = scannedPlatformCount,
                        totalPlatforms = estimatedTotalPlatforms
                    )
                    val entries = collectDocumentFilesRecursively(customDoc)
                    val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                    val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
                    val posixMediaIndex = if (autoImportLocalMedia && mediaRootFile != null) {
                        LocalMediaImporter.buildPosixMediaIndex(null, null, aliases, mediaRootFile)
                    } else null
                    val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                        buildSafMediaIndex(mediaRootDoc, platform)
                    } else null

                    processPlatformEntries(
                        platform = platform,
                        playable = playable,
                        romDir = null,
                        romRootDir = null,
                        posixMediaIndex = posixMediaIndex,
                        safMediaIndex = safMediaIndex,
                        gamelist = emptyMap()
                    )
                }
            }

            currentCoroutineContext().ensureActive()

            // Safe chunked pruning ONLY when all configured roots were readable (protects detached SD card libraries)
            var totalPruned = 0
            val canSafelyPrune = !primaryUnavailable && !secondaryUnavailable
            if (canSafelyPrune) {
                for (platformId in scannedPlatformIds) {
                    currentCoroutineContext().ensureActive()
                    val (existingList, _) = existingFor(platformId)
                    val staleIds = IncrementalScanPlanner.computeStaleGameIds(
                        existingGames = existingList,
                        activeUniqueKeys = activeKeysByPlatform[platformId].orEmpty().toSet()
                    )
                    IncrementalScanPlanner.chunkIdsForDeletion(staleIds).forEach { chunk ->
                        gameDao.deleteByIds(chunk)
                        totalPruned += chunk.size
                    }
                }
            } else {
                diagnostics?.warn(
                    LogCategory.SCAN,
                    "RomScan",
                    "Skipped stale game pruning because one configured ROM root is temporarily unavailable"
                )
            }

            val summaryMsg = if (forceFullRescan) {
                "Full scan complete: $totalUpserted updated, $totalPruned removed across ${scannedPlatformIds.size} platforms"
            } else {
                "Scan complete: $totalUpserted updated, $skippedUnchanged unchanged, $totalPruned removed across ${scannedPlatformIds.size} platforms"
            }
            diagnostics?.info(LogCategory.SCAN, "RomScan", summaryMsg)
            val finalState = ScanProgress(
                isScanning = false,
                currentPlatform = "",
                scannedFiles = totalFiles,
                addedOrUpdatedGames = totalUpserted,
                scannedPlatforms = scannedPlatformIds.size,
                totalPlatforms = scannedPlatformIds.size,
                skippedUnchangedGames = skippedUnchanged,
                prunedGames = totalPruned,
                isIncremental = !forceFullRescan,
                lastMessage = summaryMsg
            )
            _progress.value = finalState
            finalState
        } catch (ce: CancellationException) {
            _progress.value = _progress.value.copy(
                isScanning = false,
                currentPlatform = "",
                scannedFiles = totalFiles,
                addedOrUpdatedGames = totalUpserted,
                skippedUnchangedGames = skippedUnchanged,
                lastMessage = "Scan cancelled"
            )
            throw ce
        } catch (t: Throwable) {
            val errMsg = "Scan error: ${t.localizedMessage ?: t.javaClass.simpleName}"
            diagnostics?.error(LogCategory.SCAN, "RomScan", errMsg)
            val errorState = ScanProgress(
                isScanning = false,
                currentPlatform = "",
                scannedFiles = totalFiles,
                addedOrUpdatedGames = totalUpserted,
                scannedPlatforms = scannedPlatformCount,
                skippedUnchangedGames = skippedUnchanged,
                isIncremental = !forceFullRescan,
                lastMessage = errMsg
            )
            _progress.value = errorState
            errorState
        } finally {
            if (activeScanJob === currentJob) {
                activeScanJob = null
            }
        }
    }

    private data class SafMediaIndex(
        val covers: Map<String, String> = emptyMap(),
        val heroes: Map<String, String> = emptyMap(),
        val logos: Map<String, String> = emptyMap(),
        val screenshots: Map<String, String> = emptyMap()
    )

    private fun buildSafMediaIndex(
        mediaRootDoc: DocumentFile,
        platform: PlatformEntity
    ): SafMediaIndex {
        val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
        var platformDoc: DocumentFile? = null
        for (alias in aliases) {
            platformDoc = mediaRootDoc.findFile(alias)?.takeIf { it.isDirectory }
            if (platformDoc != null) break
        }
        if (platformDoc == null) return SafMediaIndex()

        fun mapBucket(subNames: List<String>): Map<String, String> {
            val map = LinkedHashMap<String, String>()
            for (sub in subNames) {
                val dir = platformDoc.findFile(sub)?.takeIf { it.isDirectory } ?: continue
                for (file in dir.listFiles()) {
                    if (!file.isFile) continue
                    val name = file.name ?: continue
                    val stem = name.substringBeforeLast('.').lowercase()
                    if (stem.isNotEmpty() && stem !in map) {
                        map[stem] = file.uri.toString()
                    }
                }
            }
            return map
        }

        return SafMediaIndex(
            covers = mapBucket(listOf("covers", "box2dfront", "3dboxes", "miximages")),
            heroes = mapBucket(listOf("fanart", "titlescreens")),
            logos = mapBucket(listOf("marquees", "wheels")),
            screenshots = mapBucket(listOf("screenshots"))
        )
    }

    private fun buildGameEntity(
        platform: PlatformEntity,
        entry: ScannedFileEntry,
        uniqueKey: String,
        posixMediaIndex: LocalMediaImporter.PosixMediaIndex?,
        safMediaIndex: SafMediaIndex?,
        gamelist: Map<String, GamelistEntry>
    ): GameEntity {
        val parsed = RomNameParser.parseFilename(entry.name)
        val xmlMatch = gamelist[entry.name.lowercase()] ?: gamelist[parsed.rawStem.lowercase()]
        val stemKey = parsed.rawStem.lowercase()
        val discoveredArt = posixMediaIndex?.lookup(parsed.rawStem)
            ?: LocalMediaImporter.LocalDiscoveredArt()

        return GameEntity(
            platformId = platform.id,
            uniqueKey = uniqueKey,
            title = xmlMatch?.title ?: parsed.title,
            sortTitle = parsed.sortTitle,
            romPath = entry.fullPath,
            romUri = entry.uriString,
            fileName = entry.name,
            region = parsed.region,
            revision = parsed.revision,
            isFavorite = xmlMatch?.isFavorite ?: false,
            coverArtPath = xmlMatch?.coverPath ?: discoveredArt.coverPath ?: safMediaIndex?.covers?.get(stemKey),
            heroArtPath = xmlMatch?.heroPath ?: discoveredArt.heroPath ?: safMediaIndex?.heroes?.get(stemKey),
            logoPath = xmlMatch?.marqueePath ?: discoveredArt.logoPath ?: safMediaIndex?.logos?.get(stemKey),
            screenshotPath = xmlMatch?.screenshotPath ?: discoveredArt.screenshotPath ?: safMediaIndex?.screenshots?.get(stemKey),
            synopsis = xmlMatch?.synopsis,
            developer = xmlMatch?.developer,
            publisher = xmlMatch?.publisher,
            releaseDate = xmlMatch?.releaseDate,
            genre = xmlMatch?.genre,
            players = xmlMatch?.players,
            rating = xmlMatch?.rating,
            ageRating = xmlMatch?.ageRating,
            fileSizeBytes = entry.sizeBytes,
            fileLastModifiedMs = entry.lastModifiedMs
        )
    }

    private fun loadGamelistForDirectory(
        romDir: File,
        romRootDir: File?,
        mediaRootDir: File?,
        platform: PlatformEntity
    ): Map<String, GamelistEntry> {
        val aliases = (platform.folderAliases() + platform.id.lowercase()).distinct()
        val candidates = buildList {
            add(File(romDir, "gamelist.xml"))
            if (mediaRootDir != null) {
                for (alias in aliases) {
                    add(File(mediaRootDir, "$alias/gamelist.xml"))
                    add(File(mediaRootDir, "gamelists/$alias/gamelist.xml"))
                }
            }
            if (romRootDir != null) {
                for (alias in aliases) {
                    add(File(romRootDir, "ES-DE/gamelists/$alias/gamelist.xml"))
                    romRootDir.parentFile?.let { parent ->
                        add(File(parent, "ES-DE/gamelists/$alias/gamelist.xml"))
                    }
                }
            }
        }

        for (file in candidates) {
            if (file.isFile && file.canRead()) {
                val parsed = runCatching {
                    LocalMediaImporter.parseGamelistXml(file.readText(), file.parentFile?.absolutePath ?: romDir.absolutePath)
                }.getOrDefault(emptyMap())
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return emptyMap()
    }

    private fun loadGamelistForSafDirectory(dir: DocumentFile): Map<String, GamelistEntry> {
        val doc = dir.findFile("gamelist.xml")?.takeIf { it.isFile && it.canRead() } ?: return emptyMap()
        if (doc.length() > 4 * 1024 * 1024L) return emptyMap()
        val xmlText = runCatching {
            context.contentResolver.openInputStream(doc.uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
        if (xmlText.isBlank()) return emptyMap()
        return LocalMediaImporter.parseGamelistXml(xmlText, resolveDocumentUriToPosixPath(dir.uri))
    }

    private fun collectFilesRecursivelyIfReadable(dir: File, depth: Int = 0): List<ScannedFileEntry>? {
        if (depth > 3) return emptyList()
        val children = dir.listFiles() ?: return if (depth == 0) null else emptyList()
        val result = mutableListOf<ScannedFileEntry>()
        for (child in children) {
            if (child.isDirectory) {
                if (!RomFileParser.isIgnoredDirectory(child.name)) {
                    result += collectFilesRecursivelyIfReadable(child, depth + 1).orEmpty()
                }
            } else if (child.isFile) {
                result += RomFileParser.fromFile(child)
            }
        }
        return result
    }

    private fun collectDocumentFilesRecursively(dir: DocumentFile, depth: Int = 0): List<ScannedFileEntry> {
        if (depth > 3) return emptyList()
        val result = mutableListOf<ScannedFileEntry>()
        for (child in dir.listFiles()) {
            val name = child.name ?: continue
            if (child.isDirectory) {
                if (!RomFileParser.isIgnoredDirectory(name)) {
                    result += collectDocumentFilesRecursively(child, depth + 1)
                }
            } else if (child.isFile) {
                val posix = resolveDocumentUriToPosixPath(child.uri)
                val length = child.length()
                val mtime = child.lastModified()
                result += ScannedFileEntry(
                    name = name,
                    fullPath = posix,
                    uriString = child.uri.toString(),
                    sizeBytes = length,
                    lastModifiedMs = mtime,
                    readText = {
                        if (length <= 512 * 1024L) {
                            runCatching {
                                context.contentResolver.openInputStream(child.uri)?.bufferedReader()?.use { it.readText() }
                            }.getOrNull()
                        } else {
                            null
                        }
                    }
                )
            }
        }
        return result
    }

    fun resolveTreeUriToPosixPath(treeUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            docIdToPosixPath(docId)
        }.getOrNull()
    }

    private fun resolveDocumentUriToPosixPath(docUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getDocumentId(docUri)
            docIdToPosixPath(docId)
        }.getOrNull()
    }

    private fun docIdToPosixPath(docId: String): String? {
        val parts = docId.split(":", limit = 2)
        if (parts.size != 2) return null
        val volume = parts[0]
        val rel = parts[1].trimStart('/')
        return when {
            volume.equals("primary", ignoreCase = true) -> {
                if (rel.isEmpty()) "/storage/emulated/0" else "/storage/emulated/0/$rel"
            }
            volume.matches(Regex("""[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}""")) -> {
                if (rel.isEmpty()) "/storage/$volume" else "/storage/$volume/$rel"
            }
            else -> null
        }
    }
}

fun filterSecondaryRootDuplicates(
    entries: List<ScannedFileEntry>,
    primaryFileNamesLower: Set<String>
): List<ScannedFileEntry> {
    if (primaryFileNamesLower.isEmpty()) return entries
    return entries.filter { entry -> entry.name.lowercase() !in primaryFileNamesLower }
}

