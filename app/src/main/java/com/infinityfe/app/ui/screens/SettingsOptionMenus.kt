package com.infinityfe.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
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
import com.infinityfe.app.BuildConfig
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DEFAULT_ANALOG_DEADZONE
import com.infinityfe.app.data.prefs.DEFAULT_BOTTOM_DOCK_SLOT_COUNT
import com.infinityfe.app.data.prefs.DEFAULT_HAPTIC_VIBRATION_STRENGTH
import com.infinityfe.app.data.prefs.DEFAULT_MUSIC_VOLUME
import com.infinityfe.app.data.prefs.DEFAULT_PREFERRED_REGION_ORDER
import com.infinityfe.app.data.prefs.DEFAULT_UI_SOUND_VOLUME
import com.infinityfe.app.data.prefs.REGION_PRIORITY_PRESETS
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.prefs.UiSoundProfile
import com.infinityfe.app.data.prefs.cycleRegionOrderPreset
import com.infinityfe.app.data.prefs.formatRegionOrderLabel
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.AynHandheldModeIllustration
import com.infinityfe.app.ui.components.ButtonGlyphCap
import com.infinityfe.app.ui.components.ConsoleActionBadge
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleFocusItem
import com.infinityfe.app.ui.components.ConsoleFocusRowShell
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleSliderRow
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.ControllerFeedback
import com.infinityfe.app.ui.input.buttonGlyphMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.data.prefs.DEFAULT_STEAM_ACCENT_HEX
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.STEAMOS_ACCENT_OPTIONS
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState
import kotlin.math.roundToInt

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
                    SettingsSubcategory.LIBRARY_TAB -> LibraryTabMenu(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        accent = accent,
                        onRequestConfirm = onRequestConfirm
                    )

                    SettingsSubcategory.DISPLAY_TAB -> DisplayTabMenu(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        onRequestConfirm = onRequestConfirm
                    )

                    SettingsSubcategory.SOUND_AND_CONTROLS_TAB -> SoundAndControlsTabMenu(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs
                    )

                    SettingsSubcategory.SYSTEM_TAB -> SystemTabMenu(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        accent = accent,
                        onRequestConfirm = onRequestConfirm
                    )

                    SettingsSubcategory.SYSTEM_BACKUPS -> SystemBackupsSubpage(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        onRequestConfirm = onRequestConfirm
                    )

                    SettingsSubcategory.SYSTEM_PERMISSIONS -> SystemPermissionsMenu(
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        accent = accent
                    )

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
private fun LibraryTabMenu(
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
    val secondaryRomRootDisplay = remember(uiState.settings.secondaryRomRootPath, uiState.settings.secondaryRomRootTreeUri) {
        formatReadableStoragePath(
            uiState.settings.secondaryRomRootPath,
            uiState.settings.secondaryRomRootTreeUri,
            "Not configured (optional)"
        )
    }
    val hasSecondaryRom = uiState.settings.hasSecondaryRomRoot
    val mediaRootDisplay = remember(uiState.settings.mediaRootPath, uiState.settings.mediaRootTreeUri) {
        formatReadableStoragePath(
            uiState.settings.mediaRootPath,
            uiState.settings.mediaRootTreeUri,
            "App-private storage (default)"
        )
    }
    val hasCustomMedia = uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null

    ConsoleSettingsSectionHeader(
        title = "ROM & Artwork Folders",
        subtitle = "Primary Folder: $romRootDisplay"
    )

    if (!hasAllFiles) {
        val allFilesEntry = PermissionEntrySpec(
            key = "lib_all_files",
            order = 10,
            title = "Full Folder Access Missing",
            required = true,
            description = "Allow Full Folder Access in Permissions so Infinity can scan ROMs and local artwork directly.",
            isGranted = false,
            icon = Icons.Rounded.FolderOpen,
            onAction = actions.onRequestAllFilesAccess
        )
        val fGrant = focusScope.item(
            "lib_all_files", 10,
            meta = FocusedSettingsItemMeta(
                key = "lib_all_files",
                title = "Full Folder Access Missing",
                description = "Recommended for fast game scanning, reading saved artwork, and opening ROM directories directly. You can also manage this under System > Permissions.",
                currentValue = "Action Needed",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Allow"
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
    }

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
            description = "Add an optional second ROM folder (e.g. MicroSD card). Unmounted SD cards are protected from accidental pruning on boot.",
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
                description = "Choose whether newly downloaded RomM games save into Primary Folder 1 or Secondary Folder 2.",
                currentValue = targetSlotLabel,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Switch",
                secondaryLabel = if (targetSlot != 1) "Reset" else null
            ),
            onStep = { toggleTargetSlot() },
            onSecondary = if (targetSlot != 1) ({ actions.onSetRommDownloadTargetSlot(1) }) else null
        ) { toggleTargetSlot() }
        ConsoleStepperRow(
            title = "RomM Download Destination",
            subtitle = "Where RomM saves downloaded ROMs when both folders are active",
            currentValue = targetSlotLabel,
            isFocused = fRommTarget,
            secondaryBadgeLabel = if (targetSlot != 1) "${glyphs.favorite} Reset" else null,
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
            description = "Choose where box art and screenshots are saved, or pick an existing artwork folder.",
            currentValue = mediaRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse",
            secondaryLabel = if (hasCustomMedia) "Reset" else null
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

    // ── Scanning, Region Clones, Wi-Fi Auto-Scrape & Hidden Games ────────────
    ConsoleSettingsSectionHeader(
        title = "Scanning, Region Clones & Visibility",
        subtitle = "${uiState.allGamesCount} games indexed across ${uiState.platforms.count { it.gameCount > 0 }} consoles"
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
            "scan_cancel", 40,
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
        val fScanLibrary = focusScope.item(
            "lib_scan_library", 40,
            meta = FocusedSettingsItemMeta(
                key = "lib_scan_library",
                title = "Scan Library",
                description = "Press ${glyphs.confirm} for a fast Quick Scan (skips unchanged ROMs) or ${glyphs.favorite} for a Full Rescan of every folder and local artwork file.",
                currentValue = "${uiState.allGamesCount} games",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Quick Scan",
                secondaryLabel = "Full Rescan"
            ),
            onSecondary = actions.onTriggerFullRescan
        ) { actions.onTriggerScan() }
        ConsoleActionRow(
            title = "Scan Library",
            subtitle = "${glyphs.confirm} Quick delta scan (skips unchanged ROMs) • ${glyphs.favorite} Full Rescan from scratch",
            icon = Icons.Rounded.Refresh,
            isFocused = fScanLibrary,
            actionBadgeLabel = "${glyphs.confirm} Quick Scan",
            secondaryBadgeLabel = "${glyphs.favorite} Full Rescan",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerScan()
            },
            modifier = Modifier.testTag("settings_scan_library_btn")
        )
    }

    val hideClones = uiState.settings.hideRegionClones
    val fHideClones = focusScope.item(
        "lib_hide_region_clones", 50,
        meta = FocusedSettingsItemMeta(
            key = "lib_hide_region_clones",
            title = "Hide Region Clones",
            description = "Collapses regional/revision variants of the same game on a console into your preferred region release.",
            currentValue = if (hideClones) "Collapsed" else "Show All Regions",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (hideClones) "Reset" else null
        ),
        onSecondary = if (hideClones) ({ actions.onSetHideRegionClones(false) }) else null
    ) { actions.onSetHideRegionClones(!hideClones) }
    ConsoleToggleRow(
        title = "Hide Region Clones",
        subtitle = "Keep one clean cover per title using your Preferred Region Priority",
        checked = hideClones,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetHideRegionClones(it)
        },
        isFocused = fHideClones,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_hide_region_clones_toggle")
    )

    if (hideClones) {
        val regionOrderCsv = uiState.settings.preferredRegionOrder
        val regionOrderLabel = remember(regionOrderCsv) { formatRegionOrderLabel(regionOrderCsv) }
        val stepRegionOrder: (Int) -> Unit = { delta ->
            val next = cycleRegionOrderPreset(regionOrderCsv, delta)
            actions.onSetPreferredRegionOrder(next)
        }
        val fRegionOrder = focusScope.item(
            "lib_region_priority", 55,
            meta = FocusedSettingsItemMeta(
                key = "lib_region_priority",
                title = "Preferred Region Priority",
                description = "Sets which regional dump wins (${REGION_PRIORITY_PRESETS.size} presets) when Hide Region Clones is active.",
                currentValue = regionOrderLabel,
                kind = SettingsControlKind.STEPPER,
                confirmLabel = "Cycle",
                secondaryLabel = if (regionOrderCsv != DEFAULT_PREFERRED_REGION_ORDER) "Reset" else null
            ),
            onStep = stepRegionOrder,
            onSecondary = if (regionOrderCsv != DEFAULT_PREFERRED_REGION_ORDER) {
                { actions.onSetPreferredRegionOrder(DEFAULT_PREFERRED_REGION_ORDER) }
            } else null
        ) { stepRegionOrder(1) }
        ConsoleStepperRow(
            title = "Preferred Region Priority",
            currentValue = regionOrderLabel,
            subtitle = "Winning release order when Hide Region Clones is enabled",
            isFocused = fRegionOrder,
            secondaryBadgeLabel = if (regionOrderCsv != DEFAULT_PREFERRED_REGION_ORDER) "${glyphs.favorite} Reset" else null,
            onStep = { delta ->
                actions.onTouchInput()
                stepRegionOrder(delta)
            },
            modifier = Modifier.testTag("settings_region_priority_stepper")
        )
    }

    val autoScrapeWifi = uiState.settings.autoScrapeAfterScan
    val fAutoScrapeWifi = focusScope.item(
        "lib_auto_scrape_wifi", 60,
        meta = FocusedSettingsItemMeta(
            key = "lib_auto_scrape_wifi",
            title = "Auto-Scrape Missing Art on Wi-Fi",
            description = "Quietly downloads missing box art over Wi-Fi after scans. Local artwork and gamelist.xml files are always imported automatically.",
            currentValue = if (autoScrapeWifi) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!autoScrapeWifi) "Reset" else null
        ),
        onSecondary = if (!autoScrapeWifi) ({ actions.onSetAutoScrapeAfterScan(true) }) else null
    ) { actions.onSetAutoScrapeAfterScan(!autoScrapeWifi) }
    ConsoleToggleRow(
        title = "Auto-Scrape Missing Art on Wi-Fi",
        subtitle = "Quietly fetch covers for new games on Wi-Fi (local art & gamelist.xml always auto-import)",
        checked = autoScrapeWifi,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoScrapeAfterScan(it)
        },
        isFocused = fAutoScrapeWifi,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_auto_scrape_wifi_toggle")
    )

    val hiddenCount = remember(uiState.allGames) { uiState.allGames.count { it.isHidden } }
    val fManageHidden = focusScope.item(
        "lib_manage_hidden", 70,
        meta = FocusedSettingsItemMeta(
            key = "lib_manage_hidden",
            title = "Manage Hidden Games",
            description = "Opens your Hidden Games list so you can unhide individual titles or unhide all in one tap.",
            currentValue = if (hiddenCount == 0) "None Hidden" else "$hiddenCount Hidden",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Manage"
        )
    ) { actions.onOpenHiddenGamesModal() }
    ConsoleActionRow(
        title = "Manage Hidden Games",
        subtitle = if (hiddenCount == 0) "No hidden games right now" else "$hiddenCount hidden game(s) • Unhide individual titles or all at once",
        valueBadge = if (hiddenCount == 0) "0 Hidden" else "$hiddenCount Hidden",
        icon = Icons.Rounded.VisibilityOff,
        isFocused = fManageHidden,
        actionBadgeLabel = "${glyphs.confirm} Open",
        onClick = {
            actions.onTouchInput()
            actions.onOpenHiddenGamesModal()
        },
        modifier = Modifier.testTag("settings_manage_hidden_games_btn")
    )

    // ── Stats & Metadata Export ──────────────────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Stats & Metadata Export",
        subtitle = "View your playtime breakdown or export ES-DE compatible gamelist.xml files"
    )

    val fStats = focusScope.item(
        "lib_open_stats_modal", 80,
        meta = FocusedSettingsItemMeta(
            key = "lib_open_stats_modal",
            title = "Library & Playtime Stats",
            description = "Opens your full playtime breakdown, top consoles, most-played games, and backlog completion progress.",
            currentValue = "${uiState.allGamesCount} games",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "View"
        )
    ) { actions.onOpenLibraryStatsModal() }
    ConsoleActionRow(
        title = "Library & Playtime Stats",
        subtitle = "Top consoles, most-played titles, and backlog completion breakdown",
        icon = Icons.Rounded.BarChart,
        isFocused = fStats,
        actionBadgeLabel = "${glyphs.confirm} View",
        onClick = {
            actions.onTouchInput()
            actions.onOpenLibraryStatsModal()
        },
        modifier = Modifier.testTag("settings_open_library_stats_btn")
    )

    val fEsdeExport = focusScope.item(
        "lib_export_esde_xml", 85,
        meta = FocusedSettingsItemMeta(
            key = "lib_export_esde_xml",
            title = "Export ES-DE gamelist.xml Metadata",
            description = "Writes titles, synopses, genres, release years, developers, play counts, and favorites to gamelist.xml per console folder.",
            currentValue = "ES-DE Compatible",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Export"
        )
    ) { actions.onExportEsdeGamelists() }
    ConsoleActionRow(
        title = "Export ES-DE gamelist.xml Metadata",
        subtitle = "Save descriptions, genres, dates, and favorites to console gamelist.xml files",
        icon = Icons.Rounded.Upload,
        isFocused = fEsdeExport,
        actionBadgeLabel = "${glyphs.confirm} Export",
        onClick = {
            actions.onTouchInput()
            actions.onExportEsdeGamelists()
        },
        modifier = Modifier.testTag("settings_export_esde_xml_btn")
    )
}

