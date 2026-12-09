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
 * Translates any focused Settings category, sub-page, or individual setting item into clear,
 * everyday English for the Bottom Companion Settings Guide.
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
            focusedMeta.opensSubpage -> "Press ${glyphs.confirm} to open this menu."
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
            tip = "Scroll up or down to inspect each option, or press ${glyphs.back} to go back."
        )
    }

    return PlainEnglishGuide(
        headline = category.label,
        explanation = friendlyExplanationForCategory(category),
        tip = "Press ${glyphs.confirm} or Right on the D-pad to jump into ${category.label} settings."
    )
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Choose where your games and box art live on your device or SD card, scan for newly added games, batch scrape covers, and back up or restore your setup."
    SettingsCategory.DISPLAY ->
        "Control how both screens work together, configure the in-game companion panel, customize the bottom quick-launch app deck, and inspect connected displays."
    SettingsCategory.ACCOUNTS ->
        "Sign in to your RomM server to download games over Wi-Fi, connect RetroAchievements to track trophies, and configure online cover-art downloaders."
    SettingsCategory.EMULATORS ->
        "Automatically detect RetroArch cores and standalone apps, configure per-console emulators, organize Android apps & folders, manage system permissions, set Home launcher, and inspect diagnostic logs."
    SettingsCategory.CONTROLS ->
        "Choose Xbox or Nintendo button icons, swap Confirm and Back buttons, toggle controller vibration, tune thumbstick deadzone, and pick your OLED accent theme."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Grant fast All Files Access and pick your main ROMs folder and scraped artwork folder using Android's folder picker."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Normally Infinity-FE looks for each console inside its standard folder name (like snes, gba, or psx). Use this list if any console's games are stored in a different folder."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run fast incremental scans for newly added games, trigger a full rescan from scratch, or reveal games you previously hid."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Toggle automatic ES-DE/Daijisho media import and run background batch scrapes to fetch missing or refreshed box art."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Export or restore a portable JSON backup of your settings, console overrides, collections, and shortcuts (passwords and keys are never exported)."
    SettingsSubcategory.DISPLAY_MODE ->
        "Switch between Dual-Screen and Single-Screen layouts, or flip which display hosts the primary showcase and companion deck."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Control the bottom-screen gameplay companion, auto-yield for dual-screen emulators like DS/3DS, and OLED blackout power saving."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Configure Auto-Hide Dock, set between 2 and 6 quick-launch shortcut slots, and tap any slot to open the Top-screen App Picker. Long-press any bottom dock icon briefly (~0.5s) to wiggle-reorder or remove shortcuts."
    SettingsSubcategory.DISPLAY_DIAGNOSTICS ->
        "Shows live technical details about the screens currently connected to your handheld, such as resolution, refresh rate, and which display is the companion screen."
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Connect to your self-hosted RomM game server so you can browse your remote collection and download ROMs straight onto your handheld."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Sign in with your RetroAchievements username and Web API key to display your trophy progress, points, and achievement checklists."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Add optional free accounts for SteamGridDB or ScreenScraper if you want extra banners, logos, and detailed game descriptions in addition to built-in cover art."
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Scans your handheld for installed RetroArch .so cores first and standalone emulator apps second, assigning defaults automatically."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Browse consoles in a compact 2-column list with top Owned Games Only toggle, Search, and Quick Filters. Each console shows its active RetroArch core or standalone emulator badge on the right—press confirm to open the Console Selection Modal or press X to reset back to Auto."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Choose which installed Android apps show up in your Android Games library, hide utility apps you don't want to see, and group apps into custom folders."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Inspect live grant status and open Android settings for All Files Access, Home Launcher role, Display Over Other Apps, Usage Stats, Notifications, and Unrestricted Battery."
    SettingsSubcategory.SYSTEM_LAUNCHER ->
        "Open Android's Home App chooser to make Infinity-FE your default Home launcher so pressing Home always returns cleanly to both displays."
    SettingsSubcategory.DIAGNOSTICS_LOGS ->
        "Keeps a private history of recent scans, downloads, and game launches so you can easily spot or export details if something goes wrong."
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Pick Xbox, PlayStation, Nintendo, or Generic button prompt families and console generations, swap physical Confirm and Back buttons, and toggle controller haptics."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Tune how far your analog thumbstick needs to tilt before menu cursor navigation activates, helping avoid accidental drift."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Enable dynamic box-art accent extraction on pure #000000 OLED surfaces, or pick a fixed high-contrast neon accent color."
    null -> null
}

