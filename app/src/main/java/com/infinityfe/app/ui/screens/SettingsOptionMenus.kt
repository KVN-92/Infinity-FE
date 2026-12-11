package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import com.infinityfe.app.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityStylizedWordmark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.buttonGlyphDisplayName
import com.infinityfe.app.ui.input.buttonGlyphGenerationMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalSecondaryAccentColor
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun SettingsOptionMenuPane(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    modalOverlayActive: Boolean,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.resolvedGlyphGeneration)
    val registry = remember(subcategory) { SettingsDetailFocusRegistry() }
    val focusScope = remember(
        registry,
        isControllerMode,
        coord.settingsDetailFocused,
        coord.focusedSettingsItemIndex,
        isActivePane,
        modalOverlayActive
    ) {
        DetailFocusScope(
            registry = registry,
            isControllerMode = isControllerMode,
            settingsDetailFocused = isActivePane && coord.settingsDetailFocused && !modalOverlayActive,
            focusedItemIndex = coord.focusedSettingsItemIndex
        )
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(subcategory) {
        scrollState.scrollTo(0)
    }

    ConsoleScrollIndicatorsBox(
        scrollState = scrollState,
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    horizontal = UiTokens.SettingsListHorizontalPadding,
                    vertical = UiTokens.SettingsListVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SettingsItemSpacing)
        ) {
            when (subcategory) {
                SettingsSubcategory.STORAGE_AND_FOLDERS -> StorageAndFoldersMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.MEDIA_STORAGE -> MediaStorageMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.LIBRARY_SCANNING -> LibraryScanningMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )

                SettingsSubcategory.LIBRARY_VISIBILITY -> LibraryVisibilityMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.ARTWORK_AND_SCRAPING -> ArtworkAndScrapingMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )

                SettingsSubcategory.BACKUP_AND_RESTORE -> BackupAndRestoreMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.DISPLAY_MODE -> DisplayModeMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.SCREEN_SWAP -> ScreenSwapMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.IN_GAME_COMPANION -> InGameCompanionMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.OLED_PROTECTION -> OledProtectionMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.ROMM_SYNC_OPTIONS -> RommSyncOptionsMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.EMULATOR_AUTO_SETUP -> EmulatorAutoSetupMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.SYSTEM_PERMISSIONS -> SystemPermissionsMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )

                SettingsSubcategory.SYSTEM_LAUNCHER -> SystemLauncherMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.CONTROLLER_MAPPING -> ControllerMappingMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.INPUT_AND_HAPTICS -> InputAndHapticsMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                SettingsSubcategory.ANALOG_SENSITIVITY -> AnalogSensitivityMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope
                )

                SettingsSubcategory.APPEARANCE_AND_THEME -> AppearanceAndThemeMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.DYNAMIC_BACKDROP_GLOW -> DynamicBackdropGlowMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )

                SettingsSubcategory.SETUP_WIZARD_RESET -> SetupWizardResetMenu(
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.ABOUT_APP_VERSION -> AboutAppVersionMenu(
                    uiState = uiState,
                    focusScope = focusScope,
                    accent = accent
                )

                SettingsSubcategory.ABOUT_LIBRARY_STATS -> AboutLibraryStatsMenu(
                    uiState = uiState,
                    focusScope = focusScope,
                    accent = accent
                )

                SettingsSubcategory.ABOUT_DEVICE_TELEMETRY -> AboutDeviceTelemetryMenu(
                    uiState = uiState,
                    focusScope = focusScope,
                    accent = accent
                )

                SettingsSubcategory.ABOUT_CRASH_LOGS -> AboutCrashLogsMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.ABOUT_STORAGE_HEALTH -> AboutStorageHealthMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )

                else -> Unit
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    BindSettingsFocusEffects(
        paneKey = subcategory,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun StorageAndFoldersMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val hasAllFiles = uiState.systemPermissions.allFilesAccess
    val romRootDisplay = remember(uiState.settings.romRootPath, uiState.settings.romRootTreeUri) {
        formatReadableStoragePath(uiState.settings.romRootPath, uiState.settings.romRootTreeUri, "Not configured")
    }
    val mediaRootDisplay = remember(uiState.settings.mediaRootPath, uiState.settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            uiState.settings.mediaRootPath,
            uiState.settings.mediaRootTreeUri,
            "App-private storage (default)"
        )
    }
    val hasCustomMedia = uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null

    ConsoleSettingsSectionHeader(
        title = "Storage & Folders",
        subtitle = "Main Games Folder: $romRootDisplay"
    )
    if (!hasAllFiles) {
        val fGrant = focusScope.item(
            "lib_all_files", 10,
            meta = FocusedSettingsItemMeta(
                key = "lib_all_files",
                title = "Full Folder Access",
                description = "Recommended for fast game scanning, reading saved artwork from other game apps, and opening your folders directly.",
                currentValue = "Not Allowed",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Allow"
            )
        ) { actions.onRequestAllFilesAccess() }
        ConsoleActionRow(
            title = "Full Folder Access (Faster Scanning)",
            subtitle = "Recommended for fast scanning and reading local game art",
            valueBadge = "Allow Access",
            icon = Icons.Rounded.Lock,
            isFocused = fGrant,
            actionBadgeLabel = "${glyphs.confirm} Allow",
            onClick = {
                actions.onTouchInput()
                actions.onRequestAllFilesAccess()
            }
        )
    }

    val fPickRom = focusScope.item(
        "lib_rom_root", 20,
        meta = FocusedSettingsItemMeta(
            key = "lib_rom_root",
            title = "Main Games Folder",
            description = "Pick your main games folder (containing console folders like snes, gba, or ps2) using your device's folder picker.",
            currentValue = romRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse"
        )
    ) { actions.onPickRomRootTree() }
    ConsoleActionRow(
        title = "Main Games Folder",
        subtitle = romRootDisplay,
        valueBadge = if (uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null) "Set" else "Not Set",
        icon = Icons.Rounded.FolderOpen,
        isFocused = fPickRom,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        onClick = {
            actions.onTouchInput()
            actions.onPickRomRootTree()
        },
        modifier = Modifier.testTag("pick_rom_folder_button")
    )

    val confirmClearMedia = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset Artwork Folder",
                message = "Switch box art and banner storage back to Infinity's built-in folder? Your existing pictures won't be deleted.",
                confirmLabel = "Reset Folder",
                isDestructive = false,
                onConfirm = actions.onClearMediaRoot
            )
        )
    }

    val fPickMedia = focusScope.item(
        "lib_media_root", 30,
        meta = FocusedSettingsItemMeta(
            key = "lib_media_root",
            title = "Game Artwork Folder",
            description = "Choose where box art and wide banners are saved, or pick an existing artwork folder from another app.",
            currentValue = mediaRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse",
            secondaryLabel = if (hasCustomMedia) "Reset Default" else null
        ),
        onSecondary = if (hasCustomMedia) confirmClearMedia else null
    ) { actions.onPickMediaRootTree() }
    ConsoleActionRow(
        title = "Game Artwork Folder",
        subtitle = mediaRootDisplay,
        valueBadge = if (hasCustomMedia) "Custom" else "Default",
        icon = Icons.Rounded.PhotoLibrary,
        isFocused = fPickMedia,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        secondaryBadgeLabel = if (hasCustomMedia) "${glyphs.favorite} Reset" else null,
        onClick = {
            actions.onTouchInput()
            actions.onPickMediaRootTree()
        },
        modifier = Modifier.testTag("pick_media_folder_button")
    )

    if (hasCustomMedia) {
        val fClearMedia = focusScope.item(
            "lib_media_clear", 35,
            meta = FocusedSettingsItemMeta(
                key = "lib_media_clear",
                title = "Reset Artwork Folder to Default",
                description = "Switches downloaded artwork storage back to Infinity's built-in folder.",
                currentValue = mediaRootDisplay,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reset"
            )
        ) { confirmClearMedia() }
        ConsoleActionRow(
            title = "Reset Artwork Folder to Default",
            subtitle = "Use Infinity's built-in artwork folder instead of a custom one",
            icon = Icons.Rounded.Clear,
            isFocused = fClearMedia,
            actionBadgeLabel = "${glyphs.confirm} Reset",
            onClick = {
                actions.onTouchInput()
                confirmClearMedia()
            }
        )
    }

    ConsoleSettingsSectionHeader(
        title = "Console Subfolder Layout",
        subtitle = "Automatically match standard console folders inside your Main Games Folder"
    )
    val fSortedFolders = focusScope.item(
        "lib_sorted_consoles", 40,
        meta = FocusedSettingsItemMeta(
            key = "lib_sorted_consoles",
            title = "Match Standard Console Subfolders",
            description = "Finds standard console folders like snes, gba, nds, and ps2 inside your Main Games Folder automatically.",
            currentValue = if (uiState.settings.useSortedConsolesFolder) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetUseSortedConsolesFolder(!uiState.settings.useSortedConsolesFolder) }
    ConsoleToggleRow(
        title = "Match Standard Console Subfolders",
        subtitle = "Automatically recognizes standard console folders (snes, gba, ps2, and more)",
        checked = uiState.settings.useSortedConsolesFolder,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetUseSortedConsolesFolder(it)
        },
        isFocused = fSortedFolders,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
private fun LibraryScanningMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    ConsoleSettingsSectionHeader(
        title = "Library Scanning & Visibility",
        subtitle = "${uiState.allGamesCount} games found across ${uiState.platforms.count { it.gameCount > 0 }} consoles"
    )
    if (uiState.scanProgress.isScanning || !uiState.scanProgress.lastMessage.isNullOrBlank()) {
        InfinityCard(
            isHighlighted = uiState.scanProgress.isScanning,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.scanProgress.isScanning) {
                    val sp = uiState.scanProgress
                    val frac = if (sp.totalPlatforms > 0) (sp.scannedPlatforms.toFloat() / sp.totalPlatforms.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "${sp.scannedPlatforms}/${sp.totalPlatforms.coerceAtLeast(1)} consoles • ${sp.scannedFiles} files (${sp.skippedUnchangedGames} unchanged): ${sp.currentPlatform}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                } else {
                    Text(
                        text = uiState.scanProgress.lastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.Success
                    )
                }
            }
        }
    }

    val fQuick = if (!uiState.scanProgress.isScanning) {
        focusScope.item(
            "lib_scan_incremental", 10,
            meta = FocusedSettingsItemMeta(
                key = "lib_scan_incremental",
                title = "Quick Scan",
                description = "Fast check that only looks for newly added or changed games.",
                currentValue = "${uiState.allGamesCount} games",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Quick Scan"
            )
        ) { actions.onTriggerScan() }
    } else false
    ConsoleActionRow(
        title = if (uiState.scanProgress.isScanning) "Scanning Games..." else "Quick Scan",
        subtitle = "Fast check that skips games you already scanned",
        icon = Icons.Rounded.Refresh,
        isFocused = fQuick,
        enabled = !uiState.scanProgress.isScanning,
        actionBadgeLabel = "${glyphs.confirm} Scan",
        onClick = {
            actions.onTouchInput()
            actions.onTriggerScan()
        }
    )

    if (uiState.scanProgress.isScanning) {
        val fCancel = focusScope.item(
            "scan_cancel", 20,
            meta = FocusedSettingsItemMeta(
                key = "scan_cancel",
                title = "Stop Active Scan",
                description = "Stops the current game folder scan safely.",
                currentValue = "Scanning",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Stop"
            )
        ) { actions.onCancelScan() }
        ConsoleActionRow(
            title = "Stop Active Scan",
            subtitle = "Stop looking for games right now",
            icon = Icons.Rounded.Close,
            isFocused = fCancel,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Stop",
            onClick = {
                actions.onTouchInput()
                actions.onCancelScan()
            }
        )
    } else {
        val fFull = focusScope.item(
            "lib_scan_full", 20,
            meta = FocusedSettingsItemMeta(
                key = "lib_scan_full",
                title = "Full Rescan",
                description = "Checks every game folder, saved game list, and local artwork file from scratch.",
                currentValue = "All Consoles",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Full Rescan"
            )
        ) { actions.onTriggerFullRescan() }
        ConsoleActionRow(
            title = "Full Rescan",
            subtitle = "Recheck every game and reload all local artwork",
            icon = Icons.Rounded.Refresh,
            isFocused = fFull,
            actionBadgeLabel = "${glyphs.confirm} Rescan",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerFullRescan()
            }
        )
    }

    val fHidden = focusScope.item(
        "lib_show_hidden", 30,
        meta = FocusedSettingsItemMeta(
            key = "lib_show_hidden",
            title = "Show Hidden Games",
            description = "Shows games you previously hid from your library lists.",
            currentValue = if (uiState.settings.showHiddenGames) "Shown" else "Hidden",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetShowHiddenGames(!uiState.settings.showHiddenGames) }
    ConsoleToggleRow(
        title = "Show Hidden Games",
        subtitle = "Show games you hid from your main game lists",
        checked = uiState.settings.showHiddenGames,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetShowHiddenGames(it)
        },
        isFocused = fHidden,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
private fun ArtworkAndScrapingMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    ConsoleSettingsSectionHeader(
        title = "Artwork & Covers",
        subtitle = "Use artwork you already have or download missing covers"
    )
    val fAutoImport = focusScope.item(
        "lib_auto_import", 10,
        meta = FocusedSettingsItemMeta(
            key = "lib_auto_import",
            title = "Auto-Import Saved Artwork & Game Info",
            description = "Automatically loads box art and descriptions already saved in your game folders during a scan.",
            currentValue = if (uiState.settings.autoImportLocalMedia) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
    ConsoleToggleRow(
        title = "Auto-import saved artwork & game info",
        subtitle = "Loads existing box art and descriptions automatically during scans",
        checked = uiState.settings.autoImportLocalMedia,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoImportLocalMedia(it)
        },
        isFocused = fAutoImport,
        confirmGlyph = glyphs.confirm
    )

    if (uiState.scrapeProgress.isScraping || !uiState.scrapeProgress.lastMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (uiState.scrapeProgress.isScraping) {
                    val total = uiState.scrapeProgress.total.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { uiState.scrapeProgress.completed.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Getting artwork ${uiState.scrapeProgress.completed}/${uiState.scrapeProgress.total}: ${uiState.scrapeProgress.currentTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                } else {
                    Text(
                        text = uiState.scrapeProgress.lastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = InfinityColors.Success
                    )
                }
            }
        }
    }

    val fScrapeMissing = if (!uiState.scrapeProgress.isScraping) {
        focusScope.item(
            "lib_scrape_missing", 20,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_missing",
                title = "Download Missing Covers",
                description = "Downloads box art in the background for games that don't have any yet.",
                currentValue = "${uiState.allGamesCount} games",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Download"
            )
        ) { actions.onTriggerBatchScrape(true) }
    } else false
    ConsoleActionRow(
        title = "Download Missing Covers",
        subtitle = "Find box art for games that don't have a cover yet",
        icon = Icons.Rounded.PhotoLibrary,
        isFocused = fScrapeMissing,
        enabled = !uiState.scrapeProgress.isScraping,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            actions.onTriggerBatchScrape(true)
        }
    )

    if (uiState.scrapeProgress.isScraping) {
        val fCancelScrape = focusScope.item(
            "lib_scrape_cancel", 30,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_cancel",
                title = "Stop Artwork Download",
                description = "Stops downloading covers in the background.",
                currentValue = "Running",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Stop"
            )
        ) { actions.onCancelBatchScrape() }
        ConsoleActionRow(
            title = "Stop Artwork Download",
            subtitle = "Stop downloading covers right now",
            icon = Icons.Rounded.Close,
            isFocused = fCancelScrape,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Stop",
            onClick = {
                actions.onTouchInput()
                actions.onCancelBatchScrape()
            }
        )
    } else {
        val fScrapeAll = focusScope.item(
            "lib_scrape_all", 30,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_all",
                title = "Refresh All Artwork",
                description = "Downloads fresh covers and game info for every game in your library.",
                currentValue = "Full Refresh",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Refresh"
            )
        ) { actions.onTriggerBatchScrape(false) }
        ConsoleActionRow(
            title = "Refresh All Artwork",
            subtitle = "Re-download covers across your whole library",
            icon = Icons.Rounded.Refresh,
            isFocused = fScrapeAll,
            actionBadgeLabel = "${glyphs.confirm} Refresh",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerBatchScrape(false)
            }
        )
    }
}

