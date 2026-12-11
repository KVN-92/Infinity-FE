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
            isEditingText -> "Type using the on-screen keyboard, then press Next/Done or ${glyphs.back} to close."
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
        val filterTip = if (subcategory.supportsScopeJump) {
            " Use ${glyphs.leftBumper}/${glyphs.rightBumper} to switch filter tabs."
        } else {
            ""
        }
        return PlainEnglishGuide(
            headline = subcategory.label,
            explanation = friendlyExplanationForSubcategory(subcategory) ?: subcategory.description,
            tip = "Press ${glyphs.confirm} to adjust settings, or ${glyphs.back} to go back.$filterTip"
        )
    }

    return PlainEnglishGuide(
        headline = category.label,
        explanation = friendlyExplanationForCategory(category),
        tip = "Press ${glyphs.confirm} to open ${category.label}, or ${glyphs.search} to search."
    )
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Choose where your games and covers live, scan for newly added games, show hidden games, and back up your setup."
    SettingsCategory.DISPLAY ->
        "Set up two-screen or single-screen layouts, swap Top and Bottom screens, tune pure black battery saving, and pin bottom bar shortcuts."
    SettingsCategory.ACCOUNTS ->
        "Connect your personal home game server, track online game achievements, test cover & banner logins, and download missing artwork."
    SettingsCategory.EMULATORS ->
        "Match game players to your consoles, organize Android games and custom folders, turn on phone permissions, and set your main Home screen."
    SettingsCategory.CONTROLS ->
        "Pick your controller button icons, adjust menu sound & ambient music volume, tune vibration and thumbstick drift protection, or customize page colors."
    SettingsCategory.ABOUT ->
        "View your app version, game and play time totals, battery and screen health, and filter or save safe activity logs in one place."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    // 1. Games & Storage
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Pick your main games folder and downloaded covers folder, allow Full Folder Access for fast scanning, and match standard console subfolders."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Pick a separate folder for any individual console that keeps its games outside your main games folder."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run a quick check for newly added games, run a full check across every game folder, or reveal hidden games."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Save or restore a backup file of your settings, game lists, bottom bar shortcuts, and custom player picks while keeping passwords off the file."

    // 2. Screens & Dock
    SettingsSubcategory.DISPLAY_MODE ->
        "Switch between Dual-Screen and Single-Screen layouts, swap Top and Bottom screens, or wake up the bottom companion screen."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Show your play timer and game notes on the Bottom screen while playing, start pure black to save battery, or hand over to two-screen games."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Turn on Auto-Hide for the bottom shortcut bar, pick 2 to 6 shortcut spots, and pin your favorite apps."

    // 3. Online & Artwork
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Connect and test your personal RomM game server, auto-download covers after downloads finish, or clear finished download history."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Sign in and test your RetroAchievements account to track online game trophies, total points, and your Want-to-Play list."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Connect and test ScreenScraper or SteamGridDB logins for richer game summaries, wide hero banners, and clear logos."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Download missing box art in the background, refresh all artwork, or auto-load covers already saved inside your game folders."

    // 4. Players & Android
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Automatically match installed game players to your consoles, warn before closing paused games on a switch, control two-screen handoff, or reset manual picks."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Browse every console in a clean two-column list with filter tabs and search to pick which player opens each system."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Create color-coded folders for your Android apps on your main console shelf, pin Android games, or hide apps you skip."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Make Infinity your main Home screen and allow device permissions for fast folder reading, playtime tracking, alerts, and background reliability."

    // 5. Controls & Look
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Choose Xbox, PlayStation, Nintendo, or plain button icons, swap physical Confirm and Back buttons, adjust menu sound & ambient music sliders, and toggle vibration."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Adjust how far the left thumbstick must move before the highlight responds, preventing unwanted stick drift."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Choose between separate colors for each of the 5 main pages, one unified color theme everywhere, and soft cover-art background glow."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Restore default starting folder paths and run the 7-step startup setup guide again from Step 1."

    // 6. About & Activity Logs
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "View your app version, library totals, and live device health, or filter and save password-free activity reports."

    null -> null
}

