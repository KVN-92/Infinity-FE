package com.infinityfe.app.scanner

import com.infinityfe.app.data.db.GameEntity

object IncrementalScanPlanner {

    const val DEFAULT_DELETE_CHUNK_SIZE = 500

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

    fun computeStaleGameIds(
        existingGames: List<GameEntity>,
        activeUniqueKeys: Set<String>
    ): List<Long> {
        return existingGames
            .filter { !it.isDemo && it.uniqueKey !in activeUniqueKeys }
            .map { it.id }
    }

    fun chunkIdsForDeletion(
        ids: List<Long>,
        chunkSize: Int = DEFAULT_DELETE_CHUNK_SIZE
    ): List<List<Long>> {
        if (ids.isEmpty()) return emptyList()
        return ids.chunked(chunkSize.coerceAtLeast(1))
    }
}
