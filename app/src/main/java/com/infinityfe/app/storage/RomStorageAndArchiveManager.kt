package com.infinityfe.app.storage

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.MultiDiscEntry
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.baseMultiDiscTitleKey
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.repository.LibraryRepository
import com.infinityfe.app.emulator.EmulatorProfile
import com.infinityfe.app.emulator.LaunchUriMode
import com.infinityfe.app.scanner.RomNameParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream

enum class RomStorageTier(val badgeLabel: String) {
    INTERNAL("INTERNAL"),
    SD_CARD("SD CARD"),
    CUSTOM("CUSTOM")
}

data class RomMoveOutcome(
    val movedGameId: Long,
    val newPath: String,
    val destinationTier: RomStorageTier,
    val bytesCopied: Long
)

object RomStorageAndArchiveManager {

    private const val COPY_BUFFER_BYTES = 64 * 1024
    private val REMOVABLE_VOLUME_REGEX = Regex("""^/storage/[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}(/.*)?$""")
    private val STANDALONE_UNZIPPED_DISC_PLATFORMS = setOf(
        "psx", "ps1", "ps2", "psp", "gc", "gamecube", "wii", "wiiu",
        "3ds", "nds", "switch", "dreamcast", "dc", "saturn", "segacd",
        "megacd", "xbox", "3do", "pcecd", "pcfx"
    )
    private val SCREENSHOT_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

    fun detectStorageTier(game: GameEntity, settings: AppSettings): RomStorageTier {
        val path = game.romPath?.trim().orEmpty()
        val uri = game.romUri?.trim().orEmpty()

        val secondaryRoot = settings.secondaryRomRootPath?.trim()?.trimEnd('/').orEmpty()
        val primaryRoot = settings.romRootPath?.trim()?.trimEnd('/').orEmpty()

        if (path.isNotEmpty()) {
            if (REMOVABLE_VOLUME_REGEX.matches(path)) return RomStorageTier.SD_CARD
            if (secondaryRoot.isNotEmpty() && path.startsWith("$secondaryRoot/")) {
                return if (secondaryRoot.startsWith("/storage/emulated/0")) {
                    RomStorageTier.CUSTOM
                } else {
                    RomStorageTier.SD_CARD
                }
            }
            if (primaryRoot.isNotEmpty() && path.startsWith("$primaryRoot/")) {
                return if (REMOVABLE_VOLUME_REGEX.matches(primaryRoot)) {
                    RomStorageTier.SD_CARD
                } else {
                    RomStorageTier.INTERNAL
                }
            }
            if (path.startsWith("/storage/emulated/0")) return RomStorageTier.INTERNAL
        }

        if (uri.isNotEmpty()) {
            return if (uri.contains("primary%3A", ignoreCase = true) || uri.contains("primary:", ignoreCase = true)) {
                RomStorageTier.INTERNAL
            } else {
                RomStorageTier.SD_CARD
            }
        }
        return RomStorageTier.CUSTOM
    }

    fun canMoveBetweenConfiguredRoots(game: GameEntity, settings: AppSettings): Boolean {
        val root1 = settings.romRootPath?.takeIf { it.isNotBlank() }?.let(::File)
        val root2 = settings.secondaryRomRootPath?.takeIf { it.isNotBlank() }?.let(::File)
        val source = game.romPath?.takeIf { it.isNotBlank() }?.let(::File)
        if (root1 == null || root2 == null || source == null) return false
        if (!source.isFile) return false
        return root1.absolutePath != root2.absolutePath
    }

    /**
     * Atomic Copy-Verify-Swap move between Primary ROM Folder (Slot 1) and Secondary ROM Folder (Slot 2).
     * Never deletes the source file unless the destination byte count matches and DB metadata is updated.
     */
    suspend fun moveGameBetweenRoots(
        game: GameEntity,
        platform: PlatformEntity,
        settings: AppSettings,
        libraryRepository: LibraryRepository
    ): Result<RomMoveOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val sourcePath = game.romPath?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Move requires a direct filesystem ROM path")
            val sourceFile = File(sourcePath)
            require(sourceFile.isFile && sourceFile.canRead()) {
                "Source ROM is not accessible at $sourcePath"
            }