@Composable
private fun BackupAndRestoreMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val platformOverrideCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.customFolderPath != null || it.platform.defaultEmulatorId != null }
    }
    ConsoleSettingsSectionHeader(
        title = "Backup & Restore",
        subtitle = "Saves $platformOverrideCount custom setups, ${uiState.customEmulators.size} custom players & ${uiState.collections.size} lists (passwords not included)"
    )

    val fExport = focusScope.item(
        "sys_backup_export", 10,
        meta = FocusedSettingsItemMeta(
            key = "sys_backup_export",
            title = "Save Backup File",
            description = "Saves your settings, game lists, favorites, play time, and shortcut spots into a portable file (never includes passwords).",
            currentValue = "${uiState.collections.size} lists",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Save"
        )
    ) { actions.onExportBackup() }
    ConsoleActionRow(
        title = "Save Backup File",
        subtitle = "Save a backup copy of your setup using the file picker",
        icon = Icons.Rounded.Upload,
        isFocused = fExport,
        actionBadgeLabel = "${glyphs.confirm} Save",
        onClick = {
            actions.onTouchInput()
            actions.onExportBackup()
        }
    )

    val confirmImport = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Restore Backup File",
                message = "Pick a saved backup file to bring back your settings, app shortcuts, game lists, and custom folders?",
                confirmLabel = "Choose File",
                isDestructive = false,
                onConfirm = actions.onImportBackup
            )
        )
    }
    val fImport = focusScope.item(
        "sys_backup_import", 20,
        meta = FocusedSettingsItemMeta(
            key = "sys_backup_import",
            title = "Restore Backup File",
            description = "Brings back your saved settings and matches your games automatically.",
            currentValue = "Pick File",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Restore"
        )
    ) { confirmImport() }
    ConsoleActionRow(
        title = "Restore Backup File",
        subtitle = "Bring back your setup from a saved Infinity backup file",
        icon = Icons.Rounded.Download,
        isFocused = fImport,
        actionBadgeLabel = "${glyphs.confirm} Restore",
        onClick = {
            actions.onTouchInput()
            confirmImport()
        }
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = UiTokens.SettingsItemHorizontalPadding,
                vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = "Your logins and passwords stay locked safely on this device and are never put into backup files or help reports.",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary
            )
        }
    }
}

