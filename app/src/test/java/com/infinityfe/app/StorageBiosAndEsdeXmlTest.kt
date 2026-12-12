package com.infinityfe.app

import com.infinityfe.app.data.db.GameEntity
import com.infinityfe.app.data.db.deduplicateGameList
import com.infinityfe.app.data.db.findMultiDiscSiblings
import com.infinityfe.app.emulator.BiosReadinessChecker
import com.infinityfe.app.emulator.BiosReadinessState
import com.infinityfe.app.emulator.RaRomHashChecker
import com.infinityfe.app.emulator.RaRomHashStatus
import com.infinityfe.app.scanner.EsdeGamelistXmlCodec
import com.infinityfe.app.scanner.LocalMediaImporter
import com.infinityfe.app.storage.SaveVaultManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StorageBiosAndEsdeXmlTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `findMultiDiscSiblings resolves Disc 1 to 3 in same directory while suppressing raw bin tracks`() {
        val disc1Cue = discGame(1L, "Final Fantasy VII (USA) (Disc 1).cue")
        val disc1Bin = discGame(2L, "Final Fantasy VII (USA) (Disc 1).bin")
        val disc2Cue = discGame(3L, "Final Fantasy VII (USA) (Disc 2).cue")
        val disc3Cue = discGame(4L, "Final Fantasy VII (USA) (Disc 3).cue")
        val unrelated = discGame(5L, "Metal Gear Solid (USA) (Disc 1).cue")

        val rawPlatformGames = listOf(disc1Cue, disc1Bin, disc2Cue, disc3Cue, unrelated)
        val deduped = deduplicateGameList(rawPlatformGames)
        assertEquals(listOf(1L, 5L), deduped.map { it.id })

        val siblings = findMultiDiscSiblings(disc1Cue, rawPlatformGames)
        assertEquals(3, siblings.size)
        assertEquals(listOf(1, 2, 3), siblings.map { it.discNumber })
        assertEquals(
            listOf(
                "Final Fantasy VII (USA) (Disc 1).cue",
                "Final Fantasy VII (USA) (Disc 2).cue",
                "Final Fantasy VII (USA) (Disc 3).cue"
            ),
            siblings.map { it.fileName }
        )
    }

    @Test
    fun `SaveVaultManager exports and restores save folders cleanly and rejects Zip-Slip traversal entries`() = runBlocking {
        val savesDir = tempFolder.newFolder("RetroArch", "saves")
        File(savesDir, "Chrono Trigger.srm").writeText("SAVE_DATA_PAYLOAD_CT")
        val subDir = File(savesDir, "snes9x").apply { mkdirs() }
        File(subDir, "EarthBound.srm").writeText("SAVE_DATA_PAYLOAD_EB")

        val zipBuffer = ByteArrayOutputStream()
        val exportSummary = SaveVaultManager.exportSaveFoldersToZip(
            outputStream = zipBuffer,
            directories = listOf(savesDir)
        ).getOrThrow()

        assertEquals(1, exportSummary.scannedFolderCount)
        assertEquals(2, exportSummary.exportedFileCount)
        assertTrue(exportSummary.totalBytes > 0L)

        val restoreDest = tempFolder.newFolder("RestoredVault")
        val restoreSummary = SaveVaultManager.restoreSaveFoldersFromZip(
            inputStream = ByteArrayInputStream(zipBuffer.toByteArray()),
            destinationRoot = restoreDest
        ).getOrThrow()

        assertEquals(2, restoreSummary.restoredFileCount)
        val restoredFiles = restoreDest.walkTopDown().filter { it.isFile }.toList()
        assertEquals(2, restoredFiles.size)
        assertTrue(restoredFiles.any { it.name == "Chrono Trigger.srm" && it.readText() == "SAVE_DATA_PAYLOAD_CT" })

        // Craft malicious Zip-Slip archive with ../evil.srm traversal
        val maliciousBytes = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zos ->
                zos.putNextEntry(ZipEntry("../../outside_root_evil.srm"))
                zos.write("EVIL".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()

        val confineRoot = tempFolder.newFolder("ConfinedTarget")
        val slipResult = SaveVaultManager.restoreSaveFoldersFromZip(
            inputStream = ByteArrayInputStream(maliciousBytes),
            destinationRoot = confineRoot
        )
        assertTrue("Zip-Slip traversal entry must be rejected", slipResult.isFailure)
        assertTrue(slipResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `BiosReadinessChecker detects ready, missing, and non-BIOS consoles and RaRomHashChecker parses GameID JSON`() {
        val biosDir = tempFolder.newFolder("RetroArchSystem")
        File(biosDir, "scph5501.bin").writeBytes(ByteArray(64) { 0x1A })

        val report = BiosReadinessChecker.scanAllPlatforms(
            platformIds = listOf("psx", "dreamcast", "snes"),
            biosDirectories = listOf(biosDir)
        )

        assertEquals(BiosReadinessState.READY, report.getValue("psx").state)
        assertTrue(report.getValue("psx").matchedFiles.contains("scph5501.bin"))
        assertEquals(BiosReadinessState.MISSING, report.getValue("dreamcast").state)
        assertEquals(BiosReadinessState.NOT_REQUIRED, report.getValue("snes").state)

        val verified = RaRomHashChecker.parseDoRequestGameIdJson("""{"Success":true,"GameID":1446}""")
        assertEquals(RaRomHashStatus.VerifiedMatch(1446), verified)

        val unrecognized = RaRomHashChecker.parseDoRequestGameIdJson("""{"Success":true,"GameID":0}""")
        assertEquals(RaRomHashStatus.UnrecognizedDump, unrecognized)

        val malformed = RaRomHashChecker.parseDoRequestGameIdJson("not-json")
        assertTrue(malformed is RaRomHashStatus.CheckUnavailable)
    }

    @Test
    fun `EsdeGamelistXmlCodec exports ES-DE gamelist XML with favorites, genres, and dates parseable by GamelistXmlParser`() {
        val game = GameEntity(
            id = 7L,
            platformId = "snes",
            uniqueKey = "snes:/roms/snes/Super Metroid.sfc",
            title = "Super Metroid & Zebes",
            sortTitle = "super metroid & zebes",
            romPath = "/roms/snes/Super Metroid.sfc",
            fileName = "Super Metroid.sfc",
            isFavorite = true,
            synopsis = "Explore Planet Zebes <1994>.",
            developer = "Nintendo R&D1",
            publisher = "Nintendo",
            releaseDate = "1994",
            genre = "Action / Adventure",
            players = "1",
            rating = 4.5f,
            launchCount = 5,
            playtimeSeconds = 3600L
        )

        val xml = EsdeGamelistXmlCodec.buildPlatformGamelistXml(listOf(game))
        assertTrue(xml.contains("<favorite>true</favorite>"))
        assertTrue(xml.contains("<releasedate>19940101T000000</releasedate>"))
        assertTrue(xml.contains("Super Metroid &amp; Zebes"))

        val parsedMap = LocalMediaImporter.parseGamelistXml(xml)
        val entry = parsedMap["super metroid.sfc"]
        assertTrue("Expected LocalMediaImporter to parse exported ES-DE XML", entry != null)
        assertEquals("Super Metroid & Zebes", entry!!.title)
        assertEquals("Action / Adventure", entry.genre)
        assertTrue(entry.isFavorite)
    }

    private fun discGame(id: Long, fileName: String): GameEntity = GameEntity(
        id = id,
        platformId = "psx",
        uniqueKey = "psx:/roms/psx/$fileName",
        title = "Final Fantasy VII",
        sortTitle = "final fantasy vii",
        romPath = "/roms/psx/$fileName",
        fileName = fileName
    )
}
