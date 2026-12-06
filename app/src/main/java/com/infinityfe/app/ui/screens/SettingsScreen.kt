package com.infinityfe.app.ui.screens

import android.os.Build
import android.os.Environment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.data.repository.AndroidAppInfo
import com.infinityfe.app.display.InputMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.display.classifyThorDisplay
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.CustomEmulatorDialog
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.theme.LocalThorDisplayMetrics
import com.infinityfe.app.ui.viewmodel.AppFolderInfo
import com.infinityfe.app.ui.viewmodel.InfinityUiState

data class SettingsActions(
    val onSelectCategory: (SettingsCategory?) -> Unit,
    val onSelectSubcategory: (SettingsSubcategory?) -> Unit,
    val onNavigateBack: () -> Unit,
    val onSetSettingsDetailItemCount: (Int) -> Unit,
    val onPickRomRootTree: () -> Unit,
    val onSetManualRomRootPath: (String) -> Unit,
    val onPickMediaRootTree: () -> Unit,
    val onSetManualMediaRootPath: (String) -> Unit,
    val onClearMediaRoot: () -> Unit,
    val onPickPlatformFolder: (platformId: String) -> Unit,
    val onRequestAllFilesAccess: () -> Unit,
    val onTriggerScan: () -> Unit,
    val onSetUseSortedConsolesFolder: (Boolean) -> Unit,
    val onSetScreenMode: (ScreenMode) -> Unit,
    val onSetDualScreenPreset: (DualScreenPreset) -> Unit,
    val onToggleScreenSwap: () -> Unit,
    val onSetPreferredSecondaryDisplayId: (Int?) -> Unit,
    val onReopenSecondaryScreen: () -> Unit,
    val onSetCompanionEnabled: (Boolean) -> Unit,
    val onSetAutoYieldDualScreenEmulators: (Boolean) -> Unit,
    val onSetCompanionDimOled: (Boolean) -> Unit,
    val onSetAutoImportLocalMedia: (Boolean) -> Unit,
    val onSaveScraperCredentials: (steamGridKey: String, ssUser: String, ssPass: String) -> Unit,
    val onTriggerBatchScrape: (onlyMissing: Boolean) -> Unit,
    val onCancelBatchScrape: () -> Unit,
    val onSetPlatformDefaultEmulator: (platformId: String, emulatorId: String?) -> Unit,
    val onSaveCustomEmulator: (CustomEmulatorEntity) -> Unit,
    val onDeleteCustomEmulator: (String) -> Unit,
    val onRefreshInstalledApps: () -> Unit,
    val onSetAppPinnedGame: (packageName: String, pinned: Boolean) -> Unit,
    val onToggleAppHidden: (packageName: String) -> Unit,
    val onCreateAppFolder: (name: String, accentHex: String) -> Unit,
    val onRenameAppFolder: (folderId: Long, name: String, accentHex: String) -> Unit,
    val onDeleteAppFolder: (folderId: Long) -> Unit,
    val onSetAppInFolder: (folderId: Long, packageName: String, member: Boolean) -> Unit,
    val onSetButtonGlyphStyle: (ButtonGlyphStyle) -> Unit,
    val onSetDynamicAccentEnabled: (Boolean) -> Unit,
    val onSetFixedAccentHex: (String) -> Unit,
    val onSetShowHiddenGames: (Boolean) -> Unit,
    val onSetDeckCompactListMode: (Boolean) -> Unit,
    val onSetHomeLauncherEnabled: (Boolean) -> Unit,
    val onOpenSystemHomeSettings: () -> Unit,
    val onConnectRomm: (String, RommAuthMode, String, String, String) -> Unit,
    val onDisconnectRomm: () -> Unit,
    val onSetRommAutoScrapeAfterDownload: (Boolean) -> Unit,
    val onLoginRa: (String, String) -> Unit,
    val onLogoutRa: () -> Unit,
    val onTouchInput: () -> Unit
)

