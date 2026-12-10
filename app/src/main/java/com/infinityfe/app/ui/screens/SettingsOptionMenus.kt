package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import com.infinityfe.app.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import com.infinityfe.app.ui.components.InfinityCard
import com.infinityfe.app.ui.components.InfinityPillBadge
import com.infinityfe.app.ui.components.highContrastOnAccent
import com.infinityfe.app.ui.input.ButtonGlyphLabels
import com.infinityfe.app.ui.input.buttonGlyphDisplayName
import com.infinityfe.app.ui.input.buttonGlyphGenerationMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphMenuLabel
import com.infinityfe.app.ui.input.buttonGlyphsFor
import com.infinityfe.app.ui.theme.ConsoleMotion
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.InfinityMonoFont
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.RESTRAINED_THEME_SWATCHES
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
                    glyphs = glyphs
                )

                SettingsSubcategory.LIBRARY_SCANNING -> LibraryScanningMenu(
                    uiState = uiState,
                    actions = actions,
                    focusScope = focusScope,
                    glyphs = glyphs,
                    accent = accent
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
                    accent = accent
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
                    accent = accent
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
    glyphs: ButtonGlyphLabels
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
        title = "Storage & Directories",
        subtitle = "ROM Root: $romRootDisplay"
    )
    if (!hasAllFiles) {
        val fGrant = focusScope.item(
            "lib_all_files", 10,
            meta = FocusedSettingsItemMeta(
                key = "lib_all_files",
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
        "lib_rom_root", 20,
        meta = FocusedSettingsItemMeta(
            key = "lib_rom_root",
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
        "lib_media_root", 30,
        meta = FocusedSettingsItemMeta(
            key = "lib_media_root",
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
            "lib_media_clear", 35,
            meta = FocusedSettingsItemMeta(
                key = "lib_media_clear",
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
        subtitle = "${uiState.allGamesCount} ROMs indexed across ${uiState.platforms.count { it.gameCount > 0 }} consoles"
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
            "lib_scan_incremental", 10,
            meta = FocusedSettingsItemMeta(
                key = "lib_scan_incremental",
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
            "scan_cancel", 20,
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
            "lib_scan_full", 20,
            meta = FocusedSettingsItemMeta(
                key = "lib_scan_full",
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
        "lib_show_hidden", 30,
        meta = FocusedSettingsItemMeta(
            key = "lib_show_hidden",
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
        title = "Artwork & Media Scraping",
        subtitle = "Auto-import ES-DE media or batch scrape missing covers"
    )
    val fAutoImport = focusScope.item(
        "lib_auto_import", 10,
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
            "lib_scrape_missing", 20,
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
            "lib_scrape_cancel", 30,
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
            "lib_scrape_all", 30,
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
private fun BackupAndRestoreMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    val platformOverrideCount = remember(uiState.platforms) {
        uiState.platforms.count { it.platform.customFolderPath != null || it.platform.defaultEmulatorId != null }
    }
    ConsoleSettingsSectionHeader(
        title = "Backup & Restore",
        subtitle = "Exports $platformOverrideCount overrides, ${uiState.customEmulators.size} custom emus & ${uiState.collections.size} collections (keys excluded)"
    )

    val fExport = focusScope.item(
        "sys_backup_export", 10,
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
        "sys_backup_import", 20,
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
                text = "Credentials & API keys stay AES-256-GCM encrypted in Android Keystore and are never exported in backups or diagnostic logs.",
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
        subtitle = "Rotating a phone vertically automatically activates Portrait Dual-Screen Testing Mode"
    )
    val isDualScreenMode = uiState.settings.screenMode == ScreenMode.AUTO_DUAL
    val currentModeLabel = if (isDualScreenMode) "Dual-Screen" else "Single-Screen"
    val modeSubtitle = if (isDualScreenMode) {
        "Dual-Screen ON • Uses both displays on AYN Thor (toggle OFF for Single-Screen)"
    } else {
        "Single-Screen ON • Renders all controls and showcase on the primary display"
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
}

@Composable
private fun InGameCompanionMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels
) {
    ConsoleSettingsSectionHeader(
        title = "In-Game Bottom Companion",
        subtitle = "Control bottom-screen gameplay telemetry, auto-yield, and OLED dimming"
    )
    val fCompEnabled = focusScope.item(
        "disp_companion_enabled", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_enabled",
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
        "disp_auto_yield", 20,
        meta = FocusedSettingsItemMeta(
            key = "disp_auto_yield",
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
        "disp_companion_blackout", 30,
        meta = FocusedSettingsItemMeta(
            key = "disp_companion_blackout",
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
}

@Composable
private fun EmulatorAutoSetupMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    val scan = uiState.emulatorScanResult
    val scanSummary = "${scan.detectedCoreCount} RetroArch cores • ${scan.detectedStandaloneCount} standalone apps"

    ConsoleSettingsSectionHeader(
        title = "Auto-Assign Emulators",
        subtitle = "$scanSummary • RetroArch cores applied first, standalone apps next"
    )

    val fAuto = focusScope.item(
        "emu_auto_detect", 10,
        meta = FocusedSettingsItemMeta(
            key = "emu_auto_detect",
            title = "Auto-Assign Emulators",
            description = "Scans your device for installed RetroArch .so cores and assigns them automatically. For any system without a detected core, it scans standalone apps like Azahar or Eden Duo and assigns them.",
            currentValue = "${scan.detectedCoreCount} cores • ${scan.detectedStandaloneCount} apps",
            kind = SettingsControlKind.ACTION,
            confirmLabel = if (uiState.isScanningEmulators) "Scanning" else "Auto-Assign"
        )
    ) {
        if (!uiState.isScanningEmulators) {
            actions.onAutoDetectEmulators()
        }
    }
    ConsoleActionRow(
        title = if (uiState.isScanningEmulators) "Scanning Emulators & Cores..." else "Auto-Assign Emulators",
        subtitle = if (uiState.isScanningEmulators) {
            "Scanning device for RetroArch cores and standalone emulator apps..."
        } else {
            "$scanSummary • Automatically assigns cores first, apps next"
        },
        valueBadge = if (uiState.isScanningEmulators) "Scanning" else "Auto-Assign",
        icon = Icons.Rounded.AutoAwesome,
        isFocused = fAuto,
        enabled = !uiState.isScanningEmulators,
        accent = accent,
        actionBadgeLabel = "${glyphs.confirm} Auto-Assign",
        onClick = {
            actions.onTouchInput()
            if (!uiState.isScanningEmulators) {
                actions.onAutoDetectEmulators()
            }
        },
        modifier = Modifier.testTag("settings_auto_detect_emulators_btn")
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
            title = "All Files Access",
            required = true,
            description = "Direct POSIX filesystem access for scanning ROM folders, saves, and BIOS files.",
            isGranted = perms.allFilesAccess,
            icon = Icons.Rounded.FolderOpen,
            onAction = actions.onRequestAllFilesAccess
        ),
        PermissionEntrySpec(
            key = "perm_home_launcher",
            order = 20,
            title = "Default Home Launcher",
            required = false,
            description = "Set Infinity-FE as the system home launcher so pressing Home returns directly to Infinity-FE.",
            isGranted = perms.defaultHomeLauncher,
            icon = Icons.Rounded.Home,
            onAction = actions.onRequestDefaultHomeRole
        ),
        PermissionEntrySpec(
            key = "perm_overlay",
            order = 30,
            title = "Display Over Other Apps",
            required = false,
            description = "Allow floating quick-controls and overlays above running emulators.",
            isGranted = perms.displayOverOtherApps,
            icon = Icons.Rounded.Layers,
            onAction = actions.onRequestOverlayPermission
        ),
        PermissionEntrySpec(
            key = "perm_usage_stats",
            order = 40,
            title = "Usage Stats Access",
            required = false,
            description = "Accurate session playtime tracking and foreground emulator detection.",
            isGranted = perms.usageStatsAccess,
            icon = Icons.Rounded.QueryStats,
            onAction = actions.onRequestUsageStatsPermission
        ),
        PermissionEntrySpec(
            key = "perm_notifications",
            order = 50,
            title = "Notifications",
            required = false,
            description = "Background ROM download and media scraping progress alerts.",
            isGranted = perms.notifications,
            icon = Icons.Rounded.Notifications,
            onAction = actions.onRequestNotificationPermission
        ),
        PermissionEntrySpec(
            key = "perm_battery",
            order = 60,
            title = "Unrestricted Battery",
            required = false,
            description = "Prevent Android from killing background RomM downloads or dual-screen companion services.",
            isGranted = perms.unrestrictedBattery,
            icon = Icons.Rounded.BatteryChargingFull,
            onAction = actions.onRequestUnrestrictedBattery
        )
    )

    val requiredItems = items.filter { it.required }
    val optionalItems = items.filterNot { it.required }

    ConsoleSettingsSectionHeader(
        title = "Required Permission",
        subtitle = "${perms.grantedCount}/${perms.totalCount} granted • Refreshes automatically when returning to Infinity-FE"
    )
    requiredItems.forEach { entry ->
        val statusLabel = if (entry.isGranted) "Granted" else "Not Granted"
        val isFocused = focusScope.item(
            key = entry.key,
            order = entry.order,
            meta = FocusedSettingsItemMeta(
                key = entry.key,
                title = entry.title,
                description = entry.description,
                currentValue = "Required • $statusLabel",
                kind = SettingsControlKind.ACTION,
                confirmLabel = if (entry.isGranted) "Manage" else "Grant"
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
        title = "Optional Permissions & Roles",
        subtitle = "Enhance Home integration, playtime accuracy, overlays, alerts & background reliability"
    )
    optionalItems.forEach { entry ->
        val statusLabel = if (entry.isGranted) "Granted" else "Not Granted"
        val isFocused = focusScope.item(
            key = entry.key,
            order = entry.order,
            meta = FocusedSettingsItemMeta(
                key = entry.key,
                title = entry.title,
                description = entry.description,
                currentValue = "Optional • $statusLabel",
                kind = SettingsControlKind.ACTION,
                confirmLabel = if (entry.isGranted) "Manage" else "Grant"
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
    val statusText = if (entry.isGranted) "Granted" else "Not Granted"
    val tagText = if (entry.required) "Required" else "Optional"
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
                    text = "$confirmGlyph ${if (entry.isGranted) "Manage" else "Grant"}",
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
        title = "Android Home Launcher",
        subtitle = "Set Infinity-FE as your primary Home screen across both displays"
    )
    val fHomeSystem = focusScope.item(
        "sys_home_settings", 10,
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

    ConsoleSettingsSectionHeader(
        title = "About Infinity",
        subtitle = "Dual-screen handheld console OS & launcher identity"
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
                    Text(
                        text = "INFINITY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InfinityColors.TextPrimary
                    )
                    InfinityPillBadge(
                        text = "v${BuildConfig.VERSION_NAME}",
                        accent = accent,
                        compact = true,
                        monospace = true
                    )
                }
                Text(
                    text = "AYN Thor Dual-Screen Console OS • Neutral OLED Obsidian",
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
    ConsoleSettingsSectionHeader(title = "Prompts & Button Mapping")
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
            title = "Button Glyph Family",
            description = "Choose Xbox, PlayStation, Nintendo, or Generic controller families across all HUDs, prompt bars, and action badges.",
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
        title = "Button Glyph Family",
        currentValue = currentGlyphText,
        subtitle = "Xbox, PlayStation, Nintendo & Generic families",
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
            title = "Console Generation Style",
            description = if (hasMultipleGenerations) {
                "Pick the exact ${buttonGlyphDisplayName(currentStyle)} hardware era with authentic cap silhouettes, palettes, and button labels."
            } else {
                "Generic uses uniform neutral monochrome capsules."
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
        title = "Console Generation",
        currentValue = if (hasMultipleGenerations) currentGenerationText else "Neutral Monochrome",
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
                    text = "LIVE GLYPH PREVIEW • ${currentGeneration.shortLabel.uppercase()}",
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
        "ctrl_haptics", 30,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_haptics",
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
}

@Composable
private fun AnalogSensitivityMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope
) {
    ConsoleSettingsSectionHeader(
        title = "Analog Stick Sensitivity",
        subtitle = "Adjust how far the thumbstick must tilt before cursor navigation triggers"
    )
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
        "ctrl_deadzone", 10,
        meta = FocusedSettingsItemMeta(
            key = "ctrl_deadzone",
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
private fun AppearanceAndThemeMenu(
    uiState: InfinityUiState,
    actions: SettingsActions,
    focusScope: DetailFocusScope,
    glyphs: ButtonGlyphLabels,
    accent: Color
) {
    ConsoleSettingsSectionHeader(
        title = "OLED Theme & Unified Accent",
        subtitle = "Obsidian OLED surfaces with one unified accent and optional Local Library backdrop wash"
    )

    val swatches = RESTRAINED_THEME_SWATCHES
    val curIdx = swatches.indexOfFirst { (hex, _) ->
        uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
    }.let { if (it >= 0) it else 0 }
    val currentSwatch = swatches[curIdx]
    val fSwatch = focusScope.item(
        "disp_accent_picker", 10,
        meta = FocusedSettingsItemMeta(
            key = "disp_accent_picker",
            title = "Unified Accent Color",
            description = "Left / Right cycles through 6 curated obsidian-grade accent presets across all screens.",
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
        title = "Unified Accent Color",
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
        color = InfinityColors.GlassSurfaceBottom,
        border = BorderStroke(1.dp, InfinityColors.HairlineBorder),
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
                val swatchColor = remember(hex, accent) {
                    DynamicPaletteExtractor.parseColorSafe(hex, accent)
                }
                val isSelected = uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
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
                    Surface(
                        shape = CircleShape,
                        color = swatchColor,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, ringColor),
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                val s = swatchScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                    ) {}
                    Text(
                        text = name.substringBefore(' '),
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
            title = "Library Box-Art Backdrop Glow",
            description = "Subtly tints only the Local Library backdrop from focused box art while keeping all UI chrome locked to your unified accent.",
            currentValue = if (uiState.settings.dynamicAccentEnabled) "On" else "Off",
            kind = SettingsControlKind.TOGGLE,
            confirmLabel = "Toggle",
            accentHex = uiState.settings.fixedAccentHex
        )
    ) { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
    ConsoleToggleRow(
        title = "Library Box-Art Backdrop Glow",
        subtitle = "Subtly tints only the Local Library backdrop from cover art; UI chrome stays unified",
        checked = uiState.settings.dynamicAccentEnabled,
        onCheckedChange = {
            actions.onTouchInput()
            actions.onSetDynamicAccentEnabled(it)
        },
        isFocused = fDyn,
        confirmGlyph = glyphs.confirm
    )

    ConsoleSettingsSectionHeader(
        title = "Startup Setup Wizard",
        subtitle = "Restore factory folder paths (/storage/emulated/0/Infinity FE) and re-run onboarding"
    )
    val fResetWizard = focusScope.item(
        "disp_reset_wizard", 30,
        meta = FocusedSettingsItemMeta(
            key = "disp_reset_wizard",
            title = "Reset & Re-run Wizard",
            description = "Resets Setup Wizard choices back to factory defaults (/storage/emulated/0/Infinity FE) and opens Step 1.",
            currentValue = "7-Step Guide",
            kind = SettingsControlKind.ACTION,
            confirmLabel = "Re-run"
        )
    ) { actions.onResetAndRerunWizard() }
    ConsoleActionRow(
        title = "Reset & Re-run Wizard",
        subtitle = "Restore defaults (/storage/emulated/0/Infinity FE) and launch Step 1",
        valueBadge = "Step 1–7",
        icon = Icons.Rounded.RestartAlt,
        isFocused = fResetWizard,
        actionBadgeLabel = "${glyphs.confirm} Start",
        onClick = {
            actions.onTouchInput()
            actions.onResetAndRerunWizard()
        }
    )
}
