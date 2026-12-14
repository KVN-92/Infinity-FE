package com.infinityfe.app.storage

import android.content.Context
import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.PlatformEntity
import com.infinityfe.app.data.db.extractDiscNumber
import com.infinityfe.app.data.prefs.AppSettings
import com.infinityfe.app.data.prefs.parseCsvPaths
import com.infinityfe.app.data.repository.LibraryRepository
import com.infinityfe.app.emulator.RomVerifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class SaveVaultExportSummary(
    val scannedFolderCount: Int,
    val exportedFileCount: Int,
    val totalBytes: Long
)

data class SaveVaultRestoreSummary(
    val restoredFileCount: Int,
    val totalBytes: Long,
    val destinationPath: String
)

object SaveVaultManager {

    private const val BUFFER_BYTES = 64 * 1024
    private const val ROLLING_BACKUP_DIR = "save_vault_rolling"
    private const val ROLLING_FINGERPRINT_FILE = ".last_fingerprint"

    val DEFAULT_SAVE_FOLDER_CANDIDATES: List<String> = listOf(
        "/storage/emulated/0/RetroArch/saves",
        "/storage/emulated/0/RetroArch/states",
        "/storage/emulated/0/PSP/SAVEDATA",
        "/storage/emulated/0/PSP/PPSSPP_STATE",
        "/storage/emulated/0/duckstation/memcards",
        "/storage/emulated/0/duckstation/savestates",
        "/storage/emulated/0/dolphin-emu/GC",
        "/storage/emulated/0/dolphin-emu/Wii",
        "/storage/emulated/0/dolphin-emu/StateSaves",
        "/storage/emulated/0/DraStic/backup",
        "/storage/emulated/0/DraStic/savestates",
        "/storage/emulated/0/melonDS/saves",
        "/storage/emulated/0/citra-emu/sdmc",
        "/storage/emulated/0/azahar-emu/sdmc",
        "/storage/emulated/0/lime3ds-emu/sdmc",
        "/storage/emulated/0/Android/data/xyz.aethersx2.android/files/memcards",
        "/storage/emulated/0/Flycast/data"
    )

