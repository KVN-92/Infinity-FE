package com.infinityfe.app.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.db.InfinityDatabase
import com.infinityfe.app.diagnostics.LogCategory
import com.infinityfe.app.diagnostics.LogLevel
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.downloads.DownloadStatus
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityStylizedWordmark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val crashTimeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")

// ─────────────────────────────────────────────────────────────────────────────
// Delegated Subcategory Option Menus (Categories 1–5)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun MediaStorageMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    ConsoleSettingsSectionHeader(
        title = "Saved Artwork Folder",
        subtitle = "Choose where downloaded game covers, wide banners, logos, and screenshots are saved"
    )
    val mediaPath = formatReadableStoragePath(
        uiState.settings.mediaRootPath,
        uiState.settings.mediaRootTreeUri,
        fallback = "Default (App Storage)"
    )

    val fMediaRoot = focusScope.item(
        "lib_media_root", 10,
        meta = FocusedSettingsItemMeta(
            key = "lib_media_root",
            title = "Saved Artwork Folder",
            description = "Pick a custom folder for game covers, screenshots, and logos, or leave on Default.",
            currentValue = mediaPath,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse"
        )
    ) { actions.onPickMediaRootTree() }
    ConsoleActionRow(
        title = "Saved Artwork Folder",
        subtitle = mediaPath,
        valueBadge = if (uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null) "Custom" else "App Storage",
        icon = Icons.Rounded.PhotoLibrary,
        isFocused = fMediaRoot,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        onClick = {
            actions.onTouchInput()
            actions.onPickMediaRootTree()
        }
    )

    if (uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null) {
        val confirmClearMedia = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Reset Artwork Folder",
                    message = "Switch saved cover and banner storage back to Infinity-FE's built-in app folder?",
                    confirmLabel = "Reset Folder",
                    isDestructive = false,
                    onConfirm = actions.onClearMediaRoot
                )
            )
        }
        val fClearMedia = focusScope.item(
            "lib_media_clear", 20,
            meta = FocusedSettingsItemMeta(
                key = "lib_media_clear",
                title = "Reset Artwork Folder to Default",
                description = "Stores downloaded artwork back inside the app's built-in folder.",
                currentValue = "App Storage",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reset"
            )
        ) { confirmClearMedia() }
        ConsoleActionRow(
            title = "Reset Artwork Folder to Default",
            subtitle = "Use built-in app storage for downloaded covers and banners",
            icon = Icons.Rounded.Clear,
            isFocused = fClearMedia,
            actionBadgeLabel = "${glyphs.confirm} Reset",
            onClick = {
                actions.onTouchInput()
                confirmClearMedia()
            }
        )
    }

    val fAutoImport = focusScope.item(
        "lib_auto_import", 30,
        meta = FocusedSettingsItemMeta(
            key = "lib_auto_import",
            title = "Auto-Load Folder Artwork",
            description = "Automatically pulls in existing covers, screenshots, and game descriptions saved in your game folders.",
            currentValue = if (uiState.settings.autoImportLocalMedia) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
    ConsoleToggleRow(
        title = "Auto-Load Folder Artwork & Info",
        subtitle = "Loads existing covers, videos, and game descriptions automatically",
        checked = uiState.settings.autoImportLocalMedia,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoImportLocalMedia(it)
        },
        isFocused = fAutoImport,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
internal fun LibraryVisibilityMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Library Visibility",
        subtitle = "Control hidden games and check your library totals"
    )
    val fHidden = focusScope.item(
        "lib_show_hidden", 10,
        meta = FocusedSettingsItemMeta(
            key = "lib_show_hidden",
            title = "Show Hidden Games",
            description = "Reveals games previously hidden from console lists so you can play or unhide them.",
            currentValue = if (uiState.settings.showHiddenGames) "Shown" else "Hidden",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetShowHiddenGames(!uiState.settings.showHiddenGames) }
    ConsoleToggleRow(
        title = "Show Hidden Games",
        subtitle = "Temporarily show hidden games in console grids and search results",
        checked = uiState.settings.showHiddenGames,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetShowHiddenGames(it)
        },
        isFocused = fHidden,
        confirmGlyph = glyphs.confirm
    )

    val populatedConsoles = uiState.platforms.count { it.gameCount > 0 }
    val fQuickRefresh = focusScope.item(
        "lib_visibility_scan", 20,
        meta = FocusedSettingsItemMeta(
            key = "lib_visibility_scan",
            title = "Refresh Visible Library",
            description = "Runs a quick check for newly added or removed games.",
            currentValue = "${uiState.allGamesCount} games • $populatedConsoles consoles",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Check"
        )
    ) { actions.onTriggerScan() }
    ConsoleActionRow(
        title = "Refresh Visible Library",
        subtitle = "${uiState.allGamesCount} games found across $populatedConsoles active consoles",
        valueBadge = if (uiState.scanProgress.isScanning) "Checking..." else "${uiState.collections.size} Lists",
        icon = Icons.Rounded.Refresh,
        isFocused = fQuickRefresh,
        actionBadgeLabel = "${glyphs.confirm} Check",
        onClick = {
            actions.onTouchInput()
            actions.onTriggerScan()
        }
    )

    val favoriteCount = remember(uiState.allGames) { uiState.allGames.count { it.isFavorite } }
    ConsoleSettingsSectionHeader(
        title = "Favorites & Custom Lists",
        subtitle = "Saved favorites and personal game lists in your library"
    )
    InfinityCard(
        accent = InfinityColors.LocalLibraryAccent,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$favoriteCount Favorite Games • ${uiState.collections.size} Custom Lists",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = "Mark favorites or organize custom lists anytime while browsing your games",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
            }
            InfinityPillBadge(
                text = "${uiState.allGamesCount} Total",
                accent = InfinityColors.LocalLibraryAccent,
                monospace = true
            )
        }
    }
}