@Composable
private fun DisplayModeMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Screen Mode & Layout",
        subtitle = "Turning a phone upright automatically switches to the stacked two-screen test layout"
    )
    val isDualScreenMode = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val currentModeLabel = if (isDualScreenMode) "Dual-Screen" else "Single-Screen"
    val modeSubtitle = if (isDualScreenMode) {
        "Dual-Screen ON • Uses both screens on AYN Thor (turn OFF for Single-Screen)"
    } else {
        "Single-Screen ON • Shows everything together on one screen"
    }
    val toggleScreenMode = {
        val nextMode = if (uiState.settings.screenMode == ScreenMode.AUTO_DUAL) {
            ScreenMode.FORCE_SINGLE
        } else {
            ScreenMode.AUTO_DUAL
        }
        actions.onSetScreenMode(nextMode)
    }
    val fMode = focusScope.item(
        "disp_screen_mode", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_screen_mode",
            title = "Dual-Screen Mode",
            description = modeSubtitle,
            currentValue = currentModeLabel,
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        ),
        onStep = { _ -> toggleScreenMode() }
    ) { toggleScreenMode() }
    ConsoleToggleRow(
        title = "Dual-Screen Mode",
        subtitle = modeSubtitle,
        checked = isDualScreenMode,
        onCheckedChange = { enabled ->
            actions.onTouchInput()
            actions.onSetScreenMode(if (enabled) ScreenMode.AUTO_DUAL else ScreenMode.FORCE_SINGLE)
        },
        isFocused = fMode,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_display_mode_toggle")
    )

    val fSwap = focusScope.item(
        "disp_swap_screens", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_swap_screens",
            title = "Swap Top & Bottom Screens",
            description = "Switches which screen shows the main game wall and which screen shows the companion bar.",
            currentValue = if (uiState.settings.isScreenSwapped) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onToggleScreenSwap() }
    ConsoleToggleRow(
        title = "Swap Top & Bottom Screens",
        subtitle = "Trade places between the Top and Bottom screens",
        checked = uiState.settings.isScreenSwapped,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onToggleScreenSwap()
        },
        isFocused = fSwap,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