    /**
     * Combines auto-detected emulator save directories with any user-added save folders.
     */
    fun resolveActiveSaveDirectories(settings: AppSettings): List<File> {
        val custom = parseCsvPaths(settings.saveVaultFoldersCsv)
        val combined = DEFAULT_SAVE_FOLDER_CANDIDATES + custom
        return combined
            .map { File(it) }
            .filter { it.isDirectory && it.canRead() }
            .distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }
    }

    fun listRollingAutoBackups(context: Context): List<File> {
        val dir = File(context.filesDir, ROLLING_BACKUP_DIR)
        if (!dir.isDirectory) return emptyList()
        return (1..3)
            .map { idx -> File(dir, "auto_save_vault_$idx.zip") }
            .filter { it.isFile && it.length() > 0L }
    }

    /**
     * Quietly maintains up to [maxBackups] rolling local `.zip` save backups after play sessions
     * whenever any file inside [resolveActiveSaveDirectories] has changed since the last snapshot.
     */
    suspend fun performRollingAutoBackupIfChanged(
        context: Context,
        settings: AppSettings,
        maxBackups: Int = 3
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val dirs = resolveActiveSaveDirectories(settings)
            if (dirs.isEmpty()) return@runCatching null

            val fingerprint = computeSaveDirectoriesFingerprint(dirs) ?: return@runCatching null
            val rollingDir = File(context.filesDir, ROLLING_BACKUP_DIR).apply { mkdirs() }
            val stampFile = File(rollingDir, ROLLING_FINGERPRINT_FILE)
            val previousStamp = runCatching {
                if (stampFile.isFile) stampFile.readText(Charsets.UTF_8).trim() else ""
            }.getOrDefault("")

            val slot1 = File(rollingDir, "auto_save_vault_1.zip")
            if (fingerprint == previousStamp && slot1.isFile && slot1.length() > 0L) {
                return@runCatching null
            }

            val tempArchive = File(rollingDir, ".auto_save_vault_next.zip.tmp")
            if (tempArchive.exists()) tempArchive.delete()

            val summary = FileOutputStream(tempArchive).use { out ->
                exportSaveFoldersToZip(out, dirs)
            }.getOrNull()

            if (summary == null || summary.exportedFileCount <= 0 || !tempArchive.isFile) {
                tempArchive.delete()
                return@runCatching null
            }

            val capped = maxBackups.coerceIn(1, 5)
            File(rollingDir, "auto_save_vault_$capped.zip").takeIf { it.exists() }?.delete()
            for (slot in (capped - 1) downTo 1) {
                val src = File(rollingDir, "auto_save_vault_$slot.zip")
                val dst = File(rollingDir, "auto_save_vault_${slot + 1}.zip")
                if (src.isFile) {
                    if (dst.exists()) dst.delete()
                    if (!src.renameTo(dst)) {
                        src.copyTo(dst, overwrite = true)
                        src.delete()
                    }
                }
            }
            if (slot1.exists()) slot1.delete()
            if (!tempArchive.renameTo(slot1)) {
                tempArchive.copyTo(slot1, overwrite = true)
                tempArchive.delete()
            }
            runCatching { stampFile.writeText(fingerprint, Charsets.UTF_8) }
            slot1
        }
    }

    private fun computeSaveDirectoriesFingerprint(directories: List<File>): String? {
        var fileCount = 0
        var totalBytes = 0L
        var maxMtime = 0L

        fun walk(dir: File, depth: Int) {
            if (depth > 6) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isDirectory) {
                    walk(child, depth + 1)
                } else if (child.isFile && child.canRead()) {
                    fileCount++
                    totalBytes += child.length().coerceAtLeast(0L)
                    val mtime = child.lastModified()
                    if (mtime > maxMtime) maxMtime = mtime
                }
            }
        }

        directories.forEach { walk(it, 0) }
        if (fileCount <= 0) return null
        return "$fileCount:$totalBytes:$maxMtime"
    }

    suspend fun exportSaveFoldersToZip(
        outputStream: OutputStream,
        directories: List<File>
    ): Result<SaveVaultExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val validDirs = directories.filter { it.isDirectory && it.canRead() }
            require(validDirs.isNotEmpty()) {
                "No readable save folders found. Play a game in RetroArch/standalone or add a custom save folder."
            }

            var fileCount = 0
            var totalBytes = 0L
            val seenZipPaths = HashSet<String>()

            ZipOutputStream(outputStream.buffered(BUFFER_BYTES)).use { zos ->
                validDirs.forEachIndexed { index, rootDir ->
                    val bucketPrefix = buildBucketName(rootDir, index)
                    appendDirectoryToZip(
                        zos = zos,
                        baseDir = rootDir,
                        currentDir = rootDir,
                        bucketPrefix = bucketPrefix,
                        seenZipPaths = seenZipPaths,
                        onFileAdded = { bytes ->
                            fileCount++
                            totalBytes += bytes
                        }
                    )
                }
                zos.finish()
            }

            require(fileCount > 0) { "Configured save folders exist, but contain 0 save files yet." }
            SaveVaultExportSummary(
                scannedFolderCount = validDirs.size,
                exportedFileCount = fileCount,
                totalBytes = totalBytes
            )
        }
    }

    /**
     * Restores a Save Vault `.zip` archive into [destinationRoot] with strict canonical
     * Zip-Slip path confinement (`canonicalTarget.startsWith(canonicalDestPrefix)`).
     */
    suspend fun restoreSaveFoldersFromZip(
        inputStream: InputStream,
        destinationRoot: File
    ): Result<SaveVaultRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (!destinationRoot.exists() && !destinationRoot.mkdirs()) {
                throw IllegalStateException("Cannot create restore directory: ${destinationRoot.absolutePath}")
            }
            val canonicalRootPrefix = destinationRoot.canonicalPath.trimEnd(File.separatorChar) + File.separator
            var restoredFiles = 0
            var totalBytes = 0L

            ZipInputStream(inputStream.buffered(BUFFER_BYTES)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    try {
                        if (entry.isDirectory) continue
                        val targetFile = File(destinationRoot, entry.name)
                        val canonicalTarget = targetFile.canonicalPath
                        if (!canonicalTarget.startsWith(canonicalRootPrefix)) {
                            throw SecurityException("Blocked unsafe ZIP path traversal entry: ${entry.name}")
                        }
                        targetFile.parentFile?.let { parent ->
                            if (!parent.exists()) parent.mkdirs()
                        }
                        FileOutputStream(targetFile).buffered(BUFFER_BYTES).use { out ->
                            val buffer = ByteArray(BUFFER_BYTES)
                            while (true) {
                                val read = zis.read(buffer)
                                if (read < 0) break
                                if (read > 0) {
                                    out.write(buffer, 0, read)
                                    totalBytes += read
                                }
                            }
                            out.flush()
                        }
                        restoredFiles++
                    } finally {
                        zis.closeEntry()
                    }
                }
            }

            require(restoredFiles > 0) { "Archive contained no save files to restore." }
            SaveVaultRestoreSummary(
                restoredFileCount = restoredFiles,
                totalBytes = totalBytes,
                destinationPath = destinationRoot.absolutePath
            )
        }
    }

    private fun buildBucketName(dir: File, index: Int): String {
        val parent = dir.parentFile?.name?.replace(Regex("""[^A-Za-z0-9._-]"""), "_").orEmpty()
        val self = dir.name.replace(Regex("""[^A-Za-z0-9._-]"""), "_").ifBlank { "saves_$index" }
        return if (parent.isNotEmpty() && !parent.equals("0", ignoreCase = true)) {
            "${parent}_$self"
        } else {
            self
        }
    }

    private fun appendDirectoryToZip(
        zos: ZipOutputStream,
        baseDir: File,
        currentDir: File,
        bucketPrefix: String,
        seenZipPaths: MutableSet<String>,
        depth: Int = 0,
        onFileAdded: (Long) -> Unit
    ) {
        if (depth > 6) return
        val children = currentDir.listFiles() ?: return
        val basePath = baseDir.absolutePath.trimEnd(File.separatorChar)
        for (child in children) {
            if (child.isDirectory) {
                appendDirectoryToZip(zos, baseDir, child, bucketPrefix, seenZipPaths, depth + 1, onFileAdded)
            } else if (child.isFile && child.canRead()) {
                val rel = child.absolutePath.removePrefix(basePath).trimStart(File.separatorChar).replace('\\', '/')
                if (rel.isEmpty()) continue
                val entryName = "$bucketPrefix/$rel"
                if (!seenZipPaths.add(entryName)) continue
                val entry = ZipEntry(entryName).apply {
                    time = child.lastModified()
                }
                zos.putNextEntry(entry)
                var written = 0L
                child.inputStream().buffered(BUFFER_BYTES).use { input ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read > 0) {
                            zos.write(buffer, 0, read)
                            written += read
                        }
                    }
                }
                zos.closeEntry()
                onFileAdded(written)
            }
        }
    }
}

