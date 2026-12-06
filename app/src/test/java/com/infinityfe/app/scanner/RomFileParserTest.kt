package com.infinityfe.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Test

class RomFileParserTest {

    @Test
    fun m3uHidesReferencedMultiDiscImages() {
        val entries = listOf(
            ScannedFileEntry(
                name = "Metal Gear Solid (USA).m3u",
                readText = {
                    """
                    # Multi-disc playlist
                    Metal Gear Solid (USA) (Disc 1).chd
                    Metal Gear Solid (USA) (Disc 2).chd
                    """.trimIndent()
                }
            ),
            ScannedFileEntry(name = "Metal Gear Solid (USA) (Disc 1).chd"),
            ScannedFileEntry(name = "Metal Gear Solid (USA) (Disc 2).chd"),
            ScannedFileEntry(name = "Castlevania - Symphony of the Night (USA).chd")
        )

        val playable = RomFileParser.filterPlayableEntries(entries, setOf("m3u", "chd", "cue", "bin"))
        assertEquals(
            listOf("Metal Gear Solid (USA).m3u", "Castlevania - Symphony of the Night (USA).chd"),
            playable.map { it.name }
        )
    }

    @Test
    fun cueHidesReferencedBinTracksAndDotfiles() {
        val entries = listOf(
            ScannedFileEntry(
                name = "Tekken 3 (USA).cue",
                readText = {
                    """
                    FILE "Tekken 3 (USA) (Track 1).bin" BINARY
                      TRACK 01 MODE2/2352
                        INDEX 01 00:00:00
                    FILE "Tekken 3 (USA) (Track 2).bin" BINARY
                      TRACK 02 AUDIO
                        INDEX 01 00:00:00
                    """.trimIndent()
                }
            ),
            ScannedFileEntry(name = "Tekken 3 (USA) (Track 1).bin"),
            ScannedFileEntry(name = "Tekken 3 (USA) (Track 2).bin"),
            ScannedFileEntry(name = "._Tekken 3 (USA).cue"),
            ScannedFileEntry(name = "readme.txt")
        )

        val playable = RomFileParser.filterPlayableEntries(entries, setOf("cue", "bin"))
        assertEquals(listOf("Tekken 3 (USA).cue"), playable.map { it.name })
    }

    @Test
    fun gdiHidesReferencedTrackFiles() {
        val entries = listOf(
            ScannedFileEntry(
                name = "Sonic Adventure (USA).gdi",
                readText = {
                    """
                    3
                    1 0 4 2352 track01.bin 0
                    2 450 0 2352 "track02.raw" 0
                    3 45000 4 2352 track03.bin 0
                    """.trimIndent()
                }
            ),
            ScannedFileEntry(name = "track01.bin"),
            ScannedFileEntry(name = "track02.raw"),
            ScannedFileEntry(name = "track03.bin")
        )

        val playable = RomFileParser.filterPlayableEntries(entries, setOf("gdi", "bin", "raw", "chd"))
        assertEquals(listOf("Sonic Adventure (USA).gdi"), playable.map { it.name })
    }
}
