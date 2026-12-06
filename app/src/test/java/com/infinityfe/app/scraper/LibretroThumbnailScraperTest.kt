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
}