@Composable
private fun DisplayTabMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    ConsoleSettingsSectionHeader(
        title = "Screen Mode & AYN Thor Companion",
        subtitle = "Switch between Dual-Screen and Single-Screen layouts"
    )
    val isDualScreenMode = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val isSingleScreenMode = uiState.settings.screenMode == ScreenMode.FORCE_SINGLE
    val displayAccent = settingsCategoryAccentColor(SettingsCategory.DISPLAY)
    val displaySecondary = settingsCategorySecondaryColor(SettingsCategory.DISPLAY)

    val selectDualMode = { actions.onSetScreenMode(ScreenMode.AUTO_DUAL) }
    val selectSingleMode = { actions.onSetScreenMode(ScreenMode.FORCE_SINGLE) }

    val fDualCard = focusScope.item(
        key = "disp_screen_mode_dual",
        order = 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_screen_mode_dual",
            title = "Dual-Screen Mode",
            description = "Showcase games on the 6.0\" top screen while browsing details, trophies, and shortcuts on the 3.92\" bottom screen.",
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
            description = "Cinematic cover wall on top with live companion details & dock below.",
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

    val secAlive = uiState.coordinator.secondaryActivityAlive
    val fResetBottom = focusScope.item(
        "disp_reset_bottom_screen", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_reset_bottom_screen",
            title = "Reset Bottom Screen",
            description = "Auto-detects the AYN Thor bottom display, clears any stale display lock, and wakes the Companion window immediately.",
            currentValue = if (secAlive) "Live" else "Standby",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Reset"
        )
    ) { actions.onResetSecondaryDisplayDetection() }
    ConsoleActionRow(
        title = "Reset Bottom Screen",
        subtitle = "Auto-detect the AYN Thor bottom display and wake the Companion panel",
        valueBadge = if (secAlive) "Live" else "Wake",
        icon = Icons.Rounded.Refresh,
        isFocused = fResetBottom,
        actionBadgeLabel = "${glyphs.confirm} Reset",
        onClick = {
            actions.onTouchInput()
            actions.onResetSecondaryDisplayDetection()
        },
        modifier = Modifier.testTag("settings_reset_bottom_screen_btn")
    )

    // ── Play Companion & Hardware Telemetry ──────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Play Companion & Telemetry",
        subtitle = "Bottom-screen guides, two-screen emulator handoff, and color-coded hardware telemetry"
    )

    val compEnabled = uiState.settings.companionEnabled
    val fCompEnabled = focusScope.item(
        "disp_companion_enabled", 30,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_enabled",
            title = "Show Companion While Playing",
            description = "Shows trophies, zoomable maps, searchable text walkthroughs, and game notes on the bottom screen while playing (includes a 1-tap #000000 OLED blackout corner button).",
            currentValue = if (compEnabled) "Enabled" else "Disabled",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!compEnabled) "Reset" else null
        ),
        onSecondary = if (!compEnabled) ({ actions.onSetCompanionEnabled(true) }) else null
    ) { actions.onSetCompanionEnabled(!compEnabled) }
    ConsoleToggleRow(
        title = "Show Companion While Playing",
        subtitle = "Trophies, maps, searchable .txt/.md guides, notes & 1-tap OLED blackout (DS/3DS/Wii U step aside automatically)",
        checked = compEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionEnabled(it)
        },
        isFocused = fCompEnabled,
        confirmGlyph = glyphs.confirm
    )

    val telemetryMasterOn = uiState.settings.companionTelemetryBarEnabled
    val fTeleMaster = focusScope.item(
        "disp_companion_telemetry_master", 40,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_telemetry_master",
            title = "Show Hardware Telemetry Bar",
            description = "Displays color-coded Cool-Tech Temp, Fan, CPU, GPU, Wattage, and RAM micro-gauges on Display 1 (alerts red >= 70°C). Turning off shuts down sensor polling completely.",
            currentValue = if (telemetryMasterOn) "Enabled" else "Off (Zero Polling)",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!telemetryMasterOn) "Reset" else null
        ),
        onSecondary = if (!telemetryMasterOn) ({ actions.onSetCompanionTelemetryBarEnabled(true) }) else null
    ) { actions.onSetCompanionTelemetryBarEnabled(!telemetryMasterOn) }
    ConsoleToggleRow(
        title = "Show Hardware Telemetry Bar",
        subtitle = if (telemetryMasterOn) "Color-coded sensor icons, monospace stats & glowing micro-bars on Display 1" else "Sensor polling fully stopped for zero background wakeups",
        checked = telemetryMasterOn,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionTelemetryBarEnabled(it)
        },
        isFocused = fTeleMaster,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("companion_telemetry_master_toggle")
    )

    val use24HourClock = uiState.settings.use24HourClock
    val fClockFormat = focusScope.item(
        "disp_clock_format_24h", 44,
        meta = FocusedSettingsItemMeta(
            key = "disp_clock_format_24h",
            title = "Clock Format",
            description = "Choose between 12-hour clock with AM/PM (default) and 24-hour military time in the top-right status bar.",
            currentValue = if (use24HourClock) "24-Hour" else "12-Hour",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Switch",
            secondaryLabel = if (use24HourClock) "Reset" else null
        ),
        onSecondary = if (use24HourClock) ({ actions.onSetUse24HourClock(false) }) else null
    ) { actions.onSetUse24HourClock(!use24HourClock) }
    ConsoleToggleRow(
        title = "Use 24-Hour Clock",
        subtitle = if (use24HourClock) "Showing 24-hour time (e.g. 14:30) in the status HUD" else "Showing 12-hour time (e.g. 2:30 PM) — default",
        checked = use24HourClock,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetUse24HourClock(it)
        },
        isFocused = fClockFormat,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_clock_format_toggle")
    )

    // ── Bottom App Dock (Dual-Screen) ────────────────────────────────────────
    if (isDualScreenMode) {
        val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
            UiTokens.MIN_DOCK_SLOTS,
            UiTokens.MAX_DOCK_SLOTS
        )
        val dockEnabled = uiState.settings.bottomDockEnabled
        val autoHide = uiState.settings.autoHideBottomDock

        ConsoleSettingsSectionHeader(
            title = if (dockEnabled) "Bottom App Dock ($slotCount Shortcuts)" else "Bottom App Dock (Off)",
            subtitle = "Long-press or tap any slot on the bottom dock to pin or clear apps"
        )

        val fDockEnabled = focusScope.item(
            "dock_enabled", 50,
            meta = FocusedSettingsItemMeta(
                key = "dock_enabled",
                title = "Bottom Dock",
                description = "Show or hide the Bottom screen shortcut dock. When off, a discreet corner Apps button still opens your App Drawer.",
                currentValue = if (dockEnabled) "On" else "Off",
                kind = SettingsControlKind.TOGGLE,
                confirmLabel = "Toggle",
                secondaryLabel = if (!dockEnabled) "Reset" else null
            ),
            onSecondary = if (!dockEnabled) ({ actions.onSetBottomDockEnabled(true) }) else null
        ) { actions.onSetBottomDockEnabled(!dockEnabled) }
        ConsoleToggleRow(
            title = "Bottom Dock",
            subtitle = if (dockEnabled) "Quick-launch app shortcuts on Display 1" else "Hidden — corner Apps button remains available",
            checked = dockEnabled,
            onCheckedChange = { enabled ->
                actions.onTouchInput()
                actions.onSetBottomDockEnabled(enabled)
            },
            isFocused = fDockEnabled,
            confirmGlyph = glyphs.confirm,
            modifier = Modifier.testTag("settings_dock_enabled_toggle")
        )

        if (dockEnabled) {
            val fAutoHide = focusScope.item(
                "dock_auto_hide", 55,
                meta = FocusedSettingsItemMeta(
                    key = "dock_auto_hide",
                    title = "Auto-Hide App Bar",
                    description = "Fades out the bottom shortcut bar after 4s idle; swipe up or tap to reveal.",
                    currentValue = if (autoHide) "Auto-Hide" else "Always Visible",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle",
                    secondaryLabel = if (!autoHide) "Reset" else null
                ),
                onSecondary = if (!autoHide) ({ actions.onSetAutoHideBottomDock(true) }) else null
            ) { actions.onSetAutoHideBottomDock(!autoHide) }
            ConsoleToggleRow(
                title = "Auto-Hide App Bar",
                subtitle = if (autoHide) "Fades out after 4s idle" else "Always visible below companion cards",
                checked = autoHide,
                onCheckedChange = { enabled ->
                    actions.onTouchInput()
                    actions.onSetAutoHideBottomDock(enabled)
                },
                isFocused = fAutoHide,
                confirmGlyph = glyphs.confirm,
                modifier = Modifier.testTag("settings_dock_auto_hide_toggle")
            )

            val fSlotCount = focusScope.item(
                "dock_slot_count", 58,
                meta = FocusedSettingsItemMeta(
                    key = "dock_slot_count",
                    title = "Number of Shortcuts",
                    description = "Choose between ${UiTokens.MIN_DOCK_SLOTS} and ${UiTokens.MAX_DOCK_SLOTS} quick-launch app spots (default ${UiTokens.DEFAULT_DOCK_SLOTS}). Tap or long-press spots directly on the dock to edit them.",
                    currentValue = "$slotCount spots",
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "+1 Spot",
                    secondaryLabel = if (slotCount != DEFAULT_BOTTOM_DOCK_SLOT_COUNT) "Reset" else null
                ),
                onStep = { delta ->
                    val next = (slotCount + delta).coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS)
                    actions.onSetBottomDockSlotCount(next)
                },
                onSecondary = if (slotCount != DEFAULT_BOTTOM_DOCK_SLOT_COUNT) {
                    { actions.onSetBottomDockSlotCount(DEFAULT_BOTTOM_DOCK_SLOT_COUNT) }
                } else null
            ) {
                val next = if (slotCount >= UiTokens.MAX_DOCK_SLOTS) UiTokens.MIN_DOCK_SLOTS else slotCount + 1
                actions.onSetBottomDockSlotCount(next)
            }
            ConsoleStepperRow(
                title = "Number of Shortcuts",
                currentValue = "$slotCount spots",
                subtitle = "Edit individual pinned apps directly on the bottom dock (${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS})",
                isFocused = fSlotCount,
                secondaryBadgeLabel = if (slotCount != DEFAULT_BOTTOM_DOCK_SLOT_COUNT) "${glyphs.favorite} Reset" else null,
                onStep = { delta ->
                    actions.onTouchInput()
                    val next = (slotCount + delta).coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS)
                    actions.onSetBottomDockSlotCount(next)
                },
                modifier = Modifier.testTag("settings_dock_slot_count_stepper")
            )

            val dockSlots = uiState.settings.bottomDockPackages.take(slotCount)
            if (dockSlots.any { it.isNotBlank() }) {
                val confirmClearAll = {
                    onRequestConfirm(
                        SettingsConfirmRequest(
                            title = "Clear All App Shortcuts",
                            message = "Remove every pinned app shortcut from the bottom app bar?",
                            confirmLabel = "Clear All",
                            isDestructive = true,
                            onConfirm = actions.onClearAllBottomDockSlots
                        )
                    )
                }
                val fClearAll = focusScope.item(
                    "dock_clear_all", 78,
                    meta = FocusedSettingsItemMeta(
                        key = "dock_clear_all",
                        title = "Clear All App Shortcuts",
                        description = "Empties every shortcut spot on the bottom app bar.",
                        currentValue = "${dockSlots.count { it.isNotBlank() }} pinned",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Clear All"
                    )
                ) { confirmClearAll() }
                ConsoleActionRow(
                    title = "Clear All App Shortcuts",
                    subtitle = "Remove every pinned shortcut from the bottom bar",
                    icon = Icons.Rounded.Delete,
                    isFocused = fClearAll,
                    isDestructive = true,
                    actionBadgeLabel = "${glyphs.confirm} Clear All",
                    onClick = {
                        actions.onTouchInput()
                        confirmClearAll()
                    }
                )
            }
        }
    }

    // ── Accent Theme, Backdrop, Launch Motion & Idle AMOLED Protection ───────
    ConsoleSettingsSectionHeader(
        title = "Accent Theme, Backdrop & OLED Protection",
        subtitle = "Dynamic console/page signature colors, dual radial backdrop pools, and #000000 idle saver"
    )

    val currentAccentRaw = uiState.settings.fixedAccentHex
    val accentIdx = STEAMOS_ACCENT_OPTIONS.indexOfFirst { (hex, _) ->
        hex.equals(currentAccentRaw, ignoreCase = true)
    }.let { if (it >= 0) it else 0 }
    val currentAccentPair = STEAMOS_ACCENT_OPTIONS[accentIdx]
    val isDefaultAutoAccent = InfinityColors.isPerPageAuto(currentAccentRaw)
    val stepAccentOption: (Int) -> Unit = { delta ->
        val nextIdx = (accentIdx + delta).mod(STEAMOS_ACCENT_OPTIONS.size)
        actions.onSetFixedAccentHex(STEAMOS_ACCENT_OPTIONS[nextIdx].first)
    }
    val fAccentTheme = focusScope.item(
        "disp_accent_theme", 80,
        meta = FocusedSettingsItemMeta(
            key = "disp_accent_theme",
            title = "Accent Color Theme",
            description = "Auto adapts focus rings, pills, and ambient lighting to each console brand and page signature color, or lock a fixed Cool-Tech tone.",
            currentValue = currentAccentPair.second,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Next Theme",
            secondaryLabel = if (!isDefaultAutoAccent) "Reset Auto" else null
        ),
        onStep = stepAccentOption,
        onSecondary = if (!isDefaultAutoAccent) ({ actions.onSetFixedAccentHex(DEFAULT_STEAM_ACCENT_HEX) }) else null
    ) { stepAccentOption(1) }
    ConsoleStepperRow(
        title = "Accent Color Theme",
        subtitle = if (isDefaultAutoAccent) {
            "Per-console & per-page signature colors with dual-tone focus rings"
        } else {
            "Locked across all menus and shelves (${currentAccentPair.first})"
        },
        currentValue = currentAccentPair.second,
        isFocused = fAccentTheme,
        secondaryBadgeLabel = if (!isDefaultAutoAccent) "${glyphs.favorite} Auto" else null,
        onStep = { delta ->
            actions.onTouchInput()
            stepAccentOption(delta)
        },
        modifier = Modifier.testTag("settings_accent_color_stepper")
    )

    val dynBackdrop = uiState.settings.dynamicAccentEnabled
    val fDyn = focusScope.item(
        "disp_dynamic_accent", 82,
        meta = FocusedSettingsItemMeta(
            key = "disp_dynamic_accent",
            title = "Focused Cover Backdrop Blur",
            description = "Renders a soft deeply dimmed blur of the focused game cover behind grids and carousels.",
            currentValue = if (dynBackdrop) "On" else "Matte Slate Only",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!dynBackdrop) "Reset" else null
        ),
        onSecondary = if (!dynBackdrop) ({ actions.onSetDynamicAccentEnabled(true) }) else null
    ) { actions.onSetDynamicAccentEnabled(!dynBackdrop) }
    ConsoleToggleRow(
        title = "Focused Cover Backdrop Blur",
        subtitle = "Soft deeply dimmed blur of the highlighted game cover behind your shelf",
        checked = dynBackdrop,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetDynamicAccentEnabled(it)
        },
        isFocused = fDyn,
        confirmGlyph = glyphs.confirm
    )

    val zoomEnabled = uiState.settings.launchZoomAnimationEnabled
    val fZoom = focusScope.item(
        "disp_launch_zoom_anim", 86,
        meta = FocusedSettingsItemMeta(
            key = "disp_launch_zoom_anim",
            title = "Cover-Zoom Launch Ignition (350ms)",
            description = "Plays a snappy 350ms box-art zoom transition when launching a game. Turn off for instant 0ms handoff.",
            currentValue = if (zoomEnabled) "350ms Zoom" else "Instant (0ms)",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!zoomEnabled) "Reset" else null
        ),
        onSecondary = if (!zoomEnabled) ({ actions.onSetLaunchZoomAnimationEnabled(true) }) else null
    ) { actions.onSetLaunchZoomAnimationEnabled(!zoomEnabled) }
    ConsoleToggleRow(
        title = "Cover-Zoom Launch Ignition",
        subtitle = if (zoomEnabled) "Snappy 350ms cover-zoom transition before opening emulator" else "Instant 0ms launch handoff",
        checked = zoomEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetLaunchZoomAnimationEnabled(it)
        },
        isFocused = fZoom,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_launch_zoom_toggle")
    )

    val saverPresets = listOf(0, 2, 3, 5, 10)
    val curSaverIdx = saverPresets.indexOf(uiState.settings.amoledSaverTimeoutMinutes).let {
        if (it >= 0) it else 1
    }
    val saverLabel = if (uiState.settings.amoledSaverTimeoutMinutes <= 0) {
        "Off"
    } else {
        "After ${uiState.settings.amoledSaverTimeoutMinutes} min"
    }
    val stepSaver: (Int) -> Unit = { delta ->
        val next = saverPresets[(curSaverIdx + delta).mod(saverPresets.size)]
        actions.onSetAmoledSaverTimeoutMinutes(next)
    }
    val fSaver = focusScope.item(
        "disp_amoled_idle_saver", 90,
        meta = FocusedSettingsItemMeta(
            key = "disp_amoled_idle_saver",
            title = "Gentle OLED Idle Dim",
            description = "Gently dims both OLED screens after being left idle to save your display; wakes immediately on any button or tap.",
            currentValue = saverLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Cycle",
            secondaryLabel = if (uiState.settings.amoledSaverTimeoutMinutes != 2) "Reset" else null
        ),
        onStep = stepSaver,
        onSecondary = if (uiState.settings.amoledSaverTimeoutMinutes != 2) {
            { actions.onSetAmoledSaverTimeoutMinutes(2) }
        } else null
    ) { stepSaver(1) }
    ConsoleStepperRow(
        title = "Gentle OLED Idle Dim",
        subtitle = "Gently dims both OLED displays when idle (wake on any button or tap)",
        currentValue = saverLabel,
        isFocused = fSaver,
        secondaryBadgeLabel = if (uiState.settings.amoledSaverTimeoutMinutes != 2) "${glyphs.favorite} Reset" else null,
        onStep = { delta ->
            actions.onTouchInput()
            stepSaver(delta)
        },
        modifier = Modifier.testTag("settings_amoled_saver_stepper")
    )
}

