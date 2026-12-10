package com.infinityfe.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.prefs.ButtonGlyphGeneration
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleScrollIndicatorsBox
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.components.InfinityBrandMark
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.InfinityStylizedWordmark
import com.infinityfe.app.ui.components.formatPlaytime
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.buttonGlyphGenerationMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.CYBERPUNK_THEME_SWATCHES
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.theme.UiTokens
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun SettingsExpandedSubmenuPane(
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
            .neonAmbientBackdrop(accent, secondaryAccent = InfinityColors.SettingsSecondary)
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
                SettingsSubcategory.ESDE_MEDIA_IMPORT,
                SettingsSubcategory.CONSOLE_FOLDER_GROUPING,
                SettingsSubcategory.STORAGE_ACCESS_GRANT,
                SettingsSubcategory.SCRAPE_MISSING_COVERS,
                SettingsSubcategory.RESCRAPE_FULL_LIBRARY,
                SettingsSubcategory.SYSTEM_ROM_COUNTS,
                SettingsSubcategory.COLLECTIONS_FAVORITES,
                SettingsSubcategory.DETECTED_RETROARCH_CORES,
                SettingsSubcategory.STANDALONE_EMULATOR_APPS,
                SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD,
                SettingsSubcategory.RESET_CONSOLE_OVERRIDES,
                SettingsSubcategory.DECK_DENSITY_SCALING,
                SettingsSubcategory.DOCK_AUTO_HIDE,
                SettingsSubcategory.DOCK_SLOT_COUNT,
                SettingsSubcategory.DOCK_CLEAR_SHORTCUTS,
                SettingsSubcategory.BUTTON_ERA_STYLE,
                SettingsSubcategory.HAPTIC_FEEDBACK,
                SettingsSubcategory.CONTROLLER_SHORTCUTS,
                SettingsSubcategory.FIXED_NEON_PRESETS,
                SettingsSubcategory.CARD_LIST_DENSITY,
                SettingsSubcategory.TYPOGRAPHY_BRAND_MARK,
                SettingsSubcategory.CLAMSHELL_PREVIEW,
                SettingsSubcategory.SCREEN_LAUNCH_RULES,
                SettingsSubcategory.REFRESH_INSTALLED_APPS -> {
                    ExpandedCoreSetupMenus(
                        subcategory = subcategory,
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        accent = accent,
                        onRequestConfirm = onRequestConfirm
                    )
                }

                else -> {
                    ExpandedServicesAndSystemMenus(
                        subcategory = subcategory,
                        uiState = uiState,
                        actions = actions,
                        focusScope = focusScope,
                        glyphs = glyphs,
                        accent = accent,
                        onRequestConfirm = onRequestConfirm
                    )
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
private fun ExpandedCoreSetupMenus(
    subcategory: SettingsSubcategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color,
    onRequestConfirm: (SettingsConfirmRequest) -> Unit
) {
    when (subcategory) {
        // ── Category 1: Game Folders & Storage ──────────────────────────────────
        SettingsSubcategory.ESDE_MEDIA_IMPORT -> {
            val mediaPath = formatReadableStoragePath(
                uiState.settings.mediaRootPath,
                uiState.settings.mediaRootTreeUri,
                "Infinity's built-in artwork folder"
            )
            ConsoleSettingsSectionHeader(
                title = "Use Existing Artwork & Game Info",
                subtitle = "Automatically reuse box art, screenshots, and game descriptions already saved in your folders"
            )
            val fToggle = focusScope.item(
                "lib_auto_import", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_auto_import",
                    title = "Auto-Import Local Artwork",
                    description = "Reads saved pictures and game info from your folders automatically during scans.",
                    currentValue = if (uiState.settings.autoImportLocalMedia) "Enabled" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
            ConsoleToggleRow(
                title = "Auto-Import Saved Artwork",
                subtitle = "Reuses local covers, banners, and descriptions without downloading them again",
                checked = uiState.settings.autoImportLocalMedia,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetAutoImportLocalMedia(it)
                },
                isFocused = fToggle,
                confirmGlyph = glyphs.confirm
            )
            val fPick = focusScope.item(
                "lib_media_root", 20,
                meta = FocusedSettingsItemMeta(
                    key = "lib_media_root",
                    title = "Saved Artwork Folder",
                    description = "Pick an existing folder where your game covers and screenshots are already saved.",
                    currentValue = mediaPath,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Browse"
                )
            ) { actions.onPickMediaRootTree() }
            ConsoleActionRow(
                title = "Choose Artwork Folder",
                subtitle = mediaPath,
                valueBadge = if (uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null) "Custom" else "Default",
                icon = Icons.Rounded.PhotoLibrary,
                isFocused = fPick,
                actionBadgeLabel = "${glyphs.confirm} Browse",
                onClick = {
                    actions.onTouchInput()
                    actions.onPickMediaRootTree()
                }
            )
        }

        SettingsSubcategory.CONSOLE_FOLDER_GROUPING -> {
            ConsoleSettingsSectionHeader(
                title = "Console Folder Layout",
                subtitle = "Match console subfolders inside your main games folder and set custom folders"
            )
            val fSorted = focusScope.item(
                "lib_sorted_consoles", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_sorted_consoles",
                    title = "Use Sorted Console Subfolders",
                    description = "Looks for standard console subfolders (like snes, gba, nds, ps2) inside your main games folder.",
                    currentValue = if (uiState.settings.useSortedConsolesFolder) "Sorted" else "Direct Folder",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetUseSortedConsolesFolder(!uiState.settings.useSortedConsolesFolder) }
            ConsoleToggleRow(
                title = "Use Sorted Console Subfolders",
                subtitle = "Finds standard console folders (snes, gba, nds, gc, ps2) under your main folder",
                checked = uiState.settings.useSortedConsolesFolder,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetUseSortedConsolesFolder(it)
                },
                isFocused = fSorted,
                confirmGlyph = glyphs.confirm
            )
            val overrideCount = uiState.platforms.count {
                it.platform.customFolderPath != null || it.platform.customTreeUri != null
            }
            val fOpenOverrides = focusScope.item(
                "lib_sub_platform_folders", 20,
                meta = FocusedSettingsItemMeta(
                    key = "lib_sub_platform_folders",
                    title = "Open Per-Console Folders",
                    description = "Jump straight to the full console list to check or pick custom folders for any console.",
                    currentValue = "$overrideCount custom folders",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Open"
                )
            ) { actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS) }
            ConsoleActionRow(
                title = "Manage Per-Console Folders",
                subtitle = "$overrideCount consoles currently use a custom folder",
                valueBadge = "$overrideCount Custom",
                icon = Icons.Rounded.FolderCopy,
                isFocused = fOpenOverrides,
                actionBadgeLabel = "${glyphs.confirm} Open",
                onClick = {
                    actions.onTouchInput()
                    actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS)
                }
            )
        }

        SettingsSubcategory.STORAGE_ACCESS_GRANT -> {
            val granted = uiState.systemPermissions.allFilesAccess
            ConsoleSettingsSectionHeader(
                title = "Full Folder Access",
                subtitle = "Needed for fast scanning of device storage and SD card game folders"
            )
            val fGrant = focusScope.item(
                "perm_all_files", 10,
                meta = FocusedSettingsItemMeta(
                    key = "perm_all_files",
                    title = "Full Folder Access",
                    description = "Recommended on AYN Thor so Infinity can find your games, saves, and system files quickly.",
                    currentValue = if (granted) "Allowed" else "Needed",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = if (granted) "Manage" else "Allow"
                )
            ) { actions.onRequestAllFilesAccess() }
            ConsoleActionRow(
                title = "Full Folder Access Permission",
                subtitle = if (granted) "Allowed — fast folder scanning and local artwork discovery active" else "Not allowed — tap to let Infinity read your game folders directly",
                valueBadge = if (granted) "Allowed" else "Allow Now",
                icon = Icons.Rounded.Lock,
                isFocused = fGrant,
                actionBadgeLabel = "${glyphs.confirm} ${if (granted) "Manage" else "Allow"}",
                onClick = {
                    actions.onTouchInput()
                    actions.onRequestAllFilesAccess()
                }
            )
            val fPick = focusScope.item(
                "lib_rom_root", 20,
                meta = FocusedSettingsItemMeta(
                    key = "lib_rom_root",
                    title = "Choose Main Games Folder",
                    description = "Pick your main games folder using your device's folder picker.",
                    currentValue = formatReadableStoragePath(uiState.settings.romRootPath, uiState.settings.romRootTreeUri, "Not set"),
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Browse"
                )
            ) { actions.onPickRomRootTree() }
            ConsoleActionRow(
                title = "Choose Main Games Folder",
                subtitle = formatReadableStoragePath(uiState.settings.romRootPath, uiState.settings.romRootTreeUri, "No games folder picked yet"),
                icon = Icons.Rounded.FolderOpen,
                isFocused = fPick,
                actionBadgeLabel = "${glyphs.confirm} Browse",
                onClick = {
                    actions.onTouchInput()
                    actions.onPickRomRootTree()
                }
            )
        }

        // ── Category 2: Library & Scanning ─────────────────────────────────────
        SettingsSubcategory.SCRAPE_MISSING_COVERS,
        SettingsSubcategory.RESCRAPE_FULL_LIBRARY -> {
            val isMissingMode = subcategory == SettingsSubcategory.SCRAPE_MISSING_COVERS
            val missingCount = remember(uiState.allGames) {
                uiState.allGames.count { it.coverArtPath.isNullOrBlank() && it.heroArtPath.isNullOrBlank() }
            }
            ConsoleSettingsSectionHeader(
                title = if (isMissingMode) "Download Missing Covers" else "Refresh All Artwork",
                subtitle = "$missingCount games need box art out of ${uiState.allGamesCount} total games"
            )
            if (uiState.scrapeProgress.isScraping) {
                InfinityCard(accent = accent, isHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    }
                }
                val fCancel = focusScope.item(
                    "lib_scrape_cancel", 10,
                    meta = FocusedSettingsItemMeta(
                        key = "lib_scrape_cancel",
                        title = "Stop Artwork Download",
                        description = "Stops downloading box art right now.",
                        currentValue = "Running",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Stop"
                    )
                ) { actions.onCancelBatchScrape() }
                ConsoleActionRow(
                    title = "Stop Artwork Download",
                    subtitle = "Stop downloading box art in the background",
                    icon = Icons.Rounded.Delete,
                    isFocused = fCancel,
                    isDestructive = true,
                    actionBadgeLabel = "${glyphs.confirm} Stop",
                    onClick = {
                        actions.onTouchInput()
                        actions.onCancelBatchScrape()
                    }
                )
            } else {
                val fStart = focusScope.item(
                    key = if (isMissingMode) "lib_scrape_missing" else "lib_scrape_all",
                    order = 10,
                    meta = FocusedSettingsItemMeta(
                        key = if (isMissingMode) "lib_scrape_missing" else "lib_scrape_all",
                        title = if (isMissingMode) "Download Missing Covers Only" else "Refresh Entire Library Artwork",
                        description = if (isMissingMode) {
                            "Finds box art, logos, and game info only for games that don't have artwork yet."
                        } else {
                            "Refreshes box art and game info for every game in your library."
                        },
                        currentValue = if (isMissingMode) "$missingCount missing" else "${uiState.allGamesCount} games",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Start"
                    )
                ) { actions.onTriggerBatchScrape(isMissingMode) }
                ConsoleActionRow(
                    title = if (isMissingMode) "Download Missing Covers Only" else "Refresh All Library Artwork",
                    subtitle = if (isMissingMode) "$missingCount games currently need box art" else "Recheck artwork for all ${uiState.allGamesCount} games",
                    valueBadge = if (isMissingMode) "$missingCount Missing" else "Full Refresh",
                    icon = Icons.Rounded.PhotoLibrary,
                    isFocused = fStart,
                    actionBadgeLabel = "${glyphs.confirm} Start",
                    onClick = {
                        actions.onTouchInput()
                        actions.onTriggerBatchScrape(isMissingMode)
                    }
                )
            }
        }

        SettingsSubcategory.SYSTEM_ROM_COUNTS -> {
            val populated = remember(uiState.platforms) {
                uiState.platforms.filter { it.gameCount > 0 }.sortedByDescending { it.gameCount }
            }
            ConsoleSettingsSectionHeader(
                title = "Consoles & Game Counts",
                subtitle = "${uiState.allGamesCount} total games found across ${populated.size} consoles"
            )
            val fScan = focusScope.item(
                "lib_scan_incremental", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_scan_incremental",
                    title = "Refresh Game List",
                    description = "Checks all console folders for newly added games.",
                    currentValue = "${uiState.allGamesCount} games",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Scan"
                )
            ) { actions.onTriggerScan() }
            ConsoleActionRow(
                title = "Quick Scan Library",
                subtitle = "Update console counts by looking for newly added games",
                icon = Icons.Rounded.Refresh,
                isFocused = fScan,
                actionBadgeLabel = "${glyphs.confirm} Scan",
                onClick = {
                    actions.onTouchInput()
                    actions.onTriggerScan()
                }
            )
            if (populated.isEmpty()) {
                ExpandedStatRow("Consoles With Games", "0 (pick your Main Games Folder first)", accent)
            } else {
                populated.take(16).forEachIndexed { idx, pwc ->
                    val fRow = focusScope.item(
                        "sys_count_${pwc.platform.id}", 20 + idx,
                        meta = FocusedSettingsItemMeta(
                            key = "sys_count_${pwc.platform.id}",
                            title = pwc.platform.displayName,
                            description = "Press ${glyphs.confirm} to check or change this console's folder.",
                            currentValue = "${pwc.gameCount} games",
                            kind = SettingsControlKind.ACTION,
                            confirmLabel = "Folders"
                        )
                    ) { actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS) }
                    ExpandedStatRow(
                        label = pwc.platform.displayName,
                        value = "${pwc.gameCount} games",
                        accent = accent,
                        isFocused = fRow
                    )
                }
            }
        }

        SettingsSubcategory.COLLECTIONS_FAVORITES -> {
            val favCount = remember(uiState.allGames) { uiState.allGames.count { it.isFavorite } }
            val recentCount = remember(uiState.allGames) { uiState.allGames.count { it.lastPlayedAt > 0L } }
            val totalPlay = remember(uiState.allGames) { uiState.allGames.sumOf { it.playtimeSeconds } }
            ConsoleSettingsSectionHeader(
                title = "Lists, Favorites & Play Time",
                subtitle = "${uiState.collections.size} custom lists • $favCount favorites • $recentCount played"
            )
            val fCol = focusScope.item(
                "lib_col_summary", 10,
                meta = FocusedSettingsItemMeta(
                    key = "lib_col_summary",
                    title = "Favorites & Lists Summary",
                    description = "Save a backup file of all your custom game lists, favorites, and play time.",
                    currentValue = "${uiState.collections.size} lists • $favCount favorites",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Save Backup"
                )
            ) { actions.onExportBackup() }
            ConsoleActionRow(
                title = "Save Lists & Favorites Backup",
                subtitle = "Saves ${uiState.collections.size} custom lists, $favCount favorites & ${formatPlaytime(totalPlay)} played",
                icon = Icons.Rounded.AutoAwesome,
                isFocused = fCol,
                actionBadgeLabel = "${glyphs.confirm} Save",
                onClick = {
                    actions.onTouchInput()
                    actions.onExportBackup()
                }
            )
            ExpandedStatRow("Favorite Games", "$favCount games", accent)
            ExpandedStatRow("Custom Game Lists", "${uiState.collections.size} lists", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Total Play Time", formatPlaytime(totalPlay), InfinityColors.RaAccent)
            uiState.collections.take(8).forEach { col ->
                ExpandedStatRow("List: ${col.collection.name}", "${col.gameCount} games", accent)
            }
        }

        // ── Category 3: Game Players ───────────────────────────────────────────
        SettingsSubcategory.DETECTED_RETROARCH_CORES -> {
            val scan = uiState.emulatorScanResult
            ConsoleSettingsSectionHeader(
                title = "Found RetroArch Game Players",
                subtitle = "${scan.detectedCoreCount} built-in players found across ${scan.retroArchPackages.size} RetroArch app(s)"
            )
            val fRescan = focusScope.item(
                "emu_auto_detect", 10,
                meta = FocusedSettingsItemMeta(
                    key = "emu_auto_detect",
                    title = "Scan Built-In Players",
                    description = "Looks on your device for RetroArch game players and matches them automatically.",
                    currentValue = "${scan.detectedCoreCount} players",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Scan"
                )
            ) { actions.onAutoDetectEmulators() }
            ConsoleActionRow(
                title = if (uiState.isScanningEmulators) "Finding Players..." else "Find & Match RetroArch Players",
                subtitle = scan.retroArchPackages.joinToString(", ").ifBlank { "RetroArch not found on this device yet" },
                valueBadge = "${scan.detectedCoreCount} Players",
                icon = Icons.Rounded.Memory,
                isFocused = fRescan,
                enabled = !uiState.isScanningEmulators,
                actionBadgeLabel = "${glyphs.confirm} Scan",
                onClick = {
                    actions.onTouchInput()
                    actions.onAutoDetectEmulators()
                }
            )
            if (scan.detectedCores.isEmpty()) {
                ExpandedStatRow("RetroArch Players", "None found yet (install RetroArch and download players inside it)", InfinityColors.Warning)
            } else {
                scan.detectedCores.take(18).forEach { core ->
                    ExpandedStatRow(core.displayName, core.coreFileName, accent)
                }
            }
        }

        SettingsSubcategory.STANDALONE_EMULATOR_APPS -> {
            val scan = uiState.emulatorScanResult
            ConsoleSettingsSectionHeader(
                title = "Installed Game Player Apps",
                subtitle = "${scan.detectedStandaloneCount} game player apps found on this device"
            )
            val fRescan = focusScope.item(
                "emu_auto_detect", 10,
                meta = FocusedSettingsItemMeta(
                    key = "emu_auto_detect",
                    title = "Scan Game Player Apps",
                    description = "Checks which installed apps can open your games (like Azahar, melonDS, Dolphin, NetherSX2, DuckStation, and PPSSPP).",
                    currentValue = "${scan.detectedStandaloneCount} apps",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Scan"
                )
            ) { actions.onAutoDetectEmulators() }
            ConsoleActionRow(
                title = "Rescan Game Player Apps",
                subtitle = "${scan.detectedStandaloneCount} game apps ready to assign",
                icon = Icons.Rounded.SportsEsports,
                isFocused = fRescan,
                enabled = !uiState.isScanningEmulators,
                actionBadgeLabel = "${glyphs.confirm} Scan",
                onClick = {
                    actions.onTouchInput()
                    actions.onAutoDetectEmulators()
                }
            )
            if (scan.detectedStandaloneApps.isEmpty()) {
                ExpandedStatRow("Game Player Apps", "None found yet", InfinityColors.TextMuted)
            } else {
                scan.detectedStandaloneApps.forEach { app ->
                    ExpandedStatRow(
                        label = app.displayName + if (app.usesDualScreen) " [Dual]" else "",
                        value = app.packageName,
                        accent = if (app.usesDualScreen) InfinityColors.DownloadsAccent else accent
                    )
                }
            }
        }

        SettingsSubcategory.DUAL_SCREEN_EMULATOR_YIELD -> {
            ConsoleSettingsSectionHeader(
                title = "Two-Screen Game Handoff",
                subtitle = "Step aside on the bottom screen when DS, 3DS, or Wii U games start"
            )
            val fYield = focusScope.item(
                "disp_auto_yield", 10,
                meta = FocusedSettingsItemMeta(
                    key = "disp_auto_yield",
                    title = "Step Aside Automatically",
                    description = "Hides the bottom companion automatically for melonDS, Azahar, DraStic, and Cemu so the game uses both screens.",
                    currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "Enabled" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
            ConsoleToggleRow(
                title = "Step Aside for Two-Screen Consoles",
                subtitle = "Gives the bottom screen directly to DS, 3DS, and Wii U games",
                checked = uiState.settings.autoYieldDualScreenEmulators,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetAutoYieldDualScreenEmulators(it)
                },
                isFocused = fYield,
                confirmGlyph = glyphs.confirm
            )
        }

        SettingsSubcategory.RESET_CONSOLE_OVERRIDES -> {
            val overrideCount = remember(uiState.platforms) {
                uiState.platforms.count { it.platform.defaultEmulatorId != null }
            }
            ConsoleSettingsSectionHeader(
                title = "Reset Custom Player Picks",
                subtitle = "$overrideCount consoles currently use a custom player pick"
            )
            val confirmResetAll = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Reset All Player Picks",
                        message = "Clear all $overrideCount custom player picks and switch every console back to automatic matching?",
                        confirmLabel = "Reset Picks",
                        isDestructive = true,
                        onConfirm = actions.onResetAllPlatformEmulatorOverrides
                    )
                )
            }
            val fReset = focusScope.item(
                "emu_reset_all_overrides", 10,
                meta = FocusedSettingsItemMeta(
                    key = "emu_reset_all_overrides",
                    title = "Reset All Player Picks",
                    description = "Clears every manual console player choice and returns to automatic matching.",
                    currentValue = "$overrideCount picks",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Reset"
                )
            ) { confirmResetAll() }
            ConsoleActionRow(
                title = "Clear All Custom Player Picks",
                subtitle = "Switch all consoles back to automatic game player matching",
                valueBadge = "$overrideCount Active",
                icon = Icons.Rounded.RestartAlt,
                isFocused = fReset,
                enabled = overrideCount > 0,
                isDestructive = true,
                actionBadgeLabel = "${glyphs.confirm} Reset",
                onClick = {
                    actions.onTouchInput()
                    confirmResetAll()
                }
            )
        }

        // ── Category 4: Display & Dual-Screen ──────────────────────────────────
        SettingsSubcategory.DECK_DENSITY_SCALING -> {
            val metrics = LocalThorDisplayMetrics.current
            ConsoleSettingsSectionHeader(
                title = "Screen Layout & Fit",
                subtitle = "Live sizing for the 6.0\" Top screen and 3.92\" Bottom screen"
            )
            val fDensity = focusScope.item(
                "disp_deck_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "disp_deck_info",
                    title = "Current Screen Fit",
                    description = "Spacing automatically adjusts cards cleanly between the wide Top screen and compact Bottom screen.",
                    currentValue = "${metrics.widthDp}×${metrics.heightDp}",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Main Screen Size", "${metrics.widthDp}×${metrics.heightDp} (${metrics.screenClass.label})", accent, isFocused = fDensity)
            ExpandedStatRow("Settings Grid", "${UiTokens.SettingsGridColumns} × ${UiTokens.SettingsGridVisibleRows} Clean Pages", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Dual-Screen Status", if (uiState.isDualScreenActive) "Both Screens Active" else if (uiState.isVerticalTestActive) "Tall Test Layout" else "Single Screen", InfinityColors.Success)
        }

        // ── Category 5: Bottom App Bar ─────────────────────────────────────────
        SettingsSubcategory.DOCK_AUTO_HIDE -> {
            ConsoleSettingsSectionHeader(
                title = "Auto-Hide Bottom Bar (4s)",
                subtitle = "Keeps the bottom screen clean when you aren't touching it"
            )
            val fAutoHide = focusScope.item(
                "dock_auto_hide", 10,
                meta = FocusedSettingsItemMeta(
                    key = "dock_auto_hide",
                    title = "Auto-Hide Bar After 4s Pause",
                    description = "Fades the bottom shortcut bar out after 4 seconds; tap or swipe up the bottom pill to bring it back.",
                    currentValue = if (uiState.settings.autoHideBottomDock) "Auto-Hide On" else "Always Visible",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetAutoHideBottomDock(!uiState.settings.autoHideBottomDock) }
            ConsoleToggleRow(
                title = "4-Second Auto-Hide",
                subtitle = "Hides the bottom shortcut bar when idle; swipe up pill to restore",
                checked = uiState.settings.autoHideBottomDock,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetAutoHideBottomDock(it)
                },
                isFocused = fAutoHide,
                confirmGlyph = glyphs.confirm
            )
        }

        SettingsSubcategory.DOCK_SLOT_COUNT -> {
            val slotCount = uiState.settings.bottomDockSlotCount.coerceIn(
                UiTokens.MIN_DOCK_SLOTS,
                UiTokens.MAX_DOCK_SLOTS
            )
            ConsoleSettingsSectionHeader(
                title = "Bottom Bar Shortcut Count",
                subtitle = "Pick how many quick-launch circles appear beside Apps (${UiTokens.MIN_DOCK_SLOTS}–${UiTokens.MAX_DOCK_SLOTS})"
            )
            val fCount = focusScope.item(
                "dock_slot_count", 10,
                meta = FocusedSettingsItemMeta(
                    key = "dock_slot_count",
                    title = "Shortcut Spot Count",
                    description = "Choose between 2 and 6 pinned Android app shortcuts on the bottom bar.",
                    currentValue = "$slotCount spots",
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "+1 Spot"
                ),
                onStep = { delta ->
                    actions.onSetBottomDockSlotCount((slotCount + delta).coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS))
                }
            ) {
                val next = if (slotCount >= UiTokens.MAX_DOCK_SLOTS) UiTokens.MIN_DOCK_SLOTS else slotCount + 1
                actions.onSetBottomDockSlotCount(next)
            }
            ConsoleStepperRow(
                title = "Active Shortcut Spots",
                currentValue = "$slotCount spots",
                subtitle = "Press Left or Right to set between ${UiTokens.MIN_DOCK_SLOTS} and ${UiTokens.MAX_DOCK_SLOTS} shortcuts",
                isFocused = fCount,
                onStep = { delta ->
                    actions.onTouchInput()
                    actions.onSetBottomDockSlotCount((slotCount + delta).coerceIn(UiTokens.MIN_DOCK_SLOTS, UiTokens.MAX_DOCK_SLOTS))
                }
            )
        }

        SettingsSubcategory.DOCK_CLEAR_SHORTCUTS -> {
            val pinnedCount = uiState.settings.bottomDockPackages.count { it.isNotBlank() }
            ConsoleSettingsSectionHeader(
                title = "Clear Bottom Bar Shortcuts",
                subtitle = "$pinnedCount shortcut spots currently pinned"
            )
            val confirmClear = {
                onRequestConfirm(
                    SettingsConfirmRequest(
                        title = "Clear All App Shortcuts",
                        message = "Remove all $pinnedCount pinned quick-launch apps from the bottom bar?",
                        confirmLabel = "Clear All",
                        isDestructive = true,
                        onConfirm = actions.onClearAllBottomDockSlots
                    )
                )
            }
            val fClear = focusScope.item(
                "dock_clear_all", 10,
                meta = FocusedSettingsItemMeta(
                    key = "dock_clear_all",
                    title = "Clear All App Shortcuts",
                    description = "Empties every pinned app shortcut on the bottom bar.",
                    currentValue = "$pinnedCount pinned",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Clear All"
                )
            ) { confirmClear() }
            ConsoleActionRow(
                title = "Clear All App Shortcuts",
                subtitle = "Reset every bottom quick-launch spot to Empty",
                valueBadge = "$pinnedCount Pinned",
                icon = Icons.Rounded.ClearAll,
                isFocused = fClear,
                enabled = pinnedCount > 0,
                isDestructive = true,
                actionBadgeLabel = "${glyphs.confirm} Clear",
                onClick = {
                    actions.onTouchInput()
                    confirmClear()
                }
            )
        }

        // ── Category 6: Controller & Input ─────────────────────────────────────
        SettingsSubcategory.BUTTON_ERA_STYLE -> {
            val currentStyle = uiState.settings.buttonGlyphStyle
            val available = remember(currentStyle) { ButtonGlyphGeneration.generationsFor(currentStyle) }
            val currentGen = uiState.settings.resolvedGlyphGeneration
            ConsoleSettingsSectionHeader(
                title = "Console Era Button Look",
                subtitle = "Classic button colors and shapes for ${currentStyle.name}"
            )
            val fGen = focusScope.item(
                "ctrl_glyph_generation", 10,
                meta = FocusedSettingsItemMeta(
                    key = "ctrl_glyph_generation",
                    title = "Console Era Look",
                    description = "Cycles through classic console button styles for your chosen controller type.",
                    currentValue = buttonGlyphGenerationMenuLabel(currentGen),
                    kind = SettingsControlKind.STEPPER,
                    confirmLabel = "Cycle Era"
                ),
                onStep = { delta ->
                    if (available.size > 1) {
                        val next = available[(available.indexOf(currentGen).coerceAtLeast(0) + delta).mod(available.size)]
                        actions.onSetButtonGlyphGeneration(next)
                    }
                }
            ) {
                if (available.size > 1) {
                    val next = available[(available.indexOf(currentGen).coerceAtLeast(0) + 1).mod(available.size)]
                    actions.onSetButtonGlyphGeneration(next)
                }
            }
            ConsoleStepperRow(
                title = "Console Era Look",
                currentValue = if (available.size > 1) buttonGlyphGenerationMenuLabel(currentGen) else "Clean Black & White",
                subtitle = "${currentGen.eraTag} • ${currentGen.paletteSummary}",
                isFocused = fGen,
                onStep = { delta ->
                    actions.onTouchInput()
                    if (available.size > 1) {
                        val next = available[(available.indexOf(currentGen).coerceAtLeast(0) + delta).mod(available.size)]
                        actions.onSetButtonGlyphGeneration(next)
                    }
                }
            )
        }

        SettingsSubcategory.HAPTIC_FEEDBACK -> {
            ConsoleSettingsSectionHeader(
                title = "Button Vibration",
                subtitle = "Gentle vibration taps when moving through menus, switching pages, and starting games"
            )
            val fHap = focusScope.item(
                "ctrl_haptics", 10,
                meta = FocusedSettingsItemMeta(
                    key = "ctrl_haptics",
                    title = "Button Vibration",
                    description = "Gentle vibration tap on menu moves and confirms.",
                    currentValue = if (uiState.settings.hapticFeedbackEnabled) "Enabled" else "Off",
                    kind = SettingsControlKind.TOGGLE,
                    confirmLabel = "Toggle"
                )
            ) { actions.onSetHapticFeedbackEnabled(!uiState.settings.hapticFeedbackEnabled) }
            ConsoleToggleRow(
                title = "Enable Button Vibration",
                subtitle = "Gentle tap feedback when moving with the D-pad and pressing Confirm",
                checked = uiState.settings.hapticFeedbackEnabled,
                onCheckedChange = {
                    actions.onTouchInput()
                    actions.onSetHapticFeedbackEnabled(it)
                },
                isFocused = fHap,
                confirmGlyph = glyphs.confirm
            )
        }

        SettingsSubcategory.CONTROLLER_SHORTCUTS -> {
            ConsoleSettingsSectionHeader(
                title = "Controller Shortcuts Guide",
                subtitle = "Quick button shortcuts that work across every screen"
            )
            val shortcuts = listOf(
                Triple("${glyphs.leftTrigger} / ${glyphs.rightTrigger}", "Switch Top Page", "Cycles Library, RomM, Achievements, Downloads, and Settings"),
                Triple("${glyphs.leftBumper} / ${glyphs.rightBumper}", "Turn Page", "Moves cleanly between Settings pages or filters"),
                Triple(glyphs.search, "Quick Search", "Opens game search or Settings menu search"),
                Triple("Hold ${glyphs.search} (2s)", "Swap Screens", "Trades places between the 6.0\" Top and 3.92\" Bottom screens"),
                Triple(glyphs.favorite, "Favorite / Reset", "Marks a game as a favorite or clears a shortcut spot"),
                Triple(glyphs.start, "More Options", "Opens extra choices for the highlighted game")
            )
            shortcuts.forEachIndexed { idx, (btn, title, desc) ->
                val fShort = focusScope.item(
                    "ctrl_shortcut_$idx", 10 + idx * 5,
                    meta = FocusedSettingsItemMeta(
                        key = "ctrl_shortcut_$idx",
                        title = "$btn — $title",
                        description = desc,
                        currentValue = btn,
                        kind = SettingsControlKind.INFO
                    )
                ) {}
                ExpandedStatRow(label = title, value = btn, accent = accent, isFocused = fShort)
            }
        }

        // ── Category 7: Theme & Visuals ────────────────────────────────────────
        SettingsSubcategory.FIXED_NEON_PRESETS -> {
            val presets = CYBERPUNK_THEME_SWATCHES
            val curHex = uiState.settings.fixedAccentHex
            ConsoleSettingsSectionHeader(
                title = "Color Theme Presets",
                subtitle = "Pick one highlight color for everything, or keep 5-Color page mode"
            )
            presets.forEachIndexed { idx, (hex, name) ->
                val isAuto = InfinityColors.isPerPageAuto(hex)
                val selected = if (isAuto) InfinityColors.isPerPageAuto(curHex) else curHex.equals(hex, ignoreCase = true)
                val color = if (isAuto) accent else DynamicPaletteExtractor.parseColorSafe(hex, accent)
                val fPreset = focusScope.item(
                    "disp_theme_preset_$idx", 10 + idx * 5,
                    meta = FocusedSettingsItemMeta(
                        key = "disp_accent_picker",
                        title = name,
                        description = if (isAuto) "Each of the 5 pages gets its own clean accent color." else "Uses $name across all 5 pages.",
                        currentValue = if (selected) "Active" else "Available",
                        kind = SettingsControlKind.ACTION,
                        confirmLabel = "Apply",
                        accentHex = hex
                    )
                ) { actions.onSetFixedAccentHex(hex) }
                ConsoleActionRow(
                    title = name,
                    subtitle = if (isAuto) "Per-page Violet, Coral, Gold, Cyan & Emerald" else "Single highlight color across every page",
                    valueBadge = if (selected) "Active" else null,
                    icon = Icons.Rounded.Palette,
                    accent = color,
                    isFocused = fPreset,
                    actionBadgeLabel = if (selected) "Active" else "${glyphs.confirm} Apply",
                    onClick = {
                        actions.onTouchInput()
                        actions.onSetFixedAccentHex(hex)
                    }
                )
            }
        }

        SettingsSubcategory.CARD_LIST_DENSITY -> {
            ConsoleSettingsSectionHeader(
                title = "Card Look & Spacing",
                subtitle = "Clean dark cards, slim borders, and neat 3×2 grids"
            )
            val fCompact = focusScope.item(
                "theme_density_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "theme_density_info",
                    title = "Clean Dark Card Style",
                    description = "Deep dark cards, single-color focus outlines, and neat 3×2 Settings pages with no clutter.",
                    currentValue = "Clean Dark",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Card Style", "Deep Dark Glass", accent, isFocused = fCompact)
            ExpandedStatRow("Highlight Style", "Gentle Pop + Single-Color Rim", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Settings Tiles", "Picture + Title Only (3×2)", InfinityColors.SettingsAccent)
        }

        SettingsSubcategory.TYPOGRAPHY_BRAND_MARK -> {
            ConsoleSettingsSectionHeader(
                title = "Infinity Logo & Lettering",
                subtitle = "Custom dual-screen infinity emblem and clean INFINITY lettering"
            )
            InfinityCard(accent = accent, isHighlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    InfinityBrandMark(width = 64.dp, height = 38.dp, accent = accent, showAmbientHalo = true)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        InfinityStylizedWordmark(letterHeight = 15.dp, glowColor = accent)
                        Text(
                            text = "Violet-to-Cyan Clamshell Emblem • Crisp White Letters",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfinityColors.TextSecondary
                        )
                    }
                }
            }
            val fType = focusScope.item(
                "theme_brand_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "theme_brand_info",
                    title = "Logo & Lettering Style",
                    description = "Continuous ribbon looping two screens paired with wide stylized INFINITY letters.",
                    currentValue = "Violet → Cyan Ribbon",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Logo Shape", "Twin Clamshell Loops + Hinge Fold", accent, isFocused = fType)
            ExpandedStatRow("Lettering Style", "Wide Geometric White Caps", InfinityColors.LocalLibraryAccent)
        }

        SettingsSubcategory.CLAMSHELL_PREVIEW -> {
            val metrics = LocalThorDisplayMetrics.current
            ConsoleSettingsSectionHeader(
                title = "Dual-Screen Layout Preview",
                subtitle = "Live setup for the 6.0\" Top screen and 3.92\" Bottom screen"
            )
            val fPrev = focusScope.item(
                "theme_clamshell_info", 10,
                meta = FocusedSettingsItemMeta(
                    key = "theme_clamshell_info",
                    title = "Dual-Screen Pairing",
                    description = "Top screen hosts your main controller view; Bottom screen shows synced plain-English guides.",
                    currentValue = if (uiState.isDualScreenActive) "Dual Live" else "Single Screen",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Top 6.0\" Screen", "Widescreen • Smooth 120Hz", accent, isFocused = fPrev)
            ExpandedStatRow("Bottom 3.92\" Screen", "Companion • Touch Friendly", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Current Window", "${metrics.widthDp}×${metrics.heightDp}", InfinityColors.Success)
        }

        // ── Category 8: Android Apps & Games ───────────────────────────────────
        SettingsSubcategory.SCREEN_LAUNCH_RULES -> {
            ConsoleSettingsSectionHeader(
                title = "Where Apps Open",
                subtitle = "How Android apps and bottom bar shortcuts open across both screens"
            )
            val fRule = focusScope.item(
                "apps_launch_rules", 10,
                meta = FocusedSettingsItemMeta(
                    key = "apps_launch_rules",
                    title = "Two-Screen App Rules",
                    description = "Games in your main library open on the Top 6.0\" screen; shortcuts in the bottom bar open right on the Bottom 3.92\" screen when available.",
                    currentValue = "${uiState.androidApps.size} apps found",
                    kind = SettingsControlKind.INFO
                )
            ) {}
            ExpandedStatRow("Library Games", "Open on Top 6.0\" Screen", accent, isFocused = fRule)
            ExpandedStatRow("Bottom Bar Shortcuts", "Open on Bottom 3.92\" Screen", InfinityColors.DownloadsAccent)
            ExpandedStatRow("Two-Screen Consoles", if (uiState.settings.autoYieldDualScreenEmulators) "Auto-Handoff On" else "Manual Handoff", InfinityColors.Success)
        }

        SettingsSubcategory.REFRESH_INSTALLED_APPS -> {
            ConsoleSettingsSectionHeader(
                title = "Installed Android Apps",
                subtitle = "${uiState.androidApps.size} apps currently found on your device"
            )
            val fScan = focusScope.item(
                "android_refresh_apps", 10,
                meta = FocusedSettingsItemMeta(
                    key = "android_refresh_apps",
                    title = "Refresh App List",
                    description = "Checks Android for any newly installed games, game players, or everyday apps.",
                    currentValue = "${uiState.androidApps.size} apps",
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Scan"
                )
            ) { actions.onRefreshInstalledApps() }
            ConsoleActionRow(
                title = "Refresh Installed App List",
                subtitle = "Look for newly installed Android games and apps",
                valueBadge = "${uiState.androidApps.size} Apps",
                icon = Icons.Rounded.Refresh,
                isFocused = fScan,
                actionBadgeLabel = "${glyphs.confirm} Scan",
                onClick = {
                    actions.onTouchInput()
                    actions.onRefreshInstalledApps()
                }
            )
        }

        else -> Unit
    }
}

@Composable
internal fun ExpandedStatRow(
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
                modifier = Modifier.weight(0.48f)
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