@Composable
internal fun ScreenSwapMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Dual-Screen Role Swap",
        subtitle = "Flip Top Showcase (6.0\") and Bottom Companion (3.92\") on demand"
    )
    val fSwap = focusScope.item(
        "disp_swap_screens", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_swap_screens",
            title = "Swap Top & Bottom Screens",
            description = "Flips which screen runs the main controller view and which runs the touch companion. Tip: Hold ${glyphs.select} for 2 seconds anytime.",
            currentValue = if (uiState.settings.isScreenSwapped) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Swap"
        )
    ) { actions.onToggleScreenSwap() }
    ConsoleToggleRow(
        title = "Swap Top & Bottom Screens",
        subtitle = "Shortcut: Hold [${glyphs.select}] for 2 seconds from any screen to flip immediately",
        checked = uiState.settings.isScreenSwapped,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onToggleScreenSwap()
        },
        isFocused = fSwap,
        confirmGlyph = glyphs.confirm
    )

    val fReopen = focusScope.item(
        "disp_reopen_secondary", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_reopen_secondary",
            title = "Reopen Bottom Companion Screen",
            description = "Re-opens the Bottom companion screen if Android closed or minimized it.",
            currentValue = if (uiState.coordinator.secondaryActivityAlive) "Active" else "Standby",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Reopen"
        )
    ) { actions.onReopenSecondaryScreen() }
    ConsoleActionRow(
        title = "Reopen Companion Screen",
        subtitle = "Restore the 3.92\" bottom screen view if Android closed it",
        valueBadge = if (uiState.coordinator.secondaryActivityAlive) "Live" else "Wake",
        icon = Icons.Rounded.SwapVert,
        isFocused = fReopen,
        actionBadgeLabel = "${glyphs.confirm} Reopen",
        onClick = {
            actions.onTouchInput()
            actions.onReopenSecondaryScreen()
        }
    )
}

