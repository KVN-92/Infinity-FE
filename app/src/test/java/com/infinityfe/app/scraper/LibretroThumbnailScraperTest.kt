package com.infinityfe.app.scraper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibretroThumbnailScraperTest {

    @Test
    fun sanitizesForbiddenLibretroCharacters() {
        val sanitized = LibretroThumbnailScraper.sanitizeLibretroName("Kirby: Nightmare in Dream Land & Knuckles?")
        assertEquals("Kirby_ Nightmare in Dream Land _ Knuckles_", sanitized)
    }

    @Test
    fun buildsProperlyEncodedThumbnailUrl() {
        val url = LibretroThumbnailScraper.buildThumbnailUrl(
            libretroSystemName = "Nintendo - Super Nintendo Entertainment System",
            folderType = "Named_Boxarts",
            gameName = "Chrono Trigger (USA)"
        )
        assertEquals(
            "https://thumbnails.libretro.com/Nintendo%20-%20Super%20Nintendo%20Entertainment%20System/Named_Boxarts/Chrono%20Trigger%20(USA).png",
            url
        )
    }

    @Test
    fun generatesCandidateRegionFallbacksWhenStemHasNoRegion() {
        val candidates = LibretroThumbnailScraper.candidateNames("Chrono Trigger", "Chrono Trigger")
        assertTrue(candidates.contains("Chrono Trigger"))
        assertTrue(candidates.contains("Chrono Trigger (USA)"))
        assertTrue(candidates.contains("Chrono Trigger (World)"))
    }

    @Test
    fun stripsRevisionAndDumpTagsWhilePreservingNoIntroTrailingArticle() {
        val candidates = LibretroThumbnailScraper.candidateNames(
            rawStem = "Legend of Zelda, The - A Link to the Past (USA) (Rev 1) [!]",
            cleanTitle = "The Legend of Zelda - A Link to the Past"
        )
        assertTrue(candidates.contains("Legend of Zelda, The - A Link to the Past (USA)"))
        assertTrue(candidates.contains("The Legend of Zelda - A Link to the Past (USA)"))
    }

    @Test
    fun mapsGoodToolsRegionShorthandAndMultiRegionFallbacks() {
        val goodToolsCandidates = LibretroThumbnailScraper.candidateNames(
            rawStem = "Terranigma (E) [!]",
            cleanTitle = "Terranigma"
        )
        assertTrue(goodToolsCandidates.contains("Terranigma (Europe)"))

        val multiRegionCandidates = LibretroThumbnailScraper.candidateNames(
            rawStem = "Pokemon - Emerald Version (USA, Europe) (Rev 2)",
            cleanTitle = "Pokemon - Emerald Version"
        )
        assertTrue(multiRegionCandidates.contains("Pokemon - Emerald Version (USA, Europe)"))
        assertTrue(multiRegionCandidates.contains("Pokemon - Emerald Version (USA)"))

        val leadingArticleColonCandidates = LibretroThumbnailScraper.candidateNames(
            rawStem = "The Legend of Zelda: Ocarina of Time",
            cleanTitle = "The Legend of Zelda: Ocarina of Time"
        )
        assertTrue(leadingArticleColonCandidates.contains("Legend of Zelda, The - Ocarina of Time (USA)"))
    }
}
