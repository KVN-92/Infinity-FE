package com.infinityfe.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState

internal fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.LIBRARY -> Icons.Rounded.FolderOpen
    SettingsCategory.DISPLAY -> Icons.Rounded.Devices
    SettingsCategory.ACCOUNTS -> Icons.Rounded.CloudSync
    SettingsCategory.EMULATORS -> Icons.Rounded.SportsEsports
    SettingsCategory.CONTROLS -> Icons.Rounded.Gamepad
    SettingsCategory.ABOUT -> Icons.Rounded.Info
}

internal fun settingsSubcategoryIcon(subcategory: SettingsSubcategory): ImageVector = when (subcategory) {
    // Games & Storage
    SettingsSubcategory.STORAGE_AND_FOLDERS -> Icons.Rounded.FolderOpen
    SettingsSubcategory.MEDIA_STORAGE -> Icons.Rounded.PhotoLibrary
    SettingsSubcategory.PLATFORM_FOLDERS -> Icons.Rounded.FolderSpecial
    SettingsSubcategory.LIBRARY_SCANNING -> Icons.Rounded.Refresh
    SettingsSubcategory.LIBRARY_VISIBILITY -> Icons.Rounded.Visibility
    SettingsSubcategory.BACKUP_AND_RESTORE -> Icons.Rounded.Backup

    // Screens & Dock
    SettingsSubcategory.DISPLAY_MODE -> Icons.Rounded.Monitor
    SettingsSubcategory.SCREEN_SWAP -> Icons.Rounded.SwapVert
    SettingsSubcategory.IN_GAME_COMPANION -> Icons.Rounded.Devices
    SettingsSubcategory.OLED_PROTECTION -> Icons.Rounded.Brightness2
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> Icons.Rounded.Apps
    SettingsSubcategory.DISPLAY_DIAGNOSTICS -> Icons.Rounded.DisplaySettings

    // Online & Artwork
    SettingsSubcategory.ROMM_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.ROMM_SYNC_OPTIONS -> Icons.Rounded.CloudSync
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> Icons.Rounded.EmojiEvents
    SettingsSubcategory.ARTWORK_SCRAPERS -> Icons.Rounded.VpnKey
    SettingsSubcategory.STEAMGRIDDB_SCRAPER -> Icons.Rounded.Image
    SettingsSubcategory.ARTWORK_AND_SCRAPING -> Icons.Rounded.PhotoLibrary

    // Players & Android
    SettingsSubcategory.EMULATOR_AUTO_SETUP -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> Icons.Rounded.SportsEsports
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> Icons.Rounded.Apps
    SettingsSubcategory.CUSTOM_APP_FOLDERS -> Icons.Rounded.CreateNewFolder
    SettingsSubcategory.SYSTEM_PERMISSIONS -> Icons.Rounded.Security
    SettingsSubcategory.SYSTEM_LAUNCHER -> Icons.Rounded.Home

    // Controls & Look
    SettingsSubcategory.CONTROLLER_MAPPING -> Icons.Rounded.Gamepad
    SettingsSubcategory.INPUT_AND_HAPTICS -> Icons.Rounded.SwapVert
    SettingsSubcategory.ANALOG_SENSITIVITY -> Icons.Rounded.Tune
    SettingsSubcategory.APPEARANCE_AND_THEME -> Icons.Rounded.Palette
    SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.SETUP_WIZARD_RESET -> Icons.Rounded.RestartAlt

    // About & Health
    SettingsSubcategory.ABOUT_APP_VERSION -> Icons.Rounded.Info
    SettingsSubcategory.ABOUT_LIBRARY_STATS -> Icons.Rounded.QueryStats
    SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> Icons.Rounded.Speed
    SettingsSubcategory.ABOUT_CRASH_LOGS -> Icons.Rounded.BugReport
    SettingsSubcategory.DIAGNOSTICS_LOGS -> Icons.Rounded.Description
    SettingsSubcategory.ABOUT_STORAGE_HEALTH -> Icons.Rounded.HealthAndSafety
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
        "Cyan-Violet Hologram"
    } else {
        CYBERPUNK_THEME_SWATCHES.firstOrNull { (hex, _) ->
            s.fixedAccentHex.equals(hex, ignoreCase = true)
        }?.second ?: s.fixedAccentHex
    }
    return when (sub) {
        SettingsSubcategory.STORAGE_AND_FOLDERS -> if (!perms.allFilesAccess) "Permission Needed" else if (hasRomRoot) "Ready" else "Unset"
        SettingsSubcategory.MEDIA_STORAGE -> if (hasMediaRoot) "Custom Folder" else "App Storage"
        SettingsSubcategory.PLATFORM_FOLDERS -> {
            val custom = uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
            if (custom == 0) "Standard Folders" else "$custom custom"
        }
        SettingsSubcategory.LIBRARY_SCANNING -> if (uiState.scanProgress.isScanning) "Checking..." else "${uiState.allGamesCount} games"
        SettingsSubcategory.LIBRARY_VISIBILITY -> if (s.showHiddenGames) "Showing Hidden" else "${uiState.allGamesCount} Visible"
        SettingsSubcategory.BACKUP_AND_RESTORE -> "${uiState.collections.size} lists"

        SettingsSubcategory.DISPLAY_MODE -> {
            val mode = if (s.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen"
            if (s.isScreenSwapped) "$mode • Swapped" else mode
        }
        SettingsSubcategory.SCREEN_SWAP -> if (s.isScreenSwapped) "Swapped" else "Standard"
        SettingsSubcategory.IN_GAME_COMPANION -> if (s.companionEnabled) "On" else "Off"
        SettingsSubcategory.OLED_PROTECTION -> if (s.companionDimOled) "Pure Black On" else "Active"
        SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> "$dockPinned/$slotCount pinned"
        SettingsSubcategory.DISPLAY_DIAGNOSTICS -> "${uiState.topology.allDisplays.size} screens"

        SettingsSubcategory.ROMM_ACCOUNT -> if (uiState.rommState.isConnected) "Connected" else "Offline"
        SettingsSubcategory.ROMM_SYNC_OPTIONS -> if (s.rommAutoScrapeAfterDownload) "Auto-Art On" else "Manual"
        SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> if (uiState.raState.isLoggedIn) uiState.raState.username else "Signed Out"
        SettingsSubcategory.ARTWORK_SCRAPERS -> if (s.screenScraperUser.isNotBlank()) "Configured" else "Built-In Free"
        SettingsSubcategory.STEAMGRIDDB_SCRAPER -> if (s.steamGridDbApiKey.isNotBlank()) "Saved" else "Optional"
        SettingsSubcategory.ARTWORK_AND_SCRAPING -> when {
            uiState.scrapeProgress.isScraping -> "Fetching Art..."
            s.autoImportLocalMedia -> "Auto-Load On"
            else -> "Manual"
        }

        SettingsSubcategory.EMULATOR_AUTO_SETUP -> {
            val scan = uiState.emulatorScanResult
            if (uiState.isScanningEmulators) "Checking..." else "${scan.detectedCoreCount} built-in • ${scan.detectedStandaloneCount} apps"
        }
        SettingsSubcategory.MANAGE_ALL_EMULATORS -> {
            val overrides = uiState.platforms.count { it.platform.defaultEmulatorId != null }
            if (overrides > 0) "$overrides custom • ${uiState.platforms.size}" else "${uiState.platforms.size} systems"
        }
        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "${uiState.androidApps.size} apps"
        SettingsSubcategory.CUSTOM_APP_FOLDERS -> "${uiState.appFolders.size} folders"
        SettingsSubcategory.SYSTEM_PERMISSIONS -> if (!perms.allFilesAccess) "Action Needed • ${perms.grantedCount}/${perms.totalCount}" else "${perms.grantedCount}/${perms.totalCount} Allowed"
        SettingsSubcategory.SYSTEM_LAUNCHER -> if (uiState.isDefaultHomeLauncher) "Active Default" else "Not Default"

        SettingsSubcategory.CONTROLLER_MAPPING -> s.resolvedGlyphGeneration.shortLabel
        SettingsSubcategory.INPUT_AND_HAPTICS -> if (s.swapConfirmBackButtons) "A/B Swapped" else "Standard"
        SettingsSubcategory.ANALOG_SENSITIVITY -> "${(s.analogDeadzone * 100).toInt()}% Buffer"
        SettingsSubcategory.APPEARANCE_AND_THEME -> presetName
        SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> if (s.dynamicAccentEnabled) "Glow On" else "Glow Off"
        SettingsSubcategory.SETUP_WIZARD_RESET -> "Steps 1–7"

        SettingsSubcategory.ABOUT_APP_VERSION -> "v${BuildConfig.VERSION_NAME}"
        SettingsSubcategory.ABOUT_LIBRARY_STATS -> "${uiState.allGamesCount} games"
        SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> "${uiState.telemetry.batteryPercent}% • ${uiState.topology.allDisplays.size} screens"
        SettingsSubcategory.ABOUT_CRASH_LOGS -> {
            val errs = uiState.diagnosticLogs.count { it.category == LogCategory.CRASH || it.level == LogLevel.ERROR }
            if (errs == 0) "Healthy" else "$errs issues"
        }
        SettingsSubcategory.DIAGNOSTICS_LOGS -> "${uiState.diagnosticLogs.size} notes"
        SettingsSubcategory.ABOUT_STORAGE_HEALTH -> if (perms.allFilesAccess) "All Ready" else "Check Storage"
    }
}