@Composable
internal fun OledProtectionMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Screen Care & Pure Black Mode",
        subtitle = "Reduce screen wear and save battery on the 3.92\" Bottom screen while playing"
    )
    val fDim = focusScope.item(
        "disp_companion_blackout", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_blackout",
            title = "In-Game Pure Black Mode",
            description = "Turns the Bottom screen pure black while playing until you tap it.",
            currentValue = if (uiState.settings.companionDimOled) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetCompanionDimOled(!uiState.settings.companionDimOled) }
    ConsoleToggleRow(
        title = "In-Game Pure Black Mode",
        subtitle = "Dims the Bottom screen to pure black while games run (tap to wake)",
        checked = uiState.settings.companionDimOled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionDimOled(it)
        },
        isFocused = fDim,
        confirmGlyph = glyphs.confirm
    )

    val fAutoYield = focusScope.item(
        "disp_auto_yield_oled", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_auto_yield_oled",
            title = "Auto-Hide Bottom for Dual-Screen Games",
            description = "Automatically hides the Bottom helper when starting DS, 3DS, or Wii U game apps.",
            currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
    ConsoleToggleRow(
        title = "Auto-Hide for Dual-Screen Games",
        subtitle = "Automatically hands the Bottom screen over to DS / 3DS / Wii U games",
        checked = uiState.settings.autoYieldDualScreenEmulators,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoYieldDualScreenEmulators(it)
        },
        isFocused = fAutoYield,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
internal fun RommSyncOptionsMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    ConsoleSettingsSectionHeader(
        title = "Server Sync & Artwork",
        subtitle = "Choose whether new server downloads automatically get cover art and game info"
    )
    val fAutoScrape = focusScope.item(
        "acc_romm_autoscrape", 10,
        meta = FocusedSettingsItemMeta(
            key = "acc_romm_autoscrape",
            title = "Auto-Get Art After Download",
            description = "Automatically downloads missing covers, screenshots, and descriptions right after a game finishes downloading.",
            currentValue = if (uiState.settings.rommAutoScrapeAfterDownload) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetRommAutoScrapeAfterDownload(!uiState.settings.rommAutoScrapeAfterDownload) }
    ConsoleToggleRow(
        title = "Auto-Get Art After Download",
        subtitle = "Fetch missing covers and game info automatically when a download finishes",
        checked = uiState.settings.rommAutoScrapeAfterDownload,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetRommAutoScrapeAfterDownload(it)
        },
        isFocused = fAutoScrape,
        confirmGlyph = glyphs.confirm
    )

    InfinityCard(
        accent = InfinityColors.RommAccent,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (uiState.rommState.isConnected) "Home Game Server Connected" else "Home Game Server Offline",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary
                )
                Text(
                    text = uiState.settings.rommServerUrl.ifBlank { "Enter your server web address in Online & Artwork → Game Server" },
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            InfinityPillBadge(
                text = if (uiState.rommState.isConnected) "${uiState.rommState.platforms.size} Consoles" else "Offline",
                accent = if (uiState.rommState.isConnected) InfinityColors.Success else InfinityColors.RommAccent,
                filled = uiState.rommState.isConnected,
                monospace = true
            )
        }
    }

    val activeDownloads = remember(uiState.downloads) {
        uiState.downloads.count {
            it.statusEnum == DownloadStatus.QUEUED || it.statusEnum == DownloadStatus.DOWNLOADING
        }
    }
    val finishedDownloads = remember(uiState.downloads) {
        uiState.downloads.count {
            it.statusEnum == DownloadStatus.COMPLETED ||
                it.statusEnum == DownloadStatus.FAILED ||
                it.statusEnum == DownloadStatus.CANCELLED
        }
    }
    ConsoleSettingsSectionHeader(
        title = "Downloads & Wi-Fi Status",
        subtitle = if (uiState.telemetry.isWifiConnected) {
            "Wi-Fi Connected • $activeDownloads active • $finishedDownloads finished"
        } else {
            "Wi-Fi Offline • $activeDownloads waiting • $finishedDownloads finished"
        }
    )

    val confirmClearDownloads = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Clear Finished Downloads",
                message = "Remove $finishedDownloads completed or stopped items from your download history? Downloaded game files stay safe.",
                confirmLabel = "Clear History",
                isDestructive = false,
                onConfirm = actions.onClearFinishedDownloads
            )
        )
    }
    val fClearFinished = focusScope.item(
        "acc_clear_finished_downloads", 20,
        meta = FocusedSettingsItemMeta(
            key = "acc_clear_finished_downloads",
            title = "Clear Finished Downloads",
            description = "Clears completed, cancelled, and failed items from your download list without deleting any downloaded games.",
            currentValue = "$finishedDownloads finished",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Clear"
        )
    ) {
        if (finishedDownloads > 0) confirmClearDownloads()
    }
    ConsoleActionRow(
        title = "Clear Finished Downloads",
        subtitle = if (finishedDownloads > 0) {
            "Clean up $finishedDownloads completed or stopped items from the Downloads list"
        } else {
            "No finished items waiting to be cleared"
        },
        valueBadge = "$activeDownloads Active",
        icon = Icons.Rounded.Delete,
        isFocused = fClearFinished,
        enabled = finishedDownloads > 0,
        actionBadgeLabel = "${glyphs.confirm} Clear",
        onClick = {
            actions.onTouchInput()
            if (finishedDownloads > 0) confirmClearDownloads()
        }
    )
}

