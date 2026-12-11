package com.infinityfe.app.display

const val ANDROID_APPS_PLATFORM_ID = "android_apps"
const val CONSOLES_FOLDER_ID = "folder_consoles"
const val ALL_GAMES_FOLDER_ID = "folder_all"
const val FAVORITES_FOLDER_ID = "folder_favorites"
const val RECENT_FOLDER_ID = "folder_recent"
const val COLLECTIONS_FOLDER_ID = "folder_collections"
const val CUSTOM_FOLDER_PREFIX = "custom_folder:"
const val EMPTY_GAMES_MESSAGE = "No games found yet. Pick your main games folder in Settings to get started."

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
        description = "Pocket and dual-screen portable game systems"
    ),
    HOME_CONSOLE(
        id = "category_home_console",
        displayName = "Home Console",
        shortName = "HOME",
        accentHex = "#6366F1",
        description = "Classic TV cartridge and disc game systems"
    ),
    HYBRID(
        id = "category_hybrid",
        displayName = "Hybrid",
        shortName = "HYBRID",
        accentHex = "#F43F5E",
        description = "Switchable TV and handheld game systems"
    ),
    ARCADE(
        id = "category_arcade",
        displayName = "Arcade",
        shortName = "ARCADE",
        accentHex = "#F59E0B",
        description = "Classic coin-op arcade machines and fighters"
    ),
    COMPUTERS_PORTS(
        id = "category_computers_ports",
        displayName = "Computers & Ports",
        shortName = "COMPUTERS",
        accentHex = "#38BDF8",
        description = "Retro home computers, indie games, and classics"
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
    ROM_DOWNLOADS("Game Downloads"),
    MEDIA_SCRAPING("Artwork Downloads")
}

enum class AndroidAppFilterTab(val label: String) {
    ALL("All Apps"),
    GAMES("Games"),
    FAVORITES("Favorites"),
    HIDDEN("Hidden")
}

/**
 * Condensed 36-item Level 2/Level 3 Settings index across 6 categories (single 3x2 grid of 6 tiles per category).
 */
