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
 * Streamlined 20-item Settings index across 6 categories (real working tiles only in the 3x2 grid,
 * plus a single unified About & Activity Logs destination).
 */
enum class SettingsSubcategory(
    val label: String,
    val description: String,
    val searchKeywords: String = "",
    val isSubpage: Boolean = true,
    val supportsScopeJump: Boolean = false
) {
    // ── 1. Games & Storage (4) ───────────────────────────────────────────────
    STORAGE_AND_FOLDERS(
        label = "Games & Cover Folders",
        description = "Pick where your games and downloaded covers live, and allow full folder access",
        searchKeywords = "rom folder storage access sd card sorted console subfolders media artwork box art covers folder location"
    ),
    PLATFORM_FOLDERS(
        label = "Console Folders",
        description = "Pick a separate game folder for any single console",
        searchKeywords = "custom system platform folder path override",
        supportsScopeJump = true
    ),
    LIBRARY_SCANNING(
        label = "Scan & Hidden Games",
        description = "Check for newly added games, rescan everything, or show hidden games",
        searchKeywords = "scan rescan refresh library find new games count hidden visibility unhide"
    ),
    BACKUP_AND_RESTORE(
        label = "Backups & Restore",
        description = "Save a backup file of your settings and lists, or restore one later",
        searchKeywords = "backup export import restore config json password lockbox"
    ),

    // ── 2. Screens & Dock (3) ────────────────────────────────────────────────
    DISPLAY_MODE(
        label = "Screen Layout & Swap",
        description = "Switch between Dual-Screen and Single-Screen mode, swap screens, or wake the bottom screen",
        searchKeywords = "dual single screen layout display mode clamshell swap flip top bottom screens hold select wake reopen secondary"
    ),
    IN_GAME_COMPANION(
        label = "Play Companion",
        description = "Show game notes and play timer while playing, start pure black to save battery, or hand over to two-screen games",
        searchKeywords = "companion in-game notes timer second screen play oled black dimmer burn-in screen saver battery dual handoff"
    ),
    SECONDARY_BOTTOM_DOCK(
        label = "Bottom App Bar",
        description = "Pick 2 to 6 quick-launch app shortcuts and set 4-second auto-hide on the bottom bar",
        searchKeywords = "bottom dock shortcuts quick launch bar auto-hide slots clear"
    ),

    // ── 3. Online & Artwork (4) ──────────────────────────────────────────────
    ROMM_ACCOUNT(
        label = "RomM Game Server",
        description = "Connect to your home game server, auto-fetch covers after downloads, and clear download history",
        searchKeywords = "romm server login address password access code token sign out sync downloads wifi queue finished clear auto cover"
    ),
    RETRO_ACHIEVEMENTS_ACCOUNT(
        label = "RetroAchievements",
        description = "Sign in to track game trophies, total points, and your Want-to-Play list",
        searchKeywords = "retroachievements trophies points rank want to play key sign out"
    ),
    ARTWORK_SCRAPERS(
        label = "Cover & Banner Logins",
        description = "Connect ScreenScraper or SteamGridDB for richer box art, wide banners, and game summaries",
        searchKeywords = "screenscraper steamgriddb wide hero banner clear logo key artwork login account covers metadata"
    ),
    ARTWORK_AND_SCRAPING(
        label = "Download Covers",
        description = "Download missing covers, refresh all artwork, or reuse covers already in your folders",
        searchKeywords = "scrape download missing covers box art refresh local import"
    ),

    // ── 4. Players & Android (4) ─────────────────────────────────────────────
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
        label = "Android Apps & Folders",
        description = "Create color-coded app folders on your console shelf, pin Android games, or hide apps",
        searchKeywords = "android apps games pin shelf hidden refresh installed custom app folders group color",
        supportsScopeJump = true
    ),
    SYSTEM_PERMISSIONS(
        label = "Permissions & Home",
        description = "Make Infinity your main Home screen and allow device permissions in one place",
        searchKeywords = "permissions storage files overlay usage playtime notifications battery home screen launcher default android chooser"
    ),

    // ── 5. Controls & Look (4) ───────────────────────────────────────────────
    CONTROLLER_MAPPING(
        label = "Buttons, Sound & Vibration",
        description = "Pick button icon styles, swap Confirm/Back, adjust menu sound & music volume sliders, and toggle vibration",
        searchKeywords = "controller buttons icons xbox playstation nintendo era shortcuts swap confirm back a b vibration haptics click sound audio music volume mute marimba ambient"
    ),
    ANALOG_SENSITIVITY(
        label = "Thumbstick Feel",
        description = "Adjust how far you push the left stick before menus move to prevent drift",
        searchKeywords = "analog thumbstick sensitivity deadzone drift stick"
    ),
    APPEARANCE_AND_THEME(
        label = "Colors & Cover Glow",
        description = "Give each main page its own accent color, lock one color everywhere, or toggle cover art glow",
        searchKeywords = "theme colors neon violet coral gold cyan emerald look cover art glow dynamic backdrop ambient tint"
    ),
    CHILD_AND_GUEST_MODE(
        label = "Child & Guest Mode",
        description = "Configure 3 kid-friendly profiles, selectable Kid OS Worlds, screen-time limits, Kids Stats, Parent PIN, and Guest Mode Lock",
        searchKeywords = "child mode kids kid os world starry space candy arcade sunny toybox dino jungle parental pin lock screen time limit bonus reset safe volume brightness night dim approved games allowlist kids stats playtime chart sessions guest mode edit lock",
        supportsScopeJump = true
    ),
    SETUP_WIZARD_RESET(
        label = "Setup Guide",
        description = "Open the friendly 7-step setup guide again from the beginning anytime",
        searchKeywords = "setup wizard guide onboarding welcome steps rerun"
    ),

    // ── 6. About & Activity Logs (1 Unified Page) ────────────────────────────
    ABOUT_OVERVIEW(
        label = "About & Activity Logs",
        description = "View app version, library stats, device health, and browse or save safe activity logs",
        searchKeywords = "about version build device dual screen stats library playtime hours games consoles favorites covers device health battery charging wifi crash errors problem bug report safe export activity logs launch scan server clear save storage safety lockbox",
        supportsScopeJump = true
    );

    companion object {
        fun search(query: String, includeDock: Boolean = true): List<SettingsSubcategory> {
            val pool = if (includeDock) entries else entries.filterNot { it == SECONDARY_BOTTOM_DOCK }
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return pool
            val tokens = trimmed.lowercase().split(' ').filter { it.isNotBlank() }
            return pool.filter { sub ->
                val parent = SettingsCategory.parentOf(sub)
                val parentLabel = if (!includeDock && parent == SettingsCategory.DISPLAY) "Screens" else parent.label
                val haystack = "${sub.label} ${sub.description} ${sub.searchKeywords} $parentLabel".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }
}

/**
 * Single-page 3x2 Settings taxonomy: 6 Categories showing only real working tiles (plus unified About page).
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
            SettingsSubcategory.PLATFORM_FOLDERS,
            SettingsSubcategory.LIBRARY_SCANNING,
            SettingsSubcategory.BACKUP_AND_RESTORE
        )
    ),
    DISPLAY(
        label = "Screens & Dock",
        description = "Screen layout and swap, while-playing companion and pure black saver, and bottom app bar",
        subcategories = listOf(
            SettingsSubcategory.DISPLAY_MODE,
            SettingsSubcategory.IN_GAME_COMPANION,
            SettingsSubcategory.SECONDARY_BOTTOM_DOCK
        )
    ),
    ACCOUNTS(
        label = "Online & Artwork",
        description = "Connect your RomM game server, RetroAchievements, ScreenScraper, SteamGridDB, and download covers",
        subcategories = listOf(
            SettingsSubcategory.ROMM_ACCOUNT,
            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT,
            SettingsSubcategory.ARTWORK_SCRAPERS,
            SettingsSubcategory.ARTWORK_AND_SCRAPING
        )
    ),
    EMULATORS(
        label = "Players & Android",
        description = "Auto-pick game players, choose per-console players, manage Android app folders, and allow permissions",
        subcategories = listOf(
            SettingsSubcategory.EMULATOR_AUTO_SETUP,
            SettingsSubcategory.MANAGE_ALL_EMULATORS,
            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS,
            SettingsSubcategory.SYSTEM_PERMISSIONS
        )
    ),
    CONTROLS(
        label = "Controls & Look",
        description = "Button icon style, sound & music volume, vibration, thumbstick feel, page colors, Child & Guest Mode, and setup guide",
        subcategories = listOf(
            SettingsSubcategory.CONTROLLER_MAPPING,
            SettingsSubcategory.ANALOG_SENSITIVITY,
            SettingsSubcategory.APPEARANCE_AND_THEME,
            SettingsSubcategory.CHILD_AND_GUEST_MODE,
            SettingsSubcategory.SETUP_WIZARD_RESET
        )
    ),
    ABOUT(
        label = "About & Logs",
        description = "App version, library and play stats, device health, and safe activity log tools in one page",
        subcategories = listOf(
            SettingsSubcategory.ABOUT_OVERVIEW
        )
    );

    fun visibleSubcategories(includeDock: Boolean): List<SettingsSubcategory> =
        if (includeDock) subcategories else subcategories.filterNot { it == SettingsSubcategory.SECONDARY_BOTTOM_DOCK }

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { subcategory in it.subcategories } ?: LIBRARY
    }
}