@Composable
internal fun InputAndHapticsMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Button Behavior & Vibration",
        subtitle = "Customize Confirm/Back buttons and controller vibration"
    )
    val fSwapAb = focusScope.item(
        "ctrl_swap_ab", 10,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_swap_ab",
            title = "Swap Confirm & Back (A / B)",
            description = "Swaps physical Confirm and Back buttons on your controller (great for Nintendo vs Xbox muscle memory).",
            currentValue = if (uiState.settings.swapConfirmBackButtons) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetSwapConfirmBackButtons(!uiState.settings.swapConfirmBackButtons) }
    ConsoleToggleRow(
        title = "Swap Confirm & Back Buttons",
        subtitle = "Swap physical Confirm and Back face buttons",
        checked = uiState.settings.swapConfirmBackButtons,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetSwapConfirmBackButtons(it)
        },
        isFocused = fSwapAb,
        confirmGlyph = glyphs.confirm
    )

    val fHaptics = focusScope.item(
        "ctrl_haptics", 20,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_haptics",
            title = "Controller Vibration",
            description = "Subtle vibration clicks when moving through menus, turning pages, or starting games.",
            currentValue = if (uiState.settings.hapticFeedbackEnabled) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetHapticFeedbackEnabled(!uiState.settings.hapticFeedbackEnabled) }
    ConsoleToggleRow(
        title = "Controller Vibration",
        subtitle = "Light vibration clicks on D-pad movement, page turns, and launches",
        checked = uiState.settings.hapticFeedbackEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetHapticFeedbackEnabled(it)
        },
        isFocused = fHaptics,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
internal fun DynamicBackdropGlowMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    ConsoleSettingsSectionHeader(
        title = "Cover Art Background Glow",
        subtitle = "Softly blend colors from the highlighted game cover into the dark background"
    )
    val fDyn = focusScope.item(
        "disp_dynamic_accent", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_dynamic_accent",
            title = "Local Library Cover Glow",
            description = "Tints the Local Library dark background using colors from the highlighted game cover.",
            currentValue = if (uiState.settings.dynamicAccentEnabled) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            accentHex = uiState.settings.fixedAccentHex
        )
    ) { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
    ConsoleToggleRow(
        title = "Local Library Cover Glow",
        subtitle = "Extracts gentle lighting from the highlighted cover art behind Local Library",
        checked = uiState.settings.dynamicAccentEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetDynamicAccentEnabled(it)
        },
        isFocused = fDyn,
        confirmGlyph = glyphs.confirm
    )

    InfinityCard(
        accent = accent,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "5-Page Color Moods",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary
            )
            Text(
                text = "Local Library (Violet), RomM (Coral), RetroAchievements (Gold), Downloads (Cyan), and Settings (Emerald) each tint both screens automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary
            )
        }
    }
}

