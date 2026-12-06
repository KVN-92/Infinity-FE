package com.infinityfe.app.scanner

import com.infinityfe.app.data.db.GameEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncrementalScanPlannerTest {

    private fun sampleGame(
        id: Long = 1L,
        size: Long = 4096L,
        mtime: Long = 1700000000000L,
        cover: String? = "/media/snes/covers/Super Metroid.png",
        isDemo: Boolean = false
    ) = GameEntity(
        id = id,
        platformId = "snes",
        uniqueKey = "snes:/roms/snes/Super Metroid.sfc",
        title = "Super Metroid",
        sortTitle = "Super Metroid",
        romPath = "/roms/snes/Super Metroid.sfc",
        fileName = "Super Metroid.sfc",
        isDemo = isDemo,
        coverArtPath = cover,
        fileSizeBytes = size,
        fileLastModifiedMs = mtime
    )

    private fun sampleEntry(
        size: Long = 4096L,
        mtime: Long = 1700000000000L
    ) = ScannedFileEntry(
        name = "Super Metroid.sfc",
        fullPath = "/roms/snes/Super Metroid.sfc",
        uriString = null,
        sizeBytes = size,
        lastModifiedMs = mtime
    )

    @Test
    fun `isGameUnchanged detects identical fingerprints, size changes, mtime changes, forceFullRescan, and missing artwork`() {
        val game = sampleGame()
        val matchingEntry = sampleEntry()

        assertTrue(
            IncrementalScanPlanner.isGameUnchanged(
                existing = game,
                entry = matchingEntry,
                forceFullRescan = false,
                autoImportLocalMedia = true,
                existingCoverStillPresent = true
            )
        )

        assertFalse(
            IncrementalScanPlanner.isGameUnchanged(
                existing = game,
                entry = matchingEntry,
                forceFullRescan = true,
                autoImportLocalMedia = true,
                existingCoverStillPresent = true
            )
        )

        assertFalse(
            IncrementalScanPlanner.isGameUnchanged(
                existing = game,
                entry = sampleEntry(size = 8192L),
                forceFullRescan = false,
                autoImportLocalMedia = true,
                existingCoverStillPresent = true
            )
        )

        assertFalse(
            IncrementalScanPlanner.isGameUnchanged(
                existing = game,
                entry = sampleEntry(mtime = 1700000005000L),
                forceFullRescan = false,
                autoImportLocalMedia = true,
                existingCoverStillPresent = true
            )
        )

        assertFalse(
            IncrementalScanPlanner.isGameUnchanged(
                existing = game,
                entry = matchingEntry,
                forceFullRescan = false,
                autoImportLocalMedia = true,
                existingCoverStillPresent = false
            )
        )

        assertTrue(
            IncrementalScanPlanner.isGameUnchanged(
                existing = sampleGame(cover = null),
                entry = matchingEntry,
                forceFullRescan = false,
                autoImportLocalMedia = false,
                existingCoverStillPresent = false
            )
        )

        assertFalse(
            IncrementalScanPlanner.isGameUnchanged(
                existing = sampleGame(size = 0L, mtime = 0L),
                entry = sampleEntry(size = 0L, mtime = 0L),
                forceFullRescan = false,
                autoImportLocalMedia = false,
                existingCoverStillPresent = false
            )
        )
    }

    @Test
    fun `computeStaleGameIds filters out active and demo items, and chunkIdsForDeletion obeys SQLite bind limits`() {
        val existing = listOf(
            sampleGame(id = 1L).copy(uniqueKey = "k1"),
            sampleGame(id = 2L).copy(uniqueKey = "k2"),
            sampleGame(id = 3L, isDemo = true).copy(uniqueKey = "demo_k3")
        )
        val stale = IncrementalScanPlanner.computeStaleGameIds(existing, activeUniqueKeys = setOf("k1"))
        assertEquals(listOf(2L), stale)

        val largeIds = (1L..1250L).toList()
        val chunks = IncrementalScanPlanner.chunkIdsForDeletion(largeIds, chunkSize = 500)
        assertEquals(listOf(500, 500, 250), chunks.map { it.size })
        assertEquals(largeIds, chunks.flatten())
        assertTrue(IncrementalScanPlanner.chunkIdsForDeletion(emptyList()).isEmpty())
    }
}
