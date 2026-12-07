package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.FocusedSettingsItemMeta
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsControlKind
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.formatReadableStoragePath
import com.infinityfe.app.ui.components.ConsoleActionRow
import com.infinityfe.app.ui.components.ConsoleOptionItem
import com.infinityfe.app.ui.components.ConsoleSettingsSectionHeader
import com.infinityfe.app.ui.components.ConsoleStepperRow
import com.infinityfe.app.ui.components.ConsoleSubpageCardRow
import com.infinityfe.app.ui.components.ConsoleToggleRow
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.neonAmbientBackdrop
import com.infinityfe.app.ui.viewmodel.InfinityUiState

@Composable
internal fun SettingsCategoryInlinePane(
    category: SettingsCategory,
    uiState: InfinityUiState,
    actions: SettingsActions,
    isActivePane: Boolean,
    dimUnfocused: Boolean,
    modalOverlayActive: Boolean,
    onShowCreateCustomEmu: () -> Unit,
    onEditCustomEmu: (CustomEmulatorEntity) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val glyphs = buttonGlyphsFor(uiState.settings.buttonGlyphStyle)
    val registry = remember(category) { SettingsDetailFocusRegistry() }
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
    LaunchedEffect(category) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .neonAmbientBackdrop(accent)
            .alpha(if (dimUnfocused) 0.74f else 1f)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (category) {
            SettingsCategory.LIBRARY -> {
                LibraryInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )
            }

            SettingsCategory.EMULATORS -> {
                EmulatorsInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    onShowCreateCustomEmu = onShowCreateCustomEmu,
                    onEditCustomEmu = onEditCustomEmu,
                    onShowRowOptions = onShowRowOptions
                )
            }

            SettingsCategory.DISPLAY -> {
                DisplayAndThemeInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )
            }

            SettingsCategory.CONTROLS -> {
                ControlsInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )
            }

            SettingsCategory.ACCOUNTS -> {
                AccountsInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs
                )
            }

            SettingsCategory.SYSTEM -> {
                SystemInlineSection(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }

    BindSettingsFocusEffects(
        paneKey = category,
        registry = registry,
        uiState = uiState,
        actions = actions,
        isActivePane = isActivePane,
        modalOverlayActive = modalOverlayActive
    )
}

