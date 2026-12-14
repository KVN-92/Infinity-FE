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
        "Store demanding PS2, GameCube, and Switch ROMs on internal UFS flash and lighter retro libraries on your MicroSD card."
    SettingsCategory.EMULATORS ->
        "Run Auto-Pick first, then press X on any console card to set a custom ROM folder or override its default player."
    SettingsCategory.DISPLAY ->
        "Tap the discreet corner blackout button on Display 1 anytime for pure #000000 OLED power saving during dark-room sessions."
    SettingsCategory.CONTROLS ->
        "Watch the Live Controller Input Tester while adjusting Stick Deadzone so idle stick rest stays completely drift-free."
    SettingsCategory.AUDIO ->
        "Menu background music gently fades out after 2 minutes of idle time and resumes smoothly on your next input."
    SettingsCategory.ONLINE ->
        "Link RomM, ScreenScraper, and SteamGridDB so background Wi-Fi scraping fills in crisp retail box art automatically."
    SettingsCategory.SYSTEM ->
        "Export a portable backup after finishing setup—it matches games across devices even if MicroSD volume IDs change."
}

fun friendlyTipForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB ->
        "Unmounted MicroSD cards are protected automatically on boot, and moved ROMs keep their playtime and favorites."
    SettingsSubcategory.EMULATORS_TAB ->
        "Hold A on any game in your library to open a quick Launch With emulator picker without changing the console default."
    SettingsSubcategory.DISPLAY_TAB ->
        "Turn off the Hardware Telemetry Bar whenever you want zero background sysfs sensor polling."
    SettingsSubcategory.CONTROLS_TAB ->
        "Press X on any modified setting row to reset that control back to its clean factory default."
    SettingsSubcategory.AUDIO_TAB ->
        "Setting either volume slider to 0% shuts down its audio stream cleanly with zero idle battery draw."
    SettingsSubcategory.ONLINE_TAB ->
        "When connected to RomM, global search from the main Console screen can surface downloadable server matches alongside local games."
    SettingsSubcategory.SYSTEM_TAB ->
        "Save Vault automatically maintains 3 rolling local save backups after play sessions in addition to manual .ZIP exports."
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Use Auto-Fill by Rating to quickly build a safe shelf, then manually allow or block any title—manual picks always win."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Granting Full Folder Access plus setting Infinity as Default Home unlocks fastest scanning and seamless dual-screen restore."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Exported diagnostic logs automatically scrub passwords, API keys, and tokens so they are safe to share."
    null -> null
}

fun friendlyTipForSettingKey(key: String): String? = when {
    key == "lib_rom_root" ->
        "Fast internal UFS storage makes Switch, PS2, and Wii U loading noticeably smoother than slower MicroSD cards."
    key == "lib_secondary_rom_root" ->
        "If the same game exists in both Folder 1 and Folder 2, Primary Folder 1 wins automatically with zero duplicate cards."
    key == "lib_hide_region_clones" || key == "lib_region_priority" ->
        "Collapses USA, Europe, and Japan dumps of the same title into one clean cover while keeping every ROM file untouched."
    key == "lib_auto_scrape_wifi" ->
        "Runs quietly on Wi-Fi after scans; open the Downloads page anytime for manual batch scraping or live progress."
    key == "lib_manage_hidden" ->
        "Unhide individual games or restore all hidden titles in one tap without turning on Show Hidden Games globally."
    key == "disp_reset_bottom_screen" ->
        "Clears any stale display binding and immediately wakes the AYN Thor 3.92-inch companion screen."
    key == "disp_companion_telemetry_master" ->
        "Polls gently every 2.5s active / 4s idle and only highlights red if temperatures reach 70°C or higher."
    key == "dock_auto_hide" ->
        "With Auto-Hide on, Companion guides get full screen height—swipe up from the bottom edge anytime to summon the dock."
    key == "ctrl_haptic_strength" ->
        "Medium vibration (60–75%) pairs cleanly with SteamOS Matte ticks without rattling handheld triggers."
    key == "audio_sound_profile" ->
        "SteamOS Matte gives subtle, dampened tactile ticks; Warm Marimba gives pitched directional console plucks."
    key == "ctrl_ui_sound_volume" ->
        "Press Confirm on the slider to mute/unmute, or press X to reset back to 55%."
    key == "ctrl_music_volume" ->
        "Music softens inside Settings, fades out after 2 minutes idle, and pauses the instant a game launches."
    key == "ctrl_deadzone" ->
        "Hall-effect sticks feel crisp around 25–35%; older analog sticks usually feel best between 45% and 55%."
    key == "online_global_search_romm" ->
        "Press Y on the main Console screen to search all local games plus matching titles on your connected RomM server."
    key == "online_pause_downloads_gameplay" ->
        "Scraping and scanning always pause during gameplay; turn this on if you also want large ROM downloads paused while playing."
    key == "sys_save_vault_add_folder" ->
        "RetroArch, PPSSPP, DuckStation, and Dolphin save directories are already auto-included."
    key == "child_handoff" ->
        "Press Select inside Kid Mode and enter your 4-digit Parent PIN to return seamlessly to your full library."
    key == "guest_mode_lock" ->
        "Great for handing your handheld to friends—they can play freely without accidentally deleting or hiding games."
    key == "disp_auto_yield" ->
        "Recommended ON for AYN Thor so Nintendo DS, 3DS, and Wii U emulators span both physical displays natively."
    else -> null
}

