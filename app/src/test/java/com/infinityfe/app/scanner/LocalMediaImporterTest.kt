package com.infinityfe.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalMediaImporterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parsesEmulationStationGamelistXml() {
        val xml = """
            <?xml version="1.0"?>
            <gameList>
              <game>
                <path>./Super Metroid (USA).sfc</path>
                <name>Super Metroid</name>
                <desc>Explore Planet Zebes.</desc>
                <developer>Nintendo R&amp;D1</developer>
                <publisher>Nintendo</publisher>
                <releasedate>19940319T000000</releasedate>
                <genre>Action</genre>
                <players>1</players>
                <rating>0.95</rating>
              </game>
            </gameList>
        """.trimIndent()

        val map = LocalMediaImporter.parseGamelistXml(xml)
        val entry = map["super metroid (usa).sfc"]
        assertNotNull(entry)
        assertEquals("Super Metroid", entry?.title)
        assertEquals("Explore Planet Zebes.", entry?.synopsis)
        assertEquals("Nintendo R&D1", entry?.developer)
        assertEquals("1994-03-19", entry?.releaseDate)
        assertEquals(0.95f, entry?.rating ?: 0f, 0.001f)
    }

    @Test
    fun discoversLocalArtworkInsideConfiguredMediaRoot() {
        val mediaRoot = tempFolder.newFolder("scraped_media")
        val stem = "Super Metroid (USA)"
        val cover = File(mediaRoot, "snes/covers/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }
        val fanart = File(mediaRoot, "snes/fanart/$stem.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(4, 5, 6))
        }
        val marquee = File(mediaRoot, "snes/marquees/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(7, 8, 9))
        }
        val screenshot = File(mediaRoot, "snes/screenshots/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(10, 11, 12))
        }

        val art = LocalMediaImporter.discoverLocalArtwork(
            romDir = null,
            romRootDir = null,
            platformFolderAliases = listOf("snes", "sfc"),
            stem = stem,
            mediaRootDir = mediaRoot
        )

        assertEquals(cover.absolutePath, art.coverPath)
        assertEquals(fanart.absolutePath, art.heroPath)
        assertEquals(marquee.absolutePath, art.logoPath)
        assertEquals(screenshot.absolutePath, art.screenshotPath)
    }

    @Test
    fun posixMediaIndexMatchesDiscoveredArtworkAndSkipsZeroByteFiles() {
        val mediaRoot = tempFolder.newFolder("scraped_media_idx")
        val stem = "Chrono Trigger (USA)"
        val coverPng = File(mediaRoot, "snes/covers/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }
        File(mediaRoot, "snes/covers/$stem.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(4, 5))
        }
        val emptyFanart = File(mediaRoot, "snes/fanart/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf())
        }
        val marquee = File(mediaRoot, "snes/marquees/$stem.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(9, 9))
        }

        val index = LocalMediaImporter.buildPosixMediaIndex(
            romDir = null,
            romRootDir = null,
            platformFolderAliases = listOf("snes", "sfc"),
            mediaRootDir = mediaRoot
        )
        val lookup = index.lookup(stem.lowercase())

        assertEquals(coverPng.absolutePath, lookup.coverPath)
        assertEquals(null, lookup.heroPath)
        assertEquals(marquee.absolutePath, lookup.logoPath)
        assertEquals(emptyFanart.length(), 0L)
    }
}