@Composable
internal fun SetupWizardResetMenu(
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    ConsoleSettingsSectionHeader(
        title = "Startup Setup Guide",
        subtitle = "Re-run the 7-step setup guide or restore the starting Infinity FE folders"
    )
    val confirmWizardReset = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset & Re-run Setup Guide",
                message = "Restore starting folder paths and reopen the 7-step setup guide from Step 1?",
                confirmLabel = "Re-run Guide",
                isDestructive = true,
                onConfirm = actions.onResetAndRerunWizard
            )
        )
    }
    val fResetWizard = focusScope.item(
        "disp_reset_wizard", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_reset_wizard",
            title = "Reset & Re-run Setup Guide",
            description = "Resets Setup Guide choices back to the starting defaults (/storage/emulated/0/Infinity FE) and opens Step 1.",
            currentValue = "7-Step Guide",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Re-run"
        )
    ) { confirmWizardReset() }
    ConsoleActionRow(
        title = "Reset & Re-run Setup Guide",
        subtitle = "Restore default folders (/storage/emulated/0/Infinity FE) and start Step 1",
        valueBadge = "Steps 1–7",
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetWizard,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            confirmWizardReset()
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// About, Device Health & Activity Log Menus
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun AboutAppVersionMenu(
    uiState: InfinityUiState,
    focusScope: DetailFocusScope,
    accent: Color
) {
    InfinityCard(
        accent = accent,
        isHighlighted = true,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InfinityBrandMark(
                width = 62.dp,
                height = 36.dp,
                accent = accent,
                showAmbientHalo = true,
                contentDescriptionText = "Infinity-FE Dual-Screen Emblem"
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                InfinityStylizedWordmark(
                    letterHeight = 16.dp,
                    glowColor = accent
                )
                Text(
                    text = "AYN Thor Dual-Screen Gaming Home",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfinityPillBadge(
                        text = "v${BuildConfig.VERSION_NAME}",
                        accent = InfinityColors.DownloadsAccent,
                        filled = true,
                        monospace = true
                    )
                    InfinityPillBadge(
                        text = "Build ${BuildConfig.VERSION_CODE}",
                        accent = InfinityColors.LocalLibraryAccent,
                        monospace = true
                    )
                    InfinityPillBadge(
                        text = if (BuildConfig.DEBUG) "TEST BUILD" else "RELEASE",
                        accent = InfinityColors.SettingsAccent,
                        monospace = true
                    )
                }
            }
        }
    }

    ConsoleSettingsSectionHeader(
        title = "App & Device Details",
        subtitle = "Live app and device details for this handheld"
    )
    val items = listOf(
        Triple("about_ver_app_id", "App ID", BuildConfig.APPLICATION_ID) to InfinityColors.DownloadsAccent,
        Triple("about_ver_android", "Android Version", "Android ${Build.VERSION.RELEASE}") to InfinityColors.SettingsAccent,
        Triple("about_ver_device", "Device Model", "${Build.MANUFACTURER} ${Build.MODEL}".trim()) to InfinityColors.LocalLibraryAccent,
        Triple(
            "about_ver_display",
            "Screen Mode",
            if (uiState.isDualScreenActive) "Dual-Screen Active (6.0\" + 3.92\")" else "Single-Screen Mode"
        ) to InfinityColors.RommAccent
    )
    items.forEachIndexed { idx, (spec, rowAccent) ->
        val (key, label, value) = spec
        val focused = focusScope.item(
            key = key,
            order = (idx + 1) * 10,
            meta = FocusedSettingsItemMeta(
                key = key,
                title = label,
                description = "Infinity-FE v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) app details.",
                currentValue = value,
                kind = SettingsControlKind.INFO
            )
        ) {}
        AboutStatRow(label = label, value = value, accent = rowAccent, isFocused = focused)
    }
}

