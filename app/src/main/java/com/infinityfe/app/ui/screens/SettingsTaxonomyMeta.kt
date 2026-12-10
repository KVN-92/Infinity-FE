package com.infinityfe.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.ROM_FOLDERS -> Icons.Rounded.SdStorage
    SettingsCategory.LIBRARY -> Icons.Rounded.FolderOpen
    SettingsCategory.EMULATORS -> Icons.Rounded.SportsEsports
    SettingsCategory.DISPLAY -> Icons.Rounded.Devices
    SettingsCategory.BOTTOM_DOCK -> Icons.Rounded.Apps
    SettingsCategory.CONTROLS -> Icons.Rounded.Gamepad
    SettingsCategory.THEME_VISUALS -> Icons.Rounded.Palette
    SettingsCategory.ANDROID_APPS -> Icons.Rounded.Android
    SettingsCategory.ACCOUNTS -> Icons.Rounded.CloudSync
    SettingsCategory.RETROACHIEVEMENTS -> Icons.Rounded.EmojiEvents
    SettingsCategory.ARTWORK_SCRAPERS -> Icons.Rounded.PhotoLibrary
    SettingsCategory.LAUNCHER_SETUP -> Icons.Rounded.Home
    SettingsCategory.PERMISSIONS_ROLES -> Icons.Rounded.Security
    SettingsCategory.BACKUPS_VAULT -> Icons.Rounded.Backup
    SettingsCategory.DOWNLOADS_NETWORK -> Icons.Rounded.Download
    SettingsCategory.DEVICE_TELEMETRY -> Icons.Rounded.Speed
    SettingsCategory.DIAGNOSTICS_LOGS -> Icons.Rounded.BugReport
    SettingsCategory.ABOUT -> Icons.Rounded.Info
}

