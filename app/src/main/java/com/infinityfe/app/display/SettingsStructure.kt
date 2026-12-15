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
        accentHex = "#94A3B8",
        description = "Pocket and dual-screen portable game systems"
    ),
    HOME_CONSOLE(
        id = "category_home_console",
        displayName = "Home Console",
        shortName = "HOME",
        accentHex = "#94A3B8",
        description = "Classic TV cartridge and disc game systems"
    ),
    HYBRID(
        id = "category_hybrid",
        displayName = "Hybrid",
        shortName = "HYBRID",
        accentHex = "#94A3B8",
        description = "Switchable TV and handheld game systems"
    ),
    ARCADE(
        id = "category_arcade",
        displayName = "Arcade",
        shortName = "ARCADE",
        accentHex = "#94A3B8",
        description = "Classic coin-op arcade machines and fighters"
    ),
    COMPUTERS_PORTS(
        id = "category_computers_ports",
        displayName = "Computers & Ports",
        shortName = "COMPUTERS",
        accentHex = "#94A3B8",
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
 * Direct 7-tab SteamOS Settings pages + focused System drill-down hubs.
 */
enum class SettingsSubcategory(
    val label: String,
    val description: String,
    val searchKeywords: String = "",
    val isSubpage: Boolean = true,
    val supportsScopeJump: Boolean = false
) {
    // ── 7 Primary SteamOS Tab Views ──────────────────────────────────────────
    LIBRARY_TAB(
        label = "Library",
        description = "ROM folders 1 & 2, artwork folder, library scan, region clones, Wi-Fi auto-scrape, hidden games, playtime stats, and ES-DE export",
        searchKeywords = "rom folder storage sd card secondary artwork covers scan rescan full quick delta region clones usa europe japan auto scrape wifi hidden games unhide playtime stats es-de gamelist xml export"
    ),
    EMULATORS_TAB(
        label = "Emulators",
        description = "Auto-pick players, owned games filter, search, and per-console emulator, custom folder, and BIOS badges",
        searchKeywords = "emulator player retroarch core standalone auto detect auto pick per console custom folder override ready needs setup custom bios badges",
        supportsScopeJump = true
    ),
    DISPLAY_TAB(
        label = "Display",
        description = "Dual/Single screen mode, bottom screen reset, Play Companion, telemetry, clock format, bottom dock, accent theme, blur, zoom, and OLED dim",
        searchKeywords = "dual single screen mode reset bottom companion while playing hardware telemetry cpu gpu temp battery clock 12 hour 24 hour bottom app dock auto-hide shortcuts accent color theme cover blur zoom launch ignition idle oled amoled dim"
    ),
    SOUND_AND_CONTROLS_TAB(
        label = "Sound & Controls",
        description = "Button icon style, A/B swap, thumbstick deadzone, vibration, UI sound profile, menu & music volume, and custom music folder",
        searchKeywords = "controller buttons ayn xbox playstation switch swap confirm back a b thumbstick analog deadzone drift vibration haptics rumble audio sound profile subtle tick airy sweep switch crisp steamos matte warm marimba menu click ticks volume slider mute background music custom folder mp3 flac ogg"
    ),
    CHILD_AND_GUEST_MODE(
        label = "Family & Child Mode",
        description = "3 kid-friendly profiles, Kid OS Worlds, approved games, screen-time limits, Kids Stats, Parent PIN, and Guest Edit Lock",
        searchKeywords = "family child mode kids kid os world starry space candy arcade sunny toybox dino jungle parental pin lock screen time limit bonus reset safe volume brightness night dim approved games allowlist kids stats playtime chart sessions guest mode edit lock",
        supportsScopeJump = true
    ),
    ONLINE_TAB(
        label = "Online",
        description = "RomM & RetroAchievements account status, Libretro default & SteamGridDB scrapers, global search, and gameplay download pause",
        searchKeywords = "online services romm server retroachievements status sign in sign out libretro steamgriddb api key artwork scraper global search pause downloads gameplay auto fetch art"
    ),
    SYSTEM_TAB(
        label = "System",
        description = "Game switch confirmation, Library Health Doctor & BIOS check, Backups & Save Vault, permissions, setup guide, and logs",
        searchKeywords = "system ask before switching running games library health doctor missing roms duplicates orphan art bios readiness firmware backups save vault permissions home launcher setup wizard guide about version logs"
    ),

    // ── Focused System Drill-Down Hubs ───────────────────────────────────────
    SYSTEM_BACKUPS(
        label = "Backups & Save Vault",
        description = "Save or restore portable settings backups and pack or unpack Save Vault .ZIP archives",
        searchKeywords = "backup restore portable json settings save vault zip rolling auto backup save files states custom save folder"
    ),
    SYSTEM_PERMISSIONS(
        label = "Permissions & Default Home",
        description = "Set Infinity as your Default Home launcher and manage Full Folder Access, playtime, notification, and battery permissions",
        searchKeywords = "permissions storage full folder all files usage playtime notifications battery home screen launcher default android chooser"
    ),
    ABOUT_OVERVIEW(
        label = "About & Diagnostics Logs",
        description = "View app version, device health, and browse or export password-free diagnostic activity logs",
        searchKeywords = "about version build device dual screen health battery charging wifi crash errors bug report export activity logs clear",
        supportsScopeJump = true
    );

    companion object {
        fun search(query: String, includeDock: Boolean = true): List<SettingsSubcategory> {
            val pool = entries
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return pool
            val tokens = trimmed.lowercase().split(' ').filter { it.isNotBlank() }
            return pool.filter { sub ->
                val parent = SettingsCategory.parentOf(sub)
                val parentLabel = if (!includeDock && parent == SettingsCategory.DISPLAY) "Display" else parent.label
                val haystack = "${sub.label} ${sub.description} ${sub.searchKeywords} $parentLabel".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }
}

/**
 * Direct 7-Tab SteamOS Left-Rail Settings taxonomy.
 * Selecting or entering any Left-Rail tab immediately renders its `primarySubcategory` controls
 * in the right detail pane with zero intermediate subpage card grids.
 */
enum class SettingsCategory(
    val label: String,
    val description: String,
    val primarySubcategory: SettingsSubcategory,
    val subcategories: List<SettingsSubcategory> = listOf(primarySubcategory)
) {
    LIBRARY(
        label = "Library",
        description = "ROM folders 1 & 2, artwork folder, library scan, region clones, Wi-Fi auto-scrape, hidden games, stats, and ES-DE export",
        primarySubcategory = SettingsSubcategory.LIBRARY_TAB
    ),
    EMULATORS(
        label = "Emulators",
        description = "Auto-pick players, owned games filter, search, and per-console emulator & custom folder setup",
        primarySubcategory = SettingsSubcategory.EMULATORS_TAB
    ),
    DISPLAY(
        label = "Display",
        description = "Dual/Single screen mode, bottom screen reset, Play Companion, telemetry, clock format, dock, accent theme, blur, zoom, and OLED dim",
        primarySubcategory = SettingsSubcategory.DISPLAY_TAB
    ),
    SOUND_AND_CONTROLS(
        label = "Sound & Controls",
        description = "Button styles, Confirm/Back swap, deadzone, vibration, UI sound profile, menu & music volume, and custom music folder",
        primarySubcategory = SettingsSubcategory.SOUND_AND_CONTROLS_TAB
    ),
    FAMILY(
        label = "Family",
        description = "3 kid profiles, Kid OS Worlds, approved games, screen-time limits, Parent PIN, Guest Edit Lock, and Kids Stats",
        primarySubcategory = SettingsSubcategory.CHILD_AND_GUEST_MODE
    ),
    ONLINE(
        label = "Online",
        description = "RomM & RetroAchievements status, Libretro default & SteamGridDB scrapers, global search, and gameplay download pause",
        primarySubcategory = SettingsSubcategory.ONLINE_TAB
    ),
    SYSTEM(
        label = "System",
        description = "Game switch confirmation, Library Health Doctor & BIOS check, Backups & Save Vault, permissions, setup guide, and logs",
        primarySubcategory = SettingsSubcategory.SYSTEM_TAB,
        subcategories = listOf(
            SettingsSubcategory.SYSTEM_TAB,
            SettingsSubcategory.SYSTEM_BACKUPS,
            SettingsSubcategory.SYSTEM_PERMISSIONS,
            SettingsSubcategory.ABOUT_OVERVIEW
        )
    );

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { it.primarySubcategory == subcategory || subcategory in it.subcategories } ?: LIBRARY
    }
}