@Composable
internal fun AboutLibraryStatsMenu(
    uiState: InfinityUiState,
    focusScope: DetailFocusScope,
    accent: Color
) {
    val populatedConsoles = remember(uiState.platforms) { uiState.platforms.count { it.gameCount > 0 } }
    val favoriteCount = remember(uiState.allGames) { uiState.allGames.count { it.isFavorite } }
    val withArtwork = remember(uiState.allGames) {
        uiState.allGames.count { !it.coverArtPath.isNullOrBlank() || !it.heroArtPath.isNullOrBlank() }
    }
    val artworkPct = if (uiState.allGamesCount > 0) (withArtwork * 100 / uiState.allGamesCount) else 0
    val totalPlaySeconds = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }

    ConsoleSettingsSectionHeader(
        title = "Library & Playtime Totals",
        subtitle = "Live totals from your saved game library"
    )
    val stats = listOf(
        Triple("about_stat_roms", "Total Games Found", "${uiState.allGamesCount}") to InfinityColors.LocalLibraryAccent,
        Triple("about_stat_consoles", "Active Consoles", "$populatedConsoles / ${uiState.platforms.size}") to InfinityColors.DownloadsAccent,
        Triple("about_stat_playtime", "Total Playtime", formatPlaytime(totalPlaySeconds)) to InfinityColors.RaAccent,
        Triple("about_stat_favs", "Favorites", "$favoriteCount games") to InfinityColors.Danger,
        Triple("about_stat_art", "Artwork Coverage", "$artworkPct% ($withArtwork/${uiState.allGamesCount})") to InfinityColors.SettingsAccent,
        Triple("about_stat_collections", "Custom Lists", "${uiState.collections.size}") to InfinityColors.RommAccent,
        Triple("about_stat_android", "Android Apps & Folders", "${uiState.androidApps.size} apps • ${uiState.appFolders.size} folders") to accent
    )
    stats.forEachIndexed { idx, (spec, rowAccent) ->
        val (key, label, value) = spec
        val focused = focusScope.item(
            key = key,
            order = (idx + 1) * 10,
            meta = FocusedSettingsItemMeta(
                key = key,
                title = label,
                description = "Live count from your saved Infinity-FE game library.",
                currentValue = value,
                kind = SettingsControlKind.INFO
            )
        ) {}
        AboutStatRow(label = label, value = value, accent = rowAccent, isFocused = focused)
    }
}

@Composable
internal fun AboutDeviceTelemetryMenu(
    uiState: InfinityUiState,
    focusScope: DetailFocusScope,
    accent: Color
) {
    val t = uiState.telemetry
    ConsoleSettingsSectionHeader(
        title = "Live Device Health & Screens",
        subtitle = "Live battery, Wi-Fi, and screen details"
    )
    val rows = buildList {
        add(
            Triple(
                "about_dev_battery",
                "Battery Status",
                "${t.batteryPercent}%${if (t.isCharging) " • Charging" else ""}"
            ) to (if (t.batteryPercent <= 15) InfinityColors.Danger else InfinityColors.SettingsAccent)
        )
        add(
            Triple(
                "about_dev_wifi",
                "Network",
                if (t.isWifiConnected) "Wi-Fi Connected" else "Offline"
            ) to (if (t.isWifiConnected) InfinityColors.DownloadsAccent else InfinityColors.TextMuted)
        )
        add(
            Triple(
                "about_dev_displays",
                "Connected Screens",
                "${uiState.topology.allDisplays.size} active"
            ) to InfinityColors.LocalLibraryAccent
        )
        add(
            Triple(
                "about_dev_abi",
                "Android Version",
                "Android ${Build.VERSION.RELEASE}"
            ) to InfinityColors.RaAccent
        )
        uiState.topology.allDisplays.forEach { display ->
            val role = classifyThorDisplay(display)
            add(
                Triple(
                    "about_dev_disp_${display.id}",
                    "Screen #${display.id} (${role.name})",
                    "${display.widthPx}×${display.heightPx} • ${display.refreshRateHz.toInt()}Hz"
                ) to accent
            )
        }
    }
    rows.forEachIndexed { idx, (spec, rowAccent) ->
        val (key, label, value) = spec
        val focused = focusScope.item(
            key = key,
            order = (idx + 1) * 10,
            meta = FocusedSettingsItemMeta(
                key = key,
                title = label,
                description = "Live device and screen info read directly from Android.",
                currentValue = value,
                kind = SettingsControlKind.INFO
            )
        ) {}
        AboutStatRow(label = label, value = value, accent = rowAccent, isFocused = focused)
    }
}

