package com.infinityfe.app.display

const val ANDROID_APPS_PLATFORM_ID = "android_apps"

enum class LocalLibraryViewMode(val label: String) {
    CONSOLES("Consoles"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    COLLECTIONS("Collections")
}

enum class DownloadsFilterTab(val label: String) {
    ALL("All Activity"),
    ROM_DOWNLOADS("ROM Downloads"),
    MEDIA_SCRAPING("Media Scraping")
}

enum class SettingsSubcategory(
    val label: String,
    val description: String
) {
    // Library & Storage
    STORAGE_PERMISSIONS_ROOT(
        label = "Storage & ROM Root",
        description = "All Files access, SAF root picker, direct ROM directory path, and sample library"
    ),
    PLATFORM_FOLDERS(
        label = "Platform Folders",
        description = "Custom per-console folder overrides and ES-DE subfolder aliases"
    ),
    LIBRARY_SCANNING_VISIBILITY(
        label = "Scanning & Visibility",
        description = "Trigger library scans, compact list toggle, and hidden game visibility"
    ),

    // Display & Dual-Screen
    DISPLAY_DIAGNOSTICS(
        label = "Display Diagnostics",
        description = "Inspect live connected displays, select preferred 2nd screen, or reopen companion"
    ),
    DUAL_SCREEN_LAYOUT(
        label = "Screen Mode & Presets",
        description = "Auto dual-screen, single-screen, split preview, presets, and screen swap"
    ),
    IN_GAME_COMPANION(
        label = "In-Game Companion",
        description = "Bottom companion overlay, dual-screen emulator auto-yield, and OLED blackout"
    ),

    // Accounts & Services
    ROMM_ACCOUNT(
        label = "RomM Server",
        description = "Self-hosted RomM server URL, login credentials/token, and auto-scrape on download"
    ),
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "RetroAchievements",
        description = "RetroAchievements username, Web API key, and connection status"
    ),
    ARTWORK_SCRAPERS(
        label = "Artwork & Scrapers",
        description = "Local ES-DE/Daijisho media import, SteamGridDB key, and ScreenScraper credentials"
    ),

    // Emulators & Android
    PLATFORM_EMULATORS(
        label = "Platform Defaults",
        description = "Default emulator assignment per console across RetroArch and standalone apps"
    ),
    CUSTOM_EMULATORS(
        label = "Custom Emulators",
        description = "Create, edit, and remove custom Android Intent emulator profiles"
    ),
    ANDROID_HOME_LAUNCHER(
        label = "Android Home Launcher",
        description = "Opt-in Android Home launcher alias and system default home settings"
    ),

    // Controls & Appearance
    GAMEPAD_PROMPTS(
        label = "Gamepad & Prompts",
        description = "Xbox (A/B) or Nintendo (B/A) button glyphs and controller shortcuts"
    ),
    THEME_ACCENTS(
        label = "OLED Theme & Accents",
        description = "Dynamic box-art accent extraction or fixed AMOLED highlight color"
    )
}

enum class SettingsCategory(
    val label: String,
    val description: String,
    val subcategories: List<SettingsSubcategory>
) {
    LIBRARY_STORAGE(
        label = "Library & Storage",
        description = "ROM root directories, permissions, console folders, and scanning",
        subcategories = listOf(
            SettingsSubcategory.STORAGE_PERMISSIONS_ROOT,
            SettingsSubcategory.PLATFORM_FOLDERS,
            SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY
        )
    ),
    DISPLAY_DUAL_SCREEN(
        label = "Display & Dual-Screen",
        description = "AYN Thor Max display topology, layout presets, and in-game companion",
        subcategories = listOf(
            SettingsSubcategory.DISPLAY_DIAGNOSTICS,
            SettingsSubcategory.DUAL_SCREEN_LAYOUT,
            SettingsSubcategory.IN_GAME_COMPANION
        )
    ),
    ACCOUNTS_SERVICES(
        label = "Accounts & Services",
        description = "RomM server, RetroAchievements login, and artwork metadata scrapers",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS
        )
    ),
    EMULATORS_APPS(
        label = "Emulators & Android",
        description = "Per-platform emulators, custom intent profiles, and Home launcher mode",
        subcategories = listOf(
            SettingsSubcategory.PLATFORM_EMULATORS,
            SettingsSubcategory.CUSTOM_EMULATORS,
            SettingsSubcategory.ANDROID_HOME_LAUNCHER
        )
    ),
    CONTROLS_APPEARANCE(
        label = "Controls & Appearance",
        description = "Face button glyph style and AMOLED dynamic accent colors",
        subcategories = listOf(
            SettingsSubcategory.GAMEPAD_PROMPTS,
            SettingsSubcategory.THEME_ACCENTS
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.first { subcategory in it.subcategories }
    }
}