fun friendlyExplanationForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Pick the main folder that holds all of your console subfolders (for example, a Games folder on your memory card)."
    key == "lib_media_root" ->
        "Pick where downloaded cover art, screenshots, and logos are saved. If left on Default, artwork stays safely inside the app."
    key == "lib_media_clear" ->
        "Switches artwork storage back to the app's built-in folder without deleting files from your memory card."
    key == "lib_sorted_consoles" ->
        "Automatically checks standard console subfolder names (like snes, gba, nds, gc, and ps2) inside your main games folder."
    key == "lib_all_files" ->
        "Turns on Full Folder Access so scanning your games and loading saved artwork runs at full speed."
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
        "Checks your device for installed built-in game players first and standalone player apps second, picking clean defaults for each console."
    key == "emu_auto_yield" || key == "disp_auto_yield" ->
        "Automatically hands the Bottom screen over when starting two-screen games like DS, 3DS, or Wii U."
    key == "emu_manage_all" ->
        "Opens a two-column console list with filter tabs and search to choose which game player runs each system."
    key == "emu_reset_all_overrides" || key == "emu_reset_overrides" ->
        "Clears custom per-console player picks after asking first so all consoles go back to automatic matching."
    key.startsWith("emu_console_") ->
        "Shows the active game player right on this row. Press Confirm to pick another, or the secondary button to reset."
    key == "disp_screen_mode" ->
        "Choose Dual-Screen to use both screens together, or Single-Screen to show everything on one display."
    key == "disp_swap_screens" ->
        "Flips roles between the Top and Bottom screens. Hold [Select] for 2 seconds anytime to swap."
    key == "disp_reopen_secondary" || key == "disp_reopen_bottom" ->
        "Immediately brings back the Bottom companion screen if it was closed or fell asleep."
    key == "disp_companion_enabled" ->
        "Shows game notes, play timer, and battery/memory info on the Bottom screen while playing a game on Top."
    key == "disp_companion_blackout" ->
        "Turns the Bottom screen pure black while playing to save battery and protect the screen."
    key == "disp_dynamic_accent" ->
        "Softly blends colors from the highlighted cover art into the dark background."
    key.startsWith("disp_theme_swatch") || key == "disp_accent_picker" || key.startsWith("disp_theme_preset_") ->
        "Switches between 5-Color Mode (each main page has its own color) or locks one clean color theme everywhere."
    key == "disp_reset_wizard" ->
        "Restores starting folder paths and reopens the 7-step setup guide from Step 1 after asking first."
    key == "about_crash_export" || key == "about_health_export_diag" || key == "diag_export" ->
        "Saves recorded problems, warnings, and activity notes to a file with passwords and personal keys automatically removed."
    key == "about_crash_clear" || key == "diag_clear" ->
        "Clears all stored problem, game launch, folder check, and sync notes after asking you to confirm."
    key == "about_health_export_backup" || key == "sys_backup_export" || key == "about_export_backup" ->
        "Saves your settings, game lists, bottom bar shortcuts, and custom picks to a backup file (passwords are left out)."
    key == "sys_backup_import" ->
        "Restores your settings, bottom bar shortcuts, game lists, and custom picks from a backup file after asking first."
    key == "disp_sub_bottom_dock" || key == "dock_auto_hide" ->
        "When turned on, the bottom shortcut bar fades out when idle; swipe up or tap the bottom pill to bring it back."
    key == "dock_slot_count" ->
        "Choose how many app shortcut circles (2–6) appear next to Apps on the Bottom bar."
    key == "dock_clear_all" ->
        "Removes all pinned app shortcuts from the Bottom bar after asking you to confirm."
    key.startsWith("dock_slot_") ->
        "Opens the App Picker on Top to pin an Android app to this bottom bar spot, or press the secondary button to clear it."
    key == "ctrl_glyphs" ->
        "Switches controller button icons between Xbox, PlayStation, Nintendo, and plain button labels."
    key == "ctrl_glyph_generation" ->
        "Selects the exact console era button look (SNES, GameCube, Switch, PlayStation, or Xbox) for on-screen button prompts."
    key == "ctrl_swap_ab" ->
        "Swaps your physical Confirm and Back buttons on the controller without changing the icons shown on screen."
    key == "ctrl_haptics" ->
        "Adds light vibration clicks when moving through menus, turning pages, or starting games."
    key == "ctrl_ui_sound_volume" ->
        "Adjusts crisp glassy console plucks with a distinct note for Up, Right, Left, and Down plus consistent button taps that stand out clearly over music. Press Confirm to mute or unmute."
    key == "ctrl_music_volume" ->
        "Adjusts the 87 BPM warm Rhodes and subtle ripple ambient songs across the Setup Guide and Home Menus. Press Confirm to mute or unmute."
    key == "ctrl_home_music" ->
        "Plays a warm Rhodes, lounge bass, and subtle water-drop ambient groove while browsing games, softens into calm pads inside Settings and popups, and pauses automatically when a game opens."
    key == "ctrl_deadzone" ->
        "Adjusts how far the left stick must tilt before the highlight moves, helping prevent unwanted drift."
    key == "romm_connect" ->
        "Saves your server details right away and tests the live connection to your RomM library."
    key == "romm_disconnect" ->
        "Signs out of your home game server and clears saved login info after asking first."
    key == "ra_login" ->
        "Saves your username and key right away and tests your live RetroAchievements connection."
    key == "ra_logout" ->
        "Signs out of your achievements account and deletes your saved personal key after asking first."
    key == "scraper_ss_connect" ->
        "Saves your ScreenScraper login right away and verifies your account live."
    key == "scraper_sgdb_connect" ->
        "Saves your SteamGridDB API key right away and verifies it live."
    key == "acc_romm_autoscrape" || key == "romm_auto_scrape" ->
        "Automatically downloads missing cover art and game info right after each game download finishes."
    key == "acc_clear_finished_downloads" ->
        "Clears completed, cancelled, and failed items from your Downloads list without deleting your game files."
    key == "sys_home_settings" || key == "perm_home_launcher" ->
        "Opens your device's Home App chooser so pressing the Home button returns straight to Infinity on both screens."
    key.startsWith("perm_") ->
        "Opens phone settings for this permission and updates the status badge as soon as you return."
    key.startsWith("pf_console_") || key.startsWith("plat_folder_") ->
        "Pick a custom folder for this console, or press the secondary button to reset to its standard folder."
    key.startsWith("pe_console_") ->
        "Press Confirm to choose which built-in player or player app launches games for this console."
    else -> null
}

fun friendlyExplanationForEmulator(title: String, subtitle: String): PlainEnglishGuide {
    val lower = title.lowercase()
    val subLower = subtitle.lowercase()
    val explanation = when {
        lower.contains("auto") ->
            "Automatically picks the best available built-in game player or standalone player app found on your handheld."
        subLower.contains("built-in") || lower.contains("retroarch") || subLower.contains("retroarch") ->
            "This built-in game player runs classic systems smoothly with screen filters, online trophies, and quick save states."
        lower.contains("azahar") || lower.contains("dolphin") || lower.contains("citra") ||
            lower.contains("duckstation") || lower.contains("ppsspp") || lower.contains("mupen") || lower.contains("redream") ->
            "Standalone player app built for fast, smooth 3D console gaming."
        lower.contains("eden duo") ->
            "Two-screen player app built to stretch cleanly across both screens at once."
        else ->
            "Installed player app ready to open games for this console."
    }
    return PlainEnglishGuide(
        headline = title,
        explanation = explanation,
        tip = "Press Confirm to use this game player, or Back to return."
    )
}