@Composable
private fun SoundAndControlsTabMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val hapticView = LocalView.current

    // ── Controller Icons, Mapping & Vibration ────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Controller Icons, Mapping & Vibration",
        subtitle = "Button styles, Confirm/Back swap, thumbstick deadzone, and rumble strength"
    )

    val glyphStyles = ButtonGlyphStyle.entries
    val currentStyle = uiState.settings.buttonGlyphStyle
    val currentGlyphText = buttonGlyphMenuLabel(currentStyle)

    val fGlyph = focusScope.item(
        "ctrl_glyphs", 10,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_glyphs",
            title = "Button Icon Style",
            description = "Choose Android, Xbox, PlayStation, or Nintendo Switch button icons across every menu and prompt bar.",
            currentValue = currentGlyphText,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch",
            secondaryLabel = if (currentStyle != ButtonGlyphStyle.GENERIC) "Reset" else null
        ),
        onStep = { delta ->
            val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        },
        onSecondary = if (currentStyle != ButtonGlyphStyle.GENERIC) {
            { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.GENERIC) }
        } else null
    ) {
        val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + 1).mod(glyphStyles.size)]
        actions.onSetButtonGlyphStyle(next)
    }
    ConsoleStepperRow(
        title = "Button Icon Style",
        currentValue = currentGlyphText,
        subtitle = "Android, Xbox, PlayStation, or Nintendo Switch button caps",
        isFocused = fGlyph,
        secondaryBadgeLabel = if (currentStyle != ButtonGlyphStyle.GENERIC) "${glyphs.favorite} Reset" else null,
        onStep = { delta ->
            actions.onTouchInput()
            val next = glyphStyles[(glyphStyles.indexOf(currentStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        },
        modifier = Modifier.testTag("settings_glyph_family_stepper")
    )

    val swapAb = uiState.settings.swapConfirmBackButtons
    val fSwapAb = focusScope.item(
        "ctrl_swap_ab", 15,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_swap_ab",
            title = "Swap Confirm & Back (A ↔ B)",
            description = "Swaps what the bottom and right face buttons do without altering printed button icon positions.",
            currentValue = if (swapAb) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (swapAb) "Reset" else null
        ),
        onSecondary = if (swapAb) ({ actions.onSetSwapConfirmBackButtons(false) }) else null
    ) { actions.onSetSwapConfirmBackButtons(!swapAb) }
    ConsoleToggleRow(
        title = "Swap Confirm & Back (A ↔ B)",
        subtitle = "Swap physical Confirm and Back buttons",
        checked = swapAb,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetSwapConfirmBackButtons(it)
        },
        isFocused = fSwapAb,
        confirmGlyph = glyphs.confirm
    )

    val dzPresets = listOf(
        0.25f to "25% Hall-Effect",
        0.35f to "35% Sensitive",
        0.45f to "45% Responsive",
        0.55f to "55% Balanced",
        0.70f to "70% Relaxed"
    )
    val nearestIdx = dzPresets.indices.minByOrNull { i ->
        kotlin.math.abs(dzPresets[i].first - uiState.settings.analogDeadzone)
    } ?: 3
    val currentDz = dzPresets[nearestIdx]
    val isDefaultDz = kotlin.math.abs(currentDz.first - DEFAULT_ANALOG_DEADZONE) < 0.02f
    val fDeadzone = focusScope.item(
        "ctrl_deadzone", 20,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_deadzone",
            title = "Thumbstick Center Buffer",
            description = "Sets how far the left thumbstick must tilt before menu focus steps.",
            currentValue = currentDz.second,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Cycle",
            secondaryLabel = if (!isDefaultDz) "Reset" else null,
            deadzoneFraction = currentDz.first
        ),
        onStep = { delta ->
            val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
            actions.onSetAnalogDeadzone(next.first)
        },
        onSecondary = if (!isDefaultDz) ({ actions.onSetAnalogDeadzone(DEFAULT_ANALOG_DEADZONE) }) else null
    ) {
        val next = dzPresets[(nearestIdx + 1).mod(dzPresets.size)]
        actions.onSetAnalogDeadzone(next.first)
    }
    ConsoleStepperRow(
        title = "Thumbstick Center Buffer",
        currentValue = currentDz.second,
        subtitle = "Prevent accidental stick drift from 25% Hall-Effect to 70% Relaxed",
        isFocused = fDeadzone,
        secondaryBadgeLabel = if (!isDefaultDz) "${glyphs.favorite} Reset" else null,
        onStep = { delta ->
            actions.onTouchInput()
            val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
            actions.onSetAnalogDeadzone(next.first)
        }
    )

    val vibStrength = uiState.settings.hapticVibrationStrength.coerceIn(0f, 1f)
    var lastNonZeroVib by remember {
        mutableFloatStateOf(if (vibStrength > 0.01f) vibStrength else DEFAULT_HAPTIC_VIBRATION_STRENGTH)
    }
    LaunchedEffect(vibStrength) {
        if (vibStrength > 0.01f) lastNonZeroVib = vibStrength
    }
    val vibLabel = if (vibStrength <= 0.005f) "Off" else "${(vibStrength * 100f).roundToInt()}%"
    val isDefaultVib = kotlin.math.abs(vibStrength - DEFAULT_HAPTIC_VIBRATION_STRENGTH) < 0.02f
    val toggleVibMute = {
        val next = if (vibStrength > 0.005f) 0f else lastNonZeroVib.coerceIn(0.10f, 1f)
        actions.onSetHapticVibrationStrength(next)
        if (next > 0.005f) {
            ControllerFeedback.dispatchHapticTestBuzz(hapticView, next)
        }
    }
    val stepVibStrength: (Int) -> Unit = { delta ->
        val stepped = (((vibStrength + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - vibStrength) >= 0.001f) {
            actions.onSetHapticVibrationStrength(stepped)
            if (stepped > 0.005f) {
                ControllerFeedback.dispatchHapticTestBuzz(hapticView, stepped)
            }
        }
    }
    val fVibStrength = focusScope.item(
        "ctrl_haptic_strength", 25,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_haptic_strength",
            title = "Vibration Level",
            description = "Controls vibration intensity from 0% (Off) to 100% for menu navigation, selections, and boundary bumps.",
            currentValue = vibLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (vibStrength <= 0.005f) "Restore" else "Mute",
            secondaryLabel = if (!isDefaultVib) "Reset" else null
        ),
        onStep = stepVibStrength,
        onSecondary = if (!isDefaultVib) {
            {
                actions.onSetHapticVibrationStrength(DEFAULT_HAPTIC_VIBRATION_STRENGTH)
                ControllerFeedback.dispatchHapticTestBuzz(hapticView, DEFAULT_HAPTIC_VIBRATION_STRENGTH)
            }
        } else null
    ) { toggleVibMute() }
    ConsoleSliderRow(
        title = "Vibration Level",
        value = vibStrength,
        subtitle = "Adjust handheld rumble from 0% (Off) to 100%",
        leadingIcon = Icons.Rounded.Vibration,
        isFocused = fVibStrength,
        confirmGlyph = glyphs.confirm,
        onValueChange = { next ->
            actions.onTouchInput()
            actions.onSetHapticVibrationStrength(next)
            if (next > 0.005f) {
                ControllerFeedback.dispatchHapticTestBuzz(hapticView, next)
            }
        },
        onToggleMute = {
            actions.onTouchInput()
            toggleVibMute()
        },
        modifier = Modifier.testTag("settings_haptic_strength_slider")
    )

    // ── Menu Sound Effects & Background Music ────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Menu Sounds & Background Music",
        subtitle = "UI click sound profile, menu sound volume, and ambient background soundtrack"
    )

    val profiles = UiSoundProfile.entries
    val currentProfile = uiState.settings.uiSoundProfile
    val stepProfile: (Int) -> Unit = { delta ->
        val next = profiles[(profiles.indexOf(currentProfile) + delta).mod(profiles.size)]
        actions.onSetUiSoundProfile(next)
    }
    val fProfile = focusScope.item(
        "audio_sound_profile", 40,
        meta = FocusedSettingsItemMeta(
            key = "audio_sound_profile",
            title = "UI Sound Profile",
            description = "Choose between Subtle Tick directional watch ticks (default), soft Airy Sweep, Switch Crisp clicks, SteamOS Matte, or Warm Marimba.",
            currentValue = currentProfile.shortLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch",
            secondaryLabel = if (currentProfile != UiSoundProfile.SUBTLE_TICK) "Reset" else null
        ),
        onStep = stepProfile,
        onSecondary = if (currentProfile != UiSoundProfile.SUBTLE_TICK) {
            { actions.onSetUiSoundProfile(UiSoundProfile.SUBTLE_TICK) }
        } else null
    ) { stepProfile(1) }
    ConsoleStepperRow(
        title = "UI Sound Profile",
        currentValue = currentProfile.shortLabel,
        subtitle = "Subtle directional watch ticks (default), Airy Sweep, Switch Crisp, SteamOS, or Marimba",
        isFocused = fProfile,
        secondaryBadgeLabel = if (currentProfile != UiSoundProfile.SUBTLE_TICK) "${glyphs.favorite} Reset" else null,
        playStepSound = false,
        onStep = { delta ->
            actions.onTouchInput()
            stepProfile(delta)
        },
        modifier = Modifier.testTag("settings_ui_sound_profile_stepper")
    )

    val uiVol = uiState.settings.uiSoundVolume.coerceIn(0f, 1f)
    var lastNonZeroUiVol by remember {
        mutableFloatStateOf(if (uiVol > 0.01f) uiVol else DEFAULT_UI_SOUND_VOLUME)
    }
    LaunchedEffect(uiVol) {
        if (uiVol > 0.01f) lastNonZeroUiVol = uiVol
    }
    val uiVolLabel = if (uiVol <= 0.005f) "Off" else "${(uiVol * 100f).roundToInt()}%"
    val isDefaultUiVol = kotlin.math.abs(uiVol - DEFAULT_UI_SOUND_VOLUME) < 0.02f
    val toggleUiMute = {
        val next = if (uiVol > 0.005f) 0f else lastNonZeroUiVol.coerceIn(0.10f, 1f)
        actions.onSetUiSoundVolume(next)
    }
    val stepUiVol: (Int) -> Unit = { delta ->
        val stepped = (((uiVol + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - uiVol) >= 0.001f) {
            actions.onSetUiSoundVolume(stepped)
        }
    }
    val fUiVol = focusScope.item(
        "ctrl_ui_sound_volume", 50,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_ui_sound_volume",
            title = "Menu Sound Volume",
            description = "Adjusts menu navigation ticks and button confirmations from 0% (Off) to 100%.",
            currentValue = uiVolLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (uiVol <= 0.005f) "Unmute" else "Mute",
            secondaryLabel = if (!isDefaultUiVol) "Reset" else null
        ),
        onStep = stepUiVol,
        onSecondary = if (!isDefaultUiVol) ({ actions.onSetUiSoundVolume(DEFAULT_UI_SOUND_VOLUME) }) else null
    ) { toggleUiMute() }
    ConsoleSliderRow(
        title = "Menu Sound Volume",
        value = uiVol,
        subtitle = "Directional navigation ticks & confirmation cues (0% = Off)",
        leadingIcon = if (uiVol <= 0.005f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
        isFocused = fUiVol,
        confirmGlyph = glyphs.confirm,
        playStepSound = false,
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
    val isDefaultMusicVol = kotlin.math.abs(musicVol - DEFAULT_MUSIC_VOLUME) < 0.02f
    val toggleMusicMute = {
        val next = if (musicVol > 0.005f) 0f else lastNonZeroMusicVol.coerceIn(0.10f, 1f)
        actions.onSetMusicVolume(next)
    }
    val stepMusicVol: (Int) -> Unit = { delta ->
        val stepped = (((musicVol + delta * 0.10f) * 10f).roundToInt() / 10f).coerceIn(0f, 1f)
        if (kotlin.math.abs(stepped - musicVol) >= 0.001f) {
            actions.onSetMusicVolume(stepped)
        }
    }
    val fMusicVol = focusScope.item(
        "ctrl_music_volume", 60,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_music_volume",
            title = "Background Music Volume",
            description = "Adjusts menu background music from 0% (Off) to 100%. Softens in Settings, fades out after 2m idle, and silences immediately in games.",
            currentValue = musicVolLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = if (musicVol <= 0.005f) "Unmute" else "Mute",
            secondaryLabel = if (!isDefaultMusicVol) "Reset" else null
        ),
        onStep = stepMusicVol,
        onSecondary = if (!isDefaultMusicVol) ({ actions.onSetMusicVolume(DEFAULT_MUSIC_VOLUME) }) else null
    ) { toggleMusicMute() }
    ConsoleSliderRow(
        title = "Background Music Volume",
        value = musicVol,
        subtitle = "0% turns music off • Silences immediately on game launch & when apps play audio",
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

    SettingsMusicSourceSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs
    )
}