private fun InGameCompanionMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "While-Playing Bottom Screen",
        subtitle = "Control play time stats, dual-screen game handoff, and dark battery-saving mode"
    )
    val fCompEnabled = focusScope.item(
        "disp_companion_enabled", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_enabled",
            title = "Show Companion While Playing",
            description = "Shows your game cover, play timer, battery and heat info, and personal game notes on the bottom screen while playing.",
            currentValue = if (uiState.settings.companionEnabled) "Enabled" else "Disabled",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetCompanionEnabled(!uiState.settings.companionEnabled) }
    ConsoleToggleRow(
        title = "Show Companion While Playing",
        subtitle = "Shows cover art, play timer, device health, and notes while you play",
        checked = uiState.settings.companionEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionEnabled(it)
        },
        isFocused = fCompEnabled,
        confirmGlyph = glyphs.confirm
    )

    val fAutoYield = focusScope.item(
        "disp_auto_yield", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_auto_yield",
            title = "Step Aside for Two-Screen Consoles",
            description = "Automatically hides the bottom companion when playing DS, 3DS, or Wii U games so the game can use both screens.",
            currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "Enabled" else "Disabled",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
    ConsoleToggleRow(
        title = "Step aside for two-screen consoles",
        subtitle = "Gives the bottom screen to DS, 3DS, and Wii U games automatically",
        checked = uiState.settings.autoYieldDualScreenEmulators,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoYieldDualScreenEmulators(it)
        },
        isFocused = fAutoYield,
        confirmGlyph = glyphs.confirm
    )

    val fDimOled = focusScope.item(
        "disp_companion_blackout", 30,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_blackout",
            title = "Start Bottom Screen Pure Black",
            description = "Turns the bottom screen pure black when a game starts to save battery; double-tap or press Start to wake it up.",
            currentValue = if (uiState.settings.companionDimOled) "Blackout" else "Active",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetCompanionDimOled(!uiState.settings.companionDimOled) }
    ConsoleToggleRow(
        title = "Start Bottom Screen Pure Black",
        subtitle = "Starts the bottom screen black to save battery; double-tap to wake",
        checked = uiState.settings.companionDimOled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionDimOled(it)
        },
        isFocused = fDimOled,
        confirmGlyph = glyphs.confirm
    )
}

