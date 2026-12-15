package com.infinityfe.app.ui.screens

import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.input.ButtonGlyphLabels

data class PlainEnglishGuide(
    val headline: String,
    val explanation: String,
    val whyItHelps: String? = null,
    val tip: String? = null
)

/**
 * Translates any focused Settings category, subcategory, or control item into clear,
 * everyday English (what it does, why it helps, and a quick tip) for the 3.92" Companion Settings Guide.
 */
fun plainEnglishGuideFor(
    category: SettingsCategory,
    subcategory: SettingsSubcategory?,
    focusedMeta: FocusedSettingsItemMeta?,
    isDetailFocused: Boolean,
    isEditingText: Boolean,
    @Suppress("UNUSED_PARAMETER") glyphs: ButtonGlyphLabels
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
        "Store demanding PS2, GameCube, and Switch ROMs on internal flash and lighter retro libraries on your MicroSD card."
    SettingsCategory.EMULATORS ->
        "Run Auto-Pick first, then press X on any console card to set a custom ROM folder or override its default player."
    SettingsCategory.DISPLAY ->
        "Tap the discreet corner blackout button on Display 1 anytime for pure #000000 OLED power saving during dark-room sessions."
    SettingsCategory.SOUND_AND_CONTROLS ->
        "Menu background music gently fades out after 2 minutes of idle time and stops immediately the moment you launch a game."
    SettingsCategory.FAMILY ->
        "Use Auto-Fill by Rating to quickly build a safe shelf for each child, then allow or block any title manually."
    SettingsCategory.ONLINE ->
        "Libretro downloads box art free out of the box—you can also link RomM or SteamGridDB for extra covers and synopses."
    SettingsCategory.SYSTEM ->
        "Run Library Health Doctor anytime to check missing ROMs, duplicate dumps, orphaned art cache, and BIOS readiness in one pass."
}

fun friendlyTipForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB ->
        "Press Confirm on Scan Library for a fast Quick Scan, or press X for a Full Rescan from scratch."
    SettingsSubcategory.EMULATORS_TAB ->
        "Hold A on any game in your library to open a quick Launch With emulator picker without changing the console default."
    SettingsSubcategory.DISPLAY_TAB ->
        "Long-press or tap any shortcut circle directly on the bottom dock to pin or clear apps without digging through Settings."
    SettingsSubcategory.SOUND_AND_CONTROLS_TAB ->
        "Setting either volume slider to 0% shuts down its audio stream cleanly with zero idle battery draw."
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Press Select inside Kid Mode and enter your 4-digit Parent PIN to return seamlessly to your full library."
    SettingsSubcategory.ONLINE_TAB ->
        "Open the RomM or Achievements cards to jump straight to their dedicated sign-in and browsing pages."
    SettingsSubcategory.SYSTEM_TAB ->
        "Keep Ask Before Switching Running Games turned on to protect unsaved progress when launching another title."
    SettingsSubcategory.SYSTEM_BACKUPS ->
        "Save Vault automatically keeps 3 rolling local save backups after play sessions alongside manual .ZIP exports."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Granting Full Folder Access plus setting Infinity as Default Home unlocks fastest scanning and seamless dual-screen restore."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Exported diagnostic logs automatically scrub passwords, API keys, and tokens so they are safe to share."
    null -> null
}

