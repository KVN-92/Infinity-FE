package com.infinityfe.app.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RomNameParserTest {

    @Test
    fun parsesNoIntroTitleRegionAndRevision() {
        val parsed = RomNameParser.parseFilename("Chrono Trigger (USA) (Rev 1).sfc")
        assertEquals("Chrono Trigger", parsed.title)
        assertEquals("Chrono Trigger", parsed.sortTitle)
        assertEquals("USA", parsed.region)
        assertEquals("Rev 1", parsed.revision)
        assertEquals("Chrono Trigger (USA) (Rev 1)", parsed.rawStem)
    }

    @Test
    fun normalizesLeadingArticlesAndSortKey() {
        val parsed = RomNameParser.parseFilename("Legend of Zelda, The - A Link to the Past (USA, Europe) [!].sfc")
        assertEquals("The Legend of Zelda - A Link to the Past", parsed.title)
        assertEquals("Legend of Zelda - A Link to the Past", parsed.sortTitle)
        assertEquals("USA, Europe", parsed.region)
        assertNull(parsed.revision)
    }

    @Test
    fun preservesDiscNumberWhenStandalone() {
        val parsed = RomNameParser.parseFilename("Final Fantasy VII (USA) (Disc 2).chd")
        assertEquals("Final Fantasy VII (Disc 2)", parsed.title)
        assertEquals("USA", parsed.region)
    }

    @Test
    fun replacesUnderscoresAndCleansWhitespace() {
        val parsed = RomNameParser.parseFilename("Super_Mario_64_(Japan)_(v1.2).z64")
        assertEquals("Super Mario 64", parsed.title)
        assertEquals("Japan", parsed.region)
        assertEquals("v1.2", parsed.revision)
    }
}