fun friendlyExplanationForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Pick the main folder that holds all of your console subfolders (for example, a ROMs folder on your SD card). Infinity-FE searches inside this folder to build your game library."
    key == "lib_media_root" ->
        "Pick where downloaded cover art, screenshots, and logos are saved. If left on Default, artwork is stored safely inside the app."
    key == "lib_media_clear" ->
        "Switches artwork storage back to the app's built-in folder instead of a custom external media folder."
    key == "lib_all_files" ->
        "Gives Android permission for Infinity-FE to read ROM folders directly on internal storage and SD cards so scans run much faster."
    key == "lib_scan_incremental" ->
        "Quickly checks your ROM folders for newly added or removed games while skipping games that haven't changed."
    key == "lib_scan_full" ->
        "Re-reads every game file and local artwork from scratch. Useful if you replaced files or edited game lists manually."
    key == "lib_auto_import" ->
        "When turned on, Infinity-FE automatically pulls in existing ES-DE or Daijisho box art and game descriptions already saved in your folders."
    key == "lib_show_hidden" ->
        "Temporarily reveals games you previously marked as hidden so you can play or unhide them again."
    key == "lib_sub_platform_folders" ->
        "Open the per-console folder list if one or more consoles keep their games outside your main ROMs folder."
    key == "emu_auto_detect" ->
        "Scans your handheld for installed RetroArch cores first and assigns them automatically. If no RetroArch core is found for a console, it scans standalone emulator apps like Azahar or Eden Duo and assigns them instead."
    key == "emu_manage_all" ->
        "Opens a compact 2-column console list with Owned Games Only filter, Search, and Quick Filters so you can inspect and pick compatible RetroArch cores or capable installed apps for each console."
    key.startsWith("emu_console_") ->
        "Shows the active RetroArch core or emulator badge right-aligned on this row. Press confirm to open the Console Selection Modal (compatible cores + capable installed apps), or press X to reset back to Auto."
    key == "disp_screen_mode" ->
        "Choose Dual Screen to use both displays together on dual-screen handhelds, or Single Screen to run everything on one display."
    key == "disp_swap_screens" ->
        "Flips what appears on the Top and Bottom screens. You can also hold Y for 2 seconds anytime to swap screens quickly."
    key == "disp_reopen_secondary" ->
        "Immediately brings the Bottom companion screen back if Android closed or minimized it."
    key == "disp_companion_enabled" ->
        "Shows helpful game notes, playtime, and battery stats on the Bottom screen while you are playing a single-screen game on the Top screen."
    key == "disp_auto_yield" ->
        "Automatically hides the Bottom companion when launching dual-screen emulators like Nintendo DS or 3DS so the emulator can use both screens."
    key == "disp_companion_blackout" ->
        "Lets the Bottom screen go completely pure black during gameplay to save battery and prevent OLED burn-in."
    key == "disp_dynamic_accent" ->
        "Automatically matches the glow and highlight colors of the interface to the box art of whichever game you are looking at."
    key.startsWith("disp_theme_swatch") || key == "disp_accent_picker" ->
        "Pick a fixed neon highlight color to use everywhere when dynamic artwork colors are turned off."
    key == "disp_sub_bottom_dock" ->
        "Customize Auto-Hide Dock and choose between 2 and 8 Android apps pinned to the quick-launch bar along the bottom of the companion screen."
    key == "disp_sub_diagnostics" ->
        "Inspect connected screens, resolutions, refresh rates, and which display is detected as your secondary screen."
    key == "ctrl_glyphs" ->
        "Switches your controller prompt family between Xbox, PlayStation, Nintendo, and Generic."
    key == "ctrl_glyph_generation" ->
        "Chooses the exact console generation (such as NES, SNES JP/US, N64, GameCube, Wii, Switch, PS1–PS5, or Xbox Original–Series) with era-authentic button shapes, palettes, and labels."
    key == "ctrl_swap_ab" ->
        "Swaps the physical Confirm and Back buttons on your controller if you prefer the opposite button to select items."
    key == "ctrl_haptics" ->
        "Adds a subtle, crisp vibration click when moving through menus, switching pages, or launching games."
    key == "ctrl_deadzone" ->
        "Sets how far you have to push the analog stick before menus start moving. Increase this slightly if your stick drifts on its own."
    key == "acc_sub_romm" ->
        "Enter your RomM server address and login so you can browse and download games from your personal server."
    key == "acc_romm_autoscrape" ->
        "Automatically downloads missing cover art and game descriptions right after a RomM game finishes downloading."
    key == "acc_sub_ra" ->
        "Link your RetroAchievements account to track unlocked trophies, points, and mastery progress."
    key == "acc_sub_scrapers" ->
        "Configure optional SteamGridDB and ScreenScraper logins for higher-resolution artwork and fuller game summaries."
    key == "sys_sub_android_apps" ->
        "Manage which Android apps appear as games, hide system clutter, and create custom app folders."
    key == "sys_sub_permissions" ->
        "Review all required and optional Android permissions and system roles in one place with live Granted / Not Granted status badges."
    key == "perm_all_files" ->
        "Required for direct POSIX filesystem access so Infinity-FE can quickly scan ROM folders, saves, local artwork, and BIOS directories."
    key == "perm_home_launcher" ->
        "Optional system Home role that makes Infinity-FE your default Android launcher so pressing Home always returns directly to Infinity-FE."
    key == "perm_overlay" ->
        "Optional overlay permission allowing floating quick-controls and companion overlays above running emulators."
    key == "perm_usage_stats" ->
        "Optional Android Usage Access enabling accurate playtime session tracking and foreground emulator detection."
    key == "perm_notifications" ->
        "Optional notification permission so background RomM ROM downloads and batch artwork scraping can display live progress alerts."
    key == "perm_battery" ->
        "Optional unrestricted battery exemption preventing Android from pausing or killing background RomM downloads and dual-screen companion services."
    key == "sys_home_settings" ->
        "Opens Android's Home App chooser so you can set Infinity-FE as your main home screen. When active, pressing Home always returns to both Infinity-FE displays."
    key == "sys_backup_export" ->
        "Saves your settings, emulator choices, collections, and folders to a single backup file (passwords and API keys are never exported for safety)."
    key == "sys_backup_import" ->
        "Restores your saved Infinity-FE settings, emulator choices, and collections from a backup file."
    key == "sys_sub_logs" ->
        "View recent system events, scan results, and launch messages, or export a text log if you need help troubleshooting."
    key.startsWith("pf_console_") ->
        "Pick a custom folder for this console, or press X to reset it back to the standard folder inside your ROMs directory."
    key.startsWith("pe_console_") ->
        "Press confirm to choose which emulator launches games for this console, or press X to reset it back to Auto."
    key == "dock_auto_hide" ->
        "When enabled, the bottom quick-launch dock fades out automatically after a few seconds of inactivity to keep the 3.92\" screen uncluttered. Swipe up or tap the bottom pill handle to bring it back."
    key == "dock_slot_count" ->
        "Adjust how many app shortcut circles appear beside the Apps drawer button (${com.infinityfe.app.ui.theme.UiTokens.MIN_DOCK_SLOTS} to ${com.infinityfe.app.ui.theme.UiTokens.MAX_DOCK_SLOTS} slots, default ${com.infinityfe.app.ui.theme.UiTokens.DEFAULT_DOCK_SLOTS})."
    key.startsWith("dock_slot_") ->
        "Opens the App Picker on the Top screen to pin an installed Android app to this dock slot, or press X to clear it."
    else -> null
}

fun friendlyExplanationForEmulator(title: String, subtitle: String): PlainEnglishGuide {
    val lower = title.lowercase()
    val subLower = subtitle.lowercase()
    val explanation = when {
        lower.contains("auto") ->
            "Automatically picks the best available RetroArch core or standalone emulator for this console based on what is detected on your device."
        lower.contains("retroarch") || subLower.contains("libretro") || subLower.contains("core") ->
            "This is a RetroArch core. RetroArch runs many classic console systems efficiently with fast loading, shader support, and retro achievements integration."
        lower.contains("azahar") || lower.contains("dolphin") || lower.contains("citra") || lower.contains("duckstation") || lower.contains("ppsspp") || lower.contains("mupen") || lower.contains("redream") ->
            "This is a standalone emulator app optimized for high-performance 3D gaming and accurate hardware emulation on Android."
        lower.contains("eden duo") ->
            "A dual-screen specialized emulator designed to run dual-screen handheld games across both screens simultaneously."
        else ->
            "An installed Android app or standalone emulator available on your device. You can assign it to launch games for this console."
    }
    return PlainEnglishGuide(
        headline = title,
        explanation = explanation,
        tip = "Press A to assign this emulator to the console, or B / Back to return."
    )
}