fun friendlyExplanationForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Configure Primary & 2nd ROM folders, artwork storage, delta scanning, region clone collapsing, Wi-Fi auto-scraping, and hidden games."
    SettingsCategory.EMULATORS ->
        "Auto-detect RetroArch cores and standalone apps, check BIOS readiness, and configure default players or custom folders per console."
    SettingsCategory.DISPLAY ->
        "Choose Dual-Screen or Single-Screen mode, reset Display 1, configure Play Companion, hardware telemetry, bottom dock, and OLED saver."
    SettingsCategory.CONTROLS ->
        "Select your button icon style, swap Confirm/Back, tune thumbstick deadzone with a live input tester, set vibration, and manage Child Mode."
    SettingsCategory.AUDIO ->
        "Choose SteamOS Matte or Warm Marimba UI sounds, adjust 0–100% menu and background music sliders, or pick a custom music folder."
    SettingsCategory.ONLINE ->
        "Manage RomM server, RetroAchievements, ScreenScraper, and SteamGridDB accounts, global search integration, and gameplay transfer throttling."
    SettingsCategory.SYSTEM ->
        "Export portable backups, manage Save Vault .ZIP & rolling save backups, run Library Health Doctor, check permissions, stats, and logs."
}

fun friendlyWhyItHelpsForCategory(category: SettingsCategory): String = when (category) {
    SettingsCategory.LIBRARY ->
        "Keeps demanding games on fast internal storage while merging SD libraries cleanly without region clutter."
    SettingsCategory.EMULATORS ->
        "Puts every emulator assignment, BIOS check, and per-console folder override together in one fast two-column view."
    SettingsCategory.DISPLAY ->
        "Tailors both AMOLED screens for long handheld play sessions with minimal battery overhead."
    SettingsCategory.CONTROLS ->
        "Ensures physical buttons, analog sticks, and rumble feel native to your handheld hardware."
    SettingsCategory.AUDIO ->
        "Keeps navigation tactile and calm without duplicate mute switches or idle battery drain."
    SettingsCategory.ONLINE ->
        "Centralizes all connected services so high-res box art, home-server downloads, and trophies stay in sync."
    SettingsCategory.SYSTEM ->
        "Protects your saves, metadata, and library health across SD swaps and device upgrades."
}

fun friendlyExplanationForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB -> friendlyExplanationForCategory(SettingsCategory.LIBRARY)
    SettingsSubcategory.EMULATORS_TAB -> friendlyExplanationForCategory(SettingsCategory.EMULATORS)
    SettingsSubcategory.DISPLAY_TAB -> friendlyExplanationForCategory(SettingsCategory.DISPLAY)
    SettingsSubcategory.CONTROLS_TAB -> friendlyExplanationForCategory(SettingsCategory.CONTROLS)
    SettingsSubcategory.AUDIO_TAB -> friendlyExplanationForCategory(SettingsCategory.AUDIO)
    SettingsSubcategory.ONLINE_TAB -> friendlyExplanationForCategory(SettingsCategory.ONLINE)
    SettingsSubcategory.SYSTEM_TAB -> friendlyExplanationForCategory(SettingsCategory.SYSTEM)
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Personalize 3 kid-friendly profiles with selectable Kid OS Worlds, approved games & apps, daily screen-time timers, isolated Kids Stats, and Parent PIN."
    SettingsSubcategory.SYSTEM_PERMISSIONS ->
        "Set Infinity as your Default Home launcher and manage storage, playtime tracking, notification, and battery permissions."
    SettingsSubcategory.ABOUT_OVERVIEW ->
        "Inspect app version, library totals, live device health, and export scrubbed diagnostic activity logs."
    null -> null
}

fun friendlyWhyItHelpsForSubcategory(subcategory: SettingsSubcategory?): String? = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.LIBRARY)
    SettingsSubcategory.EMULATORS_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.EMULATORS)
    SettingsSubcategory.DISPLAY_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.DISPLAY)
    SettingsSubcategory.CONTROLS_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.CONTROLS)
    SettingsSubcategory.AUDIO_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.AUDIO)
    SettingsSubcategory.ONLINE_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.ONLINE)
    SettingsSubcategory.SYSTEM_TAB -> friendlyWhyItHelpsForCategory(SettingsCategory.SYSTEM)
    SettingsSubcategory.CHILD_AND_GUEST_MODE ->
        "Transforms your handheld into a safe, zero-clutter Kid OS while keeping kids' playtime separate from your personal stats."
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
    key == "lib_hide_region_clones" ->
        "Hides extra regional/revision variants of the same title on a console using your Preferred Region Priority."
    key == "lib_region_priority" ->
        "Chooses which region (USA, World, Europe, or Japan) wins when multiple dumps of the same game exist."
    key == "lib_auto_scrape_wifi" ->
        "Automatically queues missing box art on Wi-Fi when scans find new games."
    key == "lib_manage_hidden" ->
        "Opens a dedicated modal listing every hidden game so you can unhide individual titles or restore all."
    key == "disp_reset_bottom_screen" ->
        "Auto-detects the AYN Thor bottom display, clears any manual screen lock, and wakes the Companion window."
    key == "disp_companion_telemetry_master" ->
        "Shows clean monochrome Temp, Fan, CPU, GPU, Wattage, and RAM chips on Display 1, or stops all sensor polling when turned off."
    key == "audio_sound_profile" ->
        "Switches between subtle SteamOS Matte ticks and pitched Warm Marimba directional plucks."
    key == "online_global_search_romm" ->
        "Includes matching titles from your connected RomM server when searching from the main Console root."
    key == "online_pause_downloads_gameplay" ->
        "Pauses active ROM downloads while playing a game so bandwidth and storage I/O go 100% to gameplay."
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
