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
    val isSubpage: Boolean = true,
    val supportsScopeJump: Boolean = false
) {
    // Library & Media
    PLATFORM_FOLDERS(
        label = "Per-Console Folders",
        description = "Custom per-console folder pickers and ES-DE subfolder aliases",
        supportsScopeJump = true
    ),

    // Emulators
    MANAGE_ALL_EMULATORS(
        label = "Manage All Emulator Cores/Emulators",
        description = "Full-width alphabetical list of all consoles to inspect and change RetroArch cores or standalone emulators",
        supportsScopeJump = true
    ),

    // Display & Theme
    SECONDARY_BOTTOM_DOCK(
        label = "Secondary Bottom Dock",
        description = "Pin up to 5 Android app shortcuts beside the Apps drawer on the bottom screen"
    ),
    DISPLAY_DIAGNOSTICS(
        label = "Connected Displays & Diagnostics",
        description = "Inspect live connected displays, select preferred 2nd screen, or reopen companion"
    ),

    // Accounts
    ROMM_ACCOUNT(
        label = "RomM Server",
        description = "Self-hosted RomM server URL, login credentials or API token, and auto-scrape on download"
    ),
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "RetroAchievements",
        description = "RetroAchievements username, Web API key, and completion sync"
    ),
    ARTWORK_SCRAPERS(
        label = "Scraper Accounts & Keys",
        description = "Optional SteamGridDB API key and ScreenScraper credentials (Libretro works zero-config)"
    ),

    // Apps & System
    ANDROID_GAMES_AND_FOLDERS(
        label = "Android Games & Folders",
        description = "Pin Android games, hide apps, and organize custom console menu folders",
        supportsScopeJump = true
    ),
    DIAGNOSTICS_LOGS(
        label = "Diagnostics & Event Logs",
        description = "Inspect crash, launch, scan, and sync events or export redacted logs",
        supportsScopeJump = true
    )
}

enum class SettingsCategory(
    val label: String,
    val description: String,
    val subcategories: List<SettingsSubcategory>
) {
    LIBRARY(
        label = "Library & Media",
        description = "ROM & media folder pickers, scanning, visibility, batch artwork & console folders",
        subcategories = listOf(
            SettingsSubcategory.PLATFORM_FOLDERS
        )
    ),
    EMULATORS(
        label = "Emulators",
        description = "Auto-assign RetroArch cores & standalone apps, or manage all console emulators on a dedicated page",
        subcategories = listOf(
            SettingsSubcategory.MANAGE_ALL_EMULATORS
        )
    ),
    DISPLAY(
        label = "Display & Theme",
        description = "Dual/Single screen mode, OLED accents, in-game companion, bottom dock & displays",
        subcategories = listOf(
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK,
            SettingsSubcategory.DISPLAY_DIAGNOSTICS
        )
    ),
    CONTROLS(
        label = "Controls",
        description = "Face button glyphs, physical A/B swap, controller haptics & analog stick deadzone",
        subcategories = emptyList()
    ),
    ACCOUNTS(
        label = "Accounts",
        description = "RomM server, RetroAchievements, and SteamGridDB / ScreenScraper credentials",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS
        )
    ),
    SYSTEM(
        label = "Apps & System",
        description = "Android games & folders, Home launcher, JSON backup/restore & diagnostic logs",
        subcategories = listOf(
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.DIAGNOSTICS_LOGS
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: LIBRARY
    }
}