@Composable
private fun EmulatorAutoSetupMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    val scan = uiState.emulatorScanResult
    val scanSummary = "${scan.detectedCoreCount} built-in players • ${scan.detectedStandaloneCount} player apps"
    val manualOverrideCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.defaultEmulatorId != null }
    }

    ConsoleSettingsSectionHeader(
        title = "Auto-Pick Game Players",
        subtitle = "$scanSummary • Built-in players matched first, standalone apps next"
    )

    val fAuto = focusScope.item(
        "emu_auto_detect", 10,
        meta = FocusedSettingsItemMeta(
            key = "emu_auto_detect",
            title = "Auto-Pick Game Players",
            description = "Checks your device for installed built-in game players and matches them to your consoles. Any console left over is matched to standalone player apps.",
            currentValue = "${scan.detectedCoreCount} built-in • ${scan.detectedStandaloneCount} apps",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (uiState.isScanningEmulators) "Scanning" else "Auto-Pick"
        )
    ) {
        if (!uiState.isScanningEmulators) {
            actions.onAutoDetectEmulators()
        }
    }
    ConsoleActionRow(
        title = if (uiState.isScanningEmulators) "Finding Game Players..." else "Auto-Pick Game Players",
        subtitle = if (uiState.isScanningEmulators) {
            "Looking for installed game players on your device..."
        } else {
            "$scanSummary • Matches built-in players first, standalone apps next"
        },
        valueBadge = if (uiState.isScanningEmulators) "Scanning" else "Auto-Pick",
        icon = Icons.Rounded.AutoAwesome,
        isFocused = fAuto,
        enabled = !uiState.isScanningEmulators,
        accent = accent,
        actionBadgeLabel = "${glyphs.confirm} Auto-Pick",
        onClick = {
            actions.onTouchInput()
            if (!uiState.isScanningEmulators) {
                actions.onAutoDetectEmulators()
            }
        },
        modifier = Modifier.testTag("settings_auto_detect_emulators_btn")
    )

    ConsoleSettingsSectionHeader(
        title = "Two-Screen Handoff & Reset",
        subtitle = "Control bottom-screen handoff for two-screen consoles or clear manual picks"
    )
    val fYield = focusScope.item(
        "emu_auto_yield", 20,
        meta = FocusedSettingsItemMeta(
            key = "emu_auto_yield",
            title = "Step Aside for Two-Screen Games",
            description = "Automatically hands the bottom screen over when launching DS, 3DS, or Wii U games so both screens belong to your game.",
            currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
    ConsoleToggleRow(
        title = "Step Aside for Two-Screen Games",
        subtitle = "Automatically hands the bottom screen to DS, 3DS, and Wii U games",
        checked = uiState.settings.autoYieldDualScreenEmulators,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoYieldDualScreenEmulators(it)
        },
        isFocused = fYield,
        confirmGlyph = glyphs.confirm
    )

    val fConfirmSwitch = focusScope.item(
        "emu_confirm_game_switch", 25,
        meta = FocusedSettingsItemMeta(
            key = "emu_confirm_game_switch",
            title = "Ask Before Switching Running Games",
            description = "Shows a confirmation popup when launching another game while one is still paused in the background so you don't lose unsaved progress.",
            currentValue = if (uiState.settings.confirmGameSwitch) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetConfirmGameSwitch(!uiState.settings.confirmGameSwitch) }
    ConsoleToggleRow(
        title = "Ask Before Switching Running Games",
        subtitle = "Warn before closing a paused background game so you don't lose unsaved progress",
        checked = uiState.settings.confirmGameSwitch,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetConfirmGameSwitch(it)
        },
        isFocused = fConfirmSwitch,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_confirm_game_switch_toggle")
    )

    val confirmResetOverrides = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset Manual Player Picks",
                message = "Clear all $manualOverrideCount manual console player choices and go back to automatic player matching?",
                confirmLabel = "Reset Picks",
                isDestructive = true,
                onConfirm = actions.onResetAllPlatformEmulatorOverrides
            )
        )
    }
    val fResetOverrides = focusScope.item(
        "emu_reset_overrides", 30,
        meta = FocusedSettingsItemMeta(
            key = "emu_reset_overrides",
            title = "Reset Manual Player Picks",
            description = "Clears every manual player pick you chose for individual consoles so Infinity picks players automatically again.",
            currentValue = "$manualOverrideCount custom picks",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Reset"
        )
    ) {
        if (manualOverrideCount > 0) confirmResetOverrides()
    }
    ConsoleActionRow(
        title = "Reset Manual Player Picks",
        subtitle = if (manualOverrideCount > 0) {
            "$manualOverrideCount consoles currently use a manual player choice"
        } else {
            "All consoles currently use automatic player matching"
        },
        valueBadge = "$manualOverrideCount Custom",
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetOverrides,
        enabled = manualOverrideCount > 0,
        isDestructive = manualOverrideCount > 0,
        actionBadgeLabel = "${glyphs.confirm} Reset",
        onClick = {
            actions.onTouchInput()
            if (manualOverrideCount > 0) confirmResetOverrides()
        }
    )
}

private data class PermissionEntrySpec(
    val key: String,
    val order: Int,
    val title: String,
    val required: Boolean,
    val description: String,
    val isGranted: Boolean,
    val icon: ImageVector,
    val onAction: () -> Unit
)

@Composable
private fun SystemPermissionsMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentRefresh by rememberUpdatedState(actions.onRefreshPermissions)

    LaunchedEffect(Unit) {
        currentRefresh()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val perms = uiState.systemPermissions
    val items = listOf(
        PermissionEntrySpec(
            key = "perm_all_files",
            order = 10,
            title = "Full Folder Access",
            required = true,
            description = "Lets Infinity read your game folders, save files, and system files quickly and directly.",
            isGranted = perms.allFilesAccess,
            icon = Icons.Rounded.FolderOpen,
            onAction = actions.onRequestAllFilesAccess
        ),
        PermissionEntrySpec(
            key = "perm_home_launcher",
            order = 20,
            title = "Main Home Screen",
            required = false,
            description = "Makes Infinity your main home screen so pressing the Home button always brings you back here.",
            isGranted = perms.defaultHomeLauncher,
            icon = Icons.Rounded.Home,
            onAction = actions.onRequestDefaultHomeRole
        ),
        PermissionEntrySpec(
            key = "perm_overlay",
            order = 30,
            title = "Show Over Other Apps",
            required = false,
            description = "Lets quick controls appear on top of your games while you play.",
            isGranted = perms.displayOverOtherApps,
            icon = Icons.Rounded.Layers,
            onAction = actions.onRequestOverlayPermission
        ),
        PermissionEntrySpec(
            key = "perm_usage_stats",
            order = 40,
            title = "Play Time Tracking",
            required = false,
            description = "Helps Infinity measure how long you play each game and notice when a game closes.",
            isGranted = perms.usageStatsAccess,
            icon = Icons.Rounded.QueryStats,
            onAction = actions.onRequestUsageStatsPermission
        ),
        PermissionEntrySpec(
            key = "perm_notifications",
            order = 50,
            title = "Alerts & Progress",
            required = false,
            description = "Shows progress alerts while games or artwork download in the background.",
            isGranted = perms.notifications,
            icon = Icons.Rounded.Notifications,
            onAction = actions.onRequestNotificationPermission
        ),
        PermissionEntrySpec(
            key = "perm_battery",
            order = 60,
            title = "Run Freely in Background",
            required = false,
            description = "Stops Android from pausing your downloads or turning off the bottom screen to save battery.",
            isGranted = perms.unrestrictedBattery,
            icon = Icons.Rounded.BatteryChargingFull,
            onAction = actions.onRequestUnrestrictedBattery
        )
    )

    val requiredItems = items.filter { it.required }
    val optionalItems = items.filterNot { it.required }

    ConsoleSettingsSectionHeader(
        title = "Needed Permission",
        subtitle = "${perms.grantedCount}/${perms.totalCount} allowed • Updates automatically when you come back"
    )
    requiredItems.forEach { entry ->
        val statusLabel = if (entry.isGranted) "Allowed" else "Not Allowed"
        val isFocused = focusScope.item(
            key = entry.key,
            order = entry.order,
            meta = FocusedSettingsItemMeta(
                key = entry.key,
                title = entry.title,
                description = entry.description,
                currentValue = "Needed • $statusLabel",
                kind = SettingsControlKind.ACTION,
                confirmLabel = if (entry.isGranted) "Manage" else "Allow"
            )
        ) { entry.onAction() }
        ConsolePermissionRow(
            entry = entry,
            isFocused = isFocused,
            accent = accent,
            confirmGlyph = glyphs.confirm,
            onClick = {
                actions.onTouchInput()
                entry.onAction()
            }
        )
    }

    ConsoleSettingsSectionHeader(
        title = "Extra Helpful Permissions",
        subtitle = "Improves Home screen setup, play time tracking, floating menus, alerts, and background reliability"
    )
    optionalItems.forEach { entry ->
        val statusLabel = if (entry.isGranted) "Allowed" else "Not Allowed"
        val isFocused = focusScope.item(
            key = entry.key,
            order = entry.order,
            meta = FocusedSettingsItemMeta(
                key = entry.key,
                title = entry.title,
                description = entry.description,
                currentValue = "Optional • $statusLabel",
                kind = SettingsControlKind.ACTION,
                confirmLabel = if (entry.isGranted) "Manage" else "Allow"
            )
        ) { entry.onAction() }
        ConsolePermissionRow(
            entry = entry,
            isFocused = isFocused,
            accent = accent,
            confirmGlyph = glyphs.confirm,
            onClick = {
                actions.onTouchInput()
                entry.onAction()
            }
        )
    }
}

