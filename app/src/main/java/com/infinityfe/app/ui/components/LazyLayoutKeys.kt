package com.infinityfe.app.ui.components

/**
 * Domain-namespaced keys for all Jetpack Compose LazyColumn, LazyRow, and LazyVerticalGrid items.
 *
 * Room entities (`DownloadEntity`, `GameEntity`, `CollectionEntity`) and remote API models
 * (`RaUserGameProgress`, `RaAchievement`) use overlapping integer/long primary keys (`1`, `2`, ...).
 * Prefixing every lazy item key with its domain namespace guarantees zero cross-section key
 * collisions inside multi-section feeds (such as Downloads + Artwork Search) or AnimatedContent transitions.
 */
object LazyLayoutKeys {
    const val DOWNLOADS_HEADER_KEY = "header_dl"
    const val SCRAPE_HEADER_KEY = "header_scrape"

    fun downloadItem(downloadId: Long): String = "dl_$downloadId"
    fun scrapeItem(gameId: Long): String = "scrape_$gameId"

    fun raLibraryGame(gameId: Int): String = "ra_lib_game_$gameId"
    fun raPlannedGoal(achievementId: Int): String = "ra_plan_$achievementId"
    fun raWantToPlayGame(gameId: Int): String = "ra_wtp_game_$gameId"
    fun raCalloutAchievement(tag: String, achievementId: Int): String = "ra_callout_${tag}_$achievementId"
    fun raTrophyRow(achievementId: Int): String = "ra_ach_$achievementId"

    fun collectionPill(collectionId: Long): String = "col_pill_$collectionId"
    fun brandFilterPill(prefix: String, filterId: String?): String = "${prefix}_brand_pill_${filterId ?: "all"}"
    fun rommCollectionPill(collectionId: Int): String = "romm_col_pill_$collectionId"
    fun raAchievementFilterPill(filterName: String): String = "ra_ach_filter_$filterName"
    fun pinnedAppPill(packageName: String): String = "pinned_app_$packageName"
    fun drawerAppTile(packageName: String): String = "drawer_app_$packageName"
    fun androidAppRow(packageName: String): String = "android_app_$packageName"
    fun folderMemberAppRow(packageName: String): String = "folder_app_$packageName"

    fun settingsCategoryTile(categoryName: String): String = "settings_cat_$categoryName"
    fun settingsSubcategoryTile(subcategoryName: String): String = "settings_sub_$subcategoryName"
    fun settingsSearchResult(subcategoryName: String): String = "settings_search_$subcategoryName"

    /**
     * Produces the exact ordered sequence of LazyColumn keys emitted by the unified
     * Downloads + Artwork Search stream for deterministic collision testing.
     */
    fun buildDownloadsStreamKeys(
        showDownloads: Boolean,
        downloadIds: List<Long>,
        showScraping: Boolean,
        hasScrapeSection: Boolean,
        scrapeGameIds: List<Long>
    ): List<String> {
        val uniqueDownloads = downloadIds.distinct()
        val uniqueScrapes = scrapeGameIds.distinct()
        return buildList {
            if (showDownloads && uniqueDownloads.isNotEmpty()) {
                add(DOWNLOADS_HEADER_KEY)
                uniqueDownloads.forEach { id -> add(downloadItem(id)) }
            }
            if (showScraping && (hasScrapeSection || uniqueScrapes.isNotEmpty())) {
                add(SCRAPE_HEADER_KEY)
                uniqueScrapes.forEach { gameId -> add(scrapeItem(gameId)) }
            }
        }
    }
}