internal fun settingsSubcategoryIcon(subcategory: SettingsSubcategory): ImageVector = when (subcategory) {
    // ROM Folders & Storage
    SettingsSubcategory.STORAGE_AND_FOLDERS -> Icons.Rounded.FolderOpen
    SettingsSubcategory.MEDIA_STORAGE -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.PLATFORM_FOLDERS -> Icons.Rounded.FolderSpecial
    SettingsSubcategory.ESDE_MEDIA_IMPORT -> Icons.Rounded.FolderCopy
    SettingsSubcategory.CONSOLE_FOLDER_GROUPING -> Icons.Rounded.Layers
    SettingsSubcategory.STORAGE_ACCESS_GRANT -> Icons.Rounded.SdStorage

    // Library & Scanning
    SettingsSubcategory.LIBRARY_SCANNING -> Icons.Rounded.Refresh
    SettingsSubcategory.LIBRARY_VISIBILITY -> Icons.Rounded.Visibility
    SettingsSubcategory.SCRAPE_MISSING_COVERS -> Icons.Rounded.Image
    SettingsSubcategory.RESCRAPE_FULL_LIBRARY -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.SYSTEM_ROM_COUNTS -> Icons.Rounded.QueryStats
    SettingsSubcategory.COLLECTIONS_FAVORITES -> Icons.Rounded.Favorite

    // Emulators & Cores
    SettingsSubcategory.EMULATOR_AUTO_SETUP -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> Icons.Rounded.SportsEsports
    SettingsSubcategory.DETECTED_RETROARCH_CORES -> Icons.Rounded.Memory
    SettingsSubcategory.STANDALONE_EMULATOR_APPS -> Icons.Rounded.Apps
    SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD -> Icons.Rounded.Devices
    SettingsSubcategory.RESET_CONSOLE_OVERRIDES -> Icons.Rounded.RestartAlt

    // Display & Dual-Screen
    SettingsSubcategory.DISPLAY_MODE -> Icons.Rounded.Monitor
    SettingsSubcategory.SCREEN_SWAP -> Icons.Rounded.SwapVert
    SettingsSubcategory.IN_GAME_COMPANION -> Icons.Rounded.Devices
    SettingsSubcategory.OLED_PROTECTION -> Icons.Rounded.Brightness2
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> Icons.Rounded.DisplaySettings
    SettingsSubcategory.DECK_DENSITY_SCALING -> Icons.Rounded.GridView

    // Bottom Screen Dock
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> Icons.Rounded.Apps
    SettingsSubcategory.DOCK_AUTO_HIDE -> Icons.Rounded.Timer
    SettingsSubcategory.DOCK_SLOT_COUNT -> Icons.Rounded.GridView
    SettingsSubcategory.DOCK_SLOTS_1_TO_3 -> Icons.Rounded.Apps
    SettingsSubcategory.DOCK_SLOTS_4_TO_6 -> Icons.Rounded.Apps
    SettingsSubcategory.DOCK_CLEAR_SHORTCUTS -> Icons.Rounded.ClearAll

    // Controller & Input
    SettingsSubcategory.CONTROLLER_MAPPING -> Icons.Rounded.Gamepad
    SettingsSubcategory.BUTTON_ERA_STYLE -> Icons.Rounded.Gamepad
    SettingsSubcategory.INPUT_AND_HAPTICS -> Icons.Rounded.SwapVert
    SettingsSubcategory.HAPTIC_FEEDBACK -> Icons.Rounded.TouchApp
    SettingsSubcategory.ANALOG_SENSITIVITY -> Icons.Rounded.Tune
    SettingsSubcategory.CONTROLLER_SHORTCUTS -> Icons.Rounded.Keyboard

    // Theme & Visuals
    SettingsSubcategory.APPEARANCE_AND_THEME -> Icons.Rounded.Palette
    SettingsSubcategory.FIXED_NEON_PRESETS -> Icons.Rounded.Palette
    SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.CARD_LIST_DENSITY -> Icons.Rounded.GridView
    SettingsSubcategory.TYPOGRAPHY_BRAND_MARK -> Icons.Rounded.Info
    SettingsSubcategory.CLAMSHELL_PREVIEW -> Icons.Rounded.Devices

    // Android Apps & Games
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> Icons.Rounded.Apps
    SettingsSubcategory.CUSTOM_APP_FOLDERS -> Icons.Rounded.CreateNewFolder
    SettingsSubcategory.HIDDEN_SYSTEM_APPS -> Icons.Rounded.Visibility
    SettingsSubcategory.PINNED_ANDROID_GAMES -> Icons.Rounded.SportsEsports
    SettingsSubcategory.SCREEN_LAUNCH_RULES -> Icons.Rounded.RocketLaunch
    SettingsSubcategory.REFRESH_INSTALLED_APPS -> Icons.Rounded.Refresh

    // RomM Cloud Server
    SettingsSubcategory.ROMM_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.ROMM_TOKEN_AUTH -> Icons.Rounded.VpnKey
    SettingsSubcategory.ROMM_SYNC_OPTIONS -> Icons.Rounded.CloudSync
    SettingsSubcategory.ROMM_SERVER_STATUS -> Icons.Rounded.CloudDone
    SettingsSubcategory.ROMM_REMOTE_SYSTEMS -> Icons.Rounded.Storage
    SettingsSubcategory.ROMM_DISCONNECT -> Icons.Rounded.ClearAll

    // RetroAchievements
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.RA_PROFILE_SUMMARY -> Icons.Rounded.Person
    SettingsSubcategory.RA_WANT_TO_PLAY -> Icons.Rounded.EmojiEvents
    SettingsSubcategory.RA_RECENT_UNLOCKS -> Icons.Rounded.CheckCircle
    SettingsSubcategory.RA_RESYNC_PROGRESS -> Icons.Rounded.Refresh
    SettingsSubcategory.RA_SIGN_OUT -> Icons.Rounded.ClearAll

    // Artwork & Scrapers
    SettingsSubcategory.ARTWORK_SCRAPERS -> Icons.Rounded.VpnKey
    SettingsSubcategory.STEAMGRIDDB_SCRAPER -> Icons.Rounded.Image
    SettingsSubcategory.ARTWORK_AND_SCRAPING -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.LIBRETRO_SCRAPER_STATUS -> Icons.Rounded.CheckCircle
    SettingsSubcategory.ESDE_GAMELIST_IMPORTER -> Icons.Rounded.FolderCopy
    SettingsSubcategory.MISSING_ARTWORK_AUDIT -> Icons.Rounded.QueryStats

    // Home Launcher & Setup
    SettingsSubcategory.SYSTEM_LAUNCHER -> Icons.Rounded.Home
    SettingsSubcategory.ANDROID_HOME_PICKER -> Icons.Rounded.Apps
    SettingsSubcategory.SETUP_WIZARD_RESET -> Icons.Rounded.RestartAlt
    SettingsSubcategory.ONBOARDING_READINESS -> Icons.Rounded.CheckCircle
    SettingsSubcategory.LAUNCH_HANDOFF_GRACE -> Icons.Rounded.RocketLaunch
    SettingsSubcategory.THOR_SHORTCUT_LEGEND -> Icons.Rounded.Keyboard

    // Permissions & Roles
    SettingsSubcategory.SYSTEM_PERMISSIONS -> Icons.Rounded.Security
    SettingsSubcategory.PERMISSION_ALL_FILES -> Icons.Rounded.SdStorage
    SettingsSubcategory.PERMISSION_HOME_OVERLAY -> Icons.Rounded.Layers
    SettingsSubcategory.PERMISSION_USAGE_STATS -> Icons.Rounded.QueryStats
    SettingsSubcategory.PERMISSION_NOTIFICATIONS -> Icons.Rounded.Notifications
    SettingsSubcategory.PERMISSION_BATTERY -> Icons.Rounded.BatteryChargingFull

    // Backups & Keystore Vault
    SettingsSubcategory.BACKUP_AND_RESTORE -> Icons.Rounded.Backup
    SettingsSubcategory.EXPORT_CONFIG_JSON -> Icons.Rounded.Upload
    SettingsSubcategory.IMPORT_CONFIG_JSON -> Icons.Rounded.Restore
    SettingsSubcategory.VAULT_CRYPTO_STATUS -> Icons.Rounded.Lock
    SettingsSubcategory.ROOM_DATABASE_HEALTH -> Icons.Rounded.Storage
    SettingsSubcategory.SECRET_REDACTION_POLICY -> Icons.Rounded.Security

    // Downloads & Network
    SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE -> Icons.Rounded.Downloading
    SettingsSubcategory.DOWNLOADS_JOB_HISTORY -> Icons.Rounded.CloudDownload
    SettingsSubcategory.BACKGROUND_SCRAPE_WORKER -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.WIFI_LINK_READINESS -> Icons.Rounded.Wifi
    SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS -> Icons.Rounded.FolderOpen

    // Hardware Telemetry
    SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> Icons.Rounded.Speed
    SettingsSubcategory.THOR_PANEL_SPECS -> Icons.Rounded.Devices
    SettingsSubcategory.BATTERY_POWER_STATE -> Icons.Rounded.BatteryChargingFull
    SettingsSubcategory.CPU_ABI_ANDROID_OS -> Icons.Rounded.Memory
    SettingsSubcategory.WIFI_TELEMETRY_PROBE -> Icons.Rounded.Wifi
    SettingsSubcategory.THOR_CLAMSHELL_PROFILE -> Icons.Rounded.DisplaySettings

    // Bug & Diagnostic Logs
    SettingsSubcategory.ABOUT_CRASH_LOGS -> Icons.Rounded.BugReport
    SettingsSubcategory.DIAGNOSTICS_LOGS -> Icons.Rounded.Description
    SettingsSubcategory.EMULATOR_LAUNCH_LOGS -> Icons.Rounded.SportsEsports
    SettingsSubcategory.SCANNER_SCRAPER_LOGS -> Icons.Rounded.FolderOpen
    SettingsSubcategory.CLOUD_SYNC_LOGS -> Icons.Rounded.CloudSync
    SettingsSubcategory.LOG_BUFFER_ACTIONS -> Icons.Rounded.SaveAlt

    // About Infinity-FE
    SettingsSubcategory.ABOUT_APP_VERSION -> Icons.Rounded.Info
    SettingsSubcategory.ABOUT_LIBRARY_STATS -> Icons.Rounded.QueryStats
    SettingsSubcategory.ABOUT_STORAGE_HEALTH -> Icons.Rounded.HealthAndSafety
    SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY -> Icons.Rounded.Palette
    SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH -> Icons.Rounded.Devices
    SettingsSubcategory.ABOUT_EXPORT_SUPPORT -> Icons.Rounded.Share
}

