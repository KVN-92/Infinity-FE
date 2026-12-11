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
        "Connect your personal home game server, track online game achievements, and download missing cover art and wide banners."
    SettingsCategory.EMULATORS ->
        "Match game players to your consoles, organize Android games and custom folders, turn on phone permissions, and set your main Home screen."
    SettingsCategory.CONTROLS ->
        "Pick your controller button icons, adjust vibration and thumbstick drift protection, customize page colors and cover glow, or re-run the setup guide."
    SettingsCategory.ABOUT ->
        "Check your app version, game and play time totals, battery and screen health, problem reports, activity logs, and storage safety."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    // 1. Games & Storage
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Pick your main games folder, turn on Full Folder Access for fast scanning, and automatically match standard console subfolders."
    SettingsSubcategory.MEDIA_STORAGE ->
        "Choose a custom folder to store downloaded game covers, banners, and screenshots, or auto-load artwork already in your folders."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Pick a separate folder for any individual console that keeps its games outside your main games folder."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run a quick check for newly added games, or run a full check across every game folder."
    SettingsSubcategory.LIBRARY_VISIBILITY ->
        "Show games you previously hid from your lists and check your saved favorites and custom game lists."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Save or restore a backup file of your settings, game lists, bottom bar shortcuts, and custom player picks while keeping passwords off the file."

    // 2. Screens & Dock
    SettingsSubcategory.DISPLAY_MODE ->
        "Switch between using both screens at once or combining everything onto one screen."
    SettingsSubcategory.SCREEN_SWAP ->
        "Flip what appears on the Top and Bottom screens right away, or wake up the bottom companion screen."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Show your play timer, battery and memory info, and personal game notes on the Bottom screen while playing."
    SettingsSubcategory.OLED_PROTECTION ->
        "Turn the Bottom screen pure black while playing to save battery and hand the bottom screen over to two-screen games."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Turn on Auto-Hide for the bottom shortcut bar, pick 2 to 6 shortcut spots, and pin your favorite apps."
    SettingsSubcategory.DISPLAY_DIAGNOSTICS ->
        "Check connected screen sizes and refresh speeds, or choose which screen acts as the Bottom companion."

    // 3. Online & Artwork
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Connect to your personal home game server using your username and password or a personal access code."
    SettingsSubcategory.ROMM_SYNC_OPTIONS ->
        "Automatically download covers after server downloads finish, check Wi-Fi status, and clear finished download history."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Sign in to track your online game trophies, total points, and Want-to-Play list."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Save optional extra cover and game summary logins safely inside your device's locked vault."
    SettingsSubcategory.STEAMGRIDDB_SCRAPER ->
        "Save an optional free wide-banner key to unlock crisp wide background banners and clear game logos."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Download missing box art in the background or refresh artwork across your entire game library."

    // 4. Players & Android
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Automatically match installed game players to your consoles, warn before closing paused games on a switch, control two-screen handoff, or reset manual picks."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Browse every console in a clean two-column list with filter tabs and search to pick which player opens each system."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Browse installed Android apps, pin Android games into your main library, or hide apps you do not want to see."
    SettingsSubcategory.CUSTOM_APP_FOLDERS ->
        "Create color-coded folders for your Android apps so they appear right on your main console carousel."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "View and turn on phone permissions for fast folder reading, playtime tracking, download alerts, and smooth background play."
    SettingsSubcategory.SYSTEM_LAUNCHER ->
        "Make Infinity your main Home screen so pressing Home always brings you back, and check your overall setup readiness."

    // 5. Controls & Look
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Choose Xbox, PlayStation, Nintendo, or plain button icons and pick your favorite console era button style."
    SettingsSubcategory.INPUT_AND_HAPTICS ->
        "Swap which physical button confirms and which goes back, and turn gentle controller vibration on or off."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Adjust how far the left thumbstick must move before the highlight responds, preventing unwanted stick drift."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Choose between separate colors for each of the 5 main pages or one unified color theme across the whole app."
    SettingsSubcategory.DYNAMIC_BACKDROP_GLOW ->
        "Softly blend colors from the highlighted game cover into the dark background while browsing your games."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Restore default starting folder paths and run the 7-step startup setup guide again from Step 1."

    // 6. About & Health
    SettingsSubcategory.ABOUT_APP_VERSION ->
        "See your app version, device model, Android version, and active screen layout."
    SettingsSubcategory.ABOUT_LIBRARY_STATS ->
        "See total games found, active consoles, total time played, favorites, and cover art coverage."
    SettingsSubcategory.ABOUT_DEVICE_TELEMETRY ->
        "Check live battery charge, Wi-Fi connection, Android version, and connected screen details."
    SettingsSubcategory.ABOUT_CRASH_LOGS ->
        "Read recorded problem notes and save a safe help report with all passwords removed."
    SettingsSubcategory.DIAGNOSTICS_LOGS ->
        "Filter and read activity notes across game launches, folder scans, and downloads, or export a safe help report."
    SettingsSubcategory.ABOUT_STORAGE_HEALTH ->
        "Check game and cover folder paths, Full Folder Access, library health, and locked password protection."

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
    key == "emu_auto_yield" || key == "disp_auto_yield" || key == "disp_auto_yield_oled" ->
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
    key == "about_health_export_backup" || key == "sys_backup_export" ->
        "Saves your settings, game lists, bottom bar shortcuts, and custom picks to a backup file (passwords are left out)."
    key == "sys_backup_import" ->
        "Restores your settings, bottom bar shortcuts, game lists, and custom picks from a backup file after asking first."
    key.startsWith("about_") ->
        "Live status and version numbers read directly from your device and game library."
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
    key == "ctrl_deadzone" ->
        "Adjusts how far the left stick must tilt before the highlight moves, helping prevent unwanted drift."
    key == "romm_disconnect" ->
        "Signs out of your home game server and clears saved login info after asking first."
    key == "ra_logout" ->
        "Signs out of your achievements account and deletes your saved personal key after asking first."
    key == "acc_romm_autoscrape" || key == "romm_auto_scrape" ->
        "Automatically downloads missing cover art and game info right after each game download finishes."
    key == "acc_clear_finished_downloads" ->
        "Clears completed, cancelled, and failed items from your Downloads list without deleting your game files."
    key.startsWith("perm_") ->
        "Opens phone settings for this permission and updates the status badge as soon as you return."
    key == "sys_home_settings" ->
        "Opens your phone's Home App chooser so pressing Home always brings you back to Infinity."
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