@Composable
private fun LibraryInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        true
    }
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
    val customFolderCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.customFolderPath != null || it.platform.customTreeUri != null }
    }

    // 1. Storage & Folders (Zero manual path fields — SAF pickers only)
    ConsoleSettingsSectionHeader(
        title = "Storage & Folders",
        subtitle = "ROM Root: $romRootDisplay"
    )
    if (!hasAllFiles) {
        val fGrant = focusScope.item(
            "storage_grant", 10,
            meta = FocusedSettingsItemMeta(
                key = "storage_grant",
                title = "All Files Access",
                description = "Recommended for fastest ES-DE scanning, local gamelist.xml import, and direct storage access.",
                currentValue = "Not Granted",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Grant"
            )
        ) { actions.onRequestAllFilesAccess() }
        ConsoleActionRow(
            title = "All Files Access (Fast Storage)",
            subtitle = "Recommended for fast scanning & ES-DE media discovery",
            valueBadge = "Grant Access",
            icon = Icons.Rounded.Lock,
            isFocused = fGrant,
            actionBadgeLabel = "${glyphs.confirm} Grant",
            onClick = {
                actions.onTouchInput()
                actions.onRequestAllFilesAccess()
            }
        )
    }

    val fPickRom = focusScope.item(
        "storage_pick_rom", 20,
        meta = FocusedSettingsItemMeta(
            key = "storage_pick_rom",
            title = "ROM Root Folder",
            description = "Choose your top-level ROMs folder (containing ES-DE system folders like snes, gba, ps2) using Android's folder picker.",
            currentValue = romRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse"
        )
    ) { actions.onPickRomRootTree() }
    ConsoleActionRow(
        title = "ROM Root Folder",
        subtitle = romRootDisplay,
        valueBadge = if (uiState.settings.romRootPath != null || uiState.settings.romRootTreeUri != null) "Configured" else "Unset",
        icon = Icons.Rounded.FolderOpen,
        isFocused = fPickRom,
        actionBadgeLabel = "${glyphs.confirm} Browse",
        onClick = {
            actions.onTouchInput()
            actions.onPickRomRootTree()
        },
        modifier = Modifier.testTag("pick_rom_folder_button")
    )

    val fPickMedia = focusScope.item(
        "storage_pick_media", 30,
        meta = FocusedSettingsItemMeta(
            key = "storage_pick_media",
            title = "Scraped Media Folder",
            description = "Choose where covers and hero banners are saved, or point to an existing ES-DE/Daijisho downloaded_media folder.",
            currentValue = mediaRootDisplay,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Browse",
            secondaryLabel = if (hasCustomMedia) "Reset Default" else null
        ),
        onSecondary = if (hasCustomMedia) actions.onClearMediaRoot else null
    ) { actions.onPickMediaRootTree() }
    ConsoleActionRow(
        title = "Scraped Media Folder",
        subtitle = mediaRootDisplay,
        valueBadge = if (hasCustomMedia) "Custom" else "App Default",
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
            "storage_clear_media", 35,
            meta = FocusedSettingsItemMeta(
                key = "storage_clear_media",
                title = "Reset Media Folder to App Default",
                description = "Switches scraped artwork storage back to Infinity-FE's private storage directory.",
                currentValue = mediaRootDisplay,
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Reset"
            )
        ) { actions.onClearMediaRoot() }
        ConsoleActionRow(
            title = "Reset Media Folder to App Default",
            subtitle = "Use app-private media storage instead of custom folder",
            icon = Icons.Rounded.Clear,
            isFocused = fClearMedia,
            actionBadgeLabel = "${glyphs.confirm} Reset",
            onClick = {
                actions.onTouchInput()
                actions.onClearMediaRoot()
            }
        )
    }

    val folderSummary = if (customFolderCount == 0) {
        "All systems using ES-DE defaults"
    } else {
        "$customFolderCount custom overrides"
    }
    val fPlatFolders = focusScope.item(
        "lib_plat_folders_sub", 40,
        meta = FocusedSettingsItemMeta(
            key = "lib_plat_folders_sub",
            title = "Per-Console Folder Overrides",
            description = "Pick custom SAF directories for individual consoles or reset overrides back to ES-DE defaults.",
            currentValue = folderSummary,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS) }
    ConsoleSubpageCardRow(
        title = "Per-Console Folder Overrides",
        subtitle = "Pick individual system folders via SAF picker",
        statusBadge = folderSummary,
        icon = Icons.Rounded.FolderSpecial,
        isFocused = fPlatFolders,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_FOLDERS)
        },
        modifier = Modifier.testTag("settings_subcard_platform_folders")
    )

    // 2. Library Scanning & Visibility (Deduplicated single scan section)
    ConsoleSettingsSectionHeader(
        title = "Library Scanning & Visibility",
        subtitle = "${uiState.allGamesCount} ROMs indexed across ${uiState.platforms.count { it.gameCount > 0 }} consoles"
    )
    if (uiState.scanProgress.isScanning || !uiState.scanProgress.lastMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (uiState.scanProgress.isScanning) {
                    val sp = uiState.scanProgress
                    val frac = if (sp.totalPlatforms > 0) (sp.scannedPlatforms.toFloat() / sp.totalPlatforms.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "${sp.scannedPlatforms}/${sp.totalPlatforms.coerceAtLeast(1)} platforms • ${sp.scannedFiles} files (${sp.skippedUnchangedGames} unchanged): ${sp.currentPlatform}",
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
            "scan_quick", 100,
            meta = FocusedSettingsItemMeta(
                key = "scan_quick",
                title = "Quick Scan (Incremental)",
                description = "Fast delta scan skipping unchanged ROMs by file size and timestamp.",
                currentValue = "${uiState.allGamesCount} ROMs",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Quick Scan"
            )
        ) { actions.onTriggerScan() }
    } else false
    ConsoleActionRow(
        title = if (uiState.scanProgress.isScanning) "Scanning Library..." else "Quick Scan (Incremental)",
        subtitle = "Fast delta scan skipping unchanged ROMs",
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
            "scan_cancel", 110,
            meta = FocusedSettingsItemMeta(
                key = "scan_cancel",
                title = "Cancel Active Scan",
                description = "Stops the currently running library scan cleanly.",
                currentValue = "Scanning",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Cancel"
            )
        ) { actions.onCancelScan() }
        ConsoleActionRow(
            title = "Cancel Active Scan",
            subtitle = "Stop the running library scan",
            icon = Icons.Rounded.Close,
            isFocused = fCancel,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Cancel",
            onClick = {
                actions.onTouchInput()
                actions.onCancelScan()
            }
        )
    } else {
        val fFull = focusScope.item(
            "scan_full", 110,
            meta = FocusedSettingsItemMeta(
                key = "scan_full",
                title = "Full Rescan",
                description = "Re-reads every ROM folder, gamelist.xml entry, and local artwork asset from scratch.",
                currentValue = "All Systems",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Full Rescan"
            )
        ) { actions.onTriggerFullRescan() }
        ConsoleActionRow(
            title = "Full Rescan",
            subtitle = "Re-index every ROM and re-import local artwork",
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
        "scan_show_hidden", 120,
        meta = FocusedSettingsItemMeta(
            key = "scan_show_hidden",
            title = "Show Hidden Games",
            description = "Reveals ROMs previously marked hidden in Local Library lists.",
            currentValue = if (uiState.settings.showHiddenGames) "Shown" else "Hidden",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetShowHiddenGames(!uiState.settings.showHiddenGames) }
    ConsoleToggleRow(
        title = "Show Hidden Games",
        subtitle = "Reveal games hidden from the main Local Library",
        checked = uiState.settings.showHiddenGames,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetShowHiddenGames(it)
        },
        isFocused = fHidden,
        confirmGlyph = glyphs.confirm
    )

    // 3. Local Media & Batch Scraping
    ConsoleSettingsSectionHeader(
        title = "Artwork & Media Scraping",
        subtitle = "Auto-import ES-DE media or batch scrape missing covers"
    )
    val fAutoImport = focusScope.item(
        "lib_auto_import", 200,
        meta = FocusedSettingsItemMeta(
            key = "lib_auto_import",
            title = "Auto-Import ES-DE / Daijisho Media & gamelist.xml",
            description = "Reads local downloaded_media and gamelist.xml automatically during scans.",
            currentValue = if (uiState.settings.autoImportLocalMedia) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia) }
    ConsoleToggleRow(
        title = "Auto-import ES-DE / Daijisho Media & gamelist.xml",
        subtitle = "Reads local artwork & metadata automatically during scans",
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
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (uiState.scrapeProgress.isScraping) {
                    val total = uiState.scrapeProgress.total.coerceAtLeast(1)
                    LinearProgressIndicator(
                        progress = { uiState.scrapeProgress.completed.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Scraping ${uiState.scrapeProgress.completed}/${uiState.scrapeProgress.total}: ${uiState.scrapeProgress.currentTitle}",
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
            "lib_scrape_missing", 210,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_missing",
                title = "Scrape Missing Covers",
                description = "Runs a background job to download missing artwork for your library.",
                currentValue = "${uiState.allGamesCount} games",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Scrape"
            )
        ) { actions.onTriggerBatchScrape(true) }
    } else false
    ConsoleActionRow(
        title = "Scrape Missing Covers",
        subtitle = "Queue background job for games without box art",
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
            "lib_scrape_cancel", 220,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_cancel",
                title = "Cancel Batch Scrape",
                description = "Stops the running background artwork scraper.",
                currentValue = "Running",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Cancel"
            )
        ) { actions.onCancelBatchScrape() }
        ConsoleActionRow(
            title = "Cancel Batch Scrape",
            subtitle = "Stop background artwork worker",
            icon = Icons.Rounded.Close,
            isFocused = fCancelScrape,
            isDestructive = true,
            actionBadgeLabel = "${glyphs.confirm} Cancel",
            onClick = {
                actions.onTouchInput()
                actions.onCancelBatchScrape()
            }
        )
    } else {
        val fScrapeAll = focusScope.item(
            "lib_scrape_all", 220,
            meta = FocusedSettingsItemMeta(
                key = "lib_scrape_all",
                title = "Rescrape All Artwork",
                description = "Refreshes artwork and metadata across every indexed game.",
                currentValue = "Full Refresh",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Rescrape"
            )
        ) { actions.onTriggerBatchScrape(false) }
        ConsoleActionRow(
            title = "Rescrape All Artwork",
            subtitle = "Re-fetch artwork across your entire library",
            icon = Icons.Rounded.Refresh,
            isFocused = fScrapeAll,
            actionBadgeLabel = "${glyphs.confirm} Rescrape",
            onClick = {
                actions.onTouchInput()
                actions.onTriggerBatchScrape(false)
            }
        )
    }
}