@Composable
private fun SystemTabMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    // ── Gameplay Behavior ────────────────────────────────────────────────────
    ConsoleSettingsSectionHeader(
        title = "Gameplay Behavior",
        subtitle = "Control safety prompts when launching or switching between running games"
    )

    val confirmSwitch = uiState.settings.confirmGameSwitch
    val fConfirmSwitch = focusScope.item(
        "sys_confirm_game_switch", 10,
        meta = FocusedSettingsItemMeta(
            key = "sys_confirm_game_switch",
            title = "Ask Before Switching Running Games",
            description = "Shows a safety prompt whenever you open a new game while another game is already running (even inside the same emulator), so you don't lose unsaved progress.",
            currentValue = if (confirmSwitch) "Always Ask" else "Switch Directly",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            secondaryLabel = if (!confirmSwitch) "Reset" else null
        ),
        onSecondary = if (!confirmSwitch) ({ actions.onSetConfirmGameSwitch(true) }) else null
    ) { actions.onSetConfirmGameSwitch(!confirmSwitch) }
    ConsoleToggleRow(
        title = "Ask Before Switching Running Games",
        subtitle = "Always warn before replacing a running game (including inside the same emulator)",
        checked = confirmSwitch,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetConfirmGameSwitch(it)
        },
        isFocused = fConfirmSwitch,
        confirmGlyph = glyphs.confirm,
        modifier = Modifier.testTag("settings_confirm_game_switch_toggle")
    )

    // ── Library & BIOS Health Doctor ─────────────────────────────────────────
    SettingsLibraryHealthDoctorSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs,
        accent = accent,
        onRequestConfirm = onRequestConfirm
    )

    // ── System Hubs, Backups, Permissions & Diagnostics ──────────────────────
    ConsoleSettingsSectionHeader(
        title = "Backups, Permissions, Setup Guide & Logs",
        subtitle = "Dedicated subpages keep rare tools tidy and easy to reach"
    )

    val backupsBadge = "${uiState.collections.size} collections"
    val fBackups = focusScope.item(
        "sys_open_backups", 100,
        meta = FocusedSettingsItemMeta(
            key = "sys_open_backups",
            title = "Backups & Save Vault",
            description = "Export or restore portable Infinity settings backups and manage your Save File .ZIP Vault.",
            currentValue = backupsBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open"
        )
    ) { actions.onSelectSubcategory(SettingsSubcategory.SYSTEM_BACKUPS) }
    ConsoleActionRow(
        title = "Backups & Save Vault",
        subtitle = "Portable settings backup, Save File .ZIP Vault, and custom save folders",
        valueBadge = backupsBadge,
        icon = Icons.Rounded.Upload,
        isFocused = fBackups,
        actionBadgeLabel = "${glyphs.confirm} Open",
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.SYSTEM_BACKUPS)
        },
        modifier = Modifier.testTag("settings_open_backups_btn")
    )

    val perms = uiState.systemPermissions
    val permBadge = "${perms.grantedCount}/${perms.totalCount} Allowed"
    val fPerms = focusScope.item(
        "sys_open_permissions", 110,
        meta = FocusedSettingsItemMeta(
            key = "sys_open_permissions",
            title = "Permissions & Default Home",
            description = "Manage Full Folder Access, Default Home screen role, Play Time Tracking, Notifications, and Background Battery.",
            currentValue = permBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open"
        )
    ) { actions.onSelectSubcategory(SettingsSubcategory.SYSTEM_PERMISSIONS) }
    ConsoleActionRow(
        title = "Permissions & Default Home",
        subtitle = "Full Folder Access, Default Home role, playtime tracking & battery permissions",
        valueBadge = permBadge,
        icon = Icons.Rounded.Security,
        isFocused = fPerms,
        actionBadgeLabel = "${glyphs.confirm} Open",
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.SYSTEM_PERMISSIONS)
        },
        modifier = Modifier.testTag("settings_open_permissions_btn")
    )

    if (!uiState.settings.isDestructiveActionsLocked) {
        val confirmWizardReset = {
            onRequestConfirm(
                SettingsConfirmRequest(
                    title = "Reset & Re-run Setup Guide",
                    message = "Restore starting folder paths and reopen the 8-step Setup Guide from Step 1?",
                    confirmLabel = "Re-run Guide",
                    isDestructive = true,
                    onConfirm = actions.onResetAndRerunWizard
                )
            )
        }
        val fResetWizard = focusScope.item(
            "disp_reset_wizard", 130,
            meta = FocusedSettingsItemMeta(
                key = "disp_reset_wizard",
                title = "Reset & Re-run Setup Guide",
                description = "Resets Setup Guide choices back to starting defaults and reopens Step 1.",
                currentValue = "8-Step Guide",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Re-run"
            )
        ) { confirmWizardReset() }
        ConsoleActionRow(
            title = "Reset & Re-run Setup Guide",
            subtitle = "Restore default folders (/storage/emulated/0/Infinity Launcher) and start Step 1",
            valueBadge = "Steps 1–8",
            icon = Icons.Rounded.RestartAlt,
            isFocused = fResetWizard,
            actionBadgeLabel = "${glyphs.confirm} Start",
            onClick = {
                actions.onTouchInput()
                confirmWizardReset()
            }
        )
    }

    val aboutBadge = "v${BuildConfig.VERSION_NAME} • ${uiState.diagnosticLogs.size} logs"
    val fAbout = focusScope.item(
        "sys_open_about_logs", 140,
        meta = FocusedSettingsItemMeta(
            key = "sys_open_about_logs",
            title = "About & Diagnostics Logs",
            description = "View app version, device health summary, and browse or export password-free diagnostic logs.",
            currentValue = aboutBadge,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open"
        )
    ) { actions.onSelectSubcategory(SettingsSubcategory.ABOUT_OVERVIEW) }
    ConsoleActionRow(
        title = "About & Diagnostics Logs",
        subtitle = "Version summary, hardware status, and redacted help report (.txt) export",
        valueBadge = aboutBadge,
        icon = Icons.Rounded.Info,
        isFocused = fAbout,
        actionBadgeLabel = "${glyphs.confirm} Open",
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.ABOUT_OVERVIEW)
        },
        modifier = Modifier.testTag("settings_open_about_logs_btn")
    )
}