fun friendlyTipForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Fast internal storage makes Switch, PS2, and Wii U loading noticeably smoother than slower MicroSD cards."
    key == "lib_secondary_rom_root" ->
        "Press X on this row anytime to unlink Folder 2 without touching your ROM files."
    key == "lib_scan_library" ->
        "Quick Scan skips unchanged files; press X on this row whenever you want a Full Rescan of every console folder."
    key == "lib_hide_region_clones" || key == "lib_region_priority" ->
        "Collapses USA, Europe, and Japan dumps of the same title into one clean cover while keeping every ROM file untouched."
    key == "lib_auto_scrape_wifi" ->
        "Local box art and gamelist.xml files are always imported silently first before Wi-Fi scraping fills in missing covers."
    key == "lib_manage_hidden" ->
        "Unhide individual games or restore all hidden titles in one tap."
    key == "disp_reset_bottom_screen" ->
        "Clears any stale display binding and immediately wakes the AYN Thor 3.92-inch companion screen."
    key == "disp_companion_telemetry_master" ->
        "Polls gently every 2.5s active / 4s idle and highlights red if temperatures reach 70°C or higher."
    key == "dock_auto_hide" ->
        "With Auto-Hide on, Companion guides get full screen height—swipe up from the bottom edge anytime to summon the dock."
    key == "ctrl_haptic_strength" ->
        "Medium vibration (60–75%) pairs cleanly with Subtle Tick or SteamOS Matte without rattling handheld triggers."
    key == "audio_sound_profile" ->
        "Pick Subtle Tick for quiet watch-like taps, SteamOS Matte for dampened clicks, or Warm Marimba for melodic plucks."
    key == "ctrl_ui_sound_volume" ->
        "Press Confirm on the slider to mute/unmute, or press X to reset back to 55%."
    key == "ctrl_music_volume" ->
        "Music softens inside Settings, fades out after 2 minutes idle, and silences immediately when a game or another app plays audio."
    key == "ctrl_pick_custom_music_folder" ->
        "Press X on this row anytime to clear your custom music folder and return to the built-in synth."
    key == "ctrl_deadzone" ->
        "Hall-effect sticks feel crisp around 25–35%; older analog sticks usually feel best between 45% and 55%."
    key == "scraper_primary_source" ->
        "Libretro Thumbnails needs no account or API key and works right away; RomM and SteamGridDB remain available anytime."
    key == "online_global_search_romm" ->
        "Press Y on the main Console screen to search all local games plus matching titles on your connected RomM server."
    key == "online_pause_downloads_gameplay" ->
        "Scraping and scanning always pause during gameplay; turn this on if you also want large ROM downloads paused while playing."
    key == "sys_confirm_game_switch" ->
        "Prompts before switching games whenever another game is currently running, even inside the same emulator."
    key == "sys_save_vault_add_folder" ->
        "RetroArch, PPSSPP, DuckStation, and Dolphin save directories are already auto-included."
    key == "child_handoff" ->
        "Press Select inside Kid Mode and enter your 4-digit Parent PIN to return seamlessly to your full library."
    key == "guest_mode_lock" ->
        "Great for handing your handheld to friends—they can play freely without accidentally deleting or hiding games."
    else -> null
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Configure ROM & artwork folders, run Quick or Full scans, collapse region clones, toggle Wi-Fi scraping, manage hidden games, view playtime stats, and export ES-DE metadata."
    SettingsCategory.EMULATORS ->
        "Auto-detect RetroArch cores and standalone apps, filter consoles cleanly, check BIOS badges, and assign default players or custom folders."
    SettingsCategory.DISPLAY ->
        "Switch Dual-Screen or Single-Screen mode, reset Display 1, configure Play Companion, telemetry, clock format, bottom dock, and visual polish."
    SettingsCategory.SOUND_AND_CONTROLS ->
        "Choose button icons, swap Confirm/Back, tune thumbstick deadzone and rumble, pick UI sound profiles, and adjust menu sound and background music."
    SettingsCategory.FAMILY ->
        "Manage 3 kid-friendly profiles, Kid OS Worlds, approved games, daily play timers, Parent PIN, Guest Edit Lock, and Kids Stats."
    SettingsCategory.ONLINE ->
        "Check RomM and RetroAchievements account status, choose your primary box art source (Libretro default, RomM, or SteamGridDB), global search, and download throttling."
    SettingsCategory.SYSTEM ->
        "Control game-switch confirmation, run Library Health Doctor & BIOS checks, open Backups & Save Vault, manage permissions, and view diagnostic logs."
}

fun friendlyWhyItHelpsForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Keeps demanding games on fast internal storage while merging SD libraries cleanly without region clutter."
    SettingsCategory.EMULATORS ->
        "Puts every emulator assignment, BIOS badge, and per-console folder override together in one fast view."
    SettingsCategory.DISPLAY ->
        "Tailors both AMOLED screens for long handheld sessions with crisp readability and low battery draw."
    SettingsCategory.SOUND_AND_CONTROLS ->
        "Puts every button, stick, vibration, UI tick, and menu music control in one tidy place."
    SettingsCategory.FAMILY ->
        "Transforms your handheld into a safe, zero-clutter Kid OS while keeping kids' playtime separate from your personal stats."
    SettingsCategory.ONLINE ->
        "Centralizes connected accounts and artwork scrapers without duplicating full sign-in screens."
    SettingsCategory.SYSTEM ->
        "Protects your saves, settings, BIOS readiness, and library health across SD swaps and device upgrades."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB -> friendlyExplanationForCategory(SettingsCategory.LIBRARY)
    SettingsSubcategory.EMULATORS_TAB -> friendlyExplanationForCategory(SettingsCategory.EMULATORS)
    SettingsSubcategory.DISPLAY_TAB -> friendlyExplanationForCategory(SettingsCategory.DISPLAY)
    SettingsSubcategory.SOUND_AND_CONTROLS_TAB -> friendlyExplanationForCategory(SettingsCategory.SOUND_AND_CONTROLS)
    SettingsSubcategory.CHILD_AND_GUEST_MODE -> friendlyExplanationForCategory(SettingsCategory.FAMILY)
    SettingsSubcategory.ONLINE_TAB -> friendlyExplanationForCategory(SettingsCategory.ONLINE)
    SettingsSubcategory.SYSTEM_TAB -> friendlyExplanationForCategory(SettingsCategory.SYSTEM)
    SettingsSubcategory.SYSTEM_BACKUPS ->
        "Save or restore portable cross-device settings backups, and pack or unpack emulator battery saves and states as Save Vault .ZIP archives."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Set Infinity as your Default Home launcher and manage Full Folder Access, playtime tracking, notification, and battery permissions."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Inspect app version, library totals, live device health, and export password-free diagnostic activity logs."
    null -> null
}

fun friendlyWhyItHelpsForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.LIBRARY)
    SettingsSubcategory.EMULATORS_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.EMULATORS)
    SettingsSubcategory.DISPLAY_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.DISPLAY)
    SettingsSubcategory.SOUND_AND_CONTROLS_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.SOUND_AND_CONTROLS)
    SettingsSubcategory.CHILD_AND_GUEST_MODE -> friendlyWhyItHelpsForCategory(SettingsCategory.FAMILY)
    SettingsSubcategory.ONLINE_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.ONLINE)
    SettingsSubcategory.SYSTEM_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.SYSTEM)
    SettingsSubcategory.SYSTEM_BACKUPS ->
        "Makes migrating to a new handheld or recovering game saves fast and worry-free."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Unlocks full-speed POSIX scanning and instant dual-screen restore every time you press Home."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Makes verifying hardware status and exporting password-free troubleshooting reports effortless."
    null -> null
}

fun friendlyExplanationForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Pick your primary folder containing console subfolders (like ps2, gc, snes, gba). Primary Folder 1 takes priority if duplicate filenames exist."
    key == "lib_secondary_rom_root" ->
        "Pick an optional second ROM folder (e.g. MicroSD). Unmounted SD cards are automatically skipped on boot so your games are never pruned."
    key == "lib_scan_library" ->
        "Press Confirm for a fast Quick Scan that skips unchanged files, or press X for a Full Rescan of every console folder."
    key == "lib_hide_region_clones" ->
        "Hides extra regional/revision variants of the same game on a console using your Preferred Region Priority."
    key == "lib_region_priority" ->
        "Chooses which region (USA, World, Europe, or Japan) wins when multiple dumps of the same game exist."
    key == "lib_auto_scrape_wifi" ->
        "Automatically queues missing box art on Wi-Fi when scans find new games. Local artwork and gamelist.xml files are always imported silently."
    key == "lib_manage_hidden" ->
        "Opens your Hidden Games list so you can unhide individual titles or restore all in one tap."
    key == "disp_reset_bottom_screen" ->
        "Auto-detects the AYN Thor bottom display, clears any manual screen lock, and wakes the Companion window."
    key == "disp_companion_telemetry_master" ->
        "Shows clean Temp, Fan, CPU, GPU, Wattage, and RAM chips on Display 1, or stops all sensor polling when turned off."
    key == "audio_sound_profile" ->
        "Switches between Subtle Tick, Airy Sweep, Switch Crisp, SteamOS Matte, and Warm Marimba UI feedback sounds."
    key == "online_global_search_romm" ->
        "Includes matching titles from your connected RomM server when searching from the main Console root."
    key == "online_pause_downloads_gameplay" ->
        "Pauses active ROM downloads while playing a game so bandwidth and storage I/O go 100% to gameplay."
    key == "sys_confirm_game_switch" ->
        "Asks before closing an already-running game when you launch a different title."
    key == "sys_save_vault_add_folder" ->
        "Adds an extra custom save directory via Android's folder picker on top of the auto-detected emulator save paths."
    key == "sys_home_settings" ->
        "Opens Android's Default Home App chooser so pressing the physical Home button returns straight to Infinity Launcher."
    key.startsWith("emu_console_") ->
        "Press Confirm to pick the default game player for this console, or press X to set a Custom ROM Folder or reset."
    else -> null
}

fun friendlyWhyItHelpsForSettingKey(key: String): String? = when {
    key == "lib_hide_region_clones" || key == "lib_region_priority" ->
        "Keeps multi-region No-Intro sets clean and readable without deleting alternate region files from storage."
    key == "disp_companion_telemetry_master" ->
        "Gives you at-a-glance thermal peace of mind or 0% background sensor wakeups whenever disabled."
    key == "sys_save_vault_add_folder" ->
        "Ensures custom standalone emulator save paths are included in both manual .ZIP exports and 3 rolling post-session backups."
    key.startsWith("child_") ->
        "Child Mode sessions are tracked separately so kids never overwrite your personal play counts or completion status."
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
        tip = "Hold A on any game in your library to launch with an alternate player one time without changing this default."
    )
}
