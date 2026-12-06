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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.infinityfe.app.data.db.CustomEmulatorEntity
import com.infinityfe.app.data.prefs.ButtonGlyphStyle
import com.infinityfe.app.data.prefs.DualScreenPreset
import com.infinityfe.app.data.prefs.RommAuthMode
import com.infinityfe.app.data.prefs.ScreenMode
import com.infinityfe.app.display.SettingsCategory
import com.infinityfe.app.display.SettingsSubcategory
import com.infinityfe.app.emulator.EmulatorCatalog
import com.infinityfe.app.ui.components.CustomEmulatorDialog
import com.infinityfe.app.ui.theme.DynamicPaletteExtractor
import com.infinityfe.app.ui.theme.InfinityColors
import com.infinityfe.app.ui.theme.LocalAccentColor
import com.infinityfe.app.ui.viewmodel.InfinityUiState

data class SettingsActions(
    val onSelectCategory: (SettingsCategory?) -> Unit,
    val onSelectSubcategory: (SettingsSubcategory?) -> Unit,
    val onNavigateBack: () -> Unit,
    val onPickRomRootTree: () -> Unit,
    val onSetManualRomRootPath: (String) -> Unit,
    val onPickPlatformFolder: (platformId: String) -> Unit,
    val onRequestAllFilesAccess: () -> Unit,
    val onTriggerScan: () -> Unit,
    val onLoadDemoLibrary: () -> Unit,
    val onClearDemoLibrary: () -> Unit,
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
    val onLogoutRa: () -> Unit
)