data class DuplicateRomGroup(
    val platformId: String,
    val platformName: String,
    val canonicalTitle: String,
    val games: List<GameEntity>
)

data class LibraryHealthReport(
    val totalGamesAudited: Int,
    val missingRomGames: List<GameEntity>,
    val duplicateGroups: List<DuplicateRomGroup>,
    val orphanedArtworkFiles: List<File>,
    val orphanedArtworkBytes: Long,
    val autoCleanedStalePartCount: Int = 0
) {
    val duplicateExtraRomCount: Int
        get() = duplicateGroups.sumOf { (it.games.size - 1).coerceAtLeast(0) }

    val isHealthy: Boolean
        get() = missingRomGames.isEmpty() && duplicateGroups.isEmpty() && orphanedArtworkFiles.isEmpty()
}

object LibraryHealthDoctor {

    suspend fun auditLibraryHealth(
        context: Context?,
        allRawGames: List<GameEntity>,
        platformsById: Map<String, PlatformEntity>,
        artworkCacheDirs: List<File> = defaultArtworkCacheDirs(context),
        autoCleanedStalePartCount: Int = 0
    ): LibraryHealthReport = withContext(Dispatchers.IO) {
        val nonDemo = allRawGames.filterNot { it.isDemo }

        // 1. Missing / unreadable ROM records
        val missing = nonDemo.filter { game ->
            !RomVerifier.checkQuickAccess(context, game).isAccessible
        }

        // 2. Duplicate regional / revision dumps on the same console (excluding Disc 1..N multi-disc sets)
        val duplicateGroups = nonDemo
            .groupBy { game ->
                val normTitle = normalizeDuplicateKey(game.title)
                "${game.platformId}::$normTitle"
            }
            .mapNotNull { (_, group) ->
                if (group.size <= 1) return@mapNotNull null
                val nonMultiDisc = group.filter { extractDiscNumber(it.fileName) == null || extractDiscNumber(it.fileName) == 1 }
                if (nonMultiDisc.size <= 1) return@mapNotNull null
                val sample = nonMultiDisc.first()
                val platformName = platformsById[sample.platformId]?.shortName ?: sample.platformId.uppercase()
                DuplicateRomGroup(
                    platformId = sample.platformId,
                    platformName = platformName,
                    canonicalTitle = sample.title,
                    games = nonMultiDisc.sortedBy { it.fileName.lowercase() }
                )
            }
            .sortedBy { "${it.platformName} ${it.canonicalTitle}".lowercase() }

        // 3. Orphaned cached artwork files inside app-managed art cache directories (previewed before deletion)
        val referencedPaths = HashSet<String>(nonDemo.size * 3)
        for (game in allRawGames) {
            listOfNotNull(game.coverArtPath, game.heroArtPath, game.logoPath, game.screenshotPath).forEach { p ->
                referencedPaths += normalizeFilePathKey(p)
            }
            parseCsvPaths(game.referenceImagePathsCsv).forEach { p ->
                referencedPaths += normalizeFilePathKey(p)
            }
        }

        val orphanFiles = ArrayList<File>()
        var orphanBytes = 0L
        for (dir in artworkCacheDirs) {
            if (!dir.isDirectory || !dir.canRead()) continue
            collectRegularFiles(dir).forEach { file ->
                val key = normalizeFilePathKey(file.absolutePath)
                if (key !in referencedPaths) {
                    orphanFiles += file
                    orphanBytes += file.length().coerceAtLeast(0L)
                }
            }
        }

        LibraryHealthReport(
            totalGamesAudited = nonDemo.size,
            missingRomGames = missing,
            duplicateGroups = duplicateGroups,
            orphanedArtworkFiles = orphanFiles,
            orphanedArtworkBytes = orphanBytes,
            autoCleanedStalePartCount = autoCleanedStalePartCount
        )
    }

