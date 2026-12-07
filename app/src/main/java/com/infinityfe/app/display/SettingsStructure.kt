package com.infinityfe.app.display

const val ANDROID_APPS_PLATFORM_ID = "android_apps"
const val CONSOLES_FOLDER_ID = "folder_consoles"
const val FAVORITES_FOLDER_ID = "folder_favorites"
const val RECENT_FOLDER_ID = "folder_recent"
const val COLLECTIONS_FOLDER_ID = "folder_collections"
const val CUSTOM_FOLDER_PREFIX = "custom_folder:"
const val EMPTY_GAMES_MESSAGE = "No Games Detected. Add games in settings by selecting a Rom directory."

fun isSmartLibraryFolderId(id: String?): Boolean =
    id == FAVORITES_FOLDER_ID || id == RECENT_FOLDER_ID || id == COLLECTIONS_FOLDER_ID

fun customFolderTileId(folderId: Long): String = "$CUSTOM_FOLDER_PREFIX$folderId"

fun parseCustomFolderId(tileId: String?): Long? =
    tileId?.takeIf { it.startsWith(CUSTOM_FOLDER_PREFIX) }
        ?.removePrefix(CUSTOM_FOLDER_PREFIX)
        ?.toLongOrNull()

enum class ConsoleCategory(
    val id: String,
    val displayName: String,
    val shortName: String,
    val accentHex: String,
    val description: String
) {
    HANDHELD(
        id = "category_handheld",
        displayName = "Handheld",
        shortName = "HANDHELD",
        accentHex = "#06B6D4",
        description = "Portable & dual-screen handheld consoles"
    ),
    HOME_CONSOLE(
        id = "category_home_console",
        displayName = "Home Console",
        shortName = "HOME",
        accentHex = "#6366F1",
        description = "Living room cartridge & optical disc systems"
    ),
    HYBRID(
        id = "category_hybrid",
        displayName = "Hybrid",
        shortName = "HYBRID",
        accentHex = "#F43F5E",
        description = "Docked & portable hybrid consoles"
    ),
    ARCADE(
        id = "category_arcade",
        displayName = "Arcade",
        shortName = "ARCADE",
        accentHex = "#F59E0B",
        description = "Arcade cabinets, MAME, FinalBurn Neo & Neo Geo"
    ),
    COMPUTERS_PORTS(
        id = "category_computers_ports",
        displayName = "Computers & Ports",
        shortName = "COMPUTERS",
        accentHex = "#38BDF8",
        description = "Classic home computers, DOS, ScummVM, PICO-8 & Ports"
    );

    companion object {
        private val handheldIds = setOf(
            "gb", "gbc", "gba", "nds", "n3ds", "virtualboy", "pokemini",
            "psp", "psvita", "gamegear", "ngp", "ngpc", "wonderswan",
            "wonderswancolor", "atarilynx", "ngage"
        )

        private val arcadeIds = setOf(
            "arcade", "mame", "fbneo", "cps", "neogeo", "naomi",
            "atomiswave", "daphne", "model2", "model3"
        )

        private val computerPortIds = setOf(
            "dos", "scummvm", "amiga", "amstradcpc", "apple2", "atari800",
            "atarist", "c64", "vic20", "msx", "msx2", "zxspectrum",
            "x68000", "pico8", "tic80", "openbor", "ports", "windows"
        )

        fun categoryForPlatform(platformId: String): ConsoleCategory = when (platformId.lowercase()) {
            in handheldIds -> HANDHELD
            "switch" -> HYBRID
            in arcadeIds -> ARCADE
            in computerPortIds -> COMPUTERS_PORTS
            else -> HOME_CONSOLE
        }

        fun fromId(id: String?): ConsoleCategory? =
            entries.firstOrNull { it.id == id }
    }
}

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

enum class AndroidAppFilterTab(val label: String) {
    ALL("All Apps"),
    GAMES("Games"),
    FAVORITES("Favorites"),
    HIDDEN("Hidden")
}

