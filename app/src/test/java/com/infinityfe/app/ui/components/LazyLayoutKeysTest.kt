package com.infinityfe.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LazyLayoutKeysTest {

    @Test
    fun downloadsStreamNeverCollidesWhenDownloadId1AndScrapeGameId1Coexist() {
        val keys = LazyLayoutKeys.buildDownloadsStreamKeys(
            showDownloads = true,
            downloadIds = listOf(1L, 1L, 2L, 3L),
            showScraping = true,
            hasScrapeSection = true,
            scrapeGameIds = listOf(1L, 2L, 1L, 4L)
        )

        assertEquals(
            listOf(
                "header_dl",
                "dl_1",
                "dl_2",
                "dl_3",
                "header_scrape",
                "scrape_1",
                "scrape_2",
                "scrape_4"
            ),
            keys
        )
        assertEquals("Every LazyColumn key in unified All view must be unique", keys.size, keys.toSet().size)
    }

    @Test
    fun allDomainNamespacesRemainDisjointForIdenticalRawIds() {
        val allForIdOne = listOf(
            LazyLayoutKeys.DOWNLOADS_HEADER_KEY,
            LazyLayoutKeys.SCRAPE_HEADER_KEY,
            LazyLayoutKeys.downloadItem(1L),
            LazyLayoutKeys.scrapeItem(1L),
            LazyLayoutKeys.raLibraryGame(1),
            LazyLayoutKeys.raPlannedGoal(1),
            LazyLayoutKeys.raWantToPlayGame(1),
            LazyLayoutKeys.raCalloutAchievement("MISSABLE", 1),
            LazyLayoutKeys.raCalloutAchievement("EASIEST", 1),
            LazyLayoutKeys.raTrophyRow(1),
            LazyLayoutKeys.collectionPill(1L),
            LazyLayoutKeys.pinnedAppPill("com.retroarch.aarch64"),
            LazyLayoutKeys.drawerAppTile("com.retroarch.aarch64"),
            LazyLayoutKeys.androidAppRow("com.retroarch.aarch64"),
            LazyLayoutKeys.folderMemberAppRow("com.retroarch.aarch64"),
            LazyLayoutKeys.settingsCategoryTile("LIBRARY"),
            LazyLayoutKeys.settingsSubcategoryTile("LIBRARY"),
            LazyLayoutKeys.settingsSearchResult("LIBRARY")
        )

        assertEquals(allForIdOne.size, allForIdOne.toSet().size)
        assertNotEquals(LazyLayoutKeys.downloadItem(1L), LazyLayoutKeys.scrapeItem(1L))
        assertTrue(allForIdOne.none { it == "1" })
    }
}