@Composable
private fun ConsolePermissionRow(
    entry: PermissionEntrySpec,
    isFocused: Boolean,
    accent: Color,
    confirmGlyph: String,
    onClick: () -> Unit
) {
    val iconTint = when {
        entry.isGranted -> InfinityColors.Success
        entry.required -> InfinityColors.Warning
        else -> accent
    }
    val statusColor = when {
        entry.isGranted -> InfinityColors.Success
        entry.required -> InfinityColors.Danger
        else -> InfinityColors.Warning
    }
    val statusText = if (entry.isGranted) "Allowed" else "Not Allowed"
    val tagText = if (entry.required) "Needed" else "Optional"
    val tagColor = if (entry.required) InfinityColors.Warning else InfinityColors.TextSecondary

    ConsoleFocusRowShell(
        isFocused = isFocused,
        accent = accent,
        onClick = onClick,
        modifier = Modifier
            .testTag("settings_permission_${entry.key}")
            .semantics {
                role = Role.Button
                selected = isFocused
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = UiTokens.SettingsItemMinHeight)
                .padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (isFocused) accent else iconTint.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (isFocused) accent else iconTint.copy(alpha = 0.45f)
                )
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.title,
                    tint = if (isFocused) highContrastOnAccent(accent) else iconTint,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(15.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (entry.required) {
                            InfinityColors.Warning.copy(alpha = 0.16f)
                        } else {
                            InfinityColors.SurfaceElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            if (entry.required) {
                                InfinityColors.Warning.copy(alpha = 0.55f)
                            } else {
                                InfinityColors.BorderSubtle
                            }
                        )
                    ) {
                        Text(
                            text = tagText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tagColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFocused) InfinityColors.TextPrimary.copy(alpha = 0.85f) else InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    if (entry.isGranted) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (isFocused) {
                ConsoleActionBadge(
                    text = "$confirmGlyph ${if (entry.isGranted) "Manage" else "Allow"}",
                    accent = accent,
                    solid = true
                )
            }
        }
    }
}

