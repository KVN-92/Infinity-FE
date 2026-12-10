package com.infinityfe.app.ui.screens

import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.input.ButtonGlyphLabels

data class PlainEnglishGuide(
    val headline: String,
    val explanation: String,
    val tip: String? = null
)

/**
 * Translates any focused Settings category, subcategory, or control item into clear,
 * everyday English for the 3.92" Bottom Companion Settings Guide.
 */
fun plainEnglishGuideFor(
    category: SettingsCategory,
    subcategory: SettingsSubcategory?,
    focusedMeta: FocusedSettingsItemMeta?,
    isDetailFocused: Boolean,
    isEditingText: Boolean,
    glyphs: ButtonGlyphLabels
): PlainEnglishGuide {
    if (isDetailFocused && focusedMeta != null) {
        val friendly = friendlyExplanationForSettingKey(focusedMeta.key)
            ?: focusedMeta.description.takeIf { it.isNotBlank() }
            ?: friendlyExplanationForSubcategory(subcategory)
            ?: friendlyExplanationForCategory(category)

        val tip = focusedMeta.hint ?: when {
            isEditingText -> "Type using the on-screen keyboard, then press Done to save or ${glyphs.back} to cancel."
            focusedMeta.opensSubpage -> "Press ${glyphs.confirm} to open this settings menu."
            focusedMeta.kind == SettingsControlKind.TEXT_FIELD -> "Press ${glyphs.confirm} to open the keyboard and edit."
            focusedMeta.kind == SettingsControlKind.STEPPER -> "Press Left or Right on the D-pad (or ${glyphs.confirm}) to switch options."
            focusedMeta.kind == SettingsControlKind.TOGGLE -> "Press ${glyphs.confirm} to turn this on or off."
            focusedMeta.kind == SettingsControlKind.ACTION -> "Press ${glyphs.confirm} to run this action."
            else -> null
        }

        return PlainEnglishGuide(
            headline = focusedMeta.title,
            explanation = friendly,
            tip = tip
        )
    }

    if (subcategory != null) {
        return PlainEnglishGuide(
            headline = subcategory.label,
            explanation = friendlyExplanationForSubcategory(subcategory) ?: subcategory.description,
            tip = "Press ${glyphs.confirm} to open full controls, or ${glyphs.back} to return."
        )
    }

    return PlainEnglishGuide(
        headline = category.label,
        explanation = friendlyExplanationForCategory(category),
        tip = "Press ${glyphs.confirm} to open ${category.label}, ${glyphs.leftBumper}/${glyphs.rightBumper} to switch pages, or ${glyphs.search} to search."
    )
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.ROM_FOLDERS ->
        "Pick your main games folder, artwork folder, automatic artwork loading, and custom folders for any console."
    SettingsCategory.LIBRARY ->
        "Check for new or removed games, show hidden games, fetch missing covers, and review your game counts and favorites."
    SettingsCategory.EMULATORS ->
        "Find installed game players on your device, pick which player opens each console, and control dual-screen behavior."
    SettingsCategory.DISPLAY ->
        "Switch between Dual-Screen and Single-Screen layouts, swap Top and Bottom screens, enable deep black power saving, and check screen sizes."
    SettingsCategory.BOTTOM_DOCK ->
        "Turn on the 4-second auto-hide bar, choose 2 to 6 quick shortcut circles, and pin your favorite Android apps below."
    SettingsCategory.CONTROLS ->
        "Pick Xbox, PlayStation, Nintendo, or simple button icons, choose console button styles, swap confirm/back, and tune vibration and stick drift."
    SettingsCategory.THEME_VISUALS ->
        "Switch between per-page colors or one fixed color theme, adjust cover art background glow, and view the app's visual style."
    SettingsCategory.ANDROID_APPS ->
        "Pin Android games into your main carousel, group apps into colored folders, bring back hidden apps, and refresh your app list."
    SettingsCategory.ACCOUNTS ->
        "Connect your personal RomM game library using a username and password or a sign-in key, check your remote systems, and set auto-artwork."
    SettingsCategory.RETROACHIEVEMENTS ->
        "Sign in with your RetroAchievements account and personal key to track points, completed games, and your Want-to-Play list."
    SettingsCategory.ARTWORK_SCRAPERS ->
        "Enter optional SteamGridDB and ScreenScraper sign-in details alongside the built-in free cover fetcher and folder artwork loader."
    SettingsCategory.LAUNCHER_SETUP ->
        "Make Infinity-FE your device's main Home screen, check setup progress, or run the 7-step setup guide again."
    SettingsCategory.PERMISSIONS_ROLES ->
        "Turn on and check Android permissions: Full Folder Access, Default Home Screen, On-Screen Floating Display, Playtime Access, Alerts, and Battery."
    SettingsCategory.BACKUPS_VAULT ->
        "Save or load a backup file of your settings and game lists while keeping your passwords and sign-in keys safely locked on your device."
    SettingsCategory.DOWNLOADS_NETWORK ->
        "Watch active game downloads, retry any failed downloads, check background artwork updates, and verify your Wi-Fi connection."
    SettingsCategory.DEVICE_TELEMETRY ->
        "Check live battery charge, warmth, memory, Wi-Fi status, Android version, and the status of both AYN Thor screens."
    SettingsCategory.DIAGNOSTICS_LOGS ->
        "Read crash notes and filtered launch, folder check, and cloud sync logs, or save a safe help report with passwords removed."
    SettingsCategory.ABOUT ->
        "See your Infinity-FE app version, game and playtime totals, storage health, and dual-screen layout details."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    // 1. Game Folders & Storage
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Turn on Full Folder Access and pick your main games folder and artwork folder using your device's folder picker."
    SettingsSubcategory.MEDIA_STORAGE ->
        "Choose a custom folder to store downloaded game covers, banners, and screenshots, or auto-load artwork already in your folders."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Pick a separate folder for any individual console that keeps its games outside your main games folder."
    SettingsSubcategory.ESDE_MEDIA_IMPORT ->
        "Automatically bring in existing cover art and game descriptions stored in your folders whenever Infinity-FE checks for games."
    SettingsSubcategory.CONSOLE_FOLDER_GROUPING ->
        "Automatically match standard console subfolder names (like snes, gba, nds, and ps2) inside your main games folder."
    SettingsSubcategory.STORAGE_ACCESS_GRANT ->
        "Check and turn on Android Full Folder Access so Infinity-FE can read your games, saves, and artwork quickly."

    // 2. Game Library & Scans
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run a quick check for newly added games, or run a full check across every game folder."
    SettingsSubcategory.LIBRARY_VISIBILITY ->
        "Temporarily show games you hid from your main grid so you can play or unhide them."
    SettingsSubcategory.SCRAPE_MISSING_COVERS ->
        "Download artwork only for games that do not have a cover or banner image yet."
    SettingsSubcategory.RESCRAPE_FULL_LIBRARY ->
        "Refresh cover art, logos, and game info across your entire library from scratch."
    SettingsSubcategory.SYSTEM_ROM_COUNTS ->
        "See every console that has games installed, sorted by game count and custom folders."
    SettingsSubcategory.COLLECTIONS_FAVORITES ->
        "Review your favorite games, custom game lists, total time played, and save a backup of your lists."

    // 3. Game Players (Emulators)
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Looks for installed RetroArch built-in players first and standalone game apps second, picking the best match for each console."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Browse every console in a clean two-column list with filters, search, and easy game-player selection."
    SettingsSubcategory.DETECTED_RETROARCH_CORES ->
        "See every RetroArch built-in game player found on your device."
    SettingsSubcategory.STANDALONE_EMULATOR_APPS ->
        "See standalone game apps found on your device, like Azahar, Eden Duo, melonDS, Dolphin, NetherSX2, DuckStation, and PPSSPP."
    SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD ->
        "Automatically turn off the Bottom screen helper when starting dual-screen game apps like DS, 3DS, or Wii U."
    SettingsSubcategory.RESET_CONSOLE_OVERRIDES ->
        "Clear your custom per-console game-player picks (after asking first) so every system returns to Automatic."

    // 4. Display & Dual-Screen
    SettingsSubcategory.DISPLAY_MODE ->
        "Switch between using both AYN Thor screens or combining everything onto one screen, or swap Top and Bottom."
    SettingsSubcategory.SCREEN_SWAP ->
        "Flip what appears on the Top Showcase and Bottom Companion screens right away, or wake up the second screen."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Show your play timer, battery and memory info, and game notes on the Bottom screen while playing."
    SettingsSubcategory.OLED_PROTECTION ->
        "Turn unused areas of the Bottom screen pure black while playing to save battery and protect the screen."
    SettingsSubcategory.DISPLAY_DIAGNOSTICS ->
        "Check connected screen sizes, sharpness, refresh speeds, and lock which screen acts as the Bottom screen."
    SettingsSubcategory.DECK_DENSITY_SCALING ->
        "Check how the layout fits both the 6.0-inch wide Top screen and the 3.92-inch Bottom screen."

    // 5. Bottom Screen Dock
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Turn on Auto-Hide for the bottom shortcut bar, pick 2 to 6 shortcut circles, and pin apps to any slot."
    SettingsSubcategory.DOCK_AUTO_HIDE ->
        "Fade out the bottom shortcut bar after 4 seconds of inactivity; tap or swipe the bottom pill to bring it back."
    SettingsSubcategory.DOCK_SLOT_COUNT ->
        "Choose between 2 and 6 customizable quick-launch circles next to the Apps button on the Bottom screen."
    SettingsSubcategory.DOCK_SLOTS_1_TO_3 ->
        "Pin, change, or clear the first three quick-launch app slots (Slots 1, 2, and 3) on the Bottom bar."
    SettingsSubcategory.DOCK_SLOTS_4_TO_6 ->
        "Pin, change, or clear the extra quick-launch app slots (Slots 4, 5, and 6) on the Bottom bar."
    SettingsSubcategory.DOCK_CLEAR_SHORTCUTS ->
        "Remove all pinned app shortcuts from every bottom bar slot after asking you to confirm."

    // 6. Controller & Input
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Choose Xbox, PlayStation, Nintendo, or simple button icons across all menus and bottom button guides."
    SettingsSubcategory.BUTTON_ERA_STYLE ->
        "Pick the exact console button look you prefer, such as SNES, GameCube, Switch, PlayStation, or Xbox."
    SettingsSubcategory.INPUT_AND_HAPTICS ->
        "Swap which physical button confirms and which goes back, and turn button vibration on or off."
    SettingsSubcategory.HAPTIC_FEEDBACK ->
        "Turn light vibration pulses on or off when moving through menus, turning pages, or starting games."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Adjust how far the left thumbstick must move (35%–70%) before the cursor responds, helping stop stick drift."
    SettingsSubcategory.CONTROLLER_SHORTCUTS ->
        "Quick guide to controller shortcuts: L1/R1 turn pages, L2/R2 switch tabs, Y searches, Hold Y swaps screens, X opens options, and Start opens menus."

    // 7. Theme & Colors
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Choose between separate colors for each main tab or one unified color theme, plus cover-art background glow."
    SettingsSubcategory.FIXED_NEON_PRESETS ->
        "Use one clean Violet, Coral, Gold, Cyan, or Emerald color theme across all five main pages."
    SettingsSubcategory.DYNAMIC_BACKDROP_GLOW ->
        "Softly blend colors from the highlighted game cover into the dark background in your Local Library."
    SettingsSubcategory.CARD_LIST_DENSITY ->
        "View details on the neutral dark glass cards, thin outlines, and single-color focus borders."
    SettingsSubcategory.TYPOGRAPHY_BRAND_MARK ->
        "View the Dual-Screen Infinity emblem, stylized INFINITY logo, and clean lettering style."
    SettingsSubcategory.CLAMSHELL_PREVIEW ->
        "View the matched Top 6.0-inch and Bottom 3.92-inch dual-screen targets."

    // 8. Android Apps & Games
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Browse installed Android apps, pin Android games into your main library, or hide apps you do not want to see."
    SettingsSubcategory.CUSTOM_APP_FOLDERS ->
        "Create color-coded folders for your Android apps so they appear alongside your consoles."
    SettingsSubcategory.HIDDEN_SYSTEM_APPS ->
        "See Android apps you previously hid and bring any of them back with one press."
    SettingsSubcategory.PINNED_ANDROID_GAMES ->
        "See Android games that are pinned to appear directly inside your main game library."
    SettingsSubcategory.SCREEN_LAUNCH_RULES ->
        "See how carousel games open on the Top 6.0-inch screen while bottom bar shortcuts open on the Bottom 3.92-inch screen."
    SettingsSubcategory.REFRESH_INSTALLED_APPS ->
        "Check Android again right away after installing or updating games and game apps."

    // 9. RomM Game Server
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Connect to your personal RomM game server using your server address, username, and password."
    SettingsSubcategory.ROMM_TOKEN_AUTH ->
        "Switch between signing in to RomM with a username and password or a personal sign-in key."
    SettingsSubcategory.ROMM_SYNC_OPTIONS ->
        "Turn automatic cover art and game info downloads on or off right after a RomM game finishes downloading."
    SettingsSubcategory.ROMM_SERVER_STATUS ->
        "Check your connected RomM web address, signed-in username, available consoles, and sign-in method."
    SettingsSubcategory.ROMM_REMOTE_SYSTEMS ->
        "Browse every console available on your RomM server sorted by how many games it has."
    SettingsSubcategory.ROMM_DISCONNECT ->
        "Sign out of your RomM server and remove saved sign-in details after asking you to confirm."

    // 10. RetroAchievements
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Sign in with your RetroAchievements username and personal key, stored locked safely on your device."
    SettingsSubcategory.RA_PROFILE_SUMMARY ->
        "See your RetroAchievements points, finished and mastered games, and refresh your profile stats."
    SettingsSubcategory.RA_WANT_TO_PLAY ->
        "Browse games on your RetroAchievements Want-to-Play list and see how many achievements they have."
    SettingsSubcategory.RA_RECENT_UNLOCKS ->
        "Check your tracked game progress and how many achievements you have unlocked."
    SettingsSubcategory.RA_RESYNC_PROGRESS ->
        "Fetch your latest RetroAchievements profile points, game progress, and Want-to-Play list."
    SettingsSubcategory.RA_SIGN_OUT ->
        "Sign out of RetroAchievements and erase your saved sign-in key after asking you to confirm."

    // 11. Artwork & Game Info
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Enter optional ScreenScraper and SteamGridDB sign-in details, stored locked safely on your device."
    SettingsSubcategory.STEAMGRIDDB_SCRAPER ->
        "Save an optional free SteamGridDB personal key for wide 16:9 banners and clear game logos."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Start, watch, or stop automatic artwork downloads for games missing covers or your entire library."
    SettingsSubcategory.LIBRETRO_SCRAPER_STATUS ->
        "Check the built-in Libretro artwork fetcher for free game covers and screenshots with no sign-in needed."
    SettingsSubcategory.ESDE_GAMELIST_IMPORTER ->
        "Automatically load existing game descriptions and cover art from your folders when checking for games."
    SettingsSubcategory.MISSING_ARTWORK_AUDIT ->
        "See how many games have cover art versus missing covers and fetch only the missing ones."

    // 12. Home Screen & Setup
    SettingsSubcategory.SYSTEM_LAUNCHER ->
        "Check whether Infinity-FE is set as your default Android Home screen so the Home button brings you right back."
    SettingsSubcategory.ANDROID_HOME_PICKER ->
        "Open Android's Default Home App picker directly."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Reset folders back to the starting defaults (/storage/emulated/0/Infinity FE) and reopen the 7-step setup guide."
    SettingsSubcategory.ONBOARDING_READINESS ->
        "Check folder setup, Full Folder Access, game-player detection, and setup completion."
    SettingsSubcategory.LAUNCH_HANDOFF_GRACE ->
        "Check how smoothly Infinity-FE hands control over when starting a game and returning to both screens."
    SettingsSubcategory.THOR_SHORTCUT_LEGEND ->
        "Quick cheat-sheet for Hold Y (2 seconds) screen swap, L2/R2 tabs, L1/R1 page turns, and bottom bar swipes."

    // 13. Permissions & System Access
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "View and turn on all 6 Android permissions in one place with live status badges."
    SettingsSubcategory.PERMISSION_ALL_FILES ->
        "Needed so Infinity-FE can read your game folders, BIOS files, and game saves directly."
    SettingsSubcategory.PERMISSION_HOME_OVERLAY ->
        "Lets Infinity-FE act as your main Home screen and show companion helpers cleanly over other apps."
    SettingsSubcategory.PERMISSION_USAGE_STATS ->
        "Allows Android to measure how long you play each game in standalone game apps."
    SettingsSubcategory.PERMISSION_NOTIFICATIONS ->
        "Lets Infinity-FE show live alerts when downloads or artwork updates are running in the background."
    SettingsSubcategory.PERMISSION_BATTERY ->
        "Keeps Android battery-saving pauses from stopping long downloads or interrupting the Bottom screen."

    // 14. Backups & Locked Vault
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Save or load a backup file of your settings, game lists, bottom bar shortcuts, and custom emulator picks."
    SettingsSubcategory.EXPORT_CONFIG_JSON ->
        "Save your settings, folders, game lists, and custom picks to a backup file (passwords are left out for safety)."
    SettingsSubcategory.IMPORT_CONFIG_JSON ->
        "Load your saved settings and game lists from an Infinity-FE backup file."
    SettingsSubcategory.VAULT_CRYPTO_STATUS ->
        "Verify that your RomM, RetroAchievements, and artwork sign-in keys are locked safely inside device security."
    SettingsSubcategory.ROOM_DATABASE_HEALTH ->
        "Check your local game library storage health and how many games and players are saved."
    SettingsSubcategory.SECRET_REDACTION_POLICY ->
        "Verify that passwords and personal sign-in keys are automatically removed from backups and help reports."

    // 15. Downloads & Wi-Fi
    SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE ->
        "Watch active game downloads and see how far along queued downloads are."
    SettingsSubcategory.DOWNLOADS_JOB_HISTORY ->
        "Review finished, failed, or canceled downloads, retry failed ones, and clear completed items."
    SettingsSubcategory.BACKGROUND_SCRAPE_WORKER ->
        "Watch background artwork download progress and clear finished job messages."
    SettingsSubcategory.WIFI_LINK_READINESS ->
        "Check your Wi-Fi connection alongside your RomM and RetroAchievements link status."
    SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE ->
        "Turn automatic cover art and game info updates on or off when RomM downloads finish."
    SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS ->
        "See which folders hold your downloaded games and saved cover artwork."

    // 16. Device Health & Specs
    SettingsSubcategory.ABOUT_DEVICE_TELEMETRY ->
        "Check live battery level, device temperature, memory, Wi-Fi status, Android version, and connected screens."
    SettingsSubcategory.THOR_PANEL_SPECS ->
        "See the exact size, shape, refresh speed, and sharpness of each screen."
    SettingsSubcategory.BATTERY_POWER_STATE ->
        "Check your battery percentage, charging status, warmth, and background battery permission."
    SettingsSubcategory.CPU_ABI_ANDROID_OS ->
        "See your Android version, device model, hardware speed details, and current memory use."
    SettingsSubcategory.WIFI_TELEMETRY_PROBE ->
        "Verify your active Wi-Fi status for connecting to RomM and RetroAchievements."
    SettingsSubcategory.THOR_CLAMSHELL_PROFILE ->
        "Check AYN Thor dual-screen status, bottom bar space, and whether Top and Bottom are currently swapped."

    // 17. Help & Activity Logs
    SettingsSubcategory.ABOUT_CRASH_LOGS ->
        "Read recorded errors and crashes and save a safe help report with passwords removed."
    SettingsSubcategory.DIAGNOSTICS_LOGS ->
        "Search and read activity notes across every part of Infinity-FE."
    SettingsSubcategory.EMULATOR_LAUNCH_LOGS ->
        "Filtered activity notes showing what happened when you started games and game apps."
    SettingsSubcategory.SCANNER_SCRAPER_LOGS ->
        "Filtered activity notes showing folder checks, artwork loading, and cover downloads."
    SettingsSubcategory.CLOUD_SYNC_LOGS ->
        "Filtered activity notes showing RomM downloads and RetroAchievements sync updates."
    SettingsSubcategory.LOG_BUFFER_ACTIONS ->
        "Save a password-free help report file or clear the 250 recent activity notes."

    // 18. About Infinity-FE
    SettingsSubcategory.ABOUT_APP_VERSION ->
        "See your Infinity-FE version number, build number, app ID, and current screen mode."
    SettingsSubcategory.ABOUT_LIBRARY_STATS ->
        "See total games found, consoles with games, total time played, favorites, and cover art count."
    SettingsSubcategory.ABOUT_STORAGE_HEALTH ->
        "Check game and artwork folder paths, Full Folder Access, library storage health, and locked password storage."
    SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY ->
        "Inspect the Dual-Screen Infinity emblem, clean lettering, and dark screen color system."
    SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH ->
        "See how the Top controller screen and Bottom touch companion screen work together."
    SettingsSubcategory.ABOUT_EXPORT_SUPPORT ->
        "Save a password-free help report or a settings backup file when troubleshooting."

    null -> null
}