    suspend fun cleanMissingRomEntries(
        missingGames: List<GameEntity>,
        libraryRepository: LibraryRepository
    ): Int = withContext(Dispatchers.IO) {
        val ids = missingGames.map { it.id }.filter { it > 0L }.distinct()
        if (ids.isNotEmpty()) {
            ids.chunked(250).forEach { chunk ->
                libraryRepository.deleteGamesByIds(chunk)
            }
        }
        ids.size
    }

    suspend fun purgeOrphanedArtwork(files: List<File>): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var freedBytes = 0L
        for (file in files) {
            val size = file.length().coerceAtLeast(0L)
            if (file.isFile && file.delete()) {
                deletedCount++
                freedBytes += size
            }
        }
        deletedCount to freedBytes
    }

    fun defaultArtworkCacheDirs(context: Context?): List<File> {
        if (context == null) return emptyList()
        return listOf(
            File(context.filesDir, "artwork"),
            File(context.filesDir, "scraped_art"),
            File(context.filesDir, "scraped_media"),
            File(context.filesDir, "reference_maps")
        )
    }

    private fun normalizeDuplicateKey(title: String): String =
        title.lowercase()
            .replace(Regex("""[\(\[][^\)\]]*[\)\]]"""), "")
            .replace(Regex("""[^a-z0-9]+"""), "")
            .trim()

    private fun normalizeFilePathKey(raw: String): String {
        val f = File(raw.trim())
        return runCatching { f.canonicalPath }.getOrDefault(f.absolutePath)
    }

    private fun collectRegularFiles(dir: File, depth: Int = 0): List<File> {
        if (depth > 4) return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        val out = ArrayList<File>()
        for (child in children) {
            if (child.isDirectory) {
                out += collectRegularFiles(child, depth + 1)
            } else if (child.isFile) {
                out += child
            }
        }
        return out
    }
}
