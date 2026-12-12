package com.infinityfe.app.scraper

import com.infinityfe.app.romm.RommRom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RommArtworkScraperTest {

    @Test
    fun normalizeLookupKeyUnifiesLeadingAndTrailingArticlesAndPunctuation() {
        val noIntro = RommArtworkScraper.normalizeLookupKey(
            "Legend of Zelda, The - A Link to the Past (USA) (Rev 1) [!]"
        )
        val natural = RommArtworkScraper.normalizeLookupKey(
            "The Legend of Zelda: A Link to the Past"
        )
        assertEquals("legendofzeldaalinktothepast", noIntro)
        assertEquals(noIntro, natural)
    }

    @Test
    fun findBestRomMatchResolvesRevisionTaggedRomAndPrefersCoverWithMatchingRegion() {
        val jpNoCover = RommRom(
            id = 10,
            platformId = 4,
            platformSlug = "snes",
            platformName = "Super Nintendo",
            name = "Chrono Trigger",
            fileName = "Chrono Trigger (Japan).sfc",
            sizeBytes = 4_194_304L,
            coverUrl = null,
            regions = listOf("Japan")
        )
        val usaWithCover = RommRom(
            id = 11,
            platformId = 4,
            platformSlug = "snes",
            platformName = "Super Nintendo",
            name = "Chrono Trigger",
            fileName = "Chrono Trigger (USA).sfc",
            sizeBytes = 4_194_304L,
            coverUrl = "http://192.168.68.61:7676/assets/romm/resources/roms/11/cover.png",
            summary = "Time-traveling SNES RPG classic.",
            regions = listOf("USA"),
            genres = listOf("Role-playing (RPG)"),
            companies = listOf("Square")
        )

        val matched = RommArtworkScraper.findBestRomMatch(
            gameFileName = "Chrono Trigger (USA) (Rev 1) [!].smc",
            queryTitle = "Chrono Trigger",
            gameRegion = "USA",
            candidates = listOf(jpNoCover, usaWithCover)
        )

        assertNotNull(matched)
        assertEquals(11, matched?.id)
        assertEquals("http://192.168.68.61:7676/assets/romm/resources/roms/11/cover.png", matched?.coverUrl)
    }
}