@Composable
private fun EmulatorsInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    onShowCreateCustomEmu: () -> Unit,
    onEditCustomEmu: (CustomEmulatorEntity) -> Unit,
    onShowRowOptions: (RowOptionsState) -> Unit
) {
    val accent = LocalAccentColor.current
    val scan = uiState.emulatorScanResult
    val assignedCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.defaultEmulatorId != null }
    }
    val emuStatus = when {
        assignedCount > 0 -> "$assignedCount assigned"
        scan.assignedPlatformCount > 0 -> "${scan.assignedPlatformCount} ready"
        else -> "Auto (Core → App)"
    }
    val detectedStandalonePreview = remember(scan.detectedStandaloneApps) {
        scan.detectedStandaloneApps
            .take(4)
            .joinToString(", ") { it.displayName.substringBefore(" (") }
    }

    ConsoleSettingsSectionHeader(
        title = "Auto-Detect Emulators & Cores",
        subtitle = "Scans installed RetroArch cores first, then falls back to standalone apps (Azahar, Eden Duo, Dolphin, etc.)"
    )

    // Live OLED Detection Telemetry Card
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_emulator_detection_summary")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RETROARCH CORES",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextMuted
                    )
                    Text(
                        text = "${scan.detectedCoreCount} detected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (scan.detectedCoreCount > 0) InfinityColors.Success else InfinityColors.TextSecondary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STANDALONE APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextMuted
                    )
                    Text(
                        text = "${scan.detectedStandaloneCount} installed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (scan.detectedStandaloneCount > 0) InfinityColors.NeonCyan else InfinityColors.TextSecondary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONSOLES READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = InfinityColors.TextMuted
                    )
                    Text(
                        text = "${maxOf(assignedCount, scan.assignedPlatformCount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            val summaryNote = when {
                uiState.isScanningEmulators -> "Scanning RetroArch core folders and installed emulator apps..."
                scan.detectedCoreCount > 0 && detectedStandalonePreview.isNotBlank() ->
                    "Applying detected RetroArch cores first, with standalone fallback: $detectedStandalonePreview"
                scan.detectedCoreCount > 0 ->
                    "RetroArch cores found and prioritized automatically across matching systems."
                detectedStandalonePreview.isNotBlank() ->
                    "No RetroArch cores detected; using standalone apps: $detectedStandalonePreview"
                scan.retroArchSandboxRestricted ->
                    "RetroArch is installed (private cores folder sandboxed by Android). Use Core Selector or App Picker below."
                else ->
                    "Press Auto-Detect to scan for RetroArch cores and standalone emulators on this device."
            }
            Text(
                text = summaryNote,
                style = MaterialTheme.typography.labelSmall,
                color = InfinityColors.TextSecondary
            )
        }
    }

    val autoDetectSubtitle = if (uiState.isScanningEmulators) {
        "Scanning device for RetroArch cores and standalone emulator apps..."
    } else {
        "Scan RetroArch cores first; if none found, assign standalone apps like Azahar or Eden Duo"
    }
    val fAutoDetect = if (!uiState.isScanningEmulators) {
        focusScope.item(
            "emu_auto_detect", 5,
            meta = FocusedSettingsItemMeta(
                key = "emu_auto_detect",
                title = "Auto-Detect & Assign Emulators",
                description = "Scans your device for installed RetroArch .so cores and assigns them automatically. For any system without a detected core, it scans standalone apps like Azahar or Eden Duo and assigns them.",
                currentValue = if (scan.detectedCoreCount > 0) "${scan.detectedCoreCount} cores / ${scan.detectedStandaloneCount} apps" else "${scan.detectedStandaloneCount} apps",
                kind = SettingsControlKind.ACTION,
                confirmLabel = "Auto-Detect"
            )
        ) { actions.onAutoDetectEmulators() }
    } else false
    ConsoleActionRow(
        title = if (uiState.isScanningEmulators) "Scanning Emulators & Cores..." else "Auto-Detect & Assign Emulators",
        subtitle = autoDetectSubtitle,
        valueBadge = if (uiState.isScanningEmulators) "Scanning" else "Auto-Scan",
        icon = Icons.Rounded.AutoAwesome,
        isFocused = fAutoDetect,
        enabled = !uiState.isScanningEmulators,
        actionBadgeLabel = "${glyphs.confirm} Scan",
        onClick = {
            actions.onTouchInput()
            actions.onAutoDetectEmulators()
        },
        modifier = Modifier.testTag("settings_auto_detect_emulators_btn")
    )

    ConsoleSettingsSectionHeader(
        title = "Manual Per-Console Selection",
        subtitle = "Override any console with the App Picker or RetroArch Core Selector"
    )
    val fPlatEmus = focusScope.item(
        "emu_plat_sub", 10,
        meta = FocusedSettingsItemMeta(
            key = "emu_plat_sub",
            title = "Per-Console Emulator Selector",
            description = "Review auto-assigned emulators per console or manually override any system with an installed Android App Picker or RetroArch Core Selector.",
            currentValue = emuStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_EMULATORS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_EMULATORS) }
    ConsoleSubpageCardRow(
        title = "Per-Console Emulator Selector",
        subtitle = "Manually override any console using Core Selector or App Picker",
        statusBadge = emuStatus,
        icon = Icons.Rounded.SportsEsports,
        isFocused = fPlatEmus,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.PLATFORM_EMULATORS)
        },
        modifier = Modifier.testTag("settings_subcard_platform_emulators")
    )

    ConsoleSettingsSectionHeader(
        title = "Custom Emulator Profiles",
        subtitle = "Pick installed apps, RetroArch cores, and consoles with zero typed paths"
    )
    val fAdd = focusScope.item(
        "custom_emu_add", 100,
        meta = FocusedSettingsItemMeta(
            key = "custom_emu_add",
            title = "Add Custom Emulator",
            description = "Choose an installed Android emulator app, optional RetroArch core from your device or built-in list, and supported consoles.",
            currentValue = "${uiState.customEmulators.size} defined",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Add"
        )
    ) { onShowCreateCustomEmu() }
    ConsoleActionRow(
        title = "Add Custom Emulator",
        subtitle = "Pick an installed app, detected or built-in core, and supported consoles",
        icon = Icons.Rounded.Add,
        isFocused = fAdd,
        actionBadgeLabel = "${glyphs.confirm} New",
        onClick = {
            actions.onTouchInput()
            onShowCreateCustomEmu()
        },
        modifier = Modifier.testTag("add_custom_emulator_button")
    )

    if (uiState.customEmulators.isEmpty()) {
        Text(
            text = "No custom emulators defined yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = InfinityColors.TextMuted,
            modifier = Modifier.padding(top = 4.dp)
        )
    } else {
        uiState.customEmulators.forEachIndexed { idx, custom ->
            val openRowOptions = {
                onShowRowOptions(
                    RowOptionsState(
                        title = custom.name,
                        subtitle = "${custom.packageName} • ${custom.uriMode}",
                        options = listOf(
                            ConsoleOptionItem("edit", "Edit Profile", "Modify app, launch method, or supported consoles"),
                            ConsoleOptionItem("delete", "Delete Profile", "Remove ${custom.name} permanently", isDestructive = true),
                            ConsoleOptionItem("cancel", "Close")
                        ),
                        onSelect = { opt ->
                            when (opt.id) {
                                "edit" -> onEditCustomEmu(custom)
                                "delete" -> actions.onDeleteCustomEmulator(custom.id)
                            }
                        }
                    )
                )
            }
            val rowFocused = focusScope.item(
                "custom_emu_${custom.id}", 150 + idx,
                meta = FocusedSettingsItemMeta(
                    key = "custom_emu_${custom.id}",
                    title = custom.name,
                    description = "${custom.packageName} • ${custom.uriMode}",
                    currentValue = custom.uriMode,
                    kind = SettingsControlKind.ACTION,
                    confirmLabel = "Edit",
                    secondaryLabel = "Delete",
                    optionsLabel = "Options"
                ),
                onSecondary = { actions.onDeleteCustomEmulator(custom.id) },
                onOptions = openRowOptions
            ) { onEditCustomEmu(custom) }

            ConsoleActionRow(
                title = custom.name,
                subtitle = "${custom.packageName} • ${custom.uriMode}",
                valueBadge = if (custom.usesDualScreen) "Dual-Screen" else null,
                icon = Icons.Rounded.SportsEsports,
                isFocused = rowFocused,
                actionBadgeLabel = "${glyphs.confirm} Edit",
                secondaryBadgeLabel = "${glyphs.favorite} Delete",
                onClick = {
                    actions.onTouchInput()
                    openRowOptions()
                }
            )
        }
    }
}

