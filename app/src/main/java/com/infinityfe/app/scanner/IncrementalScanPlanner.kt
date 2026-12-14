package com.infinityfe.app.scanner

import com.infinityfe.app.data.db.GameEntity
import java.io.File

object IncrementalScanPlanner {

    const val DEFAULT_DELETE_CHUNK_SIZE = 500
    private val REMOVABLE_VOLUME_PREFIX_REGEX = Regex("""^(/storage/[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4})(?:/.*)?$""")

    fun isGameUnchanged(
        existing: GameEntity,
        entry: ScannedFileEntry,
        forceFullRescan: Boolean,
        autoImportLocalMedia: Boolean,
        existingCoverStillPresent: Boolean
    ): Boolean {
        if (forceFullRescan) return false
        if (existing.romPath != entry.fullPath ||
            existing.romUri != entry.uriString ||
            existing.fileName != entry.name
        ) {
            return false
        }
        if (entry.sizeBytes <= 0L && entry.lastModifiedMs <= 0L) {
            return false
        }
        if (entry.sizeBytes > 0L && existing.fileSizeBytes != entry.sizeBytes) {
            return false
        }
        if (entry.lastModifiedMs > 0L && existing.fileLastModifiedMs != entry.lastModifiedMs) {
            return false
        }
        if (autoImportLocalMedia && (existing.coverArtPath.isNullOrBlank() || !existingCoverStillPresent)) {
            return false
        }
        return true
    }

    /**
     * Protects games residing on temporarily unmounted removable MicroSD cards or unreadable
     * configured storage roots from being pruned during boot or quick scans.
     */
    fun isGameOnUnavailableStorageRoot(
        game: GameEntity,
        unavailablePosixPrefixes: Collection<String>,
        unavailableUriPrefixes: Collection<String>,
        isRemovableVolumeMounted: (String) -> Boolean = ::defaultIsRemovableVolumeMounted
    ): Boolean {
        val path = game.romPath?.trim().orEmpty()
        if (path.isNotEmpty()) {
            for (prefix in unavailablePosixPrefixes) {
                val cleanPrefix = prefix.trim().trimEnd('/')
                if (cleanPrefix.isNotEmpty() && (path == cleanPrefix || path.startsWith("$cleanPrefix/"))) {
                    return true
                }
            }
            val volMatch = REMOVABLE_VOLUME_PREFIX_REGEX.matchEntire(path)
            if (volMatch != null) {
                val volumeRoot = volMatch.groupValues[1]
                if (!isRemovableVolumeMounted(volumeRoot)) {
                    return true
                }
            }
        }

        val uri = game.romUri?.trim().orEmpty()
        if (uri.isNotEmpty()) {
            for (uriPrefix in unavailableUriPrefixes) {
                val cleanUri = uriPrefix.trim()
                if (cleanUri.isNotEmpty() && uri.startsWith(cleanUri, ignoreCase = true)) {
                    return true
                }
            }
        }
        return false
    }

    private fun defaultIsRemovableVolumeMounted(volumeRoot: String): Boolean {
        val dir = File(volumeRoot)
        return dir.isDirectory && dir.canRead() && !dir.list().isNullOrEmpty()
    }

    fun computeStaleGameIds(
        existingGames: List<GameEntity>,
        activeUniqueKeys: Set<String>,
        unavailablePosixPrefixes: Collection<String> = emptyList(),
        unavailableUriPrefixes: Collection<String> = emptyList(),
        isRemovableVolumeMounted: (String) -> Boolean = ::defaultIsRemovableVolumeMounted
    ): List<Long> {
        return existingGames
            .filter { game ->
                !game.isDemo &&
                    game.uniqueKey !in activeUniqueKeys &&
                    !isGameOnUnavailableStorageRoot(
                        game = game,
                        unavailablePosixPrefixes = unavailablePosixPrefixes,
                        unavailableUriPrefixes = unavailableUriPrefixes,
                        isRemovableVolumeMounted = isRemovableVolumeMounted
                    )
            }
            .map { it.id }
    }

    /**
     * Finds a moved ROM record in the same platform matching `(fileName, fileSizeBytes)` whose
     * previous path is no longer present on disk, preserving user playtime, favorites, backlog
     * status, custom metadata, and scraped artwork across Internal <-> MicroSD moves.
     */
    fun findMovedRomCandidate(
        entry: ScannedFileEntry,
        existingPlatformGames: List<GameEntity>,
        claimedUniqueKeys: Set<String>,
        isExistingRomPresentOnDisk: (GameEntity) -> Boolean
    ): GameEntity? {
        return existingPlatformGames.firstOrNull { candidate ->
            !candidate.isDemo &&
                candidate.uniqueKey !in claimedUniqueKeys &&
                candidate.fileName.equals(entry.name, ignoreCase = true) &&
                (candidate.fileSizeBytes <= 0L || entry.sizeBytes <= 0L || candidate.fileSizeBytes == entry.sizeBytes) &&
                !isExistingRomPresentOnDisk(candidate)
        }
    }

    fun parseDirectoryFingerprintMap(fingerprint: String?): Map<String, Long> {
        if (fingerprint.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Long>()
        for (token in fingerprint.split('|')) {
            val eqIdx = token.lastIndexOf('=')
            if (eqIdx <= 0) continue
            val key = token.substring(0, eqIdx)
            val mtime = token.substring(eqIdx + 1).toLongOrNull() ?: continue
            result[key] = mtime
        }
        return result
    }

    fun encodeDirectoryFingerprintMap(entries: Map<String, Long>): String =
        entries.entries
            .sortedBy { it.key }
            .joinToString("|") { "${it.key}=${it.value}" }

    fun chunkIdsForDeletion(
        ids: List<Long>,
        chunkSize: Int = DEFAULT_DELETE_CHUNK_SIZE
    ): List<List<Long>> {
        if (ids.isEmpty()) return emptyList()
        return ids.chunked(chunkSize.coerceAtLeast(1))
    }
}