@Composable
private fun SystemBackupsSubpage(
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
        title = "Portable Settings & Library Backup",
        subtitle = "Cross-device portable JSON ($platformOverrideCount console setups & ${uiState.collections.size} collections • no passwords)"
    )

    val fExport = focusScope.item(
        "sys_backup_export", 10,
        meta = FocusedSettingsItemMeta(
            key = "sys_backup_export",
            title = "Save Backup File",
            description = "Saves your settings, collections, favorites, backlog tags, playtime, and dock shortcuts into a portable cross-device file (passwords excluded).",
            currentValue = "${uiState.collections.size} collections",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Save"
        )
    ) { actions.onExportBackup() }
    ConsoleActionRow(
        title = "Save Backup File",
        subtitle = "Export portable cross-device setup, collections, favorites & playtime",
        icon = Icons.Rounded.Upload,
        isFocused = fExport,
        actionBadgeLabel = "${glyphs.confirm} Save",
        onClick = {
            actions.onTouchInput()
            actions.onExportBackup()
        },
        modifier = Modifier.testTag("settings_backup_export_btn")
    )

    val confirmImport = {
        onRequestConfirm(
            SettingsConfirmRequest(
                title = "Restore Backup File",
                message = "Pick a saved backup file to restore settings, dock shortcuts, collections, and match games across Internal or SD paths?",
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
            description = "Restores settings and matches game stats across devices by platform + filename even if SD card IDs changed.",
            currentValue = "Pick File",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Restore"
        )
    ) { confirmImport() }
    ConsoleActionRow(
        title = "Restore Backup File",
        subtitle = "Restore portable backup and match games across Internal or SD storage",
        icon = Icons.Rounded.Download,
        isFocused = fImport,
        actionBadgeLabel = "${glyphs.confirm} Restore",
        onClick = {
            actions.onTouchInput()
            confirmImport()
        },
        modifier = Modifier.testTag("settings_backup_import_btn")
    )

    SettingsSaveVaultSection(
        uiState = uiState,
        actions = actions,
        focusScope = focusScope,
        glyphs = glyphs,
        onRequestConfirm = onRequestConfirm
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
            description = "Makes Infinity your main home screen so pressing Home restores both displays cleanly.",
            isGranted = perms.defaultHomeLauncher,
            icon = Icons.Rounded.Home,
            onAction = actions.onRequestDefaultHomeRole
        ),
        PermissionEntrySpec(
            key = "perm_usage_stats",
            order = 30,
            title = "Play Time Tracking",
            required = false,
            description = "Helps Infinity measure how long you play each game and notice when an emulator closes.",
            isGranted = perms.usageStatsAccess,
            icon = Icons.Rounded.QueryStats,
            onAction = actions.onRequestUsageStatsPermission
        ),
        PermissionEntrySpec(
            key = "perm_notifications",
            order = 40,
            title = "Alerts & Progress",
            required = false,
            description = "Shows progress alerts while games or artwork download in the background.",
            isGranted = perms.notifications,
            icon = Icons.Rounded.Notifications,
            onAction = actions.onRequestNotificationPermission
        ),
        PermissionEntrySpec(
            key = "perm_battery",
            order = 50,
            title = "Run Freely in Background",
            required = false,
            description = "Stops Android from pausing background downloads or putting Display 1 to sleep.",
            isGranted = perms.unrestrictedBattery,
            icon = Icons.Rounded.BatteryChargingFull,
            onAction = actions.onRequestUnrestrictedBattery
        )
    )

    val requiredItems = items.filter { it.required }
    val optionalItems = items.filterNot { it.required }

    ConsoleSettingsSectionHeader(
        title = "Required Permission",
        subtitle = "${perms.grantedCount}/${perms.totalCount} allowed"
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
                currentValue = "Required • $statusLabel",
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
        title = "Recommended Permissions",
        subtitle = "Default Home launcher role, playtime tracking, transfer alerts, and background reliability"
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
    val tagText = if (entry.required) "Required" else "Optional"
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
        restingHaloAlpha = if (entry.isGranted) 0.14f else 0f,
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
    val cardShape = RoundedCornerShape(14.dp)
    val dimAlpha by animateFloatAsState(
        targetValue = if (activeOrFocused) 1f else 0.80f,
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
        restingHaloAlpha = if (isSelected) 0.10f else 0f,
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
                    .height(108.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InfinityColors.ObsidianContainer,
                                InfinityColors.ObsidianBase
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                AynHandheldModeIllustration(
                    isDualThor = isDualThor,
                    isActiveOrFocused = isSelected,
                    accentColor = InfinityColors.SteamCoolBlue,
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
                    fontWeight = FontWeight.Bold,
                    color = InfinityColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                InfinityPillBadge(
                    text = when {
                        isSelected -> "Active"
                        activeFocus -> "$confirmGlyph Use"
                        else -> "Select"
                    },
                    accent = when {
                        isSelected -> InfinityColors.EnabledGreen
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
                color = if (activeFocus || isSelected) accent else InfinityColors.TextSecondary,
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