@Composable
fun SettingsCategoryNavigatorPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    inlineDetail: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val selectedCategory = coord.selectedSettingsCategory
    val selectedSubcategory = coord.selectedSettingsSubcategory

    // On Single-Screen, if a subcategory is selected, render Level 3 Subcategory Detail inline with header
    if (inlineDetail && selectedSubcategory != null) {
        val parentCat = SettingsCategory.parentOf(selectedSubcategory)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(InfinityColors.OledBlack)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isControllerMode) {
                    OutlinedButton(
                        onClick = { actions.onSelectSubcategory(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("settings_inline_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(parentCat.label)
                    }
                }
                Text(
                    text = if (isControllerMode) "${parentCat.label} › ${selectedSubcategory.label}" else selectedSubcategory.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = InfinityColors.TextPrimary
                )
            }
            SettingsSubcategoryDetailPane(
                uiState = uiState,
                actions = actions,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedCategory == null) {
            // Level 1: Settings Categories
            Text(
                text = "Settings Categories",
                style = MaterialTheme.typography.titleLarge,
                color = InfinityColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            SettingsCategory.entries.forEach { category ->
                val isFocused = isControllerMode && coord.focusedSettingsCategory == category
                val catIcon = when (category) {
                    SettingsCategory.LIBRARY_STORAGE -> Icons.Rounded.Storage
                    SettingsCategory.DISPLAY_DUAL_SCREEN -> Icons.Rounded.Devices
                    SettingsCategory.ACCOUNTS_SERVICES -> Icons.Rounded.AccountCircle
                    SettingsCategory.EMULATORS_APPS -> Icons.Rounded.Gamepad
                    SettingsCategory.CONTROLS_APPEARANCE -> Icons.Rounded.Palette
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isFocused) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
                    border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, if (isFocused) accent else InfinityColors.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_category_${category.name.lowercase()}")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            actions.onSelectCategory(category)
                            if (!inlineDetail) {
                                actions.onSelectSubcategory(category.subcategories.first())
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.padding(10.dp).size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isFocused) accent else InfinityColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(category.description, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)
                            Text(
                                text = "${category.subcategories.size} subcategories",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (isFocused) accent else InfinityColors.TextMuted
                        )
                    }
                }
            }
        } else {
            // Level 2: Subcategories inside Selected Category
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isControllerMode) {
                    OutlinedButton(
                        onClick = { actions.onSelectCategory(null) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("settings_categories_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Categories", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Categories")
                    }
                }
                Text(
                    text = selectedCategory.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = InfinityColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            val highlightedSub = when {
                isControllerMode && !coord.settingsDetailFocused ->
                    coord.focusedSettingsSubcategory?.takeIf { it in selectedCategory.subcategories }
                        ?: selectedSubcategory?.takeIf { it in selectedCategory.subcategories }
                        ?: selectedCategory.subcategories.firstOrNull()
                else -> selectedSubcategory
            }

            selectedCategory.subcategories.forEach { sub ->
                val isSelected = sub == highlightedSub
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else InfinityColors.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_subcategory_${sub.name.lowercase()}")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { actions.onSelectSubcategory(sub) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = sub.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) accent else InfinityColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = sub.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InfinityColors.TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (isSelected) accent else InfinityColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsSubcategoryDetailPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val coord = uiState.coordinator
    val isControllerMode = coord.inputMode == InputMode.CONTROLLER
    val category = coord.selectedSettingsCategory ?: coord.focusedSettingsCategory
    val subcategory = coord.selectedSettingsSubcategory
        ?: coord.focusedSettingsSubcategory?.takeIf { it in category.subcategories }
        ?: category.subcategories.first()

    var editingCustomEmu by remember { mutableStateOf<CustomEmulatorEntity?>(null) }
    var showCreateCustomEmu by remember { mutableStateOf(false) }
    var showCreateAppFolder by remember { mutableStateOf(false) }
    var editingAppFolder by remember { mutableStateOf<AppFolderInfo?>(null) }
    var pickingAppsForFolderId by remember { mutableStateOf<Long?>(null) }

    val detailActions = mutableListOf<() -> Unit>()
    fun registerAction(action: () -> Unit): Boolean {
        val idx = detailActions.size
        detailActions += action
        return isControllerMode && coord.settingsDetailFocused && coord.focusedSettingsItemIndex == idx
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(InfinityColors.OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Breadcrumb header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text("Settings", style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextMuted)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(14.dp))
            Text(category.label, style = MaterialTheme.typography.labelMedium, color = InfinityColors.TextSecondary)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InfinityColors.TextMuted, modifier = Modifier.size(14.dp))
            Text(subcategory.label, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.Bold)
        }

        when (subcategory) {
            SettingsSubcategory.STORAGE_PERMISSIONS_ROOT -> {
                val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Environment.isExternalStorageManager()
                } else {
                    true
                }
                var manualPath by remember(uiState.settings.romRootPath) {
                    mutableStateOf(uiState.settings.romRootPath ?: "/storage/emulated/0/ROMs")
                }
                var manualMediaPath by remember(uiState.settings.mediaRootPath) {
                    mutableStateOf(uiState.settings.mediaRootPath ?: "/storage/emulated/0/InfinityFE/Media")
                }

                SettingsCard("Storage Permissions & Root ROM Folder") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All Files Access (Direct POSIX Paths)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (hasAllFiles) "Granted — best compatibility with RetroArch, Dolphin & NetherSX2" else "Recommended for fast scanning & ES-DE media discovery",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasAllFiles) InfinityColors.Success else InfinityColors.Warning
                            )
                        }
                        if (!hasAllFiles) {
                            val grantFocused = registerAction(actions.onRequestAllFilesAccess)
                            Button(
                                onClick = actions.onRequestAllFilesAccess,
                                modifier = Modifier.settingsFocusIndicator(grantFocused, accent)
                            ) {
                                Text("Grant")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Current ROM Root: ${uiState.settings.romRootPath ?: uiState.settings.romRootTreeUri ?: "Not configured"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val pickFocused = registerAction(actions.onPickRomRootTree)
                        Button(
                            onClick = actions.onPickRomRootTree,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_rom_folder_button")
                                .settingsFocusIndicator(pickFocused, accent)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick ROM Folder", fontWeight = FontWeight.Bold)
                        }
                        val scanFocused = registerAction {
                            if (!uiState.scanProgress.isScanning) actions.onTriggerScan()
                        }
                        OutlinedButton(
                            onClick = actions.onTriggerScan,
                            enabled = !uiState.scanProgress.isScanning,
                            modifier = Modifier.weight(1f).settingsFocusIndicator(scanFocused, accent)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (uiState.scanProgress.isScanning) "Scanning..." else "Rescan Library")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualPath,
                            onValueChange = { manualPath = it },
                            label = { Text("Direct ROM Folder Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        val manualFocused = registerAction { actions.onSetManualRomRootPath(manualPath) }
                        OutlinedButton(
                            onClick = { actions.onSetManualRomRootPath(manualPath) },
                            modifier = Modifier.settingsFocusIndicator(manualFocused, accent)
                        ) {
                            Text("Use & Scan")
                        }
                    }
                }

                SettingsCard("Scraped Media Folder") {
                    Text(
                        text = "Used both to import local ES-DE/Daijisho media during library scans and to store newly scraped box art, heroes, and logos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Current Media Folder: ${uiState.settings.mediaRootPath ?: uiState.settings.mediaRootTreeUri ?: "App-private storage (default)"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val pickMediaFocused = registerAction(actions.onPickMediaRootTree)
                        Button(
                            onClick = actions.onPickMediaRootTree,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_media_folder_button")
                                .settingsFocusIndicator(pickMediaFocused, accent)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Media Folder", fontWeight = FontWeight.Bold)
                        }
                        val hasCustomMedia = uiState.settings.mediaRootPath != null || uiState.settings.mediaRootTreeUri != null
                        val clearMediaFocused = registerAction {
                            if (hasCustomMedia) actions.onClearMediaRoot()
                        }
                        OutlinedButton(
                            onClick = actions.onClearMediaRoot,
                            enabled = hasCustomMedia,
                            modifier = Modifier.settingsFocusIndicator(clearMediaFocused, accent)
                        ) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualMediaPath,
                            onValueChange = { manualMediaPath = it },
                            label = { Text("Direct Scraped Media Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        val manualMediaFocused = registerAction { actions.onSetManualMediaRootPath(manualMediaPath) }
                        OutlinedButton(
                            onClick = { actions.onSetManualMediaRootPath(manualMediaPath) },
                            modifier = Modifier.settingsFocusIndicator(manualMediaFocused, accent)
                        ) {
                            Text("Save Path")
                        }
                    }
                }
            }

            SettingsSubcategory.PLATFORM_FOLDERS -> {
                SettingsCard("Per-Platform Folder Overrides") {
                    uiState.platforms.forEach { pwc ->
                        val p = pwc.platform
                        val rowFocused = registerAction { actions.onPickPlatformFolder(p.id) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .settingsFocusIndicator(rowFocused, accent)
                                .clickable { actions.onPickPlatformFolder(p.id) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${p.displayName} (${pwc.gameCount})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (rowFocused) accent else InfinityColors.TextPrimary
                                )
                                Text(
                                    text = p.customFolderPath ?: p.customTreeUri ?: "ES-DE: ${p.primaryEsdeFolder()} • Aliases: ${p.folderNamesCsv}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextMuted
                                )
                            }
                            if (!isControllerMode) {
                                OutlinedButton(onClick = { actions.onPickPlatformFolder(p.id) }) {
                                    Text("Set Folder")
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY -> {
                SettingsCard("Library Scan & Visibility") {
                    val scanFocused = registerAction {
                        if (!uiState.scanProgress.isScanning) actions.onTriggerScan()
                    }
                    Button(
                        onClick = actions.onTriggerScan,
                        enabled = !uiState.scanProgress.isScanning,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                        modifier = Modifier.settingsFocusIndicator(scanFocused, accent)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.scanProgress.isScanning) "Scanning..." else "Scan All ROM Folders", fontWeight = FontWeight.Bold)
                    }

                    if (uiState.scanProgress.isScanning || !uiState.scanProgress.lastMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        if (uiState.scanProgress.isScanning) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Scanning ${uiState.scanProgress.currentPlatform} (${uiState.scanProgress.scannedFiles} files)...",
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

                    Spacer(Modifier.height(8.dp))
                    val sortedViewFocused = registerAction {
                        actions.onSetUseSortedConsolesFolder(!uiState.settings.useSortedConsolesFolder)
                    }
                    SettingSwitchRow(
                        title = "Group Consoles in Sorted Folders",
                        subtitle = "Shows a Consoles folder (Handheld, Home Console, Hybrid, Arcade, Computers & Ports) or turns off to show all populated consoles directly",
                        checked = uiState.settings.useSortedConsolesFolder,
                        onCheckedChange = actions.onSetUseSortedConsolesFolder,
                        isFocused = sortedViewFocused
                    )
                    val hiddenFocused = registerAction { actions.onSetShowHiddenGames(!uiState.settings.showHiddenGames) }
                    SettingSwitchRow(
                        title = "Show Hidden Games",
                        subtitle = "Reveal games hidden from the main Local Library",
                        checked = uiState.settings.showHiddenGames,
                        onCheckedChange = actions.onSetShowHiddenGames,
                        isFocused = hiddenFocused
                    )
                    val compactFocused = registerAction { actions.onSetDeckCompactListMode(!uiState.settings.deckCompactListMode) }
                    SettingSwitchRow(
                        title = "Compact Deck List Mode",
                        subtitle = "Show games in a dense list on the bottom Control Deck instead of a 3-column grid",
                        checked = uiState.settings.deckCompactListMode,
                        onCheckedChange = actions.onSetDeckCompactListMode,
                        isFocused = compactFocused
                    )
                }
            }

            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> {
                val metrics = LocalThorDisplayMetrics.current
                SettingsCard("Live Display Diagnostics (AYN Thor Max)") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InfinityColors.SurfaceElevated,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Active Viewport: ${metrics.widthDp}×${metrics.heightDp} dp • ${metrics.screenClass.label} • Landscape Locked",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            Text(
                                text = "AYN Thor Target: Top 6.0\" 1920×1080 (16:9, 120Hz) • Bottom 3.92\" 1240×1080 (31:27, 60Hz)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InfinityColors.TextSecondary
                            )
                        }
                    }
                    if (uiState.topology.allDisplays.isEmpty()) {
                        Text("Detecting displays...", color = InfinityColors.TextMuted)
                    } else {
                        uiState.topology.allDisplays.forEach { d ->
                            val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
                            val thorRole = classifyThorDisplay(d)
                            val dispFocused = registerAction {
                                if (!d.isDefault) actions.onSetPreferredSecondaryDisplayId(d.id)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (dispFocused) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceElevated,
                                border = BorderStroke(
                                    if (dispFocused || isChosenSecondary) 1.5.dp else 1.dp,
                                    if (dispFocused || isChosenSecondary) accent else InfinityColors.BorderSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .settingsFocusIndicator(dispFocused, accent)
                                    .clickable {
                                        if (!d.isDefault) actions.onSetPreferredSecondaryDisplayId(d.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Display ${d.id}: ${d.name}" +
                                                (if (d.isDefault) " [PRIMARY]" else "") +
                                                (if (isChosenSecondary) " [ACTIVE 2ND]" else ""),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isChosenSecondary || dispFocused) accent else InfinityColors.TextPrimary
                                        )
                                        Text(
                                            text = "${d.landscapeWidthPx}×${d.landscapeHeightPx} (${d.aspectLabel}) @ ${d.refreshRateHz.toInt()}Hz • ${d.densityDpi}dpi" +
                                                if (d.isPresentation) " • FLAG_PRESENTATION" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextSecondary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = InfinityColors.SurfaceObsidian,
                                        border = BorderStroke(1.dp, InfinityColors.BorderSubtle)
                                    ) {
                                        Text(
                                            text = thorRole.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val autoFocused = registerAction { actions.onSetPreferredSecondaryDisplayId(null) }
                        OutlinedButton(
                            onClick = { actions.onSetPreferredSecondaryDisplayId(null) },
                            modifier = Modifier.settingsFocusIndicator(autoFocused, accent)
                        ) {
                            Text("Auto Select 2nd Display")
                        }
                        val reopenFocused = registerAction(actions.onReopenSecondaryScreen)
                        OutlinedButton(
                            onClick = actions.onReopenSecondaryScreen,
                            modifier = Modifier.settingsFocusIndicator(reopenFocused, accent)
                        ) {
                            Text("Reopen Bottom Screen")
                        }
                    }
                }
            }

            SettingsSubcategory.DUAL_SCREEN_LAYOUT -> {
                SettingsCard("Screen Mode & Layout Presets") {
                    Text("Display Mode", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScreenMode.entries.forEach { mode ->
                            val chipFocused = registerAction { actions.onSetScreenMode(mode) }
                            FilterChip(
                                selected = uiState.settings.screenMode == mode,
                                onClick = { actions.onSetScreenMode(mode) },
                                label = {
                                    Text(
                                        when (mode) {
                                            ScreenMode.AUTO_DUAL -> "Auto Dual-Screen"
                                            ScreenMode.FORCE_SINGLE -> "Force Single-Screen"
                                            ScreenMode.SPLIT_PREVIEW -> "Single-Screen Split Preview"
                                        }
                                    )
                                },
                                modifier = Modifier.settingsFocusIndicator(chipFocused, accent)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Dual-Screen Preset", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val p1Focused = registerAction { actions.onSetDualScreenPreset(DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM) }
                        FilterChip(
                            selected = uiState.settings.dualScreenPreset == DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
                            onClick = { actions.onSetDualScreenPreset(DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM) },
                            label = { Text("Showcase Top + Control Deck Bottom") },
                            modifier = Modifier.settingsFocusIndicator(p1Focused, accent)
                        )
                        val p2Focused = registerAction { actions.onSetDualScreenPreset(DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM) }
                        FilterChip(
                            selected = uiState.settings.dualScreenPreset == DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM,
                            onClick = { actions.onSetDualScreenPreset(DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM) },
                            label = { Text("Library Top + Companion Details Bottom") },
                            modifier = Modifier.settingsFocusIndicator(p2Focused, accent)
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    val swapFocused = registerAction(actions.onToggleScreenSwap)
                    SettingSwitchRow(
                        title = "Swap Top & Bottom Screens",
                        subtitle = "Flips which UI role renders on the 6\" Top vs 3.92\" Bottom screen",
                        checked = uiState.settings.isScreenSwapped,
                        onCheckedChange = { actions.onToggleScreenSwap() },
                        isFocused = swapFocused
                    )
                }
            }

            SettingsSubcategory.IN_GAME_COMPANION -> {
                SettingsCard("In-Game Bottom Companion") {
                    val f0 = registerAction { actions.onSetCompanionEnabled(!uiState.settings.companionEnabled) }
                    SettingSwitchRow(
                        title = "Enable In-Game Companion",
                        subtitle = "Shows cover, session timer, telemetry, and game notes on bottom while playing single-screen games",
                        checked = uiState.settings.companionEnabled,
                        onCheckedChange = actions.onSetCompanionEnabled,
                        isFocused = f0
                    )
                    val f1 = registerAction { actions.onSetAutoYieldDualScreenEmulators(!uiState.settings.autoYieldDualScreenEmulators) }
                    SettingSwitchRow(
                        title = "Auto-yield for Dual-Screen Emulators",
                        subtitle = "Automatically minimizes bottom companion when launching MelonDS, Azahar, DraStic, or Cemu",
                        checked = uiState.settings.autoYieldDualScreenEmulators,
                        onCheckedChange = actions.onSetAutoYieldDualScreenEmulators,
                        isFocused = f1
                    )
                    val f2 = registerAction { actions.onSetCompanionDimOled(!uiState.settings.companionDimOled) }
                    SettingSwitchRow(
                        title = "Start Companion in OLED Blackout",
                        subtitle = "Launches bottom screen dimmed black (#000000) to save battery; double-tap wakes UI",
                        checked = uiState.settings.companionDimOled,
                        onCheckedChange = actions.onSetCompanionDimOled,
                        isFocused = f2
                    )
                }
            }

            SettingsSubcategory.ROMM_ACCOUNT -> {
                var serverUrl by remember(uiState.settings.rommServerUrl) {
                    mutableStateOf(uiState.settings.rommServerUrl.ifBlank { "http://192.168.1.50:3000" })
                }
                var authMode by remember(uiState.settings.rommAuthMode) { mutableStateOf(uiState.settings.rommAuthMode) }
                var username by remember(uiState.settings.rommUsername) { mutableStateOf(uiState.settings.rommUsername) }
                var password by remember(uiState.settings.rommPassword) { mutableStateOf(uiState.settings.rommPassword) }
                var token by remember(uiState.settings.rommApiToken) { mutableStateOf(uiState.settings.rommApiToken) }

                SettingsCard("RomM Server Connection") {
                    val romm = uiState.rommState
                    Text(
                        text = if (romm.isConnected) "Connected as ${romm.user?.username ?: "User"} (${romm.serverUrl})" else "Not connected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (romm.isConnected) InfinityColors.Success else InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("RomM Server URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val credFocused = registerAction { authMode = RommAuthMode.CREDENTIALS }
                        FilterChip(
                            selected = authMode == RommAuthMode.CREDENTIALS,
                            onClick = { authMode = RommAuthMode.CREDENTIALS },
                            label = { Text("Username & Password") },
                            modifier = Modifier.settingsFocusIndicator(credFocused, accent)
                        )
                        val tokFocused = registerAction { authMode = RommAuthMode.API_TOKEN }
                        FilterChip(
                            selected = authMode == RommAuthMode.API_TOKEN,
                            onClick = { authMode = RommAuthMode.API_TOKEN },
                            label = { Text("Client API Token") },
                            modifier = Modifier.settingsFocusIndicator(tokFocused, accent)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (authMode == RommAuthMode.CREDENTIALS) {
                        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    } else {
                        OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Client API Token") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val connectFocused = registerAction {
                            actions.onConnectRomm(serverUrl, authMode, username, password, token)
                        }
                        Button(
                            onClick = { actions.onConnectRomm(serverUrl, authMode, username, password, token) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier.settingsFocusIndicator(connectFocused, accent)
                        ) {
                            Text(if (romm.isConnected) "Reconnect" else "Connect", fontWeight = FontWeight.Bold)
                        }
                        if (romm.isConnected) {
                            val disconnectFocused = registerAction(actions.onDisconnectRomm)
                            OutlinedButton(
                                onClick = actions.onDisconnectRomm,
                                modifier = Modifier.settingsFocusIndicator(disconnectFocused, accent)
                            ) {
                                Text("Disconnect")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val autoScrapeFocused = registerAction {
                        actions.onSetRommAutoScrapeAfterDownload(!uiState.settings.rommAutoScrapeAfterDownload)
                    }
                    SettingSwitchRow(
                        title = "Auto-scrape media after ROM download",
                        subtitle = "Automatically enriches downloaded RomM games with missing covers and hero artwork",
                        checked = uiState.settings.rommAutoScrapeAfterDownload,
                        onCheckedChange = actions.onSetRommAutoScrapeAfterDownload,
                        isFocused = autoScrapeFocused
                    )
                }
            }

            SettingsSubcategory.RETRO_ACHIEVEMENTS_ACCOUNT -> {
                var raUser by remember(uiState.settings.raUsername) { mutableStateOf(uiState.settings.raUsername) }
                var raKey by remember(uiState.settings.raWebApiKey) { mutableStateOf(uiState.settings.raWebApiKey) }

                SettingsCard("RetroAchievements Account") {
                    val ra = uiState.raState
                    Text(
                        text = if (ra.isLoggedIn) "Signed in as ${ra.username} (${ra.profile?.totalPoints ?: 0} pts)" else "Not signed in",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ra.isLoggedIn) InfinityColors.Success else InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = raUser, onValueChange = { raUser = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = raKey, onValueChange = { raKey = it }, label = { Text("Web API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val loginFocused = registerAction { actions.onLoginRa(raUser, raKey) }
                        Button(
                            onClick = { actions.onLoginRa(raUser, raKey) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier.settingsFocusIndicator(loginFocused, accent)
                        ) {
                            Text(if (ra.isLoggedIn) "Re-sync Account" else "Sign In", fontWeight = FontWeight.Bold)
                        }
                        if (ra.isLoggedIn) {
                            val logoutFocused = registerAction(actions.onLogoutRa)
                            OutlinedButton(
                                onClick = actions.onLogoutRa,
                                modifier = Modifier.settingsFocusIndicator(logoutFocused, accent)
                            ) {
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.ARTWORK_SCRAPERS -> {
                var sgdbKey by remember(uiState.settings.steamGridDbApiKey) { mutableStateOf(uiState.settings.steamGridDbApiKey) }
                var ssUser by remember(uiState.settings.screenScraperUser) { mutableStateOf(uiState.settings.screenScraperUser) }
                var ssPass by remember(uiState.settings.screenScraperPassword) { mutableStateOf(uiState.settings.screenScraperPassword) }

                SettingsCard("Local Media & Online Scrapers") {
                    val autoImportFocused = registerAction {
                        actions.onSetAutoImportLocalMedia(!uiState.settings.autoImportLocalMedia)
                    }
                    SettingSwitchRow(
                        title = "Auto-import ES-DE / Daijisho Media & gamelist.xml",
                        subtitle = "Reads local downloaded_media and gamelist.xml automatically during library scans",
                        checked = uiState.settings.autoImportLocalMedia,
                        onCheckedChange = actions.onSetAutoImportLocalMedia,
                        isFocused = autoImportFocused
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Libretro Thumbnails works automatically with zero account setup. Optionally add SteamGridDB or ScreenScraper credentials for 16:9 heroes, logos, and full synopsis metadata:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sgdbKey,
                        onValueChange = { sgdbKey = it },
                        label = { Text("SteamGridDB API Key (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ssUser,
                            onValueChange = { ssUser = it },
                            label = { Text("ScreenScraper Username") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ssPass,
                            onValueChange = { ssPass = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val saveCredFocused = registerAction { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }
                    Button(
                        onClick = { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) },
                        modifier = Modifier.settingsFocusIndicator(saveCredFocused, accent)
                    ) {
                        Text("Save Credentials")
                    }
                }

                SettingsCard("Batch Artwork Scraping") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val missingFocused = registerAction {
                            if (!uiState.scrapeProgress.isScraping) actions.onTriggerBatchScrape(true)
                        }
                        Button(
                            onClick = { actions.onTriggerBatchScrape(true) },
                            enabled = !uiState.scrapeProgress.isScraping,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier.settingsFocusIndicator(missingFocused, accent)
                        ) {
                            Text("Scrape Missing Covers", fontWeight = FontWeight.Bold)
                        }
                        val allFocused = registerAction {
                            if (!uiState.scrapeProgress.isScraping) actions.onTriggerBatchScrape(false)
                        }
                        OutlinedButton(
                            onClick = { actions.onTriggerBatchScrape(false) },
                            enabled = !uiState.scrapeProgress.isScraping,
                            modifier = Modifier.settingsFocusIndicator(allFocused, accent)
                        ) {
                            Text("Rescrape All")
                        }
                        if (uiState.scrapeProgress.isScraping) {
                            val cancelFocused = registerAction(actions.onCancelBatchScrape)
                            OutlinedButton(
                                onClick = actions.onCancelBatchScrape,
                                modifier = Modifier.settingsFocusIndicator(cancelFocused, accent)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }

                    if (uiState.scrapeProgress.isScraping || !uiState.scrapeProgress.lastMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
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

            SettingsSubcategory.PLATFORM_EMULATORS -> {
                SettingsCard("Platform Default Emulators") {
                    uiState.platforms.forEach { pwc ->
                        val p = pwc.platform
                        val compatible = EmulatorCatalog.profilesForPlatform(p.id, uiState.customEmulators)
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "${p.displayName} (${p.shortName})",
                                style = MaterialTheme.typography.titleMedium,
                                color = InfinityColors.TextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                compatible.forEach { prof ->
                                    val installed = prof.allCandidatePackages().any { it in uiState.installedPackages }
                                    val chipFocused = registerAction { actions.onSetPlatformDefaultEmulator(p.id, prof.id) }
                                    FilterChip(
                                        selected = p.defaultEmulatorId == prof.id,
                                        onClick = { actions.onSetPlatformDefaultEmulator(p.id, prof.id) },
                                        label = { Text(if (installed) "${prof.name} ✓" else prof.name) },
                                        modifier = Modifier.settingsFocusIndicator(chipFocused, accent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.CUSTOM_EMULATORS -> {
                SettingsCard("Custom Emulator Profiles") {
                    val addFocused = registerAction { showCreateCustomEmu = true }
                    Button(
                        onClick = { showCreateCustomEmu = true },
                        modifier = Modifier.settingsFocusIndicator(addFocused, accent)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Custom Emulator")
                    }
                    Spacer(Modifier.height(8.dp))
                    if (uiState.customEmulators.isEmpty()) {
                        Text(
                            text = "No custom emulators defined yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted
                        )
                    } else {
                        uiState.customEmulators.forEach { custom ->
                            val rowFocused = registerAction { editingCustomEmu = custom }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .settingsFocusIndicator(rowFocused, accent)
                                    .clickable { editingCustomEmu = custom }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = custom.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (rowFocused) accent else InfinityColors.TextPrimary
                                    )
                                    Text(
                                        text = "${custom.packageName} • ${custom.uriMode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextSecondary
                                    )
                                }
                                if (!isControllerMode) {
                                    IconButton(onClick = { editingCustomEmu = custom }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { actions.onDeleteCustomEmulator(custom.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = InfinityColors.Danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.ANDROID_GAMES_AND_FOLDERS -> {
                var appQuery by remember { mutableStateOf("") }

                SettingsCard("Custom Console Menu Folders") {
                    Text(
                        text = "Create folders that appear on the Local Library console menu once at least 1 app is added. An app can belong to multiple folders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    val createFolderFocused = registerAction { showCreateAppFolder = true }
                    Button(
                        onClick = { showCreateAppFolder = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                        modifier = Modifier
                            .testTag("create_custom_folder_button")
                            .settingsFocusIndicator(createFolderFocused, accent)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Folder", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))

                    if (uiState.appFolders.isEmpty()) {
                        Text(
                            text = "No custom folders created yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted
                        )
                    } else {
                        uiState.appFolders.forEach { folderInfo ->
                            val f = folderInfo.entity
                            val folderColor = DynamicPaletteExtractor.parseColorSafe(f.accentHex, accent)
                            val rowFocused = registerAction { pickingAppsForFolderId = f.id }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (rowFocused) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceElevated,
                                border = BorderStroke(
                                    if (rowFocused) 1.5.dp else 1.dp,
                                    if (rowFocused) accent else InfinityColors.BorderSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .settingsFocusIndicator(rowFocused, accent)
                                    .clickable { pickingAppsForFolderId = f.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(folderColor)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = f.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InfinityColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (folderInfo.visibleAppCount == 0) {
                                                "0 apps (add 1+ app to show on console menu)"
                                            } else {
                                                "${folderInfo.visibleAppCount} ${if (folderInfo.visibleAppCount == 1) "app" else "apps"}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { pickingAppsForFolderId = f.id },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Apps")
                                    }
                                    if (!isControllerMode) {
                                        IconButton(onClick = { editingAppFolder = folderInfo }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Rename Folder")
                                        }
                                        IconButton(onClick = { actions.onDeleteAppFolder(f.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Folder", tint = InfinityColors.Danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCard("Android Games App Picker") {
                    Text(
                        text = "Detected Android games appear automatically in Android Games. Toggle any installed app below to include it in Android Games.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            placeholder = { Text("Filter installed apps...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (appQuery.isNotEmpty()) {
                                    IconButton(onClick = { appQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        val refreshFocused = registerAction(actions.onRefreshInstalledApps)
                        OutlinedButton(
                            onClick = actions.onRefreshInstalledApps,
                            modifier = Modifier.settingsFocusIndicator(refreshFocused, accent)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    val q = appQuery.trim()
                    val filteredApps = uiState.androidApps.filter { app ->
                        q.isEmpty() ||
                            app.label.contains(q, ignoreCase = true) ||
                            app.packageName.contains(q, ignoreCase = true)
                    }
                    if (filteredApps.isEmpty()) {
                        Text(
                            text = "No matching installed apps found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InfinityColors.TextMuted
                        )
                    } else {
                        filteredApps.forEach { app ->
                            val included = app.isAutoDetectedGame || app.isPinnedGame
                            val appFocused = registerAction {
                                if (!app.isAutoDetectedGame) {
                                    actions.onSetAppPinnedGame(app.packageName, !app.isPinnedGame)
                                } else {
                                    actions.onToggleAppHidden(app.packageName)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .settingsFocusIndicator(appFocused, accent)
                                    .clickable {
                                        if (!app.isAutoDetectedGame) {
                                            actions.onSetAppPinnedGame(app.packageName, !app.isPinnedGame)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (app.isAutoDetectedGame) Icons.Rounded.SportsEsports else Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = if (included && !app.isHidden) accent else InfinityColors.TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (app.isHidden) InfinityColors.TextMuted else InfinityColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusText = buildList {
                                        add(app.packageName)
                                        if (app.isAutoDetectedGame) add("Auto-detected game")
                                        else if (app.isPinnedGame) add("Added to Android Games")
                                        if (app.isHidden) add("Hidden")
                                    }.joinToString(" • ")
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { actions.onToggleAppHidden(app.packageName) }) {
                                    Icon(
                                        imageVector = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (app.isHidden) "Unhide App" else "Hide App",
                                        tint = if (app.isHidden) InfinityColors.Warning else InfinityColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Switch(
                                    checked = included,
                                    enabled = !app.isAutoDetectedGame,
                                    onCheckedChange = { checked ->
                                        actions.onSetAppPinnedGame(app.packageName, checked)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.ANDROID_HOME_LAUNCHER -> {
                SettingsCard("Android Home Launcher Mode") {
                    val toggleFocused = registerAction { actions.onSetHomeLauncherEnabled(!uiState.settings.homeLauncherEnabled) }
                    SettingSwitchRow(
                        title = "Enable Infinity-FE as Home Launcher Option",
                        subtitle = "Disabled by default so it won't hijack your launcher until enabled",
                        checked = uiState.settings.homeLauncherEnabled,
                        onCheckedChange = actions.onSetHomeLauncherEnabled,
                        isFocused = toggleFocused
                    )
                    Spacer(Modifier.height(6.dp))
                    val openFocused = registerAction(actions.onOpenSystemHomeSettings)
                    OutlinedButton(
                        onClick = actions.onOpenSystemHomeSettings,
                        modifier = Modifier.settingsFocusIndicator(openFocused, accent)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android Default Home Settings")
                    }
                }
            }

            SettingsSubcategory.GAMEPAD_PROMPTS -> {
                SettingsCard("Gamepad Face Button Prompts") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val xboxFocused = registerAction { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.XBOX) }
                        FilterChip(
                            selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX,
                            onClick = { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.XBOX) },
                            label = { Text("Xbox (A Confirm / B Back)") },
                            modifier = Modifier.settingsFocusIndicator(xboxFocused, accent)
                        )
                        val nintendoFocused = registerAction { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.NINTENDO) }
                        FilterChip(
                            selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.NINTENDO,
                            onClick = { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.NINTENDO) },
                            label = { Text("Nintendo (B Confirm / A Back)") },
                            modifier = Modifier.settingsFocusIndicator(nintendoFocused, accent)
                        )
                    }
                }
            }

            SettingsSubcategory.THEME_ACCENTS -> {
                SettingsCard("AMOLED Theme & Accent Colors") {
                    val dynFocused = registerAction { actions.onSetDynamicAccentEnabled(!uiState.settings.dynamicAccentEnabled) }
                    SettingSwitchRow(
                        title = "Dynamic OLED Accent Colors",
                        subtitle = "Adapts highlights smoothly to selected console or game box art",
                        checked = uiState.settings.dynamicAccentEnabled,
                        onCheckedChange = actions.onSetDynamicAccentEnabled,
                        isFocused = dynFocused
                    )

                    if (!uiState.settings.dynamicAccentEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Text("Fixed Accent Color", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("#38BDF8", "#6366F1", "#EC4899", "#22C55E", "#F59E0B", "#EF4444").forEach { hex ->
                                val c = DynamicPaletteExtractor.parseColorSafe(hex)
                                val swatchFocused = registerAction { actions.onSetFixedAccentHex(hex) }
                                val isCurrent = uiState.settings.fixedAccentHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .then(
                                            when {
                                                swatchFocused -> Modifier.border(2.5.dp, InfinityColors.TextPrimary, CircleShape)
                                                isCurrent -> Modifier.border(2.dp, InfinityColors.TextSecondary, CircleShape)
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { actions.onSetFixedAccentHex(hex) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val currentItemCount = detailActions.size
    LaunchedEffect(subcategory, currentItemCount) {
        actions.onSetSettingsDetailItemCount(currentItemCount)
    }

    var handledActivateNonce by remember { mutableIntStateOf(coord.settingsActivateNonce) }
    LaunchedEffect(coord.settingsActivateNonce) {
        if (coord.settingsActivateNonce > handledActivateNonce) {
            handledActivateNonce = coord.settingsActivateNonce
            detailActions.getOrNull(coord.focusedSettingsItemIndex)?.invoke()
        }
    }

    if (showCreateCustomEmu) {
        CustomEmulatorDialog(
            onDismiss = { showCreateCustomEmu = false },
            onSave = {
                actions.onSaveCustomEmulator(it)
                showCreateCustomEmu = false
            }
        )
    }

    editingCustomEmu?.let { target ->
        CustomEmulatorDialog(
            initial = target,
            onDismiss = { editingCustomEmu = null },
            onSave = {
                actions.onSaveCustomEmulator(it)
                editingCustomEmu = null
            }
        )
    }

    if (showCreateAppFolder) {
        FolderEditorDialog(
            title = "Create Console Menu Folder",
            initialName = "",
            initialAccentHex = "#38BDF8",
            onTouchInput = actions.onTouchInput,
            onDismiss = { showCreateAppFolder = false },
            onSave = { name, colorHex ->
                actions.onCreateAppFolder(name, colorHex)
                showCreateAppFolder = false
            }
        )
    }

    editingAppFolder?.let { target ->
        FolderEditorDialog(
            title = "Edit Folder",
            initialName = target.entity.name,
            initialAccentHex = target.entity.accentHex,
            onTouchInput = actions.onTouchInput,
            onDismiss = { editingAppFolder = null },
            onSave = { name, colorHex ->
                actions.onRenameAppFolder(target.entity.id, name, colorHex)
                editingAppFolder = null
            }
        )
    }

    pickingAppsForFolderId?.let { targetFolderId ->
        val folderInfo = uiState.appFolders.firstOrNull { it.entity.id == targetFolderId }
        if (folderInfo != null) {
            FolderAppPickerDialog(
                folderInfo = folderInfo,
                allApps = uiState.androidApps,
                onTouchInput = actions.onTouchInput,
                onToggleApp = { packageName, member ->
                    actions.onSetAppInFolder(targetFolderId, packageName, member)
                },
                onDismiss = { pickingAppsForFolderId = null }
            )
        }
    }
}

@Composable
private fun FolderEditorDialog(
    title: String,
    initialName: String,
    initialAccentHex: String,
    onTouchInput: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, accentHex: String) -> Unit
) {
    val palette = listOf("#38BDF8", "#6366F1", "#EC4899", "#22C55E", "#F59E0B", "#EF4444")
    var name by remember { mutableStateOf(initialName) }
    var selectedHex by remember { mutableStateOf(initialAccentHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                            onTouchInput()
                        }
                    }
                }
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val c = DynamicPaletteExtractor.parseColorSafe(hex)
                        val isCurrent = selectedHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (isCurrent) Modifier.border(2.5.dp, InfinityColors.TextPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    onTouchInput()
                                    selectedHex = hex
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onTouchInput()
                    onSave(name.trim(), selectedHex)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onTouchInput()
                onDismiss()
            }) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun FolderAppPickerDialog(
    folderInfo: AppFolderInfo,
    allApps: List<AndroidAppInfo>,
    onTouchInput: () -> Unit,
    onToggleApp: (packageName: String, member: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim()
        allApps.filter { app ->
            q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apps in ${folderInfo.entity.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent()
                                onTouchInput()
                            }
                        }
                    }
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    filtered.forEach { app ->
                        val isMember = folderInfo.entity.id in app.folderIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onTouchInput()
                                    onToggleApp(app.packageName, !isMember)
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = isMember,
                                onCheckedChange = { checked ->
                                    onTouchInput()
                                    onToggleApp(app.packageName, checked)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InfinityColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onTouchInput()
                onDismiss()
            }) {
                Text("Done")
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.settingsFocusIndicator(
    isFocused: Boolean,
    accent: androidx.compose.ui.graphics.Color
): Modifier {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            requester.bringIntoView()
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .then(
            if (isFocused) {
                Modifier.border(2.dp, accent, RoundedCornerShape(10.dp))
            } else {
                Modifier
            }
        )
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InfinityColors.SurfaceObsidian,
        border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InfinityColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isFocused: Boolean = false
) {
    val accent = LocalAccentColor.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .settingsFocusIndicator(isFocused, accent)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isFocused) accent else InfinityColors.TextPrimary
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