enum class SettingsSubcategory(
    val label: String,
    val description: String,
    val searchKeywords: String = "",
    val isSubpage: Boolean = true,
    val supportsScopeJump: Boolean = false
) {
    // ── 1. Games & Storage (6) ───────────────────────────────────────────────
    STORAGE_AND_FOLDERS(
        label = "Main Games Folder",
        description = "Pick where your game files live and allow full folder access",
        searchKeywords = "rom folder storage access sd card sorted console subfolders"
    ),
    MEDIA_STORAGE(
        label = "Saved Cover Folder",
        description = "Choose where downloaded box covers, banners, and screenshots are saved",
        searchKeywords = "media artwork box art covers folder location"
    ),
    PLATFORM_FOLDERS(
        label = "Console Folders",
        description = "Pick a separate game folder for any single console",
        searchKeywords = "custom system platform folder path override",
        supportsScopeJump = true
    ),
    LIBRARY_SCANNING(
        label = "Scan for Games",
        description = "Check for newly added games, rescan everything, or see games per console",
        searchKeywords = "scan rescan refresh library find new games count"
    ),
    LIBRARY_VISIBILITY(
        label = "Hidden Games",
        description = "Show or hide tucked-away games and view your favorites and lists",
        searchKeywords = "hidden visibility unhide favorites collections lists"
    ),
    BACKUP_AND_RESTORE(
        label = "Backups & Restore",
        description = "Save a backup file of your settings and lists, or restore one later",
        searchKeywords = "backup export import restore config json password lockbox"
    ),

    // ── 2. Screens & Dock (6) ────────────────────────────────────────────────
    DISPLAY_MODE(
        label = "Screen Mode",
        description = "Switch between using both screens together or fitting everything on one screen",
        searchKeywords = "dual single screen layout display mode clamshell"
    ),
    SCREEN_SWAP(
        label = "Swap Screens",
        description = "Flip which screen shows the main game showcase and which shows details",
        searchKeywords = "swap flip top bottom screens hold select"
    ),
    IN_GAME_COMPANION(
        label = "Play Companion",
        description = "Show your game notes, play timer, and battery on the bottom screen while playing",
        searchKeywords = "companion in-game notes timer second screen play"
    ),
    OLED_PROTECTION(
        label = "Pure Black Saver",
        description = "Turn unused areas of the bottom screen pure black to save battery and protect the panel",
        searchKeywords = "oled black dimmer burn-in screen saver battery"
    ),
    SECONDARY_BOTTOM_DOCK(
        label = "Bottom App Bar",
        description = "Pick 2 to 6 quick-launch app shortcuts and set 4-second auto-hide on the bottom bar",
        searchKeywords = "bottom dock shortcuts quick launch bar auto-hide slots clear"
    ),
    DISPLAY_DIAGNOSTICS(
        label = "Screen Info",
        description = "Check connected screens, sizes, smoothness, and layout fit",
        searchKeywords = "screen size resolution refresh hz density companion diagnostics"
    ),

    // ── 3. Online & Artwork (6) ──────────────────────────────────────────────
    ROMM_ACCOUNT(
        label = "Game Server",
        description = "Connect to your home game server, pick your sign-in method, and check remote consoles",
        searchKeywords = "romm server login address password access code token sign out"
    ),
    ROMM_SYNC_OPTIONS(
        label = "Server Sync",
        description = "Auto-get covers after downloads, check Wi-Fi status, and manage download history",
        searchKeywords = "romm sync downloads wifi network queue finished clear auto cover"
    ),
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "Achievements",
        description = "Sign in to track game trophies, total points, and your Want-to-Play list",
        searchKeywords = "retroachievements trophies points rank want to play key sign out"
    ),
    ARTWORK_SCRAPERS(
        label = "Extra Cover Logins",
        description = "Add an optional ScreenScraper login for richer box art and game descriptions",
        searchKeywords = "screenscraper artwork login account covers metadata"
    ),
    STEAMGRIDDB_SCRAPER(
        label = "Wide Banner Key",
        description = "Add an optional free SteamGridDB key for widescreen banners and clean game logos",
        searchKeywords = "steamgriddb wide hero banner clear logo key"
    ),
    ARTWORK_AND_SCRAPING(
        label = "Download Covers",
        description = "Download missing covers, refresh all artwork, or reuse covers already in your folders",
        searchKeywords = "scrape download missing covers box art refresh local import"
    ),

    // ── 4. Players & Android (6) ─────────────────────────────────────────────
    EMULATOR_AUTO_SETUP(
        label = "Auto-Pick Players",
        description = "Auto-match installed game player apps, warn before switching paused games, set two-screen handoff, or reset manual picks",
        searchKeywords = "emulator retroarch core standalone auto setup dual screen handoff reset confirm switch running game unsaved progress resume"
    ),
    MANAGE_ALL_EMULATORS(
        label = "Console Players",
        description = "Choose which game player app opens each console when you press Play",
        searchKeywords = "emulator player per console system pick default",
        supportsScopeJump = true
    ),
    ANDROID_GAMES_AND_FOLDERS(
        label = "Android Apps",
        description = "Browse installed Android apps, pin games to your shelf, or hide apps you skip",
        searchKeywords = "android apps games pin shelf hidden refresh installed",
        supportsScopeJump = true
    ),
    CUSTOM_APP_FOLDERS(
        label = "Custom App Folders",
        description = "Create named, color-coded folders of Android apps on your main console shelf",
        searchKeywords = "custom app folders group color shelf"
    ),
    SYSTEM_PERMISSIONS(
        label = "Phone Permissions",
        description = "Check all 6 device permissions in one place and allow anything missing",
        searchKeywords = "permissions storage files overlay usage playtime notifications battery"
    ),
    SYSTEM_LAUNCHER(
        label = "Main Home Screen",
        description = "Make Infinity-FE your device Home screen and check setup readiness",
        searchKeywords = "home screen launcher default android chooser readiness"
    ),

    // ── 5. Controls & Look (6) ───────────────────────────────────────────────
    CONTROLLER_MAPPING(
        label = "Button Style",
        description = "Pick Xbox, PlayStation, Nintendo, or neutral button icons and classic button looks",
        searchKeywords = "controller buttons icons xbox playstation nintendo era shortcuts"
    ),
    INPUT_AND_HAPTICS(
        label = "Confirm & Vibration",
        description = "Swap Confirm and Back buttons or turn gentle button vibration on and off",
        searchKeywords = "swap confirm back a b vibration haptics click"
    ),
    ANALOG_SENSITIVITY(
        label = "Thumbstick Feel",
        description = "Adjust how far you push the left stick before menus move to prevent drift",
        searchKeywords = "analog thumbstick sensitivity deadzone drift stick"
    ),
    APPEARANCE_AND_THEME(
        label = "Page Colors",
        description = "Give each main page its own accent color or lock one steady color everywhere",
        searchKeywords = "theme colors neon violet coral gold cyan emerald look"
    ),
    DYNAMIC_BACKDROP_GLOW(
        label = "Cover Art Glow",
        description = "Softly tint the background behind your library using colors from the focused game cover",
        searchKeywords = "cover art glow dynamic backdrop ambient tint"
    ),
    SETUP_WIZARD_RESET(
        label = "Setup Guide",
        description = "Open the friendly 7-step setup guide again from the beginning anytime",
        searchKeywords = "setup wizard guide onboarding welcome steps rerun"
    ),

    // ── 6. About & Health (6) ────────────────────────────────────────────────
    ABOUT_APP_VERSION(
        label = "Version & Device",
        description = "See your Infinity-FE version, device model, dual-screen design, and help report tools",
        searchKeywords = "about version build device dual screen help report"
    ),
    ABOUT_LIBRARY_STATS(
        label = "Library & Play Stats",
        description = "See total games, active consoles, hours played, favorites, and cover counts",
        searchKeywords = "stats library playtime hours games consoles favorites covers"
    ),
    ABOUT_DEVICE_TELEMETRY(
        label = "Device Health",
        description = "Live battery level, charging state, memory, Wi-Fi connection, and screen details",
        searchKeywords = "device health battery charging temperature wifi memory screens"
    ),
    ABOUT_CRASH_LOGS(
        label = "Problem Reports",
        description = "View any unexpected errors and save a safe troubleshooting report with passwords removed",
        searchKeywords = "crash errors problem bug report safe export"
    ),
    DIAGNOSTICS_LOGS(
        label = "Activity Logs",
        description = "Browse, filter, save, or clear recent activity notes across games, scans, and servers",
        searchKeywords = "activity logs launch scan covers server clear save",
        supportsScopeJump = true
    ),
    ABOUT_STORAGE_HEALTH(
        label = "Storage Safety Check",
        description = "Verify your game folders, permissions, saved catalog, and locked password storage",
        searchKeywords = "storage safety health check permissions database lockbox passwords"
    );

    companion object {
        fun search(query: String): List<SettingsSubcategory> {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return entries
            val tokens = trimmed.lowercase().split(' ').filter { it.isNotBlank() }
            return entries.filter { sub ->
                val parent = SettingsCategory.parentOf(sub)
                val haystack = "${sub.label} ${sub.description} ${sub.searchKeywords} ${parent.label}".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }
}

/**
 * Single-page 3x2 Settings taxonomy: 6 Categories × 6 Subcategories = 36 Filled Tiles.
 */
enum class SettingsCategory(
    val label: String,
    val description: String,
    val subcategories: List<SettingsSubcategory>
) {
    LIBRARY(
        label = "Games & Storage",
        description = "Pick your game and cover folders, scan for games, manage hidden titles, and save backups",
        subcategories = listOf(
            SettingsSubcategory.STORAGE_AND_FOLDERS,
            SettingsSubcategory.MEDIA_STORAGE,
            SettingsSubcategory.PLATFORM_FOLDERS,
            SettingsSubcategory.LIBRARY_SCANNING,
            SettingsSubcategory.LIBRARY_VISIBILITY,
            SettingsSubcategory.BACKUP_AND_RESTORE
        )
    ),
    DISPLAY(
        label = "Screens & Dock",
        description = "Screen mode, screen swap, play companion, pure black saver, bottom app bar, and screen info",
        subcategories = listOf(
            SettingsSubcategory.DISPLAY_MODE,
            SettingsSubcategory.SCREEN_SWAP,
            SettingsSubcategory.IN_GAME_COMPANION,
            SettingsSubcategory.OLED_PROTECTION,
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK,
            SettingsSubcategory.DISPLAY_DIAGNOSTICS
        )
    ),
    ACCOUNTS(
        label = "Online & Artwork",
        description = "Connect your game server, track achievements, add optional cover keys, and download covers",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.ROMM_SYNC_OPTIONS,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS,
            SettingsSubcategory.STEAMGRIDDB_SCRAPER,
            SettingsSubcategory.ARTWORK_AND_SCRAPING
        )
    ),
    EMULATORS(
        label = "Players & Android",
        description = "Auto-pick game players, choose per-console players, pin Android apps, and allow permissions",
        subcategories = listOf(
            SettingsSubcategory.EMULATOR_AUTO_SETUP,
            SettingsSubcategory.MANAGE_ALL_EMULATORS,
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.CUSTOM_APP_FOLDERS,
            SettingsSubcategory.SYSTEM_PERMISSIONS,
            SettingsSubcategory.SYSTEM_LAUNCHER
        )
    ),
    CONTROLS(
        label = "Controls & Look",
        description = "Button icon style, Confirm/Back swap, vibration, stick feel, page colors, glow, and setup guide",
        subcategories = listOf(
            SettingsSubcategory.CONTROLLER_MAPPING,
            SettingsSubcategory.INPUT_AND_HAPTICS,
            SettingsSubcategory.ANALOG_SENSITIVITY,
            SettingsSubcategory.APPEARANCE_AND_THEME,
            SettingsSubcategory.DYNAMIC_BACKDROP_GLOW,
            SettingsSubcategory.SETUP_WIZARD_RESET
        )
    ),
    ABOUT(
        label = "About & Health",
        description = "App version, library and play stats, live device health, problem reports, logs, and safety check",
        subcategories = listOf(
            SettingsSubcategory.ABOUT_APP_VERSION,
            SettingsSubcategory.ABOUT_LIBRARY_STATS,
            SettingsSubcategory.ABOUT_DEVICE_TELEMETRY,
            SettingsSubcategory.ABOUT_CRASH_LOGS,
            SettingsSubcategory.DIAGNOSTICS_LOGS,
            SettingsSubcategory.ABOUT_STORAGE_HEALTH
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: LIBRARY
    }
}
