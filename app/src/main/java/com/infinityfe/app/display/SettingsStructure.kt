package com.infinityfe.app.display

const val ANDROID_APPS_PLATFORM_ID = "android_apps"
const val CONSOLES_FOLDER_ID = "folder_consoles"
const val ALL_GAMES_FOLDER_ID = "folder_all"
const val FAVORITES_FOLDER_ID = "folder_favorites"
const val RECENT_FOLDER_ID = "folder_recent"
const val COLLECTIONS_FOLDER_ID = "folder_collections"
const val CUSTOM_FOLDER_PREFIX = "custom_folder:"
const val EMPTY_GAMES_MESSAGE = "No Games Detected. Add games in settings by selecting a Rom directory."

fun isSmartLibraryFolderId(id: String?): Boolean =
    id == ALL_GAMES_FOLDER_ID ||
        id == FAVORITES_FOLDER_ID ||
        id == RECENT_FOLDER_ID ||
        id == COLLECTIONS_FOLDER_ID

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
    // 1. Library & Storage
    STORAGE_AND_FOLDERS(
        label = "Storage & Directories",
        description = "All Files Access, ROM root folder, and scraped media storage location"
    ),
    PLATFORM_FOLDERS(
        label = "Per-Console Folders",
        description = "Custom per-console folder pickers and ES-DE subfolder aliases",
        supportsScopeJump = true
    ),
    LIBRARY_SCANNING(
        label = "Scanning & Visibility",
        description = "Quick incremental scan, full library rescan, and hidden game visibility"
    ),
    ARTWORK_AND_SCRAPING(
        label = "Artwork & Batch Scraping",
        description = "Auto-import ES-DE/Daijisho media and batch scrape missing or all covers"
    ),
    BACKUP_AND_RESTORE(
        label = "Backup & Restore",
        description = "Export or import portable non-secret settings, collections, and overrides"
    ),

    // 2. Display & Dual-Screen
    DISPLAY_MODE(
        label = "Screen Mode & Layout",
        description = "Switch between Dual-Screen and Single-Screen modes or swap displays"
    ),
    IN_GAME_COMPANION(
        label = "In-Game Companion",
        description = "Configure bottom-screen gameplay companion, emulator auto-yield, and OLED blackout"
    ),
    SECONDARY_BOTTOM_DOCK(
        label = "Secondary Bottom Deck",
        description = "Configure auto-hide, 2–6 app shortcut slots, and top-screen slot picker"
    ),
    DISPLAY_DIAGNOSTICS(
        label = "Connected Displays & Diagnostics",
        description = "Inspect live connected displays, select preferred 2nd screen, or reopen companion"
    ),

    // 3. Accounts & Services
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

    // 4. Emulators & Android
    EMULATOR_AUTO_SETUP(
        label = "Auto-Assign Emulators",
        description = "Scan installed RetroArch cores and standalone emulators and assign defaults automatically"
    ),
    MANAGE_ALL_EMULATORS(
        label = "Manage All Console Emulators",
        description = "Full-width alphabetical list of all consoles to inspect and change RetroArch cores or standalone emulators",
        supportsScopeJump = true
    ),
    ANDROID_GAMES_AND_FOLDERS(
        label = "Android Games & Folders",
        description = "Pin Android games, hide apps, and organize custom console menu folders",
        supportsScopeJump = true
    ),
    SYSTEM_PERMISSIONS(
        label = "Permissions",
        description = "Required & optional Android permissions, Home role, overlays, usage stats, notifications & battery"
    ),
    SYSTEM_LAUNCHER(
        label = "Home Launcher",
        description = "Configure Infinity-FE as your device's default Android Home launcher"
    ),
    DIAGNOSTICS_LOGS(
        label = "Diagnostics & Event Logs",
        description = "Inspect crash, launch, scan, and sync events or export redacted logs",
        supportsScopeJump = true
    ),

    // 5. Controls & Appearance
    CONTROLLER_MAPPING(
        label = "Prompts & Button Mapping",
        description = "Xbox, PlayStation, Nintendo & Generic button glyphs, A/B swap, and controller haptics"
    ),
    ANALOG_SENSITIVITY(
        label = "Analog Stick Sensitivity",
        description = "Tune thumbstick deadzone threshold for crisp menu navigation"
    ),
    APPEARANCE_AND_THEME(
        label = "OLED Theme & Accent Colors",
        description = "Curated obsidian accent presets and optional subtle Local Library box-art backdrop glow"
    )
}

enum class SettingsCategory(
    val label: String,
    val description: String,
    val subcategories: List<SettingsSubcategory>
) {
    LIBRARY(
        label = "Library & Storage",
        description = "ROM & media folders, per-console overrides, scanning, scraping & JSON backups",
        subcategories = listOf(
            SettingsSubcategory.STORAGE_AND_FOLDERS,
            SettingsSubcategory.PLATFORM_FOLDERS,
            SettingsSubcategory.LIBRARY_SCANNING,
            SettingsSubcategory.ARTWORK_AND_SCRAPING,
            SettingsSubcategory.BACKUP_AND_RESTORE
        )
    ),
    DISPLAY(
        label = "Display & Dual-Screen",
        description = "Dual/Single screen mode, screen swap, in-game companion, bottom deck & displays",
        subcategories = listOf(
            SettingsSubcategory.DISPLAY_MODE,
            SettingsSubcategory.IN_GAME_COMPANION,
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK,
            SettingsSubcategory.DISPLAY_DIAGNOSTICS
        )
    ),
    ACCOUNTS(
        label = "Accounts & Services",
        description = "RomM server, RetroAchievements, and SteamGridDB / ScreenScraper credentials",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS
        )
    ),
    EMULATORS(
        label = "Emulators & Android",
        description = "Auto-assign cores, per-console emulators, Android apps, permissions, Home & logs",
        subcategories = listOf(
            SettingsSubcategory.EMULATOR_AUTO_SETUP,
            SettingsSubcategory.MANAGE_ALL_EMULATORS,
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.SYSTEM_PERMISSIONS,
            SettingsSubcategory.SYSTEM_LAUNCHER,
            SettingsSubcategory.DIAGNOSTICS_LOGS
        )
    ),
    CONTROLS(
        label = "Controls & Appearance",
        description = "Button prompts, A/B swap, haptics, analog deadzone & OLED accent themes",
        subcategories = listOf(
            SettingsSubcategory.CONTROLLER_MAPPING,
            SettingsSubcategory.ANALOG_SENSITIVITY,
            SettingsSubcategory.APPEARANCE_AND_THEME
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: LIBRARY
    }
}
