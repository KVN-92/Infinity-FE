package com.infinityfe.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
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
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.AynHandheldModeIllustration
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.data.prefs.DEFAULT_HAPTIC_VIBRATION_STRENGTH
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_UI_SOUND_VOLUME
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleSliderRow
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import kotlin.math.roundToInt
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
    modifier: Modifier = Modifier,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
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
                )
        ) {
            SettingsResponsiveTwoColumnContainer(
                paneKey = subcategory,
                isActivePane = isActivePane,
                onGridPositionsChanged = actions.onUpdateSettingsGridPositions
            ) {
            when (subcategory) {
                SettingsSubcategory.STORAGE_AND_FOLDERS -> StorageAndFoldersMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent,
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.LIBRARY_SCANNING -> LibraryScanningMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent,
                    onRequestConfirm = onRequestConfirm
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
                    onRequestConfirm = onRequestConfirm
                )

                SettingsSubcategory.DISPLAY_MODE -> DisplayModeMenu(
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

                SettingsSubcategory.CONTROLLER_MAPPING -> ControllerMappingMenu(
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
                    accent = accent
                )

                SettingsSubcategory.SETUP_WIZARD_RESET -> {
                    if (!uiState.settings.isDestructiveActionsLocked) {
                        SetupWizardResetMenu(
                            actions = actions,
                            focusScope = focusScope,
                            glyphs = glyphs,
                            onRequestConfirm = onRequestConfirm
                        )
                    }
                }

                else -> Unit
            }
            }
            Spacer(Modifier.height(8.dp))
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
    accent: Color,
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

    val allFilesEntry = PermissionEntrySpec(
        key = "lib_all_files",
        order = 10,
        title = "Full Folder Access",
        required = true,
        description = "Recommended for fast game scanning and reading local game artwork directly.",
        isGranted = hasAllFiles,
        icon = Icons.Rounded.FolderOpen,
        onAction = actions.onRequestAllFilesAccess
    )
    val fGrant = focusScope.item(
        "lib_all_files", 10,
        meta = FocusedSettingsItemMeta(
            key = "lib_all_files",
            title = "Full Folder Access",
            description = "Recommended for fast game scanning, reading saved artwork from other game apps, and opening your folders directly.",
            currentValue = if (hasAllFiles) "Allowed" else "Not Allowed",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (hasAllFiles) "Manage" else "Allow"
        )
    ) { actions.onRequestAllFilesAccess() }
    ConsolePermissionRow(
        entry = allFilesEntry,
        isFocused = fGrant,
        accent = accent,
        confirmGlyph = glyphs.confirm,
        onClick = {
            actions.onTouchInput()
            actions.onRequestAllFilesAccess()
        }
    )

    val secondaryRomRootDisplay = remember(uiState.settings.secondaryRomRootPath, uiState.settings.secondaryRomRootTreeUri) {
        formatReadableStoragePath(
            uiState.settings.secondaryRomRootPath,
            uiState.settings.secondaryRomRootTreeUri,
            "Not configured (optional)"
        )
    }
    val hasSecondaryRom = uiState.settings.hasSecondaryRomRoot

    val fPickRom = focusScope.item(
        "lib_rom_root", 20,
        meta = FocusedSettingsItemMeta(
            key = "lib_rom_root",
            title = "Primary Games Folder (Folder 1)",
            description = "Pick your main games folder (recommended for internal storage and demanding systems like PS2, GameCube, or Switch).",
            currentValue = romRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse"
        )
    ) { actions.onPickRomRootTree() }
    ConsoleActionRow(
        title = "Primary Games Folder (Folder 1)",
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

    val confirmClearSecondaryRom = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Clear Optional 2nd Games Folder",
                message = "Remove the 2nd ROM folder from library scans? None of your ROM files will be deleted, and RomM downloads will return to Folder 1.",
                confirmLabel = "Clear Folder 2",
                isDestructive = false,
                onConfirm = actions.onClearSecondaryRomRoot
            )
        )
    }

    val fPickSecondaryRom = focusScope.item(
        "lib_secondary_rom_root", 24,
        meta = FocusedSettingsItemMeta(
            key = "lib_secondary_rom_root",
            title = "Optional 2nd Games Folder (Folder 2)",
            description = "Add an optional second ROM folder — ideal for keeping lighter retro libraries on your SD card while demanding games stay on fast internal storage.",
            currentValue = secondaryRomRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse",
            secondaryLabel = if (hasSecondaryRom) "Clear" else null
        ),
        onSecondary = if (hasSecondaryRom) confirmClearSecondaryRom else null
    ) { actions.onPickSecondaryRomRootTree() }
    ConsoleActionRow(
        title = "Optional 2nd Games Folder (Folder 2)",
        subtitle = secondaryRomRootDisplay,
        valueBadge = if (hasSecondaryRom) "Active" else "Optional",
        icon = Icons.Rounded.SdStorage,
        isFocused = fPickSecondaryRom,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        secondaryBadgeLabel = if (hasSecondaryRom) "${glyphs.favorite} Clear" else null,
        onClick = {
            actions.onTouchInput()
            actions.onPickSecondaryRomRootTree()
        },
        modifier = Modifier.testTag("pick_secondary_rom_folder_button")
    )

    if (hasSecondaryRom) {
        val fClearSecondary = focusScope.item(
            "lib_secondary_rom_clear", 25,
            meta = FocusedSettingsItemMeta(
                key = "lib_secondary_rom_clear",
                title = "Clear 2nd Games Folder",
                description = "Unlinks your optional second ROM folder without deleting any files. RomM downloads automatically return to Primary Folder 1.",
                currentValue = secondaryRomRootDisplay,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Clear"
            )
        ) { confirmClearSecondaryRom() }
        ConsoleActionRow(
            title = "Clear 2nd Games Folder",
            subtitle = "Unlink Folder 2 anytime and keep only your Primary Games Folder",
            icon = Icons.Rounded.Clear,
            isFocused = fClearSecondary,
            actionBadgeLabel = "${glyphs.confirm} Clear",
            onClick = {
                actions.onTouchInput()
                confirmClearSecondaryRom()
            },
            modifier = Modifier.testTag("clear_secondary_rom_folder_button")
        )

        val targetSlot = uiState.settings.effectiveRommDownloadSlot
        val targetSlotLabel = if (targetSlot == 2) "Secondary Folder 2" else "Primary Folder 1"
        val toggleTargetSlot = {
            actions.onSetRommDownloadTargetSlot(if (targetSlot == 2) 1 else 2)
        }
        val fRommTarget = focusScope.item(
            "lib_romm_download_target", 27,
            meta = FocusedSettingsItemMeta(
                key = "lib_romm_download_target",
                title = "RomM Download Destination",
                description = "Choose whether newly downloaded RomM games save into Primary Folder 1 (internal) or Secondary Folder 2 (SD card).",
                currentValue = targetSlotLabel,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Switch"
            ),
            onStep = { toggleTargetSlot() }
        ) { toggleTargetSlot() }
        ConsoleStepperRow(
            title = "RomM Download Destination",
            subtitle = "Where RomM saves downloaded ROMs when both folders are active",
            currentValue = targetSlotLabel,
            isFocused = fRommTarget,
            onStep = {
                actions.onTouchInput()
                toggleTargetSlot()
            },
            modifier = Modifier.testTag("romm_download_target_stepper")
        )
    }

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
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit = {}
) {
    ConsoleSettingsSectionHeader(
        title = "Library Scanning & Visibility",
        subtitle = "${uiState.allGamesCount} games found across ${uiState.platforms.count { it.gameCount > 0 }} consoles"
    )
    if (uiState.scanProgress.isScanning) {
        val sp = uiState.scanProgress
        val frac = if (sp.totalPlatforms > 0) (sp.scannedPlatforms.toFloat() / sp.totalPlatforms.toFloat()).coerceIn(0f, 1f) else 0f
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .settingsFullWidthSpan(focusableSlots = 0)
                .focusProperties { canFocus = false }
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                Text(
                    text = "${sp.scannedPlatforms}/${sp.totalPlatforms.coerceAtLeast(1)} consoles • ${sp.scannedFiles} files (${sp.skippedUnchangedGames} unchanged): ${sp.currentPlatform}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }

        val fCancel = focusScope.item(
            "scan_cancel", 15,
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
        val fQuick = focusScope.item(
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
        ConsoleActionRow(
            title = "Quick Scan",
            subtitle = "Fast check that skips games you already scanned",
            icon = Icons.Rounded.Refresh,
            isFocused = fQuick,
            actionBadgeLabel = "${glyphs.confirm} Scan",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerScan()
            }
        )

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

    SettingsLibraryHealthAndEsdeSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs,
        accent = accent,
        onRequestConfirm = onRequestConfirm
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

    if (uiState.scrapeProgress.isScraping) {
        val total = uiState.scrapeProgress.total.coerceAtLeast(1)
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .settingsFullWidthSpan(focusableSlots = 0)
                .focusProperties { canFocus = false }
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LinearProgressIndicator(
                    progress = { uiState.scrapeProgress.completed.toFloat() / total.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Getting artwork ${uiState.scrapeProgress.completed}/${uiState.scrapeProgress.total}: ${uiState.scrapeProgress.currentTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }

        val fCancelScrape = focusScope.item(
            "lib_scrape_cancel", 25,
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
        val fScrapeMissing = focusScope.item(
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
        ConsoleActionRow(
            title = "Download Missing Covers",
            subtitle = "Find box art for games that don't have a cover yet",
            icon = Icons.Rounded.PhotoLibrary,
            isFocused = fScrapeMissing,
            actionBadgeLabel = "${glyphs.confirm} Start",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerBatchScrape(true)
            }
        )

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

    SettingsSaveVaultAndParentalSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs,
        onRequestConfirm = onRequestConfirm
    )
}

@Composable
private fun DisplayModeMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "Screen Mode & Swap",
        subtitle = "Switch between Dual-Screen and Single-Screen or swap top and bottom panels"
    )
    val isDualScreenMode = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val isSingleScreenMode = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
    val displayAccent = settingsCategoryAccentColor(com.infinityfe.app.display.SettingsCategory.DISPLAY)
    val displaySecondary = settingsCategorySecondaryColor(com.infinityfe.app.display.SettingsCategory.DISPLAY)

    val selectDualMode = { actions.onSetScreenMode(ScreenMode.AUTO_DUAL) }
    val selectSingleMode = { actions.onSetScreenMode(ScreenMode.FORCE_SINGLE) }

    val fDualCard = focusScope.item(
        key = "disp_screen_mode_dual",
        order = 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_screen_mode_dual",
            title = "Dual-Screen Mode",
            description = "Showcase games on the top screen while browsing details, trophies, and shortcuts on the bottom screen.",
            currentValue = if (isDualScreenMode) "Active" else "Available",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (isDualScreenMode) "Selected" else "Use Dual-Screen"
        ),
        onStep = { delta ->
            if (delta > 0) actions.onFocusSettingsDetailItem(1)
        }
    ) { selectDualMode() }

    val fSingleCard = focusScope.item(
        key = "disp_screen_mode_single",
        order = 15,
        meta = FocusedSettingsItemMeta(
            key = "disp_screen_mode_single",
            title = "Single-Screen Mode",
            description = "Shows your full game library, artwork, and details together on one widescreen display.",
            currentValue = if (isSingleScreenMode) "Active" else "Available",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (isSingleScreenMode) "Selected" else "Use Single-Screen"
        ),
        onStep = { delta ->
            if (delta < 0) actions.onFocusSettingsDetailItem(0)
        }
    ) { selectSingleMode() }

    Row(
        modifier = Modifier
            .settingsFullWidthSpan(focusableSlots = 2)
            .fillMaxWidth()
            .testTag("settings_display_mode_toggle"),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsHandheldModeOptionCard(
            title = "Dual-Screen Mode",
            deviceSubtitle = "Top Showcase • Bottom Companion",
            description = "Cinematic game wall on top with live companion details & dock below.",
            isDualThor = true,
            isSelected = isDualScreenMode,
            isFocused = fDualCard,
            isControllerMode = focusScope.isControllerMode,
            accent = displayAccent,
            secondaryAccent = displaySecondary,
            confirmGlyph = glyphs.confirm,
            onFocused = { actions.onFocusSettingsDetailItem(0) },
            onClick = {
                actions.onTouchInput()
                selectDualMode()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("settings_display_mode_dual_card")
        )
        SettingsHandheldModeOptionCard(
            title = "Single-Screen Mode",
            deviceSubtitle = "Unified Split Widescreen",
            description = "Browse games, box art, and details side-by-side on one display.",
            isDualThor = false,
            isSelected = isSingleScreenMode,
            isFocused = fSingleCard,
            isControllerMode = focusScope.isControllerMode,
            accent = displayAccent,
            secondaryAccent = displaySecondary,
            confirmGlyph = glyphs.confirm,
            onFocused = { actions.onFocusSettingsDetailItem(1) },
            onClick = {
                actions.onTouchInput()
                selectSingleMode()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("settings_display_mode_single_card")
        )
    }

    val fSwap = focusScope.item(
        "disp_swap_screens", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_swap_screens",
            title = "Swap Top & Bottom Screens",
            description = "Switches which screen shows the main game wall and which screen shows the companion bar. Tip: Hold [${glyphs.select}] for 2 seconds anytime.",
            currentValue = if (uiState.settings.isScreenSwapped) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onToggleScreenSwap() }
    ConsoleToggleRow(
        title = "Swap Top & Bottom Screens",
        subtitle = "Trade places between the Top and Bottom screens (Hold [${glyphs.select}] 2s anytime)",
        checked = uiState.settings.isScreenSwapped,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onToggleScreenSwap()
        },
        isFocused = fSwap,
        confirmGlyph = glyphs.confirm
    )

    val secondaryDisplays = remember(uiState.topology.allDisplays) {
        uiState.topology.allDisplays.filter { !it.isDefault }
    }
    if (secondaryDisplays.isNotEmpty() || uiState.isDualScreenActive) {
        ConsoleSettingsSectionHeader(
            title = "Bottom Screen Controls",
            subtitle = "Wake the bottom companion panel or pick which second screen to use"
        )
        val secAlive = uiState.coordinator.secondaryActivityAlive
        val fReopen = focusScope.item(
            "disp_reopen_bottom", 30,
            meta = FocusedSettingsItemMeta(
                key = "disp_reopen_bottom",
                title = "Wake Up Bottom Screen",
                description = "Reopens the companion screen on the bottom panel if Android closed or minimized it.",
                currentValue = if (secAlive) "Active" else "Standby",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reopen"
            )
        ) { actions.onReopenSecondaryScreen() }
        ConsoleActionRow(
            title = "Wake Up Bottom Screen",
            subtitle = "Reopen the companion view on the bottom screen",
            valueBadge = if (secAlive) "Live" else "Wake",
            icon = Icons.Rounded.Refresh,
            isFocused = fReopen,
            actionBadgeLabel = "${glyphs.confirm} Reopen",
            onClick = {
                actions.onTouchInput()
                actions.onReopenSecondaryScreen()
            }
        )

        secondaryDisplays.forEachIndexed { idx, d ->
            val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
            val thorRole = classifyThorDisplay(d)
            val title = "Use Screen ${d.id}: ${d.name}" + (if (isChosenSecondary) " [ACTIVE]" else "")
            val spec = "${d.landscapeWidthPx}×${d.landscapeHeightPx} (${d.aspectLabel}) • ${d.refreshRateHz.toInt()}Hz"
            val dispFocused = focusScope.item(
                "disp_${d.id}", 40 + idx * 5,
                meta = FocusedSettingsItemMeta(
                    key = "disp_${d.id}",
                    title = title,
                    description = "Locks the Bottom Companion onto Screen ${d.id}.",
                    currentValue = thorRole.label,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Use Screen"
                )
            ) { actions.onSetPreferredSecondaryDisplayId(d.id) }
            ConsoleActionRow(
                title = title,
                subtitle = spec,
                valueBadge = thorRole.label,
                icon = Icons.Rounded.Devices,
                isFocused = dispFocused,
                actionBadgeLabel = "${glyphs.confirm} Use",
                onClick = {
                    actions.onTouchInput()
                    actions.onSetPreferredSecondaryDisplayId(d.id)
                }
            )
        }

        if (uiState.settings.preferredSecondaryDisplayId != null) {
            val fAuto = focusScope.item(
                "disp_auto_2nd", 90,
                meta = FocusedSettingsItemMeta(
                    key = "disp_auto_2nd",
                    title = "Pick Bottom Screen Automatically",
                    description = "Clears your manual screen choice so Infinity picks the right second screen automatically.",
                    currentValue = "Screen ${uiState.settings.preferredSecondaryDisplayId}",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Auto"
                )
            ) { actions.onSetPreferredSecondaryDisplayId(null) }
            ConsoleActionRow(
                title = "Pick Bottom Screen Automatically",
                subtitle = "Clear manual second-screen lock",
                icon = Icons.Rounded.Devices,
                isFocused = fAuto,
                actionBadgeLabel = "${glyphs.confirm} Auto",
                onClick = {
                    actions.onTouchInput()
                    actions.onSetPreferredSecondaryDisplayId(null)
                }
            )
        }
    }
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
        subtitle = "Control play time stats, dual-screen game handoff, and pure-black battery saver"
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

    SettingsCompanionBreakTimerSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope
    )

    val isDualScreenMode = uiState.settings.screenMode != com.infinityfe.app.data.prefs.ScreenMode.FORCE_SINGLE
    if (isDualScreenMode) {
        val telemetryMasterOn = uiState.settings.companionTelemetryBarEnabled
        ConsoleSettingsSectionHeader(
            title = "Display 1 Hardware Telemetry Bar",
            subtitle = if (telemetryMasterOn) {
                "1-second live readings at top of bottom screen • Toggle individual stats below"
            } else {
                "Off — all hardware sensor polling is completely shut down to save battery"
            }
        )
        val fTeleMaster = focusScope.item(
            "disp_companion_telemetry_master", 40,
            meta = FocusedSettingsItemMeta(
                key = "disp_companion_telemetry_master",
                title = "Show Hardware Telemetry Bar",
                description = "Shows enlarged color-coded Temp, Fan, CPU, GPU, Wattage, and RAM tiles on the bottom screen every second. Turning this off stops all sensor polling completely.",
                currentValue = if (telemetryMasterOn) "Enabled" else "Off (Zero Polling)",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle"
            )
        ) { actions.onSetCompanionTelemetryBarEnabled(!telemetryMasterOn) }
        ConsoleToggleRow(
            title = "Show Hardware Telemetry Bar",
            subtitle = if (telemetryMasterOn) "Live 1s hardware stats at top of bottom screen" else "Sensor polling fully stopped to conserve battery",
            checked = telemetryMasterOn,
            onCheckedChange = {
                actions.onTouchInput()
                actions.onSetCompanionTelemetryBarEnabled(it)
            },
            isFocused = fTeleMaster,
            confirmGlyph = glyphs.confirm,
            modifier = Modifier.testTag("companion_telemetry_master_toggle")
        )

        if (telemetryMasterOn) {
            val metricRows = listOf(
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.TEMP,
                    "Temperature (Coral)" to "Live SoC / battery thermal readout with hot-border pulse",
                    uiState.settings.companionTelemetryShowTemp
                ),
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.FAN,
                    "Fan Speed (Cyan)" to "Active handheld cooling fan percentage when readable",
                    uiState.settings.companionTelemetryShowFan
                ),
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.CPU,
                    "CPU Clock (Violet)" to "Peak active processor core frequency in GHz",
                    uiState.settings.companionTelemetryShowCpu
                ),
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.GPU,
                    "GPU Clock (Pink)" to "Live graphics processor clock frequency in MHz",
                    uiState.settings.companionTelemetryShowGpu
                ),
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.POWER,
                    "Wattage (Amber)" to "Real-time system power draw in watts",
                    uiState.settings.companionTelemetryShowPower
                ),
                Triple(
                    com.infinityfe.app.data.prefs.CompanionTelemetryMetric.RAM,
                    "RAM Usage (Emerald)" to "Live memory consumption in GB against total RAM",
                    uiState.settings.companionTelemetryShowRam
                )
            )
            metricRows.forEachIndexed { idx, (metric, copy, isOn) ->
                val (label, sub) = copy
                val key = "disp_companion_telemetry_${metric.name.lowercase()}"
                val fMetric = focusScope.item(
                    key, 41 + idx,
                    meta = FocusedSettingsItemMeta(
                        key = key,
                        title = label,
                        description = "$sub. Turning an individual stat off skips reading its kernel sensor.",
                        currentValue = if (isOn) "Visible" else "Hidden",
                        kind = SettingsControlKind.TOGGLE,
                        confirmLabel = "Toggle"
                    )
                ) { actions.onSetCompanionTelemetryMetricEnabled(metric, !isOn) }
                ConsoleToggleRow(
                    title = label,
                    subtitle = sub,
                    checked = isOn,
                    onCheckedChange = {
                        actions.onTouchInput()
                        actions.onSetCompanionTelemetryMetricEnabled(metric, it)
                    },
                    isFocused = fMetric,
                    confirmGlyph = glyphs.confirm,
                    modifier = Modifier.testTag("companion_telemetry_toggle_${metric.name.lowercase()}")
                )
            }
        }
    }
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

    if (uiState.isScanningEmulators) {
        InfinityCard(
            isHighlighted = true,
            accent = accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .settingsFullWidthSpan(focusableSlots = 0)
                .focusProperties { canFocus = false }
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = UiTokens.SettingsItemHorizontalPadding,
                    vertical = UiTokens.SettingsItemVerticalPadding + 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Looking for installed game players on your device...",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }
    } else {
        val fAuto = focusScope.item(
            "emu_auto_detect", 10,
            meta = FocusedSettingsItemMeta(
                key = "emu_auto_detect",
                title = "Auto-Pick Game Players",
                description = "Checks your device for installed built-in game players and matches them to your consoles. Any console left over is matched to standalone player apps.",
                currentValue = "${scan.detectedCoreCount} built-in • ${scan.detectedStandaloneCount} apps",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Auto-Pick"
            )
        ) { actions.onAutoDetectEmulators() }
        ConsoleActionRow(
            title = "Auto-Pick Game Players",
            subtitle = "$scanSummary • Matches built-in players first, standalone apps next",
            valueBadge = "Auto-Pick",
            icon = Icons.Rounded.AutoAwesome,
            isFocused = fAuto,
            accent = accent,
            actionBadgeLabel = "${glyphs.confirm} Auto-Pick",
            onClick = {
                actions.onTouchInput()
                actions.onAutoDetectEmulators()
            },
            modifier = Modifier.testTag("settings_auto_detect_emulators_btn")
        )
    }

    ConsoleSettingsSectionHeader(
        title = "Launch Safety & Two-Screen Handoff",
        subtitle = "Confirm game switching and control bottom-screen handoff"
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

    if (manualOverrideCount > 0) {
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
        ) { confirmResetOverrides() }
        ConsoleActionRow(
            title = "Reset Manual Player Picks",
            subtitle = "$manualOverrideCount consoles currently use a manual player choice",
            valueBadge = "$manualOverrideCount Custom",
            icon = Icons.Rounded.RestartAlt,
            isFocused = fResetOverrides,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Reset",
            onClick = {
                actions.onTouchInput()
                confirmResetOverrides()
            }
        )
    }

    SettingsBiosReadinessSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs,
        accent = accent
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
        subtitle = "${perms.grantedCount}/${perms.totalCount} allowed • Allowed items glow green"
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
        subtitle = "Home screen role, play time tracking, floating menus, alerts, and background reliability"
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
    val rowAccent = if (entry.isGranted) InfinityColors.Success else accent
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
        accent = rowAccent,
        onClick = onClick,
        restingContainerColor = if (entry.isGranted) {
            InfinityColors.semanticGlassTop(InfinityColors.Success, strong = true)
        } else {
            InfinityColors.GlassSurfaceTop
        },
        restingContainerBottomColor = if (entry.isGranted) {
            InfinityColors.semanticGlassBottom(InfinityColors.Success, strong = true)
        } else {
            InfinityColors.GlassSurfaceBottom
        },
        restingBorderColor = if (entry.isGranted) {
            InfinityColors.Success.copy(alpha = 0.72f)
        } else {
            InfinityColors.HairlineBorder
        },
        restingHaloAlpha = if (entry.isGranted) 0.16f else 0f,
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
                color = if (isFocused) rowAccent else iconTint.copy(alpha = 0.18f),
                border = BorderStroke(
                    1.dp,
                    if (isFocused) rowAccent else iconTint.copy(alpha = 0.55f)
                )
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.title,
                    tint = if (isFocused) highContrastOnAccent(rowAccent) else iconTint,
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
                        fontWeight = if (isFocused || entry.isGranted) FontWeight.Bold else FontWeight.SemiBold,
                        color = InfinityColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!entry.isGranted) {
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
                }
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFocused || entry.isGranted) InfinityColors.TextPrimary.copy(alpha = 0.88f) else InfinityColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = statusColor.copy(alpha = if (entry.isGranted) 0.24f else 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = if (entry.isGranted) 0.80f else 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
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
                        color = if (entry.isGranted) InfinityColors.TextPrimary else statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (isFocused) {
                ConsoleActionBadge(
                    text = "$confirmGlyph ${if (entry.isGranted) "Manage" else "Allow"}",
                    accent = rowAccent,
                    solid = true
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

    if (availableGenerations.size > 1) {
        val fGeneration = focusScope.item(
            "ctrl_glyph_generation", 15,
            meta = FocusedSettingsItemMeta(
                key = "ctrl_glyph_generation",
                title = "Console Era Look",
                description = "Pick the exact ${buttonGlyphDisplayName(currentStyle)} console era for button colors and shapes.",
                currentValue = currentGenerationText,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Cycle Era"
            ),
            onStep = { delta ->
                val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
                val next = availableGenerations[(idx + delta).mod(availableGenerations.size)]
                actions.onSetButtonGlyphGeneration(next)
            }
        ) {
            val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
            val next = availableGenerations[(idx + 1).mod(availableGenerations.size)]
            actions.onSetButtonGlyphGeneration(next)
        }
        ConsoleStepperRow(
            title = "Console Era Look",
            currentValue = currentGenerationText,
            subtitle = "${currentGeneration.eraTag} • ${currentGeneration.paletteSummary}",
            isFocused = fGeneration,
            onStep = { delta ->
                actions.onTouchInput()
                val idx = availableGenerations.indexOf(currentGeneration).coerceAtLeast(0)
                val next = availableGenerations[(idx + delta).mod(availableGenerations.size)]
                actions.onSetButtonGlyphGeneration(next)
            },
            modifier = Modifier.testTag("settings_glyph_generation_stepper")
        )
    }

    // Visual live glyph preview strip (kept per user preference)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InfinityColors.SurfaceObsidian.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .settingsFullWidthSpan(focusableSlots = 0)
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
                listOf(
                    glyphs.confirm to "Confirm",
                    glyphs.back to "Back",
                    glyphs.favorite to "Favorite",
                    glyphs.search to "Search"
                ).forEach { (key, label) ->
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

    val hapticView = LocalView.current
    val vibStrength = uiState.settings.hapticVibrationStrength.coerceIn(0f, 1f)
    var lastNonZeroVib by remember {
        mutableFloatStateOf(if (vibStrength > 0.01f) vibStrength else DEFAULT_HAPTIC_VIBRATION_STRENGTH)
    }
    LaunchedEffect(vibStrength) {
        if (vibStrength > 0.01f) lastNonZeroVib = vibStrength
    }
    val vibLabel = if (!uiState.settings.hapticFeedbackEnabled || vibStrength <= 0.005f) {
        "Off"
    } else {
        "${(vibStrength * 100f).roundToInt()}%"
    }
    val toggleVibMute = {
        val next = if (vibStrength > 0.005f) 0f else lastNonZeroVib.coerceIn(0.10f, 1f)
        actions.onSetHapticVibrationStrength(next)
        if (next > 0.005f) {
            if (!uiState.settings.hapticFeedbackEnabled) actions.onSetHapticFeedbackEnabled(true)
            ControllerFeedback.dispatchHapticTestBuzz(hapticView, next)
        }
    }
    val stepVibStrength: (Int) -> Unit = { delta ->
        val stepped = (((vibStrength + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - vibStrength) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(hapticView)
        } else {
            actions.onSetHapticVibrationStrength(stepped)
            if (stepped > 0.005f) {
                if (!uiState.settings.hapticFeedbackEnabled) actions.onSetHapticFeedbackEnabled(true)
                ControllerFeedback.dispatchHapticTestBuzz(hapticView, stepped)
            }
        }
    }
    val fVibStrength = focusScope.item(
        "ctrl_haptic_strength", 35,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_haptic_strength",
            title = "Haptic Vibration Level",
            description = "Controls vibration intensity for menu navigation, selections, and dead-end boundary bumps.",
            currentValue = vibLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (vibStrength <= 0.005f) "Restore" else "Mute"
        ),
        onStep = stepVibStrength
    ) { toggleVibMute() }
    ConsoleSliderRow(
        title = "Haptic Vibration Level",
        value = if (uiState.settings.hapticFeedbackEnabled) vibStrength else 0f,
        subtitle = "Adjust controller & handheld rumble intensity from 0% to 100%",
        leadingIcon = Icons.Rounded.Vibration,
        isFocused = fVibStrength,
        confirmGlyph = glyphs.confirm,
        onValueChange = { next ->
            actions.onTouchInput()
            actions.onSetHapticVibrationStrength(next)
            if (next > 0.005f) {
                if (!uiState.settings.hapticFeedbackEnabled) actions.onSetHapticFeedbackEnabled(true)
                ControllerFeedback.dispatchHapticTestBuzz(hapticView, next)
            }
        },
        onToggleMute = {
            actions.onTouchInput()
            toggleVibMute()
        },
        modifier = Modifier.testTag("settings_haptic_strength_slider")
    )

    ConsoleSettingsSectionHeader(
        title = "Sound & Music",
        subtitle = "Crisp glassy directional plucks & 87 BPM lounge music"
    )

    val uiVol = uiState.settings.uiSoundVolume.coerceIn(0f, 1f)
    var lastNonZeroUiVol by remember {
        mutableFloatStateOf(if (uiVol > 0.01f) uiVol else DEFAULT_UI_SOUND_VOLUME)
    }
    LaunchedEffect(uiVol) {
        if (uiVol > 0.01f) lastNonZeroUiVol = uiVol
    }
    val uiVolLabel = if (uiVol <= 0.005f) "Off" else "${(uiVol * 100f).roundToInt()}%"
    val toggleUiMute = {
        val next = if (uiVol > 0.005f) 0f else lastNonZeroUiVol.coerceIn(0.10f, 1f)
        actions.onSetUiSoundVolume(next)
    }
    val stepUiVol: (Int) -> Unit = { delta ->
        val stepped = (((uiVol + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - uiVol) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(hapticView)
        } else {
            actions.onSetUiSoundVolume(stepped)
        }
    }
    val fUiVol = focusScope.item(
        "ctrl_ui_sound_volume", 40,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_ui_sound_volume",
            title = "Menu Sound Volume",
            description = "Adjusts crisp glassy console plucks with distinct tones for Up, Right, Left, Down and consistent button taps.",
            currentValue = uiVolLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (uiVol <= 0.005f) "Unmute" else "Mute"
        ),
        onStep = stepUiVol
    ) { toggleUiMute() }
    ConsoleSliderRow(
        title = "Menu Sound Volume",
        value = uiVol,
        subtitle = "Crisp glassy directional console plucks & consistent button taps",
        leadingIcon = if (uiVol <= 0.005f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
        isFocused = fUiVol,
        confirmGlyph = glyphs.confirm,
        onValueChange = { next ->
            actions.onTouchInput()
            actions.onSetUiSoundVolume(next)
        },
        onToggleMute = {
            actions.onTouchInput()
            toggleUiMute()
        },
        modifier = Modifier.testTag("settings_ui_sound_volume_slider")
    )

    val musicVol = uiState.settings.musicVolume.coerceIn(0f, 1f)
    var lastNonZeroMusicVol by remember {
        mutableFloatStateOf(if (musicVol > 0.01f) musicVol else DEFAULT_MUSIC_VOLUME)
    }
    LaunchedEffect(musicVol) {
        if (musicVol > 0.01f) lastNonZeroMusicVol = musicVol
    }
    val musicVolLabel = if (musicVol <= 0.005f) "Off" else "${(musicVol * 100f).roundToInt()}%"
    val toggleMusicMute = {
        val next = if (musicVol > 0.005f) 0f else lastNonZeroMusicVol.coerceIn(0.10f, 1f)
        actions.onSetMusicVolume(next)
    }
    val stepMusicVol: (Int) -> Unit = { delta ->
        val stepped = (((musicVol + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - musicVol) < 0.001f) {
            ControllerFeedback.dispatchBoundaryBump(hapticView)
        } else {
            actions.onSetMusicVolume(stepped)
        }
    }
    val fMusicVol = focusScope.item(
        "ctrl_music_volume", 50,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_music_volume",
            title = "Background Music Volume",
            description = "Adjusts the 87 BPM warm Rhodes & subtle ripple Setup Guide and aquatic Home Menu ambient lounge songs.",
            currentValue = musicVolLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (musicVol <= 0.005f) "Unmute" else "Mute"
        ),
        onStep = stepMusicVol
    ) { toggleMusicMute() }
    ConsoleSliderRow(
        title = "Background Music Volume",
        value = musicVol,
        subtitle = "87 BPM warm Rhodes & subtle ripple ambient lounge songs",
        leadingIcon = Icons.Rounded.MusicNote,
        isFocused = fMusicVol,
        confirmGlyph = glyphs.confirm,
        onValueChange = { next ->
            actions.onTouchInput()
            actions.onSetMusicVolume(next)
        },
        onToggleMute = {
            actions.onTouchInput()
            toggleMusicMute()
        },
        modifier = Modifier.testTag("settings_music_volume_slider")
    )

    val fHomeMusic = focusScope.item(
        "ctrl_home_music", 60,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_home_music",
            title = "Play Music on Home Menus",
            description = "Plays the warm Rhodes & subtle water-drop ambient lounge groove while browsing, softens inside Settings and popups, and pauses in games.",
            currentValue = if (uiState.settings.homeMusicEnabled) "On" else "Setup Only",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetHomeMusicEnabled(!uiState.settings.homeMusicEnabled) }
    ConsoleToggleRow(
        title = "Play Music on Home Menus",
        subtitle = "Warm Rhodes & water-drop ambient groove (softens in Settings, pauses in games)",
        checked = uiState.settings.homeMusicEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetHomeMusicEnabled(it)
        },
        isFocused = fHomeMusic,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_home_music_toggle")
    )

    SettingsControllerShortcutsAndCustomMusicSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs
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
    accent: Color
) {
    val secondaryAccent = LocalSecondaryAccentColor.current
    ConsoleSettingsSectionHeader(
        title = "Colors & Background Glow",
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
            "Cyan • Purple • Gold • Emerald • Cobalt"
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

    // Visual clickable color swatch preview strip (kept per user preference)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.tintedGlassBottom(accent, secondaryAccent),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .settingsFullWidthSpan(focusableSlots = 0)
            .focusProperties { canFocus = false }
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
                    targetValue = if (isSelected) InfinityColors.ActiveSelectionPaleYellow else InfinityColors.HairlineBorder,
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
                        text = if (isAutoSwatch) "5-Page" else name.substringAfter(' '),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) InfinityColors.ActiveSelectionPaleYellow else InfinityColors.TextMuted,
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

    SettingsAmoledAndLaunchMotionSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs
    )
}

@Composable
internal fun SettingsHandheldModeOptionCard(
    title: String,
    deviceSubtitle: String,
    description: String,
    isDualThor: Boolean,
    isSelected: Boolean,
    isFocused: Boolean,
    isControllerMode: Boolean,
    accent: Color,
    secondaryAccent: Color,
    confirmGlyph: String,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeOrFocused = isSelected || isFocused
    val cardShape = RoundedCornerShape(16.dp)
    val dimAlpha by animateFloatAsState(
        targetValue = if (activeOrFocused) 1f else 0.78f,
        animationSpec = ConsoleMotion.MicroFloatSpec,
        label = "handheldModeCardDim"
    )
    ConsoleFocusItem(
        focusKey = "settings_handheld_mode_${if (isDualThor) "thor" else "odin3"}",
        isSelected = isFocused,
        isControllerMode = isControllerMode,
        accent = accent,
        secondaryAccent = secondaryAccent,
        shape = cardShape,
        focusedScale = 1.035f,
        restingBorderColor = if (isSelected) accent.copy(alpha = 0.72f) else InfinityColors.HairlineBorder,
        restingSecondaryBorderColor = if (isSelected) secondaryAccent.copy(alpha = 0.56f) else InfinityColors.HairlineBorder,
        restingHaloAlpha = if (isSelected) 0.14f else 0f,
        canAutoRequestFocus = true,
        bringIntoViewOnFocus = true,
        onFocused = onFocused,
        modifier = modifier
            .graphicsLayer { alpha = dimAlpha }
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
    ) { activeFocus ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B0E18),
                                Color(0xFF06080E)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                AynHandheldModeIllustration(
                    isDualThor = isDualThor,
                    isActiveOrFocused = isSelected || activeFocus,
                    accentColor = Color(0xFF22D3EE),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) InfinityColors.ActiveSelectionLabelTint else InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                InfinityPillBadge(
                    text = when {
                        isSelected -> "ACTIVE"
                        activeFocus -> "[$confirmGlyph] USE"
                        else -> "SELECT"
                    },
                    accent = when {
                        isSelected -> InfinityColors.ActiveSelectionPaleYellow
                        activeFocus -> accent
                        else -> InfinityColors.TextMuted
                    },
                    secondaryAccent = secondaryAccent,
                    filled = false,
                    compact = true
                )
            }

            Text(
                text = deviceSubtitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    isSelected -> InfinityColors.ActiveSelectionPaleYellow.copy(alpha = 0.85f)
                    activeFocus -> accent
                    else -> InfinityColors.TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

