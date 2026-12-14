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
 * Direct 7-tab SteamOS Settings pages + focused drill-down hubs (zero intermediate subpage card grids).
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
        description = "ROM folders 1 & 2, artwork folder, quick/full scan, region clone filter, Wi-Fi auto-scrape, and hidden games",
        searchKeywords = "rom folder storage sd card secondary artwork covers scan rescan delta region clones usa europe japan auto scrape wifi hidden games unhide"
    ),
    EMULATORS_TAB(
        label = "Emulators",
        description = "Auto-pick players, unified per-console emulator & custom folder setup, game switch prompt, and BIOS readiness",
        searchKeywords = "emulator player retroarch core standalone auto detect per console custom folder override switch running game bios readiness firmware",
        supportsScopeJump = true
    ),
    DISPLAY_TAB(
        label = "Display",
        description = "Dual/Single screen mode, bottom screen reset, Play Companion, hardware telemetry bar, bottom dock, cover-zoom, and OLED saver",
        searchKeywords = "dual single screen mode reset bottom companion while playing two-screen handoff step aside hardware telemetry cpu gpu temp battery bottom app dock slots auto-hide cover zoom launch ignition idle amoled blackout saver"
    ),
    CONTROLS_TAB(
        label = "Controls",
        description = "Button icon styles, Confirm/Back swap, thumbstick deadzone, live input tester, vibration slider, controls map, and Child & Guest Mode",
        searchKeywords = "controller buttons ayn xbox playstation switch swap confirm back a b thumbstick analog deadzone drift live input tester vibration haptics slider controls shortcut map child mode guest lock"
    ),
    AUDIO_TAB(
        label = "Audio",
        description = "UI sound profile (SteamOS Matte or Warm Marimba), menu sound & background music 0–100% sliders, and music source",
        searchKeywords = "audio sound profile steamos matte warm marimba menu click ticks volume slider mute background music 2 minute idle fade custom folder mp3 flac ogg"
    ),
    ONLINE_TAB(
        label = "Online",
        description = "RomM server & RetroAchievements status, ScreenScraper & SteamGridDB keys, global search hits, and gameplay download pause",
        searchKeywords = "online services romm server retroachievements status disconnect screenscraper steamgriddb api key artwork global search pause downloads gameplay"
    ),
    SYSTEM_TAB(
        label = "System",
        description = "Portable backups, Save Vault & ES-DE gamelist export, Library Health Doctor, permissions, stats, setup guide, and logs",
        searchKeywords = "system backup restore portable json save vault zip rolling auto backup es-de gamelist xml library health doctor orphan art permissions home launcher stats setup wizard about version logs"
    ),

    // ── Focused Drill-Down Hubs ──────────────────────────────────────────────
    CHILD_AND_GUEST_MODE(
        label = "Child & Guest Mode",
        description = "Configure 3 kid-friendly profiles, selectable Kid OS Worlds, screen-time limits, Kids Stats, Parent PIN, and Guest Edit Lock",
        searchKeywords = "child mode kids kid os world starry space candy arcade sunny toybox dino jungle parental pin lock screen time limit bonus reset safe volume brightness night dim approved games allowlist kids stats playtime chart sessions guest mode edit lock",
        supportsScopeJump = true
    ),
    SYSTEM_PERMISSIONS(
        label = "Permissions & Default Home",
        description = "Set Infinity as your Default Home launcher and manage storage, playtime, notification, and battery permissions",
        searchKeywords = "permissions storage all files usage playtime notifications battery home screen launcher default android chooser"
    ),
    ABOUT_OVERVIEW(
        label = "About & Diagnostics Logs",
        description = "View app version, device health, and browse or export redacted diagnostic activity logs",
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
        description = "ROM folders 1 & 2, artwork folder, quick/full scan, region clone filter, Wi-Fi auto-scrape, and hidden games",
        primarySubcategory = SettingsSubcategory.LIBRARY_TAB
    ),
    EMULATORS(
        label = "Emulators",
        description = "Auto-pick players, unified per-console emulator & custom folder setup, game switch prompt, and BIOS readiness",
        primarySubcategory = SettingsSubcategory.EMULATORS_TAB
    ),
    DISPLAY(
        label = "Display",
        description = "Dual/Single screen mode, bottom screen reset, Play Companion, hardware telemetry bar, dock, cover-zoom, and OLED saver",
        primarySubcategory = SettingsSubcategory.DISPLAY_TAB
    ),
    CONTROLS(
        label = "Controls",
        description = "Button styles, Confirm/Back swap, deadzone, live input tester, vibration, controls map, and Child & Guest Mode",
        primarySubcategory = SettingsSubcategory.CONTROLS_TAB,
        subcategories = listOf(
            SettingsSubcategory.CONTROLS_TAB,
            SettingsSubcategory.CHILD_AND_GUEST_MODE
        )
    ),
    AUDIO(
        label = "Audio",
        description = "UI sound profile, menu sound & background music 0–100% volume sliders, and music source",
        primarySubcategory = SettingsSubcategory.AUDIO_TAB
    ),
    ONLINE(
        label = "Online",
        description = "RomM & RetroAchievements status, ScreenScraper & SteamGridDB keys, global search, and gameplay download pause",
        primarySubcategory = SettingsSubcategory.ONLINE_TAB
    ),
    SYSTEM(
        label = "System",
        description = "Portable backups, Save Vault & ES-DE export, Library Health Doctor, permissions, stats, setup guide, and logs",
        primarySubcategory = SettingsSubcategory.SYSTEM_TAB,
        subcategories = listOf(
            SettingsSubcategory.SYSTEM_TAB,
            SettingsSubcategory.SYSTEM_PERMISSIONS,
            SettingsSubcategory.ABOUT_OVERVIEW
        )
    );

    fun visibleSubcategories(@Suppress("UNUSED_PARAMETER") includeDock: Boolean): List<SettingsSubcategory> = subcategories

    companion object {
        fun parentOf(subcategory: SettingsSubcategory): SettingsCategory =
            entries.firstOrNull { it.primarySubcategory == subcategory || subcategory in it.subcategories } ?: LIBRARY
    }
}