            val root1 = settings.romRootPath?.takeIf { it.isNotBlank() }?.let(::File)
                ?: throw IllegalStateException("Primary ROM folder is not configured")
            val root2 = settings.secondaryRomRootPath?.takeIf { it.isNotBlank() }?.let(::File)
                ?: throw IllegalStateException("Secondary ROM folder (SD/2nd root) is not configured in Settings")

            val canonicalSrc = runCatching { sourceFile.canonicalPath }.getOrDefault(sourceFile.absolutePath)
            val canonicalRoot1 = runCatching { root1.canonicalPath }.getOrDefault(root1.absolutePath).trimEnd('/')
            val canonicalRoot2 = runCatching { root2.canonicalPath }.getOrDefault(root2.absolutePath).trimEnd('/')

            val targetRoot = when {
                canonicalSrc.startsWith("$canonicalRoot1/") -> root2
                canonicalSrc.startsWith("$canonicalRoot2/") -> root1
                else -> root2
            }

            val existingSubfolderName = sourceFile.parentFile?.name?.takeIf { parentName ->
                platform.folderAliases().any { it.equals(parentName, ignoreCase = true) } ||
                    parentName.equals(platform.id, ignoreCase = true)
            } ?: platform.primaryEsdeFolder()

            val destDir = File(targetRoot, existingSubfolderName)
            if (!destDir.exists() && !destDir.mkdirs()) {
                throw IOException("Unable to create destination folder ${destDir.absolutePath}")
            }

            val destFile = File(destDir, sourceFile.name)
            if (runCatching { destFile.canonicalPath }.getOrDefault(destFile.absolutePath) == canonicalSrc) {
                throw IllegalStateException("ROM is already inside ${destDir.absolutePath}")
            }
            if (destFile.exists()) {
                throw IllegalStateException("${destFile.name} already exists in destination folder")
            }

            val tempDest = File(destDir, ".${sourceFile.name}.moving.tmp")
            if (tempDest.exists()) tempDest.delete()

            val expectedSize = sourceFile.length()
            require(expectedSize > 0L) { "Source ROM is empty (0 bytes)" }

            sourceFile.inputStream().buffered(COPY_BUFFER_BYTES).use { input ->
                FileOutputStream(tempDest).buffered(COPY_BUFFER_BYTES).use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read > 0) output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            val copiedBytes = tempDest.length()
            if (copiedBytes != expectedSize) {
                tempDest.delete()
                throw IOException("Verification failed: copied $copiedBytes bytes, expected $expectedSize bytes")
            }
            if (!tempDest.renameTo(destFile)) {
                tempDest.copyTo(destFile, overwrite = false)
                tempDest.delete()
            }
            if (!destFile.isFile || destFile.length() != expectedSize) {
                destFile.delete()
                throw IOException("Destination verification failed after finalize")
            }

            val canonicalDest = runCatching { destFile.canonicalPath }.getOrDefault(destFile.absolutePath)
            val newUniqueKey = "${game.platformId}:$canonicalDest"
            libraryRepository.updateMovedRomLocation(
                gameId = game.id,
                uniqueKey = newUniqueKey,
                romPath = destFile.absolutePath,
                romUri = null,
                fileName = destFile.name,
                fileSizeBytes = expectedSize,
                fileLastModifiedMs = destFile.lastModified()
            )