internal fun settingsCategoryAccentColor(
    @Suppress("UNUSED_PARAMETER") category: SettingsCategory
): Color = InfinityColors.SettingsAccent

internal fun settingsCategorySecondaryColor(
    @Suppress("UNUSED_PARAMETER") category: SettingsCategory
): Color = InfinityColors.SettingsSecondary

internal fun settingsSubcategoryAccentColor(
    @Suppress("UNUSED_PARAMETER") subcategory: SettingsSubcategory
): Color = InfinityColors.SettingsAccent

internal fun settingsSubcategorySecondaryColor(
    @Suppress("UNUSED_PARAMETER") subcategory: SettingsSubcategory
): Color = InfinityColors.SettingsSecondary

internal fun subcategoryMetaKey(sub: SettingsSubcategory): String = when (sub) {
    SettingsSubcategory.PLATFORM_FOLDERS -> "lib_sub_platform_folders"
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> "disp_sub_bottom_dock"
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> "disp_sub_diagnostics"
    SettingsSubcategory.ROMM_ACCOUNT -> "acc_sub_romm"
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> "acc_sub_ra"
    SettingsSubcategory.ARTWORK_SCRAPERS -> "acc_sub_scrapers"
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> "emu_manage_all"
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "sys_sub_android_apps"
    SettingsSubcategory.SYSTEM_PERMISSIONS -> "sys_sub_permissions"
    SettingsSubcategory.DIAGNOSTICS_LOGS -> "sys_sub_logs"
    else -> "sub_${sub.name.lowercase()}"
}