@Composable
private fun SystemLauncherMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val accent = LocalAccentColor.current
    val defaultHomeStatus = if (uiState.isDefaultHomeLauncher) "Active Default" else "Not Default"
    ConsoleSettingsSectionHeader(
        title = "Main Home Screen",
        subtitle = "Make Infinity your main Home screen across both displays"
    )
    val fHomeSystem = focusScope.item(
        "sys_home_settings", 10,
        meta = FocusedSettingsItemMeta(
            key = "sys_home_settings",
            title = "Main Home Screen",
            description = "Makes Infinity your main Home App so pressing the Home button always brings you back to both screens.",
            currentValue = defaultHomeStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Choose Home App"
        )
    ) { actions.onOpenSystemHomeSettings() }
    ConsoleActionRow(
        title = "Main Home Screen",
        subtitle = if (uiState.isDefaultHomeLauncher) {
            "Active — pressing Home brings you straight back to Infinity"
        } else {
            "Not active — tap to pick Infinity in Android Home App settings"
        },
        icon = Icons.Rounded.Home,
        isFocused = fHomeSystem,
        actionBadgeLabel = if (uiState.isDefaultHomeLauncher) "ACTIVE" else "${glyphs.confirm} Set Default",
        onClick = {
            actions.onTouchInput()
            actions.onOpenSystemHomeSettings()
        },
        modifier = Modifier.testTag("settings_default_home_row")
    )

    val perms = uiState.systemPermissions
    val hasRomFolder = uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null
    val totalPlayers = uiState.emulatorScanResult.detectedCoreCount + uiState.emulatorScanResult.detectedStandaloneCount
    ConsoleSettingsSectionHeader(
        title = "Setup Readiness Check",
        subtitle = "Quick check of permissions, games folder, and game players"
    )
    InfinityCard(
        isHighlighted = false,
        accent = accent,
        cornerRadius = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${perms.grantedCount} of ${perms.totalCount} Phone Permissions Allowed",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = InfinityColors.TextPrimary
            )
            Text(
                text = "Main Games Folder: ${if (hasRomFolder) "Ready" else "Not chosen yet"} • Game Players Found: $totalPlayers",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary
            )
        }
    }

    ConsoleSettingsSectionHeader(
        title = "About Infinity",
        subtitle = "Dual-screen handheld console menu & launcher"
    )
    InfinityCard(
        isHighlighted = false,
        accent = accent,
        cornerRadius = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_about_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = InfinityColors.OledBlack,
                border = BorderStroke(1.dp, InfinityColors.HairlineBorder)
            ) {
                InfinityBrandMark(
                    width = 52.dp,
                    height = 30.dp,
                    accent = accent,
                    showAmbientHalo = true,
                    contentDescriptionText = "Infinity Emblem",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfinityStylizedWordmark(
                        letterHeight = 14.dp,
                        glowColor = accent
                    )
                    InfinityPillBadge(
                        text = "v${BuildConfig.VERSION_NAME}",
                        accent = accent,
                        compact = true,
                        monospace = true
                    )
                }
                Text(
                    text = "AYN Thor Dual-Screen Console Launcher • 5-Color Clean Theme",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControllerMappingMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val accent = LocalAccentColor.current
    ConsoleSettingsSectionHeader(title = "Button Icons & Mapping")
    val glyphStyles = ButtonGlyphStyle.entries
    val currentStyle = uiState.settings.buttonGlyphStyle
    val currentGeneration = uiState.settings.resolvedGlyphGeneration
    val availableGenerations = remember(currentStyle) { ButtonGlyphGeneration.generationsFor(currentStyle) }
    val currentGlyphText = buttonGlyphMenuLabel(currentStyle)
    val currentGenerationText = buttonGlyphGenerationMenuLabel(currentGeneration)

    val fGlyph = focusScope.item(
        "ctrl_glyphs", 10,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_glyphs",
            title = "Button Icon Style",
            description = "Pick Xbox, PlayStation, Nintendo, or Plain button icons across every menu and prompt bar.",
            currentValue = currentGlyphText,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch"
        ),
        onStep = { delta ->
            val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        }
    ) {
        val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + 1).mod(glyphStyles.size)]
        actions.onSetButtonGlyphStyle(next)
    }
    ConsoleStepperRow(
        title = "Button Icon Style",
        currentValue = currentGlyphText,
        subtitle = "Xbox, PlayStation, Nintendo, or Plain button labels",
        isFocused = fGlyph,
        onStep = { delta ->
            actions.onTouchInput()
            val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        },
        modifier = Modifier.testTag("settings_glyph_family_stepper")
    )

    val hasMultipleGenerations = availableGenerations.size > 1
    val fGeneration = focusScope.item(
        "ctrl_glyph_generation", 15,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_glyph_generation",
            title = "Console Era Look",
            description = if (hasMultipleGenerations) {
                "Pick the exact ${buttonGlyphDisplayName(currentStyle)} console era for button colors and shapes."
            } else {
                "Plain style uses clean black-and-white button labels."
            },
            currentValue = currentGenerationText,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (hasMultipleGenerations) "Cycle Era" else "Fixed"
        ),
        onStep = { delta ->
            if (availableGenerations.size > 1) {
                val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
                val next = availableGenerations[(idx + delta).mod(availableGenerations.size)]
                actions.onSetButtonGlyphGeneration(next)
            }
        }
    ) {
        if (availableGenerations.size > 1) {
            val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
            val next = availableGenerations[(idx + 1).mod(availableGenerations.size)]
            actions.onSetButtonGlyphGeneration(next)
        }
    }
    ConsoleStepperRow(
        title = "Console Era Look",
        currentValue = if (hasMultipleGenerations) currentGenerationText else "Clean Black & White",
        subtitle = "${currentGeneration.eraTag} • ${currentGeneration.paletteSummary}",
        isFocused = fGeneration,
        onStep = { delta ->
            actions.onTouchInput()
            if (availableGenerations.size > 1) {
                val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
                val next = availableGenerations[(idx + delta).mod(availableGenerations.size)]
                actions.onSetButtonGlyphGeneration(next)
            }
        },
        modifier = Modifier.testTag("settings_glyph_generation_stepper")
    )

    // Non-focusable live glyph preview strip
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceObsidian.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .focusProperties { canFocus = false }
            .testTag("settings_glyph_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LIVE BUTTON PREVIEW • ${currentGeneration.shortLabel.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = InfinityMonoFont,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = currentGeneration.eraTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = InfinityColors.TextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val previewFaceItems = listOf(
                    glyphs.confirm to "Confirm",
                    glyphs.back to "Back",
                    glyphs.favorite to "Favorite",
                    glyphs.search to "Search"
                )
                previewFaceItems.forEach { (key, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ButtonGlyphCap(
                            key = key,
                            style = currentStyle,
                            generation = currentGeneration,
                            accent = accent,
                            highlighted = false,
                            capSize = 22.dp
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    glyphs.leftBumper to "Prev",
                    glyphs.rightBumper to "Next",
                    glyphs.leftTrigger to "Tab-",
                    glyphs.rightTrigger to "Tab+",
                    glyphs.select to "Apps",
                    glyphs.start to "Menu"
                ).forEach { (key, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ButtonGlyphCap(
                            key = key,
                            style = currentStyle,
                            generation = currentGeneration,
                            accent = accent,
                            highlighted = false,
                            capSize = 18.dp,
                            compact = true
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
        }
    }

    val fSwapAb = focusScope.item(
        "ctrl_swap_ab", 20,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_swap_ab",
            title = "Swap Confirm & Back (A ↔ B)",
            description = "Swaps what the bottom and right face buttons do without changing the icons on screen.",
            currentValue = if (uiState.settings.swapConfirmBackButtons) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetSwapConfirmBackButtons(!uiState.settings.swapConfirmBackButtons) }
    ConsoleToggleRow(
        title = "Swap Confirm & Back (A ↔ B)",
        subtitle = "Swap physical Confirm and Back buttons without changing the icons",
        checked = uiState.settings.swapConfirmBackButtons,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetSwapConfirmBackButtons(it)
        },
        isFocused = fSwapAb,
        confirmGlyph = glyphs.confirm
    )

    val fHaptics = focusScope.item(
        "ctrl_haptics", 30,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_haptics",
            title = "Button Vibration",
            description = "Gentle vibration tap when moving through menus and pressing Confirm.",
            currentValue = if (uiState.settings.hapticFeedbackEnabled) "Enabled" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetHapticFeedbackEnabled(!uiState.settings.hapticFeedbackEnabled) }
    ConsoleToggleRow(
        title = "Button Vibration",
        subtitle = "Gentle tap feedback when moving through menus with a controller",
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
private fun AnalogSensitivityMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope
) {
    ConsoleSettingsSectionHeader(
        title = "Thumbstick Sensitivity",
        subtitle = "Pick how far you have to push the stick before the cursor moves"
    )
    val dzPresets = listOf(
        0.35f to "35% Sensitive",
        0.45f to "45% Responsive",
        0.55f to "55% Balanced",
        0.70f to "70% Relaxed"
    )
    val nearestIdx = dzPresets.indices.minByOrNull { i ->
        kotlin.math.abs(dzPresets[i].first - uiState.settings.analogDeadzone)
    } ?: 2
    val currentDz = dzPresets[nearestIdx]
    val fDeadzone = focusScope.item(
        "ctrl_deadzone", 10,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_deadzone",
            title = "Thumbstick Center Buffer",
            description = "How far the thumbstick needs to move before menu selection steps.",
            currentValue = currentDz.second,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Cycle",
            deadzoneFraction = currentDz.first
        ),
        onStep = { delta ->
            val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
            actions.onSetAnalogDeadzone(next.first)
        }
    ) {
        val next = dzPresets[(nearestIdx + 1).mod(dzPresets.size)]
        actions.onSetAnalogDeadzone(next.first)
    }
    ConsoleStepperRow(
        title = "Thumbstick Center Buffer",
        currentValue = currentDz.second,
        subtitle = "Press Left or Right to step from 35% Sensitive to 70% Relaxed",
        isFocused = fDeadzone,
        onStep = { delta ->
            actions.onTouchInput()
            val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
            actions.onSetAnalogDeadzone(next.first)
        }
    )
}

@Composable
private fun AppearanceAndThemeMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    ConsoleSettingsSectionHeader(
        title = "Colors & Page Accents",
        subtitle = "Each of the 5 pages has its own clean color, or pick one fixed color"
    )

    val swatches = CYBERPUNK_THEME_SWATCHES
    val curIdx = swatches.indexOfFirst { (hex, _) ->
        if (InfinityColors.isPerPageAuto(hex)) {
            InfinityColors.isPerPageAuto(uiState.settings.fixedAccentHex)
        } else {
            uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
        }
    }.let { if (it >= 0) it else 0 }
    val currentSwatch = swatches[curIdx]
    val isCurrentAuto = InfinityColors.isPerPageAuto(currentSwatch.first)
    val fSwatch = focusScope.item(
        "disp_accent_picker", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_accent_picker",
            title = "Color Theme",
            description = "Press Left or Right to switch between 5-Color Page Mode or 6 single highlight colors.",
            currentValue = currentSwatch.second,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Next Color",
            accentHex = currentSwatch.first
        ),
        onStep = { delta ->
            val next = swatches[(curIdx + delta).mod(swatches.size)]
            actions.onSetFixedAccentHex(next.first)
        }
    ) {
        val next = swatches[(curIdx + 1).mod(swatches.size)]
        actions.onSetFixedAccentHex(next.first)
    }
    ConsoleStepperRow(
        title = "Color Theme",
        currentValue = currentSwatch.second,
        subtitle = if (isCurrentAuto) {
            "Violet • Coral • Gold • Cyan • Emerald"
        } else {
            "Single highlight color across all pages"
        },
        swatchColor = if (isCurrentAuto) accent else DynamicPaletteExtractor.parseColorSafe(currentSwatch.first, accent),
        isFocused = fSwatch,
        onStep = { delta ->
            actions.onTouchInput()
            val next = swatches[(curIdx + delta).mod(swatches.size)]
            actions.onSetFixedAccentHex(next.first)
        }
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.tintedGlassBottom(accent, secondaryAccent),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEach { (hex, name) ->
                val isAutoSwatch = InfinityColors.isPerPageAuto(hex)
                val swatchColor = remember(hex, accent) {
                    if (isAutoSwatch) accent else DynamicPaletteExtractor.parseColorSafe(hex, accent)
                }
                val isSelected = if (isAutoSwatch) {
                    InfinityColors.isPerPageAuto(uiState.settings.fixedAccentHex)
                } else {
                    uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
                }
                val swatchScaleState = animateFloatAsState(
                    targetValue = if (isSelected) 1.20f else 1f,
                    animationSpec = ConsoleMotion.FocusSpring,
                    label = "accentSwatchScale"
                )
                val ringColor by animateColorAsState(
                    targetValue = if (isSelected) InfinityColors.TextPrimary else InfinityColors.HairlineBorder,
                    animationSpec = ConsoleMotion.MicroColorSpec,
                    label = "accentSwatchRing"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .focusProperties { canFocus = false }
                        .clickable {
                            actions.onTouchInput()
                            actions.onSetFixedAccentHex(hex)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                val s = swatchScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .then(
                                if (isAutoSwatch) {
                                    Modifier.background(
                                        Brush.sweepGradient(
                                            InfinityColors.PrismaticRibbonColors + InfinityColors.PrismaticRibbonColors.first()
                                        )
                                    )
                                } else {
                                    Modifier.background(swatchColor)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, ringColor),
                            modifier = Modifier.fillMaxSize()
                        ) {}
                    }
                    Text(
                        text = if (isAutoSwatch) "5-Color" else name.substringAfter(' '),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) InfinityColors.TextPrimary else InfinityColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }

    val fDyn = focusScope.item(
        "disp_dynamic_accent", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_dynamic_accent",
            title = "Cover Art Background Glow",
            description = "Gently tints the dark background on both screens with colors from the game cover you are highlighting.",
            currentValue = if (uiState.settings.dynamicAccentEnabled) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            accentHex = uiState.settings.fixedAccentHex
        )
    ) { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
    ConsoleToggleRow(
        title = "Cover Art Background Glow",
        subtitle = "Tints the dark background softly from your selected game cover",
        checked = uiState.settings.dynamicAccentEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetDynamicAccentEnabled(it)
        },
        isFocused = fDyn,
        confirmGlyph = glyphs.confirm
    )

    ConsoleSettingsSectionHeader(
        title = "Guided Setup Walkthrough",
        subtitle = "Reset default folders (/storage/emulated/0/Infinity FE) and run the welcome guide again"
    )
    val confirmWizardReset = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Reset & Run Setup Guide",
                message = "Restore the starting folder defaults and open the 7-step setup guide from Step 1?",
                confirmLabel = "Open Guide",
                isDestructive = true,
                onConfirm = actions.onResetAndRerunWizard
            )
        )
    }
    val fResetWizard = focusScope.item(
        "disp_reset_wizard", 30,
        meta = FocusedSettingsItemMeta(
            key = "disp_reset_wizard",
            title = "Reset & Run Setup Guide",
            description = "Resets folder choices back to starting defaults (/storage/emulated/0/Infinity FE) and opens Step 1.",
            currentValue = "7-Step Guide",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open Guide"
        )
    ) { confirmWizardReset() }
    ConsoleActionRow(
        title = "Reset & Run Setup Guide",
        subtitle = "Restore default folders and open Step 1",
        valueBadge = "Step 1–7",
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetWizard,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            confirmWizardReset()
        }
    )
}