@Composable
fun SettingsCategoryNavigatorPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    inlineDetail: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val selectedCategory = uiState.coordinator.selectedSettingsCategory
    val selectedSubcategory = uiState.coordinator.selectedSettingsSubcategory

    // On Single-Screen, if a subcategory is selected, render Level 3 Subcategory Detail inline with back header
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
                OutlinedButton(
                    onClick = { actions.onSelectSubcategory(null) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(parentCat.label)
                }
                Text(
                    text = selectedSubcategory.label,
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
                val catIcon = when (category) {
                    SettingsCategory.LIBRARY_STORAGE -> Icons.Rounded.Storage
                    SettingsCategory.DISPLAY_DUAL_SCREEN -> Icons.Rounded.Devices
                    SettingsCategory.ACCOUNTS_SERVICES -> Icons.Rounded.AccountCircle
                    SettingsCategory.EMULATORS_APPS -> Icons.Rounded.Gamepad
                    SettingsCategory.CONTROLS_APPEARANCE -> Icons.Rounded.Palette
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InfinityColors.SurfaceObsidian,
                    border = BorderStroke(1.dp, InfinityColors.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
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
                            Text(category.label, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary, fontWeight = FontWeight.Bold)
                            Text(category.description, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)
                            Text(
                                text = "${category.subcategories.size} subcategories",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = InfinityColors.TextMuted)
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
                OutlinedButton(
                    onClick = { actions.onSelectCategory(null) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Categories", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Categories")
                }
                Text(
                    text = selectedCategory.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = InfinityColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            selectedCategory.subcategories.forEach { sub ->
                val isSelected = sub == selectedSubcategory
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) accent.copy(alpha = 0.14f) else InfinityColors.SurfaceObsidian,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else InfinityColors.BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSubcategoryDetailPane(
    uiState: InfinityUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val category = uiState.coordinator.selectedSettingsCategory ?: SettingsCategory.LIBRARY_STORAGE
    val subcategory = uiState.coordinator.selectedSettingsSubcategory ?: category.subcategories.first()

    var editingCustomEmu by remember { mutableStateOf<CustomEmulatorEntity?>(null) }
    var showCreateCustomEmu by remember { mutableStateOf(false) }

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
                            Button(onClick = actions.onRequestAllFilesAccess) {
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
                        Button(
                            onClick = actions.onPickRomRootTree,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Folder (SAF)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = actions.onTriggerScan,
                            enabled = !uiState.scanProgress.isScanning,
                            modifier = Modifier.weight(1f)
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
                            label = { Text("Direct Folder Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { actions.onSetManualRomRootPath(manualPath) }) {
                            Text("Use & Scan")
                        }
                    }
                }

                SettingsCard("Sample Preview Library") {
                    Text(
                        text = "Load curated sample entries to test the dual-screen showcase, collections, and companion layout before adding ROMs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InfinityColors.TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = actions.onLoadDemoLibrary) { Text("Load Sample Library") }
                        OutlinedButton(onClick = actions.onClearDemoLibrary) { Text("Clear Sample Entries") }
                    }
                }
            }

            SettingsSubcategory.PLATFORM_FOLDERS -> {
                SettingsCard("Per-Platform Folder Overrides") {
                    uiState.platforms.forEach { pwc ->
                        val p = pwc.platform
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.displayName} (${pwc.gameCount})", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = p.customFolderPath ?: p.customTreeUri ?: "Auto-mapped subfolders: ${p.folderNamesCsv}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InfinityColors.TextMuted
                                )
                            }
                            OutlinedButton(onClick = { actions.onPickPlatformFolder(p.id) }) {
                                Text("Set Folder")
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.LIBRARY_SCANNING_VISIBILITY -> {
                SettingsCard("Library Scan & Visibility") {
                    Button(
                        onClick = actions.onTriggerScan,
                        enabled = !uiState.scanProgress.isScanning,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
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
                    SettingSwitchRow(
                        title = "Show Hidden Games",
                        subtitle = "Reveal games hidden from the main Local Library",
                        checked = uiState.settings.showHiddenGames,
                        onCheckedChange = actions.onSetShowHiddenGames
                    )
                    SettingSwitchRow(
                        title = "Compact Deck List Mode",
                        subtitle = "Show games in a dense list on the bottom Control Deck instead of a 3-column grid",
                        checked = uiState.settings.deckCompactListMode,
                        onCheckedChange = actions.onSetDeckCompactListMode
                    )
                }
            }

            SettingsSubcategory.DISPLAY_DIAGNOSTICS -> {
                SettingsCard("Live Display Diagnostics (AYN Thor Max)") {
                    if (uiState.topology.allDisplays.isEmpty()) {
                        Text("Detecting displays...", color = InfinityColors.TextMuted)
                    } else {
                        uiState.topology.allDisplays.forEach { d ->
                            val isChosenSecondary = uiState.topology.secondaryDisplay?.id == d.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InfinityColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (isChosenSecondary) accent else InfinityColors.BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable {
                                        if (!d.isDefault) actions.onSetPreferredSecondaryDisplayId(d.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Display ${d.id}: ${d.name}" +
                                                (if (d.isDefault) " [PRIMARY]" else "") +
                                                (if (isChosenSecondary) " [ACTIVE 2ND]" else ""),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isChosenSecondary) accent else InfinityColors.TextPrimary
                                        )
                                        Text(
                                            text = "${d.widthPx}×${d.heightPx} (${d.aspectLabel}) @ ${d.refreshRateHz.toInt()}Hz • ${d.densityDpi}dpi" +
                                                if (d.isPresentation) " • FLAG_PRESENTATION" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfinityColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { actions.onSetPreferredSecondaryDisplayId(null) }) {
                            Text("Auto Select 2nd Display")
                        }
                        OutlinedButton(onClick = actions.onReopenSecondaryScreen) {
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
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Dual-Screen Preset", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.settings.dualScreenPreset == DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM,
                            onClick = { actions.onSetDualScreenPreset(DualScreenPreset.SHOWCASE_TOP_DECK_BOTTOM) },
                            label = { Text("Showcase Top + Control Deck Bottom") }
                        )
                        FilterChip(
                            selected = uiState.settings.dualScreenPreset == DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM,
                            onClick = { actions.onSetDualScreenPreset(DualScreenPreset.LIBRARY_TOP_DETAILS_BOTTOM) },
                            label = { Text("Library Top + Companion Details Bottom") }
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    SettingSwitchRow(
                        title = "Swap Top & Bottom Screens",
                        subtitle = "Flips which UI role renders on the 6\" Top vs 3.92\" Bottom screen",
                        checked = uiState.settings.isScreenSwapped,
                        onCheckedChange = { actions.onToggleScreenSwap() }
                    )
                }
            }

            SettingsSubcategory.IN_GAME_COMPANION -> {
                SettingsCard("In-Game Bottom Companion") {
                    SettingSwitchRow(
                        title = "Enable In-Game Companion",
                        subtitle = "Shows cover, session timer, telemetry, and game notes on bottom while playing single-screen games",
                        checked = uiState.settings.companionEnabled,
                        onCheckedChange = actions.onSetCompanionEnabled
                    )
                    SettingSwitchRow(
                        title = "Auto-yield for Dual-Screen Emulators",
                        subtitle = "Automatically minimizes bottom companion when launching MelonDS, Azahar, DraStic, or Cemu",
                        checked = uiState.settings.autoYieldDualScreenEmulators,
                        onCheckedChange = actions.onSetAutoYieldDualScreenEmulators
                    )
                    SettingSwitchRow(
                        title = "Start Companion in OLED Blackout",
                        subtitle = "Launches bottom screen dimmed black (#000000) to save battery; double-tap wakes UI",
                        checked = uiState.settings.companionDimOled,
                        onCheckedChange = actions.onSetCompanionDimOled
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
                        FilterChip(
                            selected = authMode == RommAuthMode.CREDENTIALS,
                            onClick = { authMode = RommAuthMode.CREDENTIALS },
                            label = { Text("Username & Password") }
                        )
                        FilterChip(
                            selected = authMode == RommAuthMode.API_TOKEN,
                            onClick = { authMode = RommAuthMode.API_TOKEN },
                            label = { Text("Client API Token") }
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
                        Button(
                            onClick = { actions.onConnectRomm(serverUrl, authMode, username, password, token) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
                        ) {
                            Text(if (romm.isConnected) "Reconnect" else "Connect", fontWeight = FontWeight.Bold)
                        }
                        if (romm.isConnected) {
                            OutlinedButton(onClick = actions.onDisconnectRomm) {
                                Text("Disconnect")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "Auto-scrape media after ROM download",
                        subtitle = "Automatically enriches downloaded RomM games with missing covers and hero artwork",
                        checked = uiState.settings.rommAutoScrapeAfterDownload,
                        onCheckedChange = actions.onSetRommAutoScrapeAfterDownload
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
                        Button(
                            onClick = { actions.onLoginRa(raUser, raKey) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
                        ) {
                            Text(if (ra.isLoggedIn) "Re-sync Account" else "Sign In", fontWeight = FontWeight.Bold)
                        }
                        if (ra.isLoggedIn) {
                            OutlinedButton(onClick = actions.onLogoutRa) {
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
                    SettingSwitchRow(
                        title = "Auto-import ES-DE / Daijisho Media & gamelist.xml",
                        subtitle = "Reads local downloaded_media and gamelist.xml automatically during library scans",
                        checked = uiState.settings.autoImportLocalMedia,
                        onCheckedChange = actions.onSetAutoImportLocalMedia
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
                    Button(onClick = { actions.onSaveScraperCredentials(sgdbKey, ssUser, ssPass) }) {
                        Text("Save Credentials")
                    }
                }

                SettingsCard("Batch Artwork Scraping") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { actions.onTriggerBatchScrape(true) },
                            enabled = !uiState.scrapeProgress.isScraping,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = InfinityColors.OledBlack)
                        ) {
                            Text("Scrape Missing Covers", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { actions.onTriggerBatchScrape(false) },
                            enabled = !uiState.scrapeProgress.isScraping
                        ) {
                            Text("Rescrape All")
                        }
                        if (uiState.scrapeProgress.isScraping) {
                            OutlinedButton(onClick = actions.onCancelBatchScrape) {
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
                                    FilterChip(
                                        selected = p.defaultEmulatorId == prof.id,
                                        onClick = { actions.onSetPlatformDefaultEmulator(p.id, prof.id) },
                                        label = { Text(if (installed) "${prof.name} ✓" else prof.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubcategory.CUSTOM_EMULATORS -> {
                SettingsCard("Custom Emulator Profiles") {
                    Button(onClick = { showCreateCustomEmu = true }) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(custom.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${custom.packageName} • ${custom.uriMode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InfinityColors.TextSecondary
                                    )
                                }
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

            SettingsSubcategory.ANDROID_HOME_LAUNCHER -> {
                SettingsCard("Android Home Launcher Mode") {
                    SettingSwitchRow(
                        title = "Enable Infinity-FE as Home Launcher Option",
                        subtitle = "Disabled by default so it won't hijack your launcher until enabled",
                        checked = uiState.settings.homeLauncherEnabled,
                        onCheckedChange = actions.onSetHomeLauncherEnabled
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = actions.onOpenSystemHomeSettings) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android Default Home Settings")
                    }
                }
            }

            SettingsSubcategory.GAMEPAD_PROMPTS -> {
                SettingsCard("Gamepad Face Button Prompts") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.XBOX,
                            onClick = { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.XBOX) },
                            label = { Text("Xbox (A Confirm / B Back)") }
                        )
                        FilterChip(
                            selected = uiState.settings.buttonGlyphStyle == ButtonGlyphStyle.NINTENDO,
                            onClick = { actions.onSetButtonGlyphStyle(ButtonGlyphStyle.NINTENDO) },
                            label = { Text("Nintendo (B Confirm / A Back)") }
                        )
                    }
                }
            }

            SettingsSubcategory.THEME_ACCENTS -> {
                SettingsCard("AMOLED Theme & Accent Colors") {
                    SettingSwitchRow(
                        title = "Dynamic OLED Accent Colors",
                        subtitle = "Adapts highlights smoothly to selected console or game box art",
                        checked = uiState.settings.dynamicAccentEnabled,
                        onCheckedChange = actions.onSetDynamicAccentEnabled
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
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .clickable { actions.onSetFixedAccentHex(hex) }
                                )
                            }
                        }
                    }
                }
            }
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
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = InfinityColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InfinityColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
