package com.infinityfe.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.components.categoryColorTriad
import com.infinityfe.app.ui.components.subcategoryColorTriad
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
    SettingsSubcategory.PLATFORM_FOLDERS -> Icons.Rounded.FolderSpecial
    SettingsSubcategory.LIBRARY_SCANNING -> Icons.Rounded.Refresh
    SettingsSubcategory.BACKUP_AND_RESTORE -> Icons.Rounded.Backup

    // Screens & Dock
    SettingsSubcategory.DISPLAY_MODE -> Icons.Rounded.Monitor
    SettingsSubcategory.IN_GAME_COMPANION -> Icons.Rounded.Devices
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> Icons.Rounded.Apps

    // Online & Artwork
    SettingsSubcategory.ROMM_ACCOUNT -> Icons.Rounded.AccountCircle
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> Icons.Rounded.EmojiEvents
    SettingsSubcategory.ARTWORK_SCRAPERS -> Icons.Rounded.VpnKey
    SettingsSubcategory.ARTWORK_AND_SCRAPING -> Icons.Rounded.PhotoLibrary

    // Players & Android
    SettingsSubcategory.EMULATOR_AUTO_SETUP -> Icons.Rounded.AutoAwesome
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> Icons.Rounded.SportsEsports
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> Icons.Rounded.Apps
    SettingsSubcategory.SYSTEM_PERMISSIONS -> Icons.Rounded.Security

    // Controls & Look
    SettingsSubcategory.CONTROLLER_MAPPING -> Icons.Rounded.Gamepad
    SettingsSubcategory.ANALOG_SENSITIVITY -> Icons.Rounded.Tune
    SettingsSubcategory.APPEARANCE_AND_THEME -> Icons.Rounded.Palette
    SettingsSubcategory.CHILD_AND_GUEST_MODE -> Icons.Rounded.ChildCare
    SettingsSubcategory.SETUP_WIZARD_RESET -> Icons.Rounded.RestartAlt

    // About & Logs
    SettingsSubcategory.ABOUT_OVERVIEW -> Icons.Rounded.Info
}

internal fun settingsCategoryAccentColor(category: SettingsCategory): Color =
    categoryColorTriad(category).first

internal fun settingsCategorySecondaryColor(category: SettingsCategory): Color =
    categoryColorTriad(category).second

internal fun settingsSubcategoryAccentColor(subcategory: SettingsSubcategory): Color =
    subcategoryColorTriad(subcategory).first

internal fun settingsSubcategorySecondaryColor(subcategory: SettingsSubcategory): Color =
    subcategoryColorTriad(subcategory).second

internal fun subcategoryMetaKey(sub: SettingsSubcategory): String = when (sub) {
    SettingsSubcategory.PLATFORM_FOLDERS -> "lib_sub_platform_folders"
    SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> "disp_sub_bottom_dock"
    SettingsSubcategory.ROMM_ACCOUNT -> "acc_sub_romm"
    SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> "acc_sub_ra"
    SettingsSubcategory.ARTWORK_SCRAPERS -> "acc_sub_scrapers"
    SettingsSubcategory.MANAGE_ALL_EMULATORS -> "emu_manage_all"
    SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "sys_sub_android_apps"
    SettingsSubcategory.SYSTEM_PERMISSIONS -> "sys_sub_permissions"
    SettingsSubcategory.ABOUT_OVERVIEW -> "sys_sub_about_overview"
    else -> "sub_${sub.name.lowercase()}"
}

internal fun subcategoryStatusBadge(sub: SettingsSubcategory, uiState: InfinityUiState): String {
    val s = uiState.settings
    val perms = uiState.systemPermissions
    val hasRomRoot = s.romRootPath != null || s.romRootTreeUri != null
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
        SettingsSubcategory.PLATFORM_FOLDERS -> {
            val custom = uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
            if (custom == 0) "Standard Folders" else "$custom custom"
        }
        SettingsSubcategory.LIBRARY_SCANNING -> when {
            uiState.scanProgress.isScanning -> "Checking..."
            s.showHiddenGames -> "${uiState.allGamesCount} games • Hidden Shown"
            else -> "${uiState.allGamesCount} games"
        }
        SettingsSubcategory.BACKUP_AND_RESTORE -> "${uiState.collections.size} lists"

        SettingsSubcategory.DISPLAY_MODE -> {
            val mode = if (s.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen"
            if (s.isScreenSwapped) "$mode • Swapped" else mode
        }
        SettingsSubcategory.IN_GAME_COMPANION -> when {
            !s.companionEnabled -> "Off"
            s.companionDimOled -> "On • Pure Black"
            else -> "On"
        }
        SettingsSubcategory.SECONDARY_BOTTOM_DOCK -> if (!s.bottomDockEnabled) "Off" else "$dockPinned/$slotCount pinned"

        SettingsSubcategory.ROMM_ACCOUNT -> if (uiState.rommState.isConnected) "Connected" else "Offline"
        SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> if (uiState.raState.isLoggedIn) uiState.raState.username else "Signed Out"
        SettingsSubcategory.ARTWORK_SCRAPERS -> {
            val configured = listOf(s.screenScraperUser.isNotBlank(), s.steamGridDbApiKey.isNotBlank()).count { it }
            if (configured > 0) "$configured Connected" else "Optional"
        }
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
        SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> "${uiState.androidApps.size} apps • ${uiState.appFolders.size} folders"
        SettingsSubcategory.SYSTEM_PERMISSIONS -> if (!perms.allFilesAccess) "Action Needed • ${perms.grantedCount}/${perms.totalCount}" else "${perms.grantedCount}/${perms.totalCount} Allowed"

        SettingsSubcategory.CONTROLLER_MAPPING -> s.resolvedGlyphGeneration.shortLabel
        SettingsSubcategory.ANALOG_SENSITIVITY -> "${(s.analogDeadzone * 100).toInt()}% Buffer"
        SettingsSubcategory.APPEARANCE_AND_THEME -> presetName
        SettingsSubcategory.CHILD_AND_GUEST_MODE -> when {
            s.isChildModeActive -> "${s.activeChildProfile?.name ?: "Child"} Active"
            s.guestModeLocked -> if (s.hasParentPin) "Guest Lock • PIN Ready" else "Guest Locked"
            s.hasParentPin -> "PIN Ready • 3 Profiles"
            else -> "3 Kid Profiles"
        }
        SettingsSubcategory.SETUP_WIZARD_RESET -> "Steps 1–7"

        SettingsSubcategory.ABOUT_OVERVIEW -> "v${BuildConfig.VERSION_NAME} • ${uiState.diagnosticLogs.size} logs"
    }
}