@Composable
private fun DisplayAndThemeInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    // 1. Display Mode (Strictly Dual Screen & Single Screen)
    ConsoleSettingsSectionHeader(
        title = "Display Mode",
        subtitle = "Rotating a phone vertically automatically activates Portrait Dual-Screen Testing Mode"
    )
    val modeOptions = ScreenMode.entries
    val currentModeLabel = when (uiState.settings.screenMode) {
        ScreenMode.AUTO_DUAL -> "Dual Screen"
        ScreenMode.FORCE_SINGLE -> "Single Screen"
    }
    val modeSubtitle = when (uiState.settings.screenMode) {
        ScreenMode.AUTO_DUAL -> "Uses both displays on AYN Thor; falls back to Single Screen on 1-display landscape phones"
        ScreenMode.FORCE_SINGLE -> "Always uses Single Screen in landscape (Portrait still shows Dual-Screen Test Mode)"
    }
    val fMode = focusScope.item(
        "display_mode_stepper", 10,
        meta = FocusedSettingsItemMeta(
            key = "display_mode_stepper",
            title = "Display Mode",
            description = modeSubtitle,
            currentValue = currentModeLabel,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch"
        ),
        onStep = { delta ->
            val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + delta).mod(modeOptions.size)
            actions.onSetScreenMode(modeOptions[nextIdx])
        }
    ) {
        val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + 1).mod(modeOptions.size)
        actions.onSetScreenMode(modeOptions[nextIdx])
    }
    ConsoleStepperRow(
        title = "Display Mode",
        currentValue = currentModeLabel,
        subtitle = modeSubtitle,
        isFocused = fMode,
        onStep = { delta ->
            actions.onTouchInput()
            val nextIdx = (modeOptions.indexOf(uiState.settings.screenMode) + delta).mod(modeOptions.size)
            actions.onSetScreenMode(modeOptions[nextIdx])
        },
        modifier = Modifier.testTag("settings_display_mode_stepper")
    )

    val fSwap = focusScope.item(
        "display_swap", 20,
        meta = FocusedSettingsItemMeta(
            key = "display_swap",
            title = "Swap Top & Bottom Screens",
            description = "Flips which screen renders the Primary Showcase vs the Secondary Companion + Bottom Dock.",
            currentValue = if (uiState.settings.isScreenSwapped) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onToggleScreenSwap() }
    ConsoleToggleRow(
        title = "Swap Top & Bottom Screens",
        subtitle = "Flips Primary UI and Secondary Companion roles across displays",
        checked = uiState.settings.isScreenSwapped,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onToggleScreenSwap()
        },
        isFocused = fSwap,
        confirmGlyph = glyphs.confirm
    )

    val pinnedDockCount = remember(uiState.settings.bottomDockPackages) {
        uiState.settings.bottomDockPackages.count { it.isNotBlank() }
    }
    val dockStatus = "$pinnedDockCount / 5 pinned"
    val fDockSub = focusScope.item(
        "display_dock_sub", 30,
        meta = FocusedSettingsItemMeta(
            key = "display_dock_sub",
            title = "Secondary Bottom Dock",
            description = "Pin up to 5 favorite Android apps to the circular bottom shortcut bar.",
            currentValue = dockStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.SECONDARY_BOTTOM_DOCK)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.SECONDARY_BOTTOM_DOCK) }
    ConsoleSubpageCardRow(
        title = "Secondary Bottom Dock (5 Shortcuts)",
        subtitle = "Pin or clear apps on the bottom screen shortcut dock",
        statusBadge = dockStatus,
        icon = Icons.Rounded.Apps,
        isFocused = fDockSub,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.SECONDARY_BOTTOM_DOCK)
        },
        modifier = Modifier.testTag("settings_subcard_bottom_dock")
    )

    val diagStatus = "${uiState.topology.allDisplays.size} displays"
    val fDiagSub = focusScope.item(
        "display_diag_sub", 40,
        meta = FocusedSettingsItemMeta(
            key = "display_diag_sub",
            title = "Display Diagnostics",
            description = "Inspect detected hardware displays, lock preferred secondary display ID, or reopen Bottom Screen.",
            currentValue = diagStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.DISPLAY_DIAGNOSTICS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.DISPLAY_DIAGNOSTICS) }
    ConsoleSubpageCardRow(
        title = "Display Diagnostics",
        subtitle = "Inspect hardware displays, override 2nd display ID & reopen Bottom Screen",
        statusBadge = diagStatus,
        icon = Icons.Rounded.Devices,
        isFocused = fDiagSub,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.DISPLAY_DIAGNOSTICS)
        },
        modifier = Modifier.testTag("settings_subcard_display_diagnostics")
    )

    // 2. In-Game Bottom Companion
    ConsoleSettingsSectionHeader(title = "In-Game Bottom Companion")
    val fCompEnabled = focusScope.item(
        "companion_enabled", 100,
        meta = FocusedSettingsItemMeta(
            key = "companion_enabled",
            title = "Enable In-Game Companion",
            description = "Shows artwork, live timer, device telemetry, and editable notes on bottom during single-screen gameplay.",
            currentValue = if (uiState.settings.companionEnabled) "Enabled" else "Disabled",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetCompanionEnabled(!uiState.settings.companionEnabled) }
    ConsoleToggleRow(
        title = "Enable In-Game Companion",
        subtitle = "Shows cover, session timer, telemetry, and game notes while playing",
        checked = uiState.settings.companionEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionEnabled(it)
        },
        isFocused = fCompEnabled,
        confirmGlyph = glyphs.confirm
    )

    val fAutoYield = focusScope.item(
        "companion_auto_yield", 110,
        meta = FocusedSettingsItemMeta(
            key = "companion_auto_yield",
            title = "Auto-Yield for Dual-Screen Emulators",
            description = "Automatically hides Bottom Companion when launching dual-screen emulators like MelonDS, Azahar, DraStic, or Cemu.",
            currentValue = if (uiState.settings.autoYieldDualScreenEmulators) "Enabled" else "Disabled",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
    ConsoleToggleRow(
        title = "Auto-yield for Dual-Screen Emulators",
        subtitle = "Minimizes bottom companion for MelonDS, Azahar, DraStic, and Cemu",
        checked = uiState.settings.autoYieldDualScreenEmulators,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetAutoYieldDualScreenEmulators(it)
        },
        isFocused = fAutoYield,
        confirmGlyph = glyphs.confirm
    )

    val fDimOled = focusScope.item(
        "companion_dim_oled", 120,
        meta = FocusedSettingsItemMeta(
            key = "companion_dim_oled",
            title = "Start Companion in OLED Blackout",
            description = "Starts the bottom panel pure black (#000000) to save battery; double-tap or press Start to wake.",
            currentValue = if (uiState.settings.companionDimOled) "Blackout" else "Active",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetCompanionDimOled(!uiState.settings.companionDimOled) }
    ConsoleToggleRow(
        title = "Start Companion in OLED Blackout",
        subtitle = "Launches bottom screen dimmed black (#000000); double-tap wakes UI",
        checked = uiState.settings.companionDimOled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetCompanionDimOled(it)
        },
        isFocused = fDimOled,
        confirmGlyph = glyphs.confirm
    )

    // 3. OLED Theme & Accent Colors
    ConsoleSettingsSectionHeader(title = "OLED Theme & Accent Colors")
    val fDyn = focusScope.item(
        "theme_dynamic", 200,
        meta = FocusedSettingsItemMeta(
            key = "theme_dynamic",
            title = "Dynamic Box-Art Accent Color",
            description = "Extracts an accent highlight directly from the highlighted console or box artwork on pure #000000 OLED.",
            currentValue = if (uiState.settings.dynamicAccentEnabled) "Dynamic" else "Fixed",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            accentHex = uiState.settings.fixedAccentHex
        )
    ) { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
    ConsoleToggleRow(
        title = "Dynamic Box-Art Accent Color",
        subtitle = "Extracts vibrant highlights from cover art & console banners",
        checked = uiState.settings.dynamicAccentEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetDynamicAccentEnabled(it)
        },
        isFocused = fDyn,
        confirmGlyph = glyphs.confirm
    )

    if (!uiState.settings.dynamicAccentEnabled) {
        val swatches = NEON_THEME_SWATCHES
        val curIdx = swatches.indexOfFirst { (hex, _) ->
            uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
        }.let { if (it >= 0) it else 0 }
        val currentSwatch = swatches[curIdx]
        val fSwatch = focusScope.item(
            "theme_fixed_stepper", 210,
            meta = FocusedSettingsItemMeta(
                key = "theme_fixed_stepper",
                title = "Fixed OLED Accent Color",
                description = "Left / Right cycles through curated high-contrast AMOLED accent swatches.",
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
            title = "Fixed Accent Color",
            currentValue = currentSwatch.second,
            subtitle = currentSwatch.first,
            swatchColor = DynamicPaletteExtractor.parseColorSafe(currentSwatch.first, accent),
            isFocused = fSwatch,
            onStep = { delta ->
                actions.onTouchInput()
                val next = swatches[(curIdx + delta).mod(swatches.size)]
                actions.onSetFixedAccentHex(next.first)
            }
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = InfinityColors.SurfaceObsidian.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { (hex, name) ->
                    val swatchColor = DynamicPaletteExtractor.parseColorSafe(hex, accent)
                    val isSelected = uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
                    val swatchSize by animateDpAsState(
                        targetValue = if (isSelected) 34.dp else 26.dp,
                        animationSpec = ConsoleMotion.DpFocusSpring,
                        label = "accentSwatchSize"
                    )
                    val ringColor by animateColorAsState(
                        targetValue = if (isSelected) InfinityColors.TextPrimary else swatchColor.copy(alpha = 0.45f),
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
                        Surface(
                            shape = CircleShape,
                            color = swatchColor,
                            border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, ringColor),
                            modifier = Modifier.size(swatchSize)
                        ) {}
                        Text(
                            text = name.substringAfter(' '),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) swatchColor else InfinityColors.TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(title = "Prompts & Button Mapping")
    val glyphStyles = ButtonGlyphStyle.entries
    val currentGlyphText = if (uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX) {
        "Xbox (A / B)"
    } else {
        "Nintendo (B / A)"
    }
    val fGlyph = focusScope.item(
        "prompts_glyphs_stepper", 10,
        meta = FocusedSettingsItemMeta(
            key = "prompts_glyphs_stepper",
            title = "Button Prompt Glyphs",
            description = "Choose Xbox (A Confirm / B Back) or Nintendo (B Confirm / A Back) visual prompts across all bars and badges.",
            currentValue = currentGlyphText,
            kind = SettingsControlKind.STEPPER,
            confirmLabel = "Switch"
        ),
        onStep = { delta ->
            val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        }
    ) {
        val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + 1).mod(glyphStyles.size)]
        actions.onSetButtonGlyphStyle(next)
    }
    ConsoleStepperRow(
        title = "Gamepad Face Button Prompts",
        currentValue = currentGlyphText,
        subtitle = "Displayed glyph labels across HUD, prompts & badges",
        isFocused = fGlyph,
        onStep = { delta ->
            actions.onTouchInput()
            val next = glyphStyles[(glyphStyles.indexOf(uiState.settings.buttonGlyphStyle) + delta).mod(glyphStyles.size)]
            actions.onSetButtonGlyphStyle(next)
        }
    )

    val fSwapAb = focusScope.item(
        "prompts_swap_ab", 20,
        meta = FocusedSettingsItemMeta(
            key = "prompts_swap_ab",
            title = "Swap Confirm & Back (A ↔ B)",
            description = "Flips physical South/East controller buttons independently from displayed glyphs.",
            currentValue = if (uiState.settings.swapConfirmBackButtons) "Swapped" else "Standard",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetSwapConfirmBackButtons(!uiState.settings.swapConfirmBackButtons) }
    ConsoleToggleRow(
        title = "Swap Confirm & Back (A ↔ B)",
        subtitle = "Flip physical South/East face buttons independently from glyphs",
        checked = uiState.settings.swapConfirmBackButtons,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetSwapConfirmBackButtons(it)
        },
        isFocused = fSwapAb,
        confirmGlyph = glyphs.confirm
    )

    val fHaptics = focusScope.item(
        "prompts_haptics", 30,
        meta = FocusedSettingsItemMeta(
            key = "prompts_haptics",
            title = "Controller Haptic Feedback",
            description = "Subtle tactile click on controller navigation and confirms.",
            currentValue = if (uiState.settings.hapticFeedbackEnabled) "Enabled" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle"
        )
    ) { actions.onSetHapticFeedbackEnabled(!uiState.settings.hapticFeedbackEnabled) }
    ConsoleToggleRow(
        title = "Controller Haptic Feedback",
        subtitle = "Subtle tactile pulse when navigating or confirming with controller",
        checked = uiState.settings.hapticFeedbackEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetHapticFeedbackEnabled(it)
        },
        isFocused = fHaptics,
        confirmGlyph = glyphs.confirm
    )

    ConsoleSettingsSectionHeader(title = "Analog Stick Sensitivity")
    val dzPresets = listOf(
        0.35f to "35% Tight",
        0.45f to "45% Responsive",
        0.55f to "55% Balanced",
        0.70f to "70% Relaxed"
    )
    val nearestIdx = dzPresets.indices.minByOrNull { i ->
        kotlin.math.abs(dzPresets[i].first - uiState.settings.analogDeadzone)
    } ?: 2
    val currentDz = dzPresets[nearestIdx]
    val fDeadzone = focusScope.item(
        "prompts_deadzone_stepper", 40,
        meta = FocusedSettingsItemMeta(
            key = "prompts_deadzone_stepper",
            title = "Analog Stick Deadzone",
            description = "How far the thumbstick must tilt before menu cursor navigation fires.",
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
        title = "Analog Stick Deadzone",
        currentValue = currentDz.second,
        subtitle = "Left / Right steps between 35% Tight and 70% Relaxed",
        isFocused = fDeadzone,
        onStep = { delta ->
            actions.onTouchInput()
            val next = dzPresets[(nearestIdx + delta).mod(dzPresets.size)]
            actions.onSetAnalogDeadzone(next.first)
        }
    )
}

@Composable
private fun AccountsInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    val rommStatus = if (uiState.rommState.isConnected) "Connected" else "Offline"
    val raStatus = if (uiState.raState.isLoggedIn) uiState.raState.username else "Signed Out"
    val scraperStatus = if (uiState.settings.steamGridDbApiKey.isNotBlank() || uiState.settings.screenScraperUser.isNotBlank()) {
        "Keys Set"
    } else {
        "Libretro Default"
    }

    ConsoleSettingsSectionHeader(
        title = "Connected Services & API Credentials",
        subtitle = "All passwords and tokens are encrypted locally in Android Keystore"
    )

    val fRomm = focusScope.item(
        "acc_romm_sub", 10,
        meta = FocusedSettingsItemMeta(
            key = "acc_romm_sub",
            title = "RomM Server",
            description = SettingsSubcategory.ROMM_ACCOUNT.description,
            currentValue = rommStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT) }
    ConsoleSubpageCardRow(
        title = "RomM Server",
        subtitle = uiState.settings.rommServerUrl.ifBlank { "Self-hosted ROM server URL & login" },
        statusBadge = rommStatus,
        icon = Icons.Rounded.AccountCircle,
        isFocused = fRomm,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.ROMM_ACCOUNT)
        },
        modifier = Modifier.testTag("settings_subcard_romm")
    )

    val fRa = focusScope.item(
        "acc_ra_sub", 20,
        meta = FocusedSettingsItemMeta(
            key = "acc_ra_sub",
            title = "RetroAchievements",
            description = SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT.description,
            currentValue = raStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT) }
    ConsoleSubpageCardRow(
        title = "RetroAchievements",
        subtitle = "Username, Web API key, and completion sync",
        statusBadge = raStatus,
        icon = Icons.Rounded.AccountCircle,
        isFocused = fRa,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT)
        },
        modifier = Modifier.testTag("settings_subcard_ra")
    )

    val fScrapers = focusScope.item(
        "acc_scrapers_sub", 30,
        meta = FocusedSettingsItemMeta(
            key = "acc_scrapers_sub",
            title = "Artwork Scraper Keys",
            description = SettingsSubcategory.ARTWORK_SCRAPERS.description,
            currentValue = scraperStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.ARTWORK_SCRAPERS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.ARTWORK_SCRAPERS) }
    ConsoleSubpageCardRow(
        title = "Artwork Scraper Keys",
        subtitle = "Optional SteamGridDB & ScreenScraper API credentials",
        statusBadge = scraperStatus,
        icon = Icons.Rounded.PhotoLibrary,
        isFocused = fScrapers,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.ARTWORK_SCRAPERS)
        },
        modifier = Modifier.testTag("settings_subcard_scrapers")
    )
}

