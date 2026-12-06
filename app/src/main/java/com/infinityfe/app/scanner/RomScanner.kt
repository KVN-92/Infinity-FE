package com.infinityfe.app.scanner

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.GameDao
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformDao
import com.infinityfe.app.data.db.PlatformEntity
import kotlinx.coroutines.Dispatchers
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
    val lastMessage: String? = null
)

class RomScanner(
    private val context: Context,
    private val platformDao: PlatformDao,
    private val gameDao: GameDao
) {
    private val _progress = MutableStateFlow(ScanProgress())
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    suspend fun scanLibrary(
        romRootPath: String?,
        romRootTreeUri: String?,
        autoImportLocalMedia: Boolean,
        mediaRootPath: String? = null,
        mediaRootTreeUri: String? = null
    ): ScanProgress = withContext(Dispatchers.IO) {
        if (_progress.value.isScanning) {
            return@withContext _progress.value
        }

        val platforms = platformDao.getAllPlatforms()
        val aliasToPlatform = HashMap<String, PlatformEntity>()
        platforms.forEach { platform ->
            platform.folderAliases().forEach { alias ->
                aliasToPlatform[alias] = platform
            }
            aliasToPlatform[platform.id.lowercase()] = platform
        }

        _progress.value = ScanProgress(isScanning = true, currentPlatform = "Preparing...")

        var totalFiles = 0
        var totalUpserted = 0
        val scannedPlatformIds = HashSet<String>()
        val activeKeysByPlatform = HashMap<String, MutableList<String>>()

        fun recordKey(platformId: String, key: String) {
            activeKeysByPlatform.getOrPut(platformId) { mutableListOf() }.add(key)
        }

        try {
            val resolvedRootPath = romRootPath?.takeIf { it.isNotBlank() }
                ?: romRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
            val rootFile = resolvedRootPath?.let { File(it) }?.takeIf { it.isDirectory && it.canRead() }

            val resolvedMediaPath = mediaRootPath?.takeIf { it.isNotBlank() }
                ?: mediaRootTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
            val mediaRootFile = resolvedMediaPath?.let { File(it) }?.takeIf { it.isDirectory && it.canRead() }
            val mediaRootDoc = if (mediaRootFile == null && !mediaRootTreeUri.isNullOrBlank()) {
                runCatching { DocumentFile.fromTreeUri(context, Uri.parse(mediaRootTreeUri)) }.getOrNull()
                    ?.takeIf { it.isDirectory }
            } else null

            if (rootFile != null) {
                val subDirs = rootFile.listFiles()?.filter { it.isDirectory && !RomFileParser.isIgnoredDirectory(it.name) }
                    .orEmpty()
                for (subDir in subDirs) {
                    val platform = aliasToPlatform[subDir.name.lowercase()] ?: continue
                    scannedPlatformIds += platform.id
                    _progress.value = _progress.value.copy(currentPlatform = platform.displayName)
                    val entries = collectFilesRecursively(subDir)
                    val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                    val gamelist = if (autoImportLocalMedia) {
                        loadGamelistForDirectory(subDir, rootFile, mediaRootFile, platform)
                    } else {
                        emptyMap()
                    }
                    val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                        buildSafMediaIndex(mediaRootDoc, platform)
                    } else null
                    for (entry in playable) {
                        totalFiles++
                        val gameEntity = buildGameEntity(
                            platform = platform,
                            entry = entry,
                            romDir = subDir,
                            romRootDir = rootFile,
                            mediaRootDir = mediaRootFile,
                            safMediaIndex = safMediaIndex,
                            gamelist = gamelist,
                            autoImportLocalMedia = autoImportLocalMedia
                        )
                        gameDao.upsertScannedGame(gameEntity)
                        recordKey(platform.id, gameEntity.uniqueKey)
                        totalUpserted++
                        _progress.value = _progress.value.copy(
                            scannedFiles = totalFiles,
                            addedOrUpdatedGames = totalUpserted
                        )
                    }
                }
            } else if (!romRootTreeUri.isNullOrBlank()) {
                val rootDoc = DocumentFile.fromTreeUri(context, Uri.parse(romRootTreeUri))
                if (rootDoc != null && rootDoc.isDirectory) {
                    for (subDoc in rootDoc.listFiles()) {
                        if (!subDoc.isDirectory) continue
                        val dirName = subDoc.name ?: continue
                        if (RomFileParser.isIgnoredDirectory(dirName)) continue
                        val platform = aliasToPlatform[dirName.lowercase()] ?: continue
                        scannedPlatformIds += platform.id
                        _progress.value = _progress.value.copy(currentPlatform = platform.displayName)

                        val entries = collectDocumentFilesRecursively(subDoc)
                        val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                        val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                            buildSafMediaIndex(mediaRootDoc, platform)
                        } else null
                        for (entry in playable) {
                            totalFiles++
                            val gameEntity = buildGameEntity(
                                platform = platform,
                                entry = entry,
                                romDir = entry.fullPath?.let { File(it).parentFile },
                                romRootDir = null,
                                mediaRootDir = mediaRootFile,
                                safMediaIndex = safMediaIndex,
                                gamelist = emptyMap(),
                                autoImportLocalMedia = autoImportLocalMedia
                            )
                            gameDao.upsertScannedGame(gameEntity)
                            recordKey(platform.id, gameEntity.uniqueKey)
                            totalUpserted++
                            _progress.value = _progress.value.copy(
                                scannedFiles = totalFiles,
                                addedOrUpdatedGames = totalUpserted
                            )
                        }
                    }
                }
            }

            // Also scan any per-platform custom folders
            for (platform in platforms) {
                val customPath = platform.customFolderPath?.takeIf { it.isNotBlank() }
                    ?: platform.customTreeUri?.let { resolveTreeUriToPosixPath(Uri.parse(it)) }
                val customDir = customPath?.let { File(it) }?.takeIf { it.isDirectory && it.canRead() }

                if (customDir != null) {
                    scannedPlatformIds += platform.id
                    _progress.value = _progress.value.copy(currentPlatform = platform.displayName)
                    val entries = collectFilesRecursively(customDir)
                    val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                    val gamelist = if (autoImportLocalMedia) {
                        loadGamelistForDirectory(customDir, rootFile, mediaRootFile, platform)
                    } else {
                        emptyMap()
                    }
                    val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                        buildSafMediaIndex(mediaRootDoc, platform)
                    } else null
                    for (entry in playable) {
                        totalFiles++
                        val gameEntity = buildGameEntity(
                            platform = platform,
                            entry = entry,
                            romDir = customDir,
                            romRootDir = rootFile,
                            mediaRootDir = mediaRootFile,
                            safMediaIndex = safMediaIndex,
                            gamelist = gamelist,
                            autoImportLocalMedia = autoImportLocalMedia
                        )
                        gameDao.upsertScannedGame(gameEntity)
                        recordKey(platform.id, gameEntity.uniqueKey)
                        totalUpserted++
                        _progress.value = _progress.value.copy(
                            scannedFiles = totalFiles,
                            addedOrUpdatedGames = totalUpserted
                        )
                    }
                } else if (!platform.customTreeUri.isNullOrBlank()) {
                    val customDoc = DocumentFile.fromTreeUri(context, Uri.parse(platform.customTreeUri))
                    if (customDoc != null && customDoc.isDirectory) {
                        scannedPlatformIds += platform.id
                        _progress.value = _progress.value.copy(currentPlatform = platform.displayName)
                        val entries = collectDocumentFilesRecursively(customDoc)
                        val playable = RomFileParser.filterPlayableEntries(entries, platform.supportedExtensions())
                        val safMediaIndex = if (autoImportLocalMedia && mediaRootDoc != null) {
                            buildSafMediaIndex(mediaRootDoc, platform)
                        } else null
                        for (entry in playable) {
                            totalFiles++
                            val gameEntity = buildGameEntity(
                                platform = platform,
                                entry = entry,
                                romDir = entry.fullPath?.let { File(it).parentFile },
                                romRootDir = null,
                                mediaRootDir = mediaRootFile,
                                safMediaIndex = safMediaIndex,
                                gamelist = emptyMap(),
                                autoImportLocalMedia = autoImportLocalMedia
                            )
                            gameDao.upsertScannedGame(gameEntity)
                            recordKey(platform.id, gameEntity.uniqueKey)
                            totalUpserted++
                            _progress.value = _progress.value.copy(
                                scannedFiles = totalFiles,
                                addedOrUpdatedGames = totalUpserted
                            )
                        }
                    }
                }
            }

            // Prune deleted files only for platforms whose directory was actually scanned
            for (platformId in scannedPlatformIds) {
                val keys = activeKeysByPlatform[platformId].orEmpty()
                if (keys.isEmpty()) {
                    gameDao.deleteAllForPlatform(platformId)
                } else {
                    gameDao.deleteMissingForPlatform(platformId, keys)
                }
            }

            val finalState = ScanProgress(
                isScanning = false,
                currentPlatform = "",
                scannedFiles = totalFiles,
                addedOrUpdatedGames = totalUpserted,
                lastMessage = "Scan complete: $totalUpserted games across ${scannedPlatformIds.size} platforms"
            )
            _progress.value = finalState
            finalState
        } catch (t: Throwable) {
            val errorState = ScanProgress(
                isScanning = false,
                currentPlatform = "",
                scannedFiles = totalFiles,
                addedOrUpdatedGames = totalUpserted,
                lastMessage = "Scan error: ${t.localizedMessage ?: t.javaClass.simpleName}"
            )
            _progress.value = errorState
            errorState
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
        romDir: File?,
        romRootDir: File?,
        mediaRootDir: File?,
        safMediaIndex: SafMediaIndex?,
        gamelist: Map<String, GamelistEntry>,
        autoImportLocalMedia: Boolean
    ): GameEntity {
        val parsed = RomNameParser.parseFilename(entry.name)
        val xmlMatch = gamelist[entry.name.lowercase()] ?: gamelist[parsed.rawStem.lowercase()]
        val stemKey = parsed.rawStem.lowercase()
        val discoveredArt = if (autoImportLocalMedia) {
            LocalMediaImporter.discoverLocalArtwork(
                romDir = romDir,
                romRootDir = romRootDir,
                platformFolderAliases = (platform.folderAliases() + platform.id.lowercase()).distinct(),
                stem = parsed.rawStem,
                mediaRootDir = mediaRootDir
            )
        } else {
            LocalMediaImporter.LocalDiscoveredArt()
        }

        val uniqueKey = "${platform.id}:${entry.fullPath ?: entry.uriString ?: entry.name}"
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
            rating = xmlMatch?.rating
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

    private fun collectFilesRecursively(dir: File, depth: Int = 0): List<ScannedFileEntry> {
        if (depth > 3) return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        val result = mutableListOf<ScannedFileEntry>()
        for (child in children) {
            if (child.isDirectory) {
                if (!RomFileParser.isIgnoredDirectory(child.name)) {
                    result += collectFilesRecursively(child, depth + 1)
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
                result += ScannedFileEntry(
                    name = name,
                    fullPath = posix,
                    uriString = child.uri.toString(),
                    readText = {
                        if (child.length() <= 512 * 1024L) {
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