            sourceFile.delete()
            val updatedGame = game.copy(
                uniqueKey = newUniqueKey,
                romPath = destFile.absolutePath,
                romUri = null
            )
            RomMoveOutcome(
                movedGameId = game.id,
                newPath = destFile.absolutePath,
                destinationTier = detectStorageTier(updatedGame, settings),
                bytesCopied = copiedBytes
            )
        }
    }

    suspend fun deleteRomFileAndRecord(
        context: Context,
        game: GameEntity,
        libraryRepository: LibraryRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            var deletedPhysical = false
            val romPath = game.romPath?.takeIf { it.isNotBlank() }
            if (romPath != null) {
                val file = File(romPath)
                if (!file.exists() || file.delete()) {
                    deletedPhysical = true
                }
            }
            val romUri = game.romUri?.takeIf { it.isNotBlank() }
            if (!deletedPhysical && romUri != null) {
                val doc = DocumentFile.fromSingleUri(context, Uri.parse(romUri))
                if (doc == null || !doc.exists() || doc.delete()) {
                    deletedPhysical = true
                }
            }
            if (!deletedPhysical && romPath != null && File(romPath).exists()) {
                throw IOException("Storage permission denied while deleting ${game.fileName}")
            }
            libraryRepository.deleteGamesByIds(listOf(game.id))
            game.fileName
        }
    }

    private val SILENT_RETROARCH_M3U_PLATFORMS = setOf(
        "psx", "ps1", "saturn", "segacd", "megacd", "dreamcast", "dc", "pcecd", "pcfx", "3do"
    )
    private val AUTO_UNPACK_DISC_ZIP_PLATFORMS = setOf(
        "psx", "ps1", "ps2", "psp", "gc", "gamecube", "wii", "wiiu",
        "dreamcast", "dc", "saturn", "segacd", "megacd", "3do", "pcecd", "pcfx"
    )
    private val PREFERRED_EXTRACTED_DISC_ORDER = listOf(
        "m3u", "cue", "chd", "rvz", "iso", "cso", "pbp", "gdi", "cdi", "wbfs", "gcm", "3ds", "cci", "nsp", "xci", "nds"
    )

    fun isDiscZipAutoUnpackPlatform(platformId: String): Boolean =
        platformId.trim().lowercase() in AUTO_UNPACK_DISC_ZIP_PLATFORMS

    /**
     * Silently ensures a clean `.m3u` playlist exists for multi-disc RetroArch games (PS1, Saturn,
     * Sega CD, Dreamcast, PCE-CD, 3DO) so all discs share a single `.srm` save slot without
     * requiring manual playlist generation or creating duplicate database entries.
     */
    suspend fun ensureSilentRetroArchM3uGame(
        context: Context,
        game: GameEntity,
        rawPlatformGames: List<GameEntity>
    ): GameEntity = withContext(Dispatchers.IO) {
        if (game.fileName.endsWith(".m3u", ignoreCase = true)) return@withContext game
        if (game.platformId.lowercase() !in SILENT_RETROARCH_M3U_PLATFORMS) return@withContext game
        val primaryPath = game.romPath?.takeIf { it.isNotBlank() } ?: return@withContext game
        val primaryFile = File(primaryPath)
        val parentDir = primaryFile.parentFile ?: return@withContext game
        if (!parentDir.isDirectory) return@withContext game

        val siblings = com.infinityfe.app.data.db.findMultiDiscSiblings(game, rawPlatformGames)
        if (siblings.size <= 1) return@withContext game

        val cleanBaseName = primaryFile.nameWithoutExtension
            .replace(Regex("""\s*[\(\[](?:disc|disk|cd)\s*\d+[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:disc|disk|cd)\s*\d+""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { baseMultiDiscTitleKey(primaryFile.name).ifBlank { game.title } }
        val sortedDiscs = siblings.sortedBy { it.discNumber }

        val m3uFile = runCatching {
            val inFolderM3u = File(parentDir, "$cleanBaseName.m3u")
            val relativeLines = sortedDiscs.joinToString(separator = "\n", postfix = "\n") { it.fileName }
            if (!inFolderM3u.exists() || runCatching { inFolderM3u.readText(Charsets.UTF_8) }.getOrNull() != relativeLines) {
                inFolderM3u.writeText(relativeLines, Charsets.UTF_8)
            }
            inFolderM3u.takeIf { it.isFile && it.canRead() }
        }.getOrNull() ?: runCatching {
            val cacheDir = File(context.externalCacheDir ?: context.cacheDir, "m3u_playlists/${game.platformId}").apply { mkdirs() }
            val cachedM3u = File(cacheDir, "$cleanBaseName.m3u")
            val absoluteLines = sortedDiscs.mapNotNull { it.romPath?.takeIf { p -> p.isNotBlank() } }
            if (absoluteLines.size < 2) return@runCatching null
            val payload = absoluteLines.joinToString(separator = "\n", postfix = "\n")
            cachedM3u.writeText(payload, Charsets.UTF_8)
            cachedM3u.takeIf { it.isFile && it.canRead() }
        }.getOrNull()

        if (m3uFile != null) {
            game.copy(
                romPath = m3uFile.absolutePath,
                romUri = null,
                fileName = m3uFile.name
            )
        } else {
            game
        }
    }

    fun requiresStandaloneZipExtraction(
        game: GameEntity,
        platform: PlatformEntity,
        profile: EmulatorProfile
    ): Boolean {
        if (!game.fileName.endsWith(".zip", ignoreCase = true)) return false
        if (profile.uriMode == LaunchUriMode.RETROARCH_CORE) return false
        val pid = platform.id.lowercase()
        // Neo Geo / Arcade / MAME ROM sets MUST remain zipped!
        if (pid in setOf("neogeo", "arcade", "mame", "fbneo", "cps1", "cps2", "cps3")) return false
        return pid in STANDALONE_UNZIPPED_DISC_PLATFORMS
    }

    private fun selectPrimaryExtractedFile(files: List<File>): File? {
        if (files.isEmpty()) return null
        return files.minByOrNull { f ->
            val idx = PREFERRED_EXTRACTED_DISC_ORDER.indexOf(f.extension.lowercase())
            if (idx >= 0) idx else PREFERRED_EXTRACTED_DISC_ORDER.size
        } ?: files.first()
    }

    /**
     * Unpacks playable disc/ROM images from [zipFile] into [destDir] with strict canonical Zip-Slip
     * path confinement and optional progress reporting (`0..100`).
     */
    fun unpackPlayableZipToDirectory(
        zipFile: File,
        destDir: File,
        platform: PlatformEntity?,
        deleteZipAfterUnpack: Boolean = false,
        onProgressPercent: (Int) -> Unit = {}
    ): File? {
        if (!zipFile.isFile || !zipFile.canRead()) return null
        if (!destDir.exists() && !destDir.mkdirs()) return null
        val canonicalDestPrefix = destDir.canonicalPath.trimEnd(File.separatorChar) + File.separator

        val allowedExts = ((platform?.supportedExtensions().orEmpty() - "zip") +
            setOf("m3u", "cue", "bin", "iso", "chd", "rvz", "wbfs", "gcm", "3ds", "cci", "nds", "nsp", "xci", "pbp", "cso", "gdi", "cdi", "img", "mdf"))

        // Reuse existing extracted primary image in destDir if matching stem already unpacked
        val zipStem = zipFile.nameWithoutExtension
        val existingMatch = destDir.listFiles()?.filter { candidate ->
            candidate.isFile &&
                candidate.length() > 0L &&
                candidate.extension.lowercase() in (allowedExts - setOf("bin", "img")) &&
                candidate.nameWithoutExtension.equals(zipStem, ignoreCase = true)
        }.orEmpty()
        if (existingMatch.isNotEmpty() && !deleteZipAfterUnpack) {
            onProgressPercent(100)
            return selectPrimaryExtractedFile(existingMatch)
        }

        val totalArchiveBytes = zipFile.length().coerceAtLeast(1L)
        var writtenBytes = 0L
        var lastReportedPct = -1
        onProgressPercent(0)

        val extractedFiles = ArrayList<File>()
        ZipInputStream(zipFile.inputStream().buffered(COPY_BUFFER_BYTES)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                try {
                    if (entry.isDirectory) continue
                    val targetFile = File(destDir, entry.name)
                    val canonicalTarget = targetFile.canonicalPath
                    if (!canonicalTarget.startsWith(canonicalDestPrefix)) {
                        throw SecurityException("Blocked unsafe ZIP entry outside destination folder: ${entry.name}")
                    }
                    val ext = targetFile.extension.lowercase()
                    if (ext !in allowedExts) continue

                    targetFile.parentFile?.let { parent ->
                        if (!parent.exists()) parent.mkdirs()
                    }
                    if (!targetFile.exists() || targetFile.length() <= 0L) {
                        FileOutputStream(targetFile).buffered(COPY_BUFFER_BYTES).use { out ->
                            val buffer = ByteArray(COPY_BUFFER_BYTES)
                            while (true) {
                                val read = zis.read(buffer)
                                if (read < 0) break
                                if (read > 0) {
                                    out.write(buffer, 0, read)
                                    writtenBytes += read
                                    // Compressed archives typically expand 1.1x-2x; clamp smoothly up to 96% during stream
                                    val estPct = ((writtenBytes * 75L) / totalArchiveBytes).toInt().coerceIn(1, 96)
                                    if (estPct != lastReportedPct) {
                                        lastReportedPct = estPct
                                        onProgressPercent(estPct)
                                    }
                                }
                            }
                            out.flush()
                        }
                    }
                    extractedFiles += targetFile
                } finally {
                    zis.closeEntry()
                }
            }
        }

        val primary = selectPrimaryExtractedFile(extractedFiles) ?: return null
        if (deleteZipAfterUnpack && primary.isFile && primary.length() > 0L) {
            runCatching { zipFile.delete() }
        }
        onProgressPercent(100)
        return primary
    }

    /**
     * Extracts playable ROM files from a `.zip` archive once (into the ROM folder when writable, or
     * into `externalCacheDir/extracted_roms/<platformId>/<stem>/` when on read-only storage), reusing
     * previously extracted files on future launches and reporting progress (`0..100`).
     */
    suspend fun extractZipArchiveInFolder(
        context: Context,
        game: GameEntity,
        platform: PlatformEntity,
        libraryRepository: LibraryRepository,
        onProgressPercent: (Int) -> Unit = {}
    ): Result<GameEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val zipPath = game.romPath?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("ZIP extraction requires direct folder access")
            val zipFile = File(zipPath)
            require(zipFile.isFile && zipFile.canRead()) { "Archive not readable: $zipPath" }
            val parentDir = zipFile.parentFile
            val cacheDir = File(
                context.externalCacheDir ?: context.cacheDir,
                "extracted_roms/${platform.id}/${zipFile.nameWithoutExtension}"
            )

            // Check cache dir first if parentDir wasn't writable on an earlier launch
            val preferredDir = if (parentDir != null && parentDir.isDirectory && parentDir.canWrite()) {
                parentDir
            } else {
                cacheDir.apply { mkdirs() }
            }

            val primaryExtracted = runCatching {
                unpackPlayableZipToDirectory(
                    zipFile = zipFile,
                    destDir = preferredDir,
                    platform = platform,
                    deleteZipAfterUnpack = false,
                    onProgressPercent = onProgressPercent
                )
            }.getOrNull() ?: if (preferredDir != cacheDir) {
                unpackPlayableZipToDirectory(
                    zipFile = zipFile,
                    destDir = cacheDir.apply { mkdirs() },
                    platform = platform,
                    deleteZipAfterUnpack = false,
                    onProgressPercent = onProgressPercent
                )
            } else {
                null
            } ?: throw IllegalStateException("No supported ${platform.shortName} image found inside ${zipFile.name}")

            if (primaryExtracted.parentFile?.canonicalPath == parentDir?.canonicalPath) {
                val canonicalPrimary = runCatching { primaryExtracted.canonicalPath }.getOrDefault(primaryExtracted.absolutePath)
                val parsed = RomNameParser.parseFilename(primaryExtracted.name)
                val newEntity = game.copy(
                    id = 0L,
                    uniqueKey = "${game.platformId}:$canonicalPrimary",
                    title = if (game.isMetadataCustomized) game.title else game.title.ifBlank { parsed.title },
                    sortTitle = if (game.isMetadataCustomized) game.sortTitle else game.sortTitle.ifBlank { parsed.sortTitle },
                    romPath = primaryExtracted.absolutePath,
                    romUri = null,
                    fileName = primaryExtracted.name,
                    fileSizeBytes = primaryExtracted.length(),
                    fileLastModifiedMs = primaryExtracted.lastModified()
                )
                val upsertedId = libraryRepository.upsertScannedGame(newEntity)
                libraryRepository.getGameById(upsertedId) ?: newEntity.copy(id = upsertedId)
            } else {
                // Extracted into app cache: launch extracted image while keeping user stats tied to game.id
                game.copy(
                    romPath = primaryExtracted.absolutePath,
                    romUri = null,
                    fileName = primaryExtracted.name
                )
            }
        }
    }

    fun findMatchedGameplayScreenshots(
        game: GameEntity,
        settings: AppSettings,
        maxResults: Int = 12
    ): List<String> {
        val rawStem = game.fileName.substringBeforeLast('.').trim().lowercase()
        val cleanTitle = game.title.lowercase().replace(Regex("""[^a-z0-9]+"""), "")
        val cleanStem = rawStem
            .replace(Regex("""[\(\[][^\)\]]*[\)\]]"""), "")
            .replace(Regex("""[^a-z0-9]+"""), "")

        val candidateDirs = buildList {
            add(File("/storage/emulated/0/RetroArch/screenshots"))
            add(File("/storage/emulated/0/Pictures/Screenshots"))
            settings.mediaRootPath?.takeIf { it.isNotBlank() }?.let { media ->
                add(File(media, "${game.platformId}/screenshots"))
                add(File(media, "screenshots"))
            }
            game.romPath?.takeIf { it.isNotBlank() }?.let { rp ->
                File(rp).parentFile?.let { parent ->
                    add(File(parent, "screenshots"))
                    add(File(parent, "media/screenshots"))
                }
            }
        }.distinctBy { it.absolutePath }

        val matches = ArrayList<File>()
        for (dir in candidateDirs) {
            if (!dir.isDirectory || !dir.canRead()) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile || file.length() <= 0L) continue
                val ext = file.extension.lowercase()
                if (ext !in SCREENSHOT_EXTENSIONS) continue
                val stemLower = file.nameWithoutExtension.lowercase()
                val normalized = stemLower.replace(Regex("""[^a-z0-9]+"""), "")
                val matched = (rawStem.length >= 3 && stemLower.startsWith(rawStem)) ||
                    (cleanStem.length >= 4 && normalized.contains(cleanStem)) ||
                    (cleanTitle.length >= 4 && normalized.contains(cleanTitle))
                if (matched) {
                    matches += file
                }
            }
        }

        val combined = LinkedHashSet<String>()
        game.screenshotPath?.takeIf { it.isNotBlank() }?.let { primary ->
            if (primary.startsWith("content://") || File(primary).isFile) {
                combined += primary
            }
        }
        matches
            .sortedByDescending { it.lastModified() }
            .forEach { file ->
                if (combined.size < maxResults) {
                    combined += file.absolutePath
                }
            }
        return combined.toList()
    }
}
