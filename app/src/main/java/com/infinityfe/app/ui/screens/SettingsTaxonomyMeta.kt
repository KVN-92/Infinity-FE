package com.infinityfe.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlin.math.roundToInt

internal fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.LIBRARY -> Icons.Rounded.FolderOpen
    SettingsCategory.EMULATORS -> Icons.Rounded.SportsEsports
    SettingsCategory.DISPLAY -> Icons.Rounded.Devices
    SettingsCategory.SOUND_AND_CONTROLS -> Icons.Rounded.Gamepad
    SettingsCategory.FAMILY -> Icons.Rounded.ChildCare
    SettingsCategory.ONLINE -> Icons.Rounded.CloudSync
    SettingsCategory.SYSTEM -> Icons.Rounded.Settings
}

internal fun settingsSubcategoryIcon(subcategory: SettingsSubcategory): ImageVector = when (subcategory) {
    SettingsSubcategory.LIBRARY_TAB -> Icons.Rounded.FolderOpen
    SettingsSubcategory.EMULATORS_TAB -> Icons.Rounded.SportsEsports
    SettingsSubcategory.DISPLAY_TAB -> Icons.Rounded.Devices
    SettingsSubcategory.SOUND_AND_CONTROLS_TAB -> Icons.Rounded.Gamepad
    SettingsSubcategory.CHILD_AND_GUEST_MODE -> Icons.Rounded.ChildCare
    SettingsSubcategory.ONLINE_TAB -> Icons.Rounded.CloudSync
    SettingsSubcategory.SYSTEM_TAB -> Icons.Rounded.Settings
    SettingsSubcategory.SYSTEM_BACKUPS -> Icons.Rounded.Archive
    SettingsSubcategory.SYSTEM_PERMISSIONS -> Icons.Rounded.Security
    SettingsSubcategory.ABOUT_OVERVIEW -> Icons.Rounded.Info
}

internal fun settingsCategoryAccentColor(category: SettingsCategory): Color = when (category) {
    SettingsCategory.LIBRARY -> Color(0xFF00E5FF)           // Electric Cyan
    SettingsCategory.EMULATORS -> Color(0xFF3B82F6)         // Anodized Cobalt
    SettingsCategory.DISPLAY -> Color(0xFF38BDF8)           // Steel Sky
    SettingsCategory.SOUND_AND_CONTROLS -> Color(0xFF14B8A6) // Cyber Teal
    SettingsCategory.FAMILY -> Color(0xFF818CF8)            // Warm Indigo
    SettingsCategory.ONLINE -> Color(0xFF06B6D4)            // Glacier Aqua
    SettingsCategory.SYSTEM -> Color(0xFF60A5FA)            // Ice Sky
}

internal fun settingsCategorySecondaryColor(category: SettingsCategory): Color = when (category) {
    SettingsCategory.LIBRARY -> Color(0xFF38BDF8)
    SettingsCategory.EMULATORS -> Color(0xFF60A5FA)
    SettingsCategory.DISPLAY -> Color(0xFF818CF8)
    SettingsCategory.SOUND_AND_CONTROLS -> Color(0xFF34D399)
    SettingsCategory.FAMILY -> Color(0xFFC084FC)
    SettingsCategory.ONLINE -> Color(0xFF2DD4BF)
    SettingsCategory.SYSTEM -> Color(0xFF38BDF8)
}

internal fun settingsSubcategoryAccentColor(subcategory: SettingsSubcategory): Color =
    settingsCategoryAccentColor(SettingsCategory.parentOf(subcategory))

internal fun settingsSubcategorySecondaryColor(subcategory: SettingsSubcategory): Color =
    settingsCategorySecondaryColor(SettingsCategory.parentOf(subcategory))

internal fun subcategoryMetaKey(sub: SettingsSubcategory): String = when (sub) {
    SettingsSubcategory.EMULATORS_TAB -> "emu_manage_all"
    SettingsSubcategory.SYSTEM_BACKUPS -> "sys_sub_backups"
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

    return when (sub) {
        SettingsSubcategory.LIBRARY_TAB -> when {
            !perms.allFilesAccess -> "Permission Needed"
            uiState.scanProgress.isScanning -> "Scanning..."
            !hasRomRoot -> "Unset"
            else -> "${uiState.allGamesCount} games"
        }

        SettingsSubcategory.EMULATORS_TAB -> {
            val overrides = uiState.platforms.count {
                it.platform.defaultEmulatorId != null ||
                    it.platform.customFolderPath != null ||
                    it.platform.customTreeUri != null
            }
            if (uiState.isScanningEmulators) {
                "Scanning..."
            } else if (overrides > 0) {
                "$overrides custom • ${uiState.platforms.size}"
            } else {
                "${uiState.platforms.size} systems"
            }
        }

        SettingsSubcategory.DISPLAY_TAB -> {
            val modeText = if (s.screenMode == ScreenMode.AUTO_DUAL) "Dual-Screen" else "Single-Screen"
            if (s.screenMode == ScreenMode.AUTO_DUAL && s.bottomDockEnabled) {
                "$modeText • $dockPinned/$slotCount dock"
            } else {
                modeText
            }
        }

        SettingsSubcategory.SOUND_AND_CONTROLS_TAB -> {
            val uiPct = if (s.uiSoundVolume <= 0.005f) "Muted" else "${(s.uiSoundVolume * 100f).roundToInt()}%"
            "${s.resolvedGlyphGeneration.shortLabel} • $uiPct"
        }

        SettingsSubcategory.CHILD_AND_GUEST_MODE -> when {
            s.isChildModeActive -> "${s.activeChildProfile?.name ?: "Child"} Active"
            s.guestModeLocked -> if (s.hasParentPin) "Guest Lock • PIN Ready" else "Guest Locked"
            s.hasParentPin -> "PIN Ready • 3 Profiles"
            else -> "3 Kid Profiles"
        }

        SettingsSubcategory.ONLINE_TAB -> {
            val services = buildList {
                if (uiState.rommState.isConnected) add("RomM")
                if (uiState.raState.isLoggedIn) add("RA")
                if (s.screenScraperUser.isNotBlank()) add("SS")
                if (s.steamGridDbApiKey.isNotBlank()) add("SGDB")
            }
            if (services.isEmpty()) "Optional" else services.joinToString(" • ")
        }

        SettingsSubcategory.SYSTEM_TAB ->
            "v${BuildConfig.VERSION_NAME} • ${perms.grantedCount}/${perms.totalCount} allowed"

        SettingsSubcategory.SYSTEM_BACKUPS ->
            "${uiState.collections.size} lists • ZIP Vault"

        SettingsSubcategory.SYSTEM_PERMISSIONS ->
            if (!perms.allFilesAccess) "Action Needed • ${perms.grantedCount}/${perms.totalCount}"
            else "${perms.grantedCount}/${perms.totalCount} Allowed"

        SettingsSubcategory.ABOUT_OVERVIEW ->
            "v${BuildConfig.VERSION_NAME} • ${uiState.diagnosticLogs.size} logs"
    }
}
