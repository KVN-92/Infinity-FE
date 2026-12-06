package com.infinityfe.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalMediaImporterTest {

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
}