@Composable
internal fun AboutCrashLogsMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val crashAndErrorLogs = remember(uiState.diagnosticLogs) {
        uiState.diagnosticLogs.filter {
            it.category == LogCategory.CRASH || it.level == LogLevel.ERROR || it.level == LogLevel.WARN
        }
    }
    val crashCount = remember(crashAndErrorLogs) {
        crashAndErrorLogs.count { it.category == LogCategory.CRASH || it.level == LogLevel.ERROR }
    }

    ConsoleSettingsSectionHeader(
        title = "Issue & Crash Reports",
        subtitle = if (crashCount == 0) "No serious crashes recorded so far" else "$crashCount errors or crashes recorded"
    )

    val fExport = focusScope.item(
        "about_crash_export", 10,
        meta = FocusedSettingsItemMeta(
            key = "about_crash_export",
            title = "Save Safe Help Report",
            description = "Saves recent crashes, warnings, and launch notes with all passwords and personal keys removed.",
            currentValue = "${crashAndErrorLogs.size} issue notes",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Save"
        )
    ) { actions.onExportDiagnosticsLog() }
    ConsoleActionRow(
        title = "Save Safe Crash Report",
        subtitle = "Saves crash and error history safely with passwords removed",
        valueBadge = "$crashCount Crashes",
        icon = Icons.Rounded.BugReport,
        isFocused = fExport,
        actionBadgeLabel = "${glyphs.confirm} Save",
        onClick = {
            actions.onTouchInput()
            actions.onExportDiagnosticsLog()
        }
    )

    val confirmClearLogs = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Clear Activity & Crash Notes",
                message = "Remove all ${uiState.diagnosticLogs.size} saved crash, warning, and activity notes?",
                confirmLabel = "Clear Logs",
                isDestructive = true,
                onConfirm = actions.onClearDiagnosticLogs
            )
        )
    }
    val fClear = focusScope.item(
        "about_crash_clear", 20,
        meta = FocusedSettingsItemMeta(
            key = "about_crash_clear",
            title = "Clear Activity & Crash Notes",
            description = "Clears saved crash and activity notes.",
            currentValue = "${uiState.diagnosticLogs.size} total",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Clear"
        )
    ) { confirmClearLogs() }
    ConsoleActionRow(
        title = "Clear Saved Notes",
        subtitle = "Remove saved crash, warning, and activity notes (${uiState.diagnosticLogs.size} total)",
        icon = Icons.Rounded.Delete,
        isFocused = fClear,
        isDestructive = true,
        actionBadgeLabel = "${glyphs.confirm} Clear",
        onClick = {
            actions.onTouchInput()
            confirmClearLogs()
        }
    )

    if (crashAndErrorLogs.isEmpty()) {
        InfinityCard(
            accent = InfinityColors.SettingsAccent,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Everything looks healthy — zero crashes or warnings recorded.",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.SettingsAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    } else {
        crashAndErrorLogs.take(25).forEach { entry ->
            val ts = runCatching {
                crashTimeFmt.format(Instant.ofEpochMilli(entry.timestampMs).atZone(ZoneId.systemDefault()))
            }.getOrDefault("--:--")
            val badgeAccent = if (entry.level == LogLevel.ERROR || entry.category == LogCategory.CRASH) {
                InfinityColors.Danger
            } else {
                InfinityColors.Warning
            }
            InfinityCard(
                accent = badgeAccent,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfinityPillBadge(
                            text = "${entry.category.name} • ${entry.level.name}",
                            accent = badgeAccent,
                            filled = true,
                            compact = true
                        )
                        Text(
                            text = ts,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = InfinityMonoFont,
                            color = InfinityColors.TextMuted
                        )
                    }
                    Text(
                        text = entry.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = InfinityColors.TextPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun AboutStorageHealthMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val romPath = formatReadableStoragePath(
        uiState.settings.romRootPath,
        uiState.settings.romRootTreeUri,
        fallback = "Not Configured"
    )
    val mediaPath = formatReadableStoragePath(
        uiState.settings.mediaRootPath,
        uiState.settings.mediaRootTreeUri,
        fallback = "App Storage"
    )

    ConsoleSettingsSectionHeader(
        title = "Storage, Library & Vault Health",
        subtitle = "Storage status, locked password vault, and quick backup buttons"
    )
    AboutStatRow(label = "Main Games Folder", value = romPath, accent = InfinityColors.LocalLibraryAccent)
    AboutStatRow(label = "Artwork Folder", value = mediaPath, accent = InfinityColors.DownloadsAccent)
    AboutStatRow(
        label = "Full Folder Access",
        value = if (uiState.systemPermissions.allFilesAccess) "Granted" else "Not Granted",
        accent = if (uiState.systemPermissions.allFilesAccess) InfinityColors.SettingsAccent else InfinityColors.Warning
    )
    AboutStatRow(
        label = "Library Storage",
        value = "Healthy (Version ${InfinityDatabase.CURRENT_SCHEMA_VERSION})",
        accent = InfinityColors.SettingsAccent
    )
    AboutStatRow(
        label = "Password & Key Vault",
        value = "Locked Safely on Device",
        accent = InfinityColors.RaAccent
    )

    val fBackupExport = focusScope.item(
        "about_health_export_backup", 10,
        meta = FocusedSettingsItemMeta(
            key = "about_health_export_backup",
            title = "Save Settings Backup",
            description = "Saves settings, game lists, and custom picks to a backup file (passwords left out).",
            currentValue = "Backup File",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Save"
        )
    ) { actions.onExportBackup() }
    ConsoleActionRow(
        title = "Save Settings Backup",
        subtitle = "Save settings, game lists & custom picks to a backup file",
        icon = Icons.Rounded.Upload,
        isFocused = fBackupExport,
        actionBadgeLabel = "${glyphs.confirm} Save",
        onClick = {
            actions.onTouchInput()
            actions.onExportBackup()
        }
    )

    val fDiagExport = focusScope.item(
        "about_health_export_diag", 20,
        meta = FocusedSettingsItemMeta(
            key = "about_health_export_diag",
            title = "Save Safe Help Report",
            description = "Saves a password-free help report when troubleshooting.",
            currentValue = "${uiState.diagnosticLogs.size} notes",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Save"
        )
    ) { actions.onExportDiagnosticsLog() }
    ConsoleActionRow(
        title = "Save Safe Help Report",
        subtitle = "Share password-free launch, scan, and crash notes (${uiState.diagnosticLogs.size} notes)",
        icon = Icons.Rounded.Description,
        isFocused = fDiagExport,
        actionBadgeLabel = "${glyphs.confirm} Save",
        onClick = {
            actions.onTouchInput()
            actions.onExportDiagnosticsLog()
        }
    )
}

@Composable
private fun AboutStatRow(
    label: String,
    value: String,
    accent: Color,
    isFocused: Boolean = false
) {
    InfinityCard(
        accent = accent,
        isSelected = isFocused,
        isHighlighted = isFocused,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFocused) InfinityColors.TextPrimary else InfinityColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.46f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontFamily = InfinityMonoFont,
                fontWeight = FontWeight.Bold,
                color = if (isFocused) accent else InfinityColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