internal fun subcategoryStatusBadge(sub: SettingsSubcategory, uiState: InfinityUiState): String {
    val s = uiState.settings
    val perms = uiState.systemPermissions
    val hasRomRoot = s.romRootPath != null || s.romRootTreeUri != null
    val hasMediaRoot = s.mediaRootPath != null || s.mediaRootTreeUri != null
    val slotCount = s.bottomDockSlotCount.coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS)
    val dockPinned = s.bottomDockPackages.take(slotCount).count { it.isNotBlank() }
    val presetName = if (InfinityColors.isPerPageAuto(s.fixedAccentHex)) {
        "Per-Page 5-Color"
    } else {
        CYBERPUNK_THEME_SWATCHES.firstOrNull { (hex, _) ->
            s.fixedAccentHex.equals(hex, ignoreCase = true)
        }?.second ?: s.fixedAccentHex
    }
    return when (sub) {
        SettingsSubcategory.STORAGE_AND_FOLDERS -> if (!perms.allFilesAccess) "Permission Needed" else if (hasRomRoot) "Configured" else "Unset"
        SettingsSubcategory.MEDIA_STORAGE -> if (hasMediaRoot) "Custom Folder" else "App Storage"
        SettingsSubcategory.PLATFORM_FOLDERS -> {
            val custom = uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
            if (custom == 0) "Standard Folders" else "$custom custom"
        }
        SettingsSubcategory.ESDE_MEDIA_IMPORT -> if (s.autoImportLocalMedia) "Auto On" else "Manual"
        SettingsSubcategory.CONSOLE_FOLDER_GROUPING -> "Standard Layout"
        SettingsSubcategory.STORAGE_ACCESS_GRANT -> if (perms.allFilesAccess) "Granted" else "Needed"

        SettingsSubcategory.LIBRARY_SCANNING -> if (uiState.scanProgress.isScanning) "Checking..." else "${uiState.allGamesCount} games"
        SettingsSubcategory.LIBRARY_VISIBILITY -> if (s.showHiddenGames) "Showing Hidden" else "${uiState.allGamesCount} Visible"
        SettingsSubcategory.SCRAPE_MISSING_COVERS -> if (uiState.scrapeProgress.isScraping) "Fetching..." else "${uiState.allGamesCount} games"
        SettingsSubcategory.RESCRAPE_FULL_LIBRARY -> if (uiState.scrapeProgress.isScraping) "Fetching..." else "All Titles"
        SettingsSubcategory.SYSTEM_ROM_COUNTS -> "${uiState.platforms.count { it.gameCount > 0 }} systems"
        SettingsSubcategory.COLLECTIONS_FAVORITES -> "${uiState.collections.size} lists"

        SettingsSubcategory.EMULATOR_AUTO_SETUP -> {
            val scan = uiState.emulatorScanResult
            if (uiState.isScanningEmulators) "Checking..." else "${scan.detectedCoreCount} built-in • ${scan.detectedStandaloneCount} apps"
        }
        SettingsSubcategory.MANAGE_ALL_EMULATORS -> {
            val overrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
            if (overrides > 0) "$overrides custom • ${uiState.platforms.size}" else "${uiState.platforms.size} systems"
        }
        SettingsSubcategory.DETECTED_RETROARCH_CORES -> "${uiState.emulatorScanResult.detectedCoreCount} built-in"
        SettingsSubcategory.STANDALONE_EMULATOR_APPS -> "${uiState.emulatorScanResult.detectedStandaloneCount} apps"
        SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD -> if (s.autoYieldDualScreenEmulators) "Hide Bottom" else "Keep Bottom"
        SettingsSubcategory.RESET_CONSOLE_OVERRIDES -> "${uiState.platforms.count { it.platform.defaultEmulatorId != null }} custom"

        SettingsSubcategory.DISPLAY_MODE -> {
            val mode = if (s.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen"
            if (s.isScreenSwapped) "$mode • Swapped" else mode
        }
        SettingsSubcategory.SCREEN_SWAP -> if (s.isScreenSwapped) "Swapped" else "Standard"
        SettingsSubcategory.IN_GAME_COMPANION -> if (s.companionEnabled) "On" else "Off"
        SettingsSubcategory.OLED_PROTECTION -> if (s.companionDimOled) "Pure Black On" else "Active"
        SettingsSubcategory.DISPLAY_DIAGNOSTICS -> "${uiState.topology.allDisplays.size} screens"
        SettingsSubcategory.DECK_DENSITY_SCALING -> if (uiState.isVerticalTestActive) "Portrait Test" else "Thor 3x2"

        SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> "$dockPinned/$slotCount pinned"
        SettingsSubcategory.DOCK_AUTO_HIDE -> if (s.autoHideBottomDock) "4s Auto-Hide" else "Always Visible"
        SettingsSubcategory.DOCK_SLOT_COUNT -> "$slotCount slots"
        SettingsSubcategory.DOCK_SLOTS_1_TO_3 -> "${s.bottomDockPackages.take(3).count { it.isNotBlank() }}/3 pinned"
        SettingsSubcategory.DOCK_SLOTS_4_TO_6 -> "${s.bottomDockPackages.drop(3).take((slotCount - 3).coerceAtLeast(0)).count { it.isNotBlank() }}/${(slotCount - 3).coerceAtLeast(0)} pinned"
        SettingsSubcategory.DOCK_CLEAR_SHORTCUTS -> "$dockPinned active"

        SettingsSubcategory.CONTROLLER_MAPPING -> s.resolvedGlyphGeneration.shortLabel
        SettingsSubcategory.BUTTON_ERA_STYLE -> s.resolvedGlyphGeneration.shortLabel
        SettingsSubcategory.INPUT_AND_HAPTICS -> if (s.swapConfirmBackButtons) "A/B Swapped" else "Standard"
        SettingsSubcategory.HAPTIC_FEEDBACK -> if (s.hapticFeedbackEnabled) "On" else "Off"
        SettingsSubcategory.ANALOG_SENSITIVITY -> "${(s.analogDeadzone * 100).toInt()}% Buffer"
        SettingsSubcategory.CONTROLLER_SHORTCUTS -> "Guide"

        SettingsSubcategory.APPEARANCE_AND_THEME -> presetName
        SettingsSubcategory.FIXED_NEON_PRESETS -> presetName
        SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> if (s.dynamicAccentEnabled) "Glow On" else "Glow Off"
        SettingsSubcategory.CARD_LIST_DENSITY -> "Clean Dark"
        SettingsSubcategory.TYPOGRAPHY_BRAND_MARK -> "Clean Style"
        SettingsSubcategory.CLAMSHELL_PREVIEW -> if (uiState.topology.hasDualDisplays) "Dual Active" else "Single Screen"

        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "${uiState.androidApps.size} apps"
        SettingsSubcategory.CUSTOM_APP_FOLDERS -> "${uiState.appFolders.size} folders"
        SettingsSubcategory.HIDDEN_SYSTEM_APPS -> "${uiState.androidApps.count { it.isHidden }} hidden"
        SettingsSubcategory.PINNED_ANDROID_GAMES -> "${uiState.androidApps.count { it.isGame }} games"
        SettingsSubcategory.SCREEN_LAUNCH_RULES -> "Top / Bottom"
        SettingsSubcategory.REFRESH_INSTALLED_APPS -> "${uiState.androidApps.size} apps"

        SettingsSubcategory.ROMM_ACCOUNT -> if (uiState.rommState.isConnected) "Connected" else "Offline"
        SettingsSubcategory.ROMM_TOKEN_AUTH -> if (s.rommAuthMode == RommAuthMode.API_TOKEN) "Sign-In Key" else "Password"
        SettingsSubcategory.ROMM_SYNC_OPTIONS -> if (s.rommAutoScrapeAfterDownload) "Auto-Art On" else "Manual"
        SettingsSubcategory.ROMM_SERVER_STATUS -> if (uiState.rommState.isConnected) uiState.rommState.user?.username?.ifBlank { "Online" } ?: "Online" else "Offline"
        SettingsSubcategory.ROMM_REMOTE_SYSTEMS -> "${uiState.rommState.platforms.size} systems"
        SettingsSubcategory.ROMM_DISCONNECT -> if (uiState.rommState.isConnected) "Connected" else "Signed Out"

        SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> if (uiState.raState.isLoggedIn) uiState.raState.username else "Signed Out"
        SettingsSubcategory.RA_PROFILE_SUMMARY -> if (uiState.raState.isLoggedIn) "${uiState.raState.profile?.totalPoints ?: 0} pts" else "Signed Out"
        SettingsSubcategory.RA_WANT_TO_PLAY -> "${uiState.raState.wantToPlayGames.size} saved"
        SettingsSubcategory.RA_RECENT_UNLOCKS -> "${uiState.raState.completionGames.sumOf { it.bestEarnedCount }} earned"
        SettingsSubcategory.RA_RESYNC_PROGRESS -> if (uiState.raState.isRefreshing) "Syncing..." else "Ready"
        SettingsSubcategory.RA_SIGN_OUT -> if (uiState.raState.isLoggedIn) "Active" else "Signed Out"

        SettingsSubcategory.ARTWORK_SCRAPERS -> if (s.screenScraperUser.isNotBlank()) "Configured" else "Built-In Free"
        SettingsSubcategory.STEAMGRIDDB_SCRAPER -> if (s.steamGridDbApiKey.isNotBlank()) "Saved" else "Optional"
        SettingsSubcategory.ARTWORK_AND_SCRAPING -> when {
            uiState.scrapeProgress.isScraping -> "Fetching Art..."
            s.autoImportLocalMedia -> "Auto-Load On"
            else -> "Manual"
        }
        SettingsSubcategory.LIBRETRO_SCRAPER_STATUS -> "Ready (Free)"
        SettingsSubcategory.ESDE_GAMELIST_IMPORTER -> if (s.autoImportLocalMedia) "Auto-Load On" else "Paused"
        SettingsSubcategory.MISSING_ARTWORK_AUDIT -> "${uiState.allGamesCount} games"

        SettingsSubcategory.SYSTEM_LAUNCHER -> if (uiState.isDefaultHomeLauncher) "Active Default" else "Not Default"
        SettingsSubcategory.ANDROID_HOME_PICKER -> "System Chooser"
        SettingsSubcategory.SETUP_WIZARD_RESET -> "Steps 1–7"
        SettingsSubcategory.ONBOARDING_READINESS -> "${perms.grantedCount}/${perms.totalCount} Ready"
        SettingsSubcategory.LAUNCH_HANDOFF_GRACE -> "8s Window"
        SettingsSubcategory.THOR_SHORTCUT_LEGEND -> "Hold Y Swap"

        SettingsSubcategory.SYSTEM_PERMISSIONS -> if (!perms.allFilesAccess) "Action Needed • ${perms.grantedCount}/${perms.totalCount}" else "${perms.grantedCount}/${perms.totalCount} Granted"
        SettingsSubcategory.PERMISSION_ALL_FILES -> if (perms.allFilesAccess) "Granted" else "Needed"
        SettingsSubcategory.PERMISSION_HOME_OVERLAY -> if (perms.defaultHomeLauncher && perms.displayOverOtherApps) "Granted" else "Check"
        SettingsSubcategory.PERMISSION_USAGE_STATS -> if (perms.usageStatsAccess) "Granted" else "Optional"
        SettingsSubcategory.PERMISSION_NOTIFICATIONS -> if (perms.notifications) "Granted" else "Optional"
        SettingsSubcategory.PERMISSION_BATTERY -> if (perms.unrestrictedBattery) "Unrestricted" else "Standard"

        SettingsSubcategory.BACKUP_AND_RESTORE -> "${uiState.collections.size} lists"
        SettingsSubcategory.EXPORT_CONFIG_JSON -> "Backup File"
        SettingsSubcategory.IMPORT_CONFIG_JSON -> "Safe Restore"
        SettingsSubcategory.VAULT_CRYPTO_STATUS -> "Locked Vault"
        SettingsSubcategory.ROOM_DATABASE_HEALTH -> "${uiState.allGamesCount} games"
        SettingsSubcategory.SECRET_REDACTION_POLICY -> "Active"

        SettingsSubcategory.DOWNLOADS_ACTIVE_QUEUE -> "${uiState.downloads.count { it.statusEnum == DownloadStatus.DOWNLOADING || it.statusEnum == DownloadStatus.QUEUED }} active"
        SettingsSubcategory.DOWNLOADS_JOB_HISTORY -> "${uiState.downloads.size} items"
        SettingsSubcategory.BACKGROUND_SCRAPE_WORKER -> if (uiState.scrapeProgress.isScraping) "Running" else "Idle"
        SettingsSubcategory.WIFI_LINK_READINESS -> if (uiState.telemetry.isWifiConnected) "Wi-Fi Ready" else "Offline"
        SettingsSubcategory.DOWNLOAD_AUTO_SCRAPE -> if (s.rommAutoScrapeAfterDownload) "On" else "Off"
        SettingsSubcategory.DOWNLOAD_TARGET_FOLDERS -> if (hasRomRoot) "Configured" else "Unset"

        SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> "${uiState.telemetry.batteryPercent}% • ${uiState.topology.allDisplays.size} screens"
        SettingsSubcategory.THOR_PANEL_SPECS -> "${uiState.topology.allDisplays.size} screens"
        SettingsSubcategory.BATTERY_POWER_STATE -> "${uiState.telemetry.batteryPercent}%"
        SettingsSubcategory.CPU_ABI_ANDROID_OS -> "Android ${android.os.Build.VERSION.RELEASE}"
        SettingsSubcategory.WIFI_TELEMETRY_PROBE -> if (uiState.telemetry.isWifiConnected) "Connected" else "Offline"
        SettingsSubcategory.THOR_CLAMSHELL_PROFILE -> if (uiState.topology.hasDualDisplays) "Dual-Screen" else "Single Screen"

        SettingsSubcategory.ABOUT_CRASH_LOGS -> {
            val errs = uiState.diagnosticLogs.count { it.category == LogCategory.CRASH || it.level == LogLevel.ERROR }
            if (errs == 0) "Healthy" else "$errs issues"
        }
        SettingsSubcategory.DIAGNOSTICS_LOGS -> "${uiState.diagnosticLogs.size} notes"
        SettingsSubcategory.EMULATOR_LAUNCH_LOGS -> "${uiState.diagnosticLogs.count { it.category == LogCategory.LAUNCH }} notes"
        SettingsSubcategory.SCANNER_SCRAPER_LOGS -> "${uiState.diagnosticLogs.count { it.category == LogCategory.SCAN || it.category == LogCategory.SCRAPER }} notes"
        SettingsSubcategory.CLOUD_SYNC_LOGS -> "${uiState.diagnosticLogs.count { it.category == LogCategory.ROMM || it.category == LogCategory.RETROACHIEVEMENTS }} notes"
        SettingsSubcategory.LOG_BUFFER_ACTIONS -> "${uiState.diagnosticLogs.size} notes"

        SettingsSubcategory.ABOUT_APP_VERSION -> "v${BuildConfig.VERSION_NAME}"
        SettingsSubcategory.ABOUT_LIBRARY_STATS -> "${uiState.allGamesCount} games"
        SettingsSubcategory.ABOUT_STORAGE_HEALTH -> if (perms.allFilesAccess) "All Ready" else "Check Storage"
        SettingsSubcategory.ABOUT_DESIGN_TYPOGRAPHY -> "Clean Dark"
        SettingsSubcategory.ABOUT_DUAL_SCREEN_ARCH -> "6.0\" + 3.92\""
        SettingsSubcategory.ABOUT_EXPORT_SUPPORT -> "Safe Report"
    }
}