enum class SettingsSubcategory(
    val label: String,
    val description: String,
    val isSubpage: Boolean = false
) {
    // Library
    STORAGE_PERMISSIONS_ROOT(
        label = "Storage, ROM & Media Roots",
        description = "All Files access, ROM directory picker, and Scraped Media folder"
    ),
    PLATFORM_FOLDERS(
        label = "Platform Folders",
        description = "Custom per-console folder overrides and ES-DE subfolder aliases",
        isSubpage = true
    ),
    LIBRARY_SCANNING_VISIBILITY(
        label = "Scanning & Visibility",
        description = "Library scans, compact deck layout, and hidden games"
    ),
    BACKUP_RESTORE(
        label = "Backup & Restore",
        description = "Export or import non-secret settings, collections, favorites, and custom emulators"
    ),

    // Display
    DISPLAY_DIAGNOSTICS(
        label = "Display Diagnostics",
        description = "Inspect live connected displays, select preferred 2nd screen, or reopen companion",
        isSubpage = true
    ),
    DUAL_SCREEN_LAYOUT(
        label = "Screen Mode & Bottom Dock",
        description = "Auto dual-screen, single-screen, split preview, screen swap, and 5-slot dock"
    ),
    IN_GAME_COMPANION(
        label = "In-Game Companion",
        description = "Bottom companion overlay, dual-screen emulator auto-yield, and OLED blackout"
    ),
    DIAGNOSTICS_LOGS(
        label = "Diagnostics & Logs",
        description = "Inspect crash, launch, scan, and sync events or export diagnostic logs",
        isSubpage = true
    ),

    // Accounts
    ROMM_ACCOUNT(
        label = "RomM Server",
        description = "Self-hosted RomM server URL, login credentials/token, and auto-scrape on download",
        isSubpage = true
    ),
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "RetroAchievements",
        description = "RetroAchievements username, Web API key, and connection status",
        isSubpage = true
    ),
    ARTWORK_SCRAPERS(
        label = "Artwork & Scrapers",
        description = "Local ES-DE/Daijisho media import, SteamGridDB key, and ScreenScraper credentials",
        isSubpage = true
    ),

    // Emulators & Apps
    PLATFORM_EMULATORS(
        label = "Platform Defaults",
        description = "Default emulator assignment per console across RetroArch and standalone apps",
        isSubpage = true
    ),
    CUSTOM_EMULATORS(
        label = "Custom Emulators",
        description = "Create, edit, and remove custom Android Intent emulator profiles"
    ),
    ANDROID_GAMES_AND_FOLDERS(
        label = "Android Games & Folders",
        description = "Pick apps for Android Games and create multi-app console menu folders",
        isSubpage = true
    ),
    ANDROID_HOME_LAUNCHER(
        label = "Android Home Launcher",
        description = "Opt-in Android Home launcher alias and system default home settings"
    ),

    // Controls & Theme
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
    LIBRARY(
        label = "Library",
        description = "ROM & media folders, scanning, visibility, and 85 console folder paths",
        subcategories = listOf(
            SettingsSubcategory.STORAGE_PERMISSIONS_ROOT,
            SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY,
            SettingsSubcategory.PLATFORM_FOLDERS
        )
    ),
    DISPLAY(
        label = "Display",
        description = "Screen mode, 5-slot dock, in-game companion, and live display diagnostics",
        subcategories = listOf(
            SettingsSubcategory.DUAL_SCREEN_LAYOUT,
            SettingsSubcategory.IN_GAME_COMPANION,
            SettingsSubcategory.DISPLAY_DIAGNOSTICS
        )
    ),
    EMULATORS(
        label = "Emulators",
        description = "Per-console default emulators and custom Android Intent profiles",
        subcategories = listOf(
            SettingsSubcategory.PLATFORM_EMULATORS,
            SettingsSubcategory.CUSTOM_EMULATORS
        )
    ),
    APPS(
        label = "Apps",
        description = "Android Games, custom app folders, and Android Home launcher",
        subcategories = listOf(
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.ANDROID_HOME_LAUNCHER
        )
    ),
    ACCOUNTS(
        label = "Accounts",
        description = "RomM server, RetroAchievements, and artwork scraper credentials",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS
        )
    ),
    CONTROLS_THEME(
        label = "Controls & Theme",
        description = "Button prompts, A/B swap, stick deadzone, and glowing OLED neon accents",
        subcategories = listOf(
            SettingsSubcategory.GAMEPAD_PROMPTS,
            SettingsSubcategory.THEME_ACCENTS
        )
    ),
    SYSTEM(
        label = "System",
        description = "Non-secret JSON backup/restore and live system diagnostics & logs",
        subcategories = listOf(
            SettingsSubcategory.BACKUP_RESTORE,
            SettingsSubcategory.DIAGNOSTICS_LOGS
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: LIBRARY
    }
}