fun friendlyExplanationForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Pick the main folder that holds all of your console subfolders (for example, a Games folder on your memory card). Infinity-FE looks inside it to build your library."
    key == "lib_media_root" ->
        "Pick where downloaded cover art, screenshots, and logos are saved. If left on Default, artwork stays safely inside the app."
    key == "lib_media_clear" ->
        "Switches artwork storage back to Infinity-FE's built-in folder without deleting files from your memory card."
    key == "lib_sorted_consoles" ->
        "Automatically checks standard console subfolder names (like snes, gba, nds, gc, and ps2) inside your main games folder."
    key == "lib_all_files" ->
        "Turns on Android Full Folder Access so scanning your games and loading saved artwork runs at full speed."
    key == "lib_scan_incremental" ->
        "Quickly checks your folders for newly added or removed games while skipping files that have not changed."
    key == "lib_scan_full" ->
        "Checks every game and artwork file from scratch. Helpful if you replaced files or added new artwork yourself."
    key == "lib_auto_import" ->
        "Automatically loads existing cover art and game descriptions already saved inside your game folders."
    key == "lib_show_hidden" ->
        "Temporarily reveals games you previously hid so you can play or unhide them."
    key == "lib_sub_platform_folders" ->
        "Opens the per-console folder list if any console stores games outside your main games folder."
    key == "emu_auto_detect" ->
        "Looks for installed RetroArch built-in players first and standalone game apps second, picking clean defaults for each console."
    key == "emu_manage_all" ->
        "Opens a two-column console list with Owned Games filter and search to choose which game player runs each system."
    key == "emu_reset_all_overrides" ->
        "Clears custom per-console game-player picks after asking first so all consoles go back to Automatic."
    key.startsWith("emu_console_") ->
        "Shows the active RetroArch player or game app right on this row. Press Confirm to pick another, or the secondary button to reset."
    key == "disp_screen_mode" ->
        "Choose Dual-Screen for both AYN Thor screens, or Single-Screen to combine everything on one display."
    key == "disp_swap_screens" ->
        "Flips Showcase and Companion roles between the Top and Bottom screens. Hold ${'\u221E'} or [Y] for 2 seconds anytime to swap."
    key == "disp_reopen_secondary" ->
        "Immediately brings back the Bottom companion screen if Android closed or minimized it."
    key == "disp_companion_enabled" ->
        "Shows game notes, session timer, and battery/memory info on the Bottom screen while playing a game on Top."
    key == "disp_auto_yield" || key == "disp_auto_yield_oled" ->
        "Automatically hides the Bottom companion helper when starting dual-screen game apps like DS, 3DS, or Wii U."
    key == "disp_companion_blackout" ->
        "Turns unused areas of the Bottom screen pure black while playing to save battery and protect the screen."
    key == "disp_dynamic_accent" ->
        "Softly blends colors from the highlighted cover art into the dark background across both screens."
    key.startsWith("disp_theme_swatch") || key == "disp_accent_picker" || key.startsWith("disp_theme_preset_") ->
        "Switches between 5-Color Mode (each main page has its own color) or locks one clean color theme everywhere."
    key == "disp_reset_wizard" ->
        "Restores starting folder paths and reopens the 7-step setup guide from Step 1 after asking first."
    key == "about_crash_export" || key == "about_health_export_diag" || key == "diag_export" ->
        "Saves recorded crashes, warnings, and activity notes to a file with passwords and personal keys automatically removed."
    key == "about_crash_clear" || key == "diag_clear" ->
        "Clears all stored crash, game launch, folder check, and sync notes after asking you to confirm."
    key == "about_health_export_backup" || key == "sys_backup_export" ->
        "Saves your settings, game lists, bottom bar shortcuts, and custom picks to a backup file (passwords are left out)."
    key == "sys_backup_import" ->
        "Restores your settings, bottom bar shortcuts, game lists, and custom picks from a backup file after asking first."
    key.startsWith("about_") ->
        "Live status and version numbers read directly from your device and game library."
    key == "disp_sub_bottom_dock" || key == "dock_auto_hide" ->
        "When turned on, the bottom shortcut bar fades out after 4 seconds idle; swipe up or tap the bottom pill to bring it back."
    key == "dock_slot_count" ->
        "Choose how many app shortcut circles (2–6) appear next to Apps on the Bottom bar."
    key == "dock_clear_all" ->
        "Removes all pinned app shortcuts from the Bottom bar after asking you to confirm."
    key.startsWith("dock_slot_") ->
        "Opens the App Picker on Top to pin an Android app to this bottom bar slot, or press the secondary button to clear it."
    key == "ctrl_glyphs" ->
        "Switches controller button icons between Xbox, PlayStation, Nintendo, and simple generic labels."
    key == "ctrl_glyph_generation" ->
        "Selects the exact console button style (SNES, GameCube, Switch, PlayStation, or Xbox) for on-screen button prompts."
    key == "ctrl_swap_ab" ->
        "Swaps your physical Confirm and Back buttons on the controller without changing the icons shown on screen."
    key == "ctrl_haptics" ->
        "Adds light vibration clicks when moving through menus, turning pages, or starting games."
    key == "ctrl_deadzone" ->
        "Adjusts how far the left stick must tilt before the cursor moves, helping prevent unwanted drift."
    key == "romm_disconnect" ->
        "Disconnects your active RomM account and clears saved sign-in info after asking first."
    key == "ra_logout" ->
        "Signs out of RetroAchievements and deletes your saved personal key after asking first."
    key == "acc_romm_autoscrape" ->
        "Automatically downloads missing cover art and game info right after each RomM game download finishes."
    key.startsWith("perm_") ->
        "Opens Android settings for this permission and updates the status badge as soon as you return."
    key == "sys_home_settings" ->
        "Opens Android's Default Home App chooser so pressing Home always brings you back to Infinity-FE."
    key.startsWith("pf_console_") ->
        "Pick a custom folder for this console, or press the secondary button to reset to its standard folder."
    key.startsWith("pe_console_") ->
        "Press Confirm to choose which built-in player or game app launches games for this console."
    else -> null
}

fun friendlyExplanationForEmulator(title: String, subtitle: String): PlainEnglishGuide {
    val lower = title.lowercase()
    val subLower = subtitle.lowercase()
    val explanation = when {
        lower.contains("auto") ->
            "Automatically picks the best available RetroArch player or game app found on your handheld."
        lower.contains("retroarch") || subLower.contains("built-in") || subLower.contains("retroarch") ->
            "This RetroArch game player runs classic systems smoothly with screen filters, achievements, and quick save states."
        lower.contains("azahar") || lower.contains("dolphin") || lower.contains("citra") ||
            lower.contains("duckstation") || lower.contains("ppsspp") || lower.contains("mupen") || lower.contains("redream") ->
            "Standalone game app built for fast, smooth 3D console gaming on Android."
        lower.contains("eden duo") ->
            "Dual-screen game app built to stretch cleanly across both screens at once."
        else ->
            "Installed Android app or game player ready to open games for this console."
    }
    return PlainEnglishGuide(
        headline = title,
        explanation = explanation,
        tip = "Press Confirm to use this game player, or Back to return."
    )
}
