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

    @Test
    fun `unmounted MicroSD volume and unavailable storage roots are protected from stale pruning`() {
        val internalPruned = sampleGame(id = 10L).copy(
            uniqueKey = "snes:/storage/emulated/0/ROMs/snes/Deleted.sfc",
            romPath = "/storage/emulated/0/ROMs/snes/Deleted.sfc"
        )
        val sdCardSlowMount = sampleGame(id = 20L).copy(
            uniqueKey = "snes:/storage/1A2B-3C4D/ROMs/snes/Chrono Trigger.sfc",
            romPath = "/storage/1A2B-3C4D/ROMs/snes/Chrono Trigger.sfc"
        )
        val safUnmounted = sampleGame(id = 30L).copy(
            uniqueKey = "ps2:content://com.android.externalstorage.documents/tree/9F00-1122%3AROMs/document/FFX.chd",
            romPath = null,
            romUri = "content://com.android.externalstorage.documents/tree/9F00-1122%3AROMs/document/FFX.chd"
        )

        // While MicroSD /storage/1A2B-3C4D and SAF tree 9F00-1122 are unmounted, only internalPruned is deleted
        val staleWhileUnmounted = IncrementalScanPlanner.computeStaleGameIds(
            existingGames = listOf(internalPruned, sdCardSlowMount, safUnmounted),
            activeUniqueKeys = emptySet(),
            unavailableUriPrefixes = listOf("content://com.android.externalstorage.documents/tree/9F00-1122%3AROMs"),
            isRemovableVolumeMounted = { vol -> vol != "/storage/1A2B-3C4D" }
        )
        assertEquals(listOf(10L), staleWhileUnmounted)

        // Once MicroSD mounts and the file is genuinely gone, it becomes eligible for stale pruning
        val staleOnceMounted = IncrementalScanPlanner.computeStaleGameIds(
            existingGames = listOf(sdCardSlowMount),
            activeUniqueKeys = emptySet(),
            isRemovableVolumeMounted = { true }
        )
        assertEquals(listOf(20L), staleOnceMounted)
    }

    @Test
    fun `findMovedRomCandidate matches by fileName and fileSizeBytes when old path is gone`() {
        val oldInternalRecord = sampleGame(id = 55L, size = 4_194_304L).copy(
            uniqueKey = "snes:/storage/emulated/0/ROMs/snes/Super Metroid.sfc",
            romPath = "/storage/emulated/0/ROMs/snes/Super Metroid.sfc",
            fileName = "Super Metroid.sfc",
            isFavorite = true,
            playtimeSeconds = 7_200L,
            launchCount = 12,
            notes = "100% items run"
        )
        val movedToSdEntry = ScannedFileEntry(
            name = "Super Metroid.sfc",
            fullPath = "/storage/1A2B-3C4D/ROMs/snes/Super Metroid.sfc",
            uriString = null,
            sizeBytes = 4_194_304L,
            lastModifiedMs = 1710000000000L
        )

        // Matches moved record when old path is no longer on disk
        val matched = IncrementalScanPlanner.findMovedRomCandidate(
            entry = movedToSdEntry,
            existingPlatformGames = listOf(oldInternalRecord),
            claimedUniqueKeys = emptySet(),
            isExistingRomPresentOnDisk = { false }
        )
        assertEquals(55L, matched?.id)
        assertEquals(7_200L, matched?.playtimeSeconds)
        assertTrue(matched?.isFavorite == true)

        // Does NOT hijack an existing duplicate copy if the original file is still present on disk
        val duplicateWhileOriginalExists = IncrementalScanPlanner.findMovedRomCandidate(
            entry = movedToSdEntry,
            existingPlatformGames = listOf(oldInternalRecord),
            claimedUniqueKeys = emptySet(),
            isExistingRomPresentOnDisk = { true }
        )
        org.junit.Assert.assertNull(duplicateWhileOriginalExists)
    }

    @Test
    fun `collapseRegionClones selects preferred region and never hides favorited dumps`() {
        val eur = sampleGame(id = 1L).copy(
            uniqueKey = "snes:ct_eur",
            title = "Chrono Trigger (Europe)",
            fileName = "Chrono Trigger (Europe).sfc",
            region = "Europe"
        )
        val usa = sampleGame(id = 2L).copy(
            uniqueKey = "snes:ct_usa",
            title = "Chrono Trigger (USA)",
            fileName = "Chrono Trigger (USA).sfc",
            region = "USA"
        )
        val jpn = sampleGame(id = 3L).copy(
            uniqueKey = "snes:ct_jpn",
            title = "Chrono Trigger (Japan)",
            fileName = "Chrono Trigger (Japan).sfc",
            region = "Japan"
        )

        val collapsedUsaFirst = com.infinityfe.app.data.db.collapseRegionClones(
            games = listOf(eur, jpn, usa),
            preferredRegionOrder = listOf("USA", "EUROPE", "JAPAN")
        )
        assertEquals(1, collapsedUsaFirst.size)
        assertEquals(2L, collapsedUsaFirst.single().id)

        // If user favorited the Japan translation dump, it wins over unplayed USA clone
        val favJpn = jpn.copy(isFavorite = true)
        val collapsedPreservesFavorite = com.infinityfe.app.data.db.collapseRegionClones(
            games = listOf(eur, favJpn, usa),
            preferredRegionOrder = listOf("USA", "EUROPE", "JAPAN")
        )
        assertEquals(3L, collapsedPreservesFavorite.single().id)
    }
}
