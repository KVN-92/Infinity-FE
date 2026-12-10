package com.infinityfe.app.data

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.canonicalRomPath
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.db.mergeScannedGame
import com.infinityfe.app.data.db.normalizeLexicalPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizationRegressionTest {

    private fun game(
        id: Long,
        platformId: String = "psx",
        title: String,
        romPath: String,
        fileName: String = romPath.substringAfterLast('/'),
        isFavorite: Boolean = false,
        playtimeSeconds: Long = 0L,
        coverArtPath: String? = null,
        emulatorOverrideId: String? = null,
        fileSizeBytes: Long = 1024L
    ) = GameEntity(
        id = id,
        platformId = platformId,
        uniqueKey = "$platformId:$romPath",
        title = title,
        sortTitle = title,
        romPath = romPath,
        fileName = fileName,
        isFavorite = isFavorite,
        playtimeSeconds = playtimeSeconds,
        coverArtPath = coverArtPath,
        emulatorOverrideId = emulatorOverrideId,
        fileSizeBytes = fileSizeBytes
    )

    @Test
    fun normalizeLexicalPathResolvesDotSegmentsAndSlashesWithoutIo() {
        assertEquals(
            "/storage/emulated/0/ROMs/psx/Metal Gear Solid.chd",
            normalizeLexicalPath("/storage/emulated/0//ROMs/./snes/../psx/Metal Gear Solid.chd")
        )
        assertEquals(
            "/storage/emulated/0/ROMs",
            normalizeLexicalPath("/storage/emulated/0/ROMs/")
        )
        assertEquals(
            "content://com.android.externalstorage.documents/tree/primary%3AROMs/document/1",
            normalizeLexicalPath("content://com.android.externalstorage.documents/tree/primary%3AROMs/document/1")
        )
        assertEquals(
            "roms/snes/chrono.sfc",
            normalizeLexicalPath("roms\\snes\\.\\chrono.sfc")
        )
    }

    @Test
    fun deduplicateGameListCollapsesDuplicatesMultiDiscAndCueCompanions() {
        val input = listOf(
            game(1, title = "Final Fantasy VII (Disc 1)", romPath = "/roms/psx/Final Fantasy VII (Disc 1).chd"),
            game(2, title = "Final Fantasy VII (Disc 2)", romPath = "/roms/psx/Final Fantasy VII (Disc 2).chd"),
            game(3, title = "Final Fantasy VII", romPath = "/roms/psx/Final Fantasy VII.m3u", isFavorite = true),
            game(4, title = "Castlevania", romPath = "/roms/psx/Castlevania.cue"),
            game(5, title = "Castlevania", romPath = "/roms/psx/Castlevania.bin"),
            game(6, title = "Castlevania", romPath = "/roms/psx/./Castlevania.cue"),
            game(7, platformId = "snes", title = "Super Metroid", romPath = "/roms/snes/Super Metroid.sfc")
        )

        val deduped = deduplicateGameList(input)

        assertEquals(3, deduped.size)
        val titles = deduped.map { it.fileName }
        assertTrue("M3U should beat individual discs", "Final Fantasy VII.m3u" in titles)
        assertTrue("CUE should suppress BIN companion and normalized dup", "Castlevania.cue" in titles)
        assertTrue("SNES game should remain", "Super Metroid.sfc" in titles)
        assertEquals(
            "psx:/roms/psx/Castlevania.cue",
            canonicalRomPath(game(6, title = "Castlevania", romPath = "/roms/psx/./Castlevania.cue"))
        )
    }

    @Test
    fun mergeScannedGamePreservesUserMetadataAndOverridesWhileRefreshingFileData() {
        val existing = game(
            id = 42L,
            platformId = "snes",
            title = "Chrono Trigger (Custom)",
            romPath = "/roms/snes/Chrono Trigger.sfc",
            isFavorite = true,
            playtimeSeconds = 11_100L,
            coverArtPath = "/media/snes/chrono_cover.jpg",
            emulatorOverrideId = "retroarch_snes9x",
            fileSizeBytes = 4096L
        ).copy(
            notes = "Beat Lavos",
            isHidden = true,
            launchCount = 7,
            lastPlayedAt = 999_000L,
            synopsis = "Classic JRPG",
            developer = "Square",
            releaseDate = "1995",
            genre = "RPG"
        )

        val incoming = game(
            id = 0L,
            platformId = "snes",
            title = "Chrono Trigger",
            romPath = "/roms/snes/Chrono Trigger (USA).sfc",
            fileSizeBytes = 4_194_304L
        ).copy(
            region = "USA",
            romUri = "content://roms/chrono"
        )

        val merged = mergeScannedGame(existing, incoming)

        assertEquals(42L, merged.id)
        assertEquals("Chrono Trigger (Custom)", merged.title)
        assertTrue(merged.isFavorite)
        assertTrue(merged.isHidden)
        assertEquals(11_100L, merged.playtimeSeconds)
        assertEquals(7, merged.launchCount)
        assertEquals(999_000L, merged.lastPlayedAt)
        assertEquals("/media/snes/chrono_cover.jpg", merged.coverArtPath)
        assertEquals("retroarch_snes9x", merged.emulatorOverrideId)
        assertEquals("Beat Lavos", merged.notes)
        assertEquals("Classic JRPG", merged.synopsis)
        assertEquals("Square", merged.developer)
        assertEquals("1995", merged.releaseDate)
        assertEquals("RPG", merged.genre)
        assertEquals("/roms/snes/Chrono Trigger (USA).sfc", merged.romPath)
        assertEquals("content://roms/chrono", merged.romUri)
        assertEquals(4_194_304L, merged.fileSizeBytes)
        assertEquals("USA", merged.region)
    }
}