@Composable
private fun SystemInlineSection(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    // 1. Android Apps & Folders
    val appsStatus = "${uiState.androidApps.size} apps • ${uiState.appFolders.size} folders"
    ConsoleSettingsSectionHeader(title = "Android Apps & Launcher")
    val fAppsSub = focusScope.item(
        "sys_apps_sub", 10,
        meta = FocusedSettingsItemMeta(
            key = "sys_apps_sub",
            title = "Android Games & Custom Folders",
            description = SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS.description,
            currentValue = appsStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS) }
    ConsoleSubpageCardRow(
        title = "Android Games & Custom Folders",
        subtitle = "Pin or hide apps and organize custom Console Menu folders",
        statusBadge = appsStatus,
        icon = Icons.Rounded.Apps,
        isFocused = fAppsSub,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS)
        },
        modifier = Modifier.testTag("settings_subcard_android_apps")
    )

    val defaultHomeStatus = if (uiState.isDefaultHomeLauncher) "Active Default" else "Not Default"
    val fHomeSystem = focusScope.item(
        "sys_home_settings", 20,
        meta = FocusedSettingsItemMeta(
            key = "sys_home_settings",
            title = "Default Home Launcher",
            description = "Makes Infinity-FE your main home screen so pressing the Home button always brings you back to both displays.",
            currentValue = defaultHomeStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Choose Home App"
        )
    ) { actions.onOpenSystemHomeSettings() }
    ConsoleActionRow(
        title = "Default Home Launcher",
        subtitle = if (uiState.isDefaultHomeLauncher) {
            "Active Default — pressing Home returns directly to Infinity-FE"
        } else {
            "Not Default — tap to select Infinity-FE in Android Home settings"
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

    // 2. Non-Secret Backup & Restore
    val platformOverrideCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.customFolderPath != null || it.platform.defaultEmulatorId != null }
    }
    ConsoleSettingsSectionHeader(
        title = "Backup & Restore",
        subtitle = "Exports $platformOverrideCount overrides, ${uiState.customEmulators.size} custom emus & ${uiState.collections.size} collections (keys excluded)"
    )

    val fExport = focusScope.item(
        "sys_backup_export", 100,
        meta = FocusedSettingsItemMeta(
            key = "sys_backup_export",
            title = "Export Backup JSON",
            description = "Saves portable non-secret settings, collections, favorites, playtime, custom emulators, and dock shortcuts via SAF.",
            currentValue = "${uiState.collections.size} collections",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Export"
        )
    ) { actions.onExportBackup() }
    ConsoleActionRow(
        title = "Export Backup JSON",
        subtitle = "Save portable configuration & metadata JSON via system file picker",
        icon = Icons.Rounded.Upload,
        isFocused = fExport,
        actionBadgeLabel = "${glyphs.confirm} Export",
        onClick = {
            actions.onTouchInput()
            actions.onExportBackup()
        }
    )

    val fImport = focusScope.item(
        "sys_backup_import", 110,
        meta = FocusedSettingsItemMeta(
            key = "sys_backup_import",
            title = "Import Backup JSON",
            description = "Restores non-secret settings and matches games cleanly by canonical uniqueKey.",
            currentValue = "SAF Document",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Import"
        )
    ) { actions.onImportBackup() }
    ConsoleActionRow(
        title = "Import Backup JSON",
        subtitle = "Restore configuration from an Infinity-FE backup file",
        icon = Icons.Rounded.Download,
        isFocused = fImport,
        actionBadgeLabel = "${glyphs.confirm} Import",
        onClick = {
            actions.onTouchInput()
            actions.onImportBackup()
        }
    )

    // 3. Diagnostics & Logs
    ConsoleSettingsSectionHeader(title = "Developer Diagnostics")
    val logsStatus = "${uiState.diagnosticLogs.size} events"
    val fDiagSub = focusScope.item(
        "sys_diag_logs_sub", 200,
        meta = FocusedSettingsItemMeta(
            key = "sys_diag_logs_sub",
            title = "Diagnostics & Logs",
            description = SettingsSubcategory.DIAGNOSTICS_LOGS.description,
            currentValue = logsStatus,
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Open",
            opensSubpage = true
        ),
        onStep = { delta ->
            if (delta > 0) actions.onSelectSubcategory(SettingsSubcategory.DIAGNOSTICS_LOGS)
        }
    ) { actions.onSelectSubcategory(SettingsSubcategory.DIAGNOSTICS_LOGS) }
    ConsoleSubpageCardRow(
        title = "Diagnostics & Logs",
        subtitle = "Filter subsystem events and export secret-redacted .txt logs",
        statusBadge = logsStatus,
        icon = Icons.Rounded.Description,
        isFocused = fDiagSub,
        onClick = {
            actions.onTouchInput()
            actions.onSelectSubcategory(SettingsSubcategory.DIAGNOSTICS_LOGS)
        },
        modifier = Modifier.testTag("settings_subcard_diagnostics_logs")
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = "Credentials & API keys stay AES-256-GCM encrypted in Android Keystore and are never exported in backups or diagnostic logs.",
                style = MaterialTheme.typography.bodySmall,
                color = InfinityColors.TextSecondary
            )
        }
    }
}
