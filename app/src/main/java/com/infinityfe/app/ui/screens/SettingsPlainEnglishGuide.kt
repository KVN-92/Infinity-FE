package com.infinityfe.app.ui.screens

import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.input.ButtonGlyphLabels

data class PlainEnglishGuide(
    val headline: String,
    val explanation: String,
    val whyItHelps: String? = null,
    val tip: String? = null
)

/**
 * Translates any focused Settings category, subcategory, or control item into rich,
 * everyday English (what it does, why it helps, and a quick tip) for the 3.92" Companion Settings Guide.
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

        val whyHelps = friendlyWhyItHelpsForSettingKey(focusedMeta.key)
            ?: friendlyWhyItHelpsForSubcategory(subcategory)
            ?: friendlyWhyItHelpsForCategory(category)

        val customHint = focusedMeta.hint?.takeUnless { isGenericButtonEchoTip(it) }
        val tip = when {
            isEditingText -> "Your handheld keyboard is active — confirm when finished to save immediately."
            customHint != null -> customHint
            else -> friendlyTipForSettingKey(focusedMeta.key)
                ?: friendlyTipForSubcategory(subcategory)
                ?: friendlyTipForCategory(category)
        }

        return PlainEnglishGuide(
            headline = focusedMeta.title,
            explanation = friendly,
            whyItHelps = whyHelps,
            tip = tip
        )
    }

    if (subcategory != null) {
        return PlainEnglishGuide(
            headline = subcategory.label,
            explanation = friendlyExplanationForSubcategory(subcategory) ?: subcategory.description,
            whyItHelps = friendlyWhyItHelpsForSubcategory(subcategory),
            tip = friendlyTipForSubcategory(subcategory) ?: friendlyTipForCategory(category)
        )
    }

    return PlainEnglishGuide(
        headline = category.label,
        explanation = friendlyExplanationForCategory(category),
        whyItHelps = friendlyWhyItHelpsForCategory(category),
        tip = friendlyTipForCategory(category)
    )
}

private fun isGenericButtonEchoTip(hint: String): Boolean {
    val lower = hint.trim().lowercase()
    return lower.startsWith("press ") ||
        lower.startsWith("use left / right") ||
        lower.startsWith("tap to ")
}

fun friendlyTipForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Store demanding PS2, GameCube, and Switch ROMs on internal flash and put retro 8-bit/16-bit libraries on a microSD card."
    SettingsCategory.DISPLAY ->
        "Enable OLED Blackout during long sessions or disable unused telemetry tiles to noticeably stretch AYN Thor battery life."
    SettingsCategory.ACCOUNTS ->
        "Link both ScreenScraper and SteamGridDB so wide hero banners and crisp vertical covers fill in automatically together."
    SettingsCategory.EMULATORS ->
        "Use Auto-Assign first, then override only the few 3D consoles where you prefer a standalone emulator over RetroArch."
    SettingsCategory.CONTROLS ->
        "If menus ever drift on their own, bump Stick Deadzone up by 5–10% to restore rock-solid idle stability."
    SettingsCategory.ABOUT ->
        "Export a config backup after finishing your emulator setup so migrating to a new SD card or reinstall takes seconds."
}

fun friendlyTipForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Updates, DLC, Patches, Add-ons, and Mods folders are automatically skipped on scans so modern libraries stay clutter-free."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Keep standard consoles in ES-DE subfolder names (snes, gba, ps2, switch) and only set custom overrides for outliers."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run Incremental Scan after copying new ROMs—it skips unchanged files and automatically prunes deleted or update/DLC entries."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Config backups never save passwords or API keys, making them completely safe to store in cloud drive folders."
    SettingsSubcategory.DISPLAY_MODE ->
        "Hold the top-button swap shortcut anytime during browsing to flip Top and Bottom screens without opening Settings."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Disable individual sensors you don't need—unselected telemetry tiles stop sysfs polling completely to save CPU cycles."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Long-press any icon on the bottom dock to enter wiggle edit mode, drag to reorder, or swipe up to open the full App Drawer."
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Point RomM Downloads to your 2nd SD Folder if you download large disc-based collections like PS2, PSP, or GameCube."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Enable Hardcore Mode inside your emulator's RetroAchievements settings to unlock golden mastered badges and leaderboard points."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "ScreenScraper excels at retro box art and synopses, while SteamGridDB shines for modern Switch, PC, and wide hero banners."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Background scraping keeps running while you browse games—watch live progress and speed charts on the Downloads tab."
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Keep Auto-Yield Dual-Screen on so native two-screen emulators like Azahar, Citra, and MelonDS get direct access to Display 1."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Standalone emulators like DuckStation, PPSSPP, Dolphin, and NetherSX2 typically allow higher internal resolution scaling."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Pin your most-played native Android games so they sit at the front of the Android shelf alongside your retro consoles."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Granting Full Folder Access plus setting Infinity as Default Home unlocks fastest scanning and instant dual-screen restore."
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Match your button glyph generation to your handheld's printed face buttons—Swap A/B changes feel without altering icon shapes."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "A deadzone between 22% and 32% prevents accidental diagonal flicks while keeping carousel scrolling snappy."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Dynamic Box-Art Glow adapts the OLED backdrop to every game while keeping black pixels power-efficient."
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Use Auto-Fill by Rating to quickly build a safe shelf, then manually allow or block any title—manual picks always take priority."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Re-running the 8-step Setup Wizard preserves your ROM files on disk while letting you re-pick folders, audio, and glyphs."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Exported diagnostic logs automatically scrub passwords, tokens, and RomM URLs so they are safe to share when troubleshooting."
    null -> null
}

fun friendlyTipForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Fast internal UFS storage makes Switch, PS2, and Wii U loading noticeably smoother than slower microSD cards."
    key == "lib_secondary_rom_root" ->
        "If the same game exists in both Folder 1 and Folder 2, Primary Folder 1 always wins automatically with no duplicates."
    key == "lib_romm_download_target" ->
        "Choose your SD folder for large RomM downloads so internal storage stays free for shaders, saves, and modern titles."
    key == "lib_scan_incremental" ->
        "Already-scanned Switch Update and DLC files are automatically cleaned out the next time Incremental Scan runs."
    key == "lib_scan_full" ->
        "Use Full Rescan after replacing ROM versions or dropping custom cover art directly into your console folders."
    key == "disp_companion_blackout" ->
        "Double-tap anywhere on the black bottom screen while in-game to wake your play timer, notes, and guides immediately."
    key == "disp_companion_telemetry_master" ->
        "CPU speed reflects the live online-core average matching the Thor dashboard, and only alerts red if temps run hot."
    key == "disp_swap_screens" ->
        "Handy when you want to browse your library on the lower touch screen while resting the top display."
    key == "dock_auto_hide" ->
        "With Auto-Hide on, your Companion guides get maximum room—swipe up from the bottom edge anytime to summon the dock."
    key == "ctrl_haptics" || key == "ctrl_haptic_strength" ->
        "Medium vibration (60–75%) pairs cleanly with the muted dead-end thud without rattling handheld triggers."
    key == "ctrl_ui_sound_volume" ->
        "UI clicks and boundary thuds stay subtly layered above background music even when music is turned down low."
    key == "ctrl_music_volume" || key == "ctrl_home_music" ->
        "Music automatically softens inside Settings and pauses cleanly the instant you launch any emulator or Android game."
    key == "ctrl_deadzone" ->
        "Hall-effect sticks feel crisp around 20–25%; older analog sticks usually feel best between 30% and 40%."
    key == "child_handoff" ->
        "Long-press Exit inside Kid Mode and enter your 4-digit Parent PIN to return seamlessly to your full library."
    key == "child_view_stats" ->
        "Inside Kids Stats you can compare all 3 profiles, inspect top played games, and export a formatted .xlsx Excel workbook."
    key.startsWith("child_profile_limit") ->
        "Kids receive gentle 5-minute and 1-minute countdown banners before Bedtime Star pauses play cleanly."
    key.startsWith("child_profile_safe_vol") ->
        "Pairs with Android's media volume stream to keep headphone listening comfortable for younger players."
    key == "guest_mode_lock" ->
        "Great for handing your handheld to friends—they can play anything freely without accidentally changing your setup."
    key == "emu_auto_yield" || key == "disp_auto_yield" ->
        "Recommended ON for AYN Thor so Nintendo DS, 3DS, and Wii U games span both physical displays natively."
    else -> null
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Choose where your games and covers live, link an optional 2nd SD folder, scan for newly added titles, and back up your setup."
    SettingsCategory.DISPLAY ->
        "Control dual-screen or single-screen layouts, swap Top and Bottom screens, customize the live hardware telemetry bar, and pin bottom dock shortcuts."
    SettingsCategory.ACCOUNTS ->
        "Connect your personal RomM game server, track RetroAchievements trophies, verify artwork scrapers, and fetch missing covers."
    SettingsCategory.EMULATORS ->
        "Match emulators to every console, organize Android games into custom shelves, grant permissions, and set Infinity as your Home screen."
    SettingsCategory.CONTROLS ->
        "Pick your controller button icons, tune menu sounds and ambient music, dial out stick drift, customize accent colors, and manage Child & Guest Mode."
    SettingsCategory.ABOUT ->
        "Check your app version, game and play-time totals, live battery and screen diagnostics, and export password-free activity logs."
}

fun friendlyWhyItHelpsForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Keeps demanding consoles on fast internal storage while merging lighter SD libraries into one seamless shelf."
    SettingsCategory.DISPLAY ->
        "Tailors both screens to your exact handheld playstyle while stretching OLED battery life."
    SettingsCategory.ACCOUNTS ->
        "Unlocks one-tap game downloads, rich high-res box art, and live trophy tracking right inside your library."
    SettingsCategory.EMULATORS ->
        "Ensures every game launches cleanly into the right core or standalone player on the very first tap."
    SettingsCategory.CONTROLS ->
        "Makes navigation feel native to your gamepad with crisp audio cues and zero accidental drift."
    SettingsCategory.ABOUT ->
        "Gives you an instant health check and safe diagnostic logs whenever you want to troubleshoot."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Pick your Primary Games Folder, optionally link a 2nd ROM Folder on SD, choose where RomM saves downloads, and set your artwork folder."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Assign a dedicated folder to any individual console whose games live outside your main ROM folders."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Run a fast incremental scan for newly added ROMs, a full rescan of all folders, or reveal hidden games."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Export or restore a safe backup of your settings, game lists, bottom dock shortcuts, and emulator picks without saving passwords."
    SettingsSubcategory.DISPLAY_MODE ->
        "Switch between Dual-Screen and Single-Screen layouts, swap Top and Bottom displays, or wake the bottom screen."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Control the bottom screen while playing — play timer, game notes, pure-black OLED mode, and the 1-second Hardware Telemetry Bar."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Configure auto-hide for the bottom shortcut dock, choose 2 to 6 quick-launch slots, and pin your favorite apps."
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Connect your personal RomM game server, auto-fetch covers after downloads complete, or clear finished download history."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Sign in to RetroAchievements to track masteries, total points, hardcore unlocks, and your Want-to-Play list."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Link ScreenScraper or SteamGridDB credentials to download high-res covers, wide hero banners, and game descriptions."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Fetch missing box art in the background, refresh existing artwork, or auto-load local media stored beside your ROMs."
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Auto-detect installed RetroArch cores and standalone emulators, confirm game switches, or reset custom emulator overrides."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Browse every console in a clean two-column list with filters and search to pick the exact player for each system."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Create color-coded shelves for your Android apps, pin favorite Android games, or hide utility apps from your main shelf."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Set Infinity as your default Home launcher and enable permissions for fast scanning, playtime tracking, and smooth background sync."
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Select Xbox, PlayStation, Nintendo, or plain button icons, swap Confirm and Back, tune audio sliders, and toggle haptics."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Adjust how far the left analog stick must tilt before moving focus so worn or sensitive sticks never drift."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Choose between 5-Color Page Mode or one unified accent color everywhere, plus soft ambient glow pulled from box art."
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Personalize 3 kid-friendly profiles with selectable Kid OS Worlds, approved games & apps, daily screen-time timers, isolated Kids Stats, Parent PIN, and Guest Mode Lock."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Restore default folder settings and relaunch the 7-step Startup Wizard from Step 1."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Inspect app version, library totals, live device telemetry, and export scrubbed diagnostic logs."
    null -> null
}

fun friendlyWhyItHelpsForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.STORAGE_AND_FOLDERS ->
        "Lets you keep demanding PS2/Switch titles on fast internal storage while storing big retro collections on your SD card."
    SettingsSubcategory.PLATFORM_FOLDERS ->
        "Ideal when one system (like PS2 or Switch) lives in a custom directory outside your usual ROM tree."
    SettingsSubcategory.LIBRARY_SCANNING ->
        "Incremental scans finish in seconds by skipping unchanged files, keeping your library fresh without waiting."
    SettingsSubcategory.BACKUP_AND_RESTORE ->
        "Makes migrating devices or recovering your exact setup effortless in a single tap."
    SettingsSubcategory.DISPLAY_MODE ->
        "Adapts immediately whether you are playing dual-screen on Thor or single-screen docked."
    SettingsSubcategory.IN_GAME_COMPANION ->
        "Keeps live thermals, play time, and notes handy on Display 1—or shuts polling off completely when you want maximum battery."
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK ->
        "Puts Discord, guides, or utility apps one thumb tap away on the bottom screen without leaving your game."
    SettingsSubcategory.ROMM_ACCOUNT ->
        "Streamlines downloading games directly from your home server straight into the right console folder."
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT ->
        "Helps you plan missable trophies and easiest next unlocks right inside your frontend."
    SettingsSubcategory.ARTWORK_SCRAPERS ->
        "Turns plain filenames into a rich cinema shelf with crisp box art, ratings, and synopses."
    SettingsSubcategory.ARTWORK_AND_SCRAPING ->
        "Fills in blank covers automatically in the background while you keep browsing."
    SettingsSubcategory.EMULATOR_AUTO_SETUP ->
        "Saves you from configuring dozens of consoles one by one."
    SettingsSubcategory.MANAGE_ALL_EMULATORS ->
        "Gives you full per-system control when you prefer a specific standalone app over a core."
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS ->
        "Keeps native Android games right alongside your retro consoles without cluttering the shelf."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Unlocks full-speed POSIX scanning and reliable dual-screen handoff every time you press Home."
    SettingsSubcategory.CONTROLLER_MAPPING ->
        "Matches on-screen glyphs to the exact buttons printed on your handheld."
    SettingsSubcategory.ANALOG_SENSITIVITY ->
        "Stops phantom scrolling if your thumbstick rests slightly off-center."
    SettingsSubcategory.APPEARANCE_AND_THEME ->
        "Gives every page an unmistakable color identity or a sleek uniform look."
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Transforms your handheld into a cheerful, zero-clutter Kid OS when handing it to your kids while keeping their playtime stats separate from your backlog."
    SettingsSubcategory.SETUP_WIZARD_RESET ->
        "Handy whenever you move your ROM card or want a fresh guided setup."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Helps verify hardware health and gather clean logs if anything ever misbehaves."
    null -> null
}

fun friendlyExplanationForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Pick your primary folder containing console subfolders (like ps2, gc, snes, gba). Primary Folder 1 always takes priority if duplicate filenames exist."
    key == "lib_secondary_rom_root" ->
        "Pick an optional second ROM folder. Both folders merge seamlessly into one unified console library, and duplicates in Folder 2 stay hidden."
    key == "lib_secondary_rom_clear" ->
        "Unlinks your optional 2nd ROM folder without touching any files on disk and returns RomM downloads to Primary Folder 1."
    key == "lib_romm_download_target" ->
        "Choose whether new RomM game downloads save into Primary Folder 1 (internal) or Secondary Folder 2 (SD card)."
    key == "lib_media_root" ->
        "Pick where downloaded box art, banners, and screenshots are saved. Leaving this on Default stores media cleanly inside the app."
    key == "lib_media_clear" ->
        "Switches artwork storage back to the app's built-in folder without deleting files from your memory card."
    key == "lib_sorted_consoles" ->
        "Automatically detects standard console subfolders (like snes, gba, nds, gc, and ps2) inside your ROM folders."
    key == "lib_all_files" ->
        "Grants Full Folder Access so scanning your games and loading saved artwork runs at full native speed."
    key == "lib_scan_incremental" ->
        "Quickly checks your folders for newly added or removed games while skipping files that have not changed."
    key == "lib_scan_full" ->
        "Re-checks every game and artwork file from scratch—ideal if you swapped ROMs or dropped in custom covers."
    key == "lib_auto_import" ->
        "Automatically loads existing box art and descriptions already saved inside your game folders."
    key == "lib_show_hidden" ->
        "Temporarily reveals games you previously hid so you can launch or unhide them."
    key == "lib_sub_platform_folders" ->
        "Opens the per-console folder list for systems stored outside your main ROM folders."
    key == "emu_auto_detect" ->
        "Scans your handheld for RetroArch cores and standalone emulator apps, assigning clean defaults for each console."
    key == "emu_auto_yield" || key == "disp_auto_yield" ->
        "Automatically hands the Bottom screen over when launching native two-screen consoles like DS, 3DS, or Wii U."
    key == "emu_manage_all" ->
        "Opens a two-column console list with filters and search to choose which player opens each system."
    key == "emu_reset_all_overrides" || key == "emu_reset_overrides" ->
        "Clears custom per-console player overrides after confirming so every console returns to automatic matching."
    key.startsWith("emu_console_") ->
        "Shows the active game player on this row. Press Confirm to pick another, or the secondary button to reset."
    key == "disp_screen_mode" ->
        "Choose Dual-Screen to use both Thor displays together, or Single-Screen to keep everything on one screen."
    key == "disp_swap_screens" ->
        "Flips roles between Top and Bottom screens. Hold [Y] for 2 seconds anytime to swap on the fly."
    key == "disp_reopen_secondary" || key == "disp_reopen_bottom" ->
        "Immediately wakes and restores the Bottom companion display if it was closed or went to sleep."
    key == "disp_companion_enabled" ->
        "Shows cover art, play timer, and your personal notes on the Bottom screen while playing a game on Top."
    key == "disp_companion_blackout" ->
        "Starts the Bottom screen pure OLED black when a game launches to maximize battery life; double-tap to wake."
    key == "disp_companion_telemetry_master" ->
        "Controls the enlarged 1-second hardware telemetry bar across the top of Display 1. Turning it off shuts down sensor polling completely."
    key.startsWith("disp_companion_telemetry_") ->
        "Shows or hides this individual color-coded hardware sensor tile on Display 1. Disabled sensors are never polled."
    key == "disp_dynamic_accent" ->
        "Softly blends dominant colors from the focused box art into the OLED ambient backdrop."
    key.startsWith("disp_theme_swatch") || key == "disp_accent_picker" || key.startsWith("disp_theme_preset_") ->
        "Switch between 5-Color Page Mode (each page has its own color) or lock one unified accent everywhere."
    key == "disp_reset_wizard" ->
        "Restores starting folder paths and reopens the 8-step Setup Wizard from Step 1 after confirming."
    key == "about_crash_export" || key == "about_health_export_diag" || key == "diag_export" ->
        "Exports warnings, launch traces, and activity logs to a file with all passwords and tokens automatically scrubbed."
    key == "about_crash_clear" || key == "diag_clear" ->
        "Clears all stored diagnostic logs after asking you to confirm."
    key == "about_health_export_backup" || key == "sys_backup_export" || key == "about_export_backup" ->
        "Saves your settings, game lists, dock shortcuts, and emulator overrides to a portable backup file (no passwords saved)."
    key == "sys_backup_import" ->
        "Restores your settings, dock shortcuts, and custom emulator picks from a saved backup file."
    key == "disp_sub_bottom_dock" || key == "dock_auto_hide" ->
        "Fades the bottom shortcut dock away after 4 seconds of idle time; swipe up or tap the pill to reveal it."
    key == "dock_slot_count" ->
        "Choose how many app shortcut circles (2–6) appear beside Apps on the Bottom dock."
    key == "dock_clear_all" ->
        "Clears all pinned app shortcuts from the Bottom dock after confirming."
    key.startsWith("dock_slot_") ->
        "Opens the App Picker on Top to pin an Android app to this dock slot, or press the secondary button to clear it."
    key == "ctrl_glyphs" ->
        "Switches button prompts between Xbox, PlayStation, Nintendo, and plain letter icons."
    key == "ctrl_glyph_generation" ->
        "Selects the exact console era button look (SNES, GameCube, Switch, PlayStation, or Xbox) for on-screen prompts."
    key == "ctrl_swap_ab" ->
        "Swaps physical Confirm and Back buttons on your controller without changing the icons shown on screen."
    key == "ctrl_haptics" ->
        "Adds crisp, subtle vibration ticks when moving focus, switching pages, or launching games."
    key == "ctrl_ui_sound_volume" ->
        "Adjusts crisp directional console plucks and button taps that stay clear over ambient music. Press Confirm to mute."
    key == "ctrl_music_volume" ->
        "Adjusts the warm Rhodes and subtle ripple ambient soundtrack across the Setup Wizard and Home screens."
    key == "ctrl_home_music" ->
        "Plays a calm ambient groove while browsing games, softens inside Settings, and pauses automatically when a game starts."
    key == "ctrl_deadzone" ->
        "Sets how far the left thumbstick must tilt before focus moves, preventing accidental stick drift."
    key == "romm_connect" ->
        "Saves your server details and verifies a live connection to your RomM library right away."
    key == "romm_disconnect" ->
        "Signs out of your RomM server and clears saved login credentials after confirming."
    key == "ra_login" ->
        "Saves your username and Web API key and fetches your live RetroAchievements profile right away."
    key == "ra_logout" ->
        "Signs out of RetroAchievements and clears your saved API key after confirming."
    key == "scraper_ss_connect" ->
        "Saves your ScreenScraper login and verifies your credentials live."
    key == "scraper_sgdb_connect" ->
        "Saves your SteamGridDB API key and verifies access live."
    key == "acc_romm_autoscrape" || key == "romm_auto_scrape" ->
        "Automatically fetches missing box art and game metadata as soon as a RomM download completes."
    key == "acc_clear_finished_downloads" ->
        "Removes completed, cancelled, and failed items from the Downloads list without deleting any ROM files."
    key == "sys_home_settings" || key == "perm_home_launcher" ->
        "Opens Android's Home App chooser so pressing Home returns straight to Infinity on both displays."
    key.startsWith("perm_") ->
        "Opens Android settings for this permission and refreshes the status badge the moment you return."
    key.startsWith("pf_console_") || key.startsWith("plat_folder_") ->
        "Pick a custom folder for this console, or press the secondary button to return to standard folder layout."
    key.startsWith("pe_console_") ->
        "Press Confirm to pick which RetroArch core or standalone emulator launches games for this console."
    key == "child_handoff" ->
        "Opens the Child Profile switcher so you can hand the console to Child 1, 2, or 3 in their chosen Kid OS World right away."
    key == "child_set_pin" ->
        "Sets or changes your 4-digit Parent PIN (stored hashed with SHA-256) used to exit Child Mode or grant bonus playtime."
    key == "child_auto_midnight" ->
        "Automatically refills each child's daily screen-time allowance to full at midnight every new calendar day."
    key == "guest_mode_lock" ->
        "Keeps your full library playable for friends while blocking edits, hides, scraping, downloads, and settings changes."
    key.startsWith("child_profile_name") ->
        "Customize this child's display name shown on their Kid OS greeting header, profile tab, and Bedtime Star screen."
    key.startsWith("child_profile_icon") ->
        "Pick a playful avatar badge (Star, Rocket, Gamepad, Crown, Robot, or Shield) for this child's profile."
    key.startsWith("child_profile_color") ->
        "Choose this child's signature accent color swatch across cards, badges, and playtime charts."
    key.startsWith("child_profile_world") ->
        "Switch this child's visual OS between Starry Space, Candy Arcade, Sunny Toybox, Dino Jungle, or Classic Dark OS."
    key.startsWith("child_profile_allowlist") ->
        "Opens the full batch checklist pre-selected to this child so you can approve entire consoles, collections, individual games, or Android apps."
    key.startsWith("child_profile_limit") ->
        "Sets this child's daily play allowance (Unlimited or 15 to 120 minutes) before the gentle Bedtime Star break screen appears."
    key.startsWith("child_profile_reset_now") ->
        "Immediately refills this child's remaining screen time back to their full daily allowance for today."
    key.startsWith("child_profile_bonus_15") ->
        "Adds 15 extra bonus minutes right now on top of this child's remaining time for today."
    key.startsWith("child_profile_safe_vol") ->
        "Caps maximum speaker and headphone loudness while this child profile is active to protect young ears."
    key.startsWith("child_profile_lock_brightness") ->
        "Locks the Bottom Kid Deck brightness slider with a padlock badge so kids cannot crank screen brightness to maximum."
    key.startsWith("child_profile_night_dim") ->
        "Automatically applies the warm sub-zero OLED Night Dim filter whenever this child profile is active."
    key.startsWith("child_profile_reset_stats") ->
        "Clears all recorded Kids Stats and recent session history for this child without affecting your Parent backlog."
    else -> null
}

fun friendlyWhyItHelpsForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Best for fast internal storage so heavy PS2, GameCube, Wii, and Switch games load quickly without stuttering."
    key == "lib_secondary_rom_root" ->
        "Lets you offload big collections of SNES, GBA, PS1, or PSP titles onto a microSD card while keeping everything in one shelf."
    key == "lib_secondary_rom_clear" ->
        "Keeps Folder 2 completely optional—you can add or remove an SD library anytime without risking your ROMs."
    key == "lib_romm_download_target" ->
        "Prevents filling up internal storage when downloading large retro packs from your home RomM server."
    key == "disp_companion_telemetry_master" ->
        "Watch live temps, fan speed, clocks, wattage, and RAM at a glance—or turn it off for 0% background sensor wakeups."
    key.startsWith("disp_companion_telemetry_") ->
        "Lets you keep only the exact metrics you care about so the remaining tiles expand wider and easier to read."
    key == "disp_companion_blackout" ->
        "On OLED displays, pure black pixels draw nearly zero power during long gaming sessions."
    key == "lib_all_files" ->
        "Direct folder reads are dramatically faster than Android's scoped picker when scanning thousands of ROMs."
    key == "emu_auto_yield" || key == "disp_auto_yield" ->
        "Prevents the companion screen from blocking native second-screen emulators like Azahar, Citra, or MelonDS."
    key == "ctrl_deadzone" ->
        "A slightly higher deadzone stops accidental double-moves while keeping directional input snappy."
    key.startsWith("child_") ->
        "All Child Mode sessions are tracked separately so kids never overwrite your personal play counts, completion status, or daily averages."
    key == "guest_mode_lock" ->
        "Lets you pass your handheld around at a party or family gathering with zero risk of deleted saves or changed folders."
    else -> null
}

fun friendlyExplanationForEmulator(title: String, subtitle: String): PlainEnglishGuide {
    val lower = title.lowercase()
    val subLower = subtitle.lowercase()
    val explanation = when {
        lower.contains("auto") ->
            "Automatically selects the best available RetroArch core or standalone emulator found on your handheld."
        subLower.contains("built-in") || lower.contains("retroarch") || subLower.contains("retroarch") ->
            "Runs classic systems smoothly inside RetroArch with shaders, RetroAchievements support, and instant save states."
        lower.contains("azahar") || lower.contains("dolphin") || lower.contains("citra") ||
            lower.contains("duckstation") || lower.contains("ppsspp") || lower.contains("mupen") || lower.contains("redream") ->
            "High-performance standalone emulator tailored for smooth 3D console gameplay."
        lower.contains("eden duo") ->
            "Dual-screen native emulator built to span both Thor displays cleanly."
        else ->
            "Installed Android player app ready to launch games for this console."
    }
    val whyHelps = when {
        lower.contains("auto") -> "Great default if you just want games to launch cleanly with zero manual setup."
        subLower.contains("built-in") || lower.contains("retroarch") -> "Unifies hotkeys, save folders, and trophy login across classic systems."
        else -> "Often delivers higher resolution scaling and frame rates for demanding 3D systems."
    }
    return PlainEnglishGuide(
        headline = title,
        explanation = explanation,
        whyItHelps = whyHelps,
        tip = "You can switch any console back to Auto-Detect later without losing save files or custom box art."
    )
}
