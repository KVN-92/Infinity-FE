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
 * Complete 108-item Level 2/Level 3 Settings index across 18 categories (6 filled tiles per category).
 */
enum class SettingsSubcategory(
    val label: String,
    val description: String,
    val isSubpage: Boolean = true,
    val supportsScopeJump: Boolean = false
) {
    // ── Page 1, Slot 1,1: Game Folders & Storage (6) ─────────────────────────
    STORAGE_AND_FOLDERS(
        label = "Main Games Folder",
        description = "Pick the main folder on your device where your game files live"
    ),
    MEDIA_STORAGE(
        label = "Saved Artwork Folder",
        description = "Choose where downloaded box covers, banners, and screenshots are saved"
    ),
    PLATFORM_FOLDERS(
        label = "Custom Console Folders",
        description = "Pick a separate game folder for any single console",
        supportsScopeJump = true
    ),
    ESDE_MEDIA_IMPORT(
        label = "Reuse Existing Artwork",
        description = "Automatically use box covers and game descriptions you already saved"
    ),
    CONSOLE_FOLDER_GROUPING(
        label = "Standard Console Folders",
        description = "Automatically match standard console subfolder names inside your games folder"
    ),
    STORAGE_ACCESS_GRANT(
        label = "Full Storage Access",
        description = "Check and allow full folder access so the app can read your game files"
    ),

    // ── Page 1, Slot 1,2: Library & Scanning (6) ─────────────────────────────
    LIBRARY_SCANNING(
        label = "Scan for New Games",
        description = "Quickly check for newly added games or rebuild your whole game list"
    ),
    LIBRARY_VISIBILITY(
        label = "Hidden Games",
        description = "Show games you previously hid from your main shelves and search"
    ),
    SCRAPE_MISSING_COVERS(
        label = "Get Missing Covers",
        description = "Download box covers and game details only for games that need them"
    ),
    RESCRAPE_FULL_LIBRARY(
        label = "Refresh All Artwork",
        description = "Download fresh box covers, logos, and descriptions for every game you own"
    ),
    SYSTEM_ROM_COUNTS(
        label = "Games per Console",
        description = "See every console you have games for and how many titles are ready"
    ),
    COLLECTIONS_FAVORITES(
        label = "Favorites & Lists",
        description = "View your favorited games, recently played list, and custom game lists"
    ),

    // ── Page 1, Slot 1,3: Game Players & Apps (6) ────────────────────────────
    EMULATOR_AUTO_SETUP(
        label = "Auto-Pick Players",
        description = "Automatically find installed game player apps and match them to your consoles"
    ),
    MANAGE_ALL_EMULATORS(
        label = "Player per Console",
        description = "Choose which game player app opens each console when you press Play",
        supportsScopeJump = true
    ),
    DETECTED_RETROARCH_CORES(
        label = "RetroArch Players",
        description = "See all built-in console players found inside your RetroArch install"
    ),
    STANDALONE_EMULATOR_APPS(
        label = "Standalone Game Apps",
        description = "See dedicated game apps installed on your device for each console"
    ),
    DUAL_SCREEN_EMULATOR_YIELD(
        label = "Dual-Screen Handoff",
        description = "Automatically clear the bottom screen for games that use both displays"
    ),
    RESET_CONSOLE_OVERRIDES(
        label = "Reset Player Picks",
        description = "Clear your manual player choices and go back to automatic picks"
    ),

    // ── Page 1, Slot 2,1: Screens & Dual Display (6) ─────────────────────────
    DISPLAY_MODE(
        label = "Dual vs Single Screen",
        description = "Switch between using both screens together or fitting everything on one screen"
    ),
    SCREEN_SWAP(
        label = "Swap Top & Bottom",
        description = "Flip which screen shows the main game showcase and which shows details"
    ),
    IN_GAME_COMPANION(
        label = "Bottom Screen in Play",
        description = "Show your game notes, play timer, and device status on the bottom screen while playing"
    ),
    OLED_PROTECTION(
        label = "Pure Black Screen Saver",
        description = "Turn unused areas of the bottom screen pure black to save battery and protect the panel"
    ),
    DISPLAY_DIAGNOSTICS(
        label = "Screen Details & Setup",
        description = "Check screen sizes, smoothness, and choose which screen acts as the companion"
    ),
    DECK_DENSITY_SCALING(
        label = "Screen Size & Fit",
        description = "See how layouts adapt between the wide top screen and compact bottom screen"
    ),

    // ── Page 1, Slot 2,2: Bottom Screen Dock (6) ─────────────────────────────
    SECONDARY_BOTTOM_DOCK(
        label = "Quick-Launch Dock",
        description = "Set up the row of quick-launch app buttons along the bottom screen"
    ),
    DOCK_AUTO_HIDE(
        label = "4-Second Auto-Hide",
        description = "Automatically tuck away the bottom shortcut bar after 4 seconds of no touch"
    ),
    DOCK_SLOT_COUNT(
        label = "Shortcut Count (2–6)",
        description = "Pick how many quick-launch app circles sit next to Apps on the bottom bar"
    ),
    DOCK_SLOTS_1_TO_3(
        label = "Edit Shortcuts 1–3",
        description = "Pick or clear the first three quick-launch app buttons on the left"
    ),
    DOCK_SLOTS_4_TO_6(
        label = "Edit Shortcuts 4–6",
        description = "Pick or clear the extra quick-launch app buttons on the right"
    ),
    DOCK_CLEAR_SHORTCUTS(
        label = "Clear All Shortcuts",
        description = "Remove every pinned app from your bottom quick-launch bar"
    ),

    // ── Page 1, Slot 2,3: Controller & Input (6) ─────────────────────────────
    CONTROLLER_MAPPING(
        label = "Button Icons Style",
        description = "Show Xbox, PlayStation, Nintendo, or simple neutral button icons on screen"
    ),
    BUTTON_ERA_STYLE(
        label = "Classic Button Look",
        description = "Pick classic or modern button cap looks across your chosen controller family"
    ),
    INPUT_AND_HAPTICS(
        label = "Swap Confirm & Back",
        description = "Flip the Confirm and Back buttons to match Nintendo or Xbox muscle memory"
    ),
    HAPTIC_FEEDBACK(
        label = "Gentle Vibration",
        description = "Turn soft controller clicks on or off when moving through menus or starting games"
    ),
    ANALOG_SENSITIVITY(
        label = "Thumbstick Sensitivity",
        description = "Adjust how far you push the left stick before menus move, stopping unwanted drift"
    ),
    CONTROLLER_SHORTCUTS(
        label = "Button Shortcuts Guide",
        description = "Quick list of helpful shoulder, search, favorite, and screen-swap shortcuts"
    ),

    // ── Page 2, Slot 3,1: Theme & Visuals (6) ────────────────────────────────
    APPEARANCE_AND_THEME(
        label = "Page Color Theme",
        description = "Give each main page its own accent color or lock one color across the whole app"
    ),
    FIXED_NEON_PRESETS(
        label = "Single Color Presets",
        description = "Pick one steady Violet, Coral, Gold, Cyan, or Emerald accent color everywhere"
    ),
    DYNAMIC_BACKDROP_GLOW(
        label = "Cover Art Glow",
        description = "Softly tint the background behind your library using colors from the game cover"
    ),
    CARD_LIST_DENSITY(
        label = "Card Look & Feel",
        description = "See how dark glass cards, clean focus outlines, and tidy spacing keep menus calm"
    ),
    TYPOGRAPHY_BRAND_MARK(
        label = "Logo & Text Style",
        description = "Preview the dual-screen Infinity emblem, clean lettering, and display fonts"
    ),
    CLAMSHELL_PREVIEW(
        label = "Dual-Screen Preview",
        description = "Check how the top showcase and bottom companion screen sizes pair together"
    ),

    // ── Page 2, Slot 3,2: Android Apps & Games (6) ───────────────────────────
    ANDROID_GAMES_AND_FOLDERS(
        label = "Apps & Game Pinning",
        description = "Browse installed Android apps, pin games to your shelf, or hide apps you skip",
        supportsScopeJump = true
    ),
    CUSTOM_APP_FOLDERS(
        label = "Custom App Folders",
        description = "Create named, color-coded folders of Android apps on your main console wheel"
    ),
    HIDDEN_SYSTEM_APPS(
        label = "Hidden Android Apps",
        description = "See Android apps you hid from the app drawer and bring any of them back"
    ),
    PINNED_ANDROID_GAMES(
        label = "Pinned Android Games",
        description = "See Android games that are pinned right alongside your console shelves"
    ),
    SCREEN_LAUNCH_RULES(
        label = "Which Screen Opens Apps",
        description = "See how shelf games open on the top screen while dock shortcuts open on the bottom"
    ),
    REFRESH_INSTALLED_APPS(
        label = "Find New Android Apps",
        description = "Check your device again right after installing new Android games or player apps"
    ),

    // ── Page 2, Slot 3,3: RomM Cloud Server (6) ──────────────────────────────
    ROMM_ACCOUNT(
        label = "Server Address & Login",
        description = "Connect to your home RomM game server using its web address and your login"
    ),
    ROMM_TOKEN_AUTH(
        label = "Access Key Sign-In",
        description = "Sign in with a username and password or a personal access key from RomM"
    ),
    ROMM_SYNC_OPTIONS(
        label = "Auto-Get Cover Art",
        description = "Automatically download box covers and details right after a game finishes downloading"
    ),
    ROMM_SERVER_STATUS(
        label = "Server Health & Counts",
        description = "Check if your RomM server is reachable, who is signed in, and how many games match"
    ),
    ROMM_REMOTE_SYSTEMS(
        label = "Consoles on Server",
        description = "Browse every console waiting on your RomM server and how many games it holds"
    ),
    ROMM_DISCONNECT(
        label = "Sign Out of RomM",
        description = "Disconnect your RomM server and clear your saved sign-in from this device"
    ),

    // ── Page 2, Slot 4,1: RetroAchievements (6) ──────────────────────────────
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "Sign In & Personal Key",
        description = "Connect your RetroAchievements account with your username and personal web key"
    ),
    RA_PROFILE_SUMMARY(
        label = "Points & Rank Summary",
        description = "See your total achievement points, completed games, and profile standing"
    ),
    RA_WANT_TO_PLAY(
        label = "Want-to-Play List",
        description = "Check the games you marked Want to Play on RetroAchievements"
    ),
    RA_RECENT_UNLOCKS(
        label = "Recent Trophies",
        description = "See your recently earned achievement trophies and completion progress"
    ),
    RA_RESYNC_PROGRESS(
        label = "Update Achievements",
        description = "Fetch your latest achievement points, unlocked trophies, and Want-to-Play list now"
    ),
    RA_SIGN_OUT(
        label = "Sign Out of Achievements",
        description = "Disconnect your RetroAchievements account and erase your saved key"
    ),

    // ── Page 2, Slot 4,2: Artwork & Scrapers (6) ─────────────────────────────
    ARTWORK_SCRAPERS(
        label = "Extra Artwork Logins",
        description = "Add an optional ScreenScraper or SteamGridDB account for richer game info and banners"
    ),
    STEAMGRIDDB_SCRAPER(
        label = "Wide Banners Key",
        description = "Add an optional free SteamGridDB key for widescreen hero banners and clean logos"
    ),
    ARTWORK_AND_SCRAPING(
        label = "Download Game Artwork",
        description = "Start, watch, or stop background cover downloads for missing or all games"
    ),
    LIBRETRO_SCRAPER_STATUS(
        label = "Built-In Free Covers",
        description = "Check the instant built-in cover art source that works with zero sign-in"
    ),
    ESDE_GAMELIST_IMPORTER(
        label = "Import Saved Game Info",
        description = "Automatically reuse existing box covers and descriptions found in your folders"
    ),
    MISSING_ARTWORK_AUDIT(
        label = "Check Missing Covers",
        description = "See how many games have covers vs how many still need artwork downloaded"
    ),

    // ── Page 2, Slot 4,3: Home Launcher & Setup (6) ──────────────────────────
    SYSTEM_LAUNCHER(
        label = "Make Main Home Screen",
        description = "Set Infinity-FE as your device Home screen so pressing Home brings you straight back"
    ),
    ANDROID_HOME_PICKER(
        label = "Switch Home App",
        description = "Open Android's Home app chooser to switch between launchers anytime"
    ),
    SETUP_WIZARD_RESET(
        label = "Re-Run Setup Guide",
        description = "Open the friendly 7-step setup guide again from the beginning"
    ),
    ONBOARDING_READINESS(
        label = "Setup Checklist",
        description = "See at a glance if your games folder, permissions, and players are all ready"
    ),
    LAUNCH_HANDOFF_GRACE(
        label = "Smooth Game Switching",
        description = "See how the app pauses the bottom screen smoothly while launching a game"
    ),
    THOR_SHORTCUT_LEGEND(
        label = "Device Quick Shortcuts",
        description = "Quick reminder for swapping screens, switching tabs, and opening the bottom dock"
    ),

    // ── Page 3, Slot 5,1: Permissions & Roles (6) ────────────────────────────
    SYSTEM_PERMISSIONS(
        label = "All Phone Permissions",
        description = "Check all 6 Android permissions in one spot and grant anything missing"
    ),
    PERMISSION_ALL_FILES(
        label = "Full Storage Access",
        description = "Required permission so the app can read game folders, saves, and covers"
    ),
    PERMISSION_HOME_OVERLAY(
        label = "Home & Floating Tools",
        description = "Allow Infinity-FE to act as your Home screen and show quick overlays"
    ),
    PERMISSION_USAGE_STATS(
        label = "Playtime Tracking",
        description = "Allow Android usage access so the app can track how long you play each game"
    ),
    PERMISSION_NOTIFICATIONS(
        label = "Download Alerts",
        description = "Allow notifications so you can see progress when games download in the background"
    ),
    PERMISSION_BATTERY(
        label = "Prevent Download Pauses",
        description = "Stop Android battery-saving rules from interrupting large game downloads"
    ),

    // ── Page 3, Slot 5,2: Backups & Password Vault (6) ───────────────────────
    BACKUP_AND_RESTORE(
        label = "Full Backup & Restore",
        description = "Save a backup file of your settings and lists, or restore one later"
    ),
    EXPORT_CONFIG_JSON(
        label = "Save Settings Backup",
        description = "Save your preferences, custom folders, dock shortcuts, and player picks to a file"
    ),
    IMPORT_CONFIG_JSON(
        label = "Restore Settings Backup",
        description = "Load a backup file you saved earlier to bring back your layout and lists"
    ),
    VAULT_CRYPTO_STATUS(
        label = "Locked Password Storage",
        description = "Check the private encrypted lockbox protecting your logins and keys on this device"
    ),
    ROOM_DATABASE_HEALTH(
        label = "Game Catalog Storage",
        description = "Check how many games, consoles, and collections are safely stored on device"
    ),
    SECRET_REDACTION_POLICY(
        label = "Keep Passwords Private",
        description = "Confirm that passwords and keys are always stripped out of backups and reports"
    ),

    // ── Page 3, Slot 5,3: Downloads & Network (6) ────────────────────────────
    DOWNLOADS_ACTIVE_QUEUE(
        label = "Active Downloads",
        description = "Watch games currently downloading from your server and check their progress"
    ),
    DOWNLOADS_JOB_HISTORY(
        label = "Finished & Failed",
        description = "See completed or failed game downloads and retry anything that stalled"
    ),
    BACKGROUND_SCRAPE_WORKER(
        label = "Background Artwork",
        description = "Check progress when box covers are downloading quietly in the background"
    ),
    WIFI_LINK_READINESS(
        label = "Wi-Fi & Server Check",
        description = "Make sure Wi-Fi is connected and ready for game downloads and achievements"
    ),
    DOWNLOAD_AUTO_SCRAPE(
        label = "Auto-Get Covers",
        description = "Automatically look up box covers as soon as each downloaded game finishes"
    ),
    DOWNLOAD_TARGET_FOLDERS(
        label = "Download Save Folders",
        description = "See which folders on your device receive downloaded games and artwork"
    ),

    // ── Page 3, Slot 6,1: Device Health (6) ──────────────────────────────────
    ABOUT_DEVICE_TELEMETRY(
        label = "Device Health Overview",
        description = "Live battery level, memory, Wi-Fi status, and connected screen details"
    ),
    THOR_PANEL_SPECS(
        label = "Screen Specs",
        description = "View size, sharpness, and refresh speed for both your top and bottom screens"
    ),
    BATTERY_POWER_STATE(
        label = "Battery & Charging",
        description = "Check live battery percentage, charging status, temperature, and power rules"
    ),
    CPU_ABI_ANDROID_OS(
        label = "Chip & Android Version",
        description = "See your device model, Android version, processor type, and memory use"
    ),
    WIFI_TELEMETRY_PROBE(
        label = "Wi-Fi Status Check",
        description = "Check your live wireless connection for local servers and online covers"
    ),
    THOR_CLAMSHELL_PROFILE(
        label = "Dual-Screen Layout",
        description = "See how your device screens are arranged and whether screen swap is active"
    ),

    // ── Page 3, Slot 6,2: Activity & Error Logs (6) ──────────────────────────
    ABOUT_CRASH_LOGS(
        label = "Problem Reports",
        description = "View any unexpected errors and save a safe report with passwords removed"
    ),
    DIAGNOSTICS_LOGS(
        label = "All Activity Logs",
        description = "Browse and search recent app activity across games, folders, and servers",
        supportsScopeJump = true
    ),
    EMULATOR_LAUNCH_LOGS(
        label = "Game Launch Logs",
        description = "Recent notes showing what happened when you started a game or player app",
        supportsScopeJump = true
    ),
    SCANNER_SCRAPER_LOGS(
        label = "Library & Cover Logs",
        description = "Recent notes from scanning game folders and downloading box art",
        supportsScopeJump = true
    ),
    CLOUD_SYNC_LOGS(
        label = "Server & Trophy Logs",
        description = "Recent notes from RomM downloads and RetroAchievements updates",
        supportsScopeJump = true
    ),
    LOG_BUFFER_ACTIONS(
        label = "Save or Clear Logs",
        description = "Save a safe text report for troubleshooting or clear old activity notes"
    ),

    // ── Page 3, Slot 6,3: About Infinity-FE (6) ──────────────────────────────
    ABOUT_APP_VERSION(
        label = "Version & Device Info",
        description = "See which version of Infinity-FE you are running and basic device details"
    ),
    ABOUT_LIBRARY_STATS(
        label = "Library & Playtime Stats",
        description = "See total games, active consoles, hours played, favorites, and cover counts"
    ),
    ABOUT_STORAGE_HEALTH(
        label = "Storage & Safety Check",
        description = "Verify your game folders, permissions, saved library, and locked password storage"
    ),
    ABOUT_DESIGN_TYPOGRAPHY(
        label = "Design & Fonts",
        description = "See details about the dual-screen Infinity look, fonts, and dark screen palette"
    ),
    ABOUT_DUAL_SCREEN_ARCH(
        label = "How Dual-Screen Works",
        description = "See how the top controller screen and bottom touch companion stay in sync"
    ),
    ABOUT_EXPORT_SUPPORT(
        label = "Save Help Report",
        description = "Save a safe activity report or settings backup to share when asking for help"
    );

    companion object {
        fun search(query: String): List<SettingsSubcategory> {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return entries
            val tokens = trimmed.lowercase().split(' ').filter { it.isNotBlank() }
            return entries.filter { sub ->
                val parent = SettingsCategory.parentOf(sub)
                val haystack = "${sub.label} ${sub.description} ${parent.label}".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }
}

/**
 * Intuitive 3×6 (18 Categories × 6 Subcategories = 108 Filled Tiles) settings taxonomy:
 * - Page 1 (Rows 1–2): Core Daily Setup
 * - Page 2 (Rows 3–4): Visuals, Android & Cloud Services
 * - Page 3 (Rows 5–6): System, Security, Health, Logs & About
 */
enum class SettingsCategory(
    val label: String,
    val description: String,
    val subcategories: List<SettingsSubcategory>
) {
    // Page 1 — Core Daily Setup
    ROM_FOLDERS(
        label = "Game Folders & Storage",
        description = "Pick your main games folder, artwork folder, custom console paths, and storage access",
        subcategories = listOf(
            SettingsSubcategory.STORAGE_AND_FOLDERS,
            SettingsSubcategory.MEDIA_STORAGE,
            SettingsSubcategory.PLATFORM_FOLDERS,
            SettingsSubcategory.ESDE_MEDIA_IMPORT,
            SettingsSubcategory.CONSOLE_FOLDER_GROUPING,
            SettingsSubcategory.STORAGE_ACCESS_GRANT
        )
    ),
    LIBRARY(
        label = "Library & Scanning",
        description = "Scan for new games, unhide hidden titles, fetch missing covers, and view game counts",
        subcategories = listOf(
            SettingsSubcategory.LIBRARY_SCANNING,
            SettingsSubcategory.LIBRARY_VISIBILITY,
            SettingsSubcategory.SCRAPE_MISSING_COVERS,
            SettingsSubcategory.RESCRAPE_FULL_LIBRARY,
            SettingsSubcategory.SYSTEM_ROM_COUNTS,
            SettingsSubcategory.COLLECTIONS_FAVORITES
        )
    ),
    EMULATORS(
        label = "Game Players & Apps",
        description = "Auto-match game players, pick a player per console, check installed apps, and reset picks",
        subcategories = listOf(
            SettingsSubcategory.EMULATOR_AUTO_SETUP,
            SettingsSubcategory.MANAGE_ALL_EMULATORS,
            SettingsSubcategory.DETECTED_RETROARCH_CORES,
            SettingsSubcategory.STANDALONE_EMULATOR_APPS,
            SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD,
            SettingsSubcategory.RESET_CONSOLE_OVERRIDES
        )
    ),
    DISPLAY(
        label = "Screens & Dual Display",
        description = "Dual or single screen mode, screen swap, bottom screen during play, and screen saver",
        subcategories = listOf(
            SettingsSubcategory.DISPLAY_MODE,
            SettingsSubcategory.SCREEN_SWAP,
            SettingsSubcategory.IN_GAME_COMPANION,
            SettingsSubcategory.OLED_PROTECTION,
            SettingsSubcategory.DISPLAY_DIAGNOSTICS,
            SettingsSubcategory.DECK_DENSITY_SCALING
        )
    ),
    BOTTOM_DOCK(
        label = "Bottom Screen Dock",
        description = "Quick-launch app buttons, 4-second auto-hide, shortcut count (2–6), and clearing slots",
        subcategories = listOf(
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK,
            SettingsSubcategory.DOCK_AUTO_HIDE,
            SettingsSubcategory.DOCK_SLOT_COUNT,
            SettingsSubcategory.DOCK_SLOTS_1_TO_3,
            SettingsSubcategory.DOCK_SLOTS_4_TO_6,
            SettingsSubcategory.DOCK_CLEAR_SHORTCUTS
        )
    ),
    CONTROLS(
        label = "Controller & Input",
        description = "Button icon styles, classic button looks, Confirm/Back swap, vibration, and stick feel",
        subcategories = listOf(
            SettingsSubcategory.CONTROLLER_MAPPING,
            SettingsSubcategory.BUTTON_ERA_STYLE,
            SettingsSubcategory.INPUT_AND_HAPTICS,
            SettingsSubcategory.HAPTIC_FEEDBACK,
            SettingsSubcategory.ANALOG_SENSITIVITY,
            SettingsSubcategory.CONTROLLER_SHORTCUTS
        )
    ),

    // Page 2 — Visuals, Android & Cloud Services
    THEME_VISUALS(
        label = "Theme & Visuals",
        description = "Page accent colors, single-color presets, cover art glow, and clean dark card look",
        subcategories = listOf(
            SettingsSubcategory.APPEARANCE_AND_THEME,
            SettingsSubcategory.FIXED_NEON_PRESETS,
            SettingsSubcategory.DYNAMIC_BACKDROP_GLOW,
            SettingsSubcategory.CARD_LIST_DENSITY,
            SettingsSubcategory.TYPOGRAPHY_BRAND_MARK,
            SettingsSubcategory.CLAMSHELL_PREVIEW
        )
    ),
    ANDROID_APPS(
        label = "Android Apps & Games",
        description = "Pin Android games to your shelf, create app folders, manage hidden apps, and refresh apps",
        subcategories = listOf(
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.CUSTOM_APP_FOLDERS,
            SettingsSubcategory.HIDDEN_SYSTEM_APPS,
            SettingsSubcategory.PINNED_ANDROID_GAMES,
            SettingsSubcategory.SCREEN_LAUNCH_RULES,
            SettingsSubcategory.REFRESH_INSTALLED_APPS
        )
    ),
    ACCOUNTS(
        label = "RomM Game Server",
        description = "Connect your RomM server, pick sign-in style, view remote consoles, and auto-get covers",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.ROMM_TOKEN_AUTH,
            SettingsSubcategory.ROMM_SYNC_OPTIONS,
            SettingsSubcategory.ROMM_SERVER_STATUS,
            SettingsSubcategory.ROMM_REMOTE_SYSTEMS,
            SettingsSubcategory.ROMM_DISCONNECT
        )
    ),
    RETROACHIEVEMENTS(
        label = "RetroAchievements",
        description = "Sign in to RetroAchievements, view points, Want-to-Play list, and recent trophies",
        subcategories = listOf(
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.RA_PROFILE_SUMMARY,
            SettingsSubcategory.RA_WANT_TO_PLAY,
            SettingsSubcategory.RA_RECENT_UNLOCKS,
            SettingsSubcategory.RA_RESYNC_PROGRESS,
            SettingsSubcategory.RA_SIGN_OUT
        )
    ),
    ARTWORK_SCRAPERS(
        label = "Artwork & Covers",
        description = "Free built-in covers, optional banner keys, batch cover downloads, and missing cover checks",
        subcategories = listOf(
            SettingsSubcategory.ARTWORK_SCRAPERS,
            SettingsSubcategory.STEAMGRIDDB_SCRAPER,
            SettingsSubcategory.ARTWORK_AND_SCRAPING,
            SettingsSubcategory.LIBRETRO_SCRAPER_STATUS,
            SettingsSubcategory.ESDE_GAMELIST_IMPORTER,
            SettingsSubcategory.MISSING_ARTWORK_AUDIT
        )
    ),
    LAUNCHER_SETUP(
        label = "Home App & Setup Guide",
        description = "Make Infinity-FE your default Home screen, check setup progress, or re-run the 7-step guide",
        subcategories = listOf(
            SettingsSubcategory.SYSTEM_LAUNCHER,
            SettingsSubcategory.ANDROID_HOME_PICKER,
            SettingsSubcategory.SETUP_WIZARD_RESET,
            SettingsSubcategory.ONBOARDING_READINESS,
            SettingsSubcategory.LAUNCH_HANDOFF_GRACE,
            SettingsSubcategory.THOR_SHORTCUT_LEGEND
        )
    ),

    // Page 3 — System, Security, Health, Logs & About
    PERMISSIONS_ROLES(
        label = "Phone Permissions",
        description = "Full storage access, Home screen role, floating tools, playtime tracking, alerts, and battery",
        subcategories = listOf(
            SettingsSubcategory.SYSTEM_PERMISSIONS,
            SettingsSubcategory.PERMISSION_ALL_FILES,
            SettingsSubcategory.PERMISSION_HOME_OVERLAY,
            SettingsSubcategory.PERMISSION_USAGE_STATS,
            SettingsSubcategory.PERMISSION_NOTIFICATIONS,
            SettingsSubcategory.PERMISSION_BATTERY
        )
    ),
    BACKUPS_VAULT(
        label = "Backups & Password Lockbox",
        description = "Save or restore settings backups while keeping your passwords locked safely on your device",
        subcategories = listOf(
            SettingsSubcategory.BACKUP_AND_RESTORE,
            SettingsSubcategory.EXPORT_CONFIG_JSON,
            SettingsSubcategory.IMPORT_CONFIG_JSON,
            SettingsSubcategory.VAULT_CRYPTO_STATUS,
            SettingsSubcategory.ROOM_DATABASE_HEALTH,
            SettingsSubcategory.SECRET_REDACTION_POLICY
        )
    ),
    DOWNLOADS_NETWORK(
        label = "Downloads & Wi-Fi",
        description = "Active game downloads, finished or failed jobs, background cover downloads, and Wi-Fi status",
        subcategories = listOf(
            SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE,
            SettingsSubcategory.DOWNLOADS_JOB_HISTORY,
            SettingsSubcategory.BACKGROUND_SCRAPE_WORKER,
            SettingsSubcategory.WIFI_LINK_READINESS,
            SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE,
            SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS
        )
    ),
    DEVICE_TELEMETRY(
        label = "Device Health",
        description = "Screen specs, battery & charging, chip & Android version, Wi-Fi check, and dual-screen info",
        subcategories = listOf(
            SettingsSubcategory.ABOUT_DEVICE_TELEMETRY,
            SettingsSubcategory.THOR_PANEL_SPECS,
            SettingsSubcategory.BATTERY_POWER_STATE,
            SettingsSubcategory.CPU_ABI_ANDROID_OS,
            SettingsSubcategory.WIFI_TELEMETRY_PROBE,
            SettingsSubcategory.THOR_CLAMSHELL_PROFILE
        )
    ),
    DIAGNOSTICS_LOGS(
        label = "Activity & Error Logs",
        description = "Problem reports, recent game launch or scan notes, and safe help report saving",
        subcategories = listOf(
            SettingsSubcategory.ABOUT_CRASH_LOGS,
            SettingsSubcategory.DIAGNOSTICS_LOGS,
            SettingsSubcategory.EMULATOR_LAUNCH_LOGS,
            SettingsSubcategory.SCANNER_SCRAPER_LOGS,
            SettingsSubcategory.CLOUD_SYNC_LOGS,
            SettingsSubcategory.LOG_BUFFER_ACTIONS
        )
    ),
    ABOUT(
        label = "About Infinity-FE",
        description = "App version, total games and playtime stats, storage safety check, and dual-screen overview",
        subcategories = listOf(
            SettingsSubcategory.ABOUT_APP_VERSION,
            SettingsSubcategory.ABOUT_LIBRARY_STATS,
            SettingsSubcategory.ABOUT_STORAGE_HEALTH,
            SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY,
            SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH,
            SettingsSubcategory.ABOUT_EXPORT_SUPPORT
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: ROM_FOLDERS
    }
}
